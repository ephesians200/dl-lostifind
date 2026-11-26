package com.dl.lostifind.ui.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dl.lostifind.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun SplashScreen(onFinished: () -> Unit) {

    val scale = remember { Animatable(0.6f) }
    val alpha = remember { Animatable(0f)   }

    LaunchedEffect(Unit) {
        // Animate in
        launch {
            scale.animateTo(1f, animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness    = Spring.StiffnessMedium
            ))
        }
        launch {
            alpha.animateTo(1f, animationSpec = tween(600))
        }
        delay(2200)
        // Fade out
        alpha.animateTo(0f, animationSpec = tween(400))
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(Green900, Green700))
            )
            .alpha(alpha.value),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.scale(scale.value)
        ) {
            // Logo
            Text(
                buildAnnotatedString {
                    withStyle(SpanStyle(color = White, fontWeight = FontWeight.ExtraBold)) {
                        append("Losti")
                    }
                    withStyle(SpanStyle(color = Amber700, fontWeight = FontWeight.ExtraBold)) {
                        append("Find")
                    }
                },
                fontSize = 48.sp
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "DL · Lost & Found Everywhere",
                fontSize   = 14.sp,
                color      = White.copy(alpha = 0.75f),
                fontWeight = FontWeight.Medium
            )
            Spacer(Modifier.height(48.dp))
            Text(
                "Data Link Institute of Business & Technology",
                fontSize = 11.sp,
                color    = White.copy(alpha = 0.5f)
            )
        }
    }
}
