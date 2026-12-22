package com.example.ui.theme

import android.content.Context
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import com.example.model.GlassIntensity
import com.example.model.ThemeMode

val LocalPrismColors = staticCompositionLocalOf { DarkCharcoalPrismColors }
val LocalGlassTokens = staticCompositionLocalOf {
    GlassDesignTokens.forIntensity(GlassIntensity.BOLD, isDark = true)
}
val LocalMotionTokens = staticCompositionLocalOf {
    MotionTokens(reducedMotion = false, hapticFeedback = true)
}

object PrismTheme {
    val colors: PrismColors
        @Composable
        @ReadOnlyComposable
        get() = LocalPrismColors.current

    val glass: GlassDesignTokens
        @Composable
        @ReadOnlyComposable
        get() = LocalGlassTokens.current

    val motion: MotionTokens
        @Composable
        @ReadOnlyComposable
        get() = LocalMotionTokens.current
}

fun resolvePrismColors(
    themeMode: ThemeMode,
    systemDark: Boolean,
    context: Context? = null,
    dynamicColor: Boolean = true
): PrismColors {
    val base = when (themeMode) {
        ThemeMode.DARK -> DarkCharcoalPrismColors
        ThemeMode.AMOLED -> AmoledPrismColors
        ThemeMode.LIGHT -> LightPrismColors
        ThemeMode.SYSTEM -> if (systemDark) AmoledPrismColors else LightPrismColors
    }
    return if (dynamicColor && context != null) {
        base.withWallpaperDynamicColors(context)
    } else {
        base
    }
}

@Composable
fun PrismAppTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    dynamicColor: Boolean = true,
    glassIntensity: GlassIntensity = GlassIntensity.BOLD,
    reducedMotion: Boolean = false,
    hapticFeedback: Boolean = true,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val systemDark = isSystemInDarkTheme()
    val prismColors = remember(themeMode, systemDark, dynamicColor, context) {
        resolvePrismColors(themeMode, systemDark, context, dynamicColor)
    }
    val glassTokens = remember(glassIntensity, prismColors.isDark) {
        GlassDesignTokens.forIntensity(glassIntensity, prismColors.isDark)
    }
    val motionTokens = remember(reducedMotion, hapticFeedback) {
        MotionTokens(reducedMotion = reducedMotion, hapticFeedback = hapticFeedback)
    }

    val materialScheme = if (prismColors.isDark) {
        darkColorScheme(
            primary = prismColors.memoryAccent,
            onPrimary = prismColors.background,
            secondary = prismColors.storageAccent,
            tertiary = prismColors.networkAccent,
            background = prismColors.background,
            onBackground = prismColors.primaryText,
            surface = prismColors.cardBackground,
            onSurface = prismColors.primaryText,
            surfaceVariant = prismColors.secondarySurface,
            onSurfaceVariant = prismColors.secondaryText,
            outline = prismColors.cardBorder,
            outlineVariant = prismColors.divider,
            error = prismColors.criticalWarning
        )
    } else {
        lightColorScheme(
            primary = prismColors.memoryAccent,
            onPrimary = prismColors.cardBackground,
            secondary = prismColors.storageAccent,
            tertiary = prismColors.networkAccent,
            background = prismColors.background,
            onBackground = prismColors.primaryText,
            surface = prismColors.cardBackground,
            onSurface = prismColors.primaryText,
            surfaceVariant = prismColors.secondarySurface,
            onSurfaceVariant = prismColors.secondaryText,
            outline = prismColors.cardBorder,
            outlineVariant = prismColors.divider,
            error = prismColors.criticalWarning
        )
    }

    CompositionLocalProvider(
        LocalPrismColors provides prismColors,
        LocalGlassTokens provides glassTokens,
        LocalMotionTokens provides motionTokens
    ) {
        MaterialTheme(
            colorScheme = materialScheme,
            typography = Typography,
            content = content
        )
    }
}
