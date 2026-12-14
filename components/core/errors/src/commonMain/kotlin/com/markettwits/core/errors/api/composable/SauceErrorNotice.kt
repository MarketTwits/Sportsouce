package com.markettwits.core.errors.api.composable

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import com.markettwits.core.errors.api.throwable.SauceError
import com.markettwits.core.errors.api.throwable.mapToString
import com.markettwits.core.errors.impl.supcomponents.mapSauceErrorImage
import com.markettwits.core_ui.items.components.buttons.SauceButtonVariant
import com.markettwits.core_ui.items.components.list.SauceListStateCard
import com.markettwits.core_ui.items.components.list.SauceStateAction
import com.markettwits.core_ui.items.theme.SauceTheme

@Composable
fun SauceError.SauceErrorNotice(
    modifier: Modifier = Modifier,
    title: String? = null,
    description: String? = null,
    retryLabel: String = "Повторить",
    onClickRetry: (() -> Unit)? = null,
    showSupportAction: Boolean = false,
    compact: Boolean = false,
    retryVariant: SauceButtonVariant = if (compact) SauceButtonVariant.Outlined else SauceButtonVariant.Soft,
) {
    val uriHandler = LocalUriHandler.current
    val colors = SauceTheme.colors
    SauceListStateCard(
        title = title ?: defaultErrorTitle(),
        description = description ?: mapToString(),
        icon = mapSauceErrorImage(),
        iconTint = colors.textMuted,
        iconContainerColor = colors.surfaceSubtle,
        primaryAction = onClickRetry?.let {
            SauceStateAction(
                label = retryLabel,
                onClick = it,
                variant = retryVariant,
            )
        },
        secondaryAction = if (showSupportAction) {
            SauceStateAction(
                label = "Сообщить об ошибке",
                onClick = { uriHandler.openUri("https://t.me/sportsoyuznsk") },
                variant = SauceButtonVariant.Text,
            )
        } else {
            null
        },
        compact = compact,
        stackActions = showSupportAction,
        modifier = modifier,
    )
}

private fun SauceError.defaultErrorTitle(): String = when (this) {
    is SauceError.Empty, is SauceError.NotFound -> "Данные не найдены"
    is SauceError.WrongRequest -> "Не удалось выполнить запрос"
    else -> "Не удалось загрузить данные"
}
