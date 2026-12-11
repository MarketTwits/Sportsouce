package com.markettwits.core_ui.items.components

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.InternalComposeUiApi
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.use
import com.markettwits.core_ui.items.catalog.CatalogSearchPhase
import com.markettwits.core_ui.items.catalog.SauceComponentCatalog
import com.markettwits.core_ui.items.catalog.SauceSearchFlowCatalog
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalComposeUiApi::class, InternalComposeUiApi::class)
class SearchFlowCatalogTest {
    @Test
    fun searchFlowCatalogRendersInLightDarkAndNoBlurModes() {
        for (dark in listOf(false, true)) {
            for (blur in listOf(true, false)) {
                ImageComposeScene(width = 440, height = 760) {
                    SauceSearchFlowCatalog(darkTheme = dark, blurEnabled = blur)
                }.use { scene ->
                    scene.settle()
                    assertTrue(scene.hasText("Бег · 2026"), "Missing filter summary for dark=$dark blur=$blur")
                    val summary = scene.nodes().first {
                        it.config.getOrNull(SemanticsProperties.Text).orEmpty().any { text -> text.text == "Бег · 2026" }
                    }
                    val layouts = mutableListOf<TextLayoutResult>()
                    assertTrue(summary.config[SemanticsActions.GetTextLayoutResult].action!!.invoke(layouts))
                    assertFalse(layouts.single().isLineEllipsized(0), "Short filter summary must fit beside reset")
                    val chip = scene.clickableByText("Бег · 2026")
                    assertTrue(chip.boundsInRoot.width < 220f, "Short filter chip must wrap its content")
                    assertTrue(chip.boundsInRoot.height >= 48f, "Compact chip must retain its touch target")
                    assertTrue(scene.hasText("Осенний трейл в Заельцовском парке"))
                    assertTrue(scene.hasDescription("Фильтры"))
                    val suffix = (if (blur) "" else "-no-blur") + (if (dark) "-dark" else "-light")
                    scene.save("catalog-search-flow$suffix")
                }
            }
        }
        ImageComposeScene(width = 440, height = 2200) {
            SauceComponentCatalog(darkTheme = false, blurEnabled = false)
        }.use { scene ->
            scene.settle()
            assertTrue(scene.hasText("Поиск, фильтры и состояния списка"))
            assertTrue(scene.hasText("Режим без размытия"))
        }
    }

    @Test
    fun searchFlowLifecycleCoversLoadingRefreshingEmptyResetAndFilterSheet() {
        ImageComposeScene(width = 390, height = 840) {
            SauceSearchFlowCatalog(darkTheme = false, blurEnabled = true)
        }.use { scene ->
            scene.settle()
            scene.clickText("Загрузка")
            scene.settle()
            assertTrue(
                scene.nodes().any {
                    it.config.contains(SemanticsProperties.ProgressBarRangeInfo) &&
                        "Загрузка" in it.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty()
                },
            )

            scene.clickText("Результаты")
            scene.settle()
            assertTrue(scene.hasText("Осенний трейл в Заельцовском парке"))

            scene.clickText("Обновление")
            scene.settle()
            assertFalse(scene.hasDescription("Обновление списка"))
            assertTrue(scene.hasText("Осенний трейл в Заельцовском парке"))

            scene.clickText("Пусто")
            scene.settle()
            assertTrue(scene.hasText("Ничего не найдено"))
            scene.clickText("Сбросить фильтры")
            scene.settle()
            assertTrue(scene.hasText("Осенний трейл в Заельцовском парке"))
            assertFalse(scene.hasText("Сбросить"))

            scene.clickDescription("Фильтры")
            scene.settle()
            scene.clickText("Лыжи")
            scene.clickText("Применить")
            scene.settle()
            assertTrue(scene.hasText("Лыжи"))
            assertTrue(scene.hasText("Лыжный марафон «Сосновый бор»"))
        }

        ImageComposeScene(width = 320, height = 760, density = Density(1f, 1.5f)) {
            SauceSearchFlowCatalog(darkTheme = true, blurEnabled = false, initialSheetOpen = true)
        }.use { scene ->
            scene.settle()
            for (node in scene.nodes()) {
                if (node.config.contains(SemanticsProperties.EditableText)) continue
                val layouts = mutableListOf<TextLayoutResult>()
                val action = node.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action ?: continue
                if (!action(layouts)) continue
                layouts.filter { it.layoutInput.overflow != TextOverflow.Ellipsis }.forEach {
                    assertFalse(it.didOverflowHeight, "Clipped filter sheet text: ${it.layoutInput.text}")
                }
            }
        }
    }

