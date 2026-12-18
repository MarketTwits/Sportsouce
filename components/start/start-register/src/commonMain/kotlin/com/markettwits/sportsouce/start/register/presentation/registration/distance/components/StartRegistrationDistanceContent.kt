package com.markettwits.sportsouce.start.register.presentation.registration.distance.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.markettwits.sportsouce.start.register.presentation.registration.registration.components.MissingField
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import com.markettwits.core_ui.items.theme.SauceTheme
import com.markettwits.core_ui.items.theme.SauceSpacing
import com.markettwits.sportsouce.start.register.domain.StartStatement
import com.markettwits.sportsouce.start.register.presentation.registration.common.domain.models.StartRegistrationDistance
import com.markettwits.sportsouce.start.register.presentation.registration.common.domain.models.StartRegistrationStatementAnswer
import com.markettwits.sportsouce.start.register.presentation.registration.distance.components.member.StartRegistrationMemberCard
import com.markettwits.sportsouce.start.register.presentation.registration.member.domain.RegistrationMemberValidatorBase


@Composable
internal fun StartRegistrationDistanceContent(
    modifier: Modifier = Modifier,
    distance: StartRegistrationDistance,
    invalidStageIds: Set<Int>,
    missingFields: List<MissingField>,
    validationAttemptTick: Int,
    onClickStartStatement: (StartStatement) -> Unit,
    onChangeStatementField: (StartRegistrationStatementAnswer) -> Unit,
    onChangeDistanceField: (StartRegistrationStatementAnswer) -> Unit,
) {
    Column(modifier = modifier) {
        val firstMember = distance.stages.firstOrNull { stage ->
            stage.stage.id in invalidStageIds || missingFields.any { it.stageId == stage.stage.id }
        }?.stage?.id?.takeIf { it in invalidStageIds }
        val firstField = missingFields.firstOrNull()?.takeIf { firstMember == null }
        distance.stages.forEach {
            StartRegistrationMemberContent(
                memberModifier = Modifier.revealValidationError(firstMember == it.stage.id, validationAttemptTick),
                title = it.stage.name,
                missingIds = missingFields.filter { field -> field.stageId == it.stage.id }.map { field -> field.fieldId },
                firstMissingId = firstField?.takeIf { field -> field.stageId == it.stage.id }?.fieldId,
                additionalFields = it.stage.additionalFields,
                startStatement = it.statement,
                isValidationError = invalidStageIds.contains(it.stage.id),
                validationAttemptTick = validationAttemptTick,
                onClickStartStatement = onClickStartStatement,
                onChangeAdditionalField = onChangeStatementField
            )
        }
        RenderAdditionalFields(
            modifier = Modifier.padding(horizontal = SauceSpacing.large, vertical = SauceSpacing.small),
            fields = distance.answers,
            missingIds = missingFields.filter { it.stageId == null }.map { it.fieldId },
            firstMissingId = firstField?.takeIf { it.stageId == null }?.fieldId,
            validationAttemptTick = validationAttemptTick,
            onFieldChanged = onChangeDistanceField
        )
    }
}

@Composable
private fun StartRegistrationMemberContent(
    memberModifier: Modifier,
    title: String,
    missingIds: List<Int>,
    firstMissingId: Int?,
    startStatement: StartStatement,
    additionalFields: List<StartRegistrationStatementAnswer>,
    isValidationError: Boolean,
    validationAttemptTick: Int,
    onClickStartStatement: (StartStatement) -> Unit,
    onChangeAdditionalField: (StartRegistrationStatementAnswer) -> Unit,
) {
    val isMemberValid = RegistrationMemberValidatorBase().validateFields(startStatement).isSuccess
    Column {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = SauceSpacing.large, vertical = SauceSpacing.small),
            verticalArrangement = Arrangement.spacedBy(SauceSpacing.extraSmall),
        ) {
            Text(
                text = title,
                color = SauceTheme.colors.textPrimary,
                style = MaterialTheme.typography.titleMedium,
                overflow = TextOverflow.Ellipsis
            )
            if (!isMemberValid) {
                Text(
                    text = "* Данные для регистрации не заполнены",
                    color = if (isValidationError) SauceTheme.colors.danger.content else SauceTheme.colors.textMuted,
                    style = MaterialTheme.typography.labelLarge,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        StartRegistrationMemberCard(
            modifier = memberModifier,
            startStatement = startStatement,
            isValidationError = isValidationError,
            validationAttemptTick = validationAttemptTick,
            onClickStartStatement = onClickStartStatement
        )
        RenderAdditionalFields(
            modifier = Modifier.padding(horizontal = SauceSpacing.large, vertical = SauceSpacing.small),
            fields = additionalFields,
            missingIds = missingIds,
            firstMissingId = firstMissingId,
            validationAttemptTick = validationAttemptTick,
            onFieldChanged = onChangeAdditionalField
        )
    }
}
