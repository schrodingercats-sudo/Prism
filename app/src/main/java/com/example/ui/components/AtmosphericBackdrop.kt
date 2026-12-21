package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.example.ui.theme.PrismTheme

/**
 * Subtle ambient atmospheric backdrop sitting beneath translucent Liquid Glass surfaces.
 * Provides refined depth and optical color variation without neon glow or distracting motion.
 * Freezes cleanly when Reduced Motion is enabled or in low-power scenarios.
 */
@Composable
fun AtmosphericBackdrop(
    modifier: Modifier = Modifier
) {
    val colors = PrismTheme.colors
    val glass = PrismTheme.glass
    val reducedMotion = PrismTheme.motion.reducedMotion

    val driftProgress: Float = if (reducedMotion) {
        0.5f
    } else {
        val transition = rememberInfiniteTransition(label = "prism_atmosphere")
        val value by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 18_000, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "orb_drift"
        )
        value
    }

    val orbAlpha = glass.orbOpacity

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val maxDim = maxOf(w, h).coerceAtLeast(1f)

            // Top-left cool sapphire light well
            val blueCenter = Offset(
                x = w * (0.14f + 0.08f * driftProgress),
                y = h * (0.12f + 0.05f * (1f - driftProgress))
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        colors.orbBlue.copy(alpha = orbAlpha * 1.05f),
                        colors.orbBlue.copy(alpha = orbAlpha * 0.35f),
                        Color.Transparent
                    ),
                    center = blueCenter,
                    radius = maxDim * 0.56f
                ),
                center = blueCenter,
                radius = maxDim * 0.56f
            )

            // Mid-right quiet violet refraction pool
            val violetCenter = Offset(
                x = w * (0.88f - 0.09f * driftProgress),
                y = h * (0.42f + 0.06f * driftProgress)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        colors.orbViolet.copy(alpha = orbAlpha * 0.90f),
                        colors.orbViolet.copy(alpha = orbAlpha * 0.25f),
                        Color.Transparent
                    ),
                    center = violetCenter,
                    radius = maxDim * 0.52f
                ),
                center = violetCenter,
                radius = maxDim * 0.52f
            )

            // Lower sea-glass teal horizon glow right behind floating nav bar
            val tealCenter = Offset(
                x = w * (0.38f + 0.16f * (1f - driftProgress)),
                y = h * (0.88f - 0.04f * driftProgress)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        colors.orbTeal.copy(alpha = orbAlpha * 0.95f),
                        colors.orbTeal.copy(alpha = orbAlpha * 0.28f),
                        Color.Transparent
                    ),
                    center = tealCenter,
                    radius = maxDim * 0.54f
                ),
                center = tealCenter,
                radius = maxDim * 0.54f
            )

            // Subtle lower sapphire counter-glow to enrich nav bar lens refraction
            val lowerBlueCenter = Offset(
                x = w * (0.82f - 0.06f * driftProgress),
                y = h * 0.94f
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        colors.orbBlue.copy(alpha = orbAlpha * 0.65f),
                        Color.Transparent
                    ),
                    center = lowerBlueCenter,
                    radius = maxDim * 0.42f
                ),
                center = lowerBlueCenter,
                radius = maxDim * 0.42f
            )
        }
    }
}
