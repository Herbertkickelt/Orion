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
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Security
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
import com.stellarorion.strategy.ui.theme.LocalHudAccent
import com.stellarorion.strategy.ui.theme.MonoNumericStyle
import com.stellarorion.strategy.ui.theme.OrionColors
import kotlin.math.roundToInt

@Composable
fun TechTreeScreen(
    gameState: GameState,
    onSelectResearch: (String) -> Unit,
    onSetResearchDirective: (ResearchDirective) -> Unit
) {
    val accent = LocalHudAccent.current
    val player = gameState.empires.firstOrNull { it.id == gameState.playerEmpireId } ?: return
    var selectedCategory by remember { mutableStateOf<TechCategory?>(null) }

    val techs = remember(selectedCategory) {
        if (selectedCategory == null) GameData.TECHNOLOGIES
        else GameData.TECHNOLOGIES.filter { it.category == selectedCategory }
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        val activeTech = GameData.TECHNOLOGIES.firstOrNull { it.id == player.currentTechId }
        Surface(
            color = OrionColors.PanelSlate,
            border = BorderStroke(1.dp, accent.copy(alpha = 0.5f)),
            shape = RoundedCornerShape(10.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("ACTIVE RESEARCH PROJECT", style = MaterialTheme.typography.labelMedium, color = accent)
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
                        Text("$curProg / ${activeTech.cost} RP", style = MonoNumericStyle, color = accent)
                    }
                    LinearProgressIndicator(
                        progress = { frac },
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                        color = accent,
                        trackColor = OrionColors.SurfaceElevated
                    )
                } else {
                    Text("No active research selected. Pick a discipline below.", color = OrionColors.TextSecondary)
                }

                Text("RESEARCH DIRECTIVE", style = MaterialTheme.typography.labelMedium, fontSize = 10.sp, color = OrionColors.AmberGold)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ResearchDirective.entries.forEach { dir ->
                        val active = player.researchDirective == dir
                        OutlinedButton(
                            onClick = { onSetResearchDirective(dir) },
                            modifier = Modifier.heightIn(min = 38.dp),
                            border = BorderStroke(1.dp, if (active) OrionColors.AmberGold else OrionColors.BorderSubtle),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (active) OrionColors.AmberGold.copy(alpha = 0.16f) else Color.Transparent
                            ),
                            contentPadding = PaddingValues(horizontal = 10.dp)
                        ) {
                            Text(dir.displayName, fontSize = 11.sp, color = if (active) OrionColors.AmberGold else OrionColors.TextSecondary)
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FilterTabButton("All (${GameData.TECHNOLOGIES.size})", selectedCategory == null) { selectedCategory = null }
            TechCategory.entries.forEach { cat ->
                FilterTabButton(cat.displayName, selectedCategory == cat) { selectedCategory = cat }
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
                            active -> accent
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
                            Text("[T${tech.tier}] ${tech.name}", fontWeight = FontWeight.Bold, color = OrionColors.TextPrimary)
                            Text(tech.category.displayName, style = MaterialTheme.typography.labelMedium, color = OrionColors.AmberGold)
                            Text(tech.description, style = MaterialTheme.typography.bodyMedium, fontSize = 12.sp, color = OrionColors.TextSecondary)
                            Text("Cost: ${tech.cost} RP  •  Progress: $progress RP", style = MonoNumericStyle.copy(fontSize = 11.sp), color = accent)
                        }

                        when {
                            researched -> Icon(Icons.Default.CheckCircle, contentDescription = "Researched", tint = OrionColors.EmeraldSuccess)
                            active -> Text("RESEARCHING", style = MaterialTheme.typography.labelMedium, color = accent)
                            !unlocked -> Text("LOCKED", style = MaterialTheme.typography.labelMedium, color = OrionColors.TextSecondary)
                            else -> Button(onClick = { onSelectResearch(tech.id) }, modifier = Modifier.heightIn(min = 48.dp)) {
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

@Composable
private fun FilterTabButton(label: String, selected: Boolean, onClick: () -> Unit) {
    val accent = LocalHudAccent.current
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier.heightIn(min = 44.dp),
        border = BorderStroke(1.dp, if (selected) accent else OrionColors.BorderSubtle),
        colors = ButtonDefaults.outlinedButtonColors(containerColor = if (selected) accent.copy(alpha = 0.16f) else OrionColors.PanelSlate),
        contentPadding = PaddingValues(horizontal = 12.dp)
    ) {
        Text(label, fontSize = 12.sp, color = if (selected) accent else OrionColors.TextSecondary)
    }
}

@Composable
fun ShipDesignerScreen(
    gameState: GameState,
    onSaveDesign: (String, HullSize, List<String>, Int, Int, Int, Int) -> Unit
) {
    val accent = LocalHudAccent.current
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
    val specialEquipped = equippedComponents.firstOrNull { it.special != SpecialModule.NONE }?.special ?: SpecialModule.NONE

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 18.dp)
    ) {
        item {
            Surface(color = OrionColors.PanelSlate, border = BorderStroke(1.dp, OrionColors.BorderSubtle), shape = RoundedCornerShape(12.dp)) {
                Box(modifier = Modifier.fillMaxWidth().height(132.dp)) {
                    Image(
                        painter = painterResource(id = R.drawable.warship_dreadnought),
                        contentDescription = "Imperial Shipyard",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize().alpha(0.52f)
                    )
                    Box(
                        modifier = Modifier.fillMaxSize().background(Brush.horizontalGradient(listOf(OrionColors.SpaceBlack.copy(alpha = 0.92f), Color.Transparent)))
                    )
                    Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            Text("IMPERIAL SHIPYARD DESIGNER", style = MaterialTheme.typography.labelMedium, color = accent)
                            Text(hull.name, style = MaterialTheme.typography.headlineMedium)
                        }
                        Text(
                            text = "ATK $attack • DEF $defense • HP $totalHp • SPC $usedSpace/${hull.space} • ${specialEquipped.name}",
                            style = MonoNumericStyle.copy(fontSize = 11.sp),
                            color = if (usedSpace > hull.space) OrionColors.CrimsonDanger else OrionColors.AmberGold
                        )
                    }
                }
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                HullSize.entries.forEach { size ->
                    val h = GameData.SHIP_HULLS.getValue(size)
                    FilterTabButton(h.name, selectedHullSize == size) { selectedHullSize = size }
                }
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = designName,
                    onValueChange = { designName = it },
                    label = { Text("Class Blueprint Name") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = { onSaveDesign(designName, selectedHullSize, equippedIds, attack, defense, totalHp, totalCost) },
                    enabled = usedSpace <= hull.space && equippedIds.isNotEmpty(),
                    modifier = Modifier.heightIn(min = 54.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color(0xFF021017))
                ) {
                    Icon(Icons.Default.Save, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Save", fontWeight = FontWeight.Bold)
                }
            }
        }

        item {
            Surface(color = OrionColors.PanelSlate, border = BorderStroke(1.dp, OrionColors.BorderSubtle), shape = RoundedCornerShape(10.dp)) {
                Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("EQUIPPED MODULES (${equippedComponents.size} / ${hull.defaultSlots} SLOTS)", style = MaterialTheme.typography.labelMedium, color = OrionColors.AmberGold)
                    if (equippedComponents.isEmpty()) {
                        Text("No components installed.", color = OrionColors.TextSecondary)
                    } else {
                        equippedComponents.forEachIndexed { idx, comp ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("${comp.name} (${comp.type.name}, Space ${comp.space})")
                                IconButton(
                                    onClick = { equippedIds = equippedIds.toMutableList().also { it.removeAt(idx) } },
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

        item {
            Text("AVAILABLE SHIP SYSTEMS & SPECIAL MODULES", style = MaterialTheme.typography.labelMedium, color = accent)
        }
        items(GameData.SHIP_COMPONENTS, key = { it.id }) { comp ->
            val fitsSpace = usedSpace + comp.space <= hull.space
            val fitsSlots = equippedIds.size < hull.defaultSlots
            val techOk = comp.requiredTechId == null || player.researchedTechs.contains(comp.requiredTechId)
            Surface(color = OrionColors.PanelSlate, border = BorderStroke(1.dp, OrionColors.BorderSubtle), shape = RoundedCornerShape(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth().padding(10.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(comp.name, fontWeight = FontWeight.SemiBold, color = if (techOk) OrionColors.TextPrimary else OrionColors.TextSecondary)
                        Text(
                            "${comp.type.name} • Pwr ${comp.power} • Spc ${comp.space} • ${comp.cost} BC${if (comp.special != SpecialModule.NONE) " • ${comp.special.name}" else ""}",
                            style = MonoNumericStyle.copy(fontSize = 11.sp),
                            color = OrionColors.TextSecondary
                        )
                    }
                    Button(
                        onClick = { equippedIds = equippedIds + comp.id },
                        enabled = techOk && fitsSpace && fitsSlots,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (techOk) "Mount" else "Tech")
                    }
                }
            }
        }

        if (player.customDesigns.isNotEmpty()) {
            item {
                Text("SAVED IMPERIAL BLUEPRINTS (${player.customDesigns.size})", style = MaterialTheme.typography.labelMedium, color = OrionColors.EmeraldSuccess)
            }
            items(player.customDesigns, key = { it.id }) { bp ->
                Surface(color = OrionColors.SurfaceElevated, border = BorderStroke(1.dp, OrionColors.EmeraldSuccess.copy(alpha = 0.4f)), shape = RoundedCornerShape(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column {
                            Text(bp.name, fontWeight = FontWeight.Bold)
                            Text("${bp.hull.name} • ATK ${bp.attack} / DEF ${bp.defense} / HP ${bp.hp} • ${bp.special.name}", style = MonoNumericStyle.copy(fontSize = 11.sp), color = OrionColors.TextSecondary)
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
    onJumpToSystemOnStarmap: (String) -> Unit,
    onSetFleetFormation: (String, BattleFormation) -> Unit
) {
    val accent = LocalHudAccent.current
    val playerFleets = remember(gameState.fleets, gameState.playerEmpireId) {
        gameState.fleets.filter { it.empireId == gameState.playerEmpireId }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 16.dp)
    ) {
        item {
            Text("ACTIVE IMPERIAL ARMADAS (${playerFleets.size})", style = MaterialTheme.typography.labelMedium, color = accent)
        }
        items(playerFleets, key = { it.id }) { fleet ->
            val originName = gameState.systems.firstOrNull { it.id == fleet.originSystemId }?.name ?: fleet.originSystemId
            val targetName = gameState.systems.firstOrNull { it.id == fleet.targetSystemId }?.name
            Surface(color = OrionColors.PanelSlate, border = BorderStroke(1.dp, OrionColors.BorderSubtle), shape = RoundedCornerShape(10.dp)) {
                Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Task Force ${fleet.id.takeLast(4).uppercase()}", fontWeight = FontWeight.Bold, color = accent)
                            Text(
                                text = if (targetName != null) "En route: $originName -> $targetName (${fleet.progress}%)" else "Orbiting $originName Sector",
                                style = MaterialTheme.typography.bodyMedium,
                                color = OrionColors.TextSecondary
                            )
                        }
                        OutlinedButton(onClick = { onJumpToSystemOnStarmap(fleet.targetSystemId ?: fleet.originSystemId) }, modifier = Modifier.heightIn(min = 48.dp)) {
                            Icon(Icons.Default.RocketLaunch, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Locate")
                        }
                    }
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        fleet.ships.forEach { s ->
                            Surface(color = OrionColors.SurfaceElevated, border = BorderStroke(1.dp, OrionColors.BorderSubtle), shape = RoundedCornerShape(6.dp)) {
                                Text("${s.count}x ${s.designId.uppercase()}", style = MonoNumericStyle.copy(fontSize = 11.sp), modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp), color = OrionColors.AmberGold)
                            }
                        }
                    }
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        BattleFormation.entries.forEach { form ->
                            val active = fleet.formation == form
                            FilterTabButton(form.displayName, active) { onSetFleetFormation(fleet.id, form) }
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
    onFormAlliance: (String) -> Unit,
    onSignTradeTreaty: (String) -> Unit,
    onExecuteEspionage: (String, EspionageMission) -> Unit,
    onVoteSenate: (Boolean) -> Unit,
    onTradeMarket: (String, Boolean) -> Unit,
    onSetTaxRate: (Int) -> Unit
) {
    val accent = LocalHudAccent.current
    val player = gameState.empires.firstOrNull { it.id == gameState.playerEmpireId } ?: return
    val rivals = gameState.empires.filter { it.id != player.id }
    val config = LocalConfiguration.current
    val isWide = config.screenWidthDp >= 720

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 18.dp)
    ) {
        // Galactic Senate Banner
        item {
            Surface(
                color = OrionColors.PanelSlate,
                border = BorderStroke(1.dp, OrionColors.IndigoAccent.copy(alpha = 0.7f)),
                shape = RoundedCornerShape(10.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.Gavel, contentDescription = null, tint = OrionColors.IndigoAccent)
                        Text("GALACTIC SENATE COUNCIL", style = MaterialTheme.typography.labelMedium, color = OrionColors.IndigoAccent)
                    }
                    val res = gameState.senate.activeResolution
                    if (res != null) {
                        Text(res.title, fontWeight = FontWeight.Bold, color = OrionColors.TextPrimary)
                        Text(res.description, fontSize = 12.sp, color = OrionColors.TextSecondary)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onVoteSenate(true) },
                                modifier = Modifier.weight(1f).heightIn(min = 46.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = OrionColors.EmeraldSuccess, contentColor = Color(0xFF02160E))
                            ) {
                                Text("Vote AYE (+2)", fontWeight = FontWeight.Bold)
                            }
                            Button(
                                onClick = { onVoteSenate(false) },
                                modifier = Modifier.weight(1f).heightIn(min = 46.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = OrionColors.CrimsonDanger, contentColor = Color.White)
                            ) {
                                Text("Vote NAY (+2)", fontWeight = FontWeight.Bold)
                            }
                        }
                    } else {
                        Text(
                            "Next Senate Resolution on Turn ${gameState.senate.nextSessionTurn}. Enacted Laws: ${gameState.senate.enactedLaws.size}",
                            fontSize = 12.sp,
                            color = OrionColors.TextSecondary
                        )
                    }
                }
            }
        }

        // Imperial Treasury Tax & Galactic Market
        item {
            Surface(
                color = OrionColors.PanelSlate,
                border = BorderStroke(1.dp, OrionColors.AmberGold.copy(alpha = 0.5f)),
                shape = RoundedCornerShape(10.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("TREASURY, TAXATION & GALACTIC MARKET", style = MaterialTheme.typography.labelMedium, color = OrionColors.AmberGold)
                    Text(
                        "Alloys: ${player.alloys}  •  Neutronium: ${player.neutronium}  •  Xenon: ${player.xenon}  •  Antimatter: ${player.antimatter}",
                        style = MonoNumericStyle.copy(fontSize = 11.sp),
                        color = accent
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Imperial Tax Rate: ${player.taxRate}%", fontSize = 13.sp)
                        Text("Espionage Pool: ${player.espionagePoints} EP", style = MonoNumericStyle, color = OrionColors.IndigoAccent)
                    }
                    Slider(
                        value = player.taxRate.toFloat(),
                        onValueChange = { onSetTaxRate(it.roundToInt()) },
                        valueRange = 0f..50f
                    )
                    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("alloys" to "Alloys (80 BC)", "neutronium" to "Neutr. (120 BC)", "xenon" to "Xenon (120 BC)", "antimatter" to "AntiM (160 BC)").forEach { (key, label) ->
                            OutlinedButton(onClick = { onTradeMarket(key, true) }, modifier = Modifier.heightIn(min = 42.dp), contentPadding = PaddingValues(horizontal = 8.dp)) {
                                Text("Buy $label", fontSize = 11.sp, color = OrionColors.EmeraldSuccess)
                            }
                            OutlinedButton(onClick = { onTradeMarket(key, false) }, modifier = Modifier.heightIn(min = 42.dp), contentPadding = PaddingValues(horizontal = 8.dp)) {
                                Text("Sell $key", fontSize = 11.sp, color = OrionColors.AmberGold)
                            }
                        }
                    }
                }
            }
        }

        item {
            Text("RIVAL EMPIRES & COVERT OPS", style = MaterialTheme.typography.labelMedium, color = accent)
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
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(rival.name, style = MaterialTheme.typography.titleMedium, color = empColor)
                            Text("${rival.category.displayName} • Leader: ${rival.leader} • $systemsCount Systems", style = MaterialTheme.typography.bodyMedium, fontSize = 12.sp, color = OrionColors.TextSecondary)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(status.name, style = MaterialTheme.typography.labelMedium, color = if (status == DiplomaticStatus.WAR) OrionColors.CrimsonDanger else OrionColors.EmeraldSuccess)
                            Text("Rel: $relation", style = MonoNumericStyle.copy(fontSize = 12.sp), color = OrionColors.TextPrimary)
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (status == DiplomaticStatus.WAR) {
                            Button(
                                onClick = { onProposePeace(rival.id) },
                                modifier = Modifier.weight(1f).heightIn(min = 46.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = OrionColors.EmeraldSuccess, contentColor = Color(0xFF02160E))
                            ) {
                                Icon(Icons.Default.Handshake, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Peace", maxLines = 1)
                            }
                        } else {
                            Button(
                                onClick = { onDeclareWar(rival.id) },
                                modifier = Modifier.weight(1f).heightIn(min = 46.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = OrionColors.CrimsonDanger, contentColor = Color.White)
                            ) {
                                Icon(Icons.Default.Warning, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("War", maxLines = 1)
                            }
                        }

                        if (status != DiplomaticStatus.ALLIANCE && status != DiplomaticStatus.WAR) {
                            OutlinedButton(onClick = { onFormAlliance(rival.id) }, modifier = Modifier.weight(1f).heightIn(min = 46.dp)) {
                                Text("Alliance", fontSize = 12.sp, maxLines = 1)
                            }
                        }

                        OutlinedButton(
                            onClick = { onSignTradeTreaty(rival.id) },
                            enabled = !hasTrade && status != DiplomaticStatus.WAR,
                            modifier = Modifier.weight(1f).heightIn(min = 46.dp),
                            border = BorderStroke(1.dp, OrionColors.AmberGold)
                        ) {
                            Text(
                                text = if (hasTrade) "Trade On" else "Trade (+35)",
                                color = if (hasTrade) OrionColors.EmeraldSuccess else OrionColors.AmberGold,
                                fontSize = if (isWide) 12.sp else 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Covert Espionage Row
                    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        EspionageMission.entries.forEach { mission ->
                            OutlinedButton(
                                onClick = { onExecuteEspionage(rival.id, mission) },
                                enabled = player.espionagePoints >= mission.costEp,
                                modifier = Modifier.heightIn(min = 38.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp)
                            ) {
                                Icon(Icons.Default.Security, contentDescription = null, modifier = Modifier.size(14.dp), tint = OrionColors.IndigoAccent)
                                Spacer(Modifier.width(4.dp))
                                Text("${mission.title} (${mission.costEp} EP)", fontSize = 10.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}
