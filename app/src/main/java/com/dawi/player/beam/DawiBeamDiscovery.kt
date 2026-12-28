package com.dawi.player.beam

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.os.Build
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.Inet4Address
import java.net.InetSocketAddress
import java.net.SocketTimeoutException
import java.util.concurrent.Executors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class BeamDiscoveredSender(
    val id: String,
    val deviceName: String,
    val playlistName: String,
    val trackCount: Int,
    val manifestUrl: String,
    val lastSeenMs: Long,
    val viaNsd: Boolean = false,
)

class DawiBeamDiscovery(context: Context) {
    private val appContext = context.applicationContext
    private val nsdManager = appContext.getSystemService(Context.NSD_SERVICE) as? NsdManager
    private val lock = Any()
    private val sendersById = LinkedHashMap<String, BeamDiscoveredSender>()
    private val nsdServiceToId = HashMap<String, String>()
    private val resolveQueue = ArrayDeque<NsdServiceInfo>()
    private var resolving = false
    private var discoveryListener: NsdManager.DiscoveryListener? = null
    private var nsdExecutor: java.util.concurrent.ExecutorService? = null
    private var udpJob: Job? = null
    private var cleanupJob: Job? = null
    private var udpSocket: DatagramSocket? = null
    private var running = false

    private val _senders = MutableStateFlow<List<BeamDiscoveredSender>>(emptyList())
    val senders: StateFlow<List<BeamDiscoveredSender>> = _senders.asStateFlow()

    fun start(scope: CoroutineScope) {
        if (running) return
        running = true
        synchronized(lock) {
            sendersById.clear()
            nsdServiceToId.clear()
            resolveQueue.clear()
            resolving = false
            _senders.value = emptyList()
        }
        startNsd()
        udpJob = scope.launch(Dispatchers.IO) { listenUdp() }
        cleanupJob = scope.launch {
            while (isActive && running) {
                delay(2_000L)
                pruneStale()
            }
        }
    }

    fun stop() {
        if (!running) return
        running = false
        cleanupJob?.cancel()
        cleanupJob = null
        udpJob?.cancel()
        udpJob = null
        runCatching { udpSocket?.close() }
        udpSocket = null
        val listener = discoveryListener
        discoveryListener = null
        if (listener != null) {
            runCatching { nsdManager?.stopServiceDiscovery(listener) }
        }
        nsdExecutor?.shutdownNow()
        nsdExecutor = null
        synchronized(lock) {
            resolveQueue.clear()
            nsdServiceToId.clear()
            resolving = false
        }
    }

