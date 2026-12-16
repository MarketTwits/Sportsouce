package com.markettwits.core_ui.items.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Storage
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
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.use
import com.markettwits.core_ui.items.components.buttons.SauceButton
import com.markettwits.core_ui.items.components.list.SauceActionRow
import com.markettwits.core_ui.items.components.list.SauceListGroup
import com.markettwits.core_ui.items.components.menu.SauceActionMenu
import com.markettwits.core_ui.items.components.menu.SauceActionMenuItem
import com.markettwits.core_ui.items.theme.*
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalComposeUiApi::class, InternalComposeUiApi::class)
class ListGroupAndActionMenuTest {
    @Test
    fun listGroupAndActionRowKeepTargetsReadableAndFocusVisibleInBothThemes() {
        for (dark in listOf(false, true)) {
            for (scale in listOf(1f, 2f)) {
                var clicked by mutableStateOf<String?>(null)
                ImageComposeScene(width = 360, height = 840, density = Density(1f, scale)) {
                    SauceTheme(darkTheme = dark) {
                        Column(Modifier.fillMaxSize().background(SauceTheme.colors.background).padding(16.dp)) {
                            SauceListGroup(title = "Настройки") {
                                item {
                                    SauceActionRow(
                                        title = "Тёмная тема",
                                        onClick = { clicked = "theme" },
                                        icon = Icons.Outlined.NightsStay,
                                        value = if (dark) "Включена" else "Выключена",
                                    )
                                }
                                item {
                                    SauceActionRow(
                                        title = "Очистить кеш",
                                        onClick = { clicked = "cache" },
                                        icon = Icons.Outlined.Storage,
                                        value = "14.2 МБ",
                                    )
                                }
                                item {
                                    SauceActionRow(
                                        title = "Уведомления",
                                        onClick = { clicked = "notif" },
                                        icon = Icons.Outlined.Notifications,
                                        subtitle = "Новые старты и напоминания",
                                        count = "3",
                                    )
                                }
                                item {
                                    SauceActionRow(
                                        title = "Скрытый раздел",
                                        onClick = { clicked = "disabled" },
                                        icon = Icons.Outlined.Settings,
                                        enabled = false,
                                    )
                                }
                            }
                        }
                    }
                }.use { scene ->
                    scene.settle()
                    val clickableRows = scene.nodes().filter { it.config.contains(SemanticsActions.OnClick) }
                    assertEquals(4, clickableRows.size)
                    clickableRows.forEach { row ->
                        assertTrue(row.size.height >= 48 && row.size.width >= 48)
                    }
                    assertTrue(clickableRows.last().config.contains(SemanticsProperties.Disabled))
                    assertNull(clicked)

                    for (node in scene.nodes()) {
                        val layouts = mutableListOf<TextLayoutResult>()
                        val action = node.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action ?: continue
                        if (!action(layouts)) continue
                        layouts.filter { it.layoutInput.overflow != TextOverflow.Ellipsis }.forEach {
                            assertFalse(it.didOverflowHeight, "Clipped row text at scale=$scale: ${it.layoutInput.text}")
                        }
                    }

                    if (scale == 1f) {
                        val themeRow = scene.clickableByText("Тёмная тема")
                        val bounds = themeRow.boundsInRoot
                        val before = scene.frame()
                        assertTrue(themeRow.config[SemanticsActions.RequestFocus].action!!.invoke())
                        scene.settle()
                        assertEquals(bounds, scene.nodes().single { it.id == themeRow.id }.boundsInRoot)
                        assertFalse(before.contentEquals(scene.frame()), "Focus outline invisible in dark=$dark")
                        scene.pressKey(Key.Enter)
                        scene.settle()
                        assertEquals("theme", clicked)
                    }
                }
            }
        }
    }

    @Test
    fun actionMenuShowsDestructiveItemAndHandlesClickAndEscape() {
        for (colors in listOf(LightSauceColors, DarkSauceColors, DeepBlackSauceColors)) {
            var expanded by mutableStateOf(false)
            var selected by mutableStateOf<String?>(null)
            ImageComposeScene(width = 390, height = 560, density = Density(1f, 1.5f)) {
                SauceTheme(colors = colors, darkTheme = colors != LightSauceColors) {
                    SauceEffectsProvider(if (colors == DeepBlackSauceColors) SauceEffects.Minimal else SauceEffects.Full) {
                        Box(Modifier.fillMaxSize().background(SauceTheme.colors.background).padding(20.dp)) {
                            SauceButton("Открыть меню", onClick = { expanded = true })
                            SauceActionMenu(
                                expanded = expanded,
                                onDismissRequest = { expanded = false },
                                items = listOf(
                                    SauceActionMenuItem("Редактировать", { selected = "edit" }, icon = Icons.Outlined.Edit),
                                    SauceActionMenuItem("Поделиться", { selected = "share" }, icon = Icons.Outlined.Share),
                                    SauceActionMenuItem("Удалить", { selected = "delete" }, icon = Icons.Outlined.DeleteOutline, destructive = true),
                                ),
                            )
                        }
                    }
                }
            }.use { scene ->
                scene.settle()
                scene.clickText("Открыть меню")
                scene.settle()
                assertTrue(scene.hasText("Редактировать"))
                assertTrue(scene.hasText("Поделиться"))
                assertTrue(scene.hasText("Удалить"))
                val deleteTarget = scene.clickableByText("Удалить")
                assertTrue(deleteTarget.size.height >= 48)
                scene.clickText("Удалить")
                scene.settle()
                assertEquals("delete", selected)
                assertFalse(expanded)
                assertFalse(scene.hasText("Удалить"))

                scene.clickText("Открыть меню")
                scene.settle()
                assertTrue(scene.hasText("Редактировать"))
                assertTrue(scene.clickableByText("Редактировать").config[SemanticsActions.RequestFocus].action!!.invoke())
                scene.settle()
                scene.pressKey(Key.Escape)
                scene.settle()
                assertFalse(expanded)
                assertFalse(scene.hasText("Редактировать"))
            }
        }
    }

    private fun ImageComposeScene.pressKey(key: Key) {
        sendKeyEvent(KeyEvent(key, KeyEventType.KeyDown))
        sendKeyEvent(KeyEvent(key, KeyEventType.KeyUp))
    }

    private fun ImageComposeScene.frame(): ByteArray = render(System.nanoTime() + 2_000_000_000L).use {
        checkNotNull(it.encodeToData()).use { data -> data.bytes }
    }

    private fun ImageComposeScene.settle() {
        val time = System.nanoTime()
        repeat(12) { render(time + it * 100_000_000L).close() }
    }

    private fun ImageComposeScene.nodes(): List<SemanticsNode> {
        fun walk(node: SemanticsNode): List<SemanticsNode> = listOf(node) + node.children.flatMap(::walk)
        return semanticsOwners.flatMap { walk(it.unmergedRootSemanticsNode) }
    }

    private fun ImageComposeScene.hasText(label: String): Boolean =
        nodes().any { it.config.getOrNull(SemanticsProperties.Text).orEmpty().any { t -> t.text == label } }

    private fun ImageComposeScene.clickableByText(label: String): SemanticsNode {
        var node = nodes().first { it.config.getOrNull(SemanticsProperties.Text).orEmpty().any { t -> t.text == label } }
        while (!node.config.contains(SemanticsActions.OnClick)) node = checkNotNull(node.parent)
        return node
    }

    private fun ImageComposeScene.clickText(label: String) {
        assertTrue(clickableByText(label).config[SemanticsActions.OnClick].action!!.invoke())
    }
}
