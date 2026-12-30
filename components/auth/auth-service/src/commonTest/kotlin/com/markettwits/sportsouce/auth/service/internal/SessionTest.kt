package com.markettwits.sportsouce.auth.service.internal

import com.markettwits.cahce.ObservableCache
import com.markettwits.core_cloud.provider.HttpClientProvider
import com.markettwits.core_cloud.provider.JsonProviderBase
import com.markettwits.sportsouce.auth.cloud.SportSauceNetworkAuthApi
import com.markettwits.sportsouce.auth.cloud.model.change.ChangeProfileInfoRequest
import com.markettwits.sportsouce.auth.cloud.model.sign_in.response.User
import com.markettwits.sportsouce.auth.cloud.model.sign_up.SignUpRequest
import com.markettwits.sportsouce.auth.service.api.RegistrationOutcome
import com.markettwits.sportsouce.auth.service.internal.database.data.entities.CredentialRealmCache
import com.markettwits.sportsouce.auth.service.internal.database.data.store.AuthCacheDataSourceBase
import com.markettwits.sportsouce.auth.service.internal.database.data.store.CredentialStore
import com.markettwits.sportsouce.auth.service.internal.manager.TokenManagerBase
import com.markettwits.sportsouce.auth.service.internal.mapper.SignInRemoteToCacheMapper
import io.ktor.client.*
import io.ktor.client.engine.mock.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.io.encoding.Base64
import kotlin.test.*

class SessionTest {
    private val cache = object : CredentialStore {
        var current: CredentialRealmCache? = null
        var locked = false
        override suspend fun get(): CredentialRealmCache? {
            check(!locked) { "Credential store temporarily unavailable" }
            return current
        }
        override suspend fun set(value: CredentialRealmCache) { current = value }
        override suspend fun clear() { current = null }
    }

    private val users = object : ObservableCache<User> {
        val user = MutableStateFlow<User?>(null)
        override suspend fun get(key: Any) = user.value
        override suspend fun getList(key: Any) = emptyList<User>()
        override suspend fun set(key: Any, value: User) { user.value = value }
        override suspend fun clear() { user.value = null }
        override fun observe() = user
    }

    private fun profile(id: Int) = """{"address":null,"age":null,"birthday":"","comment_for_address":null,
        "createdAt":"","email":"test$id@example.invalid","id":$id,"instagram":null,"name":"A","number":"",
        "photo_id":null,"sex":"","surname":"B","team":null,"telegram":null,"vk":null,"whatsapp":null}"""
    private fun token(exp: Long, id: Int = 7): String {
        val body = """{"userId":$id,"role":"user","iat":1,"exp":$exp}"""
        return "sample." + Base64.UrlSafe.encode(body.encodeToByteArray()) + ".test"
    }

    private suspend fun withApi(
        accountId: Int = 7,
        tokenId: Int = accountId,
        profileId: Int = accountId,
        onProfile: suspend () -> Unit = {},
        noEmail: Boolean = false,
        rejectLogin: Boolean = false,
        rejectProfile: Boolean = false,
        expiresAt: Long = 4102444800L,
        registrationId: Int = accountId,
        onRegistration: suspend () -> Unit = {},
        test: suspend (BaseAuthDataSource, BaseAuthDataSource) -> Unit,
    ) {
        val json = JsonProviderBase().provide()
        val account = profile(accountId).let {
            if (noEmail) it.replace("\"test$accountId@example.invalid\"", "null") else it
        }
        val signedIn = """{"accessToken":"${token(expiresAt, tokenId)}","refreshToken":"sample","user":$account}"""
        val http = HttpClient(MockEngine { request ->
            if (request.url.encodedPath.endsWith("/register")) {
                onRegistration()
                return@MockEngine respond("""{"success":true,"message":"ok","data":{"id":$registrationId}}""")
            }
            if (request.method == HttpMethod.Put) edits++
            val login = request.url.encodedPath.endsWith("log-in")
            if (login) {
                requests++
                waiting.complete(Unit)
                release.await()
            }
            if (!login && request.method == HttpMethod.Get) onProfile()
            val payload = if (login) signedIn else if (profileId == accountId) account else profile(profileId)
            val rejected = if (login) rejectLogin else rejectProfile
            val body = if (rejected) payload.dropLast(1) + ""","success":false}""" else payload
            respond(body, headers = headersOf(HttpHeaders.ContentType, "application/json"))
        }) { install(ContentNegotiation) { json(json) } }
        val server = SportSauceNetworkAuthApi(object : HttpClientProvider {
            override fun provide(loggerEnabled: Boolean) = http
            override fun json() = json
        })
        fun source() = BaseAuthDataSource(server, SignInRemoteToCacheMapper(), users,
            TokenManagerBase(), AuthCacheDataSourceBase(cache))
        try { test(source(), source()) } finally { http.close() }
    }

