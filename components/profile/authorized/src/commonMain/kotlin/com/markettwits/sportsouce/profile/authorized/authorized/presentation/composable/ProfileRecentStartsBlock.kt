package com.markettwits.sportsouce.profile.authorized.authorized.presentation.composable

import com.markettwits.core_ui.items.theme.SauceMotion
import com.markettwits.core_ui.items.components.menu.SauceActionMenu
import com.markettwits.core_ui.items.components.menu.SauceActionMenuItem
import com.markettwits.core_ui.items.components.dialog.SauceDialog
import com.markettwits.core_ui.items.components.dialog.SauceDialogContent
import com.markettwits.core_ui.items.components.buttons.SauceButton
import com.markettwits.core_ui.items.components.buttons.SauceButtonVariant

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.DeleteOutline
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
    onRemove: (Int) -> Unit, onClear: () -> Unit,
    modifier: Modifier = Modifier, starts: List<StartsListItem>, onClickStart: (StartsListItem) -> Unit,
) {
    if (starts.isEmpty()) return
    var selected by remember(starts) { mutableStateOf<Int?>(null) }
    var confirmClear by remember { mutableStateOf(false) }
    if (confirmClear) SauceDialog({ confirmClear = false }) {
        SauceDialogContent("Очистить историю просмотров?", actions = {
            SauceButton("Очистить", { confirmClear = false; onClear() }, variant = SauceButtonVariant.Destructive)
            SauceButton("Отмена", { confirmClear = false }, variant = SauceButtonVariant.Outlined)
        }) {
            Text("Все старты исчезнут из раздела «Вы смотрели». Избранное и регистрации сохранятся.",
                style = MaterialTheme.typography.bodyMedium)
        }
    }
    var expanded by rememberSaveable { mutableStateOf(false) }
    val action = when {
        starts.size <= PreviewCount -> null
        expanded -> "Свернуть"
        else -> "Все ${starts.size}"
    }
    Column(modifier.padding(horizontal = SauceSpacing.large), verticalArrangement = Arrangement.spacedBy(SauceSpacing.small)) {
        ProfileSectionHeader("Вы смотрели", action, expanded) { expanded = !expanded }
        SauceListGroup(
            modifier = Modifier.animateContentSize(SauceMotion.resize()),
            contentPadding = PaddingValues(SauceSpacing.extraSmall),
            dividerStartIndent = SauceSizes.fieldMinHeight + SauceSpacing.small + SauceSpacing.medium,
        ) {
            (if (expanded) starts else starts.take(PreviewCount)).forEach { start ->
                item {
                    SauceClickTarget(
                        onClick = { onClickStart(start) },
                        onLongClick = { selected = start.id },
                        onLongClickLabel = "Управление историей",
                    ) {
                        SauceActionMenu(
                            expanded = selected == start.id, onDismissRequest = { selected = null },
                            items = listOf(
                                SauceActionMenuItem("Убрать из истории", { onRemove(start.id) }, icon = Icons.Outlined.History),
                                SauceActionMenuItem("Очистить историю", { confirmClear = true }, icon = Icons.Outlined.DeleteOutline, destructive = true),
                            ),
                        )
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
