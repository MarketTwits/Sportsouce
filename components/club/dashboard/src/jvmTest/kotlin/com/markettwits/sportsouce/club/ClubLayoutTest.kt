package com.markettwits.sportsouce.club

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.markettwits.core_ui.items.theme.DeepBlackSauceColors
import com.markettwits.core_ui.items.theme.LightSauceColors
import com.markettwits.core_ui.items.theme.DarkSauceColors
import com.markettwits.core_ui.items.theme.SauceEffects
import com.markettwits.core_ui.items.theme.SauceEffectsProvider
import com.markettwits.core_ui.items.theme.SauceTheme
import com.markettwits.sportsouce.club.cloud.models.subscription.SubscriptionColor
import com.markettwits.sportsouce.club.common.presentation.ClubCover
import com.markettwits.sportsouce.club.common.presentation.ClubCoverTransition
import com.markettwits.sportsouce.club.common.presentation.clubColors
import com.markettwits.sportsouce.club.info.presentation.components.clubSheetPhotoHeight
import com.markettwits.sportsouce.club.common.presentation.ClubActionButton
import com.markettwits.sportsouce.club.common.presentation.ClubActionTheme
import com.markettwits.sportsouce.club.common.presentation.ClubSport
import com.markettwits.sportsouce.club.common.presentation.discipline
import com.markettwits.sportsouce.club.dashboard.presentation.screen.ClubDashboardContent
import com.markettwits.sportsouce.club.dashboard.presentation.components.ClubTrainingPreview
import com.markettwits.sportsouce.club.dashboard.presentation.components.ClubTrainerPreview
import com.markettwits.sportsouce.club.dashboard.presentation.store.ClubDashboardStore
import com.markettwits.sportsouce.club.dashboard.domain.SubscriptionItems
import com.markettwits.sportsouce.club.schedule.screen.ScheduleContent
import com.markettwits.sportsouce.club.schedule.store.ScheduleStore
import com.markettwits.sportsouce.club.subscription.screen.SubscriptionPricingContent
import com.markettwits.sportsouce.club.subscription.store.SubscriptionPricingStore
import com.markettwits.sportsouce.club.info.presentation.components.bottomsheet.MenuBottomSheet
import com.markettwits.sportsouce.club.info.presentation.components.bottomsheet.MenuBottomSheetType
import com.markettwits.sportsouce.club.info.domain.models.*
import com.markettwits.sportsouce.club.registration.domain.WorkoutPrice
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.datetime.LocalDate
import kotlin.test.*

@OptIn(ExperimentalComposeUiApi::class)
class ClubLayoutTest {
    @Test fun coverAndGradientAnimateWithoutMovingTheLayoutAndRespectDisabledAnimations() {
        for (animations in listOf(false, true)) {
            val durationScale = object : MotionDurationScale {
                override val scaleFactor = if (animations) 1f else 0f
            }
            ImageComposeScene(width = 390, height = 800, coroutineContext = Dispatchers.Unconfined + durationScale) {
                SauceTheme(darkTheme = false) { ClubDashboardContent(ClubDashboardStore.State()) {} }
            }.use { scene ->
                var frameTime = 1_000_000_000L
                fun advance(frames: Int) {
                    repeat(frames) { frameTime += 50_000_000L; scene.render(frameTime).close() }
                }
                fun sample(x: IntProgression, y: IntProgression) = scene.render(frameTime).use {
                    val pixels = it.toComposeImageBitmap().toPixelMap()
                    y.flatMap { row -> x.map { column -> pixels[column, row] } }
                }
                advance(3)
                val title = "Клуб «Спорт Союз»"
                val titleBounds = scene.text(title)!!.boundsInRoot
                val enteringPhoto = sample(64..320 step 24, 64..240 step 24)
                advance(21)
                assertEquals(animations, enteringPhoto != sample(64..320 step 24, 64..240 step 24))
                val earlyGradient = sample(4..16 step 4, 8..150 step 16)
                advance(60)
                assertEquals(animations, earlyGradient != sample(4..16 step 4, 8..150 step 16))
                assertEquals(titleBounds, scene.text(title)!!.boundsInRoot)
            }
        }
    }

