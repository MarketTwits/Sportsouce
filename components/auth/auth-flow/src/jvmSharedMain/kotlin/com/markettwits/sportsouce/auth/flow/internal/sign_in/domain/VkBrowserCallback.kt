package com.markettwits.sportsouce.auth.flow.internal.sign_in.domain

import com.markettwits.sportsouce.auth.cloud.VkAuthorizationCode
import kotlinx.coroutines.CompletableDeferred

// Android launches and receives callbacks on the main thread. Keep the verifier in memory only.
internal object VkBrowserCallback {
    private class Attempt(val request: VkAuthorization) {
        val result = CompletableDeferred<Result<VkAuthorizationCode?>>()
    }

    private var pending: Attempt? = null

    suspend fun await(request: VkAuthorization, launch: () -> Unit): VkAuthorizationCode? {
        check(pending == null)
        val attempt = Attempt(request)
        pending = attempt
        return try {
            launch()
            awaitVkAuthorization { attempt.result.await() }
        } finally {
            pending = null
        }
    }

    fun url(state: String): String? = pending?.request?.takeIf { it.state == state }?.url

    fun receive(query: String): Boolean {
        val attempt = pending ?: return false
        val response = attempt.request.receive(query) ?: return false
        return attempt.result.complete(response)
    }

    fun close(state: String, error: Exception? = null) {
        val attempt = pending?.takeIf { it.request.state == state } ?: return
        attempt.result.complete(if (error == null) Result.success(null) else Result.failure(error))
    }
}
