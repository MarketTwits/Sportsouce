package com.markettwits.core_ui.items.image

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.runtime.mutableStateOf
import com.markettwits.core_ui.items.components.navigation.SauceLazyColumn
import kotlin.test.assertEquals
import kotlinx.coroutines.runBlocking
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.use
import com.markettwits.core_ui.items.components.navigation.SauceLazyVerticalGrid
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalComposeUiApi::class)
class PosterScrollTest {
    @Test fun cardPaddingDoesNotMakeAnUnseenPosterVisible() {
        val state = LazyGridState()
        val positions = mutableMapOf<Int, () -> ImageViewport>()
        ImageComposeScene(360, 405) {
            val posters = rememberPosterViewport(state, itemVerticalPadding = 10.dp)
            SauceLazyVerticalGrid(columns = GridCells.Fixed(1), state = state) {
                items(5, key = { it }) { index ->
                    posters.Item(index, previousKey = index - 1, nextKey = index + 1) {
                        positions[index] = checkNotNull(LocalImageViewport.current)
                        Box(Modifier.height(200.dp))
                    }
                }
            }
        }.use { scene ->
            scene.render(System.nanoTime()).close()
            assertEquals(ImageViewport.Visible, positions.getValue(1)())
            assertEquals(ImageViewport.Ahead, positions.getValue(2)())
            runBlocking {
                state.scroll {
                    scrollBy(2f)
                    assertEquals(ImageViewport.Ahead, positions.getValue(2)())
                    scrollBy(4f)
                    assertEquals(ImageViewport.Visible, positions.getValue(2)())
                    scrollBy(185f)
                    assertEquals(ImageViewport.Hidden, positions.getValue(0)())
                }
            }
        }
    }

    @Test fun slowBoundaryAndInPlaceFastMotion() = grid { state ->
        val tracker = PosterScrollTracker()
        state.dispatchRawDelta(192f)
        assertFalse(tracker.update(state.layoutInfo, 0))
        val old = state.layoutInfo.visibleItemsInfo.first().key
        state.dispatchRawDelta(12f)
        assertTrue(state.layoutInfo.visibleItemsInfo.none { it.key == old })
        assertFalse(tracker.update(state.layoutInfo, 16_000), "A row left at 1.25 screens/s")
        state.dispatchRawDelta(60f)
        assertTrue(tracker.update(state.layoutInfo, 32_000), "Fast within a single row")
        state.dispatchRawDelta(-24f)
        assertTrue(tracker.update(state.layoutInfo, 48_000), "Reversal inside hysteresis")
        state.dispatchRawDelta(-10f)
        assertFalse(tracker.update(state.layoutInfo, 64_000))
        state.dispatchRawDelta(24f)
        assertFalse(tracker.update(state.layoutInfo, 80_000))
    }

    @Test fun jumpStopAndRestart() = grid { state ->
        val tracker = PosterScrollTracker()
        assertFalse(tracker.update(state.layoutInfo, 0))
        state.dispatchRawDelta(1100f)
        assertTrue(tracker.update(state.layoutInfo, 16_000))
        assertFalse(tracker.update(null, 32_000))
        state.dispatchRawDelta(-850f)
        assertFalse(tracker.update(state.layoutInfo, 48_000))
    }

    @Test fun listKeepsOneNeighbourAndDropsItOnReversalAndTabExit() {
        val list = LazyListState()
        val keys = (30..45).toList()
        val enabled = mutableStateOf(true)
        val positions = mutableMapOf<Int, () -> ImageViewport>()
        ImageComposeScene(360, 600) {
            val posters = rememberPosterViewport(list, enabled.value)
            SauceLazyColumn(state = list) {
                item { Box(Modifier.height(100.dp)) }
                items(keys.size, key = { keys[it] }) { index ->
                    posters.Item(keys, index, key = { it }) {
                        positions[index] = checkNotNull(LocalImageViewport.current)
                        Box(Modifier.height(200.dp))
                    }
                }
            }
        }.use { scene ->
            fun render() = scene.render(System.nanoTime()).close()
            render()
            assertEquals(ImageViewport.Visible, positions.getValue(0)())
            val tracker = PosterScrollTracker()
            assertFalse(tracker.updateList(list.layoutInfo, 0))
            runBlocking {
                list.scroll {
                    scrollBy(150f)
                    render()
                    assertTrue(tracker.updateList(list.layoutInfo, 16_000))
                    scrollBy(-100f)
                    assertEquals(ImageViewport.Hidden, positions.getValue(3)())
                }
                render()
                list.scroll {
                    scrollBy(1f)
                    assertEquals(ImageViewport.Ahead, positions.getValue(3)())
                    scrollBy(-1f)
                    assertEquals(ImageViewport.Hidden, positions.getValue(3)())
                }
            }
            assertEquals(ImageViewport.Hidden, positions.getValue(3)())
            enabled.value = false
            render()
            assertEquals(ImageViewport.Hidden, positions.getValue(0)())
            enabled.value = true
            render()
            assertEquals(ImageViewport.Visible, positions.getValue(0)())
        }
    }

    private fun grid(check: (LazyGridState) -> Unit) {
        val state = LazyGridState()
        ImageComposeScene(360, 600) {
            SauceLazyVerticalGrid(columns = GridCells.Fixed(1), state = state) {
                items(30, key = { it }) { Box(Modifier.height(200.dp)) }
            }
        }.use { scene ->
            scene.render(System.nanoTime()).close()
            check(state)
        }
    }
}
