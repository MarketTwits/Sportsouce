package com.markettwits.sportsouce.auth.flow

import com.markettwits.buildkonfig.SportsauceEnvironment
import com.markettwits.sportsouce.auth.cloud.model.common.AuthException
import com.markettwits.sportsouce.auth.cloud.model.sign_in.response.User
import com.markettwits.sportsouce.auth.flow.internal.sign_in.domain.NativeVkSignInProvider
import com.markettwits.sportsouce.auth.flow.internal.sign_in.domain.SignInUseCaseBase
import com.markettwits.sportsouce.auth.service.api.AuthDataSource
import com.vk.id.AccessToken
import com.vk.id.VKIDAuthFail
import com.vk.id.VKIDUser
import com.vk.id.auth.VKIDAuthCallback
import com.vk.id.auth.VKIDAuthParams
import java.lang.reflect.Proxy
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.test.runTest

class NativeVkSignInTest {
    private fun token() = AccessToken(
        token = "test-vk-token",
        userID = 42L,
        expireTime = -1,
        userData = VKIDUser("Иван", "Иванов"),
        scopes = setOf("phone", "email"),
    )

    @Test
    fun nativeLoginPrefersAnInstalledProviderAndSkipsWebsiteConfig() = runTest {
        val provider = NativeVkSignInProvider("42") { callback, params ->
            assertEquals(VKIDAuthParams {
                useOAuthProviderIfPossible = true
                scopes = setOf("phone", "email")
            }, params)
            callback.onAuth(token())
        }
        val unused = Proxy.newProxyInstance(
            AuthDataSource::class.java.classLoader, arrayOf(AuthDataSource::class.java)
        ) { _, method, _ -> error("Unexpected call to ${method.name}") } as AuthDataSource
        val calls = mutableListOf<String>()
        val auth = object : AuthDataSource by unused {
            override suspend fun logInWithVk(vkAccessToken: String): Result<User> {
                calls += vkAccessToken
                return Result.success(User(
                    id = 42, name = "Иван", surname = "Иванов", address = null, age = null, birthday = "",
                    commentForAddress = null, createdAt = "", instagram = null, number = "", photoId = null,
                    sex = "", team = null, telegram = null, vk = null, whatsapp = null,
                ))
            }
        }
        val useCase = SignInUseCaseBase(auth, provider, SportsauceEnvironment.Dev)
        val client = useCase.prepareVkSignIn().getOrThrow()
        assertEquals("vk42://vk.ru/blank.html", client.redirectUri)
        val user = useCase.signInWithVk(client) { calls += "approved" }.getOrThrow()
        assertEquals(42, user?.id)
        assertEquals(listOf("approved", "test-vk-token"), calls)
    }

    @Test
    fun cancellationDoesNotStartAnotherFlowAndLateCallbacksCannotCompleteARetry() = runTest {
        val callbacks = mutableListOf<VKIDAuthCallback>()
        val provider = NativeVkSignInProvider("42") { callback, _ -> callbacks += callback }
        val first = async(start = CoroutineStart.UNDISPATCHED) { provider.authorize(provider.nativeClient) }
        first.cancelAndJoin()
        val second = async(start = CoroutineStart.UNDISPATCHED) { provider.authorize(provider.nativeClient) }
        callbacks.first().onAuth(token())
        assertTrue(second.isActive)
        callbacks.last().onFail(VKIDAuthFail.Canceled("cancel"))
        assertNull(second.await())
        assertEquals(2, callbacks.size)
    }

    @Test
    fun failedAuthorizationDoesNotExposeSdkDetails() = runTest {
        val provider = NativeVkSignInProvider("42") { callback, _ ->
            callback.onFail(VKIDAuthFail.FailedOAuthState("private-state"))
        }
        val failure = assertFailsWith<AuthException> { provider.authorize(provider.nativeClient) }
        assertTrue("private-state" !in failure.exception)
    }
}
