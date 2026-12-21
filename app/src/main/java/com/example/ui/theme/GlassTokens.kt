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
 * Centralized Liquid Glass material & spacing tokens.
 * Default calibration targets a bold, high-refraction Apple Liquid Glass aesthetic
 * while preserving crisp unblurred foreground readability on 120Hz OLED displays.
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
    val orbOpacity: Float,
    val cardCornerRadius: Dp = 24.dp,
    val innerCornerRadius: Dp = 14.dp,
    val pillCornerRadius: Dp = 999.dp,
    val cardElevation: Dp = 10.dp,
    val navElevation: Dp = 18.dp,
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
                    surfaceAlpha = if (isDark) 0.72f else 0.84f,
                    navSurfaceAlpha = if (isDark) 0.76f else 0.86f,
                    lensAlpha = if (isDark) 0.16f else 0.22f,
                    secondarySurfaceAlpha = if (isDark) 0.56f else 0.72f,
                    borderTopAlpha = if (isDark) 0.22f else 0.65f,
                    borderBottomAlpha = if (isDark) 0.08f else 0.16f,
                    innerReflectionAlpha = if (isDark) 0.08f else 0.28f,
                    refractionStrength = 0.35f,
                    backdropBlurRadius = 10.dp,
                    orbOpacity = if (isDark) 0.18f else 0.16f
                )
                GlassIntensity.BALANCED -> GlassDesignTokens(
                    intensity = intensity,
                    surfaceAlpha = if (isDark) 0.54f else 0.72f,
                    navSurfaceAlpha = if (isDark) 0.58f else 0.74f,
                    lensAlpha = if (isDark) 0.22f else 0.30f,
                    secondarySurfaceAlpha = if (isDark) 0.44f else 0.60f,
                    borderTopAlpha = if (isDark) 0.34f else 0.82f,
                    borderBottomAlpha = if (isDark) 0.11f else 0.20f,
                    innerReflectionAlpha = if (isDark) 0.14f else 0.42f,
                    refractionStrength = 0.68f,
                    backdropBlurRadius = 18.dp,
                    orbOpacity = if (isDark) 0.30f else 0.24f
                )
                GlassIntensity.BOLD -> GlassDesignTokens(
                    intensity = intensity,
                    surfaceAlpha = if (isDark) 0.38f else 0.56f,
                    navSurfaceAlpha = if (isDark) 0.40f else 0.58f,
                    lensAlpha = if (isDark) 0.28f else 0.38f,
                    secondarySurfaceAlpha = if (isDark) 0.32f else 0.46f,
                    borderTopAlpha = if (isDark) 0.48f else 0.92f,
                    borderBottomAlpha = if (isDark) 0.16f else 0.24f,
                    innerReflectionAlpha = if (isDark) 0.22f else 0.56f,
                    refractionStrength = 1.0f,
                    backdropBlurRadius = 26.dp,
                    orbOpacity = if (isDark) 0.42f else 0.32f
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
