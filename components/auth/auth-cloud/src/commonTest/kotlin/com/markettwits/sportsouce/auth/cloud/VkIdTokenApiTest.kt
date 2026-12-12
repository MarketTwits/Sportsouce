package com.markettwits.sportsouce.auth.cloud

import com.markettwits.sportsouce.auth.cloud.model.common.AuthException
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.forms.FormDataContent
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.parseQueryString
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlinx.coroutines.test.runTest

class VkIdTokenApiTest {
    private val request = VkAuthorizationCode(
        "42", "https://sportsauce.ru/", "code+=", "device", "verifier", "attempt",
    )

    @Test
    fun sendsTheCodeAndVerifierOnlyInThePostBody() = runTest {
        val token = exchange("""{"state":"attempt","access_token":"token","expires_in":3600}""")
        assertEquals("token", token)
    }

    @Test
    fun rejectsMismatchedOrAmbiguousResponses() = runTest {
        for (body in listOf(
            """{"access_token":"token"}""",
            """{"state":"another","access_token":"token"}""",
            """{"state":"attempt","access_token":" "}""",
            """{"state":"attempt","access_token":"token","error":"invalid_grant"}""",
        )) {
            assertFailsWith<AuthException> { exchange(body) }
        }
        assertFailsWith<AuthException> {
            exchange("""{"state":"attempt","access_token":"token"}""", HttpStatusCode.BadRequest)
        }
    }

    private suspend fun exchange(body: String, status: HttpStatusCode = HttpStatusCode.OK): String {
        val api = VkIdTokenApi(HttpClient(MockEngine { call ->
            assertEquals(HttpMethod.Post, call.method)
            assertEquals("https://id.vk.ru/oauth2/auth", call.url.toString())
            val form = parseQueryString((call.body as FormDataContent).bytes().decodeToString())
            assertEquals("authorization_code", form["grant_type"])
            assertEquals(request.clientId, form["client_id"])
            assertEquals(request.redirectUri, form["redirect_uri"])
            assertEquals(request.deviceId, form["device_id"])
            assertEquals(request.verifier, form["code_verifier"])
            assertEquals(request.state, form["state"])
            assertEquals(request.code, form["code"])
            respond(body, status)
        }))
        return try {
            api.exchangeCode(request)
        } finally {
            api.close()
        }
    }
}
