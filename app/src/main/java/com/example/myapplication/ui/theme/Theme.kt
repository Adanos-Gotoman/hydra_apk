package com.example.myapplication.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Immutable
data class TacticalColors(
    val darkCanvas: Color = TacticalDarkCanvas,
    val viewportBackground: Color = TacticalViewportBackground,
    val panelBackground: Color = TacticalPanelBackground,
    val panelBackgroundDark: Color = TacticalPanelBackgroundDark,
    val redNeonPrimary: Color = RedNeonPrimary,
    val redNeonSecondary: Color = RedNeonSecondary,
    val redNeonBorder: Color = TacticalBorderRed,
    val redNeonGlow: Color = RedNeonGlow,
    val gridLine: Color = TacticalGridLine,
    val textPrimary: Color = TacticalTextPrimary,
    val textSecondary: Color = TacticalTextSecondary,
    val textMuted: Color = TacticalTextMuted
)

val LocalTacticalColors = staticCompositionLocalOf { TacticalColors() }

object TacticalTheme {
    val colors: TacticalColors
        @Composable
        get() = LocalTacticalColors.current
}

private val DarkTacticalColorScheme = darkColorScheme(
    primary = RedNeonPrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0x33FF2A2A),
    onPrimaryContainer = Color(0xFFFF8888),
    secondary = RedNeonSecondary,
    onSecondary = Color.White,
    secondaryContainer = Color(0x33E53935),
    onSecondaryContainer = Color(0xFFFF9E9E),
    tertiary = RedDarkAccent,
    onTertiary = Color.White,
    background = TacticalDarkCanvas,
    onBackground = TacticalTextPrimary,
    surface = TacticalSurface,
    onSurface = TacticalTextPrimary,
    surfaceVariant = TacticalSurfaceVariant,
    onSurfaceVariant = TacticalTextSecondary,
    outline = TacticalBorderRed,
    outlineVariant = TacticalBorderDark
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val tacticalColors = TacticalColors()

    CompositionLocalProvider(
        LocalTacticalColors provides tacticalColors
    ) {
        MaterialTheme(
            colorScheme = DarkTacticalColorScheme,
            typography = Typography,
            content = content
        )
    }
}

/**
 * Modifier helper to easily create tactical translucent dark panels with red neon border styles.
 */
fun Modifier.tacticalPanel(
    backgroundColor: Color = TacticalPanelBackground,
    borderColor: Color = TacticalBorderRed,
    borderWidth: Dp = 1.dp,
    shape: Shape = RoundedCornerShape(8.dp)
): Modifier = this
    .clip(shape)
    .background(backgroundColor)
    .border(borderWidth, borderColor, shape)
