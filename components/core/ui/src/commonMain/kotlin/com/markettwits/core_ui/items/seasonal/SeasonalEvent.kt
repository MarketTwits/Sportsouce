package com.markettwits.core_ui.items.seasonal

import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalWindowInfo
import kotlinx.coroutines.delay
import kotlinx.datetime.*
import kotlin.time.Clock

enum class SeasonalEvent { NewYear, Halloween }

internal fun seasonalEvent(date: LocalDate): SeasonalEvent? = when {
    date.month == Month.DECEMBER && date.day >= 20 -> SeasonalEvent.NewYear
    date.month == Month.JANUARY && date.day <= 10 -> SeasonalEvent.NewYear
    date.month == Month.OCTOBER && date.day >= 25 -> SeasonalEvent.Halloween
    else -> null
}

val LocalSeasonalEvent = compositionLocalOf<SeasonalEvent?> { null }

@Composable
fun SeasonalEventProvider(enabled: Boolean, content: @Composable () -> Unit) {
    val focused = LocalWindowInfo.current.isWindowFocused
    val current = remember(enabled) {
        mutableStateOf(if (enabled) seasonalEvent(Clock.System.todayIn(TimeZone.currentSystemDefault())) else null)
    }
    LaunchedEffect(enabled, focused) {
        if (!enabled || !focused) return@LaunchedEffect
        while (true) {
            val zone = TimeZone.currentSystemDefault()
            val now = Clock.System.now()
            val today = now.toLocalDateTime(zone).date
            current.value = seasonalEvent(today)
            val midnight = today.plus(1, DateTimeUnit.DAY).atStartOfDayIn(zone)
            delay((midnight - now).inWholeMilliseconds.coerceAtLeast(1L))
        }
    }
    SeasonalMotionProvider {
        CompositionLocalProvider(LocalSeasonalEvent provides current.value, content = content)
    }
}
