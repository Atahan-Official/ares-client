package com.ares.client.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object AresColors {
    val BackgroundMain = Color(0xFF080B09)
    val BackgroundCard = Color(0xFF101510)
    val NeonGreen = Color(0xFF39FF88)
    val SecondaryGreen = Color(0xFF16A85A)
    val TextPrimary = Color(0xFFFFFFFF)
    val TextMuted = Color(0xFF9AA89F)
    val Danger = Color(0xFFFF5252)
}

private val AresColorScheme = darkColorScheme(
    primary = AresColors.NeonGreen,
    onPrimary = Color(0xFF041008),
    secondary = AresColors.SecondaryGreen,
    onSecondary = Color.White,
    background = AresColors.BackgroundMain,
    onBackground = AresColors.TextPrimary,
    surface = AresColors.BackgroundCard,
    onSurface = AresColors.TextPrimary
)

private val AresTypography = Typography(
    headlineMedium = TextStyle(fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.sp),
    titleMedium = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.Bold),
    bodyMedium = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Normal),
    labelMedium = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
)

@Composable
fun AresTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AresColorScheme,
        typography = AresTypography,
        content = content
    )
}
