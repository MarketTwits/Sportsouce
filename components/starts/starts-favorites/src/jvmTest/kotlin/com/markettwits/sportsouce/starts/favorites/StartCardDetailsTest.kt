package com.markettwits.sportsouce.starts.favorites

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.*
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Density
import com.markettwits.core_ui.items.theme.SauceTheme
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.LocalHazeBlurStyle
import com.markettwits.sportsouce.auth.cloud.model.common.AuthException
import com.markettwits.sportsouce.starts.common.domain.StartsListItem
import com.markettwits.sportsouce.starts.common.presentation.StartCardV2
import com.markettwits.sportsouce.starts.favorites.domain.StartFavoritesRepository
import com.markettwits.sportsouce.starts.favorites.presentation.components.StartCardDetailsHost
import java.io.File
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlin.test.*

@OptIn(ExperimentalComposeUiApi::class)
class StartCardDetailsTest {
    @Test
    fun moreButtonKeepsStandardSizeAndOpensDetailsAtBothScales() {
        for ((width, fontScale, dark) in listOf(Triple(390, 1f, false), Triple(390, 1f, true), Triple(320, 2f, false))) {
            val favorites = Favorites()
            val opened = mutableListOf<StartsListItem>()
            scene(favorites, width, fontScale, dark, opened::add).use { scene ->
                scene.settle()
                val title = scene.text(start.name)
                val card = title.clickableAncestor()
                val more = scene.moreButton()
                if (fontScale == 1f) assertEquals(170f, card.boundsInRoot.height)
                else assertTrue(card.boundsInRoot.height > 170f)
                assertTrue(more.boundsInRoot.height >= 48f && more.boundsInRoot.width >= 48f)
                assertFalse(title.boundsInRoot.overlaps(more.boundsInRoot))
                if (fontScale > 1f) assertTrue(more.boundsInRoot.right <= title.boundsInRoot.left)
                assertTrue(scene.text(start.displayDate).boundsInRoot.height > 0)
                assertTrue(scene.text(start.place).boundsInRoot.height > 0)
                val preview = scene.distanceTexts().single()
                assertFalse(preview.hasLinks())
                assertFalse(preview.spanStyles.any { it.item.textDecoration == TextDecoration.Underline })
                assertTrue(more.config[SemanticsActions.RequestFocus].action!!.invoke())
                scene.settle()
                assertTrue(scene.moreButton().config[SemanticsProperties.Focused])
                assertEquals(0, favorites.reads)
                scene.save("start-list-${width}-${if (dark) "dark" else "light"}")

                scene.tap(more)
                scene.settle()
                assertTrue(opened.isEmpty())
                assertEquals(1, favorites.reads)
                scene.text("Спорт Союз")
                scene.text("25 из 200")
                scene.text("Трейловый забег по лесным тропам.")
                assertFalse(scene.hasText(start.description))
                assertEquals(1, scene.distanceTexts().count { it.hasLinks() })
                scene.save("start-list-details-${width}-${if (dark) "dark" else "light"}")

                if (fontScale > 1f) {
                    val closePosition = scene.text("Закрыть").boundsInRoot
                    scene.nodes().single { it.config.contains(SemanticsActions.ScrollBy) }
                        .config[SemanticsActions.ScrollBy].action!!.invoke(0f, 10_000f)
                    scene.settle()
                    assertTrue(scene.text("Трейловый забег по лесным тропам.").boundsInRoot.height > 0)
                    assertEquals(closePosition, scene.text("Закрыть").boundsInRoot)
                }
                scene.clickText("Закрыть")
                assertFalse(scene.hasText("Свободные места"))
                scene.tap(scene.text(start.name))
                scene.settle()
                assertEquals(listOf(start), opened)
            }
        }
    }

    @Test
    fun hidesDescriptionWhenThereIsNoShortDescription() {
        for (shortDescription in listOf(null, "   ")) {
            scene(Favorites(), item = start.copy(shortDescription = shortDescription)).use { scene ->
                scene.settle()
                scene.tap(scene.moreButton())
                scene.settle()
                assertTrue(scene.hasText("Свободные места"))
                assertFalse(scene.hasText("Описание"))
                assertFalse(scene.hasText(start.description))
            }
        }
    }

