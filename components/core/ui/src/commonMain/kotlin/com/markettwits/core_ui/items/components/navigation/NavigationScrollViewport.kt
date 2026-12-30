package com.markettwits.core_ui.items.components.navigation

import com.markettwits.core_ui.items.theme.LocalSauceEffects
import com.markettwits.core_ui.items.theme.SauceEffects
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.modifier.modifierLocalConsumer
import androidx.compose.ui.modifier.modifierLocalOf
import androidx.compose.ui.modifier.modifierLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.markettwits.core_ui.items.components.topbar.LocalSauceTopBar
import com.markettwits.core_ui.items.components.topbar.TopBarBounds
import com.markettwits.core_ui.items.components.topbar.TopBarViewport
import kotlin.math.roundToInt

// Full-height lists under the floating dock must restore their scroll limit on the first measure.
internal val LocalRestoreDockPadding = staticCompositionLocalOf { false }

private val LocalVerticalScrollOwner = modifierLocalOf { false }

/** Insets kept inside the outer scroll content, so its viewport can draw behind system bars. */
val LocalScrollContentBottomPadding = compositionLocalOf { 0.dp }

/** Only the outer vertical viewport owns the overlap; embedded scroll areas keep their size. */
@Composable
internal fun rememberNavigationScrollViewport(
    scroll: ScrollableState,
    reversed: Boolean,
    scrollUnderTopBar: Boolean = true,
): NavigationScrollViewport {
    val host = LocalNavigationViewport.current
    // Focus relocation must see the actual editable viewport, including the toolbar exclusion.
    val topHost = if (scrollUnderTopBar) LocalSauceTopBar.current else null
    val safeBottom = LocalScrollContentBottomPadding.current
    if (host == null && topHost == null && safeBottom == 0.dp) return NavigationScrollViewport(Modifier, 0.dp, 0.dp)
    val density = LocalDensity.current
    var hasScrollParent by remember { mutableStateOf(false) }
    var bounds by remember { mutableStateOf<NavigationViewportBounds?>(null) }
    var visibleTop by remember(topHost) { mutableFloatStateOf(Float.POSITIVE_INFINITY) }
    val root = host?.bounds
    val current = bounds
    val reachesNavigation = !hasScrollParent && root != null && current != null &&
        root.overlap > 0 && current.root === root.root &&
        current.rect.top < root.rect.bottom - root.overlap &&
        current.rect.bottom >= root.rect.bottom - root.overlap - 1f
    val extra = if (reachesNavigation) {
        (root.rect.bottom - current.rect.bottom).roundToInt().coerceIn(0, root.overlap)
    } else 0
    val initialDock = current == null && !hasScrollParent && LocalRestoreDockPadding.current
    val padding = if (root != null && (reachesNavigation || initialDock)) with(density) { root.overlap.toDp() } else 0.dp
    val top = topHost?.bounds
    val reachesTop = !hasScrollParent && top != null && current != null &&
        current.root === top.root && top.rect.height > 0 &&
        current.rect.bottom > top.rect.bottom && current.rect.top >= top.rect.top - 1f &&
        current.rect.left < top.rect.right && current.rect.right > top.rect.left
    val topExtra = if (reachesTop) (current.rect.top - top.rect.top).roundToInt().coerceAtLeast(0) else 0
    val topPadding = with(density) { topExtra.toDp() }
    val underlap = if (reachesTop && !topHost.floating && current.rect.top <= top.rect.bottom + 1f) {
        minOf(topExtra.toFloat(), with(density) { 30.dp.toPx() })
    } else 0f
    val modifier = Modifier
        .modifierLocalConsumer { hasScrollParent = LocalVerticalScrollOwner.current }
        .modifierLocalProvider(LocalVerticalScrollOwner) { true }
        .onGloballyPositioned { coordinates ->
            val position = coordinates.positionInRoot()
            bounds = NavigationViewportBounds(coordinates.findRootCoordinates(),
                Rect(position.x, position.y, position.x + coordinates.size.width, position.y + coordinates.size.height), 0)
        }
        // Draw into the feathered edge only when the scroll body touches the glass.
        // A pinned row between them still clips the raw content to its original slot.
        .then(when {
            underlap > 0f -> Modifier.drawWithContent { clipRect(top = -underlap) { this@drawWithContent.drawContent() } }
            reachesTop && !topHost.floating -> Modifier.clipToBounds()
            else -> Modifier
        })
        .layout { measurable, constraints ->
            val growTop = if (constraints.hasBoundedHeight) topExtra else 0
            val grow = if (constraints.hasBoundedHeight) extra + growTop else 0
            val child = measurable.measure(if (grow == 0) constraints else constraints.copy(
                minHeight = constraints.minHeight + grow,
                maxHeight = if (constraints.hasBoundedHeight) constraints.maxHeight + grow else constraints.maxHeight,
            ))
            // The parent slot stays safe for pinned siblings; only scrolling content draws under chrome.
            layout(child.width, (child.height - grow).coerceAtLeast(0)) { child.placeRelative(0, -growTop) }
        }
    // Minimal effects never consume a Haze source. Keep safe padding, skip the second bounds observer.
    val source = if (reachesTop && LocalSauceEffects.current != SauceEffects.Minimal) {
        val viewport = TopBarViewport(
            TopBarBounds(current.root, current.rect), maxOf(visibleTop, current.rect.top - underlap), scroll, reversed,
        )
        Modifier.onGloballyPositioned { visibleTop = it.boundsInRoot().top }
            .then(topHost.sourceModifier(viewport = viewport))
    } else Modifier
    val bottom = padding + if (!hasScrollParent) safeBottom else 0.dp
    return NavigationScrollViewport(
        modifier.then(source), bottom, topPadding,
        // The list can grow below its slot. Only the overlap inside the slot affects pinned actions.
        overlayBottomPadding = bottom - with(density) { extra.toDp() },
    )
}

internal class NavigationScrollViewport(
    val modifier: Modifier,
    val bottomPadding: Dp,
    val topPadding: Dp,
    val overlayBottomPadding: Dp = 0.dp,
)

@Composable
internal fun PaddingValues.withNavigationPadding(extra: Dp, topExtra: Dp = 0.dp): PaddingValues {
    if (extra == 0.dp && topExtra == 0.dp) return this
    val direction = LocalLayoutDirection.current
    return PaddingValues(
        start = calculateStartPadding(direction), top = calculateTopPadding() + topExtra,
        end = calculateEndPadding(direction), bottom = calculateBottomPadding() + extra,
    )
}
