package com.markettwits.core_ui.items.components

import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.Density
import com.markettwits.core_ui.items.components.status.SauceAnimatedCount
import com.markettwits.core_ui.items.components.topbar.SauceTopBarFilterButton
import com.markettwits.core_ui.items.theme.*
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalComposeUiApi::class)
class SauceAnimatedCountTest {
    @Test
    fun replacingAPagingListAnimatesFromTheLastVisibleTotal() {
        var count by mutableIntStateOf(391)
        var loading by mutableStateOf(false)
        val state = MutableTransitionState(count)
        ImageComposeScene(320, 80) {
            SauceTheme {
                if (!loading) SauceAnimatedCount(count, prefix = "Участников: ", state = state)
            }
        }.use { scene ->
            var clock = System.nanoTime()
            fun frames(n: Int) = repeat(n) { clock += 16_000_000L; scene.render(clock).close() }
            frames(8)
            loading = true
            frames(3)
            count = 14
            loading = false
            frames(4)
            assertEquals(391, state.currentState)
            assertEquals(14, state.targetState)
            frames(20)
            assertEquals(14, state.currentState)
        }
    }

    @Test
    fun changesKeepTheLabelStillAndOnlyAnnounceTheLatestValue() {
        for (palette in listOf(LightSauceColors, DarkSauceColors, DeepBlackSauceColors)) {
            var count by mutableIntStateOf(9)
            ImageComposeScene(320, 240, density = Density(1f, 1.6f)) {
                SauceTheme(colors = palette, darkTheme = palette != LightSauceColors) {
                    SauceEffectsProvider(if (palette == DeepBlackSauceColors) SauceEffects.Minimal else SauceEffects.Full) {
                        Column {
                            SauceAnimatedCount(count, prefix = "Участников: ")
                            SauceTopBarFilterButton({}, count = count)
                        }
                    }
                }
            }.use { scene ->
                var clock = System.nanoTime()
                fun frames(n: Int) = repeat(n) { clock += 16_000_000L; scene.render(clock).close() }
                fun nodes(node: SemanticsNode): List<SemanticsNode> = listOf(node) + node.children.flatMap(::nodes)
                fun labels() = scene.semanticsOwners.flatMap { nodes(it.rootSemanticsNode) }
                    .flatMap { it.config.getOrNull(SemanticsProperties.Text).orEmpty().map { span -> span.text } }
                frames(18)
                assertEquals(2, labels().count { it == "9" })
                for (value in listOf(10, 12, 3)) {
                    count = value
                    frames(4)
                    assertEquals(1, labels().count { it == "Участников: " })
                    assertEquals(listOf(value, value), labels().mapNotNull { it.toIntOrNull() })
                }
                frames(22)
                val target = scene.semanticsOwners.flatMap { nodes(it.rootSemanticsNode) }
                    .single { it.config.contains(SemanticsActions.OnClick) }
                assertTrue(target.config[SemanticsActions.RequestFocus].action!!.invoke())
                count = 0
                frames(22)
                assertEquals(listOf(0), labels().mapNotNull { it.toIntOrNull() })
            }
        }
    }
}