    @Test fun publicClubKeepsShortcutsInReachAndSkipsUnavailableActions() {
        val group = Training(14, "Начинающая", "Лыжи · Взрослые", "", canRegister = false, sport = "Лыжи")
        assertEquals(ClubSport.Skiing, group.discipline)
        assertEquals(ClubSport.Swimming, group.copy(sport = "Плавание").discipline)
        assertEquals(ClubSport.Running, group.copy(sport = "", type = "Беговые тренировки").discipline)
        for (colors in listOf(LightSauceColors, DarkSauceColors, DeepBlackSauceColors)) {
            for ((width, scale) in listOf(390 to 1f, 320 to 1.6f, 800 to 1f)) {
                val state = mutableStateOf(ClubDashboardStore.State(isLoading = true))
                val events = mutableListOf<ClubDashboardStore.Intent>()
                ImageComposeScene(width, 1800, density = Density(1f, scale)) {
                    SauceTheme(colors, darkTheme = colors != LightSauceColors) {
                        SauceEffectsProvider(SauceEffects.Minimal) {
                            ClubDashboardContent(state.value, topContentPadding = 96.dp) { events += it }
                        }
                    }
                }.use { scene ->
                    scene.settle()
                    val original = assertNotNull(scene.text("Расписание")).boundsInRoot
                    val data = ClubDashboardStore.BottomSheetData(trainings = listOf(group))
                    state.value = ClubDashboardStore.State(hasLoaded = true, bottomSheetData = data)
                    scene.settle()
                    assertEquals(original, scene.text("Расписание")!!.boundsInRoot)
                    assertTrue(scene.text("Абонементы")!!.boundsInRoot.bottom < scene.text("Направления")!!.boundsInRoot.top)
                    assertTrue(scene.text(group.type)!!.boundsInRoot.bottom < 720f || scale > 1f)
                    assertNull(scene.text("Наши тренеры"))
                    assertNull(scene.text("Все 1"))
                    assertNull(scene.text("Первая тренировка бесплатно"))
                    assertNull(scene.label("Загрузка клуба"))
                    scene.assertTextFits()
                    for (label in listOf("Расписание", "Абонементы", group.type, "Клуб в цифрах")) {
                        var button = assertNotNull(scene.text(label))
                        while (!button.config.contains(SemanticsActions.OnClick)) button = assertNotNull(button.parent)
                        assertTrue(button.config[SemanticsActions.RequestFocus].action!!.invoke())
                        click(button)
                    }
                    assertEquals(
                        listOf<ClubDashboardStore.Intent>(
                            ClubDashboardStore.Intent.OnClickSchedule,
                            ClubDashboardStore.Intent.OnClickSubscriptions,
                            ClubDashboardStore.Intent.OpenClubInfoDetail(MenuBottomSheetType.TrainingDetails(group.id), data),
                            ClubDashboardStore.Intent.OpenClubInfoDetail(MenuBottomSheetType.Statistics, data),
                        ),
                        events,
                    )
                }
            }
        }
    }

    @Test fun sheetPhotosAdaptToLandscapeAndPreserveTabletSizes() {
        val landscape = DpSize(800.dp, 400.dp)
        val tablet = DpSize(800.dp, 1000.dp)
        for (portrait in listOf(false, true)) {
            assertEquals(140.dp, clubSheetPhotoHeight(528.dp, landscape, portrait))
            assertEquals(if (portrait) 460.dp else 380.dp, clubSheetPhotoHeight(528.dp, tablet, portrait))
        }
    }

    @Test fun sportCoverBlendsOverThePreviousPhotoAndRespectsReducedMotion() {
        val first = ClubCover(ColorPainter(Color.Red), Alignment.TopCenter)
        val second = ClubCover(ColorPainter(Color.Blue), Alignment.BottomCenter)
        for ((effects, scale) in listOf(SauceEffects.Full to 1f, SauceEffects.Minimal to 1f, SauceEffects.Full to 0f)) {
            val current = mutableStateOf(first)
            val durationScale = object : MotionDurationScale { override val scaleFactor = scale }
            ImageComposeScene(80, 48, coroutineContext = Dispatchers.Unconfined + durationScale) {
                SauceEffectsProvider(effects) { ClubCoverTransition(current.value) }
            }.use { scene ->
                fun sample(ms: Long) = scene.render(ms * 1_000_000L).use {
                    it.toComposeImageBitmap().toPixelMap()[40, 24]
                }
                assertEquals(Color.Red, sample(0))
                current.value = second
                sample(16)
                sample(32)
                val mixed = sample(112)
                if (effects == SauceEffects.Full && scale > 0f) {
                    assertEquals(1f, mixed.alpha)
                    assertTrue(mixed.red > 0f && mixed.blue > 0f, "Expected both covers, got $mixed")
                } else {
                    assertEquals(Color.Blue, mixed)
                }
                assertEquals(Color.Blue, sample(600))
            }
        }
    }

    @Test fun photosFillTheSheetWidthAndLeaveHeadingsAndRegistrationOutsideTheImage() {
        val image = File("src/commonMain/composeResources/drawable/im_club_main_image.jpg").toURI().toString()
        val trainer = Trainer(4, "Анастасия", "Иванова", "Тренер", image, listOf("лыжи"))
        val training = Training(1, "Лыжные тренировки", "Описание", image)
        val feature = ClubFeature(8, "Штаб около трассы", "Описание", image)
        val data = ClubDashboardStore.BottomSheetData(
            trainers = listOf(trainer), trainings = listOf(training), features = listOf(feature),
        )
        for (colors in listOf(LightSauceColors, DarkSauceColors, DeepBlackSauceColors)) {
            val tab = mutableStateOf<MenuBottomSheetType>(MenuBottomSheetType.OurTeam)
            ImageComposeScene(320, 1000, density = Density(1f, 1.5f)) {
                SauceTheme(colors, darkTheme = colors != LightSauceColors) {
                    SauceEffectsProvider(SauceEffects.Minimal) {
                        MenuBottomSheet(tab.value, data, {}, {}, {})
                    }
                }
            }.use { scene ->
                for ((target, heading) in listOf(
                    MenuBottomSheetType.OurTeam to trainer.fullName(),
                    MenuBottomSheetType.Trainings to training.type,
                    MenuBottomSheetType.ClubBonuses to feature.name,
                )) {
                    tab.value = target
                    scene.settle()
                    var photo = assertNotNull(scene.label(heading))
                    assertEquals(288, photo.size.width)
                    assertEquals(if (target == MenuBottomSheetType.OurTeam) 216 else 162, photo.size.height)
                    assertTrue(assertNotNull(scene.text(heading)).boundsInRoot.top > photo.boundsInRoot.bottom)
                    while (!photo.config.contains(SemanticsActions.OnClick)) photo = assertNotNull(photo.parent)
                    assertTrue(photo.config[SemanticsActions.RequestFocus].action!!.invoke())
                    if (target != MenuBottomSheetType.ClubBonuses) assertNotNull(scene.text("Записаться"))
                    scene.assertTextFits()
                }
            }
        }
    }

