package com.markettwits.sportsouce.start.presentation.start.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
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
                    compact = true,
                    equalWidth = true,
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
                        if (section != StartParticipantSection.Program || sections.size == 1) {
                            StartSectionHeading(section.title, modifier = Modifier.semantics { heading() })
                        }
                        when (section) {
                            StartParticipantSection.Guide -> StartInfoAccordion(data.guide.map { it.title }) { index ->
                                HtmlText(text = data.guide[index].html, modifier = Modifier.fillMaxWidth(), selectable = true)
                            }
                            StartParticipantSection.Program -> StartProgram(data.program)
                            StartParticipantSection.Faq -> StartInfoAccordion(data.faq.map { it.question }) { index ->
                                Text(data.faq[index].answer, style = MaterialTheme.typography.bodyLarge,
                                    color = SauceTheme.colors.textPrimary)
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
    val colors = SauceTheme.colors
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = colors.success.container,
        contentColor = colors.textPrimary,
        shape = SauceShapes.card,
        border = BorderStroke(1.dp, colors.success.content.copy(alpha = .25f)),
    ) {
        BoxWithConstraints(
            Modifier.fillMaxWidth().padding(horizontal = SauceSpacing.large, vertical = SauceSpacing.medium),
        ) {
            val message = buildAnnotatedString {
                withStyle(SpanStyle(fontWeight = FontWeight.Medium)) { append("Обновлено:") }
                append(" ")
                append(update.text)
            }
            val action: @Composable () -> Unit = {
                SauceButton("Все изменения", onClick, variant = SauceButtonVariant.Soft, fillWidth = false)
            }
            if (maxWidth >= 420.dp * LocalDensity.current.fontScale) {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(SauceSpacing.medium),
                ) {
                    Text(message, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium,
                        maxLines = 2, overflow = TextOverflow.Ellipsis)
                    action()
                }
            } else {
                Column(
                    Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(SauceSpacing.small),
                ) {
                    Text(message, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center,
                        maxLines = 4, overflow = TextOverflow.Ellipsis)
                    action()
                }
            }
        }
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
                StartSectionHeading(
                    title = title,
                    modifier = Modifier.padding(vertical = SauceSpacing.extraSmall),
                    expanded = expanded,
                    onClick = { expandedIndex = if (expanded) -1 else index },
                    titleStyle = MaterialTheme.typography.bodyLarge,
                )
                AnimatedVisibility(expanded) {
                    Column(
                        Modifier.fillMaxWidth()
                            .padding(top = SauceSpacing.small, bottom = SauceSpacing.large)
                            .background(SauceTheme.colors.surfaceSubtle, SauceShapes.field)
                            .padding(SauceSpacing.medium),
                    ) { content(index) }
                }
            }
        }
    }
}

@Composable
private fun StartProgram(days: List<StartParticipantInfo.ProgramDay>) {
    val colors = SauceTheme.colors
    val timeStyle = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum")
    val measureText = rememberTextMeasurer()
    val density = LocalDensity.current
    val titleFontSize = MaterialTheme.typography.bodyLarge.fontSize
    val minimumDetailsWidth = with(density) { (titleFontSize.toDp() * 8).coerceAtLeast(160.dp) }
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val timeColumnWidth = (maxWidth / 4).coerceIn(56.dp, 96.dp)
        val detailsWidth = maxWidth - timeColumnWidth - SauceSpacing.medium
        Column(verticalArrangement = Arrangement.spacedBy(SauceSpacing.large)) {
            days.forEach { day ->
                Column {
                    if (day.date.isNotBlank()) {
                        Text(
                            day.date,
                            Modifier.fillMaxWidth().background(colors.actionSoft, SauceShapes.field)
                                .padding(horizontal = SauceSpacing.medium, vertical = SauceSpacing.small)
                                .semantics { heading() },
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.onActionSoft,
                        )
                    }
                    day.items.forEachIndexed { index, item ->
                        if (index > 0) HorizontalDivider(color = colors.border)
                        val rowModifier = Modifier.fillMaxWidth().padding(vertical = SauceSpacing.medium)
                        val timeFits = item.time.isNotBlank() && detailsWidth >= minimumDetailsWidth && with(density) {
                            measureText.measure(item.time, timeStyle, softWrap = false).size.width.toDp() < timeColumnWidth
                        }
                        if (timeFits) {
                            Row(rowModifier, horizontalArrangement = Arrangement.spacedBy(SauceSpacing.medium)) {
                                Text(item.time, Modifier.width(timeColumnWidth).padding(top = 2.dp),
                                    style = timeStyle, color = colors.action)
                                StartProgramDetails(item, Modifier.weight(1f))
                            }
                        } else {
                            Column(rowModifier, verticalArrangement = Arrangement.spacedBy(SauceSpacing.extraSmall)) {
                                if (item.time.isNotBlank()) Text(item.time, style = timeStyle, color = colors.action)
                                StartProgramDetails(item)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StartProgramDetails(item: StartParticipantInfo.ProgramItem, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(SauceSpacing.extraSmall)) {
        Text(item.title, style = MaterialTheme.typography.bodyLarge,
            color = SauceTheme.colors.textPrimary)
        item.place?.let {
            Text(it, style = MaterialTheme.typography.bodyMedium, color = SauceTheme.colors.textSecondary)
        }
    }
}

@Composable
private fun StartInformationUpdates(updates: List<StartParticipantInfo.Update>) {
    val colors = SauceTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(SauceSpacing.large)) {
        updates.groupBy { it.date }.forEach { (date, changes) ->
            Column {
                if (date.isNotBlank()) {
                    Text(
                        date, Modifier.semantics { heading() }, style = MaterialTheme.typography.labelLarge,
                        color = colors.action,
                    )
                }
                changes.forEachIndexed { index, update ->
                    if (index > 0) HorizontalDivider(color = colors.border)
                    Column(
                        Modifier.fillMaxWidth().padding(vertical = SauceSpacing.medium),
                        verticalArrangement = Arrangement.spacedBy(SauceSpacing.extraSmall),
                    ) {
                        update.section?.let {
                            Text(it, style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                        }
                        Text(update.text, style = MaterialTheme.typography.bodyLarge, color = colors.textPrimary)
                    }
                }
            }
        }
    }
}
