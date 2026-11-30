package com.iattend.app.feature.settings.components

import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import com.iattend.app.core.datastore.ThemeMode
import com.iattend.app.core.ui.pressClickable
import com.iattend.app.feature.settings.SettingsViewModel
import kotlin.math.PI
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.sin

private const val TAU = (2 * PI).toFloat()
private const val STARS = 26
private val NightFallEasing = Easing { 1f - FastOutSlowInEasing.transform(1f - it) }
private val SWITCH_CENTRE_FROM_END = 44.dp

/**
 * AMOLED black as a card that is its own preview: on, it fades to pure black outward from
 * the switch, a field of stars twinkles in behind the text, and a soft glow rises along the
 * bottom. Active only in dark mode.
 */
@Composable
fun AmoledThemeSelector(
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel
) {
    val themeMode by viewModel.themeMode.collectAsState()
    val isSystemDark = isSystemInDarkTheme()
    val isDarkThemeActive =
        themeMode == ThemeMode.DARK || themeMode == ThemeMode.AMOLED || (themeMode == ThemeMode.SYSTEM && isSystemDark)
    val haptic = LocalHapticFeedback.current
    val scheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(16.dp)
    val isAmoled = themeMode == ThemeMode.AMOLED && isDarkThemeActive

    // 0 = usual surface, 1 = pure black night
    val night by animateFloatAsState(
        targetValue = if (isAmoled) 1f else 0f,
        animationSpec = tween(durationMillis = 900, easing = if (isAmoled) NightFallEasing else FastOutSlowInEasing),
        label = "amoledNight"
    )

    // Twinkling stars in pure night
    val twinkle = if (isAmoled || night > 0f) {
        rememberInfiniteTransition(label = "amoledStars").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(4000, easing = LinearEasing), RepeatMode.Restart),
            label = "amoledTwinkle"
        )
    } else {
        null
    }

    val contentAlpha by animateFloatAsState(
        targetValue = if (isDarkThemeActive) 1f else 0.45f,
        animationSpec = tween(durationMillis = 400, easing = FastOutSlowInEasing),
        label = "amoledContentAlpha"
    )

    fun toggle(on: Boolean) {
        if (!isDarkThemeActive) return
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        if (on) {
            viewModel.setThemeMode(ThemeMode.AMOLED)
        } else {
            viewModel.setThemeMode(ThemeMode.DARK)
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .pressClickable(shape = shape, enabled = isDarkThemeActive, pressedScale = 0.98f) {
                toggle(themeMode != ThemeMode.AMOLED)
            }
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            drawRect(scheme.surfaceContainerLow)
            drawNight(night, twinkle?.value ?: 0f, scheme.primary)
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.DarkMode,
                contentDescription = null,
                tint = scheme.primary,
                modifier = Modifier
                    .size(24.dp)
                    .graphicsLayer { alpha = contentAlpha }
            )

            Spacer(Modifier.width(16.dp))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .graphicsLayer { alpha = contentAlpha }
            ) {
                Text(
                    text = "AMOLED Black",
                    style = MaterialTheme.typography.titleMedium,
                    color = scheme.onSurface
                )
                Text(
                    text = if (isDarkThemeActive) "Pure pitch-black background for OLED displays" else "Only available in dark mode",
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onSurfaceVariant
                )
            }

            Switch(
                checked = themeMode == ThemeMode.AMOLED,
                enabled = isDarkThemeActive,
                onCheckedChange = ::toggle,
                thumbContent = {
                    Icon(
                        imageVector = if (themeMode == ThemeMode.AMOLED) Icons.Default.DarkMode else Icons.Filled.Close,
                        contentDescription = null,
                        modifier = Modifier.size(SwitchDefaults.IconSize)
                    )
                }
            )
        }
    }
}

/**
 * Pure black spreading out from the switch as [night] runs 0 → 1, with a glow along the
 * bottom and stars that show once the black has reached them, each twinkling at its own pace.
 */
private fun DrawScope.drawNight(night: Float, twinkle: Float, glow: Color) {
    if (night <= 0f) return
    val origin = Offset(size.width - SWITCH_CENTRE_FROM_END.toPx(), size.height / 2)
    val radius = hypot(origin.x, size.height / 2) * night
    drawCircle(Color.Black, radius, origin)

    drawRect(
        Brush.radialGradient(
            listOf(glow.copy(alpha = 0.30f * night), Color.Transparent),
            center = Offset(size.width * 0.30f, size.height * 1.25f),
            radius = size.width * 0.55f
        )
    )

    val edge = 16.dp.toPx()
    repeat(STARS) { i ->
        val star = Offset(
            fraction(0.13f + i * 0.7548777f) * size.width,
            fraction(0.29f + i * 0.5698403f) * size.height
        )
        val shown = ((radius - (star - origin).getDistance()) / edge).coerceIn(0f, 1f)
        if (shown <= 0f) return@repeat
        val turns = 1 + i % 3
        val shine = 0.35f + 0.65f * (0.5f + 0.5f * sin((twinkle * turns + i * 0.37f) * TAU))
        val white = Color.White.copy(alpha = shown * shine)
        val r = (0.8f + (i % 4) * 0.3f).dp.toPx()
        drawCircle(white, r, star)
        if (i % 6 == 0) {
            val arm = r * 3.5f
            val stroke = 0.8.dp.toPx()
            drawLine(white, star - Offset(arm, 0f), star + Offset(arm, 0f), stroke, StrokeCap.Round)
            drawLine(white, star - Offset(0f, arm), star + Offset(0f, arm), stroke, StrokeCap.Round)
        }
    }
}

private fun fraction(x: Float): Float = x - floor(x)
