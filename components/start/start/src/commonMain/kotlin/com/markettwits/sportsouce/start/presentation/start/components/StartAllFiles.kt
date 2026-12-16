package com.markettwits.sportsouce.start.presentation.start.components

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import com.markettwits.core_ui.items.components.buttons.SauceButton
import com.markettwits.core_ui.items.components.buttons.SauceButtonVariant
import com.markettwits.core_ui.items.components.divider.BaseDivider
import com.markettwits.core_ui.items.components.list.SauceActionRow
import com.markettwits.core_ui.items.theme.SauceMotion
import com.markettwits.core_ui.items.theme.SauceTheme
import com.markettwits.sportsouce.start.domain.StartItem

@Composable
internal fun StartAllFiles(
    modifier: Modifier = Modifier,
    results: List<StartItem.Result> = emptyList(),
    usefulLinks: List<StartItem.Result> = emptyList(),
    conditionFile: StartItem.ConditionFile? = null,
    onClickResults: (() -> Unit)? = null,
    sections: StartSections = remember { StartSections() },
    onClickFile: (String) -> Unit,
) {
    val protocols = results.filter { it.url.isNotBlank() }.map { FileItem(it.name, it.url) }
    if (protocols.isNotEmpty()) sections.Anchor(StartSection.Protocols) {
        StartContentBasePanel(modifier, "Результаты") {
            if (onClickResults != null) {
                SauceButton("Смотреть результаты старта", onClickResults, variant = SauceButtonVariant.Soft)
                BaseDivider()
            }
            Text("Файлы протоколов", Modifier.fillMaxWidth(), style = MaterialTheme.typography.labelLarge, color = SauceTheme.colors.textSecondary)
            FileRows(protocols, onClickFile)
        }
    }
    val rules = (conditionFile as? StartItem.ConditionFile.Base)?.url?.takeIf { it.isNotBlank() }
    val links = usefulLinks.filter { it.url.isNotBlank() }.map { FileItem(it.name, it.url, link = true) }
    if (rules != null || links.isNotEmpty()) {
        val section = when {
            rules == null -> StartSection.Links
            links.isEmpty() -> StartSection.Documents
            else -> StartSection.DocumentsAndLinks
        }
        sections.Anchor(section) {
            StartContentBasePanel(modifier, section.title) {
                FileRows(listOfNotNull(rules?.let { FileItem("Положение", it) }) + links, onClickFile)
            }
        }
    }
}

private const val PreviewCount = 3

@Composable
private fun FileRows(files: List<FileItem>, onClickFile: (String) -> Unit) {
    var expanded by rememberSaveable(files) { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth().animateContentSize(SauceMotion.resize())) {
        (if (expanded) files else files.take(PreviewCount)).forEachIndexed { index, file ->
            if (index > 0) BaseDivider()
            SauceActionRow(
                title = file.name,
                icon = if (file.link) Icons.Outlined.Link else Icons.Outlined.Description,
                iconTint = SauceTheme.colors.action,
                count = if (file.link) null else file.format,
                trailingIcon = Icons.AutoMirrored.Filled.OpenInNew,
                onClick = { onClickFile(file.url) },
            )
        }
        if (files.size > PreviewCount) {
            SauceButton(
                title = if (expanded) "Свернуть" else "Ещё ${files.size - PreviewCount}",
                onClick = { expanded = !expanded },
                variant = SauceButtonVariant.Text,
            )
        }
    }
}

private data class FileItem(val name: String, val url: String, val link: Boolean = false) {
    val format: String?
        get() = url.substringBefore('?').substringBefore('#').substringAfterLast('/')
            .substringAfterLast('.', "").takeIf { it.length in 2..5 && it.all(Char::isLetterOrDigit) }?.uppercase()
}
