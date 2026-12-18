package com.markettwits.sportsouce.profile.results.domain

import kotlin.math.abs
import kotlin.math.roundToLong

/** Only public race information belongs on an exported image. */
data class ResultPoster(
    val title: String,
    val date: String,
    val distance: String,
    val time: String,
    val pace: String?,
    val overall: String?,
    val group: String?,
    val isBest: Boolean = false,
    val athlete: String = "",
    val cover: String = "",
)

private val clock = Regex("""(?:(\d{1,4}):)?(\d{1,2}):([0-5]\d)(?:[.,](\d{1,3}))?""")

fun raceSeconds(value: String): Double? {
    val (hours, minutes, seconds, fraction) = clock.matchEntire(value.trim())?.destructured ?: return null
    if (hours.isNotEmpty() && minutes.toInt() >= 60) return null
    return ((hours.toIntOrNull() ?: 0) * 3600 + minutes.toInt() * 60 + seconds.toInt() +
        fraction.padEnd(3, '0').toInt() / 1000.0).takeIf { it > 0 }
}

private val measuredDistance = Regex("""(\d+(?:[.,]\d+)?)\s*(км|km|м|m)\.?""", RegexOption.IGNORE_CASE)

fun racePace(seconds: Double?, distance: String, meters: Double? = null): String? {
    if (seconds == null || !seconds.isFinite() || seconds <= 0) return null
    val km = if (meters != null && meters.isFinite() && meters > 0) meters / 1000 else {
        val (number, unit) = measuredDistance.matchEntire(distance.trim())?.destructured ?: return null
        number.replace(',', '.').toDoubleOrNull()?.div(if (unit.length == 1) 1000.0 else 1.0) ?: return null
    }
    val pace = seconds / km
    if (!pace.isFinite() || pace < 1 || pace > 86400) return null
    return resultTime(pace.roundToLong().toDouble())
}

fun raceRank(place: Int?, total: Int?): String? = place?.takeIf { it > 0 }?.let {
    if (total != null && total >= it) "$it / $total" else it.toString()
}

fun MyResult.poster(categories: List<ResultCategory>): ResultPoster? {
    if (kind != "result" || status?.lowercase() !in listOf(null, "", "finished", "finish", "ok")) return null
    val seconds = resultSeconds ?: resultText?.let(::raceSeconds) ?: return null
    if (!seconds.isFinite() || seconds <= 0 || seconds > 315_360_000) return null
    val categoryInfo = categories.firstOrNull { it.key == category }
    val best = categoryInfo?.best
    val record = !isTeam && best?.seconds != null && abs(best.seconds - seconds) < 0.005 &&
        (if (startId != null && startId > 0) best.startId == startId
        else !date.isNullOrBlank() && best.date == date && startName.isNotBlank() && best.startName == startName)
    val label = distance.orEmpty().removeSuffix("_М").removeSuffix("_Ж").ifBlank { categoryLabel.orEmpty() }
    return ResultPoster(
        title = startName.ifBlank { "Результат старта" },
        date = date?.takeIf { it.isNotBlank() }?.let(::resultDate).orEmpty(),
        distance = label,
        time = resultText?.takeIf { raceSeconds(it)?.let { time -> abs(time - seconds) < 0.005 } == true } ?: resultTime(seconds),
        pace = racePace(seconds, label, categoryInfo?.distanceM),
        overall = raceRank(place, finishers),
        group = raceRank(groupPlace, groupFinishers),
        isBest = record,
    )
}
