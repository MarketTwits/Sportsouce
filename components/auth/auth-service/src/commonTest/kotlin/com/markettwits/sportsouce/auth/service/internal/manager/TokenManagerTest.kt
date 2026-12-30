package com.markettwits.sportsouce.auth.service.internal.manager

import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

@OptIn(ExperimentalEncodingApi::class)
class TokenManagerTest {
    @Test
    fun expirationUsesEpochSecondsAndExcludesTheBoundary() {
        val now = kotlin.time.Clock.System.now().epochSeconds
        kotlin.test.assertFalse(TokenManagerBase().isValidUntil(now - 1))
        kotlin.test.assertFalse(TokenManagerBase().isValidUntil(now))
        kotlin.test.assertTrue(TokenManagerBase().isValidUntil(now + 60))
    }

    private val tokenManager = TokenManagerBase()

    @Test
    fun rejectsTruncatedAndExtraTokenSections() {
        val payload = tokenWithPayload("""{"userId":42,"role":"user","iat":100,"exp":200}""").split('.')[1]
        for (invalid in listOf("", "header", "header.$payload", ".$payload.s", "h..s", "h.$payload.", "h.$payload.s.x")) {
            assertFailsWith<IllegalArgumentException> { tokenManager.decode(invalid) }
        }
    }

    private val expectedPayload = Payload(userId = 42, role = "user", iat = 100, exp = 200)

    @Test
    fun decodesTokenWithSessionIdAndAdditionalClaims() {
        val token = tokenWithPayload(
            """{"userId":42,"role":"user","sid":"stub???","iat":100,"exp":200,"aud":"app"}""",
        )

        assertEquals(expectedPayload, tokenManager.decode(token))
    }

    @Test
    fun decodesTokenWithoutSessionId() {
        val token = tokenWithPayload("""{"userId":42,"role":"user","iat":100,"exp":200}""")

        assertEquals(expectedPayload, tokenManager.decode(token))
    }

    private fun tokenWithPayload(payload: String): String {
        val encodedPayload = Base64.UrlSafe.withPadding(Base64.PaddingOption.ABSENT)
            .encode(payload.encodeToByteArray())
        return "header.$encodedPayload.signature"
    }
}
