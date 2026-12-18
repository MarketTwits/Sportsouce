package com.markettwits.sportsouce.auth.service.internal

import com.markettwits.cahce.ObservableCache
import com.markettwits.sportsouce.auth.cloud.SportSauceNetworkAuthApi
import com.markettwits.sportsouce.auth.cloud.model.change.ChangeProfileInfoRequest
import com.markettwits.sportsouce.auth.cloud.model.sign_in.request.SignInRequest
import com.markettwits.sportsouce.auth.cloud.model.sign_in.response.User
import com.markettwits.sportsouce.auth.cloud.model.sign_up.SignUpRequest
import com.markettwits.sportsouce.auth.service.api.AuthDataSource
import com.markettwits.sportsouce.auth.service.api.SharedUser
import com.markettwits.sportsouce.auth.service.api.mapToShared
import com.markettwits.sportsouce.auth.service.internal.database.data.store.AuthCacheDataSource
import com.markettwits.sportsouce.auth.service.internal.manager.TokenManager
import com.markettwits.sportsouce.auth.service.internal.mapper.SignInRemoteToCacheMapper
import com.markettwits.sportsouce.auth.service.api.RegistrationOutcome
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.mapNotNull

internal class BaseAuthDataSource(
    private val remoteService: SportSauceNetworkAuthApi,
    private val signInCacheMapper: SignInRemoteToCacheMapper,
    private val userInfoCache: ObservableCache<User>,
    private val tokenManager: TokenManager,
    private val authCache: AuthCacheDataSource,
) : AuthDataSource {

    override suspend fun register(signUpRequest: SignUpRequest): Result<RegistrationOutcome> =
        runCatching {
            remoteService.register(signUpRequest)
            try {
                startSession(signUpRequest.email, signUpRequest.password)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                return@runCatching RegistrationOutcome.SignInRequired
            }
            auth().fold(
                onSuccess = { RegistrationOutcome.Authenticated },
                onFailure = {
                    if (it is CancellationException) throw it
                    RegistrationOutcome.ProfilePending
                },
            )
        }

    override suspend fun logIn(emailOrPhone: String, password: String): Result<User> = runCatching {
        startSession(emailOrPhone, password)
        auth().getOrThrow()
    }

    private suspend fun startSession(emailOrPhone: String, password: String) {
        val request = SignInRequest(email = emailOrPhone, password = password)
        val response = remoteService.signIn(request)
        authCache.write(signInCacheMapper.map(response, password))
    }

    override suspend fun updatePassword(password: String) {
        authCache.updatePassword(password)
    }

    override suspend fun auth(): Result<User> =
        updateToken().fold(onSuccess = {
            return runCatching {
                val user = remoteService.auth(it)
                userInfoCache.set(value = user)
                user
            }
        }, onFailure = {
            return Result.failure(it)
        })

    override suspend fun updateToken(): Result<String> = validateToken()

    override suspend fun observeUser(): Flow<User> = userInfoCache.observe().mapNotNull { it }

    override suspend fun user(): Result<User> = runCatching {
        userInfoCache.get() ?: auth().getOrThrow()
    }

    override suspend fun sharedUser(): Result<SharedUser> = user().mapCatching {
        it.mapToShared()
    }

    override suspend fun userID(): Result<Int> = runCatching {
        user().getOrThrow().id
    }

    override suspend fun cachedUserId(): Result<Int> = runCatching {
        authCache.read().userId.toInt()
    }

    override suspend fun updateUser(request: ChangeProfileInfoRequest): Result<Unit> = runCatching {
        val token = updateToken().getOrThrow()
        remoteService.changeProfileInfo(request, token)
        userInfoCache.set(value = remoteService.auth(token))
    }

    private suspend fun validateToken(): Result<String> {
        return runCatching {
            val data = authCache.read()
            val token = tokenManager.decode(data.accessToken)
            val currentToken = if (tokenManager.isExpired(token.exp)) {
                data.accessToken
            } else {
                val response =
                    remoteService.signIn(
                        SignInRequest(
                            email = data.email,
                            password = data.password
                        )
                    )
                authCache.write(signInCacheMapper.map(response, data.password))
                response.accessToken
            }
            currentToken
        }
    }

    override suspend fun clear() {
        authCache.clearAll()
        userInfoCache.clear()
    }

}
