package com.markettwits.sportsouce.start.presentation.start.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.markettwits.core.errors.api.composable.SauceErrorNotice
import com.markettwits.core.errors.api.composable.rememberSauceError
import com.markettwits.core_ui.items.components.buttons.BackFloatingActionButton
import com.markettwits.core_ui.items.components.buttons.SauceButtonVariant
import com.markettwits.core_ui.items.components.navigation.sauceVerticalScroll
import com.markettwits.core_ui.items.screens.SauceLoadingScreen
import com.markettwits.core_ui.items.theme.SauceSizes
import com.markettwits.core_ui.items.theme.SauceSpacing
import com.markettwits.core_ui.items.theme.SauceTheme

/** Loaded details, initial loading and initial failure are mutually exclusive. */
@Composable
internal fun StartDetailsBody(
    hasData: Boolean,
    isLoading: Boolean,
    error: Throwable?,
    onClickRetry: () -> Unit,
    onClickBack: () -> Unit,
    content: @Composable () -> Unit,
) {
    Box(Modifier.fillMaxSize().background(SauceTheme.colors.background)) {
        when {
            hasData -> content()
            isLoading || error == null -> SauceLoadingScreen(onClickBack = onClickBack)
            else -> {
                error.rememberSauceError().SauceErrorNotice(
                    modifier = Modifier.fillMaxSize()
                        .statusBarsPadding()
                        .padding(top = SauceSizes.touchTarget + SauceSpacing.large)
                        .navigationBarsPadding()
                        .sauceVerticalScroll(rememberScrollState()),
                    title = "Не удалось загрузить старт",
                    retryVariant = SauceButtonVariant.Primary,
                    showSupportAction = true,
                    onClickRetry = onClickRetry,
                )
                BackFloatingActionButton(back = onClickBack)
            }
        }
    }
}

@Composable
internal fun StartDetailsLoadError(
    modifier: Modifier,
    error: Throwable,
    isPartialData: Boolean,
    onClickRetry: () -> Unit,
) {
    error.rememberSauceError().SauceErrorNotice(
        modifier = modifier,
        title = "Не удалось обновить данные",
        description = if (isPartialData) {
            "Показана краткая информация. Для загрузки остальных сведений попробуйте ещё раз."
        } else {
            "Показана ранее загруженная информация. Попробуйте обновить страницу ещё раз."
        },
        compact = true,
        retryVariant = SauceButtonVariant.Primary,
        showSupportAction = true,
        onClickRetry = onClickRetry,
    )
}
