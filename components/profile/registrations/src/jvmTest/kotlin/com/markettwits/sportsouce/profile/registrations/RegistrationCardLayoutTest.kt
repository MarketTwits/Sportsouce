package com.markettwits.sportsouce.profile.registrations

import com.markettwits.sportsouce.profile.registrations.presentation.detail.components.tabs.calendarEvent

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.*
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import com.arkivanov.decompose.value.MutableValue
import com.markettwits.core.time.BaseTimeMapper
import com.markettwits.core_ui.items.theme.DarkSauceColors
import com.markettwits.core_ui.items.theme.DeepBlackSauceColors
import com.markettwits.core_ui.items.theme.LightSauceColors
import com.markettwits.core_ui.items.theme.SauceTheme
import com.markettwits.sportsouce.auth.service.api.SharedUser
import com.markettwits.sportsouce.profile.cloud.model.registrations.ExternalRegistration
import com.markettwits.sportsouce.profile.cloud.model.registrations.RegistrationOption
import com.markettwits.sportsouce.profile.cloud.model.registrations.RegistrationOptions
import com.markettwits.sportsouce.profile.cloud.model.registrations.UserRegistration
import com.markettwits.sportsouce.profile.registrations.data.mapper.UserRegistrationsMapperBase
import com.markettwits.sportsouce.profile.registrations.domain.*
import com.markettwits.sportsouce.profile.registrations.presentation.detail.components.start.MemberResultsCard
import com.markettwits.sportsouce.profile.registrations.presentation.detail.components.start.OrderStartCard
import com.markettwits.sportsouce.profile.registrations.presentation.detail.components.tabs.OrderOverviewTab
import com.markettwits.sportsouce.profile.registrations.presentation.detail.components.tabs.OrderMembersTab
import com.markettwits.sportsouce.profile.registrations.presentation.detail.components.tabs.OrderPaymentTab
import com.markettwits.sportsouce.profile.registrations.presentation.detail.store.StartOrderStore.StartPriceResult
import com.markettwits.sportsouce.profile.registrations.presentation.list.component.RegistrationsComponent
import com.markettwits.sportsouce.profile.registrations.presentation.list.components.filter.FilterItem
import com.markettwits.sportsouce.profile.registrations.presentation.list.components.starts.RegistrationsStart
import com.markettwits.sportsouce.profile.registrations.presentation.list.screen.MyRegistrationsScreen
import com.markettwits.sportsouce.profile.registrations.presentation.list.store.RegistrationsStore
import com.markettwits.sportsouce.profile.registrations.presentation.management.ExternalRegistrationForm
import com.markettwits.sportsouce.profile.registrations.presentation.management.ExternalRegistrationList
import com.markettwits.sportsouce.profile.registrations.presentation.management.RegistrationManagementComponent
import com.markettwits.sportsouce.profile.registrations.presentation.management.RegistrationManagementComponent.Intent
import com.markettwits.sportsouce.profile.registrations.presentation.management.RegistrationManagementComponent.Command
import com.markettwits.sportsouce.profile.registrations.presentation.management.RegistrationOptionsCheckout
import com.markettwits.sportsouce.profile.registrations.presentation.management.optionsPaymentBody
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.LocalHazeBlurStyle
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.serialization.json.*
import java.io.File
import kotlin.test.*

@OptIn(ExperimentalComposeUiApi::class)
class RegistrationCardLayoutTest {
    @Test
    fun calendarUsesInclusiveRaceDaysAndOnlyExportsTheEvent() {
        val registration = order(StartOrderPaymentStatus.Success()).copy(
            startId = 32, name = "Трейл, Байкал; 10 км", dateStartCloud = "2099-12-31", dateEndCloud = "2100-01-02",
        )
        val event = assertNotNull(registration.calendarEvent())
        val ics = event.ics()
        assertTrue("DTSTART;VALUE=DATE:20991231" in ics)
        assertTrue("DTEND;VALUE=DATE:21000103" in ics)
        assertTrue("""SUMMARY:Трейл\, Байкал\; 10 км""" in ics)
        assertFalse("Кулаков" in ics)
        assertNull(registration.copy(isRefunded = true).calendarEvent())
        assertNull(registration.copy(dateStartCloud = "invalid").calendarEvent())
        assertNull(registration.copy(startStatusCode = 6).calendarEvent())
    }

