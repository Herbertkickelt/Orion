package com.stellarorion.strategy.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PrecisionManufacturing
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Tune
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
import com.stellarorion.strategy.ui.LocalAppLanguage
import com.stellarorion.strategy.ui.LocalAppStrings
import com.stellarorion.strategy.ui.localizedDescription
import com.stellarorion.strategy.ui.localizedCons
import com.stellarorion.strategy.ui.localizedName
import com.stellarorion.strategy.ui.localizedPros
import com.stellarorion.strategy.ui.components.NebulaShaderBackdrop
import com.stellarorion.strategy.ui.theme.LocalHudAccent
import com.stellarorion.strategy.ui.theme.MonoNumericStyle
import com.stellarorion.strategy.ui.theme.OrionColors
import com.stellarorion.strategy.ui.theme.portraitResForRace
import java.util.UUID
import kotlin.math.roundToInt

@Composable
fun TitleSetupScreen(
    savedCustomRaces: List<CustomRaceConfig>,
    mpConnected: Boolean = false,
    onSaveCustomRace: (CustomRaceConfig) -> Unit,
    onDeleteCustomRace: (String) -> Unit,
    onLaunchCampaign: (RaceId, GameSettings) -> Unit,
    onOpenSaveLoad: () -> Unit,
    onOpenMultiplayer: () -> Unit,
    onOpenSettings: () -> Unit = {}
) {
    val accent = LocalHudAccent.current
    val str = LocalAppStrings.current
    var selectedRace by remember { mutableStateOf(RaceId.TERRAN) }
    var selectedSubspeciesId by remember { mutableStateOf<String?>("terran_core") }
    var categoryFilter by remember { mutableStateOf<RaceCategory?>(null) }
    var raceSearchQuery by remember { mutableStateOf("") }

    var customConfig by remember {
        mutableStateOf(
            CustomRaceConfig(
                id = "custom_${UUID.randomUUID().toString().take(5)}",
                name = "Nova Vanguard",
                adjective = "Vanguard",
                leader = "Archon Lyra"
            )
        )
    }

    var galaxySize by remember { mutableStateOf(GalaxySize.MEDIUM) }
    var galaxyShape by remember { mutableStateOf(GalaxyShape.SPIRAL) }
    var difficulty by remember { mutableStateOf(Difficulty.NORMAL) }
    var humanPlayers by remember { mutableIntStateOf(1) }
    var aiCount by remember { mutableIntStateOf(3) }
    var randomEvents by remember { mutableStateOf(true) }
    var enableFog by remember { mutableStateOf(true) }
    var enableCrisis by remember { mutableStateOf(true) }
    var enableWormholes by remember { mutableStateOf(true) }
    var enableGuardians by remember { mutableStateOf(true) }
    var anomalyDensity by remember { mutableStateOf(1) }
    var turnTimer by remember { mutableStateOf(0) }
    var researchMode by remember { mutableStateOf(ResearchMode.FULL_TREE) }

    val config = LocalConfiguration.current
    val isWide = config.screenWidthDp >= 720
    val scrollState = rememberScrollState()

    val effectiveTrait = remember(selectedRace, customConfig) {
        GameData.resolveEffectiveRaceTrait(selectedRace, customConfig)
    }

    val launchSettings = {
        onLaunchCampaign(
            selectedRace,
            GameSettings(
                galaxySize = galaxySize,
                galaxyShape = galaxyShape,
                difficulty = difficulty,
                aiCount = aiCount,
                humanPlayerCount = humanPlayers,
                randomEventsEnabled = randomEvents,
                enableFogOfWar = enableFog,
                enableCrisis = enableCrisis,
                wormholesEnabled = enableWormholes,
                guardiansEnabled = enableGuardians,
                anomalyDensity = anomalyDensity,
                turnTimerSeconds = turnTimer,
                researchMode = researchMode,
                subspeciesId = selectedSubspeciesId,
                customRace = if (selectedRace == RaceId.CUSTOM) customConfig else null
            )
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(OrionColors.SpaceBlack)
    ) {
        Image(
            painter = painterResource(id = R.drawable.galactic_starmap_bg),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .alpha(0.32f)
        )
        NebulaShaderBackdrop(accentColor = accent)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            OrionColors.SpaceBlack.copy(alpha = 0.52f),
                            OrionColors.SpaceBlack.copy(alpha = 0.90f)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "STELLAR ORION 4X",
                        style = MaterialTheme.typography.headlineMedium,
                        color = accent
                    )
                    Text(
                        text = "${RaceId.entries.size - 1} Civilizations • Cross-Platform LAN • AGSL Shaders",
                        style = MaterialTheme.typography.labelMedium,
                        color = OrionColors.TextSecondary
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onOpenMultiplayer,
                        border = BorderStroke(1.dp, if (mpConnected) OrionColors.EmeraldSuccess else OrionColors.AmberGold.copy(alpha = 0.7f)),
                        modifier = Modifier.heightIn(min = 48.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp)
                    ) {
                        Icon(Icons.Default.Hub, contentDescription = null, tint = if (mpConnected) OrionColors.EmeraldSuccess else OrionColors.AmberGold, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(if (mpConnected) "LAN On" else "LAN Coop", fontSize = 12.sp, color = if (mpConnected) OrionColors.EmeraldSuccess else OrionColors.TextPrimary)
                    }
                    OutlinedButton(
                        onClick = onOpenSaveLoad,
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.6f)),
                        modifier = Modifier.heightIn(min = 48.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp)
                    ) {
                        Icon(Icons.Default.Save, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(str.load, fontSize = 12.sp, color = OrionColors.TextPrimary)
                    }
                    OutlinedButton(
                        onClick = onOpenSettings,
                        border = BorderStroke(1.dp, OrionColors.BorderSubtle),
                        modifier = Modifier.heightIn(min = 48.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp)
                    ) {
                        Icon(Icons.Default.Settings, contentDescription = str.settings, tint = OrionColors.TextPrimary, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(str.settings, fontSize = 12.sp, color = OrionColors.TextPrimary)
                    }
                }
            }

            if (isWide) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1.45f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        RaceSelectionSection(
                            selectedRace = selectedRace,
                            categoryFilter = categoryFilter,
                            onFilterChange = { categoryFilter = it },
                            searchQuery = raceSearchQuery,
                            onSearchQueryChange = { raceSearchQuery = it },
                            onSelect = { r ->
                                selectedRace = r
                                selectedSubspeciesId = GameData.RACES[r]?.subspecies?.firstOrNull()?.id
                            },
                            columns = if (isWide) 3 else 2
                        )
                        if (selectedRace == RaceId.CUSTOM) {
                            CustomRaceBuilderPanel(
                                config = customConfig,
                                savedConfigs = savedCustomRaces,
                                onChange = { customConfig = it },
                                onSave = { onSaveCustomRace(customConfig) },
                                onLoadSaved = { customConfig = it },
                                onDeleteSaved = onDeleteCustomRace
                            )
                        } else {
                            SubspeciesSelectorPanel(
                                race = effectiveTrait,
                                selectedSubId = selectedSubspeciesId,
                                onSelectSub = { selectedSubspeciesId = it }
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        CampaignConfigPanel(
                            selectedRace = effectiveTrait,
                            galaxySize = galaxySize,
                            onGalaxySizeChange = { galaxySize = it },
                            galaxyShape = galaxyShape,
                            onGalaxyShapeChange = { galaxyShape = it },
                            difficulty = difficulty,
                            onDifficultyChange = { difficulty = it },
                            humanPlayers = humanPlayers,
                            onHumanPlayersChange = { humanPlayers = it },
                            aiCount = aiCount,
                            onAiCountChange = { aiCount = it },
                            randomEvents = randomEvents,
                            onRandomEventsChange = { randomEvents = it },
                            enableFog = enableFog,
                            onEnableFogChange = { enableFog = it },
                            enableCrisis = enableCrisis,
                            onEnableCrisisChange = { enableCrisis = it },
                            enableWormholes = enableWormholes,
                            onEnableWormholesChange = { enableWormholes = it },
                            enableGuardians = enableGuardians,
                            onEnableGuardiansChange = { enableGuardians = it },
                            anomalyDensity = anomalyDensity,
                            onAnomalyDensityChange = { anomalyDensity = it },
                            turnTimer = turnTimer,
                            onTurnTimerChange = { turnTimer = it },
                            researchMode = researchMode,
                            onResearchModeChange = { researchMode = it },
                            onLaunch = launchSettings
                        )
                    }
                }
            } else {
                RaceSelectionSection(
                    selectedRace = selectedRace,
                    categoryFilter = categoryFilter,
                    onFilterChange = { categoryFilter = it },
                    searchQuery = raceSearchQuery,
                    onSearchQueryChange = { raceSearchQuery = it },
                    onSelect = { r ->
                        selectedRace = r
                        selectedSubspeciesId = GameData.RACES[r]?.subspecies?.firstOrNull()?.id
                    },
                    columns = if (isWide) 3 else 2
                )
                if (selectedRace == RaceId.CUSTOM) {
                    CustomRaceBuilderPanel(
                        config = customConfig,
                        savedConfigs = savedCustomRaces,
                        onChange = { customConfig = it },
                        onSave = { onSaveCustomRace(customConfig) },
                        onLoadSaved = { customConfig = it },
                        onDeleteSaved = onDeleteCustomRace
                    )
                } else {
                    SubspeciesSelectorPanel(
                        race = effectiveTrait,
                        selectedSubId = selectedSubspeciesId,
                        onSelectSub = { selectedSubspeciesId = it }
                    )
                }
                CampaignConfigPanel(
                    selectedRace = effectiveTrait,
                    galaxySize = galaxySize,
                    onGalaxySizeChange = { galaxySize = it },
                    galaxyShape = galaxyShape,
                    onGalaxyShapeChange = { galaxyShape = it },
                    difficulty = difficulty,
                    onDifficultyChange = { difficulty = it },
                    humanPlayers = humanPlayers,
                    onHumanPlayersChange = { humanPlayers = it },
                    aiCount = aiCount,
                    onAiCountChange = { aiCount = it },
                    randomEvents = randomEvents,
                    onRandomEventsChange = { randomEvents = it },
                    enableFog = enableFog,
                    onEnableFogChange = { enableFog = it },
                    enableCrisis = enableCrisis,
                    onEnableCrisisChange = { enableCrisis = it },
                    enableWormholes = enableWormholes,
                    onEnableWormholesChange = { enableWormholes = it },
                    enableGuardians = enableGuardians,
                    onEnableGuardiansChange = { enableGuardians = it },
                    anomalyDensity = anomalyDensity,
                    onAnomalyDensityChange = { anomalyDensity = it },
                    turnTimer = turnTimer,
                    onTurnTimerChange = { turnTimer = it },
                    researchMode = researchMode,
                    onResearchModeChange = { researchMode = it },
                    onLaunch = launchSettings
                )
            }
        }
    }
}

