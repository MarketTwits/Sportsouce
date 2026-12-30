package com.markettwits.sportsouce.start.register.presentation.registration.pay.store

import com.markettwits.openOrderLink
import com.arkivanov.mvikotlin.extensions.coroutines.CoroutineExecutor
import com.markettwits.IntentAction
import com.markettwits.core.errors.api.throwable.mapToSauceError
import com.markettwits.core.errors.api.throwable.mapToString
import com.markettwits.core_ui.items.event.EventContent
import com.markettwits.crashlitics.api.logging.ExceptionLoggingTracker
import com.markettwits.crashlitics.api.logging.errorShaker
import com.markettwits.crashlitics.api.tracker.ExceptionTracker
import com.markettwits.sportsouce.start.register.domain.StartRegType
import com.markettwits.sportsouce.start.register.presentation.registration.common.domain.StartRegistrationRepository
import com.markettwits.sportsouce.start.register.presentation.registration.pay.store.StartPayStore.*
import com.markettwits.sportsouce.start.register.presentation.registration.registration.components.StartRegistrationStagePage
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch


abstract class StartPayExecutorHandler(
    private val repository: StartRegistrationRepository,
    private val intentAction: IntentAction,
    override val exceptionTracker: ExceptionTracker,
) : CoroutineExecutor<Intent, Unit, State, Message, Label>(), ExceptionLoggingTracker {

    override val tag: String = "StartPayExecutor"

    fun obtainPromoSuccess(
        promo: String,
    ) {
        dispatch(Message.UpdatePromoSuccess(promo))
        publish(Label.SendEvent(EventContent(true, PROMO_APPLY_SUCCESS)))
    }

    private var createdRegistrationUrl: String? = null

    protected fun finishRegistration() {
        createdRegistrationUrl = null
        dispatch(Message.RegistrationCreated(Stage.Finished))
        publish(Label.GoSuccess)
    }

    protected fun retryPayment() {
        val link = createdRegistrationUrl ?: return
        dispatch(Message.UpdatePriceLoadingStarted)
        scope.launch(start = CoroutineStart.UNDISPATCHED) { openRegistration(link) }
    }

    private suspend fun openRegistration(url: String) {
        val opened = intentAction.openOrderLink(url)
        currentCoroutineContext().ensureActive()
        if (opened) {
            finishRegistration()
        } else {
            // Keep the link out of state diagnostics and allow only an explicit retry.
            createdRegistrationUrl = url
            dispatch(Message.RegistrationCreated(Stage.PaymentPending))
        }
    }

    protected fun obtainStartRegistrationResult(
        statePage: StartRegistrationStagePage.Pay,
        isPayOnline: Boolean,
    ) {
        dispatch(Message.UpdatePriceLoadingStarted)
        scope.launch(start = CoroutineStart.UNDISPATCHED) {
            repository.registerOnStart(
                comboId = statePage.startInfo.comboId,
                startId = statePage.startInfo.startId,
                promo = statePage.startInfo.promo,
                registrationWithoutPayment = !isPayOnline,
                distances = statePage.distances,
                regType = statePage.startInfo.regType
            ).fold(onSuccess = { result ->
                currentCoroutineContext().ensureActive()
                when {
                    !result.isSuccess || result.isError -> {
                        dispatch(Message.UpdatePriceLoadingFinished)
                        publish(Label.SendEvent(EventContent(false, "Сервер не подтвердил регистрацию.")))
                    }
                    isPayOnline && result.paymentUrl.isNotBlank() -> openRegistration(result.paymentUrl)
                    else -> {
                        val message = if (statePage.startInfo.regType is StartRegType.ReReg)
                            RE_REGISTRATION_SUCCESS_MESSAGE else REGISTRATION_SUCCESS_MESSAGE
                        publish(Label.SendEvent(EventContent(true, message)))
                        finishRegistration()
                    }
                }
            }, onFailure = {
                val error = it.mapToSauceError { reportable ->
                    errorShaker(reportable) { "Failed when try create registration on ${statePage.startInfo.startId} " }
                }
                publish(Label.SendEvent(EventContent(false, error.mapToString())))
                dispatch(Message.UpdatePriceLoadingFinished)
            })
        }

    }

    fun obtainStartPriceResult(
        startRegistrationStage: StartRegistrationStagePage.Pay,
    ) {
        dispatch(Message.UpdatePriceLoadingStarted)
        scope.launch {
            repository.getStartPrice(
                comboId = startRegistrationStage.startInfo.comboId,
                startId = startRegistrationStage.startInfo.startId,
                promo = startRegistrationStage.startInfo.promo,
                distances = startRegistrationStage.distances,
                regType = startRegistrationStage.startInfo.regType
            ).fold(onSuccess = {
                dispatch(Message.UpdatePrice(it))
                dispatch(Message.UpdatePriceLoadingFinished)
            }) {
                val error = it.mapToSauceError { reportable ->
                    errorShaker(reportable) { "Failed to get registration price for start ${startRegistrationStage.startInfo.startId}" }
                }
                publish(Label.SendEvent(EventContent(false, error.mapToString())))
                dispatch(Message.UpdatePriceLoadingFinished)
                publish(Label.GoBack)
            }
        }
    }


    private companion object {
        const val REGISTRATION_SUCCESS_MESSAGE = "Вы успешно зарегистрировались на старт"
        const val RE_REGISTRATION_SUCCESS_MESSAGE = "Вы обновили регистрацию на старт"
        const val PROMO_APPLY_SUCCESS = "Промокод успешно применен"
    }

}