    @Test
    fun compactCardsPreserveOrderIdentityPaymentAndNavigation() {
        val paymentStates = listOf(StartOrderPaymentStatus.Success(), StartOrderPaymentStatus.NotPaid(),
            StartOrderPaymentStatus.Free(), StartOrderPaymentStatus.PaymentCancelled(),
            StartOrderPaymentStatus.OnPlace(), StartOrderPaymentStatus.WithoutStatus())
        for (dark in listOf(false, true)) for (payment in paymentStates) {
            var selected = -1
            val order = order(payment).let { order ->
                if (payment is StartOrderPaymentStatus.Success) order.copy(members = order.members.map { member ->
                    member.copy(results = listOf(StartOrderMemberResult("12", emptyMap(), "4 км", 1, 1, "Даниил Кулаков", 1, "00:24:15", "М", "", "СпортСоюз")))
                }) else order
            }
            ImageComposeScene(width = 390, height = 800) {
                SauceTheme(darkTheme = dark) {
                    Box(Modifier.fillMaxSize().background(SauceTheme.colors.background).padding(16.dp)) { OrderStartCard(item = order, onClickStart = { selected = it }) }
                }
            }.use { scene ->
                scene.settle()
                val card = scene.nodes().single { it.config.contains(SemanticsActions.OnClick) }
                assertTrue(card.boundsInRoot.height <= 250f, "Card should stay compact: ${card.boundsInRoot}")
                for (label in listOf("№ 52803", order.startTitle, order.dateStartPreview,
                    payment.title, "Кулаков Даниил", "Ретро кросс 2020", "1 020 ₽")) {
                    assertNotNull(scene.text(label), "Missing $label")
                }
                if (payment is StartOrderPaymentStatus.Success) scene.save("registration-${if (dark) "dark" else "light"}")
                scene.assertTextFits()
                scene.sendPointerEvent(PointerEventType.Press, card.boundsInRoot.center)
                scene.sendPointerEvent(PointerEventType.Release, card.boundsInRoot.center)
                assertEquals(order.startId, selected)

            }
        }
    }

    @Test
    fun narrowCardsAndLargeTextKeepTeamStatusAndPriceReadable() {
        for (width in listOf(320, 390, 600)) for (scale in listOf(1f, 2f)) {
            val order = order(StartOrderPaymentStatus.PaymentCancelled()).let {
                it.copy(startTitle = "Лыжная гонка патрулей — Приз Николая и Октябрины Соколовых",
                    members = it.members + it.members, dateStartPreview = "9 августа — 31 декабря 2026", cost = "12 345")
            }
            ImageComposeScene(width = width, height = 1400, density = Density(1f, scale)) {
                SauceTheme {
                    Box(Modifier.fillMaxSize().background(SauceTheme.colors.background).padding(16.dp)) { OrderStartCard(item = order, onClickStart = {}) }
                }
            }.use { scene ->
                scene.settle(); scene.assertTextFits()
                assertNotNull(scene.text("Участники: 2"))
                assertNotNull(scene.text("12 345 ₽"))
                val card = scene.nodes().single { it.config.contains(SemanticsActions.OnClick) }
                assertTrue(card.boundsInRoot.right <= width - 16f)
                if (width == 320 && scale == 2f) scene.save("registration-large-text")
            }
        }
    }

    @Test
    fun startOverviewKeepsDistanceAndAvailableActionsReadableAtLargeTextSizes() {
        val order = order(StartOrderPaymentStatus.NotPaid()).let {
            it.copy(
                name = "Домашний ультра трейл",
                dateStartCloud = "2099-08-14T00:00:00Z",
                dateStartPreview = "14–15 августа",
                members = it.members + it.members.map { member -> member.copy(distanceName = "Трейл · 40 км") },
                paymentCode = 0,
                hasUnpaidOptions = true,
            )
        }
        for ((width, scale) in listOf(390 to 1f, 320 to 2f)) {
            var opened = false
            ImageComposeScene(width = width, height = 1700, density = Density(1f, scale)) {
                SauceTheme(darkTheme = true) {
                    Box(Modifier.fillMaxSize().background(SauceTheme.colors.background)) {
                        OrderOverviewTab(
                            order = order,
                            price = StartPriceResult.Success("7 500"),
                            options = null,
                            onOpenStart = { opened = true },
                            onPay = {},
                            onUpdatePrice = {},
                            onHelp = {},
                            onChangeDistance = {},
                            onManageOptions = {},
                            onRefund = null,
                        )
                    }
                }
            }.use { scene ->
                scene.settle()
                scene.save("registration-start-${width}dp")
                scene.assertTextFits()
                for (label in listOf("Домашний ультра трейл", "14–15 августа", "Дистанции",
                    "Трейл · 40 км", "Оплатить 7 500 ₽", "Оплатить опции", "Изменить дистанцию")) {
                    assertNotNull(scene.text(label), "Missing $label at ${width}dp")
                }
                val link = assertNotNull(scene.text("Открыть страницу старта"))
                scene.sendPointerEvent(PointerEventType.Press, link.boundsInRoot.center)
                scene.sendPointerEvent(PointerEventType.Release, link.boundsInRoot.center)
                assertTrue(opened)
            }
        }
    }

