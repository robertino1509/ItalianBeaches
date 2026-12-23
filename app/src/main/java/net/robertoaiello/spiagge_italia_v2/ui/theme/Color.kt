package net.robertoaiello.spiagge_italia_v2.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// Light Mode — Mare Mediterraneo al sole
val OceanPrimaryLight = Color(0xFF006D9C)
val OnOceanPrimaryLight = Color(0xFFFFFFFF)
val OceanPrimaryContainerLight = Color(0xFFBFE9FF)
val OnOceanPrimaryContainerLight = Color(0xFF002438)

val SeafoamSecondaryLight = Color(0xFF00838F)
val OnSeafoamSecondaryLight = Color(0xFFFFFFFF)
val SeafoamSecondaryContainerLight = Color(0xFFB2EBF2)
val OnSeafoamSecondaryContainerLight = Color(0xFF00262A)

val SandTertiaryLight = Color(0xFFC77726)
val OnSandTertiaryLight = Color(0xFFFFFFFF)
val SandTertiaryContainerLight = Color(0xFFFFE8CC)
val OnSandTertiaryContainerLight = Color(0xFF3A1E00)

val BackgroundLight = Color(0xFFEAF6FC)
val SurfaceLight = Color(0xFFEAF6FC)
val SurfaceContainerLowestLight = Color(0xFFFFFFFF)
val SurfaceContainerLowLight = Color(0xFFF3FAFE)
val SurfaceContainerLight = Color(0xFFDEF0FA)
val SurfaceContainerHighLight = Color(0xFFD1EAF7)
val SurfaceVariantLight = Color(0xFFC8E4F2)
val OnSurfaceLight = Color(0xFF0B2230)
val OnSurfaceVariantLight = Color(0xFF345466)
val OutlineLight = Color(0xFF7FA8BF)

// Dark Mode — Mare Notturno
val OceanPrimaryDark = Color(0xFF4DD0E1)
val OnOceanPrimaryDark = Color(0xFF00363D)
val OceanPrimaryContainerDark = Color(0xFF004F5E)
val OnOceanPrimaryContainerDark = Color(0xFFB2F0FA)

val SeafoamSecondaryDark = Color(0xFF80DEEA)
val OnSeafoamSecondaryDark = Color(0xFF00363B)
val SeafoamSecondaryContainerDark = Color(0xFF004D57)
val OnSeafoamSecondaryContainerDark = Color(0xFFB8F3FA)

val SandTertiaryDark = Color(0xFFFFB74D)
val OnSandTertiaryDark = Color(0xFF452500)
val SandTertiaryContainerDark = Color(0xFF633900)
val OnSandTertiaryContainerDark = Color(0xFFFFE0B2)

val BackgroundDark = Color(0xFF071722)
val SurfaceDark = Color(0xFF071722)
val SurfaceContainerLowestDark = Color(0xFF041018)
val SurfaceContainerLowDark = Color(0xFF0B202E)
val SurfaceContainerDark = Color(0xFF102A3B)
val SurfaceContainerHighDark = Color(0xFF153448)
val SurfaceVariantDark = Color(0xFF1C3F56)
val OnSurfaceDark = Color(0xFFDDF1FA)
val OnSurfaceVariantDark = Color(0xFF9AC2D6)
val OutlineDark = Color(0xFF4A7389)

// Accent & Gradient Colors
val DeepSeaStartLight = Color(0xFF004E7C)
val TurquoiseEndLight = Color(0xFF0097A7)

val DeepSeaStartDark = Color(0xFF062A40)
val TurquoiseEndDark = Color(0xFF005B6E)

val FavoriteCoral = Color(0xFFE53935)
val SunGold = Color(0xFFFFB300)

// Beach & Sea Type Filter Accents (WCAG AA >= 4.5:1 with white text)
val FilterAllOcean = Color(0xFF00668B)
val FilterBeachSand = Color(0xFFA86F16)
val FilterCoveTurquoise = Color(0xFF007985)
val FilterCliffSlate = Color(0xFF385E72)
val FilterFreeSeafoam = Color(0xFF1B7A6E)
val FilterManagedCoral = Color(0xFFB84E32)
val FilterRatedSun = Color(0xFF9E6B00)

fun seaHeaderBrush(darkTheme: Boolean): Brush =
    Brush.horizontalGradient(
        colors = if (darkTheme) {
            listOf(DeepSeaStartDark, TurquoiseEndDark)
        } else {
            listOf(DeepSeaStartLight, TurquoiseEndLight)
        },
    )

fun seaWeatherBrush(darkTheme: Boolean): Brush =
    Brush.linearGradient(
        colors = if (darkTheme) {
            listOf(Color(0xFF09314A), Color(0xFF006073))
        } else {
            listOf(Color(0xFF006D9C), Color(0xFF00ACC1))
        },
    )
