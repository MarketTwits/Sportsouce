package com.markettwits.sportsouce.start.presentation.membres.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Person
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.markettwits.core_ui.items.components.divider.BaseDivider
import com.markettwits.core_ui.items.theme.SauceExpansion
import com.markettwits.core_ui.items.theme.SauceMotion
import com.markettwits.core_ui.items.theme.SauceSizes
import com.markettwits.core_ui.items.theme.SauceSpacing
import com.markettwits.core_ui.items.theme.SauceTheme
import com.markettwits.sportsouce.start.presentation.common.components.*
import com.markettwits.sportsouce.start.presentation.membres.models.StartMembersUi

@Composable
internal fun StartMemberCard(item: StartMembersUi, modifier: Modifier = Modifier) {
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val wide = maxWidth >= 700.dp * LocalDensity.current.fontScale
        val identity = when (item) {
            is StartMembersUi.Single -> "single:${item.id}"
            is StartMembersUi.Team -> "team:${item.team}:${item.members.map { it.memberId }}:${item.distance}"
        }
        var expanded by rememberSaveable(identity) { mutableStateOf(false) }
        val canExpand = !wide && item.city.isNotBlank()
        val team = item.team.trim()
        val group = item.group.trim()
        StartListCard(
            modifier = Modifier.fillMaxWidth().semantics {
                if (canExpand) stateDescription = if (expanded) "Подробности раскрыты" else "Подробности свёрнуты"
            },
            onClick = if (canExpand) ({ expanded = !expanded }) else null,
        ) {
            Column(Modifier.fillMaxWidth().padding(SauceSpacing.medium), verticalArrangement = Arrangement.spacedBy(SauceSpacing.small)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(SauceSpacing.small), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(SauceSpacing.extraSmall)) {
                        when (item) {
                            is StartMembersUi.Single -> {
                                Text("${item.surname} ${item.name}".trim(), Modifier.fillMaxWidth(),
                                    style = MaterialTheme.typography.titleSmall, color = SauceTheme.colors.textPrimary)
                                if (!wide && team.isNotEmpty()) MemberTeamLine(team)
                            }
                            is StartMembersUi.Team -> {
                                Text(team.ifBlank { "Команда" }, Modifier.fillMaxWidth(),
                                    style = MaterialTheme.typography.titleSmall, color = SauceTheme.colors.textPrimary)
                                item.members.forEach { member ->
                                    Text("${member.surname} ${member.name}".trim(), Modifier.fillMaxWidth(),
                                        style = MaterialTheme.typography.bodyMedium, color = SauceTheme.colors.textSecondary)
                                }
                            }
                        }
                    }
                    if (canExpand) key(identity) {
                        val rotation by animateFloatAsState(
                            if (expanded) 180f else 0f, SauceMotion.resize(), label = "participant-details",
                        )
                        Icon(
                            Icons.Default.KeyboardArrowDown,
                            contentDescription = null,
                            tint = if (expanded) SauceTheme.colors.action else SauceTheme.colors.textMuted,
                            modifier = Modifier.size(SauceSizes.icon).graphicsLayer { rotationZ = rotation },
                        )
                    }
                }
                if (!wide && group.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(SauceSpacing.small),
                        verticalArrangement = Arrangement.spacedBy(SauceSpacing.extraSmall),
                        itemVerticalAlignment = Alignment.CenterVertically,
                    ) {
                        StartListTag(item.distance)
                        StartListInlineMetadata("Группа $group")
                    }
                } else {
                    StartListTag(item.distance)
                }
            }
            if (wide || canExpand) key(identity, wide) {
                SauceExpansion(wide || expanded) {
                    val facts = buildList {
                        if (wide && item is StartMembersUi.Single && team.isNotEmpty()) add("Команда" to team)
                        if (wide && group.isNotEmpty()) add("Группа" to group)
                        if (item.city.isNotBlank()) add("Город" to item.city)
                    }
                    if (facts.isNotEmpty()) Column {
                        BaseDivider()
                        Surface(color = SauceTheme.colors.surfaceSubtle) {
                            StartListFacts(facts, modifier = Modifier.padding(SauceSpacing.medium))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MemberTeamLine(team: String) {
    val individual = team.equals("Лично", ignoreCase = true)
    Row(
        horizontalArrangement = Arrangement.spacedBy(SauceSpacing.extraSmall),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = if (individual) Icons.Outlined.Person else Icons.Outlined.Group,
            contentDescription = if (individual) null else "Команда",
            modifier = Modifier.size(SauceSpacing.large),
            tint = SauceTheme.colors.textMuted,
        )
        Text(team, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, color = SauceTheme.colors.textSecondary)
    }
}
