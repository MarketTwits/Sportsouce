package com.markettwits.sportsouce.start.presentation.membres.components

import androidx.paging.compose.itemContentType
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.paging.compose.LazyPagingItems
import com.markettwits.core_ui.items.components.navigation.SauceLazyColumn
import com.markettwits.core_ui.items.components.navigation.excludeReservedBottomInset
import com.markettwits.core_ui.items.components.status.SauceAnimatedCount
import com.markettwits.core_ui.items.theme.SauceSpacing
import com.markettwits.core_ui.items.theme.SauceTheme
import com.markettwits.sportsouce.start.presentation.membres.models.StartMembersUi

@Composable
internal fun StartMembersPagedList(
    modifier: Modifier = Modifier,
    state: LazyListState,
    totalCount: Int,
    countState: MutableTransitionState<Int>,
    items: LazyPagingItems<StartMembersUi>,
    itemContent: @Composable (StartMembersUi) -> Unit,
) {
    SauceLazyColumn(
        state = state,
        scrollToTop = true,
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(SauceSpacing.small),
        contentPadding = PaddingValues(
            start = SauceSpacing.large,
            end = SauceSpacing.large,
            top = SauceSpacing.small,
            bottom = WindowInsets.navigationBars.excludeReservedBottomInset().asPaddingValues().calculateBottomPadding() + SauceSpacing.large,
        ),
    ) {
        if (totalCount > 0) {
            item(key = "count", contentType = "count") {
                SauceAnimatedCount(
                    modifier = Modifier.fillMaxWidth().padding(vertical = SauceSpacing.small),
                    count = totalCount,
                    state = countState,
                    prefix = "Участников: ",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SauceTheme.colors.textSecondary,
                )
            }
        }
        items(
            count = items.itemCount,
            key = { index -> index },
            contentType = items.itemContentType { it::class },
        ) { index ->
            val item = items[index]
            if (item != null) {
                itemContent(item)
            }
        }
    }
}
