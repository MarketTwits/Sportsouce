package com.markettwits.sportsouce.start.register.presentation.registration.distance.component

import com.arkivanov.essenty.instancekeeper.InstanceKeeper
import com.markettwits.core_ui.items.event.EventContent
import com.markettwits.sportsouce.start.register.domain.StartStatement
import com.markettwits.sportsouce.start.register.presentation.registration.common.domain.models.StartRegistrationStageWithStatement
import com.markettwits.sportsouce.start.register.presentation.registration.common.domain.models.StartRegistrationStatementAnswer
import com.markettwits.sportsouce.start.register.presentation.registration.common.domain.models.hasValue
import com.markettwits.sportsouce.start.register.presentation.registration.common.domain.models.visibleAdditionalFieldAnswers
import com.markettwits.sportsouce.start.register.presentation.registration.member.domain.RegistrationMemberValidatorBase
import com.markettwits.sportsouce.start.register.presentation.registration.registration.components.StartRegistrationStagePage
import com.markettwits.sportsouce.start.register.presentation.registration.registration.components.MissingField
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

class StartDistanceFeature(
    innerState : StartRegistrationStagePage.Registration,
    private val onMessage: (EventContent) -> Unit,
) : InstanceKeeper.Instance {

    val state: MutableStateFlow<StartRegistrationStagePage.Registration> = MutableStateFlow(innerState)

    private val coroutineScope = CoroutineScope(Dispatchers.Main.immediate)

    fun onChangeStartStatement(startStatement: StartStatement) {
        coroutineScope.launch {
            val newState = updateStartStatement(state.value, startStatement)
            val updatedState = startStatement.stageId?.let { stageId ->
                newState.copy(invalidStageIds = newState.invalidStageIds - stageId)
            } ?: newState
            state.emit(updatedState)
        }
    }

    fun onChangeAnswer(
        startRegisterAnswer: StartRegistrationStatementAnswer,
        isDistanceAnswer : Boolean
    ) {
        coroutineScope.launch {
            val newState = if (isDistanceAnswer)
                    updateDistanceAnswers(startRegisterAnswer)
                else
                    updateStageAdditionalFields(startRegisterAnswer)
            val remaining = if (newState.missingFields.isEmpty()) emptyList() else
                newState.requiredAnswersMissing().filter { it in newState.missingFields }
            state.emit(newState.copy(missingFields = remaining))
        }
    }

    fun onClickGoNext(
        onGoNext : (StartRegistrationStagePage.Registration) -> Unit,
    ) {
        val page = state.value
        val validator = RegistrationMemberValidatorBase()
        val invalidMembers = page.distance.stages.mapNotNull {
            validator.validateFields(it.statement).exceptionOrNull()?.let { error -> it.stage.id to error }
        }
        val missing = page.requiredAnswersMissing()
        val invalid = invalidMembers.isNotEmpty() || missing.isNotEmpty()
        val validated = page.copy(
            invalidStageIds = invalidMembers.map { it.first }.toSet(),
            missingFields = missing,
            validationAttemptTick = if (invalid) page.validationAttemptTick + 1 else 0,
        )
        state.value = validated
        if (!invalid) onGoNext(validated)
        invalidMembers.firstOrNull()?.second?.message?.let { onMessage(EventContent(false, it)) }
    }

    private fun StartRegistrationStagePage.Registration.requiredAnswersMissing(): List<MissingField> = buildList {
        fun checkFields(stageId: Int?, fields: List<StartRegistrationStatementAnswer>) {
            fields.visibleAdditionalFieldAnswers().forEach {
                if (!it.field.isOptional && !it.hasValue()) add(MissingField(stageId, it.field.id))
            }
        }
        distance.stages.forEach { checkFields(it.stage.id, it.stage.additionalFields) }
        checkFields(null, distance.answers)
    }

    private fun updateStartStatement(
        distance: StartRegistrationStagePage.Registration,
        updatedStatement: StartStatement
    ): StartRegistrationStagePage.Registration {
        val updatedStages = distance.distance.stages.map {
            if (it.stage.id == updatedStatement.stageId) {
                StartRegistrationStageWithStatement(
                    statement = updatedStatement,
                    stage = it.stage
                )
            } else {
                StartRegistrationStageWithStatement(
                    statement = it.statement,
                    stage = it.stage
                )
            }
        }
        return distance.copy(distance = distance.distance.copy(stages = updatedStages))
    }

    fun updateStageAdditionalFields(
        startRegisterAnswer: StartRegistrationStatementAnswer
    ): StartRegistrationStagePage.Registration {
        val registration = state.value
        val updatedStages = registration.distance.stages.map { stageWithStatement ->
            val fields = stageWithStatement.stage.additionalFields
            val updatedFields = updateAnswers(fields, startRegisterAnswer)
            if (updatedFields !== fields) {
                val updatedStage = stageWithStatement.stage.copy(
                    additionalFields = updatedFields,
                )
                stageWithStatement.copy(stage = updatedStage)
            } else {
                stageWithStatement
            }
        }
        return registration.copy(
            distance = registration.distance.copy(
                stages = updatedStages
            )
        )
    }

    fun updateDistanceAnswers(
        startRegisterAnswer: StartRegistrationStatementAnswer
    ): StartRegistrationStagePage.Registration {
        val registration = state.value
        val updatedAnswers = updateAnswers(registration.distance.answers, startRegisterAnswer)
        return registration.copy(
            distance = registration.distance.copy(
                answers = updatedAnswers
            )
        )
    }

    private fun updateAnswers(
        answers: List<StartRegistrationStatementAnswer>,
        startRegisterAnswer: StartRegistrationStatementAnswer
    ): List<StartRegistrationStatementAnswer> {
        val fieldId = startRegisterAnswer.field.id
        if (answers.visibleAdditionalFieldAnswers().none { it.field.id == fieldId }) return answers

        return when {
            answers.any { it.field.id == fieldId } -> answers.map { if (it.field.id == fieldId) startRegisterAnswer else it }
            startRegisterAnswer.hasValue() -> answers + startRegisterAnswer
            else -> answers
        }
    }
}
