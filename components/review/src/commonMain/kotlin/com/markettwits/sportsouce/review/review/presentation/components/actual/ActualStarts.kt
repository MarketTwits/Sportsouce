package com.markettwits.sportsouce.review.review.presentation.components.actual

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.markettwits.sportsouce.starts.common.domain.StartsListItem
import com.markettwits.sportsouce.starts.common.presentation.StartCardV3

internal val actualGap = 12.dp

internal fun actualColumns(available: Dp): Int =
    ((available + actualGap) / (320.dp + actualGap)).toInt().coerceIn(1, 3)

// Virtualise rows, not just the section. A phone can have twelve full-width cards.
internal fun LazyListScope.actualStarts(
    rows: List<List<StartsListItem>>,
    cardWidth: Dp,
    onClick: (StartsListItem) -> Unit,
) {
    item(key = "actual", contentType = "actualTitle") {
        Column {
            HorizontalDivider(Modifier.padding(10.dp))
            Text(
                modifier = Modifier.testTag("review_actual").padding(horizontal = 10.dp),
                text = "Актуальное",
                color = MaterialTheme.colorScheme.tertiary,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = MaterialTheme.typography.headlineSmall.fontWeight),
                fontSize = 18.sp,
            )
        }
    }
    itemsIndexed(rows, key = { _, row -> "start-${row.first().id}" }, contentType = { _, _ -> "actualRow" }) { index, row ->
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 10.dp)
                .padding(top = 8.dp, bottom = if (index == rows.lastIndex) 8.dp else 0.dp),
            horizontalArrangement = Arrangement.spacedBy(actualGap),
        ) {
            row.forEach { item ->
                key(item.id) {
                    StartCardV3(
                        modifier = Modifier.width(cardWidth),
                        start = item,
                        posterList = "actual",
                        onItemClick = { onClick(it) },
                    )
                }
            }
        }
    }
}