    @Test
    fun catalogShowsRatingAndRestoresFavoriteWithKeyboardAtLargeText() {
        for (dark in listOf(false, true)) {
            ImageComposeScene(width = 390, height = 1180, density = Density(1f, 2f)) {
                SauceComponentCatalog(darkTheme = dark, blurEnabled = false, interactionsOnly = true)
            }.use { scene ->
                scene.settle()
                val rating = scene.nodes().filter { it.config.contains(SemanticsProperties.ProgressBarRangeInfo) }
                assertEquals(listOf(0.9f, 0.8f, 0.7f), rating.map { it.config[SemanticsProperties.ProgressBarRangeInfo].current })
                val favorite = scene.nodeByDescription("Убрать из избранного")
                val before = scene.frame()
                assertTrue(favorite.config[SemanticsActions.RequestFocus].action?.invoke() == true)
                scene.settle()
                assertFalse(before.contentEquals(scene.frame()))
                scene.pressEnter()
                scene.settle()
                assertTrue(scene.hasDescription("Добавить в избранное"))
                val undo = scene.clickableByText("Отменить")
                assertTrue(undo.config[SemanticsActions.RequestFocus].action?.invoke() == true)
                scene.settle()
                scene.pressEnter()
                scene.settle()
                assertTrue(scene.hasDescription("Убрать из избранного"))
            }
        }
    }

    @Test
    fun openWideFiltersLeaveTheResultsBesideThem() {
        ImageComposeScene(width = 1280, height = 960, density = Density(1f, 2f)) {
            SauceSearchFlowCatalog(darkTheme = true, blurEnabled = false, initialSheetOpen = true)
        }.use { scene ->
            scene.settle()
            val close = scene.nodeByDescription("Закрыть фильтры")
            val result = scene.clickableByText("Осенний трейл в Заельцовском парке")
            assertTrue(result.boundsInRoot.right < close.boundsInRoot.left)
            assertTrue(close.config[SemanticsActions.RequestFocus].action?.invoke() == true)
            scene.settle()
            scene.pressEnter()
            scene.settle()
            assertFalse(scene.hasDescription("Закрыть фильтры"))
        }
    }

    @Test
    fun summarySortAndResetStayOnOneRowWithLargeText() {
        for (dark in listOf(false, true)) for ((width, fontScale) in listOf(390 to 1f, 342 to 2f)) {
            ImageComposeScene(width = width, height = 900, density = Density(1f, fontScale)) {
                SauceSearchFlowCatalog(darkTheme = dark, blurEnabled = false)
            }.use { scene ->
                scene.settle()
                val summary = scene.nodeByDescription("Открыть фильтры: Бег · 2026")
                val sort = scene.nodeByDescription("Сначала новые")
                val reset = if (fontScale > 1f) scene.nodeByDescription("Сбросить")
                    else scene.clickableByText("Сбросить")
                assertEquals(summary.boundsInRoot.center.y, sort.boundsInRoot.center.y, .5f)
                assertEquals(summary.boundsInRoot.center.y, reset.boundsInRoot.center.y, .5f)
                assertTrue(summary.boundsInRoot.right <= sort.boundsInRoot.left)
                assertTrue(sort.boundsInRoot.right <= reset.boundsInRoot.left)
                for (control in listOf(summary, sort, reset)) {
                    assertTrue(control.boundsInRoot.width >= 48f)
                    assertTrue(control.boundsInRoot.height >= 48f)
                }
                assertTrue(sort.config[SemanticsActions.RequestFocus].action!!.invoke())
                scene.settle()
                scene.pressEnter()
                scene.settle()
                assertTrue(scene.hasDescription("Сначала старые"))
                assertTrue(scene.hasText("Осенний трейл в Заельцовском парке"))
            }
        }
    }

