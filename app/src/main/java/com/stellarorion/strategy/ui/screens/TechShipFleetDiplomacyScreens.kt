package com.stellarorion.strategy.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stellarorion.strategy.R
import com.stellarorion.strategy.data.GameData
import com.stellarorion.strategy.domain.model.*
import com.stellarorion.strategy.ui.theme.MonoNumericStyle
import com.stellarorion.strategy.ui.theme.OrionColors

@Composable
fun TechTreeScreen(
    gameState: GameState,
    onSelectResearch: (String) -> Unit
) {
    val player = gameState.empires.firstOrNull { it.id == gameState.playerEmpireId } ?: return
    var selectedCategory by remember { mutableStateOf<TechCategory?>(null) }

    val techs = remember(selectedCategory) {
        if (selectedCategory == null) GameData.TECHNOLOGIES
        else GameData.TECHNOLOGIES.filter { it.category == selectedCategory }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Active Research Banner
        val activeTech = GameData.TECHNOLOGIES.firstOrNull { it.id == player.currentTechId }
        Surface(
            color = OrionColors.PanelSlate,
            border = BorderStroke(1.dp, OrionColors.LaserCyan.copy(alpha = 0.5f)),
            shape = RoundedCornerShape(10.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("ACTIVE RESEARCH PROJECT", style = MaterialTheme.typography.labelMedium, color = OrionColors.LaserCyan)
                    Text(
                        text = "${player.researchedTechs.size} / ${GameData.TECHNOLOGIES.size} COMPLETED",
                        style = MonoNumericStyle.copy(fontSize = 11.sp),
                        color = OrionColors.EmeraldSuccess
                    )
                }
                if (activeTech != null) {
                    val curProg = player.techProgress[activeTech.id] ?: 0
                    val frac = (curProg.toFloat() / activeTech.cost.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(activeTech.name, fontWeight = FontWeight.Bold)
                        Text("$curProg / ${activeTech.cost} RP", style = MonoNumericStyle, color = OrionColors.LaserCyan)
                    }
                    LinearProgressIndicator(
                        progress = { frac },
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                        color = OrionColors.LaserCyan,
                        trackColor = OrionColors.SurfaceElevated
                    )
                } else {
                    Text("No active research selected. Pick a discipline below.", color = OrionColors.TextSecondary)
                }
            }
        }

        // Category filter row
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FilterTabButton(
                label = "All (${GameData.TECHNOLOGIES.size})",
                selected = selectedCategory == null,
                onClick = { selectedCategory = null }
            )
            TechCategory.entries.forEach { cat ->
                FilterTabButton(
                    label = cat.displayName,
                    selected = selectedCategory == cat,
                    onClick = { selectedCategory = cat }
                )
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 16.dp)
        ) {
            items(techs, key = { it.id }) { tech ->
                val researched = player.researchedTechs.contains(tech.id)
                val active = player.currentTechId == tech.id
                val unlocked = tech.prereqs.all { player.researchedTechs.contains(it) }
                val progress = player.techProgress[tech.id] ?: 0

                Surface(
                    color = OrionColors.PanelSlate,
                    border = BorderStroke(
                        1.dp,
                        when {
                            researched -> OrionColors.EmeraldSuccess.copy(alpha = 0.55f)
                            active -> OrionColors.LaserCyan
                            else -> OrionColors.BorderSubtle
                        }
                    ),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "[T${tech.tier}] ${tech.name}",
                                fontWeight = FontWeight.Bold,
                                color = OrionColors.TextPrimary
                            )
                            Text(tech.category.displayName, style = MaterialTheme.typography.labelMedium, color = OrionColors.AmberGold)
                            Text(tech.description, style = MaterialTheme.typography.bodyMedium, fontSize = 12.sp, color = OrionColors.TextSecondary)
                            Text(
                                text = "Cost: ${tech.cost} RP  •  Progress: $progress RP",
                                style = MonoNumericStyle.copy(fontSize = 11.sp),
                                color = OrionColors.LaserCyan
                            )
                        }

                        when {
                            researched -> {
                                Icon(Icons.Default.CheckCircle, contentDescription = "Researched", tint = OrionColors.EmeraldSuccess)
                            }
                            active -> {
                                Text("RESEARCHING", style = MaterialTheme.typography.labelMedium, color = OrionColors.LaserCyan)
                            }
                            !unlocked -> {
                                Text("LOCKED", style = MaterialTheme.typography.labelMedium, color = OrionColors.TextSecondary)
                            }
                            else -> {
                                Button(
                                    onClick = { onSelectResearch(tech.id) },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Icon(Icons.Default.Science, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Select")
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
private fun FilterTabButton(label: String, selected: Boolean, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier.heightIn(min = 44.dp),
        border = BorderStroke(1.dp, if (selected) OrionColors.LaserCyan else OrionColors.BorderSubtle),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = if (selected) OrionColors.LaserCyan.copy(alpha = 0.16f) else OrionColors.PanelSlate
        ),
        contentPadding = PaddingValues(horizontal = 12.dp)
    ) {
        Text(label, fontSize = 12.sp, color = if (selected) OrionColors.LaserCyan else OrionColors.TextSecondary)
    }
}

@Composable
fun ShipDesignerScreen(
    gameState: GameState,
    onSaveDesign: (String, HullSize, List<String>, Int, Int, Int, Int) -> Unit
) {
    val player = gameState.empires.firstOrNull { it.id == gameState.playerEmpireId } ?: return
    var selectedHullSize by remember { mutableStateOf(HullSize.DESTROYER) }
    var designName by remember { mutableStateOf("Valkyrie Mk-II") }
    var equippedIds by remember { mutableStateOf(listOf("engine_nuclear", "armor_titanium", "weapon_laser")) }

    val hull = GameData.SHIP_HULLS.getValue(selectedHullSize)
    val equippedComponents = equippedIds.mapNotNull { id -> GameData.SHIP_COMPONENTS.firstOrNull { it.id == id } }
    val usedSpace = equippedComponents.sumOf { it.space }
    val attack = equippedComponents.filter { it.type == ComponentType.WEAPON }.sumOf { it.power } +
        equippedComponents.filter { it.type == ComponentType.COMPUTER }.sumOf { it.power / 2 }
    val defense = equippedComponents.filter { it.type == ComponentType.SHIELD || it.type == ComponentType.ARMOR }.sumOf { it.power }
    val totalHp = hull.hp + equippedComponents.filter { it.type == ComponentType.ARMOR }.sumOf { it.power }
    val totalCost = hull.cost + equippedComponents.sumOf { it.cost }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 18.dp)
    ) {
        // Warship Preview Banner
        item {
            Surface(
                color = OrionColors.PanelSlate,
                border = BorderStroke(1.dp, OrionColors.BorderSubtle),
                shape = RoundedCornerShape(12.dp)
            ) {
                Box(modifier = Modifier.fillMaxWidth().height(126.dp)) {
                    Image(
                        painter = painterResource(id = R.drawable.warship_dreadnought),
                        contentDescription = "Imperial Shipyard",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize().alpha(0.5f)
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Brush.horizontalGradient(listOf(OrionColors.SpaceBlack.copy(alpha = 0.9f), Color.Transparent)))
                    )
                    Column(
                        modifier = Modifier.fillMaxSize().padding(14.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("IMPERIAL SHIPYARD DESIGNER", style = MaterialTheme.typography.labelMedium, color = OrionColors.LaserCyan)
                            Text(hull.name, style = MaterialTheme.typography.headlineMedium)
                        }
                        Text(
                            text = "ATK $attack  •  DEF $defense  •  HP $totalHp  •  SPACE $usedSpace/${hull.space}  •  COST $totalCost",
                            style = MonoNumericStyle.copy(fontSize = 12.sp),
                            color = if (usedSpace > hull.space) OrionColors.CrimsonDanger else OrionColors.AmberGold
                        )
                    }
                }
            }
        }

        // Hull Class Selector
        item {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                HullSize.entries.forEach { size ->
                    val h = GameData.SHIP_HULLS.getValue(size)
                    FilterTabButton(
                        label = h.name,
                        selected = selectedHullSize == size,
                        onClick = { selectedHullSize = size }
                    )
                }
            }
        }

        // Name & Save Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = designName,
                    onValueChange = { designName = it },
                    label = { Text("Class Blueprint Name") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = {
                        onSaveDesign(designName, selectedHullSize, equippedIds, attack, defense, totalHp, totalCost)
                    },
                    enabled = usedSpace <= hull.space && equippedIds.isNotEmpty(),
                    modifier = Modifier.heightIn(min = 54.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = OrionColors.LaserCyan, contentColor = Color(0xFF021017))
                ) {
                    Icon(Icons.Default.Save, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Save", fontWeight = FontWeight.Bold)
                }
            }
        }

        // Equipped Modules
        item {
            Surface(
                color = OrionColors.PanelSlate,
                border = BorderStroke(1.dp, OrionColors.BorderSubtle),
                shape = RoundedCornerShape(10.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        "EQUIPPED MODULES (${equippedComponents.size} / ${hull.defaultSlots} SLOTS)",
                        style = MaterialTheme.typography.labelMedium,
                        color = OrionColors.AmberGold
                    )
                    if (equippedComponents.isEmpty()) {
                        Text("No components installed.", color = OrionColors.TextSecondary)
                    } else {
                        equippedComponents.forEachIndexed { idx, comp ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("${comp.name} (${comp.type.name}, Space ${comp.space})")
                                IconButton(
                                    onClick = {
                                        equippedIds = equippedIds.toMutableList().also { it.removeAt(idx) }
                                    },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(Icons.Default.Delete, contentDescription = "Remove", tint = OrionColors.CrimsonDanger)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Available Components Catalog
        item {
            Text("AVAILABLE SHIP SYSTEMS", style = MaterialTheme.typography.labelMedium, color = OrionColors.LaserCyan)
        }
        items(GameData.SHIP_COMPONENTS, key = { it.id }) { comp ->
            val fitsSpace = usedSpace + comp.space <= hull.space
            val fitsSlots = equippedIds.size < hull.defaultSlots
            Surface(
                color = OrionColors.PanelSlate,
                border = BorderStroke(1.dp, OrionColors.BorderSubtle),
                shape = RoundedCornerShape(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(comp.name, fontWeight = FontWeight.SemiBold)
                        Text(
                            "${comp.type.name} • Power ${comp.power} • Space ${comp.space} • Cost ${comp.cost} BC",
                            style = MonoNumericStyle.copy(fontSize = 11.sp),
                            color = OrionColors.TextSecondary
                        )
                    }
                    Button(
                        onClick = { equippedIds = equippedIds + comp.id },
                        enabled = fitsSpace && fitsSlots,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Mount")
                    }
                }
            }
        }

        if (player.customDesigns.isNotEmpty()) {
            item {
                Text("SAVED IMPERIAL BLUEPRINTS (${player.customDesigns.size})", style = MaterialTheme.typography.labelMedium, color = OrionColors.EmeraldSuccess)
            }
            items(player.customDesigns, key = { it.id }) { bp ->
                Surface(
                    color = OrionColors.SurfaceElevated,
                    border = BorderStroke(1.dp, OrionColors.EmeraldSuccess.copy(alpha = 0.4f)),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(bp.name, fontWeight = FontWeight.Bold)
                            Text(
                                "${bp.hull.name} • ATK ${bp.attack} / DEF ${bp.defense} / HP ${bp.hp}",
                                style = MonoNumericStyle.copy(fontSize = 11.sp),
                                color = OrionColors.TextSecondary
                            )
                        }
                        Text("${bp.cost} BC", style = MonoNumericStyle, color = OrionColors.AmberGold)
                    }
                }
            }
        }
    }
}

