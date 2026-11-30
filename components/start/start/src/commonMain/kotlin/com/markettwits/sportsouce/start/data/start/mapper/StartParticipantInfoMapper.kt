package com.markettwits.sportsouce.start.data.start.mapper

import com.markettwits.core.time.BaseTimeMapper
import com.markettwits.sportsouce.start.cloud.model.start.StartParticipantInfoRemote
import com.markettwits.sportsouce.start.domain.StartParticipantInfo
import com.markettwits.sportsouce.starts.common.domain.mapStartCalendarDate

internal fun StartParticipantInfoRemote.toDomain(): StartParticipantInfo {
    val timeMapper = BaseTimeMapper()
    val updatesByDate = updates.orEmpty().filter { it.text.isNotBlank() }.sortedByDescending { it.date.trim() }
    val lastUpdate = updatesByDate.firstNotNullOfOrNull {
        timeMapper.mapStartCalendarDate(it.date).takeIf(String::isNotEmpty)
    } ?: updatedAt?.let { timeMapper.mapStartCalendarDate(it).takeIf(String::isNotEmpty) }

    return StartParticipantInfo(
        guide = guide.orEmpty().filter { it.html.isNotBlank() }.map {
            StartParticipantInfo.GuideSection(it.title.trim(), it.html.trim())
        },
        program = program.orEmpty().filter { it.items.isNotEmpty() }.map { day ->
            StartParticipantInfo.ProgramDay(
                date = timeMapper.mapStartCalendarDate(day.date).ifBlank { day.date.trim() },
                items = day.items.map {
                    StartParticipantInfo.ProgramItem(it.time.trim(), it.title.trim(), it.place?.trim()?.takeIf(String::isNotEmpty))
                },
            )
        },
        medicalNote = medicalNote?.trim()?.takeIf(String::isNotEmpty),
        faq = faq.orEmpty().filter { it.question.isNotBlank() && it.answer.isNotBlank() }.map {
            StartParticipantInfo.FaqEntry(it.question.trim(), it.answer.trim())
        },
        updates = updatesByDate.map {
            StartParticipantInfo.Update(
                date = timeMapper.mapStartCalendarDate(it.date).ifBlank { it.date.trim() },
                text = it.text.trim(),
                section = it.section?.trim()?.takeIf(String::isNotEmpty),
            )
        },
        updatedDate = lastUpdate,
    )
}
