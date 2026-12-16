package com.markettwits.sportsouce.club.schedule.store

import com.arkivanov.mvikotlin.extensions.coroutines.CoroutineExecutor
import com.markettwits.core.errors.api.throwable.SauceError
import com.markettwits.sportsouce.club.common.domain.ClubRepository
import com.markettwits.sportsouce.club.registration.domain.RegistrationType
import com.markettwits.sportsouce.club.schedule.store.ScheduleStore.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate

class ScheduleExecutor(private val repository: ClubRepository) : CoroutineExecutor<Intent, Unit, State, Message, Label>() {
    private var period: Intent.ShowPeriod? = null
    private var request: Job? = null

    override fun executeIntent(intent: Intent) {
        when (intent) {
            Intent.OnClickBack -> publish(Label.Dismiss)
            is Intent.OnClickScheduleItem -> {
                val id = intent.scheduleId.toIntOrNull() ?: return
                val schedule = state().allSchedules.firstOrNull { it.id == id && !it.isTempDisabled && it.canRegister } ?: return
                publish(Label.Registration(RegistrationType.Schedule(schedule.id, schedule.workoutTitle, schedule.accent)))
            }
            is Intent.OnClickWorkoutType -> dispatch(Message.UpdateSelectedWorkoutType(
                intent.workoutId?.takeUnless { it == state().selectedWorkoutId }))
            is Intent.ShowPeriod -> {
                if (!repository.hasDatedSchedule || period == intent) return
                period = intent
                request?.cancel()
                load(intent.from..intent.to)
            }
            Intent.RetryRequest -> {
                if (state().isLoading) return
                load(period?.let { it.from..it.to })
            }
        }
    }
    override fun executeAction(action: Unit) {
        if (!repository.hasDatedSchedule) load()
    }

    private fun load(range: ClosedRange<LocalDate>? = null) {
        dispatch(Message.Loading)
        request = scope.launch {
            val result = range?.let { repository.scheduleForPeriod(it.start, it.endInclusive) } ?: repository.schedule()
            result.fold(onSuccess = { dispatch(Message.Loaded(it)) }, onFailure = {
                if (it is CancellationException) throw it
                dispatch(Message.Failed(SauceError.General(it)))
            })
        }
    }
}
