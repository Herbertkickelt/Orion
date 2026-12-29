package com.stellarorion.strategy.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.stellarorion.strategy.ui.AppLanguage
import com.stellarorion.strategy.ui.AppPreferences
import com.stellarorion.strategy.ui.AutosaveInterval
import com.stellarorion.strategy.ui.LocalAppStrings
import com.stellarorion.strategy.ui.UiScale
import com.stellarorion.strategy.ui.components.SettingSelectRow
import com.stellarorion.strategy.ui.components.SettingSwitchRow
import com.stellarorion.strategy.ui.theme.LocalHudAccent
import com.stellarorion.strategy.ui.theme.OrionColors
import com.stellarorion.strategy.domain.model.HudThemeMode
import com.stellarorion.strategy.domain.model.MapOverlayMode

/**
 * Central settings dialog: language (DE/EN), audio, interface (accent, overlay,
 * text scale), and gameplay (autosave, turn confirmation, animations, haptics).
 */
@Composable
fun SettingsDialog(
    prefs: AppPreferences,
    onUpdate: (AppPreferences) -> Unit,
    onDismiss: () -> Unit
) {
    val str = LocalAppStrings.current
    val accent = LocalHudAccent.current

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.fillMaxWidth(0.94f).fillMaxHeight(0.88f),
            color = OrionColors.PanelSlate,
            border = BorderStroke(1.5.dp, accent),
            shape = RoundedCornerShape(14.dp)
        ) {
            Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Settings, contentDescription = null, tint = accent)
                        Text(str.settingsTitle, style = MaterialTheme.typography.titleMedium, color = accent)
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Default.Close, contentDescription = str.close)
                    }
                }

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // ---------- Language ----------
                    item { SectionHeader(str.sectionLanguage) }
                    item {
                        SettingSelectRow(
                            label = str.language,
                            options = AppLanguage.entries,
                            selectedIndex = prefs.language.ordinal,
                            optionLabel = { it.nativeLabel },
                            onSelect = { onUpdate(prefs.copy(language = it)) }
                        )
                    }

                    // ---------- Audio ----------
                    item { SectionHeader(str.sectionAudio) }
                    item {
                        SettingSwitchRow(
                            label = str.sound,
                            checked = prefs.soundEnabled,
                            onChecked = { onUpdate(prefs.copy(soundEnabled = it)) }
                        )
                    }

                    // ---------- Interface ----------
                    item { SectionHeader(str.sectionInterface) }
                    item {
                        SettingSelectRow(
                            label = str.hudAccent,
                            options = HudThemeMode.entries,
                            selectedIndex = prefs.hudThemeMode.ordinal,
                            optionLabel = { str.themeLabel(it) },
                            onSelect = { onUpdate(prefs.copy(hudThemeMode = it)) }
                        )
                    }
                    item {
                        SettingSelectRow(
                            label = str.mapOverlay,
                            options = MapOverlayMode.entries,
                            selectedIndex = prefs.mapOverlayMode.ordinal,
                            optionLabel = { str.overlayLabel(it) },
                            onSelect = { onUpdate(prefs.copy(mapOverlayMode = it)) }
                        )
                    }
                    item {
                        SettingSelectRow(
                            label = str.uiScale,
                            description = str.uiScaleDesc,
                            options = UiScale.entries,
                            selectedIndex = prefs.uiScale.ordinal,
                            optionLabel = {
                                when (it) {
                                    UiScale.COMPACT -> str.scaleCompact
                                    UiScale.STANDARD -> str.scaleStandard
                                    UiScale.LARGE -> str.scaleLarge
                                }
                            },
                            onSelect = { onUpdate(prefs.copy(uiScale = it)) }
                        )
                    }

                    // ---------- Gameplay ----------
                    item { SectionHeader(str.sectionGameplay) }
                    item {
                        SettingSwitchRow(
                            label = str.autosave,
                            description = str.autosaveDesc,
                            checked = prefs.autosaveEnabled,
                            onChecked = { onUpdate(prefs.copy(autosaveEnabled = it)) }
                        )
                    }
                    if (prefs.autosaveEnabled) {
                        item {
                            SettingSelectRow(
                                label = str.autosaveInterval,
                                options = AutosaveInterval.entries,
                                selectedIndex = prefs.autosaveInterval.ordinal,
                                optionLabel = { str.autosaveLabel(it) },
                                onSelect = { onUpdate(prefs.copy(autosaveInterval = it)) }
                            )
                        }
                    }
                    item {
                        SettingSwitchRow(
                            label = str.confirmEndTurn,
                            description = str.confirmEndTurnDesc,
                            checked = prefs.confirmEndTurn,
                            onChecked = { onUpdate(prefs.copy(confirmEndTurn = it)) }
                        )
                    }
                    item {
                        SettingSwitchRow(
                            label = str.animations,
                            description = str.animationsDesc,
                            checked = prefs.animationsEnabled,
                            onChecked = { onUpdate(prefs.copy(animationsEnabled = it)) }
                        )
                    }
                    item {
                        SettingSwitchRow(
                            label = str.haptics,
                            description = str.hapticsDesc,
                            checked = prefs.hapticsEnabled,
                            onChecked = { onUpdate(prefs.copy(hapticsEnabled = it)) }
                        )
                    }
                    item {
                        SettingSwitchRow(
                            label = str.colorblind,
                            description = str.colorblindDesc,
                            checked = prefs.colorblindMode,
                            onChecked = { onUpdate(prefs.copy(colorblindMode = it)) }
                        )
                    }
                    item {
                        SettingSwitchRow(
                            label = str.photoMode,
                            description = str.photoModeDesc,
                            checked = prefs.photoMode,
                            onChecked = { onUpdate(prefs.copy(photoMode = it)) }
                        )
                    }
                    item {
                        Text(str.hotkeysDesc, style = MaterialTheme.typography.labelSmall, color = OrionColors.TextSecondary)
                    }
                    item {
                        Spacer(Modifier.height(4.dp))
                        OutlinedButton(
                            onClick = { onUpdate(AppPreferences()) },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp),
                            border = BorderStroke(1.dp, OrionColors.CrimsonDanger)
                        ) {
                            Text(str.resetDefaults, color = OrionColors.CrimsonDanger)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelMedium,
        color = LocalHudAccent.current,
        fontWeight = FontWeight.Bold
    )
}
