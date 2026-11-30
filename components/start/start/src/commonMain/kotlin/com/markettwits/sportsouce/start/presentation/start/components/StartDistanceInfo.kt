package com.markettwits.sportsouce.start.presentation.start.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import com.markettwits.core_ui.items.components.progress.SauceLinearProgressIndicator
import com.markettwits.core_ui.items.components.status.SauceStatusBadge
import com.markettwits.core_ui.items.theme.*
import com.markettwits.sportsouce.start.cloud.model.start.fields.DistinctDistance
import com.markettwits.sportsouce.start.presentation.membres.models.StartMembersUi

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun StartDistanceInfo(modifier: Modifier = Modifier, distances: List<DistinctDistance>, membersUi: List<StartMembersUi>? = null) {
    if (distances.isEmpty()) return
    var expanded by rememberSaveable(distances.map { it.id }) { mutableStateOf(false) }
    var statisticsVisible by rememberSaveable { mutableStateOf(true) }
    StartContentBasePanel(modifier, "Дистанции", Icons.AutoMirrored.Filled.DirectionsRun,
        onHeaderClick = if (distances.size > 3) ({ expanded = !expanded }) else null, expanded = expanded) {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(SauceSpacing.medium)) {
            FlowRow(
                Modifier.fillMaxWidth().animateContentSize(tween(SauceMotion.feedbackMillis, easing = SauceMotion.feedbackEasing)),
                horizontalArrangement = Arrangement.spacedBy(SauceSpacing.small),
                verticalArrangement = Arrangement.spacedBy(SauceSpacing.small)) {
                (if (expanded) distances else distances.take(3)).forEach { SauceStatusBadge(it.name, showIndicator = false) }
            }
            if (!membersUi.isNullOrEmpty()) {
                val counts = remember(membersUi) { membersUi.groupingBy { it.distance }.eachCount() }
                val maximum = remember(counts) { counts.values.maxOrNull() ?: 1 }
                HorizontalDivider(color = SauceTheme.colors.border)
                StartSectionHeading("Регистрации", Icons.Outlined.BarChart,
                    onClick = { statisticsVisible = !statisticsVisible }, expanded = statisticsVisible)
                AnimatedVisibility(statisticsVisible,
                    enter = expandVertically(tween(SauceMotion.feedbackMillis)),
                    exit = shrinkVertically(tween(SauceMotion.feedbackMillis))) {
                    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(SauceSpacing.medium)) {
                        counts.forEach { (distance, count) ->
                            SauceLinearProgressIndicator(label = distance, progress = count.toFloat() / maximum,
                                valueLabel = count.toString())
                        }
                    }
                }
            }
        }
    }
}
