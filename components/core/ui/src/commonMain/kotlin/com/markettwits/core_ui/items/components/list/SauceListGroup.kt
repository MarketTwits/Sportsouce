package com.markettwits.core_ui.items.components.list

import androidx.compose.foundation.layout.*
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.markettwits.core_ui.items.components.cards.OnBackgroundCard
import com.markettwits.core_ui.items.theme.SauceSpacing
import com.markettwits.core_ui.items.theme.SauceTheme

class SauceListGroupScope internal constructor() {
    internal val items = mutableListOf<@Composable () -> Unit>()

    fun item(content: @Composable () -> Unit) {
        items += content
    }
}

/** Grouped card section with consistent title, padding, and inset dividers between rows. */
@Composable
fun SauceListGroup(
    modifier: Modifier = Modifier,
    title: String? = null,
    titleStyle: TextStyle = MaterialTheme.typography.titleMedium,
    contentPadding: PaddingValues = PaddingValues(SauceSpacing.small),
    dividerStartIndent: Dp = 44.dp,
    content: SauceListGroupScope.() -> Unit,
) {
    val entries = SauceListGroupScope().apply(content).items
    if (entries.isEmpty()) return
    val colors = SauceTheme.colors
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(SauceSpacing.medium),
    ) {
        if (!title.isNullOrBlank()) {
            Text(
                text = title,
                modifier = Modifier.semantics { heading() },
                style = titleStyle,
                color = colors.textPrimary,
            )
        }
        OnBackgroundCard {
            Column(Modifier.fillMaxWidth().padding(contentPadding)) {
                entries.forEachIndexed { index, entry ->
                    if (index > 0) {
                        HorizontalDivider(
                            modifier = Modifier.padding(start = dividerStartIndent, end = SauceSpacing.small),
                            color = colors.border,
                        )
                    }
                    entry()
                }
            }
        }
    }
}