    @Test fun selectingAPlanMovesTheOnlyRegistrationButtonAndKeepsTheCorrectId() {
        val image = File("src/commonMain/composeResources/drawable/im_club_main_image.jpg").toURI().toString()
        val single = subscriptionFixture.copy(name = "Разовая тренировка", id = 16, description = "<p>.</p>", priceDependsOnCount = false)
        val swim = single.copy(name = "Бассейн на месяц", id = 21, description = "Вход включён")
        val plans = listOf(
            SubscriptionItems("Беговые тренировки", listOf(subscriptionFixture, single), image),
            SubscriptionItems("Тренировка по плаванию", listOf(swim, swim.copy(id = 22, name = "Один визит")), image),
        )
        for (colors in listOf(LightSauceColors, DarkSauceColors, DeepBlackSauceColors)) {
            val events = mutableListOf<SubscriptionPricingStore.Intent>()
            ImageComposeScene(320, 1150, density = Density(1f, 1.5f)) {
                SauceTheme(colors, darkTheme = colors != LightSauceColors) {
                    SauceEffectsProvider(SauceEffects.Minimal) {
                        SubscriptionPricingContent(SubscriptionPricingStore.State(subscriptions = plans)) { events += it }
                    }
                }
            }.use { scene ->
                fun oneLabel(label: String) = assertEquals(1, scene.nodes().count { n ->
                    n.config.getOrNull(SemanticsProperties.Text).orEmpty().any { it.text == label }
                })
                scene.settle()
                oneLabel("Записаться")
                assertNotNull(scene.label("Увеличить количество"))
                scene.click(single.name)
                oneLabel("Записаться")
                assertNull(scene.text("."))
                assertNull(scene.label("Увеличить количество"))
                scene.click("Записаться")
                assertEquals(SubscriptionPricingStore.Intent.OnClickSubscribe(16, single.name), events.single())
                scene.click("Плавание")
                oneLabel("Вход включён")
                oneLabel("Записаться")
                scene.click("Записаться")
                assertEquals(SubscriptionPricingStore.Intent.OnClickSubscribe(21, swim.name), events.last())
                scene.assertTextFits()
            }
        }
    }

    @Test fun actionKeepsFocusAndAnOpaqueFallbackAtLargeFontSizes() {
        for (colors in listOf(LightSauceColors, DarkSauceColors, DeepBlackSauceColors)) {
            val effect = mutableStateOf(SauceEffects.Full)
            val loading = mutableStateOf(false)
            var submitted = 0
            ImageComposeScene(320, 140, density = Density(1f, 1.5f)) {
                SauceTheme(colors, darkTheme = colors != LightSauceColors) {
                    SauceEffectsProvider(effect.value) {
                        ClubActionTheme(SubscriptionColor.GREEN) {
                            Box(Modifier.fillMaxSize().background(colors.surface)) {
                                ClubActionButton("Записаться", { submitted++ }, loading = loading.value)
                            }
                        }
                    }
                }
            }.use { scene ->
                for (mode in SauceEffects.entries) {
                    effect.value = mode
                    scene.settle()
                    val button = scene.nodes().single { it.config.contains(SemanticsActions.OnClick) }
                    val y = button.boundsInRoot.center.y.toInt()
                    scene.render(time).use {
                        val pixels = it.toComposeImageBitmap().toPixelMap()
                        assertEquals(mode == SauceEffects.Minimal, pixels[27, y] == pixels[254, y])
                    }
                    assertTrue(button.config[SemanticsActions.RequestFocus].action!!.invoke())
                    scene.assertTextFits()
                }
                scene.click("Записаться")
                assertEquals(1, submitted)
                loading.value = true
                scene.settle()
                val busy = scene.nodes().single { it.config.contains(SemanticsActions.OnClick) }
                assertTrue(busy.config.contains(SemanticsProperties.Disabled))
                assertEquals("Загрузка", busy.config[SemanticsProperties.StateDescription])
            }
        }
    }

