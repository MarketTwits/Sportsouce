package com.markettwits.core_ui.items.components.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.InternalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import com.markettwits.core_ui.items.theme.DarkSauceColors
import com.markettwits.core_ui.items.theme.DeepBlackSauceColors
import com.markettwits.core_ui.items.theme.LightSauceColors
import androidx.compose.ui.unit.Density
import androidx.compose.ui.use
import com.markettwits.core_ui.items.theme.SauceTheme
import dev.chrisbanes.haze.glass.GlassAccessibilitySettings
import dev.chrisbanes.haze.glass.LocalGlassAccessibilitySettings
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

@OptIn(ExperimentalComposeUiApi::class, InternalComposeUiApi::class)
class SauceComposerBarTest {

    @Test
    fun sendButtonKeepsGeometryAcrossStatesAndThemesWithOrWithoutBlur() {
        val configs = listOf(
            false to false,
            true to false,
            false to true,
            true to true,
        )
        for ((dark, reduceTransparency) in configs) {
            var text by mutableStateOf("")
            var sending by mutableStateOf(false)
            val sent = mutableListOf<String>()
            ImageComposeScene(width = 390, height = 360, density = Density(1f)) {
                SauceTheme(darkTheme = dark) {
                    CompositionLocalProvider(
                        LocalGlassAccessibilitySettings provides GlassAccessibilitySettings(
                            reduceTransparency = reduceTransparency,
                            reducedTransparencyFallbackColor = SauceTheme.colors.surface,
                        ),
                    ) {
                        Box(Modifier.fillMaxSize()) {
                            SauceComposerBar(
                                value = text,
                                onValueChange = { text = it },
                                onSend = { sent += it },
                                isSending = sending,
                            )
                        }
                    }
                }
            }.use { scene ->
                scene.settle()
                val initialBounds = scene.sendButton().boundsInRoot
                assertTrue(scene.sendButton().config.contains(SemanticsProperties.Disabled))

                text = "Отличный старт"
                scene.settle()
                assertEquals(initialBounds, scene.sendButton().boundsInRoot)
                assertFalse(scene.sendButton().config.contains(SemanticsProperties.Disabled))

                sending = true
                scene.settle()
                assertEquals(initialBounds, scene.sendButton().boundsInRoot)
                assertTrue(scene.sendButton().config.contains(SemanticsProperties.Disabled))
                assertTrue(
                    scene.editor().config.getOrNull(SemanticsProperties.StateDescription) == "Отправка комментария",
                )

                sending = false
                scene.settle()
                assertTrue(scene.sendButton().config[SemanticsActions.OnClick].action!!.invoke())
                assertEquals(listOf("Отличный старт"), sent)
            }
        }
    }

    @Test
    fun compactSendSurfaceKeepsTheFullKeyboardAndTouchTarget() {
        for (palette in listOf(LightSauceColors, DarkSauceColors, DeepBlackSauceColors)) {
            ImageComposeScene(320, 360, density = Density(1f, 2f)) {
                SauceTheme(colors = palette, darkTheme = palette != LightSauceColors) {
                    CompositionLocalProvider(
                        LocalGlassAccessibilitySettings provides GlassAccessibilitySettings(reduceTransparency = true),
                    ) {
                        SauceComposerInput("Черновик", {}, {})
                    }
                }
            }.use { scene ->
                scene.settle()
                val bounds = scene.sendButton().boundsInRoot
                assertTrue(bounds.width >= 48f && bounds.height >= 48f)
                scene.render(time + 100_000_000L).use { image ->
                    val pixels = image.toComposeImageBitmap().toPixelMap()
                    val center = bounds.center
                    val row = (bounds.left.toInt() until bounds.right.toInt()).filter { x ->
                        pixels[x, center.y.toInt()] == palette.action
                    }
                    assertTrue(row.isNotEmpty(), "Missing active send surface")
                    assertTrue(row.last() - row.first() + 1 in 34..36)
                    val endInset = scene.editor().boundsInRoot.right - (row.last() + 1)
                    assertTrue(endInset in 5f..8f, "Send surface inset was $endInset")
                    assertEquals(center.x, (row.first() + row.last() + 1) / 2f, 1f)
                }
                assertTrue(scene.sendButton().config[SemanticsActions.RequestFocus].action!!.invoke())
                scene.settle()
                assertTrue(scene.sendButton().config[SemanticsProperties.Focused])
                assertEquals(bounds, scene.sendButton().boundsInRoot)
            }
        }
    }

