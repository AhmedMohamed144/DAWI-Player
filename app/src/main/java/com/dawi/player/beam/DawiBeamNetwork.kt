package com.dawi.player.beam

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.Build
import android.provider.Settings
import java.io.IOException
import java.net.HttpURLConnection
import java.net.Inet4Address
import java.net.InetAddress
import java.net.NetworkInterface
import java.net.URL
import java.util.Collections

enum class DawiBeamErrorCode {
    NOT_SAME_LAN,
    INVALID_CODE,
    INVALID_ADDRESS,
    COVER_INVALID,
}

class DawiBeamException(
    val code: DawiBeamErrorCode,
    message: String,
    cause: Throwable? = null,
) : IOException(message, cause)

data class NetworkAddressCandidate(
    val interfaceName: String,
    val ipv4: String,
    val isUp: Boolean = true,
    val isLoopback: Boolean = false,
    val isLinkLocal: Boolean = false,
)

object DawiBeamNetwork {
    const val NOT_SAME_LAN_MESSAGE =
        "Not connected to the same Wi-Fi or hotspot. Connect both devices to the same local network and try again."
    const val INVALID_CODE_MESSAGE =
        "The 6-digit code was rejected. Check the code and try again."

    private val cellularPrefixes = listOf("rmnet", "ccmni", "pdp", "wwan", "clat", "ril")
    private val vpnPrefixes = listOf("tun", "ppp", "tap", "wg")
    private val ignoredPrefixes = listOf("dummy", "sit", "ip6tnl", "lo")
    private val preferredLanPrefixes = listOf("wlan", "swlan", "ap", "softap", "p2p", "eth", "rndis", "tether", "wifi")

    fun isCellularInterfaceName(name: String): Boolean {
        val lower = name.lowercase()
        return cellularPrefixes.any { lower.startsWith(it) }
    }

    fun isIgnoredInterfaceName(name: String): Boolean {
        val lower = name.lowercase()
        return isCellularInterfaceName(lower) ||
            vpnPrefixes.any { lower.startsWith(it) } ||
            ignoredPrefixes.any { lower.startsWith(it) }
    }

    fun isPreferredLanInterfaceName(name: String): Boolean {
        val lower = name.lowercase()
        return preferredLanPrefixes.any { lower.startsWith(it) }
    }

    fun isPrivateIpv4(ip: String): Boolean {
        val parts = ip.split('.')
        if (parts.size != 4) return false
        val octets = parts.map { it.toIntOrNull() ?: return false }
        if (octets.any { it !in 0..255 }) return false
        return when {
            octets[0] == 10 -> true
            octets[0] == 172 && octets[1] in 16..31 -> true
            octets[0] == 192 && octets[1] == 168 -> true
            else -> false
        }
    }

    fun selectPreferredLanAddress(candidates: List<NetworkAddressCandidate>): NetworkAddressCandidate? {
        val usable = candidates.filter {
            it.isUp &&
                !it.isLoopback &&
                !it.isLinkLocal &&
                !isIgnoredInterfaceName(it.interfaceName) &&
                !it.ipv4.startsWith("127.") &&
                !it.ipv4.startsWith("169.254.")
        }
        if (usable.isEmpty()) return null
        return usable.minWithOrNull(
            compareBy<NetworkAddressCandidate>(
                { if (isPreferredLanInterfaceName(it.interfaceName)) 0 else 1 },
                { if (isPrivateIpv4(it.ipv4)) 0 else 1 },
                { it.interfaceName },
            ),
        )
    }

