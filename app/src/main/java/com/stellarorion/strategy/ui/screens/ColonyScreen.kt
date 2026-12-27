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
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.RocketLaunch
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
import kotlin.math.roundToInt

@Composable
fun ColonyScreen(
    gameState: GameState,
    selectedSystemId: String?,
    onUpdateSliders: (String, Int, Int, Int) -> Unit,
    onQueueBuilding: (String, BuildingType) -> Unit,
    onQueueShip: (String, HullSize) -> Unit
) {
    val ownedPlanets = remember(gameState.systems, gameState.playerEmpireId) {
        gameState.systems.flatMap { sys ->
            sys.planets.filter { it.owner == gameState.playerEmpireId }
        }
    }

    var selectedPlanetId by remember(ownedPlanets, selectedSystemId) {
        val fromSys = ownedPlanets.firstOrNull { it.systemId == selectedSystemId }?.id
        mutableStateOf(fromSys ?: ownedPlanets.firstOrNull()?.id)
    }

    val activePlanet = ownedPlanets.firstOrNull { it.id == selectedPlanetId } ?: ownedPlanets.firstOrNull()
    val config = LocalConfiguration.current
    val isWide = config.screenWidthDp >= 720

    if (activePlanet == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                "No controlled colonies remaining.",
                style = MaterialTheme.typography.titleMedium,
                color = OrionColors.TextSecondary
            )
        }
        return
    }

    if (isWide) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                modifier = Modifier
                    .width(260.dp)
                    .fillMaxHeight(),
                color = OrionColors.PanelSlate,
                border = BorderStroke(1.dp, OrionColors.BorderSubtle),
                shape = RoundedCornerShape(10.dp)
            ) {
                LazyColumn(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        Text(
                            "IMPERIAL COLONIES (${ownedPlanets.size})",
                            style = MaterialTheme.typography.labelMedium,
                            color = OrionColors.LaserCyan
                        )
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
                    onUpdateSliders = onUpdateSliders,
                    onQueueBuilding = onQueueBuilding,
                    onQueueShip = onQueueShip
                )
            }
        }
    } else {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ownedPlanets.forEach { planet ->
                    val selected = planet.id == activePlanet.id
                    Surface(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { selectedPlanetId = planet.id },
                        color = if (selected) OrionColors.LaserCyan.copy(alpha = 0.2f) else OrionColors.PanelSlate,
                        border = BorderStroke(1.dp, if (selected) OrionColors.LaserCyan else OrionColors.BorderSubtle),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
                            Text(
                                text = planet.name,
                                fontWeight = FontWeight.SemiBold,
                                color = if (selected) OrionColors.LaserCyan else OrionColors.TextPrimary
                            )
                            Text(
                                text = "Pop ${planet.pops.size}/${planet.maxPopulation}",
                                style = MonoNumericStyle.copy(fontSize = 11.sp),
                                color = OrionColors.TextSecondary
                            )
                        }
                    }
                }
            }
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                ColonyDetailHub(
                    planet = activePlanet,
                    onUpdateSliders = onUpdateSliders,
                    onQueueBuilding = onQueueBuilding,
                    onQueueShip = onQueueShip
                )
            }
        }
    }
}

