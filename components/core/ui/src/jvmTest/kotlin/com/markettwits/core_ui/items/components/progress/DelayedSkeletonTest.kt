package com.markettwits.core_ui.items.components.progress

import com.markettwits.core_ui.items.theme.LocalWebRendering
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.semantics.*
import androidx.compose.ui.use
import com.markettwits.core_ui.items.theme.SauceTheme
import kotlin.test.*

@OptIn(ExperimentalComposeUiApi::class)
class DelayedSkeletonTest {
    @Test
    fun onlyTheLoadingLayerWaitsAndItFadesInOnce() {
        var loading by mutableStateOf(true)
        ImageComposeScene(120, 120) {
            Box(Modifier.fillMaxSize().background(Color.Black)) {
                SauceSkeletonGroup(active = loading, contentDescription = "Загрузка списка") {
                    Box(Modifier.fillMaxSize().background(if (loading) Color.White else Color.Blue))
                }
            }
        }.use { scene ->
            scene.pixel(0)
            scene.pixel(1)
            assertEquals(Color.Black, scene.pixel(179))
            assertFalse(scene.loading())
            scene.pixel(182)
            scene.pixel(183)
            val midway = scene.pixel(233)
            assertTrue(scene.loading())
            assertTrue(midway.red > 0f && midway.red < 1f, "Expected partial opacity, got $midway")
            assertEquals(Color.White, scene.pixel(284))
            loading = false
            assertEquals(Color.Blue, scene.pixel(285))
            assertFalse(scene.loading())
        }
    }

    @Test
    fun fastSuccessEmptyAndFailureNeverRevealTheSkeletonEvenAfterTheOldDeadline() {
        for (result in listOf("Карточка", "Список пуст", "Ошибка")) {
            for (arrival in listOf(0L, 50L, 179L, 181L, 240L, 600L)) {
                var response by mutableStateOf<String?>(null)
                ImageComposeScene(320, 200) {
                    SauceTheme {
                        val value = response
                        if (value == null) SauceSkeletonGroup { SauceSkeleton(Modifier.fillMaxSize()) }
                        else Text(value)
                    }
                }.use { scene ->
                    scene.pixel(0)
                    if (arrival > 0) scene.pixel(1)
                    if (arrival > 182) {
                        scene.pixel(182)
                        scene.pixel(183)
                    }
                    scene.pixel(arrival)
                    if (arrival < 180) assertFalse(scene.loading())
                    response = result
                    scene.pixel(arrival + 1)
                    assertTrue(scene.nodes().any { node ->
                        node.config.getOrNull(SemanticsProperties.Text).orEmpty().any { it.text == result }
                    }, "Missing first result frame at $arrival ms")
                    assertFalse(scene.loading())
                    scene.pixel(arrival + 500)
                    assertFalse(scene.loading())
                }
            }
        }
    }

    @Test
    fun mixedListKeepsControlsAndResetsItsDeadlineWhenTheRequestChanges() {
        var request by mutableIntStateOf(1)
        var loading by mutableStateOf(true)
        ImageComposeScene(240, 240) {
            SauceTheme {
                SauceSkeletonRegion(loading, "Загрузка списка", requestKey = request) { reveal ->
                    Text("Фильтры")
                    if (reveal != null) SauceSkeleton(reveal.fillMaxSize())
                }
            }
        }.use { scene ->
            scene.pixel(0)
            scene.pixel(1)
            assertTrue(scene.nodes().any { it.config.contains(SemanticsProperties.Text) })
            scene.pixel(150)
            request++
            scene.pixel(151)
            scene.pixel(152)
            scene.pixel(220)
            assertFalse(scene.loading())
            scene.pixel(350)
            scene.pixel(370)
            assertTrue(scene.loading())
            loading = false
            scene.pixel(371)
            assertFalse(scene.loading())
            loading = true
            scene.pixel(372)
            assertFalse(scene.loading())
        }
    }

    @Test
    fun webHighlightMovesInsideTheClippedShape() {
        val progress = mutableFloatStateOf(0f)
        ImageComposeScene(120, 120) {
            SauceTheme {
                CompositionLocalProvider(LocalWebRendering provides true, LocalSauceShimmerProgress provides progress) {
                    Box(Modifier.fillMaxSize().background(Color.White)) {
                        SauceSkeleton(Modifier.fillMaxSize(), androidx.compose.foundation.shape.CircleShape)
                    }
                }
            }
        }.use { scene ->
            scene.pixel(0)
            val base = scene.pixel(16)
            progress.floatValue = .5f
            assertNotEquals(base, scene.pixel(32))
            scene.render(48_000_000L).use {
                assertEquals(Color.White, it.toComposeImageBitmap().toPixelMap()[1, 1])
            }
            progress.floatValue = 1f
            assertEquals(base, scene.pixel(64))
        }
    }

    private fun ImageComposeScene.pixel(millis: Long): Color = render(millis * 1_000_000L).use {
        it.toComposeImageBitmap().toPixelMap()[60, 60]
    }

    private fun ImageComposeScene.nodes(): List<SemanticsNode> {
        fun walk(node: SemanticsNode): List<SemanticsNode> = listOf(node) + node.children.flatMap(::walk)
        return semanticsOwners.flatMap { walk(it.unmergedRootSemanticsNode) }
    }

    private fun ImageComposeScene.loading() = nodes().any { it.config.contains(SemanticsProperties.ProgressBarRangeInfo) }
}
