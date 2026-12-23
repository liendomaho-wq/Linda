package com.linda.assistant.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val MidnightBg = Color(0xFF081118)
val SurfaceCard = Color(0xFF101E28)
val SurfaceGlass = Color(0xCC101E28)
val EmeraldAccent = Color(0xFF2FE6C4)
val CyanAccent = Color(0xFF47D4FF)
val TextPrimary = Color(0xFFF1F7FA)
val TextSecondary = Color(0xFF9EB5C4)

private val LindaColors = darkColorScheme(
    primary = EmeraldAccent,
    secondary = CyanAccent,
    background = MidnightBg,
    surface = SurfaceCard,
    onPrimary = MidnightBg,
    onSecondary = MidnightBg,
    onBackground = TextPrimary,
    onSurface = TextPrimary
)

@Composable
fun LindaTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LindaColors,
        content = content
    )
}
