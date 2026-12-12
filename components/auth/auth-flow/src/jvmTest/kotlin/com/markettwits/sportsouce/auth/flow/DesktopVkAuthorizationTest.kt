package com.markettwits.sportsouce.auth.flow

import com.markettwits.sportsouce.auth.cloud.model.common.AuthException
import com.markettwits.sportsouce.auth.flow.internal.sign_in.domain.VkClient
import com.markettwits.sportsouce.auth.flow.internal.sign_in.domain.awaitDesktopVkCode
import com.markettwits.sportsouce.auth.flow.internal.sign_in.domain.toPkceString
import io.ktor.http.parseQueryString
import java.net.ConnectException
import java.net.HttpURLConnection
import java.net.URI
import java.security.MessageDigest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout

class DesktopVkAuthorizationTest {
    @Test
    fun cancellingSignInClosesTheListener() = runBlocking {
        val callback = CompletableDeferred<String>()
        val job = launch {
            awaitDesktopVkCode(VkClient("42", "https://sportsauce.ru/")) { uri ->
                val state = assertNotNull(parseQueryString(uri.rawQuery)["state"])
                val port = state.split('_')[1]
                callback.complete("http://127.0.0.1:$port/oauth/vk?state=$state&error=access_denied")
            }
        }
        val url = withTimeout(10_000) { callback.await() }
        job.cancelAndJoin()
        assertFailsWith<ConnectException> { request(url) }
        Unit
    }

    @Test
    fun loopbackIgnoresUnrelatedRequestsAndReturnsTheMatchingCode() = runBlocking {
        var challenge: String? = null
        val code = withTimeout(10_000) {
            awaitDesktopVkCode(VkClient("42", "https://dev.sportsauce.ru/")) { uri ->
                val params = parseQueryString(uri.rawQuery)
                assertEquals("https://dev.sportsauce.ru/", params["redirect_uri"])
                challenge = params["code_challenge"]
                val state = assertNotNull(params["state"])
                assertTrue(Regex("d_[0-9]{4,5}_[A-Za-z0-9_-]{43}").matches(state))
                val port = state.split('_')[1]
                val base = "http://127.0.0.1:$port/oauth/vk"
                assertEquals(404, request("$base/other?state=$state"))
                assertEquals(400, request("$base?state=other&code=wrong&device_id=device"))
                assertEquals(200, request("$base?state=$state&code=expected&device_id=device"))
                assertEquals(400, request("$base?state=$state&code=repeated&device_id=device"))
            }
        }
        assertNotNull(code)
        assertEquals("https://dev.sportsauce.ru/", code.redirectUri)
        assertEquals("expected", code.code)
        assertEquals("device", code.deviceId)
        val digest = MessageDigest.getInstance("SHA-256").digest(code.verifier.encodeToByteArray())
        assertEquals(challenge, digest.toPkceString())
    }

    @Test
    fun loopbackDistinguishesDenialFromAnInvalidResponse() = runBlocking {
        suspend fun attempt(query: String, status: Int) = withTimeout(10_000) {
            awaitDesktopVkCode(VkClient("42", "https://sportsauce.ru/")) { uri ->
                val state = assertNotNull(parseQueryString(uri.rawQuery)["state"])
                val port = state.split('_')[1]
                assertEquals(status, request("http://127.0.0.1:$port/oauth/vk?state=$state&$query"))
            }
        }
        assertNull(attempt("error=access_denied", 200))
        assertFailsWith<AuthException> { attempt("code=incomplete", 400) }
        Unit
    }

    private fun request(url: String): Int {
        val connection = URI.create(url).toURL().openConnection() as HttpURLConnection
        connection.connectTimeout = 2_000
        connection.readTimeout = 2_000
        return try {
            connection.responseCode
        } finally {
            connection.disconnect()
        }
    }
}
