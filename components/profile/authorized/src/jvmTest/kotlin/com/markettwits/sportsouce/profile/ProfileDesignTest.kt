package com.markettwits.sportsouce.profile

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import com.markettwits.buildkonfig.SportsauceRuntime
import com.markettwits.core.errors.api.throwable.SauceError
import com.markettwits.core_ui.items.haptics.SauceHapticFeedbackProvider
import com.markettwits.core_ui.items.theme.DarkSauceColors
import com.markettwits.core_ui.items.theme.DeepBlackSauceColors
import com.markettwits.core_ui.items.theme.LightSauceColors
import com.markettwits.core_ui.items.theme.SauceTheme
import com.markettwits.core_ui.items.theme.sauceColors
import com.markettwits.sportsouce.profile.authorized.authorized.domain.*
import com.markettwits.sportsouce.profile.results.domain.*
import com.markettwits.sportsouce.profile.authorized.authorized.presentation.composable.ProfileStatisticsBlock
import com.markettwits.core_ui.items.theme.SauceEffects
import com.markettwits.core_ui.items.theme.SauceEffectsProvider
import com.markettwits.sportsouce.profile.authorized.authorized.presentation.component.AuthorizedProfileComponent
import com.markettwits.sportsouce.profile.authorized.authorized.presentation.composable.ProfileExtraInfoContent
import com.markettwits.sportsouce.profile.authorized.authorized.presentation.composable.ProfileIdentity
import com.markettwits.sportsouce.profile.authorized.authorized.presentation.composable.ProfilePhotoPull
import com.markettwits.sportsouce.profile.authorized.authorized.presentation.composable.ProfileRegistrationsBlock
import com.markettwits.sportsouce.profile.authorized.authorized.presentation.composable.rememberProfilePhotoPull
import com.markettwits.sportsouce.profile.authorized.authorized.presentation.screen.AuthorizedProfileScreen
import com.markettwits.sportsouce.profile.authorized.authorized.presentation.store.AuthorizedProfileStore
import com.markettwits.sportsouce.profile.registrations.domain.*
import com.markettwits.sportsouce.start.presentation.start.component.StartScreenInput
import com.markettwits.sportsouce.starts.common.domain.StartsListItem
import dev.chrisbanes.haze.glass.GlassAccessibilitySettings
import dev.chrisbanes.haze.glass.LocalGlassAccessibilitySettings
import java.awt.image.BufferedImage
import java.io.ByteArrayInputStream
import java.io.File
import javax.imageio.ImageIO
import kotlin.test.*
import kotlinx.coroutines.flow.MutableStateFlow

@OptIn(ExperimentalComposeUiApi::class)
class ProfileDesignTest {
    private val payments = listOf(StartOrderPaymentStatus.Success(), StartOrderPaymentStatus.Free(),
        StartOrderPaymentStatus.NotPaid(), StartOrderPaymentStatus.OnPlace(),
        StartOrderPaymentStatus.PaymentCancelled(), StartOrderPaymentStatus.WithoutStatus())
    private val registrations = payments.mapIndexed { index, payment -> StartOrderInfo(index, 300 + index,
        "Дистанция 12 км", "", "25 октября 2026", "", "", payment, emptyList(), StartOrderType.Default,
        "Осенний кросс $index", "500") }
    private val user = UserProfile(1, UserProfile.SocialNetwork("", "https://t.me/sportsauce", "", ""),
        UserProfile.Activity(registrations, 2), UserProfile.UserInfo("Александра", "Иванова", "", "", "", ""))
    private val recent = StartsListItem(315, "Просмотренный старт", "", "20 сентября 2026", StartsListItem.StatusCode(3, ""),
        "", "albatros", "Новосибирск", false, "6 км", views = 0)

    @OptIn(InternalComposeUiApi::class)
    @Test fun registrationChartFiltersYearsAndRecordsWithKeyboardAndLargeText() {
        val stats = ProfileStatistics(listOf(
            SportRegistrations(ProfileSport.Running, listOf(kotlinx.datetime.LocalDate(2025, 1, 1))),
            SportRegistrations(ProfileSport.Skiing, listOf(kotlinx.datetime.LocalDate(2026, 2, 1))),
        ))
        val summary = ResultsSummary(categories = listOf(
            ResultCategory("run:5000", "5 км", best = PersonalBest(1201.0))))
        for (palette in listOf(LightSauceColors, DarkSauceColors, DeepBlackSauceColors)) {
            for (scale in listOf(1f, 2f)) {
                var opened = false
                ImageComposeScene(320, 1400, density = Density(1f, scale)) {
                    SauceTheme(colors = palette, darkTheme = palette != LightSauceColors) {
                        SauceEffectsProvider(if (scale > 1f) SauceEffects.Minimal else SauceEffects.Full) {
                            ProfileStatisticsBlock(stats, summary, { opened = true })
                        }
                    }
                }.use { scene ->
                    scene.settle()
                    scene.assertTextFits()
                    assertNotNull(scene.text("2"))
                    assertNotNull(scene.text("20:01"))
                    scene.clickLabel("Предыдущий год")
                    assertNotNull(scene.text("2025"))
                    val button = clickable(checkNotNull(scene.text("Лыжи")))
                    assertTrue(button.config[SemanticsActions.RequestFocus].action!!.invoke())
                    scene.settle()
                    scene.sendKeyEvent(KeyEvent(Key.Enter, KeyEventType.KeyDown))
                    scene.sendKeyEvent(KeyEvent(Key.Enter, KeyEventType.KeyUp))
                    scene.settle()
                    assertNull(scene.text("Личный рекорд"))
                    assertNotNull(scene.text("2026"))
                    assertNotNull(scene.text("регистрация"))
                    scene.click("Бег")
                    assertNotNull(scene.text("2025"))
                    scene.click("Личный рекорд")
                    assertTrue(opened)
                    scene.click("регистрация")
                    assertNotNull(scene.text("2"))
                }
            }
        }
    }