    @Test
    fun ticketKeepsTheRegistrationNumberStatusAndDistanceTogetherAndPaymentFocusable() {
        val registration = order(StartOrderPaymentStatus.NotPaid()).copy(
            dateStartCloud = "2099-12-20T05:00:00Z", paymentCode = 0,
        )
        for ((theme, palette) in listOf("light" to LightSauceColors, "dark" to DarkSauceColors, "black" to DeepBlackSauceColors)) {
            for ((width, font) in listOf(390 to 1f, 320 to 2f)) {
                var payments = 0
                ImageComposeScene(width, 1550, density = Density(1f, font)) {
                    SauceTheme(colors = palette, darkTheme = palette != LightSauceColors) {
                        CompositionLocalProvider(LocalHazeBlurStyle provides HazeBlurStyle { blurEnabled(false) }) {
                            Box(Modifier.fillMaxSize().background(SauceTheme.colors.background)) {
                                OrderOverviewTab(
                                    registration, StartPriceResult.Success("1 020"), options = null, onOpenStart = {},
                                    onPay = { payments++ }, onUpdatePrice = {}, onHelp = {}, onChangeDistance = {},
                                    onManageOptions = null, onRefund = null,
                                )
                            }
                        }
                    }
                }.use { scene ->
                    scene.settle()
                    val number = assertNotNull(scene.text("№ 52803")).boundsInRoot
                    val status = assertNotNull(scene.text(registration.payment.title)).boundsInRoot
                    val distance = assertNotNull(scene.text("Ретро кросс 2020")).boundsInRoot
                    assertFalse(number.overlaps(status))
                    assertTrue(maxOf(status.bottom, number.bottom) <= distance.top)
                    assertTrue(distance.bottom < assertNotNull(scene.text("Оплатить 1 020 ₽")).boundsInRoot.top)
                    scene.assertTextFits()
                    scene.save("registration-ticket-$theme-$width")
                    var pay = assertNotNull(scene.text("Оплатить 1 020 ₽"))
                    while (!pay.config.contains(SemanticsActions.OnClick)) pay = assertNotNull(pay.parent)
                    assertTrue(pay.config[SemanticsActions.RequestFocus].action!!.invoke())
                    scene.settle()
                    scene.click("Оплатить 1 020 ₽")
                    assertEquals(1, payments)
                }
            }
        }
    }

    @Test
    fun archivedAndRefundedTicketsCannotOfferSlotPaymentOrInventAMissingNumber() {
        val past = order(StartOrderPaymentStatus.Success()).copy(
            id = 0, dateStartCloud = "2020-08-14T00:00:00Z", paymentCode = 1, members = emptyList(),
        )
        for (refunded in listOf(false, true)) {
            ImageComposeScene(320, 900) {
                SauceTheme {
                    OrderOverviewTab(
                        past.copy(isRefunded = refunded), StartPriceResult.Success("1 020"), options = null,
                        onOpenStart = null, onPay = {}, onUpdatePrice = {}, onHelp = {}, onChangeDistance = {},
                        onManageOptions = null, onRefund = null,
                    )
                }
            }.use { scene ->
                scene.settle()
                assertNull(scene.text("№ 0"))
                assertNull(scene.text("Дистанция"))
                assertNull(scene.text("Оплатить 1 020 ₽"))
                if (refunded) {
                    assertNotNull(scene.text("Возврат оформлен"))
                    assertNull(scene.text("Оплачено"))
                } else {
                    assertNotNull(scene.text("Старт завершён"))
                    assertNotNull(scene.text("Оплачено"))
                }
            }
        }
    }

