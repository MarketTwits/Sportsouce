package com.markettwits.sportsouce.club.cloud.api

import com.markettwits.core_cloud.provider.HttpClientProvider
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.statement.bodyAsText
import kotlinx.serialization.Serializable

/** Public club reads on the Dev server. The legacy API remains the production contract. */
class ClubPublicApi(httpClient: HttpClientProvider) {
    private val json = httpClient.json()
    private val client = httpClient.provide()

    suspend fun catalog(): Catalog = json.decodeFromString(client.get("club/v1/public/catalog").bodyAsText())

    suspend fun sessions(from: String, to: String): List<Session> {
        val response = client.get("club/v1/public/schedule") {
            parameter("from", from)
            parameter("to", to)
        }
        return json.decodeFromString<ScheduleResponse>(response.bodyAsText()).sessions
    }

    @Serializable
    data class Catalog(val groups: List<Group>, val offers: List<Offer>)

    @Serializable
    data class Group(
        val id: String,
        val name: String,
        val sport: String,
        val audience: String = "",
        val age: String = "",
        val paused: Boolean = false,
    )

    @Serializable
    data class Offer(
        val groupId: String,
        val title: String,
        val description: String = "",
        val price: Double,
        val kind: String = "",
        val priceNote: String = "",
    )

    @Serializable
    private data class ScheduleResponse(val sessions: List<Session>)

    @Serializable
    data class Session(
        val id: String,
        val groupId: String,
        val groupName: String,
        val sport: String,
        val title: String,
        val startsAt: String,
        val location: Location?,
        val coachName: String = "",
    )

    @Serializable
    data class Location(val name: String, val address: String)
}
