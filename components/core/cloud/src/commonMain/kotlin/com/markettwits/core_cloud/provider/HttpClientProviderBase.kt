package com.markettwits.core_cloud.provider

import io.ktor.client.plugins.api.createClientPlugin

import com.markettwits.buildkonfig.SportsauceRuntime
import io.ktor.client.*
import io.ktor.client.plugins.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.client.plugins.logging.*
import io.ktor.client.request.*
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.*
import kotlinx.serialization.json.Json

private val SafeHttpLog = createClientPlugin("SafeHttpLog") {
    onResponse { response ->
        Logger.SIMPLE.log("HTTP ${response.call.request.method.value} ${response.status.value}")
    }
}

class HttpClientProviderBase(
    private val json: Json,
    private val baseUrl: String,
) : HttpClientProvider {

    override fun provide(loggerEnabled: Boolean) = HttpClient(defaultHttpClientEngine()) {
        expectSuccess = true
        install(ContentNegotiation) {
            json(json)
        }
        captureResponseErrorMessages(json)
        if (loggerEnabled) {
            // URLs, bodies and headers can all contain credentials or personal data.
            install(SafeHttpLog)
        }
        install(HttpTimeout) {
            requestTimeoutMillis = 30000
            connectTimeoutMillis = 30000
            socketTimeoutMillis = 30000
        }
        defaultRequest {
            header(HttpHeaders.ContentType, ContentType.Application.Json)
            url.takeFrom(
                URLBuilder()
                    .takeFrom(baseUrl)
                    .apply { encodedPath += url.encodedPath }
            )
        }
    }

    override fun json(): Json = json
}


fun SportSauceHttpClientProvider(
    baseUrl: String = SportSauceBaseUrl,
    json: Json = JsonProviderBase().provide(),
) : HttpClientProvider {
    return HttpClientProviderBase(
        json = json,
        baseUrl = baseUrl,
    )
}

val SportSauceBaseUrl: String get() = SportsauceRuntime.environment.apiBaseUrl