    @Test
    fun partialRegistrationMakesOptionsPayableWithoutRepayingTheSlotOrAddingNewOptions() {
        val unpaid = option(315, "Беговой абонемент", 1_650_000, "unpaid")
        val data = RegistrationOptions(
            options = listOf(option(314, "Фирменный бафф", 50_000, "available"), unpaid),
            paidOptions = listOf(option(313, "Страховка", 50_000, "paid")),
            totalPrice = 1_700_000,
        )
        val registration = order(StartOrderPaymentStatus.Success(title = "Частично оплачено")).copy(
            paymentCode = 7, paidKopecks = 170_000, dateStartCloud = "2099-12-20T05:00:00Z",
        )
        var paymentOpened = false
        ImageComposeScene(width = 390, height = 900) {
            SauceTheme {
                OrderPaymentTab(registration, StartPriceResult.Free, true,
                    onPay = { fail("The slot is already paid") }, onUpdatePrice = {}, onRefund = null,
                    options = data, onManageOptions = { paymentOpened = true })
            }
        }.use { scene ->
            scene.settle()
            assertNotNull(scene.text("Уже оплачено"))
            assertNotNull(scene.text("1 700 ₽"))
            assertNull(scene.text("Оплатить опции · 17 000 ₽"))
            assertNotNull(scene.text("Оплатить опции · 16 500 ₽"))
            scene.save("registration-options-payment")
            scene.click("Оплатить опции · 16 500 ₽")
            assertTrue(paymentOpened)
        }

        var paymentBody: JsonObject? = null
        ImageComposeScene(width = 390, height = 900) {
            SauceTheme {
                Column {
                    RegistrationOptionsCheckout(data, false, { null },
                        onPay = { paymentBody = optionsPaymentBody(it) }, onPrivacy = {})
                }
            }
        }.use { scene ->
            scene.settle()
            assertNotNull(scene.text(unpaid.name))
            assertNull(scene.text("Фирменный бафф"))
            assertNull(scene.text("Страховка"))
            scene.click("Согласен с условиями оплаты и обработкой персональных данных")
            scene.settle()
            scene.save("registration-options-checkout")
            scene.click("Оплатить опции · 16 500 ₽")
            val request = assertNotNull(paymentBody)
            assertEquals("""[{"additionalFieldId":315,"optionId":null,"distanceId":502,"memberIndex":0}]""",
                request.getValue("additional_fields_for_payment").toString())
            assertEquals(JsonArray(emptyList()), request.getValue("answers"))
        }
    }

    @Test
    fun externalFormExplainsInvalidInputAndKeepsTheSubmitActionReachable() {
        var submitted: Command.SaveExternal? = null
        ImageComposeScene(width = 390, height = 660) {
            SauceTheme {
                Box(Modifier.fillMaxSize()) {
                    ExternalRegistrationForm(null, false, { submitted = it as Command.SaveExternal })
                }
            }
        }.use { scene ->
            scene.settle()
            val button = assertNotNull(scene.text("Добавить регистрацию")).boundsInRoot
            scene.click("Добавить регистрацию")
            scene.settle()
            assertEquals(button, assertNotNull(scene.text("Добавить регистрацию")).boundsInRoot)
            assertNotNull(scene.text("Введите название старта"))
            assertNotNull(scene.text("Введите дистанцию"))
            scene.setExternalField("Название старта *", "Пробный трейл")
            scene.setExternalField("Дистанция *", "10 км")
            scene.setExternalField("Дата старта *", "31.02.2027")
            scene.setExternalField("Ссылка на страницу старта *", "https://")
            scene.settle()
            assertNull(submitted)
            assertNotNull(scene.text("Введите существующую дату в формате ДД.ММ.ГГГГ"))
            scene.setExternalField("Дата старта *", "28.02.2027")
            scene.setExternalField("Ссылка на страницу старта *", "organizer.example/trail")
            scene.settle()
            scene.click("Добавить регистрацию")
            assertEquals("2027-02-28", assertNotNull(submitted).draft.body(null).getValue("startDate").jsonPrimitive.content)
        }
    }

