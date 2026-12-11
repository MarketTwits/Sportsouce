package com.markettwits.core_ui.items.components.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.use
import com.markettwits.core_ui.items.components.buttons.ScrollToTopBabButton
import com.markettwits.core_ui.items.components.snackbar.SauceSnackbarHost
import com.markettwits.core_ui.items.extensions.showUndoSnackbar
import com.markettwits.core_ui.items.theme.SauceTheme
import dev.chrisbanes.haze.glass.GlassAccessibilitySettings
import dev.chrisbanes.haze.glass.LocalGlassAccessibilitySettings
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.launch
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalComposeUiApi::class)
class TabReselectAndScrollToTopTest {

    @Test
    fun tabReselectControllerOnlyNotifiesEnabledObservers() {
        val controller = SauceTabReselectController()
        var activeHits = 0
        var inactiveHits = 0
        ImageComposeScene(width = 240, height = 160) {
            SauceTheme {
                CompositionLocalProvider(LocalSauceTabReselect provides controller) {
                    ObserveTabReselect(enabled = true) { activeHits++ }
                    ObserveTabReselect(enabled = false) { inactiveHits++ }
                }
            }
        }.use { scene ->
            scene.settle()
            controller.dispatch()
            scene.settle()
            assertEquals(1, activeHits)
            assertEquals(0, inactiveHits)
        }
    }

    @Test
    fun scrollToTopButtonVisibilityAndClickWorkWithOrWithoutBlur() {
        for (reduceTransparency in listOf(false, true)) {
            var visible by mutableStateOf(false)
            var clicks = 0
            ImageComposeScene(width = 240, height = 240) {
                SauceTheme {
                    CompositionLocalProvider(
                        LocalGlassAccessibilitySettings provides GlassAccessibilitySettings(
                            reduceTransparency = reduceTransparency,
                            reducedTransparencyFallbackColor = SauceTheme.colors.surface,
                        ),
                    ) {
                        Box(Modifier.fillMaxSize()) {
                            ScrollToTopBabButton(
                                visible = visible,
                                onClick = { clicks++ },
                            )
                        }
                    }
                }
            }.use { scene ->
                scene.settle()
                assertFalse(scene.hasDescription("Прокрутить вверх"))

                visible = true
                scene.settle()
                assertTrue(scene.hasDescription("Прокрутить вверх"))
                var button = scene.description("Прокрутить вверх")
                while (!button.config.contains(SemanticsActions.OnClick)) button = button.parent!!
                button.config[SemanticsActions.OnClick].action!!.invoke()
                scene.settle()
                assertEquals(1, clicks)
            }
        }
    }

    @Test
    fun undoSnackbarRunsCallbackWhenActionIsClicked() {
        val snackbarState = SnackbarHostState()
        var undone = 0
        ImageComposeScene(width = 360, height = 200) {
            SauceTheme {
                Box(Modifier.fillMaxSize()) {
                    SauceSnackbarHost(snackbarState)
                }
                LaunchedEffect(Unit) {
                    launch(start = CoroutineStart.UNDISPATCHED) {
                        snackbarState.showUndoSnackbar(
                            message = "Удалено",
                            duration = SnackbarDuration.Indefinite,
                        ) {
                            undone++
                        }
                    }
                }
            }
        }.use { scene ->
            scene.settle()
            var action = scene.nodes().first {
                it.config.getOrNull(SemanticsProperties.Text)?.any { t -> t.text == "Отменить" } == true
            }
            while (!action.config.contains(SemanticsActions.OnClick)) action = action.parent!!
            action.config[SemanticsActions.OnClick].action!!.invoke()
            scene.settle()
            assertEquals(1, undone)
        }
    }

    private var time = System.nanoTime()
    private fun ImageComposeScene.settle() {
        repeat(10) { time += 100_000_000L; render(time).close() }
    }

    private fun ImageComposeScene.nodes(): List<SemanticsNode> {
        fun walk(node: SemanticsNode): List<SemanticsNode> = listOf(node) + node.children.flatMap(::walk)
        return semanticsOwners.flatMap { walk(it.unmergedRootSemanticsNode) }
    }

    private fun ImageComposeScene.hasDescription(label: String): Boolean = nodes().any {
        label in it.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty()
    }

    private fun ImageComposeScene.description(label: String): SemanticsNode = nodes().first {
        label in it.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty()
    }
}
