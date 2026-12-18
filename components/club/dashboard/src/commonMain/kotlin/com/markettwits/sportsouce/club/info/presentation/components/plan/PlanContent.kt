package com.markettwits.sportsouce.club.info.presentation.components.plan

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import com.markettwits.core_ui.items.components.buttons.SauceButton
import com.markettwits.core_ui.items.components.navigation.SauceLazyColumn
import com.markettwits.core_ui.items.text.HtmlText
import com.markettwits.core_ui.items.theme.SauceShapes
import com.markettwits.core_ui.items.theme.SauceSpacing
import com.markettwits.core_ui.items.theme.SauceTheme
import com.markettwits.sportsouce.club.info.domain.models.ClubFeature

private val defaultSteps = listOf(
    "Записаться и прийти на бесплатную пробную тренировку.",
    "После тренировки поможем выбрать абонемент и расписание.",
    "Выберем цель и дальнейший план.",
    "Тренируемся, общаемся в команде и достигаем результата.",
)

@Composable
internal fun ClubPlanContent(onClickSubscribe: () -> Unit, steps: List<ClubFeature> = emptyList()) {
    val descriptions = if (steps.isEmpty()) defaultSteps else steps.map { it.description }
    SauceLazyColumn(
        Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(
            start = SauceSpacing.large, end = SauceSpacing.large,
            top = SauceSpacing.small, bottom = SauceSpacing.large,
        ),
    ) {
        items(descriptions.size) { index ->
            Row(
                Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(SauceSpacing.medium),
            ) {
                Column(Modifier.fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        Modifier.defaultMinSize(SauceSpacing.section, SauceSpacing.section)
                            .background(SauceTheme.colors.actionSoft, SauceShapes.button)
                            .clearAndSetSemantics { contentDescription = "Шаг ${index + 1}" },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            (index + 1).toString(),
                            Modifier.padding(SauceSpacing.extraSmall),
                            style = MaterialTheme.typography.labelLarge,
                            color = SauceTheme.colors.action,
                        )
                    }
                    if (index < descriptions.lastIndex) {
                        VerticalDivider(
                            modifier = Modifier.weight(1f).padding(vertical = SauceSpacing.extraSmall),
                            color = SauceTheme.colors.border,
                        )
                    }
                }
                HtmlText(
                    modifier = Modifier.weight(1f).padding(top = SauceSpacing.extraSmall, bottom = SauceSpacing.extraLarge),
                    text = descriptions[index],
                    style = MaterialTheme.typography.bodyMedium,
                    color = SauceTheme.colors.textPrimary,
                    showImages = false,
                )
            }
        }
        item { SauceButton("Посмотреть расписание", onClickSubscribe) }
    }
}
