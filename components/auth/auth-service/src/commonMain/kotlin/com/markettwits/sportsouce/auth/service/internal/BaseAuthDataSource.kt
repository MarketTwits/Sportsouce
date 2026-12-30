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
import com.markettwits.sportsouce.auth.service.internal.database.data.entities.CredentialRealmCache
import com.markettwits.sportsouce.auth.service.internal.database.data.store.AuthCacheDataSource
import com.markettwits.sportsouce.auth.service.internal.manager.TokenManager
import com.markettwits.sportsouce.auth.service.internal.mapper.SignInRemoteToCacheMapper
import com.markettwits.sportsouce.auth.service.api.RegistrationOutcome
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map

// Decompose features create independent Koin scopes but share one account and one store.
// Never hold the write lock while waiting for the server. Logout invalidates in-flight work.
private val sessionLock = Mutex()
private val refreshLock = Mutex()
private var sessionGeneration = 0L

// Keep credentials out of generated data-class diagnostics.
private class ActiveSession(val generation: Long, val userId: Long, val token: String)

private inline fun <T> sessionResult(block: () -> T): Result<T> = try {
    Result.success(block())
} catch (cancelled: CancellationException) {
    throw cancelled
} catch (failure: Exception) {
    Result.failure(failure)
}

internal class BaseAuthDataSource(
    private val remoteService: SportSauceNetworkAuthApi,
    private val signInCacheMapper: SignInRemoteToCacheMapper,
    private val userInfoCache: ObservableCache<User>,
    private val tokenManager: TokenManager,
    private val authCache: AuthCacheDataSource,
) : AuthDataSource {

    override suspend fun register(signUpRequest: SignUpRequest): Result<RegistrationOutcome> =
        sessionResult {
            val generation = reserveLogin()
            val registration = remoteService.register(signUpRequest)
            val session = try {
                // Registration already succeeded. Keep the session so a pending profile can be retried.
                val credentials = requestCredentials(signUpRequest.email, signUpRequest.password, generation)
                check(credentials.userId == registration.data.id.toLong()) { "Session changed" }
                publishSession(credentials, generation, profile = null)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                return@sessionResult RegistrationOutcome.SignInRequired
            }
            sessionResult { loadProfile(session) }.fold(
                onSuccess = { RegistrationOutcome.Authenticated },
                onFailure = {
                    if (it is CancellationException) throw it
                    RegistrationOutcome.ProfilePending
                },
            )
        }

    override suspend fun logIn(emailOrPhone: String, password: String): Result<User> = sessionResult {
        val generation = reserveLogin()
        val credentials = requestCredentials(emailOrPhone, password, generation)
        // Keep the candidate private until the server confirms the matching profile.
        val profile = remoteService.auth(credentials.accessToken)
        check(profile.id.toLong() == credentials.userId) { "Session changed" }
        publishSession(credentials, generation, profile)
        profile
    }

    private suspend fun reserveLogin(): Long = sessionLock.withLock { ++sessionGeneration }

    private suspend fun requestCredentials(
        emailOrPhone: String, password: String, generation: Long,
    ): CredentialRealmCache {
        sessionLock.withLock { check(generation == sessionGeneration) { "Session changed" } }
        val request = SignInRequest(email = emailOrPhone, password = password)
        val response = remoteService.signIn(request)
        val credentials = signInCacheMapper.map(response, password, emailOrPhone)
        val payload = tokenManager.decode(credentials.accessToken)
        check(tokenManager.isValidUntil(payload.exp)) { "Expired session" }
        check(payload.userId.toLong() == credentials.userId) { "Session changed" }
        sessionLock.withLock { check(generation == sessionGeneration) { "Session changed" } }
        return credentials
    }

    private suspend fun publishSession(
        credentials: CredentialRealmCache, generation: Long, profile: User?,
    ): ActiveSession = sessionLock.withLock {
        currentCoroutineContext().ensureActive()
        check(generation == sessionGeneration) { "Session changed" }
        check(tokenManager.isValidUntil(tokenManager.decode(credentials.accessToken).exp)) { "Expired session" }
        // All readers check ownership under this lock. The credential write commits the login.
        if (profile == null) userInfoCache.clear() else userInfoCache.set(value = profile)
        currentCoroutineContext().ensureActive()
        authCache.write(credentials)
        ActiveSession(++sessionGeneration, credentials.userId, credentials.accessToken)
    }

    override suspend fun updatePassword(password: String, submit: suspend (String) -> String): Result<String> =
        sessionResult {
            val session = activeSession()
            val message = submit(session.token)
            sessionLock.withLock {
                val current = authCache.read()
                check(session.generation == sessionGeneration && current.userId == session.userId) { "Session changed" }
                authCache.write(current.copy(password = password))
                sessionGeneration++
            }
            message
        }

    override suspend fun auth(): Result<User> = sessionResult {
        loadProfile(activeSession())
    }

    private suspend fun loadProfile(session: ActiveSession): User {
        val profile = remoteService.auth(session.token)
        sessionLock.withLock {
            val current = authCache.read()
            currentCoroutineContext().ensureActive()
            check(session.generation == sessionGeneration && current.accessToken == session.token &&
                current.userId == profile.id.toLong()) { "Session changed" }
            userInfoCache.set(value = profile)
        }
        return profile
    }

    override suspend fun updateToken(): Result<String> = sessionResult { activeSession().token }

    // The disk cache may outlive Keychain data or emit an old account during a switch.
    // A temporary read error hides that emission without ending the subscription.
    internal fun ownedProfiles(): Flow<User?> = userInfoCache.observe().map { profile ->
        profile?.takeIf { cachedUserId().getOrNull() == it.id }
    }

    override suspend fun observeUser(): Flow<User> = ownedProfiles().filterNotNull()

    override suspend fun user(): Result<User> = sessionResult {
        sessionLock.withLock {
            val id = authCache.read().userId
            userInfoCache.get()?.takeIf { it.id.toLong() == id }
        } ?: auth().getOrThrow()
    }

    override suspend fun sharedUser(): Result<SharedUser> = user().mapCatching {
        it.mapToShared()
    }

    override suspend fun userID(): Result<Int> = sessionResult {
        user().getOrThrow().id
    }

    override suspend fun cachedUserId(): Result<Int> = sessionResult {
        sessionLock.withLock { authCache.read().userId.toInt() }
    }

    override suspend fun updateUser(request: ChangeProfileInfoRequest): Result<Unit> = sessionResult {
        val session = activeSession()
        check(request.id.toLong() == session.userId) { "Session changed" }
        remoteService.changeProfileInfo(request, session.token)
        loadProfile(session)
    }

    private suspend fun activeSession(): ActiveSession {
        val generation = sessionLock.withLock { sessionGeneration }
        return refreshLock.withLock {
            val data = sessionLock.withLock {
                check(generation == sessionGeneration) { "Session changed" }
                authCache.read()
            }
            val token = tokenManager.decode(data.accessToken)
            check(token.userId.toLong() == data.userId) { "Session changed" }
            if (tokenManager.isValidUntil(token.exp)) {
                ActiveSession(generation, data.userId, data.accessToken)
            } else {
                val response = remoteService.signIn(SignInRequest(email = data.email, password = data.password))
                val refreshed = tokenManager.decode(response.accessToken)
                check(tokenManager.isValidUntil(refreshed.exp)) { "Expired session" }
                sessionLock.withLock {
                    val current = authCache.read()
                    currentCoroutineContext().ensureActive()
                    check(generation == sessionGeneration && refreshed.userId == response.user.id &&
                        response.user.id.toLong() == data.userId &&
                        current.userId == data.userId && current.accessToken == data.accessToken) { "Session changed" }
                    authCache.write(signInCacheMapper.map(response, current.password, current.email))
                }
                ActiveSession(generation, data.userId, response.accessToken)
            }
        }
    }

    override suspend fun clear() {
        sessionLock.withLock {
            sessionGeneration++
            try {
                authCache.clearAll()
            } finally {
                userInfoCache.clear()
            }
        }
    }
}
