package com.markettwits.sportsouce.starts.common.domain

import com.markettwits.core.time.TimeMapper
import com.markettwits.core.time.mapDateRange
import kotlinx.datetime.TimeZone

// The website uses Novosibirsk time regardless of the device's time zone.
private val startCalendarZone = runCatching { TimeZone.of("Asia/Novosibirsk") }
    .getOrElse { TimeZone.of("+07:00") }

fun TimeMapper.mapStartCalendarDate(start: String, end: String? = null): String =
    mapDateRange(start, end, timeZone = startCalendarZone)
