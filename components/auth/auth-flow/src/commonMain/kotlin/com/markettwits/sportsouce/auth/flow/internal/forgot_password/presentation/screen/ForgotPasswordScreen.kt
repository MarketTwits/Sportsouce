package com.markettwits.sportsouce.auth.flow.internal.forgot_password.presentation.screen

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.*
import com.markettwits.core_ui.items.event.EventEffect
import com.markettwits.core_ui.items.extensions.showSauceSnackbar
import com.markettwits.sportsouce.auth.flow.internal.common.AuthScaffold
import com.markettwits.sportsouce.auth.flow.internal.forgot_password.presentation.component.ForgotPasswordComponent
import com.markettwits.sportsouce.auth.flow.internal.forgot_password.presentation.components.ForgotPasswordContent
import com.markettwits.sportsouce.auth.flow.internal.forgot_password.presentation.store.ForgotPasswordStore.Intent

@Composable
internal fun ForgotPasswordScreen(component: ForgotPasswordComponent) {
    val state by component.state.collectAsState()
    val snackbar = remember { SnackbarHostState() }
    EventEffect(event = state.event, onConsumed = { component.obtainEvent(Intent.OnConsumedEvent) }) {
        snackbar.showSauceSnackbar(it)
    }
    AuthScaffold(
        title = "Восстановление",
        snackbar = snackbar,
        page = state.sent,
        onBack = { component.obtainEvent(Intent.OnClickBack) },
    ) {
        ForgotPasswordContent(state, component::obtainEvent)
    }
}
