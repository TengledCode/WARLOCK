package com.example.warlock.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 16.dp,
    borderWidth: Dp = 1.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val isDark = isSystemInDarkTheme()
    
    // Semitransparent glass colors
    val backgroundColor = if (isDark) {
        Color(0xFF131A26).copy(alpha = 0.75f)
    } else {
        Color(0xFFFFFFFF).copy(alpha = 0.85f)
    }

    val borderColor = if (isDark) {
        Color(0xFFFFFFFF).copy(alpha = 0.08f)
    } else {
        Color(0xFF000000).copy(alpha = 0.05f)
    }

    val shape = RoundedCornerShape(cornerRadius)

    Box(
        modifier = modifier
            .clip(shape)
            .background(backgroundColor)
            .border(
                border = BorderStroke(
                    borderWidth,
                    Brush.linearGradient(
                        colors = listOf(
                            borderColor,
                            borderColor.copy(alpha = borderColor.alpha * 0.5f)
                        )
                    )
                ),
                shape = shape
            )
            .padding(16.dp)
    ) {
        content()
    }
}

@Composable
fun WarlockBackground(
    content: @Composable () -> Unit
) {
    val isDark = isSystemInDarkTheme()

    val gradientBrush = if (isDark) {
        Brush.verticalGradient(
            colors = listOf(
                Color(0xFF080C14), // Very deep obsidian
                Color(0xFF0F1626), // Slate blue
                Color(0xFF080C14)
            )
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                Color(0xFFECEFF4), // Platinum
                Color(0xFFF3F5F9), // Soft white/gray
                Color(0xFFECEFF4)
            )
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(gradientBrush)
    ) {
        content()
    }
}
