package com.stellarorion.strategy.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.stellarorion.strategy.R
import com.stellarorion.strategy.data.GameData
import com.stellarorion.strategy.data.local.EventLogEntity
import com.stellarorion.strategy.data.local.SaveSlotEntity
import com.stellarorion.strategy.domain.model.*
import com.stellarorion.strategy.ui.theme.MonoNumericStyle
import com.stellarorion.strategy.ui.theme.OrionColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun TacticalCombatDialog(
    combat: CombatState,
    playerEmpireId: String,
    selectedUnitId: String?,
    onSelectUnit: (String) -> Unit,
    onAttackTarget: (String) -> Unit,
    onEndTacticalTurn: () -> Unit,
    onConcludeCombat: () -> Unit
) {
    val playerUnits = combat.units.filter { it.empireId == playerEmpireId }
    val enemyUnits = combat.units.filter { it.empireId != playerEmpireId }
    val activeAttacker = playerUnits.firstOrNull { it.id == selectedUnitId }

    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.88f),
            color = OrionColors.PanelSlate,
            border = BorderStroke(1.5.dp, OrionColors.AmberGold),
            shape = RoundedCornerShape(14.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("ORBITAL TACTICAL COMBAT", style = MaterialTheme.typography.titleMedium, color = OrionColors.AmberGold)
                        Text("Turn ${combat.turn} • Sector ${combat.systemId.uppercase()}", style = MaterialTheme.typography.labelMedium)
                    }
                    if (combat.isFinished) {
                        Text(
                            text = if (combat.winner == playerEmpireId) "VICTORY" else "DEFEAT",
                            style = MaterialTheme.typography.titleMedium,
                            color = if (combat.winner == playerEmpireId) OrionColors.EmeraldSuccess else OrionColors.CrimsonDanger
                        )
                    }
                }

                // Tactical Orbital Grid Visualization
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp),
                    color = OrionColors.SpaceBlack,
                    border = BorderStroke(1.dp, OrionColors.BorderSubtle),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val cols = 10
                        val rows = 7
                        val cellW = size.width / cols
                        val cellH = size.height / rows

                        for (c in 1 until cols) {
                            drawLine(
                                color = OrionColors.BorderSubtle.copy(alpha = 0.45f),
                                start = Offset(c * cellW, 0f),
                                end = Offset(c * cellW, size.height),
                                strokeWidth = 1f
                            )
                        }
                        for (r in 1 until rows) {
                            drawLine(
                                color = OrionColors.BorderSubtle.copy(alpha = 0.45f),
                                start = Offset(0f, r * cellH),
                                end = Offset(size.width, r * cellH),
                                strokeWidth = 1f
                            )
                        }

                        combat.units.forEach { u ->
                            val cx = (u.x + 0.5f) * cellW
                            val cy = (u.y + 0.5f) * cellH
                            val isFriendly = u.empireId == playerEmpireId
                            val isSelected = u.id == selectedUnitId
                            if (isSelected) {
                                drawCircle(
                                    color = OrionColors.LaserCyan.copy(alpha = 0.3f),
                                    radius = 22f,
                                    center = Offset(cx, cy)
                                )
                            }
                            drawCircle(
                                color = if (isFriendly) OrionColors.LaserCyan else OrionColors.CrimsonDanger,
                                radius = 11f,
                                center = Offset(cx, cy)
                            )
                        }
                    }
                }

                // Units side-by-side / scrollable
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        item {
                            Text("ALLIED FLEET", style = MaterialTheme.typography.labelMedium, color = OrionColors.LaserCyan)
                        }
                        items(playerUnits, key = { it.id }) { u ->
                            val selected = u.id == selectedUnitId
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(enabled = !u.hasActed && !combat.isFinished) { onSelectUnit(u.id) },
                                color = if (selected) OrionColors.LaserCyan.copy(alpha = 0.2f) else OrionColors.SurfaceElevated,
                                border = BorderStroke(1.dp, if (selected) OrionColors.LaserCyan else OrionColors.BorderSubtle),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text(u.name, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        "HP ${u.hp}/${u.maxHp} • ATK ${u.attack}",
                                        style = MonoNumericStyle.copy(fontSize = 11.sp),
                                        color = OrionColors.EmeraldSuccess
                                    )
                                    if (u.hasActed) {
                                        Text("FIRED", style = MaterialTheme.typography.labelMedium, color = OrionColors.TextSecondary)
                                    }
                                }
                            }
                        }
                    }

                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        item {
                            Text("HOSTILE FORCES (TAP TO FIRE)", style = MaterialTheme.typography.labelMedium, color = OrionColors.CrimsonDanger)
                        }
                        items(enemyUnits, key = { it.id }) { enemy ->
                            val canFire = activeAttacker != null && !activeAttacker.hasActed && !combat.isFinished
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(enabled = canFire) { onAttackTarget(enemy.id) },
                                color = OrionColors.SurfaceElevated,
                                border = BorderStroke(1.dp, if (canFire) OrionColors.CrimsonDanger else OrionColors.BorderSubtle),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(enemy.name, fontWeight = FontWeight.Bold, fontSize = 13.sp, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        if (canFire) {
                                            Icon(Icons.Default.FlashOn, contentDescription = "Target", tint = OrionColors.AmberGold, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                    Text(
                                        "HP ${enemy.hp}/${enemy.maxHp} • DEF ${enemy.defense}",
                                        style = MonoNumericStyle.copy(fontSize = 11.sp),
                                        color = OrionColors.CrimsonDanger
                                    )
                                }
                            }
                        }
                    }
                }

                // Combat Log
                Surface(
                    modifier = Modifier.fillMaxWidth().height(90.dp),
                    color = OrionColors.SpaceBlack,
                    border = BorderStroke(1.dp, OrionColors.BorderSubtle),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    LazyColumn(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        items(combat.log.takeLast(8)) { entry ->
                            Text(entry, style = MonoNumericStyle.copy(fontSize = 11.sp), color = OrionColors.TextSecondary)
                        }
                    }
                }

                // Actions
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (!combat.isFinished) {
                        Button(
                            onClick = onEndTacticalTurn,
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = OrionColors.AmberGold, contentColor = Color(0xFF1A1000))
                        ) {
                            Text("End Tactical Turn", fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = onConcludeCombat,
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("Disengage")
                        }
                    } else {
                        Button(
                            onClick = onConcludeCombat,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = OrionColors.LaserCyan, contentColor = Color(0xFF021017))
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
    Dialog(onDismissRequest = {}) {
        Surface(
            color = OrionColors.PanelSlate,
            border = BorderStroke(1.5.dp, OrionColors.CrimsonDanger),
            shape = RoundedCornerShape(14.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.Shield, contentDescription = null, tint = OrionColors.CrimsonDanger)
                    Text("PLANETARY GROUND INVASION", style = MaterialTheme.typography.titleMedium, color = OrionColors.CrimsonDanger)
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(
                        modifier = Modifier.weight(1f),
                        color = OrionColors.SurfaceElevated,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("IMPERIAL TROOPS", style = MaterialTheme.typography.labelMedium, color = OrionColors.LaserCyan)
                            Text("${invasion.attackerTroops}", style = MonoNumericStyle.copy(fontSize = 24.sp), color = OrionColors.LaserCyan)
                        }
                    }
                    Surface(
                        modifier = Modifier.weight(1f),
                        color = OrionColors.SurfaceElevated,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("GARRISON", style = MaterialTheme.typography.labelMedium, color = OrionColors.CrimsonDanger)
                            Text("${invasion.defenderTroops}", style = MonoNumericStyle.copy(fontSize = 24.sp), color = OrionColors.CrimsonDanger)
                        }
                    }
                }

                Surface(
                    modifier = Modifier.fillMaxWidth().height(120.dp),
                    color = OrionColors.SpaceBlack,
                    border = BorderStroke(1.dp, OrionColors.BorderSubtle),
                    shape = RoundedCornerShape(8.dp)
                ) {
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
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (invasion.success) OrionColors.EmeraldSuccess else OrionColors.AmberGold,
                            contentColor = Color.Black
                        )
                    ) {
                        Text(
                            if (invasion.success) "Claim Colony for Empire" else "Withdraw Remaining Forces",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun EventDialog(
    event: RandomEvent,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            color = OrionColors.PanelSlate,
            border = BorderStroke(1.5.dp, OrionColors.AmberGold),
            shape = RoundedCornerShape(14.dp)
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("GALACTIC DISPATCH", style = MaterialTheme.typography.labelMedium, color = OrionColors.AmberGold)
                Text(event.title, style = MaterialTheme.typography.headlineMedium)
                Text(event.description, style = MaterialTheme.typography.bodyMedium, color = OrionColors.TextSecondary)
                Button(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = OrionColors.LaserCyan, contentColor = Color(0xFF021017))
                ) {
                    Text("Acknowledge Directive", fontWeight = FontWeight.Bold)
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
    onDismiss: () -> Unit
) {
    val formatter = remember { SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            color = OrionColors.PanelSlate,
            border = BorderStroke(1.5.dp, OrionColors.LaserCyan.copy(alpha = 0.7f)),
            shape = RoundedCornerShape(14.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Save, contentDescription = null, tint = OrionColors.LaserCyan)
                        Text("ROOM SQLITE SAVE SLOTS", style = MaterialTheme.typography.titleMedium, color = OrionColors.LaserCyan)
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Close")
                    }
                }

                (1..3).forEach { slotId ->
                    val existing = slots.firstOrNull { it.slotId == slotId }
                    Surface(
                        color = OrionColors.SurfaceElevated,
                        border = BorderStroke(1.dp, OrionColors.BorderSubtle),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Slot $slotId", fontWeight = FontWeight.Bold, color = OrionColors.AmberGold)
                                if (existing != null) {
                                    Text(
                                        formatter.format(Date(existing.updatedAt)),
                                        style = MonoNumericStyle.copy(fontSize = 11.sp),
                                        color = OrionColors.TextSecondary
                                    )
                                }
                            }
                            if (existing != null) {
                                Text(
                                    "${existing.empireName} (${existing.raceName}) • Turn ${existing.turn} • ${existing.treasuryBc} BC",
                                    style = MonoNumericStyle.copy(fontSize = 12.sp),
                                    color = OrionColors.TextPrimary
                                )
                            } else {
                                Text("Empty Orbital Archive Slot", color = OrionColors.TextSecondary)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (canSaveCurrentGame) {
                                    Button(
                                        onClick = { onSaveSlot(slotId) },
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                    ) {
                                        Text(if (existing == null) "Save Game" else "Overwrite")
                                    }
                                }
                                OutlinedButton(
                                    onClick = {
                                        onLoadSlot(slotId)
                                        onDismiss()
                                    },
                                    enabled = existing != null,
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                ) {
                                    Text("Load")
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
fun CodexDialog(onDismiss: () -> Unit) {
    var tab by remember { mutableIntStateOf(0) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .fillMaxHeight(0.84f),
            color = OrionColors.PanelSlate,
            border = BorderStroke(1.dp, OrionColors.LaserCyan.copy(alpha = 0.7f)),
            shape = RoundedCornerShape(14.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.MenuBook, contentDescription = null, tint = OrionColors.LaserCyan)
                        Text("GALACTIC CODEX ENCYCLOPEDIA", style = MaterialTheme.typography.titleMedium, color = OrionColors.LaserCyan)
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Close")
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Civilizations", "Ship Hulls", "Tech Tree").forEachIndexed { idx, title ->
                        OutlinedButton(
                            onClick = { tab = idx },
                            modifier = Modifier.weight(1f).heightIn(min = 44.dp),
                            border = BorderStroke(1.dp, if (tab == idx) OrionColors.LaserCyan else OrionColors.BorderSubtle)
                        ) {
                            Text(title, fontSize = 12.sp, color = if (tab == idx) OrionColors.LaserCyan else OrionColors.TextSecondary)
                        }
                    }
                }

                LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    when (tab) {
                        0 -> items(RaceId.entries) { rId ->
                            val r = GameData.RACES.getValue(rId)
                            Surface(color = OrionColors.SurfaceElevated, shape = RoundedCornerShape(8.dp)) {
                                Row(modifier = Modifier.padding(10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    val portrait = when (rId) {
                                        RaceId.TERRAN -> R.drawable.race_terran_portrait
                                        RaceId.MECHANOID -> R.drawable.race_mechanoid_portrait
                                        else -> null
                                    }
                                    if (portrait != null) {
                                        Image(
                                            painter = painterResource(portrait),
                                            contentDescription = r.name,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.size(54.dp).clip(RoundedCornerShape(8.dp))
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(r.name, fontWeight = FontWeight.Bold, color = Color(r.colorHex))
                                        Text("Leader: ${r.leader}", style = MaterialTheme.typography.labelMedium)
                                        Text(r.description, style = MaterialTheme.typography.bodyMedium, fontSize = 12.sp, color = OrionColors.TextSecondary)
                                    }
                                }
                            }
                        }
                        1 -> items(HullSize.entries) { hId ->
                            val h = GameData.SHIP_HULLS.getValue(hId)
                            Surface(color = OrionColors.SurfaceElevated, shape = RoundedCornerShape(8.dp)) {
                                Column(modifier = Modifier.fillMaxWidth().padding(10.dp)) {
                                    Text(h.name, fontWeight = FontWeight.Bold, color = OrionColors.AmberGold)
                                    Text(
                                        "HP ${h.hp} • Space ${h.space} • Slots ${h.defaultSlots} • Base Cost ${h.cost} PROD",
                                        style = MonoNumericStyle.copy(fontSize = 12.sp),
                                        color = OrionColors.TextSecondary
                                    )
                                }
                            }
                        }
                        else -> items(GameData.TECHNOLOGIES) { t ->
                            Surface(color = OrionColors.SurfaceElevated, shape = RoundedCornerShape(8.dp)) {
                                Column(modifier = Modifier.fillMaxWidth().padding(10.dp)) {
                                    Text("${t.name} (${t.category.displayName})", fontWeight = FontWeight.Bold, color = OrionColors.LaserCyan)
                                    Text(t.description, fontSize = 12.sp, color = OrionColors.TextSecondary)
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
fun LogArchiveDialog(
    logs: List<EventLogEntity>,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .fillMaxHeight(0.8f),
            color = OrionColors.PanelSlate,
            border = BorderStroke(1.dp, OrionColors.AmberGold.copy(alpha = 0.6f)),
            shape = RoundedCornerShape(14.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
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
                            Surface(
                                color = OrionColors.SurfaceElevated,
                                border = BorderStroke(1.dp, OrionColors.BorderSubtle),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        "TURN ${log.turn} • ${log.category}",
                                        style = MonoNumericStyle.copy(fontSize = 11.sp),
                                        color = if (log.category == "EVENT") OrionColors.AmberGold else OrionColors.LaserCyan
                                    )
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
    turn: Int,
    onReturnToTitle: () -> Unit
) {
    Dialog(onDismissRequest = {}) {
        Surface(
            color = OrionColors.PanelSlate,
            border = BorderStroke(2.dp, if (isVictory) OrionColors.EmeraldSuccess else OrionColors.CrimsonDanger),
            shape = RoundedCornerShape(14.dp)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = if (isVictory) "GALACTIC HEGEMONY ACHIEVED" else "EMPIRE COLLAPSED",
                    style = MaterialTheme.typography.headlineMedium,
                    color = if (isVictory) OrionColors.EmeraldSuccess else OrionColors.CrimsonDanger
                )
                Text(
                    text = if (isVictory) {
                        "Your fleets dominate over 70% of all charted worlds by Turn $turn."
                    } else {
                        "All imperial colonies were lost by Turn $turn."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = OrionColors.TextSecondary
                )
                Button(
                    onClick = onReturnToTitle,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp)
                ) {
                    Text("Return to Command Setup", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