    @Test fun serverAccentFollowsTheChosenTariffEvenWhenItsNameSuggestsAnotherSport() {
        val image = File("src/commonMain/composeResources/drawable/im_club_main_image.jpg").toURI().toString()
        val first = subscriptionFixture.copy(name = "Бег", priceDependsOnCount = false, color = SubscriptionColor.PURPLE)
        val second = first.copy(id = 12, name = "Разовое занятие", color = SubscriptionColor.ORANGE)
        val groups = listOf(
            SubscriptionItems("Беговые тренировки", listOf(first, second), image),
            SubscriptionItems("Лыжные тренировки", listOf(first.copy(id = 13, color = SubscriptionColor.GREEN)), image),
        )
        for (colors in listOf(LightSauceColors, DarkSauceColors, DeepBlackSauceColors)) {
            val dark = colors != LightSauceColors
            ImageComposeScene(360, 960, density = Density(1f, if (dark) 1.4f else 1f)) {
                SauceTheme(colors, darkTheme = dark) {
                    SauceEffectsProvider(SauceEffects.Minimal) {
                        SubscriptionPricingContent(SubscriptionPricingStore.State(subscriptions = groups)) {}
                    }
                }
            }.use { scene ->
                fun action(text: String): SemanticsNode {
                    var node = assertNotNull(scene.text(text))
                    while (!node.config.contains(SemanticsActions.OnClick)) node = assertNotNull(node.parent)
                    return node
                }
                fun assertButtonColor(tone: SubscriptionColor) {
                    scene.settle()
                    val bounds = action("Записаться").boundsInRoot
                    val expected = tone.clubColors(dark).content
                    scene.render(time).use {
                        val pixels = it.toComposeImageBitmap().toPixelMap()
                        val actual = pixels[(bounds.left + 24).toInt(), bounds.center.y.toInt()]
                        assertEquals(expected.red, actual.red, .02f)
                        assertEquals(expected.green, actual.green, .02f)
                        assertEquals(expected.blue, actual.blue, .02f)
                    }
                }
                assertButtonColor(SubscriptionColor.PURPLE)
                val row = action(second.name)
                assertTrue(row.config[SemanticsActions.RequestFocus].action!!.invoke())
                click(row)
                assertButtonColor(SubscriptionColor.ORANGE)
                scene.click("Лыжи")
                assertButtonColor(SubscriptionColor.GREEN)
            }
        }
    }

    @Test fun scrolledCoverRemainsVisibleAtTheStatusBarEdge() {
        for (dark in listOf(false, true)) {
            ImageComposeScene(390, 520, density = Density(1f, 1.5f)) {
                SauceTheme(darkTheme = dark) {
                    ClubDashboardContent(ClubDashboardStore.State(hasLoaded = true),
                        topContentPadding = 84.dp, onBack = {}) {}
                }
            }.use { scene ->
                scene.settle()
                val scroll = scene.nodes().single { it.config.contains(SemanticsProperties.VerticalScrollAxisRange) }
                assertTrue(scroll.config[SemanticsActions.ScrollBy].action!!.invoke(0f, 160f))
                scene.settle()
                scene.render(time).use {
                    val pixels = it.toComposeImageBitmap().toPixelMap()
                    assertTrue((80..310 step 5).map { x -> pixels[x, 8] }.distinct().size > 8)
                }
            }
        }
    }

    @Test fun carouselHeadingClearsSystemControlsAndReturnsOnReverseScroll() {
        val data = ClubDashboardStore.BottomSheetData(
            trainings = listOf(Training(1, "Лыжи", "", "")),
            trainers = listOf(Trainer(2, "Анна", "Иванова", "", "", listOf("лыжи"))),
        )
        val events = mutableListOf<ClubDashboardStore.Intent>()
        ImageComposeScene(390, 580) {
            SauceTheme(darkTheme = true) {
                Box(Modifier.fillMaxSize().background(SauceTheme.colors.background)) {
                    ClubDashboardContent(ClubDashboardStore.State(hasLoaded = true, bottomSheetData = data),
                        topContentPadding = 84.dp, onBack = {}) { events += it }
                }
            }
        }.use { scene ->
            scene.settle()
            val axis = scene.nodes().single { it.config.contains(SemanticsProperties.VerticalScrollAxisRange) }
            val scroll = assertNotNull(axis.config[SemanticsActions.ScrollBy].action)
            val distance = assertNotNull(scene.text("Направления")).boundsInRoot.center.y - 28f
            assertTrue(scroll(0f, distance))
            scene.settle()
            scene.render(time).use {
                val pixels = it.toComposeImageBitmap().toPixelMap()
                assertEquals(1, (80..220).flatMap { x -> (21..35).map { y -> pixels[x, y] } }.distinct().size)
            }
            assertNotNull(scene.text("Лыжи"))
            assertTrue(scroll(0f, -150f))
            scene.settle()
            val title = assertNotNull(scene.text("Направления")).boundsInRoot
            scene.render(time).use {
                val pixels = it.toComposeImageBitmap().toPixelMap()
                val line = title.center.y.toInt()
                assertTrue((25..140).map { x -> pixels[x, line] }.distinct().size > 2)
            }
            scene.click("Направления")
            assertEquals(ClubDashboardStore.Intent.OpenClubInfoDetail(MenuBottomSheetType.Trainings, data), events.single())
        }
    }