    private var requests = 0
    private var edits = 0
    private val waiting = CompletableDeferred<Unit>()
    private val release = CompletableDeferred<Unit>()
    private fun expired() = CredentialRealmCache(7, "test@example.invalid", "sample", token(1), "sample")
    private fun signup() = SignUpRequest("", "test7@example.invalid", "", "user", "", "sample", "", "test")

    @Test
    fun explicitRejectionWinsEvenIfLoginOrProfileLooksValid() = runTest {
        release.complete(Unit)
        withApi(rejectLogin = true) { first, _ ->
            assertTrue(first.logIn("test7@example.invalid", "before").isFailure)
            assertNull(cache.current)
        }
        withApi(rejectProfile = true) { first, _ ->
            assertTrue(first.logIn("test7@example.invalid", "before").isFailure)
            assertNull(users.user.value)
            assertNull(cache.current)
            assertTrue(first.cachedUserId().isFailure)
            assertTrue(first.updateToken().isFailure)
        }
    }

    @Test
    fun rejectedOrMismatchedProfilePreservesTheExistingAccount() = runTest {
        release.complete(Unit)
        withApi { first, _ -> assertEquals(7, first.logIn("test7@example.invalid", "sample").getOrThrow().id) }
        val original = assertNotNull(cache.current)
        withApi(accountId = 8, rejectProfile = true) { first, _ ->
            assertTrue(first.logIn("test8@example.invalid", "other").isFailure)
        }
        withApi(accountId = 8, profileId = 9) { first, second ->
            assertTrue(first.logIn("test8@example.invalid", "other").isFailure)
            assertEquals(7, second.user().getOrThrow().id)
            assertEquals(original, cache.current)
        }
    }

    @Test
    fun pendingLoginIsInvisibleAndCannotSurviveLogoutOrCancellation() = runTest {
        release.complete(Unit)
        for (logout in listOf(true, false)) {
            val loading = CompletableDeferred<Unit>()
            val finish = CompletableDeferred<Unit>()
            withApi(onProfile = { loading.complete(Unit); finish.await() }) { first, second ->
                val request = async { first.logIn("test7@example.invalid", "sample") }
                loading.await()
                assertTrue(second.cachedUserId().isFailure)
                assertTrue(second.updateToken().isFailure)
                if (logout) {
                    second.clear()
                    finish.complete(Unit)
                    assertTrue(request.await().isFailure)
                } else {
                    request.cancelAndJoin()
                    finish.complete(Unit)
                }
                assertNull(cache.current)
                assertNull(users.user.value)
            }
        }
    }

    @Test
    fun lateLoginCannotReplaceANewerAccount() = runTest {
        release.complete(Unit)
        val loading = CompletableDeferred<Unit>()
        val finish = CompletableDeferred<Unit>()
        withApi(onProfile = { loading.complete(Unit); finish.await() }) { first, _ ->
            val request = async { first.logIn("test7@example.invalid", "sample") }
            loading.await()
            withApi(accountId = 8) { next, _ -> assertEquals(8, next.logIn("test8@example.invalid", "other").getOrThrow().id) }
            finish.complete(Unit)
            assertTrue(request.await().isFailure)
            assertEquals(8, first.cachedUserId().getOrThrow())
            assertEquals(8, users.user.value?.id)
        }
    }

    @Test
    fun successfulRegistrationKeepsItsPendingProfileSession() = runTest {
        release.complete(Unit)
        withApi(rejectProfile = true) { first, second ->
            assertEquals(RegistrationOutcome.ProfilePending, first.register(signup()).getOrThrow())
            assertEquals(7, second.cachedUserId().getOrThrow())
            assertNull(users.user.value)
        }
    }

