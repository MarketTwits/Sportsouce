/*
 * Copyright (c) 2021 onebone <me@onebone.me>
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND,
 * EXPRESS OR IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF
 * MERCHANTABILITY, FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT.
 * IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM,
 * DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR
 * OTHERWISE, ARISING FROM, OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE
 * OR OTHER DEALINGS IN THE SOFTWARE.
 */

package com.markettwits.core_ui.items.components.toolbar

import androidx.compose.foundation.gestures.ScrollableDefaults
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.CompositionLocalProvider
import com.markettwits.core_ui.items.components.topbar.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.SaverScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.ParentDataModifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntSize
import kotlin.math.max
import kotlin.math.roundToInt

@Stable
class CollapsingToolbarScaffoldState(
    val toolbarState: CollapsingToolbarState,
    initialOffsetY: Int = 0
) {
	val offsetY: Int by derivedStateOf { hiddenOffset.roundToInt() }
	internal var hiddenOffset by mutableFloatStateOf(initialOffsetY.toFloat())
		private set

	private var offsetLimit: Int? = null

	internal fun updateOffsetLimit(limit: Int) {
		val previousLimit = offsetLimit
		if (previousLimit == limit) return
		val offset = if (previousLimit != null && previousLimit > 0) {
			hiddenOffset * limit / previousLimit
		} else hiddenOffset
		hiddenOffset = offset.coerceIn(-limit.toFloat(), 0f)
		offsetLimit = limit
	}

	internal fun dispatchOffsetDelta(delta: Float): Float {
		val consumed = delta.coerceIn(-toolbarState.minHeight - hiddenOffset, -hiddenOffset)
		hiddenOffset += consumed
		return consumed
	}
}

private class CollapsingToolbarScaffoldStateSaver :
	Saver<CollapsingToolbarScaffoldState, List<Any>> {
	override fun restore(value: List<Any>): CollapsingToolbarScaffoldState =
		CollapsingToolbarScaffoldState(
			CollapsingToolbarState(value[0] as Int),
			value[1] as Int
		)

	override fun SaverScope.save(value: CollapsingToolbarScaffoldState): List<Any> =
		listOf(
			value.toolbarState.height,
			value.offsetY
		)
}

@Composable
fun rememberCollapsingToolbarScaffoldState(
	toolbarState: CollapsingToolbarState = rememberCollapsingToolbarState()
): CollapsingToolbarScaffoldState {
	return rememberSaveable(toolbarState, saver = CollapsingToolbarScaffoldStateSaver()) {
		CollapsingToolbarScaffoldState(toolbarState)
	}
}

interface CollapsingToolbarScaffoldScope {
	@ExperimentalToolbarApi
	fun Modifier.align(alignment: Alignment): Modifier
}

