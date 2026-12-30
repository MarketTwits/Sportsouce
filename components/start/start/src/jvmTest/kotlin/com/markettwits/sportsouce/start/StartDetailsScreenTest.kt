package com.markettwits.sportsouce.start

import androidx.compose.foundation.layout.*
import com.markettwits.core_ui.items.icons.SauceIcons
import com.markettwits.sportsouce.bottom_bar.component.component.BottomBarComponent
import com.markettwits.sportsouce.bottom_bar.component.listener.BottomBarVisibilityListener
import com.markettwits.sportsouce.bottom_bar.components.BottomBarScaffold
import com.markettwits.sportsouce.bottom_bar.model.BottomBarConfiguration
import com.markettwits.sportsouce.bottom_bar.model.BottomBarState
import com.markettwits.sportsouce.bottom_bar.model.BottomNavigationItem
import com.markettwits.sportsouce.start.presentation.start.component.StartScreenComponent
import com.markettwits.sportsouce.start.presentation.start.screen.StartScreen
import com.markettwits.sportsouce.start.support.presentation.component.StartSupportComponent
import com.markettwits.sportsouce.start.support.domain.StartDonationCheck
import com.markettwits.sportsouce.start.support.presentation.store.StartSupportStore
import kotlinx.coroutines.flow.MutableStateFlow
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import androidx.compose.ui.layout.onGloballyPositioned
import com.markettwits.core_ui.items.components.navigation.LocalNavigationViewport
import com.markettwits.core_ui.items.components.navigation.NavigationViewport
import com.markettwits.core_ui.items.event.EventContent
import com.markettwits.core_ui.items.event.StateEventWithContentTriggered
import com.markettwits.core_ui.items.theme.SauceTheme
import com.markettwits.core_ui.items.theme.DeepBlackSauceColors
import com.markettwits.core_ui.items.theme.SauceEffects
import com.markettwits.core_ui.items.theme.SauceEffectsProvider
import com.markettwits.sportsouce.auth.cloud.model.common.AuthException
import com.markettwits.sportsouce.start.presentation.start.components.StartDetailsBody
import com.markettwits.sportsouce.start.presentation.start.store.StartScreenStore
import com.markettwits.sportsouce.start.presentation.start.store.StartScreenStoreFactory
import com.markettwits.sportsouce.start.presentation.start.component.StartScreenInput
import com.markettwits.sportsouce.start.domain.StartParticipantInfo
import com.markettwits.sportsouce.start.domain.StartRefundRules
import com.markettwits.sportsouce.start.domain.StartRepository
import com.markettwits.sportsouce.start.domain.mapper.StartItemToStartsListItemMapper
import com.markettwits.IntentAction
import com.markettwits.crashlitics.api.tracker.ExceptionTracker
import com.arkivanov.mvikotlin.main.store.DefaultStoreFactory
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import com.arkivanov.mvikotlin.extensions.coroutines.labels
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.*
import java.lang.reflect.Proxy
import com.markettwits.sportsouce.start.cloud.model.start.fields.DistinctDistance
import com.markettwits.sportsouce.start.domain.StartItem
import com.markettwits.sportsouce.start.presentation.membres.models.StartMembersUi
import com.markettwits.sportsouce.start.presentation.result.model.MemberResult
import com.markettwits.sportsouce.start.presentation.start.component.StartFavoriteState
import com.markettwits.sportsouce.start.presentation.start.screen.StartScreenContent
import com.markettwits.sportsouce.starts.common.presentation.startStatusMessage
import java.io.File
import java.io.ByteArrayInputStream
import javax.imageio.ImageIO
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.graphics.toPixelMap
import com.markettwits.sportsouce.start.presentation.start.components.StartFavoriteActionButton
import com.markettwits.core_ui.items.theme.sauceColors
import kotlin.math.abs
import kotlin.time.Instant
import kotlin.test.*

/** Checks the real details screen viewport, rather than isolated sample cards. */
@OptIn(ExperimentalComposeUiApi::class)
class StartDetailsScreenTest {
    private val members = listOf(StartMembersUi.Single(1, "Анна", "Иванова", "Трейл 12 км", "", "", ""))
    private val start = StartItem(
        id = 315, title = "Кросс трейл Альбатрос", startPlace = "Новосибирск, комплекс «Альбатрос»", slug = "albatros", image = "",
        startMembersUi = members, kindOfSports = emptyList(), sponsors = emptyList(), startSeries = StartItem.StartSeries.Empty,
        startStatus = StartItem.StartStatus(3, "Регистрация открыта"), startData = "", startAlbum = emptyList(), startTime = "20 сентября 2026",
        description = "<p>Осенний трейл для участников с разным опытом.</p>".repeat(15),
        paymentDisabled = false, regLink = "", regOnSite = true, reviewState = StartItem.ReviewState.NoReviews,
        distanceInfoNew = listOf(DistinctDistance(null, null, null, null, format = null, id = 1, infiniteSlots = true,
            name = "Трейл 12 км", openSlots = null, orderNumber = 1, slots = null, stages = emptyList(), staticPrice = null)),
        conditionDetails = listOf(StartItem.ConditionDetail.Regulation("<p>Регламент</p>")), distanceMapNew = emptyList(), paymentType = "",
        organizers = emptyList(), membersResults = listOf(MemberResult("42", emptyMap(), "Трейл 12 км", "Ж18", 1, "Анна Иванова", 1,
            "00:50:00", "Ж", "", 315, "")), conditionFile = StartItem.ConditionFile.Empty,
        commentsRemote = StartItem.Comments(315, emptyList()), result = emptyList(), usefulLinks = emptyList(),
        startTimes = StartItem.StartTimes("", "", "", ""),
    )

    @Test
    fun inlineSectionPickerScrollsWithContentAndOnlyListsAvailableSections() {
        for (colors in listOf(
            com.markettwits.core_ui.items.theme.LightSauceColors,
            com.markettwits.core_ui.items.theme.DarkSauceColors,
            DeepBlackSauceColors,
        )) {
            val minimal = colors == DeepBlackSauceColors
            ImageComposeScene(360, 740, density = Density(1f, if (minimal) 1.65f else 1f)) {
                SauceTheme(colors = colors, darkTheme = colors != com.markettwits.core_ui.items.theme.LightSauceColors) {
                    SauceEffectsProvider(if (minimal) SauceEffects.Minimal else SauceEffects.Full) {
                        Details(start)
                    }
                }
            }.use { scene ->
                scene.settle()
                val controlsBottom = scene.descriptionAction("Назад").boundsInRoot.bottom
                val initial = scene.action("Разделы старта").positionInRoot.y
                assertTrue(initial > scene.action("Результаты").positionInRoot.y)
                assertTrue(initial < scene.text("Дистанции").positionInRoot.y)
                assertTrue(scene.nodes().none {
                    it.config.getOrNull(SemanticsProperties.ContentDescription)?.contains("Разделы старта") == true
                })
                scene.scrollBy(initial - 320f)
                val menu = scene.action("Разделы старта")
                assertTrue(menu.boundsInRoot.top in 200f..410f)
                assertTrue(menu.boundsInRoot.height >= 48f)
                assertTrue(menu.config[SemanticsActions.RequestFocus].action!!.invoke())
                scene.settle()
                scene.save("start-picker-${colors.background.toArgb()}")
                scene.click("Разделы старта")
                scene.save("start-sections-${colors.background.toArgb()}")
                val actions = scene.nodes().filter { it.config.contains(SemanticsActions.OnClick) }
                    .flatMap { it.config.getOrNull(SemanticsProperties.Text).orEmpty().map { span -> span.text } }
                assertTrue("Отзывы и комментарии" in actions, actions.toString())
                assertTrue("Дистанции" in actions && "О старте" in actions)
                assertFalse(listOf("Фотоальбомы", "Рейтинг", "Организаторы", "Документы").any { it in actions })
                scene.click("Дистанции")
                val heading = scene.text("Дистанции").positionInRoot.y
                assertTrue(heading in controlsBottom..185f, "Unexpected heading y=$heading")
                scene.scrollBy(-240f)
                scene.click("Разделы старта")
                scene.click("Отзывы и комментарии")
                assertTrue(scene.text("COMMENTS_END").positionInRoot.y in 60f..740f)
            }
        }
    }