    @Test
    fun profileActionsRespondIndividuallyAndReturnToTheirInitialBounds() {
        val actions = listOf("Результаты", "Избранное", "Участники")
        for (palette in listOf(LightSauceColors, DarkSauceColors, DeepBlackSauceColors)) {
            val fake = FakeProfile().apply { state.value = AuthorizedProfileStore.State(user = user) }
            ImageComposeScene(390, 780) {
                SauceTheme(colors = palette, darkTheme = palette != LightSauceColors) {
                    AuthorizedProfileScreen(fake)
                }
            }.use { scene ->
                scene.settle()
                fun rects() = actions.map { clickable(checkNotNull(scene.text(it))).boundsInRoot }
                val initial = rects()
                for (i in actions.indices) {
                    val point = initial[i].center
                    scene.sendPointerEvent(PointerEventType.Press, point, type = PointerType.Touch)
                    scene.settle()
                    val held = rects()
                    assertTrue(held[i].width < initial[i].width)
                    val other = (i + 1) % initial.size
                    assertEquals(initial[other], held[other])
                    scene.sendPointerEvent(PointerEventType.Release, point, type = PointerType.Touch)
                    scene.settle()
                    assertEquals(initial, rects())
                }
            }
        }
    }

    @Test
    fun refreshOverlayLeavesTheCompactHeaderClear() {
        lateinit var pull: ProfilePhotoPull
        ImageComposeScene(360, 800) { pull = rememberProfilePhotoPull("photo") }.use { scene ->
            scene.settle()
            pull.beginGesture(portraitPhone = true)
            assertFalse(pull.showRefreshIndicator(atTop = true))
            pull.start(ColorPainter(Color.Red), 162f)
            pull.drag(1f, 0f)
            pull.finish()
            scene.settle()
            pull.beginGesture(portraitPhone = true)
            assertTrue(pull.showRefreshIndicator(atTop = true))
            assertFalse(pull.showRefreshIndicator(atTop = false))
            pull.cancel()
            assertFalse(pull.showRefreshIndicator(atTop = true))
            pull.updateAvatar(null)
            pull.beginGesture(portraitPhone = true)
            assertTrue(pull.showRefreshIndicator(atTop = true))
            assertFalse(pull.showRefreshIndicator(atTop = false))
        }
    }

