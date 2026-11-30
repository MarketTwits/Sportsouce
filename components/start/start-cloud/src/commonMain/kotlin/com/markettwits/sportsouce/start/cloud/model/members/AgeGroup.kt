package com.markettwits.sportsouce.start.cloud.model.members

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class AgeGroup(
    @SerialName("age_from")
    val ageFrom: Int? = null,
    @SerialName("age_to")
    val ageTo: Int? = null,
    @SerialName("id")
    val id: Int,
    @SerialName("name")
    val name: String
)