    @Test
    fun canAddAndRemoveFromFavoritesAndReopenWithTheCurrentState() {
        val favorites = Favorites()
        val feedback = mutableListOf<HapticFeedbackType>()
        scene(favorites, hapticFeedback = object : HapticFeedback {
            override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) {
                feedback += hapticFeedbackType
            }
        }).use { scene ->
            scene.settle()
            scene.tap(scene.moreButton())
            scene.settle()
            favorites.writeFailure = IllegalStateException("Write failed")
            scene.clickText("Добавить в избранное")
            assertTrue(favorites.favorites.value.isEmpty())
            scene.text("Произошла ошибка. Попробуйте ещё раз.")
            assertTrue(feedback.isEmpty())
            favorites.writeFailure = null
            scene.clickText("Добавить в избранное")
            assertEquals(listOf(start), favorites.favorites.value)
            scene.clickText("Закрыть")
            scene.tap(scene.moreButton())
            scene.settle()
            scene.clickText("Убрать из избранного")
            assertTrue(favorites.favorites.value.isEmpty())
            assertTrue(scene.hasText("Добавить в избранное"))
            assertEquals(2, favorites.reads)
            assertEquals(listOf(HapticFeedbackType.Confirm), feedback)
        }
    }

    @Test
    fun quickBadgesShowWhenHasAlbumsOrResultsWithoutChangingCardHeight() {
        scene(
            favorites = Favorites(),
            item = start.copy(hasAlbums = true, hasResults = true),
        ).use { scene ->
            scene.settle()
            val card = scene.text(start.name).clickableAncestor()
            assertEquals(170f, card.boundsInRoot.height)
            assertTrue(scene.hasText("Фото"))
            assertTrue(scene.hasText("Протокол"))
            assertEquals(1, scene.distanceTexts().size)
        }
    }

    @Test
    fun failedFavoriteRequestStaysInTheSheetAndGuestSeesSignInMessage() {
        val favorites = Favorites().apply { failure = IllegalStateException("Request failed") }
        scene(favorites).use { scene ->
            scene.settle()
            scene.tap(scene.moreButton())
            scene.settle()
            assertFalse(scene.hasText("Добавить в избранное"))
            favorites.failure = AuthException("Guest")
            scene.clickText("Повторить")
            scene.text("Войдите в аккаунт, чтобы сохранять старты в избранное.")
            assertFalse(scene.hasText("Добавить в избранное"))
            assertTrue(scene.hasText("Закрыть"))
        }
    }

    @Test
    fun duplicateTapsDoNotRepeatTheWriteAndClosingTheSheetDoesNotCancelIt() {
        val allowSave = CompletableDeferred<Unit>()
        val favorites = Favorites().apply { writeGate = allowSave }
        scene(favorites).use { scene ->
            scene.settle()
            scene.tap(scene.moreButton())
            scene.settle()
            val favorite = scene.text("Добавить в избранное").clickableAncestor()
            val originalBounds = favorite.boundsInRoot
            val click = favorite.config[SemanticsActions.OnClick].action!!
            click()
            click()
            scene.settle()
            assertEquals(1, favorites.writes)
            assertTrue(favorites.favorites.value.isEmpty())
            val saving = scene.text("Добавить в избранное").clickableAncestor()
            assertEquals(originalBounds, saving.boundsInRoot)
            assertEquals("Загрузка", saving.config[SemanticsProperties.StateDescription])

            scene.clickText("Закрыть")
            allowSave.complete(Unit)
            scene.settle()
            assertEquals(listOf(start), favorites.favorites.value)
            scene.tap(scene.moreButton())
            scene.settle()
            scene.text("Убрать из избранного")
            assertEquals(1, favorites.writes)
        }
    }

    private val start = StartsListItem(
        id = 315,
        name = "Кросс-трейл Альбатрос",
        image = "",
        date = "20 сентября 2026",
        statusCode = StartsListItem.StatusCode(3, ""),
        description = "Подробная информация о старте и правилах участия.",
        slug = "albatros",
        place = "Новосибирск, комплекс Альбатрос",
        onMainPage = false,
        distance = """<b>Дистанции</b> 6 км, <a href="https://example.org/course">12 км</a> и 18 км""",
        kindOfSports = listOf(StartsListItem.KindOfSport(1, "Бег")),
        organizers = listOf(StartsListItem.Organizer("Спорт Союз", "", true)),
        slots = StartsListItem.Slots("25", "200", true),
        views = 123,
        shortDescription = "<p>Трейловый забег по лесным тропам.</p>",
    )

    private class Favorites : StartFavoritesRepository {
        override val favorites = MutableStateFlow(emptyList<StartsListItem>())
        var reads = 0
        var failure: Exception? = null
        var writeFailure: Exception? = null
        var writeGate: CompletableDeferred<Unit>? = null
        var writes = 0

        override suspend fun refresh(): Result<List<StartsListItem>> =
            failure?.let { Result.failure(it) } ?: Result.success(favorites.value)

        override suspend fun isStartInFavorite(startId: Int): Result<Boolean> {
            reads++
            return refresh().map { starts -> starts.any { it.id == startId } }
        }

        override suspend fun add(startsListItem: StartsListItem) {
            writes++
            writeGate?.await()
            writeFailure?.let { throw it }
            favorites.value += startsListItem
        }
        override suspend fun remove(startsListItem: StartsListItem) { favorites.value -= startsListItem }
    }

    private fun scene(
        favorites: Favorites,
        width: Int = 390,
        fontScale: Float = 1f,
        dark: Boolean = false,
        onOpen: (StartsListItem) -> Unit = {},
        item: StartsListItem = start,
        hapticFeedback: HapticFeedback? = null,
    ) = ImageComposeScene(width, 850, density = Density(1f, fontScale)) {
        SauceTheme(darkTheme = dark) {
            Box(Modifier.fillMaxSize().background(SauceTheme.colors.background)) {
                CompositionLocalProvider(
                    LocalHapticFeedback provides (hapticFeedback ?: LocalHapticFeedback.current),
                    LocalHazeBlurStyle provides HazeBlurStyle { blurEnabled(fontScale == 1f) },
                ) {
                    StartCardDetailsHost(favorites) { StartCardV2(start = item, onItemClick = onOpen) }
                }
            }
        }
    }

    private var time = System.nanoTime()
    private fun ImageComposeScene.settle() { repeat(16) { time += 75_000_000; render(time).close() } }

    private fun ImageComposeScene.nodes(): List<SemanticsNode> {
        fun walk(node: SemanticsNode): List<SemanticsNode> = listOf(node) + node.children.flatMap(::walk)
        return semanticsOwners.flatMap { walk(it.unmergedRootSemanticsNode) }
    }

    private fun ImageComposeScene.moreButton(): SemanticsNode = nodes().first {
        it.config.getOrNull(SemanticsProperties.ContentDescription)?.contains("Подробнее о старте") == true
    }.clickableAncestor()

    private fun ImageComposeScene.text(value: String): SemanticsNode = nodes().first {
        it.config.getOrNull(SemanticsProperties.Text)?.any { it.text == value } == true
    }

    private fun ImageComposeScene.hasText(value: String): Boolean = nodes().any {
        it.config.getOrNull(SemanticsProperties.Text)?.any { it.text == value } == true
    }

    private fun ImageComposeScene.distanceTexts() = nodes().flatMap {
        it.config.getOrNull(SemanticsProperties.Text).orEmpty().filter { text -> text.text.startsWith("Дистанции") }
    }

    private fun AnnotatedString.hasLinks() = getLinkAnnotations(0, length).isNotEmpty()

    private fun SemanticsNode.clickableAncestor(): SemanticsNode =
        generateSequence(this) { it.parent }.first { it.config.contains(SemanticsActions.OnClick) }

    private fun ImageComposeScene.clickText(value: String) {
        text(value).clickableAncestor().config[SemanticsActions.OnClick].action!!.invoke()
        settle()
    }

    private fun ImageComposeScene.tap(node: SemanticsNode) {
        sendPointerEvent(PointerEventType.Press, node.boundsInRoot.center)
        sendPointerEvent(PointerEventType.Release, node.boundsInRoot.center)
    }

    private fun ImageComposeScene.save(name: String) {
        time += 75_000_000
        render(time).use { image -> image.encodeToData()!!.use { data ->
            File("build/design-system/$name.png").apply { parentFile.mkdirs(); writeBytes(data.bytes) }
        } }
    }
}
