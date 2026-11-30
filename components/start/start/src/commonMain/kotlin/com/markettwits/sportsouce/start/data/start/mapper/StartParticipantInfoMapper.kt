package com.markettwits.sportsouce.start.data.start.mapper

import com.markettwits.core.time.BaseTimeMapper
import com.markettwits.core.time.TimePattern
import com.markettwits.sportsouce.start.cloud.model.start.StartParticipantInfoRemote
import com.markettwits.sportsouce.start.domain.StartParticipantInfo
import com.markettwits.sportsouce.starts.common.domain.toStartCalendarDateOrNull
import kotlinx.datetime.LocalDate

internal fun StartParticipantInfoRemote.toDomain(): StartParticipantInfo {
    val timeMapper = BaseTimeMapper()
    fun LocalDate.label() = timeMapper.mapTime(TimePattern.FullWithEmptySpace, toString())

    val updatesByDate = updates.orEmpty().filter { it.text.isNotBlank() }
        .map { it.date.toStartCalendarDateOrNull() to it }
        .sortedByDescending { it.first }
    val lastUpdate = updatesByDate.firstOrNull()?.first ?: updatedAt?.toStartCalendarDateOrNull()

    val programByDate = program.orEmpty().mapNotNull { day ->
        val items = day.items.filter { it.title.isNotBlank() }.map {
            StartParticipantInfo.ProgramItem(it.time.trim(), it.title.trim(), it.place?.trim()?.takeIf(String::isNotEmpty))
        }
        if (items.isEmpty()) return@mapNotNull null
        val date = day.date.toStartCalendarDateOrNull()
        date to StartParticipantInfo.ProgramDay(date?.label() ?: day.date.trim(), items)
    }.sortedWith(compareBy({ it.first == null }, { it.first }))

    return StartParticipantInfo(
        guide = guide.orEmpty().filter { it.html.isNotBlank() }.map {
            StartParticipantInfo.GuideSection(it.title.trim(), it.html.trim())
        },
        program = programByDate.map { it.second },
        medicalNote = medicalNote?.trim()?.takeIf(String::isNotEmpty),
        faq = faq.orEmpty().filter { it.question.isNotBlank() && it.answer.isNotBlank() }.map {
            StartParticipantInfo.FaqEntry(it.question.trim(), it.answer.trim())
        },
        updates = updatesByDate.map { (date, update) ->
            StartParticipantInfo.Update(
                date = date?.label() ?: update.date.trim(),
                text = update.text.trim(),
                section = update.section?.trim()?.takeIf(String::isNotEmpty),
            )
        },
        updatedDate = lastUpdate?.label(),
    )
}
