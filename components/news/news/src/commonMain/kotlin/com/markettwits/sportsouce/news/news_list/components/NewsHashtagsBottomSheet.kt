package com.markettwits.sportsouce.news.news_list.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import com.markettwits.core_ui.items.components.navigation.sauceVerticalScroll as verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import com.markettwits.core.errors.api.composable.SauceErrorNotice
import com.markettwits.core.errors.api.composable.rememberSauceError
import com.markettwits.core_ui.items.components.checkbox.FilterChipBase
import com.markettwits.core_ui.items.components.filter.SauceFilterSheet
import com.markettwits.core_ui.items.components.list.SauceListStateCard
import com.markettwits.core_ui.items.components.list.SauceStateAction
import com.markettwits.core_ui.items.components.progress.SauceSkeletonGroup
import com.markettwits.core_ui.items.components.textField.OutlinedTextFieldBase
import com.markettwits.core_ui.items.theme.SauceSpacing
import com.markettwits.sportsouce.news.common.model.NewsHashtag

@Composable
fun NewsHashtagsBottomSheet(
    hashtags: LazyPagingItems<NewsHashtag>,
    selectedHashtagId: Int?,
    onDismiss: () -> Unit,
    onToggleHashtag: (NewsHashtag) -> Unit,
    onClearAll: () -> Unit,
) {
    var searchQuery by rememberSaveable { mutableStateOf("") }
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val dismissSheet = {
        keyboardController?.hide()
        focusManager.clearFocus(force = true)
        onDismiss()
    }
    val normalizedQuery = searchQuery.trim()
    val loadedHashtags = hashtags.itemSnapshotList.items
    val shimmerChipWidths = remember {
        listOf(94.dp, 118.dp, 132.dp, 104.dp, 146.dp, 88.dp, 124.dp, 110.dp)
    }
    val visibleHashtags = remember(loadedHashtags, normalizedQuery) {
        if (normalizedQuery.isBlank()) {
            loadedHashtags
        } else {
            loadedHashtags.filter { it.name.contains(normalizedQuery, ignoreCase = true) }
        }
    }

    SauceFilterSheet(
        onDismissRequest = dismissSheet,
        title = "Хештеги",
        onReset = onClearAll,
        resetEnabled = selectedHashtagId != null,
    ) {
        OutlinedTextFieldBase(
            modifier = Modifier.fillMaxWidth(),
            label = "Поиск хештега",
            leadingIcon = {
                Icon(
                    imageVector = Icons.Filled.Search,
                    contentDescription = null,
                )
            },
            value = searchQuery,
            onValueChange = { searchQuery = it },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            onKeyboardAction = {
                keyboardController?.hide()
                focusManager.clearFocus(force = true)
            },
        )

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 420.dp),
        ) {
            val scrollState = rememberScrollState()
            LaunchedEffect(scrollState.value, scrollState.maxValue, hashtags.itemCount, normalizedQuery) {
                if (
                    normalizedQuery.isBlank() &&
                    hashtags.itemCount > 0 &&
                    scrollState.maxValue > 0 &&
                    scrollState.value >= scrollState.maxValue - 120
                ) {
                    hashtags[hashtags.itemCount - 1]
                }
            }

            when (val refreshState = hashtags.loadState.refresh) {
                is LoadState.Error -> {
                    refreshState.error.rememberSauceError().SauceErrorNotice(
                        title = "Не удалось загрузить хештеги",
                        onClickRetry = { hashtags.refresh() },
                        compact = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = SauceSpacing.small),
                    )
                }

                is LoadState.Loading -> {
                    SauceSkeletonGroup(
                        modifier = Modifier.fillMaxWidth(),
                        contentDescription = "Загрузка хештегов",
                    ) {
                        FlowRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = SauceSpacing.small),
                            horizontalArrangement = Arrangement.spacedBy(SauceSpacing.small),
                            verticalArrangement = Arrangement.spacedBy(SauceSpacing.small),
                        ) {
                            repeat(12) { index ->
                                NewsHashtagShimmerItem(
                                    modifier = Modifier.width(shimmerChipWidths[index % shimmerChipWidths.size]),
                                )
                            }
                        }
                    }
                }

                else -> {
                    if (hashtags.itemCount == 0) {
                        SauceListStateCard(
                            title = "Хештеги не найдены",
                            description = "Попробуйте обновить список немного позже.",
                            icon = Icons.Default.Tag,
                            primaryAction = SauceStateAction(
                                label = "Повторить",
                                onClick = { hashtags.refresh() },
                            ),
                            compact = true,
                        )
                    } else if (visibleHashtags.isEmpty()) {
                        SauceListStateCard(
                            title = "По запросу ничего не найдено",
                            description = "Измените поисковый запрос или очистите строку поиска.",
                            icon = Icons.Default.Search,
                            primaryAction = SauceStateAction(
                                label = "Очистить поиск",
                                onClick = { searchQuery = "" },
                            ),
                            compact = true,
                        )
                    } else {
                        FlowRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .verticalScroll(scrollState)
                                .padding(vertical = SauceSpacing.small),
                            horizontalArrangement = Arrangement.spacedBy(SauceSpacing.small),
                            verticalArrangement = Arrangement.spacedBy(SauceSpacing.small),
                        ) {
                            visibleHashtags.forEach { hashtag ->
                                FilterChipBase(
                                    selected = selectedHashtagId == hashtag.id,
                                    onClick = {
                                        keyboardController?.hide()
                                        focusManager.clearFocus(force = true)
                                        onToggleHashtag(hashtag)
                                        dismissSheet()
                                    },
                                    label = hashtag.name,
                                )
                            }
                            if (hashtags.loadState.append is LoadState.Loading && normalizedQuery.isBlank()) {
                                SauceSkeletonGroup(
                                    modifier = Modifier.fillMaxWidth(),
                                    contentDescription = "Загрузка дополнительных хештегов",
                                ) {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(SauceSpacing.small),
                                        verticalArrangement = Arrangement.spacedBy(SauceSpacing.small),
                                    ) {
                                        repeat(4) { index ->
                                            NewsHashtagShimmerItem(
                                                modifier = Modifier.width(shimmerChipWidths[index % shimmerChipWidths.size]),
                                            )
                                        }
                                    }
                                }
                            }
                            val appendState = hashtags.loadState.append
                            if (appendState is LoadState.Error && normalizedQuery.isBlank()) {
                                appendState.error.rememberSauceError().SauceErrorNotice(
                                    title = "Ошибка загрузки хештегов",
                                    onClickRetry = { hashtags.retry() },
                                    compact = true,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
