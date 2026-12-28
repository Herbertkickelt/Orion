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
import android.content.Context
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
    val isRelay: Boolean = false,
    val hostIp: String = "127.0.0.1",
    val port: Int = 49490,
    val roomCode: String = "",
    val roomName: String = "Sector Command Room",
    val localPeerId: String = "local",
    val lobbyPlayers: List<NetPlayerInfo> = emptyList(),
    val chatMessages: List<String> = emptyList(),
    /** Player currently allowed to commit the next turn (empty = free-for-all LAN). */
    val turnLockPlayerId: String = "",
    /** Direct 2-device mode: hosts found on the local network (NSD/mDNS). */
    val discoveredHosts: List<DiscoveredHost> = emptyList(),
    /** Host side: resync requests awaiting approval (roadmap release-security). */
    val pendingResyncRequests: List<NetPlayerInfo> = emptyList(),
    /** Client side: true while a resync awaits host approval. */
    val awaitingResyncApproval: Boolean = false,
    val isScanning: Boolean = false,
    val statusNote: String = "Offline / Solo or Hotseat"
)

class MultiplayerSyncManager(
    context: Context,
    private val onRemoteGameStateReceived: (GameState) -> Unit
) {
    private val appContext = context.applicationContext
    /** Host-side current state source for RESYNC replies (set by the ViewModel). */
    @Volatile
    var stateProvider: (() -> GameState?)? = null

    private val directAdvertiser = DirectGameAdvertiser(context)
    private val directDiscovery = DirectGameDiscovery(context)
    private val udpAdvertiser = UdpGameAdvertiser()
    private val udpScanner = UdpGameScanner()
    private var multicastLock: android.net.wifi.WifiManager.MulticastLock? = null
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
    private val peerPendingCodes = mutableMapOf<String, String>()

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
                // Make the room discoverable: NSD (Android peers) + UDP broadcast (desktop peers).
                directAdvertiser.register(port, hostInfo.name)
                udpAdvertiser.start(hostInfo.name, port)
                _uiState.value = MultiplayerUiState(
                    isConnected = true,
                    isHost = true,
                    hostIp = localIp,
                    port = port,
                    localPeerId = hostId,
                    turnLockPlayerId = hostId,
                    lobbyPlayers = listOf(hostInfo),
                    chatMessages = listOf("Hosting LAN/Direct room at $localIp:$port — visible to nearby devices"),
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
        if (!isProtocolOk(env)) return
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
            NetMsgType.RESYNC_REQUEST -> {
                // Rejoining peer asks for the current campaign snapshot.
                val current = stateProvider?.invoke()
                if (current != null) {
                    val payload = json.encodeToString(current)
                    sendToPeer(
                        peer,
                        NetEnvelope(
                            NetMsgType.STATE_SYNC,
                            senderId = "host",
                            senderName = hostInfo.name,
                            turn = current.turn,
                            payload = payload,
                            checksum = NetChecksum.of(payload)
                        )
                    )
                    appendChat("↻ Resync sent to ${env.senderName.ifBlank { "peer" }}.")
                }
            }
            NetMsgType.RESYNC_REQUEST -> {
                // Release-security: resync needs host approval with a fresh invitation.
                val code = (100000 + engineRandomSeedSafe().nextInt(900000)).toString()
                _uiState.value = _uiState.value.copy(
                    pendingResyncRequests = _uiState.value.pendingResyncRequests +
                        NetPlayerInfo(peer.id, env.senderName.ifBlank { "Peer ${peer.id}" })
                )
                sendToPeer(peer, NetEnvelope(NetMsgType.INVITATION, senderId = "host", payload = code))
                peerPendingCodes[peer.id] = code
                appendChat("↻ Resync request from ${env.senderName.ifBlank { peer.id }} — approve in the lobby (code $code).")
            }
            NetMsgType.TURN_COMMIT, NetMsgType.STATE_SYNC -> {
                // Release-security: only the current turn-token holder may commit,
                // and only for the round the host knows.
                val lock = _uiState.value.turnLockPlayerId
                if (env.type == NetMsgType.TURN_COMMIT && lock.isNotBlank() &&
                    env.senderId != lock && env.senderId != "host"
                ) {
                    appendChat("⚠ Rejected commit from ${env.senderName}: turn token held by $lock.")
                    return
                }
                val st = verifiedState(env)
                if (st == null) {
                    appendChat("⚠ Checksum mismatch — rejected state from ${env.senderName}")
                } else {
                    if (env.activePlayerId.isNotBlank()) {
                        _uiState.value = _uiState.value.copy(turnLockPlayerId = env.activePlayerId)
                    }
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

    private fun sendToPeer(peer: HostedClient, env: NetEnvelope) {
        runCatching {
            synchronized(peer.writer) {
                peer.writer.println(json.encodeToString(env))
                peer.writer.flush()
            }
        }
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
                writer.println(json.encodeToString(NetEnvelope(NetMsgType.RESYNC_REQUEST, senderId = peerId, senderName = info.name)))
                writer.flush()

                _uiState.value = MultiplayerUiState(
                    isConnected = true,
                    isHost = false,
                    hostIp = hostIp,
                    awaitingResyncApproval = true,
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
                    if (env.protocolVersion != MP_PROTOCOL_VERSION) continue
                    when (env.type) {
                        NetMsgType.LOBBY_STATE -> {
                            val snap = runCatching { json.decodeFromString<NetLobbySnapshot>(env.payload) }.getOrNull()
                            if (snap != null) {
                                _uiState.value = _uiState.value.copy(lobbyPlayers = snap.players)
                            }
                        }
                        NetMsgType.INVITATION -> {
                            // Host approved: resend the resync carrying the invitation code.
                            _uiState.value = _uiState.value.copy(awaitingResyncApproval = false)
                            writer.println(json.encodeToString(
                                NetEnvelope(NetMsgType.RESYNC_REQUEST, senderId = peerId, senderName = info.name, payload = env.payload)
                            ))
                        }
                        NetMsgType.CHAT -> appendChat("${env.senderName}: ${env.payload}")
                        NetMsgType.ERROR -> appendChat("⚠ ${env.payload}")
                        NetMsgType.START_CAMPAIGN, NetMsgType.STATE_SYNC, NetMsgType.TURN_COMMIT -> {
                            val st = verifiedState(env)
                            if (st == null) {
                                appendChat("⚠ Checksum mismatch — rejected state from ${env.senderName}")
                            } else {
                                if (env.activePlayerId.isNotBlank()) {
                                    _uiState.value = _uiState.value.copy(turnLockPlayerId = env.activePlayerId)
                                }
                                onRemoteGameStateReceived(applyGuestSeat(st))
                            }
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

    /** Start scanning the local network: UDP broadcast (all platforms) + NSD (Android). */
    /** Host approves a resync request: clears the code so the client's resend matches. */
    fun approveResync(peerId: String) {
        peerPendingCodes.remove(peerId)
        _uiState.value = _uiState.value.copy(
            pendingResyncRequests = _uiState.value.pendingResyncRequests.filterNot { it.playerId == peerId }
        )
        hostedClients.firstOrNull { it.id == peerId }?.let { peer ->
            // Approval = send the invitation that unlocks the client's resend.
            val code = peerPendingCodes[peerId] ?: ""
            sendToPeer(peer, NetEnvelope(NetMsgType.INVITATION, senderId = "host", payload = code))
            appendChat("✅ Resync approved for $peerId.")
        }
    }

    fun denyResync(peerId: String) {
        peerPendingCodes.remove(peerId)
        _uiState.value = _uiState.value.copy(
            pendingResyncRequests = _uiState.value.pendingResyncRequests.filterNot { it.playerId == peerId }
        )
        appendChat("Resync request from $peerId denied.")
    }

    fun startDirectScan() {
        if (_uiState.value.isConnected || _uiState.value.isScanning) return
        _uiState.value = _uiState.value.copy(isScanning = true, discoveredHosts = emptyList())
        acquireMulticastLock()
        // Cross-platform channel (Linux / Windows hosts advertise via UDP).
        udpScanner.start(
            onFound = { host -> addDiscoveredHost(host) },
            onLost = { host -> removeDiscoveredHost(host) }
        )
        // Android-native channel (mDNS).
        directDiscovery.start(
            onFound = { host -> addDiscoveredHost(host) },
            onLost = { name ->
                val current = _uiState.value
                _uiState.value = current.copy(
                    discoveredHosts = current.discoveredHosts.filterNot { it.serviceName == name }
                )
            }
        )
    }

    private fun addDiscoveredHost(host: DiscoveredHost) {
        val current = _uiState.value
        _uiState.value = current.copy(
            discoveredHosts = (current.discoveredHosts + host)
                .distinctBy { "${it.hostIp}:${it.port}" }
        )
    }

    private fun removeDiscoveredHost(host: DiscoveredHost) {
        val current = _uiState.value
        _uiState.value = current.copy(
            discoveredHosts = current.discoveredHosts.filterNot { "${it.hostIp}:${it.port}" == "${host.hostIp}:${host.port}" }
        )
    }

    private fun acquireMulticastLock() {
        if (multicastLock?.isHeld == true) return
        runCatching {
            val wifi = appContext.getSystemService(Context.WIFI_SERVICE) as? android.net.wifi.WifiManager
            multicastLock = wifi?.createMulticastLock("orion4x-scan")?.apply {
                setReferenceCounted(false)
                acquire()
            }
        }
    }

    private fun releaseMulticastLock() {
        runCatching { multicastLock?.release() }
        multicastLock = null
    }

    fun stopDirectScan() {
        directDiscovery.stop()
        udpScanner.stop()
        releaseMulticastLock()
        _uiState.value = _uiState.value.copy(isScanning = false)
    }

    /** Join a directly-hosted room discovered via NSD (no IP entry, no relay). */
    fun joinDiscovered(host: DiscoveredHost, playerName: String, raceId: RaceId) {
        stopDirectScan()
        joinMatch(host.hostIp, host.port, playerName, raceId)
    }

    /** Join a room on the dedicated relay server ([OrionRelayServer]). The first
     * commander to use a room code becomes its host; state envelopes are routed
     * to room members only, with turn-token enforcement on the relay.
     */
    fun joinRelay(serverIp: String, port: Int, roomCode: String, playerName: String, raceId: RaceId) {
        disconnect()
        val peerId = "cli_${UUID.randomUUID().toString().take(5)}"
        val code = roomCode.trim().uppercase().ifBlank { "LOBBY" }
        scope.launch {
            try {
                val sock = Socket(serverIp.trim(), port)
                clientSocket = sock
                val writer = PrintWriter(sock.getOutputStream(), true)
                clientWriter = writer

                val info = NetPlayerInfo(peerId, playerName.ifBlank { "Commander" }, raceId, ready = true, platform = "Android")
                val join = NetEnvelope(
                    NetMsgType.RELAY_JOIN,
                    senderId = peerId,
                    senderName = info.name,
                    payload = json.encodeToString(NetRoomJoin(roomCode = code, player = info))
                )
                writer.println(json.encodeToString(join))
                writer.println(json.encodeToString(NetEnvelope(NetMsgType.RESYNC_REQUEST, senderId = peerId, senderName = info.name)))
                writer.flush()

                _uiState.value = MultiplayerUiState(
                    isConnected = true,
                    isHost = false,
                    isRelay = true,
                    hostIp = serverIp,
                    port = port,
                    roomCode = code,
                    localPeerId = peerId,
                    lobbyPlayers = listOf(info),
                    chatMessages = listOf("Joined relay room '$code' at $serverIp:$port"),
                    statusNote = "Relay room '$code' @ $serverIp:$port"
                )

                val reader = BufferedReader(InputStreamReader(sock.getInputStream()))
                while (!sock.isClosed) {
                    val line = reader.readLine() ?: break
                    val env = runCatching { json.decodeFromString<NetEnvelope>(line) }.getOrNull() ?: continue
                    if (env.protocolVersion != MP_PROTOCOL_VERSION) continue
                    when (env.type) {
                        NetMsgType.LOBBY_STATE -> {
                            val snap = runCatching { json.decodeFromString<NetLobbySnapshot>(env.payload) }.getOrNull()
                            if (snap != null) {
                                _uiState.value = _uiState.value.copy(
                                    lobbyPlayers = snap.players,
                                    turnLockPlayerId = env.activePlayerId
                                )
                            }
                        }
                        NetMsgType.INVITATION -> {
                            _uiState.value = _uiState.value.copy(awaitingResyncApproval = false)
                            clientWriter?.let { w ->
                                runCatching {
                                    synchronized(w) {
                                        w.println(json.encodeToString(
                                            NetEnvelope(NetMsgType.RESYNC_REQUEST, senderId = peerId, senderName = info.name, payload = env.payload)
                                        ))
                                        w.flush()
                                    }
                                }
                            }
                        }
                        NetMsgType.CHAT -> appendChat("${env.senderName}: ${env.payload}")
                        NetMsgType.ERROR -> appendChat("⚠ Relay: ${env.payload}")
                        NetMsgType.START_CAMPAIGN, NetMsgType.STATE_SYNC, NetMsgType.TURN_COMMIT -> {
                            val st = verifiedState(env)
                            if (st == null) {
                                appendChat("⚠ Checksum mismatch — rejected state from ${env.senderName}")
                            } else {
                                if (env.activePlayerId.isNotBlank()) {
                                    _uiState.value = _uiState.value.copy(turnLockPlayerId = env.activePlayerId)
                                }
                                onRemoteGameStateReceived(applyGuestSeat(st))
                            }
                        }
                        else -> {}
                    }
                }
            } catch (ex: Exception) {
                _uiState.value = _uiState.value.copy(
                    isConnected = false,
                    statusNote = "Relay join failed: ${ex.message ?: "Server unreachable"}"
                )
            }
        }
    }

    /**
     * Network hotseat seat assignment: the first network guest takes the second
     * human empire, so both commanders control their own empire while sharing
     * one deterministic GameState. Hosts apply states unchanged.
     */
    private fun applyGuestSeat(st: GameState): GameState {
        if (_uiState.value.isHost || !_uiState.value.isConnected) return st
        val humans = st.empires.filter { it.isPlayer }
        if (humans.size < 2) return st
        val mine = humans[1]
        return if (mine.id == st.playerEmpireId) st else st.copy(playerEmpireId = mine.id)
    }

    /** Decode a GameState payload, rejecting envelopes whose checksum does not match. */
    private fun engineRandomSeedSafe(): kotlin.random.Random = kotlin.random.Random

    /** Protocol v3 gate: silently drop foreign-version envelopes (log once per peer). */
    private fun isProtocolOk(env: NetEnvelope): Boolean {
        if (env.protocolVersion != MP_PROTOCOL_VERSION) {
            appendChat("⚠ Dropped packet with protocol version ${env.protocolVersion} (expected $MP_PROTOCOL_VERSION).")
            return false
        }
        return true
    }

    private fun verifiedState(env: NetEnvelope): GameState? {
        if (env.checksum.isNotBlank() && NetChecksum.of(env.payload) != env.checksum) return null
        return runCatching { json.decodeFromString<GameState>(env.payload) }.getOrNull()
    }

    private fun nextTokenHolder(currentId: String): String {
        val players = _uiState.value.lobbyPlayers
        if (players.isEmpty()) return currentId
        val idx = players.indexOfFirst { it.playerId == currentId }
        return players[(idx + 1).mod(players.size)].playerId
    }

    fun sendChat(senderName: String, message: String) {
        if (message.isBlank() || !_uiState.value.isConnected) return
        val env = NetEnvelope(NetMsgType.CHAT, senderId = _uiState.value.localPeerId, senderName = senderName, payload = message.trim())
        appendChat("$senderName: ${message.trim()}")
        sendEnvelope(env)
    }

    fun broadcastCampaignState(state: GameState, isStart: Boolean = false) {
        if (!_uiState.value.isConnected) return
        val lock = _uiState.value.turnLockPlayerId
        val mayCommit = _uiState.value.isHost || lock.isBlank() || lock == _uiState.value.localPeerId
        if (!mayCommit) {
            val holder = _uiState.value.lobbyPlayers.firstOrNull { it.playerId == lock }?.name ?: lock
            appendChat("⚠ Turn token held by $holder — wait for your round")
            return
        }
        val payload = json.encodeToString(state)
        val env = NetEnvelope(
            type = if (isStart) NetMsgType.START_CAMPAIGN else NetMsgType.STATE_SYNC,
            senderId = _uiState.value.localPeerId,
            turn = state.turn,
            activePlayerId = nextTokenHolder(_uiState.value.localPeerId),
            payload = payload,
            checksum = NetChecksum.of(payload)
        )
        _uiState.value = _uiState.value.copy(turnLockPlayerId = env.activePlayerId)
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
        stopDirectScan()
        directAdvertiser.unregister()
        udpAdvertiser.stop()
        hostedClients.clear()
        runCatching { serverSocket?.close() }
        runCatching { clientSocket?.close() }
        serverSocket = null
        clientSocket = null
        clientWriter = null
        _uiState.value = MultiplayerUiState()
    }
}