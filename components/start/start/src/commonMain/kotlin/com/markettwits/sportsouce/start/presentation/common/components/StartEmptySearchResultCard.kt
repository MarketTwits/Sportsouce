package com.markettwits.sportsouce.start.presentation.common.components

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.markettwits.core_ui.items.components.list.SauceEmptyIllustration
import com.markettwits.core_ui.items.components.list.SauceEmptyState
import com.markettwits.core_ui.items.components.navigation.sauceVerticalScroll

@Composable
fun StartEmptySearchResultCard(
    modifier: Modifier = Modifier,
    title: String,
    message: String,
) {
    SauceEmptyState(
        modifier = modifier.fillMaxSize().sauceVerticalScroll(rememberScrollState()),
        title = title,
        description = message,
        illustration = SauceEmptyIllustration.Search,
    )
}
