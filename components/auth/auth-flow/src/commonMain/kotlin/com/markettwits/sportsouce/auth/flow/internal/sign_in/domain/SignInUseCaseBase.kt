package com.markettwits.sportsouce.auth.flow.internal.sign_in.domain

import com.markettwits.buildkonfig.SportsauceEnvironment
import com.markettwits.sportsouce.auth.cloud.model.sign_in.response.User
import com.markettwits.sportsouce.auth.service.api.AuthDataSource
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

internal class SignInUseCaseBase(
    private val authDataSource: AuthDataSource,
    private val vkSignInProvider: VkSignInProvider,
    private val environment: SportsauceEnvironment,
) : SignInUseCase {
    override suspend fun signIn(email: String, password: String): Result<User> =
        authDataSource.logIn(
            emailOrPhone = email,
            password = password.trim()
        )

    override suspend fun prepareVkSignIn(): Result<VkClient> = vkResult {
        vkSignInProvider.nativeClient ?: authDataSource.vkLoginConfig().toVkClient(environment.websiteBaseUrl)
    }

    override suspend fun signInWithVk(client: VkClient, onAuthorized: () -> Unit): Result<User?> = vkResult {
        val token = vkSignInProvider.authorize(client) ?: return@vkResult null
        currentCoroutineContext().ensureActive()
        if (token.isBlank()) throw vkAuthError()
        onAuthorized()
        authDataSource.logInWithVk(token).getOrThrow()
    }

    private suspend inline fun <T> vkResult(block: () -> T): Result<T> = try {
        Result.success(block())
    } catch (failure: Exception) {
        currentCoroutineContext().ensureActive()
        Result.failure(failure)
    }
}
