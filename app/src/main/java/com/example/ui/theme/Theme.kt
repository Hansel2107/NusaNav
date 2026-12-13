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
import com.example.data.NavThemePreference
import java.util.Calendar

@Immutable
data class NusaNavSemanticColors(
    val routePrimary: Color,
    val ecoAccent: Color,
    val compassGold: Color,
    val alertCoral: Color,
    val trafficSmooth: Color,
    val trafficModerate: Color,
    val trafficHeavy: Color,
    val aqiGood: Color,
    val aqiModerate: Color,
    val aqiUnhealthy: Color,
    val isDark: Boolean,
)

val LocalNusaNavColors = staticCompositionLocalOf {
    NusaNavSemanticColors(
        routePrimary = SkyRouteDark,
        ecoAccent = EmeraldNavDark,
        compassGold = AmberCompassDark,
        alertCoral = CoralAlertDark,
        trafficSmooth = TrafficSmooth,
        trafficModerate = TrafficModerate,
        trafficHeavy = TrafficHeavy,
        aqiGood = AqiGood,
        aqiModerate = AqiModerate,
        aqiUnhealthy = AqiUnhealthy,
        isDark = true,
    )
}

private val NusaDarkScheme = darkColorScheme(
    primary = EmeraldNavDark,
    onPrimary = Color(0xFF04221F),
    primaryContainer = EmeraldNavContainerDark,
    onPrimaryContainer = Color(0xFFA7F3D0),
    secondary = SkyRouteDark,
    onSecondary = Color(0xFF052030),
    secondaryContainer = Color(0xFF0E374F),
    onSecondaryContainer = Color(0xFFBAE6FD),
    tertiary = AmberCompassDark,
    onTertiary = Color(0xFF2B1C00),
    error = CoralAlertDark,
    background = MarineBackground,
    onBackground = MarineOnSurface,
    surface = MarineSurface,
    onSurface = MarineOnSurface,
    surfaceVariant = MarineSurfaceVariant,
    onSurfaceVariant = MarineOnSurfaceMuted,
    surfaceContainerLowest = MarineBackground,
    surfaceContainerLow = MarineSurface,
    surfaceContainer = MarineSurfaceVariant,
    surfaceContainerHigh = MarineSurfaceElevated,
    outline = MarineOutline,
    outlineVariant = Color(0xFF1F384A),
)

private val NusaLightScheme = lightColorScheme(
    primary = EmeraldNavLight,
    onPrimary = Color.White,
    primaryContainer = EmeraldNavContainerLight,
    onPrimaryContainer = Color(0xFF063A35),
    secondary = SkyRouteLight,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE0F2FE),
    onSecondaryContainer = Color(0xFF073652),
    tertiary = AmberCompassLight,
    onTertiary = Color.White,
    error = CoralAlertLight,
    background = DaylightBackground,
    onBackground = DaylightOnSurface,
    surface = DaylightSurface,
    onSurface = DaylightOnSurface,
    surfaceVariant = DaylightSurfaceVariant,
    onSurfaceVariant = DaylightOnSurfaceMuted,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = DaylightBackground,
    surfaceContainer = DaylightSurfaceVariant,
    surfaceContainerHigh = DaylightSurfaceElevated,
    outline = DaylightOutline,
    outlineVariant = Color(0xFFDCE4EA),
)

private val NusaShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

fun isNightDrivingHour(): Boolean {
    val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    return hour >= 18 || hour < 6
}

@Composable
fun NusaNavTheme(
    themePreference: NavThemePreference = NavThemePreference.OTOMATIS_MALAM,
    content: @Composable () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (themePreference) {
        NavThemePreference.OTOMATIS_MALAM -> systemDark || isNightDrivingHour()
        NavThemePreference.SISTEM -> systemDark
        NavThemePreference.GELAP -> true
        NavThemePreference.TERANG -> false
    }

    val colorScheme = if (useDark) NusaDarkScheme else NusaLightScheme
    val semantic = NusaNavSemanticColors(
        routePrimary = if (useDark) SkyRouteDark else SkyRouteLight,
        ecoAccent = if (useDark) EmeraldNavDark else EmeraldNavLight,
        compassGold = if (useDark) AmberCompassDark else AmberCompassLight,
        alertCoral = if (useDark) CoralAlertDark else CoralAlertLight,
        trafficSmooth = TrafficSmooth,
        trafficModerate = TrafficModerate,
        trafficHeavy = TrafficHeavy,
        aqiGood = AqiGood,
        aqiModerate = AqiModerate,
        aqiUnhealthy = AqiUnhealthy,
        isDark = useDark,
    )

    CompositionLocalProvider(LocalNusaNavColors provides semantic) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = NusaShapes,
            content = content,
        )
    }
}
