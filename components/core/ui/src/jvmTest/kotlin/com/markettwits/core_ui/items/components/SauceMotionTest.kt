package com.markettwits.core_ui.items.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.*
import androidx.compose.ui.unit.dp
import com.markettwits.core_ui.items.theme.SauceExpansion
import com.markettwits.core_ui.items.theme.rememberSauceEntrance
import kotlinx.coroutines.Dispatchers
import kotlin.test.*

@OptIn(ExperimentalComposeUiApi::class)
class SauceMotionTest {
    @Test
    fun returningToASavedScreenDoesNotReplayItsEntrance() {
        var visible by mutableStateOf(true)
        var ready by mutableStateOf(false)
        lateinit var progress: State<Float>
        ImageComposeScene(320, 480) {
            val holder = rememberSaveableStateHolder()
            if (visible) holder.SaveableStateProvider("detail") {
                progress = rememberSauceEntrance(42, ready)
            }
        }.use { scene ->
            var time = System.nanoTime()
            fun frame() { time += 20_000_000; scene.render(time).close() }
            repeat(3) { frame() }
            assertEquals(0f, progress.value)
            ready = true
            repeat(6) { frame() }
            assertTrue(progress.value > 0f && progress.value < 1f)
            visible = false
            repeat(3) { frame() }
            visible = true
            frame()
            assertEquals(1f, progress.value)
        }
    }

    @Test
    fun zeroDurationSkipsEntranceAndSettlesExpandedContent() {
        val zero = object : MotionDurationScale { override val scaleFactor = 0f }
        var expanded by mutableStateOf(false)
        lateinit var progress: State<Float>
        var present = false
        ImageComposeScene(320, 480, coroutineContext = Dispatchers.Unconfined + zero) {
            progress = rememberSauceEntrance()
            SauceExpansion(expanded) {
                Box(Modifier.size(80.dp))
                DisposableEffect(Unit) {
                    present = true
                    onDispose { present = false }
                }
            }
        }.use { scene ->
            var time = System.nanoTime()
            fun frame() { time += 16_000_000; scene.render(time).close() }
            frame()
            assertEquals(1f, progress.value)
            expanded = true
            repeat(4) { frame() }
            assertTrue(present)
            expanded = false
            repeat(4) { frame() }
            assertFalse(present)
        }
    }
}
