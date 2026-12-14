package com.markettwits.sportsouce.start.presentation.result.components

import com.markettwits.core_ui.items.theme.SauceMotion
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import com.markettwits.core_ui.items.components.navigation.excludeReservedBottomInset
import com.markettwits.core_ui.items.components.navigation.SauceLazyColumn as LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.markettwits.core_ui.items.theme.SauceTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.paging.compose.LazyPagingItems
import com.markettwits.sportsouce.start.presentation.result.model.MemberResult

@Composable
internal fun StartMemberResultsPagedList(
    modifier: Modifier = Modifier,
    totalCount: Int,
    items: LazyPagingItems<MemberResult>,
    onClickMemberResult: (MemberResult) -> Unit,
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(SauceTheme.colors.background),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 8.dp,
            bottom = WindowInsets.navigationBars.excludeReservedBottomInset().asPaddingValues().calculateBottomPadding() + 16.dp
        ),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (totalCount > 0) {
            item {
                Text(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    text = "Всего $totalCount результатов",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SauceTheme.colors.textSecondary,
                )
            }
        }

        items(count = items.itemCount) { index ->
            val item = items[index]
            if (item != null) {
                ResultCard(
                    result = item,
                    onClickMemberResult = onClickMemberResult,
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateItem(fadeInSpec = SauceMotion.feedback(), placementSpec = SauceMotion.resize(), fadeOutSpec = SauceMotion.exit())
                )
            }
        }



    }
}