    private fun ImageComposeScene.setExternalField(label: String, value: String) {
        val field = nodes().first { label in it.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty() }
        assertTrue(field.config[SemanticsActions.SetText].action!!.invoke(AnnotatedString(value)))
        settle()
    }

    @Test
    fun siteRegistrationsReachPastTheFirstFiveWithOneContinuousScroll() {
        val orders = (1..12).map { id -> order(StartOrderPaymentStatus.Success()).copy(id = id, startTitle = "Старт $id") }
        val grid = LazyGridState()
        ImageComposeScene(width = 390, height = 680) {
            SauceTheme {
                RegistrationsStart(Modifier.fillMaxSize(), orders, orders, emptyList(), onClick = {}, gridState = grid)
            }
        }.use { scene ->
            scene.settle()
            assertNull(scene.text("Показать ещё"))
            grid.requestScrollToItem(9)
            scene.settle()
            assertNotNull(scene.text("Старт 9"))
            assertTrue(grid.firstVisibleItemIndex > 5)
        }
    }

    @Test
    fun externalRegistrationsRequestTheNextPageNearTheEndAndRetryOnlyOnTapAfterAnError() {
        val entries = (1..10).map { id ->
            ExternalRegistration(id, "Внешний старт $id", "10 км", "2027-06-12", "organizer.example/start")
        }
        var data by mutableStateOf(RegistrationManagementComponent.State(
            external = entries, externalHasMore = true, externalNextOffset = entries.size,
        ))
        val grid = LazyGridState()
        var requests = 0
        ImageComposeScene(width = 390, height = 680) {
            SauceTheme {
                ExternalRegistrationList(data, grid) { intent ->
                    assertEquals(Intent.ExternalList(more = true), intent)
                    requests++
                    data = data.copy(externalLoading = true, externalRetryMore = true, externalError = null)
                }
            }
        }.use { scene ->
            scene.settle()
            assertEquals(0, requests)
            grid.requestScrollToItem(9)
            scene.settle()
            assertEquals(1, requests)
            assertNull(scene.text("Показать ещё"))
            assertTrue(scene.nodes().none {
                "Загрузка следующих регистраций" in it.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty()
            })
            assertEquals(entries.size + 1, grid.layoutInfo.totalItemsCount)
            data = data.copy(externalLoading = false, externalError = "Нет соединения")
            grid.requestScrollToItem(entries.size + 1)
            scene.settle()
            assertEquals(1, requests)
            assertNotNull(scene.text(entries.last().startName))
            scene.click("Повторить")
            scene.settle()
            assertEquals(2, requests)
            data = data.copy(external = entries + entries.last().copy(id = 11, startName = "Внешний старт 11"),
                externalLoading = false, externalHasMore = false)
            grid.requestScrollToItem(entries.size + 1)
            scene.settle()
            assertNotNull(scene.text("Внешний старт 11"))
            assertEquals(2, requests)
        }
    }

    private fun option(id: Int, title: String, price: Int, status: String) =
        RegistrationOption(id, null, 502, 0, 55970, null, title, price, status, "Чекбокс",
            RegistrationOption.Field(title))

    private fun ImageComposeScene.click(label: String) {
        val node = assertNotNull(text(label), "Missing $label")
        sendPointerEvent(PointerEventType.Press, node.boundsInRoot.center)
        sendPointerEvent(PointerEventType.Release, node.boundsInRoot.center)
    }

    private val finish = StartOrderMemberResult(
        bodyNumber = "007", circles = mapOf(2 to "00:20:01", 1 to "00:19:00"), distance = "10 км",
        id = 1, memberStartId = 2, userName = "Даниил", place = 12, result = "00:39:01.25",
        sex = "М", shift = "+00:01:47", team = "",
    )

