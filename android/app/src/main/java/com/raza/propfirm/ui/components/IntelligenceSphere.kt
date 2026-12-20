package com.raza.propfirm.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.raza.propfirm.ui.theme.RazaColors
import kotlin.math.cos
import kotlin.math.sin

enum class SphereMode { IDLE, MONITORING, ALERT, COMPLETE }

/**
 * The central monitoring sphere. Drawn with the Compose canvas (no GL context),
 * so it stays smooth on mid-range phones and can be frozen for reduced motion.
 */
@Composable
fun IntelligenceSphere(
    mode: SphereMode,
    animate: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 220.dp,
) {
    val transition = rememberInfiniteTransition(label = "sphere")
    val spin by transition.animateFloat(
        0f, 360f,
        infiniteRepeatable(tween(if (mode == SphereMode.MONITORING) 5200 else 16000, easing = LinearEasing)),
        label = "spin",
    )
    val pulse by transition.animateFloat(
        0.94f, 1.04f,
        infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Reverse),
        label = "pulse",
    )
    val scan by transition.animateFloat(
        0f, 1f,
        infiniteRepeatable(tween(3200, easing = LinearEasing), RepeatMode.Restart),
        label = "scan",
    )

    val accent = when (mode) {
        SphereMode.ALERT -> RazaColors.Red
        SphereMode.COMPLETE -> RazaColors.Green
        SphereMode.MONITORING -> RazaColors.Cyan
        SphereMode.IDLE -> RazaColors.Electric
    }
    val rotation = if (animate) spin else 24f
    val scalePulse = if (animate) pulse else 1f
    val scanPos = if (animate) scan else 0.5f

    Canvas(modifier.size(size)) {
        val c = center
        val r = this.size.minDimension / 2f

        // Outer aura
        drawCircle(
            brush = Brush.radialGradient(
                listOf(accent.copy(alpha = 0.35f), Color.Transparent),
                center = c, radius = r,
            ),
            radius = r, center = c,
        )

        // Orbit rings with metallic gradient
        rotate(rotation) {
            drawArc(
                brush = Brush.sweepGradient(
                    listOf(accent, Color.Transparent, RazaColors.Gold.copy(alpha = 0.85f), Color.Transparent, accent)
                ),
                startAngle = 0f, sweepAngle = 360f, useCenter = false,
                topLeft = Offset(c.x - r * 0.94f, c.y - r * 0.94f),
                size = Size(r * 1.88f, r * 1.88f),
                style = Stroke(width = 2.2f, cap = StrokeCap.Round),
            )
        }
        rotate(-rotation * 1.6f) {
            drawArc(
                color = accent.copy(alpha = 0.40f),
                startAngle = 90f, sweepAngle = 250f, useCenter = false,
                topLeft = Offset(c.x - r * 0.80f, c.y - r * 0.80f),
                size = Size(r * 1.60f, r * 1.60f),
                style = Stroke(
                    width = 1.4f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 12f), 0f),
                ),
            )
        }
        rotate(rotation * 0.6f) {
            drawArc(
                brush = Brush.sweepGradient(listOf(RazaColors.Gold.copy(alpha = 0.7f), Color.Transparent)),
                startAngle = 200f, sweepAngle = 120f, useCenter = false,
                topLeft = Offset(c.x - r * 0.66f, c.y - r * 0.66f),
                size = Size(r * 1.32f, r * 1.32f),
                style = Stroke(width = 3.5f, cap = StrokeCap.Round),
            )
        }

        // Sphere body
        val bodyR = r * 0.56f * scalePulse
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFF2A5DB0), Color(0xFF10224A), Color(0xFF05080F)),
                center = Offset(c.x - bodyR * 0.35f, c.y - bodyR * 0.42f),
                radius = bodyR * 1.5f,
            ),
            radius = bodyR, center = c,
        )

        // Latitudes / longitudes for 3D depth
        for (i in 1..4) {
            val t = i / 5f
            rotate(rotation * 0.4f) {
                drawOval(
                    color = accent.copy(alpha = 0.16f),
                    topLeft = Offset(c.x - bodyR * 0.95f, c.y - bodyR * (0.95f - t * 1.6f)),
                    size = Size(bodyR * 1.9f, bodyR * 0.45f),
                    style = Stroke(width = 1f),
                )
            }
        }
        for (i in -2..2) {
            val x = c.x + i * bodyR * 0.34f
            drawArc(
                color = Color.White.copy(alpha = 0.05f),
                startAngle = -80f, sweepAngle = 160f, useCenter = false,
                topLeft = Offset(x - bodyR * 0.5f, c.y - bodyR * 0.95f),
                size = Size(bodyR * 1.0f, bodyR * 1.9f),
                style = Stroke(width = 1f),
            )
        }

        // Scan sweep across the sphere
        val scanY = c.y - bodyR + (2 * bodyR) * scanPos
        drawLine(
            brush = Brush.horizontalGradient(
                listOf(Color.Transparent, accent.copy(alpha = 0.9f), Color.Transparent)
            ),
            start = Offset(c.x - bodyR * 0.82f, scanY),
            end = Offset(c.x + bodyR * 0.82f, scanY),
            strokeWidth = 2f,
        )

        // Specular highlight
        drawCircle(
            brush = Brush.radialGradient(
                listOf(Color.White.copy(alpha = 0.55f), Color.Transparent),
                center = Offset(c.x - bodyR * 0.38f, c.y - bodyR * 0.45f),
                radius = bodyR * 0.34f,
            ),
            radius = bodyR * 0.34f,
            center = Offset(c.x - bodyR * 0.38f, c.y - bodyR * 0.45f),
        )

        // Orbiting satellites for each of the five accounts
        for (i in 0 until 5) {
            val angle = Math.toRadians((rotation * 1.4 + i * 72.0))
            val orbit = r * 0.78f
            val px = c.x + (cos(angle) * orbit).toFloat()
            val py = c.y + (sin(angle) * orbit * 0.52f).toFloat()
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color.White, accent.copy(alpha = 0.2f)),
                    center = Offset(px, py), radius = 6f,
                ),
                radius = 2.6f, center = Offset(px, py),
            )
        }
    }
}
