package com.markettwits.sportsouce.start.presentation.start.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.History
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import com.markettwits.core_ui.items.components.buttons.SauceButton
import com.markettwits.core_ui.items.components.buttons.SauceButtonVariant
import com.markettwits.core_ui.items.components.cards.OnBackgroundCard
import com.markettwits.core_ui.items.components.selection.SauceScrollableTabs
import com.markettwits.core_ui.items.text.HtmlText
import com.markettwits.core_ui.items.theme.SauceMotion
import com.markettwits.core_ui.items.theme.SauceShapes
import com.markettwits.core_ui.items.theme.SauceSpacing
import com.markettwits.core_ui.items.theme.SauceTheme
import com.markettwits.sportsouce.start.domain.StartParticipantInfo
import com.markettwits.sportsouce.start.presentation.start.store.StartScreenStore

internal enum class StartParticipantSection(val tab: String, val title: String) {
    Guide("Гид", "Гид участника"),
    Program("Программа", "Программа"),
    Faq("FAQ", "Частые вопросы"),
    Updates("Обновления", "Обновления информации"),
}

@Composable
internal fun StartParticipantInfoPanels(
    modifier: Modifier = Modifier,
    state: StartScreenStore.ParticipantInfoState,
    selectedSection: StartParticipantSection?,
    onSelect: (StartParticipantSection) -> Unit,
    onRetry: () -> Unit,
) {
    val data = state.data
    val sections = buildList {
        if (!data?.guide.isNullOrEmpty()) add(StartParticipantSection.Guide)
        if (!data?.program.isNullOrEmpty()) add(StartParticipantSection.Program)
        if (!data?.faq.isNullOrEmpty()) add(StartParticipantSection.Faq)
        if (!data?.updates.isNullOrEmpty()) add(StartParticipantSection.Updates)
    }
    val selected = selectedSection?.takeIf { it in sections }
        ?: StartParticipantSection.Program.takeIf { it in sections }
        ?: sections.firstOrNull()

    if (data != null && selected != null) {
        val stateHolder = rememberSaveableStateHolder()
        OnBackgroundCard(modifier) {
            if (sections.size > 1) {
                SauceScrollableTabs(
                    labels = sections.map { it.tab },
                    selectedIndex = sections.indexOf(selected),
                    onSelected = { onSelect(sections[it]) },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = SauceSpacing.small),
                    compact = true,
                )
                HorizontalDivider(color = SauceTheme.colors.border)
            }
            AnimatedContent(
                targetState = selected,
                transitionSpec = {
                    val spec = tween<Float>(SauceMotion.feedbackMillis, easing = SauceMotion.feedbackEasing)
                    fadeIn(spec) togetherWith fadeOut(spec)
                },
                label = "start participant section",
            ) { section ->
                stateHolder.SaveableStateProvider(section.name) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(SauceSpacing.large),
                        verticalArrangement = Arrangement.spacedBy(SauceSpacing.medium),
                    ) {
                        StartSectionHeading(section.title, modifier = Modifier.semantics { heading() })
                        when (section) {
                            StartParticipantSection.Guide -> StartInfoAccordion(data.guide.map { it.title }) { index ->
                                HtmlText(text = data.guide[index].html, modifier = Modifier.fillMaxWidth(), selectable = true)
                            }
                            StartParticipantSection.Program -> StartProgram(data.program)
                            StartParticipantSection.Faq -> StartInfoAccordion(data.faq.map { it.question }) { index ->
                                Text(data.faq[index].answer, style = MaterialTheme.typography.bodyMedium,
                                    color = SauceTheme.colors.textSecondary)
                            }
                            StartParticipantSection.Updates -> StartInformationUpdates(data.updates)
                        }
                    }
                }
            }
        }
    }
    if (state.loadFailed) {
        StartContentBasePanel(modifier, "Информация для участников") {
            Text(
                text = if (selected != null) "Не удалось обновить информацию для участников." else
                    "Не удалось загрузить информацию для участников.",
                style = MaterialTheme.typography.bodyMedium,
                color = SauceTheme.colors.textSecondary,
            )
            SauceButton("Повторить", onRetry, loading = state.isLoading,
                variant = SauceButtonVariant.Outlined, fillWidth = false)
        }
    }
}

