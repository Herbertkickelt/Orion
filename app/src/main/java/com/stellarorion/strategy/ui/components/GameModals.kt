package com.stellarorion.strategy.ui.components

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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Save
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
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
import com.stellarorion.strategy.ui.theme.LocalHudAccent
import com.stellarorion.strategy.ui.theme.MonoNumericStyle
import com.stellarorion.strategy.ui.theme.OrionColors
import com.stellarorion.strategy.ui.theme.portraitResForRace
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max

@Composable
fun TacticalCombatDialog(
    combat: CombatState,
    playerEmpireId: String,
    selectedUnitId: String?,
    onSelectUnit: (String) -> Unit,
    onMoveUnit: (Int, Int) -> Unit,
    onAttackTarget: (String) -> Unit,
    onEndTacticalTurn: () -> Unit,
    onConcludeCombat: () -> Unit
) {
    val accent = LocalHudAccent.current
    val playerUnits = combat.units.filter { it.empireId == playerEmpireId }
    val enemyUnits = combat.units.filter { it.empireId != playerEmpireId }
    val activeAttacker = playerUnits.firstOrNull { it.id == selectedUnitId }
    var gridSize by remember { mutableStateOf(IntSize(1, 1)) }

    Dialog(onDismissRequest = {}, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.fillMaxWidth(0.95f).fillMaxHeight(0.9f),
            color = OrionColors.PanelSlate,
            border = BorderStroke(1.5.dp, OrionColors.AmberGold),
            shape = RoundedCornerShape(14.dp)
        ) {
            Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text("ORBITAL TACTICAL COMBAT", style = MaterialTheme.typography.titleMedium, color = OrionColors.AmberGold)
                        Text("Turn ${combat.turn} • Tap cell to MOVE or enemy ship to FIRE", style = MaterialTheme.typography.labelMedium)
                    }
                    if (combat.isFinished) {
                        Text(
                            text = if (combat.winner == playerEmpireId) "VICTORY" else "DEFEAT",
                            style = MaterialTheme.typography.titleMedium,
                            color = if (combat.winner == playerEmpireId) OrionColors.EmeraldSuccess else OrionColors.CrimsonDanger
                        )
                    }
                }

                // Interactive 10x7 Tactical Orbital Grid
                Surface(
                    modifier = Modifier.fillMaxWidth().height(165.dp).onSizeChanged { gridSize = it },
                    color = OrionColors.SpaceBlack,
                    border = BorderStroke(1.dp, OrionColors.BorderSubtle),
                    shape = RoundedCornerShape(8.dp)
                ) {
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
                                        else onAttackTarget(tappedUnit.id)
                                    } else {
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
                            drawLine(OrionColors.BorderSubtle.copy(alpha = 0.4f), Offset(c * cellW, 0f), Offset(c * cellW, size.height), 1f)
                        }
                        for (r in 1 until rows) {
                            drawLine(OrionColors.BorderSubtle.copy(alpha = 0.4f), Offset(0f, r * cellH), Offset(size.width, r * cellH), 1f)
                        }

                        // Highlight valid movement cells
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

                        // Laser Beam trace
                        if (combat.lastBeamFromX != null && combat.lastBeamFromY != null &&
                            combat.lastBeamToX != null && combat.lastBeamToY != null
                        ) {
                            val from = Offset((combat.lastBeamFromX + 0.5f) * cellW, (combat.lastBeamFromY + 0.5f) * cellH)
                            val to = Offset((combat.lastBeamToX + 0.5f) * cellW, (combat.lastBeamToY + 0.5f) * cellH)
                            drawLine(OrionColors.AmberGold, from, to, strokeWidth = 5f)
                            drawLine(Color.White, from, to, strokeWidth = 2f)
                        }

                        combat.units.forEach { u ->
                            val cx = (u.x + 0.5f) * cellW
                            val cy = (u.y + 0.5f) * cellH
                            val isFriendly = u.empireId == playerEmpireId
                            val isSelected = u.id == selectedUnitId
                            val color = if (isFriendly) accent else OrionColors.CrimsonDanger

                            if (isSelected) {
                                drawCircle(color = accent.copy(alpha = 0.28f), radius = 21f, center = Offset(cx, cy))
                            }
                            if (u.shield > 0) {
                                drawCircle(color = Color(0xFF38BDF8).copy(alpha = 0.65f), radius = 15f, center = Offset(cx, cy), style = Stroke(width = 2f))
                            }

                            // Directional ship hull triangle
                            val dir = if (isFriendly) 1f else -1f
                            val shipPath = Path().apply {
                                moveTo(cx + 11f * dir, cy)
                                lineTo(cx - 8f * dir, cy - 8f)
                                lineTo(cx - 8f * dir, cy + 8f)
                                close()
                            }
                            drawPath(path = shipPath, color = if (u.empStunned) OrionColors.IndigoAccent else color)
                        }
                    }
                }

                // Fleets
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
                                    Text(u.name, fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("HP ${u.hp}/${u.maxHp} • SHD ${u.shield} • RNG ${u.range}", style = MonoNumericStyle.copy(fontSize = 10.sp), color = OrionColors.EmeraldSuccess)
                                    Text(
                                        text = buildString {
                                            append(if (u.hasMoved) "MOVED " else "SPD ${u.speed} ")
                                            append(if (u.hasActed) "• FIRED" else "• READY")
                                        },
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
                            val canFire = activeAttacker != null && !activeAttacker.hasActed && !activeAttacker.empStunned && !combat.isFinished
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
                                    Text("HP ${enemy.hp}/${enemy.maxHp} • SHD ${enemy.shield}", style = MonoNumericStyle.copy(fontSize = 10.sp), color = OrionColors.CrimsonDanger)
                                }
                            }
                        }
                    }
                }

                // Log
                Surface(modifier = Modifier.fillMaxWidth().height(84.dp), color = OrionColors.SpaceBlack, border = BorderStroke(1.dp, OrionColors.BorderSubtle), shape = RoundedCornerShape(8.dp)) {
                    LazyColumn(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        items(combat.log.takeLast(8)) { entry ->
                            Text(entry, style = MonoNumericStyle.copy(fontSize = 11.sp), color = OrionColors.TextSecondary)
                        }
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (!combat.isFinished) {
                        Button(
                            onClick = onEndTacticalTurn,
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = OrionColors.AmberGold, contentColor = Color(0xFF1A1000))
                        ) {
                            Text("End Tactical Turn", fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(onClick = onConcludeCombat, modifier = Modifier.heightIn(min = 48.dp)) {
                            Text("Disengage")
                        }
                    } else {
                        Button(
                            onClick = onConcludeCombat,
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
fun InvasionDialog(
    invasion: InvasionState,
    onStepInvasion: () -> Unit,
    onConcludeInvasion: () -> Unit
) {
    val accent = LocalHudAccent.current
    Dialog(onDismissRequest = {}) {
        Surface(color = OrionColors.PanelSlate, border = BorderStroke(1.5.dp, OrionColors.CrimsonDanger), shape = RoundedCornerShape(14.dp)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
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

                Surface(modifier = Modifier.fillMaxWidth().height(120.dp), color = OrionColors.SpaceBlack, border = BorderStroke(1.dp, OrionColors.BorderSubtle), shape = RoundedCornerShape(8.dp)) {
                    LazyColumn(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        items(invasion.log) { line ->
                            Text(line, style = MonoNumericStyle.copy(fontSize = 11.sp), color = OrionColors.TextSecondary)
                        }
                    }
                }

                if (!invasion.isFinished) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = onStepInvasion,
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = OrionColors.CrimsonDanger, contentColor = Color.White)
                        ) {
                            Text("Launch Assault Wave", fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(onClick = onConcludeInvasion, modifier = Modifier.heightIn(min = 48.dp)) {
                            Text("Abort")
                        }
                    }
                } else {
                    Button(
                        onClick = onConcludeInvasion,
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
fun EventDialog(event: RandomEvent, onDismiss: () -> Unit) {
    val accent = LocalHudAccent.current
    Dialog(onDismissRequest = onDismiss) {
        Surface(color = OrionColors.PanelSlate, border = BorderStroke(1.5.dp, OrionColors.AmberGold), shape = RoundedCornerShape(14.dp)) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("GALACTIC DISPATCH", style = MaterialTheme.typography.labelMedium, color = OrionColors.AmberGold)
                Text(event.title, style = MaterialTheme.typography.headlineMedium)
                Text(event.description, style = MaterialTheme.typography.bodyMedium, color = OrionColors.TextSecondary)
                Button(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color(0xFF021017))
                ) {
                    Text("Acknowledge Directive", fontWeight = FontWeight.Bold)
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
    Dialog(onDismissRequest = {}) {
        Surface(color = OrionColors.PanelSlate, border = BorderStroke(2.dp, accent), shape = RoundedCornerShape(16.dp)) {
            Column(modifier = Modifier.padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text("HOTSEAT COMMAND HANDOFF", style = MaterialTheme.typography.labelMedium, color = OrionColors.AmberGold)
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
                    Text("Assume Imperial Command", fontWeight = FontWeight.Bold)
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
    Dialog(onDismissRequest = onDismiss) {
        Surface(color = OrionColors.PanelSlate, border = BorderStroke(1.dp, accent.copy(alpha = 0.7f)), shape = RoundedCornerShape(14.dp)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("TURN $turn COMMAND DIGEST", style = MaterialTheme.typography.titleMedium, color = accent)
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
                    Text("Continue Campaign", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun SaveLoadDialog(
    slots: List<SaveSlotEntity>,
    canSaveCurrentGame: Boolean,
    onSaveSlot: (Int) -> Unit,
    onLoadSlot: (Int) -> Unit,
    onExportJson: () -> String,
    onImportJson: (String) -> Boolean,
    onDismiss: () -> Unit
) {
    val accent = LocalHudAccent.current
    val clipboard = LocalClipboardManager.current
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
                            Text("CAMPAIGN ARCHIVES & SYNC", style = MaterialTheme.typography.titleMedium, color = accent)
                        }
                        IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Default.Close, contentDescription = "Close")
                        }
                    }
                }

                items((1..3).toList()) { slotId ->
                    val existing = slots.firstOrNull { it.slotId == slotId }
                    Surface(color = OrionColors.SurfaceElevated, border = BorderStroke(1.dp, OrionColors.BorderSubtle), shape = RoundedCornerShape(10.dp)) {
                        Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Slot $slotId", fontWeight = FontWeight.Bold, color = OrionColors.AmberGold)
                                if (existing != null) Text(formatter.format(Date(existing.updatedAt)), style = MonoNumericStyle.copy(fontSize = 11.sp), color = OrionColors.TextSecondary)
                            }
                            Text(
                                text = existing?.let { "${it.empireName} (${it.raceName}) • Turn ${it.turn} • ${it.treasuryBc} BC" } ?: "Empty Orbital Archive Slot",
                                style = MonoNumericStyle.copy(fontSize = 12.sp),
                                color = if (existing != null) OrionColors.TextPrimary else OrionColors.TextSecondary
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (canSaveCurrentGame) {
                                    Button(onClick = { onSaveSlot(slotId) }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                                        Text(if (existing == null) "Save Game" else "Overwrite")
                                    }
                                }
                                OutlinedButton(
                                    onClick = { onLoadSlot(slotId); onDismiss() },
                                    enabled = existing != null,
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                ) {
                                    Text("Load")
                                }
                            }
                        }
                    }
                }

                item {
                    OutlinedButton(onClick = { showCrossPlatform = !showCrossPlatform }, modifier = Modifier.fillMaxWidth().heightIn(min = 46.dp)) {
                        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Cross-Platform JSON Sync (Android / Linux / Windows)")
                    }
                }

                if (showCrossPlatform) {
                    item {
                        Surface(color = OrionColors.SurfaceElevated, shape = RoundedCornerShape(10.dp)) {
                            Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (canSaveCurrentGame) {
                                    Button(
                                        onClick = { clipboard.setText(AnnotatedString(onExportJson())) },
                                        modifier = Modifier.fillMaxWidth().heightIn(min = 46.dp)
                                    ) {
                                        Text("Copy Campaign JSON to Clipboard")
                                    }
                                }
                                OutlinedTextField(
                                    value = importText,
                                    onValueChange = { importText = it },
                                    label = { Text("Paste Cross-Platform Campaign JSON") },
                                    maxLines = 4,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Button(
                                    onClick = { if (onImportJson(importText)) onDismiss() },
                                    enabled = importText.isNotBlank(),
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 46.dp)
                                ) {
                                    Text("Import JSON Campaign")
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
    onSetTheme: (HudThemeMode) -> Unit,
    onDismiss: () -> Unit
) {
    val accent = LocalHudAccent.current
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

                // HUD Theme Selector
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
                    listOf("Races (28)", "Hulls (8)", "Tech", "Trophies").forEachIndexed { idx, title ->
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
                                        Text("${r.name} [${r.category.displayName}]", fontWeight = FontWeight.Bold, color = Color(r.colorHex))
                                        Text("Leader: ${r.leader}", style = MaterialTheme.typography.labelMedium)
                                        Text(r.description, style = MaterialTheme.typography.bodyMedium, fontSize = 12.sp, color = OrionColors.TextSecondary)
                                        r.subspecies.forEach { sub ->
                                            Text("• ${sub.name}: ${sub.pros} / ${sub.cons}", fontSize = 11.sp, color = OrionColors.AmberGold)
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
                                    Text("${t.name} (${t.category.displayName})", fontWeight = FontWeight.Bold, color = accent)
                                    Text(t.description, fontSize = 12.sp, color = OrionColors.TextSecondary)
                                }
                            }
                        }
                        else -> items(GameData.ACHIEVEMENTS_CATALOG) { ach ->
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
fun GameOverDialog(isVictory: Boolean, turn: Int, onReturnToTitle: () -> Unit) {
    Dialog(onDismissRequest = {}) {
        Surface(
            color = OrionColors.PanelSlate,
            border = BorderStroke(2.dp, if (isVictory) OrionColors.EmeraldSuccess else OrionColors.CrimsonDanger),
            shape = RoundedCornerShape(14.dp)
        ) {
            Column(modifier = Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = if (isVictory) "GALACTIC HEGEMONY ACHIEVED" else "EMPIRE COLLAPSED",
                    style = MaterialTheme.typography.headlineMedium,
                    color = if (isVictory) OrionColors.EmeraldSuccess else OrionColors.CrimsonDanger
                )
                Text(
                    text = if (isVictory) "Your fleets dominate over 70% of all charted worlds by Turn $turn." else "All imperial colonies were lost by Turn $turn.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = OrionColors.TextSecondary
                )
                Button(onClick = onReturnToTitle, modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp)) {
                    Text("Return to Command Setup", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
