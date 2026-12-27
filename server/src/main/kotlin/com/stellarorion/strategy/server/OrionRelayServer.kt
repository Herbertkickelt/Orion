package com.stellarorion.strategy.server

import com.stellarorion.strategy.network.NetEnvelope
import com.stellarorion.strategy.network.NetLobbySnapshot
import com.stellarorion.strategy.network.NetMsgType
import com.stellarorion.strategy.network.NetPlayerInfo
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.PrintWriter
import java.net.ServerSocket
import java.net.Socket
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import kotlin.concurrent.thread

private val json = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
}

data class ClientSession(
    val id: String,
    val socket: Socket,
    val writer: PrintWriter,
    var info: NetPlayerInfo
)

fun main(args: Array<String>) {
    val port = args.firstOrNull()?.toIntOrNull() ?: 49490
    val server = ServerSocket(port)
    val sessions = ConcurrentHashMap<String, ClientSession>()
    println("==================================================")
    println(" STELLAR ORION 4X DEDICATED RELAY SERVER (TCP)")
    println(" Listening on 0.0.0.0:$port (Android/Linux/Win)")
    println("==================================================")

    fun broadcast(envelope: NetEnvelope) {
        val raw = json.encodeToString(envelope)
        sessions.values.forEach { session ->
            runCatching {
                synchronized(session.writer) {
                    session.writer.println(raw)
                    session.writer.flush()
                }
            }
        }
    }

    fun broadcastLobby() {
        val snapshot = NetLobbySnapshot(
            roomName = "Stellar Orion Sector Server",
            players = sessions.values.map { it.info },
            port = port
        )
        broadcast(NetEnvelope(type = NetMsgType.LOBBY_STATE, payload = json.encodeToString(snapshot)))
    }

    while (true) {
        val client = server.accept()
        val sid = "peer_${UUID.randomUUID().toString().take(6)}"
        thread(isDaemon = true) {
            val writer = PrintWriter(client.getOutputStream(), true)
            val reader = BufferedReader(InputStreamReader(client.getInputStream()))
            val session = ClientSession(sid, client, writer, NetPlayerInfo(sid, "Commander-$sid"))
            sessions[sid] = session
            println("[+] Connected: ${client.inetAddress.hostAddress} ($sid)")
            try {
                while (true) {
                    val line = reader.readLine() ?: break
                    val env = runCatching { json.decodeFromString<NetEnvelope>(line) }.getOrNull() ?: continue
                    when (env.type) {
                        NetMsgType.HELLO -> {
                            val info = runCatching { json.decodeFromString<NetPlayerInfo>(env.payload) }.getOrNull()
                            if (info != null) {
                                session.info = info.copy(playerId = sid)
                            }
                            broadcastLobby()
                        }
                        NetMsgType.CHAT, NetMsgType.START_CAMPAIGN, NetMsgType.TURN_COMMIT, NetMsgType.STATE_SYNC -> {
                            broadcast(env.copy(senderId = sid))
                        }
                        else -> {}
                    }
                }
            } catch (_: Exception) {
            } finally {
                sessions.remove(sid)
                runCatching { client.close() }
                println("[-] Disconnected: $sid")
                broadcastLobby()
            }
        }
    }
}
