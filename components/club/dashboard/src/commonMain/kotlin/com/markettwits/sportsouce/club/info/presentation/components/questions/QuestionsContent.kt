package com.markettwits.sportsouce.club.info.presentation.components.questions

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import com.markettwits.core_ui.items.components.buttons.SauceClickTarget
import com.markettwits.core_ui.items.components.divider.BaseDivider
import com.markettwits.core_ui.items.components.list.SauceEmptyIllustration
import com.markettwits.core_ui.items.components.navigation.SauceLazyColumn
import com.markettwits.core_ui.items.theme.SauceExpansion
import com.markettwits.core_ui.items.theme.SauceMotion
import com.markettwits.core_ui.items.theme.SauceSizes
import com.markettwits.core_ui.items.theme.SauceSpacing
import com.markettwits.core_ui.items.theme.SauceTheme
import com.markettwits.sportsouce.club.common.presentation.ClubNotice
import com.markettwits.sportsouce.club.info.domain.models.Question
import com.markettwits.sportsouce.club.info.presentation.components.ClubInfoDescription

@Composable
internal fun QuestionsContent(modifier: Modifier = Modifier, questions: List<Question>) {
    var expanded by rememberSaveable { mutableStateOf(emptyList<Int>()) }
    SauceLazyColumn(
        modifier.fillMaxWidth(),
        contentPadding = PaddingValues(start = SauceSpacing.large, end = SauceSpacing.large, bottom = SauceSpacing.large),
    ) {
        if (questions.isEmpty()) {
            item { ClubNotice("Вопросов пока нет", "Информацию можно уточнить при записи на тренировку.", illustration = SauceEmptyIllustration.Messages) }
        }
        itemsIndexed(questions, key = { _, question -> question.id }) { index, question ->
            val open = question.id in expanded
            ClubQuestion(question, open) {
                expanded = if (open) expanded - question.id else expanded + question.id
            }
            if (index < questions.lastIndex) BaseDivider()
        }
    }
}

@Composable
private fun ClubQuestion(question: Question, open: Boolean, onClick: () -> Unit) {
    val colors = SauceTheme.colors
    val angle by animateFloatAsState(if (open) 180f else 0f, SauceMotion.resize(), label = "Question arrow")
    SauceClickTarget(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().semantics { stateDescription = if (open) "Развёрнуто" else "Свёрнуто" },
        onClickLabel = if (open) "Свернуть ответ" else "Показать ответ",
    ) {
        Row(
            Modifier.fillMaxWidth().padding(vertical = SauceSpacing.medium),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(SauceSpacing.medium),
        ) {
            Text(question.question, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
            Icon(
                Icons.Default.ExpandMore,
                contentDescription = null,
                modifier = Modifier.size(SauceSizes.icon).graphicsLayer { rotationZ = angle },
                tint = if (open) colors.action else colors.textSecondary,
            )
        }
    }
    SauceExpansion(open) {
        ClubInfoDescription(question.answer, Modifier.padding(bottom = SauceSpacing.medium))
    }
}
