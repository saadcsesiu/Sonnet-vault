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

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark"),
}

@Immutable
data class VaultExtendedColors(
    val glassSurface: Color,
    val glassBorder: Color,
    val hairlineDivider: Color,
    val mutedLabel: Color,
    val verifiedAccent: Color,
    val verifiedContainer: Color,
    val heroStart: Color,
    val heroEnd: Color,
    val heroText: Color,
    val heroSubtext: Color,
)

val LocalVaultColors = staticCompositionLocalOf {
    VaultExtendedColors(
        glassSurface = CreamHighlight.copy(alpha = 0.72f),
        glassBorder = LightOutline.copy(alpha = 0.8f),
        hairlineDivider = LightOutline,
        mutedLabel = WarmStoneDark,
        verifiedAccent = VerifiedSage,
        verifiedContainer = VerifiedSageContainerLight,
        heroStart = BurgundyPrimary,
        heroEnd = BurgundySecondary,
        heroText = CreamHighlight,
        heroSubtext = CreamWhite,
    )
}

private val LightColorScheme = lightColorScheme(
    primary = BurgundyPrimary,
    onPrimary = CreamHighlight,
    primaryContainer = CreamSurfaceVariant,
    onPrimaryContainer = BurgundyPrimary,
    secondary = BurgundySecondary,
    onSecondary = CreamHighlight,
    secondaryContainer = CreamSurface,
    onSecondaryContainer = BurgundySecondary,
    tertiary = WarmStone,
    onTertiary = CreamHighlight,
    tertiaryContainer = CreamSurfaceVariant,
    onTertiaryContainer = InkCharcoal,
    background = CreamCanvas,
    onBackground = InkCharcoal,
    surface = CreamCanvas,
    onSurface = InkCharcoal,
    surfaceVariant = CreamSurface,
    onSurfaceVariant = InkMuted,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = CreamHighlight,
    surfaceContainer = CreamSurface,
    surfaceContainerHigh = CreamSurfaceVariant,
    surfaceContainerHighest = Color(0xFFE3D5C6),
    outline = LightOutline,
    outlineVariant = LightOutline.copy(alpha = 0.6f),
    error = DestructiveCrimson,
    onError = Color.White,
    errorContainer = DestructiveContainerLight,
    onErrorContainer = DestructiveCrimson,
)

private val DarkColorScheme = darkColorScheme(
    primary = CreamWhite,
    onPrimary = BurgundyDeep,
    primaryContainer = BurgundySecondary,
    onPrimaryContainer = CreamHighlight,
    secondary = CreamWhite.copy(alpha = 0.88f),
    onSecondary = BurgundyDeep,
    secondaryContainer = BurgundyDarkElevated,
    onSecondaryContainer = CreamWhite,
    tertiary = WarmStone,
    onTertiary = BurgundyDarkBackground,
    tertiaryContainer = BurgundyDarkElevated,
    onTertiaryContainer = CreamWhite,
    background = BurgundyDarkBackground,
    onBackground = CreamHighlight,
    surface = BurgundyDarkSurface,
    onSurface = CreamHighlight,
    surfaceVariant = BurgundyDarkElevated,
    onSurfaceVariant = WarmStone,
    surfaceContainerLowest = BurgundyDarkBackground,
    surfaceContainerLow = BurgundyDarkSurface,
    surfaceContainer = BurgundyDarkElevated,
    surfaceContainerHigh = Color(0xFF331622),
    surfaceContainerHighest = Color(0xFF3E1C2A),
    outline = DarkOutline,
    outlineVariant = DarkOutline.copy(alpha = 0.65f),
    error = DestructiveCrimsonDark,
    onError = BurgundyDarkBackground,
    errorContainer = DestructiveContainerDark,
    onErrorContainer = DestructiveCrimsonDark,
)

private val SonnetShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp),
)

@Composable
fun SonnetVaultTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit,
) {
    val isDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val colorScheme = if (isDark) DarkColorScheme else LightColorScheme

    val extendedColors = if (isDark) {
        VaultExtendedColors(
            glassSurface = BurgundyDarkElevated.copy(alpha = 0.78f),
            glassBorder = CreamWhite.copy(alpha = 0.14f),
            hairlineDivider = DarkOutline,
            mutedLabel = WarmStone,
            verifiedAccent = VerifiedSageDark,
            verifiedContainer = VerifiedSageContainerDark,
            heroStart = BurgundySecondary,
            heroEnd = BurgundyDeep,
            heroText = CreamHighlight,
            heroSubtext = CreamWhite,
        )
    } else {
        VaultExtendedColors(
            glassSurface = Color.White.copy(alpha = 0.76f),
            glassBorder = Color.White.copy(alpha = 0.85f),
            hairlineDivider = LightOutline,
            mutedLabel = WarmStoneDark,
            verifiedAccent = VerifiedSage,
            verifiedContainer = VerifiedSageContainerLight,
            heroStart = BurgundyPrimary,
            heroEnd = BurgundySecondary,
            heroText = CreamHighlight,
            heroSubtext = CreamWhite,
        )
    }

    CompositionLocalProvider(LocalVaultColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = SonnetTypography,
            shapes = SonnetShapes,
            content = content,
        )
    }
}
