package com.raza.propfirm.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import android.provider.Settings
import com.raza.propfirm.ui.theme.RazaColors

/** True when the device asks for reduced motion (app setting or system animator scale). */
@Composable
fun motionAllowed(userPref: Boolean): Boolean {
    val context = LocalContext.current
    val scale = remember {
        runCatching {
            Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
        }.getOrDefault(1f)
    }
    return !userPref && scale > 0.05f
}

@Composable
fun Atmosphere(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val transition = rememberInfiniteTransition(label = "atmosphere")
    val drift by transition.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(22000, easing = LinearEasing), RepeatMode.Reverse),
        label = "drift",
    )
    Box(modifier = modifier.background(Brush.verticalGradient(
        listOf(RazaColors.ObsidianDeep, RazaColors.Obsidian, Color(0xFF070B14))
    ))) {
        Canvas(Modifier.fillMaxSize()) {
            // Soft electric haze top-left, gold haze bottom-right.
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(RazaColors.Electric.copy(alpha = 0.20f), Color.Transparent),
                    center = Offset(size.width * (0.15f + 0.05f * drift), size.height * 0.08f),
                    radius = size.width * 0.9f,
                ),
                radius = size.width * 0.9f,
                center = Offset(size.width * (0.15f + 0.05f * drift), size.height * 0.08f),
            )
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(RazaColors.Gold.copy(alpha = 0.10f), Color.Transparent),
                    center = Offset(size.width * 0.95f, size.height * (0.85f - 0.04f * drift)),
                    radius = size.width * 0.8f,
                ),
                radius = size.width * 0.8f,
                center = Offset(size.width * 0.95f, size.height * (0.85f - 0.04f * drift)),
            )
            // Fine perspective grid.
            val step = size.width / 9f
            val line = RazaColors.Electric.copy(alpha = 0.055f)
            var x = 0f
            while (x <= size.width) {
                drawLine(line, Offset(x, 0f), Offset(x + size.width * 0.12f, size.height), 1f)
                x += step
            }
            var y = 0f
            while (y <= size.height) {
                drawLine(line, Offset(0f, y), Offset(size.width, y), 1f)
                y += step * 1.4f
            }
            drawRect(
                brush = Brush.verticalGradient(
                    listOf(Color.Transparent, RazaColors.ObsidianDeep.copy(alpha = 0.85f))
                )
            )
        }
        content()
    }
}

@Composable
fun DividerLine(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        drawLine(
            brush = Brush.horizontalGradient(
                listOf(Color.Transparent, RazaColors.Line, Color.Transparent)
            ),
            start = Offset(0f, 0f), end = Offset(size.width, 0f), strokeWidth = 1f,
        )
    }
}

@Composable
fun RingGauge(progress: Float, color: Color, modifier: Modifier = Modifier, track: Color = RazaColors.Line) {
    Canvas(modifier) {
        val stroke = size.minDimension * 0.09f
        drawArc(color = track, startAngle = 0f, sweepAngle = 360f, useCenter = false,
            style = Stroke(width = stroke))
        drawArc(
            brush = Brush.sweepGradient(listOf(color, RazaColors.Cyan, color)),
            startAngle = -90f, sweepAngle = 360f * progress.coerceIn(0f, 1f), useCenter = false,
            style = Stroke(width = stroke, cap = androidx.compose.ui.graphics.StrokeCap.Round),
        )
    }
}