@Composable
fun CollapsingToolbarScaffold(
    modifier: Modifier,
    state: CollapsingToolbarScaffoldState,
    scrollStrategy: ScrollStrategy,
    enabled: Boolean = true,
    toolbarModifier: Modifier = Modifier,
    toolbarClipToBounds: Boolean = true,
    toolbarGlassColor: Color = Color.Unspecified,
    toolbarGlassAlpha: Float = 1f,
    toolbarFloatingGlass: Boolean = false,
    shareToolbarBackdrop: Boolean = false,
    toolbarBackdrop: (DrawScope.() -> Unit)? = null,
    toolbar: @Composable CollapsingToolbarScope.() -> Unit,
    body: @Composable CollapsingToolbarScaffoldScope.() -> Unit
) {
	val flingBehavior = ScrollableDefaults.flingBehavior()
	val layoutDirection = LocalLayoutDirection.current
	val nestedScrollConnection = remember(scrollStrategy, state, flingBehavior) {
		ToolbarNestedScrollConnection(state, scrollStrategy, flingBehavior)
	}
	DisposableEffect(nestedScrollConnection, enabled) {
		onDispose { nestedScrollConnection.cancelSettling() }
	}

	val glass = rememberSauceTopBarState(
        floating = toolbarFloatingGlass,
        containerColor = toolbarGlassColor,
        shareBackdrop = shareToolbarBackdrop,
    )
	val toolbarState = state.toolbarState
	Layout(
		content = {
			CollapsingToolbar(
				modifier = toolbarModifier.then(
					if (toolbarFloatingGlass) {
						Modifier.sauceTopBarFloatingHost(
							state = glass,
							scrimAlpha = toolbarGlassAlpha,
						)
					} else Modifier
				),
				clipToBounds = toolbarClipToBounds && !toolbarFloatingGlass,
				collapsingToolbarState = toolbarState,
			) {
				CompositionLocalProvider(
					LocalInsideGlassTopBar provides true,
					LocalSauceTopBar provides glass,
				) { toolbar() }
			}

			CompositionLocalProvider(LocalSauceTopBar provides glass) {
				CollapsingToolbarScaffoldScopeInstance.body()
			}

			if (!toolbarFloatingGlass) {
				Box(
					Modifier.sauceTopBarGlass(
						state = glass,
						effectAlpha = toolbarGlassAlpha,
					),
				)
			}

			if (toolbarBackdrop != null) {
				Box(glass.sourceModifier(zIndex = -1f).drawBehind(toolbarBackdrop))
			}
		},
		modifier = modifier
			.then(
				if (enabled) {
					Modifier.nestedScroll(nestedScrollConnection)
				} else {
					Modifier
				}
			)
	) { measurables, constraints ->
		check(measurables.size >= 2) {
			"the number of children should be at least 2: toolbar, (at least one) body"
		}

		val toolbarConstraints = constraints.copy(
			minWidth = 0,
			minHeight = 0
		)
		val toolbarPlaceable = measurables[0].measure(toolbarConstraints)
		state.updateOffsetLimit(if (scrollStrategy == ScrollStrategy.ExitUntilCollapsed) 0 else toolbarState.minHeight)
		val offset = state.offsetY
		val bodyTop = (toolbarPlaceable.height + offset).coerceAtLeast(0)

		val bodyEnd = measurables.size -
			(if (toolbarBackdrop != null) 1 else 0) -
			(if (toolbarFloatingGlass) 0 else 1)
		val bodyMeasurables = measurables.subList(1, bodyEnd)
		val childrenAlignments = bodyMeasurables.map {
			(it.parentData as? ScaffoldParentData)?.alignment
		}
		val bodyPlaceables = bodyMeasurables.mapIndexed { index, measurable ->
			// Keep the bottom of the scroll viewport inside the scaffold as the app bar moves.
			// Overlays anchored to the scaffold still receive its full constraints.
			val height = if (constraints.hasBoundedHeight && childrenAlignments[index] == null) {
				(constraints.maxHeight - bodyTop).coerceAtLeast(0)
			} else constraints.maxHeight
			measurable.measure(Constraints(maxWidth = constraints.maxWidth, maxHeight = height))
		}

		val width = max(
			toolbarPlaceable.width,
			bodyPlaceables.maxOfOrNull { it.width } ?: 0
		).coerceIn(constraints.minWidth, constraints.maxWidth)
		val height = max(
			bodyTop,
			bodyPlaceables.indices.maxOfOrNull { index ->
				bodyPlaceables[index].height + if (childrenAlignments[index] == null) bodyTop else 0
			} ?: 0
		).coerceIn(constraints.minHeight, constraints.maxHeight)

		val toolbarMaterial = if (!toolbarFloatingGlass) {
			measurables[bodyEnd].measure(Constraints.fixed(toolbarPlaceable.width, toolbarPlaceable.height))
		} else null
		val backdrop = if (toolbarBackdrop != null) measurables.last().measure(Constraints.fixed(width, height)) else null
		layout(width, height) {
			backdrop?.place(0, 0)
			bodyPlaceables.forEachIndexed { index, placeable ->
				val alignment = childrenAlignments[index]

				if (alignment == null) {
					placeable.placeRelative(0, bodyTop)
				} else {
					val offset = alignment.align(
						size = IntSize(placeable.width, placeable.height),
						space = IntSize(width, height),
						layoutDirection = layoutDirection
					)
					placeable.place(offset)
				}
			}
			toolbarMaterial?.placeRelative(0, offset)
			toolbarPlaceable.placeRelative(0, offset)
		}
	}
}

internal object CollapsingToolbarScaffoldScopeInstance : CollapsingToolbarScaffoldScope {
	@ExperimentalToolbarApi
	override fun Modifier.align(alignment: Alignment): Modifier =
		this.then(ScaffoldChildAlignmentModifier(alignment))
}

private class ScaffoldChildAlignmentModifier(
	private val alignment: Alignment
) : ParentDataModifier {
	override fun Density.modifyParentData(parentData: Any?): Any {
		return (parentData as? ScaffoldParentData) ?: ScaffoldParentData(alignment)
	}
}

private data class ScaffoldParentData(
	var alignment: Alignment? = null
)