@Composable
fun FleetScreen(
    gameState: GameState,
    onJumpToSystemOnStarmap: (String) -> Unit
) {
    val playerFleets = remember(gameState.fleets, gameState.playerEmpireId) {
        gameState.fleets.filter { it.empireId == gameState.playerEmpireId }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 16.dp)
    ) {
        item {
            Text(
                text = "ACTIVE IMPERIAL ARMADAS (${playerFleets.size})",
                style = MaterialTheme.typography.labelMedium,
                color = OrionColors.LaserCyan
            )
        }
        items(playerFleets, key = { it.id }) { fleet ->
            val originName = gameState.systems.firstOrNull { it.id == fleet.originSystemId }?.name ?: fleet.originSystemId
            val targetName = gameState.systems.firstOrNull { it.id == fleet.targetSystemId }?.name
            Surface(
                color = OrionColors.PanelSlate,
                border = BorderStroke(1.dp, OrionColors.BorderSubtle),
                shape = RoundedCornerShape(10.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Task Force ${fleet.id.takeLast(4).uppercase()}", fontWeight = FontWeight.Bold, color = OrionColors.LaserCyan)
                            Text(
                                text = if (targetName != null) "En route: $originName → $targetName (${fleet.progress}%)"
                                else "Orbiting $originName Sector",
                                style = MaterialTheme.typography.bodyMedium,
                                color = OrionColors.TextSecondary
                            )
                        }
                        OutlinedButton(
                            onClick = { onJumpToSystemOnStarmap(fleet.targetSystemId ?: fleet.originSystemId) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.RocketLaunch, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Locate")
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        fleet.ships.forEach { s ->
                            Surface(
                                color = OrionColors.SurfaceElevated,
                                border = BorderStroke(1.dp, OrionColors.BorderSubtle),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = "${s.count}× ${s.designId.uppercase()}",
                                    style = MonoNumericStyle.copy(fontSize = 11.sp),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    color = OrionColors.AmberGold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DiplomacyScreen(
    gameState: GameState,
    onDeclareWar: (String) -> Unit,
    onProposePeace: (String) -> Unit,
    onSignTradeTreaty: (String) -> Unit
) {
    val player = gameState.empires.firstOrNull { it.id == gameState.playerEmpireId } ?: return
    val rivals = gameState.empires.filter { !it.isPlayer }
    val config = LocalConfiguration.current
    val isWide = config.screenWidthDp >= 720

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 16.dp)
    ) {
        item {
            Text(
                text = "GALACTIC DIPLOMACY & TRADE",
                style = MaterialTheme.typography.labelMedium,
                color = OrionColors.LaserCyan
            )
        }
        items(rivals, key = { it.id }) { rival ->
            val empColor = Color(rival.colorHex)
            val status = player.status[rival.id] ?: DiplomaticStatus.PEACE
            val relation = player.relations[rival.id] ?: 0
            val hasTrade = player.tradeRoutes.any { it.partnerEmpireId == rival.id }
            val systemsCount = gameState.systems.count { s -> s.planets.any { it.owner == rival.id } }

            Surface(
                color = OrionColors.PanelSlate,
                border = BorderStroke(1.dp, empColor.copy(alpha = 0.5f)),
                shape = RoundedCornerShape(10.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(rival.name, style = MaterialTheme.typography.titleMedium, color = empColor)
                            Text("Leader: ${rival.leader}  •  $systemsCount Systems", style = MaterialTheme.typography.bodyMedium, color = OrionColors.TextSecondary)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = status.name,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (status == DiplomaticStatus.WAR) OrionColors.CrimsonDanger else OrionColors.EmeraldSuccess
                            )
                            Text(
                                text = "Relation: $relation",
                                style = MonoNumericStyle.copy(fontSize = 12.sp),
                                color = OrionColors.TextPrimary
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (status == DiplomaticStatus.WAR) {
                            Button(
                                onClick = { onProposePeace(rival.id) },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = OrionColors.EmeraldSuccess, contentColor = Color(0xFF02160E))
                            ) {
                                Icon(Icons.Default.Handshake, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Propose Peace", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        } else {
                            Button(
                                onClick = { onDeclareWar(rival.id) },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = OrionColors.CrimsonDanger, contentColor = Color.White)
                            ) {
                                Icon(Icons.Default.Warning, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Declare War", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }

                        OutlinedButton(
                            onClick = { onSignTradeTreaty(rival.id) },
                            enabled = !hasTrade && status != DiplomaticStatus.WAR,
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                            border = BorderStroke(1.dp, OrionColors.AmberGold)
                        ) {
                            Text(
                                text = if (hasTrade) "Trade Active (+30 BC)" else "Trade Treaty (+30 BC)",
                                color = if (hasTrade) OrionColors.EmeraldSuccess else OrionColors.AmberGold,
                                fontSize = if (isWide) 13.sp else 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}
