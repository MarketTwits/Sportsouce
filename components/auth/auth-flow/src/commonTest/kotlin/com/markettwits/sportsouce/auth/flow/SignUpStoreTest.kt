package com.markettwits.sportsouce.auth.flow

import com.markettwits.sportsouce.auth.service.api.RegistrationOutcome
import com.arkivanov.mvikotlin.main.store.DefaultStoreFactory
import com.markettwits.core_ui.items.event.isTriggered
import com.markettwits.crashlitics.api.tracker.ExceptionTracker
import com.markettwits.sportsouce.auth.flow.internal.sign_up.domain.model.SignUpStage
import com.markettwits.sportsouce.auth.flow.internal.sign_up.domain.model.SignUpStatement
import com.markettwits.sportsouce.auth.flow.internal.sign_up.domain.use_case.SignUpUseCase
import com.markettwits.sportsouce.auth.flow.internal.sign_up.domain.validation.SignUpValidationBase
import com.markettwits.sportsouce.auth.flow.internal.sign_up.presentation.store.SignUpStore
import com.markettwits.sportsouce.auth.flow.internal.sign_up.presentation.store.SignUpStoreFactory
import com.arkivanov.mvikotlin.extensions.coroutines.labels
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.*
import kotlinx.coroutines.test.*
import kotlin.test.*

@OptIn(ExperimentalCoroutinesApi::class)
class SignUpStoreTest {
    @BeforeTest fun installMain() { Dispatchers.setMain(UnconfinedTestDispatcher()) }
    @AfterTest fun resetMain() { Dispatchers.resetMain() }
    private fun store(useCase: SignUpUseCase = object : SignUpUseCase {
        override suspend fun retryProfile(): Result<Unit> = error("Unexpected retry")
        override suspend fun registry(signUpStatement: SignUpStatement): Result<RegistrationOutcome> = error("Invalid form reached API")
    }) = SignUpStoreFactory(DefaultStoreFactory(), object : ExceptionTracker {
        override fun reportException(exception: Throwable, key: String?) = Unit
        override fun setLog(message: String) = Unit
        override fun setUserId(userId: String) = Unit
        override fun setKey(key: Pair<String, String>) = Unit
    }, useCase, SignUpValidationBase()).create()

    @Test fun submissionShowsAllContactErrorsWithoutSnackbarAndClearsOnlyCorrectedFields() {
        val store = store()
        try {
            assertNull(store.state.errors.phone)
            store.accept(SignUpStore.Intent.OnClickNext)
            assertEquals(SignUpStage.FIRST, store.state.currentStage)
            assertNotNull(store.state.errors.phone); assertNotNull(store.state.errors.email)
            assertFalse(store.state.event.isTriggered())
            store.accept(SignUpStore.Intent.ChangeValue { it.copy(phone = validSignUp.phone) })
            assertNull(store.state.errors.phone); assertNotNull(store.state.errors.email)
            assertNull(store.state.errors.name)
            store.accept(SignUpStore.Intent.ChangeValue { it.copy(email = validSignUp.email) })
            assertEquals(validSignUp.phone, store.state.statement.phone)
            store.accept(SignUpStore.Intent.OnClickNext)
            assertEquals(SignUpStage.SECOND, store.state.currentStage)
        } finally { store.dispose() }
    }

    @Test fun errorsSurviveBackNavigationAndDoNotWaitForAnotherSnackbar() {
        val store = store()
        try {
            store.accept(SignUpStore.Intent.ChangeValue { SignUpStatement(phone = validSignUp.phone, email = validSignUp.email) })
            store.accept(SignUpStore.Intent.OnClickNext)
            store.accept(SignUpStore.Intent.OnClickNext)
            assertNotNull(store.state.errors.name); assertNotNull(store.state.errors.surname)
            assertNotNull(store.state.errors.sex); assertNotNull(store.state.errors.birthday)
            assertFalse(store.state.event.isTriggered())
            store.accept(SignUpStore.Intent.OnClickBack)
            store.accept(SignUpStore.Intent.OnClickNext)
            assertNotNull(store.state.errors.name)
            store.accept(SignUpStore.Intent.ChangeValue { validSignUp })
            assertNull(store.state.errors.firstInvalidStage())
            store.accept(SignUpStore.Intent.ChangeValue { validSignUp.copy(name = " ") })
            assertNotNull(store.state.errors.name)
        } finally { store.dispose() }
    }

    @Test fun latinNamesBlockThePersonalStepAndErrorsClearIndependently() {
        val store = store()
        try {
            store.accept(SignUpStore.Intent.ChangeValue { validSignUp.copy(name = "Ivan", surname = "Иван0в") })
            store.accept(SignUpStore.Intent.OnClickNext)
            store.accept(SignUpStore.Intent.OnClickNext)
            assertEquals(SignUpStage.SECOND, store.state.currentStage)
            assertNotNull(store.state.errors.name); assertNotNull(store.state.errors.surname)
            assertFalse(store.state.event.isTriggered())
            store.accept(SignUpStore.Intent.ChangeValue { it.copy(name = "Иван") })
            assertNull(store.state.errors.name); assertNotNull(store.state.errors.surname)
            store.accept(SignUpStore.Intent.ChangeValue { validSignUp })
            assertNull(store.state.errors.surname)
            store.accept(SignUpStore.Intent.OnClickNext)
            assertEquals(SignUpStage.THIRD, store.state.currentStage)
        } finally { store.dispose() }
    }

