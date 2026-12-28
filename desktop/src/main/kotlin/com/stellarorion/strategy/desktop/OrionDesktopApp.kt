package com.stellarorion.strategy.desktop

import com.stellarorion.strategy.data.GameData
import com.stellarorion.strategy.domain.engine.GameEngine
import com.stellarorion.strategy.domain.model.*
import com.stellarorion.strategy.network.DiscoveredHost
import com.stellarorion.strategy.network.DirectNet
import com.stellarorion.strategy.network.NetChecksum
import com.stellarorion.strategy.network.NetEnvelope
import com.stellarorion.strategy.network.NetLobbySnapshot
import com.stellarorion.strategy.network.NetMsgType
import com.stellarorion.strategy.network.NetPlayerInfo
import com.stellarorion.strategy.network.UdpGameAdvertiser
import com.stellarorion.strategy.network.UdpGameScanner
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.awt.*
import java.awt.event.MouseAdapter
import java.awt.event.MouseEvent
import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader
import java.io.PrintWriter
import java.net.ServerSocket
import java.net.Socket
import java.util.UUID
import java.util.concurrent.CopyOnWriteArrayList
import javax.swing.*
import kotlin.concurrent.thread
import kotlin.math.hypot

private val json = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
}

fun main() {
    SwingUtilities.invokeLater {
        OrionDesktopFrame().isVisible = true
    }
}

class OrionDesktopFrame : JFrame("Stellar Orion 4X — Cross-Platform Desktop Edition (Linux / Windows)") {
    private var gameState: GameState = GameEngine.createNewGame(RaceId.TERRAN, GameSettings())
    private var selectedSystemId: String? = gameState.systems.firstOrNull()?.id
    private val statusLabel = JLabel()
    private val infoArea = JTextArea(14, 30)
    private val mapPanel = StarmapCanvasPanel()
    private var remoteSocket: Socket? = null
    private var remoteWriter: PrintWriter? = null
    private var myEmpireId: String? = null
    private var hostServerSocket: ServerSocket? = null
    private val hostedClients = CopyOnWriteArrayList<Pair<String, PrintWriter>>()
    private val udpAdvertiser = UdpGameAdvertiser()
    private val udpScanner = UdpGameScanner()

    init {
        defaultCloseOperation = EXIT_ON_CLOSE
        setSize(1220, 780)
        setLocationRelativeTo(null)
        background = Color(3, 7, 18)
        layout = BorderLayout(8, 8)

        val topBar = JPanel(FlowLayout(FlowLayout.LEFT, 10, 8)).apply {
            background = Color(11, 15, 25)
            statusLabel.foreground = Color(6, 182, 212)
            statusLabel.font = Font("Monospaced", Font.BOLD, 14)

            val nextTurnBtn = JButton("Next Turn").apply {
                background = Color(6, 182, 212)
                foreground = Color.BLACK
                addActionListener {
                    if (myEmpireId != null && gameState.playerEmpireId != myEmpireId) {
                        JOptionPane.showMessageDialog(this@OrionDesktopFrame, "Not your seat — waiting for ${gameState.empires.firstOrNull { it.id == gameState.playerEmpireId }?.name ?: "the active commander"}.")
                        return@addActionListener
                    }
                    gameState = GameEngine.processNextTurn(gameState).nextState
                    syncRemoteState()
                    refreshUi()
                }
            }
            val newGameBtn = JButton("New Spiral Galaxy").apply {
                addActionListener {
                    gameState = GameEngine.createNewGame(RaceId.values().filter { it != RaceId.CUSTOM }.random(), GameSettings())
                    selectedSystemId = gameState.systems.firstOrNull()?.id
                    refreshUi()
                }
            }
            val exportBtn = JButton("Export Save JSON").apply {
                addActionListener {
                    val f = File(System.getProperty("user.home"), "stellar_orion_save.json")
                    f.writeText(json.encodeToString(gameState))
                    JOptionPane.showMessageDialog(this@OrionDesktopFrame, "Saved cross-platform JSON to:\n${f.absolutePath}")
                }
            }
            val importBtn = JButton("Import Save JSON").apply {
                addActionListener {
                    val f = File(System.getProperty("user.home"), "stellar_orion_save.json")
                    if (f.exists()) {
                        gameState = json.decodeFromString(f.readText())
                        selectedSystemId = gameState.systems.firstOrNull()?.id
                        refreshUi()
                    } else {
                        JOptionPane.showMessageDialog(this@OrionDesktopFrame, "Place stellar_orion_save.json in Home directory.")
                    }
                }
            }
            val connectLanBtn = JButton("Join LAN Host").apply {
                addActionListener {
                    val ip = JOptionPane.showInputDialog(this@OrionDesktopFrame, "Host IP (Android / Desktop):", "127.0.0.1")
                    if (!ip.isNullOrBlank()) connectToLanHost(ip.trim(), 49490)
                }
            }
            val hostLanBtn = JButton("Host LAN Room").apply {
                background = Color(16, 185, 129)
                foreground = Color.BLACK
                addActionListener { hostLanRoom() }
            }
            val scanBtn = JButton("Scan Nearby Rooms").apply {
                addActionListener { scanNearbyRooms() }
            }

            add(statusLabel)
            add(nextTurnBtn)
            add(newGameBtn)
            add(exportBtn)
            add(importBtn)
            add(hostLanBtn)
            add(scanBtn)
            add(connectLanBtn)
        }

        infoArea.apply {
            background = Color(11, 15, 25)
            foreground = Color(248, 250, 252)
            font = Font("Monospaced", Font.PLAIN, 12)
            isEditable = false
            lineWrap = true
            wrapStyleWord = true
        }

        add(topBar, BorderLayout.NORTH)
        add(mapPanel, BorderLayout.CENTER)
        add(JScrollPane(infoArea), BorderLayout.EAST)
        refreshUi()
    }

