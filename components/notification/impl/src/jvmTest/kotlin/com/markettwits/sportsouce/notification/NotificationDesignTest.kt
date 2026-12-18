package com.markettwits.sportsouce.notification

import androidx.compose.foundation.background
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.LocalHazeBlurStyle
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.paging.*
import com.markettwits.core_ui.items.theme.SauceTheme
import com.markettwits.sportsouce.notification.impl.domain.*
import com.markettwits.sportsouce.notification.api.model.*
import com.markettwits.sportsouce.notification.impl.presentation.screen.*
import com.markettwits.sportsouce.notification.impl.presentation.store.NotificationStoreFactory
import com.arkivanov.mvikotlin.main.store.DefaultStoreFactory
import com.arkivanov.mvikotlin.extensions.coroutines.stateFlow
import kotlinx.coroutines.flow.MutableStateFlow
import com.markettwits.sportsouce.notification.api.store.NotificationStore
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.*
import java.io.File
import kotlin.test.*
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import com.markettwits.core_ui.items.theme.DeepBlackSauceColors

@OptIn(ExperimentalComposeUiApi::class, ExperimentalCoroutinesApi::class)
class NotificationDesignTest {
    private val scheduler = TestCoroutineScheduler()
    private val sceneDispatcher = StandardTestDispatcher(scheduler)

    @BeforeTest fun main() { Dispatchers.setMain(UnconfinedTestDispatcher(scheduler)) }
    @AfterTest fun resetMain() { Dispatchers.resetMain() }
    private var time = 0L
    private val item = InboxNotification(20262, createdAt = "2026-10-11T09:00:07Z", notification = NotificationContent(
        "Поделитесь впечатлениями о старте", "Спасибо за участие! Оставьте отзыв — это поможет сделать следующие старты лучше.",
        "auto_start_review", "start_completed", 313, "Парковая эстафета"))

    @Test fun inboxFitsPhonesTabletsDarkThemeAndLargeFonts() {
        for (dark in listOf(false, true)) for ((width, scale) in listOf(390 to 1f, 320 to 2f, 800 to 1f)) {
            val feed = flowOf(PagingData.from(listOf(
                item,
                item.copy(id = 1, isRead = true, notification = item.notification.copy(templateKind = "registration_open")),
                item.copy(id = 2, notification = item.notification.copy(templateKind = "start_reminder")),
            ), sourceLoadStates =
                LoadStates(LoadState.NotLoading(true), LoadState.NotLoading(true), LoadState.NotLoading(true))))
            ImageComposeScene(width, 1700, density = Density(1f, scale), coroutineContext = sceneDispatcher) {
                SauceTheme(darkTheme = dark) {
                    Box(Modifier.fillMaxSize().background(SauceTheme.colors.background)) {
                        CompositionLocalProvider(LocalHazeBlurStyle provides HazeBlurStyle { blurEnabled(false) }) {
                            NotificationInboxScreen(NotificationStore.State(feed = feed, unreadCount = 20)) {}
                        }
                    }
                }
            }.use { scene ->
                scene.settle()
                assertTrue(scene.texts().contains(item.notification.title))
                if (width <= 390) scene.save("inbox-${if (dark) "dark" else "light"}-$width")
                scene.checkText()
                val tabs = scene.nodes().filter { it.config.getOrNull(SemanticsProperties.Role) == Role.Tab }
                assertEquals(4, tabs.size)
                assertTrue(tabs.all { it.config.contains(SemanticsActions.RequestFocus) })
                val title = scene.nodes().first { node ->
                    node.config.getOrNull(SemanticsProperties.Text)?.any { it.text == "Уведомления" } == true
                }
                val headerAction = scene.nodes().first { "Назад" in it.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty() }
                val titleLayouts = mutableListOf<TextLayoutResult>()
                assertTrue(title.config[SemanticsActions.GetTextLayoutResult].action!!.invoke(titleLayouts))
                assertEquals(1, titleLayouts.single().lineCount)
                val headingBottom = maxOf(title.boundsInRoot.bottom, headerAction.boundsInRoot.bottom)
                assertEquals(1, tabs.map { it.positionInRoot.y }.distinct().size)
                assertTrue(tabs.all { it.positionInRoot.y >= headingBottom }, "Tabs must sit below the header")
            }
        }
    }

