package com.stellarorion.strategy.ui

import android.content.Context
import com.stellarorion.strategy.domain.model.HudThemeMode
import com.stellarorion.strategy.domain.model.MapOverlayMode
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/** UI language of the commander interface (game data content remains English). */
@Serializable
enum class AppLanguage(val code: String, val nativeLabel: String) {
    ENGLISH("en", "English"),
    GERMAN("de", "Deutsch")
}

/** Accessibility text scaling applied on top of the system font scale. */
@Serializable
enum class UiScale(val factor: Float) {
    COMPACT(0.9f),
    STANDARD(1.0f),
    LARGE(1.15f)
}

/** Automatic campaign snapshots written to save slot 0 every N rounds. */
@Serializable
enum class AutosaveInterval(val turns: Int) {
    EVERY_5(5),
    EVERY_10(10),
    EVERY_25(25)
}

/**
 * App-level preferences (persisted in SharedPreferences, not part of GameState).
 * These survive reinstalls only if Android keeps app data; they are machine-local.
 */
@Serializable
data class AppPreferences(
    val language: AppLanguage = AppLanguage.ENGLISH,
    val soundEnabled: Boolean = true,
    val hudThemeMode: HudThemeMode = HudThemeMode.OBSIDIAN_CYAN,
    val mapOverlayMode: MapOverlayMode = MapOverlayMode.STANDARD,
    val autosaveEnabled: Boolean = true,
    val autosaveInterval: AutosaveInterval = AutosaveInterval.EVERY_10,
    val confirmEndTurn: Boolean = false,
    val animationsEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val uiScale: UiScale = UiScale.STANDARD,
    /** Roadmap #38: swap red/green signal colors for colorblind-safe sky/vermillion. */
    val colorblindMode: Boolean = false,
    /** Roadmap #40: photo mode hides all HUD chrome for clean screenshots. */
    val photoMode: Boolean = false
)

/** Loads/saves [AppPreferences] as JSON in a tiny SharedPreferences store. */
class AppPreferencesStore(context: Context) {
    private val prefs = context.getSharedPreferences("orion_app_prefs", Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    fun load(): AppPreferences {
        return try {
            val raw = prefs.getString(KEY, null) ?: return AppPreferences()
            runCatching { json.decodeFromString<AppPreferences>(raw) }.getOrDefault(AppPreferences())
        } catch (e: Exception) {
            android.util.Log.e("OrionPrefs", "Failed to load prefs: ${e.message}")
            AppPreferences()
        }
    }

    fun save(preferences: AppPreferences) {
        try {
            prefs.edit().putString(KEY, json.encodeToString(preferences)).apply()
        } catch (e: Exception) {
            android.util.Log.e("OrionPrefs", "Failed to save prefs: ${e.message}")
        }
    }

    companion object {
        private const val KEY = "prefs_json"
    }
}