    @Test
    fun sectionPickerDoesNotRequireParticipantsAndHidesForASingleDestination() {
        var data by mutableStateOf(start.copy(startMembersUi = emptyList(), membersResults = emptyList()))
        ImageComposeScene(390, 844) { SauceTheme { Details(data) } }.use { scene ->
            scene.settle()
            assertTrue(scene.action("Разделы старта").positionInRoot.y < scene.text("Дистанции").positionInRoot.y)
            data = data.copy(distanceInfoNew = emptyList(), description = "")
            scene.settle()
            assertTrue(scene.nodes().none {
                it.config.getOrNull(SemanticsProperties.Text)?.any { text -> text.text == "Разделы старта" } == true
            })
        }
    }

    @Test
    fun registrationNoticeUsesOnlyTheCurrentStartAndShowsTheUnpaidAmount() {
        val component = object : StartScreenComponent {
            override val start = MutableStateFlow(StartScreenStore.State(startItem =
                this@StartDetailsScreenTest.start.copy(
                    startTimes = this@StartDetailsScreenTest.start.startTimes.copy(startsAt = Instant.parse("2099-08-14T07:00:00Z")),
                ),
            ))
            override fun obtainEvent(intent: StartScreenStore.Intent) = Unit
        }
        val paid = StartDonationCheck("none", null, null, hasConfirmedRegistration = true)
        val support = object : StartSupportComponent {
            override val state = MutableStateFlow(StartSupportStore.State(startId = start.id + 1, registrationCheck = paid))
            override fun obtainEvent(intent: StartSupportStore.Intent) = Unit
        }
        val registered = "Вы зарегистрированы на старт"
        val reserved = "Слот зарезервирован"
        val awaitingPayment = "Регистрация не оплачена — 7 500 ₽"
        ImageComposeScene(width = 390, height = 844) {
            SauceTheme { StartScreen(component, support) }
        }.use { scene ->
            fun hasNotice() = scene.nodes().any {
                it.config.getOrNull(SemanticsProperties.Text).orEmpty().any { text ->
                    text.text == registered || text.text == reserved || text.text == awaitingPayment
                }
            }
            scene.settle()
            assertFalse(hasNotice())

            support.state.value = support.state.value.copy(startId = start.id)
            scene.settle()
            val button = scene.action("Зарегистрироваться").boundsInRoot
            val reservedBounds = scene.text(reserved).boundsInRoot
            assertTrue(reservedBounds.top >= button.bottom)
            assertEquals(button.center.x, reservedBounds.center.x, 1f)
            scene.save("start-registration-reserved")

            component.start.value = component.start.value.copy(startItem = start)
            scene.settle()
            assertTrue(scene.text(registered).boundsInRoot.top >= button.bottom)

            val unpaid = StartDonationCheck("none", StartDonationCheck.Registration(1, 3, 750000, true), null)
            support.state.value = support.state.value.copy(registrationCheck = unpaid)
            scene.settle()
            val notice = scene.text(awaitingPayment)
            assertTrue(notice.boundsInRoot.top >= button.bottom)
            assertEquals(button.center.x, notice.boundsInRoot.center.x, 1f)
            assertEquals(button, scene.action("Зарегистрироваться").boundsInRoot)
            val layout = scene.layoutOf(awaitingPayment)
            assertFalse(layout.hasVisualOverflow, "${layout.size}, ${layout.layoutInput.constraints}")
            assertEquals(TextAlign.Center, layout.layoutInput.style.textAlign)
            assertTrue(scene.layoutOf("Регистрация открыта").layoutInput.style.fontSize.value > layout.layoutInput.style.fontSize.value)
            scene.save("start-registration-notice")

            support.state.value = support.state.value.copy(registrationCheck = StartDonationCheck("none", null, null))
            scene.settle()
            assertFalse(hasNotice())
        }
    }

    @Test
    fun floatingRegistrationRemainsFocusableAndOpensOnceAtEveryEffectsLevel() {
        for (effects in SauceEffects.entries) {
            val events = mutableListOf<String>()
            ImageComposeScene(390, 844, density = Density(1f, 1.5f)) {
                SauceTheme(colors = DeepBlackSauceColors, darkTheme = true) {
                    SauceEffectsProvider(effects) { Details(start, onAction = events::add) }
                }
            }.use { scene ->
                scene.settle()
                scene.scrollToEnd()
                val button = scene.action("Зарегистрироваться")
                assertTrue(button.config[SemanticsActions.RequestFocus].action!!.invoke())
                scene.settle()
                assertTrue(scene.action("Зарегистрироваться").config[SemanticsProperties.Focused])
                scene.click("Зарегистрироваться")
                assertEquals(listOf("register"), events)
            }
        }
    }

    @Test
    fun registrationIsBelowTheStatusThenMovesAboveTheLastContentWhenScrolled() {
        for (dark in listOf(false, true)) for (scale in listOf(1f, 2f)) {
            ImageComposeScene(width = 390, height = 844, density = Density(1f, scale)) {
                SauceTheme(darkTheme = dark) { Details(start) }
            }.use { scene ->
                scene.settle(); scene.assertTextFits()
                val title = scene.text(start.title)
                val date = scene.text(start.startTime)
                val inline = scene.action("Зарегистрироваться").boundsInRoot
                assertTrue(title.boundsInRoot.top >= 64f)
                if (scale == 1f) {
                    val status = scene.text("Регистрация открыта").boundsInRoot
                    assertTrue(status.bottom < inline.top)
                    assertTrue(inline.bottom < date.boundsInRoot.top)
                }
                val description = scene.text("О старте")
                for (label in listOf("Участники", "Результаты", "Дистанции", "Регламент")) {
                    assertTrue(scene.text(label).positionInRoot.y < description.positionInRoot.y, "$label is buried below the description")
                }
                scene.save("start-screen-${if (dark) "dark" else "light"}-${(scale * 100).toInt()}")
                scene.scrollToEnd(); scene.assertTextFits()
                val last = scene.text("COMMENTS_END")
                val floating = scene.action("Зарегистрироваться").boundsInRoot
                assertTrue(last.boundsInRoot.height > 0f && last.boundsInRoot.bottom <= floating.top,
                    "Last content must be reachable above registration")
                if (scale == 1f) assertTrue(floating.width < inline.width)
                scene.save("start-screen-end-${if (dark) "dark" else "light"}-${(scale * 100).toInt()}")
                scene.scrollBy(-100000f)
                assertEquals(inline, scene.action("Зарегистрироваться").boundsInRoot)
            }
        }
    }