    @Test
    fun refreshKeepsPasswordChangedWhileRequestWasInFlight() = runTest {
        cache.current = expired()
        withApi { first, _ ->
            val refresh = async { first.updateToken() }
            waiting.await()
            cache.current = expired().copy(password = "changed")
            release.complete(Unit)
            assertTrue(refresh.await().isSuccess)
            assertEquals("changed", cache.current?.password)
        }
    }

    @Test
    fun latePasswordChangeCannotOverwriteAnotherSession() = runTest {
        release.complete(Unit)
        withApi { first, second ->
            assertEquals(7, first.logIn("test7@example.invalid", "before").getOrThrow().id)
            val result = first.updatePassword("after") {
                second.clear()
                withApi(accountId = 8) { other, _ ->
                    assertEquals(8, other.logIn("test8@example.invalid", "unrelated").getOrThrow().id)
                }
                "ok"
            }
            assertTrue(result.isFailure)
            assertEquals(8L, cache.current?.userId)
            assertEquals("unrelated", cache.current?.password)
        }
    }

    @Test
    fun signingInAgainInvalidatesOldPasswordCallbackEvenWithIdenticalToken() = runTest {
        release.complete(Unit)
        withApi { first, second ->
            assertEquals(7, first.logIn("test7@example.invalid", "before").getOrThrow().id)
            val result = first.updatePassword("late") {
                second.clear()
                assertEquals(7, second.logIn("test7@example.invalid", "new-session").getOrThrow().id)
                "ok"
            }
            assertTrue(result.isFailure)
            assertEquals("new-session", cache.current?.password)
        }
    }

    @Test
    fun onlyAcceptedPasswordChangesAreSavedAndCancellationPropagates() = runTest {
        release.complete(Unit)
        withApi { first, _ ->
            assertEquals(7, first.logIn("test7@example.invalid", "before").getOrThrow().id)
            assertTrue(first.updatePassword("ignored") { error("rejected") }.isFailure)
            assertFailsWith<CancellationException> {
                first.updatePassword("cancelled") { throw CancellationException() }
            }
            assertEquals("before", cache.current?.password)
            assertEquals("ok", first.updatePassword("accepted") {
                assertEquals(cache.current?.accessToken, it)
                "ok"
            }.getOrThrow())
            assertEquals("accepted", cache.current?.password)
        }
    }

    @Test
    fun lateRegistrationCannotSignInAfterLogout() = runTest {
        val started = CompletableDeferred<Unit>()
        val proceed = CompletableDeferred<Unit>()
        release.complete(Unit)
        withApi(onRegistration = { started.complete(Unit); proceed.await() }) { first, second ->
            val pending = async { first.register(signup()) }
            started.await()
            second.clear()
            proceed.complete(Unit)
            assertEquals(RegistrationOutcome.SignInRequired, pending.await().getOrThrow())
            assertEquals(0, requests)
            assertNull(cache.current)
        }
    }

    @Test
    fun registrationDoesNotAdoptUnrelatedLogin() = runTest {
        release.complete(Unit)
        withApi(registrationId = 9) { first, _ ->
            assertEquals(RegistrationOutcome.SignInRequired, first.register(signup()).getOrThrow())
            assertNull(cache.current)
        }
        withApi { first, _ ->
            assertEquals(RegistrationOutcome.Authenticated, first.register(signup()).getOrThrow())
            assertEquals(7, users.get()?.id)
        }
    }

    @Test
    fun expiredServerResponseCannotReplaceCredentials() = runTest {
        release.complete(Unit)
        withApi(expiresAt = 1L) { first, _ ->
            assertTrue(first.logIn("test7@example.invalid", "bad").isFailure)
            assertNull(cache.current)
            val original = expired()
            cache.set(original)
            assertTrue(first.updateToken().isFailure)
            assertEquals(original, cache.current)
        }
    }

    @Test
    fun staleEditNeverSendsAnotherUsersProfile() = runTest {
        release.complete(Unit)
        withApi { first, _ ->
            assertEquals(7, first.logIn("test7@example.invalid", "sample").getOrThrow().id)
            val other = ChangeProfileInfoRequest(8, "", "", null, "", null, null, "", "", null,
                "", "", null, null, null, null, null)
            assertTrue(first.updateUser(other).isFailure)
            assertEquals(0, edits)
        }
    }

