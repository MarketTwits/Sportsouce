package com.markettwits.core.errors.api.throwable

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.plugins.ResponseException
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import kotlinx.serialization.json.Json
import kotlin.test.assertFalse
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.SerializationException
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertSame

class SauceErrorMappingTest {
    @Test
    fun failedResponsesDoNotLeakBodiesOrPreventAnExplicitRetry() = runTest {
        val statuses = listOf(401, 422, 429, 500, 503)
        val engine = MockEngine { request ->
            when (val path = request.url.encodedPath.removePrefix("/")) {
                "broken" -> respond("{private")
                "timeout" -> throw HttpRequestTimeoutException(request.url.toString(), 1000)
                "cancel" -> throw CancellationException("cancelled")
                "retry" -> respond("""{"ok":true}""")
                else -> respond("<html>private</html>", HttpStatusCode.fromValue(path.toInt()))
            }
        }
        HttpClient(engine) { expectSuccess = true }.use { client ->
            suspend fun load(path: String) = Json.parseToJsonElement(
                client.get("https://api.example.test/$path").bodyAsText()
            )
            for (status in statuses) {
                val failure = assertFailsWith<ResponseException> { load(status.toString()) }
                assertEquals(status, failure.response.status.value)
                assertFalse(failure.mapToSauceError().mapToString().contains("private"))
            }
            val malformed = assertFailsWith<SerializationException> { load("broken") }
            assertIs<SauceError.JsonConverter>(malformed.mapToSauceError())
            val timeout = assertFailsWith<HttpRequestTimeoutException> { load("timeout") }
            assertIs<SauceError.Connection>(timeout.mapToSauceError())
            assertFailsWith<CancellationException> { load("cancel") }
            assertEquals("""{"ok":true}""", load("retry").toString())
            // MockEngine records completed responses, including HTTP errors.
            assertEquals(statuses.size + 2, engine.responseHistory.size)
        }
    }

    @Test
    fun usesHttpStatusWhenTheErrorBodyCannotBeParsed() = runTest {
        val client = HttpClient(MockEngine { request ->
            respond("<html>Internal details</html>", HttpStatusCode.fromValue(request.url.encodedPath.substring(1).toInt()))
        }) { expectSuccess = true }
        try {
            suspend fun error(status: Int) =
                assertFailsWith<ResponseException> { client.get("https://api.example.test/$status") }.mapToSauceError()

            assertIs<SauceError.NotFound>(error(404))
            assertIs<SauceError.Connection>(error(408))
            assertContains(error(401).mapToString(), "войдите в аккаунт")
            assertContains(error(403).mapToString(), "нет доступа")
            assertContains(error(429).mapToString(), "Слишком много запросов")
            assertContains(error(503).mapToString(), "Сервис временно недоступен")
        } finally {
            client.close()
        }
    }

    @Test
    fun separatesTimeoutAndDecodingErrorsAndPropagatesCancellation() {
        assertIs<SauceError.Connection>(HttpRequestTimeoutException("https://api.example.test/", 1000).mapToSauceError())
        assertIs<SauceError.JsonConverter>(SerializationException("Invalid JSON").mapToSauceError())
        assertFailsWith<CancellationException> { CancellationException().mapToSauceError() }
    }

    @Test
    fun reportsDecoderFailuresWithoutIncludingResponseDataOrReplacingTheUiError() {
        val source = SerializationException("Private response content")
        val reports = mutableListOf<Throwable>()
        val mapped = assertIs<SauceError.JsonConverter>(source.mapToSauceError {
            reports.add(it)
            error("Tracker unavailable")
        })

        assertSame(source, mapped.exception)
        assertEquals("Could not decode the service response", reports.single().message)
        assertNull(reports.single().cause)
        assertSame(mapped, mapped.mapToSauceError { reports.add(it) })
        assertEquals(1, reports.size)
    }

    @Test
    fun defaultReportingRecordsServerFailuresAndSkipsExpectedRequestFailures() = runTest {
        val client = HttpClient(MockEngine { request ->
            val status = HttpStatusCode.fromValue(request.url.encodedPath.substring(1).toInt())
            respond("Private response content", status)
        }) { expectSuccess = true }
        val reports = mutableListOf<Throwable>()
        try {
            for (status in listOf(401, 404, 408, 429, 503)) {
                val error = assertFailsWith<ResponseException> { client.get("https://api.example.test/$status") }
                reportMappedError(error.toSauceError(), report = { reports.add(it) })
            }
            assertEquals("Service returned HTTP 503", reports.single().message)
            assertNull(reports.single().cause)
        } finally {
            client.close()
        }
    }
}
