package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.AccentPreset
import com.example.data.AppThemeMode

private fun buildLightScheme(accent: AccentPreset) = lightColorScheme(
    primary = Color(accent.lightPrimaryHex),
    onPrimary = Color.White,
    primaryContainer = Color(accent.accentHex).copy(alpha = 0.14f),
    onPrimaryContainer = Color(accent.lightPrimaryHex),
    secondary = Color(accent.accentHex),
    onSecondary = Color.White,
    secondaryContainer = SoftPebble,
    onSecondaryContainer = ObsidianInk,
    tertiary = SageAccent,
    onTertiary = Color.White,
    tertiaryContainer = SageSoft,
    onTertiaryContainer = ObsidianInk,
    background = AlabasterCanvas,
    onBackground = ObsidianInk,
    surface = PurePaper,
    onSurface = ObsidianInk,
    surfaceVariant = SoftPebble,
    onSurfaceVariant = SlateMuted,
    outline = WarmHairline,
    outlineVariant = Color(0xFFECEAE3),
    error = DangerCoral,
    onError = Color.White,
    errorContainer = DangerSoft,
    onErrorContainer = DangerCoral
)

private fun buildDarkScheme(accent: AccentPreset) = darkColorScheme(
    primary = Color(accent.darkPrimaryHex),
    onPrimary = NightCanvas,
    primaryContainer = NightContainer,
    onPrimaryContainer = BoneWhite,
    secondary = Color(accent.accentHex),
    onSecondary = Color.White,
    secondaryContainer = NightContainer,
    onSecondaryContainer = BoneWhite,
    tertiary = SageAccent,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFF1F332E),
    onTertiaryContainer = Color(0xFFCDE6DE),
    background = NightCanvas,
    onBackground = BoneWhite,
    surface = NightSurface,
    onSurface = BoneWhite,
    surfaceVariant = NightContainer,
    onSurfaceVariant = MistGray,
    outline = NightHairline,
    outlineVariant = Color(0xFF232630),
    error = Color(0xFFE57373),
    onError = NightCanvas,
    errorContainer = Color(0xFF3E1F1F),
    onErrorContainer = Color(0xFFFFCDD2)
)

val DaysToShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun DaysToTheme(
    themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    accentPreset: AccentPreset = AccentPreset.CHARCOAL,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
    }
    val colorScheme = if (isDark) buildDarkScheme(accentPreset) else buildLightScheme(accentPreset)

    MaterialTheme(
        colorScheme = colorScheme,
        typography = DaysToTypography,
        shapes = DaysToShapes,
        content = content
    )
}
