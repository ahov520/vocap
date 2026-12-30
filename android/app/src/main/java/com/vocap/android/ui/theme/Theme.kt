package com.vocap.android.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val VocapGreen = Color(0xFF12B886)
val VocapGreenDark = Color(0xFF0B8F68)
val VocapGreenSoft = Color(0xFFE6F7F0)
val Ink = Color(0xFF17191C)
val InkSub = Color(0xFF8B929C)
val PageBg = Color(0xFFF5F6F8)
val ErrorRed = Color(0xFFE5484D)
val OrangeNum = Color(0xFFE8833A)

private val LightColors = lightColorScheme(
    primary = VocapGreen,
    onPrimary = Color.White,
    primaryContainer = VocapGreenSoft,
    onPrimaryContainer = VocapGreenDark,
    secondary = VocapGreen,
    secondaryContainer = VocapGreenSoft,
    onSecondaryContainer = VocapGreenDark,
    background = PageBg,
    onBackground = Ink,
    surface = Color.White,
    onSurface = Ink,
    surfaceVariant = Color(0xFFF0F2F5),
    onSurfaceVariant = InkSub,
    outline = Color(0xFFDDE1E6),
    outlineVariant = Color(0xFFEBEEF1),
    error = ErrorRed,
)

@Composable
fun VocapTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = LightColors, content = content)
}
