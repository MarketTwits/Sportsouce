package com.markettwits.sportsouce.auth.flow.internal.common

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.markettwits.core_ui.items.components.navigation.LocalNavigationViewport
import com.markettwits.core_ui.items.components.navigation.bottomNavigationOverlap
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
    val header: @Composable () -> Unit = {
        TopBarBase(title = title) { focus.clearFocus(); onBack() }
    }
    val actions: @Composable () -> Unit = {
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
    }
    // The edge-to-edge tab host consumes the dock inset without shrinking its content.
    // Reserve that space here, then apply only the remaining IME inset.
    val dock = bottomNavigationOverlap()
    BoxWithConstraints(
        modifier.fillMaxSize().background(SauceTheme.colors.background).padding(bottom = dock).imePadding(),
    ) {
        // Reserve room for the label, editor and validation message above the keyboard.
        val scrollActions = maxHeight < 360.dp
        val scrollHeader = maxHeight < 220.dp
        CompositionLocalProvider(LocalNavigationViewport provides null) {
            SauceScaffold(
                containerColor = SauceTheme.colors.background,
                topBar = { if (!scrollHeader) header() },
                snackbarHost = { SauceSnackbarHost(snackbar) },
                bottomBar = { if (!scrollActions) actions() },
            ) { insets ->
                val scroll = key(page) { rememberScrollState() }
                Column(
                    Modifier.fillMaxSize().padding(insets).consumeWindowInsets(insets)
                        .sauceVerticalScroll(scroll, scrollUnderTopBar = false),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    if (scrollHeader) header()
                    Column(
                        Modifier.widthIn(max = SauceSizes.authFormMaxWidth).fillMaxWidth()
                            .padding(horizontal = SauceSpacing.extraLarge, vertical = verticalPadding),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        content = content,
                    )
                    if (scrollActions) actions()
                }
            }
        }
    }
}
