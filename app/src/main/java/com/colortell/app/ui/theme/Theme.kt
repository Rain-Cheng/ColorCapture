package com.colortell.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// 活力缤纷：暖奶油底 + 珊瑚主色 + 高饱和点缀
private val Cream = Color(0xFFFFFDF5)
private val InkBrown = Color(0xFF2B2118)
private val Coral = Color(0xFFFF8A5C)
private val SunYellow = Color(0xFFFFD166)
private val Mint = Color(0xFF06D6A0)
private val Sky = Color(0xFF118AB2)
private val Pink = Color(0xFFEF476F)

private val LightColors = lightColorScheme(
    primary = Coral,
    onPrimary = Color.White,
    secondary = Sky,
    tertiary = Mint,
    background = Cream,
    surface = Color(0xFFFFF7EC),
    surfaceVariant = Color(0xFFFFE8D6),
    onBackground = InkBrown,
    onSurface = InkBrown,
    error = Pink,
)

private val DarkColors = darkColorScheme(
    primary = Coral,
    onPrimary = Color(0xFF4A1E00),
    secondary = SunYellow,
    tertiary = Mint,
    background = Color(0xFF1A140E),
    surface = Color(0xFF241C13),
    surfaceVariant = Color(0xFF332818),
    onBackground = Color(0xFFF5EBDD),
    onSurface = Color(0xFFF5EBDD),
)

@Composable
fun ColorTellTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content,
    )
}