    @Test
    fun snackbarReservesSpaceOnlyWhileRegistrationFloats() {
        val message = "Старт добавлен в избранное"
        val component = object : StartScreenComponent {
            override val start = MutableStateFlow(StartScreenStore.State(
                startItem = this@StartDetailsScreenTest.start,
                event = StateEventWithContentTriggered(EventContent(true, message)),
            ))
            override fun obtainEvent(intent: StartScreenStore.Intent) = Unit
        }
        val support = object : StartSupportComponent {
            override val state = MutableStateFlow(StartSupportStore.State())
            override fun obtainEvent(intent: StartSupportStore.Intent) = Unit
        }
        ImageComposeScene(width = 390, height = 844) {
            SauceTheme { StartScreen(component, support) }
        }.use { scene ->
            scene.settle()
            val initial = scene.text(message).boundsInRoot
            assertTrue(initial.bottom > 790f)
            scene.scrollToEnd()
            val button = scene.action("Зарегистрироваться").boundsInRoot
            val lifted = scene.text(message).boundsInRoot
            assertTrue(lifted.bottom < button.top)
            assertTrue(initial.top - lifted.top >= button.height)
            scene.scrollBy(-100000f)
            assertEquals(initial, scene.text(message).boundsInRoot)
        }
    }

    @Test
    fun actualDetailsScreenDrawsBehindTheDockAndKeepsRegistrationSafe() {
        val tabs = listOf(
            Triple("Старты", SauceIcons.FlagFilled, BottomBarConfiguration.Home),
            Triple("Обзор", SauceIcons.TimelineFilled, BottomBarConfiguration.Review),
            Triple("Профиль", SauceIcons.ProfileFilled, BottomBarConfiguration.Profile),
        ).map { (title, icon, destination) -> BottomNavigationItem(title, icon, icon, false, bottomBarConfiguration = destination) }
        val bottom = object : BottomBarComponent {
            override val state = MutableStateFlow(BottomBarState(true, BottomBarConfiguration.Home, true, tabs))
            override val listener = object : BottomBarVisibilityListener {
                override fun show() {}
                override fun hide() {}
            }
            override fun onClickTabBar(bottomBarConfiguration: BottomBarConfiguration) {}
        }
        val support = object : StartSupportComponent {
            override val state = MutableStateFlow(StartSupportStore.State())
            override fun obtainEvent(intent: StartSupportStore.Intent) {}
        }
        for (status in listOf(3, 6)) for (dark in listOf(false, true)) for (scale in listOf(1f, 2f)) {
            val component = object : StartScreenComponent {
                override val start = MutableStateFlow(StartScreenStore.State(
                    startItem = this@StartDetailsScreenTest.start.copy(startStatus = StartItem.StartStatus(status, "")),
                    favoriteState = StartFavoriteState.Default(false),
                ))
                override fun obtainEvent(intent: StartScreenStore.Intent) {}
            }
            // A short real viewport puts the existing poster behind the navigation material.
            ImageComposeScene(width = 390, height = 400, density = Density(1f, scale)) {
                SauceTheme(darkTheme = dark) {
                    BottomBarScaffold(bottom) {
                        Box(Modifier.fillMaxSize().clipToBounds()) {
                            StartScreen(component, support)
                        }
                    }
                }
            }.use { scene ->
                scene.settle()
                val navTop = scene.nodes().first { it.config.contains(SemanticsProperties.Selected) }.boundsInRoot.top
                val button = if (status == 3) scene.action("Зарегистрироваться").boundsInRoot else null
                if (button != null) assertTrue(button.bottom <= navTop)
                assertEquals(400f, scene.scroll().boundsInRoot.bottom)
                scene.save("start-actual-glass-${if (dark) "dark" else "light"}-$status-${(scale * 100).toInt()}")
                scene.scrollToEnd()
                val lastSection = scene.nodes(true).first {
                    it.config.getOrNull(SemanticsProperties.ContentDescription)?.contains("Написать комментарий") == true
                }.boundsInRoot
                if (button != null) assertEquals(button, scene.action("Зарегистрироваться").boundsInRoot)
                val safeBottom = button?.top ?: navTop
                assertTrue(lastSection.height > 0f && lastSection.bottom <= safeBottom,
                    "Comment field must scroll clear of fixed controls: $lastSection, limit=$safeBottom, status=$status, font=$scale")
            }
        }
    }

    @Test
    fun nestedDetailsScrollUnderRootNavigationWhileRegistrationStaysAboveIt() {
        for (dark in listOf(false, true)) for (scale in listOf(1f, 2f)) {
            ImageComposeScene(width = 390, height = 844, density = Density(1f, scale)) {
                SauceTheme(darkTheme = dark) {
                    val viewport = remember { NavigationViewport() }
                    Box(Modifier.fillMaxSize().onGloballyPositioned { viewport.update(it, 104) }) {
                        CompositionLocalProvider(LocalNavigationViewport provides viewport) {
                            Box(Modifier.fillMaxSize().padding(bottom = 104.dp)) { Details(start) }
                        }
                    }
                }
            }.use { scene ->
                scene.settle()
                assertEquals(844f, scene.scroll().boundsInRoot.bottom)
                scene.scrollToEnd()
                val button = scene.action("Зарегистрироваться").boundsInRoot
                assertTrue(button.bottom <= 740f)
                assertTrue(scene.text("COMMENTS_END").boundsInRoot.bottom <= button.top)
                scene.assertTextFits()
                scene.save("start-screen-global-glass-${if (dark) "dark" else "light"}-${(scale * 100).toInt()}")
            }
        }
    }

