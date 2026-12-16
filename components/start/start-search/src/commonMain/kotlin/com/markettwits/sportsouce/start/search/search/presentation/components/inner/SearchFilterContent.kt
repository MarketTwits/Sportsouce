package com.markettwits.sportsouce.start.search.search.presentation.components.inner

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import com.markettwits.core.time.BaseTimeMapper
import com.markettwits.core.time.mapDateRange
import com.markettwits.core_ui.items.components.buttons.SauceButton
import com.markettwits.core_ui.items.components.buttons.SauceButtonVariant
import com.markettwits.core_ui.items.theme.SauceMotion
import com.markettwits.core_ui.items.theme.SauceSpacing
import com.markettwits.core_ui.items.theme.SauceTheme
import com.markettwits.sportsouce.start.search.filter.presentation.component.StartFilterUi
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import kotlin.time.Clock

@Composable
internal fun SearchFilterContent(
    summary: List<String>,
    onClickRemoveFilter: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth().padding(horizontal = SauceSpacing.large),
        horizontalArrangement = Arrangement.spacedBy(SauceSpacing.small),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BoxWithConstraints(Modifier.weight(1f)) {
            val label = compactFilterSummary(summary, maxWidth)
            Crossfade(label, animationSpec = SauceMotion.feedback()) { text ->
                Text(
                    text = text,
                    modifier = Modifier.fillMaxWidth().semantics { contentDescription = summary.joinToString(", ") },
                    color = SauceTheme.colors.textSecondary,
                    style = MaterialTheme.typography.labelLarge,
                    softWrap = false,
                    maxLines = 1,
                )
            }
        }
        SauceButton(
            title = "Сбросить",
            onClick = onClickRemoveFilter,
            variant = SauceButtonVariant.Text,
            fillWidth = false,
        )
    }
}

fun StartFilterUi.summaryValues(currentYear: Int = Clock.System.todayIn(TimeZone.currentSystemDefault()).year): List<String> {
    val first = fromDate ?: toDate
    val period = first?.let {
        val label = BaseTimeMapper().mapDateRange(it.toString(), toDate?.toString())
        val compact = if (it.year == currentYear) label.removeSuffix(" $currentYear") else label
        when {
            fromDate == null -> "По $compact"
            toDate == null -> "С $compact"
            else -> compact
        }
    }
    val sort = item(StartFilterUi.Key.Sort)
    return listOfNotNull(period) + items.filterNot { it == sort }.flatMap { it.selected }.filter { it.isNotBlank() }
}

/** Measure complete values at the current type scale, keeping room for the hidden count. */
@Composable
fun compactFilterSummary(values: List<String>, width: Dp): String {
    val measurer = rememberTextMeasurer()
    val style = MaterialTheme.typography.labelLarge
    val pixels = with(LocalDensity.current) { width.roundToPx() }
    return remember(values, measurer, style, pixels) {
        fun fits(text: String) = measurer.measure(text, style, softWrap = false).size.width < pixels
        val all = values.joinToString(" · ")
        if (all.isEmpty() || fits(all)) return@remember all
        val visible = mutableListOf<String>()
        for (value in values) {
            val count = values.size - visible.size - 1
            if (fits((visible + value + "ещё $count").joinToString(" · "))) visible += value
        }
        if (visible.isNotEmpty()) (visible + "ещё ${values.size - visible.size}").joinToString(" · ")
        else "Выбрано ${values.size}".takeIf(::fits) ?: "+${values.size}"
    }
}
