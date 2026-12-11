package com.markettwits.sportsouce.start.search.search.presentation.components.inner

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import com.markettwits.core_ui.items.components.buttons.SauceButton
import com.markettwits.core_ui.items.components.buttons.SauceButtonVariant
import com.markettwits.core_ui.items.theme.SauceSpacing
import com.markettwits.core_ui.items.theme.SauceTheme
import com.markettwits.sportsouce.start.search.filter.presentation.component.StartFilterUi
import com.markettwits.sportsouce.start.search.filter.presentation.components.filterDateLabel

@Composable
internal fun SearchFilterContent(
    summary: String,
    onClickRemoveFilter: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth().padding(horizontal = SauceSpacing.large),
        horizontalArrangement = Arrangement.spacedBy(SauceSpacing.small),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = summary,
            modifier = Modifier.weight(1f),
            color = SauceTheme.colors.textSecondary,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        SauceButton(
            title = "Сбросить",
            onClick = onClickRemoveFilter,
            variant = SauceButtonVariant.Text,
            fillWidth = false,
        )
    }
}

internal fun StartFilterUi.selectedSummary(): String {
    val from = fromDate?.filterDateLabel()
    val to = toDate?.filterDateLabel()
    val period = when {
        from != null && to != null -> if (from == to) from else "$from – $to"
        from != null -> "С $from"
        to != null -> "По $to"
        else -> null
    }
    val sort = item(StartFilterUi.Key.Sort)
    return (listOfNotNull(period) + items.filterNot { it == sort }.flatMap { it.selected }).joinToString(" · ")
}
