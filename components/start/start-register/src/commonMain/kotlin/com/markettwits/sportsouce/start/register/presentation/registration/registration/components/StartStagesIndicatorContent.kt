package com.markettwits.sportsouce.start.register.presentation.registration.registration.components

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.markettwits.core_ui.items.components.topbar.sauceLiquidGlassSurface
import com.markettwits.core_ui.items.theme.SauceSpacing
import com.markettwits.core_ui.items.theme.SauceTheme
import com.markettwits.sportsouce.start.register.presentation.registration.common.domain.models.StartRegistrationDistance
import com.markettwits.sportsouce.start.register.presentation.registration.common.domain.models.StartRegistrationInfo
import com.markettwits.sportsouce.start.register.presentation.registration.common.domain.models.StartRegistrationPriceResult
import kotlinx.serialization.Serializable

@Composable
internal fun StartStagesIndicatorContent(
    modifier: Modifier = Modifier,
    currentIndex: Int,
    startRegistrationStage: List<StartRegistrationStagePage>,
) {
    // The payment page ID can differ from its position in the stack.
    val active = startRegistrationStage.indexOfFirst { it.id == currentIndex }
    val stage = startRegistrationStage.getOrNull(active) ?: return
    val count = startRegistrationStage.size
    val step = "Шаг ${active + 1} из $count"
    val label = when (stage) {
        is StartRegistrationStagePage.Pay -> stage.title
        is StartRegistrationStagePage.Registration -> if (stage.distance.stages.size > 1) "Участники" else "Участник"
        StartRegistrationStagePage.Empty -> return
    }
    val colors = SauceTheme.colors
    val compact = LocalDensity.current.fontScale > 1.3f
    Text(
        text = buildAnnotatedString {
            withStyle(SpanStyle(color = colors.action)) { append(step) }
            if (!compact) append(" · $label")
        },
        modifier = modifier
            .padding(top = SauceSpacing.extraSmall)
            .sauceLiquidGlassSurface(shadowElevation = 0.dp)
            .padding(horizontal = SauceSpacing.small, vertical = SauceSpacing.extraSmall / 2)
            .clearAndSetSemantics {
                progressBarRangeInfo = ProgressBarRangeInfo((active + 1).toFloat(), 0f..count.toFloat())
                stateDescription = step
                contentDescription = label
            },
        style = MaterialTheme.typography.labelMedium,
        color = colors.textSecondary,
        textAlign = TextAlign.Center,
    )
}

@Serializable
data class MissingField(val stageId: Int?, val fieldId: Int)

@Serializable
sealed interface StartRegistrationStagePage {

    val id: Int

    val title: String

    val description: String

    val isNextPayPage: Boolean

    val isGoBackAvailable: Boolean

    val isGoNextAvailable: Boolean

    @Serializable
    data class Registration(
        override val id: Int,
        override val title: String,
        override val description: String,
        override val isGoBackAvailable: Boolean,
        override val isNextPayPage: Boolean,
        override val isGoNextAvailable: Boolean = true,
        val distance: StartRegistrationDistance,
        val invalidStageIds: Set<Int> = emptySet(),
        val validationAttemptTick: Int = 0,
        val missingFields: List<MissingField> = emptyList(),
    ) : StartRegistrationStagePage

    @Serializable
    data class Pay(
        override val id: Int,
        override val title: String,
        override val description: String,
        override val isNextPayPage: Boolean = false,
        override val isGoBackAvailable: Boolean = true,
        override val isGoNextAvailable: Boolean = false,
        val price: StartRegistrationPriceResult,
        val startInfo: StartRegistrationInfo,
        val distances: List<StartRegistrationDistance>
    ) : StartRegistrationStagePage

    @Serializable
    data object Empty : StartRegistrationStagePage {
        override val id: Int = 0
        override val title: String = ""
        override val description: String = ""
        override val isNextPayPage: Boolean = false
        override val isGoBackAvailable: Boolean = false
        override val isGoNextAvailable: Boolean = false
    }
}

internal fun List<StartRegistrationDistance>.createStartStagesContent(
    startInfo: StartRegistrationInfo
): List<StartRegistrationStagePage> {
    val items: MutableList<StartRegistrationStagePage> = mapIndexed { index, item ->
        StartRegistrationStagePage.Registration(
            id = index,
            distance = item,
            title = item.title,
            description = item.description,
            isNextPayPage = this.size == index + 1,
            isGoBackAvailable = index != 0
        )
    }.toMutableList()
    val payStage = StartRegistrationStagePage.Pay(
        id = this.size + 1,
        title = "Оплата",
        description = "",
        price = StartRegistrationPriceResult.Empty,
        startInfo = startInfo,
        distances = this
    )
    items.add(payStage)
    return items
}

internal fun List<StartRegistrationStagePage>.getRegistrationsStage(): List<StartRegistrationStagePage.Registration> =
    filterIsInstance<StartRegistrationStagePage.Registration>()

internal fun List<StartRegistrationDistance>.getDistancesId(): List<Int> = flatMap {
    it.stages.map {
        it.stage.distanceId
    }
}
