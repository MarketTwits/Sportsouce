package com.markettwits.sportsouce.start.register

import com.arkivanov.mvikotlin.extensions.coroutines.labels
import com.arkivanov.mvikotlin.main.store.DefaultStoreFactory
import com.markettwits.IntentAction
import com.markettwits.crashlitics.api.tracker.EmptyExceptionTracker
import com.markettwits.sportsouce.start.cloud.model.start.fields.DistinctDistance
import com.markettwits.sportsouce.start.register.domain.StartRegType
import com.markettwits.sportsouce.start.register.presentation.registration.common.domain.StartRegistrationRepository
import com.markettwits.sportsouce.start.register.presentation.registration.common.domain.models.*
import com.markettwits.sportsouce.start.register.presentation.registration.pay.store.StartPayStore
import com.markettwits.sportsouce.start.register.presentation.registration.pay.store.StartPayStoreFactory
import com.markettwits.sportsouce.start.register.presentation.registration.registration.components.StartRegistrationStagePage
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.test.*
import kotlin.test.*

@OptIn(ExperimentalCoroutinesApi::class)
class RegistrationHandoffTest {
    @Test
    fun retryAfterRefusedHandoffReusesTheRegistration() = verifyHandoff(StartPayStore.Intent.OnClickRegistryWithPay)

    @Test
    fun finishAfterRefusalNeverReopensPayment() = verifyHandoff(StartPayStore.Intent.OnClickRegistryWithoutPay)

    @Test
    fun backAfterRefusalFinishesInsteadOfResubmitting() = verifyHandoff(StartPayStore.Intent.OnClickGoBack)

    @Test
    fun initialRequestWithoutPaymentIgnoresUnexpectedPaymentLink() =
        verifyHandoff(StartPayStore.Intent.OnClickRegistryWithoutPay, payOnline = false)

    private fun verifyHandoff(next: StartPayStore.Intent, payOnline: Boolean = true) = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val repository = Registration(payOnline)
        val links = PaymentLinks()
        val page = StartRegistrationStagePage.Pay(
            1, "Старт", "", price = repository.price, distances = emptyList(),
            startInfo = StartRegistrationInfo(42, "Старт", paymentType = "online",
                isPaymentDisabled = false, regType = StartRegType.Default),
        )
        val store = StartPayStoreFactory(DefaultStoreFactory(), repository, links, EmptyExceptionTracker()).create(page)
        try {
            val labels = mutableListOf<StartPayStore.Label>()
            store.labels.onEach { labels.add(it) }.launchIn(backgroundScope)
            runCurrent()
            val submit = if (payOnline) StartPayStore.Intent.OnClickRegistryWithPay else StartPayStore.Intent.OnClickRegistryWithoutPay
            store.accept(submit)
            store.accept(submit)
            assertTrue(store.state.isLoading)
            assertEquals(1, repository.created)
            val url = "https://example.invalid/pay/registration"
            repository.response.complete(StartRegistrationResult(true, false, url))
            runCurrent()
            if (payOnline) {
                assertEquals(StartPayStore.Stage.PaymentPending, store.state.stage)
                assertFalse(store.state.isLoading)
                assertEquals(listOf(url), links.opened)
                assertFalse(StartPayStore.Label.GoSuccess in labels)
                store.accept(StartPayStore.Intent.OnClickPromo)
                store.accept(StartPayStore.Intent.UpdatePromo("late"))
                runCurrent()
                assertFalse(labels.any { it is StartPayStore.Label.GoPromo })
                assertEquals(page.startInfo.promo, store.state.state.startInfo.promo)
                store.accept(next)
                runCurrent()
                val retry = next == StartPayStore.Intent.OnClickRegistryWithPay
                assertEquals(if (retry) listOf(url, url) else listOf(url), links.opened)
            } else {
                assertTrue(links.opened.isEmpty())
            }
            assertEquals(StartPayStore.Stage.Finished, store.state.stage)
            assertFalse(store.state.isLoading)
            store.accept(submit)
            store.accept(StartPayStore.Intent.OnClickGoBack)
            runCurrent()
            assertEquals(1, repository.created)
            assertEquals(1, labels.count { it == StartPayStore.Label.GoSuccess })
        } finally {
            store.dispose()
            Dispatchers.resetMain()
        }
    }

    private class Registration(private val payOnline: Boolean) : StartRegistrationRepository {
        var created = 0
        val response = CompletableDeferred<StartRegistrationResult>()
        val price = StartRegistrationPriceResult.Value(0, 100, 100)
        override suspend fun registerOnStart(
            comboId: Int?, startId: Int, promo: String, registrationWithoutPayment: Boolean,
            distances: List<StartRegistrationDistance>, regType: StartRegType,
        ): Result<StartRegistrationResult> {
            created++
            assertEquals(!payOnline, registrationWithoutPayment)
            return Result.success(response.await())
        }
        override suspend fun getStartPrice(
            comboId: Int?, startId: Int, promo: String, distances: List<StartRegistrationDistance>, regType: StartRegType,
        ) = Result.success<StartRegistrationPriceResult>(price)
        override suspend fun getStartPromo(value: String, startId: Int, distancesId: List<Int>) = error("Unexpected promo")
        override suspend fun getStartDistances(distances: List<DistinctDistance>) = error("Unexpected distance lookup")
        override suspend fun isRegisterAvailable() = Result.success(Unit)
    }
}

private class PaymentLinks : IntentAction {
    val opened = mutableListOf<String>()
    override suspend fun openWebPageAwait(url: String): Boolean {
        opened.add(url)
        return opened.size > 1
    }
    override fun openWebPage(url: String) = error("Must wait for the OS")
    override fun openPhone(phone: String) = Unit
    override fun shareImage(byteArray: ByteArray, filename: String) = Unit
    override fun saveImage(byteArray: ByteArray, filename: String) = Unit
    override fun copyToSystemBuffer(text: String) = Unit
    override fun sharePlainText(text: String) = Unit
}
