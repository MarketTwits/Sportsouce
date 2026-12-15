package com.markettwits.core.errors.api.composable

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.markettwits.core.errors.api.throwable.SauceError

@Composable
fun SauceError.SauceErrorSimpleContent(
    modifier: Modifier = Modifier,
    onClickRetry: (() -> Unit)? = null,
) {
    SauceErrorNotice(
        modifier = modifier,
        compact = true,
        onClickRetry = onClickRetry,
    )
}
