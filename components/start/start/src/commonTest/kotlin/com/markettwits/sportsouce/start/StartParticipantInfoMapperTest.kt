package com.markettwits.sportsouce.start

import com.markettwits.sportsouce.start.cloud.model.start.StartParticipantInfoRemote
import com.markettwits.sportsouce.start.data.start.mapper.toDomain
import com.markettwits.sportsouce.start.domain.StartParticipantInfo
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class StartParticipantInfoMapperTest {
    @Test
    fun programKeepsExplicitYearsAndSortsByNovosibirskCalendarDay() {
        val item = StartParticipantInfoRemote.ProgramItem(" 9:30–11:00 ", " Выдача номеров ", " ")
        val result = StartParticipantInfoRemote(
            startId = 315,
            program = listOf(
                StartParticipantInfoRemote.ProgramDay(" 2027-01-02 ", listOf(item)),
                StartParticipantInfoRemote.ProgramDay("2026-12-31T18:00:00Z", listOf(item, item.copy(title = " "))),
                StartParticipantInfoRemote.ProgramDay("2026-12-31", listOf(item.copy(place = " Стадион "))),
                StartParticipantInfoRemote.ProgramDay("2025-12-12", listOf(item)),
                StartParticipantInfoRemote.ProgramDay("2028-02-29", listOf(item)),
                StartParticipantInfoRemote.ProgramDay("Дата уточняется", listOf(item)),
                StartParticipantInfoRemote.ProgramDay("2026-02-28", emptyList()),
            ),
        ).toDomain()

        assertEquals(
            listOf("12 декабря 2025", "31 декабря 2026", "1 января 2027", "2 января 2027",
                "29 февраля 2028", "Дата уточняется"),
            result.program.map { it.date },
        )
        assertEquals(StartParticipantInfo.ProgramItem("9:30–11:00", "Выдача номеров", "Стадион"),
            result.program[1].items.single())
        assertEquals(StartParticipantInfo.ProgramItem("9:30–11:00", "Выдача номеров", null),
            result.program[2].items.single())
    }

    @Test
    fun updatesUseLocalDatesForSortingAndPreserveThePublishedOrderWithinOneDay() {
        val result = StartParticipantInfoRemote(
            startId = 315,
            updates = listOf(
                StartParticipantInfoRemote.Update(" 2026-11-30 ", "Текущий год"),
                StartParticipantInfoRemote.Update(" 2026-12-31T18:00:00Z ", "Новый год в Новосибирске"),
                StartParticipantInfoRemote.Update("Уточняется", "Без даты"),
                StartParticipantInfoRemote.Update("2027-01-01", "Изменение от 1 января"),
                StartParticipantInfoRemote.Update("2025-12-12", "Архив"),
            ),
        ).toDomain()

        assertEquals("1 января 2027", result.updatedDate)
        assertEquals(
            listOf("Новый год в Новосибирске", "Изменение от 1 января", "Текущий год", "Архив", "Без даты"),
            result.updates.map { it.text },
        )
        assertEquals(result.updates[0].date, result.updates[1].date)
    }

    @Test
    fun emptySupplementaryFieldsAreOmittedAndLastUpdateUsesTheCalendarDate() {
        val remote = StartParticipantInfoRemote(
            startId = 349,
            medicalNote = " ",
            faq = listOf(StartParticipantInfoRemote.FaqEntry("Где получить номер?", " В зоне регистрации "),
                StartParticipantInfoRemote.FaqEntry("Нет ответа", "")),
            updates = listOf(
                StartParticipantInfoRemote.Update("2026-11-22", "Опубликован гид", "Гид участника"),
                StartParticipantInfoRemote.Update("2026-11-24T22:25:35.000Z", "Уточнено время", " "),
                StartParticipantInfoRemote.Update("2026-11-28", " "),
            ),
            updatedAt = "2026-11-30",
        )
        val result = remote.toDomain()

        assertEquals("25 ноября 2026", result.updatedDate)
        assertNull(result.medicalNote)
        assertEquals(listOf("В зоне регистрации"), result.faq.map { it.answer })
        assertEquals(listOf("Уточнено время", "Опубликован гид"), result.updates.map { it.text })
        assertNull(result.updates.first().section)
        assertEquals("25 ноября 2026", remote.copy(updates = null, updatedAt = "2026-11-24T22:25:35.000Z").toDomain().updatedDate)
        assertEquals(StartParticipantInfo(), StartParticipantInfoRemote(startId = 349).toDomain())
    }
}
