package com.markettwits.sportsouce.auth.cloud

import com.markettwits.core_cloud.provider.HttpClientProvider
import com.markettwits.core_cloud.provider.requireServiceSuccess
import com.markettwits.sportsouce.auth.cloud.model.change.ChangeProfileInfoRequest
import com.markettwits.sportsouce.auth.cloud.model.change.ChangeProfileInfoResponse
import com.markettwits.sportsouce.auth.cloud.model.reset.ResetPasswordResponse
import com.markettwits.sportsouce.auth.cloud.model.sign_in.request.SignInRequest
import com.markettwits.sportsouce.auth.cloud.model.sign_in.response.SignInResponseSuccess
import com.markettwits.sportsouce.auth.cloud.model.sign_in.response.User
import com.markettwits.sportsouce.auth.cloud.model.sign_up.SignUpRequest
import com.markettwits.sportsouce.auth.cloud.model.sign_up.SignUpResponse
import io.ktor.client.call.*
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
        val payload = json.parseToJsonElement(response.body())
        payload.requireServiceSuccess("Не удалось отправить письмо")
        return json.decodeFromJsonElement(payload)
    }

    suspend fun register(signUpRequest: SignUpRequest): SignUpResponse {
        val response = client.post("authentication/register") {
            contentType(ContentType.Application.Json)
            setBody(signUpRequest)
        }
        val payload = json.parseToJsonElement(response.body())
        payload.requireServiceSuccess("Не удалось создать аккаунт")
        return json.decodeFromJsonElement(payload)
    }

    suspend fun signIn(signInRequest: SignInRequest): SignInResponseSuccess {
        val response = client.post("authentication/log-in") {
            contentType(ContentType.Application.Json)
            setBody(signInRequest)
        }
        val payload = json.parseToJsonElement(response.body())
        payload.requireServiceSuccess("Не удалось войти")
        return json.decodeFromJsonElement(payload)
    }

    suspend fun auth(token: String): User {
        val response = client.get("authentication") {
            contentType(ContentType.Application.Json)
            headers {
                append(HttpHeaders.Authorization, "Bearer $token")
            }
        }
        val payload = json.parseToJsonElement(response.body())
        payload.requireServiceSuccess("Не удалось получить данные профиля")
        return json.decodeFromJsonElement(payload)
    }


}
