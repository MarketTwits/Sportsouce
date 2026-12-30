package com.markettwits.selfupdater.components.selft_update.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.markettwits.core_ui.items.icons.SauceIcons
import com.markettwits.core_ui.items.theme.SauceSizes
import com.markettwits.core_ui.items.theme.SauceSpacing
import com.markettwits.core_ui.items.theme.SauceTheme
import com.markettwits.selfupdater.models.UpdateTarget
import com.markettwits.version.InstallSource

internal data class SourceAppearance(val name: String, val icon: ImageVector)

internal fun InstallSource.appearance(): SourceAppearance = when (this) {
    InstallSource.GooglePlay -> SourceAppearance("Google Play", SauceIcons.GooglePlay)
    InstallSource.RuStore -> SourceAppearance("RuStore", SauceIcons.Store)
    InstallSource.GitHub -> SourceAppearance("GitHub", SauceIcons.GitHub)
    InstallSource.Ios -> SourceAppearance("iOS", SauceIcons.Phone)
    InstallSource.Web -> SourceAppearance("Веб-версия", SauceIcons.World)
}

@Composable
internal fun InstallationDetails(source: InstallSource?, version: String, target: UpdateTarget) {
    if (source == null) {
        InstallationDetail("Версия", version, Modifier.fillMaxWidth())
        return
    }
    val appearance = source.appearance()
    val sourceLabel = when (target) {
        UpdateTarget.Android -> "Источник установки"
        UpdateTarget.Desktop -> "Канал обновлений"
        UpdateTarget.Ios, UpdateTarget.Web -> "Платформа"
    }
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val stacked = maxWidth < 270.dp * LocalDensity.current.fontScale
        if (stacked) {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(SauceSpacing.medium)) {
                InstallationDetail(sourceLabel, appearance.name, Modifier.fillMaxWidth(), appearance.icon)
                InstallationDetail("Версия", version, Modifier.fillMaxWidth())
            }
        } else {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                InstallationDetail(sourceLabel, appearance.name, Modifier.weight(1f), appearance.icon)
                Box(Modifier.width(1.dp).height(SauceSpacing.section).background(SauceTheme.colors.border))
                InstallationDetail("Версия", version, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun InstallationDetail(label: String, value: String, modifier: Modifier, icon: ImageVector? = null) {
    Column(
        modifier.semantics(mergeDescendants = true) {},
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(SauceSpacing.extraSmall),
    ) {
        Text(label, Modifier.fillMaxWidth(), color = SauceTheme.colors.textSecondary, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
        Row(
            modifier = Modifier.heightIn(min = SauceSizes.iconSmall),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(SauceSpacing.extraSmall),
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(SauceSizes.iconSmall), tint = SauceTheme.colors.action)
            }
            Text(value, color = SauceTheme.colors.textPrimary, style = MaterialTheme.typography.labelLarge)
        }
    }
}