    @Test fun backButtonKeepsItsBoundsAndChangesMaterialAtTheEndOfTheCover() {
        var backClicks = 0
        val state = ClubDashboardStore.State(hasLoaded = true)
        ImageComposeScene(width = 390, height = 520) {
            SauceTheme(darkTheme = false) {
                Box(Modifier.fillMaxSize().background(SauceTheme.colors.background)) {
                    ClubDashboardContent(state, topContentPadding = 76.dp, onBack = { backClicks++ }) {}
                }
            }
        }.use { scene ->
            scene.settle()
            fun backButton(): SemanticsNode {
                var node = checkNotNull(scene.label("Назад"))
                while (!node.config.contains(SemanticsActions.OnClick)) node = checkNotNull(node.parent)
                return node
            }
            val bounds = backButton().boundsInRoot
            fun buttonColor() = scene.render(time).use {
                it.toComposeImageBitmap().toPixelMap()[bounds.center.x.toInt(), bounds.top.toInt() + 7]
            }
            val glass = buttonColor()
            val scroll = scene.nodes().single { it.config.contains(SemanticsProperties.VerticalScrollAxisRange) }
            assertTrue(scroll.config[SemanticsActions.ScrollBy].action!!.invoke(0f, 3000f))
            scene.settle()
            assertEquals(bounds, backButton().boundsInRoot)
            val opaque = buttonColor()
            assertNotEquals(glass, opaque)
            assertTrue(scroll.config[SemanticsActions.ScrollBy].action!!.invoke(0f, -3000f))
            scene.settle()
            assertEquals(bounds, backButton().boundsInRoot)
            assertNotEquals(opaque, buttonColor())
            assertTrue(backButton().config[SemanticsActions.OnClick].action!!.invoke())
            assertEquals(1, backClicks)
        }
    }

    @Test fun portraitLabelsStayAlignedAndOpenTheCorrespondingTrainer() {
        val image = File("src/commonMain/composeResources/drawable/im_club_main_image.jpg").toURI().toString()
        val trainers = listOf(
            Trainer(1, "Пётр", "Ярцев", "", image, emptyList()),
            Trainer(2, "Анастасия", "Одинокова", "", image, emptyList()),
        )
        for (scale in listOf(1f, 1.5f)) {
            var selected = 0
            ImageComposeScene(520, 400, density = Density(1f, scale)) {
                SauceTheme(darkTheme = scale > 1f) {
                    SauceEffectsProvider(if (scale > 1f) SauceEffects.Minimal else SauceEffects.Full) {
                        Row {
                            trainers.forEach { trainer -> ClubTrainerPreview(trainer) { selected = trainer.id } }
                        }
                    }
                }
            }.use { scene ->
                scene.settle()
                val short = assertNotNull(scene.text("Пётр\nЯрцев"))
                val long = assertNotNull(scene.text("Анастасия\nОдинокова"))
                assertEquals(short.boundsInRoot.top, long.boundsInRoot.top)
                assertEquals(short.boundsInRoot.bottom, long.boundsInRoot.bottom)
                click(long)
                assertEquals(2, selected)
            }
        }
    }

    @Test fun carouselCardsKeepTheirHeightForShortLongAndMissingTextAtBothFontScales() {
        val trainings = listOf(
            Training(1, "Бег", "<p>Коротко</p>", ""),
            Training(2, "Функциональные тренировки для начинающих", "<p>${"Подробное описание тренировки. ".repeat(8)}</p>", ""),
            Training(3, "Плавание", "", ""),
        )
        val trainers = listOf(
            Trainer(1, "Анна", "Иванова", "", "", listOf("бег")),
            Trainer(2, "Анастасия", "Константинопольская", "", "", listOf("лыжные гонки", "функциональный тренинг", "бег")),
            Trainer(3, "Пётр", "Петров", "", "", emptyList()),
        )
        for (scale in listOf(1f, 1.5f)) for (dark in listOf(false, true)) {
            val index = mutableStateOf(0)
            var trainingSize = IntSize.Zero
            var trainerSize = IntSize.Zero
            ImageComposeScene(width = 390, height = 1800, density = Density(1f, scale)) {
                SauceTheme(darkTheme = dark) {
                    Column {
                        ClubTrainingPreview(trainings[index.value], Modifier.onSizeChanged { trainingSize = it }) {}
                        ClubTrainerPreview(trainers[index.value], Modifier.onSizeChanged { trainerSize = it }) {}
                    }
                }
            }.use { scene ->
                scene.settle()
                val expectedTrainingSize = trainingSize
                val expectedTrainerSize = trainerSize
                assertTrue(trainingSize.height > 0); assertTrue(trainerSize.height > 0)
                for (i in trainings.indices) {
                    index.value = i; scene.settle()
                    assertEquals(expectedTrainingSize, trainingSize, "Workout card resized at fontScale=$scale, index=$i")
                    assertEquals(expectedTrainerSize, trainerSize, "Trainer card resized at fontScale=$scale, index=$i")
                    scene.assertTextFits()
                }
                scene.save("club-preview-cards-${if (dark) "dark" else "light"}-${if (scale == 1f) "normal" else "large"}")
            }
        }
    }

