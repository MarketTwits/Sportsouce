package com.markettwits.core_ui.items.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.pointer.PointerEventType
import com.markettwits.core_ui.items.theme.DeepBlackSauceColors
import com.markettwits.core_ui.items.theme.SauceEffects
import com.markettwits.core_ui.items.theme.SauceEffectsProvider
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
    fun horizontalSwipeDismissesWithoutCallingTheAction() {
        for (effects in SauceEffects.entries) {
            val state = SnackbarHostState()
            var result: SnackbarResult? = null
            ImageComposeScene(360, 240) {
                SauceTheme(colors = DeepBlackSauceColors, darkTheme = true) {
                    SauceEffectsProvider(effects) { SauceSnackbarHost(state) }
                    LaunchedEffect(Unit) {
                        result = state.showSauceSnackbar("Готово", actionLabel = "Отменить",
                            duration = SnackbarDuration.Indefinite)
                    }
                }
            }.use { scene ->
                var time = System.nanoTime()
                fun frames(n: Int) = repeat(n) { time += 25_000_000L; scene.render(time).close() }
                frames(24)
                assertNotNull(state.currentSnackbarData)
                scene.sendPointerEvent(PointerEventType.Press, Offset(60f, 36f))
                repeat(10) {
                    scene.sendPointerEvent(PointerEventType.Move, Offset(80f + it * 22f, 36f))
                    frames(1)
                }
                scene.sendPointerEvent(PointerEventType.Release, Offset(300f, 36f))
                frames(24)
                assertNull(state.currentSnackbarData)
                assertEquals(SnackbarResult.Dismissed, result)
            }
        }
    }

    @Test
    fun longMessageKeepsAnInlineActionBeforeDismissAtAllFontSizes() {
        for (scale in listOf(1f, 1.3f, 2f)) {
            val state = SnackbarHostState()
            ImageComposeScene(320, 220, density = Density(1f, scale)) {
                SauceTheme {
                    SauceSnackbarHost(state)
                    LaunchedEffect(Unit) {
                        state.showSauceSnackbar("Запрос удалён.\n" + "Длинный текст ".repeat(20),
                            actionLabel = "Отменить", duration = SnackbarDuration.Indefinite)
                    }
                }
            }.use { scene ->
                val time = System.nanoTime()
                repeat(12) { scene.render(time + it * 100_000_000L).close() }
                val nodes = scene.semanticsOwners.flatMap { walk(it.unmergedRootSemanticsNode) }
                val labels = nodes.filter { it.config.contains(SemanticsProperties.Text) }
                assertEquals(2, labels.size)
                val buttons = nodes.filter { it.config.contains(SemanticsActions.OnClick) }
                assertEquals(2, buttons.size)
                val close = buttons.single { it.isCloseButton() }
                val action = buttons.single { it != close }
                assertTrue(action.boundsInRoot.right <= close.boundsInRoot.left)
                assertEquals(action.boundsInRoot.center.y, close.boundsInRoot.center.y, 1f)
                assertTrue(close.size.width >= 48 && close.size.height >= 48)
                assertTrue(state.currentSnackbarData!!.visuals.withDismissAction)
                assertTrue(nodes.last { it.config.contains(SemanticsActions.Dismiss) }.size.height <= 64)
                assertEquals(labels.first().boundsInRoot.center.y, labels.last().boundsInRoot.center.y, 1f)
                labels.forEachIndexed { index, node ->
                    val layouts = mutableListOf<TextLayoutResult>()
                    assertTrue(node.config[SemanticsActions.GetTextLayoutResult].action!!.invoke(layouts))
                    val layout = layouts.single()
                    assertEquals(if (index == 0 && scale < 2f) 2 else 1, layout.lineCount)
                    if (index == 0) assertTrue(layout.isLineEllipsized(layout.lineCount - 1))
                }
            }
        }
    }

    @Test
    @OptIn(InternalComposeUiApi::class)
    fun shortMessageStaysOneLineAndEscapeDismissesFromActionFocus() {
        val state = SnackbarHostState()
        ImageComposeScene(360, 180) {
            SauceTheme(colors = DeepBlackSauceColors, darkTheme = true) {
                SauceEffectsProvider(SauceEffects.Minimal) { SauceSnackbarHost(state) }
                LaunchedEffect(Unit) {
                    state.showSauceSnackbar("Запрос\nудалён", actionLabel = "Отменить",
                        duration = SnackbarDuration.Indefinite)
                }
            }
        }.use { scene ->
            val time = System.nanoTime()
            repeat(12) { scene.render(time + it * 100_000_000L).close() }
            val nodes = scene.semanticsOwners.flatMap { walk(it.unmergedRootSemanticsNode) }
            val message = nodes.single {
                it.config.getOrNull(SemanticsProperties.Text)?.singleOrNull()?.text == "Запрос удалён"
            }
            val layouts = mutableListOf<TextLayoutResult>()
            assertTrue(message.config[SemanticsActions.GetTextLayoutResult].action!!.invoke(layouts))
            assertEquals(1, layouts.single().lineCount)
            assertFalse(layouts.single().isLineEllipsized(0))
            assertEquals(48, nodes.last { it.config.contains(SemanticsActions.Dismiss) }.size.height)
            scene.render(time + 1_200_000_000L).use { frame ->
                frame.encodeToData()!!.use { data ->
                    File("build/design-system/snackbar-undo.png").apply { parentFile.mkdirs(); writeBytes(data.bytes) }
                }
            }
            val action = nodes.single { it.config.contains(SemanticsActions.OnClick) && !it.isCloseButton() }
            assertTrue(action.config[SemanticsActions.RequestFocus].action!!.invoke())
            scene.render(time + 1_300_000_000L).close()
            scene.sendKeyEvent(KeyEvent(Key.Escape, KeyEventType.KeyDown))
            scene.sendKeyEvent(KeyEvent(Key.Escape, KeyEventType.KeyUp))
            assertNull(state.currentSnackbarData)
        }
    }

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
                    return scene.render(++time).use { it.toComposeImageBitmap().toPixelMap()[180, 16] }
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

    @Test fun serviceMessagesStayCompactWithOnlyADismissButton() {
        for (dark in listOf(false, true)) for (scale in listOf(1f, 1.3f, 2f)) for (tone in SauceSnackbarTone.entries) {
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
                val close = nodes.single { it.config.contains(SemanticsActions.OnClick) }
                assertTrue(close.isCloseButton())
                val dismiss = nodes.last { it.config.contains(SemanticsActions.Dismiss) }
                assertTrue(dismiss.size.height <= 64, "Height was ${dismiss.size.height} at scale=$scale")
                for (node in nodes) {
                    val layouts = mutableListOf<TextLayoutResult>()
                    val getTextLayout = node.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action ?: continue
                    if (!getTextLayout(layouts)) continue
                    layouts.forEach {
                        assertEquals(if (scale < 2f) 2 else 1, it.lineCount)
                        if (scale > 1f) assertTrue(it.isLineEllipsized(it.lineCount - 1))
                    }
                }
                scene.render(System.nanoTime() + 2_000_000_000L).use { image -> image.encodeToData()!!.use { data ->
                    File("build/design-system/snackbar-${tone.name.lowercase()}-${if (dark) "dark" else "light"}-${(scale * 100).toInt()}.png")
                        .apply { parentFile.mkdirs(); writeBytes(data.bytes) }
                } }
                assertTrue(close.config[SemanticsActions.OnClick].action!!.invoke())
                assertNull(state.currentSnackbarData)
            }
        }
    }

    @Test
    @OptIn(InternalComposeUiApi::class)
    fun closeButtonDismissesWithoutRunningTheActionFromKeyboard() {
        val state = SnackbarHostState()
        var result: SnackbarResult? = null
        ImageComposeScene(320, 160) {
            SauceTheme(colors = DeepBlackSauceColors, darkTheme = true) {
                SauceEffectsProvider(SauceEffects.Minimal) { SauceSnackbarHost(state) }
                LaunchedEffect(Unit) {
                    result = state.showSauceSnackbar("Удалено", actionLabel = "Отменить",
                        duration = SnackbarDuration.Indefinite)
                }
            }
        }.use { scene ->
            var time = System.nanoTime()
            fun settle() = repeat(12) { time += 50_000_000L; scene.render(time).close() }
            settle()
            val close = scene.semanticsOwners.flatMap { walk(it.unmergedRootSemanticsNode) }.single { it.isCloseButton() }
            assertTrue(close.config[SemanticsActions.RequestFocus].action!!.invoke())
            settle()
            scene.sendKeyEvent(KeyEvent(Key.Enter, KeyEventType.KeyDown))
            scene.sendKeyEvent(KeyEvent(Key.Enter, KeyEventType.KeyUp))
            settle()
            assertEquals(SnackbarResult.Dismissed, result)
            assertNull(state.currentSnackbarData)
        }
    }

    private fun SemanticsNode.isCloseButton() =
        "Закрыть уведомление" in config.getOrNull(SemanticsProperties.ContentDescription).orEmpty()

    private fun walk(node: SemanticsNode): List<SemanticsNode> = listOf(node) + node.children.flatMap(::walk)
}
