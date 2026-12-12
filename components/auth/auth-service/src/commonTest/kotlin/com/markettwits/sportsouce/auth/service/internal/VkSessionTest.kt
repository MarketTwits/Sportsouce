package com.markettwits.sportsouce.auth.service.internal

import com.markettwits.cahce.InMemoryCache
import com.markettwits.core_cloud.provider.HttpClientProvider
import com.markettwits.sportsouce.auth.cloud.SportSauceNetworkAuthApi
import com.markettwits.sportsouce.auth.cloud.model.sign_in.response.User
import com.markettwits.sportsouce.auth.service.internal.database.data.entities.CredentialRealmCache
import com.markettwits.sportsouce.auth.service.internal.database.data.store.AuthCacheDataSource
import com.markettwits.sportsouce.auth.service.internal.manager.Payload
import com.markettwits.sportsouce.auth.service.internal.manager.TokenManager
import com.markettwits.sportsouce.auth.service.internal.mapper.SignInRemoteToCacheMapper
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.request.url
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.OutgoingContent
import io.ktor.http.encodedPath
import io.ktor.serialization.kotlinx.json.json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

class VkSessionTest {
    @Test
    fun vkCreatesAnAppSessionAndRefreshesItWithoutAPassword() = runTest {
        withFixture {
            val config = dataSource.vkLoginConfig()
            assertEquals("42", config.appId)
            assertEquals("https://sportsauce.ru", config.redirectUri)
            login()
            assertNull(credentials.read().password)
            assertEquals("initial-app-token", dataSource.updateToken().getOrThrow())
            now = 1
            assertEquals("renewed-app-token", dataSource.updateToken().getOrThrow())
            assertEquals("app-refresh-token", credentials.read().refreshToken)
            assertEquals(
                listOf("/authentication/vk-config", "/authentication/vk-login", "/authentication", "/authentication/refresh"),
                calls,
            )
        }
    }

    @Test
    fun concurrentRequestsShareTheRotatedRefreshToken() = runTest {
        withFixture {
            rotatedToken = "rotated"
            login()
            now = 1
            val tokens = coroutineScope {
                List(3) { async { dataSource.updateToken().getOrThrow() } }.awaitAll()
            }
            assertEquals(List(3) { "renewed-app-token" }, tokens)
            assertEquals("rotated", credentials.read().refreshToken)
            assertEquals(1, calls.count { it == "/authentication/refresh" })
        }
    }

    @Test
    fun invalidProfileDoesNotCreateASession() = runTest {
        withFixture {
            failProfile = true
            assertLoginRejected()
        }
    }

    @Test
    fun failedProfileWriteRollsBackBothStores() = runTest {
        withFixture {
            failCache = true
            assertLoginRejected()
        }
    }

    @Test
    fun rejectedRefreshClearsCredentialsAndNotifiesTheProfile() = runTest {
        for (status in listOf(HttpStatusCode.Unauthorized, HttpStatusCode.Forbidden)) {
            withFixture {
                login()
                now = 1
                refreshStatus = status
                val cleared = async(start = CoroutineStart.UNDISPATCHED) { dataSource.observeUser().first() }
                assertTrue(dataSource.updateToken().isFailure)
                assertNull(cleared.await())
                assertTrue(dataSource.cachedUserId().isFailure)
                assertTrue(dataSource.user().isFailure)
            }
        }
    }

    @Test
    fun temporaryServiceErrorKeepsTheSessionForRetry() = runTest {
        withFixture {
            login()
            now = 1
            refreshStatus = HttpStatusCode.ServiceUnavailable
            assertRefreshRejectedWithoutChanges()
            refreshStatus = HttpStatusCode.OK
            assertEquals("renewed-app-token", dataSource.updateToken().getOrThrow())
        }
    }

    @Test
    fun anotherUsersTokenCannotCreateOrReplaceTheSession() = runTest {
        withFixture {
            initialUserId = 99
            assertLoginRejected()
            initialUserId = user.id
            login()
            now = 1
            renewedUserId = 99
            rotatedToken = "must-not-be-saved"
            assertRefreshRejectedWithoutChanges()
        }
    }

    @Test
    fun expiredTokensCannotCreateOrReplaceTheSession() = runTest {
        withFixture {
            now = 1
            assertLoginRejected()
            now = 0
            login()
            now = 2
            assertRefreshRejectedWithoutChanges()
        }
    }