    @Test fun dashboardCarouselsReachThePaneEdgesWithPaddingOnlyAtTheContentEnds() {
        val trainings = List(5) { Training(200 + it, "Направление $it", "Описание тренировки", "") }
        val trainers = List(6) { Trainer(100 + it, "Тренер", "Номер $it", "", "", listOf("бег")) }
        val data = ClubDashboardStore.BottomSheetData(trainings = trainings, trainers = trainers)
        for (width in listOf(320, 390, 800)) for (scale in listOf(1f, 1.5f)) for (dark in listOf(false, true)) {
            val events = mutableListOf<ClubDashboardStore.Intent>()
            ImageComposeScene(width, 1100, density = Density(1f, scale)) {
                SauceTheme(darkTheme = dark) {
                    ClubDashboardContent(ClubDashboardStore.State(hasLoaded = true, bottomSheetData = data)) { events += it }
                }
            }.use { scene ->
                scene.settle()
                val vertical = scene.nodes().single { it.config.contains(SemanticsProperties.VerticalScrollAxisRange) }
                fun scrollTo(title: String) {
                    repeat(20) {
                        val node = scene.text(title)
                        if (node != null) {
                            assertTrue(vertical.config[SemanticsActions.ScrollBy].action!!.invoke(0f, node.positionInRoot.y - 20f))
                            scene.settle()
                            return
                        }
                        assertTrue(vertical.config[SemanticsActions.ScrollBy].action!!.invoke(0f, 500f))
                        scene.settle()
                    }
                    fail("Section not reachable: $title")
                }
                fun card(title: String): SemanticsNode {
                    var node = checkNotNull(scene.text(title)) { "Missing $title" }
                    while (!node.config.contains(SemanticsActions.OnClick)) node = node.parent!!
                    return node
                }
                val sections = listOf(
                    Triple("Направления", trainings.first().type, trainings.last().type),
                    Triple("Наши тренеры", trainers.first().fullName(), trainers.last().fullName()),
                )
                sections.forEachIndexed { index, (heading, first, last) ->
                    scrollTo(heading)
                    var ancestor = card(first).parent
                    while (ancestor != null && !ancestor.config.contains(SemanticsProperties.HorizontalScrollAxisRange)) ancestor = ancestor.parent
                    val row = checkNotNull(ancestor)
                    assertEquals(0f, row.boundsInRoot.left, .5f)
                    assertEquals(width.toFloat(), row.boundsInRoot.right, .5f)
                    assertEquals(20f, scene.text(heading)!!.positionInRoot.x, .5f)
                    assertEquals(20f, card(first).boundsInRoot.left, .5f)
                    assertTrue(row.config[SemanticsActions.ScrollBy].action!!.invoke(10f, 0f))
                    scene.settle()
                    assertEquals(10f, card(first).boundsInRoot.left, .5f, "Cards must remain visible inside the page gutter")
                    assertTrue(row.config[SemanticsActions.ScrollBy].action!!.invoke(10000f, 0f))
                    scene.settle()
                    assertEquals(width - 20f, card(last).boundsInRoot.right, .5f)
                    assertEquals(20f, scene.text(heading)!!.positionInRoot.x, .5f)
                    assertTrue(card(last).config[SemanticsActions.OnClick].action!!.invoke())
                    val intent = events.last() as ClubDashboardStore.Intent.OpenClubInfoDetail
                    assertEquals(if (index == 0) MenuBottomSheetType.TrainingDetails(trainings.last().id)
                        else MenuBottomSheetType.TrainerDetails(trainers.last().id), intent.selectedTab)
                }
            }
        }
    }

    @Test fun selectedTrainerAndWorkoutOpenAtTheirServerIdsAndKeepTheSelectedRegistrationAction() {
        val trainers = (0..19).map { Trainer(100 + it * 3, "Тренер", "Номер $it", "Описание", "", listOf("бег")) }
        val trainings = (0..19).map { Training(200 + it * 5, "Тренировка $it", "Описание", "") }
        val data = ClubDashboardStore.BottomSheetData(trainers = trainers, trainings = trainings)
        val selected = mutableStateOf<MenuBottomSheetType>(MenuBottomSheetType.TrainerDetails(trainers[10].id))
        var trainer: Trainer? = null
        var training: Training? = null
        ImageComposeScene(width = 390, height = 700) {
            SauceTheme {
                MenuBottomSheet(selected.value, data, {}, { trainer = it }, { training = it })
            }
        }.use { scene ->
            scene.settle()
            assertTrue(scene.text(trainers[10].fullName())!!.boundsInRoot.top in 0f..64f)
            scene.clickRegistrationAfter(trainers[10].fullName()); assertEquals(trainers[10], trainer)
            selected.value = MenuBottomSheetType.TrainerDetails(trainers[14].id); scene.settle()
            assertTrue(scene.text(trainers[14].fullName())!!.boundsInRoot.top in 0f..64f)
            scene.clickRegistrationAfter(trainers[14].fullName()); assertEquals(trainers[14], trainer)
            selected.value = MenuBottomSheetType.TrainingDetails(trainings[10].id); scene.settle()
            assertTrue(scene.text(trainings[10].type)!!.boundsInRoot.top in 0f..64f)
            scene.clickRegistrationAfter(trainings[10].type); assertEquals(trainings[10], training)
            selected.value = MenuBottomSheetType.TrainingDetails(-1); scene.settle()
            assertTrue(scene.text(trainings.first().type)!!.boundsInRoot.top in 0f..64f)
            scene.clickRegistrationAfter(trainings.first().type); assertEquals(trainings.first(), training)
        }
    }

