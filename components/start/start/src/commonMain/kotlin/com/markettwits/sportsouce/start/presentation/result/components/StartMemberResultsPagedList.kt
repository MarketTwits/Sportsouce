package com.markettwits.sportsouce.start.presentation.result.components

import androidx.compose.ui.Alignment
import com.markettwits.core_ui.items.components.buttons.SauceButton
import com.markettwits.core_ui.items.components.buttons.SauceButtonVariant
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
    protocol: Map<Int, MemberResult> = emptyMap(),
    mine: Set<Int> = emptySet(),
    selected: Int? = null,
    onFind: (() -> Unit)? = null,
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
                FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                    itemVerticalAlignment = Alignment.CenterVertically) {
                    Text("Результаты · $totalCount", style = MaterialTheme.typography.titleSmall, color = SauceTheme.colors.textSecondary)
                    if (onFind != null) SauceButton("Найти себя", onFind, variant = SauceButtonVariant.Text, fillWidth = false)
                }
            }
        }

        items(count = items.itemCount) { index ->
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
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateItem(fadeInSpec = SauceMotion.feedback(), placementSpec = SauceMotion.resize(), fadeOutSpec = SauceMotion.exit())
                )
            }
        }



    }
}
