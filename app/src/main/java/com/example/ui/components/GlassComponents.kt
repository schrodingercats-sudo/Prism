package com.example.ui.components

import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.Build
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.PrismTextStyles
import com.example.ui.theme.PrismTheme

/**
 * Core Liquid Glass surface separating material rendering from foreground content.
 * Foreground text, icons, and charts are NEVER blurred — only the glass background substrate
 * receives hardware RenderEffect blur (API 31+), optical refraction sheen, and specular rim lighting.
 */
@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(PrismTheme.glass.cardCornerRadius),
    tintOverride: Color? = null,
    surfaceAlphaOverride: Float? = null,
    elevation: Dp = PrismTheme.glass.cardElevation,
    showInnerGlow: Boolean = true,
    content: @Composable BoxScope.() -> Unit
) {
    val colors = PrismTheme.colors
    val glass = PrismTheme.glass
    val density = LocalDensity.current

    val alpha = surfaceAlphaOverride ?: glass.surfaceAlpha
    val baseTint = tintOverride ?: colors.glassBaseTint
    val blurPx = with(density) { (glass.backdropBlurRadius * 0.72f).toPx() }

    val borderColor = remember(colors.isDark, glass.borderTopAlpha) {
        if (colors.isDark) {
            Color.White.copy(alpha = glass.borderTopAlpha.coerceIn(0.12f, 0.24f))
        } else {
            Color.Black.copy(alpha = glass.borderTopAlpha.coerceIn(0.08f, 0.16f))
        }
    }

    Box(
        modifier = modifier
            .shadow(
                elevation = elevation,
                shape = shape,
                ambientColor = Color.Black.copy(alpha = if (colors.isDark) 0.36f else 0.08f),
                spotColor = Color.Black.copy(alpha = if (colors.isDark) 0.44f else 0.10f)
            )
            .clip(shape)
    ) {
        // Layer 1: Neutral frosted glass substrate (never blurs foreground text/icons; zero colored gradients)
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
                .background(baseTint.copy(alpha = alpha))
        )

        // Layer 2: Crisp neutral hairline border
        Box(
            modifier = Modifier
                .matchParentSize()
                .border(width = 1.dp, color = borderColor, shape = shape)
        )

        // Layer 3: Razor-sharp unblurred foreground content
        content()
    }
}

@Composable
fun GlassCard(
    title: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    iconTint: Color = PrismTheme.colors.primaryText,
    trailingText: String? = null,
    trailingContent: (@Composable () -> Unit)? = null,
    cornerRadius: Dp = PrismTheme.glass.cardCornerRadius,
    contentPadding: Dp = 18.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = PrismTheme.colors
    GlassSurface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(cornerRadius)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(contentPadding)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    if (icon != null) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(iconTint.copy(alpha = if (colors.isDark) 0.16f else 0.14f))
                                .border(
                                    0.75.dp,
                                    iconTint.copy(alpha = 0.28f),
                                    RoundedCornerShape(9.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = iconTint,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    Text(
                        text = title,
                        style = PrismTextStyles.sectionHeading,
                        color = colors.primaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                if (trailingContent != null) {
                    trailingContent()
                } else if (!trailingText.isNullOrBlank()) {
                    Text(
                        text = trailingText,
                        style = PrismTextStyles.legendValue,
                        color = colors.secondaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
            content()
        }
    }
}

@Composable
fun GlassButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    accentTint: Color? = null,
    iconRotationDeg: Float = 0f,
    enabled: Boolean = true
) {
    val colors = PrismTheme.colors
    val glass = PrismTheme.glass
    val motion = PrismTheme.motion
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.96f else 1f,
        animationSpec = motion.pressSpring,
        label = "glass_btn_scale"
    )

    val shape = RoundedCornerShape(999.dp)
    val bgTint = accentTint?.copy(alpha = if (colors.isDark) 0.20f else 0.16f)
        ?: colors.glassSpecular.copy(alpha = if (colors.isDark) 0.10f else 0.55f)
    val borderColor = accentTint?.copy(alpha = 0.42f)
        ?: colors.glassSpecular.copy(alpha = glass.borderTopAlpha * 0.72f)
    val fgColor = if (enabled) (accentTint ?: colors.primaryText) else colors.mutedText

    Row(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .heightIn(min = 48.dp)
            .clip(shape)
            .background(bgTint)
            .border(1.dp, borderColor, shape)
            .clickable(
                enabled = enabled,
                role = Role.Button,
                interactionSource = interactionSource,
                indication = null,
                onClick = {
                    if (motion.hapticFeedback) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    onClick()
                }
            )
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = fgColor,
                modifier = Modifier
                    .size(16.dp)
                    .graphicsLayer { rotationZ = iconRotationDeg }
            )
            Spacer(modifier = Modifier.width(6.dp))
        }
        Text(
            text = text,
            style = PrismTextStyles.metricLabel,
            color = fgColor,
            maxLines = 1
        )
    }
}