    @Test fun migratedClubScreensFitBothThemesAndLargeTextAndKeepTheirActions() {
        for ((width, scale) in listOf(390 to 1f, 320 to 1.5f)) for (dark in listOf(false, true)) {
            // The three screens have independent roots in the app. Dispose each scene fully
            // before attaching the next screen, including its lazy layout and animations.
            fun screen(content: @Composable () -> Unit) =
                ImageComposeScene(width = width, height = 2600, density = Density(1f, scale)) {
                    SauceTheme(darkTheme = dark) {
                        Box(Modifier.fillMaxSize().background(SauceTheme.colors.background)) { content() }
                    }
                }

            val dashboard = mutableStateOf(ClubDashboardStore.State(isLoading = true))
            val dashboardEvents = mutableListOf<ClubDashboardStore.Intent>()
            val scheduleEvents = mutableListOf<ScheduleStore.Intent>()
            val pricingEvents = mutableListOf<SubscriptionPricingStore.Intent>()
            val pricing = mutableStateOf(SubscriptionPricingStore.State(subscriptions = listOf(SubscriptionItems("Бег", listOf(subscriptionFixture)))))
            val schedules = listOf(session(49, 13, "Бег"), session(47, 12, "Лыжи"),
                session(51, 5, "Плавание"), session(52, 9, "Функциональный тренинг"))
            screen {
                ClubDashboardContent(dashboard.value) { dashboardEvents += it }
            }.use { scene ->
                scene.settle()
                assertNotNull(scene.label("Загрузка клуба"))
                dashboard.value = ClubDashboardStore.State(
                    hasLoaded = true,
                    bottomSheetData = ClubDashboardStore.BottomSheetData(
                        trainings = listOf(Training(1, "Лыжи", "Для взрослых", "")),
                        trainers = listOf(Trainer(2, "Анна", "Иванова", "", "", listOf("лыжи"))),
                    ),
                )
                scene.settle(); assertNull(scene.label("Загрузка клуба"))
                for (title in listOf("Расписание", "Абонементы", "Направления", "Наши тренеры",
                    "Возможности клуба", "Как начать", "Вопросы и ответы", "Клуб в цифрах")) scene.click(title)
                assertEquals(8, dashboardEvents.size)
                scene.assertTextFits(); scene.save("club-home-${if (dark) "dark" else "light"}-$width")
                dashboard.value = dashboard.value.copy(isLoading = true)
                scene.settle(); assertNull(scene.label("Загрузка клуба"), "Refresh must keep the loaded menu")
            }
            screen {
                ScheduleContent(
                    ScheduleStore.State(schedules = schedules, allSchedules = schedules),
                    { scheduleEvents += it },
                    today = LocalDate(2026, 10, 20),
                )
            }.use { scene ->
                scene.settle()
                assertEquals(setOf("Бег", "Лыжи", "Плавание", "Функциональный тренинг"),
                    scene.label("20 октября 2026")!!.config[SemanticsProperties.StateDescription].split(", ").toSet())
                scene.click("Бег")
                assertEquals(ScheduleStore.Intent.OnClickWorkoutType(13), scheduleEvents.last())
                scene.click("Записаться")
                assertEquals(ScheduleStore.Intent.OnClickScheduleItem("47", "Лыжи"), scheduleEvents.last())
                scene.clickLabel("21 октября 2026"); assertNull(scene.text("Записаться"))
                scene.click("Сегодня"); assertNotNull(scene.text("Записаться"))
                scene.click("Месяц"); assertNotNull(scene.text("Октябрь 2026")); scene.assertTextFits()
                scene.clickLabel("20 октября 2026")
                scene.click("Список"); assertNotNull(scene.text("Понедельник, 19 октября")); scene.assertTextFits()
                scene.clickLabel("Следующий период"); assertNotNull(scene.text("26 октября — 1 ноября"))
                scene.click("Сегодня"); scene.click("Неделя")
                scene.assertTextFits(); scene.save("club-schedule-${if (dark) "dark" else "light"}-$width")
            }
            screen {
                SubscriptionPricingContent(pricing.value) { pricingEvents += it }
            }.use { scene ->
                scene.settle()
                scene.clickLabel("Увеличить количество")
                assertEquals(SubscriptionPricingStore.Intent.UpdateMonthCount(11, 2), pricingEvents.last())
                pricing.value = pricing.value.copy(priceCalculations = mapOf("11" to SubscriptionPricingStore.PriceCalculationState(
                    workoutPrice = WorkoutPrice(6000, 4980), monthCount = 2)))
                scene.settle(); assertNotNull(scene.text("4 980 ₽")); assertNotNull(scene.text("6 000 ₽"))
                scene.click("Записаться")
                assertEquals(SubscriptionPricingStore.Intent.OnClickSubscribe(11, "Беговой на месяц"), pricingEvents.last())
                scene.assertTextFits(); scene.save("club-subscriptions-${if (dark) "dark" else "light"}-$width")
            }
        }
    }
    @Test fun infoSheetsKeepRegistrationAndQuestionActionsWithTheSharedTheme() {
        for (dark in listOf(false, true)) {
            val tab = mutableStateOf<MenuBottomSheetType>(MenuBottomSheetType.OurTeam)
            val trainer = Trainer(1, "Анна", "Иванова", "<p>Тренер по бегу</p>", "", listOf("бег"))
            val closed = Trainer(2, "Мария", "Петрова", "Тренер", "", emptyList(), isAcceptingRequests = false)
            val publicTrainer = Trainer(3, "Людмила", "Попова", "Тренер", "", emptyList(), canRegister = false)
            val training = Training(13, "Беговые тренировки", "<p>Улучшаем технику</p>", "")
            val data = ClubDashboardStore.BottomSheetData(trainers = listOf(trainer, closed, publicTrainer), trainings = listOf(training),
                questions = listOf(Question("<p>С семи лет</p>", 1, "С какого возраста?")),
                features = listOf(ClubFeature(1, "Лыжный сервис", "<p>Подготовка лыж</p>", null)),
                statistics = listOf(Statistic(1, "140+", "Участников клуба")),
                steps = listOf(ClubFeature(2, "", "<p>Приходите знакомиться</p>", null)))
            val trainers = mutableListOf<Trainer>(); val trainings = mutableListOf<Training>(); var subscriptions = 0
            ImageComposeScene(width = 320, height = 1500, density = Density(1f, 1.5f)) {
                SauceTheme(darkTheme = dark) {
                    Box(Modifier.fillMaxSize().background(SauceTheme.colors.surface)) {
                        MenuBottomSheet(tab.value, data, { subscriptions++ }, { trainers += it }, { trainings += it })
                    }
                }
            }.use { scene ->
                scene.settle()
                assertNotNull(scene.text(publicTrainer.fullName()))
                assertEquals(1, scene.nodes().count { n ->
                    n.config.getOrNull(SemanticsProperties.Text).orEmpty().any { it.text == "Набор временно закрыт" }
                })
                assertEquals(1, scene.nodes().count { n -> n.config.getOrNull(SemanticsProperties.Text).orEmpty().any { it.text == "Записаться" } })
                scene.click("Записаться"); assertEquals(listOf(trainer), trainers); scene.assertTextFits()
                tab.value = MenuBottomSheetType.Trainings; scene.settle(); scene.click("Записаться")
                assertEquals(listOf(training), trainings); scene.assertTextFits()
                tab.value = MenuBottomSheetType.Plan; scene.settle(); scene.click("Посмотреть расписание")
                assertEquals(1, subscriptions); scene.assertTextFits()
                tab.value = MenuBottomSheetType.ClubBonuses; scene.settle(); assertNotNull(scene.text("Лыжный сервис")); scene.assertTextFits()
                tab.value = MenuBottomSheetType.Statistics; scene.settle(); assertNotNull(scene.text("140+")); scene.assertTextFits()
                tab.value = MenuBottomSheetType.Faq; scene.settle(); assertNull(scene.text("С семи лет"))
                scene.click("С какого возраста?"); assertNotNull(scene.text("С семи лет")); scene.assertTextFits()
                scene.click("С какого возраста?"); assertNull(scene.text("С семи лет"))
            }
        }
    }

