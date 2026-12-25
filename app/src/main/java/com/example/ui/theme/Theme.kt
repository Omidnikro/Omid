package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

private val ColorOverlaySubtle = SurfaceBorder.copy(alpha = 0.55f)

private val ArenaDarkColorScheme = darkColorScheme(
    primary = ArenaEmerald,
    onPrimary = ObsidianBg,
    primaryContainer = ArenaEmeraldDim,
    onPrimaryContainer = ArenaEmerald,
    secondary = RoyalGold,
    onSecondary = ObsidianBg,
    secondaryContainer = RoyalGoldDim,
    onSecondaryContainer = RoyalGold,
    tertiary = ElectricCyan,
    onTertiary = ObsidianBg,
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = SurfaceDark,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceElevated,
    onSurfaceVariant = TextSecondary,
    outline = SurfaceBorder,
    outlineVariant = ColorOverlaySubtle,
    error = DangerCoral,
    onError = ObsidianBg,
    errorContainer = DangerCoralDim,
    onErrorContainer = DangerCoral,
)

val ArenaShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun ArenaGuardTheme(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(
            colorScheme = ArenaDarkColorScheme,
            typography = ArenaTypography,
            shapes = ArenaShapes,
            content = content,
        )
    }
}