    @Test
    fun compactReplyLabelCancelsByButtonAndEscape() {
        var replyActive by mutableStateOf(true)
        ImageComposeScene(width = 390, height = 360) {
            SauceTheme {
                SauceComposerBar(
                    value = "",
                    onValueChange = {},
                    onSend = {},
                    reply = if (replyActive) {
                        SauceComposerReply(
                            author = "Елена",
                            onCancel = { replyActive = false },
                        )
                    } else {
                        null
                    },
                    header = { Text("Режим комментария") },
                )
            }
        }.use { scene ->
            scene.settle()
            val label = assertNotNull(scene.text("Ответить: Елена"))
            assertFalse(label.config.contains(SemanticsActions.OnClick))
            val editorTop = scene.editor().boundsInRoot.top
            val cancel = scene.description("Отменить ответ")
            assertTrue(cancel.config[SemanticsActions.OnClick].action!!.invoke())
            scene.settle()
            assertFalse(replyActive)
            assertTrue(editorTop - scene.editor().boundsInRoot.top in 1f..36f)

            replyActive = true
            scene.settle()
            assertTrue(scene.editor().config[SemanticsActions.RequestFocus].action!!.invoke())
            scene.settle()
            scene.sendKeyEvent(KeyEvent(Key.Escape, KeyEventType.KeyDown))
            scene.sendKeyEvent(KeyEvent(Key.Escape, KeyEventType.KeyUp))
            scene.settle()
            assertFalse(replyActive)
        }
    }

    @Test
    fun longRecipientKeepsOneLineAndLeavesTheCancelButtonAvailable() {
        val author = "Александра Константинопольская"
        for (palette in listOf(LightSauceColors, DarkSauceColors, DeepBlackSauceColors)) {
            ImageComposeScene(320, 360, density = Density(1f, 2f)) {
                SauceTheme(colors = palette, darkTheme = palette != LightSauceColors) {
                    CompositionLocalProvider(
                        LocalGlassAccessibilitySettings provides GlassAccessibilitySettings(reduceTransparency = true),
                    ) {
                        SauceComposerInput("Черновик", {}, {}, reply = SauceComposerReply(author) {})
                    }
                }
            }.use { scene ->
                scene.settle()
                val label = assertNotNull(scene.text("Ответить: $author"))
                val cancel = scene.description("Отменить ответ")
                val layouts = mutableListOf<TextLayoutResult>()
                assertTrue(label.config[SemanticsActions.GetTextLayoutResult].action!!.invoke(layouts))
                assertEquals(1, layouts.single().lineCount)
                assertFalse(label.boundsInRoot.overlaps(cancel.boundsInRoot))
                assertTrue(cancel.boundsInRoot.bottom <= scene.editor().boundsInRoot.top)
                assertTrue(cancel.config[SemanticsActions.RequestFocus].action!!.invoke())
                scene.settle()
                assertTrue(scene.description("Отменить ответ").config[SemanticsProperties.Focused])
            }
        }
    }

    @Test
    fun ctrlAndCmdEnterSubmitAndCounterBlocksOverflow() {
        var text by mutableStateOf("Короткий")
        val sent = mutableListOf<String>()
        ImageComposeScene(width = 390, height = 360) {
            SauceTheme {
                SauceComposerBar(
                    value = text,
                    onValueChange = { text = it },
                    onSend = { sent += it },
                    maxLength = 10,
                )
            }
        }.use { scene ->
            scene.settle()
            assertNotNull(scene.text("8 / 10"))
            assertTrue(scene.editor().config[SemanticsActions.RequestFocus].action!!.invoke())
            scene.settle()
            scene.sendKeyEvent(KeyEvent(Key.Enter, KeyEventType.KeyDown, isCtrlPressed = true))
            scene.sendKeyEvent(KeyEvent(Key.Enter, KeyEventType.KeyUp, isCtrlPressed = true))
            scene.settle()
            assertEquals(listOf("Короткий"), sent)
            assertEquals("Короткий", text)

            scene.sendKeyEvent(KeyEvent(Key.Enter, KeyEventType.KeyDown, isMetaPressed = true))
            scene.sendKeyEvent(KeyEvent(Key.Enter, KeyEventType.KeyUp, isMetaPressed = true))
            scene.settle()
            assertEquals(listOf("Короткий", "Короткий"), sent)

            assertTrue(scene.editor().config[SemanticsActions.SetText].action!!.invoke(AnnotatedString("Слишком длинный")))
            scene.settle()
            assertNotNull(scene.text("15 / 10"))
            assertTrue(scene.sendButton().config.contains(SemanticsProperties.Disabled))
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

    private fun ImageComposeScene.editor() = nodes().single { it.config.contains(SemanticsProperties.EditableText) }

    private fun ImageComposeScene.sendButton() = nodes().single {
        it.config.getOrNull(SemanticsProperties.Role) == Role.Button &&
            it.config.contains(SemanticsActions.OnClick) &&
            it.config.getOrNull(SemanticsProperties.ContentDescription)?.contains("Отправить комментарий") == true
    }

    private fun ImageComposeScene.text(label: String) = nodes().firstOrNull {
        it.config.getOrNull(SemanticsProperties.Text)?.any { t -> t.text == label } == true
    }

    private fun ImageComposeScene.description(label: String) = nodes().single {
        it.config.getOrNull(SemanticsProperties.ContentDescription)?.contains(label) == true
    }
}
