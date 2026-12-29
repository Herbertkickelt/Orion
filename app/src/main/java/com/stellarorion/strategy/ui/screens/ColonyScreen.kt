package com.stellarorion.strategy.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.withStyle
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
import com.stellarorion.strategy.ui.components.AnimatedPlanetOrb
import com.stellarorion.strategy.ui.LocalAppLanguage
import com.stellarorion.strategy.ui.techName
import com.stellarorion.strategy.ui.LocalAppStrings
import com.stellarorion.strategy.ui.localizedName
import com.stellarorion.strategy.ui.localizedBonusDesc
import com.stellarorion.strategy.ui.localized
import com.stellarorion.strategy.ui.LocalAnimationsEnabled
import com.stellarorion.strategy.ui.theme.LocalHudAccent
import com.stellarorion.strategy.ui.theme.MonoNumericStyle
import com.stellarorion.strategy.ui.theme.OrionColors
import androidx.compose.animation.core.*
import kotlin.math.roundToInt

@Composable
fun ColonyScreen(
    gameState: GameState,
    selectedSystemId: String?,
    onUpdateSliders: (String, Int, Int, Int) -> Unit,
    onToggleAutoGovernor: (String) -> Unit,
    onRushBuyBuild: (String) -> Unit,
    onQueueTerraform: (String) -> Unit,
    onQueueBuilding: (String, BuildingType) -> Unit,
    onQueueShip: (String, HullSize) -> Unit,
    onQueueCustomShip: (String, ShipDesign) -> Unit,
    onQueueMegastructure: (String, MegastructureType) -> Unit,
    onSetSpecialization: (String, String, PlanetSpecialization) -> Unit,
    onQueueImperial: (BuildItemType, String, Int) -> Unit,
    onClearImperialQueue: () -> Unit,
    onSetBuildFocus: (BuildFocus) -> Unit
) {
    val accent = LocalHudAccent.current
    val str = LocalAppStrings.current
    val lang = LocalAppLanguage.current
    val playerEmpire = gameState.empires.firstOrNull { it.id == gameState.playerEmpireId }
    val ownedPlanets = remember(gameState.systems, gameState.playerEmpireId) {
        gameState.systems.flatMap { sys ->
            sys.planets.filter { it.owner == gameState.playerEmpireId }
        }
    }

    var selectedPlanetId by remember(selectedSystemId) {
        val fromSys = ownedPlanets.firstOrNull { it.systemId == selectedSystemId }?.id
        mutableStateOf(fromSys ?: ownedPlanets.firstOrNull()?.id)
    }

    val activePlanet = ownedPlanets.firstOrNull { it.id == selectedPlanetId } ?: ownedPlanets.firstOrNull()
    val activeSystem = activePlanet?.let { p -> gameState.systems.firstOrNull { it.id == p.systemId } }
    val config = LocalConfiguration.current
    val isWide = config.screenWidthDp >= 720

    if (activePlanet == null || playerEmpire == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(str.noColonies, style = MaterialTheme.typography.titleMedium, color = OrionColors.TextSecondary)
        }
        return
    }

    if (isWide) {
        Row(
            modifier = Modifier.fillMaxSize().padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                modifier = Modifier.width(260.dp).fillMaxHeight(),
                color = OrionColors.PanelSlate,
                border = BorderStroke(1.dp, OrionColors.BorderSubtle),
                shape = RoundedCornerShape(10.dp)
            ) {
                LazyColumn(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        Text("${str.imperialColonies} (${ownedPlanets.size})", style = MaterialTheme.typography.labelMedium, color = accent)
                    }
                    items(ownedPlanets, key = { it.id }) { planet ->
                        ColonySelectorItem(
                            planet = planet,
                            selected = planet.id == activePlanet.id,
                            onClick = { selectedPlanetId = planet.id }
                        )
                    }
                }
            }
            Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                ColonyDetailHub(
                    planet = activePlanet,
                    system = activeSystem,
                    gameState = gameState,
                    playerEmpire = playerEmpire,
                    onUpdateSliders = onUpdateSliders,
                    onToggleAutoGovernor = onToggleAutoGovernor,
                    onRushBuyBuild = onRushBuyBuild,
                    onQueueTerraform = onQueueTerraform,
                    onQueueBuilding = onQueueBuilding,
                    onQueueShip = onQueueShip,
                    onQueueCustomShip = onQueueCustomShip,
                    onQueueMegastructure = onQueueMegastructure,
                    onSetSpecialization = onSetSpecialization,
                onQueueImperial = onQueueImperial,
                onClearImperialQueue = onClearImperialQueue,
                onSetBuildFocus = onSetBuildFocus
                )
            }
        }
    } else {
        Column(modifier = Modifier.fillMaxSize().padding(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ownedPlanets.forEach { planet ->
                    val selected = planet.id == activePlanet.id
                    Surface(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { selectedPlanetId = planet.id },
                        color = if (selected) accent.copy(alpha = 0.2f) else OrionColors.PanelSlate,
                        border = BorderStroke(1.dp, if (selected) accent else OrionColors.BorderSubtle),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
                            Text(planet.name, fontWeight = FontWeight.SemiBold, color = if (selected) accent else OrionColors.TextPrimary)
                            Text("Pop ${planet.pops.size}/${planet.maxPopulation}", style = MonoNumericStyle.copy(fontSize = 11.sp), color = OrionColors.TextSecondary)
                        }
                    }
                }
            }
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                ColonyDetailHub(
                    planet = activePlanet,
                    system = activeSystem,
                    gameState = gameState,
                    playerEmpire = playerEmpire,
                    onUpdateSliders = onUpdateSliders,
                    onToggleAutoGovernor = onToggleAutoGovernor,
                    onRushBuyBuild = onRushBuyBuild,
                    onQueueTerraform = onQueueTerraform,
                    onQueueBuilding = onQueueBuilding,
                    onQueueShip = onQueueShip,
                    onQueueCustomShip = onQueueCustomShip,
                    onQueueMegastructure = onQueueMegastructure,
                    onSetSpecialization = onSetSpecialization,
                onQueueImperial = onQueueImperial,
                onClearImperialQueue = onClearImperialQueue,
                onSetBuildFocus = onSetBuildFocus
                )
            }
        }
    }
}