    @Test fun tapsAndSwipesKeepTheSelectedCategoryAndShowItsOwnFeed() {
        val events = mutableListOf<NotificationStore.Intent>()
        val organizerItem = InboxNotification(12, isRead = true, notification = NotificationContent("Сообщение организатора"))
        val feed = flowOf(PagingData.from(listOf(item, organizerItem)))
        var state by mutableStateOf(NotificationStore.State(feed = feed, unreadCount = 20))
        ImageComposeScene(390, 800, coroutineContext = sceneDispatcher) {
            SauceTheme {
                NotificationInboxScreen(state) { intent ->
                    events += intent
                    if (intent is NotificationStore.Intent.Filter) {
                        state = state.copy(filter = intent.filter)
                    }
                }
            }
        }.use { scene ->
            fun tab(label: String): SemanticsNode {
                return scene.nodes().asSequence().filter { node ->
                    node.config.getOrNull(SemanticsProperties.Text)?.any { it.text == label } == true
                }.mapNotNull { text ->
                    generateSequence(text) { it.parent }.firstOrNull { it.config.getOrNull(SemanticsProperties.Role) == Role.Tab }
                }.first()
            }
            scene.settle()
            assertTrue(tab("Все").config[SemanticsProperties.Selected])
            assertTrue(organizerItem.notification.title in scene.texts())
            assertTrue(tab("Непрочитанные ·\u00A020").config[SemanticsActions.OnClick].action!!.invoke())
            scene.settle()
            assertTrue(tab("Непрочитанные ·\u00A020").config[SemanticsProperties.Selected])
            assertTrue(item.notification.title in scene.texts())
            assertFalse(organizerItem.notification.title in scene.texts())

            scene.swipe(fromX = 330f, toX = 48f)
            assertTrue(tab("Системные").config[SemanticsProperties.Selected])
            assertTrue(item.notification.title in scene.texts())

            scene.swipe(fromX = 330f, toX = 48f)
            val organizerTab = tab("От организатора")
            assertTrue(organizerTab.config[SemanticsProperties.Selected])
            assertEquals(organizerTab.size.width.toFloat(), organizerTab.boundsInRoot.width, 1f)
            assertTrue(organizerItem.notification.title in scene.texts())
            assertFalse(item.notification.title in scene.texts())

            scene.swipe(fromX = 48f, toX = 330f)
            assertTrue(tab("Системные").config[SemanticsProperties.Selected])
            assertEquals(
                listOf(NotificationFilter.Unread, NotificationFilter.System, NotificationFilter.Organizer, NotificationFilter.System),
                events.filterIsInstance<NotificationStore.Intent.Filter>().map { it.filter },
            )
        }
    }

    @Test fun unreadFilterLoadsPastCompletelyFilteredPagesAndReadDoesNotRefetchThem() {
        val requests = mutableListOf<Int>()
        val repository = object : NotificationRepository {
            override val unreadCount = MutableStateFlow(1)
            override val readState = MutableStateFlow(NotificationReadState())
            override suspend fun page(offset: Int, limit: Int): NotificationPage {
                requests += offset
                return NotificationPage(41, (offset until minOf(offset + limit, 41)).map { index ->
                    item.copy(id = index, isRead = index < 40)
                })
            }
            override suspend fun refreshUnreadCount() = Unit
            override suspend fun read(item: InboxNotification) {
                readState.value = readState.value.copy(readIds = setOf(item.id))
                unreadCount.value = 0
            }
            override suspend fun readAll() = Unit
            override fun clear() = Unit
        }
        val store = NotificationStoreFactory(DefaultStoreFactory(), repository).create()
        store.accept(NotificationStore.Intent.Filter(NotificationFilter.Unread))
        try {
            ImageComposeScene(390, 800, coroutineContext = sceneDispatcher) {
                val state by store.stateFlow.collectAsState()
                SauceTheme { NotificationContent(state, store::accept) }
            }.use { scene ->
                scene.settle()
                assertTrue(40 in requests, "Filtered pages should not hide unread messages on later pages: $requests")
                assertTrue(scene.texts().contains(item.notification.title))
                val before = requests.size
                store.accept(NotificationStore.Intent.Read(item.copy(id = 40)))
                scene.settle()
                assertTrue(scene.texts().contains("Всё прочитано"))
                assertEquals(before, requests.size, "Reading should update cached pages without another request")
            }
        } finally { store.dispose() }
    }

    @Test fun unreadCardSwipeAndPagerCanCoexist() {
        val events = mutableListOf<NotificationStore.Intent>()
        val feed = flowOf(PagingData.from(listOf(item)))
        val state = NotificationStore.State(feed = feed, unreadCount = 1)
        ImageComposeScene(390, 800, coroutineContext = sceneDispatcher) {
            SauceTheme { NotificationInboxScreen(state, events::add) }
        }.use { scene ->
            scene.settle()
            val title = scene.nodes().first { node ->
                node.config.getOrNull(SemanticsProperties.Text).orEmpty().any { it.text == item.notification.title }
            }
            val y = title.boundsInRoot.center.y
            scene.swipe(56f, 230f, y)
            assertEquals(NotificationStore.Intent.Read(item), events.single())
            scene.swipe(330f, 48f, y)
            assertEquals(NotificationStore.Intent.Filter(NotificationFilter.Unread), events.last())
        }
    }

