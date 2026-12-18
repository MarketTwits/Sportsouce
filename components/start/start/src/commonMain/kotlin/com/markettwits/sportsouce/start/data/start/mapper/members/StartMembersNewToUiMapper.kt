package com.markettwits.sportsouce.start.data.start.mapper.members

import com.markettwits.sportsouce.start.cloud.model.members.StartMember
import com.markettwits.sportsouce.start.presentation.membres.models.StartMembersUi

class StartMembersNewToUiMapper {

    fun map(registration: StartMember): StartMembersUi? {
        val members = registration.members.orEmpty()
        val first = members.firstOrNull() ?: return null
        return if (members.size == 1) {
            StartMembersUi.Single(
                id = first.id,
                name = first.name,
                surname = first.surname,
                distance = first.distanceRelation?.name.orEmpty().trim(),
                distanceId = first.distanceRelation?.id,
                team = first.team.orEmpty(),
                group = first.ageGroup?.name.orEmpty(),
                city = first.city.orEmpty()
            )
        } else {
            StartMembersUi.Team(
                members = members.map { member ->
                    StartMembersUi.TeamMember(
                        memberId = member.id,
                        name = member.name,
                        surname = member.surname
                    )
                },
                distance = first.distanceRelation?.name.orEmpty().trim(),
                distanceId = first.distanceRelation?.id,
                team = first.team.orEmpty(),
                group = first.ageGroup?.name.orEmpty(),
                city = first.city.orEmpty()
            )
        }
    }

    fun map(members: List<StartMember>): List<StartMembersUi> =
        members.mapNotNull(::map)
}
