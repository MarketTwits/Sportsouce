package com.markettwits.sportsouce.starts.starts

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.use
import com.markettwits.core.errors.api.throwable.SauceError
import com.markettwits.core_ui.items.theme.SauceTheme
import com.markettwits.sportsouce.starts.common.domain.StartsListItem
import com.markettwits.sportsouce.starts.starts.presentation.component.StartsTabUiState
import com.markettwits.sportsouce.starts.starts.presentation.components.StartsScreenList
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

@OptIn(ExperimentalComposeUiApi::class)
class StartsListStatesTest {

    @Test
    fun initialLoadingRendersSkeletonPlaceholdersWithAccessibleLabel() {
        ImageComposeScene(width = 390, height = 844) {
            SauceTheme {
                Box(Modifier.fillMaxSize().background(SauceTheme.colors.background)) {
                    StartsScreenList(
                        page = 0,
                        state = StartsTabUiState(isLoading = true, items = emptyList()),
                        onClickItem = {},
                        onClickRetry = {},
                        onLoadNext = {},
                    )
                }
            }
        }.use { scene ->
            scene.settle()
            assertNotNull(scene.description("Загрузка стартов"))
        }
    }

    @Test
    fun emptyListRendersEmptyCardWithRefreshAction() {
        var retries = 0
        ImageComposeScene(width = 390, height = 844) {
            SauceTheme {
                Box(Modifier.fillMaxSize().background(SauceTheme.colors.background)) {
                    StartsScreenList(
                        page = 0,
                        state = StartsTabUiState(items = emptyList()),
                        onClickItem = {},
                        onClickRetry = { retries++ },
                        onLoadNext = {},
                    )
                }
            }
        }.use { scene ->
            scene.settle()
            assertNotNull(scene.text("Здесь пока пусто"))
            scene.click("Обновить")
            scene.settle()
            assertEquals(1, retries)
        }
    }

    @Test
    fun refreshWithExistingItemsAndErrorKeepsItemsVisibleAndAllowsRetry() {
        var retries = 0
        val start = sampleStart()
        ImageComposeScene(width = 390, height = 844) {
            SauceTheme {
                Box(Modifier.fillMaxSize().background(SauceTheme.colors.background)) {
                    StartsScreenList(
                        page = 0,
                        state = StartsTabUiState(
                            items = listOf(start),
                            error = SauceError.Connection(IllegalStateException("offline")),
                        ),
                        onClickItem = {},
                        onClickRetry = { retries++ },
                        onLoadNext = {},
                    )
                }
            }
        }.use { scene ->
            scene.settle()
            assertNotNull(scene.text(start.name))
            assertNotNull(scene.text("Не удалось обновить список стартов"))
            scene.click("Повторить")
            scene.settle()
            assertEquals(1, retries)
        }
    }

    private fun sampleStart() = StartsListItem(
        id = 101,
        name = "Страшно добрый забег",
        image = "",
        date = "25 октября 2026",
        statusCode = StartsListItem.StatusCode(3, ""),
        description = "",
        slug = "albatros",
        place = "Новосибирск",
        onMainPage = false,
        distance = "4 км",
        kindOfSports = listOf(StartsListItem.KindOfSport(1, "Бег")),
        views = 12,
    )

    private var time = System.nanoTime()
    private fun ImageComposeScene.settle() {
        repeat(10) { time += 100_000_000L; render(time).close() }
    }

    private fun ImageComposeScene.nodes(): List<SemanticsNode> {
        fun walk(node: SemanticsNode): List<SemanticsNode> = listOf(node) + node.children.flatMap(::walk)
        return semanticsOwners.flatMap { walk(it.unmergedRootSemanticsNode) }
    }

    private fun ImageComposeScene.text(label: String) = nodes().firstOrNull {
        it.config.getOrNull(SemanticsProperties.Text)?.any { t -> t.text == label } == true
    }

    private fun ImageComposeScene.description(label: String) = nodes().firstOrNull {
        it.config.getOrNull(SemanticsProperties.ContentDescription)?.contains(label) == true
    }

    private fun ImageComposeScene.click(label: String) {
        val node = assertNotNull(text(label), "Missing $label")
        sendPointerEvent(PointerEventType.Press, node.boundsInRoot.center)
        sendPointerEvent(PointerEventType.Release, node.boundsInRoot.center)
    }
}