    @Test fun groupsUseLocalCalendarDaysEvenAcrossTheNewYear() {
        val today = LocalDate(2027, 1, 1)
        val zone = TimeZone.of("Asia/Novosibirsk")
        assertEquals(NotificationStamp("Сегодня", "00:15"), notificationStamp("2026-12-31T17:15:00Z", today, zone))
        assertEquals(NotificationStamp("Вчера", "23:59"), notificationStamp("2026-12-31T16:59:00Z", today, zone))
        assertEquals(NotificationStamp("Ранее", "30.12.2026 · 07:00"), notificationStamp("2026-12-30T00:00:00Z", today, zone))
        assertEquals(NotificationStamp("Ранее", ""), notificationStamp("", today, zone))
    }

    @Test fun swipeFromIconReadsOnlyUnreadAndAvailableMessages() {
        val events = mutableListOf<NotificationStore.Intent>()
        var pending by mutableStateOf(false)
        var read by mutableStateOf(false)
        ImageComposeScene(390, 600, coroutineContext = sceneDispatcher) {
            SauceTheme(colors = DeepBlackSauceColors, darkTheme = true) {
                NotificationCard(item.copy(isRead = read), pending, events::add)
            }
        }.use { scene ->
            scene.settle()
            scene.swipe(56f, 90f, 45f)
            assertTrue(events.isEmpty())
            scene.swipe(56f, 248f, 45f)
            assertEquals(listOf<NotificationStore.Intent>(NotificationStore.Intent.Read(item)), events)
            pending = true
            scene.settle()
            scene.swipe(56f, 248f, 45f)
            pending = false
            read = true
            scene.settle()
            scene.swipe(56f, 248f, 45f)
            assertEquals(1, events.size)
        }
    }

    @Test fun cardActionsMarkTheDeliveryIdAndOpenItsRelatedStart() {
        val events = mutableListOf<NotificationStore.Intent>()
        ImageComposeScene(390, 600, coroutineContext = sceneDispatcher) {
            SauceTheme { NotificationCard(item, false, events::add) }
        }.use { scene ->
            scene.settle()
            val open = scene.nodes().first { node -> node.config.getOrNull(SemanticsProperties.Text)?.any { it.text == "Открыть старт" } == true }
            var target: SemanticsNode? = open
            while (target != null && target.config.getOrNull(SemanticsActions.OnClick) == null) target = target.parent
            assertTrue(assertNotNull(target).config[SemanticsActions.OnClick].action!!.invoke())
            assertEquals(NotificationStore.Intent.Read(item, openStart = true), events.single())
        }
    }

    private fun ImageComposeScene.swipe(fromX: Float, toX: Float, y: Float = 480f) {
        fun touch(type: PointerEventType, x: Float) {
            sendPointerEvent(type, Offset(x, y), timeMillis = time / 1_000_000, type = PointerType.Touch)
            scheduler.runCurrent()
            time += 20_000_000L
            render(time).close()
        }
        touch(PointerEventType.Press, fromX)
        repeat(10) { step -> touch(PointerEventType.Move, fromX + (toX - fromX) * ((step + 1) / 10f)) }
        touch(PointerEventType.Release, toX)
        settle()
    }

    private fun ImageComposeScene.settle() {
        repeat(12) {
            scheduler.runCurrent()
            time += 100_000_000L
            render(time).close()
        }
    }
    private fun ImageComposeScene.nodes(): List<SemanticsNode> {
        fun walk(node: SemanticsNode): List<SemanticsNode> = listOf(node) + node.children.flatMap(::walk)
        return semanticsOwners.flatMap { walk(it.unmergedRootSemanticsNode) }
    }
    private fun ImageComposeScene.texts() = nodes().flatMap { it.config.getOrNull(SemanticsProperties.Text).orEmpty() }.map { it.text }
    private fun ImageComposeScene.checkText() { nodes().forEach { node ->
        val layouts = mutableListOf<TextLayoutResult>()
        val getTextLayout = node.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action ?: return@forEach
        if (!getTextLayout(layouts)) return@forEach
        layouts.forEach { layout ->
            assertFalse(layout.didOverflowHeight, layout.layoutInput.text.text)
            if (generateSequence(node) { it.parent }.any { it.config.getOrNull(SemanticsProperties.Role) == Role.Tab }) {
                assertEquals(1, layout.lineCount)
                assertEquals(layout.layoutInput.text.length, layout.getLineEnd(0, visibleEnd = true))
            }
            for (line in 0 until layout.lineCount) {
                val right = layout.getLineRight(line)
                assertTrue(right <= layout.size.width + 1f, "${layout.layoutInput.text.text}: line ends at $right of ${layout.size.width}")
            }
        }
    } }
    private fun ImageComposeScene.save(name: String) { render(time + 100_000_000L).use { frame ->
        frame.encodeToData()!!.use { data -> File("build/design-system/$name.png").apply { parentFile.mkdirs(); writeBytes(data.bytes) } }
    } }
}
