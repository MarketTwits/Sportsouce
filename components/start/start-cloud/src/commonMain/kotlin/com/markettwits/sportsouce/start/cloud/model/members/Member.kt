package com.markettwits.sportsouce.start.cloud.model.members

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class Member(
    @SerialName("age_group")
    val ageGroup: AgeGroup? = null,
    @SerialName("city")
    val city: String? = null,
    @SerialName("distance_relation")
    val distanceRelation: DistanceRelation? = null,
    @SerialName("id")
    val id: Int,
    @SerialName("name")
    val name: String,
    @SerialName("surname")
    val surname: String,
    @SerialName("team")
    val team: String? = null,
)
