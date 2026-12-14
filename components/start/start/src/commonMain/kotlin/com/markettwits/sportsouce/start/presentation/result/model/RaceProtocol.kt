package com.markettwits.sportsouce.start.presentation.result.model

import com.markettwits.sportsouce.profile.results.domain.*
import kotlin.math.abs

data class RaceEvent(val title: String = "", val date: String = "", val cover: String = "")

data class PersonalProtocol(
    val surname: String = "",
    val results: List<MyResult> = emptyList(),
    val categories: List<ResultCategory> = emptyList(),
)

val MemberResult.finishSeconds: Double?
    get() = if (status?.lowercase() in listOf(null, "", "finished", "finish", "ok")) raceSeconds(result) else null

private data class Finish(val row: MemberResult, val seconds: Double)

private fun <K> List<Finish>.places(by: (Finish) -> K): Map<Int, Pair<Int, Int>> = buildMap {
    for (group in this@places.groupBy(by).values) {
        var previous: Double? = null
        var rank = 0
        group.sortedBy { it.seconds }.forEachIndexed { index, finish ->
            if (previous != finish.seconds) rank = index + 1
            previous = finish.seconds
            put(finish.row.id, rank to group.size)
        }
    }
}

/** Rank only complete protocols, never a search page. Equal times share a place. */
internal fun List<MemberResult>.rankedProtocol(startId: Int, total: Int): List<MemberResult> {
    val finished = mapNotNull { row -> row.finishSeconds?.let { Finish(row, it) } }
    val complete = total == size && finished.all { it.row.id > 0 } &&
        finished.distinctBy { it.row.id }.size == finished.size &&
        none { it.status == "finished" && it.finishSeconds == null }
    fun distance(f: Finish) = f.row.distanceId?.toString() ?: f.row.distance
    val overall = if (complete) finished.places(::distance) else emptyMap()
    val groups = if (complete) finished.filter { it.row.group.isNotBlank() }.places { distance(it) to it.row.group } else emptyMap()
    return map { row ->
        val rank = overall[row.id]
        val group = groups[row.id]
        // V1 publishes official places by division, even when the distance is shared.
        val official = row.place.takeIf { row.legacy && it > 0 && row.finishSeconds != null }
        row.copy(startId = startId, place = official ?: rank?.first ?: 0, finishers = rank?.second,
            groupPlace = group?.first, groupFinishers = group?.second)
    }
}

internal fun PersonalProtocol.match(rows: List<MemberResult>): Map<Int, MyResult> = buildMap {
    for (mine in results) {
        if (mine.kind != "result" || mine.source == "external" || mine.poster(categories) == null || mine.bib.isNullOrBlank()) continue
        val seconds = mine.resultSeconds ?: mine.resultText?.let(::raceSeconds) ?: continue
        val row = rows.singleOrNull { candidate ->
            candidate.startId == mine.startId && candidate.bodyNumber.trim() == mine.bib.orEmpty().trim() &&
                candidate.finishSeconds?.let { abs(it - seconds) < 0.01 } == true
        } ?: continue
        put(row.id, mine)
    }
}

internal fun MemberResult.poster(event: RaceEvent, personal: ResultPoster?): ResultPoster? {
    val seconds = finishSeconds ?: return null
    return ResultPoster(
        title = event.title.ifBlank { personal?.title ?: "Результат старта" },
        date = event.date.ifBlank { personal?.date.orEmpty() },
        distance = distance,
        athlete = name.replace("\\", " · "),
        time = result,
        pace = personal?.pace ?: racePace(seconds, distance),
        overall = personal?.overall ?: raceRank(place, finishers),
        group = personal?.group ?: raceRank(groupPlace, groupFinishers),
        isBest = personal?.isBest == true,
        cover = event.cover,
    )
}

internal fun MemberResult.timeline(): List<ResultCheckpoint> {
    if (checkpoints.isEmpty()) return circles.entries.sortedBy { it.key }.map { (index, time) ->
        ResultCheckpoint("КП $index", time, "")
    }
    return checkpoints.mapIndexed { index, point ->
        val previous = checkpoints.getOrNull(index - 1)?.elapsed?.let(::raceSeconds)
        val current = raceSeconds(point.elapsed)
        if (point.split.isNotBlank() || current == null || previous == null || current <= previous) point
        else {
            val millis = ((current - previous) * 1000).let { kotlin.math.round(it).toLong() }
            val fraction = (millis % 1000).toString().padStart(3, '0').trimEnd('0')
            point.copy(split = resultTime((millis / 1000).toDouble()) + if (fraction.isEmpty()) "" else ".$fraction")
        }
    }
}
