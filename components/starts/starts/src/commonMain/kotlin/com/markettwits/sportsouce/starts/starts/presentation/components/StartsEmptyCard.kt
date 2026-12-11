package com.markettwits.sportsouce.starts.starts.presentation.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EventBusy
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.markettwits.core_ui.items.components.list.SauceListStateCard
import com.markettwits.core_ui.items.components.list.SauceStateAction
import com.markettwits.core_ui.items.theme.SauceSpacing

@Composable
internal fun StartsEmptyCard(
    modifier: Modifier = Modifier,
    title: String,
    description: String,
    onRefresh: (() -> Unit)? = null,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(SauceSpacing.large),
        contentAlignment = Alignment.Center,
    ) {
        SauceListStateCard(
            title = title,
            description = description,
            icon = Icons.Default.EventBusy,
            primaryAction = onRefresh?.let {
                SauceStateAction(
                    label = "Обновить",
                    onClick = it,
                )
            },
        )
    }
}
