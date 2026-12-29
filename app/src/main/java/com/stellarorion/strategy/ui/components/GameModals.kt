package com.stellarorion.strategy.ui.components

import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.os.PersistableBundle
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.RotateLeft
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.stellarorion.strategy.data.GameData
import com.stellarorion.strategy.data.local.AchievementEntity
import com.stellarorion.strategy.data.local.EventLogEntity
import com.stellarorion.strategy.data.local.SaveSlotEntity
import com.stellarorion.strategy.domain.model.*
import com.stellarorion.strategy.domain.view.*
import com.stellarorion.strategy.network.*
import com.stellarorion.strategy.ui.LocalAppLanguage
import com.stellarorion.strategy.ui.localizedLabel
import com.stellarorion.strategy.ui.localizedEffectSummary
import com.stellarorion.strategy.ui.LocalAppStrings
import com.stellarorion.strategy.ui.localizedCons
import com.stellarorion.strategy.ui.localizedName
import com.stellarorion.strategy.ui.localizedDescription
import com.stellarorion.strategy.ui.localizedPros
import com.stellarorion.strategy.ui.techDescription
import com.stellarorion.strategy.ui.techName
import com.stellarorion.strategy.ui.localizedTitle
import com.stellarorion.strategy.ui.theme.LocalHudAccent
import com.stellarorion.strategy.ui.theme.MonoNumericStyle
import com.stellarorion.strategy.ui.theme.OrionColors
import com.stellarorion.strategy.ui.theme.portraitResForRace
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

private fun copySensitiveText(context: Context, label: String, text: String) {
    val clip = ClipData.newPlainText(label, text)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        clip.description.extras = PersistableBundle().apply {
            putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true)
        }
    }
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    clipboard.setPrimaryClip(clip)
}

