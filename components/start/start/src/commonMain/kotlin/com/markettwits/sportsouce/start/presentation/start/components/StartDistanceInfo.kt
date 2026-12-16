package com.markettwits.sportsouce.start.presentation.start.components

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.markettwits.core_ui.items.components.buttons.SauceButton
import com.markettwits.core_ui.items.components.buttons.SauceButtonVariant
import com.markettwits.core_ui.items.components.buttons.SauceClickTarget
import com.markettwits.core_ui.items.components.progress.SauceLinearProgressIndicator
import com.markettwits.core_ui.items.text.HtmlText
import com.markettwits.core_ui.items.text.readingHtml
import com.markettwits.core_ui.items.theme.*
import com.markettwits.sportsouce.start.cloud.model.start.fields.DistinctDistance
import com.markettwits.sportsouce.start.presentation.membres.models.MembersDistance
import com.markettwits.sportsouce.start.presentation.membres.models.StartMembersUi
import kotlin.math.roundToInt

private const val previewCount = 3

@Composable
internal fun StartDistanceInfo(
    modifier: Modifier = Modifier,
    distances: List<DistinctDistance>,
    membersUi: List<StartMembersUi>? = null,
    onMembers: ((MembersDistance) -> Unit)? = null,
) {
    if (distances.isEmpty()) return
    val ids = remember(distances) { distances.map { it.id } }
    var expanded by rememberSaveable(ids) { mutableStateOf(false) }
    var selected by rememberSaveable(ids) { mutableStateOf<Int?>(null) }
    var statisticsVisible by rememberSaveable { mutableStateOf(true) }
    StartContentBasePanel(modifier, "Дистанции", Icons.AutoMirrored.Filled.DirectionsRun,
        onHeaderClick = if (distances.size > previewCount) ({ expanded = !expanded }) else null, expanded = expanded) {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(SauceSpacing.medium)) {
            val row: @Composable (DistinctDistance) -> Unit = { item ->
                DistanceRow(item, selected == item.id) {
                    selected = if (selected == item.id) null else item.id
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(SauceSpacing.extraSmall)) {
                distances.take(previewCount).forEach { row(it) }
                if (distances.size > previewCount) {
                    SauceExpansion(expanded) {
                        Column(verticalArrangement = Arrangement.spacedBy(SauceSpacing.extraSmall)) {
                            distances.drop(previewCount).forEach { row(it) }
                        }
                    }
                    SauceButton(if (expanded) "Свернуть" else "Ещё ${distances.size - previewCount}",
                        onClick = { expanded = !expanded }, variant = SauceButtonVariant.Text)
                }
            }
            if (!membersUi.isNullOrEmpty()) {
                HorizontalDivider(color = SauceTheme.colors.border)
                DistanceStatistics(membersUi, statisticsVisible, onMembers, distances) { statisticsVisible = !statisticsVisible }
            }
        }
    }
}

@Composable
internal fun LegacyStartProgram(
    modifier: Modifier,
    summary: String,
    members: List<StartMembersUi>,
    onMembers: ((MembersDistance) -> Unit)? = null,
) {
    if (summary.isBlank() && members.isEmpty()) return
    var expanded by rememberSaveable { mutableStateOf(false) }
    StartContentBasePanel(modifier, "Программа", Icons.AutoMirrored.Filled.DirectionsRun) {
        if (summary.isNotBlank()) {
            HtmlText(text = remember(summary) { summary.readingHtml() },
                style = MaterialTheme.typography.bodyMedium, selectable = true)
        }
        if (members.isNotEmpty()) {
            if (summary.isNotBlank()) HorizontalDivider(color = SauceTheme.colors.border)
            DistanceStatistics(members, expanded, onMembers, distances = null) { expanded = !expanded }
        }
    }
}

@Composable
private fun DistanceStatistics(
    members: List<StartMembersUi>,
    expanded: Boolean,
    onMembers: ((MembersDistance) -> Unit)?,
    distances: List<DistinctDistance>?,
    toggle: () -> Unit,
) {
    Column {
        StartSectionHeading("Регистрации", Icons.Outlined.BarChart, onClick = toggle, expanded = expanded)
        SauceExpansion(expanded) {
            val rows = remember(members, distances) {
                val knownIds = distances.orEmpty().groupBy({ it.name.trim() }, { it.id })
                members.groupBy { it.distance.trim() }.map { (name, registrations) ->
                    val ids = registrations.mapNotNull { it.distanceId }.distinct().ifEmpty { knownIds[name].orEmpty() }
                    MembersDistance(name, ids) to registrations.size
                }
            }
            Column(Modifier.fillMaxWidth().padding(top = SauceSpacing.small),
                verticalArrangement = Arrangement.spacedBy(SauceSpacing.small)) {
                rows.forEach { (distance, count) ->
                    val fraction = count.toFloat() / members.size
                    val canOpen = onMembers != null && distance.title.isNotBlank() &&
                        (distances == null || distance.ids.isNotEmpty())
                    val bar: @Composable (Modifier) -> Unit = { modifier ->
                        SauceLinearProgressIndicator(
                            modifier = modifier,
                            label = distance.title.ifBlank { "Без дистанции" },
                            progress = fraction,
                            valueLabel = "$count · ${shareLabel(fraction)}",
                            animateOnEnter = true,
                        )
                    }
                    if (canOpen) {
                        SauceClickTarget(
                            onClick = { onMembers(distance) },
                            onClickLabel = "Участники · ${distance.title}",
                        ) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(SauceSpacing.extraSmall)) {
                                bar(Modifier.weight(1f))
                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null,
                                    modifier = Modifier.size(SauceSizes.icon - SauceSpacing.extraSmall),
                                    tint = SauceTheme.colors.textMuted)
                            }
                        }
                    } else bar(Modifier)
                }
            }
        }
    }
}

private fun shareLabel(fraction: Float): String = when {
    fraction < .01f -> "<1%"
    fraction > .99f && fraction < 1f -> ">99%"
    else -> "${(fraction * 100).roundToInt()}%"
}

private val tags = Regex("<[^>]*>")

internal fun DistinctDistance.descriptionForDetails(): String? =
    listOfNotNull(detailedDescription, description).firstOrNull { html ->
        val text = html.replace(tags, "").replace("&nbsp;", " ").trim()
        (text.isNotBlank() && !name.contains(text, ignoreCase = true)) || html.contains("<img", ignoreCase = true)
    }

@Composable
private fun DistanceRow(item: DistinctDistance, expanded: Boolean, toggle: () -> Unit) {
    val details = remember(item) { item.descriptionForDetails()?.readingHtml() }
    val colors = SauceTheme.colors
    Surface(Modifier.fillMaxWidth(), shape = SauceShapes.field,
        color = if (expanded) colors.actionSoft else colors.surfaceSubtle) {
        Column {
            if (details == null) {
                Text(item.name, Modifier.fillMaxWidth().padding(SauceSpacing.medium),
                    style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
            } else {
                StartSectionHeading(item.name, modifier = Modifier.padding(horizontal = SauceSpacing.medium),
                    titleStyle = MaterialTheme.typography.titleSmall, expanded = expanded, onClick = toggle)
                SauceExpansion(expanded) {
                    HtmlText(text = details, style = MaterialTheme.typography.bodyMedium, selectable = true,
                        modifier = Modifier.padding(start = SauceSpacing.medium, end = SauceSpacing.medium, bottom = SauceSpacing.medium))
                }
            }
        }
    }
}
