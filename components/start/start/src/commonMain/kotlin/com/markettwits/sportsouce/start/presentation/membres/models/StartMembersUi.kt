package com.markettwits.sportsouce.start.presentation.membres.models

import kotlinx.serialization.Serializable


@Serializable
sealed interface StartMembersUi {

    val distance: String
    val distanceId: Int?
    val team: String
    val group: String
    val city: String

    @Serializable
    data class Single(
        val id: Int,
        val name: String,
        val surname: String,
        override val distance: String,
        override val team: String,
        override val group: String,
        override val city: String,
        override val distanceId: Int? = null,
    ) : StartMembersUi

    @Serializable
    data class Team(
        val members: List<TeamMember>,
        override val distance: String,
        override val team: String,
        override val group: String,
        override val city: String,
        override val distanceId: Int? = null,
    ) : StartMembersUi

    @Serializable
    data class TeamMember(
        val memberId: Int,
        val name: String,
        val surname: String,
    )

}