    fun findLanNetwork(context: Context): Network? {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return null
        return runCatching {
            @Suppress("DEPRECATION")
            val networks = cm.allNetworks
            var fallbackEthernet: Network? = null
            for (network in networks) {
                val caps = cm.getNetworkCapabilities(network) ?: continue
                if (caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN)) continue
                if (caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)) continue
                if (caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) return@runCatching network
                if (caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) && fallbackEthernet == null) {
                    fallbackEthernet = network
                }
            }
            fallbackEthernet
        }.getOrNull()
    }

    fun findLocalLanAddress(context: Context): String {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val lanNetwork = findLanNetwork(context)
        if (cm != null && lanNetwork != null) {
            val linkIp = runCatching {
                cm.getLinkProperties(lanNetwork)
                    ?.linkAddresses
                    ?.mapNotNull { it.address as? Inet4Address }
                    ?.firstOrNull { !it.isLoopbackAddress && !it.isLinkLocalAddress }
                    ?.hostAddress
            }.getOrNull()
            if (!linkIp.isNullOrBlank()) return linkIp
        }
        val selected = findLanInterfaceCandidate()
            ?: throw DawiBeamException(DawiBeamErrorCode.NOT_SAME_LAN, NOT_SAME_LAN_MESSAGE)
        return selected.ipv4
    }

    fun findLanInterfaceCandidate(): NetworkAddressCandidate? {
        val interfaces = runCatching { NetworkInterface.getNetworkInterfaces() }.getOrNull() ?: return null
        val candidates = ArrayList<NetworkAddressCandidate>()
        for (iface in Collections.list(interfaces)) {
            val up = runCatching { iface.isUp }.getOrDefault(false)
            val loopback = runCatching { iface.isLoopback }.getOrDefault(false)
            for (addr in Collections.list(iface.inetAddresses)) {
                if (addr !is Inet4Address) continue
                val ip = addr.hostAddress ?: continue
                candidates += NetworkAddressCandidate(
                    interfaceName = iface.name.orEmpty(),
                    ipv4 = ip,
                    isUp = up,
                    isLoopback = loopback || addr.isLoopbackAddress,
                    isLinkLocal = addr.isLinkLocalAddress,
                )
            }
        }
        return selectPreferredLanAddress(candidates)
    }

    fun hasActiveLan(context: Context): Boolean =
        findLanNetwork(context) != null || findLanInterfaceCandidate() != null

    fun broadcastTargets(context: Context): List<InetAddress> {
        val targets = linkedSetOf<String>()
        val interfaces = runCatching { NetworkInterface.getNetworkInterfaces() }.getOrNull()
        if (interfaces != null) {
            for (iface in Collections.list(interfaces)) {
                val up = runCatching { iface.isUp }.getOrDefault(false)
                val loopback = runCatching { iface.isLoopback }.getOrDefault(false)
                if (!up || loopback || isIgnoredInterfaceName(iface.name.orEmpty())) continue
                for (ifaceAddr in iface.interfaceAddresses) {
                    if (ifaceAddr.address !is Inet4Address) continue
                    val broadcast = ifaceAddr.broadcast as? Inet4Address ?: continue
                    broadcast.hostAddress?.let(targets::add)
                }
            }
        }
        targets += "255.255.255.255"
        return targets.mapNotNull { ip -> runCatching { InetAddress.getByName(ip) }.getOrNull() }
    }

    fun openConnection(context: Context, url: URL): HttpURLConnection {
        val lanNetwork = findLanNetwork(context)
        val connection = if (lanNetwork != null) {
            try {
                lanNetwork.openConnection(url) as HttpURLConnection
            } catch (error: IOException) {
                throw DawiBeamException(DawiBeamErrorCode.NOT_SAME_LAN, NOT_SAME_LAN_MESSAGE, error)
            }
        } else {
            if (findLanInterfaceCandidate() == null) {
                throw DawiBeamException(DawiBeamErrorCode.NOT_SAME_LAN, NOT_SAME_LAN_MESSAGE)
            }
            url.openConnection() as HttpURLConnection
        }
        connection.useCaches = false
        connection.setRequestProperty("Connection", "close")
        return connection
    }

    fun bindSocketToLan(context: Context, socket: java.net.DatagramSocket) {
        val lanNetwork = findLanNetwork(context) ?: return
        runCatching { lanNetwork.bindSocket(socket) }
    }

    fun localDeviceName(context: Context): String {
        val custom = runCatching {
            Settings.Global.getString(context.contentResolver, Settings.Global.DEVICE_NAME)?.trim()
        }.getOrNull()
        if (!custom.isNullOrBlank()) return custom
        val manufacturer = Build.MANUFACTURER.orEmpty().trim()
        val model = Build.MODEL.orEmpty().trim()
        if (model.isEmpty()) return manufacturer.ifEmpty { "DAWI Device" }
        return if (manufacturer.isNotEmpty() && !model.startsWith(manufacturer, ignoreCase = true)) {
            "${manufacturer.replaceFirstChar { it.uppercaseChar() }} $model"
        } else {
            model
        }
    }
}
