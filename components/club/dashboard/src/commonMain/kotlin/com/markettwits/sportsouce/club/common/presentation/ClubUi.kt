package com.markettwits.sportsouce.club.common.presentation

import androidx.compose.runtime.Composable
import com.markettwits.core.errors.api.composable.SauceErrorMessage
import com.markettwits.core_ui.items.components.list.SauceEmptyIllustration
import com.markettwits.core_ui.items.components.list.SauceEmptyState

@Composable
internal fun ClubNotice(
    title: String,
    description: String,
    retry: (() -> Unit)? = null,
    illustration: SauceEmptyIllustration = SauceEmptyIllustration.Trail,
) {
    if (retry != null) {
        SauceErrorMessage(
            title = title,
            description = description,
            retryLabel = "Повторить попытку",
            onClickRetry = retry,
        )
        return
    }
    SauceEmptyState(
        title = title,
        description = description,
        illustration = illustration,
        compact = true,
    )
}
