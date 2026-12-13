package com.markettwits.sportsouce.profile.authorized.authorized.presentation.composable

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import com.markettwits.core_ui.items.components.buttons.SauceClickTarget
import com.markettwits.core_ui.items.components.list.SauceListGroup
import com.markettwits.core_ui.items.theme.*
import com.markettwits.sportsouce.starts.common.domain.StartsListItem

private const val PreviewCount = 2

@Composable
internal fun ProfileRecentStartsBlock(
    modifier: Modifier = Modifier, starts: List<StartsListItem>, onClickStart: (StartsListItem) -> Unit,
) {
    if (starts.isEmpty()) return
    var expanded by rememberSaveable { mutableStateOf(false) }
    val action = when {
        starts.size <= PreviewCount -> null
        expanded -> "Свернуть"
        else -> "Все ${starts.size}"
    }
    Column(modifier.padding(horizontal = SauceSpacing.large), verticalArrangement = Arrangement.spacedBy(SauceSpacing.small)) {
        ProfileSectionHeader("Вы смотрели", action, expanded) { expanded = !expanded }
        SauceListGroup(
            modifier = Modifier.animateContentSize(tween(SauceMotion.feedbackMillis, easing = SauceMotion.feedbackEasing)),
            contentPadding = PaddingValues(SauceSpacing.extraSmall),
            dividerStartIndent = SauceSizes.fieldMinHeight + SauceSpacing.small + SauceSpacing.medium,
        ) {
            (if (expanded) starts else starts.take(PreviewCount)).forEach { start ->
                item {
                    SauceClickTarget(onClick = { onClickStart(start) }) {
                        Row(
                            Modifier.fillMaxWidth().padding(SauceSpacing.small),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(SauceSpacing.medium),
                        ) {
                            ProfileStartPhoto(start.image, Modifier.size(SauceSizes.fieldMinHeight))
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(SauceSpacing.extraSmall)) {
                                Text(start.name, style = MaterialTheme.typography.titleSmall, color = SauceTheme.colors.textPrimary,
                                    maxLines = 2, overflow = TextOverflow.Ellipsis)
                                Text(start.displayDate, style = MaterialTheme.typography.bodySmall, color = SauceTheme.colors.textSecondary)
                            }
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = SauceTheme.colors.textMuted)
                        }
                    }
                }
            }
        }
    }
}
