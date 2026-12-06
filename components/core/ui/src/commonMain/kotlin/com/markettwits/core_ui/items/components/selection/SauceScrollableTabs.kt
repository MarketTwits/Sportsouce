package com.markettwits.core_ui.items.components.selection

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.*
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.markettwits.core_ui.items.components.focus.sauceFocusOutline
import com.markettwits.core_ui.items.theme.*

/** Navigation tabs. Equal-width rows wrap when the labels need more room. */
@Composable
fun SauceScrollableTabs(
    labels: List<String>,
    selectedIndex: Int,
    onSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingContent: (@Composable (Int) -> Unit)? = null,
    trailingContent: (@Composable (Int) -> Unit)? = null,
    compact: Boolean = false,
    equalWidth: Boolean = false,
) {
    require(labels.isNotEmpty() && selectedIndex in labels.indices) { "Selected tab must exist" }
    val colors = SauceTheme.colors
    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val labelStyle = if (equalWidth && compact) MaterialTheme.typography.labelMedium.copy(letterSpacing = 0.sp)
        else MaterialTheme.typography.bodyMedium
    val horizontalPadding = when {
        equalWidth && compact -> 1.dp
        compact -> SauceSpacing.medium
        else -> SauceSpacing.large
    }
    val verticalPadding = if (equalWidth && compact) SauceSpacing.small else SauceSpacing.medium
    val tabMinHeight = maxOf(SauceSizes.touchTarget,
        with(density) { labelStyle.lineHeight.toDp() } + verticalPadding * 2)
    val focus = remember(labels.size) { List(labels.size) { FocusRequester() } }
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val indicator: @Composable TabIndicatorScope.(Int) -> Unit = { index ->
        TabRowDefaults.SecondaryIndicator(
            Modifier.tabIndicatorOffset(index, matchContentSize = false),
            height = 2.dp, color = if (enabled) colors.action else colors.disabledContent,
        )
    }
    val tab: @Composable (Int, Int) -> Unit = { index, columns ->
        val label = labels[index]
        val selected = index == selectedIndex
        val style = labelStyle.copy(
            fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal)
        // Give text finite bounds inside the horizontal scroller.
        val labelModifier = if (equalWidth) Modifier else Modifier.width(with(density) {
            textMeasurer.measure(label, style, softWrap = false, maxLines = 1).size.width.toDp()
        } + 1.dp)
        val interactions = remember { MutableInteractionSource() }
        Tab(
            selected = selected,
            enabled = enabled,
            onClick = { if (!selected) onSelected(index) },
            selectedContentColor = if (enabled) colors.action else colors.disabledContent,
            unselectedContentColor = if (enabled) colors.textMuted else colors.disabledContent,
            interactionSource = interactions,
            modifier = Modifier.heightIn(min = tabMinHeight)
                .sauceFocusOutline(interactions, SauceShapes.field, colors.action, enabled)
                .focusRequester(focus[index])
                .onPreviewKeyEvent { event ->
                    val direction = when (event.key) {
                        Key.DirectionRight -> if (rtl) -1 else 1
                        Key.DirectionLeft -> if (rtl) 1 else -1
                        Key.DirectionUp -> if (columns < labels.size) -columns else 0
                        Key.DirectionDown -> if (columns < labels.size) columns else 0
                        else -> 0
                    }
                    if (enabled && direction != 0) {
                        if (event.type == KeyEventType.KeyDown) {
                            val next = (index + direction + labels.size) % labels.size
                            focus[next].requestFocus()
                            onSelected(next)
                        }
                        true
                    } else false
                },
        ) {
            Row(Modifier.padding(horizontal = horizontalPadding, vertical = verticalPadding),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(SauceSpacing.small)) {
                leadingContent?.invoke(index)
                Text(label, modifier = labelModifier, style = style,
                    maxLines = if (equalWidth) Int.MAX_VALUE else 1, softWrap = equalWidth,
                    textAlign = if (equalWidth) TextAlign.Center else null)
                trailingContent?.invoke(index)
            }
        }
    }

    if (equalWidth) {
        BoxWithConstraints(modifier.fillMaxWidth()) {
            val minimumTabWidth = with(density) {
                val selectedStyle = labelStyle.copy(fontWeight = FontWeight.Medium)
                val widestLabel = labels.maxOf {
                    textMeasurer.measure(it, selectedStyle, softWrap = false).size.width.toDp()
                }
                maxOf(SauceSizes.touchTarget, widestLabel + horizontalPadding * 2)
            }
            val columns = (labels.size downTo 1).firstOrNull {
                labels.size % it == 0 && minimumTabWidth * it <= maxWidth
            } ?: 1
            Column {
                labels.indices.chunked(columns).forEach { row ->
                    val rowSelection = row.indexOf(selectedIndex)
                    SecondaryTabRow(
                        selectedTabIndex = rowSelection.coerceAtLeast(0),
                        containerColor = Color.Transparent,
                        contentColor = colors.textSecondary,
                        divider = {},
                        indicator = { if (rowSelection >= 0) indicator(rowSelection) },
                    ) {
                        row.forEach { tab(it, columns) }
                    }
                }
            }
        }
    } else {
        SecondaryScrollableTabRow(
            modifier = modifier.heightIn(min = SauceSizes.touchTarget),
            selectedTabIndex = selectedIndex,
            edgePadding = 0.dp,
            minTabWidth = if (compact) SauceSizes.touchTarget else TabRowDefaults.ScrollableTabRowMinTabWidth,
            divider = {},
            containerColor = Color.Transparent,
            contentColor = colors.textSecondary,
            indicator = { indicator(selectedIndex) },
        ) {
            labels.indices.forEach { tab(it, labels.size) }
        }
    }
}