    private suspend fun withFixture(test: suspend Fixture.() -> Unit) {
        val fixture = Fixture()
        try {
            fixture.test()
        } finally {
            fixture.client.close()
        }
    }

    private inner class Fixture {
        var rotatedToken: String? = null
        var failProfile = false
        var failCache = false
        var initialUserId = user.id
        var renewedUserId = user.id
        var refreshStatus = HttpStatusCode.OK
        val calls = mutableListOf<String>()
        private val json = Json { ignoreUnknownKeys = true }
        val client = HttpClient(MockEngine { request ->
            calls += request.url.encodedPath
            when (request.url.encodedPath) {
                "/authentication/vk-config" -> respond("""{"clientId":"42","redirectUri":"https://sportsauce.ru"}""")
                "/authentication/vk-login" -> {
                    assertEquals(HttpMethod.Patch, request.method)
                    val body = (request.body as OutgoingContent.ByteArrayContent).bytes().decodeToString()
                    assertEquals("vk-token", json.parseToJsonElement(body).jsonObject["access_token"]?.jsonPrimitive?.content)
                    respond("""{"accessToken":"initial-app-token","refreshToken":"app-refresh-token"}""")
                }
                "/authentication" -> {
                    assertEquals("Bearer initial-app-token", request.headers[HttpHeaders.Authorization])
                    respond(if (failProfile) "{}" else json.encodeToString(User.serializer(), user))
                }
                "/authentication/refresh" -> {
                    assertEquals(HttpMethod.Get, request.method)
                    assertEquals("Bearer app-refresh-token", request.headers["Refresh"])
                    if (refreshStatus != HttpStatusCode.OK) return@MockEngine respond("{}", refreshStatus)
                    respond(buildJsonObject {
                        put("accessToken", "renewed-app-token")
                        rotatedToken?.let { put("refreshToken", it) }
                    }.toString())
                }
                else -> error("Unexpected endpoint")
            }
        }) {
            expectSuccess = true
            install(ContentNegotiation) { json(json) }
            defaultRequest { url("https://sportsauce.example/") }
        }
        private val provider = object : HttpClientProvider {
            override fun provide(loggerEnabled: Boolean) = client
            override fun json() = json
        }
        val credentials = TestAuthCache()
        private val profile = object : InMemoryCache<User>() {
            override suspend fun set(key: Any, value: User) {
                super.set(key, value)
                if (failCache) error("Profile storage unavailable")
            }
        }
        var now = 0L
        val dataSource = BaseAuthDataSource(
            SportSauceNetworkAuthApi(provider),
            SignInRemoteToCacheMapper(),
            profile,
            object : TokenManager {
                override fun decode(token: String) = when (token) {
                    "initial-app-token" -> Payload(initialUserId, "user", 0, 1)
                    "renewed-app-token" -> Payload(renewedUserId, "user", 0, 2)
                    else -> error("Unexpected token")
                }
                override fun isValid(expiry: Long) = expiry > now
            },
            credentials,
        )

        suspend fun login() {
            assertEquals(user, dataSource.logInWithVk("vk-token").getOrThrow())
        }

        suspend fun assertLoginRejected() {
            assertTrue(dataSource.logInWithVk("vk-token").isFailure)
            assertTrue(dataSource.cachedUserId().isFailure)
            assertNull(profile.get())
        }

        suspend fun assertRefreshRejectedWithoutChanges() {
            val before = credentials.read()
            assertTrue(dataSource.updateToken().isFailure)
            assertEquals(before, credentials.read())
            assertEquals(user, dataSource.user().getOrThrow())
        }
    }

    private class TestAuthCache : AuthCacheDataSource {
        private var value: CredentialRealmCache? = null
        override suspend fun write(data: CredentialRealmCache) { value = data }
        override suspend fun updatePassword(password: String) = error("Unexpected password update")
        override suspend fun read(): CredentialRealmCache = checkNotNull(value)
        override suspend fun clearAll() { value = null }
    }

    private val user = User(
        id = 42, name = "Иван", surname = "Иванов", birthday = "",
        address = null, age = null, commentForAddress = null, createdAt = "",
        instagram = null, number = "79131234567", photoId = null, sex = "Мужской",
        team = null, telegram = null, vk = null, whatsapp = null,
    )
}