@Composable
private fun ColonySelectorItem(planet: Planet, selected: Boolean, onClick: () -> Unit) {
    val accent = LocalHudAccent.current
    // Roadmap 6.8: the active colony breathes with the HUD accent color.
    val animationsEnabled = LocalAnimationsEnabled.current
    val pulseAlpha by rememberInfiniteTransition(label = "colony_pulse").animateFloat(
        initialValue = 0.35f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(tween(1300, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "colonyPulseAlpha"
    )
    val borderAlpha = if (selected && animationsEnabled) pulseAlpha else if (selected) 0.9f else 1f
    Surface(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).clickable(onClick = onClick),
        color = if (selected) OrionColors.SurfaceElevated else OrionColors.SpaceBlack,
        border = BorderStroke(1.dp, if (selected) accent.copy(alpha = borderAlpha) else OrionColors.BorderSubtle),
        shape = RoundedCornerShape(8.dp)
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(planet.name, fontWeight = FontWeight.Bold, color = if (selected) accent else OrionColors.TextPrimary)
            Text("${planet.type.name} | Pop ${planet.pops.size}/${planet.maxPopulation}", style = MonoNumericStyle.copy(fontSize = 11.sp), color = OrionColors.TextSecondary)
            Text(
                text = planet.currentBuild?.let { "Building: ${it.itemId}" } ?: "Queue Idle",
                style = MaterialTheme.typography.labelMedium,
                color = if (planet.currentBuild != null) OrionColors.AmberGold else OrionColors.TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ColonyDetailHub(
    planet: Planet,
    system: StarSystem?,
    gameState: GameState,
    playerEmpire: Empire,
    onUpdateSliders: (String, Int, Int, Int) -> Unit,
    onToggleAutoGovernor: (String) -> Unit,
    onRushBuyBuild: (String) -> Unit,
    onQueueTerraform: (String) -> Unit,
    onQueueBuilding: (String, BuildingType) -> Unit,
    onQueueShip: (String, HullSize) -> Unit,
    onQueueCustomShip: (String, ShipDesign) -> Unit,
    onQueueMegastructure: (String, MegastructureType) -> Unit,
    onSetSpecialization: (String, String, PlanetSpecialization) -> Unit,
    onQueueImperial: (BuildItemType, String, Int) -> Unit,
    onClearImperialQueue: () -> Unit,
    onSetBuildFocus: (BuildFocus) -> Unit
) {
    val accent = LocalHudAccent.current
    val str = LocalAppStrings.current
    val lang = LocalAppLanguage.current
    var buildCategoryTab by remember { mutableIntStateOf(0) } // 0 = Buildings, 1 = Hulls, 2 = Blueprints, 3 = Megastructures
    val bannerDrawable = when (planet.type) {
        PlanetType.VOLCANIC, PlanetType.BARREN, PlanetType.ARID -> R.drawable.planet_volcanic_surface
        else -> R.drawable.planet_terran_surface
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 16.dp)
    ) {
        // Imperial build queue (roadmap #31): empire-wide auto-assign queue.
        item {
            Surface(color = OrionColors.PanelSlate, border = BorderStroke(1.dp, OrionColors.IndigoAccent), shape = RoundedCornerShape(10.dp)) {
                Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("IMPERIAL QUEUE", style = MaterialTheme.typography.labelSmall, color = OrionColors.IndigoAccent)
                        OutlinedButton(
                            onClick = onClearImperialQueue,
                            enabled = gameState.empireBuildQueue.isNotEmpty(),
                            contentPadding = PaddingValues(horizontal = 8.dp)
                        ) {
                            Text("Clear (${gameState.empireBuildQueue.size})", fontSize = 12.sp, color = OrionColors.TextSecondary)
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(
                            Triple("Factory", BuildItemType.BUILDING, BuildingType.FACTORY.name),
                            Triple("Lab", BuildItemType.BUILDING, BuildingType.RESEARCH_LAB.name),
                            Triple("Colony Ship", BuildItemType.SHIP, "colony_ship"),
                            Triple("Destroyer", BuildItemType.SHIP, "destroyer")
                        ).forEach { (label, type, itemId) ->
                            OutlinedButton(
                                onClick = { onQueueImperial(type, itemId, if (type == BuildItemType.SHIP) 200 else 120) },
                                modifier = Modifier.heightIn(min = 36.dp),
                                border = BorderStroke(1.dp, OrionColors.IndigoAccent),
                                contentPadding = PaddingValues(horizontal = 8.dp)
                            ) {
                                Text("+ $label", fontSize = 12.sp, color = OrionColors.IndigoAccent)
                            }
                        }
                    }
                    if (gameState.empireBuildQueue.isNotEmpty()) {
                        Text(
                            "Queue: " + gameState.empireBuildQueue.joinToString(" → ") { it.itemId },
                            fontSize = 11.sp,
                            color = OrionColors.TextSecondary
                        )
                    } else {
                        Text("Idle colonies pull queued items automatically.", fontSize = 12.sp, color = OrionColors.TextSecondary)
                    }
                }
            }
        }
        // Planet Banner Card with Animated 3D Orb & Landmarks
        item {
            Surface(
                color = OrionColors.PanelSlate,
                border = BorderStroke(1.dp, if (planet.blockadedBy != null) OrionColors.CrimsonDanger else OrionColors.BorderSubtle),
                shape = RoundedCornerShape(12.dp)
            ) {
                Box(modifier = Modifier.fillMaxWidth().height(150.dp)) {
                    Image(
                        painter = painterResource(id = bannerDrawable),
                        contentDescription = planet.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize().alpha(0.45f)
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Brush.horizontalGradient(listOf(OrionColors.SpaceBlack.copy(alpha = 0.94f), OrionColors.SpaceBlack.copy(alpha = 0.45f))))
                    )
                    Row(
                        modifier = Modifier.fillMaxSize().padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(planet.name, style = MaterialTheme.typography.headlineMedium, color = OrionColors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    text = buildAnnotatedString {
                                        append("${planet.type.name} • ${planet.mineralRichness.name}")
                                        planet.rarityYield?.let { r ->
                                            val glowColor = when (r) {
                                                "Neutronium" -> Color(0xFF94A3B8)
                                                "Xenon" -> Color(0xFF22D3EE)
                                                "Antimatter" -> Color(0xFFF472B6)
                                                "Terraxite" -> Color(0xFFD97706)
                                                else -> Color(0xFF94A3B8)
                                            }
                                            withStyle(SpanStyle(color = glowColor, fontWeight = FontWeight.Bold)) {
                                                append(" ◆ $r")
                                            }
                                        }
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = OrionColors.AmberGold
                                )
                                planet.landmark?.let { lm ->
                                    Text("Landmark: $lm", style = MaterialTheme.typography.labelMedium, fontSize = 11.sp, color = OrionColors.EmeraldSuccess)
                                }
                                if (planet.blockadedBy != null) {
                                    Text("ORBITAL BLOCKADE (-35% OUTPUT)", style = MaterialTheme.typography.labelMedium, fontSize = 11.sp, color = OrionColors.CrimsonDanger)
                                }
                            }
                            Text(
                                text = "POP ${planet.pops.size}/${planet.maxPopulation}  •  MORALE ${planet.morale}%  •  POLL ${planet.pollution}%",
                                style = MonoNumericStyle.copy(fontSize = 11.sp),
                                color = if (planet.pollution > 45) OrionColors.CrimsonDanger else accent
                            )
                        }
                        AnimatedPlanetOrb(
                            planetType = planet.type,
                            hasRings = planet.landmark != null || system?.megastructure != null,
                            modifier = Modifier.size(104.dp)
                        )
                    }
                }
            }
        }

        // Economy & Governor Card
        item {
            Surface(
                color = OrionColors.PanelSlate,
                border = BorderStroke(1.dp, OrionColors.BorderSubtle),
                shape = RoundedCornerShape(10.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(str.workforceEcology, style = MaterialTheme.typography.labelMedium, color = accent)
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Auto-Governor", fontSize = 12.sp, color = OrionColors.TextSecondary)
                            Switch(checked = planet.autoGovernor, onCheckedChange = { onToggleAutoGovernor(planet.id) })
                        }
                    }
                    // Colony focus (roadmap #23): Factory / Research / Trade specializations.
                    Text(str.colonyFocus, style = MaterialTheme.typography.labelSmall, color = OrionColors.TextSecondary)
                    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        PlanetSpecialization.entries.forEach { spec ->
                            val active = planet.specialization == spec
                            OutlinedButton(
                                onClick = { onSetSpecialization(planet.systemId, planet.id, spec) },
                                modifier = Modifier.heightIn(min = 48.dp),
                                border = BorderStroke(1.dp, if (active) accent else OrionColors.BorderSubtle),
                                contentPadding = PaddingValues(horizontal = 8.dp)
                            ) {
                                Text(
                                    spec.localized(lang),
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    color = if (active) accent else OrionColors.TextSecondary,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                        }
                    }
                    AllocationSliderRow("Agriculture / Habitation", planet.foodAlloc, OrionColors.EmeraldSuccess) { v ->
                        onUpdateSliders(planet.id, v, planet.prodAlloc, planet.researchAlloc)
                    }
                    AllocationSliderRow("Industry / Alloys", planet.prodAlloc, OrionColors.AmberGold) { v ->
                        onUpdateSliders(planet.id, planet.foodAlloc, v, planet.researchAlloc)
                    }
                    AllocationSliderRow("Science Labs", planet.researchAlloc, accent) { v ->
                        onUpdateSliders(planet.id, planet.foodAlloc, planet.prodAlloc, v)
                    }

                    if (planet.type != PlanetType.GAIA && playerEmpire.researchedTechs.contains("planet_3")) {
                        OutlinedButton(
                            onClick = { onQueueTerraform(planet.id) },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                            border = BorderStroke(1.dp, OrionColors.EmeraldSuccess)
                        ) {
                            Icon(Icons.Default.Public, contentDescription = null, tint = OrionColors.EmeraldSuccess)
                            Spacer(Modifier.width(6.dp))
                            Text("Terraform Biosphere (220 PROD)", color = OrionColors.EmeraldSuccess)
                        }
                    }
                }
            }
        }

        // Active Construction Progress & Queue
        item {
            Surface(
                color = OrionColors.PanelSlate,
                border = BorderStroke(1.dp, OrionColors.BorderSubtle),
                shape = RoundedCornerShape(10.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("${str.constructionQueue} (${planet.buildQueue.size}/5)", style = MaterialTheme.typography.labelMedium, color = OrionColors.AmberGold)
                        val cur = planet.currentBuild
                        if (cur != null) {
                            val rushCost = ((cur.cost - cur.progress).coerceAtLeast(1)) * 2
                            OutlinedButton(
                                onClick = { onRushBuyBuild(planet.id) },
                                enabled = playerEmpire.bc >= rushCost && cur.progress < cur.cost,
                                modifier = Modifier.heightIn(min = 38.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp)
                            ) {
                                Icon(Icons.Default.Bolt, contentDescription = null, tint = OrionColors.AmberGold, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Rush ($rushCost BC)", fontSize = 11.sp, color = OrionColors.AmberGold)
                            }
                        }
                    }
                    val cur = planet.currentBuild
                    if (cur != null) {
                        val frac = (cur.progress.toFloat() / cur.cost.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${cur.type.name}: ${cur.itemId}", fontWeight = FontWeight.SemiBold)
                            Text("${cur.progress} / ${cur.cost} PROD", style = MonoNumericStyle, color = OrionColors.AmberGold)
                        }
                        LinearProgressIndicator(
                            progress = { frac },
                            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                            color = OrionColors.AmberGold,
                            trackColor = OrionColors.SurfaceElevated
                        )
                        if (planet.buildQueue.isNotEmpty()) {
                            Text(
                                text = "Next: " + planet.buildQueue.joinToString(" -> ") { it.itemId },
                                style = MaterialTheme.typography.labelMedium,
                                color = OrionColors.TextSecondary
                            )
                        }
                    } else {
                        Text("Orbital slipways idle. Enqueue buildings or starships below.", color = OrionColors.TextSecondary)
                    }
                }
            }
        }

        // Catalog Category Switcher
        item {
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                val visibleBuildingCount = BuildingType.entries.mapNotNull { GameData.BUILDINGS[it] }
                    .count { b ->
                        !planet.buildings.contains(b.id) &&
                            (b.requiredTechId == null || playerEmpire.researchedTechs.contains(b.requiredTechId)) &&
                            GameData.canEmpireBuild(playerEmpire, b)
                    }
                // Roadmap 5.2: hull count = standard hulls + the empire's own racial hull.
                val designableHullCount = HullSize.entries.mapNotNull { GameData.SHIP_HULLS[it] }
                    .count { GameData.canEmpireDesign(playerEmpire, it) }
                val tabs = listOf("Buildings ($visibleBuildingCount)", "Hulls ($designableHullCount)", "Designs (${playerEmpire.customDesigns.size})", "Megastructures")
                tabs.forEachIndexed { idx, label ->
                    val selected = buildCategoryTab == idx
                    OutlinedButton(
                        onClick = { buildCategoryTab = idx },
                        modifier = Modifier.heightIn(min = 48.dp),
                        border = BorderStroke(1.dp, if (selected) accent else OrionColors.BorderSubtle),
                        colors = ButtonDefaults.outlinedButtonColors(containerColor = if (selected) accent.copy(alpha = 0.16f) else Color.Transparent),
                        contentPadding = PaddingValues(horizontal = 10.dp)
                    ) {
                        Text(label, fontSize = 11.sp, maxLines = 1, color = if (selected) accent else OrionColors.TextSecondary)
                    }
                }
            }
        }

        when (buildCategoryTab) {
            0 -> {
                // Roadmap UX: hide buildings that are already present or still tech-locked.
                // Roadmap 5.6: racial structures only appear for the race that owns them.
                val buildings = BuildingType.entries.mapNotNull { GameData.BUILDINGS[it] }
                    .filter { b ->
                        !planet.buildings.contains(b.id) &&
                            (b.requiredTechId == null || playerEmpire.researchedTechs.contains(b.requiredTechId)) &&
                            GameData.canEmpireBuild(playerEmpire, b)
                    }
                if (buildings.isEmpty()) {
                    item { Text("All available structures are already built here.", color = OrionColors.TextSecondary, modifier = Modifier.padding(12.dp), fontSize = 12.sp) }
                }
                items(buildings, key = { it.id.name }) { building ->
                    val isBuilt = planet.buildings.contains(building.id)
                    val reqTech = building.requiredTechId
                    val techOk = reqTech == null || playerEmpire.researchedTechs.contains(reqTech)
                    Surface(
                        color = OrionColors.PanelSlate,
                        border = BorderStroke(1.dp, if (isBuilt) OrionColors.EmeraldSuccess.copy(alpha = 0.5f) else OrionColors.BorderSubtle),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                                Text(building.localizedName(lang), fontWeight = FontWeight.SemiBold, color = OrionColors.TextPrimary)
                                if (reqTech != null && !techOk) {
                                    val techName = GameData.TECHNOLOGIES.firstOrNull { it.id == reqTech }?.let { it.techName(lang) } ?: reqTech
                                    Text("Requires: $techName", fontSize = 12.sp, color = OrionColors.CrimsonDanger)
                                }
                                Text(building.description, style = MaterialTheme.typography.bodyMedium, fontSize = 12.sp, color = OrionColors.TextSecondary)
                                Text("Cost: ${building.cost} PROD • Upkeep: ${building.maintenance} BC", style = MonoNumericStyle.copy(fontSize = 11.sp), color = OrionColors.AmberGold)
                            }
                            if (isBuilt) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = "Built", tint = OrionColors.EmeraldSuccess)
                                    Spacer(Modifier.width(4.dp))
                                    Text(str.built, style = MaterialTheme.typography.labelMedium, color = OrionColors.EmeraldSuccess)
                                }
                            } else {
                                Button(
                                    onClick = { onQueueBuilding(planet.id, building.id) },
                                    enabled = techOk,
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text(if (techOk) "Queue" else "Locked")
                                }
                            }
                        }
                    }
                }
            }
            1 -> {
                // Roadmap 5.2: racial hulls only appear for the owning race.
                val hulls = HullSize.entries.mapNotNull { GameData.SHIP_HULLS[it] }
                    .filter { GameData.canEmpireDesign(playerEmpire, it) }
                items(hulls, key = { it.id.name }) { hull ->
                    val reqTech = hull.requiredTechId
                    val techOk = reqTech == null || playerEmpire.researchedTechs.contains(reqTech)
                    Surface(
                        color = OrionColors.PanelSlate,
                        border = BorderStroke(1.dp, OrionColors.BorderSubtle),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                                Text(hull.localizedName(lang), fontWeight = FontWeight.SemiBold, color = OrionColors.TextPrimary)
                                Text(
                                    "Cost: ${hull.cost} PROD • Alloys: ${hull.alloyCost} • HP ${hull.hp + hull.bonusHp} • Upkeep ${hull.upkeepBc} BC", // Roadmap 5.2: HP includes the racial hull bonus
                                    style = MonoNumericStyle.copy(fontSize = 11.sp),
                                    color = accent
                                )
                                // Roadmap 5.2: racial hull signature bonus line.
                                hull.localizedBonusDesc(lang)?.let { bd ->
                                    Text("★ $bd", fontSize = 11.sp, color = OrionColors.AmberGold)
                                }
                            }
                            Button(
                                onClick = { onQueueShip(planet.id, hull.id) },
                                enabled = techOk,
                                modifier = Modifier.heightIn(min = 48.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = OrionColors.AmberGold, contentColor = Color(0xFF1A1000))
                            ) {
                                Text(if (techOk) "Build" else "Locked")
                            }
                        }
                    }
                }
            }
            2 -> {
                if (playerEmpire.customDesigns.isEmpty()) {
                    item {
                        Text("Design custom warships in the Shipyard tab to build them here.", color = OrionColors.TextSecondary, modifier = Modifier.padding(8.dp))
                    }
                } else {
                    items(playerEmpire.customDesigns, key = { it.id }) { bp ->
                        Surface(
                            color = OrionColors.PanelSlate,
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.5f)),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                                    Text(bp.name, fontWeight = FontWeight.Bold, color = OrionColors.TextPrimary)
                                    Text("${bp.hull.name} • ATK ${bp.attack} / DEF ${bp.defense} / HP ${bp.hp} • ${bp.special.name}", style = MonoNumericStyle.copy(fontSize = 11.sp), color = accent)
                                }
                                Button(onClick = { onQueueCustomShip(planet.id, bp) }, modifier = Modifier.heightIn(min = 48.dp)) {
                                    Icon(Icons.Default.RocketLaunch, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Build")
                                }
                            }
                        }
                    }
                }
            }
            else -> {
                val existingMega = system?.megastructure
                if (existingMega != null) {
                    item {
                        Surface(
                            color = OrionColors.SurfaceElevated,
                            border = BorderStroke(1.dp, OrionColors.EmeraldSuccess),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                                Text("SYSTEM MEGASTRUCTURE: ${existingMega.name}", fontWeight = FontWeight.Bold, color = OrionColors.EmeraldSuccess)
                                Text(existingMega.bonus, style = MonoNumericStyle.copy(fontSize = 12.sp), color = OrionColors.AmberGold)
                            }
                        }
                    }
                }
                val techOk = playerEmpire.researchedTechs.contains("mega_1")
                items(MegastructureType.entries, key = { it.name }) { mType ->
                    Surface(
                        color = OrionColors.PanelSlate,
                        border = BorderStroke(1.dp, OrionColors.IndigoAccent.copy(alpha = 0.6f)),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                                Text(mType.displayName, fontWeight = FontWeight.Bold, color = OrionColors.TextPrimary)
                                Text(mType.bonusDesc, fontSize = 12.sp, color = OrionColors.EmeraldSuccess)
                                Text("Cost: ${mType.cost} PROD • Requires Megastructure Engineering", style = MonoNumericStyle.copy(fontSize = 11.sp), color = OrionColors.AmberGold)
                            }
                            Button(
                                onClick = { onQueueMegastructure(planet.id, mType) },
                                enabled = techOk && existingMega == null,
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Default.Build, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(if (!techOk) "Tech" else if (existingMega != null) "Built" else "Forge")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AllocationSliderRow(label: String, value: Int, accent: Color, onChange: (Int) -> Unit) {
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, fontSize = 13.sp, color = OrionColors.TextPrimary)
            Text("$value%", style = MonoNumericStyle, color = accent)
        }
        Slider(
            value = value.toFloat(),
            onValueChange = { onChange(it.roundToInt()) },
            valueRange = 0f..100f,
            colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent, inactiveTrackColor = OrionColors.SurfaceElevated)
        )
    }
}
