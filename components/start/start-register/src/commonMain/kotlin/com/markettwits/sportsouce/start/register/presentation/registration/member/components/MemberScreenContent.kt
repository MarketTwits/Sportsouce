package com.markettwits.sportsouce.start.register.presentation.registration.member.components

import com.markettwits.core_ui.items.components.progress.SauceSkeleton
import com.markettwits.core_ui.items.components.progress.SauceSkeletonGroup
import com.markettwits.core_ui.items.components.selection.SauceCheckboxRow
import com.markettwits.core_ui.items.icons.SauceIcons
import com.markettwits.core_ui.items.theme.SauceTheme
import com.markettwits.core_ui.items.theme.SauceSpacing
import com.markettwits.sportsouce.start.register.domain.ageLabel
import com.markettwits.sportsouce.start.register.presentation.registration.member.domain.isPresentInProfileMembers
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import com.markettwits.core_ui.items.components.navigation.sauceVerticalScroll as verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.markettwits.core_ui.items.components.cards.OnBackgroundCard
import com.markettwits.core_ui.items.components.textField.*
import com.markettwits.core_ui.items.screens.AdaptivePane
import com.markettwits.core_ui.items.components.buttons.SauceButton
import com.markettwits.core_ui.items.components.buttons.SauceButtonVariant
import com.markettwits.sportsouce.profile.members.member_common.domain.ProfileMember
import com.markettwits.sportsouce.start.register.domain.StartStatement
import com.markettwits.sportsouce.start.register.presentation.registration.member.domain.isValidEmail
import com.markettwits.sportsouce.start.register.presentation.registration.member.domain.isValidPhone
import com.markettwits.sportsouce.start.register.presentation.registration.member.domain.patronymicError

