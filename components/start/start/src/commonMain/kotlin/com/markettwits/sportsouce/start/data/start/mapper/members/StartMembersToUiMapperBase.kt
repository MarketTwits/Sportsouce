package com.markettwits.sportsouce.start.data.start.mapper.members

import com.markettwits.sportsouce.start.cloud.model.members.StartMemberItem
import com.markettwits.sportsouce.start.presentation.membres.models.StartMembersUi
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

internal class StartMembersToUiMapperBase : StartMembersToUiMapper {
    override fun map(members: List<StartMemberItem>): List<StartMembersUi.Single> = members.map {
        StartMembersUi.Single(
            id = it.id,
            name = it.name.trim(),
            surname = it.surname.trim(),
            distance = it.distance.orEmpty().trim(),
            team = it.team.orEmpty().trim(),
            group = groupName(it.group.orEmpty().trim()),
            city = "",
        )
    }

    // Older registrations store the age group as a JSON string.
    private fun groupName(value: String): String {
        if (!value.startsWith("{")) return value
        val group = runCatching { Json.parseToJsonElement(value) as? JsonObject }.getOrNull()
        return (group?.get("name") as? JsonPrimitive)?.contentOrNull.orEmpty().trim()
    }
}
