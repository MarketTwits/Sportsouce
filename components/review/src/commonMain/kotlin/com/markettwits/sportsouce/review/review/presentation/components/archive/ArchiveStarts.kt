package com.markettwits.sportsouce.review.review.presentation.components.archive

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.layout.onVisibilityChanged
import com.markettwits.core_ui.items.components.list.SauceActionRow
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.markettwits.sportsouce.starts.common.domain.StartsListItem


@Composable
fun ArchiveStarts(
    modifier: Modifier = Modifier, starts: List<StartsListItem>,
    nextOffset: Int? = null,
    failed: Boolean = false,
    loadPage: (Int) -> Unit = {},
    onClick: (StartsListItem) -> Unit,
) {
    val row = rememberLazyListState()
    var visible by remember { mutableStateOf(false) }
    val nearEnd by remember(row) {
        derivedStateOf {
            val layout = row.layoutInfo
            val last = layout.visibleItemsInfo.lastOrNull()?.index ?: -1
            last >= 0 && last >= layout.totalItemsCount - 4
        }
    }
    if (nextOffset != null) {
        LaunchedEffect(visible, nearEnd, nextOffset, failed) {
            if (visible && !failed && (nextOffset == 0 || nearEnd)) loadPage(nextOffset)
        }
    }
    val visibility = if (nextOffset == null) Modifier else
        Modifier.onVisibilityChanged(minFractionVisible = .01f) { visible = it }
    Column(modifier.fillMaxWidth().then(visibility)) {
        Text(
            modifier = Modifier.padding(horizontal = 10.dp),
            text = "Архив",
            color = MaterialTheme.colorScheme.tertiary,
            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = MaterialTheme.typography.headlineSmall.fontWeight),
            fontSize = 18.sp
        )
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val cardWidth = (maxWidth * 0.34f).coerceIn(136.dp, 176.dp)

            LazyRow(
                state = row,
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(starts, key = { it.id }) { item ->
                    StartCardSimple(
                        cardWidth = cardWidth,
                        start = item,
                        onItemClick = { onClick(item) }
                    )
                }
            }
        }
        if (failed && nextOffset != null) {
            SauceActionRow("Не удалось загрузить архив", { loadPage(nextOffset) },
                Modifier.padding(horizontal = 16.dp), subtitle = "Нажмите, чтобы повторить")
        }
    }
}
