package com.markettwits.sportsouce.start.presentation.result.components

import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.paging.compose.LazyPagingItems
import com.markettwits.core_ui.items.components.buttons.SauceButton
import com.markettwits.core_ui.items.components.buttons.SauceButtonVariant
import com.markettwits.core_ui.items.components.navigation.SauceLazyColumn
import com.markettwits.core_ui.items.components.navigation.excludeReservedBottomInset
import com.markettwits.core_ui.items.components.status.SauceAnimatedCount
import com.markettwits.core_ui.items.theme.SauceSpacing
import com.markettwits.core_ui.items.theme.SauceTheme
import com.markettwits.sportsouce.start.presentation.result.model.MemberResult

@Composable
internal fun StartMemberResultsPagedList(
    modifier: Modifier = Modifier,
    state: LazyListState,
    totalCount: Int,
    countState: MutableTransitionState<Int>,
    items: LazyPagingItems<MemberResult>,
    protocol: Map<Int, MemberResult> = emptyMap(),
    mine: Set<Int> = emptySet(),
    selected: Int? = null,
    onFind: (() -> Unit)? = null,
    onClickMemberResult: (MemberResult) -> Unit,
) {
    SauceLazyColumn(
        state = state,
        scrollToTop = true,
        modifier = modifier
            .fillMaxSize()
            .background(SauceTheme.colors.background),
        contentPadding = PaddingValues(
            start = SauceSpacing.large,
            end = SauceSpacing.large,
            top = SauceSpacing.small,
            bottom = WindowInsets.navigationBars.excludeReservedBottomInset().asPaddingValues().calculateBottomPadding() + SauceSpacing.large
        ),
        verticalArrangement = Arrangement.spacedBy(SauceSpacing.small)
    ) {
        if (totalCount > 0) {
            item(key = "count", contentType = "count") {
                FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                    itemVerticalAlignment = Alignment.CenterVertically) {
                    SauceAnimatedCount(
                        count = totalCount, prefix = "Результаты · ", state = countState,
                        style = MaterialTheme.typography.titleSmall, color = SauceTheme.colors.textSecondary,
                    )
                    if (onFind != null) SauceButton("Найти себя", onFind, variant = SauceButtonVariant.Text, fillWidth = false)
                }
            }
        }

        items(count = items.itemCount, key = { index -> index }) { index ->
            val item = items[index]
            if (item != null) {
                ResultCard(
                    result = protocol[item.id]?.takeIf { it.result == item.result && it.bodyNumber == item.bodyNumber } ?: item,
                    highlight = when (item.id) {
                        in mine -> "Ваш результат"
                        selected -> "Выбрано"
                        else -> null
                    },
                    onClickMemberResult = onClickMemberResult,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}
