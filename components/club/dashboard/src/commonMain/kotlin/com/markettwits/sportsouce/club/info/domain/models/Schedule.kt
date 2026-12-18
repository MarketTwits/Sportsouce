package com.markettwits.sportsouce.club.info.domain.models

import com.markettwits.sportsouce.club.cloud.models.subscription.SubscriptionColor
import kotlinx.serialization.Serializable

@Serializable
data class Schedule(
    val id: Int,
    val workoutId: Int,
    val address: String,
    val description: String,
    val kindOfSport: String,
    val startDate: String,
    val trainerFullName: String,
    val weekday: String,
    val workoutTitle: String,
    val note: String = "",
    val isTempDisabled: Boolean = false,
    val date: String? = null,
    val publicGroupId: String? = null,
    val canRegister: Boolean = true,
    val accent: SubscriptionColor? = null,
)
