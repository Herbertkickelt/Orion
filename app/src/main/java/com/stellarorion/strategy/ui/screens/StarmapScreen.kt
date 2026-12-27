package com.stellarorion.strategy.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.ZoomOutMap
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stellarorion.strategy.R
import com.stellarorion.strategy.domain.model.*
import com.stellarorion.strategy.ui.theme.MonoNumericStyle
import com.stellarorion.strategy.ui.theme.OrionColors
import kotlin.math.hypot

@Composable
fun StarmapScreen(
    gameState: GameState,
    selectedSystemId: String?,
    onSelectSystem: (String?) -> Unit,
    onColonizePlanet: (String, String) -> Unit,
    onBuildOrUpgradeStarbase: (String) -> Unit,
    onDispatchFleet: (String, String) -> Unit,
    onTriggerCombat: (String, String) -> Unit,
    onTriggerInvasion: (String, String, String) -> Unit,
    onOpenColonyTab: () -> Unit
) {
    val config = LocalConfiguration.current
    val isWide = config.screenWidthDp >= 720

    var zoom by remember { mutableFloatStateOf(1f) }
    var pan by remember { mutableStateOf(Offset.Zero) }
    var canvasSize by remember { mutableStateOf(IntSize(1, 1)) }
    var showPortraitInspector by remember { mutableStateOf(false) }

    val selectedSystem = remember(gameState.systems, selectedSystemId) {
        gameState.systems.firstOrNull { it.id == selectedSystemId }
    }

    LaunchedEffect(selectedSystemId, isWide) {
        if (selectedSystemId != null && !isWide) {
            showPortraitInspector = true
        }
    }

    val labelPaint = remember {
        android.graphics.Paint().apply {
            textSize = 24f
            textAlign = android.graphics.Paint.Align.CENTER
            isAntiAlias = true
            setShadowLayer(4f, 0f, 1f, android.graphics.Color.BLACK)
        }
    }

    val mapBox: @Composable (Modifier) -> Unit = { mod ->
        Box(
            modifier = mod
                .background(OrionColors.SpaceBlack)
                .clip(RoundedCornerShape(10.dp))
                .onSizeChanged { canvasSize = it }
        ) {
            Image(
                painter = painterResource(id = R.drawable.galactic_starmap_bg),
                contentDescription = "Galactic Sector Map",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(0.35f)
            )

            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(canvasSize) {
                        detectTransformGestures { _, panChange, zoomChange, _ ->
                            val nextZoom = (zoom * zoomChange).coerceIn(0.85f, 3.2f)
                            zoom = nextZoom
                            val maxPanX = (canvasSize.width * nextZoom * 0.45f).coerceAtLeast(120f)
                            val maxPanY = (canvasSize.height * nextZoom * 0.45f).coerceAtLeast(120f)
                            val nextPan = pan + panChange
                            pan = Offset(
                                x = nextPan.x.coerceIn(-maxPanX, maxPanX),
                                y = nextPan.y.coerceIn(-maxPanY, maxPanY)
                            )
                        }
                    }
                    .pointerInput(gameState.systems, zoom, pan, canvasSize) {
                        detectTapGestures { tapOffset ->
                            val w = canvasSize.width.toFloat().coerceAtLeast(1f)
                            val h = canvasSize.height.toFloat().coerceAtLeast(1f)
                            val center = Offset(w / 2f, h / 2f)
                            var closestId: String? = null
                            var bestDist = 72f // generous ~48dp touch tolerance

                            gameState.systems.forEach { sys ->
                                val basePos = Offset(sys.x * w, sys.y * h)
                                val screenPos = center + (basePos - center) * zoom + pan
                                val d = hypot(tapOffset.x - screenPos.x, tapOffset.y - screenPos.y)
                                if (d < bestDist) {
                                    bestDist = d
                                    closestId = sys.id
                                }
                            }
                            if (closestId != null) {
                                onSelectSystem(closestId)
                                if (!isWide) showPortraitInspector = true
                            }
                        }
                    }
            ) {
                val w = size.width
                val h = size.height
                val center = Offset(w / 2f, h / 2f)

                fun project(nx: Float, ny: Float): Offset {
                    val base = Offset(nx * w, ny * h)
                    return center + (base - center) * zoom + pan
                }

                // Hyperlanes
                val systems = gameState.systems
                for (i in systems.indices) {
                    val a = systems[i]
                    for (j in i + 1 until systems.size) {
                        val b = systems[j]
                        val dist = hypot(a.x - b.x, a.y - b.y)
                        if (dist < 0.27f) {
                            drawLine(
                                color = OrionColors.LaserCyan.copy(alpha = 0.22f),
                                start = project(a.x, a.y),
                                end = project(b.x, b.y),
                                strokeWidth = 2f
                            )
                        }
                    }
                }

                // Fleet transit paths
                gameState.fleets.forEach { fleet ->
                    val target = systems.firstOrNull { it.id == fleet.targetSystemId }
                    if (target != null) {
                        val empColor = Color(
                            gameState.empires.firstOrNull { it.id == fleet.empireId }?.colorHex ?: 0xFF06B6D4
                        )
                        drawLine(
                            color = empColor.copy(alpha = 0.7f),
                            start = project(fleet.x, fleet.y),
                            end = project(target.x, target.y),
                            strokeWidth = 3f,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f)
                        )
                    }
                }

                // Star systems & nebulae
                systems.forEach { sys ->
                    val pos = project(sys.x, sys.y)
                    val ownerId = sys.planets.firstOrNull { it.owner != null }?.owner
                    val empColor = if (ownerId != null) {
                        Color(gameState.empires.firstOrNull { it.id == ownerId }?.colorHex ?: 0xFF94A3B8)
                    } else {
                        Color(0xFF64748B)
                    }

                    if (sys.nebula) {
                        drawCircle(
                            color = OrionColors.IndigoAccent.copy(alpha = 0.14f),
                            radius = 38f * zoom.coerceAtMost(1.8f),
                            center = pos
                        )
                    }

                    if (sys.id == selectedSystemId) {
                        drawCircle(
                            color = OrionColors.LaserCyan,
                            radius = 22f,
                            center = pos,
                            style = Stroke(width = 3f)
                        )
                    }

                    if (sys.starbase != null) {
                        drawCircle(
                            color = OrionColors.AmberGold.copy(alpha = 0.85f),
                            radius = 16f,
                            center = pos,
                            style = Stroke(width = 2.5f)
                        )
                    }

                    drawCircle(
                        color = empColor.copy(alpha = 0.25f),
                        radius = if (sys.isOrion) 20f else 15f,
                        center = pos
                    )
                    drawCircle(
                        color = if (sys.isOrion) OrionColors.AmberGold else empColor,
                        radius = if (sys.isOrion) 10f else 8f,
                        center = pos
                    )

                    labelPaint.color = if (sys.id == selectedSystemId) OrionColors.LaserCyan.toArgb()
                    else OrionColors.TextPrimary.toArgb()
                    drawContext.canvas.nativeCanvas.drawText(
                        sys.name,
                        pos.x,
                        pos.y + 30f,
                        labelPaint
                    )
                }

                // Fleets markers
                gameState.fleets.forEach { fleet ->
                    val pos = project(fleet.x, fleet.y) + Offset(12f, -12f)
                    val empColor = Color(
                        gameState.empires.firstOrNull { it.id == fleet.empireId }?.colorHex ?: 0xFF06B6D4
                    )
                    drawCircle(
                        color = empColor,
                        radius = 6f,
                        center = pos
                    )
                    drawCircle(
                        color = Color.White,
                        radius = 2.5f,
                        center = pos
                    )
                }
            }

            // Star Labels & Quick Controls Overlay
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = OrionColors.PanelSlate.copy(alpha = 0.88f),
                    border = BorderStroke(1.dp, OrionColors.BorderSubtle),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = if (selectedSystem != null) {
                            "${selectedSystem.name}${if (selectedSystem.isOrion) " [ORION]" else ""}"
                        } else {
                            "Tap a Star System"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = OrionColors.LaserCyan,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }

            IconButton(
                onClick = {
                    zoom = 1f
                    pan = Offset.Zero
                },
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp)
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(OrionColors.PanelSlate.copy(alpha = 0.88f))
            ) {
                Icon(
                    imageVector = Icons.Default.ZoomOutMap,
                    contentDescription = "Reset Camera",
                    tint = OrionColors.TextPrimary
                )
            }

            // System Quick-Bar at bottom of Starmap for effortless mobile targeting
            if (!isWide && selectedSystem != null) {
                Button(
                    onClick = { showPortraitInspector = true },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(12.dp)
                        .heightIn(min = 48.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = OrionColors.PanelSlate.copy(alpha = 0.94f),
                        contentColor = OrionColors.LaserCyan
                    ),
                    border = BorderStroke(1.dp, OrionColors.LaserCyan.copy(alpha = 0.7f))
                ) {
                    Icon(Icons.Default.Public, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Inspect ${selectedSystem.name} (${selectedSystem.planets.size} Planet)")
                }
            }
        }
    }

    if (isWide) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            mapBox(Modifier.weight(1f).fillMaxHeight())
            Surface(
                modifier = Modifier
                    .width(340.dp)
                    .fillMaxHeight(),
                color = OrionColors.PanelSlate,
                border = BorderStroke(1.dp, OrionColors.BorderSubtle),
                shape = RoundedCornerShape(10.dp)
            ) {
                SystemInspectorContent(
                    gameState = gameState,
                    system = selectedSystem,
                    onSelectSystem = onSelectSystem,
                    onColonizePlanet = onColonizePlanet,
                    onBuildOrUpgradeStarbase = onBuildOrUpgradeStarbase,
                    onDispatchFleet = onDispatchFleet,
                    onTriggerCombat = onTriggerCombat,
                    onTriggerInvasion = onTriggerInvasion,
                    onOpenColonyTab = onOpenColonyTab,
                    onClose = null
                )
            }
        }
    } else {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(6.dp)
        ) {
            mapBox(Modifier.fillMaxSize())

            if (showPortraitInspector && selectedSystem != null) {
                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .heightIn(max = 420.dp),
                    color = OrionColors.PanelSlate,
                    border = BorderStroke(1.dp, OrionColors.LaserCyan.copy(alpha = 0.5f)),
                    shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)
                ) {
                    SystemInspectorContent(
                        gameState = gameState,
                        system = selectedSystem,
                        onSelectSystem = onSelectSystem,
                        onColonizePlanet = onColonizePlanet,
                        onBuildOrUpgradeStarbase = onBuildOrUpgradeStarbase,
                        onDispatchFleet = onDispatchFleet,
                        onTriggerCombat = onTriggerCombat,
                        onTriggerInvasion = onTriggerInvasion,
                        onOpenColonyTab = onOpenColonyTab,
                        onClose = { showPortraitInspector = false }
                    )
                }
            }
        }
    }
}