    @Test
    fun keyboardFocusIsVisibleWithoutResizingAndEnterActivatesActions() {
        for (dark in listOf(false, true)) {
            ImageComposeScene(width = 440, height = 760) {
                SauceSearchFlowCatalog(darkTheme = dark, blurEnabled = false)
            }.use { scene ->
                scene.settle()
                val targets = listOf(
                    scene.nodes().first { it.config.contains(SemanticsProperties.EditableText) },
                    scene.nodeByDescription("Фильтры"),
                    scene.nodes().first {
                        it.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty()
                            .any { label -> label.startsWith("Открыть фильтры:") }
                    },
                    scene.clickableByText("Сбросить"),
                    scene.clickableByText("Осенний трейл в Заельцовском парке"),
                )
                for (target in targets) {
                    val before = scene.frame()
                    val bounds = target.boundsInRoot
                    assertTrue(target.config[SemanticsActions.RequestFocus].action!!.invoke())
                    scene.settle()
                    assertEquals(bounds, scene.nodes().single { it.id == target.id }.boundsInRoot)
                    assertFalse(before.contentEquals(scene.frame()), "Focus outline invisible in dark=$dark for ${target.id}")
                }

                val resetButton = scene.clickableByText("Сбросить")
                assertTrue(resetButton.config[SemanticsActions.RequestFocus].action!!.invoke())
                scene.settle()
                scene.pressEnter()
                scene.settle()
                assertFalse(scene.hasText("Бег · 2026"))
            }

            ImageComposeScene(width = 440, height = 760) {
                SauceSearchFlowCatalog(darkTheme = dark, blurEnabled = false, initialPhase = CatalogSearchPhase.Empty)
            }.use { scene ->
                scene.settle()
                val resetEmpty = scene.clickableByText("Сбросить фильтры")
                val before = scene.frame()
                assertTrue(resetEmpty.config[SemanticsActions.RequestFocus].action!!.invoke())
                scene.settle()
                assertFalse(before.contentEquals(scene.frame()), "Empty-action focus invisible in dark=$dark")
                scene.pressEnter()
                scene.settle()
                assertTrue(scene.hasText("Осенний трейл в Заельцовском парке"))
            }
        }
    }

    private fun ImageComposeScene.pressEnter() {
        sendKeyEvent(KeyEvent(Key.Enter, KeyEventType.KeyDown))
        sendKeyEvent(KeyEvent(Key.Enter, KeyEventType.KeyUp))
    }

    private fun ImageComposeScene.frame(): ByteArray = render(System.nanoTime() + 2_000_000_000L).use {
        checkNotNull(it.encodeToData()).use { data -> data.bytes }
    }

    private fun ImageComposeScene.save(name: String) {
        File("build/design-system/$name.png").apply { parentFile.mkdirs(); writeBytes(frame()) }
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
        nodes().any { it.config.getOrNull(SemanticsProperties.Text).orEmpty().any { s -> s.text == label } }

    private fun ImageComposeScene.hasDescription(label: String): Boolean =
        nodes().any { label in it.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty() }

    private fun ImageComposeScene.nodeByDescription(label: String): SemanticsNode =
        nodes().first { label in it.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty() }

    private fun ImageComposeScene.clickableByText(label: String): SemanticsNode {
        var node = nodes().first { it.config.getOrNull(SemanticsProperties.Text).orEmpty().any { s -> s.text == label } }
        while (!node.config.contains(SemanticsActions.OnClick)) node = checkNotNull(node.parent)
        return node
    }

    private fun ImageComposeScene.clickText(label: String) {
        assertTrue(clickableByText(label).config[SemanticsActions.OnClick].action!!.invoke())
    }

    private fun ImageComposeScene.clickDescription(label: String) {
        assertTrue(nodeByDescription(label).config[SemanticsActions.OnClick].action!!.invoke())
    }
}