@Composable
internal fun StartLatestUpdate(modifier: Modifier, update: StartParticipantInfo.Update, onClick: () -> Unit) {
    StartContentBasePanel(modifier, "Последнее изменение", Icons.Outlined.History) {
        Text(update.text, style = MaterialTheme.typography.bodyMedium, color = SauceTheme.colors.textPrimary,
            maxLines = 2, overflow = TextOverflow.Ellipsis)
        SauceButton("Все изменения", onClick, variant = SauceButtonVariant.Soft, fillWidth = false)
    }
}

@Composable
private fun StartInfoAccordion(titles: List<String>, content: @Composable (Int) -> Unit) {
    var expandedIndex by rememberSaveable { mutableIntStateOf(0) }
    Column {
        titles.forEachIndexed { index, title ->
            if (index > 0) HorizontalDivider(color = SauceTheme.colors.border)
            if (title.isBlank()) {
                content(index)
            } else {
                val expanded = expandedIndex == index
                StartSectionHeading(title = title, expanded = expanded,
                    onClick = { expandedIndex = if (expanded) -1 else index })
                AnimatedVisibility(expanded) {
                    Column(Modifier.fillMaxWidth().padding(bottom = SauceSpacing.medium)) { content(index) }
                }
            }
        }
    }
}

@Composable
private fun StartProgram(days: List<StartParticipantInfo.ProgramDay>) {
    Column(verticalArrangement = Arrangement.spacedBy(SauceSpacing.medium)) {
        days.forEach { day ->
            Surface(shape = SauceShapes.card, color = SauceTheme.colors.surfaceSubtle) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(SauceSpacing.medium),
                    verticalArrangement = Arrangement.spacedBy(SauceSpacing.small),
                ) {
                    if (day.date.isNotBlank()) {
                        Text(day.date, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleSmall,
                            color = SauceTheme.colors.textPrimary)
                    }
                    day.items.forEachIndexed { index, item ->
                        if (index > 0) HorizontalDivider(color = SauceTheme.colors.border)
                        Column(verticalArrangement = Arrangement.spacedBy(SauceSpacing.extraSmall)) {
                            if (item.time.isNotBlank()) {
                                Surface(shape = SauceShapes.badge, color = SauceTheme.colors.actionSoft,
                                    contentColor = SauceTheme.colors.onActionSoft) {
                                    Text(item.time, Modifier.padding(horizontal = SauceSpacing.small,
                                        vertical = SauceSpacing.extraSmall), style = MaterialTheme.typography.labelLarge)
                                }
                            }
                            Text(item.title, style = MaterialTheme.typography.bodyLarge, color = SauceTheme.colors.textPrimary)
                            item.place?.let {
                                Text(it, style = MaterialTheme.typography.bodyMedium, color = SauceTheme.colors.textSecondary)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StartInformationUpdates(updates: List<StartParticipantInfo.Update>) {
    Column(verticalArrangement = Arrangement.spacedBy(SauceSpacing.medium)) {
        updates.groupBy { it.date }.forEach { (date, changes) ->
            Column(verticalArrangement = Arrangement.spacedBy(SauceSpacing.small)) {
                if (date.isNotBlank()) {
                    Text(date, Modifier.semantics { heading() }, style = MaterialTheme.typography.labelLarge,
                        color = SauceTheme.colors.action)
                }
                changes.forEach { update ->
                    Surface(shape = SauceShapes.card, color = SauceTheme.colors.surfaceSubtle) {
                        Column(
                            Modifier.fillMaxWidth().padding(SauceSpacing.medium),
                            verticalArrangement = Arrangement.spacedBy(SauceSpacing.extraSmall),
                        ) {
                            update.section?.let {
                                Text(it, style = MaterialTheme.typography.labelMedium, color = SauceTheme.colors.textSecondary)
                            }
                            Text(update.text, style = MaterialTheme.typography.bodyLarge, color = SauceTheme.colors.textPrimary)
                        }
                    }
                }
            }
        }
    }
}