    /** Host a direct LAN room: TCP session server + UDP/NSD-style discovery broadcast. */
    private fun hostLanRoom() {
        if (hostServerSocket != null) {
            JOptionPane.showMessageDialog(this, "Already hosting.")
            return
        }
        // Two human seats: seat 1 = desktop host, seat 2 = first network joiner.
        gameState = GameEngine.createNewGame(
            RaceId.TERRAN,
            GameSettings(humanPlayerCount = 2)
        )
        selectedSystemId = gameState.systems.firstOrNull()?.id
        myEmpireId = gameState.empires.filter { it.isPlayer }.firstOrNull()?.id
        refreshUi()

        thread(isDaemon = true, name = "orion-tcp-host") {
            runCatching {
                val server = ServerSocket(DirectNet.DEFAULT_SESSION_PORT)
                hostServerSocket = server
                udpAdvertiser.start("Orion Desktop", DirectNet.DEFAULT_SESSION_PORT)
                SwingUtilities.invokeLater {
                    refreshUi()
                }
                while (!server.isClosed) {
                    val sock = server.accept()
                    val writer = PrintWriter(sock.getOutputStream(), true)
                    val clientId = "peer_${UUID.randomUUID().toString().take(5)}"
                    hostedClients.add(clientId to writer)
                    thread(isDaemon = true) {
                        val reader = BufferedReader(InputStreamReader(sock.getInputStream()))
                        try {
                            while (true) {
                                val line = reader.readLine() ?: break
                                val env = runCatching { json.decodeFromString<NetEnvelope>(line) }.getOrNull() ?: continue
                                handleHostedEnvelope(clientId, env, writer)
                            }
                        } catch (_: Exception) {
                        } finally {
                            hostedClients.removeAll { it.first == clientId }
                            runCatching { sock.close() }
                        }
                    }
                }
            }.onFailure { ex ->
                SwingUtilities.invokeLater { JOptionPane.showMessageDialog(this, "Host error: ${ex.message}") }
            }
        }
    }

    private fun handleHostedEnvelope(clientId: String, env: NetEnvelope, writer: PrintWriter) {
        when (env.type) {
            NetMsgType.HELLO -> {
                // Hand the second human seat to the joiner and ship the campaign state.
                val secondSeat = gameState.empires.filter { it.isPlayer }.getOrNull(1)?.id
                val payload = json.encodeToString(gameState)
                synchronized(writer) {
                    writer.println(
                        json.encodeToString(
                            NetEnvelope(
                                NetMsgType.START_CAMPAIGN,
                                senderId = "host",
                                assignedEmpireId = secondSeat ?: "",
                                turn = gameState.turn,
                                payload = payload,
                                checksum = NetChecksum.of(payload)
                            )
                        )
                    )
                }
            }
            NetMsgType.TURN_COMMIT, NetMsgType.STATE_SYNC -> {
                if (env.checksum.isNotBlank() && NetChecksum.of(env.payload) != env.checksum) return
                val incoming = runCatching { json.decodeFromString<GameState>(env.payload) }.getOrNull() ?: return
                SwingUtilities.invokeLater {
                    gameState = incoming
                    refreshUi()
                }
                broadcastToClients(env.copy(senderId = clientId), exclude = clientId)
            }
            NetMsgType.RESYNC_REQUEST -> {
                val secondSeat = gameState.empires.filter { it.isPlayer }.getOrNull(1)?.id
                val payload = json.encodeToString(gameState)
                synchronized(writer) {
                    writer.println(
                        json.encodeToString(
                            NetEnvelope(
                                NetMsgType.STATE_SYNC,
                                senderId = "host",
                                assignedEmpireId = secondSeat ?: "",
                                turn = gameState.turn,
                                payload = payload,
                                checksum = NetChecksum.of(payload)
                            )
                        )
                    )
                }
            }
            NetMsgType.CHAT -> broadcastToClients(env.copy(senderId = clientId))
            else -> {}
        }
    }