@Composable
fun GlassToggle(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val colors = PrismTheme.colors
    val motion = PrismTheme.motion
    val haptic = LocalHapticFeedback.current

    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 22.dp else 3.dp,
        animationSpec = tween(durationMillis = if (motion.reducedMotion) 60 else 200),
        label = "glass_toggle_thumb"
    )
    val trackColor = if (checked) {
        colors.memoryAccent.copy(alpha = if (colors.isDark) 0.72f else 0.90f)
    } else {
        colors.glassSpecular.copy(alpha = if (colors.isDark) 0.14f else 0.22f)
    }
    val trackBorder = if (checked) {
        colors.glassSpecular.copy(alpha = 0.45f)
    } else {
        colors.glassSpecular.copy(alpha = 0.24f)
    }

    Box(
        modifier = modifier
            .size(width = 48.dp, height = 48.dp)
            .clickable(
                enabled = enabled,
                role = Role.Switch,
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                if (motion.hapticFeedback) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
                onCheckedChange(!checked)
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .width(46.dp)
                .height(27.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(trackColor)
                .border(1.dp, trackBorder, RoundedCornerShape(999.dp)),
            contentAlignment = Alignment.CenterStart
        ) {
            Box(
                modifier = Modifier
                    .offset(x = thumbOffset)
                    .size(21.dp)
                    .shadow(3.dp, CircleShape)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = if (enabled) 0.96f else 0.55f))
            )
        }
    }
}

@Composable
fun AnimatedMetricValue(
    text: String,
    style: TextStyle = PrismTextStyles.primaryMetric,
    color: Color = PrismTheme.colors.primaryText,
    modifier: Modifier = Modifier
) {
    val motion = PrismTheme.motion
    if (motion.reducedMotion) {
        Text(
            text = text,
            style = style,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = modifier
        )
        return
    }

    AnimatedContent(
        targetState = text,
        transitionSpec = {
            (fadeIn(tween(motion.metricDurationMs)) + slideInVertically(tween(motion.metricDurationMs)) { it / 5 }) togetherWith
                (fadeOut(tween(motion.metricDurationMs / 2)) + slideOutVertically(tween(motion.metricDurationMs / 2)) { -it / 5 })
        },
        label = "animated_metric_value",
        modifier = modifier
    ) { value ->
        Text(
            text = value,
            style = style,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun AnimatedProgressBar(
    fraction: Float,
    color: Color,
    modifier: Modifier = Modifier,
    height: Dp = 6.dp,
    trackColor: Color = PrismTheme.colors.inactiveBlock.copy(alpha = 0.72f),
    labelForAccessibility: String = "Progress"
) {
    val motion = PrismTheme.motion
    val animated by animateFloatAsState(
        targetValue = fraction.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = motion.metricDurationMs.coerceAtLeast(1)),
        label = "animated_progress_bar"
    )
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .semantics { contentDescription = "$labelForAccessibility: ${(animated * 100).toInt()}%" }
    ) {
        val radius = CornerRadius(size.height / 2f, size.height / 2f)
        drawRoundRect(
            color = trackColor,
            topLeft = Offset.Zero,
            size = size,
            cornerRadius = radius
        )
        val fillW = (size.width * animated).coerceIn(0f, size.width)
        if (fillW > 1f) {
            drawRoundRect(
                color = color,
                topLeft = Offset.Zero,
                size = Size(fillW, size.height),
                cornerRadius = radius
            )
        }
    }
}

@Composable
fun GlassPillChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accentDot: Color? = null
) {
    val colors = PrismTheme.colors
    val motion = PrismTheme.motion
    val haptic = LocalHapticFeedback.current
    val shape = RoundedCornerShape(999.dp)

    val bg = if (selected) {
        colors.memoryAccent.copy(alpha = if (colors.isDark) 0.22f else 0.16f)
    } else {
        colors.glassSpecular.copy(alpha = if (colors.isDark) 0.06f else 0.45f)
    }
    val border = if (selected) {
        colors.memoryAccent.copy(alpha = 0.65f)
    } else {
        colors.glassSpecular.copy(alpha = if (colors.isDark) 0.14f else 0.35f)
    }

    Row(
        modifier = modifier
            .heightIn(min = 40.dp)
            .clip(shape)
            .background(bg)
            .border(1.dp, border, shape)
            .clickable {
                if (motion.hapticFeedback) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
                onClick()
            }
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (accentDot != null) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(accentDot)
                    .border(0.5.dp, colors.glassSpecular.copy(alpha = 0.4f), CircleShape)
            )
        }
        Text(
            text = label,
            style = PrismTextStyles.supporting,
            color = if (selected) colors.memoryAccent else colors.primaryText,
            maxLines = 1
        )
    }
}
