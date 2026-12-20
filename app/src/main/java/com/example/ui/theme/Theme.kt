package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

private val LightColors = lightColorScheme(
    primary = SafarEmerald,
    onPrimary = Color.White,
    primaryContainer = SafarEmeraldTint,
    onPrimaryContainer = SafarEmerald,
    secondary = SafarEmeraldVibrant,
    onSecondary = Color.White,
    secondaryContainer = SafarLimeSoft,
    onSecondaryContainer = SafarLimeInk,
    tertiary = SafarAmber,
    onTertiary = Color.White,
    tertiaryContainer = SafarAmberSoft,
    onTertiaryContainer = SafarGold,
    background = MistBackground,
    onBackground = InkPrimary,
    surface = PureSurface,
    onSurface = InkPrimary,
    surfaceVariant = SoftSurfaceVariant,
    onSurfaceVariant = InkSecondary,
    outline = OutlineSubtle,
    outlineVariant = SoftSurfaceVariant,
    error = SafarRed,
    onError = Color.White,
    errorContainer = SafarRedSoft,
    onErrorContainer = SafarRed
)

private val DarkColors = darkColorScheme(
    primary = SafarLime,
    onPrimary = SafarLimeInk,
    primaryContainer = SafarEmerald,
    onPrimaryContainer = SafarLimeSoft,
    secondary = SafarEmeraldVibrant,
    onSecondary = Color.White,
    secondaryContainer = DarkSurfaceVariant,
    onSecondaryContainer = SafarEmeraldMint,
    tertiary = SafarGoldBright,
    onTertiary = SafarLimeInk,
    tertiaryContainer = Color(0xFF452C08),
    onTertiaryContainer = SafarAmberSoft,
    background = DarkBackground,
    onBackground = DarkInkPrimary,
    surface = DarkSurface,
    onSurface = DarkInkPrimary,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkInkSecondary,
    outline = DarkOutline,
    outlineVariant = DarkSurfaceVariant,
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
    errorContainer = Color(0xFF7F1D1D),
    onErrorContainer = SafarRedSoft
)

val SafarShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun SafarPKTheme(
    isUrdu: Boolean = false,
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColors else LightColors
    val layoutDirection = if (isUrdu) LayoutDirection.Rtl else LayoutDirection.Ltr
    CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = safarTypography(isUrdu),
            shapes = SafarShapes,
            content = content
        )
    }
}
