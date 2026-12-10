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
data class RetroColors(
    val chassisBackground: Color,
    val creamPanel: Color,
    val slateDeck: Color,
    val darkDeck: Color,
    val recessedBay: Color,
    val borderCharcoal: Color,
    val mutedText: Color,
    val primaryText: Color,
    val inverseText: Color,
    val accentOrange: Color,
    val accessibleOrange: Color,
    val steelTrack: Color,
    val success: Color,
    val warning: Color,
    val error: Color,
    val screwMetallic: Color,
    val shadowColor: Color,
)

private val LightRetroColors = RetroColors(
    chassisBackground = WarmIvory,
    creamPanel = CreamSurface,
    slateDeck = SlateBlue,
    darkDeck = DarkBlueGrey,
    recessedBay = DarkAccent,
    borderCharcoal = Charcoal,
    mutedText = DarkBlueGrey,
    primaryText = Charcoal,
    inverseText = WarmIvory,
    accentOrange = OrangeRed,
    accessibleOrange = LightPrimaryOrange,
    steelTrack = SteelGrey,
    success = SuccessTeal,
    warning = WarningAmber,
    error = ErrorCrimson,
    screwMetallic = SteelGrey,
    shadowColor = Charcoal,
)

private val DarkRetroColors = RetroColors(
    chassisBackground = DeepChassis,
    creamPanel = DarkAccent,
    slateDeck = DarkBlueGrey,
    darkDeck = Charcoal,
    recessedBay = DeepText,
    borderCharcoal = SteelGrey,
    mutedText = SteelGrey,
    primaryText = WarmIvory,
    inverseText = WarmIvory,
    accentOrange = OrangeRed,
    accessibleOrange = OrangeRed,
    steelTrack = SlateBlue,
    success = SuccessTeal,
    warning = WarningAmber,
    error = ErrorCrimson,
    screwMetallic = SlateBlue,
    shadowColor = DeepText,
)

val LocalRetroColors = staticCompositionLocalOf { LightRetroColors }

private val RetroLightColorScheme = lightColorScheme(
    primary = LightPrimaryOrange,
    onPrimary = WarmIvory,
    secondary = DarkBlueGrey,
    onSecondary = WarmIvory,
    tertiary = SlateBlue,
    onTertiary = Charcoal,
    background = WarmIvory,
    onBackground = Charcoal,
    surface = CreamSurface,
    onSurface = Charcoal,
    surfaceVariant = SteelGrey,
    onSurfaceVariant = DarkBlueGrey,
    outline = Charcoal,
    error = ErrorCrimson,
    onError = WarmIvory,
)

private val RetroDarkColorScheme = darkColorScheme(
    primary = OrangeRed,
    onPrimary = DeepText,
    secondary = SlateBlue,
    onSecondary = Charcoal,
    tertiary = DarkBlueGrey,
    onTertiary = WarmIvory,
    background = DeepChassis,
    onBackground = WarmIvory,
    surface = DarkAccent,
    onSurface = WarmIvory,
    surfaceVariant = DarkBlueGrey,
    onSurfaceVariant = SteelGrey,
    outline = SteelGrey,
    error = ErrorCrimson,
    onError = WarmIvory,
)

val RetroShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(8.dp),
    large = RoundedCornerShape(12.dp),
    extraLarge = RoundedCornerShape(16.dp),
)

@Composable
fun RetroPlayerTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val retroColors = if (darkTheme) DarkRetroColors else LightRetroColors
    val colorScheme = if (darkTheme) RetroDarkColorScheme else RetroLightColorScheme

    CompositionLocalProvider(LocalRetroColors provides retroColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = RetroTypography,
            shapes = RetroShapes,
            content = content,
        )
    }
}
