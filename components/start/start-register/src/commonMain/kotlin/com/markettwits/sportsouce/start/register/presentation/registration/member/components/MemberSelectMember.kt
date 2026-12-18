package com.markettwits.sportsouce.start.register.presentation.registration.member.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.markettwits.core_ui.items.components.textField.DropDownSpinner
import com.markettwits.core_ui.items.components.textField.OutlinedTextFieldBase
import com.markettwits.sportsouce.profile.members.member_common.domain.ProfileMember

@Suppress("NonSkippableComposable")
@Composable
fun MemberSelectMember(
    modifier: Modifier = Modifier,
    selectedNameSurname: String,
    members: List<ProfileMember>,
    enabled: Boolean = true,
    onMemberSelected: (ProfileMember) -> Unit,
) {
    Column(
        modifier = modifier.fillMaxWidth()
    ) {
        DropDownSpinner(
            selectedItem = null,
            onItemSelected = { index, user ->
                if (user != null) onMemberSelected(members[index])
            },
            itemList = members.map { member ->
                val label = member.registrationLabel()
                if (members.count { it.registrationLabel() == label } > 1)
                    "$label · ${member.birthday.ifBlank { "№ ${member.participantUserId ?: member.id}" }}"
                else label
            },
            enabled = enabled && members.isNotEmpty(),
        ) {
            OutlinedTextFieldBase(
                label = "Кого регистрируем",
                value = selectedNameSurname,
                placeholder = {
                    Text(if (members.isEmpty()) "Заполните данные ниже" else "Выберите участника")
                },
                isEnabled = false,
                onValueChange = {}
            )
        }
    }
}
