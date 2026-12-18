package com.markettwits.sportsouce.club.common.domain

import com.markettwits.sportsouce.club.dashboard.domain.SubscriptionItems
import com.markettwits.sportsouce.club.info.domain.models.ClubInfo
import com.markettwits.sportsouce.club.info.domain.models.Schedule
import com.markettwits.sportsouce.club.registration.domain.WorkoutPrice
import com.markettwits.sportsouce.club.registration.domain.WorkoutPriceForm
import com.markettwits.sportsouce.club.registration.domain.WorkoutRegistrationForm
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate

interface ClubRepository {

    val hasDatedSchedule: Boolean get() = false
    val hasSubscriptionCovers: Boolean get() = false

    suspend fun schedule(workoutId: Int? = null): Result<List<Schedule>>

    suspend fun scheduleForPeriod(from: LocalDate, to: LocalDate): Result<List<Schedule>> = schedule()

    suspend fun subscriptions(): Flow<List<SubscriptionItems>>

    suspend fun workoutRegistrationUserData() : WorkoutRegistrationForm

    suspend fun workoutRegistration(workoutRegistrationForm: WorkoutRegistrationForm): Result<Unit>

    suspend fun workoutRegistrationPrice(workoutPriceForm: WorkoutPriceForm) : Result<WorkoutPrice>

    suspend fun clubInfo(): Result<List<ClubInfo>>
}
