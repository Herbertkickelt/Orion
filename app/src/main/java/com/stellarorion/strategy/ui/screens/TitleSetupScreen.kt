package com.stellarorion.strategy.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Save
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
import com.stellarorion.strategy.domain.model.Difficulty
import com.stellarorion.strategy.domain.model.GalaxySize
import com.stellarorion.strategy.domain.model.GameSettings
import com.stellarorion.strategy.domain.model.RaceId
import com.stellarorion.strategy.domain.model.RaceTrait
import com.stellarorion.strategy.ui.theme.MonoNumericStyle
import com.stellarorion.strategy.ui.theme.OrionColors
import kotlin.math.roundToInt

@Composable
fun TitleSetupScreen(
    onLaunchCampaign: (RaceId, GameSettings) -> Unit,
    onOpenSaveLoad: () -> Unit
) {
    var selectedRace by remember { mutableStateOf(RaceId.TERRAN) }
    var galaxySize by remember { mutableStateOf(GalaxySize.MASSIVE) }
    var difficulty by remember { mutableStateOf(Difficulty.NORMAL) }
    var aiCount by remember { mutableIntStateOf(2) }
    var randomEvents by remember { mutableStateOf(true) }

    val config = LocalConfiguration.current
    val isWide = config.screenWidthDp >= 720
    val scrollState = rememberScrollState()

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
                .alpha(0.28f)
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            OrionColors.SpaceBlack.copy(alpha = 0.72f),
                            OrionColors.SpaceBlack.copy(alpha = 0.92f)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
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
                        color = OrionColors.LaserCyan
                    )
                    Text(
                        text = "Imperial Command & Galactic Conquest",
                        style = MaterialTheme.typography.bodyMedium,
                        color = OrionColors.TextSecondary
                    )
                }
                OutlinedButton(
                    onClick = onOpenSaveLoad,
                    border = BorderStroke(1.dp, OrionColors.LaserCyan.copy(alpha = 0.6f)),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.Save, contentDescription = null, tint = OrionColors.LaserCyan)
                    Spacer(Modifier.width(8.dp))
                    Text("Load Slot", color = OrionColors.TextPrimary)
                }
            }

            if (isWide) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1.4f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        RaceSelectionSection(selectedRace = selectedRace, onSelect = { selectedRace = it })
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        CampaignConfigPanel(
                            selectedRace = GameData.RACES.getValue(selectedRace),
                            galaxySize = galaxySize,
                            onGalaxySizeChange = { galaxySize = it },
                            difficulty = difficulty,
                            onDifficultyChange = { difficulty = it },
                            aiCount = aiCount,
                            onAiCountChange = { aiCount = it },
                            randomEvents = randomEvents,
                            onRandomEventsChange = { randomEvents = it },
                            onLaunch = {
                                onLaunchCampaign(
                                    selectedRace,
                                    GameSettings(
                                        galaxySize = galaxySize,
                                        difficulty = difficulty,
                                        aiCount = aiCount,
                                        randomEventsEnabled = randomEvents
                                    )
                                )
                            }
                        )
                    }
                }
            } else {
                RaceSelectionSection(selectedRace = selectedRace, onSelect = { selectedRace = it })
                CampaignConfigPanel(
                    selectedRace = GameData.RACES.getValue(selectedRace),
                    galaxySize = galaxySize,
                    onGalaxySizeChange = { galaxySize = it },
                    difficulty = difficulty,
                    onDifficultyChange = { difficulty = it },
                    aiCount = aiCount,
                    onAiCountChange = { aiCount = it },
                    randomEvents = randomEvents,
                    onRandomEventsChange = { randomEvents = it },
                    onLaunch = {
                        onLaunchCampaign(
                            selectedRace,
                            GameSettings(
                                galaxySize = galaxySize,
                                difficulty = difficulty,
                                aiCount = aiCount,
                                randomEventsEnabled = randomEvents
                            )
                        )
                    }
                )
            }
        }
    }
}

