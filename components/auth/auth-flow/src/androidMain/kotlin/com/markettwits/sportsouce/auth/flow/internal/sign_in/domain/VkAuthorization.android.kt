package com.markettwits.sportsouce.auth.flow.internal.sign_in.domain

import android.content.Intent
import com.markettwits.activityholder.CurrentActivityHolder
import com.markettwits.sportsouce.auth.cloud.VkIdTokenApi
import com.markettwits.sportsouce.auth.cloud.model.common.AuthException
import com.markettwits.sportsouce.auth.flow.api.VkAuthTabActivity
import com.markettwits.sportsouce.auth.flow.api.VkSignIn
import com.vk.id.AccessToken
import com.vk.id.VKIDAuthFail
import com.vk.id.auth.VKIDAuthCallback
import com.vk.id.auth.VKIDAuthParams
import kotlinx.coroutines.CompletableDeferred
import org.koin.dsl.module

internal actual val vkSignInModule = module {
    single<VkSignInProvider> {
        VkSignIn.sdk?.let { NativeVkSignInProvider(it.clientId, it::authorize) }
            ?: BrowserVkSignInProvider(get())
    }
}

internal class NativeVkSignInProvider(
    clientId: String,
    private val launch: suspend (VKIDAuthCallback, VKIDAuthParams) -> Unit,
) : VkSignInProvider {
    override val nativeClient = VkClient(clientId, "vk$clientId://vk.ru/blank.html")

    override suspend fun authorize(client: VkClient): String? {
        check(client.id == nativeClient.id)
        val result = CompletableDeferred<Result<String?>>()
        val callback = object : VKIDAuthCallback {
            override fun onAuth(accessToken: AccessToken) {
                result.complete(Result.success(accessToken.token))
            }

            override fun onFail(fail: VKIDAuthFail) {
                val response = when (fail) {
                    is VKIDAuthFail.Canceled -> Result.success(null)
                    is VKIDAuthFail.NoBrowserAvailable ->
                        Result.failure(AuthException("Установите ВКонтакте или браузер для входа через VK ID."))
                    else -> Result.failure(vkAuthError())
                }
                result.complete(response)
            }
        }
        return awaitVkAuthorization {
            launch(callback, VKIDAuthParams {
                // Leave oAuth unset so the SDK can choose a trusted app before the browser.
                useOAuthProviderIfPossible = true
                scopes = VK_SCOPE.split(" ").toSet()
            })
            result.await()
        }
    }
}

private class BrowserVkSignInProvider(private val tokenApi: VkIdTokenApi) : VkSignInProvider {
    override suspend fun authorize(client: VkClient): String? {
        val activity = CurrentActivityHolder.getCurrentActivity()
            ?: throw AuthException("Не удалось открыть VK ID.")
        val request = client.newAuthorization("a_")
        val code = VkBrowserCallback.await(request) {
            activity.startActivity(
                Intent(activity, VkAuthTabActivity::class.java).putExtra(VkAuthTabActivity.ATTEMPT, request.state)
            )
        }
        return code?.let { tokenApi.exchangeCode(it) }
    }
}
