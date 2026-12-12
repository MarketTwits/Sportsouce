package com.markettwits.sportsouce.auth.cloud

import com.markettwits.core_cloud.provider.defaultHttpClientEngine
import com.markettwits.sportsouce.auth.cloud.model.common.AuthException
import io.ktor.client.HttpClient
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.request.forms.FormDataContent
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.Parameters
import io.ktor.http.isSuccess
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

class VkIdTokenApi internal constructor(private val client: HttpClient) {
    constructor() : this(HttpClient(defaultHttpClientEngine()) {
        followRedirects = false
        install(HttpTimeout) { requestTimeoutMillis = 30_000 }
    })

    internal fun close() = client.close()

    private val json = Json { ignoreUnknownKeys = true }

    suspend fun exchangeCode(authorization: VkAuthorizationCode): String {
        val response = client.post("https://id.vk.ru/oauth2/auth") {
            setBody(FormDataContent(Parameters.build {
                append("grant_type", "authorization_code")
                append("client_id", authorization.clientId)
                append("redirect_uri", authorization.redirectUri)
                append("device_id", authorization.deviceId)
                append("code_verifier", authorization.verifier)
                append("state", authorization.state)
                append("code", authorization.code)
            }))
        }
        if (response.status.isSuccess()) {
            val payload = json.decodeFromString<TokenResponse>(response.bodyAsText())
            if (payload.error == null && payload.state == authorization.state && !payload.accessToken.isNullOrBlank()) {
                return payload.accessToken
            }
        }
        throw AuthException("VK ID не подтвердил вход. Попробуйте ещё раз.")
    }

    @Serializable
    private class TokenResponse(
        @SerialName("access_token") val accessToken: String? = null,
        val state: String? = null,
        val error: String? = null,
    )
}

class VkAuthorizationCode(
    val clientId: String,
    val redirectUri: String,
    val code: String,
    val deviceId: String,
    val verifier: String,
    val state: String,
)
