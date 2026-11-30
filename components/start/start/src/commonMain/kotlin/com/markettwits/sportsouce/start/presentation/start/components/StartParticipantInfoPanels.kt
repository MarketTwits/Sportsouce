package com.markettwits.sportsouce.start.presentation.start.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.History
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.markettwits.core_ui.items.components.buttons.SauceButton
import com.markettwits.core_ui.items.components.buttons.SauceButtonVariant
import com.markettwits.core_ui.items.text.HtmlText
import com.markettwits.core_ui.items.theme.SauceSpacing
import com.markettwits.core_ui.items.theme.SauceTheme
import com.markettwits.sportsouce.start.domain.StartParticipantInfo
import com.markettwits.sportsouce.start.presentation.start.store.StartScreenStore

@Composable
internal fun StartParticipantInfoPanels(
    modifier: Modifier = Modifier,
    state: StartScreenStore.ParticipantInfoState,
    onRetry: () -> Unit,
) {
    val data = state.data
    if (data != null) {
        if (data.guide.isNotEmpty()) StartParticipantGuide(modifier, data.guide)
        if (data.program.isNotEmpty()) StartProgram(modifier, data.program)
        if (data.faq.isNotEmpty()) StartFrequentlyAskedQuestions(modifier, data.faq)
        if (data.updates.isNotEmpty()) StartInformationUpdates(modifier, data.updates)
    }
    if (state.loadFailed) {
        StartContentBasePanel(modifier, "Информация для участников") {
            Text(
                text = if (data != null) {
                    "Не удалось обновить информацию для участников."
                } else {
                    "Не удалось загрузить информацию для участников."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = SauceTheme.colors.textSecondary,
            )
            SauceButton(
                title = "Повторить",
                onClick = onRetry,
                loading = state.isLoading,
                variant = SauceButtonVariant.Outlined,
                fillWidth = false,
            )
        }
    }
}

@Composable
private fun StartParticipantGuide(modifier: Modifier, sections: List<StartParticipantInfo.GuideSection>) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    StartContentBasePanel(
        modifier = modifier,
        label = "Гид участника",
        icon = Icons.Outlined.Description,
        onHeaderClick = { expanded = !expanded },
        expanded = expanded,
    ) {
        AnimatedVisibility(expanded) {
            Column(verticalArrangement = Arrangement.spacedBy(SauceSpacing.medium)) {
                sections.forEachIndexed { index, section ->
                    if (index > 0) HorizontalDivider(color = SauceTheme.colors.border)
                    Column(verticalArrangement = Arrangement.spacedBy(SauceSpacing.small)) {
                        if (section.title.isNotBlank()) {
                            Text(section.title, style = MaterialTheme.typography.titleSmall, color = SauceTheme.colors.textPrimary)
                        }
                        HtmlText(text = section.html, modifier = Modifier.fillMaxWidth(), selectable = true)
                    }
                }
            }
        }
    }
}

@Composable
private fun StartProgram(modifier: Modifier, days: List<StartParticipantInfo.ProgramDay>) {
    var expanded by rememberSaveable { mutableStateOf(true) }
    StartContentBasePanel(
        modifier = modifier,
        label = "Программа",
        icon = Icons.Default.Schedule,
        onHeaderClick = { expanded = !expanded },
        expanded = expanded,
    ) {
        AnimatedVisibility(expanded) {
            Column(verticalArrangement = Arrangement.spacedBy(SauceSpacing.medium)) {
                days.forEachIndexed { index, day ->
                    if (index > 0) HorizontalDivider(color = SauceTheme.colors.border)
                    Column(verticalArrangement = Arrangement.spacedBy(SauceSpacing.medium)) {
                        Text(day.date, style = MaterialTheme.typography.titleSmall, color = SauceTheme.colors.textPrimary)
                        day.items.forEach { item ->
                            Column(verticalArrangement = Arrangement.spacedBy(SauceSpacing.extraSmall)) {
                                Text(item.time, style = MaterialTheme.typography.labelLarge, color = SauceTheme.colors.action)
                                Text(item.title, style = MaterialTheme.typography.bodyMedium, color = SauceTheme.colors.textPrimary)
                                item.place?.let {
                                    Text(it, style = MaterialTheme.typography.bodySmall, color = SauceTheme.colors.textSecondary)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StartFrequentlyAskedQuestions(modifier: Modifier, entries: List<StartParticipantInfo.FaqEntry>) {
    var expandedQuestion by rememberSaveable(entries) { mutableIntStateOf(0) }
    StartContentBasePanel(modifier, "Частые вопросы", Icons.AutoMirrored.Outlined.HelpOutline) {
        Column {
            entries.forEachIndexed { index, entry ->
                if (index > 0) HorizontalDivider(color = SauceTheme.colors.border)
                val expanded = expandedQuestion == index
                StartSectionHeading(
                    title = entry.question,
                    expanded = expanded,
                    onClick = { expandedQuestion = if (expanded) -1 else index },
                )
                AnimatedVisibility(expanded) {
                    Text(
                        text = entry.answer,
                        style = MaterialTheme.typography.bodyMedium,
                        color = SauceTheme.colors.textSecondary,
                    )
                }
            }
        }
    }
}

@Composable
private fun StartInformationUpdates(modifier: Modifier, updates: List<StartParticipantInfo.Update>) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    StartContentBasePanel(
        modifier = modifier,
        label = "Обновления информации",
        icon = Icons.Outlined.History,
        onHeaderClick = { expanded = !expanded },
        expanded = expanded,
    ) {
        AnimatedVisibility(expanded) {
            Column(verticalArrangement = Arrangement.spacedBy(SauceSpacing.medium)) {
                updates.forEachIndexed { index, update ->
                    if (index > 0) HorizontalDivider(color = SauceTheme.colors.border)
                    Column(verticalArrangement = Arrangement.spacedBy(SauceSpacing.extraSmall)) {
                        if (update.date.isNotBlank()) {
                            Text(update.date, style = MaterialTheme.typography.labelLarge, color = SauceTheme.colors.action)
                        }
                        update.section?.let {
                            Text(it, style = MaterialTheme.typography.titleSmall, color = SauceTheme.colors.textPrimary)
                        }
                        Text(update.text, style = MaterialTheme.typography.bodyMedium, color = SauceTheme.colors.textPrimary)
                    }
                }
            }
        }
    }
}