@Composable
private fun ColonySelectorItem(
    planet: Planet,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick),
        color = if (selected) OrionColors.SurfaceElevated else OrionColors.SpaceBlack,
        border = BorderStroke(1.dp, if (selected) OrionColors.LaserCyan else OrionColors.BorderSubtle),
        shape = RoundedCornerShape(8.dp)
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(planet.name, fontWeight = FontWeight.Bold, color = if (selected) OrionColors.LaserCyan else OrionColors.TextPrimary)
            Text(
                "${planet.type.name} | Pop ${planet.pops.size}/${planet.maxPopulation}",
                style = MonoNumericStyle.copy(fontSize = 11.sp),
                color = OrionColors.TextSecondary
            )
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
    onUpdateSliders: (String, Int, Int, Int) -> Unit,
    onQueueBuilding: (String, BuildingType) -> Unit,
    onQueueShip: (String, HullSize) -> Unit
) {
    var buildCategoryTab by remember { mutableIntStateOf(0) } // 0 = Buildings, 1 = Ships

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 16.dp)
    ) {
        // Planet Banner Card
        item {
            Surface(
                color = OrionColors.PanelSlate,
                border = BorderStroke(1.dp, OrionColors.BorderSubtle),
                shape = RoundedCornerShape(12.dp)
            ) {
                Box(modifier = Modifier.fillMaxWidth().height(132.dp)) {
                    Image(
                        painter = painterResource(id = R.drawable.planet_terran_surface),
                        contentDescription = planet.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize().alpha(0.55f)
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(OrionColors.SpaceBlack.copy(alpha = 0.92f), Color.Transparent)
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = planet.name,
                                style = MaterialTheme.typography.headlineMedium,
                                color = OrionColors.TextPrimary
                            )
                            Text(
                                text = "${planet.type.name} WORLD • ${planet.mineralRichness.name} MINERALS",
                                style = MaterialTheme.typography.labelMedium,
                                color = OrionColors.AmberGold
                            )
                        }
                        val workers = planet.pops.count { it.job == PopJob.WORKER }
                        val scientists = planet.pops.count { it.job == PopJob.SCIENTIST }
                        val admins = planet.pops.count { it.job == PopJob.ADMINISTRATOR }
                        Text(
                            text = "POP ${planet.pops.size}/${planet.maxPopulation}   |   WRK $workers  •  SCI $scientists  •  ADM $admins",
                            style = MonoNumericStyle.copy(fontSize = 12.sp),
                            color = OrionColors.LaserCyan
                        )
                    }
                }
            }
        }

        // Economy Allocation Sliders
        item {
            Surface(
                color = OrionColors.PanelSlate,
                border = BorderStroke(1.dp, OrionColors.BorderSubtle),
                shape = RoundedCornerShape(10.dp)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        "PLANETARY WORKFORCE ALLOCATION",
                        style = MaterialTheme.typography.labelMedium,
                        color = OrionColors.LaserCyan
                    )
                    AllocationSliderRow(
                        label = "Agriculture (Growth)",
                        value = planet.foodAlloc,
                        accent = OrionColors.EmeraldSuccess,
                        onChange = { v -> onUpdateSliders(planet.id, v, planet.prodAlloc, planet.researchAlloc) }
                    )
                    AllocationSliderRow(
                        label = "Industry (Production)",
                        value = planet.prodAlloc,
                        accent = OrionColors.AmberGold,
                        onChange = { v -> onUpdateSliders(planet.id, planet.foodAlloc, v, planet.researchAlloc) }
                    )
                    AllocationSliderRow(
                        label = "Science (Research)",
                        value = planet.researchAlloc,
                        accent = OrionColors.LaserCyan,
                        onChange = { v -> onUpdateSliders(planet.id, planet.foodAlloc, planet.prodAlloc, v) }
                    )
                }
            }
        }

        // Active Construction Progress
        item {
            Surface(
                color = OrionColors.PanelSlate,
                border = BorderStroke(1.dp, OrionColors.BorderSubtle),
                shape = RoundedCornerShape(10.dp)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("ACTIVE CONSTRUCTION QUEUE", style = MaterialTheme.typography.labelMedium, color = OrionColors.AmberGold)
                    val cur = planet.currentBuild
                    if (cur != null) {
                        val frac = (cur.progress.toFloat() / cur.cost.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("${cur.type.name}: ${cur.itemId}", fontWeight = FontWeight.SemiBold)
                            Text("${cur.progress} / ${cur.cost} PROD", style = MonoNumericStyle, color = OrionColors.AmberGold)
                        }
                        LinearProgressIndicator(
                            progress = { frac },
                            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                            color = OrionColors.AmberGold,
                            trackColor = OrionColors.SurfaceElevated
                        )
                    } else {
                        Text("Orbital slipways and planetary constructors are idle. Select an order below.", color = OrionColors.TextSecondary)
                    }
                }
            }
        }

        // Queue Toggle: Infrastructure vs Starships
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { buildCategoryTab = 0 },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    border = BorderStroke(1.dp, if (buildCategoryTab == 0) OrionColors.LaserCyan else OrionColors.BorderSubtle),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = if (buildCategoryTab == 0) OrionColors.LaserCyan.copy(alpha = 0.16f) else Color.Transparent
                    )
                ) {
                    Icon(Icons.Default.Build, contentDescription = null, tint = OrionColors.LaserCyan)
                    Spacer(Modifier.width(6.dp))
                    Text("Buildings (9)", color = OrionColors.TextPrimary)
                }
                OutlinedButton(
                    onClick = { buildCategoryTab = 1 },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    border = BorderStroke(1.dp, if (buildCategoryTab == 1) OrionColors.AmberGold else OrionColors.BorderSubtle),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = if (buildCategoryTab == 1) OrionColors.AmberGold.copy(alpha = 0.16f) else Color.Transparent
                    )
                ) {
                    Icon(Icons.Default.RocketLaunch, contentDescription = null, tint = OrionColors.AmberGold)
                    Spacer(Modifier.width(6.dp))
                    Text("Starships (7)", color = OrionColors.TextPrimary)
                }
            }
        }

        if (buildCategoryTab == 0) {
            val buildings = BuildingType.entries.mapNotNull { GameData.BUILDINGS[it] }
            items(buildings, key = { it.id.name }) { building ->
                val isBuilt = planet.buildings.contains(building.id)
                val isQueued = planet.currentBuild?.type == BuildItemType.BUILDING &&
                    planet.currentBuild.itemId == building.id.name

                Surface(
                    color = OrionColors.PanelSlate,
                    border = BorderStroke(1.dp, if (isBuilt) OrionColors.EmeraldSuccess.copy(alpha = 0.5f) else OrionColors.BorderSubtle),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                            Text(building.name, fontWeight = FontWeight.SemiBold, color = OrionColors.TextPrimary)
                            Text(building.description, style = MaterialTheme.typography.bodyMedium, fontSize = 12.sp, color = OrionColors.TextSecondary)
                            Text(
                                "Cost: ${building.cost} PROD  •  Upkeep: ${building.maintenance} BC",
                                style = MonoNumericStyle.copy(fontSize = 11.sp),
                                color = OrionColors.AmberGold
                            )
                        }
                        if (isBuilt) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.CheckCircle, contentDescription = "Built", tint = OrionColors.EmeraldSuccess)
                                Spacer(Modifier.width(4.dp))
                                Text("Built", style = MaterialTheme.typography.labelMedium, color = OrionColors.EmeraldSuccess)
                            }
                        } else {
                            Button(
                                onClick = { onQueueBuilding(planet.id, building.id) },
                                enabled = !isQueued,
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text(if (isQueued) "Building" else "Construct")
                            }
                        }
                    }
                }
            }
        } else {
            val hulls = HullSize.entries.mapNotNull { GameData.SHIP_HULLS[it] }
            items(hulls, key = { it.id.name }) { hull ->
                val isQueued = planet.currentBuild?.type == BuildItemType.SHIP &&
                    planet.currentBuild.itemId == hull.id.name.lowercase()
                Surface(
                    color = OrionColors.PanelSlate,
                    border = BorderStroke(1.dp, OrionColors.BorderSubtle),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                            Text(hull.name, fontWeight = FontWeight.SemiBold, color = OrionColors.TextPrimary)
                            Text(
                                "Cost: ${hull.cost} PROD  •  HP: ${hull.hp}  •  Space: ${hull.space}${if (hull.isCivilian) "  •  CIVILIAN" else ""}",
                                style = MonoNumericStyle.copy(fontSize = 11.sp),
                                color = OrionColors.LaserCyan
                            )
                        }
                        Button(
                            onClick = { onQueueShip(planet.id, hull.id) },
                            enabled = !isQueued,
                            modifier = Modifier.heightIn(min = 48.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = OrionColors.AmberGold,
                                contentColor = Color(0xFF1A1000)
                            )
                        ) {
                            Text(if (isQueued) "In Dock" else "Commission")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AllocationSliderRow(
    label: String,
    value: Int,
    accent: Color,
    onChange: (Int) -> Unit
) {
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, fontSize = 13.sp, color = OrionColors.TextPrimary)
            Text("$value%", style = MonoNumericStyle, color = accent)
        }
        Slider(
            value = value.toFloat(),
            onValueChange = { onChange(it.roundToInt()) },
            valueRange = 0f..100f,
            colors = SliderDefaults.colors(
                thumbColor = accent,
                activeTrackColor = accent,
                inactiveTrackColor = OrionColors.SurfaceElevated
            )
        )
    }
}
