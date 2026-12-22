package com.example.ui.theme

import android.content.Context
import android.os.Build
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.example.model.AccentPreset

@Immutable
data class PrismColors(
    val background: Color,
    val cardBackground: Color,
    val glassBaseTint: Color,
    val glassSpecular: Color,
    val secondarySurface: Color,
    val cardBorder: Color,
    val divider: Color,
    val primaryText: Color,
    val secondaryText: Color,
    val mutedText: Color,
    val inactiveBlock: Color,
    val memoryAccent: Color,
    val storageAccent: Color,
    val networkAccent: Color,
    val batteryAccent: Color,
    val temperatureAccent: Color,
    val criticalWarning: Color,
    val isDark: Boolean
) {
    fun withAccentPreset(preset: AccentPreset): PrismColors {
        if (!isDark && preset == AccentPreset.PRISM_DEFAULT) {
            return this
        }
        return copy(
            memoryAccent = Color(preset.memoryHex),
            storageAccent = Color(preset.storageHex),
            networkAccent = Color(preset.networkHex),
            batteryAccent = Color(preset.batteryHex),
            temperatureAccent = Color(preset.tempHex)
        )
    }

    /**
     * Overlays Android 12+ Material You wallpaper-derived accent roles strictly onto
     * interactive and metric accents while keeping backgrounds pure flat Black,
     * AMOLED Black (#000000), or pure White (#FFFFFF) with zero gradients.
     */
    fun withWallpaperDynamicColors(context: Context?): PrismColors {
        if (context == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            return this
        }
        return runCatching {
            val scheme = if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            copy(
                memoryAccent = scheme.primary,
                storageAccent = scheme.secondary,
                networkAccent = scheme.tertiary
            )
        }.getOrDefault(this)
    }
}

/** Pure flat neutral dark background (#0D0D0D) with zero blue/purple tint. */
val DarkCharcoalPrismColors = PrismColors(
    background = Color(0xFF0D0D0D),
    cardBackground = Color(0xFF161616),
    glassBaseTint = Color(0xFF1C1C1C),
    glassSpecular = Color(0xFFFFFFFF),
    secondarySurface = Color(0xFF222222),
    cardBorder = Color(0xFF2F2F2F),
    divider = Color(0xFF262626),
    primaryText = Color(0xFFF5F5F5),
    secondaryText = Color(0xFFA8A8A8),
    mutedText = Color(0xFF757575),
    inactiveBlock = Color(0xFF2A2A2A),
    memoryAccent = Color(0xFFE5E5E5),
    storageAccent = Color(0xFFA8A8A8),
    networkAccent = Color(0xFF6BC9B8),
    batteryAccent = Color(0xFF81C784),
    temperatureAccent = Color(0xFFF2AC63),
    criticalWarning = Color(0xFFF07878),
    isDark = true
)

/** True AMOLED pure black (#000000) with zero gradients or color tinting. */
val AmoledPrismColors = DarkCharcoalPrismColors.copy(
    background = Color(0xFF000000),
    cardBackground = Color(0xFF0E0E0E),
    glassBaseTint = Color(0xFF141414),
    secondarySurface = Color(0xFF1A1A1A),
    cardBorder = Color(0xFF282828),
    divider = Color(0xFF202020),
    inactiveBlock = Color(0xFF212121),
    isDark = true
)

/** Pure flat crisp white (#FFFFFF) with neutral frosted gray surfaces and zero purple. */
val LightPrismColors = PrismColors(
    background = Color(0xFFFFFFFF),
    cardBackground = Color(0xFFF6F6F6),
    glassBaseTint = Color(0xFFF2F2F2),
    glassSpecular = Color(0xFFFFFFFF),
    secondarySurface = Color(0xFFEAEAEA),
    cardBorder = Color(0xFFDCDCDC),
    divider = Color(0xFFE6E6E6),
    primaryText = Color(0xFF111111),
    secondaryText = Color(0xFF555555),
    mutedText = Color(0xFF808080),
    inactiveBlock = Color(0xFFE2E2E2),
    memoryAccent = Color(0xFF222222),
    storageAccent = Color(0xFF666666),
    networkAccent = Color(0xFF148573),
    batteryAccent = Color(0xFF2E8B42),
    temperatureAccent = Color(0xFFC96B0F),
    criticalWarning = Color(0xFFD34343),
    isDark = false
)