    @Test
    fun floatingRegistrationHasNoBackplateAndKeepsItsBoundsThroughoutLoadingAndFailure() {
        for (dark in listOf(false, true)) for (scale in listOf(1f, 2f)) {
            var loading by mutableStateOf(false)
            var partial by mutableStateOf(true)
            var error by mutableStateOf<Throwable?>(null)
            ImageComposeScene(width = 390, height = 844, density = Density(1f, scale)) {
                SauceTheme(darkTheme = dark) { Details(start, loading = loading, partial = partial, error = error) }
            }.use { scene ->
                scene.settle(); scene.scrollToEnd()
                val bounds = scene.action("Зарегистрироваться").boundsInRoot
                fun assertGeometryAndBackground() {
                    repeat(6) {
                        time += 50_000_000L; scene.render(time).close()
                        assertEquals(bounds, scene.action("Зарегистрироваться").boundsInRoot,
                            "Floating button must keep its width, height and position")
                    }
                    assertTrue(scene.scroll().boundsInRoot.bottom >= bounds.bottom,
                        "Content should scroll behind the floating button, without a reserved opaque footer")
                    time += 100_000_000L
                    scene.render(time).use { image -> image.encodeToData()!!.use { data ->
                        val bitmap = ImageIO.read(ByteArrayInputStream(data.bytes))
                        assertEquals(sauceColors(dark).background.toArgb(), bitmap.getRGB(1, bounds.center.y.toInt()),
                            "No footer surface should be painted beside the button")
                    } }
                }
                assertGeometryAndBackground()
                scene.save("start-screen-floating-loading-${if (dark) "dark" else "light"}-${(scale * 100).toInt()}")
                loading = true; assertGeometryAndBackground()
                loading = false; partial = false; assertGeometryAndBackground()
                loading = true; assertGeometryAndBackground()
                loading = false; error = IllegalStateException("offline"); assertGeometryAndBackground()
                error = null; assertGeometryAndBackground()
                scene.save("start-screen-floating-ready-${if (dark) "dark" else "light"}-${(scale * 100).toInt()}")
            }
        }
    }

    @Test
    fun originalPosterFadesIntoTheActualPageBackgroundInBothAppThemes() {
        for (dark in listOf(false, true)) {
            val palette = sauceColors(dark)
            // The application uses primary as a surface; it differs from the page background.
            ImageComposeScene(width = 390, height = 844) {
                SauceTheme(darkTheme = dark, materialColors = palette.material.copy(primary = palette.surface)) { Details(start) }
            }.use { scene ->
                scene.settle()
                val bottom = scene.poster().boundsInRoot.bottom.toInt()
                time += 100_000_000L
                scene.render(time).use { image -> image.encodeToData()!!.use { data ->
                    val bitmap = ImageIO.read(ByteArrayInputStream(data.bytes))
                    for (x in listOf(2, 20, 370, 387)) {
                        val before = bitmap.getRGB(x, bottom - 1)
                        val after = bitmap.getRGB(x, bottom)
                        for (shift in listOf(0, 8, 16)) {
                            assertTrue(abs(((before shr shift) and 255) - ((after shr shift) and 255)) <= 2,
                                "Visible seam at poster edge: dark=$dark, x=$x")
                        }
                        assertEquals(palette.background.toArgb(), after)
                    }
                } }
                scene.save("start-screen-seam-${if (dark) "dark" else "light"}")
            }
        }
    }

    @Test
    fun floatingActionsUseTheCoverBackdropAndKeepTheirBoundsWhenScrolledAway() {
        val palette = sauceColors(dark = false)
        ImageComposeScene(width = 390, height = 844) {
            SauceTheme(darkTheme = false, materialColors = palette.material.copy(surfaceTint = palette.surfaceRaised)) {
                Details(start)
            }
        }.use { scene ->
            scene.settle()
            val labels = listOf("Назад", "Поделиться стартом", "Добавить старт в избранное")
            fun bounds() = labels.map { scene.descriptionAction(it).boundsInRoot }
            val initialBounds = bounds()
            fun buttonColors(): List<Int> {
                time += 100_000_000L
                return scene.render(time).use { image ->
                    image.encodeToData()!!.use { data ->
                        val bitmap = ImageIO.read(ByteArrayInputStream(data.bytes))
                        initialBounds.map { bitmap.getRGB(it.center.x.toInt(), it.top.toInt() + 8) }
                    }
                }
            }
            val glass = buttonColors()
            val coverBottom = scene.poster().boundsInRoot.bottom
            scene.scrollBy(coverBottom)
            assertEquals(initialBounds, bounds())
            val opaque = buttonColors()
            assertEquals(List(labels.size) { palette.surfaceRaised.toArgb() }, opaque)
            labels.indices.forEach { assertNotEquals(opaque[it], glass[it], labels[it]) }
            scene.scrollBy(-coverBottom)
            assertEquals(initialBounds, bounds())
            buttonColors().forEachIndexed { index, color -> assertNotEquals(opaque[index], color, labels[index]) }
        }
    }

    @Test
    fun onlyALoadedPosterOpensTheViewerAndChangingTheUrlRemovesTheAction() {
        val file = File.createTempFile("start-cover", ".png")
        try {
            ImageIO.write(java.awt.image.BufferedImage(48, 72, java.awt.image.BufferedImage.TYPE_INT_RGB), "png", file)
            for (width in listOf(414, 960)) {
                var data by mutableStateOf(start)
                val actions = mutableListOf<String>()
                ImageComposeScene(width, 896) {
                    SauceTheme { Details(data, onAction = { actions += it }) }
                }.use { scene ->
                    fun assertDecorative() {
                        scene.settle()
                        assertFalse(scene.poster().config.contains(SemanticsActions.OnClick))
                        assertNull(scene.poster().config.getOrNull(SemanticsProperties.ContentDescription))
                    }
                    assertDecorative()
                    data = start.copy(image = file.toURI().toString())
                    scene.settle()
                    for (attempt in 1..100) {
                        if (scene.poster().config.contains(SemanticsActions.OnClick)) break
                        Thread.sleep(10)
                        scene.settle()
                    }
                    scene.clickDescription("Открыть афишу старта")
                    assertEquals(listOf("image"), actions)
                    data = start.copy(image = file.toURI().toString() + ".missing")
                    assertDecorative()
                    data = start.copy(image = "  ")
                    assertDecorative()
                }
            }
        } finally {
            file.delete()
        }
    }

    @Test
    fun longRegistrationStatusesWrapWithoutEllipsisAlongsideSportIcons() {
        val sports = listOf(StartItem.KindOfSport(1, "Лыжи"), StartItem.KindOfSport(2, "Бег"))
        for (width in listOf(320, 414)) for (code in listOf(2, 4)) {
            val label = startStatusMessage(code)
            val data = start.copy(startStatus = StartItem.StartStatus(code, label), kindOfSports = sports)
            ImageComposeScene(width, 1200, density = Density(1f, 2f)) {
                SauceTheme { Details(data) }
            }.use { scene ->
                scene.settle()
                val layout = scene.layoutOf(label)
                assertFalse(layout.hasVisualOverflow)
                assertTrue(layout.lineCount > 1)
                assertEquals(label.length, layout.getLineEnd(layout.lineCount - 1, visibleEnd = true))
                assertTrue(scene.text(label).boundsInRoot.bottom <= scene.text(start.startTime).boundsInRoot.top)
                scene.save("start-status-$code-$width-200")
            }
        }
    }

    @Test
    fun detailsKeepNavigationPayloadsAndFloatingActions() {
        var selected = false
        val actions = mutableListOf<String>()
        ImageComposeScene(width = 390, height = 844) {
            SauceTheme { Details(start, onMembers = { selected = true }, onAction = { actions += it }) }
        }.use { scene ->
            scene.settle()
            scene.click("Зарегистрироваться"); scene.clickDescription("Назад")
            scene.clickDescription("Поделиться стартом"); scene.clickDescription("Добавить старт в избранное")
            assertEquals(listOf("register", "back", "share", "favorite"), actions)
            scene.scrollBy(350f)
            scene.click("Участники"); assertTrue(selected)
            scene.click("Результаты"); assertEquals("results", actions.last())
            // Floating actions stay above the scrolling viewport, including after scrolling.
            val back = scene.descriptionAction("Назад")
            assertTrue(back.boundsInRoot.bottom <= 64f)
            val participants = scene.action("Участники")
            assertTrue(participants.boundsInRoot.top >= 64f)
            scene.scrollToEnd()
            scene.click("Зарегистрироваться")
            assertEquals(2, actions.count { it == "register" })
        }
    }

