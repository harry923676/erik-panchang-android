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

@Immutable
data class PanchangSemanticColors(
    val auspicious: Color,
    val auspiciousContainer: Color,
    val onAuspiciousContainer: Color,
    val inauspicious: Color,
    val inauspiciousContainer: Color,
    val onInauspiciousContainer: Color,
    val goldAccent: Color,
    val goldContainer: Color
)

private val LightSemanticColors = PanchangSemanticColors(
    auspicious = SacredSage,
    auspiciousContainer = SageContainer,
    onAuspiciousContainer = OnSageContainer,
    inauspicious = ClayCrimson,
    inauspiciousContainer = ClayCrimsonContainer,
    onInauspiciousContainer = OnClayCrimsonContainer,
    goldAccent = BurnishedOchre,
    goldContainer = OchreContainer
)

private val DarkSemanticColors = PanchangSemanticColors(
    auspicious = SoftSageDark,
    auspiciousContainer = DarkSageContainer,
    onAuspiciousContainer = OnDarkSageContainer,
    inauspicious = SoftCrimsonDark,
    inauspiciousContainer = DarkCrimsonContainer,
    onInauspiciousContainer = OnDarkCrimsonContainer,
    goldAccent = BrassGold,
    goldContainer = DarkOchreContainer
)

val LocalPanchangColors = staticCompositionLocalOf { LightSemanticColors }

private val LightColorScheme = lightColorScheme(
    primary = TerracottaPrimary,
    onPrimary = OnTerracotta,
    primaryContainer = TerracottaContainer,
    onPrimaryContainer = OnTerracottaContainer,
    secondary = BurnishedOchre,
    onSecondary = OnOchre,
    secondaryContainer = OchreContainer,
    onSecondaryContainer = OnOchreContainer,
    tertiary = SacredSage,
    onTertiary = OnSage,
    tertiaryContainer = SageContainer,
    onTertiaryContainer = OnSageContainer,
    error = ClayCrimson,
    onError = OnClayCrimson,
    errorContainer = ClayCrimsonContainer,
    onErrorContainer = OnClayCrimsonContainer,
    background = CreamBackground,
    onBackground = CharcoalUmber,
    surface = CreamBackground,
    onSurface = CharcoalUmber,
    surfaceVariant = LinenSurface,
    onSurfaceVariant = MutedUmber,
    surfaceContainerLowest = PureIvory,
    surfaceContainerLow = LinenSurface,
    surfaceContainer = WarmSandSurface,
    surfaceContainerHigh = WarmPaperHigh,
    outline = WarmTaupeOutline,
    outlineVariant = HairlineBorder
)

private val DarkColorScheme = darkColorScheme(
    primary = LuminousTerracotta,
    onPrimary = OnLuminousTerracotta,
    primaryContainer = DarkTerracottaContainer,
    onPrimaryContainer = OnDarkTerracottaContainer,
    secondary = BrassGold,
    onSecondary = OnBrassGold,
    secondaryContainer = DarkOchreContainer,
    onSecondaryContainer = OnDarkOchreContainer,
    tertiary = SoftSageDark,
    onTertiary = Color(0xFF0A2416),
    tertiaryContainer = DarkSageContainer,
    onTertiaryContainer = OnDarkSageContainer,
    error = SoftCrimsonDark,
    onError = Color(0xFF420D08),
    errorContainer = DarkCrimsonContainer,
    onErrorContainer = OnDarkCrimsonContainer,
    background = EspressoBackground,
    onBackground = SoftIvory,
    surface = EspressoBackground,
    onSurface = SoftIvory,
    surfaceVariant = RoastedUmberSurface,
    onSurfaceVariant = WarmAsh,
    surfaceContainerLowest = Color(0xFF120E0C),
    surfaceContainerLow = RoastedUmberSurface,
    surfaceContainer = DeepClaySurface,
    surfaceContainerHigh = DarkSandHigh,
    outline = DarkOutline,
    outlineVariant = DarkHairline
)

val ErikShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun ErikPanchangTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val semanticColors = if (darkTheme) DarkSemanticColors else LightSemanticColors

    CompositionLocalProvider(LocalPanchangColors provides semanticColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = ErikShapes,
            content = content
        )
    }
}
