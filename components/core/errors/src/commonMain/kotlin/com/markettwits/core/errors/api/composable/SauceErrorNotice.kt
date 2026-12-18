package com.markettwits.core.errors.api.composable

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import com.markettwits.core.errors.api.throwable.SauceError
import com.markettwits.core.errors.api.throwable.mapToString
import com.markettwits.core_ui.items.components.buttons.SauceButtonVariant
import com.markettwits.core_ui.items.components.list.SauceEmptyIllustration
import com.markettwits.core_ui.items.components.list.SauceEmptyState
import com.markettwits.core_ui.items.components.list.SauceStateAction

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
    retryEnabled: Boolean = true,
) {
    SauceErrorMessage(
        modifier = modifier,
        title = title ?: defaultErrorTitle(),
        description = description ?: when (this) {
            is SauceError.Connection -> "Проверьте подключение к интернету."
            is SauceError.JsonConverter -> "Попробуйте повторить запрос позже."
            is SauceError.General -> userMessage?.takeIf { it.isNotBlank() }
                ?: if (showSupportAction) "Попробуйте ещё раз. Если ошибка повторится, сообщите нам." else mapToString()
            is SauceError.NotFound, is SauceError.Empty -> if (title == null) null else mapToString()
            is SauceError.WrongRequest -> mapToString()
        },
        illustration = when (this) {
            is SauceError.Connection -> SauceEmptyIllustration.Offline
            is SauceError.Empty -> SauceEmptyIllustration.Search
            is SauceError.NotFound -> SauceEmptyIllustration.Missing
            is SauceError.WrongRequest -> SauceEmptyIllustration.RequestError
            is SauceError.JsonConverter -> SauceEmptyIllustration.RequestError
            is SauceError.General -> SauceEmptyIllustration.ServiceError
        },
        retryLabel = retryLabel,
        onClickRetry = onClickRetry,
        retryVariant = retryVariant,
        retryEnabled = retryEnabled,
        showSupportAction = showSupportAction,
        compact = compact,
    )
}

/** For screens whose state already contains a user-facing error message. */
@Composable
fun SauceErrorMessage(
    title: String,
    modifier: Modifier = Modifier,
    description: String? = null,
    illustration: SauceEmptyIllustration = SauceEmptyIllustration.ServiceError,
    compact: Boolean = true,
    showSupportAction: Boolean = false,
    retryLabel: String = "Повторить",
    retryVariant: SauceButtonVariant = SauceButtonVariant.Outlined,
    retryEnabled: Boolean = true,
    onClickRetry: (() -> Unit)? = null,
) {
    val uriHandler = LocalUriHandler.current
    SauceEmptyState(
        modifier = modifier.semantics { liveRegion = LiveRegionMode.Polite },
        title = title,
        description = description?.trim()?.takeUnless { it.trimEnd('.').equals(title.trim().trimEnd('.'), ignoreCase = true) },
        illustration = illustration,
        compact = compact,
        primaryAction = onClickRetry?.let {
            SauceStateAction(retryLabel, it, retryVariant, enabled = retryEnabled)
        },
        secondaryAction = if (showSupportAction) {
            SauceStateAction(
                label = "Сообщить об ошибке",
                onClick = { uriHandler.openUri("https://t.me/sportsoyuznsk") },
                variant = SauceButtonVariant.Text,
            )
        } else null,
    )
}

private fun SauceError.defaultErrorTitle(): String = when (this) {
    is SauceError.Empty -> "Ничего не найдено"
    is SauceError.NotFound -> "Данные не найдены"
    is SauceError.JsonConverter -> "Не удалось обработать данные"
    is SauceError.WrongRequest -> "Не удалось выполнить запрос"
    else -> "Не удалось загрузить данные"
}