    @Test
    fun finishTimeAndOrderedLapsAreReadableAfterKeyboardExpansion() {
        val registration = order(StartOrderPaymentStatus.Success()).let {
            it.copy(members = listOf(it.members.single().copy(results = listOf(finish.copy(distance = "10 км_М")))))
        }
        for ((dark, width, scale) in listOf(Triple(false, 390, 1f), Triple(true, 320, 2f))) {
            ImageComposeScene(width, 2300, density = Density(1f, scale)) {
                SauceTheme(darkTheme = dark) {
                    CompositionLocalProvider(LocalHazeBlurStyle provides HazeBlurStyle { blurEnabled(false) }) {
                        Box(Modifier.fillMaxSize().background(SauceTheme.colors.background)) {
                            OrderMembersTab(registration, null, null, null, null, null, null)
                        }
                    }
                }
            }.use { scene ->
                scene.settle()
                assertNull(scene.text(finish.result))
                var action = assertNotNull(scene.text("Результаты"))
                while (!action.config.contains(SemanticsActions.OnClick)) action = assertNotNull(action.parent)
                assertTrue(action.config[SemanticsActions.RequestFocus].action!!.invoke())
                scene.settle()
                assertTrue(action.config[SemanticsActions.OnClick].action!!.invoke())
                scene.settle()
                for (value in listOf("10 км · М", finish.result, "12", "007", finish.shift, "00:19:00", "00:20:01")) {
                    assertNotNull(scene.text(value), value)
                }
                val first = assertNotNull(scene.text("Круг 1")).boundsInRoot
                val second = assertNotNull(scene.text("Круг 2")).boundsInRoot
                assertTrue(first.bottom <= second.top)
                assertNull(scene.text("Круг 3"))
                scene.assertTextFits()
                scene.save("registration-finish-$width")
            }
        }
    }

    @Test
    fun registrationResponseKeepsOneBasedArrayLapsAndNeverInventsRank999() {
        val response = Json.decodeFromString<UserRegistration>(
            """{"id":42,"combo_id":null,"members":[{"distance_id":null,"distance_relation":null,
               "results":[{"id":1,"member_start_id":2,"start_id":3,"circles":["00:19:00","00:20:01"]}]}]}""",
        )
        val result = UserRegistrationsMapperBase(BaseTimeMapper()).map(response).members.single().results.single()
        assertEquals(0, result.place)
        assertEquals(finish.circles, result.circles)
    }

    @Test
    fun absentRankAndPlaceholderTimesAreHiddenWithoutRenumberingLegacyLaps() {
        var result by mutableStateOf(finish.copy(
            bodyNumber = "0", result = "DNF", place = 0, shift = "+00:00:00.00",
            circles = mapOf(0 to "00:14:00", 1 to "00:00:00", 2 to "00:15:03"),
        ))
        ImageComposeScene(320, 1100, density = Density(1f, 1.5f)) {
            SauceTheme { MemberResultsCard(result) }
        }.use { scene ->
            scene.settle()
            for (absent in listOf("Стартовый номер", "Время", "Место", "999", "Отставание от лидера", "Круг 2", "00:00:00")) {
                assertNull(scene.text(absent))
            }
            for (present in listOf("DNF", "Круг 1", "Круг 3")) assertNotNull(scene.text(present))
            result = finish.copy(place = 999, result = "00:00:00", circles = emptyMap())
            scene.settle()
            assertNotNull(scene.text("999"))
            assertNull(scene.text("Время"))
            assertNull(scene.text("Круги"))
        }
    }

    @Test
    fun orderMemberAndPaymentSectionsKeepServerDetailsAndActionsReadable() {
        val registration = order(StartOrderPaymentStatus.NotPaid()).copy(
            dateStartCloud = "2099-08-14T00:00:00Z",
            paymentCode = 0,
            cost = "7 500",
            costWithoutDiscount = "8 000",
            additionalFieldsCost = "500",
            promo = "СТАРТ",
            members = listOf(
                StartOrderMember("Анна", "Тестова", "Легкоатлетический клуб", "2009 г.р. и старше",
                    "Ретро кросс 2020", "Женский", "Личный", emptyList(), id = 17, birthday = "2005-01-14")
            ),
        )
        val error = "Платёж недоступен. Обратитесь к организатору."
        for ((width, scale) in listOf(390 to 1f, 320 to 2f)) {
            ImageComposeScene(width = width, height = 2100, density = Density(1f, scale)) {
                SauceTheme(darkTheme = true) {
                    Box(Modifier.fillMaxSize().background(SauceTheme.colors.background)) {
                        OrderPaymentTab(registration, StartPriceResult.Failed(error), true, {}, {}, null)
                    }
                }
            }.use { scene ->
                scene.settle()
                scene.assertTextFits()
                for (label in listOf(error, "Пересчитать стоимость", "7 500 ₽", "Скидка", "СТАРТ")) {
                    assertNotNull(scene.text(label))
                }
                if (scale == 1f) scene.save("registration-details-payment")
            }
            ImageComposeScene(width = width, height = 1500, density = Density(1f, scale)) {
                SauceTheme {
                    Box(Modifier.fillMaxSize().background(SauceTheme.colors.background)) {
                        OrderMembersTab(registration, null, {}, {}, "Нет доступа к истории передач.", {}, null)
                    }
                }
            }.use { scene ->
                scene.settle()
                scene.assertTextFits()
                for (label in listOf("Тестова Анна", "Дистанция", "Группа", "Исправить опечатку", "Повторить проверку")) {
                    assertNotNull(scene.text(label))
                }
                if (scale == 1f) scene.save("registration-details-members")
            }
        }
    }

