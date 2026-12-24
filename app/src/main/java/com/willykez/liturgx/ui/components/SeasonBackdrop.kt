package com.willykez.liturgx.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.willykez.liturgx.core.LiturgicalColor
import com.willykez.liturgx.ui.theme.seasonAccent

/** Very subtle atmospheric liturgical wash at the top of the canvas — restrained and calm. */
@Composable
fun SeasonBackdrop(color: LiturgicalColor, modifier: Modifier = Modifier) {
    val accent by animateColorAsState(seasonAccent(color), tween(550), label = "seasonWash")
    val base = MaterialTheme.colorScheme.background
    val isLight = base.luminance() > 0.5f
    val topWashAlpha = if (isLight) 0.08f else 0.14f

    Canvas(modifier = modifier.fillMaxSize()) {
        drawRect(base)
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(accent.copy(alpha = topWashAlpha), Color.Transparent),
                center = Offset(size.width * 0.5f, -size.height * 0.05f),
                radius = size.width * 0.95f,
            )
        )
    }
}
