package com.example.ui.components

import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.Build
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.ui.theme.PrismTextStyles
import com.example.ui.theme.PrismTheme
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

data class GlassNavItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

/**
 * Floating Apple Liquid Glass pill navigation bar featuring ONE continuous refractive lens
 * indicator that stretches in the direction of motion, glides between destinations,
 * compresses on arrival, supports drag-to-select scrubbing, and respects gesture insets.
 */
@Composable
fun GlassNavigationBar(
    items: List<GlassNavItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PrismTheme.colors
    val glass = PrismTheme.glass
    val motion = PrismTheme.motion
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    val pillShape = RoundedCornerShape(999.dp)
    val lensAnim = remember { Animatable(selectedIndex.toFloat()) }
    val stretchAnim = remember { Animatable(0f) }
    var isDragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(selectedIndex.toFloat()) }

    LaunchedEffect(selectedIndex, isDragging) {
        if (!isDragging) {
            val distance = abs(selectedIndex.toFloat() - lensAnim.value)
            if (distance > 0.05f && !motion.reducedMotion) {
                launch {
                    stretchAnim.animateTo(
                        targetValue = (distance * 0.85f).coerceAtMost(1f),
                        animationSpec = motion.navStretchSpring
                    )
                    stretchAnim.animateTo(
                        targetValue = 0f,
                        animationSpec = motion.navStretchSpring
                    )
                }
            }
            lensAnim.animateTo(
                targetValue = selectedIndex.toFloat(),
                animationSpec = motion.navLensSpring
            )
        }
    }

    val blurPx = with(density) { glass.backdropBlurRadius.toPx() }
    val outerBorder = remember(colors.isDark, glass.borderTopAlpha, glass.borderBottomAlpha) {
        Brush.verticalGradient(
            colorStops = arrayOf(
                0.0f to colors.glassSpecular.copy(alpha = glass.borderTopAlpha),
                0.25f to colors.glassSpecular.copy(alpha = glass.borderTopAlpha * 0.32f),
                0.78f to colors.cardBorder.copy(alpha = 0.25f),
                1.0f to colors.glassSpecular.copy(alpha = glass.borderBottomAlpha * 1.45f)
            )
        )
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = glass.navHorizontalInset, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .height(66.dp)
                .shadow(
                    elevation = glass.navElevation,
                    shape = pillShape,
                    ambientColor = Color.Black.copy(alpha = if (colors.isDark) 0.55f else 0.16f),
                    spotColor = Color.Black.copy(alpha = if (colors.isDark) 0.65f else 0.20f)
                )
                .clip(pillShape)
        ) {
            // Layer 1: Optical frosted capsule substrate (never blurs foreground icons/text)
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && blurPx > 1f) {
                            renderEffect = RenderEffect.createBlurEffect(
                                blurPx,
                                blurPx,
                                Shader.TileMode.CLAMP
                            ).asComposeRenderEffect()
                        }
                    }
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                colors.glassBaseTint.copy(alpha = (glass.navSurfaceAlpha + 0.08f).coerceAtMost(0.92f)),
                                colors.glassBaseTint.copy(alpha = glass.navSurfaceAlpha)
                            )
                        )
                    )
            )

            // Layer 2: Upper & lower specular liquid reflections + frosted outer rim
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            colorStops = arrayOf(
                                0.0f to colors.glassSpecular.copy(alpha = glass.innerReflectionAlpha * 0.95f),
                                0.30f to colors.glassSpecular.copy(alpha = glass.innerReflectionAlpha * 0.18f),
                                0.72f to Color.Transparent,
                                1.0f to colors.orbBlue.copy(alpha = 0.08f * glass.refractionStrength)
                            )
                        )
                    )
                    .border(1.1.dp, outerBorder, pillShape)
            )

            // Layer 3: Continuous moving liquid-glass lens + crisp interactive items
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(5.dp)
                    .pointerInput(items.size) {
                        detectHorizontalDragGestures(
                            onDragStart = { offset ->
                                isDragging = true
                                val slotW = size.width.toFloat() / items.size.coerceAtLeast(1)
                                dragFraction = ((offset.x / slotW) - 0.5f).coerceIn(0f, (items.size - 1).toFloat())
                                scope.launch {
                                    lensAnim.snapTo(dragFraction)
                                    stretchAnim.animateTo(0.55f, motion.navStretchSpring)
                                }
                            },
                            onHorizontalDrag = { _, dragAmount ->
                                val slotW = size.width.toFloat() / items.size.coerceAtLeast(1)
                                dragFraction = (dragFraction + dragAmount / slotW)
                                    .coerceIn(0f, (items.size - 1).toFloat())
                                scope.launch { lensAnim.snapTo(dragFraction) }
                            },
                            onDragEnd = {
                                val target = dragFraction.roundToInt().coerceIn(0, items.lastIndex)
                                isDragging = false
                                if (target != selectedIndex) {
                                    if (motion.hapticFeedback) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                    onSelect(target)
                                }
                                scope.launch {
                                    stretchAnim.animateTo(0f, motion.navStretchSpring)
                                    lensAnim.animateTo(target.toFloat(), motion.navLensSpring)
                                }
                            },
                            onDragCancel = {
                                isDragging = false
                                scope.launch {
                                    stretchAnim.animateTo(0f, motion.navStretchSpring)
                                    lensAnim.animateTo(selectedIndex.toFloat(), motion.navLensSpring)
                                }
                            }
                        )
                    }
            ) {
                val totalWidthPx = with(density) { maxWidth.toPx() }
                val slotWidthPx = totalWidthPx / items.size.coerceAtLeast(1)
                val currentPos = lensAnim.value
                val stretch = stretchAnim.value

                val extraW = slotWidthPx * 0.14f * stretch
                val lensWidthDp = with(density) { (slotWidthPx + extraW).toDp() }
                val lensOffsetX = (currentPos * slotWidthPx - extraW * 0.5f).roundToInt()

                // Continuous single refractive glass lens
                GlassSelectionIndicator(
                    stretch = stretch,
                    modifier = Modifier
                        .offset { IntOffset(lensOffsetX, 0) }
                        .width(lensWidthDp)
                        .fillMaxHeight()
                )

                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    items.forEachIndexed { index, item ->
                        val selected = index == selectedIndex
                        val interactionSource = remember { MutableInteractionSource() }
                        val pressed by interactionSource.collectIsPressedAsState()

                        val iconScale by animateFloatAsState(
                            targetValue = when {
                                pressed -> 0.88f
                                selected -> 1.08f
                                else -> 1.0f
                            },
                            animationSpec = motion.pressSpring,
                            label = "nav_icon_scale_$index"
                        )

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(pillShape)
                                .clickable(
                                    role = Role.Tab,
                                    interactionSource = interactionSource,
                                    indication = null
                                ) {
                                    if (motion.hapticFeedback) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                    onSelect(index)
                                }
                                .testTag(item.testTag),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                contentDescription = item.label,
                                tint = if (selected) colors.primaryText else colors.secondaryText.copy(alpha = 0.85f),
                                modifier = Modifier
                                    .size(21.dp)
                                    .graphicsLayer {
                                        scaleX = iconScale
                                        scaleY = iconScale
                                    }
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = item.label,
                                style = PrismTextStyles.navLabel,
                                color = if (selected) colors.primaryText else colors.secondaryText.copy(alpha = 0.78f),
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun GlassSelectionIndicator(
    stretch: Float,
    modifier: Modifier = Modifier
) {
    val colors = PrismTheme.colors
    val glass = PrismTheme.glass
    val lensShape = RoundedCornerShape(999.dp)

    val verticalScale = 1f - (0.06f * stretch)
    val lensFill = Brush.verticalGradient(
        colorStops = arrayOf(
            0.0f to colors.glassSpecular.copy(alpha = glass.lensAlpha * 1.15f),
            0.42f to colors.memoryAccent.copy(alpha = if (colors.isDark) glass.lensAlpha * 0.60f else 0.16f),
            1.0f to colors.glassSpecular.copy(alpha = glass.lensAlpha * 0.35f)
        )
    )
    val lensRim = Brush.verticalGradient(
        colorStops = arrayOf(
            0.0f to colors.glassSpecular.copy(alpha = if (colors.isDark) 0.56f else 0.90f),
            0.55f to colors.glassSpecular.copy(alpha = if (colors.isDark) 0.12f else 0.35f),
            1.0f to colors.glassSpecular.copy(alpha = if (colors.isDark) 0.28f else 0.55f)
        )
    )

    Box(
        modifier = modifier
            .graphicsLayer { scaleY = verticalScale }
            .clip(lensShape)
            .background(lensFill)
            .border(1.dp, lensRim, lensShape)
    )
}

/**
 * Wide-screen / tablet companion floating glass rail using identical optical tokens.
 */
@Composable
fun GlassNavigationRail(
    items: List<GlassNavItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PrismTheme.colors
    val motion = PrismTheme.motion
    val haptic = LocalHapticFeedback.current
    val pillShape = RoundedCornerShape(28.dp)

    Box(
        modifier = modifier
            .fillMaxHeight()
            .padding(start = 14.dp, top = 16.dp, bottom = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        GlassSurface(
            shape = pillShape,
            surfaceAlphaOverride = PrismTheme.glass.navSurfaceAlpha,
            elevation = PrismTheme.glass.navElevation,
            modifier = Modifier.width(80.dp)
        ) {
            Column(
                modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                items.forEachIndexed { index, item ->
                    val selected = index == selectedIndex
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(58.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(
                                if (selected) {
                                    colors.glassSpecular.copy(alpha = PrismTheme.glass.lensAlpha)
                                } else {
                                    Color.Transparent
                                }
                            )
                            .border(
                                width = if (selected) 1.dp else 0.dp,
                                color = if (selected) colors.glassSpecular.copy(alpha = 0.42f) else Color.Transparent,
                                shape = RoundedCornerShape(20.dp)
                            )
                            .clickable(role = Role.Tab) {
                                if (motion.hapticFeedback) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                onSelect(index)
                            }
                            .testTag(item.testTag),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                            contentDescription = item.label,
                            tint = if (selected) colors.primaryText else colors.secondaryText,
                            modifier = Modifier.size(21.dp)
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = item.label,
                            style = PrismTextStyles.navLabel,
                            color = if (selected) colors.primaryText else colors.secondaryText,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
