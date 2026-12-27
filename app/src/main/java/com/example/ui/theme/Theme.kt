package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val SenCoreLightColorScheme = lightColorScheme(
    primary = TerracottaRosePrimary,
    onPrimary = Color.White,
    primaryContainer = BlushPetalContainer,
    onPrimaryContainer = DeepRosewoodOnContainer,
    secondary = SageLeafSecondary,
    onSecondary = Color.White,
    secondaryContainer = MistySageContainer,
    onSecondaryContainer = ForestMossOnContainer,
    tertiary = HoneyGoldTertiary,
    onTertiary = Color.White,
    tertiaryContainer = SoftChamomileContainer,
    onTertiaryContainer = DeepAmberOnContainer,
    background = WarmLinenBackground,
    onBackground = EspressoInk,
    surface = IvoryCreamSurface,
    onSurface = EspressoInk,
    surfaceVariant = SandMistSurfaceLow,
    onSurfaceVariant = MutedTaupe,
    surfaceContainerLowest = IvoryCreamSurface,
    surfaceContainerLow = SandMistSurfaceLow,
    surfaceContainer = SoftClaySurfaceContainer,
    surfaceContainerHigh = MutedPebbleSurfaceHigh,
    surfaceContainerHighest = MutedPebbleSurfaceHigh,
    outline = WarmOutline,
    outlineVariant = SoftHairline,
    error = SoftError,
    onError = Color.White,
    errorContainer = SoftErrorContainer,
    onErrorContainer = DeepRosewoodOnContainer
)

private val SenCoreDarkColorScheme = darkColorScheme(
    primary = NightTerracotta,
    onPrimary = Color(0xFF43160E),
    primaryContainer = NightTerracottaContainer,
    onPrimaryContainer = BlushPetalContainer,
    secondary = NightSage,
    onSecondary = Color(0xFF102A1D),
    secondaryContainer = NightSageContainer,
    onSecondaryContainer = MistySageContainer,
    tertiary = NightHoney,
    onTertiary = Color(0xFF3A2506),
    tertiaryContainer = NightHoneyContainer,
    onTertiaryContainer = SoftChamomileContainer,
    background = NightLinenBackground,
    onBackground = NightInk,
    surface = NightSurface,
    onSurface = NightInk,
    surfaceVariant = NightSurfaceLow,
    onSurfaceVariant = NightMuted,
    surfaceContainerLowest = NightLinenBackground,
    surfaceContainerLow = NightSurfaceLow,
    surfaceContainer = NightSurfaceContainer,
    surfaceContainerHigh = NightSurfaceHigh,
    surfaceContainerHighest = NightSurfaceHigh,
    outline = NightOutline,
    outlineVariant = NightHairline
)

val SenCoreShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun SenCoreTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) SenCoreDarkColorScheme else SenCoreLightColorScheme
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = !darkTheme
            insetsController.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = SenCoreTypography,
        shapes = SenCoreShapes,
        content = content
    )
}
