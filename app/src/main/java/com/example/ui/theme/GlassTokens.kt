package com.example.ui.theme

import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.model.GlassIntensity

/**
 * Centralized neutral frosted-glass material & spacing tokens sitting over pure flat
 * Black, AMOLED Black (#000000), or White (#FFFFFF) backgrounds. Zero gradients or colored orbs.
 */
@Immutable
data class GlassDesignTokens(
    val intensity: GlassIntensity,
    val surfaceAlpha: Float,
    val navSurfaceAlpha: Float,
    val lensAlpha: Float,
    val secondarySurfaceAlpha: Float,
    val borderTopAlpha: Float,
    val borderBottomAlpha: Float,
    val innerReflectionAlpha: Float,
    val refractionStrength: Float,
    val backdropBlurRadius: Dp,
    val cardCornerRadius: Dp = 24.dp,
    val innerCornerRadius: Dp = 14.dp,
    val pillCornerRadius: Dp = 999.dp,
    val cardElevation: Dp = 6.dp,
    val navElevation: Dp = 14.dp,
    val spaceXs: Dp = 4.dp,
    val spaceSm: Dp = 8.dp,
    val spaceMd: Dp = 12.dp,
    val spaceLg: Dp = 16.dp,
    val spaceXl: Dp = 20.dp,
    val navHorizontalInset: Dp = 20.dp
) {
    companion object {
        fun forIntensity(intensity: GlassIntensity, isDark: Boolean): GlassDesignTokens {
            return when (intensity) {
                GlassIntensity.SUBTLE -> GlassDesignTokens(
                    intensity = intensity,
                    surfaceAlpha = if (isDark) 0.88f else 0.92f,
                    navSurfaceAlpha = if (isDark) 0.86f else 0.92f,
                    lensAlpha = if (isDark) 0.14f else 0.12f,
                    secondarySurfaceAlpha = if (isDark) 0.72f else 0.82f,
                    borderTopAlpha = if (isDark) 0.16f else 0.14f,
                    borderBottomAlpha = if (isDark) 0.10f else 0.10f,
                    innerReflectionAlpha = 0f,
                    refractionStrength = 0.35f,
                    backdropBlurRadius = 10.dp
                )
                GlassIntensity.BALANCED -> GlassDesignTokens(
                    intensity = intensity,
                    surfaceAlpha = if (isDark) 0.74f else 0.84f,
                    navSurfaceAlpha = if (isDark) 0.72f else 0.84f,
                    lensAlpha = if (isDark) 0.18f else 0.16f,
                    secondarySurfaceAlpha = if (isDark) 0.58f else 0.72f,
                    borderTopAlpha = if (isDark) 0.22f else 0.16f,
                    borderBottomAlpha = if (isDark) 0.12f else 0.10f,
                    innerReflectionAlpha = 0f,
                    refractionStrength = 0.68f,
                    backdropBlurRadius = 18.dp
                )
                GlassIntensity.BOLD -> GlassDesignTokens(
                    intensity = intensity,
                    surfaceAlpha = if (isDark) 0.62f else 0.76f,
                    navSurfaceAlpha = if (isDark) 0.60f else 0.74f,
                    lensAlpha = if (isDark) 0.22f else 0.20f,
                    secondarySurfaceAlpha = if (isDark) 0.48f else 0.62f,
                    borderTopAlpha = if (isDark) 0.28f else 0.20f,
                    borderBottomAlpha = if (isDark) 0.14f else 0.12f,
                    innerReflectionAlpha = 0f,
                    refractionStrength = 1.0f,
                    backdropBlurRadius = 24.dp
                )
            }
        }
    }
}

/**
 * Centralized spring & timing motion specifications honoring reduced motion.
 */
@Immutable
data class MotionTokens(
    val reducedMotion: Boolean,
    val hapticFeedback: Boolean
) {
    val navLensSpring: FiniteAnimationSpec<Float>
        get() = if (reducedMotion) {
            tween(durationMillis = 120)
        } else {
            spring(
                dampingRatio = 0.70f,
                stiffness = 380f
            )
        }

    val navStretchSpring: FiniteAnimationSpec<Float>
        get() = if (reducedMotion) {
            tween(durationMillis = 90)
        } else {
            spring(
                dampingRatio = 0.62f,
                stiffness = Spring.StiffnessMediumLow
            )
        }

    val pressSpring: FiniteAnimationSpec<Float>
        get() = if (reducedMotion) {
            tween(durationMillis = 60)
        } else {
            spring(
                dampingRatio = 0.65f,
                stiffness = 520f
            )
        }

    val metricDurationMs: Int
        get() = if (reducedMotion) 0 else 280

    val cellDurationMs: Int
        get() = if (reducedMotion) 0 else 220

    val screenTransitionMs: Int
        get() = if (reducedMotion) 80 else 260
}
