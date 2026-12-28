package com.stellarorion.strategy.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.stellarorion.strategy.R
import com.stellarorion.strategy.domain.model.HudThemeMode
import com.stellarorion.strategy.domain.model.RaceCategory
import com.stellarorion.strategy.domain.model.RaceId

object OrionColors {
    /** Roadmap #38: colorblind-safe signal palette (Okabe-Ito sky/vermillion). */
    @Volatile
    var colorblindMode: Boolean = false

    val SpaceBlack = Color(0xFF030712)
    val PanelSlate = Color(0xFF0B0F19)
    val SurfaceElevated = Color(0xFF111827)
    val BorderSubtle = Color(0xFF1F2937)
    val LaserCyan = Color(0xFF06B6D4)
    val AmberGold = Color(0xFFF59E0B)
    val EmeraldSuccess get() = if (colorblindMode) Color(0xFF56B4E9) else Color(0xFF10B981)
    val CrimsonDanger get() = if (colorblindMode) Color(0xFFE69F00) else Color(0xFFEF4444)
    val IndigoAccent = Color(0xFF818CF8)
    val TextPrimary = Color(0xFFF8FAFC)
    val TextSecondary = Color(0xFF94A3B8)
}

val LocalHudAccent = staticCompositionLocalOf { OrionColors.LaserCyan }

val MonoNumericStyle = TextStyle(
    fontFamily = FontFamily.Monospace,
    fontFeatureSettings = "tnum",
    fontWeight = FontWeight.SemiBold
)

private val OrionTypography = Typography(
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        letterSpacing = 0.5.sp,
        color = OrionColors.TextPrimary
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        letterSpacing = 0.3.sp,
        color = OrionColors.TextPrimary
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        color = OrionColors.TextPrimary
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        letterSpacing = 0.4.sp,
        color = OrionColors.TextSecondary
    )
)

@Composable
fun StellarOrionTheme(
    hudThemeMode: HudThemeMode = HudThemeMode.OBSIDIAN_CYAN,
    content: @Composable () -> Unit
) {
    val accent = Color(hudThemeMode.accentHex)
    val scheme = darkColorScheme(
        primary = accent,
        onPrimary = Color(0xFF021017),
        secondary = OrionColors.AmberGold,
        onSecondary = Color(0xFF1C1102),
        tertiary = OrionColors.EmeraldSuccess,
        background = OrionColors.SpaceBlack,
        onBackground = OrionColors.TextPrimary,
        surface = OrionColors.PanelSlate,
        onSurface = OrionColors.TextPrimary,
        surfaceVariant = OrionColors.SurfaceElevated,
        onSurfaceVariant = OrionColors.TextSecondary,
        outline = OrionColors.BorderSubtle,
        error = OrionColors.CrimsonDanger,
        onError = Color.White
    )

    CompositionLocalProvider(LocalHudAccent provides accent) {
        MaterialTheme(
            colorScheme = scheme,
            typography = OrionTypography,
            content = content
        )
    }
}

fun portraitResForRace(raceId: RaceId, category: RaceCategory): Int = when (raceId) {
        RaceId.TERRAN -> R.drawable.race_terran_portrait
        RaceId.MECHANOID -> R.drawable.race_mechanoid_portrait
        RaceId.PSILON -> R.drawable.race_psilon_portrait
        RaceId.KLACKON -> R.drawable.race_klackon_portrait
        RaceId.SILICOID -> R.drawable.race_silicoid_portrait
        RaceId.DRACONIS -> R.drawable.race_draconis_portrait
        RaceId.ZEEDIAN -> R.drawable.race_zeedian_portrait
        RaceId.ORION_SYNDICATE -> R.drawable.race_orion_syndicate_portrait
        RaceId.SYLVARI -> R.drawable.race_sylvari_portrait
        RaceId.AETHERION -> R.drawable.race_aetherion_portrait
        RaceId.VESPERA -> R.drawable.race_vespera_portrait
        RaceId.SOLARIX -> R.drawable.race_solarix_portrait
        RaceId.MYKORRHIZA -> R.drawable.race_mykorrhiza_portrait
        RaceId.KAELOR -> R.drawable.race_kaelor_portrait
        RaceId.IGNIS -> R.drawable.race_ignis_portrait
        RaceId.CHRONOS_PRIME -> R.drawable.race_chronos_prime_portrait
        RaceId.AEGIS_BASTION -> R.drawable.race_aegis_bastion_portrait
        RaceId.FERRUM_SWARM -> R.drawable.race_ferrum_swarm_portrait
        RaceId.VALHALLA_ENGINES -> R.drawable.race_valhalla_engines_portrait
        RaceId.ARCHIVIST_ZERO -> R.drawable.race_archivist_zero_portrait
        RaceId.HELIOS_AUTOMATA -> R.drawable.race_helios_automata_portrait
        RaceId.NEXIS_CYBORG -> R.drawable.race_nexis_cyborg_portrait
        RaceId.VALKYRIA_ORDER -> R.drawable.race_valkyria_order_portrait
        RaceId.SYNAPSE_HIVE -> R.drawable.race_synapse_hive_portrait
        RaceId.TACHYON_CORSAIRS -> R.drawable.race_tachyon_corsairs_portrait
        RaceId.XENO_GRAFT -> R.drawable.race_xeno_graft_portrait
        RaceId.AURELIA_ARISTOCRACY -> R.drawable.race_aurelia_aristocracy_portrait
        RaceId.OBSIDIAN_WALKERS -> R.drawable.race_obsidian_walkers_portrait
        RaceId.INFERNO_LEGION -> R.drawable.race_inferno_legion_portrait
        RaceId.VOID_SYNDICATE -> R.drawable.race_void_syndicate_portrait
        RaceId.CONFLUX_HARMONY -> R.drawable.race_conflux_harmony_portrait
    // CUSTOM empires use category fallback portraits
    else -> when (category) {
        RaceCategory.BIOLOGICAL -> R.drawable.race_fallback_bio
        RaceCategory.MECHANICAL -> R.drawable.race_fallback_mech
        RaceCategory.SEMI_MECHANICAL -> R.drawable.race_fallback_semi
    }
}