    @Test
    fun profileStreamRejectsMissingLockedAndReplacedCredentials() = runTest {
        release.complete(Unit)
        withApi { first, second ->
            assertEquals(7, first.logIn("test7@example.invalid", "sample").getOrThrow().id)
            val saved = assertNotNull(cache.current)
            assertEquals(7, second.ownedProfiles().first()?.id)
            cache.locked = true
            assertNull(second.ownedProfiles().first())
            cache.locked = false
            cache.clear()
            assertNull(second.ownedProfiles().first())
            cache.set(saved.copy(userId = 8))
            assertNull(second.ownedProfiles().first())
            assertTrue(first.updateToken().isFailure)
            assertEquals(1, requests)
        }
    }

    @Test
    fun mismatchedLoginAndRefreshDoNotReplaceCredentials() = runTest {
        val old = expired()
        cache.set(old)
        release.complete(Unit)
        withApi(tokenId = 8) { first, second ->
            assertTrue(first.logIn("test7@example.invalid", "other").isFailure)
            assertEquals(old, cache.current)
            assertTrue(second.updateToken().isFailure)
            assertEquals(old, cache.current)
        }
    }

    @Test
    fun phoneLoginSurvivesMissingEmailInProfile() = runTest {
        release.complete(Unit)
        withApi(noEmail = true) { first, _ ->
            assertEquals(7, first.logIn("+10000000000", "sample").getOrThrow().id)
            assertEquals("+10000000000", cache.current?.email)
        }
    }

    @Test
    fun cancelledLoginDoesNotWriteOrReturnAFailedResult() = runTest {
        withApi { first, _ ->
            var returned = false
            val login = launch {
                first.logIn("test7@example.invalid", "sample")
                returned = true
            }
            waiting.await()
            login.cancelAndJoin()
            assertFalse(returned)
            assertNull(cache.current)
        }
    }

    @Test
    fun temporaryCredentialFailureDoesNotEraseSessionOrExposeCachedProfile() = runTest {
        release.complete(Unit)
        withApi { first, second ->
            assertEquals(7, first.logIn("test7@example.invalid", "sample").getOrThrow().id)
            val saved = assertNotNull(cache.current)
            cache.locked = true
            assertTrue(second.user().isFailure)
            assertTrue(second.updateToken().isFailure)
            assertEquals(saved, cache.current)
            cache.locked = false
            assertEquals(7, second.user().getOrThrow().id)
            assertEquals(1, requests)
        }
    }

    @Test
    fun replacingAnAccountInvalidatesThePreviousProfileAcrossScopes() = runTest {
        release.complete(Unit)
        withApi { first, _ ->
            assertEquals(7, first.logIn("test7@example.invalid", "sample").getOrThrow().id)
        }
        withApi(accountId = 8) { first, second ->
            assertEquals(8, first.logIn("test8@example.invalid", "other").getOrThrow().id)
            assertEquals(8, second.user().getOrThrow().id)
            assertEquals(8L, cache.get()?.userId)
            assertEquals(8, users.get()?.id)
            second.clear()
            assertTrue(first.user().isFailure)
            assertNull(users.get())
        }
    }

    @Test
    fun concurrentFeaturesShareOneRefresh() = runTest {
        cache.set(expired())
        withApi { first, second ->
            val one = async { first.updateToken().getOrThrow() }
            waiting.await()
            val two = async { second.updateToken().getOrThrow() }
            release.complete(Unit)
            assertEquals(one.await(), two.await())
            assertEquals(1, requests)
            assertEquals(7, first.auth().getOrThrow().id)
            second.clear()
            assertNull(cache.get())
            assertNull(users.get())
        }
    }

    @Test
    fun lateRefreshCannotRestoreClearedCredentials() = runTest {
        cache.set(expired())
        withApi { first, second ->
            val refresh = async { first.updateToken() }
            waiting.await()
            second.clear()
            release.complete(Unit)
            assertTrue(refresh.await().isFailure)
            assertNull(cache.get())
        }
    }
}
