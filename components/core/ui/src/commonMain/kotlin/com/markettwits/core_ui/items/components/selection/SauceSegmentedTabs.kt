package com.markettwits.core_ui.items.components.selection

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.markettwits.core_ui.items.components.focus.sauceFocusOutline
import com.markettwits.core_ui.items.components.topbar.sauceLiquidGlassSurface
import com.markettwits.core_ui.items.haptics.rememberSauceHaptics
import com.markettwits.core_ui.items.theme.*
import kotlin.math.abs

/** Short, equal-width groups. Long navigation lists belong in scrollable tabs. */
@Composable
fun SauceSegmentedTabs(
    labels: List<String>,
    selectedIndex: Int,
    onSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    glass: Boolean = false,
) {
    require(labels.size in 2..3) { "Segmented tabs require two or three labels" }
    require(selectedIndex in labels.indices) { "Selected tab must exist" }
    val colors = SauceTheme.colors
    val haptics = rememberSauceHaptics()
    val select: (Int) -> Unit = { index ->
        if (index != selectedIndex) {
            haptics.selection()
            onSelected(index)
        }
    }
    val focus = remember(labels.size) { List(labels.size) { FocusRequester() } }
    val visibility = remember(labels.size) { List(labels.size) { BringIntoViewRequester() } }
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val textMeasurer = rememberTextMeasurer()
    val labelStyle = MaterialTheme.typography.labelLarge
    val density = LocalDensity.current
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val available = (maxWidth - SauceSpacing.extraSmall * (labels.size + 1)) / labels.size
        val labelWidths = labels.map { label ->
            with(density) { textMeasurer.measure(label, labelStyle, softWrap = false).size.width.toDp() } + 1.dp
        }
        val scroll = labelWidths.any { width ->
            maxOf(width + SauceSpacing.medium * 2, SauceSizes.touchTarget) > available
        }
        LaunchedEffect(selectedIndex, scroll, maxWidth) {
            if (scroll) {
                withFrameNanos { }
                visibility[selectedIndex].bringIntoView()
            }
        }
        val position = animateFloatAsState(selectedIndex.toFloat(), SauceMotion.resize(), label = "Segment")
        val lens = rememberGlassTabIndicator(labels.size, position)
        // A stationary focus ring or ripple on the old segment would cover the moving label.
        val moving by remember(lens, selectedIndex) { derivedStateOf { lens.value != selectedIndex.toFloat() } }
        val surface = if (glass) {
            Modifier.sauceLiquidGlassSurface(SauceShapes.button, shadowElevation = 0.dp, showSpecularHighlight = false, overPhoto = true)
        } else {
            Modifier.clip(SauceShapes.button).background(colors.surfaceSubtle)
                .border(1.dp, colors.border, SauceShapes.button)
        }
        Row(
            Modifier.fillMaxWidth().then(surface)
                .padding(SauceSpacing.extraSmall)
                .then(if (scroll) Modifier.horizontalScroll(rememberScrollState()) else Modifier)
                .height(IntrinsicSize.Min).selectableGroup()
                .glassIndicator(lens, selectedIndex, select, enabled, outlined = true, filled = glass),
            horizontalArrangement = Arrangement.spacedBy(SauceSpacing.extraSmall),
        ) {
            labels.forEachIndexed { index, label ->
                val selected = index == selectedIndex
                val interactions = remember { MutableInteractionSource() }
                Box(
                    (if (scroll) Modifier.width(IntrinsicSize.Max).widthIn(min = SauceSizes.touchTarget) else Modifier.weight(1f))
                        .tabBounds(lens.bounds, index).fillMaxHeight().heightIn(min = SauceSizes.touchTarget)
                        .clip(SauceShapes.button)
                        .sauceFocusOutline(
                            interactions, SauceShapes.button, if (glass && selected) colors.onAction else colors.action,
                            enabled && (!glass || !moving),
                        )
                        .bringIntoViewRequester(visibility[index])
                        .focusRequester(focus[index])
                        .tabArrowNavigation(index, focus, enabled, rtl, onSelected = select)
                        .selectable(selected, enabled = enabled, role = Role.Tab,
                            interactionSource = interactions,
                            indication = if (glass && selected) null else androidx.compose.material3.ripple(),
                            onClick = { select(index) })
                        .padding(horizontal = SauceSpacing.medium, vertical = SauceSpacing.small),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        label,
                        modifier = Modifier.width(labelWidths[index]).then(
                            if (glass && enabled) Modifier.glassLabelContrast(lens, index, selectedIndex) else Modifier,
                        ),
                        style = labelStyle,
                        softWrap = false,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        color = when {
                            !enabled -> colors.disabledContent
                            glass -> if (selected) colors.onAction else colors.textPrimary
                            else -> lerp(colors.textSecondary, colors.onActionSoft, (1f - abs(lens.value - index)).coerceIn(0f, 1f))
                        },
                    )
                }
            }
        }
    }
}
