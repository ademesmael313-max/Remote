package com.syinix.remote.network

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress

/**
 * Wake-on-LAN: sends the standard 102-byte magic packet so a Syinix TV
 * with WOL enabled (Settings → Network → Wake on LAN) can be powered on
 * over Wi-Fi. Requires the TV's MAC address (Settings → Network → About).
 */
object WakeOnLan {

    suspend fun wake(macAddress: String): Boolean = withContext(Dispatchers.IO) {
        val mac = parseMac(macAddress) ?: return@withContext false
        try {
            val packet = ByteArray(102)
            repeat(6) { packet[it] = 0xFF.toByte() }
            for (i in 0 until 16) {
                System.arraycopy(mac, 0, packet, 6 + i * 6, 6)
            }
            DatagramSocket().use { socket ->
                socket.broadcast = true
                socket.send(DatagramPacket(packet, packet.size, InetAddress.getByName("255.255.255.255"), 9))
            }
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun parseMac(text: String): ByteArray? {
        val parts = text.trim().split(":", "-", ".").filter { it.isNotEmpty() }
        if (parts.size != 6) return null
        return try {
            ByteArray(6) { parts[it].toInt(16).toByte() }
        } catch (_: Exception) {
            null
        }
    }
}