    @OptIn(InternalComposeUiApi::class)
    @Test
    fun pullingThePhotoRevealsAndClosesOneCoverWithoutTriggeringRefresh() {
        val file = File.createTempFile("profile-cover", ".png")
        try {
            val red = BufferedImage(64, 64, BufferedImage.TYPE_INT_RGB)
            red.setRGB(0, 0, 64, 64, IntArray(4096) { 0xFFFF0000.toInt() }, 0, 64)
            ImageIO.write(red, "png", file)
            for (colors in listOf(LightSauceColors, DarkSauceColors, DeepBlackSauceColors)) {
                val fake = FakeProfile().apply {
                    state.value = AuthorizedProfileStore.State(user = user.copy(
                        userInfo = user.userInfo.copy(photo = file.toURI().toString())))
                }
                // JVM has no PullToRefreshBox. Observe only the drag that reaches its parent.
                var refreshDistance = 0f
                val refreshParent = object : NestedScrollConnection {
                    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                        if (source == NestedScrollSource.UserInput && available.y > 0f) {
                            refreshDistance += available.y
                            return Offset(0f, available.y)
                        }
                        return Offset.Zero
                    }
                }
                val feedback = mutableListOf<HapticFeedbackType>()
                val enabled = colors != DeepBlackSauceColors
                val haptics = object : HapticFeedback {
                    override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) {
                        feedback += hapticFeedbackType
                    }
                }
                ImageComposeScene(360, 800, density = Density(1f, if (enabled) 1f else 2f)) {
                    CompositionLocalProvider(
                        LocalHapticFeedback provides haptics,
                        LocalGlassAccessibilitySettings provides GlassAccessibilitySettings(reduceTransparency = true),
                    ) {
                        SauceHapticFeedbackProvider(enabled) {
                            SauceTheme(colors, darkTheme = colors != LightSauceColors) {
                                Box(Modifier.fillMaxSize().nestedScroll(refreshParent)) { AuthorizedProfileScreen(fake) }
                            }
                        }
                    }
                }.use { scene ->
                    fun frame() {
                        time += 20_000_000L
                        scene.render(time).close()
                    }
                    fun photo() = scene.nodes().first { node ->
                        "Фото профиля" in node.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty() &&
                            node.boundsInRoot.width > 0
                    }.boundsInRoot
                    fun event(type: PointerEventType, at: Float) {
                        scene.sendPointerEvent(type, Offset(180f, at), timeMillis = time / 1_000_000, type = PointerType.Touch)
                        frame()
                    }
                    fun drag(y: Float, dy: Float, settle: Boolean = true) {
                        event(PointerEventType.Press, y)
                        repeat(12) { event(PointerEventType.Move, y + dy * (it + 1) / 12) }
                        event(PointerEventType.Release, y + dy)
                        if (settle) scene.settle()
                    }
                    scene.settle()
                    for (i in 1..100) {
                        val ready = scene.render(time).use { image ->
                            image.encodeToData()!!.use { ImageIO.read(ByteArrayInputStream(it.bytes)).getRGB(180, 60) == Color.Red.toArgb() }
                        }
                        if (ready) break
                        Thread.sleep(8)
                        frame()
                    }
                    val initial = photo()
                    val settings = checkNotNull(scene.label("Настройки")).boundsInRoot
                    drag(60f, 42f)
                    assertEquals(initial, photo())
                    assertTrue(feedback.isEmpty())
                    drag(520f, 90f, settle = false)
                    drag(520f, 215f)
                    assertEquals(0f, refreshDistance, "Opening and settling must not refresh")
                    assertEquals(360f, photo().width, 1f)
                    drag(520f, 180f)
                    assertTrue(refreshDistance > 0f, "A new pull on the open cover must reach refresh")
                    assertEquals(360f, photo().width, 1f)
                    assertEquals(settings, checkNotNull(scene.label("Настройки")).boundsInRoot)
                    assertTrue(clickable(checkNotNull(scene.text("Результаты"))).config.contains(SemanticsActions.RequestFocus))
                    assertTrue(checkNotNull(scene.label("Редактировать профиль")).boundsInRoot.left < 25f)
                    assertTrue(checkNotNull(scene.text("Соцсети")).boundsInRoot.left < 25f)
                    drag(350f, -210f)
                    assertEquals(initial, photo())
                    assertEquals(if (enabled) listOf(HapticFeedbackType.LongPress, HapticFeedbackType.TextHandleMove)
                        else emptyList(), feedback)
                    // Return to zero and wait for the reverse animation without lifting the finger.
                    refreshDistance = 0f
                    event(PointerEventType.Press, 320f)
                    repeat(20) { event(PointerEventType.Move, 320f + (it + 1) * 10f) }
                    repeat(24) { event(PointerEventType.Move, 520f - (it + 1) * 10f) }
                    repeat(20) { frame() }
                    repeat(24) { event(PointerEventType.Move, 280f + (it + 1) * 10f) }
                    event(PointerEventType.Release, 520f)
                    scene.settle()
                    assertEquals(360f, photo().width, 1f, "Reversing the same drag must restore the cover")
                    assertEquals(0f, refreshDistance)
                    drag(350f, -210f)
                    assertEquals(initial, photo())

                    drag(605f, -120f)
                    drag(180f, 550f)
                    assertEquals(0f, refreshDistance, "Returning to the circular avatar must not refresh")
                    assertTrue(fake.events.isEmpty() && fake.outputs.isEmpty())
                }
            }
        } finally { file.delete() }
    }

    @Test
    fun deepBlackProfileKeepsNeutralBackdropWithNoAvatar() {
        val fake = FakeProfile().apply { state.value = AuthorizedProfileStore.State(user = user) }
        ImageComposeScene(390, 700) {
            SauceTheme(colors = DeepBlackSauceColors, darkTheme = true) { AuthorizedProfileScreen(fake) }
        }.use { scene ->
            scene.settle()
            scene.render(time).use { image ->
                val pixel = image.encodeToData()!!.use { ImageIO.read(ByteArrayInputStream(it.bytes)).getRGB(5, 5) }
                assertEquals(DeepBlackSauceColors.background.toArgb(), pixel)
            }
        }
    }

    @Test
    fun profileTintFollowsTheLoadedAvatarAndFadesIntoThePage() {
        fun avatar(argb: Int) = File.createTempFile("sportsauce-avatar-", ".png").apply {
            val image = BufferedImage(32, 32, BufferedImage.TYPE_INT_RGB)
            image.setRGB(0, 0, 32, 32, IntArray(32 * 32) { argb }, 0, 32)
            ImageIO.write(image, "png", this)
        }
        val red = avatar(0xFFEF240E.toInt())
        val blue = avatar(0xFF0749EB.toInt())
        try {
            for (dark in listOf(false, true)) {
                val fake = FakeProfile().apply { state.value = AuthorizedProfileStore.State(user = user) }
                ImageComposeScene(width = 390, height = 700) {
                    Palette(dark) { AuthorizedProfileScreen(fake) }
                }.use { scene ->
                    scene.settle()
                    fun colorAt(y: Int): Int = scene.render(time).use { image ->
                        image.encodeToData()!!.use { ImageIO.read(ByteArrayInputStream(it.bytes)).getRGB(5, y) }
                    }
                    val background = sauceColors(dark).background.toArgb()
                    val fallback = colorAt(5)
                    assertNotEquals(background, fallback)
                    assertEquals(background, colorAt(350))
                    fun awaitTint(file: File, avatarColor: Color): Int {
                        val expected = lerp(Color(background), avatarColor, if (dark) .28f else .19f).toArgb()
                        fake.state.value = fake.state.value.copy(user = user.copy(userInfo = user.userInfo.copy(photo = file.toURI().toString())))
                        repeat(100) {
                            time += 100_000_000L
                            val tint = colorAt(5)
                            if (listOf(0, 8, 16).all { shift ->
                                    kotlin.math.abs((tint shr shift and 255) - (expected shr shift and 255)) <= 3
                                }) return tint
                            Thread.sleep(10)
                        }
                        fail("The profile did not pick up the avatar color for ${file.name}")
                    }
                    val warm = awaitTint(red, Color(0xFFEF240E))
                    val cool = awaitTint(blue, Color(0xFF0749EB))
                    assertNotEquals(warm, cool)
                    assertNotEquals(fallback, cool)
                    scene.scrollTo("Покупки и оплаты")
                    assertEquals(background, colorAt(5))
                }
            }
        } finally {
            red.delete()
            blue.delete()
        }
    }

    @Test
    fun initialLoadingRefreshAndErrorsKeepTheCorrectProfileStateAndActions() {
        for (dark in listOf(false, true)) for (scale in listOf(1f, 2f)) {
            val fake = FakeProfile()
            ImageComposeScene(width = 390, height = 1800, density = Density(1f, scale)) {
                Palette(dark) { AuthorizedProfileScreen(fake) }
            }.use { scene ->
                scene.settle()
                assertNotNull(scene.label("Загрузка профиля"))
                fake.state.value = AuthorizedProfileStore.State(user = user, recentStarts = listOf(recent))
                scene.settle()
                assertNull(scene.label("Загрузка профиля"))
                for (unnecessary in listOf("Редактировать профиль", "Сохранённые старты", "История и статусы",
                    "Тренировки, расписание и предложения", "Мои старты")) assertNull(scene.text(unnecessary))
                assertNotNull(scene.text("Покупки и оплаты"))
                assertEquals(1, scene.nodes().count { it.config.getOrNull(SemanticsProperties.Text).orEmpty().any { t -> t.text == "Мои регистрации" } })
                scene.save("profile-loaded-${if (dark) "dark" else "light"}-${(scale * 100).toInt()}")
                scene.clickLabel("Редактировать профиль")
                scene.click("Соцсети")
                scene.click("Изменить социальные сети")
                scene.click("Результаты")
                scene.click("Избранное")
                scene.click("Мои заказы")
                scene.click("Оплаченные квитанции")
                scene.click("Все 6")
                scene.scrollTo("Осенний кросс 0")
                val date = checkNotNull(scene.text(registrations.first().dateStartPreview))
                val status = checkNotNull(scene.text(registrations.first().payment.title))
                assertTrue(status.positionInRoot.y >= date.positionInRoot.y + date.size.height)
                assertTrue(status.positionInRoot.x >= date.positionInRoot.x)
                scene.click("Осенний кросс 0")
                scene.scrollTo("Клуб"); scene.click("Клуб")
                scene.scrollTo(recent.name); scene.click(recent.name)
                scene.scrollTo("Участники"); scene.click("Участники")
                scene.clickLabel("Настройки")
                assertEquals(listOf(AuthorizedProfileComponent.Output.EditProfile, AuthorizedProfileComponent.Output.SocialNetwork,
                    AuthorizedProfileComponent.Output.MyResults, AuthorizedProfileComponent.Output.Favorites,
                    AuthorizedProfileComponent.Output.UserOrders, AuthorizedProfileComponent.Output.PaidReceipts, AuthorizedProfileComponent.Output.AllRegistries,
                    AuthorizedProfileComponent.Output.StartOrder(registrations.first()), AuthorizedProfileComponent.Output.Club,
                    AuthorizedProfileComponent.Output.Start(StartScreenInput.Item(recent)), AuthorizedProfileComponent.Output.Members,
                    AuthorizedProfileComponent.Output.Settings), fake.outputs)
                fake.state.value = fake.state.value.copy(isLoading = true)
                scene.settle()
                assertNull(scene.label("Загрузка профиля"), "Cached refresh must keep the existing profile")
                assertNotNull(scene.text("Александра"))
                fake.state.value = fake.state.value.copy(isLoading = false, error = SauceError.Connection(Exception("offline")))
                scene.settle()
                scene.scrollTo("Повторить попытку")
                assertNotNull(scene.text("Александра"))
                scene.click("Повторить попытку")
                assertEquals<List<AuthorizedProfileStore.Intent>>(listOf(AuthorizedProfileStore.Intent.Retry), fake.events)
                scene.save("profile-refresh-error-${if (dark) "dark" else "light"}-${(scale * 100).toInt()}")
                fake.state.value = AuthorizedProfileStore.State(error = SauceError.Connection(Exception("offline")))
                scene.settle()
                assertNull(scene.text("Александра"), "First-load failure must not show a fake profile")
                assertNotNull(scene.text("Не удалось загрузить данные"))
                fake.state.value = AuthorizedProfileStore.State(user = user.copy(
                    activity = UserProfile.Activity(emptyList(), 0), userInfo = user.userInfo.copy(name = ""),
                    socialNetwork = UserProfile.SocialNetwork("", "", "", "")))
                scene.settle()
                assertNotNull(scene.text("Мой профиль"))
                assertNull(scene.label("Изменить социальные сети"), "Empty social links should not leave an isolated add tile")
                scene.click("Все")
                assertEquals(AuthorizedProfileComponent.Output.AllRegistries, fake.outputs.last())
                assertNotNull(scene.text("Регистраций пока нет"))
                assertNull(scene.text("Все 6"))
                assertNull(scene.text("Вы смотрели"))
                scene.save("profile-empty-${if (dark) "dark" else "light"}-${(scale * 100).toInt()}")
            }
        }
    }

    @Test
    fun socialSheetUsesBrandColorsInEveryPalette() {
        for (colors in listOf(LightSauceColors, DarkSauceColors, DeepBlackSauceColors)) {
            ImageComposeScene(390, 844) {
                SauceTheme(colors, darkTheme = colors != LightSauceColors) {
                    ProfileIdentity(collapse = { 0f }, userName = "Профиль", phoneNumber = "",
                        socialNetwork = UserProfile.SocialNetwork("insta", "telegram", "+7 999 1234567", "vk"),
                        onClickEditProfile = {}, onSocialNetworkClick = {}, onAddSocialNetwork = {})
                }
            }.use { scene ->
                scene.settle()
                scene.click("Соцсети")
                scene.settle()
                val image = scene.render(time).use { frame ->
                    frame.encodeToData()!!.use { ImageIO.read(ByteArrayInputStream(it.bytes)) }
                }
                val pixels = image.getRGB(0, 0, image.width, image.height, null, 0, image.width)
                fun hasColor(red: IntRange, green: IntRange, blue: IntRange) = pixels.count {
                    (it shr 16 and 255) in red && (it shr 8 and 255) in green && (it and 255) in blue
                } >= 8
                assertTrue(hasColor(230..255, 0..60, 70..235), "Instagram pink")
                assertTrue(hasColor(240..255, 95..220, 0..55), "Instagram orange")
                assertTrue(hasColor(30..45, 154..175, 212..240), "Telegram blue")
                assertTrue(hasColor(0..0, 119..119, 255..255), "VK blue")
                assertTrue(hasColor(30..95, 175..215, 50..110), "WhatsApp green")
            }
        }
    }

    @Test
    fun socialTargetsAndAllPaymentLabelsFitNarrowScreensAndLargeFonts() {
        for (width in listOf(320, 390)) for (scale in listOf(1f, 2f)) for (dark in listOf(false, true)) {
            val links = mutableListOf<String>()
            ImageComposeScene(width = width, height = 1600, density = Density(1f, scale)) {
                Palette(dark) { Column(Modifier.padding(16.dp)) {
                    ProfileIdentity(collapse = { 0f }, userName = "Александра Александровна Константинопольская",
                        phoneNumber = "+79991234567", socialNetwork = UserProfile.SocialNetwork("insta", "telegram", "+7 999 1234567", "vk"),
                        onClickEditProfile = {}, onSocialNetworkClick = { links += it }, onAddSocialNetwork = {})
                    ProfileRegistrationsBlock(registrations = registrations.take(3),
                        onClickRegistration = {}, onClickViewAll = {})
                    ProfileRegistrationsBlock(registrations = registrations.drop(3),
                        onClickRegistration = {}, onClickViewAll = {})
                } }
            }.use { scene ->
                scene.settle()
                for (label in listOf("Instagram", "Telegram", "ВКонтакте", "WhatsApp", "Изменить социальные сети")) {
                    scene.click("Соцсети")
                    val node = clickable(checkNotNull(scene.text(label)) { label })
                    assertTrue(node.size.height >= 48 && node.size.width >= 48)
                    assertTrue(node.config[SemanticsActions.OnClick].action!!.invoke())
                    scene.settle()
                    assertNull(scene.text("Telegram"))
                }
                assertEquals(listOf("insta", "telegram", "vk", "https://wa.me/79991234567"), links)
                payments.forEach { assertNotNull(scene.text(it.title)) }
                scene.assertTextFits()
                scene.save("profile-summary-${if (dark) "dark" else "light"}-$width-${(scale * 100).toInt()}")
            }
        }
    }

    @OptIn(InternalComposeUiApi::class)
    @Test
    fun profileWebsiteLinksKeepTheirOrderAndOpenByKeyboardAtLargeFontSize() {
        val titles = listOf("Контакты", "Оплата", "Возврат", "Страхование", "Политика конфиденциальности",
            "Как удалить аккаунт")
        for (dark in listOf(false, true)) {
            val opened = mutableListOf<String>()
            val uriHandler = object : UriHandler {
                override fun openUri(uri: String) {
                    opened += uri
                }
            }
            ImageComposeScene(width = 320, height = 560, density = Density(1f, 2f)) {
                Palette(dark) {
                    CompositionLocalProvider(LocalUriHandler provides uriHandler) {
                        ProfileExtraInfoContent()
                    }
                }
            }.use { scene ->
                scene.settle()
                val offsets = titles.map { clickable(checkNotNull(scene.text(it))).positionInRoot.y }
                assertTrue(offsets.zipWithNext().all { (above, below) -> above < below })
                scene.assertTextFits()
                for (title in listOf("Возврат", "Страхование")) {
                    val button = clickable(checkNotNull(scene.text(title)))
                    assertTrue(button.config[SemanticsActions.RequestFocus].action!!.invoke())
                    scene.settle()
                    assertTrue(clickable(checkNotNull(scene.text(title))).config[SemanticsProperties.Focused])
                    scene.sendKeyEvent(KeyEvent(Key.Enter, KeyEventType.KeyDown))
                    scene.sendKeyEvent(KeyEvent(Key.Enter, KeyEventType.KeyUp))
                    scene.settle()
                }
                val environment = SportsauceRuntime.environment
                assertEquals(listOf(environment.websiteUrl("return"), environment.websiteUrl("insurance")), opened)
            }
        }
    }

    @Test
    fun longPressCanRemoveOneRecentStartAndClearingRequiresConfirmation() {
        val fake = FakeProfile().apply {
            state.value = AuthorizedProfileStore.State(
                user = user.copy(activity = user.activity.copy(pendingRequests = true)),
                recentStarts = listOf(recent),
            )
        }
        ImageComposeScene(width = 390, height = 1300) {
            Palette(true) { AuthorizedProfileScreen(fake) }
        }.use { scene ->
            scene.settle()
            assertNotNull(scene.label("Есть входящие запросы"))
            fun openMenu() {
                val row = clickable(checkNotNull(scene.text(recent.name)))
                assertTrue(row.config[SemanticsActions.OnLongClick].action!!.invoke())
                scene.settle()
            }
            openMenu()
            scene.click("Убрать из истории")
            assertEquals(AuthorizedProfileStore.Intent.RemoveRecent(recent.id), fake.events.last())
            openMenu()
            scene.click("Очистить историю")
            scene.click("Отмена")
            assertFalse(AuthorizedProfileStore.Intent.ClearRecent in fake.events)
            openMenu()
            scene.click("Очистить историю")
            scene.click("Очистить")
            assertEquals(AuthorizedProfileStore.Intent.ClearRecent, fake.events.last())
        }
    }

    @Test
    fun registrationCarouselKeepsOuterGuttersAndRecentRowsExpandInPlace() {
        for (width in listOf(320, 390)) {
            val fake = FakeProfile().apply {
                state.value = AuthorizedProfileStore.State(user = user,
                    recentStarts = List(3) { recent.copy(id = 315 + it, name = "Просмотренный старт $it") })
            }
            ImageComposeScene(width = width, height = 1800, density = Density(1f)) {
                Palette(false) { AuthorizedProfileScreen(fake) }
            }.use { scene ->
                scene.settle()
                assertNull(scene.text("Просмотренный старт 2"))
                scene.click("Все 3")
                val rows = (0..2).map { clickable(checkNotNull(scene.text("Просмотренный старт $it"))) }
                assertTrue(rows.zipWithNext().all { (above, below) -> above.boundsInRoot.bottom <= below.boundsInRoot.top })
                scene.click("Просмотренный старт 2")
                assertIs<AuthorizedProfileComponent.Output.Start>(fake.outputs.last())
                scene.click("Свернуть")
                assertNull(scene.text("Просмотренный старт 2"))
                val header = "Мои регистрации"
                val first = "Осенний кросс 0"
                val last = "Осенний кросс 2"
                var viewport = checkNotNull(scene.text(first)).parent
                while (viewport != null && !viewport.config.contains(SemanticsProperties.HorizontalScrollAxisRange)) {
                    viewport = viewport.parent
                }
                val scroll = checkNotNull(viewport)
                assertEquals(0f, scroll.positionInRoot.x, 0.5f)
                assertEquals(width, scroll.size.width)
                assertEquals(16f, checkNotNull(scene.text(header)).positionInRoot.x, 0.5f)
                assertEquals(16f, clickable(checkNotNull(scene.text(first))).positionInRoot.x, 0.5f)
                assertTrue(scroll.config[SemanticsActions.ScrollBy].action!!.invoke(10f, 0f))
                scene.settle()
                val card = clickable(checkNotNull(scene.text(first)))
                assertEquals(6f, card.positionInRoot.x, 0.5f)
                assertEquals(6f, card.boundsInRoot.left, 0.5f, "The card must remain visible inside the gutter")
                assertTrue(scroll.config[SemanticsActions.ScrollBy].action!!.invoke(10000f, 0f))
                scene.settle()
                val lastCard = clickable(checkNotNull(scene.text(last)))
                assertEquals(width - 16f, lastCard.positionInRoot.x + lastCard.size.width, 0.5f)
                assertEquals(16f, checkNotNull(scene.text(header)).positionInRoot.x, 0.5f)
            }
        }
    }

    @OptIn(InternalComposeUiApi::class)
    @Test
    fun glassHeaderCollapsesAndKeepsActionsAccessibleWithoutBlurInEveryPalette() {
        for (colors in listOf(LightSauceColors, DarkSauceColors, DeepBlackSauceColors)) {
            for (scale in listOf(1f, 2f)) {
                val fake = FakeProfile().apply {
                    state.value = AuthorizedProfileStore.State(user = user, recentStarts = listOf(recent))
                }
                ImageComposeScene(width = 360, height = 680, density = Density(1f, scale)) {
                    CompositionLocalProvider(LocalGlassAccessibilitySettings provides GlassAccessibilitySettings(reduceTransparency = true)) {
                        SauceTheme(colors = colors, darkTheme = colors != LightSauceColors) {
                            AuthorizedProfileScreen(fake, unreadNotifications = 7)
                        }
                    }
                }.use { scene ->
                    scene.settle()
                    val photo = checkNotNull(scene.label("Фото профиля"))
                    val initial = photo.size.width
                    assertTrue(initial >= 80)
                    val quickActions = listOf("Результаты", "Избранное", "Участники").map {
                        clickable(checkNotNull(scene.text(it))).boundsInRoot
                    }
                    if (scale == 1f) {
                        assertTrue(quickActions.zipWithNext().all { (left, right) ->
                            left.top == right.top && left.right < right.left
                        })
                    } else {
                        assertTrue(quickActions.zipWithNext().all { (above, below) -> above.bottom < below.top })
                    }
                    val bell = checkNotNull(scene.label("Уведомления"))
                    assertEquals("Непрочитанных: 7", bell.config[SemanticsProperties.StateDescription])
                    scene.clickLabel("Уведомления")
                    assertEquals(AuthorizedProfileComponent.Output.Notifications, fake.outputs.last())
                    val settingsY = checkNotNull(scene.label("Настройки")).positionInRoot.y
                    val scroll = scene.nodes().first { it.config.contains(SemanticsProperties.VerticalScrollAxisRange) }
                    val move = scroll.config[SemanticsActions.ScrollBy].action!!
                    assertTrue(move(0f, 48f))
                    scene.settle()
                    val middle = checkNotNull(scene.label("Фото профиля")).size.width
                    assertTrue(move(0f, 200f))
                    scene.settle()
                    val small = checkNotNull(scene.label("Фото профиля")).size.width
                    assertTrue(initial > middle && middle > small)
                    val visibleName = scene.nodes().single { node ->
                        !node.boundsInRoot.isEmpty && node.config.getOrNull(SemanticsProperties.Text).orEmpty().any {
                            it.text == user.userInfo.name
                        }
                    }
                    assertTrue(clickable(visibleName).config[SemanticsActions.OnClick].action!!.invoke())
                    assertEquals(AuthorizedProfileComponent.Output.EditProfile, fake.outputs.last())
                    val settings = clickable(checkNotNull(scene.label("Настройки")))
                    assertEquals(settingsY, settings.positionInRoot.y, .5f)
                    assertTrue(settings.config[SemanticsActions.RequestFocus].action!!.invoke())
                    scene.settle()
                    scene.sendKeyEvent(KeyEvent(Key.Enter, KeyEventType.KeyDown))
                    scene.sendKeyEvent(KeyEvent(Key.Enter, KeyEventType.KeyUp))
                    scene.settle()
                    assertEquals(AuthorizedProfileComponent.Output.Settings, fake.outputs.last())
                    assertTrue(move(0f, -1000f))
                    scene.settle()
                    assertEquals(initial, checkNotNull(scene.label("Фото профиля")).size.width)
                    scene.assertTextFits()
                }
            }
        }
    }

    @Test
    fun compactCaptionClearsTheAvatarThroughoutBothScrollDirections() {
        for (name in listOf("Ия", "Александра Константинопольская")) {
            val fake = FakeProfile().apply {
                state.value = AuthorizedProfileStore.State(user = user.copy(userInfo = user.userInfo.copy(name = name)))
            }
            ImageComposeScene(width = 320, height = 620) {
                Palette(false) { AuthorizedProfileScreen(fake) }
            }.use { scene ->
                scene.settle()
                val move = scene.nodes().first { it.config.contains(SemanticsProperties.VerticalScrollAxisRange) }
                    .config[SemanticsActions.ScrollBy].action!!
                val start = checkNotNull(scene.label("Фото профиля")).boundsInRoot
                var previous = 0
                for (offset in listOf(24, 34, 40, 48, 56, 64, 56, 48, 40, 34, 24, 0)) {
                    assertTrue(move(0f, (offset - previous).toFloat()))
                    scene.settle()
                    previous = offset
                    val avatar = checkNotNull(scene.label("Фото профиля")).boundsInRoot
                    val settings = checkNotNull(scene.label("Настройки")).boundsInRoot
                    val bell = checkNotNull(scene.label("Уведомления")).boundsInRoot
                    assertTrue(avatar.left > bell.right)
                    if (offset >= 34) {
                        // The fading large name can still intersect the bottom edge of the toolbar.
                        val caption = scene.nodes().single { node ->
                            settings.center.y in node.boundsInRoot.top..node.boundsInRoot.bottom &&
                                node.config.getOrNull(SemanticsProperties.Text)
                                .orEmpty().any { it.text == name }
                        }
                        assertTrue(caption.boundsInRoot.left >= avatar.right, "Avatar $avatar covers the name ${caption.boundsInRoot} at $offset")
                        assertTrue(caption.boundsInRoot.right < settings.left)
                    }
                }
                assertEquals(start, checkNotNull(scene.label("Фото профиля")).boundsInRoot)
            }
        }
    }

    @Test
    fun largePrintGivesThePaymentLabelEnoughRoomForWholeWords() {
        for (scale in listOf(1f, 2f)) {
            ImageComposeScene(width = 320, height = 720, density = Density(1f, scale)) {
                Palette(false) {
                    ProfileRegistrationsBlock(registrations = registrations.take(3),
                        onClickViewAll = {}, onClickRegistration = {})
                }
            }.use { scene ->
                scene.settle()
                val title = checkNotNull(scene.text(registrations.first().startTitle))
                val card = clickable(title)
                val label = checkNotNull(scene.text(registrations.first().payment.title))
                val layouts = mutableListOf<TextLayoutResult>()
                assertTrue(label.config[SemanticsActions.GetTextLayoutResult].action!!.invoke(layouts))
                assertEquals(1, layouts.single().lineCount)
                if (scale == 2f) {
                    assertEquals(12f, title.positionInRoot.x - card.positionInRoot.x, .5f)
                    assertTrue(title.positionInRoot.y > card.positionInRoot.y + 100f)
                } else {
                    assertTrue(title.positionInRoot.x > card.positionInRoot.x + 80f)
                }
                scene.assertTextFits()
            }
        }
    }

    @Composable private fun Palette(dark: Boolean, content: @Composable () -> Unit) {
        val c = sauceColors(dark)
        SauceTheme(darkTheme = dark, materialColors = c.material.copy(primary = c.surface, secondary = c.action,
            tertiary = c.textPrimary, primaryContainer = c.surfaceRaised, outline = c.textMuted), content = content)
    }
    private class FakeProfile : AuthorizedProfileComponent {
        override val state = MutableStateFlow(AuthorizedProfileStore.State(isLoading = true))
        val outputs = mutableListOf<AuthorizedProfileComponent.Output>()
        val events = mutableListOf<AuthorizedProfileStore.Intent>()
        override fun obtainEvent(intent: AuthorizedProfileStore.Intent) { events += intent }
        override fun obtainOutput(outPut: AuthorizedProfileComponent.Output) { outputs += outPut }
    }
    private var time = System.nanoTime()
    private fun ImageComposeScene.settle() { repeat(12) { time += 100_000_000L; render(time).close() } }
    private fun ImageComposeScene.nodes(): List<SemanticsNode> {
        fun walk(n: SemanticsNode): List<SemanticsNode> = listOf(n) + n.children.flatMap(::walk)
        return semanticsOwners.flatMap { walk(it.unmergedRootSemanticsNode) }
    }
    private fun ImageComposeScene.text(s: String) = nodes().firstOrNull { n -> n.config.getOrNull(SemanticsProperties.Text).orEmpty().any { it.text == s } }
    private fun ImageComposeScene.label(s: String) = nodes().firstOrNull { s in it.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty() }
    private fun clickable(n: SemanticsNode): SemanticsNode = if (n.config.contains(SemanticsActions.OnClick)) n else clickable(checkNotNull(n.parent))
    private fun ImageComposeScene.click(s: String) {
        val node = clickable(checkNotNull(text(s)) { "Missing $s" })
        assertTrue(node.config[SemanticsActions.OnClick].action!!.invoke())
        settle()
    }

    private fun ImageComposeScene.clickLabel(s: String) {
        val node = clickable(checkNotNull(label(s)))
        assertTrue(node.config[SemanticsActions.OnClick].action!!.invoke())
        settle()
    }
    private fun ImageComposeScene.scrollTo(s: String) {
        val target = checkNotNull(text(s), { "Missing $s" })
        var ancestor = target.parent
        while (ancestor != null && !ancestor.config.contains(SemanticsProperties.VerticalScrollAxisRange)) ancestor = ancestor.parent
        val scroll = checkNotNull(ancestor).config[SemanticsActions.ScrollBy].action!!
        assertTrue(scroll(0f, target.positionInRoot.y - 60f))
        settle()
    }
    private fun ImageComposeScene.assertTextFits() {
        nodes().forEach { n -> val layouts = mutableListOf<TextLayoutResult>()
            val getLayout = n.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action
            if (getLayout != null) assertTrue(getLayout(layouts))
            layouts.filter { it.layoutInput.overflow != TextOverflow.Ellipsis }.forEach {
                assertFalse(it.didOverflowHeight, "Clipped vertically: ${it.layoutInput.text}")
                for (line in 0 until it.lineCount) assertTrue(it.getLineRight(line) <= it.size.width + 0.5f,
                    "Clipped horizontally: ${it.layoutInput.text}")
            }
        }
    }
    private fun ImageComposeScene.save(name: String) { time += 100_000_000L; render(time).use { img -> img.encodeToData()!!.use {
        File("build/design-system/$name.png").apply { parentFile.mkdirs(); writeBytes(it.bytes) }
    } } }
}
