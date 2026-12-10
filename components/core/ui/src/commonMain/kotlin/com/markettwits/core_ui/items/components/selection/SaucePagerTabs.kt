package com.markettwits.core_ui.items.components.selection

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.markettwits.core_ui.items.components.focus.sauceFocusOutline
import com.markettwits.core_ui.items.components.topbar.SauceTopBarSection
import com.markettwits.core_ui.items.components.topbar.sauceLiquidGlassSurface
import com.markettwits.core_ui.items.screens.AdaptivePane
import com.markettwits.core_ui.items.theme.SauceMotion
import com.markettwits.core_ui.items.theme.SauceShapes
import com.markettwits.core_ui.items.theme.SauceTheme
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Places [tabs] as a floating liquid-glass pill over [content] while reporting
 * the pill's height so initial scroll content clears the overlay.
 */
@Composable
fun SauceFloatingTabsBox(
    modifier: Modifier = Modifier,
    topBarPadding: Dp = 0.dp,
    topGap: Dp = 4.dp,
    tabs: @Composable () -> Unit,
    content: @Composable (topContentPadding: Dp) -> Unit,
) {
    val density = LocalDensity.current
    var tabBarHeight by remember { mutableStateOf(56.dp) }
    Box(modifier.fillMaxSize()) {
        content(topBarPadding + tabBarHeight)
        SauceTopBarSection(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = topBarPadding),
            floating = true,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .onSizeChanged {
                        if (it.height > 0) tabBarHeight = with(density) { it.height.toDp() }
                    }
                    .padding(top = topGap),
            ) {
                AdaptivePane(fillHeight = false) {
                    tabs()
                }
            }
        }
    }
}

/**
 * A glass tab strip with an indicator driven by the pager's continuous position.
 * Compact strips are centered at their content width. Both widths scroll when the tabs overflow.
 */
@Composable
fun SaucePagerTabs(
    labels: List<String>,
    pagerState: PagerState,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    trailingContent: (@Composable (Int) -> Unit)? = null,
) {
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    val maxIndex = (labels.size - 1).coerceAtLeast(0)
    val selectedIndex = pagerState.currentPage.coerceIn(0, maxIndex)
    val pagePosition = remember(pagerState, labels.size) {
        derivedStateOf { (pagerState.currentPage + pagerState.currentPageOffsetFraction).coerceIn(0f, maxIndex.toFloat()) }
    }
    GlassTabs(
        labels = labels,
        selectedIndex = selectedIndex,
        centeredIndex = selectedIndex,
        position = pagePosition,
        select = { index ->
            if (pagerState.targetPage != index) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                scope.launch {
                    pagerState.animateScrollToPage(index, animationSpec = spring(stiffness = Spring.StiffnessMedium))
                }
            }
        },
        modifier = modifier,
        compact = compact,
        trailingContent = trailingContent,
    )
}

/** The same glass tab strip for content that does not use a pager. */
@Composable
fun SauceGlassTabs(
    labels: List<String>,
    selectedIndex: Int,
    onSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    trailingContent: (@Composable (Int) -> Unit)? = null,
) {
    val coercedIndex = if (labels.isEmpty()) selectedIndex else selectedIndex.coerceIn(0, labels.lastIndex)
    val position = animateFloatAsState(
        coercedIndex.toFloat(),
        tween(SauceMotion.feedbackMillis, easing = SauceMotion.feedbackEasing),
    )
    val haptics = LocalHapticFeedback.current
    GlassTabs(
        labels = labels,
        selectedIndex = coercedIndex,
        centeredIndex = coercedIndex,
        position = position,
        select = { index ->
            if (index != coercedIndex) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onSelected(index)
            }
        },
        modifier = modifier,
        compact = compact,
        trailingContent = trailingContent,
    )
}

