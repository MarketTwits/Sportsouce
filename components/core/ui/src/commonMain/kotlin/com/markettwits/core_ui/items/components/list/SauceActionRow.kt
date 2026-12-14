package com.markettwits.core_ui.items.components.list

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.markettwits.core_ui.items.components.focus.sauceFocusOutline
import com.markettwits.core_ui.items.theme.*

/** A navigation/document row. Its whole surface is one accessible action; text can grow. */
@Composable
fun SauceActionRow(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: ImageVector? = null,
    count: String? = null,
    contentPadding: PaddingValues = PaddingValues(SauceSpacing.small),
    titleStyle: TextStyle = MaterialTheme.typography.titleSmall,
    destructive: Boolean = false,
    subtitleMaxLines: Int = Int.MAX_VALUE,
    trailingIcon: ImageVector? = Icons.AutoMirrored.Filled.KeyboardArrowRight,
    value: String? = null,
    enabled: Boolean = true,
    iconTint: Color? = null,
) {
    val colors = SauceTheme.colors
    val interactions = remember { MutableInteractionSource() }
    val titleColor = when {
        !enabled -> colors.disabledContent
        destructive -> colors.danger.content
        else -> colors.textPrimary
    }
    val secondaryColor = if (!enabled) colors.disabledContent else colors.textSecondary
    val mutedColor = if (!enabled) colors.disabledContent else colors.textMuted
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = SauceSizes.touchTarget)
            .sauceFocusOutline(interactions, SauceShapes.field, if (destructive) titleColor else colors.action, enabled),
        enabled = enabled,
        onClick = onClick,
        interactionSource = interactions,
        shape = SauceShapes.field,
        color = colors.surface,
        contentColor = titleColor,
    ) {
        BoxWithConstraints(Modifier.padding(contentPadding), contentAlignment = Alignment.Center) {
            val narrow = maxWidth < 280.dp * LocalDensity.current.fontScale
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(SauceSpacing.medium),
            ) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        modifier = Modifier.size(SauceSizes.icon),
                        tint = when {
                            !enabled -> colors.disabledContent
                            destructive -> titleColor
                            else -> iconTint ?: secondaryColor
                        },
                    )
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(SauceSpacing.extraSmall)) {
                    Text(title, Modifier.fillMaxWidth(), style = titleStyle, color = titleColor)
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            subtitle,
                            Modifier.fillMaxWidth(),
                            style = MaterialTheme.typography.bodySmall,
                            color = secondaryColor,
                            maxLines = subtitleMaxLines,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (narrow && !value.isNullOrBlank()) {
                        Text(
                            text = value,
                            modifier = Modifier.fillMaxWidth(),
                            style = MaterialTheme.typography.bodySmall,
                            color = secondaryColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (narrow && !count.isNullOrBlank()) ActionRowCount(count, enabled)
                }
                if (!narrow && !value.isNullOrBlank()) {
                    Text(
                        text = value,
                        modifier = Modifier.widthIn(max = 160.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = secondaryColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (!narrow && !count.isNullOrBlank()) ActionRowCount(count, enabled)
                if (trailingIcon != null) {
                    Icon(
                        imageVector = trailingIcon,
                        contentDescription = null,
                        modifier = Modifier.size(SauceSizes.icon),
                        tint = mutedColor,
                    )
                }
            }
        }
    }
}

@Composable
private fun ActionRowCount(value: String, enabled: Boolean) {
    val colors = SauceTheme.colors
    val style = MaterialTheme.typography.labelMedium
    val measured = rememberTextMeasurer().measure(value, style = style)
    val width = with(LocalDensity.current) { measured.size.width.toDp() } + 1.dp
    Surface(
        color = if (enabled) colors.surfaceSubtle else colors.disabledContainer,
        contentColor = if (enabled) colors.textSecondary else colors.disabledContent,
        shape = SauceShapes.badge,
    ) {
        Text(value, Modifier.padding(horizontal = SauceSpacing.small, vertical = SauceSpacing.extraSmall).width(width), style = style)
    }
}
