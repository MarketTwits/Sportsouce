package com.markettwits.core_ui.items.components

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.WindowInfo
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.use
import androidx.window.core.layout.WindowSizeClass.Companion.WIDTH_DP_MEDIUM_LOWER_BOUND
import com.markettwits.core_ui.items.window.currentWindowSizeClass
import com.markettwits.core_ui.items.window.isLarge
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalComposeUiApi::class)
class AdaptiveWindowLayoutTest {
    @Test
    fun aResizedWindowPreservesTheThresholdsForFiltersAndWideLayouts() {
        var size by mutableStateOf(IntSize.Zero)
        val window = object : WindowInfo {
            override val isWindowFocused = true
            override val containerSize get() = size
        }
        var layout = false to false
        ImageComposeScene(width = 360, height = 180) {
            CompositionLocalProvider(LocalWindowInfo provides window) {
                val sizeClass = currentWindowSizeClass()
                val wideLayout = sizeClass.isLarge
                SideEffect {
                    layout = sizeClass.isWidthAtLeastBreakpoint(WIDTH_DP_MEDIUM_LOWER_BOUND) to wideLayout
                }
            }
        }.use { scene ->
            val cases = listOf(
                IntSize(599, 900) to (false to false),
                IntSize(600, 900) to (true to false),
                IntSize(839, 900) to (true to false),
                IntSize(840, 599) to (true to false),
                IntSize(840, 600) to (true to true),
                IntSize(1600, 900) to (true to true),
                IntSize(920, 420) to (true to false),
                IntSize(390, 844) to (false to false),
            )
            for ((windowSize, expected) in cases) {
                size = windowSize
                val now = System.nanoTime()
                repeat(3) { scene.render(now + it * 100_000_000L).close() }
                assertEquals(expected, layout, "Window size $windowSize")
            }
        }
    }
}
