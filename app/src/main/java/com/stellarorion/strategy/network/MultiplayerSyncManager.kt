package com.stellarorion.strategy.network

import com.stellarorion.strategy.domain.model.GameState
import com.stellarorion.strategy.domain.model.RaceId
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.PrintWriter
import java.net.Inet4Address
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.util.UUID
import java.util.concurrent.CopyOnWriteArrayList

data class MultiplayerUiState(
    val isConnected: Boolean = false,
    val isHost: Boolean = false,
    val hostIp: String = "127.0.0.1",
    val port: Int = 49490,
    val roomName: String = "Sector Command Room",
    val localPeerId: String = "local",
    val lobbyPlayers: List<NetPlayerInfo> = emptyList(),
    val chatMessages: List<String> = emptyList(),
    val statusNote: String = "Offline / Solo or Hotseat"
)

class MultiplayerSyncManager(
    private val onRemoteGameStateReceived: (GameState) -> Unit
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val _uiState = MutableStateFlow(MultiplayerUiState())
    val uiState: StateFlow<MultiplayerUiState> = _uiState.asStateFlow()

    private var serverSocket: ServerSocket? = null
    private var clientSocket: Socket? = null
    private var clientWriter: PrintWriter? = null

    private data class HostedClient(
        val id: String,
        val writer: PrintWriter,
        var info: NetPlayerInfo
    )
    private val hostedClients = CopyOnWriteArrayList<HostedClient>()

    fun detectLocalIpAddress(): String {
        return try {
            NetworkInterface.getNetworkInterfaces().toList()
                .flatMap { it.inetAddresses.toList() }
                .firstOrNull { addr -> addr is Inet4Address && !addr.isLoopbackAddress }
                ?.hostAddress ?: "127.0.0.1"
        } catch (_: Exception) {
            "127.0.0.1"
        }
    }

    fun hostMatch(hostName: String, raceId: RaceId, port: Int = 49490) {
        disconnect()
        val hostId = "host_${UUID.randomUUID().toString().take(5)}"
        val localIp = detectLocalIpAddress()
        val hostInfo = NetPlayerInfo(hostId, hostName.ifBlank { "Host Commander" }, raceId, ready = true, platform = "Android")

        scope.launch {
            try {
                val srv = ServerSocket(port)
                serverSocket = srv
                _uiState.value = MultiplayerUiState(
                    isConnected = true,
                    isHost = true,
                    hostIp = localIp,
                    port = port,
                    localPeerId = hostId,
                    lobbyPlayers = listOf(hostInfo),
                    chatMessages = listOf("Hosting LAN/Direct-IP room at $localIp:$port"),
                    statusNote = "Hosting at $localIp:$port"
                )

                while (!srv.isClosed) {
                    val sock = srv.accept()
                    val peerId = "peer_${UUID.randomUUID().toString().take(5)}"
                    val writer = PrintWriter(sock.getOutputStream(), true)
                    val peerEntry = HostedClient(peerId, writer, NetPlayerInfo(peerId, "Connecting..."))
                    hostedClients.add(peerEntry)

                    scope.launch {
                        val reader = BufferedReader(InputStreamReader(sock.getInputStream()))
                        try {
                            while (true) {
                                val line = reader.readLine() ?: break
                                val env = runCatching { json.decodeFromString<NetEnvelope>(line) }.getOrNull() ?: continue
                                handleServerEnvelope(peerEntry, env, hostInfo)
                            }
                        } catch (_: Exception) {
                        } finally {
                            hostedClients.remove(peerEntry)
                            runCatching { sock.close() }
                            broadcastLobbySnapshot(hostInfo)
                        }
                    }
                }
            } catch (ex: Exception) {
                _uiState.value = _uiState.value.copy(
                    isConnected = false,
                    statusNote = "Host error: ${ex.message ?: "Port busy"}"
                )
            }
        }
    }

    private fun handleServerEnvelope(peer: HostedClient, env: NetEnvelope, hostInfo: NetPlayerInfo) {
        when (env.type) {
            NetMsgType.HELLO -> {
                val info = runCatching { json.decodeFromString<NetPlayerInfo>(env.payload) }.getOrNull()
                if (info != null) {
                    peer.info = info.copy(playerId = peer.id)
                }
                broadcastLobbySnapshot(hostInfo)
            }
            NetMsgType.CHAT -> {
                val line = "${env.senderName}: ${env.payload}"
                appendChat(line)
                broadcastToHostedClients(env.copy(senderId = peer.id))
            }
            NetMsgType.TURN_COMMIT, NetMsgType.STATE_SYNC -> {
                val st = runCatching { json.decodeFromString<GameState>(env.payload) }.getOrNull()
                if (st != null) {
                    onRemoteGameStateReceived(st)
                    broadcastToHostedClients(env, excludeId = peer.id)
                }
            }
            else -> {}
        }
    }

    private fun broadcastLobbySnapshot(hostInfo: NetPlayerInfo) {
        val players = listOf(hostInfo) + hostedClients.map { it.info }
        val snap = NetLobbySnapshot(
            roomName = _uiState.value.roomName,
            players = players,
            hostIp = _uiState.value.hostIp,
            port = _uiState.value.port
        )
        _uiState.value = _uiState.value.copy(lobbyPlayers = players)
        broadcastToHostedClients(NetEnvelope(NetMsgType.LOBBY_STATE, payload = json.encodeToString(snap)))
    }

    private fun broadcastToHostedClients(env: NetEnvelope, excludeId: String? = null) {
        val raw = json.encodeToString(env)
        hostedClients.forEach { client ->
            if (client.id != excludeId) {
                runCatching {
                    synchronized(client.writer) {
                        client.writer.println(raw)
                        client.writer.flush()
                    }
                }
            }
        }
    }

    fun joinMatch(hostIp: String, port: Int, playerName: String, raceId: RaceId) {
        disconnect()
        val peerId = "cli_${UUID.randomUUID().toString().take(5)}"
        scope.launch {
            try {
                val sock = Socket(hostIp.trim(), port)
                clientSocket = sock
                val writer = PrintWriter(sock.getOutputStream(), true)
                clientWriter = writer

                val info = NetPlayerInfo(peerId, playerName.ifBlank { "Commander" }, raceId, ready = true, platform = "Android")
                val hello = NetEnvelope(NetMsgType.HELLO, senderId = peerId, senderName = info.name, payload = json.encodeToString(info))
                writer.println(json.encodeToString(hello))
                writer.flush()

                _uiState.value = MultiplayerUiState(
                    isConnected = true,
                    isHost = false,
                    hostIp = hostIp,
                    port = port,
                    localPeerId = peerId,
                    lobbyPlayers = listOf(info),
                    chatMessages = listOf("Connected to $hostIp:$port"),
                    statusNote = "Connected to $hostIp:$port"
                )

                val reader = BufferedReader(InputStreamReader(sock.getInputStream()))
                while (!sock.isClosed) {
                    val line = reader.readLine() ?: break
                    val env = runCatching { json.decodeFromString<NetEnvelope>(line) }.getOrNull() ?: continue
                    when (env.type) {
                        NetMsgType.LOBBY_STATE -> {
                            val snap = runCatching { json.decodeFromString<NetLobbySnapshot>(env.payload) }.getOrNull()
                            if (snap != null) {
                                _uiState.value = _uiState.value.copy(lobbyPlayers = snap.players)
                            }
                        }
                        NetMsgType.CHAT -> appendChat("${env.senderName}: ${env.payload}")
                        NetMsgType.START_CAMPAIGN, NetMsgType.STATE_SYNC, NetMsgType.TURN_COMMIT -> {
                            val st = runCatching { json.decodeFromString<GameState>(env.payload) }.getOrNull()
                            if (st != null) onRemoteGameStateReceived(st)
                        }
                        else -> {}
                    }
                }
            } catch (ex: Exception) {
                _uiState.value = _uiState.value.copy(
                    isConnected = false,
                    statusNote = "Join failed: ${ex.message ?: "Host unreachable"}"
                )
            }
        }
    }

    fun sendChat(senderName: String, message: String) {
        if (message.isBlank() || !_uiState.value.isConnected) return
        val env = NetEnvelope(NetMsgType.CHAT, senderId = _uiState.value.localPeerId, senderName = senderName, payload = message.trim())
        appendChat("$senderName: ${message.trim()}")
        sendEnvelope(env)
    }

    fun broadcastCampaignState(state: GameState, isStart: Boolean = false) {
        if (!_uiState.value.isConnected) return
        val env = NetEnvelope(
            type = if (isStart) NetMsgType.START_CAMPAIGN else NetMsgType.STATE_SYNC,
            senderId = _uiState.value.localPeerId,
            turn = state.turn,
            payload = json.encodeToString(state)
        )
        sendEnvelope(env)
    }

    private fun sendEnvelope(env: NetEnvelope) {
        scope.launch {
            if (_uiState.value.isHost) {
                broadcastToHostedClients(env)
            } else {
                clientWriter?.let { w ->
                    runCatching {
                        synchronized(w) {
                            w.println(json.encodeToString(env))
                            w.flush()
                        }
                    }
                }
            }
        }
    }

    private fun appendChat(msg: String) {
        val current = _uiState.value.chatMessages
        _uiState.value = _uiState.value.copy(chatMessages = (current + msg).takeLast(40))
    }

    fun disconnect() {
        hostedClients.clear()
        runCatching { serverSocket?.close() }
        runCatching { clientSocket?.close() }
        serverSocket = null
        clientSocket = null
        clientWriter = null
        _uiState.value = MultiplayerUiState()
    }
}