    @Test
    fun emptyFilteredRegistrationsResetsFiltersViaAction() {
        var resets = 0
        val existing = order(StartOrderPaymentStatus.Free())
        ImageComposeScene(width = 390, height = 800) {
            SauceTheme {
                Box(Modifier.fillMaxSize().background(SauceTheme.colors.background)) {
                    RegistrationsStart(
                        modifier = Modifier.fillMaxSize(),
                        withoutFilterStarts = listOf(existing),
                        withFilterStarts = emptyList(),
                        filter = listOf(FilterItem("Не оплачен", checked = true)),
                        onClick = {},
                        onResetFilters = { resets++ },
                    )
                }
            }
        }.use { scene ->
            scene.settle()
            scene.assertTextFits()
            assertNotNull(scene.text("Нет результатов"))
            scene.click("Сбросить фильтры")
            scene.settle()
            assertEquals(1, resets)
        }
    }

    @OptIn(InternalComposeUiApi::class, ExperimentalCoroutinesApi::class)
    @Test
    fun participantsAndPaymentAreSelectedAndResetInTheSameSheet() {
        val user = SharedUser(42, "", "Даниил", "Кулаков", "", "")
        val paid = order(StartOrderPaymentStatus.Success())
        val mine = paid.copy(members = paid.members.map { it.copy(id = 1, participantUserId = user.id) })
        val others = paid.copy(id = paid.id + 1, members = paid.members.map { it.copy(id = 2, participantUserId = 43) })
        val orders = listOf(mine, others, others.copy(id = paid.id + 2, payment = StartOrderPaymentStatus.NotPaid()))
        for ((dark, scale) in listOf(false to 1f, true to 2f)) {
            val component = object : RegistrationsComponent {
                override val value = MutableStateFlow(RegistrationsStore.State(
                    base = orders,
                    sharedUser = user,
                    filter = orders.map { FilterItem(it.payment.title, checked = false) }.distinct(),
                    isSuccess = true,
                ))
                override val showFilterDialog = MutableValue(false)
                override fun openFilter() { showFilterDialog.value = true }
                override fun closeFilter() { showFilterDialog.value = false }
                override fun obtainEvent(event: RegistrationsStore.Intent) = Unit
                override fun toggleFilter(item: FilterItem) {
                    val filters = value.value.filter.map { if (it.value == item.value) it.copy(checked = !it.checked) else it }
                    val selected = filters.filter { it.checked }.map { it.value }
                    value.value = value.value.copy(
                        filter = filters,
                        filtered = orders.filter { selected.isEmpty() || it.payment.title in selected },
                    )
                }
            }

            ImageComposeScene(width = 360, height = 1000, density = Density(1f, scale),
                coroutineContext = StandardTestDispatcher()) {
                SauceTheme(darkTheme = dark) {
                    CompositionLocalProvider(LocalHazeBlurStyle provides HazeBlurStyle { blurEnabled(false) }) {
                        MyRegistrationsScreen(component)
                    }
                }
            }.use { scene ->
                scene.settle()
                assertNotNull(scene.text("Регистрации: 3"))
                for (label in listOf("Все", "Мои", "Другие участники")) assertNull(scene.text(label))

                fun clickAction(node: SemanticsNode) {
                    val action = generateSequence(node) { it.parent }.first { it.config.contains(SemanticsActions.OnClick) }
                    assertTrue(action.config[SemanticsActions.OnClick].action!!.invoke())
                    scene.settle()
                }

                val openFilters = scene.nodes().single {
                    "Фильтры" in it.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty()
                }
                clickAction(openFilters)
                assertNotNull(scene.text("Участники"))
                assertNotNull(scene.text("Статус оплаты"))
                fun chip(label: String) = scene.nodes().asSequence().filter { node ->
                    node.config.getOrNull(SemanticsProperties.Text).orEmpty().any { it.text == label }
                }.mapNotNull { node ->
                    generateSequence(node) { it.parent }.firstOrNull { it.config.contains(SemanticsProperties.Selected) }
                }.first()

                assertTrue(chip("Все").config[SemanticsProperties.Selected])
                val othersChip = chip("Другие участники")
                assertTrue(othersChip.config[SemanticsActions.RequestFocus].action!!.invoke())
                scene.settle()
                scene.sendKeyEvent(KeyEvent(Key.Enter, KeyEventType.KeyDown))
                scene.sendKeyEvent(KeyEvent(Key.Enter, KeyEventType.KeyUp))
                scene.settle()
                assertTrue(chip("Другие участники").config[SemanticsProperties.Selected])
                assertFalse(chip("Все").config[SemanticsProperties.Selected])
                clickAction(chip("Оплачено"))
                assertTrue(chip("Оплачено").config[SemanticsProperties.Selected])
                scene.save("registration-filters-${if (dark) "dark" else "light"}-${(scale * 100).toInt()}")
                clickAction(assertNotNull(scene.text("Готово")))
                assertNotNull(scene.text("Регистрации: 1"))
                assertNull(scene.text("Другие участники"))
                assertNull(scene.text("Оплачено · Другие участники"))
                assertNull(scene.text("Сбросить"))
                assertNotNull(scene.text("2"))
                scene.save("registration-filter-indicator-${if (dark) "dark" else "light"}-${(scale * 100).toInt()}")

                clickAction(openFilters)
                clickAction(chip("Мои"))
                assertTrue(chip("Мои").config[SemanticsProperties.Selected])
                clickAction(assertNotNull(scene.text("Сбросить")))
                assertTrue(chip("Все").config[SemanticsProperties.Selected])
                assertFalse(chip("Оплачено").config[SemanticsProperties.Selected])
                clickAction(assertNotNull(scene.text("Готово")))
                assertNotNull(scene.text("Регистрации: 3"))
                assertNull(scene.text("Мои"))
                assertNull(scene.text("2"))
            }
        }
    }

