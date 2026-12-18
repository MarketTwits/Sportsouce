package com.markettwits.core_ui.items.components.menu

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.unit.dp
import com.markettwits.core_ui.items.components.focus.sauceFocusOutline
import com.markettwits.core_ui.items.components.topbar.overlayBackdrop
import com.markettwits.core_ui.items.haptics.rememberSauceHaptics
import com.markettwits.core_ui.items.theme.LocalSauceEffects
import com.markettwits.core_ui.items.theme.SauceEffects
import com.markettwits.core_ui.items.theme.SauceMotion
import com.markettwits.core_ui.items.theme.SauceShapes
import com.markettwits.core_ui.items.theme.SauceSizes
import com.markettwits.core_ui.items.theme.SauceSpacing
import com.markettwits.core_ui.items.theme.SauceTheme
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.HazeColorEffect
import dev.chrisbanes.haze.blur.hazeBlur

@Immutable
data class SauceActionMenuItem(
    val title: String,
    val onClick: () -> Unit,
    val icon: ImageVector? = null,
    val destructive: Boolean = false,
    val enabled: Boolean = true,
)

/** Unified contextual action menu with leading icons, focus outline, and semantic destructive divider. */
@Composable
fun SauceActionMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    items: List<SauceActionMenuItem>,
    modifier: Modifier = Modifier,
) {
    if (items.isEmpty()) return
    val colors = SauceTheme.colors
    val haptics = rememberSauceHaptics()
    val effects = LocalSauceEffects.current
    val source = overlayBackdrop()
    val translucent = source != null
    val shape = SauceShapes.card
    val scroll = rememberScrollState()
    var tracking by remember { mutableIntStateOf(-1) }
    val bounds = remember(items.size) { arrayOfNulls<Rect>(items.size) }
    var origin by remember { mutableStateOf(Offset.Zero) }
    // Keep Material's anchored transform origin, scrolling, outside dismissal and keyboard handling.
    val material = if (translucent) {
        val style = remember(colors, effects) {
            HazeBlurStyle {
                backgroundColor(colors.surfaceRaised)
                blurRadius(if (effects == SauceEffects.Full) 18.dp else 7.dp)
                noiseFactor(0f)
                colorEffects(listOf(HazeColorEffect.tint(colors.surfaceRaised.copy(alpha = .84f))))
                fallbackColorEffect(HazeColorEffect.tint(colors.surfaceRaised))
            }
        }
        Modifier.clip(shape).hazeBlur(HazeInput.Sources(source), style)
    } else Modifier
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        scrollState = scroll,
        modifier = modifier.then(material)
            .onGloballyPositioned { origin = it.positionInWindow() }
            .pointerInput(scroll, bounds) {
                // Observe without consuming. Scroll, taps and accessibility activation stay with Material.
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    if (scroll.maxValue > 0) return@awaitEachGesture
                    try {
                        var point = down
                        while (point.pressed) {
                            tracking = bounds.indexOfFirst { it?.contains(point.position + origin) == true }
                            point = awaitPointerEvent(PointerEventPass.Initial).changes.singleOrNull() ?: break
                        }
                    } finally {
                        tracking = -1
                    }
                }
            }.onPreviewKeyEvent { event ->
                if (event.key == Key.Escape && event.type == KeyEventType.KeyUp) {
                    onDismissRequest()
                    true
                } else {
                    false
                }
            },
        shape = shape,
        containerColor = if (translucent) Color.Transparent else colors.surfaceRaised,
        tonalElevation = 0.dp,
        shadowElevation = 6.dp,
        border = BorderStroke(1.dp, colors.border),
    ) {
        items.forEachIndexed { index, item ->
            val previousNonDestructive = index > 0 && !items[index - 1].destructive
            if (item.destructive && previousNonDestructive) {
                HorizontalDivider(
                    modifier = Modifier.padding(vertical = SauceSpacing.extraSmall, horizontal = SauceSpacing.medium),
                    color = colors.border,
                )
            }
            val interactions = remember(index, item.title) { MutableInteractionSource() }
            val textColor = when {
                !item.enabled -> colors.disabledContent
                item.destructive -> colors.danger.content
                else -> colors.textPrimary
            }
            val iconColor = when {
                !item.enabled -> colors.disabledContent
                item.destructive -> colors.danger.content
                else -> colors.textSecondary
            }
            val pressed by interactions.collectIsPressedAsState()
            val hovered by interactions.collectIsHoveredAsState()
            val accent = if (item.destructive) colors.danger.content else colors.action
            val highlight by animateColorAsState(
                accent.copy(alpha = when {
                    !item.enabled -> 0f
                    tracking == index || (tracking == -1 && pressed) -> .16f
                    hovered -> .09f
                    else -> 0f
                }),
                animationSpec = SauceMotion.press(),
                label = "Menu highlight",
            )
            DropdownMenuItem(
                text = {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.bodyMedium,
                        color = textColor,
                    )
                },
                onClick = {
                    haptics.selection()
                    onDismissRequest()
                    item.onClick()
                },
                modifier = Modifier
                    .padding(horizontal = SauceSpacing.small)
                    .heightIn(min = SauceSizes.touchTarget)
                    .onGloballyPositioned {
                        val pos = it.positionInWindow()
                        bounds[index] = Rect(pos.x, pos.y, pos.x + it.size.width, pos.y + it.size.height)
                    }
                    .clip(SauceShapes.field)
                    .background(highlight)
                    .sauceFocusOutline(
                        interactionSource = interactions,
                        shape = SauceShapes.field,
                        color = if (item.destructive) colors.danger.content else colors.action,
                        enabled = item.enabled,
                    ),
                leadingIcon = item.icon?.let { icon ->
                    {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                            tint = iconColor,
                        )
                    }
                },
                enabled = item.enabled,
                colors = MenuDefaults.itemColors(
                    textColor = textColor,
                    leadingIconColor = iconColor,
                    disabledTextColor = colors.disabledContent,
                    disabledLeadingIconColor = colors.disabledContent,
                ),
                interactionSource = interactions,
            )
        }
    }
}
