package com.markettwits.sportsouce.start.cloud.model.members

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class StartMember(
    @SerialName("id")
    val id: Int,
    @SerialName("members")
    val members: List<Member>? = null,
)
