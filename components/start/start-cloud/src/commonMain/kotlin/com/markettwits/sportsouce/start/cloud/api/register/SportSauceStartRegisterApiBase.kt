package com.markettwits.sportsouce.start.cloud.api.register

import com.markettwits.core_cloud.provider.HttpClientProvider
import com.markettwits.core_cloud.provider.requireServiceSuccess
import com.markettwits.sportsouce.start.cloud.model.register.on_start.StartRegistrationResponse
import com.markettwits.sportsouce.start.cloud.model.register.price.StartRegisterPriceRequest
import com.markettwits.sportsouce.start.cloud.model.register.price.StartRegisterPriceResponse
import com.markettwits.sportsouce.start.cloud.model.register.promocode.PromocodeResponse
import io.ktor.client.call.*
import io.ktor.client.request.*
import io.ktor.http.*
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.decodeFromJsonElement

class SportSauceStartRegisterApiBase(httpClient: HttpClientProvider) : SportSauceStartRegisterApi {

    private val json = httpClient.json()
    private val requestJson = Json(json) {
        explicitNulls = false
    }

    private val client = httpClient.provide()

    override suspend fun price(
        request: StartRegisterPriceRequest,
        token : String
    ): StartRegisterPriceResponse {
        val response = client.post("member-start/price"){
            headers {
                append(HttpHeaders.Authorization, "Bearer $token")
            }
            contentType(ContentType.Application.Json)
            setBody(requestJson.encodeToString(request))
        }
        val payload = json.parseToJsonElement(response.body())
        payload.requireServiceSuccess("Не удалось рассчитать стоимость регистрации")
        return json.decodeFromJsonElement(payload)
    }

    override suspend fun register(
        request: StartRegisterPriceRequest,
        token: String
    ): StartRegistrationResponse {
        val response = client.post("member-start"){
            headers {
                append(HttpHeaders.Authorization, "Bearer $token")
            }
            contentType(ContentType.Application.Json)
            setBody(requestJson.encodeToString(request))
        }
        val payload = json.parseToJsonElement(response.body())
        payload.requireServiceSuccess("Сервер не подтвердил регистрацию. Попробуйте ещё раз.")
        return json.decodeFromJsonElement(payload)
    }

    override suspend fun promo(
        value: String,
        startId: Int,
        distancesId: List<Int>
    ): PromocodeResponse {
        val response = client.get("start/$startId/promocode"){
            url {
                parameters.append("code", value)
                parameters.append("distances", distancesId.joinToString(","))
            }
        }
        return json.decodeFromString(response.body<String>())
    }
}
