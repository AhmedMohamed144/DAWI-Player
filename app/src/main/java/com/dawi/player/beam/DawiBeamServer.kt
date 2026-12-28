package com.dawi.player.beam

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.os.Build
import android.util.Base64
import com.google.zxing.BarcodeFormat
import com.google.zxing.MultiFormatWriter
import com.dawi.player.library.MediaEntry
import java.io.BufferedReader
import java.io.IOException
import java.io.InputStreamReader
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.net.URI
import java.net.URLDecoder
import java.security.SecureRandom
import java.util.UUID
import kotlin.coroutines.coroutineContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class DawiBeamSession(
    val manifestUrl: String,
    val fallbackCode: String,
    val qrBitmap: Bitmap,
    val deviceName: String = "",
)

class DawiBeamServer(
    private val context: Context,
    private val playlistName: String,
    private val entries: List<MediaEntry>,
    private val coverBytes: ByteArray? = null,
) {
    private val sessionId = UUID.randomUUID().toString().replace("-", "").take(12)
    private val token = UUID.randomUUID().toString().replace("-", "")
    private val fallbackCode = "%06d".format(SecureRandom().nextInt(1_000_000))
    private val deviceName = DawiBeamNetwork.localDeviceName(context)
    private val nsdManager = context.getSystemService(Context.NSD_SERVICE) as? NsdManager
    private var registrationListener: NsdManager.RegistrationListener? = null
    private var socket: ServerSocket? = null
    private var serverJob: Job? = null
    private var beaconJob: Job? = null
    private var timeoutJob: Job? = null

    suspend fun start(scope: CoroutineScope): DawiBeamSession = withContext(Dispatchers.IO) {
        check(socket == null) { "DAWI Beam server is already running." }
        val address = DawiBeamNetwork.findLocalLanAddress(context)
        val listener = ServerSocket(0, 8, InetAddress.getByName("0.0.0.0"))
        listener.soTimeout = 60_000
        socket = listener
        val manifestUrl = "http://$address:${listener.localPort}/manifest?token=$token"
        serverJob = scope.launch(Dispatchers.IO) { serve(listener) }
        registerNsd(listener.localPort)
        beaconJob = scope.launch(Dispatchers.IO) { broadcastLoop(listener.localPort) }
        timeoutJob = scope.launch {
            delay(5 * 60_000L)
            stop()
        }
        DawiBeamSession(manifestUrl, fallbackCode, makeQr(manifestUrl), deviceName)
    }

    fun stop() {
        timeoutJob?.cancel()
        timeoutJob = null
        beaconJob?.cancel()
        beaconJob = null
        unregisterNsd()
        serverJob?.cancel()
        serverJob = null
        runCatching { socket?.close() }
        socket = null
    }

    private fun registerNsd(port: Int) {
        val manager = nsdManager ?: return
        val safeName = deviceName.replace(Regex("[^A-Za-z0-9 _-]"), "").trim().take(28).ifEmpty { "Device" }
        val info = NsdServiceInfo().apply {
            serviceName = "DAWI-$safeName-${sessionId.take(4)}"
            serviceType = DawiBeamProtocol.NSD_SERVICE_TYPE
            setPort(port)
            setAttribute("sid", sessionId)
            setAttribute("name", deviceName.take(48))
            setAttribute("playlist", playlistName.take(48))
            setAttribute("count", entries.size.toString())
            setAttribute("ver", "1")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                DawiBeamNetwork.findLanNetwork(context)?.let { network = it }
            }
        }
        val listener = object : NsdManager.RegistrationListener {
            override fun onServiceRegistered(serviceInfo: NsdServiceInfo?) = Unit
            override fun onRegistrationFailed(serviceInfo: NsdServiceInfo?, errorCode: Int) {
                registrationListener = null
            }
            override fun onServiceUnregistered(serviceInfo: NsdServiceInfo?) = Unit
            override fun onUnregistrationFailed(serviceInfo: NsdServiceInfo?, errorCode: Int) = Unit
        }
        registrationListener = listener
        runCatching {
            manager.registerService(info, NsdManager.PROTOCOL_DNS_SD, listener)
        }.onFailure {
            registrationListener = null
        }
    }

    private fun unregisterNsd() {
        val listener = registrationListener ?: return
        registrationListener = null
        runCatching { nsdManager?.unregisterService(listener) }
    }

    private suspend fun broadcastLoop(port: Int) {
        val payload = DawiBeamProtocol.encodeDiscoveryPacket(
            BeamDiscoveryAnnouncement(
                sessionId = sessionId,
                deviceName = deviceName.take(48),
                playlistName = playlistName.take(48),
                trackCount = entries.size,
                port = port,
            ),
        )
        val socket = runCatching { DatagramSocket().apply { broadcast = true } }.getOrNull() ?: return
        DawiBeamNetwork.bindSocketToLan(context, socket)
        socket.use { udp ->
            while (coroutineContext.isActive && this@DawiBeamServer.socket != null) {
                val targets = DawiBeamNetwork.broadcastTargets(context)
                for (target in targets) {
                    runCatching {
                        udp.send(DatagramPacket(payload, payload.size, target, DawiBeamProtocol.DISCOVERY_UDP_PORT))
                    }
                }
                delay(2_000L)
            }
        }
    }

    private suspend fun serve(listener: ServerSocket) {
        while (!listener.isClosed) {
            val client = try {
                listener.accept()
            } catch (error: java.net.SocketTimeoutException) {
                continue
            } catch (error: IOException) {
                if (!listener.isClosed) throw error
                break
            }
            withContext(Dispatchers.IO) {
                client.use { socket -> handle(socket) }
            }
        }
    }

    private fun handle(client: Socket) {
        client.soTimeout = 15_000
        val reader = BufferedReader(InputStreamReader(client.getInputStream(), Charsets.US_ASCII))
        val requestLine = reader.readLine() ?: return
        while (reader.readLine()?.isNotEmpty() == true) Unit
        val parts = requestLine.split(' ', limit = 3)
        if (parts.size < 2 || parts[0] != "GET") {
            writeResponse(client, 405, "text/plain", "Method not allowed".toByteArray())
            return
        }
        val request = runCatching { URI(parts[1]) }.getOrNull()
        if (request == null || !authorized(request)) {
            writeResponse(client, 403, "text/plain", "Forbidden".toByteArray())
            return
        }
        when {
            request.path == "/manifest" -> {
                val manifest = BeamManifest(
                    playlistName = playlistName,
                    coverBase64 = coverBytes?.let {
                        Base64.encodeToString(it, Base64.NO_WRAP)
                    },
                    tracks = entries.mapIndexed { index, entry ->
                        BeamTrack(
                            index = index,
                            title = entry.title,
                            artist = entry.artist,
                            album = entry.album,
                            durationMs = entry.durationMs,
                            mimeType = context.contentResolver.getType(entry.uri) ?: "audio/*",
                            displayName = entry.fileName.ifBlank { "${entry.title}.audio" },
                            sizeBytes = entrySize(entry) ?: 0L,
                        )
                    },
                )
                writeResponse(
                    client,
                    200,
                    "text/plain; charset=utf-8",
                    DawiBeamProtocol.encodeManifest(manifest).toByteArray(Charsets.UTF_8),
                )
            }
            request.path?.startsWith("/track/") == true -> {
                val index = request.path.substringAfterLast('/').toIntOrNull()
                val entry = index?.let(entries::getOrNull)
                if (entry == null) {
                    writeResponse(client, 404, "text/plain", "Track not found".toByteArray())
                } else {
                    streamTrack(client, entry)
                }
            }
            else -> writeResponse(client, 404, "text/plain", "Not found".toByteArray())
        }
    }

    private fun authorized(request: URI): Boolean {
        val parameters = request.rawQuery.orEmpty().split('&').mapNotNull { item ->
            val separator = item.indexOf('=')
            if (separator <= 0) null else {
                URLDecoder.decode(item.substring(0, separator), "UTF-8") to
                    URLDecoder.decode(item.substring(separator + 1), "UTF-8")
            }
        }.toMap()
        return DawiBeamProtocol.isValidToken(token, parameters["token"]) ||
            DawiBeamProtocol.isValidToken(fallbackCode, parameters["code"])
    }

    private fun streamTrack(client: Socket, entry: MediaEntry) {
        val stream = context.contentResolver.openInputStream(entry.uri)
        if (stream == null) {
            writeResponse(client, 404, "text/plain", "Source track is unavailable".toByteArray())
            return
        }
        val size = entrySize(entry)
        stream.use { input ->
            val output = client.getOutputStream()
            val transferHeader = if (size == null) "Transfer-Encoding: chunked" else "Content-Length: $size"
            output.write(
                ("HTTP/1.1 200 OK\r\nContent-Type: ${context.contentResolver.getType(entry.uri) ?: "application/octet-stream"}\r\n" +
                    "$transferHeader\r\nConnection: close\r\n\r\n").toByteArray(Charsets.US_ASCII),
            )
            if (size == null) {
                val buffer = ByteArray(16 * 1024)
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    output.write(Integer.toHexString(count).toByteArray(Charsets.US_ASCII))
                    output.write("\r\n".toByteArray(Charsets.US_ASCII))
                    output.write(buffer, 0, count)
                    output.write("\r\n".toByteArray(Charsets.US_ASCII))
                }
                output.write("0\r\n\r\n".toByteArray(Charsets.US_ASCII))
            } else {
                input.copyTo(output)
            }
            output.flush()
        }
    }

    private fun entrySize(entry: MediaEntry): Long? {
        val descriptor = context.contentResolver.openAssetFileDescriptor(entry.uri, "r") ?: return null
        val descriptorLength = descriptor.use { it.length }
        if (descriptorLength >= 0L) return descriptorLength
        return context.contentResolver.query(
            entry.uri,
            arrayOf(android.provider.OpenableColumns.SIZE),
            null,
            null,
            null,
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                cursor.getLong(0).takeIf { it >= 0L }
            } else null
        }
    }

    private fun writeResponse(client: Socket, status: Int, type: String, body: ByteArray) {
        val message = when (status) {
            200 -> "OK"
            403 -> "Forbidden"
            404 -> "Not Found"
            else -> "Method Not Allowed"
        }
        val output = client.getOutputStream()
        output.write(
            ("HTTP/1.1 $status $message\r\nContent-Type: $type\r\nContent-Length: ${body.size}\r\n" +
                "Connection: close\r\n\r\n").toByteArray(Charsets.US_ASCII),
        )
        output.write(body)
        output.flush()
    }

    private fun makeQr(value: String): Bitmap {
        val matrix = MultiFormatWriter().encode(value, BarcodeFormat.QR_CODE, 640, 640)
        return Bitmap.createBitmap(matrix.width, matrix.height, Bitmap.Config.RGB_565).also { bitmap ->
            for (y in 0 until matrix.height) {
                for (x in 0 until matrix.width) {
                    bitmap.setPixel(x, y, if (matrix[x, y]) Color.BLACK else Color.WHITE)
                }
            }
        }
    }
}
