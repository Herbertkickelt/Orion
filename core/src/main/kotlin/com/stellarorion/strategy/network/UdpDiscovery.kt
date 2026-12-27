package com.stellarorion.strategy.network

import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.Inet4Address
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.SocketAddress
import kotlin.concurrent.thread

/**
 * Platform-independent LAN discovery for direct multiplayer sessions.
 *
 * Works identically on Android, Linux and Windows (pure java.net): the hosting
 * device broadcasts a small announce packet every few seconds on the discovery
 * port; scanning devices simply listen for those packets. This complements the
 * Android-only NSD/mDNS layer so cross-OS sessions (Android <-> Linux,
 * Android <-> Windows, Linux <-> Windows) can find each other without a relay
 * server and without typing IP addresses.
 */
object DirectNet {
    /** TCP port used for the actual game session envelopes. */
    const val DEFAULT_SESSION_PORT = 49490
    /** UDP port used for LAN discovery announcements. */
    const val DISCOVERY_PORT = 49491
    /** Magic prefix so unrelated UDP chatter on the same port is ignored. */
    const val MAGIC = "ORION4X|1"

    fun encodeAnnounce(roomName: String, tcpPort: Int): ByteArray =
        "$MAGIC|${roomName.take(24)}|$tcpPort".toByteArray(Charsets.UTF_8)

    fun decodeAnnounce(payload: ByteArray, sender: SocketAddress): DiscoveredHost? {
        val text = String(payload, Charsets.UTF_8)
        if (!text.startsWith(MAGIC)) return null
        val parts = text.split("|")
        if (parts.size < 4) return null
        val tcpPort = parts[3].toIntOrNull() ?: return null
        val ip = (sender as? InetSocketAddress)?.address?.hostAddress ?: return null
        return DiscoveredHost(serviceName = parts[2].ifBlank { "Orion Room" }, hostIp = ip, port = tcpPort)
    }

    /** Best-effort local IPv4 for displaying "share this address" hints. */
    fun localIpv4(): String = try {
        NetworkInterface.getNetworkInterfaces().toList()
            .flatMap { it.inetAddresses.toList() }
            .firstOrNull { addr -> addr is Inet4Address && !addr.isLoopbackAddress }
            ?.hostAddress ?: "127.0.0.1"
    } catch (_: Exception) {
        "127.0.0.1"
    }
}

/**
 * Periodically broadcasts the room announcement to the LAN. Daemon-thread based,
 * safe to run alongside the TCP session server.
 */
class UdpGameAdvertiser {
    @Volatile private var running = false
    private var socket: DatagramSocket? = null

    fun start(roomName: String, tcpPort: Int) {
        stop()
        running = true
        thread(isDaemon = true, name = "orion-udp-advertiser") {
            runCatching {
                val sock = DatagramSocket().apply { broadcast = true }
                socket = sock
                val target = InetAddress.getByName("255.255.255.255")
                val payload = DirectNet.encodeAnnounce(roomName, tcpPort)
                val packet = DatagramPacket(payload, payload.size, target, DirectNet.DISCOVERY_PORT)
                while (running) {
                    runCatching { sock.send(packet) }
                    Thread.sleep(2000)
                }
            }
        }
    }

    fun stop() {
        running = false
        runCatching { socket?.close() }
        socket = null
    }
}

/**
 * Listens for room announcements on the discovery port. Call [start] when the
 * multiplayer dialog opens and [stop] when it closes / a session is established.
 */
class UdpGameScanner {
    @Volatile private var running = false
    private var socket: DatagramSocket? = null

    fun start(onFound: (DiscoveredHost) -> Unit, onLost: (DiscoveredHost) -> Unit = {}) {
        stop()
        running = true
        thread(isDaemon = true, name = "orion-udp-scanner") {
            runCatching {
                val sock = DatagramSocket(null).apply {
                    reuseAddress = true
                    bind(InetSocketAddress(DirectNet.DISCOVERY_PORT))
                }
                socket = sock
                val buffer = ByteArray(256)
                val packet = DatagramPacket(buffer, buffer.size)
                while (running) {
                    sock.receive(packet)
                    val host = DirectNet.decodeAnnounce(packet.data, packet.socketAddress) ?: continue
                    onFound(host)
                }
            }
        }
    }

    fun stop() {
        running = false
        runCatching { socket?.close() }
        socket = null
    }
}
