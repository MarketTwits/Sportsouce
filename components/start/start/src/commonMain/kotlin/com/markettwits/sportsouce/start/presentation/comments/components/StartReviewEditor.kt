package com.markettwits.sportsouce.start.presentation.comments.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.byValue
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.markettwits.core_ui.items.components.navigation.sauceVerticalScroll
import com.markettwits.core_ui.items.components.textField.BoundlessTextFieldBase
import com.markettwits.core_ui.items.theme.SauceShapes
import com.markettwits.core_ui.items.theme.SauceSizes
import com.markettwits.core_ui.items.theme.SauceSpacing
import com.markettwits.core_ui.items.theme.SauceTheme
import com.markettwits.sportsouce.start.domain.CRITERIA_REVIEW_SCALE
import com.markettwits.sportsouce.start.domain.MAX_REVIEW_TEXT_LENGTH
import com.markettwits.sportsouce.start.domain.MIN_REVIEW_TEXT_LENGTH
import com.markettwits.sportsouce.start.presentation.comments.store.StartReviewDraft

@Composable
internal fun StartReviewEditor(
    draft: StartReviewDraft,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    onTextChanged: (String) -> Unit,
    onScoreChanged: (Int, Int) -> Unit,
) {
    val colors = SauceTheme.colors
    Column(
        modifier.sauceVerticalScroll(rememberScrollState()).padding(SauceSpacing.large),
        verticalArrangement = Arrangement.spacedBy(SauceSpacing.large),
    ) {
        Text(
            "Оцените каждый пункт от 1 до $CRITERIA_REVIEW_SCALE.",
            style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary,
        )
        draft.criteria.forEachIndexed { index, criterion ->
            Column(verticalArrangement = Arrangement.spacedBy(SauceSpacing.extraSmall)) {
                Text(criterion.title, Modifier.semantics { heading() },
                    style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                criterion.description?.let {
                    Text(it, style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                }
                ReviewScoreOptions(criterion.title, draft.scores.getOrNull(index), enabled) { onScoreChanged(index, it) }
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(SauceSpacing.extraSmall)) {
            BoundlessTextFieldBase(
                modifier = Modifier.fillMaxWidth().clip(SauceShapes.field).border(1.dp, colors.border, SauceShapes.field),
                value = draft.text,
                isEnabled = enabled,
                singleLine = false,
                minLines = 4,
                maxLines = 8,
                label = { Text("Ваш отзыв") },
                placeholder = { Text("Расскажите, что понравилось и что можно улучшить") },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                inputTransformation = reviewTextLimit,
                onValueChange = onTextChanged,
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Минимум $MIN_REVIEW_TEXT_LENGTH символов",
                    style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                Text("${draft.text.length}/$MAX_REVIEW_TEXT_LENGTH",
                    style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
            }
        }
    }
}

private val reviewTextLimit = InputTransformation.byValue { current, proposed ->
    // Older reviews can exceed the current limit. Allow edits that shorten them.
    if (proposed.length <= MAX_REVIEW_TEXT_LENGTH || proposed.length < current.length) proposed else current
}

@Composable
private fun ReviewScoreOptions(criterion: String, selected: Int?, enabled: Boolean, onSelect: (Int) -> Unit) {
    val colors = SauceTheme.colors
    val gap = SauceSpacing.extraSmall
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val columns = listOf(10, 5, 2).firstOrNull {
            maxWidth >= SauceSizes.touchTarget * it + gap * (it - 1)
        } ?: 1
        Column(Modifier.fillMaxWidth().selectableGroup(), verticalArrangement = Arrangement.spacedBy(gap)) {
            (1..CRITERIA_REVIEW_SCALE).chunked(columns).forEach { scores ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
                    scores.forEach { score ->
                        val active = selected == score
                        Box(
                            Modifier.weight(1f).heightIn(min = SauceSizes.touchTarget)
                                .clip(SauceShapes.field)
                                .background(if (active) colors.actionSoft else colors.surfaceSubtle)
                                .border(1.dp, if (active) colors.action else colors.border, SauceShapes.field)
                                .selectable(active, enabled = enabled, role = Role.RadioButton, onClick = { onSelect(score) })
                                .semantics { contentDescription = "$criterion, $score из $CRITERIA_REVIEW_SCALE" },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                score.toString(),
                                style = MaterialTheme.typography.labelLarge,
                                color = if (active) colors.onActionSoft else colors.textPrimary,
                            )
                        }
                    }
                }
            }
        }
    }
}
