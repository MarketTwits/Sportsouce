package com.markettwits.sportsouce.auth.flow.internal.sign_in.domain

import com.markettwits.sportsouce.auth.cloud.model.common.AuthException
import kotlinx.browser.window
import kotlinx.coroutines.CompletableDeferred
import org.khronos.webgl.Uint8Array
import org.koin.dsl.module

internal actual val vkSignInModule = module {
    single<VkSignInProvider> { WebVkSignInProvider() }
}

internal class WebVkSignInProvider : VkSignInProvider {
    override suspend fun authorize(client: VkClient): String? {
        val state = randomString()
        val verifier = randomString()
        val options = js("({})")
        options.app = client.id.toInt()
        options.redirectUrl = client.redirectUri
        options.scope = VK_SCOPE
        options.state = state
        options.codeVerifier = verifier
        options.mode = ConfigAuthMode.InNewWindow
        options.responseMode = ConfigResponseMode.Callback
        Config.init(options)

        val response = login(state) ?: return null
        val completion = CompletableDeferred<Result<String>>()
        Auth.exchangeCode(response.code, response.deviceId, verifier).then({ tokens: dynamic ->
            val token = tokens?.access_token as? String
            if (tokens?.error == null && tokens?.state == state && !token.isNullOrBlank()) {
                completion.complete(Result.success(token))
            } else {
                completion.complete(Result.failure(vkAuthError()))
            }
        }, { _: dynamic -> completion.complete(Result.failure(vkAuthError())) })
        return awaitVkAuthorization(timeoutMillis = 30_000) { completion.await() }
    }

    private class Code(val code: String, val deviceId: String)

    private suspend fun login(state: String): Code? {
        val completion = CompletableDeferred<Result<Code?>>()
        Auth.login().then({ result: dynamic ->
            val code = result?.code as? String
            val device = result?.device_id as? String
            if (result?.state == state && !code.isNullOrBlank() && !device.isNullOrBlank()) {
                completion.complete(Result.success(Code(code, device)))
            } else {
                completion.complete(Result.failure(vkAuthError()))
            }
        }, { error: dynamic ->
            val result = when (error?.code) {
                AuthErrorCode.NewTabHasBeenClosed -> Result.success(null)
                AuthErrorCode.AuthorizationFailed -> {
                    if (error.error_description == JSON.stringify("access_denied")) Result.success(null)
                    else Result.failure(vkAuthError())
                }
                AuthErrorCode.CannotCreateNewTab ->
                    Result.failure(AuthException("Разрешите всплывающие окна для входа через VK ID."))
                else -> Result.failure(vkAuthError())
            }
            completion.complete(result)
        })
        return try {
            awaitVkAuthorization { completion.await() }
        } finally {
            if (!completion.isCompleted) {
                // In @vkid/sdk 2.6.5 close() alone leaves the singleton polling the next popup.
                Auth.unsubscribe?.call(Auth)
                Auth.close?.call(Auth)
            }
        }
    }

    private fun randomString(): String {
        val bytes = Uint8Array(32)
        window.asDynamic().crypto.getRandomValues(bytes)
        return ByteArray(bytes.length) { index -> bytes.asDynamic()[index].unsafeCast<Int>().toByte() }.toPkceString()
    }
}