    @Test fun passwordAndConfirmationAreRevalidatedTogether() {
        val store = store()
        try {
            store.accept(SignUpStore.Intent.ChangeValue { validSignUp.copy(password = "abc", repeatPassword = "different") })
            store.accept(SignUpStore.Intent.OnClickNext); store.accept(SignUpStore.Intent.OnClickNext)
            store.accept(SignUpStore.Intent.OnClickRegister)
            assertEquals(SignUpStage.THIRD, store.state.currentStage)
            assertNotNull(store.state.errors.password); assertNotNull(store.state.errors.repeatPassword)
            assertFalse(store.state.isLoading); assertFalse(store.state.event.isTriggered())
            store.accept(SignUpStore.Intent.ChangeValue { validSignUp })
            assertNull(store.state.errors.password); assertNull(store.state.errors.repeatPassword)
            store.accept(SignUpStore.Intent.ChangeValue { validSignUp.copy(password = "changed") })
            assertNotNull(store.state.errors.repeatPassword)
        } finally { store.dispose() }
    }

    @Test fun finalSubmissionReturnsToAnEarlierInvalidStepWithoutCallingApi() {
        val store = store()
        try {
            store.accept(SignUpStore.Intent.ChangeValue { validSignUp })
            store.accept(SignUpStore.Intent.OnClickNext); store.accept(SignUpStore.Intent.OnClickNext)
            store.accept(SignUpStore.Intent.ChangeValue { validSignUp.copy(email = "invalid") })
            store.accept(SignUpStore.Intent.OnClickRegister)
            assertEquals(SignUpStage.FIRST, store.state.currentStage)
            assertNotNull(store.state.errors.email)
            assertFalse(store.state.isLoading); assertFalse(store.state.event.isTriggered())
        } finally { store.dispose() }
    }

    @Test fun duplicateSubmissionAndEditsAreBlockedWhileRequestIsRunning() = runTest {
        val pending = CompletableDeferred<Result<RegistrationOutcome>>()
        var calls = 0
        val store = store(object : SignUpUseCase {
            override suspend fun retryProfile(): Result<Unit> = error("Unexpected retry")
            override suspend fun registry(signUpStatement: SignUpStatement): Result<RegistrationOutcome> {
                assertEquals(validSignUp, signUpStatement)
                calls++
                return pending.await()
            }
        })
        try {
            store.accept(SignUpStore.Intent.ChangeValue { validSignUp })
            store.accept(SignUpStore.Intent.OnClickNext); store.accept(SignUpStore.Intent.OnClickNext)
            store.accept(SignUpStore.Intent.OnClickRegister); store.accept(SignUpStore.Intent.OnClickRegister)
            assertEquals(1, calls); assertTrue(store.state.isLoading)
            store.accept(SignUpStore.Intent.ChangeValue { validSignUp.copy(email = "changed") })
            assertEquals(validSignUp, store.state.statement)
            pending.complete(Result.failure(IllegalStateException("offline")))
            assertFalse(store.state.isLoading)
            assertTrue(store.state.event.isTriggered())
            assertNull(store.state.errors.firstInvalidStage())
        } finally { store.dispose() }
    }

    @Test fun accountCreationIsNeverRepeatedWhenLoginOrProfileFails() = runTest {
        for (outcome in RegistrationOutcome.entries) {
            var registrations = 0
            var retries = 0
            val store = store(object : SignUpUseCase {
                override suspend fun registry(signUpStatement: SignUpStatement): Result<RegistrationOutcome> {
                    registrations++
                    return Result.success(outcome)
                }
                override suspend fun retryProfile(): Result<Unit> {
                    retries++
                    return Result.success(Unit)
                }
            })
            val labels = mutableListOf<SignUpStore.Label>()
            val collector = launch(start = CoroutineStart.UNDISPATCHED) { store.labels.collect { labels += it } }
            runCurrent()
            try {
                store.accept(SignUpStore.Intent.ChangeValue { validSignUp })
                repeat(2) { store.accept(SignUpStore.Intent.OnClickNext) }
                store.accept(SignUpStore.Intent.OnClickRegister)
                runCurrent()
                if (outcome == RegistrationOutcome.ProfilePending) {
                    assertTrue(store.state.profilePending)
                    assertTrue(labels.isEmpty())
                    store.accept(SignUpStore.Intent.OnClickRegister)
                    store.accept(SignUpStore.Intent.RetryProfile)
                    runCurrent()
                    assertEquals(1, retries)
                }
                assertEquals(1, registrations)
                if (outcome == RegistrationOutcome.SignInRequired) {
                    assertEquals(SignUpStore.Label.OpenSignIn(validSignUp.email), labels.single())
                } else {
                    assertIs<SignUpStore.Label.OpenProfile>(labels.single())
                }
            } finally { collector.cancel(); store.dispose() }
        }
    }
}
