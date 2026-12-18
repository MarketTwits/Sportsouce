package com.markettwits.sportsouce.auth.flow.internal.sign_up.presentation.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.*
import com.markettwits.core_ui.items.theme.*
import com.markettwits.sportsouce.auth.flow.internal.sign_up.domain.model.SignUpStage

@Composable
internal fun SignUpProgressIndicator(currentStage: SignUpStage) {
    val colors = SauceTheme.colors
    val title = when (currentStage) {
        SignUpStage.FIRST -> "Контакты"
        SignUpStage.SECOND -> "О себе"
        SignUpStage.THIRD -> "Пароль"
    }
    val step = currentStage.index
    Column(
        Modifier.fillMaxWidth().clearAndSetSemantics {
            heading()
            contentDescription = "$title. Шаг $step из 3"
            liveRegion = LiveRegionMode.Polite
        },
        verticalArrangement = Arrangement.spacedBy(SauceSpacing.medium),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(title, Modifier.weight(1f), color = colors.textPrimary, style = MaterialTheme.typography.headlineSmall)
            Text("$step из 3", color = colors.action, style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.background(colors.actionSoft, SauceShapes.button)
                    .padding(horizontal = SauceSpacing.medium, vertical = SauceSpacing.extraSmall))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(SauceSpacing.small)) {
            SignUpStage.entries.forEach { stage ->
                val progress by animateFloatAsState(
                    if (stage.index <= step) 1f else 0f, SauceMotion.resize(), label = "stepFill",
                )
                val color by animateColorAsState(
                    if (stage.index < step) colors.action.copy(alpha = .50f) else colors.action,
                    SauceMotion.feedback(), label = "stepColor",
                )
                Box(Modifier.weight(1f).height(SauceSpacing.extraSmall).clip(SauceShapes.button).background(colors.border)) {
                    Box(Modifier.fillMaxHeight().fillMaxWidth(progress).background(color, SauceShapes.button))
                }
            }
        }
    }
}
