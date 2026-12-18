package com.markettwits.sportsouce.club.common.data

import com.markettwits.sportsouce.club.cloud.models.subscription.SubscriptionColor
import com.markettwits.sportsouce.club.cloud.models.subscription.SubscriptionItemsRemote

/** The group ID identifies a workout. Trainer disciplines use a separate set of sport IDs. */
internal class ClubAccents(groups: List<SubscriptionItemsRemote> = emptyList()) {
    val workouts: Map<Int, SubscriptionColor>
    val sports: Map<Int, SubscriptionColor>

    init {
        val byWorkout = mutableMapOf<Int, SubscriptionColor>()
        val bySport = mutableMapOf<Int, SubscriptionColor>()
        groups.filterNot { it.isHidden }.sortedBy { it.order }.forEach { group ->
            // The first visible tariff in display order supplies the initial accent.
            val plans = (group.subscriptions ?: group.subscription).sortedBy { it.order }
            val workoutId = group.id
            if (workoutId != null && workoutId !in byWorkout && plans.isNotEmpty()) {
                byWorkout[workoutId] = plans.first().color
            }
            for (plan in plans) {
                val sportId = plan.kindOfSportId ?: continue
                if (sportId !in bySport) bySport[sportId] = plan.color
            }
        }
        workouts = byWorkout
        sports = bySport
    }
}
