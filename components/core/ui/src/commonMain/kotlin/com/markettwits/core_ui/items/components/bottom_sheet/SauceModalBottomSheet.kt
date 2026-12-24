package com.markettwits.core_ui.items.components.bottom_sheet

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.markettwits.core_ui.items.components.navigation.LocalNavigationViewport
import com.markettwits.core_ui.items.components.navigation.LocalScrollContentBottomPadding
import com.markettwits.core_ui.items.components.topbar.LocalOverlayBackdrop
import com.markettwits.core_ui.items.components.topbar.LocalSauceTopBar
import com.markettwits.core_ui.items.components.topbar.overlayBackdrop
import com.markettwits.core_ui.items.components.topbar.overlayGlass
import com.markettwits.core_ui.items.seasonal.PauseSeasonalMotion
import com.markettwits.core_ui.items.theme.LocalSauceEffects
import com.markettwits.core_ui.items.theme.SauceEffects
import com.markettwits.core_ui.items.theme.SauceMotion
import com.markettwits.core_ui.items.theme.SauceSizes

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun rememberSauceModalBottomSheetState(
    skipPartiallyExpanded: Boolean = false,
    confirmValueChange: (SheetValue) -> Boolean = { true },
): SheetState = rememberBottomSheetState(
    initialValue = SheetValue.Hidden,
    enabledValues = if (skipPartiallyExpanded) {
        setOf(SheetValue.Hidden, SheetValue.Expanded)
    } else {
        setOf(SheetValue.Hidden, SheetValue.PartiallyExpanded, SheetValue.Expanded)
    },
    confirmValueChange = confirmValueChange,
)

/** Shared modal host, including sheets with a feature-specific header or SheetState. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SauceModalBottomSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    sheetState: SheetState = rememberSauceModalBottomSheetState(),
    shape: Shape = BottomSheetDefaults.ExpandedShape,
    containerColor: Color = BottomSheetDefaults.ContainerColor,
    contentColor: Color = contentColorFor(containerColor),
    tonalElevation: Dp = 0.dp,
    scrimColor: Color = BottomSheetDefaults.ScrimColor,
    dragHandle: (@Composable () -> Unit)? = { DefaultDragHandle() },
    windowInsets: WindowInsets = WindowInsets.safeDrawing,
    // For bodies using Sauce scroll components: reserve the safe area in content, not outside the viewport.
    edgeToEdgeContent: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    PauseSeasonalMotion()
    val source = overlayBackdrop()
    val decorate = LocalSauceEffects.current != SauceEffects.Minimal && containerColor.alpha == 1f
    ModalBottomSheet(
        // Reserve the top safe area outside the moving surface. Applying it to the
        // content lets Material's offset-dependent inset consumption change the sheet
        // height, which changes its anchor again during an edge fling.
        modifier = Modifier.windowInsetsPadding(windowInsets.only(WindowInsetsSides.Top)).then(modifier),
        sheetState = sheetState,
        shape = shape,
        containerColor = containerColor,
        contentColor = contentColor,
        tonalElevation = tonalElevation,
        scrimColor = scrimColor,
        dragHandle = if (dragHandle == null || !decorate) dragHandle else {
            {
                val reveal = animateFloatAsState(
                    when (sheetState.targetValue) {
                        SheetValue.Hidden -> 0f
                        SheetValue.PartiallyExpanded -> .68f
                        SheetValue.Expanded -> 1f
                    },
                    SauceMotion.resize(), label = "Sheet glass",
                )
                Box {
                    // Material moves and clips this layer with the sheet. It contributes no height
                    // to the drag target or anchors and never samples the entire scrolling form.
                    Spacer(Modifier.matchParentSize().layout { measurable, constraints ->
                        val height = (SauceSizes.touchTarget * 3).roundToPx()
                        val layer = measurable.measure(Constraints.fixed(constraints.maxWidth, height))
                        layout(constraints.maxWidth, constraints.maxHeight) { layer.place(0, 0) }
                    }.overlayGlass(source, containerColor, header = true) { reveal.value })
                    CompositionLocalProvider(LocalSheetReveal provides reveal) { dragHandle() }
                }
            }
        },
        contentWindowInsets = { windowInsets.only(if (edgeToEdgeContent) WindowInsetsSides.Horizontal
            else WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom) },
        onDismissRequest = onDismissRequest,
    ) {
        CompositionLocalProvider(LocalNavigationViewport provides null, LocalSauceTopBar provides null,
            LocalOverlayBackdrop provides null,
            LocalScrollContentBottomPadding provides if (edgeToEdgeContent) windowInsets.asPaddingValues().calculateBottomPadding() else 0.dp) {
            content()
        }
    }
}
