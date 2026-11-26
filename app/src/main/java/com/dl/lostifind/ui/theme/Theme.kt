package com.dl.lostifind.ui.theme

import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

private val LostiColorScheme = lightColorScheme(
    primary          = Green700,
    onPrimary        = White,
    primaryContainer = Green100,
    onPrimaryContainer = Green900,
    secondary        = Amber700,
    onSecondary      = White,
    secondaryContainer = Amber100,
    background       = Color(0xFFF5FAF7),
    surface          = White,
    onSurface        = Gray900,
    surfaceVariant   = Gray100,
    onSurfaceVariant = Gray500,
    error            = Coral600,
    onError          = White,
    errorContainer   = Coral100,
    outline          = Gray300
)

val AppTypography = Typography(
    headlineLarge = TextStyle(fontWeight = FontWeight.Bold,   fontSize = 24.sp, color = Gray900),
    headlineMedium= TextStyle(fontWeight = FontWeight.Bold,   fontSize = 20.sp, color = Gray900),
    headlineSmall = TextStyle(fontWeight = FontWeight.SemiBold,fontSize= 17.sp, color = Gray900),
    titleLarge    = TextStyle(fontWeight = FontWeight.SemiBold,fontSize= 16.sp, color = Gray900),
    titleMedium   = TextStyle(fontWeight = FontWeight.Medium, fontSize = 14.sp, color = Gray900),
    bodyLarge     = TextStyle(fontWeight = FontWeight.Normal, fontSize = 14.sp, color = Gray700),
    bodyMedium    = TextStyle(fontWeight = FontWeight.Normal, fontSize = 13.sp, color = Gray700),
    bodySmall     = TextStyle(fontWeight = FontWeight.Normal, fontSize = 11.sp, color = Gray500),
    labelSmall    = TextStyle(fontWeight = FontWeight.Medium, fontSize = 10.sp, color = Gray500)
)

@Composable
fun DLLostiTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LostiColorScheme,
        typography  = AppTypography,
        content     = content
    )
}
