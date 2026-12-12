package com.markettwits.sportsouce.auth.service.internal

import com.markettwits.cahce.ObservableCache
import com.markettwits.sportsouce.auth.cloud.SportSauceNetworkAuthApi
import com.markettwits.sportsouce.auth.cloud.model.change.ChangeProfileInfoRequest
import com.markettwits.sportsouce.auth.cloud.model.common.AuthException
import com.markettwits.sportsouce.auth.cloud.model.sign_in.request.SignInRequest
import com.markettwits.sportsouce.auth.cloud.model.sign_in.response.User
import com.markettwits.sportsouce.auth.cloud.model.sign_up.SignUpRequest
import com.markettwits.sportsouce.auth.service.api.AuthDataSource
import com.markettwits.sportsouce.auth.service.api.SharedUser
import com.markettwits.sportsouce.auth.service.api.mapToShared
import com.markettwits.sportsouce.auth.service.internal.database.data.entities.CredentialRealmCache
import com.markettwits.sportsouce.auth.service.internal.database.data.store.AuthCacheDataSource
import com.markettwits.sportsouce.auth.service.internal.manager.TokenManager
import com.markettwits.sportsouce.auth.service.internal.mapper.SignInRemoteToCacheMapper
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

// Feature components can have separate Koin contexts, but share the same two session stores.
private val sessionMutex = Mutex()

internal class BaseAuthDataSource(
    private val remoteService: SportSauceNetworkAuthApi,
    private val signInCacheMapper: SignInRemoteToCacheMapper,
    private val userInfoCache: ObservableCache<User>,
    private val tokenManager: TokenManager,
    private val authCache: AuthCacheDataSource,
) : AuthDataSource {

    override suspend fun register(signUpRequest: SignUpRequest): Result<Unit> =
        runCatching {
            remoteService.register(signUpRequest)
        }.fold(
            onSuccess = {
                logIn(signUpRequest.email, signUpRequest.password)
                Result.success(Unit)
            },
            onFailure = {
                Result.failure(it)
            }
        )

    override suspend fun logIn(emailOrPhone: String, password: String): Result<User> = runCatching {
        sessionMutex.withLock {
            val request = SignInRequest(email = emailOrPhone, password = password)
            val response = remoteService.signIn(request)
            cacheSession(signInCacheMapper.map(response, password), remoteService.auth(response.accessToken))
        }
    }

    override suspend fun vkLoginConfig() = remoteService.vkLoginConfig()

    override suspend fun logInWithVk(vkAccessToken: String): Result<User> = runCatching {
        sessionMutex.withLock {
            val session = remoteService.signInWithVk(vkAccessToken)
            require(session.accessToken.isNotBlank() && session.refreshToken.isNotBlank())
            val user = remoteService.auth(session.accessToken)
            val credentials = signInCacheMapper.map(session, user)
            validateVkSession(credentials)
            cacheSession(credentials, user)
        }
    }

    private fun validateVkSession(credentials: CredentialRealmCache) {
        val token = tokenManager.decode(credentials.accessToken)
        require(token.userId.toLong() == credentials.userId && tokenManager.isValid(token.exp))
    }

    private suspend fun cacheSession(credentials: CredentialRealmCache, user: User): User {
        try {
            authCache.write(credentials)
            userInfoCache.set(value = user)
            return user
        } catch (failure: Exception) {
            withContext(NonCancellable) { clearSession() }
            throw failure
        }
    }

    override suspend fun updatePassword(password: String) {
        sessionMutex.withLock { authCache.updatePassword(password) }
    }

    override suspend fun auth(): Result<User> = runCatching {
        sessionMutex.withLock { loadUser() }
    }

    private suspend fun loadUser(): User =
        remoteService.auth(validToken()).also { userInfoCache.set(value = it) }

    override suspend fun updateToken(): Result<String> = runCatching {
        sessionMutex.withLock { validToken() }
    }

    override suspend fun observeUser(): Flow<User?> = userInfoCache.observe()

    override suspend fun user(): Result<User> = runCatching {
        sessionMutex.withLock {
            val userId = authCache.read().userId
            userInfoCache.get()?.takeIf { it.id.toLong() == userId } ?: loadUser()
        }
    }

    override suspend fun sharedUser(): Result<SharedUser> = user().mapCatching {
        it.mapToShared()
    }

    override suspend fun userID(): Result<Int> = runCatching {
        user().getOrThrow().id
    }

    override suspend fun cachedUserId(): Result<Int> = runCatching {
        sessionMutex.withLock { authCache.read().userId.toInt() }
    }

    override suspend fun updateUser(request: ChangeProfileInfoRequest): Result<Unit> = runCatching {
        sessionMutex.withLock {
            val token = validToken()
            remoteService.changeProfileInfo(request, token)
            userInfoCache.set(value = remoteService.auth(token))
        }
    }

    private suspend fun validToken(): String {
        val credentials = authCache.read()
        val token = tokenManager.decode(credentials.accessToken)
        if (tokenManager.isValid(token.exp)) return credentials.accessToken

        val password = credentials.password
        val renewed = if (password == null) {
            val response = remoteService.refreshSession(credentials.refreshToken) ?: run {
                withContext(NonCancellable) { clearSession() }
                throw AuthException("Сессия истекла. Войдите снова.")
            }
            credentials.copy(
                accessToken = response.accessToken,
                refreshToken = response.refreshToken?.takeIf(String::isNotBlank) ?: credentials.refreshToken,
            ).also(::validateVkSession)
        } else {
            val response = remoteService.signIn(SignInRequest(email = credentials.email, password = password))
            signInCacheMapper.map(response, password)
        }
        authCache.write(renewed)
        return renewed.accessToken
    }

    override suspend fun clear() {
        sessionMutex.withLock {
            withContext(NonCancellable) { clearSession() }
        }
    }

    private suspend fun clearSession() {
        try {
            authCache.clearAll()
        } finally {
            userInfoCache.clear()
        }
    }

}
