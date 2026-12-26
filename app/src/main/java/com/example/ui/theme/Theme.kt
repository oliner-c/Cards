package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.model.DeckAccent
import com.example.data.model.ThemeMode

private val WashiLightColorScheme = lightColorScheme(
    primary = AizomeIndigo,
    onPrimary = Color(0xFFFFFDF8),
    primaryContainer = AizomeIndigoContainer,
    onPrimaryContainer = Color(0xFF142736),
    secondary = MossSage,
    onSecondary = Color(0xFFFFFDF8),
    secondaryContainer = MossSageContainer,
    onSecondaryContainer = Color(0xFF232E21),
    tertiary = YamabukiOchre,
    onTertiary = Color(0xFFFFFDF8),
    tertiaryContainer = YamabukiOchreContainer,
    onTertiaryContainer = Color(0xFF3E2607),
    background = WashiBackground,
    onBackground = SumiInk,
    surface = WashiSurface,
    onSurface = SumiInk,
    surfaceVariant = WashiSurfaceVariant,
    onSurfaceVariant = SepiaMuted,
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = WashiSurface,
    surfaceContainer = WashiSurfaceContainer,
    surfaceContainerHigh = WashiSurfaceVariant,
    surfaceContainerHighest = Color(0xFFE4DCCB),
    error = HankoVermilion,
    onError = Color(0xFFFFFDF8),
    errorContainer = HankoVermilionContainer,
    onErrorContainer = Color(0xFF4A1811),
    outline = WashiOutline,
    outlineVariant = WashiOutlineVariant
)

private val SumiDarkColorScheme = darkColorScheme(
    primary = MoonIndigo,
    onPrimary = Color(0xFF0E1F2E),
    primaryContainer = MoonIndigoContainer,
    onPrimaryContainer = Color(0xFFD6E6F4),
    secondary = JadeSage,
    onSecondary = Color(0xFF162114),
    secondaryContainer = JadeSageContainer,
    onSecondaryContainer = Color(0xFFD8E4D5),
    tertiary = WarmAmber,
    onTertiary = Color(0xFF2C1A04),
    tertiaryContainer = WarmAmberContainer,
    onTertiaryContainer = Color(0xFFF3DEC0),
    background = SumiBackground,
    onBackground = ParchmentInk,
    surface = SumiSurface,
    onSurface = ParchmentInk,
    surfaceVariant = SumiSurfaceVariant,
    onSurfaceVariant = AshMuted,
    surfaceContainerLowest = Color(0xFF0F0F0E),
    surfaceContainerLow = SumiSurface,
    surfaceContainer = SumiSurfaceContainer,
    surfaceContainerHigh = SumiSurfaceVariant,
    surfaceContainerHighest = Color(0xFF35322E),
    error = SoftVermilion,
    onError = Color(0xFF3A100A),
    errorContainer = SoftVermilionContainer,
    onErrorContainer = Color(0xFFF9D5CE),
    outline = SumiOutline,
    outlineVariant = SumiOutlineVariant
)

@Immutable
data class WabiSabiExtras(
    val isDark: Boolean,
    val ratingAgain: Color,
    val ratingAgainBg: Color,
    val ratingHard: Color,
    val ratingHardBg: Color,
    val ratingGood: Color,
    val ratingGoodBg: Color,
    val ratingEasy: Color,
    val ratingEasyBg: Color,
    val paperGrain: Color
) {
    fun accentColor(accent: DeckAccent): Color = when (accent) {
        DeckAccent.INDIGO -> if (isDark) MoonIndigo else AizomeIndigo
        DeckAccent.VERMILION -> if (isDark) SoftVermilion else HankoVermilion
        DeckAccent.MOSS -> if (isDark) JadeSage else MossSage
        DeckAccent.OCHRE -> if (isDark) WarmAmber else YamabukiOchre
    }

    fun accentBg(accent: DeckAccent): Color = when (accent) {
        DeckAccent.INDIGO -> if (isDark) MoonIndigoContainer else AizomeIndigoContainer
        DeckAccent.VERMILION -> if (isDark) SoftVermilionContainer else HankoVermilionContainer
        DeckAccent.MOSS -> if (isDark) JadeSageContainer else MossSageContainer
        DeckAccent.OCHRE -> if (isDark) WarmAmberContainer else YamabukiOchreContainer
    }
}

private val LightExtras = WabiSabiExtras(
    isDark = false,
    ratingAgain = HankoVermilion,
    ratingAgainBg = HankoVermilionContainer,
    ratingHard = YamabukiOchre,
    ratingHardBg = YamabukiOchreContainer,
    ratingGood = MossSage,
    ratingGoodBg = MossSageContainer,
    ratingEasy = AizomeIndigo,
    ratingEasyBg = AizomeIndigoContainer,
    paperGrain = Color(0x091E1D1B)
)

private val DarkExtras = WabiSabiExtras(
    isDark = true,
    ratingAgain = SoftVermilion,
    ratingAgainBg = SoftVermilionContainer,
    ratingHard = WarmAmber,
    ratingHardBg = WarmAmberContainer,
    ratingGood = JadeSage,
    ratingGoodBg = JadeSageContainer,
    ratingEasy = MoonIndigo,
    ratingEasyBg = MoonIndigoContainer,
    paperGrain = Color(0x09EFEAE0)
)

val LocalWabiExtras = staticCompositionLocalOf { LightExtras }

private val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun CardsTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val colors = if (useDark) SumiDarkColorScheme else WashiLightColorScheme
    val extras = if (useDark) DarkExtras else LightExtras

    CompositionLocalProvider(LocalWabiExtras provides extras) {
        MaterialTheme(
            colorScheme = colors,
            typography = AppTypography,
            shapes = AppShapes,
            content = content
        )
    }
}
