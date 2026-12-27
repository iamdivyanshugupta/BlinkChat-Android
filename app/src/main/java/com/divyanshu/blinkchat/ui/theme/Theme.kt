package com.divyanshu.blinkchat.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

val BgStart = Color(0xFF0F0C29)
val BgMid = Color(0xFF302B63)
val BgEnd = Color(0xFF24243E)

val PrimaryStart = Color(0xFF667EEA)
val PrimaryEnd = Color(0xFF764BA2)

val GlassSurface = Color(0x14FFFFFF)
val GlassBorder = Color(0x26FFFFFF)
val DarkBar = Color(0xCC141226)
val InputBg = Color(0x66000000)

val TextMain = Color(0xFFFFFFFF)
val TextMuted = Color(0xFFA0A0B8)
val OnlineGreen = Color(0xFF00B894)
val UnreadRed = Color(0xFFFF4757)
val ReadTickBlue = Color(0xFF4FC3F7)
val ErrorRed = Color(0xFFFF6B6B)
val HeartPink = Color(0xFFFF6B9D)

val BackgroundBrush = Brush.linearGradient(
    colors = listOf(BgStart, BgMid, BgEnd)
)

val PrimaryBrush = Brush.linearGradient(
    colors = listOf(PrimaryStart, PrimaryEnd)
)

private val BlinkChatColorScheme = darkColorScheme(
    primary = PrimaryStart,
    secondary = PrimaryEnd,
    background = BgStart,
    surface = BgEnd,
    onPrimary = Color.White,
    onSecondary = Color.White,
    onBackground = TextMain,
    onSurface = TextMain,
    error = ErrorRed
)

@Composable
fun BlinkChatTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = BlinkChatColorScheme,
        content = content
    )
}
