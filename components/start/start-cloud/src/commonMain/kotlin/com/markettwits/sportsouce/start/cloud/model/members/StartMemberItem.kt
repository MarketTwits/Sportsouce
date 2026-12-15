package com.markettwits.sportsouce.start.cloud.model.members

import kotlinx.serialization.Serializable

/** Public archive rows are individual participants, without payment or registration fields. */
@Serializable
data class StartMemberItem(
    val id: Int,
    val name: String,
    val surname: String,
    val distance: String? = null,
    val team: String? = null,
    val group: String? = null,
)
