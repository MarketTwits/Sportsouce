package com.markettwits.sportsouce.auth.flow.internal.common

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.unit.Dp
import com.markettwits.core_ui.items.components.navigation.sauceVerticalScroll
import com.markettwits.core_ui.items.components.snackbar.SauceSnackbarHost
import com.markettwits.core_ui.items.components.topbar.SauceScaffold
import com.markettwits.core_ui.items.components.topbar.TopBarBase
import com.markettwits.core_ui.items.theme.SauceSizes
import com.markettwits.core_ui.items.theme.SauceSpacing
import com.markettwits.core_ui.items.theme.SauceTheme

@Composable
internal fun AuthScaffold(
    title: String,
    snackbar: SnackbarHostState,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    page: Any = Unit,
    verticalPadding: Dp = SauceSpacing.large,
    action: (@Composable () -> Unit)? = null,
    footer: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val focus = LocalFocusManager.current
    SauceScaffold(
        modifier = modifier.fillMaxSize().imePadding(),
        containerColor = SauceTheme.colors.background,
        topBar = { TopBarBase(title = title) { focus.clearFocus(); onBack() } },
        snackbarHost = { SauceSnackbarHost(snackbar) },
        bottomBar = {
            if (action != null || footer != null) {
                Column(
                    Modifier.fillMaxWidth().navigationBarsPadding(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    if (action != null) {
                        Box(
                            Modifier.widthIn(max = SauceSizes.authFormMaxWidth)
                                .padding(horizontal = SauceSpacing.extraLarge, vertical = SauceSpacing.small),
                        ) { action() }
                    }
                    footer?.invoke()
                }
            }
        },
    ) { insets ->
        val scroll = key(page) { rememberScrollState() }
        Box(Modifier.fillMaxSize().padding(insets).consumeWindowInsets(insets), contentAlignment = Alignment.TopCenter) {
            Column(
                modifier = Modifier.widthIn(max = SauceSizes.authFormMaxWidth)
                    .fillMaxSize().sauceVerticalScroll(scroll)
                    .padding(horizontal = SauceSpacing.extraLarge, vertical = verticalPadding),
                horizontalAlignment = Alignment.CenterHorizontally,
                content = content,
            )
        }
    }
}
