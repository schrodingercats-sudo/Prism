package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import com.example.model.ThemeMode

val LocalPrismColors = staticCompositionLocalOf { DarkCharcoalPrismColors }

object PrismTheme {
    val colors: PrismColors
        @Composable
        @ReadOnlyComposable
        get() = LocalPrismColors.current
}

fun resolvePrismColors(themeMode: ThemeMode, systemDark: Boolean): PrismColors {
    return when (themeMode) {
        ThemeMode.DARK -> DarkCharcoalPrismColors
        ThemeMode.AMOLED -> AmoledPrismColors
        ThemeMode.LIGHT -> LightPrismColors
        ThemeMode.SYSTEM -> if (systemDark) DarkCharcoalPrismColors else LightPrismColors
    }
}

@Composable
fun PrismAppTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val prismColors = resolvePrismColors(themeMode, systemDark)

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

    CompositionLocalProvider(LocalPrismColors provides prismColors) {
        MaterialTheme(
            colorScheme = materialScheme,
            typography = Typography,
            content = content
        )
    }
}
