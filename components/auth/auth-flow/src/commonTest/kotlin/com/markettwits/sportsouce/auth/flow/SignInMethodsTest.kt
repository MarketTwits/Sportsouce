package com.markettwits.sportsouce.auth.flow

import com.arkivanov.mvikotlin.main.store.DefaultStoreFactory
import com.markettwits.crashlitics.api.tracker.ExceptionTracker
import com.markettwits.sportsouce.auth.cloud.model.sign_in.response.User
import com.markettwits.sportsouce.auth.flow.internal.sign_in.domain.LoginMethod
import com.markettwits.sportsouce.auth.flow.internal.sign_in.domain.SignInUseCase
import com.markettwits.sportsouce.auth.flow.internal.sign_in.domain.VkClient
import com.markettwits.sportsouce.auth.flow.internal.sign_in.presentation.store.SignInStore.Intent
import com.markettwits.sportsouce.auth.flow.internal.sign_in.presentation.store.SignInStore.VkStage
import com.markettwits.sportsouce.auth.flow.internal.sign_in.presentation.store.SignInStoreFactory
import kotlinx.coroutines.*
import kotlinx.coroutines.test.*
import kotlin.test.*

@OptIn(ExperimentalCoroutinesApi::class)
class SignInMethodsTest {
    @BeforeTest fun installMain() { Dispatchers.setMain(UnconfinedTestDispatcher()) }
    @AfterTest fun resetMain() { Dispatchers.resetMain() }
    private val user = User(address = null, age = null, birthday = "2005-05-17", commentForAddress = null,
        createdAt = "", email = "ivan@example.ru", id = 1, instagram = null, name = "Иван", number = "79131234567",
        patronymic = null, photoId = null, sex = "Мужской", surname = "Иванов", team = null,
        telegram = null, vk = null, whatsapp = null)
    private val tracker = object : ExceptionTracker {
        override fun reportException(exception: Throwable, key: String?) = Unit
        override fun setLog(message: String) = Unit
        override fun setUserId(userId: String) = Unit
        override fun setKey(key: Pair<String, String>) = Unit
    }
    private fun store(
        prepareVk: suspend () -> Result<VkClient> = { Result.success(VkClient("42", "https://sportsauce.ru/")) },
        authenticateWithVk: suspend (() -> Unit) -> Result<User?> = { error("Unexpected VK login") },
        authenticate: suspend (String, String) -> Result<User>,
    ) =
        SignInStoreFactory(DefaultStoreFactory(), object : SignInUseCase {
            override suspend fun signIn(email: String, password: String) = authenticate(email, password)
            override suspend fun prepareVkSignIn() = prepareVk()
            override suspend fun signInWithVk(client: VkClient, onAuthorized: () -> Unit) =
                authenticateWithVk(onAuthorized)
        }, tracker).create()

    @Test fun nativeVkOnlyStartsFromItsTabAndKeepsTheDraftOnCancel() = runTest {
        var attempts = 0
        val store = store(
            prepareVk = { Result.success(VkClient("42", "vk42://vk.ru/blank.html")) },
            authenticateWithVk = {
                attempts++
                if (attempts == 1) awaitCancellation()
                Result.success(null)
            },
        ) { _, _ -> error("Unexpected password login") }
        try {
            store.accept(Intent.UpdateEmailOrPhone("ivan@example.ru"))
            store.accept(Intent.UpdatePassword("secret123"))
            store.accept(Intent.LoginWithVk)
            assertEquals(0, attempts)
            store.accept(Intent.SetLoginMethod(LoginMethod.VK))
            assertEquals(VkStage.READY, store.state.vkStage)
            assertEquals(0, attempts)
            store.accept(Intent.LoginWithVk)
            store.accept(Intent.LoginWithVk)
            assertEquals(1, attempts)
            assertEquals(VkStage.AUTHORIZING, store.state.vkStage)
            store.accept(Intent.CancelVkLogin)
            assertEquals(VkStage.READY, store.state.vkStage)
            store.accept(Intent.LoginWithVk)
            assertEquals(2, attempts)
            assertFalse(store.state.isLoading)
            assertEquals(LoginMethod.VK, store.state.loginMethod)
            store.accept(Intent.SetLoginMethod(LoginMethod.PASSWORD))
            assertEquals("ivan@example.ru", store.state.emailOrPhone)
            assertEquals("secret123", store.state.password)
            assertTrue(store.state.enabled)
        } finally { store.dispose() }
    }

    @Test fun passwordIntentDoesNotSubmitOnTheVkTab() {
        var calls = 0
        val store = store { _, _ -> calls++; Result.success(user) }
        try {
            store.accept(Intent.UpdateEmailOrPhone("ivan@example.ru"))
            store.accept(Intent.UpdatePassword("secret123"))
            assertTrue(store.state.enabled)
            store.accept(Intent.SetLoginMethod(LoginMethod.VK))
            assertFalse(store.state.enabled)
            repeat(3) { store.accept(Intent.Login) }
            assertEquals(0, calls); assertFalse(store.state.isLoading)
            assertNull(store.state.emailOrPhoneError); assertNull(store.state.passwordError)
        } finally { store.dispose() }
    }

    @Test fun vkLoginCanBeCancelledAndRetriedWithoutCallingPasswordLogin() = runTest {
        var calls = 0
        val pending = CompletableDeferred<Result<User?>>()
        val store = store(authenticateWithVk = {
            calls++
            pending.await()
        }) { _, _ -> error("VK login reached password login") }
        try {
            store.accept(Intent.SetLoginMethod(LoginMethod.VK))
            store.accept(Intent.LoginWithVk)
            store.accept(Intent.LoginWithVk)
            assertEquals(1, calls)
            assertTrue(store.state.isLoading)

            store.accept(Intent.CancelVkLogin)
            assertFalse(store.state.isLoading)
            store.accept(Intent.LoginWithVk)
            assertEquals(2, calls)
            pending.complete(Result.success(user))
            assertFalse(store.state.isLoading)
        } finally { store.dispose() }
    }

