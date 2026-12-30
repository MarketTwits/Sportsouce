package com.markettwits.sportsouce.profile.registrations

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.use
import com.markettwits.core_ui.items.components.navigation.LocalScrollContentBottomPadding
import com.markettwits.core_ui.items.components.selection.SauceFloatingTabsBox
import com.markettwits.core_ui.items.components.topbar.SauceScaffold
import com.markettwits.core_ui.items.components.topbar.TopBarWithClip
import com.markettwits.core_ui.items.screens.AdaptivePane
import com.markettwits.core_ui.items.theme.SauceTheme
import com.markettwits.core_ui.items.theme.SauceSpacing
import com.markettwits.sportsouce.profile.registrations.presentation.detail.components.tabs.OrderDetailPage
import com.markettwits.sportsouce.profile.registrations.domain.StartOrderInfo
import com.markettwits.sportsouce.profile.registrations.domain.StartOrderMember
import com.markettwits.sportsouce.profile.registrations.domain.StartOrderPaymentStatus
import com.markettwits.sportsouce.profile.registrations.domain.StartOrderType
import com.markettwits.sportsouce.profile.registrations.presentation.detail.components.start.StartOrderTabRow
import com.markettwits.sportsouce.profile.registrations.presentation.detail.components.tabs.LocalOrderDetailTopPadding
import com.markettwits.sportsouce.profile.registrations.presentation.detail.components.tabs.OrderOverviewTab
import com.markettwits.sportsouce.profile.registrations.presentation.detail.screen.rememberStartOrderPagerState
import com.markettwits.sportsouce.profile.registrations.presentation.detail.store.StartOrderStore.StartPriceResult
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalComposeUiApi::class)
class StartOrderTabChromeTest {
    @Test
    fun lastRowClearsSystemButtonsAndKeepsInheritedScrollPadding() {
        for (inset in listOf(0, 48)) for (dark in listOf(false, true)) {
            ImageComposeScene(360, 500, density = Density(1f, 1.5f)) {
                SauceTheme(darkTheme = dark) {
                    CompositionLocalProvider(LocalScrollContentBottomPadding provides 12.dp) {
                        OrderDetailPage(systemBars = WindowInsets(bottom = inset)) {
                            Spacer(Modifier.height(660.dp))
                            Text("Последняя строка")
                        }
                    }
                }
            }.use { scene ->
                scene.settle()
                val scroll = scene.nodes().single { it.config.contains(SemanticsProperties.VerticalScrollAxisRange) }
                assertTrue(scroll.config[SemanticsActions.ScrollBy].action!!.invoke(0f, 2000f))
                scene.settle()
                val row = scene.nodes().single { it.config.contains(SemanticsProperties.Text) }
                assertEquals(500f - inset - 12f - SauceSpacing.large.value, row.boundsInRoot.bottom, 1f)
            }
        }
    }

    @Test
    fun orderDetailHeaderStaysCompactWithFloatingTabsOverScrollableContent() {
        for (dark in listOf(false, true)) {
            ImageComposeScene(width = 390, height = 800) {
                SauceTheme(darkTheme = dark) {
                    val order = StartOrderInfo(
                        id = 52803,
                        startId = 1,
                        name = "Ретро кросс 2020",
                        image = "",
                        dateStartPreview = "9 августа — 31 декабря 2026",
                        dateStartCloud = "2026-08-09T10:00:00Z",
                        promo = "",
                        payment = StartOrderPaymentStatus.Success(),
                        members = listOf(StartOrderMember("Даниил", "Кулаков", "", "Общая", "4 км", "", "", emptyList())),
                        orderType = StartOrderType.Default,
                        startTitle = "Ретро кросс 2020",
                        cost = "1020",
                    )
                    val pagerState = rememberStartOrderPagerState(order)
                    SauceScaffold(
                        topBar = { TopBarWithClip(title = "Регистрация № 52803", goBack = {}) },
                    ) { padding ->
                        CompositionLocalProvider(
                            LocalScrollContentBottomPadding provides padding.calculateBottomPadding(),
                        ) {
                            SauceFloatingTabsBox(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(SauceTheme.colors.background),
                                topBarPadding = padding.calculateTopPadding(),
                                tabs = {
                                    StartOrderTabRow(
                                        pagerState = pagerState,
                                        orderInfo = order,
                                        priceResult = StartPriceResult.Loading,
                                    )
                                },
                            ) { topContentPadding ->
                                AdaptivePane {
                                    CompositionLocalProvider(LocalOrderDetailTopPadding provides topContentPadding) {
                                        HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize()) {
                                            OrderOverviewTab(
                                                order = order,
                                                price = StartPriceResult.Loading,
                                                options = null,
                                                onOpenStart = {},
                                                onPay = {},
                                                onUpdatePrice = {},
                                                onHelp = {},
                                                onChangeDistance = {},
                                                onManageOptions = {},
                                                onRefund = {},
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }.use { scene ->
                scene.settle()
                val title = scene.nodes().single {
                    it.config.getOrNull(SemanticsProperties.Text)?.any { t -> t.text == "Регистрация № 52803" } == true
                }.boundsInRoot
                val tabs = scene.nodes().filter { it.config.getOrNull(SemanticsProperties.Role) == Role.Tab }
                    .map { it.boundsInRoot }
                val firstTitle = scene.nodes().first {
                    it.config.getOrNull(SemanticsProperties.Text)?.any { t -> t.text == "Ретро кросс 2020" } == true
                }.boundsInRoot
                assertEquals(4, tabs.size)
                assertTrue(tabs.minOf { it.top } >= title.bottom)
                assertTrue(firstTitle.top >= tabs.maxOf { it.bottom }, "Initial detail card must clear floating tabs")
                assertEquals(1, tabs.map { it.top }.distinct().size)

                val verticalScroll = scene.nodes().filter { it.config.contains(SemanticsActions.ScrollBy) }
                    .maxBy { it.boundsInRoot.width * it.boundsInRoot.height }
                assertTrue(verticalScroll.config[SemanticsActions.ScrollBy].action!!.invoke(0f, 220f))
                scene.settle()
                assertEquals(
                    tabs,
                    scene.nodes().filter { it.config.getOrNull(SemanticsProperties.Role) == Role.Tab }.map { it.boundsInRoot },
                )
                scene.save("order-detail-scrolled-${if (dark) "dark" else "light"}")
            }
        }
    }

    private var time = System.nanoTime()
    private fun ImageComposeScene.settle() {
        repeat(16) {
            time += 50_000_000L
            render(time).close()
        }
    }

    private fun ImageComposeScene.nodes(): List<SemanticsNode> {
        fun walk(node: SemanticsNode): List<SemanticsNode> = listOf(node) + node.children.flatMap(::walk)
        return semanticsOwners.flatMap { walk(it.unmergedRootSemanticsNode) }
    }

    private fun ImageComposeScene.save(name: String) {
        time += 50_000_000L
        render(time).use { image ->
            image.encodeToData()!!.use { data ->
                File("build/design-system/$name.png").apply {
                    parentFile.mkdirs()
                    writeBytes(data.bytes)
                }
            }
        }
    }
}