    @Test
    fun participantInfoShowsProgramAndKeepsGuideAccordionStateAcrossTabs() {
        val info = StartParticipantInfo(
            guide = listOf(
                StartParticipantInfo.GuideSection("Возрастные группы", "<p>11–12 лет</p>"),
                StartParticipantInfo.GuideSection("Парковка", "<p>За стадионом</p>"),
            ),
            program = listOf(
                StartParticipantInfo.ProgramDay("15 января 2027", listOf(
                    StartParticipantInfo.ProgramItem("20:00", "Установка велостанков", "ЛДС «Сибирь»"),
                )),
                StartParticipantInfo.ProgramDay("16 января 2027", listOf(
                    StartParticipantInfo.ProgramItem("15:00", "Награждение", null),
                )),
            ),
        )
        ImageComposeScene(width = 390, height = 950) {
            SauceTheme { Details(start, participantInfo = StartScreenStore.ParticipantInfoState(data = info)) }
        }.use { scene ->
            scene.settle()
            scene.scrollBy(680f)
            assertNotNull(scene.text("15 января 2027"))
            assertNotNull(scene.text("20:00"))
            assertNotNull(scene.text("ЛДС «Сибирь»"))
            assertNotNull(scene.text("16 января 2027"))
            assertNotNull(scene.text("Награждение"))
            scene.click("Гид")
            assertNotNull(scene.text("Гид участника"))
            assertNotNull(scene.text("11–12 лет"))
            scene.click("Парковка")
            assertNotNull(scene.text("За стадионом"))
            scene.click("Программа")
            assertNotNull(scene.text("Награждение"))
            scene.click("Гид")
            assertNotNull(scene.text("За стадионом"))
        }
    }

    @Test
    fun supplementaryInfoDisplaysMedicalNoteFaqAndUpdateHistoryWhenProvided() {
        val info = StartParticipantInfo(
            medicalNote = "Нужна справка",
            faq = listOf(
                StartParticipantInfo.FaqEntry("Когда выдача номеров?", "C 9:00"),
                StartParticipantInfo.FaqEntry("Есть ли парковка?", "У входа на стадион"),
            ),
            updates = listOf(
                StartParticipantInfo.Update("25 ноября 2026", "Уточнено время старта", "Программа"),
                StartParticipantInfo.Update("25 ноября 2026", "Опубликована схема", null),
            ),
            updatedDate = "25 ноября 2026",
        )
        ImageComposeScene(width = 390, height = 950) {
            SauceTheme { Details(start, participantInfo = StartScreenStore.ParticipantInfoState(data = info)) }
        }.use { scene ->
            scene.settle()
            scene.scrollBy(400f)
            assertNotNull(scene.text("Меддопуск"))
            assertNotNull(scene.text("Нужна справка"))
            assertNotNull(scene.text("Обновлено"))
            scene.click("Все изменения")
            assertNotNull(scene.text("Обновления информации"))
            assertNotNull(scene.text("Опубликована схема"))
            scene.click("FAQ")
            assertNotNull(scene.text("Частые вопросы"))
            scene.click("Есть ли парковка?")
            assertNotNull(scene.text("У входа на стадион"))
            scene.click("Обновления")
            assertNotNull(scene.text("Опубликована схема"))
        }
    }

    @Test
    fun anEmptyParticipantsListHidesTheBlockEvenWhenRegistrationIsOpen() {
        ImageComposeScene(width = 390, height = 844) {
            SauceTheme { Details(start.copy(startMembersUi = emptyList())) }
        }.use { scene ->
            scene.settle()
            scene.scrollBy(350f)
            assertNotNull(scene.action("Результаты"))
            assertTrue(scene.nodes().none { node ->
                node.config.getOrNull(SemanticsProperties.Text).orEmpty().any { it.text == "Участники" }
            })
        }
    }

