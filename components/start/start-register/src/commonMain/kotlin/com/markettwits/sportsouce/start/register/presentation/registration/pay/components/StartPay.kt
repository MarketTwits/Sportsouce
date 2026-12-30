package com.markettwits.sportsouce.start.register.presentation.registration.pay.components

import com.markettwits.sportsouce.start.register.presentation.registration.pay.store.StartPayStore
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import com.markettwits.core_ui.items.components.progress.CircularProgressIndicatorBase
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.window.Dialog
import com.arkivanov.decompose.extensions.compose.subscribeAsState
import com.markettwits.sportsouce.start.register.presentation.promo.components.RegistrationPromoScreen
import com.markettwits.sportsouce.start.register.presentation.registration.pay.component.StartPayComponent
import com.markettwits.sportsouce.start.register.presentation.registration.pay.components.price.ButtonContent
import com.markettwits.sportsouce.start.register.presentation.registration.pay.components.price.PendingPaymentContent
import com.markettwits.sportsouce.start.register.presentation.registration.pay.components.price.StartRegistrationPriceContent


@Composable
internal fun StartPay(
    modifier: Modifier,
    component: StartPayComponent
) {

    val state by component.newState.collectAsState()

    val childSlot by component.childSlot.subscribeAsState()


    childSlot.child?.instance?.also {
        when (it) {
            is StartPayComponent.Child.StartRegistrationPromo ->
                RegistrationPromoScreen(component = it.component)
        }
    }

    if (state.isLoading){
        Dialog(onDismissRequest = {}){
            Box(modifier = Modifier.fillMaxSize()){
                CircularProgressIndicatorBase(
                    modifier = Modifier.align(Alignment.Center),
                )
            }
        }
    }


    Column(modifier = modifier) {
        if (state.stage == StartPayStore.Stage.PaymentPending) {
            PendingPaymentContent(
                loading = state.isLoading,
                retry = { component.onClickRegistry(true) },
                finish = { component.onClickRegistry(false) },
            )
            return@Column
        }
        StartRegistrationPriceContent(
            priceResponse = state.state.price,
            distances = state.state.distances,
            isLoading = state.isLoading,
            onClickPromo = component::onClickPromo
        )
        state.state.ButtonContent(
            loading = state.isLoading,
            onClickGoBack = component::onClickGoBack,
            onClickPay = {
                component.onClickRegistry(true)
            },
            onClickSave = {
                component.onClickRegistry(false)
            }
        )
    }
}
