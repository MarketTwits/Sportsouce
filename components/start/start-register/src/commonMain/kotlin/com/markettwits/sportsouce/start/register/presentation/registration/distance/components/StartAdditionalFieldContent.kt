package com.markettwits.sportsouce.start.register.presentation.registration.distance.components

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import com.markettwits.core_ui.items.components.cards.OnBackgroundCard
import com.markettwits.core_ui.items.theme.SauceSpacing
import com.markettwits.core_ui.items.theme.SauceTheme
import com.markettwits.core_ui.items.theme.SauceShapes
import androidx.compose.ui.unit.dp
import com.markettwits.sportsouce.start.register.presentation.registration.common.domain.models.StartRegistrationAdditionalField
import com.markettwits.sportsouce.start.register.presentation.registration.common.domain.models.StartRegistrationStatementAnswer
import com.markettwits.sportsouce.start.register.presentation.registration.common.domain.models.visibleAdditionalFieldAnswers
import com.markettwits.sportsouce.start.register.presentation.registration.distance.components.fields.*

@Composable
internal fun RenderAdditionalFields(
    modifier: Modifier = Modifier,
    fields: List<StartRegistrationStatementAnswer>,
    missingIds: List<Int> = emptyList(),
    firstMissingId: Int? = null,
    validationAttemptTick: Int = 0,
    onFieldChanged: (StartRegistrationStatementAnswer) -> Unit
) {
    if (fields.isEmpty()) return

    OnBackgroundCard(modifier = modifier) { contentModifier ->
        Column(
            modifier = contentModifier.padding(SauceSpacing.large),
            verticalArrangement = Arrangement.spacedBy(SauceSpacing.large),
        ) {
            Text(
                text = "Дополнительные поля",
                style = MaterialTheme.typography.titleSmall,
                color = SauceTheme.colors.textPrimary,
            )
            fields.visibleAdditionalFieldAnswers().forEach { field ->
                key(field.field.id, field.field.type) {
                    Column(verticalArrangement = Arrangement.spacedBy(SauceSpacing.small)) {
                        val message = if (field.field.id in missingIds) field.field.requiredMessage() else null
                        Column(Modifier.revealValidationError(field.field.id == firstMissingId, validationAttemptTick)) {
                            RenderAdditionalField(field = field, errorMessage = message, onFieldChanged = onFieldChanged)
                        }
                        if (field.field.imageUrls.isNotEmpty()) {
                            AdditionalFieldImages(title = field.field.title, imageUrls = field.field.imageUrls)
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun RenderAdditionalField(
    field: StartRegistrationStatementAnswer,
    errorMessage: String?,
    onFieldChanged: (StartRegistrationStatementAnswer) -> Unit
) {

    val choiceError = errorMessage != null && (field.field.type == StartRegistrationAdditionalField.Type.CHECKBOX ||
        field.field.type == StartRegistrationAdditionalField.Type.MULTISELECT)
    val choiceModifier = if (choiceError) Modifier.border(1.dp, SauceTheme.colors.danger.content, SauceShapes.field)
        .padding(SauceSpacing.small) else Modifier
    when (field.field.type) {
        StartRegistrationAdditionalField.Type.TEXT -> AdditionalFieldText(
            errorMessage = errorMessage,
            field = field,
            onFieldChanged = onFieldChanged
        )

        StartRegistrationAdditionalField.Type.NUMBER -> AdditionalFieldNumber(
            errorMessage = errorMessage,
            field = field,
            onFieldChanged = onFieldChanged
        )

        StartRegistrationAdditionalField.Type.CHECKBOX -> AdditionalFiledCheckBox(
            modifier = choiceModifier,
            field = field,
            onFieldChanged = onFieldChanged
        )

        StartRegistrationAdditionalField.Type.DATA -> AdditionalFieldTextData(
            errorMessage = errorMessage,
            field = field,
            onFieldChanged = onFieldChanged
        )

        StartRegistrationAdditionalField.Type.TIME -> AdditionalFieldTextTime(
            errorMessage = errorMessage,
            field = field,
            onFieldChanged = onFieldChanged
        )

        StartRegistrationAdditionalField.Type.MULTISELECT -> AdditionalFieldMultiselect(
            modifier = choiceModifier,
            field = field,
            onFieldChanged = onFieldChanged
        )

        StartRegistrationAdditionalField.Type.SINGLE_SELECT -> AdditionalFieldSingleSelect(
            errorMessage = errorMessage,
            field = field,
            onFieldChanged = onFieldChanged
        )
    }
    if (choiceError) {
        Text(errorMessage, Modifier.semantics { error(errorMessage) },
            style = MaterialTheme.typography.bodySmall, color = SauceTheme.colors.danger.content)
    }
}

private fun StartRegistrationAdditionalField.requiredMessage(): String = when {
    title.trim().equals("Размер", ignoreCase = true) -> "Выберите размер"
    type == StartRegistrationAdditionalField.Type.SINGLE_SELECT -> "Выберите вариант"
    type == StartRegistrationAdditionalField.Type.MULTISELECT -> "Выберите хотя бы один вариант"
    type == StartRegistrationAdditionalField.Type.CHECKBOX -> "Отметьте обязательный пункт"
    else -> "Заполните поле «$title»"
}

@Composable
internal fun Modifier.revealValidationError(first: Boolean, attempt: Int): Modifier {
    val reveal = remember { BringIntoViewRequester() }
    val focus = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    // Move only on submission. Fixing one answer must not steal focus for the next field.
    LaunchedEffect(attempt) {
        if (first && attempt > 0) {
            withFrameNanos { }
            // Touch-mode selectors may decline focus. Do not leave a previous editor highlighted.
            focusManager.clearFocus()
            focus.requestFocus()
            reveal.bringIntoView()
        }
    }
    return this.focusRequester(focus).bringIntoViewRequester(reveal)
}
