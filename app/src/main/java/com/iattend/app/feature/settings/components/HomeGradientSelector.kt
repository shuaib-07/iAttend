package com.iattend.app.feature.settings.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.filled.Flare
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import com.iattend.app.core.ui.pressClickable
import com.iattend.app.feature.settings.SettingsViewModel

/**
 * Card-toggle for enabling or disabling the living ambient gradient on the home screen.
 */
@Composable
fun HomeGradientSelector(
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel
) {
    val showHomeGradient by viewModel.showHomeGradient.collectAsState()
    val haptic = LocalHapticFeedback.current
    val scheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(16.dp)

    val glowAlpha by animateFloatAsState(
        targetValue = if (showHomeGradient) 1f else 0f,
        animationSpec = tween(if (showHomeGradient) 800 else 400, easing = FastOutSlowInEasing),
        label = "gradientGlowAlpha"
    )

    fun toggle(on: Boolean) {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        viewModel.setShowHomeGradient(on)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .pressClickable(shape = shape, pressedScale = 0.98f) {
                toggle(!showHomeGradient)
            }
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            drawRect(scheme.surfaceContainerLow)
            if (glowAlpha > 0f) {
                // Horizontal wash of theme accent colors
                drawRect(
                    Brush.horizontalGradient(
                        listOf(
                            scheme.primary.copy(alpha = 0.22f * glowAlpha),
                            scheme.tertiary.copy(alpha = 0.16f * glowAlpha),
                            scheme.secondary.copy(alpha = 0.10f * glowAlpha)
                        )
                    )
                )
                // Soft vertical fade
                drawRect(
                    Brush.verticalGradient(
                        listOf(
                            scheme.primary.copy(alpha = 0.14f * glowAlpha),
                            Color.Transparent
                        ),
                        startY = 0f,
                        endY = size.height
                    )
                )
                // Soft radial glow in corner
                val glowCenter = Offset(size.width * 0.15f, 0f)
                drawCircle(
                    Brush.radialGradient(
                        listOf(scheme.tertiary.copy(alpha = 0.28f * glowAlpha), Color.Transparent),
                        center = glowCenter,
                        radius = size.width * 0.45f
                    ),
                    radius = size.width * 0.45f,
                    center = glowCenter
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Flare,
                contentDescription = null,
                tint = scheme.primary,
                modifier = Modifier.size(24.dp)
            )

            Spacer(Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Home Gradient",
                    style = MaterialTheme.typography.titleMedium,
                    color = scheme.onSurface
                )
                Text(
                    text = "Ambient living color wash across top of home screen",
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onSurfaceVariant
                )
            }

            Switch(
                checked = showHomeGradient,
                onCheckedChange = ::toggle,
                thumbContent = {
                    Icon(
                        imageVector = if (showHomeGradient) Icons.Default.Flare else Icons.Filled.Close,
                        contentDescription = null,
                        modifier = Modifier.size(SwitchDefaults.IconSize)
                    )
                }
            )
        }
    }
}
