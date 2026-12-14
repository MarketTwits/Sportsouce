package com.markettwits.sportsouce.start.presentation.start.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextStyle
import com.markettwits.core_ui.items.components.cards.OnBackgroundCard
import com.markettwits.core_ui.items.components.buttons.SauceClickTarget
import com.markettwits.core_ui.items.theme.*

@Composable
internal fun StartContentBasePanel(modifier: Modifier = Modifier, label: String, icon: ImageVector? = null,
    onHeaderClick: (() -> Unit)? = null, expanded: Boolean = false, content: @Composable () -> Unit) {
    OnBackgroundCard(modifier) {
        Column(Modifier.fillMaxWidth().padding(SauceSpacing.large), verticalArrangement = Arrangement.spacedBy(SauceSpacing.medium)) {
            StartSectionHeading(label, icon, onClick = onHeaderClick, expanded = expanded)
            content()
        }
    }
}

@Composable
internal fun StartSectionHeading(title: String, icon: ImageVector? = null, modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null, expanded: Boolean = false,
    titleStyle: TextStyle = MaterialTheme.typography.titleMedium) {
    val row: @Composable (Modifier) -> Unit = { contentModifier ->
        Row(contentModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(SauceSpacing.medium)) {
            if (icon != null) Icon(icon, null, Modifier.size(SauceSizes.icon), tint = SauceTheme.colors.action)
            Text(title, Modifier.weight(1f).semantics { heading() }, style = titleStyle, color = SauceTheme.colors.textPrimary)
            if (onClick != null) {
                val angle by animateFloatAsState(if (expanded) 180f else 0f, SauceMotion.feedback())
                Icon(Icons.Default.KeyboardArrowDown, null,
                    Modifier.size(SauceSizes.icon).graphicsLayer { rotationZ = angle },
                    tint = SauceTheme.colors.textSecondary)
            }
        }
    }
    if (onClick == null) {
        row(modifier)
    } else {
        val interactions = remember { MutableInteractionSource() }
        SauceClickTarget(
            modifier = modifier.fillMaxWidth().semantics {
                stateDescription = if (expanded) "Развёрнуто" else "Свёрнуто"
            },
            interactionSource = interactions,
            onClick = onClick,
        ) { row(Modifier.saucePressFeedback(interactions)) }
    }
}
