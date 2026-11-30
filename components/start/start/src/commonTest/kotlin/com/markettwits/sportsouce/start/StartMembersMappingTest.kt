package com.markettwits.sportsouce.start

import com.markettwits.sportsouce.start.cloud.model.members.AgeGroup
import com.markettwits.sportsouce.start.cloud.model.members.DistanceRelation
import com.markettwits.sportsouce.start.cloud.model.members.Member
import com.markettwits.sportsouce.start.cloud.model.members.StartMember
import com.markettwits.sportsouce.start.data.start.mapper.members.StartMembersNewToUiMapper
import com.markettwits.sportsouce.start.presentation.membres.models.StartMembersUi
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class StartMembersMappingTest {
    @Test
    fun emptyRegistrationsDoNotHideIndividualParticipantsOrTeams() {
        val participant = Member(id = 1, name = "Анна", surname = "Иванова")
        val teamMember = participant.copy(
            id = 2,
            distanceRelation = DistanceRelation(id = 3, name = "10 км"),
            ageGroup = AgeGroup(ageFrom = 55, id = 4, name = "55+"),
            team = "Бегуны",
        )
        val members = StartMembersNewToUiMapper().map(
            listOf(
                StartMember(id = 1),
                StartMember(id = 2, members = listOf(participant)),
                StartMember(id = 3, members = emptyList()),
                StartMember(id = 4, members = listOf(teamMember, participant.copy(id = 5))),
            )
        )

        assertEquals(2, members.size)
        val single = assertIs<StartMembersUi.Single>(members[0])
        assertEquals(participant.id, single.id)
        assertEquals("", single.distance)
        assertEquals("", single.city)
        val team = assertIs<StartMembersUi.Team>(members[1])
        assertEquals(listOf(2, 5), team.members.map { it.memberId })
        assertEquals("10 км", team.distance)
        assertEquals("55+", team.group)
        assertEquals("Бегуны", team.team)
    }
}
