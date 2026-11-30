package com.markettwits.sportsouce.profile

import com.markettwits.core.time.BaseTimeMapper
import com.markettwits.sportsouce.auth.cloud.model.sign_in.response.User
import com.markettwits.sportsouce.edit_profile.about.data.EditProfileAboutCloudMapperBase
import com.markettwits.sportsouce.edit_profile.info.data.EditProfileInfoCloudMapperBase
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ProfilePatronymicTest {
    @Test
    fun personalEditorReadsUpdatesAndClearsPatronymic() {
        val mapper = EditProfileInfoCloudMapperBase(BaseTimeMapper())
        val user = User(
            address = null, age = null, birthday = "2000-01-01", commentForAddress = null,
            createdAt = "2026-01-01", id = 1, instagram = null, name = "Анна",
            number = "79000000000", patronymic = "Ивановна", photoId = null,
            sex = "Женский", surname = "Иванова", team = null, telegram = null, vk = null, whatsapp = null,
        )

        val draft = mapper.fetch(user, emptyList(), emptyList()).user
        assertEquals("Ивановна", draft.patronymic)
        assertEquals("Сергеевна", mapper.send(user, draft.copy(patronymic = " Сергеевна ")).patronymic)
        assertNull(mapper.send(user, draft.copy(patronymic = " ")).patronymic)
        assertEquals("Ивановна", EditProfileAboutCloudMapperBase().send(user, "О себе").patronymic)
    }
}
