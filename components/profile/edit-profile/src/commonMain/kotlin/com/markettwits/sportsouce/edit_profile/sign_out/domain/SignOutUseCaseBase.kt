package com.markettwits.sportsouce.edit_profile.sign_out.domain

import com.markettwits.sportsouce.auth.service.api.AuthDataSource
import com.markettwits.sportsouce.starts.recent.domain.StartRecentRepository
import kotlinx.coroutines.CancellationException

class SignOutUseCaseBase(
    private val authRepository: AuthDataSource,
    private val recentStartsRepository: StartRecentRepository,
) : SignOutUseCase {
    override suspend fun signOut(): Result<Unit> = try {
        authRepository.clear()
        // Recent starts are optional. A failure there must not retain credentials.
        recentStartsRepository.clear()
        Result.success(Unit)
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (failure: Exception) {
        Result.failure(failure)
    }
}