    private fun startNsd() {
        val manager = nsdManager ?: return
        val listener = object : NsdManager.DiscoveryListener {
            override fun onStartDiscoveryFailed(serviceType: String?, errorCode: Int) {
                discoveryListener = null
            }

            override fun onStopDiscoveryFailed(serviceType: String?, errorCode: Int) = Unit

            override fun onDiscoveryStarted(serviceType: String?) = Unit

            override fun onDiscoveryStopped(serviceType: String?) = Unit

            override fun onServiceFound(serviceInfo: NsdServiceInfo) {
                if (!running) return
                enqueueResolve(serviceInfo)
            }

            override fun onServiceLost(serviceInfo: NsdServiceInfo) {
                val name = serviceInfo.serviceName ?: return
                synchronized(lock) {
                    val id = nsdServiceToId.remove(name) ?: "nsd:$name"
                    if (sendersById.remove(id) != null) emitSortedLocked()
                }
            }
        }
        discoveryListener = listener
        val lanNetwork = DawiBeamNetwork.findLanNetwork(appContext)
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE && lanNetwork != null) {
                val executor = Executors.newSingleThreadExecutor()
                nsdExecutor = executor
                manager.discoverServices(
                    DawiBeamProtocol.NSD_SERVICE_TYPE,
                    NsdManager.PROTOCOL_DNS_SD,
                    lanNetwork,
                    executor,
                    listener,
                )
            } else {
                manager.discoverServices(
                    DawiBeamProtocol.NSD_SERVICE_TYPE,
                    NsdManager.PROTOCOL_DNS_SD,
                    listener,
                )
            }
        }.onFailure {
            discoveryListener = null
        }
    }

    private fun enqueueResolve(serviceInfo: NsdServiceInfo) {
        synchronized(lock) {
            resolveQueue.addLast(serviceInfo)
            if (!resolving) resolveNextLocked()
        }
    }

    @Suppress("DEPRECATION")
    private fun resolveNextLocked() {
        val manager = nsdManager ?: run {
            resolving = false
            return
        }
        val next = resolveQueue.removeFirstOrNull() ?: run {
            resolving = false
            return
        }
        resolving = true
        runCatching {
            manager.resolveService(
                next,
                object : NsdManager.ResolveListener {
                    override fun onResolveFailed(serviceInfo: NsdServiceInfo?, errorCode: Int) {
                        synchronized(lock) {
                            resolving = false
                            if (running) resolveNextLocked()
                        }
                    }

                    override fun onServiceResolved(serviceInfo: NsdServiceInfo) {
                        val host = serviceInfo.host
                        val ipv4 = if (host is Inet4Address) host.hostAddress else null
                        val port = serviceInfo.port
                        if (!ipv4.isNullOrBlank() && port in 1..65535) {
                            val attrs = serviceInfo.attributes
                            val sessionId = attrs["sid"]?.toString(Charsets.UTF_8)
                                ?.takeIf(String::isNotBlank)
                                ?: "nsd:${serviceInfo.serviceName}"
                            val deviceName = attrs["name"]?.toString(Charsets.UTF_8)
                                ?.takeIf(String::isNotBlank)
                                ?: serviceInfo.serviceName.removePrefix("DAWI-").ifBlank { "DAWI Device" }
                            val playlistName = attrs["playlist"]?.toString(Charsets.UTF_8).orEmpty()
                            val trackCount = attrs["count"]?.toString(Charsets.UTF_8)?.toIntOrNull() ?: 0
                            synchronized(lock) {
                                serviceInfo.serviceName?.let { nsdServiceToId[it] = sessionId }
                            }
                            upsertSender(
                                BeamDiscoveredSender(
                                    id = sessionId,
                                    deviceName = deviceName,
                                    playlistName = playlistName,
                                    trackCount = trackCount,
                                    manifestUrl = "http://$ipv4:$port/manifest",
                                    lastSeenMs = System.currentTimeMillis(),
                                    viaNsd = true,
                                ),
                            )
                        }
                        synchronized(lock) {
                            resolving = false
                            if (running) resolveNextLocked()
                        }
                    }
                },
            )
        }.onFailure {
            resolving = false
            if (running) resolveNextLocked()
        }
    }

    private fun listenUdp() {
        val socket = runCatching {
            DatagramSocket(null).apply {
                reuseAddress = true
                broadcast = true
                soTimeout = 1_500
                bind(InetSocketAddress(DawiBeamProtocol.DISCOVERY_UDP_PORT))
            }
        }.getOrNull() ?: return
        udpSocket = socket
        DawiBeamNetwork.bindSocketToLan(appContext, socket)
        val buffer = ByteArray(2048)
        val packet = DatagramPacket(buffer, buffer.size)
        try {
            while (running && !socket.isClosed) {
                try {
                    socket.receive(packet)
                } catch (_: SocketTimeoutException) {
                    continue
                } catch (_: Exception) {
                    break
                }
                val senderAddr = packet.address as? Inet4Address ?: continue
                val ipv4 = senderAddr.hostAddress ?: continue
                val announcement = DawiBeamProtocol.decodeDiscoveryPacket(packet.data, packet.length) ?: continue
                upsertSender(
                    BeamDiscoveredSender(
                        id = announcement.sessionId,
                        deviceName = announcement.deviceName,
                        playlistName = announcement.playlistName,
                        trackCount = announcement.trackCount,
                        manifestUrl = "http://$ipv4:${announcement.port}/manifest",
                        lastSeenMs = System.currentTimeMillis(),
                    ),
                )
            }
        } finally {
            runCatching { socket.close() }
            if (udpSocket === socket) udpSocket = null
        }
    }

    private fun upsertSender(sender: BeamDiscoveredSender) {
        synchronized(lock) {
            val previous = sendersById[sender.id]
            sendersById[sender.id] = sender.copy(viaNsd = sender.viaNsd || previous?.viaNsd == true)
            emitSortedLocked()
        }
    }

    private fun pruneStale() {
        val cutoff = System.currentTimeMillis() - 8_000L
        synchronized(lock) {
            val staleIds = sendersById.values.filter { !it.viaNsd && it.lastSeenMs < cutoff }.map { it.id }
            if (staleIds.isNotEmpty()) {
                staleIds.forEach(sendersById::remove)
                emitSortedLocked()
            }
        }
    }

    private fun emitSortedLocked() {
        _senders.value = sendersById.values
            .distinctBy { it.manifestUrl }
            .sortedBy { it.deviceName.lowercase() }
    }
}