@Composable
fun MultiplayerDialog(
    mpState: MultiplayerUiState,
    tableOpen: Boolean,
    tableScreen: TableScreen?,
    applications: List<TableApplication>,
    chatMessages: List<TableChat>,
    invitations: Map<GuestSeat, String>,
    defaultPlayerName: String,
    defaultRace: RaceId,
    defaultDirectAddress: String,
    onHostDirect: (String, String, RaceId, String, String, Int) -> Unit,
    onHostRelay: (String, String, RaceId, String, Int, String, String) -> Unit,
    onJoin: (String, String, RaceId) -> Unit,
    onGenerateInvitation: (GuestSeat) -> Unit,
    onDecide: (TableApplication, Decision) -> Unit,
    onScanStart: () -> Unit,
    onScanStop: () -> Unit,
    onSendChat: (String) -> Unit,
    onDisconnect: () -> Unit,
    onDismiss: () -> Unit
) {
    val accent = LocalHudAccent.current
    val str = LocalAppStrings.current
    val context = LocalContext.current
    var nameInput by remember { mutableStateOf(defaultPlayerName.ifBlank { "Commander" }) }
    var labelInput by remember { mutableStateOf("Orion Table") }
    var bindInput by remember { mutableStateOf(defaultDirectAddress) }
    var advertisedInput by remember { mutableStateOf(defaultDirectAddress) }
    var relayInput by remember { mutableStateOf("") }
    var portInput by remember { mutableStateOf("49490") }
    var pinInput by remember { mutableStateOf("") }
    var creatorCredentialInput by remember { mutableStateOf("") }
    var invitationInput by remember { mutableStateOf("") }
    var chatInput by remember { mutableStateOf("") }
    var race by remember { mutableStateOf(if (defaultRace == RaceId.CUSTOM) RaceId.TERRAN else defaultRace) }
    val races = remember { RaceId.entries.filter { it != RaceId.CUSTOM } }

    LaunchedEffect(tableOpen) {
        if (tableOpen) {
            creatorCredentialInput = ""
            invitationInput = ""
            onScanStop()
        } else {
            onScanStart()
        }
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.fillMaxWidth(0.94f).fillMaxHeight(0.9f),
            color = OrionColors.PanelSlate,
            border = BorderStroke(1.5.dp, accent),
            shape = RoundedCornerShape(14.dp)
        ) {
            LazyColumn(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.Hub, contentDescription = null, tint = accent)
                            Text(str.mpTitle, style = MaterialTheme.typography.titleMedium, color = accent)
                        }
                        IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Default.Close, contentDescription = str.close)
                        }
                    }
                    Text(str.mpSubtitle, style = MaterialTheme.typography.labelMedium, color = OrionColors.TextSecondary)
                }

                item {
                    Surface(color = OrionColors.SurfaceElevated, shape = RoundedCornerShape(10.dp), border = BorderStroke(1.dp, OrionColors.BorderSubtle)) {
                        Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                "${str.status}: ${mpState.statusNote}",
                                color = if (mpState.isConnected) OrionColors.EmeraldSuccess else OrionColors.AmberGold,
                                fontWeight = FontWeight.Bold
                            )
                            if (!tableOpen) {
                                OutlinedTextField(value = nameInput, onValueChange = { nameInput = it }, label = { Text(str.commanderName) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(value = labelInput, onValueChange = { labelInput = it }, label = { Text(str.tableLabel) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                TextButton(onClick = { race = races[(races.indexOf(race) + 1) % races.size] }) {
                                    Text("Race preference: ${race.name}", color = accent)
                                }

                                Text(str.nearbyDevices, style = MaterialTheme.typography.labelMedium, color = accent)
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(if (mpState.isScanning) str.scanningNearby else str.scanHint, style = MaterialTheme.typography.labelSmall, color = OrionColors.TextSecondary, modifier = Modifier.weight(1f))
                                    TextButton(onClick = { if (mpState.isScanning) onScanStop() else onScanStart() }) {
                                        Text(if (mpState.isScanning) str.scanStop else str.scanAgain, color = accent)
                                    }
                                }
                                mpState.discoveredHosts.forEach { host ->
                                    Surface(color = OrionColors.SpaceBlack, shape = RoundedCornerShape(8.dp)) {
                                        Row(modifier = Modifier.fillMaxWidth().padding(10.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text(host.serviceName, fontWeight = FontWeight.SemiBold, color = OrionColors.TextPrimary)
                                            Text("${host.hostIp}:${host.port}", style = MonoNumericStyle.copy(fontSize = 11.sp), color = OrionColors.TextSecondary)
                                        }
                                    }
                                }

                                Text("DIRECT HOST", style = MaterialTheme.typography.labelMedium, color = OrionColors.EmeraldSuccess)
                                OutlinedTextField(value = bindInput, onValueChange = { bindInput = it }, label = { Text(str.bindAddress) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(value = advertisedInput, onValueChange = { advertisedInput = it }, label = { Text(str.advertisedAddress) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(value = portInput, onValueChange = { portInput = it }, label = { Text(str.portLabel) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                Button(
                                    onClick = { onHostDirect(labelInput, nameInput, race, bindInput, advertisedInput, portInput.toIntOrNull() ?: 49490) },
                                    enabled = bindInput.isNotBlank() && advertisedInput.isNotBlank(),
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                ) { Text(str.hostRoom, fontWeight = FontWeight.Bold) }

                                Text("TRUSTED RELAY HOST", style = MaterialTheme.typography.labelMedium, color = OrionColors.AmberGold)
                                Text(str.relayHint, style = MaterialTheme.typography.labelSmall, color = OrionColors.AmberGold)
                                OutlinedTextField(value = relayInput, onValueChange = { relayInput = it }, label = { Text(str.hostRelayIp) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(value = pinInput, onValueChange = { pinInput = it }, label = { Text("Relay certificate SHA-256 pin") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(
                                    value = creatorCredentialInput,
                                    onValueChange = { creatorCredentialInput = it },
                                    label = { Text("Host creator credential (64 hex characters)") },
                                    visualTransformation = PasswordVisualTransformation(),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Text(
                                    "Host-only room creation capability from creator.key. Guests never need it. Keep it private. The relay can read routed game traffic.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = OrionColors.TextSecondary
                                )
                                OutlinedButton(
                                    onClick = {
                                        onHostRelay(labelInput, nameInput, race, relayInput, portInput.toIntOrNull() ?: 49490, pinInput, creatorCredentialInput)
                                        creatorCredentialInput = ""
                                    },
                                    enabled = relayInput.isNotBlank() && pinInput.trim().length == 64 && creatorCredentialInput.trim().length == 64,
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                                    border = BorderStroke(1.dp, OrionColors.AmberGold)
                                ) { Text(str.hostRelay, color = OrionColors.AmberGold, fontWeight = FontWeight.Bold) }

                                OutlinedTextField(
                                    value = invitationInput,
                                    onValueChange = { invitationInput = it },
                                    label = { Text(str.privateInvitation) },
                                    visualTransformation = PasswordVisualTransformation(),
                                    maxLines = 4,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Text(str.relayHint, style = MaterialTheme.typography.labelSmall, color = OrionColors.TextSecondary)
                                Button(
                                    onClick = {
                                        onJoin(invitationInput, nameInput, race)
                                        invitationInput = ""
                                    },
                                    enabled = invitationInput.isNotBlank(),
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                ) { Text(str.joinWithInvitation, fontWeight = FontWeight.Bold) }
                            } else {
                                if (mpState.hostIp.isNotBlank()) {
                                    Text("Hosted endpoint: ${mpState.hostIp}:${mpState.port}", style = MonoNumericStyle, color = accent)
                                }
                                Text(str.relayHint, style = MaterialTheme.typography.labelSmall, color = OrionColors.AmberGold)
                                OutlinedButton(
                                    onClick = onDisconnect,
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp),
                                    border = BorderStroke(1.dp, OrionColors.CrimsonDanger)
                                ) { Text(if (mpState.isConnected) str.disconnectSession else str.cancel, color = OrionColors.CrimsonDanger) }
                            }
                        }
                    }
                }

                if (mpState.isHost && mpState.isConnected) {
                    item {
                        Text("PRIVATE SEAT INVITATIONS", style = MaterialTheme.typography.labelMedium, color = accent)
                        GuestSeat.entries.forEach { seat ->
                            val invitation = invitations[seat]
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text("Seat ${seat.name}", modifier = Modifier.weight(1f), color = OrionColors.TextPrimary)
                                OutlinedButton(onClick = { onGenerateInvitation(seat) }) { Text(str.generateInvitation) }
                                if (invitation != null) {
                                    IconButton(onClick = { copySensitiveText(context, "Orion private invitation", invitation) }, modifier = Modifier.size(48.dp)) {
                                        Icon(Icons.Default.ContentCopy, contentDescription = "${str.copyInvitation} ${seat.name}", tint = accent)
                                    }
                                }
                            }
                        }
                    }
                }

                if (applications.isNotEmpty()) {
                    item { Text(str.pendingApplications, style = MaterialTheme.typography.labelMedium, color = OrionColors.AmberGold) }
                    items(applications, key = { it.proposedSeat }) { application ->
                        Surface(color = OrionColors.SurfaceElevated, shape = RoundedCornerShape(8.dp)) {
                            Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("${application.profile.name} • ${application.profile.race.name} • Seat ${application.proposedSeat.name}", fontWeight = FontWeight.SemiBold)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(onClick = { onDecide(application, Decision.ADMIT) }, modifier = Modifier.weight(1f)) { Text(str.admit) }
                                    OutlinedButton(onClick = { onDecide(application, Decision.DECLINE) }, modifier = Modifier.weight(1f)) { Text(str.decline) }
                                }
                            }
                        }
                    }
                }

                when (val screen = tableScreen) {
                    is TableScreen.Lobby -> {
                        item { Text("${str.connectedCommanders} • ${screen.label}", style = MaterialTheme.typography.labelMedium, color = accent) }
                        items(screen.players, key = { it.seat }) { player ->
                            Surface(color = OrionColors.SurfaceElevated, shape = RoundedCornerShape(8.dp)) {
                                Row(modifier = Modifier.fillMaxWidth().padding(10.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${player.profile.name} (${player.profile.race.name})", fontWeight = FontWeight.SemiBold)
                                    Text(player.seat.name, style = MonoNumericStyle.copy(fontSize = 11.sp), color = OrionColors.EmeraldSuccess)
                                }
                            }
                        }
                    }
                    TableScreen.AwaitingApproval -> item { Text("Waiting for explicit host admission.", color = OrionColors.AmberGold) }
                    TableScreen.Connecting -> item { Text("Connecting to the table...", color = OrionColors.TextSecondary) }
                    is TableScreen.Playing -> item { Text("Campaign in progress for seat ${screen.view.seat.name}.", color = OrionColors.EmeraldSuccess) }
                    TableScreen.Closed, null -> Unit
                }

                if (mpState.isConnected) {
                    item {
                        Text(str.subspaceChat, style = MaterialTheme.typography.labelMedium, color = OrionColors.AmberGold)
                        Surface(modifier = Modifier.fillMaxWidth().height(120.dp), color = OrionColors.SpaceBlack, shape = RoundedCornerShape(8.dp)) {
                            LazyColumn(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                items(chatMessages) { message ->
                                    Text("${message.name}: ${message.text}", style = MonoNumericStyle.copy(fontSize = 11.sp), color = OrionColors.TextSecondary)
                                }
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(value = chatInput, onValueChange = { chatInput = it }, label = { Text(str.messageHint) }, singleLine = true, modifier = Modifier.weight(1f))
                            IconButton(
                                onClick = {
                                    if (chatInput.isNotBlank()) {
                                        onSendChat(chatInput)
                                        chatInput = ""
                                    }
                                },
                                modifier = Modifier.size(48.dp)
                            ) { Icon(Icons.Default.Send, contentDescription = "Send", tint = accent) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TacticalCombatDialog(
    combat: CombatState,
    playerEmpireId: String,
    selectedUnitId: String?,
    onSelectUnit: (String) -> Unit,
    onMoveUnit: (Int, Int) -> Unit,
    onOverdriveUnit: () -> Unit,
    onRotateUnit: (Boolean) -> Unit,
    onAttackTarget: (String) -> Unit,
    onEndTacticalTurn: () -> Unit,
    onConcludeCombat: () -> Unit,
    actionsEnabled: Boolean,
    online: Boolean
) {
    val accent = LocalHudAccent.current
    val playerUnits = combat.units.filter { it.empireId == playerEmpireId }
    val enemyUnits = combat.units.filter { it.empireId != playerEmpireId }
    val activeAttacker = playerUnits.firstOrNull { it.id == selectedUnitId }
    var gridSize by remember { mutableStateOf(IntSize(1, 1)) }

    Dialog(onDismissRequest = {}, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.fillMaxWidth(0.95f).fillMaxHeight(0.92f),
            color = OrionColors.PanelSlate,
            border = BorderStroke(1.5.dp, OrionColors.AmberGold),
            shape = RoundedCornerShape(14.dp)
        ) {
            Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text(
                            text = if (combat.isNebula) "ORBITAL COMBAT (NEBULA INTERFERENCE)" else "ORBITAL TACTICAL COMBAT",
                            style = MaterialTheme.typography.titleMedium,
                            color = OrionColors.AmberGold
                        )
                        Text("Turn ${combat.turn} • Tap cell to MOVE or enemy ship to FIRE", style = MaterialTheme.typography.labelMedium)
                    }
                    if (combat.isFinished) {
                        val str = LocalAppStrings.current
                        Text(
                            text = if (combat.winner == playerEmpireId) str.victory else str.defeat,
                            style = MaterialTheme.typography.titleMedium,
                            color = if (combat.winner == playerEmpireId) OrionColors.EmeraldSuccess else OrionColors.CrimsonDanger
                        )
                    }
                }

                Surface(
                    modifier = Modifier.fillMaxWidth().height(175.dp).onSizeChanged { gridSize = it },
                    color = OrionColors.SpaceBlack,
                    border = BorderStroke(1.dp, OrionColors.BorderSubtle),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        if (combat.isNebula) {
                            NebulaShaderBackdrop(accentColor = OrionColors.IndigoAccent)
                        }
                        Canvas(
                            modifier = Modifier
                                .fillMaxSize()
                                .pointerInput(combat, selectedUnitId, gridSize) {
                                    detectTapGestures { offset ->
                                        if (combat.isFinished) return@detectTapGestures
                                        val cols = 10
                                        val rows = 7
                                        val cellW = gridSize.width.toFloat().coerceAtLeast(1f) / cols
                                        val cellH = gridSize.height.toFloat().coerceAtLeast(1f) / rows
                                        val gx = (offset.x / cellW).toInt().coerceIn(0, cols - 1)
                                        val gy = (offset.y / cellH).toInt().coerceIn(0, rows - 1)
                                        val tappedUnit = combat.units.firstOrNull { it.x == gx && it.y == gy }
                                        if (tappedUnit != null) {
                                            if (tappedUnit.empireId == playerEmpireId) onSelectUnit(tappedUnit.id)
                                            else if (actionsEnabled) onAttackTarget(tappedUnit.id)
                                        } else if (actionsEnabled) {
                                            onMoveUnit(gx, gy)
                                        }
                                    }
                                }
                        ) {
                            val cols = 10
                            val rows = 7
                            val cellW = size.width / cols
                            val cellH = size.height / rows

                            for (c in 1 until cols) {
                                drawLine(OrionColors.BorderSubtle.copy(alpha = 0.35f), Offset(c * cellW, 0f), Offset(c * cellW, size.height), 1f)
                            }
                            for (r in 1 until rows) {
                                drawLine(OrionColors.BorderSubtle.copy(alpha = 0.35f), Offset(0f, r * cellH), Offset(size.width, r * cellH), 1f)
                            }

                            if (activeAttacker != null && !activeAttacker.hasMoved && !activeAttacker.empStunned) {
                                for (gx in 0 until cols) {
                                    for (gy in 0 until rows) {
                                        val dist = max(abs(gx - activeAttacker.x), abs(gy - activeAttacker.y))
                                        if (dist in 1..activeAttacker.speed && combat.units.none { it.x == gx && it.y == gy }) {
                                            drawRect(
                                                color = accent.copy(alpha = 0.14f),
                                                topLeft = Offset(gx * cellW + 2f, gy * cellH + 2f),
                                                size = androidx.compose.ui.geometry.Size(cellW - 4f, cellH - 4f)
                                            )
                                        }
                                    }
                                }
                            }

                            val fx = combat.lastBeamFromX
                            val fy = combat.lastBeamFromY
                            val tx = combat.lastBeamToX
                            val ty = combat.lastBeamToY
                            if (fx != null && fy != null && tx != null && ty != null) {
                                val from = Offset((fx + 0.5f) * cellW, (fy + 0.5f) * cellH)
                                val to = Offset((tx + 0.5f) * cellW, (ty + 0.5f) * cellH)
                                val beamColor = if (combat.lastActionType == "EMP") OrionColors.IndigoAccent else OrionColors.AmberGold
                                drawLine(beamColor.copy(alpha = 0.55f), from, to, strokeWidth = 10f)
                                drawLine(beamColor, from, to, strokeWidth = 4.5f)
                                drawLine(Color.White, from, to, strokeWidth = 1.6f)
                                drawCircle(beamColor.copy(alpha = 0.45f), radius = 20f, center = to)
                            }

                            // G3: Explosion markers for destroyed units (previous turn's positions)
                            val prevUnits = combat.log.filter { it.contains("hits") || it.contains("fires") }
                            if (prevUnits.isNotEmpty() && combat.lastBeamFromX != null) {
                                // Shockwave ring at last beam target
                                val ex = ((combat.lastBeamToX ?: 0) + 0.5f) * cellW
                                val ey = ((combat.lastBeamToY ?: 0) + 0.5f) * cellH
                                drawCircle(
                                    color = Color(0xFFFF6600).copy(alpha = 0.4f),
                                    radius = 22f, center = Offset(ex, ey),
                                    style = Stroke(width = 3f)
                                )
                                drawCircle(
                                    color = Color(0xFFFFAA00).copy(alpha = 0.2f),
                                    radius = 30f, center = Offset(ex, ey),
                                    style = Stroke(width = 1.5f)
                                )
                            }

                            combat.units.forEach { u ->
                                val cx = (u.x + 0.5f) * cellW
                                val cy = (u.y + 0.5f) * cellH
                                val isFriendly = u.empireId == playerEmpireId
                                val isSelected = u.id == selectedUnitId
                                val color = if (isFriendly) accent else OrionColors.CrimsonDanger

                                if (isSelected) {
                                    drawCircle(color = accent.copy(alpha = 0.28f), radius = 22f, center = Offset(cx, cy))
                                }

                                // Directional shield arcs: four cell edges, brightness = remaining shield.
                                val facings = u.shieldFacings.ifEmpty { List(4) { u.shield } }
                                val caps = List(4) { d -> if (d == (u.facing + 2) % 4) (u.maxShield + 1) / 2 else u.maxShield }
                                val edgeData = listOf(
                                    Triple(Offset(cx - 9f, cy - 9f), Offset(cx + 9f, cy - 9f), 0),
                                    Triple(Offset(cx + 9f, cy - 9f), Offset(cx + 9f, cy + 9f), 1),
                                    Triple(Offset(cx + 9f, cy + 9f), Offset(cx - 9f, cy + 9f), 2),
                                    Triple(Offset(cx - 9f, cy + 9f), Offset(cx - 9f, cy - 9f), 3)
                                )
                                edgeData.forEach { (a, b, d) ->
                                    val ratio = if (caps[d] > 0) facings[d].toFloat() / caps[d] else 0f
                                    if (ratio > 0.01f) {
                                        drawLine(
                                            color = Color(0xFF38BDF8).copy(alpha = (0.25f + 0.6f * ratio).coerceAtMost(0.9f)),
                                            start = a, end = b,
                                            strokeWidth = (1.5f + 3.5f * ratio)
                                        )
                                    }
                                }

                                // Nose marker: shows the ship's facing (rear = weak arc opposite).
                                val nose = when (u.facing) {
                                    0 -> Offset(cx, cy - 13f); 1 -> Offset(cx + 13f, cy)
                                    2 -> Offset(cx, cy + 13f); else -> Offset(cx - 13f, cy)
                                }
                                drawLine(Color.White.copy(alpha = 0.85f), Offset(cx, cy), nose, strokeWidth = 2f)
                                drawCircle(Color.White, radius = 2f, center = nose)

                                val dir = if (isFriendly) 1f else -1f
                                val hullPath = Path().apply {
                                    if (u.isStarbase) {
                                        for (k in 0 until 8) {
                                            val a = (k * 45.0) * PI / 180.0
                                            val px = cx + (12f * cos(a)).toFloat()
                                            val py = cy + (12f * sin(a)).toFloat()
                                            if (k == 0) moveTo(px, py) else lineTo(px, py)
                                        }
                                    } else when (u.hull) {
                                        HullSize.DREADNOUGHT, HullSize.BATTLESHIP -> {
                                            moveTo(cx + 14f * dir, cy)
                                            lineTo(cx + 2f * dir, cy - 10f)
                                            lineTo(cx - 12f * dir, cy - 11f)
                                            lineTo(cx - 8f * dir, cy)
                                            lineTo(cx - 12f * dir, cy + 11f)
                                            lineTo(cx + 2f * dir, cy + 10f)
                                        }
                                        else -> {
                                            moveTo(cx + 11f * dir, cy)
                                            lineTo(cx - 8f * dir, cy - 8f)
                                            lineTo(cx - 8f * dir, cy + 8f)
                                        }
                                    }
                                    close()
                                }
                                drawPath(path = hullPath, color = if (u.empStunned) OrionColors.IndigoAccent else color)
                            }
                        }
                    }
                }

                Row(modifier = Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        item { Text("ALLIED FLEET", style = MaterialTheme.typography.labelMedium, color = accent) }
                        items(playerUnits, key = { it.id }) { u ->
                            val selected = u.id == selectedUnitId
                            Surface(
                                modifier = Modifier.fillMaxWidth().clickable(enabled = !combat.isFinished) { onSelectUnit(u.id) },
                                color = if (selected) accent.copy(alpha = 0.2f) else OrionColors.SurfaceElevated,
                                border = BorderStroke(1.dp, if (selected) accent else OrionColors.BorderSubtle),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Column(modifier = Modifier.padding(9.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text("${u.name}${if (u.vetLevel > 0) " ★${u.vetLevel}" else ""}", fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("HP ${u.hp}/${u.maxHp} • SHD ${u.shield} • RNG ${u.range}", style = MonoNumericStyle.copy(fontSize = 10.sp), color = OrionColors.EmeraldSuccess)
                                    Text(
                                        text = "${if (u.hasMoved) "MOVED" else "SPD ${u.speed}"} • ${if (u.hasActed) "FIRED" else "READY"}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontSize = 10.sp,
                                        color = OrionColors.TextSecondary
                                    )
                                }
                            }
                        }
                    }

                    LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        item { Text("HOSTILE FORCES (FIRE)", style = MaterialTheme.typography.labelMedium, color = OrionColors.CrimsonDanger) }
                        items(enemyUnits, key = { it.id }) { enemy ->
                            val canFire = actionsEnabled && activeAttacker != null && !activeAttacker.hasActed && !activeAttacker.empStunned && !combat.isFinished
                            Surface(
                                modifier = Modifier.fillMaxWidth().clickable(enabled = canFire) { onAttackTarget(enemy.id) },
                                color = OrionColors.SurfaceElevated,
                                border = BorderStroke(1.dp, if (canFire) OrionColors.CrimsonDanger else OrionColors.BorderSubtle),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Column(modifier = Modifier.padding(9.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text(enemy.name, fontWeight = FontWeight.Bold, fontSize = 12.sp, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        if (canFire) Icon(Icons.Default.FlashOn, contentDescription = "Target", tint = OrionColors.AmberGold, modifier = Modifier.size(16.dp))
                                    }
                                    Text("HP ${enemy.hp}/${enemy.maxHp} • SHD ${enemy.shield} • Rear: ${(enemy.maxShield + 1) / 2}", style = MonoNumericStyle.copy(fontSize = 10.sp), color = OrionColors.CrimsonDanger)
                                }
                            }
                        }
                    }
                }

                Surface(modifier = Modifier.fillMaxWidth().height(78.dp), color = OrionColors.SpaceBlack, border = BorderStroke(1.dp, OrionColors.BorderSubtle), shape = RoundedCornerShape(8.dp)) {
                    LazyColumn(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        if (online && combat.log.isEmpty()) {
                            item { Text("Combat events are unavailable in this online view.", style = MonoNumericStyle.copy(fontSize = 11.sp), color = OrionColors.TextSecondary) }
                        } else {
                            items(combat.log.takeLast(8)) { entry ->
                                Text(entry, style = MonoNumericStyle.copy(fontSize = 11.sp), color = OrionColors.TextSecondary)
                            }
                        }
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (!combat.isFinished) {
                        OutlinedButton(
                            onClick = { onRotateUnit(false) },
                            enabled = actionsEnabled && activeAttacker != null && !activeAttacker.hasRotated && !activeAttacker.empStunned,
                            modifier = Modifier.heightIn(min = 48.dp),
                            border = BorderStroke(1.dp, Color(0xFF38BDF8))
                        ) {
                            Icon(Icons.Default.RotateLeft, contentDescription = "Rotate counter-clockwise", tint = Color(0xFF38BDF8), modifier = Modifier.size(16.dp))
                        }
                        OutlinedButton(
                            onClick = { onRotateUnit(true) },
                            enabled = actionsEnabled && activeAttacker != null && !activeAttacker.hasRotated && !activeAttacker.empStunned,
                            modifier = Modifier.heightIn(min = 48.dp),
                            border = BorderStroke(1.dp, Color(0xFF38BDF8))
                        ) {
                            Icon(Icons.Default.RotateRight, contentDescription = "Rotate clockwise", tint = Color(0xFF38BDF8), modifier = Modifier.size(16.dp))
                        }
                        OutlinedButton(
                            onClick = onOverdriveUnit,
                            enabled = actionsEnabled && activeAttacker != null && !activeAttacker.overdriveUsed,
                            modifier = Modifier.heightIn(min = 48.dp),
                            border = BorderStroke(1.dp, accent)
                        ) {
                            Icon(Icons.Default.Bolt, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                            Text("Overdrive", fontSize = 11.sp, color = accent)
                        }
                        Button(
                            onClick = onEndTacticalTurn,
                            enabled = actionsEnabled,
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = OrionColors.AmberGold, contentColor = Color(0xFF1A1000))
                        ) {
                            Text("End Turn", fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(onClick = onConcludeCombat, enabled = actionsEnabled, modifier = Modifier.heightIn(min = 48.dp)) {
                            Text("Retreat", fontSize = 11.sp)
                        }
                    } else {
                        Button(
                            onClick = onConcludeCombat,
                            enabled = actionsEnabled,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color(0xFF021017))
                        ) {
                            Text("Conclude Orbital Engagement", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TalentChoiceDialog(
    choice: com.stellarorion.strategy.domain.model.PendingTalentChoice,
    onPick: (com.stellarorion.strategy.domain.model.LeaderTalent) -> Unit
) {
    val accent = LocalHudAccent.current
    val str = LocalAppStrings.current
    val lang = LocalAppLanguage.current
    AlertDialog(
        onDismissRequest = {},
        containerColor = OrionColors.PanelSlate,
        titleContentColor = accent,
        textContentColor = OrionColors.TextSecondary,
        title = { Text(str.talentTitle) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("${choice.leaderName} was promoted to level ${choice.options.size + 1}! Choose a talent:", color = OrionColors.TextPrimary)
                choice.options.forEach { talent ->
                    Surface(
                        modifier = Modifier.fillMaxWidth().clickable { onPick(talent) },
                        color = OrionColors.SurfaceElevated,
                        border = BorderStroke(1.dp, accent),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(talent.localizedTitle(lang), fontWeight = FontWeight.Bold, color = accent)
                            Text(talent.localizedDescription(lang), fontSize = 12.sp)
                        }
                    }
                }
                Text(str.talentPick, style = MaterialTheme.typography.labelSmall, color = OrionColors.TextSecondary)
            }
        },
        confirmButton = {}
    )
}

@Composable
fun NotificationDialog(
    notifications: List<com.stellarorion.strategy.domain.engine.GameEngine.GameNotification>,
    onOpenNotification: (com.stellarorion.strategy.domain.engine.GameEngine.GameNotification) -> Unit,
    onSnooze: (com.stellarorion.strategy.domain.engine.GameEngine.GameNotification, Int) -> Unit,
    onDismiss: () -> Unit
) {
    val accent = LocalHudAccent.current
    val str = LocalAppStrings.current
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.fillMaxWidth(0.92f).fillMaxHeight(0.8f),
            color = OrionColors.PanelSlate,
            border = BorderStroke(1.5.dp, accent),
            shape = RoundedCornerShape(14.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = accent)
                        Text(str.notificationsTitle, style = MaterialTheme.typography.titleMedium, color = accent)
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(44.dp)) {
                        Icon(Icons.Default.Close, contentDescription = str.close)
                    }
                }
                Spacer(Modifier.height(8.dp))
                if (notifications.isEmpty()) {
                    Text(str.noAlerts, color = OrionColors.TextSecondary, fontSize = 13.sp)
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(notifications, key = { it.kind + it.title }) { n ->
                            Surface(
                                modifier = Modifier.fillMaxWidth().clickable { onOpenNotification(n) },
                                color = OrionColors.SurfaceElevated,
                                border = BorderStroke(1.dp, when (n.kind) {
                                    "WAR", "BLOCKADE" -> OrionColors.CrimsonDanger
                                    "MORALE" -> OrionColors.AmberGold
                                    else -> OrionColors.BorderSubtle
                                }),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(start = 10.dp)) {
                                    Text(n.title, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = OrionColors.TextPrimary)
                                    Text(n.detail, fontSize = 11.sp, color = OrionColors.TextSecondary)
                                    Text(n.tab, style = MonoNumericStyle.copy(fontSize = 9.sp), color = accent)
                                }
                                var snoozeMenu by remember { mutableStateOf(false) }
                                Box {
                                    IconButton(onClick = { snoozeMenu = true }, modifier = Modifier.size(36.dp)) {
                                        Icon(Icons.Default.Alarm, contentDescription = "Snooze", tint = OrionColors.TextSecondary, modifier = Modifier.size(18.dp))
                                    }
                                    DropdownMenu(expanded = snoozeMenu, onDismissRequest = { snoozeMenu = false }) {
                                        DropdownMenuItem(text = { Text("Snooze 5 turns") }, onClick = { onSnooze(n, 5); snoozeMenu = false })
                                        DropdownMenuItem(text = { Text("Snooze 10 turns") }, onClick = { onSnooze(n, 10); snoozeMenu = false })
                                        DropdownMenuItem(text = { Text("Hide until empire change") }, onClick = { onSnooze(n, 9999); snoozeMenu = false })
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TutorialDialog(
    step: Int,
    onAcknowledge: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val accent = LocalHudAccent.current
    val str = LocalAppStrings.current
    val lang = LocalAppLanguage.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = OrionColors.PanelSlate,
        titleContentColor = accent,
        textContentColor = OrionColors.TextPrimary,
        title = { Text(str.tutorialTitle) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("${str.tutorialObjective} ${step + 1}/4", color = OrionColors.AmberGold, fontWeight = FontWeight.Bold)
                Text(com.stellarorion.strategy.ui.tutorialObjectiveText(step, lang), color = OrionColors.TextPrimary)
            }
        },
        confirmButton = {
            Button(onClick = { onAcknowledge(step); onDismiss() }) { Text(str.tutorialAck) }
        }
    )
}

@Composable
fun BattlePreviewDialog(
    preview: com.stellarorion.strategy.domain.engine.GameEngine.CombatPreview,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val accent = LocalHudAccent.current
    val str = LocalAppStrings.current
    val verdictText = when (preview.verdict) {
        "FAVORABLE" -> str.previewFavorable
        "CONTESTED" -> str.previewRisky
        else -> str.previewSuicide
    }
    val verdictColor = when (preview.verdict) {
        "FAVORABLE" -> OrionColors.EmeraldSuccess
        "CONTESTED" -> OrionColors.AmberGold
        else -> OrionColors.CrimsonDanger
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = OrionColors.PanelSlate,
        titleContentColor = accent,
        textContentColor = OrionColors.TextSecondary,
        title = { Text(str.previewTitle) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("${str.previewYourStrength}: ${preview.playerStrength}", color = OrionColors.EmeraldSuccess, fontWeight = FontWeight.Bold)
                Text("${str.previewEnemyStrength}: ${preview.enemyStrength}", color = OrionColors.CrimsonDanger, fontWeight = FontWeight.Bold)
                Text(verdictText, color = verdictColor, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
        },
        confirmButton = {
            Button(onClick = onConfirm) { Text(str.previewBegin) }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) { Text(str.previewCancel) }
        }
    )
}

@Composable
fun InvasionDialog(
    invasion: InvasionState,
    onSetTactic: (InvasionTactic) -> Unit,
    onBombard: () -> Unit,
    onFundEquipment: () -> Unit,
    onStepInvasion: () -> Unit,
    onConcludeInvasion: () -> Unit,
    actionsEnabled: Boolean,
    online: Boolean
) {
    val accent = LocalHudAccent.current
    Dialog(onDismissRequest = {}) {
        Surface(color = OrionColors.PanelSlate, border = BorderStroke(1.5.dp, OrionColors.CrimsonDanger), shape = RoundedCornerShape(14.dp)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.Shield, contentDescription = null, tint = OrionColors.CrimsonDanger)
                    Text("PLANETARY GROUND INVASION", style = MaterialTheme.typography.titleMedium, color = OrionColors.CrimsonDanger)
                }

                if (invasion.shieldRemaining > 0) {
                    Text("Planetary Shield Remaining: ${invasion.shieldRemaining}", style = MonoNumericStyle, color = OrionColors.IndigoAccent)
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(modifier = Modifier.weight(1f), color = OrionColors.SurfaceElevated, shape = RoundedCornerShape(8.dp)) {
                        Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("IMPERIAL TROOPS", style = MaterialTheme.typography.labelMedium, color = accent)
                            Text("${invasion.attackerTroops}", style = MonoNumericStyle.copy(fontSize = 24.sp), color = accent)
                        }
                    }
                    Surface(modifier = Modifier.weight(1f), color = OrionColors.SurfaceElevated, shape = RoundedCornerShape(8.dp)) {
                        Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("GARRISON", style = MaterialTheme.typography.labelMedium, color = OrionColors.CrimsonDanger)
                            Text("${invasion.defenderTroops}", style = MonoNumericStyle.copy(fontSize = 24.sp), color = OrionColors.CrimsonDanger)
                        }
                    }
                }

                if (!invasion.isFinished) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        InvasionTactic.entries.forEach { tac ->
                            val active = invasion.tactic == tac
                            OutlinedButton(
                                onClick = { onSetTactic(tac) },
                                enabled = actionsEnabled,
                                modifier = Modifier.weight(1f).heightIn(min = 40.dp),
                                border = BorderStroke(1.dp, if (active) accent else OrionColors.BorderSubtle),
                                contentPadding = PaddingValues(horizontal = 4.dp)
                            ) {
                                Text(tac.displayName.split(" ").first(), fontSize = 11.sp, color = if (active) accent else OrionColors.TextSecondary)
                            }
                        }
                    }
                    if (invasion.bombardmentAvailable) {
                        OutlinedButton(
                            onClick = onFundEquipment,
                            modifier = Modifier.heightIn(min = 44.dp),
                            border = BorderStroke(1.dp, OrionColors.AmberGold)
                        ) {
                            Icon(Icons.Default.Bolt, contentDescription = null, tint = OrionColors.AmberGold, modifier = Modifier.size(16.dp))
                            Text("Fund Equipment (400 BC, +20)", fontSize = 11.sp, color = OrionColors.AmberGold)
                        }
                        OutlinedButton(
                            onClick = onBombard,
                            enabled = actionsEnabled,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 42.dp),
                            border = BorderStroke(1.dp, OrionColors.AmberGold)
                        ) {
                            Text("Orbital Bombardment (Break Shield + Garrison)", fontSize = 11.sp, color = OrionColors.AmberGold)
                        }
                    }
                }

                Surface(modifier = Modifier.fillMaxWidth().height(110.dp), color = OrionColors.SpaceBlack, border = BorderStroke(1.dp, OrionColors.BorderSubtle), shape = RoundedCornerShape(8.dp)) {
                    LazyColumn(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (online && invasion.log.isEmpty()) {
                            item { Text("Invasion events are unavailable in this online view.", style = MonoNumericStyle.copy(fontSize = 11.sp), color = OrionColors.TextSecondary) }
                        } else {
                            items(invasion.log) { line ->
                                Text(line, style = MonoNumericStyle.copy(fontSize = 11.sp), color = OrionColors.TextSecondary)
                            }
                        }
                    }
                }

                if (!invasion.isFinished) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = onStepInvasion,
                            enabled = actionsEnabled,
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = OrionColors.CrimsonDanger, contentColor = Color.White)
                        ) {
                            Text("Launch Assault Wave", fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(onClick = onConcludeInvasion, enabled = actionsEnabled, modifier = Modifier.heightIn(min = 48.dp)) {
                            Text("Abort")
                        }
                    }
                } else {
                    Button(
                        onClick = onConcludeInvasion,
                        enabled = actionsEnabled,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = if (invasion.success) OrionColors.EmeraldSuccess else OrionColors.AmberGold, contentColor = Color.Black)
                    ) {
                        Text(if (invasion.success) "Claim Colony for Empire" else "Withdraw Forces", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun EventDialog(
    event: RandomEvent,
    onChoose: (String) -> Unit,
    onDismiss: () -> Unit,
    actionsEnabled: Boolean
) {
    val accent = LocalHudAccent.current
    val lang = LocalAppLanguage.current
    Dialog(onDismissRequest = { if (event.choices.isEmpty()) onDismiss() }) {
        Surface(color = OrionColors.PanelSlate, border = BorderStroke(1.5.dp, OrionColors.AmberGold), shape = RoundedCornerShape(14.dp)) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("GALACTIC DISPATCH", style = MaterialTheme.typography.labelMedium, color = OrionColors.AmberGold)
                Text(event.localizedTitle(lang), style = MaterialTheme.typography.headlineMedium)
                Text(event.localizedDescription(lang), style = MaterialTheme.typography.bodyMedium, color = OrionColors.TextSecondary)

                if (event.choices.isNotEmpty()) {
                    event.choices.forEach { ch ->
                        Surface(
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).clickable(enabled = actionsEnabled) { onChoose(ch.id) },
                            color = OrionColors.SurfaceElevated,
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.7f)),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(ch.localizedLabel(lang), fontWeight = FontWeight.Bold, color = accent)
                                Text(ch.localizedEffectSummary(lang), style = MonoNumericStyle.copy(fontSize = 11.sp), color = OrionColors.AmberGold)
                            }
                        }
                    }
                } else {
                    Button(
                        onClick = onDismiss,
                        enabled = actionsEnabled,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color(0xFF021017))
                    ) {
                        Text("Acknowledge Directive", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun HotseatHandoffDialog(
    commanderName: String,
    turn: Int,
    onReady: () -> Unit
) {
    val accent = LocalHudAccent.current
    val str = LocalAppStrings.current
    Dialog(onDismissRequest = {}) {
        Surface(color = OrionColors.PanelSlate, border = BorderStroke(2.dp, accent), shape = RoundedCornerShape(16.dp)) {
            Column(modifier = Modifier.padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(str.hotseatHandoff, style = MaterialTheme.typography.labelMedium, color = OrionColors.AmberGold)
                Text(commanderName, style = MaterialTheme.typography.headlineMedium, color = accent)
                Text(
                    "Pass control to the next commander for Turn $turn. Strategic maps & diplomatic actions are ready.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = OrionColors.TextSecondary
                )
                Button(
                    onClick = onReady,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color(0xFF021017))
                ) {
                    Text(str.hotseatContinue, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun TurnSummaryDialog(
    turn: Int,
    summaryItems: List<String>,
    onDismiss: () -> Unit
) {
    val accent = LocalHudAccent.current
    val str = LocalAppStrings.current
    Dialog(onDismissRequest = onDismiss) {
        Surface(color = OrionColors.PanelSlate, border = BorderStroke(1.dp, accent.copy(alpha = 0.7f)), shape = RoundedCornerShape(14.dp)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("${str.turn} $turn ${str.turnDigest}", style = MaterialTheme.typography.titleMedium, color = accent)
                Surface(modifier = Modifier.fillMaxWidth().heightIn(max = 220.dp), color = OrionColors.SpaceBlack, shape = RoundedCornerShape(8.dp)) {
                    LazyColumn(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(summaryItems) { line ->
                            Text("• $line", style = MaterialTheme.typography.bodyMedium, fontSize = 13.sp, color = OrionColors.TextPrimary)
                        }
                    }
                }
                Button(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color(0xFF021017))
                ) {
                    Text(str.continueCmd, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun SaveLoadDialog(
    slots: List<SaveSlotEntity>,
    canSaveCurrentGame: Boolean,
    canLoadCurrentGame: Boolean,
    canExport: Boolean,
    canImport: Boolean,
    onSaveSlot: (Int) -> Unit,
    onLoadSlot: (Int) -> Unit,
    onExportJson: ((String) -> Unit) -> Unit,
    onImportJson: (String) -> Boolean,
    onDismiss: () -> Unit
) {
    val accent = LocalHudAccent.current
    val str = LocalAppStrings.current
    val context = LocalContext.current
    val formatter = remember { SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()) }
    var importText by remember { mutableStateOf("") }
    var showCrossPlatform by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.fillMaxWidth(0.92f).fillMaxHeight(0.85f),
            color = OrionColors.PanelSlate,
            border = BorderStroke(1.5.dp, accent.copy(alpha = 0.7f)),
            shape = RoundedCornerShape(14.dp)
        ) {
            LazyColumn(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.Save, contentDescription = null, tint = accent)
                            Text(str.saveLoadTitle, style = MaterialTheme.typography.titleMedium, color = accent)
                        }
                        IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Default.Close, contentDescription = "Close")
                        }
                    }
                }

                // Autosave snapshot (slot 0, load-only)
                items(listOf(0)) { slotId ->
                    val existing = slots.firstOrNull { it.slotId == slotId }
                    if (existing != null) {
                        Surface(color = OrionColors.SurfaceElevated, border = BorderStroke(1.dp, OrionColors.EmeraldSuccess), shape = RoundedCornerShape(10.dp)) {
                            Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${str.slotLabel} 0 • AUTO", fontWeight = FontWeight.Bold, color = OrionColors.EmeraldSuccess)
                                    Text(formatter.format(Date(existing.updatedAt)), style = MonoNumericStyle.copy(fontSize = 11.sp), color = OrionColors.TextSecondary)
                                }
                                Text(
                                    text = "${existing.empireName} (${existing.raceName}) • ${str.turn} ${existing.turn} • ${existing.treasuryBc} BC",
                                    style = MonoNumericStyle.copy(fontSize = 12.sp),
                                    color = OrionColors.TextPrimary
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = { onLoadSlot(slotId); onDismiss() },
                                        enabled = canLoadCurrentGame,
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                        border = BorderStroke(1.dp, OrionColors.EmeraldSuccess)
                                    ) {
                                        Text(str.load, color = OrionColors.EmeraldSuccess)
                                    }
                                }
                            }
                        }
                    }
                }

                items((1..3).toList()) { slotId ->
                    val existing = slots.firstOrNull { it.slotId == slotId }
                    Surface(color = OrionColors.SurfaceElevated, border = BorderStroke(1.dp, OrionColors.BorderSubtle), shape = RoundedCornerShape(10.dp)) {
                        Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${str.slotLabel} $slotId", fontWeight = FontWeight.Bold, color = OrionColors.AmberGold)
                                if (existing != null) Text(formatter.format(Date(existing.updatedAt)), style = MonoNumericStyle.copy(fontSize = 11.sp), color = OrionColors.TextSecondary)
                            }
                            Text(
                                text = existing?.let { "${it.empireName} (${it.raceName}) • ${str.turn} ${it.turn} • ${it.treasuryBc} BC" } ?: "Empty Orbital Archive Slot",
                                style = MonoNumericStyle.copy(fontSize = 12.sp),
                                color = if (existing != null) OrionColors.TextPrimary else OrionColors.TextSecondary
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (canSaveCurrentGame) {
                                    Button(onClick = { onSaveSlot(slotId) }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                                        Text(if (existing == null) str.saveGame else str.overwrite)
                                    }
                                }
                                OutlinedButton(
                                    onClick = { onLoadSlot(slotId); onDismiss() },
                                    enabled = existing != null && canLoadCurrentGame,
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                ) {
                                    Text(str.load)
                                }
                            }
                        }
                    }
                }

                if (canExport || canImport) {
                    item {
                        OutlinedButton(onClick = { showCrossPlatform = !showCrossPlatform }, modifier = Modifier.fillMaxWidth().heightIn(min = 46.dp)) {
                            Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(str.crossSync)
                        }
                    }
                }

                if (showCrossPlatform && (canExport || canImport)) {
                    item {
                        Surface(color = OrionColors.SurfaceElevated, shape = RoundedCornerShape(10.dp)) {
                            Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (canExport) {
                                    Button(
                                        onClick = { onExportJson { payload -> copySensitiveText(context, "Orion campaign save", payload) } },
                                        modifier = Modifier.fillMaxWidth().heightIn(min = 46.dp)
                                    ) {
                                        Text(str.copyJson)
                                    }
                                }
                                if (canImport) {
                                    OutlinedTextField(
                                        value = importText,
                                        onValueChange = { importText = it },
                                        label = { Text(str.pasteJsonLabel) },
                                        maxLines = 4,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Button(
                                        onClick = { if (onImportJson(importText)) onDismiss() },
                                        enabled = importText.isNotBlank(),
                                        modifier = Modifier.fillMaxWidth().heightIn(min = 46.dp)
                                    ) {
                                        Text(str.importJson)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CodexDialog(
    achievements: List<AchievementEntity>,
    currentTheme: HudThemeMode,
    scoreHistory: List<ScorePoint>,
    gameState: GameState,
    metaStats: List<com.stellarorion.strategy.data.local.MetaStatEntity>,
    onSetTheme: (HudThemeMode) -> Unit,
    onDismiss: () -> Unit
) {
    val accent = LocalHudAccent.current
    val str = LocalAppStrings.current
    val lang = LocalAppLanguage.current
    var tab by remember { mutableIntStateOf(0) }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.fillMaxWidth(0.94f).fillMaxHeight(0.86f),
            color = OrionColors.PanelSlate,
            border = BorderStroke(1.dp, accent.copy(alpha = 0.7f)),
            shape = RoundedCornerShape(14.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.MenuBook, contentDescription = null, tint = accent)
                        Text("GALACTIC CODEX & HUD", style = MaterialTheme.typography.titleMedium, color = accent)
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Close")
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Palette, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                    HudThemeMode.entries.forEach { mode ->
                        val active = currentTheme == mode
                        OutlinedButton(
                            onClick = { onSetTheme(mode) },
                            modifier = Modifier.weight(1f).heightIn(min = 38.dp),
                            border = BorderStroke(1.dp, if (active) Color(mode.accentHex) else OrionColors.BorderSubtle),
                            contentPadding = PaddingValues(horizontal = 4.dp)
                        ) {
                            Text(mode.label.split(" ").last(), fontSize = 10.sp, color = Color(mode.accentHex), maxLines = 1)
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Races (28)", "Hulls (8)", "Tech", "Trophies", str.charts, "Meta").forEachIndexed { idx, title ->
                        OutlinedButton(
                            onClick = { tab = idx },
                            modifier = Modifier.weight(1f).heightIn(min = 42.dp),
                            border = BorderStroke(1.dp, if (tab == idx) accent else OrionColors.BorderSubtle),
                            contentPadding = PaddingValues(horizontal = 4.dp)
                        ) {
                            Text(title, fontSize = 11.sp, maxLines = 1, color = if (tab == idx) accent else OrionColors.TextSecondary)
                        }
                    }
                }

                LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    when (tab) {
                        4 -> {
                            item { Text(str.statisticsTitle, style = MaterialTheme.typography.titleMedium, color = accent) }
                            item {
                                val maxTurn = (scoreHistory.maxOfOrNull { it.turn } ?: 1).coerceAtLeast(1)
                                val maxScore = (scoreHistory.maxOfOrNull { it.score } ?: 1).coerceAtLeast(1)
                                Surface(color = OrionColors.SpaceBlack, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth().height(190.dp)) {
                                    Canvas(modifier = Modifier.fillMaxSize()) {
                                        val w = size.width
                                        val h = size.height
                                        for (g in 1..3) drawLine(OrionColors.BorderSubtle.copy(alpha = 0.4f), Offset(0f, h * g / 4), Offset(w, h * g / 4), 1f)
                                        var previous: Offset? = null
                                        for (point in scoreHistory) {
                                            val at = Offset(w * point.turn / maxTurn, h - 6f - (h - 12f) * point.score / maxScore)
                                            previous?.let { drawLine(accent, it, at, strokeWidth = 2.5f) }
                                            drawCircle(accent, radius = 3f, center = at)
                                            previous = at
                                        }
                                    }
                                }
                                val latest = scoreHistory.lastOrNull()
                                val caption = str.ownScorePerTurn + (latest?.let { ". ${str.turn} ${it.turn}: ${it.score}" } ?: "")
                                Text(caption, style = MaterialTheme.typography.labelSmall, color = OrionColors.TextSecondary)
                            }
                        }
                        5 -> {
                            val gamesPlayed = metaStats.firstOrNull { it.id == "games_played" }?.value ?: 0
                            val gamesWon = metaStats.firstOrNull { it.id == "games_won" }?.value ?: 0
                            item {
                                Surface(color = OrionColors.SurfaceElevated, shape = RoundedCornerShape(8.dp)) {
                                    Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text("CAMPAIGN HISTORY", fontWeight = FontWeight.Bold, color = accent)
                                        Text("Campaigns played: $gamesPlayed", fontSize = 13.sp, color = OrionColors.TextPrimary)
                                        Text("Campaigns won: $gamesWon", fontSize = 13.sp, color = OrionColors.EmeraldSuccess)
                                        Text(
                                            if (gamesPlayed > 0) "Win rate: ${(gamesWon * 100 / gamesPlayed)}%" else "Win rate: —",
                                            fontSize = 13.sp, color = OrionColors.AmberGold
                                        )
                                        Text("Trophies: ${achievements.size}", fontSize = 13.sp, color = OrionColors.TextSecondary)
                                        val mods = GameData.installedModNames
                                        Text(
                                            if (mods.isEmpty()) "Mods: none loaded" else "Mods: ${mods.joinToString(", ")}",
                                            fontSize = 12.sp,
                                            color = if (mods.isEmpty()) OrionColors.TextSecondary else OrionColors.EmeraldSuccess
                                        )
                                    }
                                }
                            }
                        }
                        0 -> items(RaceId.entries.filter { it != RaceId.CUSTOM }) { rId ->
                            val r = GameData.RACES.getValue(rId)
                            Surface(color = OrionColors.SurfaceElevated, shape = RoundedCornerShape(8.dp)) {
                                Row(modifier = Modifier.padding(10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Image(
                                        painter = painterResource(portraitResForRace(rId, r.category)),
                                        contentDescription = r.name,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.size(54.dp).clip(RoundedCornerShape(8.dp))
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        val lang = LocalAppLanguage.current
                                        Text("${r.localizedName(lang)} [${r.category.displayName}]", fontWeight = FontWeight.Bold, color = Color(r.colorHex))
                                        Text("Leader: ${r.leader}", style = MaterialTheme.typography.labelMedium)
                                        Text(r.localizedDescription(lang), style = MaterialTheme.typography.bodyMedium, fontSize = 12.sp, color = OrionColors.TextSecondary)
                                        r.subspecies.forEach { sub ->
                                            Text("• ${sub.name}: ${sub.localizedPros(lang)} / ${sub.localizedCons(lang)}", fontSize = 11.sp, color = OrionColors.AmberGold)
                                        }
                                    }
                                }
                            }
                        }
                        1 -> items(HullSize.entries) { hId ->
                            val h = GameData.SHIP_HULLS.getValue(hId)
                            Surface(color = OrionColors.SurfaceElevated, shape = RoundedCornerShape(8.dp)) {
                                Column(modifier = Modifier.fillMaxWidth().padding(10.dp)) {
                                    Text(h.name, fontWeight = FontWeight.Bold, color = OrionColors.AmberGold)
                                    Text("HP ${h.hp} • Space ${h.space} • Slots ${h.defaultSlots} • Cost ${h.cost} PROD • ${h.alloyCost} Alloys", style = MonoNumericStyle.copy(fontSize = 11.sp), color = OrionColors.TextSecondary)
                                }
                            }
                        }
                        2 -> items(GameData.TECHNOLOGIES) { t ->
                            Surface(color = OrionColors.SurfaceElevated, shape = RoundedCornerShape(8.dp)) {
                                Column(modifier = Modifier.fillMaxWidth().padding(10.dp)) {
                                    val language = LocalAppLanguage.current
                                    Text("${t.techName(language)} (${t.category.displayName})", fontWeight = FontWeight.Bold, color = accent)
                                    Text(t.techDescription(language), fontSize = 12.sp, color = OrionColors.TextSecondary)
                                    val xrefs = listOfNotNull(
                                        t.unlocks.building?.let { GameData.BUILDINGS[it]?.name ?: it.name },
                                        t.unlocks.hull?.let { it.name },
                                        t.unlocks.shipComponent,
                                        t.unlocks.megastructure?.let { it.name }
                                    )
                                    if (xrefs.isNotEmpty()) {
                                        Text(
                                            ">> " + xrefs.joinToString(" • "),
                                            fontSize = 10.sp,
                                            color = OrionColors.AmberGold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                        3 -> {
                            val playerEmp = gameState.empires.firstOrNull { it.id == gameState.playerEmpireId }
                            item {
                                Text("Ancient Artifacts", style = MaterialTheme.typography.titleMedium, color = OrionColors.AmberGold)
                            }
                            items(GameData.ARTIFACTS, key = { it.id }) { art ->
                                val owned = playerEmp?.artifacts?.contains(art.id) == true
                                Surface(color = OrionColors.SurfaceElevated, border = BorderStroke(1.dp, if (owned) OrionColors.AmberGold else OrionColors.BorderSubtle), shape = RoundedCornerShape(8.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth().padding(10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = if (owned) OrionColors.AmberGold else OrionColors.TextSecondary)
                                        Column(modifier = Modifier.weight(1f)) {
                                            val artName = if (lang == com.stellarorion.strategy.ui.AppLanguage.GERMAN) art.nameDe else art.name
                                            Text(artName, fontWeight = FontWeight.Bold, color = if (owned) OrionColors.AmberGold else OrionColors.TextSecondary)
                                            val artDesc = if (lang == com.stellarorion.strategy.ui.AppLanguage.GERMAN) art.descDe else art.descEn
                                            Text(artDesc, fontSize = 12.sp, color = OrionColors.TextSecondary)
                                        }
                                        Text(if (owned) "FOUND" else "???", fontSize = 11.sp, color = if (owned) OrionColors.EmeraldSuccess else OrionColors.TextSecondary)
                                    }
                                }
                            }
                            item {
                                Text("Trophies", style = MaterialTheme.typography.titleMedium, color = accent)
                            }
                            items(GameData.ACHIEVEMENTS_CATALOG) { ach ->
                                val unlocked = achievements.any { it.id == ach.id }
                                Surface(color = OrionColors.SurfaceElevated, border = BorderStroke(1.dp, if (unlocked) OrionColors.EmeraldSuccess else OrionColors.BorderSubtle), shape = RoundedCornerShape(8.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth().padding(10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = if (unlocked) OrionColors.AmberGold else OrionColors.TextSecondary)
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(ach.title, fontWeight = FontWeight.Bold, color = if (unlocked) OrionColors.EmeraldSuccess else OrionColors.TextSecondary)
                                            Text(ach.description, fontSize = 12.sp, color = OrionColors.TextSecondary)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LogArchiveDialog(logs: List<EventLogEntity>, onDismiss: () -> Unit) {
    val accent = LocalHudAccent.current
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.fillMaxWidth(0.94f).fillMaxHeight(0.8f),
            color = OrionColors.PanelSlate,
            border = BorderStroke(1.dp, OrionColors.AmberGold.copy(alpha = 0.6f)),
            shape = RoundedCornerShape(14.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.History, contentDescription = null, tint = OrionColors.AmberGold)
                        Text("IMPERIAL CHRONICLE ARCHIVE", style = MaterialTheme.typography.titleMedium, color = OrionColors.AmberGold)
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Close")
                    }
                }
                if (logs.isEmpty()) {
                    Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Text("No archived dispatches yet.", color = OrionColors.TextSecondary)
                    }
                } else {
                    LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(logs, key = { it.id }) { log ->
                            Surface(color = OrionColors.SurfaceElevated, border = BorderStroke(1.dp, OrionColors.BorderSubtle), shape = RoundedCornerShape(8.dp)) {
                                Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text("TURN ${log.turn} • ${log.category}", style = MonoNumericStyle.copy(fontSize = 11.sp), color = if (log.category == "EVENT") OrionColors.AmberGold else accent)
                                    Text(log.message, style = MaterialTheme.typography.bodyMedium, fontSize = 13.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun GameOverDialog(
    isVictory: Boolean,
    victoryType: String?,
    winnerName: String?,
    turn: Int,
    onReturnToTitle: () -> Unit
) {
    val str = LocalAppStrings.current
    Dialog(onDismissRequest = {}) {
        Surface(
            color = OrionColors.PanelSlate,
            border = BorderStroke(2.dp, if (isVictory) OrionColors.EmeraldSuccess else OrionColors.CrimsonDanger),
            shape = RoundedCornerShape(14.dp)
        ) {
            Column(modifier = Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = if (isVictory) (victoryType?.uppercase() ?: str.victory) else str.defeat,
                    style = MaterialTheme.typography.headlineMedium,
                    color = if (isVictory) OrionColors.EmeraldSuccess else OrionColors.CrimsonDanger
                )
                if (!isVictory && winnerName != null) {
                    Text(
                        text = "$winnerName won the campaign.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = OrionColors.TextSecondary
                    )
                }
                Text(
                    text = when {
                        isVictory -> "Your civilization achieved total victory by Turn $turn."
                        victoryType != null && victoryType != "Defeat" -> "$victoryType by Turn $turn."
                        else -> "All imperial colonies were lost by Turn $turn."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = OrionColors.TextSecondary
                )
                Button(onClick = onReturnToTitle, modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp)) {
                    Text(str.quitToTitle, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
