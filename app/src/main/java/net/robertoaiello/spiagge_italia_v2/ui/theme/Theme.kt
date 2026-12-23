package net.robertoaiello.spiagge_italia_v2.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val LightColorScheme = lightColorScheme(
    primary = OceanPrimaryLight,
    onPrimary = OnOceanPrimaryLight,
    primaryContainer = OceanPrimaryContainerLight,
    onPrimaryContainer = OnOceanPrimaryContainerLight,
    secondary = SeafoamSecondaryLight,
    onSecondary = OnSeafoamSecondaryLight,
    secondaryContainer = SeafoamSecondaryContainerLight,
    onSecondaryContainer = OnSeafoamSecondaryContainerLight,
    tertiary = SandTertiaryLight,
    onTertiary = OnSandTertiaryLight,
    tertiaryContainer = SandTertiaryContainerLight,
    onTertiaryContainer = OnSandTertiaryContainerLight,
    background = BackgroundLight,
    surface = SurfaceLight,
    surfaceContainerLowest = SurfaceContainerLowestLight,
    surfaceContainerLow = SurfaceContainerLowLight,
    surfaceContainer = SurfaceContainerLight,
    surfaceContainerHigh = SurfaceContainerHighLight,
    surfaceVariant = SurfaceVariantLight,
    onSurface = OnSurfaceLight,
    onSurfaceVariant = OnSurfaceVariantLight,
    outline = OutlineLight,
)

private val DarkColorScheme = darkColorScheme(
    primary = OceanPrimaryDark,
    onPrimary = OnOceanPrimaryDark,
    primaryContainer = OceanPrimaryContainerDark,
    onPrimaryContainer = OnOceanPrimaryContainerDark,
    secondary = SeafoamSecondaryDark,
    onSecondary = OnSeafoamSecondaryDark,
    secondaryContainer = SeafoamSecondaryContainerDark,
    onSecondaryContainer = OnSeafoamSecondaryContainerDark,
    tertiary = SandTertiaryDark,
    onTertiary = OnSandTertiaryDark,
    tertiaryContainer = SandTertiaryContainerDark,
    onTertiaryContainer = OnSandTertiaryContainerDark,
    background = BackgroundDark,
    surface = SurfaceDark,
    surfaceContainerLowest = SurfaceContainerLowestDark,
    surfaceContainerLow = SurfaceContainerLowDark,
    surfaceContainer = SurfaceContainerDark,
    surfaceContainerHigh = SurfaceContainerHighDark,
    surfaceVariant = SurfaceVariantDark,
    onSurface = OnSurfaceDark,
    onSurfaceVariant = OnSurfaceVariantDark,
    outline = OutlineDark,
)

@Composable
fun SpiaggeItaliaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = SpiaggeTypography,
        content = content,
    )
}
