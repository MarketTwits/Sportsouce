package com.markettwits.sportsouce.edit_profile.sign_out.presentation.store

import com.arkivanov.mvikotlin.extensions.coroutines.labels
import com.arkivanov.mvikotlin.main.store.DefaultStoreFactory
import com.markettwits.sportsouce.edit_profile.sign_out.domain.SignOutUseCase
import com.markettwits.sportsouce.edit_profile.sign_out.presentation.store.EditProfileSignOutStore.Intent
import com.markettwits.sportsouce.edit_profile.sign_out.presentation.store.EditProfileSignOutStore.Label
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.test.*
import kotlin.test.*

@OptIn(ExperimentalCoroutinesApi::class)
class SignOutRecoveryTest {
    @Test
    fun failedLogoutCanRetryAndNeverPublishesPrematureSuccess() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        var calls = 0
        val first = CompletableDeferred<Result<Unit>>()
        val useCase = object : SignOutUseCase {
            override suspend fun signOut() = if (++calls == 1) first.await() else Result.success(Unit)
        }
        val store = EditProfileSignOutStoreFactory(DefaultStoreFactory(), useCase).create()
        try {
            val events = mutableListOf<Label>()
            store.labels.onEach { events.add(it) }.launchIn(backgroundScope)
            runCurrent()
            repeat(2) { store.accept(Intent.SignOut) }
            store.accept(Intent.Dismiss)
            runCurrent()
            assertTrue(store.state.busy)
            assertEquals(1, calls)
            first.complete(Result.failure(IllegalStateException("Local store unavailable")))
            runCurrent()
            assertTrue(store.state.failed)
            assertFalse(store.state.busy)
            assertTrue(events.isEmpty())
            store.accept(Intent.SignOut)
            runCurrent()
            assertEquals(2, calls)
            assertEquals(listOf<Label>(Label.SignOut), events)
        } finally {
            store.dispose()
            Dispatchers.resetMain()
        }
    }
}