    private fun order(payment: StartOrderPaymentStatus) = StartOrderInfo(
        id = 52803, startId = 326, name = "", image = "", dateStartPreview = "9 августа 2026", dateStartCloud = "",
        promo = "", payment = payment,
        members = listOf(StartOrderMember("Даниил", "Кулаков", "СпортСоюз", "Общая", "Ретро кросс 2020", "М", "", emptyList())),
        orderType = StartOrderType.Default, startTitle = "Онлайн забеги — ретро кросс", cost = "1 020",
    )
    private var time = System.nanoTime()
    private fun ImageComposeScene.settle() { repeat(15) { time += 100_000_000L; render(time).close() } }
    private fun ImageComposeScene.nodes(): List<SemanticsNode> {
        fun walk(node: SemanticsNode): List<SemanticsNode> = listOf(node) + node.children.flatMap(::walk)
        return semanticsOwners.flatMap { walk(it.unmergedRootSemanticsNode) }
    }
    private fun ImageComposeScene.text(label: String) = nodes().firstOrNull {
        it.config.getOrNull(SemanticsProperties.Text)?.any { t -> t.text.replace('\u00a0', ' ') == label } == true
    }
    private fun ImageComposeScene.assertTextFits() {
        for (node in nodes().filter { it.config.contains(SemanticsActions.GetTextLayoutResult) }) {
            val layouts = mutableListOf<TextLayoutResult>()
            assertTrue(node.config[SemanticsActions.GetTextLayoutResult].action!!.invoke(layouts))
            for (layout in layouts) {
                if (layout.layoutInput.overflow != TextOverflow.Ellipsis) {
                    assertTrue(layout.multiParagraph.height <= layout.size.height + 1f, "Text too tall: ${layout.layoutInput.text}")
                    for (line in 0 until layout.lineCount) assertTrue(layout.getLineRight(line) <= layout.size.width + 1f,
                        "Text too wide: ${layout.layoutInput.text}")
                }
                assertTrue(node.boundsInRoot.width + 1f >= layout.size.width, "Text clipped: ${layout.layoutInput.text}")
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
