package com.markettwits.sportsouce.auth.flow

import com.arkivanov.mvikotlin.main.store.DefaultStoreFactory
import com.markettwits.core_ui.items.event.isTriggered
import com.markettwits.sportsouce.auth.flow.internal.forgot_password.domain.use_case.ForgotPasswordUseCase
import com.markettwits.sportsouce.auth.flow.internal.forgot_password.presentation.store.ForgotPasswordStore.Intent
import com.markettwits.sportsouce.auth.flow.internal.forgot_password.presentation.store.ForgotPasswordStoreFactory
import kotlinx.coroutines.*
import kotlinx.coroutines.test.*
import kotlin.test.*

@OptIn(ExperimentalCoroutinesApi::class)
class ForgotPasswordTest {
    @BeforeTest fun installMain() { Dispatchers.setMain(UnconfinedTestDispatcher()) }
    @AfterTest fun resetMain() { Dispatchers.resetMain() }

    @Test fun emailIsValidatedOnEveryEditBeforeSubmitting() {
        val store = ForgotPasswordStoreFactory(DefaultStoreFactory(), object : ForgotPasswordUseCase {
            override suspend fun resetPassword(email: String): Result<String> = error("Invalid email reached the API")
        }).create()
        try {
            assertNull(store.state.emailError)
            assertFalse(store.state.canSubmit)
            for (input in listOf("runner", "runner@", "runner@site", "runner@site.c", "r unner@site.ru")) {
                store.accept(Intent.OnValueChange(input))
                assertNotNull(store.state.emailError)
                assertFalse(store.state.canSubmit)
                store.accept(Intent.OnClickReset)
                assertFalse(store.state.isLoading)
            }
            store.accept(Intent.OnValueChange(" runner+1@site.ru "))
            assertNull(store.state.emailError)
            assertTrue(store.state.canSubmit)
            store.accept(Intent.OnValueChange("runner@site."))
            assertNotNull(store.state.emailError)
            assertFalse(store.state.canSubmit)
            store.accept(Intent.OnValueChange(""))
            assertNull(store.state.emailError)
            assertFalse(store.state.canSubmit)
        } finally { store.dispose() }
    }

    @Test fun validationDuplicateRequestsAndResend() = runTest {
        val calls = mutableListOf<String>()
        val pending = CompletableDeferred<Result<String>>()
        val store = ForgotPasswordStoreFactory(DefaultStoreFactory(), object : ForgotPasswordUseCase {
            override suspend fun resetPassword(email: String): Result<String> {
                calls += email
                return pending.await()
            }
        }).create("runner@example.c")
        try {
            assertNotNull(store.state.emailError)
            assertFalse(store.state.canSubmit)
            store.accept(Intent.OnClickReset)
            assertNotNull(store.state.emailError)
            assertFalse(store.state.event.isTriggered())
            assertTrue(calls.isEmpty())
            store.accept(Intent.OnValueChange(" runner@example.org "))
            assertNull(store.state.emailError)
            repeat(2) { store.accept(Intent.OnClickReset) }
            store.accept(Intent.OnValueChange("other@example.org"))
            assertTrue(store.state.isLoading)
            assertEquals(listOf("runner@example.org"), calls)
            pending.complete(Result.success("ok"))
            assertTrue(store.state.sent)
            assertTrue(store.state.waiting)
            store.accept(Intent.EditEmail)
            assertFalse(store.state.sent)
            store.accept(Intent.OnValueChange("RUNNER@example.org"))
            store.accept(Intent.OnClickReset)
            assertEquals(1, calls.size)
            store.accept(Intent.OnValueChange("other@example.org"))
            assertFalse(store.state.waiting)
            store.accept(Intent.OnClickReset)
            assertEquals(2, calls.size)
            advanceTimeBy(59_500)
            store.accept(Intent.OnClickReset)
            assertEquals(2, calls.size)
            advanceTimeBy(600)
            assertFalse(store.state.waiting)
            store.accept(Intent.OnClickReset)
            assertEquals(3, calls.size)
        } finally { store.dispose() }
    }

    @Test fun failedRequestIsRetryableAndDoesNotShowSuccess() {
        val store = ForgotPasswordStoreFactory(DefaultStoreFactory(), object : ForgotPasswordUseCase {
            override suspend fun resetPassword(email: String) = Result.failure<String>(IllegalStateException("offline"))
        }).create("runner@example.org")
        try {
            store.accept(Intent.OnClickReset)
            assertFalse(store.state.isLoading || store.state.sent || store.state.waiting)
            assertTrue(store.state.event.isTriggered())
            assertEquals("runner@example.org", store.state.email)
        } finally { store.dispose() }
    }
}