@Composable
private fun RaceSelectionSection(
    selectedRace: RaceId,
    categoryFilter: RaceCategory?,
    onFilterChange: (RaceCategory?) -> Unit,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onSelect: (RaceId) -> Unit,
    /** Audit #5: 3 columns on wide screens cut the setup scroll distance. */
    columns: Int = 2
) {
    val accent = LocalHudAccent.current
    val lang = LocalAppLanguage.current

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "CHOOSE YOUR CIVILIZATION",
                style = MaterialTheme.typography.labelMedium,
                color = accent,
                modifier = Modifier.weight(1f)
            )
        }

        // Search field: filter by name / leader (roadmap UX).
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchQueryChange,
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("Search by name or leader…", fontSize = 13.sp) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = OrionColors.TextSecondary) },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onSearchQueryChange("") }, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.Delete, contentDescription = "Clear", tint = OrionColors.TextSecondary, modifier = Modifier.size(16.dp))
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(10.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = accent,
                unfocusedBorderColor = OrionColors.BorderSubtle,
                focusedContainerColor = OrionColors.PanelSlate,
                unfocusedContainerColor = OrionColors.PanelSlate,
                focusedTextColor = OrionColors.TextPrimary,
                unfocusedTextColor = OrionColors.TextPrimary,
                cursorColor = accent
            )
        )

        // Category filter chips with dynamic counts.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            val total = RaceId.entries.size
            CategoryChip("All ($total)", categoryFilter == null && selectedRace != RaceId.CUSTOM) {
                onFilterChange(null)
            }
            RaceCategory.entries.forEach { cat ->
                val count = GameData.RACES.values.count { it.category == cat }
                CategoryChip("${cat.displayName} ($count)", categoryFilter == cat) {
                    onFilterChange(cat)
                }
            }
            CategoryChip("Custom Builder", selectedRace == RaceId.CUSTOM) {
                onFilterChange(null)
                onSelect(RaceId.CUSTOM)
            }
        }

        val races = remember(categoryFilter, searchQuery) {
            val query = searchQuery.trim().lowercase()
            RaceId.entries
                .map { GameData.RACES.getValue(it) }
                .filter { r ->
                    val matchesCategory = categoryFilter == null || r.id == RaceId.CUSTOM || r.category == categoryFilter
                    val matchesQuery = query.isBlank() ||
                        r.name.lowercase().contains(query) ||
                        r.leader.lowercase().contains(query) ||
                        r.adjective.lowercase().contains(query)
                    matchesCategory && matchesQuery
                }
        }

        if (races.isEmpty()) {
            Surface(
                color = OrionColors.PanelSlate,
                border = BorderStroke(1.dp, OrionColors.BorderSubtle),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    "No civilization matches \"${searchQuery.trim()}\" — try another name.",
                    modifier = Modifier.padding(14.dp),
                    color = OrionColors.TextSecondary,
                    fontSize = 12.sp
                )
            }
        } else {
            if (races.size < RaceId.entries.size) {
                Text(
                    "${races.size} of ${RaceId.entries.size} shown",
                    style = MonoNumericStyle.copy(fontSize = 12.sp),
                    color = OrionColors.TextSecondary
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                races.chunked(columns).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        pair.forEach { race ->
                            RaceCard(
                                race = race,
                                selected = race.id == selectedRace,
                                onClick = { onSelect(race.id) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val accent = LocalHudAccent.current
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier.heightIn(min = 48.dp),
        border = BorderStroke(1.dp, if (selected) accent else OrionColors.BorderSubtle),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = if (selected) accent.copy(alpha = 0.18f) else OrionColors.PanelSlate
        ),
        contentPadding = PaddingValues(horizontal = 12.dp)
    ) {
        Text(label, fontSize = 12.sp, color = if (selected) accent else OrionColors.TextSecondary)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RaceCard(
    race: RaceTrait,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val lang = LocalAppLanguage.current
    val accent = Color(race.colorHex)
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        color = if (selected) OrionColors.SurfaceElevated else OrionColors.PanelSlate,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) accent else OrionColors.BorderSubtle
        ),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (race.id == RaceId.CUSTOM) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(accent.copy(alpha = 0.22f))
                            .border(1.dp, accent, RoundedCornerShape(8.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Tune, contentDescription = "Custom Race", tint = accent)
                    }
                } else {
                    Image(
                        painter = painterResource(id = portraitResForRace(race.id, race.category)),
                        contentDescription = race.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .border(1.dp, accent, RoundedCornerShape(8.dp))
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = race.localizedName(lang),
                            style = MaterialTheme.typography.titleMedium,
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = OrionColors.TextPrimary,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (selected) {
                            Icon(Icons.Default.Check, contentDescription = "Selected", tint = accent, modifier = Modifier.size(15.dp))
                        }
                    }
                    Text(
                        text = "${race.category.displayName} • ${race.leader}",
                        style = MaterialTheme.typography.labelMedium,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = accent
                    )
                }
            }

            // Playstyle flavor (2 lines) instead of cryptic stat soup.
            if (race.id != RaceId.CUSTOM) {
                Text(
                    text = race.localizedDescription(lang),
                    fontSize = 12.sp,
                    lineHeight = 13.sp,
                    color = OrionColors.TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Concrete trait pills: icon + signed percent (green/red).
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                race.bonuses.research.takeIf { it != 0.0 }?.let { RaceStatPill(Icons.Default.Science, "Research", it) }
                race.bonuses.production.takeIf { it != 0.0 }?.let { RaceStatPill(Icons.Default.PrecisionManufacturing, "Prod", it) }
                race.bonuses.combat.takeIf { it != 0.0 }?.let { RaceStatPill(Icons.Default.MilitaryTech, "Combat", it) }
                race.bonuses.trade.takeIf { it != 0.0 }?.let { RaceStatPill(Icons.Default.SwapHoriz, "Trade", it) }
                race.bonuses.growth.takeIf { it != 0.0 }?.let { RaceStatPill(Icons.Default.TrendingUp, "Growth", it) }
                race.bonuses.shieldBonus.takeIf { it != 0.0 }?.let { RaceStatPill(Icons.Default.Shield, "Shields", it) }
            }
        }
    }
}