    private fun broadcastToClients(env: NetEnvelope, exclude: String? = null) {
        val raw = json.encodeToString(env)
        hostedClients.forEach { (id, writer) ->
            if (id != exclude) {
                runCatching {
                    synchronized(writer) {
                        writer.println(raw)
                        writer.flush()
                    }
                }
            }
        }
    }

    /** Scan the LAN for Orion rooms (Android or desktop hosts) via UDP broadcast. */
    private fun scanNearbyRooms() {
        val found = mutableListOf<DiscoveredHost>()
        udpScanner.start(
            onFound = { host -> synchronized(found) { if (found.none { it.hostIp == host.hostIp && it.port == host.port }) found.add(host) } }
        )
        Thread.sleep(5000)
        udpScanner.stop()
        val list: List<DiscoveredHost> = synchronized(found) { found.toList() }
        if (list.isEmpty()) {
            JOptionPane.showMessageDialog(this, "No Orion rooms found on the local network.\nMake sure the host device is in the same WLAN and its room is open.")
            return
        }
        val selection = JOptionPane.showInputDialog(
            this,
            "Found Orion rooms:",
            "Join Direct Room",
            JOptionPane.PLAIN_MESSAGE,
            null,
            list.map { "${it.serviceName} — ${it.hostIp}:${it.port}" }.toTypedArray(),
            list[0]
        ) as? String ?: return
        val chosen = list.firstOrNull { "${it.serviceName} — ${it.hostIp}:${it.port}" == selection } ?: return
        connectToLanHost(chosen.hostIp, chosen.port)
    }

    private fun connectToLanHost(ip: String, port: Int) {
        thread(isDaemon = true, name = "orion-lan-client") {
            try {
                val sock = Socket(ip, port)
                remoteSocket = sock
                remoteWriter = PrintWriter(sock.getOutputStream(), true)
                val info = NetPlayerInfo("desktop_${UUID.randomUUID().toString().take(4)}", "Desktop Commander", RaceId.TERRAN, true, System.getProperty("os.name"))
                remoteWriter?.println(json.encodeToString(NetEnvelope(NetMsgType.HELLO, payload = json.encodeToString(info))))
                val reader = BufferedReader(InputStreamReader(sock.getInputStream()))
                while (true) {
                    val line = reader.readLine() ?: break
                    val env = runCatching { json.decodeFromString<NetEnvelope>(line) }.getOrNull() ?: continue
                    if (env.protocolVersion != com.stellarorion.strategy.network.MP_PROTOCOL_VERSION) continue
                    when (env.type) {
                        NetMsgType.START_CAMPAIGN, NetMsgType.STATE_SYNC, NetMsgType.TURN_COMMIT -> {
                            if (env.checksum.isNotBlank() && NetChecksum.of(env.payload) != env.checksum) continue
                            val incoming = runCatching { json.decodeFromString<GameState>(env.payload) }.getOrNull() ?: continue
                            SwingUtilities.invokeLater {
                                // Claim the seat assigned by the host (network hotseat).
                                // Without an explicit hint (e.g. Android host), the second
                                // human empire is the network guest seat by convention.
                                val seat = env.assignedEmpireId.ifBlank {
                                    incoming.empires.filter { it.isPlayer }.getOrNull(1)?.id ?: ""
                                }
                                if (seat.isNotBlank()) {
                                    myEmpireId = seat
                                    gameState = incoming.copy(playerEmpireId = seat, awaitingHotseatHandoff = false)
                                } else {
                                    gameState = incoming
                                }
                                refreshUi()
                            }
                        }
                        NetMsgType.LOBBY_STATE, NetMsgType.CHAT -> { /* informational */ }
                        else -> {}
                    }
                }
            } catch (ex: Exception) {
                SwingUtilities.invokeLater {
                    JOptionPane.showMessageDialog(this, "Connection error: ${ex.message}")
                }
            }
        }
    }

    private fun syncRemoteState() {
        val w = remoteWriter ?: return
        val payload = json.encodeToString(gameState)
        val type = if (myEmpireId != null && gameState.playerEmpireId == myEmpireId) NetMsgType.TURN_COMMIT else NetMsgType.STATE_SYNC
        thread(isDaemon = true) {
            w.println(
                json.encodeToString(
                    NetEnvelope(
                        type,
                        senderId = myEmpireId ?: "local",
                        turn = gameState.turn,
                        payload = payload,
                        checksum = NetChecksum.of(payload)
                    )
                )
            )
        }
    }