@Composable
fun MemberScreenContent(
    modifier: Modifier = Modifier,
    userNumber: Int,
    statement: StartStatement,
    members: List<ProfileMember>,
    onValueChanged: (StartStatement) -> Unit,
    isAddToProfileEnabled: Boolean,
    onClickAddToProfile: () -> Unit,
    onMemberSelected: (ProfileMember) -> Unit = { onValueChanged(memberSelectApply(it, statement)) },
    membersLoading: Boolean = false,
    membersError: String? = null,
    onRetryMembers: () -> Unit = {},
    showRequiredErrors: Boolean = false,
) {
    val selectedExistingMemberLabel = members.firstOrNull {
        if (statement.participantUserId != null) it.participantUserId == statement.participantUserId && it.source == statement.participantSource
        else it.name == statement.name && it.surname == statement.surname && it.birthday == statement.birthday
    }?.registrationLabel().orEmpty()
    fun showFeedback(value: String?) = showRequiredErrors || !value.isNullOrBlank()
    val birthdayError = if (showFeedback(statement.birthday)) {
        validateBirthday(statement.birthday).message ?: validateAge(statement.age).message
    } else null
    val cityValidation = if (showFeedback(statement.city)) validateCity(statement.city) else FieldValidation()
    val teamValidation = if (showFeedback(statement.team)) validateTeam(statement.team) else FieldValidation()
    AdaptivePane {
        Column(
            modifier = modifier
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Spacer(modifier = Modifier.height(16.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = SauceTheme.colors.surfaceRaised
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = SauceSpacing.medium, vertical = SauceSpacing.small),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    itemVerticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Участник ${userNumber + 1}",
                        style = MaterialTheme.typography.titleMedium,
                        color = SauceTheme.colors.textPrimary,
                    )
                    MemberContactFace(Modifier.width(IntrinsicSize.Max), statement.contactPerson) {
                        onValueChanged(statement.copy(contactPerson = it))
                    }
                }
            }

            // Выбор существующего участника
            run {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = SauceTheme.colors.surfaceRaised
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Text(
                            text = "Быстрый выбор",
                            style = MaterialTheme.typography.titleMedium,
                            color = SauceTheme.colors.action,
                            fontWeight = MaterialTheme.typography.headlineSmall.fontWeight,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )

                        MemberSelectMember(
                            members = members,
                            selectedNameSurname = selectedExistingMemberLabel,
                            enabled = !membersLoading,
                        ) { member ->
                            onMemberSelected(member)
                        }

                        if (statement.participantSource == ProfileMember.Source.Team && statement.participantUserId != null) {
                            Spacer(Modifier.height(8.dp))
                            RegistrationTeamBadge()
                        }
                        if (membersLoading && members.isEmpty() && membersError == null) {
                            SauceSkeletonGroup(contentDescription = "Загрузка участников") {
                                SauceSkeleton(Modifier.padding(top = SauceSpacing.small).fillMaxWidth().height(SauceSpacing.large))
                            }
                        }
                        membersError?.let { message ->
                            Text(message, style = MaterialTheme.typography.bodySmall,
                                color = SauceTheme.colors.danger.content)
                            SauceButton("Обновить участников", onRetryMembers, variant = SauceButtonVariant.Text)
                        }
                        if (statement.participantSource != ProfileMember.Source.Self && !statement.isPresentInProfileMembers(members)) {
                            Spacer(Modifier.height(SauceSpacing.small))
                            SauceButton(
                                title = "Добавить в профиль",
                                enabled = isAddToProfileEnabled,
                                onClick = onClickAddToProfile,
                                variant = SauceButtonVariant.Outlined,
                            )
                        }
                    }
                }
            }

            // Основная информация
            OnBackgroundCard(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = SauceTheme.colors.surfaceRaised
                ),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Основная информация",
                        style = MaterialTheme.typography.titleMedium,
                        color = SauceTheme.colors.action,
                        fontWeight = MaterialTheme.typography.headlineSmall.fontWeight
                    )

                    OutlinedTextFieldBase(
                        label = "Имя",
                        inputTransformation = PersonNameInput,
                        placeholder = { Text(PersonFieldHints.Name) },
                        value = statement.name,
                        errorMessage = if (showFeedback(statement.name)) validateName(statement.name).message else null,
                        leadingIcon = {
                            FieldLeadingIcon(SauceIcons.User)
                        },
                        onValueChange = {
                            onValueChanged(statement.copy(name = it))
                        }
                    )

                    OutlinedTextFieldBase(
                        label = "Фамилия",
                        inputTransformation = PersonNameInput,
                        placeholder = { Text(PersonFieldHints.Surname) },
                        value = statement.surname,
                        errorMessage = if (showFeedback(statement.surname)) validateSurname(statement.surname).message else null,
                        leadingIcon = {
                            FieldLeadingIcon(SauceIcons.User)
                        },
                        onValueChange = {
                            onValueChanged(statement.copy(surname = it))
                        }
                    )

                    OutlinedTextFieldBase(
                        label = if (statement.patronymicRequired) "Отчество *" else "Отчество (необязательно)",
                        inputTransformation = PersonNameInput,
                        placeholder = { Text(PersonFieldHints.Patronymic) },
                        value = statement.patronymic.orEmpty(),
                        errorMessage = if (showFeedback(statement.patronymic)) statement.patronymicError() else null,
                        leadingIcon = { FieldLeadingIcon(SauceIcons.User) },
                        onValueChange = { onValueChanged(statement.copy(patronymic = it)) },
                    )

                    CalendarTextFiled(
                        value = statement.birthday,
                        textFiled = { calendarModifier ->
                            OutlinedTextFieldBase(
                                modifier = calendarModifier,
                                isEnabled = false,
                                label = "Дата рождения",
                                placeholder = { Text(PersonFieldHints.Birthday) },
                                value = statement.birthday,
                                errorMessage = birthdayError,
                                supportingText = if (statement.birthday.isBlank() || birthdayError != null) null else ({
                                    Text(ageLabel(statement.getSaveAge()), style = MaterialTheme.typography.bodySmall,
                                        color = SauceTheme.colors.textSecondary)
                                }),
                                leadingIcon = { FieldLeadingIcon(SauceIcons.CalendarMonth) },
                                onValueChange = {},
                            )
                        },
                        onValueChanged = { onValueChanged(statement.copy(birthday = it)) },
                    )

                    DropDownSpinner(
                        selectedItem = statement.sex,
                        onItemSelected = { id, value ->
                            onValueChanged(statement.copy(sex = value))
                        },
                        itemList = statement.sexList.map { it.name }
                    ) {
                        OutlinedTextFieldBase(
                            label = "Пол",
                            placeholder = { if (!showRequiredErrors) Text(PersonFieldHints.Sex) },
                            value = statement.sex,
                            isEnabled = false,
                            errorMessage = if (showFeedback(statement.sex)) validateSex(statement.sex).message else null,
                            leadingIcon = {
                                FieldLeadingIcon(SauceIcons.User)
                            }
                        ) {}
                    }
                }
            }

            // Контактная информация
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = SauceTheme.colors.surfaceRaised
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Контактная информация",
                        style = MaterialTheme.typography.titleMedium,
                        color = SauceTheme.colors.action,
                        fontWeight = MaterialTheme.typography.headlineSmall.fontWeight
                    )

                    Text(
                        text = if (statement.contactPerson)
                            "Для контактного участника поля обязательны"
                        else
                            "Для неконтактного участника поля необязательны",
                        style = MaterialTheme.typography.bodySmall,
                        color = SauceTheme.colors.textMuted,
                        fontWeight = MaterialTheme.typography.bodyMedium.fontWeight
                    )

                    OutlinedTextFieldBase(
                        label = "Почта",
                        placeholder = { Text(PersonFieldHints.Email) },
                        value = statement.email,
                        errorMessage = if (showFeedback(statement.email)) {
                            validateEmail(statement.email, statement.contactPerson).message
                        } else null,
                        leadingIcon = {
                            FieldLeadingIcon(SauceIcons.Mail)
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        onValueChange = {
                            onValueChanged(statement.copy(email = it))
                        }
                    )

                    OutlinePhoneTextFiled(
                        label = "Номер телефона",
                        placeholder = PersonFieldHints.Phone,
                        value = statement.phone,
                        errorMessage = if (showFeedback(statement.phone)) {
                            validatePhone(statement.phone, statement.contactPerson).message
                        } else null,
                        leadingIcon = {
                            FieldLeadingIcon(SauceIcons.Phone)
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        onValueChange = {
                            onValueChanged(statement.copy(phone = it))
                        }
                    )
                }
            }

            // Дополнительная информация
            OnBackgroundCard(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = SauceTheme.colors.surfaceRaised
                ),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Дополнительная информация",
                        style = MaterialTheme.typography.titleMedium,
                        color = SauceTheme.colors.action,
                        fontWeight = MaterialTheme.typography.headlineSmall.fontWeight
                    )

                    CityFiled(
                        statement = statement,
                        validation = cityValidation,
                        onValueChanged = onValueChanged::invoke
                    )

                    TeamFiled(
                        statement = statement,
                        validation = teamValidation,
                        onValueChanged = onValueChanged::invoke
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun CityFiled(
    modifier: Modifier = Modifier,
    statement: StartStatement,
    validation: FieldValidation,
    onValueChanged: (StartStatement) -> Unit,
) {
    var cityChecked by rememberSaveable {
        mutableStateOf(false)
    }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (cityChecked) {
            OutlinedTextFieldBase(
                label = "Город",
                placeholder = { Text("Например, Томск") },
                value = statement.city,
                errorMessage = validation.message,
                leadingIcon = {
                    FieldLeadingIcon(SauceIcons.Location)
                },
                onValueChange = {
                    onValueChanged(statement.copy(city = it))
                }
            )
        } else {
            ItemsTextFiledDialog(
                label = "Город",
                placeholder = PersonFieldHints.City.takeUnless { validation.isError },
                value = statement.city,
                items = statement.cities.map { it.name },
                leadingIcon = {
                    FieldLeadingIcon(SauceIcons.Location)
                },
                onValueChanged = {
                    onValueChanged(statement.copy(city = it))
                }
            )
            FieldSupportingText(validation)
        }

        FilterPosition(
            item = "В списке нет моего города",
            checked = cityChecked,
            onClick = { cityChecked = !cityChecked }
        )
    }
}