@Composable
private fun RaceStatPill(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, value: Double) {
    val positive = value > 0
    val color = if (positive) OrionColors.EmeraldSuccess else OrionColors.CrimsonDanger
    Surface(
        color = color.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.55f)),
        shape = RoundedCornerShape(6.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(11.dp))
            Text(
                "${if (positive) "+" else ""}${(value * 100).roundToInt()}% $label",
                fontSize = 12.sp,
                color = color,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun SubspeciesSelectorPanel(
    race: RaceTrait,
    selectedSubId: String?,
    onSelectSub: (String) -> Unit
) {
    if (race.subspecies.isEmpty()) return
    Surface(
        color = OrionColors.PanelSlate,
        border = BorderStroke(1.dp, OrionColors.BorderSubtle),
        shape = RoundedCornerShape(10.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                "SUBSPECIES BRANCH (${race.adjective.uppercase()})",
                style = MaterialTheme.typography.labelMedium,
                color = OrionColors.AmberGold
            )
            Text(
                "Pick a starting branch — it defines your first colonies' strengths.",
                fontSize = 12.sp,
                color = OrionColors.TextSecondary
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                race.subspecies.forEach { sub ->
                    val active = selectedSubId == sub.id
                    Surface(
                        modifier = Modifier
                            .width(168.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onSelectSub(sub.id) },
                        color = if (active) OrionColors.SurfaceElevated else OrionColors.SpaceBlack,
                        border = BorderStroke(if (active) 1.5.dp else 1.dp, if (active) OrionColors.AmberGold else OrionColors.BorderSubtle),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            val lang = LocalAppLanguage.current
                            Text(sub.name, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = if (active) OrionColors.AmberGold else OrionColors.TextPrimary)
                            Text("PRO: ${sub.localizedPros(lang)}", fontSize = 11.sp, color = OrionColors.EmeraldSuccess)
                            Text("CON: ${sub.localizedCons(lang)}", fontSize = 11.sp, color = OrionColors.CrimsonDanger)
                            Text("Home: ${sub.preferredBiome.name}", style = MonoNumericStyle.copy(fontSize = 12.sp), color = OrionColors.TextSecondary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CustomRaceBuilderPanel(
    config: CustomRaceConfig,
    savedConfigs: List<CustomRaceConfig>,
    onChange: (CustomRaceConfig) -> Unit,
    onSave: () -> Unit,
    onLoadSaved: (CustomRaceConfig) -> Unit,
    onDeleteSaved: (String) -> Unit
) {
    val accent = LocalHudAccent.current
    val str = LocalAppStrings.current
    val usedPicks = GameData.CUSTOM_TRAITS
        .filter { config.selectedTraitIds.contains(it.id) }
        .sumOf { it.pickCost }
    val maxPicks = 10

    Surface(
        color = OrionColors.PanelSlate,
        border = BorderStroke(1.5.dp, accent.copy(alpha = 0.7f)),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(str.customRaceArchitect, style = MaterialTheme.typography.labelMedium, color = accent)
                Text(
                    "PICKS: $usedPicks / $maxPicks",
                    style = MonoNumericStyle,
                    color = if (usedPicks > maxPicks) OrionColors.CrimsonDanger else OrionColors.EmeraldSuccess
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = config.name,
                    onValueChange = { onChange(config.copy(name = it)) },
                    label = { Text(str.empireName) },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = config.leader,
                    onValueChange = { onChange(config.copy(leader = it)) },
                    label = { Text(str.leader) },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                RaceCategory.entries.forEach { cat ->
                    val active = config.category == cat
                    OutlinedButton(
                        onClick = { onChange(config.copy(category = cat)) },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                        border = BorderStroke(1.dp, if (active) accent else OrionColors.BorderSubtle),
                        contentPadding = PaddingValues(horizontal = 4.dp)
                    ) {
                        Text(cat.displayName, fontSize = 11.sp, maxLines = 1, color = if (active) accent else OrionColors.TextSecondary)
                    }
                }
            }

            // Trait Picker Grid
            GameData.CUSTOM_TRAITS.chunked(2).forEach { pair ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    pair.forEach { trait ->
                        val picked = config.selectedTraitIds.contains(trait.id)
                        val canPick = picked || (usedPicks + trait.pickCost <= maxPicks)
                        val isFlaw = trait.pickCost < 0
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(enabled = canPick) {
                                    val nextIds = if (picked) config.selectedTraitIds - trait.id else config.selectedTraitIds + trait.id
                                    onChange(config.copy(selectedTraitIds = nextIds))
                                },
                            color = if (picked) accent.copy(alpha = 0.16f) else OrionColors.SpaceBlack,
                            border = BorderStroke(1.dp, if (picked) accent else OrionColors.BorderSubtle),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(trait.name, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(trait.description, fontSize = 12.sp, color = if (isFlaw) OrionColors.CrimsonDanger else OrionColors.TextSecondary, maxLines = 1)
                                }
                                if (picked) Icon(Icons.Default.Check, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                                else Text("${if (trait.pickCost > 0) "+" else ""}${trait.pickCost}", style = MonoNumericStyle.copy(fontSize = 11.sp), color = if (isFlaw) OrionColors.EmeraldSuccess else OrionColors.AmberGold)
                            }
                        }
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onSave,
                    enabled = usedPicks <= maxPicks,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(str.saveCustomTemplate)
                }
            }

            if (savedConfigs.isNotEmpty()) {
                Text(str.savedTemplates, style = MaterialTheme.typography.labelMedium, color = OrionColors.TextSecondary)
                savedConfigs.forEach { saved ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(onClick = { onLoadSaved(saved) }) {
                            Text("${saved.name} (${saved.category.displayName})")
                        }
                        IconButton(onClick = { onDeleteSaved(saved.id) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete", tint = OrionColors.CrimsonDanger)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CampaignConfigPanel(
    selectedRace: RaceTrait,
    galaxySize: GalaxySize,
    onGalaxySizeChange: (GalaxySize) -> Unit,
    galaxyShape: GalaxyShape,
    onGalaxyShapeChange: (GalaxyShape) -> Unit,
    difficulty: Difficulty,
    onDifficultyChange: (Difficulty) -> Unit,
    humanPlayers: Int,
    onHumanPlayersChange: (Int) -> Unit,
    aiCount: Int,
    onAiCountChange: (Int) -> Unit,
    randomEvents: Boolean,
    onRandomEventsChange: (Boolean) -> Unit,
    enableFog: Boolean,
    onEnableFogChange: (Boolean) -> Unit,
    enableCrisis: Boolean,
    onEnableCrisisChange: (Boolean) -> Unit,
    enableWormholes: Boolean,
    onEnableWormholesChange: (Boolean) -> Unit,
    enableGuardians: Boolean,
    onEnableGuardiansChange: (Boolean) -> Unit,
    anomalyDensity: Int,
    onAnomalyDensityChange: (Int) -> Unit,
    turnTimer: Int,
    onTurnTimerChange: (Int) -> Unit,
    researchMode: ResearchMode,
    onResearchModeChange: (ResearchMode) -> Unit,
    onLaunch: () -> Unit
) {
    val accent = LocalHudAccent.current
    val str = LocalAppStrings.current
    Surface(
        color = OrionColors.PanelSlate,
        border = BorderStroke(1.dp, OrionColors.BorderSubtle),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(str.campaignParameters, style = MaterialTheme.typography.labelMedium, color = OrionColors.AmberGold)
            Text(selectedRace.localizedDescription(LocalAppLanguage.current), style = MaterialTheme.typography.bodyMedium, color = OrionColors.TextSecondary)

            // Galaxy Size
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(str.galaxyScale, style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        GalaxySize.SMALL to "Small (14)",
                        GalaxySize.MEDIUM to "Medium (24)",
                        GalaxySize.MASSIVE to "Massive (34)"
                    ).forEach { (size, label) ->
                        val active = galaxySize == size
                        OutlinedButton(
                            onClick = { onGalaxySizeChange(size) },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                            border = BorderStroke(1.dp, if (active) accent else OrionColors.BorderSubtle),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (active) accent.copy(alpha = 0.16f) else Color.Transparent
                            ),
                            contentPadding = PaddingValues(horizontal = 4.dp)
                        ) {
                            Text(label, fontSize = 11.sp, color = if (active) accent else OrionColors.TextSecondary, maxLines = 1)
                        }
                    }
                }
            }

            // Galaxy Shape
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(str.galaxyTopology, style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        GalaxyShape.SPIRAL to "Spiral",
                        GalaxyShape.RING to "Ring",
                        GalaxyShape.CLUSTER to "Cluster",
                        GalaxyShape.ELLIPTICAL to "Elliptical",
                        GalaxyShape.NEIGHBORHOOD to "Real Stars"
                    ).forEach { (shape, label) ->
                        val active = galaxyShape == shape
                        OutlinedButton(
                            onClick = { onGalaxyShapeChange(shape) },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                            border = BorderStroke(1.dp, if (active) OrionColors.IndigoAccent else OrionColors.BorderSubtle),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (active) OrionColors.IndigoAccent.copy(alpha = 0.18f) else Color.Transparent
                            ),
                            contentPadding = PaddingValues(horizontal = 4.dp)
                        ) {
                            Text(label, fontSize = 12.sp, color = if (active) OrionColors.IndigoAccent else OrionColors.TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }

            // Difficulty
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(str.difficulty, style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Difficulty.entries.forEach { diff ->
                        val active = difficulty == diff
                        OutlinedButton(
                            onClick = { onDifficultyChange(diff) },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                            border = BorderStroke(1.dp, if (active) OrionColors.AmberGold else OrionColors.BorderSubtle),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (active) OrionColors.AmberGold.copy(alpha = 0.16f) else Color.Transparent
                            )
                        ) {
                            Text(diff.name.lowercase().replaceFirstChar { c -> c.uppercase() }, fontSize = 11.sp, color = if (active) OrionColors.AmberGold else OrionColors.TextSecondary)
                        }
                    }
                }
            }

            // Hotseat Humans
            NumberSelectorRow("Human Players (Hotseat)", humanPlayers, listOf(1, 2, 3, 4), accent, onHumanPlayersChange)
            NumberSelectorRow("Rival AI Empires", aiCount, listOf(1, 2, 3, 4), OrionColors.AmberGold, onAiCountChange)

            // Research Mode (MoO2 Exclusive vs Full Tree)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(str.researchRules, style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ResearchMode.entries.forEach { rm ->
                        val active = researchMode == rm
                        OutlinedButton(
                            onClick = { onResearchModeChange(rm) },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                            border = BorderStroke(1.dp, if (active) accent else OrionColors.BorderSubtle),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (active) accent.copy(alpha = 0.16f) else Color.Transparent
                            ),
                            contentPadding = PaddingValues(horizontal = 4.dp)
                        ) {
                            Text(rm.displayName, fontSize = 11.sp, color = if (active) accent else OrionColors.TextSecondary, maxLines = 1)
                        }
                    }
                }
            }

            ToggleRow("Fog of War Sensors", "Systems stay veiled until scouted", enableFog, onEnableFogChange)
            ToggleRow("Endgame Void Crisis", "Synthetic armada arrives mid-late game", enableCrisis, onEnableCrisisChange)
            ToggleRow("Wormholes", "Distant system pairs linked by 1-turn transit", enableWormholes, onEnableWormholesChange)
            ToggleRow("Ancient Guardians", "Monster-defended rich systems with salvage rewards", enableGuardians, onEnableGuardiansChange)
            ToggleRow(
                "Anomaly Density: " + when (anomalyDensity) {
                    0 -> "OFF"
                    2 -> "HIGH"
                    else -> "NORMAL"
                },
                "Tap to cycle; anomalies grant instant bonuses",
                anomalyDensity > 0,
                { onAnomalyDensityChange(if (anomalyDensity == 2) 0 else anomalyDensity + 1) }
            )
            ToggleRow(
                "MP Turn Timer: " + when (turnTimer) {
                    60 -> "60s"
                    180 -> "180s"
                    300 -> "300s"
                    else -> "OFF"
                },
                "Tap to cycle; online games auto-resolve on expiry",
                turnTimer > 0,
                { onTurnTimerChange(when (turnTimer) { 0 -> 60; 60 -> 180; 180 -> 300; else -> 0 }) }
            )
            ToggleRow("Galactic Random Events", "Precursor relics, booms, pirate raids", randomEvents, onRandomEventsChange)

            Button(
                onClick = onLaunch,
                modifier = Modifier.fillMaxWidth().height(54.dp),
                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color(0xFF021017)),
                shape = RoundedCornerShape(10.dp)
            ) {
                Icon(Icons.Default.PlayArrow, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(str.launchCampaign, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
        }
    }
}

@Composable
private fun NumberSelectorRow(
    label: String,
    value: Int,
    options: List<Int>,
    accent: Color,
    onChange: (Int) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            options.forEach { count ->
                val active = value == count
                Surface(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .clickable { onChange(count) },
                    color = if (active) accent.copy(alpha = 0.22f) else OrionColors.SurfaceElevated,
                    border = BorderStroke(1.dp, if (active) accent else OrionColors.BorderSubtle),
                    shape = CircleShape
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text("$count", style = MonoNumericStyle, color = if (active) accent else OrionColors.TextPrimary)
                    }
                }
            }
        }
    }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium)
            Text(subtitle, style = MaterialTheme.typography.labelMedium, fontSize = 11.sp)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
