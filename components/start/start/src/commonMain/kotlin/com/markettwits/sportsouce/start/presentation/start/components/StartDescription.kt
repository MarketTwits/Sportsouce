package com.markettwits.sportsouce.start.presentation.start.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import com.markettwits.core_ui.items.text.ExpandableHtmlText
import com.markettwits.core_ui.items.text.readingHtml

@Composable
internal fun StartDescription(modifier: Modifier, description: String) {
    val body = remember(description) { description.readingHtml() }
    ExpandableHtmlText(body, modifier, style = MaterialTheme.typography.bodyMedium)
}
