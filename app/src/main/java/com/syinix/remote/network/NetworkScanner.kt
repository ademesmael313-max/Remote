package com.syinix.remote.network

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.WifiManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import java.net.Inet4Address
import java.net.NetworkInterface
import java.net.InetSocketAddress
import java.net.Socket

/** A device on the local Wi-Fi with ADB port 5555 open — likely a Syinix TV. */
data class DiscoveredDevice(val ip: String, val port: Int = 5555)

/**
 * Finds Syinix TVs on the local subnet by probing TCP 5555.
 *
 * Only the phone's own /24 subnet is scanned (e.g. 192.168.1.0/24) — never
 * public networks — and concurrency is capped so the router isn't flooded.
 */
object NetworkScanner {

    /**
     * Phone's local IPv4 address.
     * Reads the network interfaces directly (no permission, works on every
     * Android version), falling back to the legacy Wi-Fi info.
     */
    fun localIp(context: Context): String? {
        interfaceIp()?.let { return it }
        return wifiFallback(context)
    }

    private fun interfaceIp(): String? = try {
        NetworkInterface.getNetworkInterfaces().toList()
            .filter { iface ->
                iface.isUp && !iface.isLoopback &&
                    (iface.name.startsWith("wlan") || iface.name.startsWith("eth") || iface.name.startsWith("swlan"))
            }
            .flatMap { it.inetAddresses.toList() }
            .filterIsInstance<Inet4Address>()
            .firstOrNull { !it.isLoopbackAddress && !it.isLinkLocalAddress }
            ?.hostAddress
    } catch (_: Exception) {
        null
    }

    @Suppress("DEPRECATION")
    private fun wifiFallback(context: Context): String? {
        val wifi = context.getSystemService(Context.WIFI_SERVICE) as? WifiManager ?: return null
        val info = wifi.connectionInfo ?: return null
        val ipInt = info.ipAddress
        if (ipInt == 0) return null
        // WifiInfo packs the address in little-endian order.
        return "${ipInt and 0xFF}.${(ipInt shr 8) and 0xFF}.${(ipInt shr 16) and 0xFF}.${(ipInt shr 24) and 0xFF}"
    }

    /** True if the active network looks like a local Wi-Fi/LAN we may scan. */
    fun isOnLocalNetwork(context: Context): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        // Wi-Fi or Ethernet only — a cellular network never has the TV on it.
        return caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
    }

    /** Probe a single host:port with a short timeout. */
    suspend fun probe(ip: String, port: Int = 5555, timeoutMs: Int = 800): Boolean =
        withContext(Dispatchers.IO) {
            if (ip.isBlank()) return@withContext false
            try {
                Socket().use { socket ->
                    socket.connect(InetSocketAddress(ip.trim(), port), timeoutMs)
                    true
                }
            } catch (_: Exception) {
                false
            }
        }

    /** Scan the local /24 subnet for devices with the ADB port open. */
    suspend fun scanSubnet(context: Context, port: Int = 5555): List<DiscoveredDevice> {
        if (!isOnLocalNetwork(context)) return emptyList()
        val local = localIp(context) ?: return emptyList()
        val prefix = local.substringBeforeLast(".")
        val ownHost = local.substringAfterLast(".").toIntOrNull() ?: return emptyList()
        if (prefix.isBlank()) return emptyList()

        return coroutineScope {
            (1..254)
                .filter { it != ownHost }
                // Batches of 32 sockets — found devices appear as the scan walks
                // through the subnet instead of all arriving at the very end.
                .chunked(32)
                .flatMap { batch ->
                    batch.map { host ->
                        async(Dispatchers.IO) {
                            val ip = "$prefix.$host"
                            if (probe(ip, port)) DiscoveredDevice(ip, port) else null
                        }
                    }.awaitAll()
                }
                .filterNotNull()
        }
    }
}
