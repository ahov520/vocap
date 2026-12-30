package com.vocap.android.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// —— 深色主题色板（仿不背单词深色界面）——
val Bg = Color(0xFF0B0C0F)
val BgSoft = Color(0xFF12141A)
val Card = Color(0xFF23262E)
val Card2 = Color(0xFF1C1F28)
val Sheet = Color(0xFF1D2230)
val Ink = Color(0xFFF2F4F7)
val InkSub = Color(0xFF8D95A3)
val Orange = Color(0xFFF5A623)
val RedAccent = Color(0xFFFF5A5F)
val GreenAccent = Color(0xFF3DDC97)
val Divider = Color(0xFF2B2F3A)
val DarkChip = Color(0xFF14161C)
val Glass = Color(0x26FFFFFF)

// —— 兼容旧命名 ——
val VocapGreen = Orange
val VocapGreenDark = Color(0xFFD98E12)
val VocapGreenSoft = Color(0x33F5A623)
val ErrorRed = RedAccent
val OrangeNum = Orange
val PageBg = Bg

private val DarkColors = darkColorScheme(
    primary = Orange,
    onPrimary = Color(0xFF1A1200),
    primaryContainer = VocapGreenSoft,
    onPrimaryContainer = Orange,
    secondary = Orange,
    secondaryContainer = VocapGreenSoft,
    onSecondaryContainer = Orange,
    background = Bg,
    onBackground = Ink,
    surface = Card2,
    onSurface = Ink,
    surfaceVariant = Card,
    onSurfaceVariant = InkSub,
    outline = Divider,
    outlineVariant = Divider,
    error = RedAccent,
)

@Composable
fun VocapTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = DarkColors, content = content)
}