    private var time = System.nanoTime()
    private fun ImageComposeScene.settle() { repeat(8) { time += 100_000_000L; render(time).close() } }
    private fun ImageComposeScene.nodes(): List<SemanticsNode> {
        fun walk(n: SemanticsNode): List<SemanticsNode> = listOf(n) + n.children.flatMap(::walk)
        return semanticsOwners.flatMap { walk(it.unmergedRootSemanticsNode) }
    }
    private fun ImageComposeScene.text(text: String) = nodes().firstOrNull { n -> n.config.getOrNull(SemanticsProperties.Text).orEmpty().any { it.text == text } }
    private fun ImageComposeScene.label(text: String) = nodes().firstOrNull { text in it.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty() }
    private fun click(node: SemanticsNode) {
        var target = node
        while (!target.config.contains(SemanticsActions.OnClick)) target = checkNotNull(target.parent)
        assertTrue(target.size.height >= 48)
        assertTrue(target.config[SemanticsActions.OnClick].action!!.invoke())
    }
    private fun ImageComposeScene.click(text: String) { click(checkNotNull(text(text)) { "Missing $text" }); settle() }
    private fun ImageComposeScene.clickRegistrationAfter(title: String) {
        val top = checkNotNull(text(title)).boundsInRoot.bottom
        click(nodes().filter { node -> node.boundsInRoot.top >= top &&
            node.config.getOrNull(SemanticsProperties.Text).orEmpty().any { it.text == "Записаться" }
        }.minBy { it.boundsInRoot.top })
        settle()
    }
    private fun ImageComposeScene.clickLabel(text: String) { click(checkNotNull(label(text))); settle() }
    private fun ImageComposeScene.assertTextFits() {
        nodes().forEach { node ->
            val results = mutableListOf<TextLayoutResult>()
            val getTextLayout = node.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action ?: return@forEach
            if (!getTextLayout(results)) return@forEach
            results.filter { it.layoutInput.overflow != TextOverflow.Ellipsis }.forEach { layout ->
                assertFalse(layout.didOverflowHeight, "Clipped: ${layout.layoutInput.text}")
                for (line in 0 until layout.lineCount) assertTrue(layout.getLineRight(line) <= layout.size.width + .5f, "Clipped: ${layout.layoutInput.text} (${layout.getLineRight(line)} > ${layout.size.width})")
            }
        }
    }
    private fun ImageComposeScene.save(name: String) {
        time += 100_000_000L
        render(time).use { image -> image.encodeToData()!!.use { data ->
            File("build/design-system/$name.png").apply { parentFile.mkdirs(); writeBytes(data.bytes) }
        } }
    }
}
