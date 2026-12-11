package com.markettwits.core_ui.items.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.InternalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.use
import com.markettwits.core_ui.items.components.buttons.SauceIconButton
import com.markettwits.core_ui.items.components.buttons.sauceClickable
import com.markettwits.core_ui.items.components.filter.SauceFilterSheet
import com.markettwits.core_ui.items.components.topbar.SauceSearchBar
import com.markettwits.core_ui.items.theme.SauceTheme
import dev.chrisbanes.haze.glass.GlassAccessibilitySettings
import dev.chrisbanes.haze.glass.LocalGlassAccessibilitySettings
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalComposeUiApi::class, InternalComposeUiApi::class)
class IconButtonKeyboardTest {
    @Test
    fun iconTargetKeepsItsSizeAndShowsKeyboardFocus() {
        for (dark in listOf(false, true)) {
            var closes = 0
            ImageComposeScene(320, 120, density = Density(1f, 2f)) {
                SauceTheme(darkTheme = dark) {
                    Column(Modifier.fillMaxSize().background(SauceTheme.colors.background)) {
                        SauceIconButton(onClick = { closes++ }, label = "Закрыть") {
                            Icon(Icons.Default.Close, contentDescription = null, tint = SauceTheme.colors.textSecondary)
                        }
                    }
                }
            }.use { scene ->
                val before = scene.frame()
                val target = scene.nodes().single { it.config.contains(SemanticsActions.OnClick) }
                assertEquals(listOf("Закрыть"), target.config[SemanticsProperties.ContentDescription])
                assertEquals(48, target.size.width)
                assertEquals(48, target.size.height)
                assertTrue(target.config[SemanticsActions.RequestFocus].action?.invoke() == true)
                val after = scene.frame()
                assertFalse(before.contentEquals(after), "Missing focus outline, dark=$dark")
                assertTrue(scene.nodes().any { it.config.getOrNull(SemanticsProperties.Focused) == true })
                scene.press(Key.Enter)
                assertEquals(1, closes)
            }
        }
    }

    @Test
    fun migratedTextActionsShowFocusAndHandleEnterInBothThemes() {
        for (dark in listOf(false, true)) {
            var clicks = 0
            ImageComposeScene(320, 140, density = Density(1f, 2f)) {
                SauceTheme(darkTheme = dark) {
                    CompositionLocalProvider(
                        LocalGlassAccessibilitySettings provides GlassAccessibilitySettings(reduceTransparency = true),
                    ) {
                        Text(
                            text = "Открыть",
                            style = MaterialTheme.typography.titleSmall,
                            color = SauceTheme.colors.textPrimary,
                            modifier = Modifier.sizeIn(minWidth = 160.dp, minHeight = 48.dp)
                                .sauceClickable { clicks++ },
                        )
                    }
                }
            }.use { scene ->
                val before = scene.frame()
                val action = scene.nodes().single { it.config.contains(SemanticsActions.OnClick) }
                assertTrue(action.config[SemanticsActions.RequestFocus].action?.invoke() == true)
                assertFalse(before.contentEquals(scene.frame()))
                scene.press(Key.Enter)
                assertEquals(1, clicks)
            }
        }
    }

    @Test
    fun searchShortcutsFocusTheFieldAndEscapeReturnsFocusToTheBar() {
        for (dark in listOf(false, true)) {
            var query by mutableStateOf("Трейл")
            ImageComposeScene(390, 160, density = Density(1f, 2f)) {
                SauceTheme(darkTheme = dark) {
                    CompositionLocalProvider(
                        LocalGlassAccessibilitySettings provides GlassAccessibilitySettings(reduceTransparency = true),
                    ) {
                        SauceSearchBar(query, "Поиск", { query = it }, {}, { query = "" })
                    }
                }
            }.use { scene ->
                fun isEditing() = scene.nodes().any { it.config.contains(SemanticsProperties.EditableText) &&
                    it.config.getOrNull(SemanticsProperties.Focused) == true }

                scene.frame()
                for ((key, ctrl, meta) in listOf(
                    Triple(Key.Slash, false, false),
                    Triple(Key.K, true, false),
                    Triple(Key.K, false, true),
                )) {
                    scene.press(key, ctrl, meta)
                    scene.frame()
                    assertTrue(isEditing())
                    scene.press(Key.Escape)
                    scene.frame()
                    assertFalse(isEditing())
                    assertEquals("Трейл", query)
                }
            }
        }
    }

    @Test
    fun escapeDismissesTheFilterSheet() {
        var open by mutableStateOf(true)
        ImageComposeScene(390, 600) {
            SauceTheme {
                if (open) SauceFilterSheet(onDismissRequest = { open = false }) {
                    Text("Виды спорта")
                }
            }
        }.use { scene ->
            scene.frame()
            val close = scene.nodes().single {
                "Закрыть" in it.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty()
            }
            assertTrue(close.config[SemanticsActions.RequestFocus].action?.invoke() == true)
            scene.frame()
            scene.press(Key.Escape)
            scene.frame()
            assertFalse(open)
        }
    }

    private fun ImageComposeScene.nodes(): List<SemanticsNode> {
        fun walk(node: SemanticsNode): List<SemanticsNode> = listOf(node) + node.children.flatMap(::walk)
        return semanticsOwners.flatMap { walk(it.rootSemanticsNode) }
    }

    private var time = System.nanoTime()

    private fun ImageComposeScene.frame(): ByteArray {
        repeat(12) {
            time += 50_000_000L
            render(time).close()
        }
        time += 50_000_000L
        return render(time).use { image ->
            checkNotNull(image.encodeToData()).use { it.bytes }
        }
    }

    private fun ImageComposeScene.press(key: Key, ctrl: Boolean = false, meta: Boolean = false) {
        sendKeyEvent(KeyEvent(key, KeyEventType.KeyDown, isCtrlPressed = ctrl, isMetaPressed = meta))
        sendKeyEvent(KeyEvent(key, KeyEventType.KeyUp, isCtrlPressed = ctrl, isMetaPressed = meta))
    }
}
