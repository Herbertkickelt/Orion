package com.stellarorion.strategy.server

import com.stellarorion.strategy.network.NetEnvelope
import com.stellarorion.strategy.network.NetLobbySnapshot
import com.stellarorion.strategy.network.NetMsgType
import com.stellarorion.strategy.network.NetPlayerInfo
import com.stellarorion.strategy.network.NetRoomJoin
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
    var info: NetPlayerInfo,
    var roomCode: String? = null
)

/** A named room: first joiner becomes host, members receive each other's envelopes. */
class RelayRoom(val code: String) {
    val members = ConcurrentHashMap<String, ClientSession>()
    @Volatile var hostId: String = ""

    fun snapshot(): NetLobbySnapshot {
        val host = members[hostId]?.info
        return NetLobbySnapshot(
            roomName = "Relay Room $code",
            players = members.values.map { it.info },
            hostIp = host?.playerId ?: "",
            port = 49490
        )
    }
}

fun main(args: Array<String>) {
    val port = args.firstOrNull()?.toIntOrNull() ?: 49490
    val server = ServerSocket(port)
    val sessions = ConcurrentHashMap<String, ClientSession>()
    val rooms = ConcurrentHashMap<String, RelayRoom>()
    println("==================================================")
    println(" STELLAR ORION 4X DEDICATED RELAY SERVER (TCP)")
    println(" Listening on 0.0.0.0:$port (Android/Linux/Win)")
    println(" Room-based routing + turn-token propagation")
    println("==================================================")

    fun roomOf(session: ClientSession): RelayRoom? = session.roomCode?.let { rooms[it] }

    fun sendTo(session: ClientSession, envelope: NetEnvelope) {
        runCatching {
            synchronized(session.writer) {
                session.writer.println(json.encodeToString(envelope))
                session.writer.flush()
            }
        }
    }

    fun broadcastRoom(room: RelayRoom, envelope: NetEnvelope, excludeId: String? = null) {
        room.members.values.forEach { member ->
            if (member.id != excludeId) sendTo(member, envelope)
        }
    }

    fun broadcastRoomLobby(room: RelayRoom) {
        val env = NetEnvelope(NetMsgType.LOBBY_STATE, payload = json.encodeToString(room.snapshot()))
        broadcastRoom(room, env)
        println("[room ${room.code}] lobby: ${room.members.size} players, host=${room.hostId}")
    }

    fun promoteHostIfNeeded(room: RelayRoom) {
        if (room.members.isEmpty()) {
            rooms.remove(room.code)
            println("[room ${room.code}] dissolved (empty)")
            return
        }
        if (room.members[room.hostId] == null) {
            val next = room.members.values.firstOrNull()
            room.hostId = next?.id ?: ""
            println("[room ${room.code}] host promoted -> ${room.hostId}")
        }
        broadcastRoomLobby(room)
    }

    while (true) {
        // Release-security: bound the relay (max 32 concurrent sessions).
        if (sessions.size >= 32) {
            runCatching { client.close() }
            println("[!] Connection rejected: relay at capacity")
            continue
        }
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
                    // Release-security: bounded frames only.
                    if (line.length > 65536) {
                        println("[!] Oversized frame from $sid - connection dropped")
                        break
                    }
                    val env = runCatching { json.decodeFromString<NetEnvelope>(line) }.getOrNull() ?: continue
                    if (env.protocolVersion != com.stellarorion.strategy.network.MP_PROTOCOL_VERSION) continue
                    when (env.type) {
                        NetMsgType.HELLO -> {
                            val info = runCatching { json.decodeFromString<NetPlayerInfo>(env.payload) }.getOrNull()
                            if (info != null) {
                                session.info = info.copy(playerId = sid)
                            }
                            roomOf(session)?.let { broadcastRoomLobby(it) }
                        }
                        NetMsgType.RELAY_JOIN -> {
                            val join = runCatching { json.decodeFromString<NetRoomJoin>(env.payload) }.getOrNull()
                            if (join == null) {
                                sendTo(session, NetEnvelope(NetMsgType.ERROR, payload = "Malformed RELAY_JOIN"))
                                continue
                            }
                            val code = join.roomCode.trim().uppercase().ifBlank { "LOBBY" }
                            val room = rooms.getOrPut(code) { RelayRoom(code) }
                            session.info = join.player.copy(playerId = sid)
                            session.roomCode = code
                            val isHost = room.members.isEmpty()
                            room.members[sid] = session
                            if (isHost) room.hostId = sid
                            println("[room $code] ${session.info.name} joined as ${if (isHost) "HOST" else "guest"} ($sid)")
                            sendTo(
                                session,
                                NetEnvelope(
                                    NetMsgType.LOBBY_STATE,
                                    senderId = "relay",
                                    activePlayerId = room.hostId,
                                    payload = json.encodeToString(room.snapshot())
                                )
                            )
                            broadcastRoomLobby(room)
                        }
                        NetMsgType.CHAT, NetMsgType.INVITATION, NetMsgType.RESYNC_REQUEST -> {
                            val room = roomOf(session) ?: continue
                            broadcastRoom(room, env.copy(senderId = sid))
                        }
                        NetMsgType.START_CAMPAIGN, NetMsgType.TURN_COMMIT, NetMsgType.STATE_SYNC -> {
                            val room = roomOf(session) ?: continue
                            // Only the host or the current turn-token holder may commit state.
                            val mayCommit = env.senderId == room.hostId ||
                                (env.activePlayerId.isNotBlank() && env.senderId == env.activePlayerId)
                            if (!mayCommit) {
                                sendTo(
                                    session,
                                    NetEnvelope(NetMsgType.ERROR, payload = "Turn token held by ${room.hostId}")
                                )
                                continue
                            }
                            broadcastRoom(room, env.copy(senderId = sid), excludeId = sid)
                        }
                        NetMsgType.ERROR -> {}
                        NetMsgType.LOBBY_STATE -> {}
                    }
                }
            } catch (_: Exception) {
            } finally {
                sessions.remove(sid)
                val room = roomOf(session)
                if (room != null) {
                    room.members.remove(sid)
                    promoteHostIfNeeded(room)
                }
                runCatching { client.close() }
                println("[-] Disconnected: $sid")
            }
        }
    }
}
