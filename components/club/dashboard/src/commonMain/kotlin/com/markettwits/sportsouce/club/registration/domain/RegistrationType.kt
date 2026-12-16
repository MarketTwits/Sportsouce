package com.markettwits.sportsouce.club.registration.domain

import com.markettwits.sportsouce.club.cloud.models.subscription.SubscriptionColor
import kotlinx.serialization.Serializable

@Serializable
sealed interface RegistrationType {

    val id: Int
    val accent: SubscriptionColor? get() = null

    @Serializable
    data class Workout(
        override val id: Int,
        val workoutName: String,
        override val accent: SubscriptionColor? = null,
    ) : RegistrationType

    @Serializable
    data class Schedule(
        override val id: Int,
        val scheduleName: String,
        override val accent: SubscriptionColor? = null,
    ) : RegistrationType

    @Serializable
    data class Trainer(
        override val id: Int,
        val trainerName: String,
        override val accent: SubscriptionColor? = null,
    ) : RegistrationType

    @Serializable
    data class Subscription(
        val count: Int,
        override val id: Int,
        val workoutName: String,
        override val accent: SubscriptionColor? = null,
    ) : RegistrationType

    @Serializable
    data object Empty : RegistrationType {
        override val id: Int = 0
    }
}
