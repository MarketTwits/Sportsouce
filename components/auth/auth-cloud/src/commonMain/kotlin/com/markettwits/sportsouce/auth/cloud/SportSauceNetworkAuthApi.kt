package com.markettwits.sportsouce.auth.cloud

import com.markettwits.core_cloud.provider.HttpClientProvider
import com.markettwits.core_cloud.provider.requireServiceSuccess
import com.markettwits.sportsouce.auth.cloud.model.change.ChangeProfileInfoRequest
import com.markettwits.sportsouce.auth.cloud.model.change.ChangeProfileInfoResponse
import com.markettwits.sportsouce.auth.cloud.model.common.AuthException
import com.markettwits.sportsouce.auth.cloud.model.reset.ResetPasswordResponse
import com.markettwits.sportsouce.auth.cloud.model.sign_in.request.SignInRequest
import com.markettwits.sportsouce.auth.cloud.model.sign_in.request.VkSignInRequest
import com.markettwits.sportsouce.auth.cloud.model.sign_in.response.RefreshedSessionResponse
import com.markettwits.sportsouce.auth.cloud.model.sign_in.response.SignInResponseSuccess
import com.markettwits.sportsouce.auth.cloud.model.sign_in.response.User
import com.markettwits.sportsouce.auth.cloud.model.sign_in.response.VkLoginConfig
import com.markettwits.sportsouce.auth.cloud.model.sign_in.response.VkSessionResponse
import com.markettwits.sportsouce.auth.cloud.model.sign_up.SignUpRequest
import com.markettwits.sportsouce.auth.cloud.model.sign_up.SignUpResponse
import io.ktor.client.call.*
import io.ktor.client.plugins.ClientRequestException
import io.ktor.client.request.*
import io.ktor.http.*
import kotlinx.serialization.json.decodeFromJsonElement

class SportSauceNetworkAuthApi(
    private val httpClient: HttpClientProvider
) {
    private val json = httpClient.json()

    private val client = httpClient.provide(loggerEnabled = false)

    suspend fun changeProfileInfo(
        profile: ChangeProfileInfoRequest,
        token: String
    ): ChangeProfileInfoResponse {
        val response = client.put("user/${profile.id}") {
            contentType(ContentType.Application.Json)
            headers {
                append(HttpHeaders.Authorization, "Bearer $token")
            }
            setBody(profile)
        }
        val payload = json.parseToJsonElement(response.body())
        payload.requireServiceSuccess("Не удалось сохранить данные профиля")
        return json.decodeFromJsonElement(payload)
    }

    suspend fun resetPassword(email: String): ResetPasswordResponse {
        val response = client.post("authentication/reset-password") {
            contentType(ContentType.Application.Json)
            setBody(mapOf("email" to email))
        }
        return json.decodeFromString(response.body())
    }

    suspend fun register(signUpRequest: SignUpRequest): SignUpResponse {
        val response = client.post("authentication/register") {
            contentType(ContentType.Application.Json)
            setBody(signUpRequest)
        }
        return json.decodeFromString(response.body())
    }

    suspend fun signIn(signInRequest: SignInRequest): SignInResponseSuccess {
        val response = client.post("authentication/log-in") {
            contentType(ContentType.Application.Json)
            setBody(signInRequest)
        }
        return json.decodeFromString(response.body())
    }

    suspend fun vkLoginConfig(): VkLoginConfig =
        json.decodeFromString(client.get("authentication/vk-config").body<String>())

    suspend fun signInWithVk(vkAccessToken: String): VkSessionResponse {
        val response = try {
            client.patch("authentication/vk-login") {
                contentType(ContentType.Application.Json)
                setBody(VkSignInRequest(vkAccessToken))
            }
        } catch (failure: ClientRequestException) {
            when (failure.response.status) {
                HttpStatusCode.BadRequest, HttpStatusCode.Unauthorized, HttpStatusCode.Forbidden, HttpStatusCode.NotFound ->
                    throw AuthException("Не удалось войти через VK ID. Проверьте, что телефон или почта во ВКонтакте совпадают с данными аккаунта СпортСоюза.")
                else -> throw failure
            }
        }
        return json.decodeFromString(response.body())
    }

    /** Null means the service explicitly rejected the refresh token. Transport failures propagate. */
    suspend fun refreshSession(refreshToken: String): RefreshedSessionResponse? {
        val response = try {
            client.get("authentication/refresh") {
                header("Refresh", "Bearer $refreshToken")
            }
        } catch (failure: ClientRequestException) {
            when (failure.response.status) {
                HttpStatusCode.Unauthorized, HttpStatusCode.Forbidden -> return null
                else -> throw failure
            }
        }
        return json.decodeFromString(response.body())
    }

    suspend fun auth(token: String): User {
        val response = client.get("authentication") {
            contentType(ContentType.Application.Json)
            headers {
                append(HttpHeaders.Authorization, "Bearer $token")
            }
        }
        return json.decodeFromString(response.body())
    }
}
