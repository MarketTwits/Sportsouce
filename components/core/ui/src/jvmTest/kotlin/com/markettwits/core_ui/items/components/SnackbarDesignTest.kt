package com.markettwits.core_ui.items.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.*
import com.markettwits.core_ui.items.components.snackbar.*
import com.markettwits.core_ui.items.event.EventContent
import com.markettwits.core_ui.items.extensions.showSauceSnackbar
import com.markettwits.core_ui.items.theme.SauceTheme
import com.markettwits.core_ui.items.theme.sauceColors
import java.io.File
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.launch
import kotlin.test.*

@OptIn(ExperimentalComposeUiApi::class)
class SnackbarDesignTest {
    @Test
    fun queuedMessagesKeepTheirOwnColors() {
        for (dark in listOf(false, true)) {
            val state = SnackbarHostState()
            val colors = sauceColors(dark)
            var retryResult: SnackbarResult? = null
            ImageComposeScene(width = 360, height = 240) {
                SauceTheme(darkTheme = dark) {
                    Box(Modifier.fillMaxSize().background(SauceTheme.colors.background)) {
                        SauceSnackbarHost(state)
                    }
                    LaunchedEffect(Unit) {
                        launch(start = CoroutineStart.UNDISPATCHED) {
                            state.showSauceSnackbar(EventContent(success = true, message = "Сохранено"))
                        }
                        launch(start = CoroutineStart.UNDISPATCHED) {
                            retryResult = state.showSauceSnackbar(
                                message = "Не удалось",
                                tone = SauceSnackbarTone.Error,
                                duration = SnackbarDuration.Indefinite,
                                actionLabel = "Повторить",
                            )
                        }
                    }
                }
            }.use { scene ->
                var time = System.nanoTime()
                fun containerColor(): Color {
                    repeat(16) {
                        time += 100_000_000L
                        scene.render(time).close()
                    }
                    return scene.render(++time).use { it.toComposeImageBitmap().toPixelMap()[180, 32] }
                }
                assertEquals(colors.success.container, containerColor())
                assertEquals("Сохранено", state.currentSnackbarData?.visuals?.message)
                state.currentSnackbarData?.dismiss()
                assertEquals(colors.danger.container, containerColor())
                assertEquals("Не удалось", state.currentSnackbarData?.visuals?.message)
                val retry = scene.semanticsOwners.flatMap { walk(it.rootSemanticsNode) }.first {
                    it.config.contains(SemanticsActions.OnClick) &&
                        it.config.getOrNull(SemanticsProperties.Text).orEmpty().any { text -> text.text == "Повторить" }
                }
                assertTrue(retry.config[SemanticsActions.OnClick].action!!.invoke())
                scene.render(++time).close()
                assertEquals(SnackbarResult.ActionPerformed, retryResult)
                assertNull(state.currentSnackbarData)
            }
        }
    }

    @Test fun serviceMessagesWrapAndRemainDismissibleInBothThemes() {
        for (dark in listOf(false, true)) for (scale in listOf(1f, 2f)) for (tone in SauceSnackbarTone.entries) {
            val state = SnackbarHostState()
            ImageComposeScene(width = 360, height = 600, density = Density(1f, scale)) {
                SauceTheme(darkTheme = dark) {
                    Box(Modifier.fillMaxSize().background(SauceTheme.colors.background)) {
                        SauceSnackbarHost(state)
                    }
                    LaunchedEffect(Unit) {
                        state.showSauceSnackbar("Не удалось отправить данные. Проверьте подключение и попробуйте ещё раз.",
                            tone = tone, duration = SnackbarDuration.Indefinite)
                    }
                }
            }.use { scene ->
                repeat(16) { scene.render(System.nanoTime() + it * 100_000_000L).close() }
                val nodes = scene.semanticsOwners.flatMap { walk(it.unmergedRootSemanticsNode) }
                assertTrue(nodes.any { it.config.getOrNull(SemanticsProperties.Text).orEmpty().any { text -> text.text.contains("Проверьте подключение") } })
                val dismiss = nodes.first { it.config.contains(SemanticsActions.OnClick) }
                assertTrue(dismiss.size.width >= 48 && dismiss.size.height >= 48)
                for (node in nodes) {
                    val layouts = mutableListOf<TextLayoutResult>()
                    val getTextLayout = node.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action ?: continue
                    if (!getTextLayout(layouts)) continue
                    layouts.forEach { assertFalse(it.hasVisualOverflow, "Clipped snackbar at scale=$scale") }
                }
                scene.render(System.nanoTime() + 2_000_000_000L).use { image -> image.encodeToData()!!.use { data ->
                    File("build/design-system/snackbar-${tone.name.lowercase()}-${if (dark) "dark" else "light"}-${(scale * 100).toInt()}.png")
                        .apply { parentFile.mkdirs(); writeBytes(data.bytes) }
                } }
                assertTrue(dismiss.config[SemanticsActions.OnClick].action!!.invoke())
                assertNull(state.currentSnackbarData)
            }
        }
    }

    private fun walk(node: SemanticsNode): List<SemanticsNode> = listOf(node) + node.children.flatMap(::walk)
}