    private fun refreshUi() {
        val player = gameState.empires.firstOrNull { it.id == gameState.playerEmpireId }
        val hostingNote = if (hostServerSocket != null) "  |  HOSTING ${DirectNet.localIpv4()}:${DirectNet.DEFAULT_SESSION_PORT} (${hostedClients.size} peers)" else ""
        statusLabel.text = "TURN ${gameState.turn}  |  ${player?.name ?: "Empire"}  |  ${player?.bc ?: 0} BC  |  ${player?.alloys ?: 0} Alloys  |  OS: ${System.getProperty("os.name")}$hostingNote"
        val sys = gameState.systems.firstOrNull { it.id == selectedSystemId }
        infoArea.text = buildString {
            appendLine("=== SECTOR INSPECTOR ===")
            if (sys != null) {
                appendLine("System: ${sys.name} [${sys.spectralClass}]")
                if (sys.isOrion) appendLine("** ANCIENT ORION SECTOR **")
                if (sys.anomaly != null) appendLine("Anomaly: ${sys.anomaly?.title}")
                appendLine()
                sys.planets.forEach { p ->
                    appendLine("* ${p.name} (${p.type}, ${p.mineralRichness})")
                    appendLine("  Pop: ${p.pops.size}/${p.maxPopulation}  Owner: ${p.owner ?: "Unclaimed"}")
                    p.landmark?.let { appendLine("  Landmark: $it") }
                }
            }
            appendLine("\n=== TURN SUMMARY ===")
            gameState.lastTurnSummary.forEach { appendLine("- $it") }
        }
        mapPanel.repaint()
    }

    inner class StarmapCanvasPanel : JPanel() {
        init {
            background = Color(3, 7, 18)
            addMouseListener(object : MouseAdapter() {
                override fun mouseClicked(e: MouseEvent) {
                    val best = gameState.systems.minByOrNull { sys ->
                        hypot((sys.x * width - e.x).toDouble(), (sys.y * height - e.y).toDouble())
                    }
                    if (best != null) {
                        selectedSystemId = best.id
                        refreshUi()
                    }
                }
            })
        }

        override fun paintComponent(g: Graphics) {
            super.paintComponent(g)
            val g2 = g as Graphics2D
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)

            val systems = gameState.systems
            g2.color = Color(6, 182, 212, 55)
            for (i in systems.indices) {
                for (j in i + 1 until systems.size) {
                    val a = systems[i]
                    val b = systems[j]
                    if (hypot(a.x - b.x, a.y - b.y) < 0.25f) {
                        g2.drawLine((a.x * width).toInt(), (a.y * height).toInt(), (b.x * width).toInt(), (b.y * height).toInt())
                    }
                }
            }

            systems.forEach { sys ->
                val sx = (sys.x * width).toInt()
                val sy = (sys.y * height).toInt()
                val owner = sys.planets.firstOrNull { it.owner != null }?.owner

                // Wormhole link: violet dashed connection between paired systems.
                sys.wormholeTargetId?.let { targetId ->
                    val other = systems.firstOrNull { it.id == targetId }
                    if (other != null) {
                        val prevStroke = g2.stroke
                        g2.color = Color(139, 92, 246, 130)
                        g2.stroke = java.awt.BasicStroke(
                            1.4f, java.awt.BasicStroke.CAP_BUTT, java.awt.BasicStroke.JOIN_MITER,
                            10f, floatArrayOf(6f, 6f), 0f
                        )
                        g2.drawLine(sx, sy, (other.x * width).toInt(), (other.y * height).toInt())
                        g2.stroke = prevStroke
                    }
                }

                // Guardian marker: crimson diamond above guarded systems.
                val liveGuardian = sys.guardian?.takeIf { !it.defeated }
                if (liveGuardian != null) {
                    val gy2 = sy - 16
                    g2.color = Color(239, 68, 68)
                    g2.fillPolygon(intArrayOf(sx, sx + 5, sx, sx - 5), intArrayOf(gy2 - 6, gy2, gy2 + 6, gy2), 4)
                    g2.color = Color.WHITE
                    g2.drawString("G", sx - 3, gy2 + 3)
                }
                val empHex = gameState.empires.firstOrNull { it.id == owner }?.colorHex
                g2.color = if (empHex != null) Color(empHex.toInt(), true) else Color(148, 163, 184)
                if (sys.id == selectedSystemId) {
                    g2.drawOval(sx - 14, sy - 14, 28, 28)
                }
                g2.fillOval(sx - 6, sy - 6, 12, 12)
                g2.color = Color.WHITE
                g2.drawString(sys.name, sx - 16, sy + 20)
            }
        }
    }
}
