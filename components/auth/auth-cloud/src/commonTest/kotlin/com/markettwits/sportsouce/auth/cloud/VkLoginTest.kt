package com.markettwits.sportsouce.auth.cloud

import com.markettwits.core_cloud.provider.HttpClientProvider
import com.markettwits.sportsouce.auth.cloud.model.common.AuthException
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse

class VkLoginTest {
    @Test
    fun sendsAccessTokenUnchangedAndDoesNotBlameContactsWhenRejected() = runTest {
        val client = HttpClient(MockEngine { request ->
            assertEquals(HttpMethod.Patch, request.method)
            assertEquals("/authentication/vk-login", request.url.encodedPath)
            assertEquals("""{"access_token":"sdk.token+/="}""", (request.body as TextContent).text)
            respond("""{"message":"Invalid access token"}""", HttpStatusCode.BadRequest)
        }) {
            expectSuccess = true
            install(ContentNegotiation) { json() }
        }
        try {
            val api = SportSauceNetworkAuthApi(object : HttpClientProvider {
                override fun provide(loggerEnabled: Boolean): HttpClient {
                    assertFalse(loggerEnabled)
                    return client
                }

                override fun json() = Json
            })
            val error = assertFailsWith<AuthException> { api.signInWithVk("sdk.token+/=") }
            assertEquals("Не удалось завершить вход через VK ID. Попробуйте ещё раз или войдите по паролю.", error.exception)
        } finally {
            client.close()
        }
    }
}
