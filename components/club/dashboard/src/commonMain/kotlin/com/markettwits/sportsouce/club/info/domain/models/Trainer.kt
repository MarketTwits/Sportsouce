package com.markettwits.sportsouce.club.info.domain.models

import com.markettwits.sportsouce.club.cloud.models.subscription.SubscriptionColor
import kotlinx.serialization.Serializable

@Serializable
class Trainer(
    val id: Int,
    val name: String,
    val surname: String,
    val description: String,
    val imageUrl: String,
    val kindOfSports: List<String>,
    val isAcceptingRequests: Boolean = true,
    val canRegister: Boolean = true,
    val accent: SubscriptionColor? = null,
) {
    val registrationEnabled get() = canRegister && isAcceptingRequests

    fun fullName(): String = "$name $surname"

    fun sports(): String = kindOfSports.joinToString(separator = " ") { "#$it" }
}