@Composable
private fun SystemInspectorContent(
    gameState: GameState,
    system: StarSystem?,
    onSelectSystem: (String?) -> Unit,
    onColonizePlanet: (String, String) -> Unit,
    onBuildOrUpgradeStarbase: (String) -> Unit,
    onDispatchFleet: (String, String) -> Unit,
    onTriggerCombat: (String, String) -> Unit,
    onTriggerInvasion: (String, String, String) -> Unit,
    onOpenColonyTab: () -> Unit,
    onClose: (() -> Unit)?
) {
    if (system == null) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("SECTOR DIRECTORY", style = MaterialTheme.typography.labelMedium, color = OrionColors.LaserCyan)
            Text(
                "Tap any star system on the map or pick a known sector below:",
                style = MaterialTheme.typography.bodyMedium,
                color = OrionColors.TextSecondary
            )
            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(gameState.systems, key = { it.id }) { s ->
                    val ownerId = s.planets.firstOrNull { it.owner != null }?.owner
                    val ownerName = gameState.empires.firstOrNull { it.id == ownerId }?.name ?: "Uncharted"
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectSystem(s.id) },
                        color = OrionColors.SurfaceElevated,
                        border = BorderStroke(1.dp, OrionColors.BorderSubtle),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(s.name, style = MaterialTheme.typography.titleMedium, fontSize = 14.sp)
                            Text(ownerName, style = MaterialTheme.typography.labelMedium, color = OrionColors.TextSecondary)
                        }
                    }
                }
            }
        }
        return
    }

    val scroll = rememberScrollState()
    val playerFleets = gameState.fleets.filter { it.empireId == gameState.playerEmpireId }
    val playerEmpire = gameState.empires.firstOrNull { it.id == gameState.playerEmpireId }
    val isPlayerOwned = system.planets.any { it.owner == gameState.playerEmpireId }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(scroll)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${system.name} System",
                    style = MaterialTheme.typography.titleMedium,
                    color = OrionColors.LaserCyan
                )
                val tags = buildList {
                    if (system.isOrion) add("PRECURSOR ORION")
                    if (system.nebula) add("NEBULA SECTOR")
                    if (system.starbase != null) add("STARBASE LVL ${system.starbase.level}")
                }.joinToString(" | ")
                if (tags.isNotBlank()) {
                    Text(tags, style = MaterialTheme.typography.labelMedium, color = OrionColors.AmberGold)
                }
            }
            if (onClose != null) {
                IconButton(onClick = onClose, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Default.Close, contentDescription = "Close Inspector", tint = OrionColors.TextSecondary)
                }
            }
        }

        // Planets in system
        system.planets.forEach { planet ->
            val ownerEmp = gameState.empires.firstOrNull { it.id == planet.owner }
            Surface(
                color = OrionColors.SurfaceElevated,
                border = BorderStroke(1.dp, OrionColors.BorderSubtle),
                shape = RoundedCornerShape(10.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(planet.name, fontWeight = FontWeight.Bold, color = OrionColors.TextPrimary)
                            Text(
                                "${planet.type.name} | ${planet.mineralRichness.name} | Pop ${planet.pops.size}/${planet.maxPopulation}",
                                style = MonoNumericStyle.copy(fontSize = 11.sp),
                                color = OrionColors.TextSecondary
                            )
                        }
                        Text(
                            text = ownerEmp?.name ?: "UNCLAIMED",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (ownerEmp != null) Color(ownerEmp.colorHex) else OrionColors.EmeraldSuccess,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    when {
                        planet.owner == null -> {
                            Button(
                                onClick = { onColonizePlanet(system.id, planet.id) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = OrionColors.EmeraldSuccess,
                                    contentColor = Color(0xFF02160E)
                                )
                            ) {
                                Icon(Icons.Default.Public, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("Establish Colony", fontWeight = FontWeight.Bold)
                            }
                        }
                        planet.owner == gameState.playerEmpireId -> {
                            OutlinedButton(
                                onClick = onOpenColonyTab,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp),
                                border = BorderStroke(1.dp, OrionColors.LaserCyan)
                            ) {
                                Text("Manage Colony Production", color = OrionColors.LaserCyan)
                            }
                        }
                        else -> {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { onTriggerCombat(system.id, planet.owner) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = OrionColors.AmberGold,
                                        contentColor = Color(0xFF1A1000)
                                    )
                                ) {
                                    Icon(Icons.Default.FlashOn, contentDescription = null)
                                    Spacer(Modifier.width(4.dp))
                                    Text("Orbit Battle", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                                Button(
                                    onClick = { onTriggerInvasion(system.id, planet.id, planet.owner) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = OrionColors.CrimsonDanger,
                                        contentColor = Color.White
                                    )
                                ) {
                                    Icon(Icons.Default.Shield, contentDescription = null)
                                    Spacer(Modifier.width(4.dp))
                                    Text("Invade", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Starbase construction/upgrade for owned systems
        if (isPlayerOwned) {
            val sb = system.starbase
            val maxLvl = (sb?.level ?: 0) >= 3
            OutlinedButton(
                onClick = { onBuildOrUpgradeStarbase(system.id) },
                enabled = !maxLvl && (playerEmpire?.bc ?: 0) >= 150,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
                border = BorderStroke(1.dp, OrionColors.AmberGold.copy(alpha = 0.7f))
            ) {
                Icon(Icons.Default.Build, contentDescription = null, tint = OrionColors.AmberGold)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = when {
                        sb == null -> "Construct Starbase (150 BC)"
                        maxLvl -> "Starbase Max Level (Lvl 3)"
                        else -> "Upgrade Starbase to Lvl ${sb.level + 1} (150 BC)"
                    },
                    color = OrionColors.TextPrimary
                )
            }
        }

        // Fleet Dispatch section
        if (playerFleets.isNotEmpty()) {
            Text(
                text = "DISPATCH FLEET TO ${system.name.uppercase()}",
                style = MaterialTheme.typography.labelMedium,
                color = OrionColors.LaserCyan
            )
            playerFleets.forEach { fleet ->
                val shipsSummary = fleet.ships.joinToString(", ") { "${it.count}x ${it.designId}" }
                val alreadyHere = fleet.originSystemId == system.id && fleet.targetSystemId == null
                Surface(
                    color = OrionColors.SurfaceElevated,
                    border = BorderStroke(1.dp, OrionColors.BorderSubtle),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = shipsSummary.ifBlank { "Scout Detachment" },
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (fleet.targetSystemId != null) {
                                    "In Transit (${fleet.progress}%)"
                                } else {
                                    "Stationed: ${gameState.systems.firstOrNull { it.id == fleet.originSystemId }?.name ?: fleet.originSystemId}"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = OrionColors.TextSecondary
                            )
                        }
                        Button(
                            onClick = { onDispatchFleet(fleet.id, system.id) },
                            enabled = !alreadyHere && fleet.targetSystemId != system.id,
                            modifier = Modifier.heightIn(min = 48.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp)
                        ) {
                            Icon(Icons.Default.RocketLaunch, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (alreadyHere) "Orbiting" else "Send")
                        }
                    }
                }
            }
        }
    }
}