@Composable
private fun RaceSelectionSection(
    selectedRace: RaceId,
    onSelect: (RaceId) -> Unit
) {
    Text(
        text = "SELECT IMPERIAL CIVILIZATION",
        style = MaterialTheme.typography.labelMedium,
        color = OrionColors.LaserCyan
    )
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        val races = RaceId.entries.map { GameData.RACES.getValue(it) }
        races.chunked(2).forEach { pair ->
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
                if (pair.size == 1) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun RaceCard(
    race: RaceTrait,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = Color(race.colorHex)
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
        color = if (selected) OrionColors.SurfaceElevated else OrionColors.PanelSlate,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) accent else OrionColors.BorderSubtle
        ),
        shape = RoundedCornerShape(10.dp)
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val portraitRes = when (race.id) {
                RaceId.TERRAN -> R.drawable.race_terran_portrait
                RaceId.MECHANOID -> R.drawable.race_mechanoid_portrait
                else -> null
            }
            if (portraitRes != null) {
                Image(
                    painter = painterResource(id = portraitRes),
                    contentDescription = race.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .border(1.dp, accent, RoundedCornerShape(8.dp))
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(accent.copy(alpha = 0.2f))
                        .border(1.dp, accent, RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = race.adjective.take(2).uppercase(),
                        color = accent,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = race.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = OrionColors.TextPrimary
                )
                Text(
                    text = race.leader,
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = accent
                )
                val bonusText = buildString {
                    if (race.bonuses.research > 0) append("RES +${(race.bonuses.research * 100).roundToInt()}% ")
                    if (race.bonuses.production > 0) append("PROD +${(race.bonuses.production * 100).roundToInt()}% ")
                    if (race.bonuses.combat > 0) append("CMB +${(race.bonuses.combat * 100).roundToInt()}% ")
                    if (race.bonuses.trade > 0) append("TRD +${(race.bonuses.trade * 100).roundToInt()}% ")
                    if (race.bonuses.culture > 0) append("CUL +${(race.bonuses.culture * 100).roundToInt()}%")
                }.trim()
                Text(
                    text = bonusText.ifBlank { "Balanced Empire" },
                    style = MonoNumericStyle.copy(fontSize = 11.sp),
                    color = OrionColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun CampaignConfigPanel(
    selectedRace: RaceTrait,
    galaxySize: GalaxySize,
    onGalaxySizeChange: (GalaxySize) -> Unit,
    difficulty: Difficulty,
    onDifficultyChange: (Difficulty) -> Unit,
    aiCount: Int,
    onAiCountChange: (Int) -> Unit,
    randomEvents: Boolean,
    onRandomEventsChange: (Boolean) -> Unit,
    onLaunch: () -> Unit
) {
    Surface(
        color = OrionColors.PanelSlate,
        border = BorderStroke(1.dp, OrionColors.BorderSubtle),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "CAMPAIGN PARAMETERS",
                style = MaterialTheme.typography.labelMedium,
                color = OrionColors.AmberGold
            )

            Text(
                text = selectedRace.description,
                style = MaterialTheme.typography.bodyMedium,
                color = OrionColors.TextSecondary
            )

            // Galaxy Size
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Galaxy Scale", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        GalaxySize.SMALL to "Small (12)",
                        GalaxySize.MEDIUM to "Medium (22)",
                        GalaxySize.MASSIVE to "Massive (32)"
                    ).forEach { (size, label) ->
                        val active = galaxySize == size
                        OutlinedButton(
                            onClick = { onGalaxySizeChange(size) },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp),
                            border = BorderStroke(1.dp, if (active) OrionColors.LaserCyan else OrionColors.BorderSubtle),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (active) OrionColors.LaserCyan.copy(alpha = 0.16f) else Color.Transparent
                            ),
                            contentPadding = PaddingValues(horizontal = 6.dp)
                        ) {
                            Text(
                                text = label,
                                fontSize = 12.sp,
                                color = if (active) OrionColors.LaserCyan else OrionColors.TextSecondary,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // Difficulty
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Difficulty", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Difficulty.entries.forEach { diff ->
                        val active = difficulty == diff
                        OutlinedButton(
                            onClick = { onDifficultyChange(diff) },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp),
                            border = BorderStroke(1.dp, if (active) OrionColors.AmberGold else OrionColors.BorderSubtle),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (active) OrionColors.AmberGold.copy(alpha = 0.16f) else Color.Transparent
                            )
                        ) {
                            Text(
                                text = diff.name,
                                fontSize = 12.sp,
                                color = if (active) OrionColors.AmberGold else OrionColors.TextSecondary
                            )
                        }
                    }
                }
            }

            // Rival Empires Count
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Rival AI Empires", style = MaterialTheme.typography.bodyMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(1, 2, 3, 4).forEach { count ->
                        val active = aiCount == count
                        Surface(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .clickable { onAiCountChange(count) },
                            color = if (active) OrionColors.LaserCyan.copy(alpha = 0.22f) else OrionColors.SurfaceElevated,
                            border = BorderStroke(1.dp, if (active) OrionColors.LaserCyan else OrionColors.BorderSubtle),
                            shape = CircleShape
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "$count",
                                    style = MonoNumericStyle,
                                    color = if (active) OrionColors.LaserCyan else OrionColors.TextPrimary
                                )
                            }
                        }
                    }
                }
            }

            // Random Events toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Galactic Random Events", style = MaterialTheme.typography.bodyMedium)
                    Text("Pirate raids, precursor caches, economic booms", style = MaterialTheme.typography.labelMedium)
                }
                Switch(checked = randomEvents, onCheckedChange = onRandomEventsChange)
            }

            Button(
                onClick = onLaunch,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = OrionColors.LaserCyan,
                    contentColor = Color(0xFF021017)
                ),
                shape = RoundedCornerShape(10.dp)
            ) {
                Icon(Icons.Default.PlayArrow, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("LAUNCH GALACTIC CAMPAIGN", fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
        }
    }
}
