package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.ui.theme.PrismTheme

/**
 * Pure flat solid background — true Black (#0D0D0D), AMOLED Black (#000000),
 * or crisp White (#FFFFFF). Zero gradients, zero glowing orbs, zero purple tint.
 */
@Composable
fun AtmosphericBackdrop(
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(PrismTheme.colors.background)
    )
}
