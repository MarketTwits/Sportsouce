package com.markettwits.sportsouce.start.cloud

import com.markettwits.core_cloud.provider.HttpClientProvider
import com.markettwits.core_cloud.provider.JsonProviderBase
import com.markettwits.sportsouce.start.cloud.api.start.SportSauceStartApiBase
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.defaultRequest
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class StartMembersApiTest {
    @Test
    fun archivedResultsKeepTotalCountAndDecodeNestedCircleTimes() = runTest {
        val client = HttpClient(MockEngine { request ->
            assertEquals("/member-result", request.url.encodedPath)
            assertEquals("230", request.url.parameters["start_id"])
            assertEquals("1", request.url.parameters["maxResultCount"])
            respond(
                """
                {"count":558,"rows":[{
                  "id":1,"body_number":"134","start_id":230,"distance":"5 км_М",
                  "circles":"[\"0:03:51\",\"0:04:58\",\" -\"]","result":"00:18:20.71"
                }]}
                """.trimIndent()
            )
        }) { defaultRequest { url("https://api.example.test/") } }
        try {
            val api = SportSauceStartApiBase(object : HttpClientProvider {
                override fun provide(loggerEnabled: Boolean) = client
                override fun json() = JsonProviderBase().provide()
            })
            val page = api.membersResults(maxResultCount = 1, startId = 230)
            assertEquals(558, page.count)
            assertEquals("0:04:58", page.rows.single().circles[2])
        } finally {
            client.close()
        }
    }

    @Test
    fun paidMembersAcceptOpenAgeBoundariesInBothLoads() = runTest {
        val client = HttpClient(MockEngine { request ->
            assertEquals("/member-start/paid", request.url.encodedPath)
            assertEquals("349", request.url.parameters["start_id"])
            respond(
                """
                {
                  "count": 1,
                  "rows": [{
                    "id": 1, "distance_id": 7, "is_refunded": false,
                    "payment": 1, "reg_code": "test", "start_id": 349, "user_id": 1,
                    "members": [
                      {
                        "id": 1, "name": "Анна", "surname": "Иванова", "reg_code": "test",
                        "city": "Новосибирск", "gender": "Женский", "team": "Лично",
                        "distance_id": 7, "distance_relation": {"id": 7, "name": "10 км"},
                        "stage": {"name": "Лично"}, "additional_field_answers": [],
                        "age_group_id": 8, "age_group": {"id": 8, "name": "55+", "age_from": 55, "age_to": null}
                      },
                      {
                        "id": 2, "name": "Мария", "surname": "Петрова", "reg_code": "test",
                        "city": "Новосибирск", "gender": "Женский", "team": "Лично",
                        "distance_id": 7, "distance_relation": {"id": 7, "name": "10 км"},
                        "stage": {"name": "Лично"}, "additional_field_answers": [],
                        "age_group_id": 9, "age_group": {"id": 9, "name": "До 17 лет", "age_to": 17}
                      }
                    ]
                  }]
                }
                """.trimIndent()
            )
        }) { defaultRequest { url("https://api.example.test/") } }

        try {
            val api = SportSauceStartApiBase(object : HttpClientProvider {
                override fun provide(loggerEnabled: Boolean) = client
                override fun json() = JsonProviderBase().provide()
            })
            val page = api.membersFiltered(startId = 349)
            assertEquals(1, page.count)
            assertEquals(page.rows, api.membersFiltered(startId = 349, maxResultCount = 1000).rows)
            val groups = page.rows.single().members.orEmpty().map { requireNotNull(it.ageGroup) }
            assertEquals(listOf("55+", "До 17 лет"), groups.map { it.name })
            assertEquals(55, groups[0].ageFrom)
            assertNull(groups[0].ageTo)
            assertNull(groups[1].ageFrom)
            assertEquals(17, groups[1].ageTo)
        } finally {
            client.close()
        }
    }

    @Test
    fun paidMembersIgnoreRegistrationMetadataAndAcceptMissingDisplayFields() = runTest {
        val client = HttpClient(MockEngine {
            respond(
                """
                {
                  "count": 3,
                  "rows": [
                    {"id": 1, "members": null},
                    {"id": 2, "members": []},
                    {"id": 3, "payment": null, "user_id": null, "members": [{
                      "id": 5, "name": "Анна", "surname": "Иванова", "city": null,
                      "distance_relation": null, "stage": null,
                      "additional_field_answers": [{"type": "Мультиселект", "multiSelect": [7, 8]}]
                    }]}
                  ]
                }
                """.trimIndent()
            )
        }) { defaultRequest { url("https://api.example.test/") } }

        try {
            val api = SportSauceStartApiBase(object : HttpClientProvider {
                override fun provide(loggerEnabled: Boolean) = client
                override fun json() = JsonProviderBase().provide()
            })
            val page = api.membersFiltered(startId = 349)
            assertEquals(listOf(0, 0, 1), page.rows.map { it.members.orEmpty().size })
            val person = page.rows.last().members.orEmpty().single()
            assertEquals(5, person.id)
            assertNull(person.distanceRelation)
            assertNull(person.ageGroup)
            assertNull(person.city)
            assertNull(person.team)
        } finally {
            client.close()
        }
    }

    @Test
    fun legacyMembersArePublicFlatRowsWithoutPaymentFields() = runTest {
        val client = HttpClient(MockEngine { request ->
            assertEquals("/member-start", request.url.encodedPath)
            assertEquals(setOf("start_id"), request.url.parameters.names())
            assertEquals("183", request.url.parameters["start_id"])
            respond("""[{"id":7,"name":"Анна","surname":"Иванова","team":"Лично",
                "distance":"1 этап","group":"{\"name\":\"Ж18\"}"},{"id":8,"name":"Иван","surname":"Петров"}]""")
        }) { defaultRequest { url("https://api.example.test/") } }
        try {
            val api = SportSauceStartApiBase(object : HttpClientProvider {
                override fun provide(loggerEnabled: Boolean) = client
                override fun json() = JsonProviderBase().provide()
            })
            val rows = api.legacyMembers(183)
            assertEquals(listOf(7, 8), rows.map { it.id })
            assertEquals("1 этап", rows.first().distance)
            assertNull(rows.last().team)
        } finally {
            client.close()
        }
    }

    @Test
    fun filtersSendRepeatedGroupIdsTogetherWithSearchAndPaging() = runTest {
        val client = HttpClient(MockEngine { request ->
            val params = request.url.parameters
            assertEquals("309", params["start_id"])
            when (request.url.encodedPath) {
                "/member-start/309/filters" -> respond("""{"cities":[],"distances":[],"genders":[],"teams":[]}""")
                "/member-start/paid" -> {
                    if (params["skipCount"] == "20") {
                        assertEquals(listOf("2194", "2205"), params.getAll("groups[]"))
                        assertEquals("418", params["distances[]"])
                        assertEquals("Женский", params["genders[]"])
                        assertEquals("Анна", params["filterText"])
                    } else assertNull(params.getAll("groups[]"))
                    respond("""{"count":0,"rows":[]}""")
                }
                else -> error("Unexpected path")
            }
        }) { defaultRequest { url("https://api.example.test/") } }
        try {
            val api = SportSauceStartApiBase(object : HttpClientProvider {
                override fun provide(loggerEnabled: Boolean) = client
                override fun json() = JsonProviderBase().provide()
            })
            assertEquals(emptyList(), api.filters(309).groups)
            assertEquals(0, api.membersFiltered(309, filterText = "Анна", skipCount = 20,
                distances = listOf(418), genders = listOf("Женский"), groups = listOf(2194, 2205)).count)
            assertEquals(0, api.membersFiltered(309).count)
        } finally {
            client.close()
        }
    }
}
