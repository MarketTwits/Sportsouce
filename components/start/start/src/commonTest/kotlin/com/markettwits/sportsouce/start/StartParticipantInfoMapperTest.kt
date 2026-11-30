package com.markettwits.sportsouce.start

import com.markettwits.sportsouce.start.cloud.model.start.StartParticipantInfoRemote
import com.markettwits.sportsouce.start.data.start.mapper.toDomain
import com.markettwits.sportsouce.start.domain.StartParticipantInfo
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class StartParticipantInfoMapperTest {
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
