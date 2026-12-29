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
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.MergeType
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.animation.core.*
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
import com.stellarorion.strategy.domain.engine.GameEngine
import com.stellarorion.strategy.domain.model.*
import com.stellarorion.strategy.ui.LocalAppLanguage
import com.stellarorion.strategy.ui.LocalAppStrings
import com.stellarorion.strategy.ui.localizedBonusDesc
import com.stellarorion.strategy.ui.localizedDesc
import com.stellarorion.strategy.ui.localizedTitle
import com.stellarorion.strategy.ui.localizedName
import com.stellarorion.strategy.ui.techDescription
import com.stellarorion.strategy.ui.techName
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
    val str = LocalAppStrings.current
    val player = gameState.empires.firstOrNull { it.id == gameState.playerEmpireId } ?: return
    var selectedCategory by remember { mutableStateOf<TechCategory?>(null) }
    val lang = LocalAppLanguage.current

    val techs = remember(selectedCategory, player.researchedTechs, player.lockedTechIds) {
        GameData.TECHNOLOGIES
            .filter { t -> if (selectedCategory == null) true else t.category == selectedCategory }
            // Roadmap UX: hide unavailable techs — completed, rival-locked and prereq-gated ones.
            .filter { t ->
                !player.researchedTechs.contains(t.id) &&
                !player.lockedTechIds.contains(t.id) &&
                t.prereqs.all { player.researchedTechs.contains(it) }
            }
    }

    // Roadmap 6.7: breakthrough pulse — the research card flashes when a project completes.
    var prevTechCount by remember { mutableStateOf(player.researchedTechs.size) }
    var breakthroughFlash by remember { mutableStateOf(false) }
    LaunchedEffect(player.researchedTechs.size) {
        if (player.researchedTechs.size > prevTechCount) {
            breakthroughFlash = true
            kotlinx.coroutines.delay(3000)
            breakthroughFlash = false
        }
        prevTechCount = player.researchedTechs.size
    }
    val breakthroughGlow by rememberInfiniteTransition(label = "breakthrough").animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(700, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "breakthroughGlow"
    )

    Column(
        modifier = Modifier.fillMaxSize().padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        val activeTech = GameData.TECHNOLOGIES.firstOrNull { it.id == player.currentTechId }
        Surface(
            color = if (breakthroughFlash) OrionColors.SurfaceElevated else OrionColors.PanelSlate,
            border = BorderStroke(
                if (breakthroughFlash) 2.dp else 1.dp,
                if (breakthroughFlash) OrionColors.EmeraldSuccess.copy(alpha = 0.4f + 0.6f * breakthroughGlow)
                else accent.copy(alpha = 0.5f)
            ),
            shape = RoundedCornerShape(10.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (breakthroughFlash) {
                    Text(
                        text = "\u2713 RESEARCH BREAKTHROUGH!",
                        style = MaterialTheme.typography.labelMedium,
                        color = OrionColors.EmeraldSuccess.copy(alpha = 0.5f + 0.5f * breakthroughGlow),
                        fontWeight = FontWeight.Bold
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = buildString {
                            append("ACTIVE RESEARCH PROJECT")
                            if (player.bonuses.creativeResearch) append(" [CREATIVE]")
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = accent
                    )
                    Text(
                        text = "${player.researchedTechs.size} / ${GameData.TECHNOLOGIES.size} COMPLETED",
                        style = MonoNumericStyle.copy(fontSize = 11.sp),
                        color = OrionColors.EmeraldSuccess
                    )
                }
                if (gameState.settings.researchMode == ResearchMode.MOO2_EXCLUSIVE && !player.bonuses.creativeResearch) {
                    Text(
                        text = "MoO2 Exclusive Rules: Completing one branch in a Tier pair locks its rival tech.",
                        style = MaterialTheme.typography.labelMedium,
                        fontSize = 11.sp,
                        color = OrionColors.AmberGold
                    )
                }
                if (activeTech != null) {
                    val curProg = player.techProgress[activeTech.id] ?: 0
                    val frac = (curProg.toFloat() / activeTech.cost.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(activeTech.techName(lang), fontWeight = FontWeight.Bold)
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

                Text("RESEARCH DIRECTIVE", style = MaterialTheme.typography.labelMedium, fontSize = 12.sp, color = OrionColors.AmberGold)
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
            if (techs.isEmpty()) {
                item {
                    Text(
                        "No researchable techs left in this discipline — every available project is completed or locked.",
                        color = OrionColors.TextSecondary,
                        modifier = Modifier.padding(12.dp),
                        fontSize = 12.sp
                    )
                }
            }
            items(techs, key = { it.id }) { tech ->
                val researched = player.researchedTechs.contains(tech.id)
                val lockedOut = player.lockedTechIds.contains(tech.id)
                val active = player.currentTechId == tech.id
                val unlocked = tech.prereqs.all { player.researchedTechs.contains(it) }
                val progress = player.techProgress[tech.id] ?: 0

                Surface(
                    color = OrionColors.PanelSlate,
                    border = BorderStroke(
                        1.dp,
                        when {
                            researched -> OrionColors.EmeraldSuccess.copy(alpha = 0.55f)
                            lockedOut -> OrionColors.CrimsonDanger.copy(alpha = 0.45f)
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
                            Text("[T${tech.tier}] ${tech.techName(lang)}", fontWeight = FontWeight.Bold, color = if (lockedOut) OrionColors.TextSecondary else OrionColors.TextPrimary)
                            Text(
                                text = tech.category.displayName + (tech.exclusiveGroup?.let { " • Pair: $it" } ?: ""),
                                style = MaterialTheme.typography.labelMedium,
                                color = OrionColors.AmberGold
                            )
                            Text(tech.techDescription(lang), style = MaterialTheme.typography.bodyMedium, fontSize = 12.sp, color = OrionColors.TextSecondary)
                            Text("Cost: ${tech.cost} RP  •  Progress: $progress RP", style = MonoNumericStyle.copy(fontSize = 11.sp), color = accent)
                        }

                        when {
                            researched -> Icon(Icons.Default.CheckCircle, contentDescription = "Researched", tint = OrionColors.EmeraldSuccess)
                            lockedOut -> Text("LOCKED (MoO2)", style = MaterialTheme.typography.labelMedium, color = OrionColors.CrimsonDanger)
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
private fun FilterTabButton(label: String, selected: Boolean, enabled: Boolean = true, onClick: () -> Unit) {
    val accent = LocalHudAccent.current
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.heightIn(min = 48.dp),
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
    onSaveDesign: (String, HullSize, Int, List<String>, Int, Int, Int, Int) -> Unit
) {
    val accent = LocalHudAccent.current
    val str = LocalAppStrings.current
    val lang = LocalAppLanguage.current
    val player = gameState.empires.firstOrNull { it.id == gameState.playerEmpireId } ?: return
    var selectedHullSize by remember(player.id) { mutableStateOf(HullSize.DESTROYER) }
    var selectedTier by remember { mutableStateOf(1) }
    var designName by remember { mutableStateOf("Valkyrie Mk-II") }
    var equippedIds by remember { mutableStateOf(listOf("engine_nuclear", "armor_titanium", "weapon_laser")) }

    // Roadmap 1.8: hull upgrade tiers defined for this hull (1 = base).
    val hullTiers = listOf(1) + GameData.HULL_UPGRADES.filter { it.hull == selectedHullSize }.map { it.tier }
    val tier = if (hullTiers.contains(selectedTier)) selectedTier else 1
    val researched = player.researchedTechs.toSet()
    val hull = GameData.effectiveHull(selectedHullSize, tier, researched)
    val equippedComponents = equippedIds.mapNotNull { id -> GameData.SHIP_COMPONENTS.firstOrNull { it.id == id } }
    val usedSpace = equippedComponents.sumOf { it.space }
    val attack = equippedComponents.filter { it.type == ComponentType.WEAPON }.sumOf { it.power } +
        equippedComponents.filter { it.type == ComponentType.COMPUTER }.sumOf { it.power / 2 } +
        hull.bonusAttack // Roadmap 5.2: racial hull signature bonus
    val defense = equippedComponents.filter { it.type == ComponentType.SHIELD || it.type == ComponentType.ARMOR }.sumOf { it.power } +
        hull.bonusDefense // Roadmap 5.2: racial hull signature bonus
    val totalHp = hull.hp + hull.bonusHp + equippedComponents.filter { it.type == ComponentType.ARMOR }.sumOf { it.power } // Roadmap 5.2: racial hull bonus HP
    val totalCost = hull.cost + equippedComponents.sumOf { it.cost }
    val specialEquipped = equippedComponents.firstOrNull { it.special != SpecialModule.NONE }?.special ?: SpecialModule.NONE
    // Roadmap 1.4: all colonies of the player — strategic resource deposits gate components.
    val allPlanets = gameState.systems.flatMap { it.planets }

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
                            Text(str.shipyardDesigner, style = MaterialTheme.typography.labelMedium, color = accent)
                            Text(hull.localizedName(lang), style = MaterialTheme.typography.headlineMedium)
                    hull.requiredTechId?.let { rt ->
                        if (!player.researchedTechs.contains(rt)) {
                            val reqName = GameData.TECHNOLOGIES.firstOrNull { it.id == rt }?.name ?: rt
                            Text("Requires: $reqName", fontSize = 11.sp, color = OrionColors.CrimsonDanger)
                        }
                    }
                    // Roadmap 5.2: racial hull signature bonus line.
                    hull.localizedBonusDesc(lang)?.let { bd ->
                        Text("★ $bd", fontSize = 11.sp, color = OrionColors.AmberGold)
                    }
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
                // Roadmap 5.2: racial hulls only appear for their owning race.
                HullSize.entries.mapNotNull { GameData.SHIP_HULLS[it] }.filter { GameData.canEmpireDesign(player, it) }.forEach { h ->
                    FilterTabButton(h.name, selectedHullSize == h.id) { selectedHullSize = h.id }
                }
            }
        }

        // Roadmap 1.8: hull upgrade tier chips (Mk I base / Mk II Heavy / Mk III Nova).
        if (hullTiers.size > 1) {
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    hullTiers.forEach { t ->
                        val upgrade = GameData.hullUpgradeFor(selectedHullSize, t)
                        val label = upgrade?.name ?: GameData.SHIP_HULLS.getValue(selectedHullSize).name
                        val techOk = upgrade == null || researched.contains(upgrade.requiredTechId)
                        FilterTabButton(label, tier == t, enabled = techOk) { selectedTier = t }
                    }
                }
            }
            item {
                Column {
                    hullTiers.forEach { t ->
                        val upgrade = GameData.hullUpgradeFor(selectedHullSize, t)
                        if (upgrade != null && !researched.contains(upgrade.requiredTechId)) {
                            val reqName = GameData.TECHNOLOGIES.firstOrNull { it.id == upgrade.requiredTechId }?.name ?: upgrade.requiredTechId
                            Text("${upgrade.name} requires: $reqName", fontSize = 11.sp, color = OrionColors.CrimsonDanger)
                        }
                    }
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
                    onClick = { onSaveDesign(designName, selectedHullSize, tier, equippedIds, attack, defense, totalHp, totalCost) },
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
                    Text("${str.equippedModules} (${equippedComponents.size} / ${hull.defaultSlots})", style = MaterialTheme.typography.labelMedium, color = OrionColors.AmberGold)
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
            Text(str.shipSystems, style = MaterialTheme.typography.labelMedium, color = accent)
        }
        items(GameData.SHIP_COMPONENTS, key = { it.id }) { comp ->
            val fitsSpace = usedSpace + comp.space <= hull.space
            val fitsSlots = equippedIds.size < hull.defaultSlots
            val reqTech = comp.requiredTechId
            val techOk = reqTech == null || player.researchedTechs.contains(reqTech)
            // Roadmap 1.4: gated components need an owned strategic resource deposit.
            val requiredResource = comp.requiredResource
            val resOk = requiredResource == null ||
                GameData.empireHasResourceDeposit(player.id, allPlanets, requiredResource)
            Surface(color = OrionColors.PanelSlate, border = BorderStroke(1.dp, OrionColors.BorderSubtle), shape = RoundedCornerShape(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth().padding(10.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(comp.name, fontWeight = FontWeight.SemiBold, color = if (techOk && resOk) OrionColors.TextPrimary else OrionColors.TextSecondary)
                        Text(
                            "${comp.type.name} • Pwr ${comp.power} • Spc ${comp.space} • ${comp.cost} BC${if (comp.special != SpecialModule.NONE) " • ${comp.special.name}" else ""}",
                            style = MonoNumericStyle.copy(fontSize = 11.sp),
                            color = OrionColors.TextSecondary
                        )
                        if (requiredResource != null) {
                            Text(
                                "Needs ${requiredResource.replaceFirstChar { it.uppercase() }} deposit · ${comp.resourceCost}/ship",
                                fontSize = 11.sp,
                                color = if (resOk) OrionColors.TextSecondary else OrionColors.CrimsonDanger
                            )
                        }
                    }
                    Button(
                        onClick = { equippedIds = equippedIds + comp.id },
                        enabled = techOk && resOk && fitsSpace && fitsSlots,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (!techOk) "Tech" else if (!resOk) "No Deposit" else "Mount")
                    }
                }
            }
        }

        if (player.customDesigns.isNotEmpty()) {
            item {
                Text("${str.savedBlueprints} (${player.customDesigns.size})", style = MaterialTheme.typography.labelMedium, color = OrionColors.EmeraldSuccess)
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
    onSetFleetFormation: (String, BattleFormation) -> Unit,
    onToggleAutoExplore: (String) -> Unit,
    onMergeSystemFleets: (String) -> Unit,
    onScrapFleet: (String) -> Unit,
    onRallyFleetToThreat: (String) -> Unit,
    onRenameFleet: (String, String) -> Unit
) {
    val accent = LocalHudAccent.current
    val str = LocalAppStrings.current
    var renamingFleetId by remember { mutableStateOf<String?>(null) }
    var renameText by remember { mutableStateOf("") }
    val player = gameState.empires.firstOrNull { it.id == gameState.playerEmpireId }
    val playerFleets = remember(gameState.fleets, gameState.playerEmpireId) {
        gameState.fleets.filter { it.empireId == gameState.playerEmpireId }
    }
    val mergeableSystems = remember(playerFleets) {
        playerFleets.filter { it.targetSystemId == null }
            .groupBy { it.originSystemId }
            .filter { it.value.size > 1 }
            .keys.toList()
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 16.dp)
    ) {
        item {
            Text("${str.activeArmadas} (${playerFleets.size})", style = MaterialTheme.typography.labelMedium, color = accent)
            // Command limit (roadmap #18): warships beyond capacity burn +3 BC each.
            val cpUsed = com.stellarorion.strategy.domain.engine.GameEngine.commandPointsUsed(gameState.fleets, gameState.playerEmpireId)
            val cpCap = com.stellarorion.strategy.domain.engine.GameEngine.commandCapacity(
                gameState.systems.sumOf { s -> s.planets.count { it.owner == gameState.playerEmpireId } }
            )
            val overCommand = cpUsed > cpCap
            Text(
                "${str.commandPoints}: $cpUsed/$cpCap${if (overCommand) " — OVER LIMIT (+3 BC/ship)" else ""}",
                style = MonoNumericStyle.copy(fontSize = 11.sp),
                color = if (overCommand) OrionColors.CrimsonDanger else OrionColors.TextSecondary
            )
            // Manager overview (roadmap #32)
            val idleCount = playerFleets.count { it.targetSystemId == null }
            val totalShips = playerFleets.sumOf { f -> f.ships.sumOf { it.count } }
            Text(
                "MANAGER: ${playerFleets.size} task forces • $totalShips ships • $idleCount idle",
                style = MonoNumericStyle.copy(fontSize = 11.sp),
                color = if (idleCount > 0) OrionColors.AmberGold else OrionColors.EmeraldSuccess
            )
            val rallyId = gameState.empires.firstOrNull { it.id == gameState.playerEmpireId }?.rallySystemId
            if (rallyId != null) {
                val rallyName = gameState.systems.firstOrNull { it.id == rallyId }?.name ?: rallyId
                Text("RALLY: $rallyName", style = MonoNumericStyle.copy(fontSize = 11.sp), color = OrionColors.EmeraldSuccess)
            }
        }
        renamingFleetId?.let { fid ->
            item {
                AlertDialog(
                    onDismissRequest = { renamingFleetId = null },
                    containerColor = OrionColors.PanelSlate,
                    titleContentColor = accent,
                    title = { Text("Rename Task Force") },
                    text = {
                        OutlinedTextField(
                            value = renameText,
                            onValueChange = { renameText = it.take(24) },
                            singleLine = true,
                            label = { Text("Task force name") }
                        )
                    },
                    confirmButton = {
                        Button(onClick = { onRenameFleet(fid, renameText); renamingFleetId = null }) { Text("OK") }
                    },
                    dismissButton = {
                        OutlinedButton(onClick = { renamingFleetId = null }) { Text("Cancel") }
                    }
                )
            }
        }

        if (mergeableSystems.isNotEmpty()) {
            item {
                Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    mergeableSystems.forEach { sysId ->
                        val sysName = gameState.systems.firstOrNull { it.id == sysId }?.name ?: sysId
                        Button(
                            onClick = { onMergeSystemFleets(sysId) },
                            modifier = Modifier.heightIn(min = 48.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = OrionColors.AmberGold, contentColor = Color(0xFF1A1000))
                        ) {
                            Icon(Icons.Default.MergeType, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Merge Fleets @ $sysName", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
        items(playerFleets, key = { it.id }) { fleet ->
            val originName = gameState.systems.firstOrNull { it.id == fleet.originSystemId }?.name ?: fleet.originSystemId
            val targetName = gameState.systems.firstOrNull { it.id == fleet.targetSystemId }?.name
            val admiral = player?.leaders?.firstOrNull { it.id == fleet.admiralId }
            Surface(color = OrionColors.PanelSlate, border = BorderStroke(1.dp, OrionColors.BorderSubtle), shape = RoundedCornerShape(10.dp)) {
                Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(fleet.name ?: "Task Force ${fleet.id.takeLast(4).uppercase()}", fontWeight = FontWeight.Bold, color = accent)
                            if (admiral != null) {
                                Text("${admiral.name} (Lv.${admiral.level})", style = MaterialTheme.typography.labelMedium, color = OrionColors.EmeraldSuccess)
 // Fleet manager quick actions (roadmap #32)
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedButton(
                                    onClick = { onRallyFleetToThreat(fleet.id) },
                                    enabled = fleet.targetSystemId == null,
                                    modifier = Modifier.heightIn(min = 36.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp)
                                ) {
                                    Icon(Icons.Default.Shield, contentDescription = null, modifier = Modifier.size(14.dp), tint = OrionColors.EmeraldSuccess)
                                    Spacer(Modifier.width(4.dp))
                                    Text("Rally: Defend", fontSize = 12.sp, color = OrionColors.EmeraldSuccess)
                                }
                                OutlinedButton(
                                    onClick = { onScrapFleet(fleet.id) },
                                    modifier = Modifier.heightIn(min = 36.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp)
                                ) {
                                    Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(14.dp), tint = OrionColors.CrimsonDanger)
                                    Spacer(Modifier.width(4.dp))
                                    Text("Scrap (+Alloys)", fontSize = 12.sp, color = OrionColors.CrimsonDanger)
                                }
                                OutlinedButton(
                                    onClick = { renamingFleetId = fleet.id; renameText = fleet.name ?: "Task Force ${fleet.id.takeLast(4)}" },
                                    modifier = Modifier.heightIn(min = 36.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp)
                                ) {
                                    Text("Rename", fontSize = 12.sp, color = OrionColors.TextSecondary)
                                }
                            }                            }
                            Text(
                                text = if (targetName != null) "En route: $originName -> $targetName (${fleet.progress}%)" else "Orbiting $originName Sector",
                                style = MaterialTheme.typography.bodyMedium,
                                color = OrionColors.TextSecondary
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(
                                onClick = { onToggleAutoExplore(fleet.id) },
                                modifier = Modifier.heightIn(min = 48.dp),
                                border = BorderStroke(1.dp, if (fleet.autoExplore) OrionColors.EmeraldSuccess else OrionColors.BorderSubtle),
                                contentPadding = PaddingValues(horizontal = 8.dp)
                            ) {
                                Icon(Icons.Default.Explore, contentDescription = null, modifier = Modifier.size(16.dp), tint = if (fleet.autoExplore) OrionColors.EmeraldSuccess else OrionColors.TextSecondary)
                                Spacer(Modifier.width(4.dp))
                                Text(if (fleet.autoExplore) "Auto" else "Scout", fontSize = 11.sp, color = if (fleet.autoExplore) OrionColors.EmeraldSuccess else OrionColors.TextSecondary)
                            }
                            OutlinedButton(onClick = { onJumpToSystemOnStarmap(fleet.targetSystemId ?: fleet.originSystemId) }, modifier = Modifier.heightIn(min = 48.dp), contentPadding = PaddingValues(horizontal = 10.dp)) {
                                Icon(Icons.Default.RocketLaunch, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Map", fontSize = 11.sp)
                            }
                        }
                    }
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        fleet.ships.forEach { s ->
                            Surface(color = OrionColors.SurfaceElevated, border = BorderStroke(1.dp, OrionColors.BorderSubtle), shape = RoundedCornerShape(6.dp)) {
                                Text(
                                    text = "${s.count}x ${GameData.shipDisplayName(s.designId, player?.customDesigns ?: emptyList()).uppercase()}${if (s.vetLevel > 0) " ★${s.vetLevel}" else ""}",
                                    style = MonoNumericStyle.copy(fontSize = 11.sp),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    color = OrionColors.AmberGold
                                )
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
    onSignNonAggressionPact: (String) -> Unit,
    onSignMilitaryAccess: (String) -> Unit,
    onBuyConsumable: (ConsumableItem) -> Unit,
    onUseConsumable: (ConsumableItem) -> Unit,
    onSignTradeTreaty: (String) -> Unit,
    onProposeResearchPact: (String) -> Unit,
    onBreakTreaty: (String) -> Unit,
    onDenounce: (String) -> Unit,
    onBuyTech: (String, String) -> Unit,
    onSellTech: (String, String) -> Unit,
    onTrainAgent: () -> Unit,
    onExecuteEspionage: (String, EspionageMission) -> Unit,
    onVoteSenate: (Boolean) -> Unit,
    onTradeMarket: (String, Boolean, Boolean) -> Unit,
    onSetTaxRate: (Int) -> Unit,
    onSetGovernment: (GovernmentType) -> Unit,
    onTogglePolicy: (PolicyEdict) -> Unit,
    onSetConquestPolicy: (ConquestPolicy) -> Unit,
    onHireLeader: (String) -> Unit,
    onBuyLeaderItem: (String, LeaderItem) -> Unit
) {
    val accent = LocalHudAccent.current
    val str = LocalAppStrings.current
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
                        Text(str.galacticSenate, style = MaterialTheme.typography.labelMedium, color = OrionColors.IndigoAccent)
                    }
                    val res = gameState.senate.activeResolution
                    val presidentName = gameState.empires.firstOrNull { it.id == gameState.senate.presidentEmpireId }?.name
                    if (presidentName != null) {
                        Text(
                            "${str.senatePresident}: $presidentName • ${str.yourVoteWeight}: ${GameEngine.senateVoteWeight(player, gameState.systems, gameState.senate.presidentEmpireId)}",
                            fontSize = 12.sp,
                            color = OrionColors.TextSecondary
                        )
                    }
                    if (res != null) {
                        Text(res.title, fontWeight = FontWeight.Bold, color = OrionColors.TextPrimary)
                        Text(res.description, fontSize = 12.sp, color = OrionColors.TextSecondary)
                        // Roadmap 2.2: motion tier — Law needs 4/5 of the council, Directive 2/3.
                        val tierColor = when (res.tier) {
                            SenateTier.LAW -> OrionColors.AmberGold
                            SenateTier.DIRECTIVE -> OrionColors.IndigoAccent
                            SenateTier.RESOLUTION -> OrionColors.TextSecondary
                        }
                        Text(
                            "${res.tier.label.uppercase()} — needs ≥${res.tier.thresholdPct}% council approval",
                            style = MaterialTheme.typography.labelMedium,
                            fontSize = 12.sp,
                            color = tierColor
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onVoteSenate(true) },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = OrionColors.EmeraldSuccess, contentColor = Color(0xFF02160E))
                            ) {
                                Text("${str.voteAye} (w+${GameEngine.senateVoteWeight(player, gameState.systems, gameState.senate.presidentEmpireId)})", fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                            Button(
                                onClick = { onVoteSenate(false) },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = OrionColors.CrimsonDanger, contentColor = Color.White)
                            ) {
                                Text("${str.voteNay} (w+${GameEngine.senateVoteWeight(player, gameState.systems, gameState.senate.presidentEmpireId)})", fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                        }
                    } else {
                        Text(
                            "Next Senate Resolution on Turn ${gameState.senate.nextSessionTurn}. Enacted Laws: ${gameState.senate.enactedLaws.size}",
                            fontSize = 12.sp,
                            color = OrionColors.TextSecondary
                        )
                    }
                    // Roadmap 2.3: Galactic Defense Force — the joint flotilla fund once the law is enacted.
                    if (gameState.senate.enactedLaws.contains("res_defense_force")) {
                        Text(
                            "Galactic Defense Force: ${gameState.senate.gdfFund} BC",
                            style = MonoNumericStyle.copy(fontSize = 12.sp),
                            color = OrionColors.EmeraldSuccess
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
                    Text(str.treasuryMarket, style = MaterialTheme.typography.labelMedium, color = OrionColors.AmberGold)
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
                    // Roadmap 3.4: live prices — war/crisis demand shows as ▲ (red), glut as ▼ (green).
                    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("alloys", "neutronium", "xenon", "antimatter").forEach { key ->
                            val buyPrice = GameEngine.marketBuyCost(key, gameState.market)
                            val sellPrice = GameEngine.marketSellRevenue(key, gameState.market)
                            val mod = gameState.market.mod(key)
                            val trend = when {
                                mod > 1.05 -> " ▲"
                                mod < 0.95 -> " ▼"
                                else -> ""
                            }
                            val trendColor = when {
                                mod > 1.05 -> OrionColors.CrimsonDanger
                                mod < 0.95 -> OrionColors.EmeraldSuccess
                                else -> OrionColors.TextSecondary
                            }
                            OutlinedButton(onClick = { onTradeMarket(key, true, false) }, modifier = Modifier.heightIn(min = 48.dp), contentPadding = PaddingValues(horizontal = 8.dp)) {
                                Text("Buy ${key.replaceFirstChar { it.uppercase() }} ($buyPrice BC)", fontSize = 11.sp, color = OrionColors.EmeraldSuccess)
                                Text(trend, fontSize = 11.sp, color = trendColor)
                            }
                            OutlinedButton(onClick = { onTradeMarket(key, false, false) }, modifier = Modifier.heightIn(min = 48.dp), contentPadding = PaddingValues(horizontal = 8.dp)) {
                                Text("Sell $key ($sellPrice BC)", fontSize = 11.sp, color = OrionColors.AmberGold)
                            }
                        }
                    }
                    // Roadmap 3.8: one-shot field supplies.
                    Text(
                        "FIELD SUPPLIES — one-shot items: Data Cube +300 RP • Gift +15 relations • Kit +50 Alloys",
                        style = MaterialTheme.typography.labelMedium, fontSize = 12.sp, color = OrionColors.EmeraldSuccess
                    )
                    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ConsumableItem.entries.forEach { item ->
                            val stock = player.consumables[item.name] ?: 0
                            OutlinedButton(
                                onClick = { onBuyConsumable(item) },
                                modifier = Modifier.heightIn(min = 48.dp),
                                border = BorderStroke(1.dp, OrionColors.EmeraldSuccess.copy(alpha = 0.6f)),
                                contentPadding = PaddingValues(horizontal = 8.dp)
                            ) {
                                Text("Buy ${item.title} (${item.costBc} BC)", fontSize = 11.sp, color = OrionColors.EmeraldSuccess, maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = { onUseConsumable(item) },
                                enabled = stock > 0,
                                modifier = Modifier.heightIn(min = 48.dp),
                                border = BorderStroke(1.dp, if (stock > 0) OrionColors.AmberGold else OrionColors.BorderSubtle),
                                contentPadding = PaddingValues(horizontal = 8.dp)
                            ) {
                                Text("Use (x$stock)", fontSize = 11.sp, color = if (stock > 0) OrionColors.AmberGold else OrionColors.TextSecondary, maxLines = 1)
                            }
                        }
                    }
                    // Roadmap 3.5: black market — +30% cargo, -10 relations.
                    Text(
                        "BLACK MARKET: +30% cargo per purchase, every empire's opinion of you drops by 10",
                        style = MaterialTheme.typography.labelMedium, fontSize = 12.sp, color = OrionColors.CrimsonDanger
                    )
                    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("alloys", "neutronium", "xenon", "antimatter").forEach { key ->
                            val buyPrice = GameEngine.marketBuyCost(key, gameState.market)
                            OutlinedButton(
                                onClick = { onTradeMarket(key, true, true) },
                                modifier = Modifier.heightIn(min = 48.dp),
                                border = BorderStroke(1.dp, OrionColors.CrimsonDanger.copy(alpha = 0.6f)),
                                contentPadding = PaddingValues(horizontal = 8.dp)
                            ) {
                                Text("BM ${key.take(5)} ($buyPrice)", fontSize = 11.sp, color = OrionColors.CrimsonDanger)
                            }
                        }
                    }
                }
            }
        }

        // Imperial Government & Policy Edicts
        item {
            Surface(
                color = OrionColors.PanelSlate,
                border = BorderStroke(1.dp, accent.copy(alpha = 0.6f)),
                shape = RoundedCornerShape(10.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("IMPERIAL GOVERNMENT & EDICTS (SCORE: ${player.empireScore})", style = MaterialTheme.typography.labelMedium, color = accent)
                    Text("${player.government.displayName}: ${player.government.desc}", fontSize = 12.sp, color = OrionColors.EmeraldSuccess)
                    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        GovernmentType.entries.forEach { gov ->
                            FilterTabButton(gov.name.replace("_", " "), player.government == gov) { onSetGovernment(gov) }
                        }
                    }
                    Text("CONQUEST DOCTRINE", style = MaterialTheme.typography.labelMedium, fontSize = 12.sp, color = OrionColors.CrimsonDanger)
                    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ConquestPolicy.entries.forEach { pol ->
                            FilterTabButton(pol.displayName, player.conquestPolicy == pol) { onSetConquestPolicy(pol) }
                        }
                    }
                    Text(player.conquestPolicy.desc, fontSize = 12.sp, color = OrionColors.TextSecondary)
                    Text("ACTIVE POLICY EDICTS (${player.activePolicies.size}/3)", style = MaterialTheme.typography.labelMedium, fontSize = 12.sp, color = OrionColors.AmberGold)
                    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        PolicyEdict.entries.forEach { edict ->
                            val active = player.activePolicies.contains(edict)
                            OutlinedButton(
                                onClick = { onTogglePolicy(edict) },
                                modifier = Modifier.heightIn(min = 48.dp),
                                border = BorderStroke(1.dp, if (active) OrionColors.EmeraldSuccess else OrionColors.BorderSubtle),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = if (active) OrionColors.EmeraldSuccess.copy(alpha = 0.16f) else Color.Transparent
                                ),
                                contentPadding = PaddingValues(horizontal = 10.dp)
                            ) {
                                Text("${edict.title} (-${edict.upkeepBc} BC)", fontSize = 11.sp, color = if (active) OrionColors.EmeraldSuccess else OrionColors.TextSecondary)
                            }
                        }
                    }
                }
            }
        }

        // Council & Hireable Leaders
        item {
            Surface(
                color = OrionColors.PanelSlate,
                border = BorderStroke(1.dp, OrionColors.AmberGold.copy(alpha = 0.55f)),
                shape = RoundedCornerShape(10.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("IMPERIAL COUNCIL & HEROES (${player.leaders.size} ACTIVE)", style = MaterialTheme.typography.labelMedium, color = OrionColors.AmberGold)
                    player.leaders.forEach { ldr ->
                        Surface(color = OrionColors.SurfaceElevated, shape = RoundedCornerShape(8.dp)) {
                            Row(modifier = Modifier.fillMaxWidth().padding(10.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${ldr.name} (${ldr.role.displayName} Lv.${ldr.level})", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = OrionColors.EmeraldSuccess)
                                    Text("${ldr.bonusDesc} • XP ${ldr.xp}", fontSize = 11.sp, color = OrionColors.TextSecondary)
                                    if (ldr.equippedItem != null) {
                                        Text("⚑ ${ldr.equippedItem?.title} — ${ldr.equippedItem?.description}", fontSize = 11.sp, color = OrionColors.AmberGold)
                                    }
                                }
                                // Roadmap 3.9: role item offer — buy once, passive bonus while equipped.
                                if (ldr.equippedItem == null) {
                                    LeaderItem.entries.firstOrNull { it.role == ldr.role }?.let { roleItem ->
                                        OutlinedButton(
                                            onClick = { onBuyLeaderItem(ldr.id, roleItem) },
                                            enabled = player.bc >= roleItem.costBc,
                                            modifier = Modifier.heightIn(min = 48.dp),
                                            border = BorderStroke(1.dp, OrionColors.AmberGold.copy(alpha = 0.6f)),
                                            contentPadding = PaddingValues(horizontal = 10.dp)
                                        ) {
                                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                Text("Equip ${roleItem.title}", fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                Text("${roleItem.costBc} BC", style = MonoNumericStyle.copy(fontSize = 11.sp), color = if (player.bc >= roleItem.costBc) OrionColors.AmberGold else OrionColors.TextSecondary)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    if (player.availableLeaders.isNotEmpty()) {
                        Text("AVAILABLE RECRUITS", style = MaterialTheme.typography.labelMedium, fontSize = 12.sp, color = accent)
                        player.availableLeaders.take(3).forEach { cand ->
                            Surface(color = OrionColors.SpaceBlack, border = BorderStroke(1.dp, OrionColors.BorderSubtle), shape = RoundedCornerShape(8.dp)) {
                                Row(modifier = Modifier.fillMaxWidth().padding(10.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                        Text("${cand.name} (${cand.role.displayName})", fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                                        Text(cand.bonusDesc, fontSize = 11.sp, color = OrionColors.TextSecondary)
                                        if (player.race in cand.favoredRaces) {
                                            Text("★ RACIAL AFFINITY: draws on ${player.race.name.lowercase().replace("_", " ")} traditions", fontSize = 12.sp, color = OrionColors.AmberGold)
                                        }
                                    }
                                    Button(
                                        onClick = { onHireLeader(cand.id) },
                                        enabled = player.bc >= cand.hireCostBc,
                                        modifier = Modifier.heightIn(min = 48.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp)
                                    ) {
                                        Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("${cand.hireCostBc} BC", fontSize = 11.sp)
                                    }
                                }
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
                        val lang = LocalAppLanguage.current
                        val isHatred = com.stellarorion.strategy.data.GameData.DIPLOMATIC_HATRED.any {
                            (it.first == rival.race && it.second == player.race) ||
                            (it.second == rival.race && it.first == player.race)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(rival.name, style = MaterialTheme.typography.titleMedium, color = empColor)
                            Text("${rival.category.displayName} • Leader: ${rival.leader} • $systemsCount Systems", style = MaterialTheme.typography.bodyMedium, fontSize = 12.sp, color = OrionColors.TextSecondary)
                            if (isHatred) {
                                Text("RACIAL HATRED", fontSize = 12.sp, color = OrionColors.CrimsonDanger, fontWeight = FontWeight.Bold)
                            }
                            Text(
                                "${rival.personality.localizedTitle(lang)} — ${rival.personality.localizedDesc(lang)}",
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 12.sp,
                                color = if (rival.personality == com.stellarorion.strategy.domain.model.AiPersonality.AGGRESSOR) OrionColors.CrimsonDanger else OrionColors.IndigoAccent
                            )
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
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = OrionColors.EmeraldSuccess, contentColor = Color(0xFF02160E))
                            ) {
                                Icon(Icons.Default.Handshake, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Peace", maxLines = 1)
                            }
                        } else {
                            Button(
                                onClick = { onDeclareWar(rival.id) },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = OrionColors.CrimsonDanger, contentColor = Color.White)
                            ) {
                                Icon(Icons.Default.Warning, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("War", maxLines = 1)
                            }
                        }

                        if (status != DiplomaticStatus.ALLIANCE && status != DiplomaticStatus.WAR) {
                            OutlinedButton(onClick = { onFormAlliance(rival.id) }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                                Text("Alliance", fontSize = 12.sp, maxLines = 1)
                            }
                        }

                        if (status != DiplomaticStatus.ALLIANCE && status != DiplomaticStatus.WAR && status != DiplomaticStatus.NON_AGGRESSION) {
                            // A pact keeps the rival from declaring war while it holds.
                            OutlinedButton(
                                onClick = { onSignNonAggressionPact(rival.id) },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                border = BorderStroke(1.dp, OrionColors.IndigoAccent)
                            ) {
                                Text("Pact", fontSize = 12.sp, color = OrionColors.IndigoAccent, maxLines = 1)
                            }
                        }

                        OutlinedButton(
                            onClick = { onSignTradeTreaty(rival.id) },
                            enabled = !hasTrade && status != DiplomaticStatus.WAR,
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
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

                    // Research pact & treaty betrayal row
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        val hasResearch = player.researchPactPartners.contains(rival.id)
                        OutlinedButton(
                            onClick = { onProposeResearchPact(rival.id) },
                            enabled = !hasResearch && status != DiplomaticStatus.WAR,
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                            border = BorderStroke(1.dp, OrionColors.EmeraldSuccess)
                        ) {
                            Text(
                                text = if (hasResearch) "RP +8% On" else str.researchPact,
                                color = if (hasResearch) OrionColors.EmeraldSuccess else OrionColors.EmeraldSuccess,
                                fontSize = if (isWide) 12.sp else 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        val hasAccess = player.militaryAccessPartners.contains(rival.id)
                        OutlinedButton(
                            onClick = { onSignMilitaryAccess(rival.id) },
                            enabled = !hasAccess && status != DiplomaticStatus.WAR,
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                            border = BorderStroke(1.dp, OrionColors.IndigoAccent)
                        ) {
                            Text(
                                text = if (hasAccess) "Access On" else "Access",
                                color = OrionColors.IndigoAccent,
                                fontSize = if (isWide) 12.sp else 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        OutlinedButton(
                            onClick = { onBreakTreaty(rival.id) },
                            enabled = hasTrade || hasResearch || hasAccess || status == DiplomaticStatus.NON_AGGRESSION || status == DiplomaticStatus.ALLIANCE,
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                            border = BorderStroke(1.dp, OrionColors.CrimsonDanger)
                        ) {
                            Text(str.breakTreaty, color = OrionColors.CrimsonDanger, fontSize = if (isWide) 12.sp else 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }

                    // Covert Espionage Row (agents scale success + counter-espionage)
                    // Roadmap 5.5: pheromone tracking — swarm races vs biological rivals.
                    if (player.race in GameData.RACIAL_ESPIONAGE_SPECIALS && rival.category == RaceCategory.BIOLOGICAL) {
                        Text(
                            "★ ${GameData.RACIAL_ESPIONAGE_SPECIAL_DESC}",
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 11.sp,
                            color = OrionColors.AmberGold
                        )
                    }
                    Text(
                        "Spy Network: ${player.spyAgents}/5 agents • Success ${((0.55 + player.spyAgents * 0.10) * 100).toInt()}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = OrionColors.IndigoAccent
                    )
                    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(
                            onClick = onTrainAgent,
                            enabled = player.spyAgents < 5 && player.bc >= 300,
                            modifier = Modifier.heightIn(min = 38.dp),
                            border = BorderStroke(1.dp, OrionColors.IndigoAccent),
                            contentPadding = PaddingValues(horizontal = 8.dp)
                        ) {
                            Icon(Icons.Default.Security, contentDescription = null, modifier = Modifier.size(14.dp), tint = OrionColors.IndigoAccent)
                            Spacer(Modifier.width(4.dp))
                            Text(str.trainAgent, fontSize = 12.sp, color = OrionColors.IndigoAccent)
                        }
                        EspionageMission.entries.forEach { mission ->
                            OutlinedButton(
                                onClick = { onExecuteEspionage(rival.id, mission) },
                                enabled = player.espionagePoints >= mission.costEp,
                                modifier = Modifier.heightIn(min = 38.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp)
                            ) {
                                Icon(Icons.Default.Security, contentDescription = null, modifier = Modifier.size(14.dp), tint = OrionColors.IndigoAccent)
                                Spacer(Modifier.width(4.dp))
                                Text("${mission.title} (${mission.costEp} EP)", fontSize = 12.sp)
                            }
                        }
                    }

                    // Denounce button (roadmap #2.5)
                    if (status != DiplomaticStatus.WAR) {
                        OutlinedButton(
                            onClick = { onDenounce(rival.id) },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                            border = BorderStroke(1.dp, OrionColors.CrimsonDanger)
                        ) {
                            Text("Denounce", color = OrionColors.CrimsonDanger, fontSize = 11.sp)
                        }
                    }

                    // Tech Market (roadmap #6/8): buy what they know, sell what they lack.
                    if (status != DiplomaticStatus.WAR) {
                        val buyables = com.stellarorion.strategy.domain.engine.GameEngine.techsBuyableFrom(gameState, player.id, rival.id)
                        val sellables = com.stellarorion.strategy.domain.engine.GameEngine.techsSellableTo(gameState, player.id, rival.id)
                        if (buyables.isNotEmpty() || sellables.isNotEmpty()) {
                            Text(str.techMarket, style = MaterialTheme.typography.labelSmall, color = OrionColors.AmberGold)
                            if (buyables.isNotEmpty()) {
                                Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    buyables.forEach { (tech, price) ->
                                        OutlinedButton(
                                            onClick = { onBuyTech(rival.id, tech.id) },
                                            enabled = player.bc >= price,
                                            modifier = Modifier.heightIn(min = 38.dp),
                                            border = BorderStroke(1.dp, OrionColors.EmeraldSuccess),
                                            contentPadding = PaddingValues(horizontal = 8.dp)
                                        ) {
                                            Text("${str.buyLabel}: ${tech.name} ($price)", fontSize = 12.sp, color = OrionColors.EmeraldSuccess, maxLines = 1)
                                        }
                                    }
                                }
                            }
                            if (sellables.isNotEmpty()) {
                                Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    sellables.forEach { (tech, price) ->
                                        OutlinedButton(
                                            onClick = { onSellTech(rival.id, tech.id) },
                                            modifier = Modifier.heightIn(min = 38.dp),
                                            border = BorderStroke(1.dp, OrionColors.AmberGold),
                                            contentPadding = PaddingValues(horizontal = 8.dp)
                                        ) {
                                            Text("${str.sellLabel}: ${tech.name} (+$price)", fontSize = 12.sp, color = OrionColors.AmberGold, maxLines = 1)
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
