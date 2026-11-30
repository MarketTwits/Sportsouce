package com.markettwits.sportsouce.start.register.presentation.distances.component

import com.arkivanov.decompose.ComponentContext
import com.markettwits.IntentAction
import com.markettwits.sportsouce.start.cloud.model.start.fields.DistinctDistance
import com.markettwits.sportsouce.start.register.presentation.distances.components.availability
import com.markettwits.sportsouce.start.register.presentation.registration.registration.component.StartRegistrationInput

class StartDistancesComponentBase(
    componentContext: ComponentContext,
    private val input: StartDistancesInput,
    private val output: StartDistancesOutput,
    private val intentAction: IntentAction,
) : ComponentContext by componentContext, StartDistancesComponent {

    override val state: StartDistancesInput = input

    override fun onClickDistance(distinctDistance: DistinctDistance) {
        if (distinctDistance.availability().canSelect) {
            output.onClickDistance(getSelectedDistance(distinctDistance))
        }
    }

    override fun onClickGoBack() {
        output.onClickGoBack()
    }

    override fun onClickUrl(url: String) {
        intentAction.openWebPage(url)
    }

    private fun getSelectedDistance(
        distinctDistance: DistinctDistance
    ): StartRegistrationInput {
        input.let {
            val matchingDistance = it.mapDistance.find { it.id == distinctDistance.id }
            val combo = matchingDistance?.combo.orEmpty()
            val comboId = matchingDistance?.id?.takeIf { combo.isNotEmpty() }
            val distances = if (combo.isNotEmpty()) {
                it.distance.filter { it.id in combo }
            } else {
                listOf(distinctDistance)
            }
            return StartRegistrationInput(
                startId = it.startId,
                paymentType = it.paymentType,
                comboId = comboId,
                startTitle = input.startTitle,
                distances = distances,
                regType = it.regType,
                isPaymentDisabled = input.paymentDisabled
            )
        }
    }


}