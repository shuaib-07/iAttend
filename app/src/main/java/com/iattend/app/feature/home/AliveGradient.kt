package com.iattend.app.feature.home

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.floor
import kotlin.math.sin

private const val TAU = (2 * PI).toFloat()
private const val SLICES = 64
private const val STEPS = 12
private const val SWEEP_EVERY_DP = 520f
private const val SPEED = 28f
private const val BASE_STRENGTH = 0.28f
private const val REACH = 0.65f

/**
 * A living ambient glow across the top of the home screen in the selected theme's accent colors:
 *  - two currents of the theme's colors streaming sideways in opposite directions,
 *  - a soft diagonal band of light gliding across every so often,
 *  - and a lower edge that rolls like a gentle horizon wave, fading smoothly into the page.
 */
@Composable
fun AliveGradient(
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val isDark = scheme.background.luminance() < 0.5f
    val themeStrength = if (isDark) 1f else 0.55f

    val colorSpec = tween<Color>(1400, easing = FastOutSlowInEasing)
    val lead by animateColorAsState(scheme.primary, colorSpec, label = "aliveLead")
    val second by animateColorAsState(scheme.secondary, colorSpec, label = "aliveSecond")
    val third by animateColorAsState(scheme.tertiary, colorSpec, label = "aliveThird")
    val light = lerp(lead, Color.White, if (isDark) 0.45f else 0.25f)

    val flow = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        var last = withFrameNanos { it }
        while (true) {
            withFrameNanos { now ->
                flow.floatValue += (now - last) / 1_000_000_000f * SPEED
                last = now
            }
        }
    }

    Canvas(
        modifier = modifier.graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    ) {
        val f = flow.floatValue
        val alpha = (BASE_STRENGTH * themeStrength).coerceAtMost(1f)

        drawCurrents(f.dp.toPx(), lead, second, third, alpha)
        drawSweep(f, light, alpha * 0.45f)
        maskHorizon(f, REACH)
    }
}

private fun DrawScope.drawCurrents(shift: Float, lead: Color, second: Color, third: Color, alpha: Float) {
    val w = size.width

    val span = w * 1.15f
    val front = shift % (span * 2f)
    drawRect(
        brush = Brush.horizontalGradient(
            colors = listOf(lead, second, third, lead),
            startX = -front,
            endX = -front + span,
            tileMode = TileMode.Mirror
        ),
        alpha = alpha
    )

    val underSpan = w * 1.7f
    val back = (shift * 0.6f) % (underSpan * 2f)
    drawRect(
        brush = Brush.horizontalGradient(
            colors = listOf(third, lead, second),
            startX = back - underSpan,
            endX = back,
            tileMode = TileMode.Mirror
        ),
        alpha = alpha * 0.65f
    )
}

private fun DrawScope.drawSweep(flowDp: Float, light: Color, alpha: Float) {
    val w = size.width
    val h = size.height
    val pass = fraction(flowDp / SWEEP_EVERY_DP)
    val travel = (pass / 0.55f).coerceAtMost(1f)
    if (travel >= 1f) return
    val band = w * 0.32f
    val cx = -band + travel * (w + band * 2f)
    val presence = sin(travel * PI.toFloat())
    drawRect(
        brush = Brush.linearGradient(
            colors = listOf(Color.Transparent, light.copy(alpha = alpha * presence), Color.Transparent),
            start = Offset(cx - band, 0f),
            end = Offset(cx + band, h * 0.55f)
        )
    )
}

private fun DrawScope.maskHorizon(flowDp: Float, reach: Float) {
    val w = size.width
    val h = size.height
    val t = flowDp / 90f
    for (i in 0 until SLICES) {
        val x0 = floor(i * w / SLICES)
        val x1 = floor((i + 1) * w / SLICES)
        val u = (i + 0.5f) / SLICES
        val roll = 1f + 0.16f * sin(u * TAU * 1.1f + t) + 0.08f * sin(u * TAU * 2.6f - t * 1.7f)
        val bottom = (h * reach * roll).coerceIn(h * 0.2f, h)
        drawRect(
            brush = Brush.verticalGradient(
                colorStops = Array(STEPS + 1) { s ->
                    val p = s / STEPS.toFloat()
                    val eased = p * p * (3f - 2f * p)
                    p to Color.Black.copy(alpha = 1f - eased)
                },
                startY = 0f,
                endY = bottom
            ),
            topLeft = Offset(x0, 0f),
            size = Size(x1 - x0, h),
            blendMode = BlendMode.DstIn
        )
    }
}

private fun fraction(x: Float): Float = x - floor(x)