    @Test
    fun favoriteSparklesOnlyOnConfirmedAdditionAtFullEffects() {
        for (effects in SauceEffects.entries) {
            var favorite by mutableStateOf(false)
            var loading by mutableStateOf(false)
            var calls = 0
            ImageComposeScene(64, 64) {
                SauceTheme(darkTheme = false) {
                    SauceEffectsProvider(effects) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            StartFavoriteActionButton(null, loading, favorite) { calls++; loading = true }
                        }
                    }
                }
            }.use { scene ->
                fun hasParticle(): Boolean {
                    var found = false
                    repeat(22) {
                        time += 20_000_000L
                        scene.render(time).use { frame ->
                            val pixels = frame.toComposeImageBitmap().toPixelMap()
                            for (y in 14..19) for (x in 30..33) {
                                val pixel = pixels[x, y]
                                if (pixel.red > pixel.green + .09f) found = true
                            }
                        }
                    }
                    return found
                }
                scene.settle()
                favorite = true
                assertFalse(hasParticle(), "Initial favorite state")
                scene.clickDescription("Убрать старт из избранного")
                favorite = false
                loading = false
                assertFalse(hasParticle(), "Removal")
                scene.clickDescription("Добавить старт в избранное")
                loading = false
                assertFalse(hasParticle(), "Failed addition")
                scene.clickDescription("Добавить старт в избранное")
                favorite = true
                loading = false
                assertEquals(effects == SauceEffects.Full, hasParticle(), "Effects: $effects")
                assertFalse(hasParticle(), "No remaining particles")
                assertEquals(3, calls)
            }
        }
    }

    @Test
    fun registrationAndFavoriteRespectLoadingAndErrorAndClosedStartHasNoFooter() {
        var loading by mutableStateOf(true)
        var error by mutableStateOf<Throwable?>(null)
        var status by mutableIntStateOf(3)
        var favoriteLoading by mutableStateOf(true)
        val actions = mutableListOf<String>()
        ImageComposeScene(width = 320, height = 650, density = Density(1f, 2f)) {
            SauceTheme(darkTheme = true) { Details(start.copy(startStatus = StartItem.StartStatus(status, "")), loading = loading,
                error = error, favorite = if (favoriteLoading) StartFavoriteState.Loading() else StartFavoriteState.Default(false),
                onAction = { actions += it }) }
        }.use { scene ->
            scene.settle(); scene.assertTextFits()
            assertTrue(scene.action("Зарегистрироваться").config.contains(SemanticsProperties.Disabled))
            val favorite = scene.descriptionAction("Добавить старт в избранное")
            assertTrue(favorite.config.contains(SemanticsProperties.Disabled))
            assertTrue(favorite.config[SemanticsActions.OnClick].action!!.invoke())
            scene.settle()
            assertTrue(actions.isEmpty())
            loading = false; favoriteLoading = false; error = IllegalStateException("test")
            scene.settle(); assertTrue(scene.action("Зарегистрироваться").config.contains(SemanticsProperties.Disabled))
            error = null; scene.settle(); assertFalse(scene.action("Зарегистрироваться").config.contains(SemanticsProperties.Disabled))
            status = 4; scene.settle(); assertFalse(scene.nodes().any { it.config.getOrNull(SemanticsProperties.Text)?.any { t -> t.text == "Зарегистрироваться" } == true })
            scene.scrollToEnd(); assertTrue(scene.text("COMMENTS_END").boundsInRoot.height > 0f)
        }
    }

    @Test
    fun changingStartResetsScrollWhilePartialDataCompletionPreservesIt() {
        var data by mutableStateOf(start)
        var partial by mutableStateOf(true)
        ImageComposeScene(width = 390, height = 844) { SauceTheme { Details(data, partial = partial) } }.use { scene ->
            scene.settle(); assertFalse(scene.nodes().any { it.config.getOrNull(SemanticsProperties.Text)?.any { t -> t.text == "Участники" } == true })
            scene.click("Подробнее")
            scene.scrollToEnd()
            val value = scene.scroll().config[SemanticsProperties.VerticalScrollAxisRange].value()
            assertTrue(value > 0)
            partial = false; scene.settle()
            assertEquals(value, scene.scroll().config[SemanticsProperties.VerticalScrollAxisRange].value())
            data = start.copy(id = 316, title = "Другой старт"); scene.settle()
            assertEquals(0f, scene.scroll().config[SemanticsProperties.VerticalScrollAxisRange].value())
            assertTrue(scene.text("Другой старт").boundsInRoot.height > 0f)
        }
    }

    @Test
    fun wideAndShortViewportsKeepTheFooterAndContentSeparate() {
        for ((width, height) in listOf(1024 to 768, 844 to 390, 320 to 650)) {
            ImageComposeScene(width = width, height = height) { SauceTheme { Details(start) } }.use { scene ->
                scene.settle(); scene.assertTextFits()
                val footer = scene.action("Зарегистрироваться")
                assertTrue(footer.boundsInRoot.bottom <= height)
                if (width == 1024) {
                    assertTrue(footer.boundsInRoot.left >= width * 0.4f)
                    assertTrue(scene.text(start.title).boundsInRoot.top >= scene.descriptionAction("Поделиться стартом").boundsInRoot.bottom)
                }
                scene.scrollToEnd()
                assertTrue(scene.text("COMMENTS_END").boundsInRoot.bottom <= scene.action("Зарегистрироваться").boundsInRoot.top)
                scene.save("start-screen-${width}x$height")
            }
        }
    }

    @Test
    fun initialErrorAndLoadingAreExclusiveAndRetryAndBackKeepTheirActions() {
        for (dark in listOf(false, true)) {
            var loading by mutableStateOf(false)
            var ready by mutableStateOf(false)
            var retries = 0
            var backs = 0
            ImageComposeScene(width = 320, height = 650, density = Density(1f, 2f)) {
                SauceTheme(darkTheme = dark) {
                    StartDetailsBody(ready, loading, IllegalStateException("test"), { retries++ }, { backs++ }) {
                        Text("DETAILS_READY", Modifier.fillMaxWidth())
                    }
                }
            }.use { scene ->
                scene.settle(); scene.assertTextFits()
                assertTrue(scene.text("Не удалось загрузить старт").positionInRoot.y >= 64f)
                assertFalse(scene.nodes().any { it.config.getOrNull(SemanticsProperties.Text)?.any { t -> t.text == "DETAILS_READY" } == true })
                scene.save("start-screen-error-${if (dark) "dark" else "light"}-200")
                scene.scrollToEnd()
                for (label in listOf("Повторить", "Сообщить об ошибке")) {
                    val action = scene.action(label)
                    assertTrue(action.boundsInRoot.height >= 48f && action.boundsInRoot.bottom <= 650f)
                }
                scene.click("Повторить"); assertEquals(1, retries)
                scene.clickDescription("Назад"); assertEquals(1, backs)
                scene.save("start-screen-error-end-${if (dark) "dark" else "light"}-200")
                loading = true; scene.settle()
                assertFalse(scene.nodes().any { it.config.getOrNull(SemanticsProperties.Text)?.any { t -> t.text == "Не удалось загрузить старт" } == true })
                ready = true; scene.settle()
                assertEquals("DETAILS_READY", scene.text("DETAILS_READY").config[SemanticsProperties.Text].single().text)
            }
        }
    }

    @Test
    fun refreshFailureKeepsLoadedSectionsAndPlacesOneRetryNearTheOverview() {
        for (partial in listOf(false, true)) {
            var failed by mutableStateOf(true)
            ImageComposeScene(width = 390, height = 844) {
                SauceTheme {
                    StartDetailsBody(true, false, if (failed) IllegalStateException("test") else null, {}, {}) {
                        Details(start, partial = partial, error = if (failed) IllegalStateException("test") else null)
                    }
                }
            }.use { scene ->
                scene.settle(); scene.assertTextFits()
                val errorTitle = scene.text("Не удалось обновить данные")
                assertTrue(errorTitle.positionInRoot.y > scene.text(start.title).positionInRoot.y)
                assertEquals(1, scene.nodes().count { it.config.contains(SemanticsActions.OnClick) &&
                    it.config.getOrNull(SemanticsProperties.Text)?.any { t -> t.text == "Повторить" } == true })
                if (!partial) {
                    assertTrue(scene.text("Участники").positionInRoot.y > errorTitle.positionInRoot.y)
                    assertNotNull(scene.text("Дистанции"))
                } else assertFalse(scene.nodes().any { it.config.getOrNull(SemanticsProperties.Text)?.any { t -> t.text == "Участники" } == true })
                failed = false; scene.settle()
                assertFalse(scene.nodes().any { it.config.getOrNull(SemanticsProperties.Text)?.any { t -> t.text == "Не удалось обновить данные" } == true })
            }
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun signedOutFavoriteExplainsHowToContinueAndRestoresTheButton() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val repository = object : StartRepository by unused<StartRepository>() {
            override suspend fun participantInfo(startId: Int) = Result.success(StartParticipantInfo())
            override suspend fun refundRules(startId: Int) = Result.success(
                StartRefundRules(startId, "", StartRefundRules.Source.Global, emptyList()))
            override suspend fun start(startId: String, relaunch: Boolean) = Result.success(start)
            override suspend fun startsRecommended(startId: Int) = Result.success(emptyList<com.markettwits.sportsouce.starts.common.domain.StartsListItem>())
            override suspend fun isStartInFavorite(startId: String) = Result.success(false)
            override suspend fun startAddToFavorite(startItem: StartItem) = Result.failure<Boolean>(AuthException("No credentials"))
        }
        val store = StartScreenStoreFactory(DefaultStoreFactory(), repository, unused<ExceptionTracker>(), unused<IntentAction>())
            .create(StartScreenInput.Id(start.id))
        try {
            advanceUntilIdle()
            store.accept(StartScreenStore.Intent.OnClickFavorite)
            advanceUntilIdle()

            val event = assertIs<StateEventWithContentTriggered<*>>(store.state.event).content
            assertEquals(EventContent(false, "Войдите в аккаунт, чтобы добавить старт в избранное."), event)
            assertFalse(assertIs<StartFavoriteState.Default>(store.state.favoriteState).isFavorite)
        } finally {
            store.dispose()
            Dispatchers.resetMain()
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun favoriteCheckUsesTheResolvedStartIdAndKeepsTheHeartOnRefreshFailure() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val initialFavorite = CompletableDeferred<Unit>()
        var status: Result<Boolean> = Result.success(true)
        var removals = 0
        val repository = object : StartRepository by unused<StartRepository>() {
            override suspend fun participantInfo(startId: Int) = Result.success(StartParticipantInfo())
            override suspend fun refundRules(startId: Int) = Result.success(
                StartRefundRules(startId, "", StartRefundRules.Source.Global, emptyList()))
            override suspend fun start(startId: String, relaunch: Boolean) = Result.success(start)
            override suspend fun startsRecommended(startId: Int) = Result.success(emptyList<com.markettwits.sportsouce.starts.common.domain.StartsListItem>())
            override suspend fun isStartInFavorite(startId: String): Result<Boolean> {
                assertEquals(start.id.toString(), startId)
                initialFavorite.await()
                return status
            }
            override suspend fun startRemoveFromFavorites(startItem: StartItem): Result<Boolean> {
                removals++
                return Result.success(false)
            }
        }
        val store = StartScreenStoreFactory(DefaultStoreFactory(), repository, unused<ExceptionTracker>(), unused<IntentAction>())
            .create(StartScreenInput.Slug(start.slug))
        try {
            runCurrent()
            assertIs<StartFavoriteState.Loading>(store.state.favoriteState)
            store.accept(StartScreenStore.Intent.OnClickFavorite)
            initialFavorite.complete(Unit)
            advanceUntilIdle()
            assertTrue(assertIs<StartFavoriteState.Default>(store.state.favoriteState).isFavorite)

            status = Result.failure(IllegalStateException("Offline"))
            store.accept(StartScreenStore.Intent.RefreshFavorite)
            advanceUntilIdle()
            assertTrue(assertIs<StartFavoriteState.Default>(store.state.favoriteState).isFavorite)

            store.accept(StartScreenStore.Intent.OnClickFavorite)
            store.accept(StartScreenStore.Intent.OnClickFavorite)
            advanceUntilIdle()
            assertEquals(1, removals)
            assertFalse(assertIs<StartFavoriteState.Default>(store.state.favoriteState).isFavorite)
        } finally {
            store.dispose()
            Dispatchers.resetMain()
        }
    }

    private inline fun <reified T> unused(): T = Proxy.newProxyInstance(T::class.java.classLoader, arrayOf(T::class.java)) { _, method, _ ->
        error("Unexpected ${method.name}")
    } as T

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun failedRefreshDoesNotDowngradeFullDetailsButAnInitialPreviewStaysPartial() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        var response: Result<StartItem> = Result.success(start)
        val unused = Proxy.newProxyInstance(StartRepository::class.java.classLoader, arrayOf(StartRepository::class.java)) { _, method, _ ->
            error("Unexpected repository call: ${method.name}")
        } as StartRepository
        val repository = object : StartRepository by unused {
            override suspend fun participantInfo(startId: Int) = Result.success(StartParticipantInfo())
            override suspend fun refundRules(startId: Int) = Result.success(
                StartRefundRules(startId, "", StartRefundRules.Source.Global, emptyList()))
            override suspend fun start(startId: String, relaunch: Boolean) = response
            override suspend fun startsRecommended(startId: Int) = Result.success(emptyList<com.markettwits.sportsouce.starts.common.domain.StartsListItem>())
            override suspend fun isStartInFavorite(startId: String) = Result.success(false)
        }
        val intent = object : IntentAction {
            override fun openWebPage(url: String) = Unit
            override fun openPhone(phone: String) = Unit
            override fun shareImage(byteArray: ByteArray, filename: String) = Unit
            override fun saveImage(byteArray: ByteArray, filename: String) = Unit
            override fun copyToSystemBuffer(text: String) = Unit
            override fun sharePlainText(text: String) = Unit
        }
        val tracker = object : ExceptionTracker {
            override fun reportException(exception: Throwable, key: String?) = Unit
            override fun setLog(message: String) = Unit
            override fun setUserId(userId: String) = Unit
            override fun setKey(key: Pair<String, String>) = Unit
        }
        try {
            val factory = StartScreenStoreFactory(DefaultStoreFactory(), repository, tracker, intent)
            val loaded = factory.create(StartScreenInput.Id(start.id))
            try {
                advanceUntilIdle()
                assertFalse(loaded.state.isPartialData); assertEquals(start, loaded.state.startItem)
                response = Result.failure(IllegalStateException("offline"))
                loaded.accept(StartScreenStore.Intent.OnClickRetry); advanceUntilIdle()
                assertFalse(loaded.state.isPartialData)
                assertEquals(start, loaded.state.startItem)
                assertNotNull(loaded.state.error); assertFalse(loaded.state.isLoading)
                response = Result.success(start)
                loaded.accept(StartScreenStore.Intent.OnClickRetry); advanceUntilIdle()
                assertNull(loaded.state.error); assertFalse(loaded.state.isPartialData)
            } finally { loaded.dispose() }
            response = Result.failure(IllegalStateException("offline"))
            val preview = factory.create(StartScreenInput.Item(StartItemToStartsListItemMapper.map(start)))
            try {
                advanceUntilIdle()
                assertTrue(preview.state.isPartialData)
                assertNotNull(preview.state.startItem); assertNotNull(preview.state.error)
            } finally { preview.dispose() }
        } finally { Dispatchers.resetMain() }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun registrationIntentWaitsForFullDataAndCannotUseStaleDataDuringRefresh() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        var response = CompletableDeferred<Result<StartItem>>()
        val unused = Proxy.newProxyInstance(StartRepository::class.java.classLoader, arrayOf(StartRepository::class.java)) { _, method, _ ->
            error("Unexpected repository call: ${method.name}")
        } as StartRepository
        val repository = object : StartRepository by unused {
            override suspend fun participantInfo(startId: Int) = Result.success(StartParticipantInfo())
            override suspend fun refundRules(startId: Int) = Result.success(
                StartRefundRules(startId, "", StartRefundRules.Source.Global, emptyList()))
            override suspend fun start(startId: String, relaunch: Boolean) = response.await()
            override suspend fun startsRecommended(startId: Int) = Result.success(emptyList<com.markettwits.sportsouce.starts.common.domain.StartsListItem>())
            override suspend fun isStartInFavorite(startId: String) = Result.success(false)
        }
        val intent = object : IntentAction {
            override fun openWebPage(url: String) = error("Premature external registration: $url")
            override fun openPhone(phone: String) = Unit
            override fun shareImage(byteArray: ByteArray, filename: String) = Unit
            override fun saveImage(byteArray: ByteArray, filename: String) = Unit
            override fun copyToSystemBuffer(text: String) = Unit
            override fun sharePlainText(text: String) = Unit
        }
        val tracker = object : ExceptionTracker {
            override fun reportException(exception: Throwable, key: String?) = Unit
            override fun setLog(message: String) = Unit
            override fun setUserId(userId: String) = Unit
            override fun setKey(key: Pair<String, String>) = Unit
        }
        val store = StartScreenStoreFactory(DefaultStoreFactory(), repository, tracker, intent)
            .create(StartScreenInput.Item(StartItemToStartsListItemMapper.map(start)))
        val labels = mutableListOf<StartScreenStore.Label>()
        val collector = store.labels.onEach { labels += it }.launchIn(backgroundScope)
        try {
            assertTrue(store.state.isPartialData); assertFalse(store.state.isLoading)
            val previewEvent = store.state.event
            store.accept(StartScreenStore.Intent.OnClickRegistration)
            assertEquals(previewEvent, store.state.event, "Preview must not attempt registration before the loading coroutine starts")
            runCurrent()
            assertTrue(store.state.isPartialData); assertTrue(store.state.isLoading)
            store.accept(StartScreenStore.Intent.OnClickRegistration); runCurrent()
            assertTrue(labels.isEmpty())
            response.complete(Result.success(start)); advanceUntilIdle()
            store.accept(StartScreenStore.Intent.OnClickRegistration); runCurrent()
            assertEquals(1, labels.filterIsInstance<StartScreenStore.Label.OnClickDistanceNew>().size)
            response = CompletableDeferred()
            store.accept(StartScreenStore.Intent.OnClickRetry); runCurrent()
            assertTrue(store.state.isLoading); assertFalse(store.state.isPartialData)
            store.accept(StartScreenStore.Intent.OnClickRegistration); runCurrent()
            assertEquals(1, labels.filterIsInstance<StartScreenStore.Label.OnClickDistanceNew>().size)
            response.complete(Result.failure(IllegalStateException("offline"))); advanceUntilIdle()
            assertNotNull(store.state.error)
            store.accept(StartScreenStore.Intent.OnClickRegistration); runCurrent()
            assertEquals(1, labels.filterIsInstance<StartScreenStore.Label.OnClickDistanceNew>().size)
            response = CompletableDeferred()
            store.accept(StartScreenStore.Intent.OnClickRetry); runCurrent()
            response.complete(Result.success(start)); advanceUntilIdle()
            store.accept(StartScreenStore.Intent.OnClickRegistration); runCurrent()
            val registrations = labels.filterIsInstance<StartScreenStore.Label.OnClickDistanceNew>()
            assertEquals(2, registrations.size)
            registrations.forEach { assertEquals(start.id, it.startId) }
        } finally {
            collector.cancel(); store.dispose(); Dispatchers.resetMain()
        }
    }

    @Composable
    private fun Details(data: StartItem, loading: Boolean = false, partial: Boolean = false, error: Throwable? = null,
        favorite: StartFavoriteState = StartFavoriteState.Default(false), onMembers: () -> Unit = {},
        onAction: (String) -> Unit = {}, participantInfo: StartScreenStore.ParticipantInfoState = StartScreenStore.ParticipantInfoState(),
    ) {
        StartScreenContent(data, favorite, emptyList(), emptyList(), error = error, isLoading = loading, isPartialData = partial,
            participantInfo = participantInfo,
            onClickRetry = { onAction("retry") }, onClickBack = { onAction("back") }, onClickRegistration = { onAction("register") },
            onClickMembers = onMembers, onClickMembersResults = { onAction("results") }, onClickImage = { onAction("image") },
            onClickFullAlbum = {}, onClickUrl = {}, onClickPhone = {}, onClickShare = { onAction("share") }, onClickRelatedStarts = {},
            onClickRecommendedStart = {}, onClickAddToFavourites = { onAction("favorite") },
            comments = { Text("COMMENTS_END", Modifier.fillMaxWidth().padding(16.dp)) }, donations = {})
    }

    private var time = System.nanoTime()
    private fun ImageComposeScene.settle() { repeat(12) { time += 100_000_000L; render(time).close() } }
    private fun ImageComposeScene.nodes(unmerged: Boolean = false): List<SemanticsNode> {
        fun walk(n: SemanticsNode): List<SemanticsNode> = listOf(n) + n.children.flatMap(::walk)
        return semanticsOwners.flatMap { walk(if (unmerged) it.unmergedRootSemanticsNode else it.rootSemanticsNode) }
    }
    private fun ImageComposeScene.text(label: String) = nodes().first { it.config.getOrNull(SemanticsProperties.Text)?.any { t -> t.text == label } == true }
    private fun ImageComposeScene.poster() = nodes().single { it.config.getOrNull(SemanticsProperties.TestTag) == "start_poster" }
    private fun ImageComposeScene.layoutOf(label: String): TextLayoutResult {
        val node = nodes(unmerged = true).first {
            it.config.getOrNull(SemanticsProperties.Text)?.any { text -> text.text == label } == true &&
                it.config.contains(SemanticsActions.GetTextLayoutResult)
        }
        val layouts = mutableListOf<TextLayoutResult>()
        assertTrue(node.config[SemanticsActions.GetTextLayoutResult].action!!.invoke(layouts))
        return layouts.single()
    }
    private fun ImageComposeScene.action(label: String) = nodes().single { it.config.contains(SemanticsActions.OnClick) && it.config.getOrNull(SemanticsProperties.Text)?.any { t -> t.text == label } == true }
    private fun ImageComposeScene.descriptionAction(label: String) = nodes().single { it.config.contains(SemanticsActions.OnClick) && it.config.getOrNull(SemanticsProperties.ContentDescription)?.contains(label) == true }
    private fun ImageComposeScene.click(label: String) {
        assertTrue(action(label).config[SemanticsActions.OnClick].action!!.invoke())
        settle()
    }
    private fun ImageComposeScene.clickDescription(label: String) {
        assertTrue(descriptionAction(label).config[SemanticsActions.OnClick].action!!.invoke())
        settle()
    }
    private fun ImageComposeScene.scroll() = nodes().first { it.config.contains(SemanticsProperties.VerticalScrollAxisRange) }
    private fun ImageComposeScene.scrollBy(y: Float) {
        assertTrue(scroll().config[SemanticsActions.ScrollBy].action!!.invoke(0f, y))
        settle()
    }
    private fun ImageComposeScene.scrollToEnd() = scrollBy(100000f)
    private fun ImageComposeScene.assertTextFits() {
        nodes(true).forEach { n ->
            val results = mutableListOf<TextLayoutResult>()
            n.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.let { readLayout ->
                assertTrue(readLayout(results))
            }
            results.forEach { if (it.layoutInput.maxLines == Int.MAX_VALUE) assertFalse(it.hasVisualOverflow, "Clipped: ${it.layoutInput.text}") }
        }
    }
    private fun ImageComposeScene.save(name: String) {
        time += 100_000_000L
        render(time).use { img -> img.encodeToData()!!.use { data -> File("build/design-system/$name.png").apply { parentFile.mkdirs(); writeBytes(data.bytes) } } }
    }
}
