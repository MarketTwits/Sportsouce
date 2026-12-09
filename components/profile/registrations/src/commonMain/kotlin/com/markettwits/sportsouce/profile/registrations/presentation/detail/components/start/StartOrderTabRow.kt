package com.markettwits.sportsouce.profile.registrations.presentation.detail.components.start

import androidx.compose.foundation.pager.PagerState
import androidx.compose.runtime.Composable
import com.markettwits.core_ui.items.components.topbar.SauceTopBarSection
import com.markettwits.core_ui.items.components.selection.SaucePagerTabs
import com.markettwits.core_ui.items.theme.SauceTheme
import com.markettwits.sportsouce.profile.registrations.domain.StartOrderInfo
import com.markettwits.sportsouce.profile.registrations.presentation.detail.store.StartOrderStore

@Composable
internal fun StartOrderTabRow(
    pagerState: PagerState,
    orderInfo: StartOrderInfo,
    priceResult: StartOrderStore.StartPriceResult,
) {
    val labels = listOf("Старт", "Участники", "Оплата") + if (orderInfo.payment.isPaid && !orderInfo.isRefunded) listOf("Поделиться") else emptyList()
    SauceTopBarSection(floating = true) {
        SaucePagerTabs(
            labels = labels,
            pagerState = pagerState,
            trailingContent = { index ->
                if (index == 0 && priceResult is StartOrderStore.StartPriceResult.Success && !orderInfo.payment.isPaid && !orderInfo.isRefunded) {
                    PulsingIndicator(color = SauceTheme.colors.warning.content)
                } else if (index == 1 && orderInfo.members.any { it.results.isNotEmpty() }) {
                    PulsingIndicator(color = SauceTheme.colors.action)
                }
            },
        )
    }
}
