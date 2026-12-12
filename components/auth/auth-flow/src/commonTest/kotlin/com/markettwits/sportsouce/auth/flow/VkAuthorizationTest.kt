package com.markettwits.sportsouce.auth.flow

import com.markettwits.sportsouce.auth.cloud.model.common.AuthException
import com.markettwits.sportsouce.auth.cloud.model.sign_in.response.VkLoginConfig
import com.markettwits.sportsouce.auth.flow.internal.sign_in.domain.VkAuthorization
import com.markettwits.sportsouce.auth.flow.internal.sign_in.domain.awaitVkAuthorization
import com.markettwits.sportsouce.auth.flow.internal.sign_in.domain.toVkClient
import io.ktor.http.Url
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonPrimitive

class VkAuthorizationTest {
    private val redirectUri = "https://sportsauce.ru/"
    private val authorization = VkAuthorization("42", redirectUri, "active-state", "test-verifier", "test-challenge")

    @Test
    fun redirectMustMatchTheSelectedWebsiteExactly() {
        for (site in listOf("https://sportsauce.ru", "https://dev.sportsauce.ru")) {
            for (redirect in listOf(site, "$site/")) {
                val client = VkLoginConfig(JsonPrimitive(42), redirect).toVkClient(site)
                assertEquals("$site/", client.redirectUri)
                assertEquals("42", client.id)
            }
        }
        for (redirect in listOf(null, "https://dev.sportsauce.ru", "http://sportsauce.ru/",
            "https://sportsauce.ru.example/", "https://sportsauce.ru@other.example/", "${redirectUri}other",
            "$redirectUri?next=external", "$redirectUri#ignored")) {
            assertFailsWith<AuthException> { VkLoginConfig(JsonPrimitive("42"), redirect).toVkClient(redirectUri) }
        }
        assertFailsWith<AuthException> { VkLoginConfig(JsonPrimitive("0"), redirectUri).toVkClient(redirectUri) }
    }

    @Test
    fun usesTheWebsiteScopesAndCodeChallenge() {
        val url = Url(authorization.url)
        assertEquals("id.vk.ru", url.host)
        assertEquals(redirectUri, url.parameters["redirect_uri"])
        assertEquals("phone email", url.parameters["scope"])
        assertEquals("code", url.parameters["response_type"])
        assertEquals("s256", url.parameters["code_challenge_method"])
        assertEquals("test-challenge", url.parameters["code_challenge"])
        assertNull(url.parameters["code_verifier"])
    }

    @Test
    fun acceptsOnlyThePendingAttemptAndPreservesTheDeviceId() {
        assertNull(authorization.receive("state=other&code=code&device_id=device"))
        assertNull(authorization.receive("state=active-state&state=other&code=code&device_id=device"))
        val result = authorization.receive("state=active-state&code=code&device_id=device")
        val code = assertNotNull(assertNotNull(result).getOrThrow())
        assertEquals("device", code.deviceId)
        assertEquals("test-verifier", code.verifier)
    }

    @Test
    fun ignoresMalformedAndOversizedCallbacksWithoutLosingTheAttempt() {
        val query = "state=active-state&code=ok&device_id=device"
        for (invalid in listOf("%", "%0", "%zz", "x".repeat(8192), "&state=other")) {
            assertNull(authorization.receive(query + invalid))
        }
        val valid = authorization.receive("state=active-state&code=a%2Bb%3D&device_id=device")
        assertEquals("a+b=", assertNotNull(valid).getOrThrow()?.code)
    }

    @Test
    fun acceptsFullAuthTabResponseButRejectsDuplicateFields() {
        val query = "state=active-state&code=a%2Bb&device_id=device&expires_in=600&type=code&ext_id=extra"
        val code = assertNotNull(authorization.receive(query)).getOrThrow()
        assertEquals("a+b", assertNotNull(code).code)
        assertNull(authorization.receive("$query&state=other"))
        assertTrue(assertNotNull(authorization.receive("$query&code=other")).isFailure)
        assertTrue(assertNotNull(authorization.receive("$query&device_id=other")).isFailure)
        assertNull(authorization.receive(query + "&extra=1".repeat(32)))
    }

    @Test
    fun timesOutWhenTheBrowserDoesNotReturn() = runTest {
        assertFailsWith<AuthException> {
            awaitVkAuthorization<String> { awaitCancellation() }
        }
    }

    @Test
    fun distinguishesDenialFromAnIncompleteCallback() {
        val denied = authorization.receive("state=active-state&error=access_denied")
        assertNull(assertNotNull(denied).getOrThrow())
        val missingDevice = authorization.receive("state=active-state&code=code")
        assertTrue(assertNotNull(missingDevice).isFailure)
        val mixed = authorization.receive("state=active-state&code=x&error=access_denied")
        assertTrue(assertNotNull(mixed).isFailure)
    }
}