@Composable
private fun GlassTabs(
    labels: List<String>,
    selectedIndex: Int,
    centeredIndex: Int,
    position: State<Float>,
    select: (Int) -> Unit,
    modifier: Modifier,
    compact: Boolean,
    trailingContent: (@Composable (Int) -> Unit)?,
) {
    require(selectedIndex in labels.indices) { "Selected tab must exist" }
    val colors = SauceTheme.colors
    val scrollState = rememberScrollState()
    val tabBounds = remember(labels.size) { List<Rect?>(labels.size) { null }.toMutableStateList() }
    val focus = remember(labels.size) { List(labels.size) { FocusRequester() } }
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    LaunchedEffect(centeredIndex, tabBounds, rtl) {
        snapshotFlow {
            val bounds = tabBounds.getOrNull(centeredIndex)
            val viewport = scrollState.viewportSize
            if (bounds == null || viewport == 0) null
            else {
                val centered = (bounds.center.x - viewport / 2f).roundToInt()
                val logicalOffset = if (rtl) scrollState.maxValue - centered else centered
                logicalOffset.coerceIn(0, scrollState.maxValue)
            }
        }.collectLatest { centered ->
            if (centered != null) scrollState.animateScrollTo(
                centered,
                tween(SauceMotion.feedbackMillis, easing = SauceMotion.feedbackEasing),
            )
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        val capsuleShape = SauceShapes.button
        val canScrollLeft by remember(scrollState, rtl) {
            derivedStateOf { if (rtl) scrollState.canScrollForward else scrollState.canScrollBackward }
        }
        val canScrollRight by remember(scrollState, rtl) {
            derivedStateOf { if (rtl) scrollState.canScrollBackward else scrollState.canScrollForward }
        }
        val hasEdgeFade = canScrollLeft || canScrollRight
        BoxWithConstraints(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .then(if (compact) Modifier else Modifier.fillMaxWidth())
                .sauceLiquidGlassSurface(shape = capsuleShape, shadowElevation = 2.dp)
                .padding(4.dp),
        ) {
            Row(
                modifier = Modifier
                    .clip(capsuleShape)
                    .then(
                        if (hasEdgeFade) {
                            Modifier
                                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                                .drawWithContent {
                                    drawContent()
                                    val fadeWidth = 18.dp.toPx().coerceAtMost(size.width / 4f)
                                    if (fadeWidth > 0f && size.width > 0f) {
                                        val leftFrac = (fadeWidth / size.width).coerceIn(0f, 0.45f)
                                        val rightFrac = (1f - leftFrac).coerceIn(0.55f, 1f)
                                        val startColor = if (canScrollLeft) Color.Transparent else Color.Black
                                        val endColor = if (canScrollRight) Color.Transparent else Color.Black
                                        drawRect(
                                            brush = Brush.horizontalGradient(
                                                0f to startColor,
                                                leftFrac to Color.Black,
                                                rightFrac to Color.Black,
                                                1f to endColor,
                                            ),
                                            blendMode = BlendMode.DstIn,
                                        )
                                    }
                                }
                        } else Modifier
                    )
                    .horizontalScroll(scrollState)
                    .then(if (compact) Modifier else Modifier.widthIn(min = maxWidth))
                    .drawBehind {
                        val pagePosition = position.value.coerceIn(0f, labels.lastIndex.toFloat())
                        val startIndex = pagePosition.toInt()
                        val start = tabBounds[startIndex] ?: return@drawBehind
                        val end = tabBounds.getOrNull(startIndex + 1) ?: start
                        val fraction = pagePosition - startIndex
                        val left = lerp(start.left, end.left, fraction)
                        val top = lerp(start.top, end.top, fraction)
                        val width = lerp(start.width, end.width, fraction)
                        val height = lerp(start.height, end.height, fraction)
                        drawRoundRect(
                            color = colors.actionSoft.copy(alpha = .92f),
                            topLeft = Offset(left, top),
                            size = Size(width, height),
                            cornerRadius = CornerRadius(height / 2),
                        )
                    }
                    .selectableGroup(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                labels.forEachIndexed { index, label ->
                    val selected = index == selectedIndex
                    val interactions = remember(index) { MutableInteractionSource() }
                    Box(
                        modifier = Modifier
                            .onPlaced { coordinates ->
                                val position = coordinates.positionInParent()
                                tabBounds[index] = Rect(
                                    position,
                                    Size(coordinates.size.width.toFloat(), coordinates.size.height.toFloat()),
                                )
                            }
                            .heightIn(min = 36.dp)
                            .clip(capsuleShape)
                            .sauceFocusOutline(interactions, capsuleShape, colors.action)
                            .focusRequester(focus[index])
                            .tabArrowNavigation(index, focus, enabled = true, rtl = rtl, onSelected = select)
                            .selectable(
                                selected = selected,
                                role = Role.Tab,
                                interactionSource = interactions,
                                indication = ripple(bounded = true, color = colors.action),
                                onClick = { select(index) },
                            )
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            val emphasis = (1f - abs(position.value - index)).coerceAtLeast(0f)
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                                color = lerp(colors.textPrimary, colors.onActionSoft, emphasis),
                                maxLines = 1,
                                softWrap = false,
                            )
                            trailingContent?.invoke(index)
                        }
                    }
                }
            }
        }
    }
}
