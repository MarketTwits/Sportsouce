package com.markettwits.core.errors.impl.components

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.markettwits.core.errors.api.composable.SauceErrorNotice
import com.markettwits.core.errors.api.throwable.SauceError
import com.markettwits.core_ui.items.components.buttons.SauceButtonVariant

@Composable
internal fun SauceThrowableContent(
    modifier: Modifier = Modifier,
    sauceError: SauceError,
    onClickRetry: (() -> Unit)? = null,
) {
    sauceError.SauceErrorNotice(
        modifier = modifier.padding(horizontal = 16.dp),
        onClickRetry = onClickRetry,
        showSupportAction = true,
        retryVariant = SauceButtonVariant.Primary,
    )
}
