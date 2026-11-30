package com.markettwits.sportsouce.start.cloud

import com.markettwits.core_cloud.provider.HttpClientProvider
import com.markettwits.core_cloud.provider.JsonProviderBase
import com.markettwits.sportsouce.start.cloud.api.start.SportSauceStartApiBase
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.defaultRequest
import io.ktor.http.HttpMethod
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class StartParticipantInfoApiTest {
    @Test
    fun participantInfoUsesTheNumericIdAndDecodesGuideAndMultidayProgram() = runTest {
        HttpClient(MockEngine { request ->
            assertEquals(HttpMethod.Get, request.method)
            assertEquals("/start/353/info", request.url.encodedPath)
            respond(
                """
                {
                  "start_id": 353,
                  "guide": [{"title":"Возрастные группы","html":"<p>11–12 лет</p>"}],
                  "program": [
                    {"date":"2027-01-15","items":[{"time":"20:00","title":"Установка велостанков","place":"ЛДС «Сибирь»"}]},
                    {"date":"2027-01-16","items":[{"time":"15:00","title":"Награждение"}]}
                  ],
                  "medical_note": "Нужна справка",
                  "faq": [{"question":"Где получить номер?","answer":"В зоне регистрации"}],
                  "updates": [
                    {"date":"2026-11-29","text":"Уточнено расписание","section":"Программа"},
                    {"date":"2026-11-28","text":"Опубликован гид"}
                  ],
                  "updated_at": "2026-11-29T01:07:52.000Z"
                }
                """.trimIndent()
            )
        }) { defaultRequest { url("https://api.example.test/") } }.use { client ->
            val api = SportSauceStartApiBase(object : HttpClientProvider {
                override fun provide(loggerEnabled: Boolean) = client
                override fun json() = JsonProviderBase().provide()
            })
            val info = api.participantInfo(353)
            assertEquals(353, info.startId)
            assertEquals("<p>11–12 лет</p>", info.guide?.single()?.html)
            val days = info.program.orEmpty()
            assertEquals(listOf("2027-01-15", "2027-01-16"), days.map { it.date })
            assertEquals("ЛДС «Сибирь»", days.first().items.single().place)
            assertNull(days.last().items.single().place)
            assertEquals("Нужна справка", info.medicalNote)
            assertEquals("В зоне регистрации", info.faq?.single()?.answer)
            assertEquals("Программа", info.updates?.first()?.section)
            assertNull(info.updates?.last()?.section)
            assertEquals("2026-11-29T01:07:52.000Z", info.updatedAt)
        }
    }
}