    @Test fun switchingToPasswordCancelsPreparationAndIgnoresLateResults() = runTest {
        val pending = CompletableDeferred<Result<VkClient>>()
        val store = store(prepareVk = { withContext(NonCancellable) { pending.await() } }) { _, _ ->
            error("Unexpected password login")
        }
        try {
            store.accept(Intent.SetLoginMethod(LoginMethod.VK))
            assertEquals(VkStage.PREPARING, store.state.vkStage)
            store.accept(Intent.LoginWithVk)
            store.accept(Intent.SetLoginMethod(LoginMethod.PASSWORD))
            pending.complete(Result.failure(Exception("late failure")))
            assertEquals(LoginMethod.PASSWORD, store.state.loginMethod)
            assertEquals(VkStage.READY, store.state.vkStage)
            assertFalse(store.state.isLoading)
        } finally { store.dispose() }
    }

    @Test fun failedConfigCanBeRetriedWithoutOpeningVkAutomatically() {
        var requests = 0
        var opened = 0
        val store = store(
            prepareVk = {
                if (++requests == 1) Result.failure(Exception("offline"))
                else Result.success(VkClient("42", "https://sportsauce.ru/"))
            },
            authenticateWithVk = { opened++; Result.success(null) },
        ) { _, _ -> error("Unexpected password login") }
        try {
            store.accept(Intent.SetLoginMethod(LoginMethod.VK))
            assertEquals(VkStage.UNAVAILABLE, store.state.vkStage)
            store.accept(Intent.LoginWithVk)
            store.accept(Intent.RetryVkConfig)
            store.accept(Intent.RetryVkConfig)
            assertEquals(2, requests)
            assertEquals(VkStage.READY, store.state.vkStage)
            assertEquals(0, opened)
            store.accept(Intent.LoginWithVk)
            assertEquals(1, opened)
            assertFalse(store.state.isLoading)
        } finally { store.dispose() }
    }

    @Test fun cancellationCannotInterruptWritingAnApprovedSession() = runTest {
        val pending = CompletableDeferred<Result<User?>>()
        val store = store(authenticateWithVk = { onAuthorized ->
            onAuthorized()
            pending.await()
        }) { _, _ -> error("Unexpected password login") }
        try {
            store.accept(Intent.SetLoginMethod(LoginMethod.VK))
            store.accept(Intent.LoginWithVk)
            assertEquals(VkStage.FINISHING, store.state.vkStage)
            store.accept(Intent.CancelVkLogin)
            assertTrue(store.state.isLoading)
            pending.complete(Result.success(user))
            assertFalse(store.state.isLoading)
        } finally { store.dispose() }
    }

    @Test fun switchingBackRestoresThePasswordDraftAndLoginAvailability() {
        val store = store { _, _ -> error("Only switching tabs") }
        try {
            store.accept(Intent.UpdateEmailOrPhone("ivan@example.ru"))
            store.accept(Intent.UpdatePassword("secret123"))
            store.accept(Intent.SetLoginMethod(LoginMethod.VK))
            store.accept(Intent.SetLoginMethod(LoginMethod.PASSWORD))
            assertEquals("ivan@example.ru", store.state.emailOrPhone)
            assertEquals("secret123", store.state.password)
            assertTrue(store.state.enabled)
        } finally { store.dispose() }
    }

    @Test fun passwordLoginStillUsesTheEnteredEmailOrNormalizedPhone() {
        for ((input, expected) in listOf("ivan@example.ru" to "ivan@example.ru", "+7 (913) 123-45-67" to "79131234567")) {
            var submitted: Pair<String, String>? = null
            val store = store { login, password -> submitted = login to password; Result.success(user) }
            try {
                store.accept(Intent.UpdateEmailOrPhone(input)); store.accept(Intent.UpdatePassword("secret123"))
                store.accept(Intent.Login)
                assertEquals(expected to "secret123", submitted)
                assertFalse(store.state.isLoading)
            } finally { store.dispose() }
        }
    }

    @Test fun invalidPasswordFormStaysInPlaceAndShowsFieldErrors() {
        val store = store { _, _ -> error("Invalid form reached API") }
        try {
            store.accept(Intent.UpdateEmailOrPhone("invalid"))
            store.accept(Intent.Login)
            assertNotNull(store.state.emailOrPhoneError); assertNotNull(store.state.passwordError)
            assertFalse(store.state.enabled); assertFalse(store.state.isLoading)
        } finally { store.dispose() }
    }

    @Test fun loginInFlightCannotBeResubmittedOrSwitchedToVk() = runTest {
        val pending = CompletableDeferred<Result<User>>()
        var calls = 0
        val store = store { _, _ -> calls++; pending.await() }
        try {
            store.accept(Intent.UpdateEmailOrPhone("ivan@example.ru")); store.accept(Intent.UpdatePassword("secret123"))
            store.accept(Intent.Login); store.accept(Intent.Login)
            store.accept(Intent.SetLoginMethod(LoginMethod.VK))
            assertEquals(1, calls); assertTrue(store.state.isLoading)
            assertEquals(LoginMethod.PASSWORD, store.state.loginMethod)
            pending.complete(Result.success(user))
            assertFalse(store.state.isLoading)
        } finally { store.dispose() }
    }
}