@Composable
private fun TeamFiled(
    modifier: Modifier = Modifier,
    statement: StartStatement,
    validation: FieldValidation,
    onValueChanged: (StartStatement) -> Unit,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        var teamChecked by rememberSaveable {
            mutableStateOf(false)
        }

        if (teamChecked) {
            OutlinedTextFieldBase(
                label = "Команда",
                value = "Лично",
                isEnabled = false,
                errorMessage = validation.message,
                leadingIcon = {
                    FieldLeadingIcon(SauceIcons.Users)
                },
                onValueChange = {
                    onValueChanged(statement.copy(team = it))
                }
            )
        } else {
            ItemsTextFiledDialog(
                label = "Команда",
                placeholder = PersonFieldHints.Team.takeUnless { validation.isError },
                value = statement.team,
                items = statement.teams.map { it.name },
                leadingIcon = {
                    FieldLeadingIcon(SauceIcons.Users)
                },
                onValueChanged = {
                    onValueChanged(statement.copy(team = it))
                }
            )
            FieldSupportingText(validation)
        }

        FilterPosition(
            item = "Я участвую лично, нет команды",
            checked = teamChecked,
            onClick = {
                onValueChanged(statement.copy(team = "Лично"))
                teamChecked = !teamChecked
            }
        )
    }
}

