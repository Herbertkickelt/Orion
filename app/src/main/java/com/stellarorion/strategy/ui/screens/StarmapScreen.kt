package com.stellarorion.strategy.ui.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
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
import com.stellarorion.strategy.data.GameData
import com.stellarorion.strategy.domain.engine.GameEngine
import com.stellarorion.strategy.domain.model.*
import com.stellarorion.strategy.ui.AppLanguage
import com.stellarorion.strategy.ui.LocalAppLanguage
import com.stellarorion.strategy.ui.LocalAppStrings
import com.stellarorion.strategy.ui.components.AnimatedPlanetOrb
import com.stellarorion.strategy.ui.theme.LocalHudAccent
import com.stellarorion.strategy.ui.theme.MonoNumericStyle
import com.stellarorion.strategy.ui.theme.OrionColors
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun StarmapScreen(
    gameState: GameState,
    selectedSystemId: String?,
    mapOverlayMode: MapOverlayMode,
    onSetMapOverlay: (MapOverlayMode) -> Unit,
    onSelectSystem: (String?) -> Unit,
    onColonizePlanet: (String, String) -> Unit,
    onScanAnomaly: (String) -> Unit,
    onTradeAtPost: (String) -> Unit,
    onBuildMiningStation: (String) -> Unit,
    onBuildOrUpgradeStarbase: (String) -> Unit,
    onFoundOutpost: (String) -> Unit,
    onSetRallyPoint: (String) -> Unit,
    onDispatchFleet: (String, String) -> Unit,
    onSetFleetFormation: (String, BattleFormation) -> Unit,
    onTriggerCombat: (String, String) -> Unit,
    onTriggerInvasion: (String, String, String) -> Unit,
    onOpenColonyTab: () -> Unit,
    /** One-shot camera target (auto camera): notification clicks fly the map here. */
    flyToSystemId: String? = null
) {
    val accent = LocalHudAccent.current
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
        if (selectedSystemId != null && !isWide) showPortraitInspector = true
    }

    // Roadmap UX: auto camera — animated pan/zoom flight to the requested system
    // (triggered by notification clicks from any tab).
    LaunchedEffect(flyToSystemId) {
        val targetId = flyToSystemId ?: return@LaunchedEffect
        val sys = gameState.systems.firstOrNull { it.id == targetId } ?: return@LaunchedEffect
        val w = canvasSize.width.toFloat().coerceAtLeast(1f)
        val h = canvasSize.height.toFloat().coerceAtLeast(1f)
        val center = Offset(w / 2f, h / 2f)
        val base = Offset(sys.x * w, sys.y * h)
        val targetZoom = 1.6f
        val maxPanX = (canvasSize.width * targetZoom * 0.48f).coerceAtLeast(120f)
        val maxPanY = (canvasSize.height * targetZoom * 0.48f).coerceAtLeast(120f)
        val desired = Offset(-(base.x - center.x) * targetZoom, -(base.y - center.y) * targetZoom)
        val endPan = Offset(
            desired.x.coerceIn(-maxPanX, maxPanX),
            desired.y.coerceIn(-maxPanY, maxPanY)
        )
        val startZoom = zoom
        val startPan = pan
        animate(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = tween(650, easing = FastOutSlowInEasing)
        ) { t, _ ->
            zoom = startZoom + (targetZoom - startZoom) * t
            pan = Offset(
                startPan.x + (endPan.x - startPan.x) * t,
                startPan.y + (endPan.y - startPan.y) * t
            )
        }
    }

    // Modern GPU-composited infinite animation for starlight, scanner pulses & fleet paths
    val infiniteTransition = rememberInfiniteTransition(label = "starmap_anim")
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.7f,
        targetValue = 1.25f,
        animationSpec = infiniteRepeatable(tween(2400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "pulse"
    )
    val dashOffset by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 48f,
        animationSpec = infiniteRepeatable(tween(1800, easing = LinearEasing), RepeatMode.Restart),
        label = "dash"
    )

    val bgStars = remember {
        val rnd = Random(42)
        List(75) { Triple(rnd.nextFloat(), rnd.nextFloat(), rnd.nextFloat() * 1.8f + 0.6f) }
    }

    val labelPaint = remember {
        android.graphics.Paint().apply {
            textSize = 24f
            textAlign = android.graphics.Paint.Align.CENTER
            isAntiAlias = true
            setShadowLayer(5f, 0f, 1.5f, android.graphics.Color.BLACK)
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
                    .alpha(0.32f)
            )

            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(canvasSize) {
                        detectTransformGestures { _, panChange, zoomChange, _ ->
                            val nextZoom = (zoom * zoomChange).coerceIn(0.85f, 3.4f)
                            zoom = nextZoom
                            val maxPanX = (canvasSize.width * nextZoom * 0.48f).coerceAtLeast(120f)
                            val maxPanY = (canvasSize.height * nextZoom * 0.48f).coerceAtLeast(120f)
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
                            var bestDist = 72f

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
                                // Roadmap UX: tapping a system opens the inspector popup automatically.
                                showPortraitInspector = true
                            } else {
                                // Tapping empty space closes the popup and clears the selection.
                                onSelectSystem(null)
                                showPortraitInspector = false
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

                // Parallax twinkling deep-space stars
                bgStars.forEachIndexed { idx, (sx, sy, rad) ->
                    val alpha = if (idx % 3 == 0) (0.35f + 0.35f * sin(dashOffset * 0.13f + idx)) else 0.4f
                    drawCircle(
                        color = Color.White.copy(alpha = alpha.coerceIn(0.15f, 0.85f)),
                        radius = rad,
                        center = Offset((sx * w + pan.x * 0.18f + w) % w, (sy * h + pan.y * 0.18f + h) % h)
                    )
                }

                val systems = gameState.systems
                // Roadmap LOD: the map refines itself as you zoom in — decluttered
                // overview, labels & detail markers appear at tactical zoom.
                val showLabels = zoom >= 1.2f
                val showDetailIcons = zoom >= 1.45f
                // Hyperlanes
                for (i in systems.indices) {
                    val a = systems[i]
                    for (j in i + 1 until systems.size) {
                        val b = systems[j]
                        val dist = hypot(a.x - b.x, a.y - b.y)
                        if (dist < 0.25f) {
                            drawLine(
                                color = accent.copy(alpha = 0.20f),
                                start = project(a.x, a.y),
                                end = project(b.x, b.y),
                                strokeWidth = 1.8f
                            )
                        }
                    }
                    // Wormhole pair corridor
                    val whId = a.wormholeTargetId
                    if (whId != null && a.id < whId) {
                        val b = systems.firstOrNull { it.id == whId }
                        if (b != null) {
                            drawLine(
                                color = Color(0xFFD946EF).copy(alpha = 0.65f),
                                start = project(a.x, a.y),
                                end = project(b.x, b.y),
                                strokeWidth = 2.6f,
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), dashOffset)
                            )
                        }
                    }
                }

                // Map Overlay: Diplomacy/Cultural Borders or Sensors
                if (mapOverlayMode == MapOverlayMode.DIPLOMACY) {
                    systems.forEach { sys ->
                        val ownerId = sys.planets.firstOrNull { it.owner != null }?.owner ?: return@forEach
                        val empColor = Color(gameState.empires.firstOrNull { it.id == ownerId }?.colorHex ?: 0xFF94A3B8)
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(empColor.copy(alpha = 0.22f), Color.Transparent),
                                center = project(sys.x, sys.y),
                                radius = 75f * zoom
                            ),
                            radius = 75f * zoom,
                            center = project(sys.x, sys.y)
                        )
                    }
                } else if (mapOverlayMode == MapOverlayMode.SENSORS) {
                    systems.filter { s -> s.planets.any { it.owner == gameState.playerEmpireId } }.forEach { sys ->
                        val hasScanner = sys.planets.any { it.buildings.contains(BuildingType.DEEP_SPACE_SCANNER) }
                        val rad = (if (hasScanner) 110f else 68f) * zoom
                        drawCircle(
                            color = OrionColors.EmeraldSuccess.copy(alpha = 0.35f),
                            radius = rad,
                            center = project(sys.x, sys.y),
                            style = Stroke(width = 2f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), dashOffset))
                        )
                    }
                } else if (mapOverlayMode == MapOverlayMode.TRADE) {
                    // Roadmap 3.6: real trade route web — lines to every partner empire's
                    // holdings; research pacts in green, military access in indigo.
                    val homeOf = { empireId: String ->
                        systems.firstOrNull { s -> s.planets.any { it.owner == empireId } }
                    }
                    val myHome = homeOf(gameState.playerEmpireId)
                    val player = gameState.empires.firstOrNull { it.id == gameState.playerEmpireId }
                    if (myHome != null && player != null) {
                        gameState.empires.forEach { rival ->
                            if (rival.id == gameState.playerEmpireId) return@forEach
                            val rivalHome = homeOf(rival.id)
                            if (rivalHome == null) return@forEach
                            val hasTrade = player?.tradeRoutes?.any { it.partnerEmpireId == rival.id } == true
                            val raidedRoute = player?.tradeRoutes?.firstOrNull { it.partnerEmpireId == rival.id && it.raidTurns > 0 }
                            val hasResearch = player?.researchPactPartners?.contains(rival.id) == true
                            val hasAccess = player?.militaryAccessPartners?.contains(rival.id) == true
                            if (hasTrade) drawLine(
                                color = if (raidedRoute != null) OrionColors.CrimsonDanger.copy(alpha = 0.75f) else OrionColors.AmberGold.copy(alpha = 0.6f),
                                start = project(myHome.x, myHome.y),
                                end = project(rivalHome.x, rivalHome.y),
                                strokeWidth = if (raidedRoute != null) 3.5f else 3f,
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(16f, 8f), dashOffset)
                            )
                            // Roadmap 3.1: visible trade freighters shuttle the open lanes
                            // (pirate raids halt the convoys — crimson lanes stay empty).
                            if (hasTrade && raidedRoute == null) {
                                val freighterT = ((pulse - 0.7f) / 0.55f).coerceIn(0f, 1f)
                                val freighterPos = project(
                                    myHome.x + (rivalHome.x - myHome.x) * freighterT,
                                    myHome.y + (rivalHome.y - myHome.y) * freighterT
                                )
                                drawCircle(color = OrionColors.AmberGold, radius = 5f, center = freighterPos)
                                drawCircle(color = Color.White, radius = 2f, center = freighterPos)
                            }
                            if (hasResearch) drawLine(
                                color = OrionColors.EmeraldSuccess.copy(alpha = 0.5f),
                                start = project(myHome.x, myHome.y),
                                end = project(rivalHome.x, rivalHome.y),
                                strokeWidth = 2.2f,
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 6f), dashOffset)
                            )
                            if (hasAccess) drawLine(
                                color = OrionColors.IndigoAccent.copy(alpha = 0.5f),
                                start = project(myHome.x, myHome.y),
                                end = project(rivalHome.x, rivalHome.y),
                                strokeWidth = 1.8f,
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), dashOffset)
                            )
                        }
                    }
                } else if (mapOverlayMode == MapOverlayMode.RESOURCES) {
                    systems.filter { it.planets.isNotEmpty() && it.exploredBy.contains(gameState.playerEmpireId) }.forEach { sys ->
                        val best = sys.planets.maxByOrNull { it.mineralRichness.ordinal } ?: return@forEach
                        val color = when (best.mineralRichness) {
                            MineralRichness.ULTRA_RICH -> OrionColors.EmeraldSuccess
                            MineralRichness.RICH -> Color(0xFF84CC16)
                            MineralRichness.MODERATE -> OrionColors.AmberGold
                            MineralRichness.POOR -> OrionColors.CrimsonDanger
                        }
                        drawCircle(
                            color = color.copy(alpha = 0.65f),
                            radius = (14f + best.mineralRichness.ordinal * 6f) * zoom,
                            center = project(sys.x, sys.y),
                            style = Stroke(width = 2.5f)
                        )
                    }
                } else if (mapOverlayMode == MapOverlayMode.POPULATION) {
                    systems.forEach { sys ->
                        val pops = sys.planets.filter { it.owner != null }.sumOf { it.pops.size }
                        if (pops > 0) {
                            val ownerId = sys.planets.firstOrNull { it.owner != null }?.owner
                            val empColor = Color(gameState.empires.firstOrNull { it.id == ownerId }?.colorHex ?: 0xFF94A3B8)
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(empColor.copy(alpha = 0.45f), Color.Transparent),
                                    center = project(sys.x, sys.y),
                                    radius = (12f + pops * 5f) * zoom
                                ),
                                radius = (12f + pops * 5f) * zoom,
                                center = project(sys.x, sys.y)
                            )
                        }
                    }
                } else if (mapOverlayMode == MapOverlayMode.SECURITY) {
                    systems.forEach { sys ->
                        val owner = sys.planets.firstOrNull { it.owner != null }?.owner ?: sys.outpostOwnerId
                        if (owner != null) {
                            val secured = sys.starbase != null || sys.planets.any { it.buildings.contains(BuildingType.MISSILE_BASE) }
                            val col = if (secured) OrionColors.EmeraldSuccess else OrionColors.CrimsonDanger
                            drawCircle(
                                color = col.copy(alpha = 0.6f),
                                radius = 16f * zoom,
                                center = project(sys.x, sys.y),
                                style = Stroke(width = 3f)
                            )
                        }
                    }
                }

                // Roadmap 6.4: fading movement trails behind in-transit fleets.
                gameState.fleets.forEach { fleet ->
                    if (fleet.targetSystemId != null) {
                        val origin = systems.firstOrNull { it.id == fleet.originSystemId } ?: return@forEach
                        val empColor = Color(gameState.empires.firstOrNull { it.id == fleet.empireId }?.colorHex ?: 0xFF06B6D4)
                        val trailStart = project(origin.x, origin.y)
                        val trailEnd = project(fleet.x, fleet.y)
                        drawLine(
                            brush = Brush.linearGradient(
                                colors = listOf(Color.Transparent, empColor.copy(alpha = 0.5f)),
                                start = trailStart,
                                end = trailEnd
                            ),
                            start = trailStart,
                            end = trailEnd,
                            strokeWidth = 4f
                        )
                    }
                }

                // Animated Fleet transit paths
                gameState.fleets.forEach { fleet ->
                    val target = systems.firstOrNull { it.id == fleet.targetSystemId }
                    if (target != null) {
                        val empColor = Color(gameState.empires.firstOrNull { it.id == fleet.empireId }?.colorHex ?: 0xFF06B6D4)
                        drawLine(
                            color = empColor.copy(alpha = 0.8f),
                            start = project(fleet.x, fleet.y),
                            end = project(target.x, target.y),
                            strokeWidth = 3f,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), dashOffset)
                        )
                    }
                }

                // Star systems & Fog of War
                systems.forEach { sys ->
                    val pos = project(sys.x, sys.y)
                    val isExplored = !gameState.settings.enableFogOfWar ||
                        sys.exploredBy.contains(gameState.playerEmpireId) ||
                        sys.planets.any { it.owner == gameState.playerEmpireId }
                    val ownerId = sys.planets.firstOrNull { it.owner != null }?.owner
                    val empColor = if (ownerId != null && (isExplored || ownerId == gameState.playerEmpireId)) {
                        Color(gameState.empires.firstOrNull { it.id == ownerId }?.colorHex ?: 0xFF94A3B8)
                    } else {
                        Color(0xFF64748B)
                    }

                    if (sys.nebula) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(OrionColors.IndigoAccent.copy(alpha = 0.24f), Color.Transparent),
                                center = pos,
                                radius = 44f * zoom.coerceAtMost(1.8f)
                            ),
                            radius = 44f * zoom.coerceAtMost(1.8f),
                            center = pos
                        )
                    }

                    if (sys.id == selectedSystemId) {
                        drawCircle(
                            color = accent,
                            radius = 22f * pulse.coerceAtMost(1.15f),
                            center = pos,
                            style = Stroke(width = 3f)
                        )
                    }

                    if (sys.starbase != null && showDetailIcons) {
                        drawCircle(
                            color = OrionColors.AmberGold.copy(alpha = 0.9f),
                            radius = 16f,
                            center = pos,
                            style = Stroke(width = 2.4f)
                        )
                    }

                    val starColor = when {
                        sys.isOrion -> OrionColors.AmberGold
                        !isExplored -> Color(0xFF475569)
                        sys.spectralClass == StarSpectralClass.BLUE_O -> Color(0xFF38BDF8)
                        sys.spectralClass == StarSpectralClass.WHITE_A -> Color(0xFFE8E8E8)
                        sys.spectralClass == StarSpectralClass.YELLOW_G -> Color(0xFFFBBF24)
                        sys.spectralClass == StarSpectralClass.ORANGE_K -> Color(0xFFFB923C)
                        sys.spectralClass == StarSpectralClass.RED_M -> Color(0xFFF87171)
                        sys.spectralClass == StarSpectralClass.PULSAR -> Color(0xFFD946EF)
                        sys.spectralClass == StarSpectralClass.BLACK_HOLE -> Color(0xFF6366F1)
                        else -> empColor
                    }

                    val coronaRad = (if (sys.isOrion) 24f else 18f) * pulse
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(starColor.copy(alpha = 0.5f), Color.Transparent),
                            center = pos,
                            radius = coronaRad
                        ),
                        radius = coronaRad,
                        center = pos
                    )
                    drawCircle(
                        color = starColor,
                        radius = if (sys.isOrion) 9.5f else 7.5f,
                        center = pos
                    )

                    if (sys.anomaly != null && isExplored && showDetailIcons && !sys.anomalyScannedBy.contains(gameState.playerEmpireId)) {
                        drawCircle(
                            color = OrionColors.EmeraldSuccess,
                            radius = 4f,
                            center = pos + Offset(12f, 10f)
                        )
                    }

                    // Border outpost ring (roadmap #24): outpost owner color.
                    val outpostOwner = sys.outpostOwnerId
                    if (isExplored && showDetailIcons && outpostOwner != null && sys.planets.all { it.owner != outpostOwner }) {
                        val oc = Color(gameState.empires.firstOrNull { it.id == outpostOwner }?.colorHex ?: 0xFF94A3B8)
                        drawCircle(
                            color = oc.copy(alpha = 0.8f),
                            radius = 13f,
                            center = pos,
                            style = Stroke(width = 2f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 4f)))
                        )
                    }

                    // Guardian marker: crimson diamond above the star while it lives.
                    val liveGuardian = sys.guardian?.takeIf { !it.defeated }
                    if (isExplored && liveGuardian != null) {
                        val g = pos + Offset(0f, -22f)
                        val diamond = Path().apply {
                            moveTo(g.x, g.y - 7f); lineTo(g.x + 6f, g.y)
                            lineTo(g.x, g.y + 7f); lineTo(g.x - 6f, g.y); close()
                        }
                        drawPath(diamond, color = OrionColors.CrimsonDanger)
                        drawPath(diamond, color = Color.White, style = Stroke(width = 1.5f))
                    }

                    if (showLabels || sys.id == selectedSystemId) {
                        labelPaint.color = when {
                            sys.id == selectedSystemId -> accent.toArgb()
                            !isExplored -> Color(0xFF94A3B8).toArgb()
                            else -> OrionColors.TextPrimary.toArgb()
                        }
                        drawContext.canvas.nativeCanvas.drawText(
                            if (isExplored) sys.name else "${sys.name} ?",
                            pos.x,
                            pos.y + 30f,
                            labelPaint
                        )
                    }
                }

                // Roadmap 6.10: warp flash — blue shockwave ring on systems with fresh arrivals.
                val warpSystemIds = gameState.fleets
                    .filter { it.arrivalTurn == gameState.turn }
                    .map { it.originSystemId }
                    .toSet()
                systems.forEach { sys ->
                    if (sys.id in warpSystemIds) {
                        val pos = project(sys.x, sys.y)
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(Color(0xFF38BDF8).copy(alpha = 0.5f), Color.Transparent),
                                center = pos,
                                radius = 34f * pulse
                            ),
                            radius = 34f * pulse,
                            center = pos
                        )
                        drawCircle(
                            color = Color(0xFF7DD3FC),
                            radius = 18f * pulse,
                            center = pos,
                            style = Stroke(width = 2.5f)
                        )
                    }
                }

                // Fleets directional chevron markers
                gameState.fleets.forEach { fleet ->
                    val pos = project(fleet.x, fleet.y) + Offset(13f, -13f)
                    val empColor = Color(gameState.empires.firstOrNull { it.id == fleet.empireId }?.colorHex ?: 0xFF06B6D4)
                    drawCircle(color = empColor, radius = 6.5f, center = pos)
                    drawCircle(color = Color.White, radius = 2.5f, center = pos)
                }
            }

            // Overlay Switcher & System Tag at Top
            Column(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    color = OrionColors.PanelSlate.copy(alpha = 0.9f),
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
                        color = accent,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                    )
                }
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    MapOverlayMode.entries.forEach { mode ->
                        val active = mapOverlayMode == mode
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable { onSetMapOverlay(mode) },
                            color = if (active) accent.copy(alpha = 0.24f) else OrionColors.PanelSlate.copy(alpha = 0.85f),
                            border = BorderStroke(1.dp, if (active) accent else OrionColors.BorderSubtle),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = mode.label,
                                fontSize = 11.sp,
                                color = if (active) accent else OrionColors.TextSecondary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            IconButton(
                onClick = { zoom = 1f; pan = Offset.Zero },
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp)
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(OrionColors.PanelSlate.copy(alpha = 0.88f))
            ) {
                Icon(Icons.Default.ZoomOutMap, contentDescription = "Reset Camera", tint = OrionColors.TextPrimary)
            }

            if (!isWide && selectedSystem != null) {
                Button(
                    onClick = { showPortraitInspector = true },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(12.dp)
                        .heightIn(min = 48.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = OrionColors.PanelSlate.copy(alpha = 0.94f),
                        contentColor = accent
                    ),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.7f))
                ) {
                    Icon(Icons.Default.Public, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Inspect ${selectedSystem.name} (${selectedSystem.planets.size} Planet(s))")
                }
            }
        }
    }

    if (isWide) {
        Row(
            modifier = Modifier.fillMaxSize().padding(8.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            mapBox(Modifier.weight(1f).fillMaxHeight())
            Surface(
                modifier = Modifier.width(350.dp).fillMaxHeight(),
                color = OrionColors.PanelSlate,
                border = BorderStroke(1.dp, OrionColors.BorderSubtle),
                shape = RoundedCornerShape(10.dp)
            ) {
                SystemInspectorContent(
                    gameState = gameState,
                    system = selectedSystem,
                    onSelectSystem = onSelectSystem,
                    onColonizePlanet = onColonizePlanet,
                    onScanAnomaly = onScanAnomaly,
                    onTradeAtPost = onTradeAtPost,
                    onBuildMiningStation = onBuildMiningStation,
                    onBuildOrUpgradeStarbase = onBuildOrUpgradeStarbase,
                        onFoundOutpost = onFoundOutpost,
                        onSetRallyPoint = onSetRallyPoint,
                    onDispatchFleet = onDispatchFleet,
                    onSetFleetFormation = onSetFleetFormation,
                    onTriggerCombat = onTriggerCombat,
                    onTriggerInvasion = onTriggerInvasion,
                    onOpenColonyTab = onOpenColonyTab,
                    onClose = null
                )
            }
        }
    } else {
        Box(modifier = Modifier.fillMaxSize().padding(6.dp)) {
            mapBox(Modifier.fillMaxSize())
            if (showPortraitInspector && selectedSystem != null) {
                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .heightIn(max = (config.screenHeightDp * 0.55f).dp),
                    color = OrionColors.PanelSlate,
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.5f)),
                    shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)
                ) {
                    SystemInspectorContent(
                        gameState = gameState,
                        system = selectedSystem,
                        onSelectSystem = onSelectSystem,
                        onColonizePlanet = onColonizePlanet,
                        onScanAnomaly = onScanAnomaly,
                        onTradeAtPost = onTradeAtPost,
                        onBuildMiningStation = onBuildMiningStation,
                        onBuildOrUpgradeStarbase = onBuildOrUpgradeStarbase,
                        onFoundOutpost = onFoundOutpost,
                        onSetRallyPoint = onSetRallyPoint,
                        onDispatchFleet = onDispatchFleet,
                        onSetFleetFormation = onSetFleetFormation,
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
    onScanAnomaly: (String) -> Unit,
    onTradeAtPost: (String) -> Unit,
    onBuildMiningStation: (String) -> Unit,
    onBuildOrUpgradeStarbase: (String) -> Unit,
    onFoundOutpost: (String) -> Unit,
    onSetRallyPoint: (String) -> Unit,
    onDispatchFleet: (String, String) -> Unit,
    onSetFleetFormation: (String, BattleFormation) -> Unit,
    onTriggerCombat: (String, String) -> Unit,
    onTriggerInvasion: (String, String, String) -> Unit,
    onOpenColonyTab: () -> Unit,
    onClose: (() -> Unit)?
) {
    val accent = LocalHudAccent.current
    val str = LocalAppStrings.current
    if (system == null) {
        Column(
            modifier = Modifier.fillMaxSize().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("SECTOR DIRECTORY", style = MaterialTheme.typography.labelMedium, color = accent)
            Text("Tap any star system on the map or pick a sector below:", style = MaterialTheme.typography.bodyMedium, color = OrionColors.TextSecondary)
            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(gameState.systems, key = { it.id }) { s ->
                    val ownerId = s.planets.firstOrNull { it.owner != null }?.owner
                    // Rival colonies are only known once the system has been surveyed.
                    val surveyed = !gameState.settings.enableFogOfWar || s.exploredBy.contains(gameState.playerEmpireId) || ownerId == gameState.playerEmpireId
                    val ownerName = when {
                        ownerId == null -> "Uncharted"
                        !surveyed -> "Unsurveyed"
                        else -> gameState.empires.firstOrNull { it.id == ownerId }?.name ?: "Uncharted"
                    }
                    Surface(
                        modifier = Modifier.fillMaxWidth().clickable { onSelectSystem(s.id) },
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
    val isExplored = !gameState.settings.enableFogOfWar || system.exploredBy.contains(gameState.playerEmpireId) || isPlayerOwned
    val orbiting = playerFleets.filter { it.originSystemId == system.id && it.targetSystemId == null }
    val fleetInOrbit = orbiting.isNotEmpty()
    val escortsInOrbit = orbiting.any { GameEngine.warshipStrength(it) > 0 }
    val transportsInOrbit = orbiting.sumOf { GameEngine.transportCount(it, playerEmpire?.customDesigns ?: emptyList()) }

    Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(scroll).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("${system.name} System", style = MaterialTheme.typography.titleMedium, color = accent)
                val tags = buildList {
                    add(system.spectralClass.name)
                    if (system.isOrion) add("ORION")
                    if (system.nebula) add("NEBULA")
                    if (system.wormholeTargetId != null) add("WORMHOLE")
                    if (system.hasAsteroidBelt && isExplored) add("ASTEROID BELT")
                    system.guardian?.takeIf { !it.defeated }?.let { add("⚠ GUARDIAN: ${it.name} (PWR ${it.power})") }
                }.joinToString(" • ")
                Text(tags, style = MaterialTheme.typography.labelMedium, fontSize = 12.sp, color = if (system.guardian?.defeated == false) OrionColors.CrimsonDanger else OrionColors.AmberGold)
            }
            val canOutpost = system != null && system.outpostOwnerId == null &&
                system.planets.all { it.owner == null } &&
                system.guardian?.defeated != false &&
                gameState.fleets.any { f ->
                    f.empireId == gameState.playerEmpireId && f.originSystemId == system.id && f.targetSystemId == null &&
                        f.ships.any { it.designId == "colony_ship" && it.count > 0 }
                }
            if (system != null) {
                val isRally = gameState.empires.firstOrNull { it.id == gameState.playerEmpireId }?.rallySystemId == system.id
                OutlinedButton(
                    onClick = { onSetRallyPoint(system.id) },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    border = BorderStroke(1.dp, if (isRally) OrionColors.EmeraldSuccess else OrionColors.AmberGold)
                ) {
                    Text(
                        if (isRally) "✓ Rally Point" else "Set Rally Point",
                        color = if (isRally) OrionColors.EmeraldSuccess else OrionColors.AmberGold,
                        fontSize = 12.sp
                    )
                }
            }
            if (canOutpost) {
                OutlinedButton(
                    onClick = { onFoundOutpost(system.id) },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    border = BorderStroke(1.dp, OrionColors.IndigoAccent)
                ) {
                    Text(str.foundOutpost, color = OrionColors.IndigoAccent, fontSize = 12.sp)
                }
            }
            if (onClose != null) {
                IconButton(onClick = onClose, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Default.Close, contentDescription = "Close Inspector", tint = OrionColors.TextSecondary)
                }
            }
        }

        // Starbase Artwork Banner if built
        val activeStarbase = system.starbase
        if (activeStarbase != null && isExplored) {
            Surface(shape = RoundedCornerShape(10.dp), border = BorderStroke(1.dp, OrionColors.AmberGold.copy(alpha = 0.6f))) {
                Box(modifier = Modifier.fillMaxWidth().height(84.dp)) {
                    Image(
                        painter = painterResource(id = R.drawable.starbase_orbital),
                        contentDescription = activeStarbase.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize().alpha(0.55f)
                    )
                    Column(modifier = Modifier.align(Alignment.BottomStart).padding(10.dp)) {
                        Text("${activeStarbase.name} (Lvl ${activeStarbase.level})", fontWeight = FontWeight.Bold, color = OrionColors.AmberGold)
                        Text("SHD ${activeStarbase.shieldStrength} • WPN ${activeStarbase.weaponPower}", style = MonoNumericStyle.copy(fontSize = 11.sp))
                    }
                }
            }
        }

        // Unsurveyed systems show their star only; planets and anomalies need a fleet's sensors.
        if (!isExplored) {
            Surface(
                color = OrionColors.SurfaceElevated,
                border = BorderStroke(1.dp, OrionColors.BorderSubtle),
                shape = RoundedCornerShape(10.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(str.unsurveyedSystem, style = MaterialTheme.typography.labelMedium, color = accent)
                    Text(
                        "Send a fleet or science vessel to ${system.name}. Planets, anomalies and rival colonies stay unknown until it arrives.",
                        style = MaterialTheme.typography.bodySmall,
                        color = OrionColors.TextSecondary
                    )
                }
            }
        }

        // Anomaly Scan Action
        val sysAnomaly = system.anomaly
        if (sysAnomaly != null && isExplored && !system.anomalyScannedBy.contains(gameState.playerEmpireId)) {
            Button(
                onClick = { onScanAnomaly(system.id) },
                enabled = fleetInOrbit || isPlayerOwned,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                colors = ButtonDefaults.buttonColors(containerColor = OrionColors.IndigoAccent, contentColor = Color.White)
            ) {
                Icon(Icons.Default.AutoAwesome, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text(
                    if (fleetInOrbit || isPlayerOwned) "Scan ${sysAnomaly.title}" else "Send Fleet to Scan Anomaly",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Asteroid Mining Rig
        if (isExplored && system.hasAsteroidBelt && system.miningStationOwner == null) {
            OutlinedButton(
                onClick = { onBuildMiningStation(system.id) },
                enabled = (fleetInOrbit || isPlayerOwned) && (playerEmpire?.bc ?: 0) >= 100,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                border = BorderStroke(1.dp, OrionColors.AmberGold)
            ) {
                Text("Build Asteroid Mining Rig (100 BC • +10 Alloys/t)", fontSize = 12.sp, color = OrionColors.AmberGold)
            }
        }

        // Roadmap 3.10: rogue trader post — discounted resource deal while in orbit.
        val sysPost = system.traderPost
        if (sysPost != null && isExplored) {
            val lang = LocalAppLanguage.current
            val postName = if (lang == AppLanguage.GERMAN) sysPost.nameDe else sysPost.name
            val marketCost = GameEngine.marketBuyCost(sysPost.resource, gameState.market)
            val dealCost = GameEngine.roguePostDealCost(sysPost.resource, gameState.market)
            val qty = GameEngine.MARKET_BASE[sysPost.resource]?.third ?: 0
            val dealtThisCycle = sysPost.buyersThisTurn.contains(gameState.playerEmpireId)
            Surface(
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, OrionColors.AmberGold.copy(alpha = 0.6f))
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        "★ $postName — ${sysPost.resource.replaceFirstChar { it.uppercase() }}: +$qty ${sysPost.resource} for $dealCost BC (market: $marketCost BC)",
                        style = MaterialTheme.typography.labelMedium,
                        color = OrionColors.AmberGold
                    )
                    OutlinedButton(
                        onClick = { onTradeAtPost(system.id) },
                        enabled = !dealtThisCycle && (fleetInOrbit || isPlayerOwned) && (playerEmpire?.bc ?: 0) >= dealCost,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        border = BorderStroke(1.dp, OrionColors.AmberGold)
                    ) {
                        Text(
                            if (dealtThisCycle) "Deal made this cycle" else "Trade at $postName",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = OrionColors.AmberGold
                        )
                    }
                }
            }
        }

        // Planets
        if (isExplored) system.planets.forEach { planet ->
            val ownerEmp = gameState.empires.firstOrNull { it.id == planet.owner }
            Surface(
                color = OrionColors.SurfaceElevated,
                border = BorderStroke(1.dp, OrionColors.BorderSubtle),
                shape = RoundedCornerShape(10.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        // Roadmap 6.1: rotating planet orb with animated day/night terminator.
                        AnimatedPlanetOrb(
                            planetType = planet.type,
                            hasRings = planet.landmark != null,
                            modifier = Modifier.size(44.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(planet.name, fontWeight = FontWeight.Bold, color = OrionColors.TextPrimary)
                            Text(
                                "${planet.type.name} • ${planet.mineralRichness.name} • Pop ${planet.pops.size}/${planet.maxPopulation}${planet.rarityYield?.let { " • $it" } ?: ""}${planet.luxuryYield?.let { lid -> " • ⚘ ${GameData.LUXURY_RESOURCES.firstOrNull { it.id == lid }?.name ?: lid}" } ?: ""}",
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

                    val pOwner = planet.owner
                    when {
                        pOwner == null -> {
                            val colonyShipInOrbit = gameState.fleets.any { f ->
                                f.empireId == gameState.playerEmpireId && f.originSystemId == system.id && f.targetSystemId == null &&
                                    f.ships.any { it.designId == "colony_ship" && it.count > 0 }
                            }
                            Button(
                                onClick = { onColonizePlanet(system.id, planet.id) },
                                enabled = colonyShipInOrbit,
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = OrionColors.EmeraldSuccess, contentColor = Color(0xFF02160E))
                            ) {
                                Icon(Icons.Default.Public, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    if (colonyShipInOrbit) "Establish Colony (uses ship)" else "Colony Ship Required in Orbit",
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        pOwner == gameState.playerEmpireId -> {
                            OutlinedButton(
                                onClick = onOpenColonyTab,
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                                border = BorderStroke(1.dp, accent)
                            ) {
                                Text("Manage Colony Production", color = accent)
                            }
                        }
                        else -> {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { onTriggerCombat(system.id, pOwner) },
                                    enabled = escortsInOrbit,
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = OrionColors.AmberGold, contentColor = Color(0xFF1A1000))
                                ) {
                                    Icon(Icons.Default.FlashOn, contentDescription = null)
                                    Spacer(Modifier.width(4.dp))
                                    val atWar = playerEmpire?.status?.get(pOwner) == DiplomaticStatus.WAR
                                    Text(
                                        when {
                                            !escortsInOrbit -> "Warships In Orbit"
                                            atWar -> "Orbit Battle"
                                            else -> "Orbit Battle (Declares War)"
                                        },
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                }
                                Button(
                                    onClick = { onTriggerInvasion(system.id, planet.id, pOwner) },
                                    enabled = transportsInOrbit > 0,
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = OrionColors.CrimsonDanger, contentColor = Color.White)
                                ) {
                                    Icon(Icons.Default.Shield, contentDescription = null)
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        if (transportsInOrbit > 0) "Invade (${transportsInOrbit * GameData.TROOPS_PER_TRANSPORT} troops)" else "Transports In Orbit",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (isPlayerOwned) {
            val sb = system.starbase
            val maxLvl = (sb?.level ?: 0) >= 3
            OutlinedButton(
                onClick = { onBuildOrUpgradeStarbase(system.id) },
                enabled = !maxLvl && (playerEmpire?.bc ?: 0) >= 150,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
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

        if (playerFleets.isNotEmpty()) {
            Text("${str.dispatchFleetTo} ${system.name.uppercase()}", style = MaterialTheme.typography.labelMedium, color = accent)
            playerFleets.forEach { fleet ->
                val shipsSummary = fleet.ships.joinToString(", ") { "${it.count}x ${GameData.shipDisplayName(it.designId, playerEmpire?.customDesigns ?: emptyList())}" }
                val alreadyHere = fleet.originSystemId == system.id && fleet.targetSystemId == null
                Surface(
                    color = OrionColors.SurfaceElevated,
                    border = BorderStroke(1.dp, OrionColors.BorderSubtle),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(shipsSummary.ifBlank { "Scout Detachment" }, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    text = if (fleet.targetSystemId != null) "In Transit (${fleet.progress}%)" else "Stationed: ${gameState.systems.firstOrNull { it.id == fleet.originSystemId }?.name ?: fleet.originSystemId}",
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
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            BattleFormation.entries.forEach { form ->
                                val active = fleet.formation == form
                                TextButton(
                                    onClick = { onSetFleetFormation(fleet.id, form) },
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                                    modifier = Modifier.height(30.dp)
                                ) {
                                    Text(
                                        text = form.name,
                                        fontSize = 12.sp,
                                        color = if (active) OrionColors.AmberGold else OrionColors.TextSecondary,
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Normal
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
