package com.markettwits.sportsouce.club.info.domain.models

import com.markettwits.sportsouce.club.cloud.models.subscription.SubscriptionColor
import kotlinx.serialization.Serializable

@Serializable
data class Training(
    val id: Int,
    val type: String,
    val htmlDescription: String,
    val imageUrl: String,
    val canRegister: Boolean = true,
    val sport: String = "",
    val accent: SubscriptionColor? = null,
)