private data class FieldValidation(val message: String? = null) {
    val isError get() = message != null
}

@Composable
private fun FieldSupportingText(validation: FieldValidation) {
    validation.message?.let {
        Text(it, color = SauceTheme.colors.danger.content, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun FieldLeadingIcon(imageVector: ImageVector) {
    Icon(
        imageVector = imageVector,
        contentDescription = null,
        tint = SauceTheme.colors.textSecondary
    )
}

private fun validateName(value: String): FieldValidation {
    val clean = value.trim()
    val nameRegex = Regex("^[А-Яа-яЁё]+$")
    return when {
        clean.isEmpty() -> FieldValidation("Заполните имя")
        clean.length < 2 -> FieldValidation("Минимум 2 символа")
        !clean.matches(nameRegex) -> FieldValidation("Только русские буквы")
        else -> FieldValidation()
    }
}

private fun validateSurname(value: String): FieldValidation {
    val clean = value.trim()
    val surnameRegex = Regex("^[А-Яа-яЁё]+$")
    return when {
        clean.isEmpty() -> FieldValidation("Заполните фамилию")
        clean.length < 2 -> FieldValidation("Минимум 2 символа")
        !clean.matches(surnameRegex) -> FieldValidation("Только русские буквы")
        else -> FieldValidation()
    }
}

private fun validateBirthday(value: String): FieldValidation {
    val clean = value.trim()
    val dateRegex = Regex("^\\d{2}\\.\\d{2}\\.\\d{4}$")
    return when {
        clean.isEmpty() -> FieldValidation("Укажите дату рождения")
        !clean.matches(dateRegex) -> FieldValidation("Формат: ДД.ММ.ГГГГ")
        else -> FieldValidation()
    }
}

private fun validateSex(value: String): FieldValidation {
    return if (value.trim().isEmpty()) {
        FieldValidation("Выберите пол")
    } else {
        FieldValidation()
    }
}

private fun validateAge(value: String): FieldValidation {
    val age = value.toIntOrNull()
    return when {
        value.isBlank() -> FieldValidation("Возраст не рассчитан")
        age == null -> FieldValidation("Некорректный возраст")
        age < 1 -> FieldValidation("Возраст должен быть не меньше 1 года")
        else -> FieldValidation()
    }
}

private fun validateCity(value: String): FieldValidation {
    val clean = value.trim()
    return when {
        clean.isEmpty() -> FieldValidation("Выберите город")
        clean.length < 3 -> FieldValidation("Минимум 3 символа")
        else -> FieldValidation()
    }
}

private fun validateTeam(value: String): FieldValidation {
    return if (value.trim().isEmpty()) {
        FieldValidation("Выберите команду")
    } else {
        FieldValidation()
    }
}

private fun validateEmail(value: String, isContactPerson: Boolean): FieldValidation {
    val clean = value.trim()
    return when {
        clean.isEmpty() && isContactPerson -> FieldValidation("Для контактного участника email обязателен")
        clean.isEmpty() -> FieldValidation()
        !clean.isValidEmail() -> FieldValidation("Введите корректный email")
        else -> FieldValidation()
    }
}

private fun validatePhone(value: String, isContactPerson: Boolean): FieldValidation {
    val clean = value.trim()
    return when {
        clean.isEmpty() && isContactPerson -> FieldValidation("Для контактного участника телефон обязателен")
        clean.isEmpty() -> FieldValidation()
        !clean.isValidPhone() -> FieldValidation("Введите корректный номер телефона")
        else -> FieldValidation()
    }
}

internal fun isMemberFormValid(
    statement: StartStatement,
    contactPerson: Boolean,
): Boolean {
    if (statement.patronymicError() != null) return false
    return listOf(
        validateName(statement.name),
        validateSurname(statement.surname),
        validateBirthday(statement.birthday),
        validateAge(statement.age),
        validateSex(statement.sex),
        validateCity(statement.city),
        validateTeam(statement.team),
        validateEmail(statement.email, contactPerson),
        validatePhone(statement.phone, contactPerson)
    ).none { it.isError }
}

@Composable
fun FilterPosition(
    item: String,
    checked: Boolean,
    onClick: (String) -> Unit,
) {
    SauceCheckboxRow(label = item, checked = checked, onCheckedChange = { onClick(item) })
}
