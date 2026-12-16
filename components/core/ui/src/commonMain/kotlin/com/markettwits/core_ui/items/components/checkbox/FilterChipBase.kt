package com.markettwits.core_ui.items.components.checkbox

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.markettwits.core_ui.items.components.focus.sauceFocusOutline
import com.markettwits.core_ui.items.theme.SauceMotion
import com.markettwits.core_ui.items.theme.SauceShapes
import com.markettwits.core_ui.items.theme.SauceSizes
import com.markettwits.core_ui.items.theme.SauceSpacing
import com.markettwits.core_ui.items.theme.SauceStatusColors
import com.markettwits.core_ui.items.theme.SauceTheme

@Composable
fun FilterChipBase(
    modifier: Modifier = Modifier,
    selected: Boolean,
    enabled: Boolean = true,
    onClick: () -> Unit,
    label: String,
    selectedColors: SauceStatusColors? = null,
    maxLines: Int = Int.MAX_VALUE,
    compact: Boolean = false,
    leadingIcon: (@Composable () -> Unit)? = null,
) {
    SauceFilterChip(
        modifier = modifier,
        selected = selected,
        enabled = enabled,
        onClick = onClick,
        label = label,
        selectedColors = selectedColors,
        maxLines = maxLines,
        compact = compact,
        leadingIcon = leadingIcon ?: if (selected) {
            { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(14.dp)) }
        } else null,
    )
}

/** A filter already applied to the list, which can be opened or removed. */
@Composable
fun SauceAppliedFilterChip(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    maxLines: Int = 1,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingContent: (@Composable () -> Unit)? = null,
) {
    SauceFilterChip(label, onClick, modifier, maxLines = maxLines, leadingIcon = leadingIcon, trailingContent = trailingContent)
}

@Composable
private fun SauceFilterChip(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean? = null,
    enabled: Boolean = true,
    selectedColors: SauceStatusColors? = null,
    maxLines: Int = 2,
    compact: Boolean = false,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingContent: (@Composable () -> Unit)? = null,
) {
    val colors = SauceTheme.colors
    val labelStyle = MaterialTheme.typography.labelLarge
    val shape = SauceShapes.button
    val interactions = remember { MutableInteractionSource() }
    val contentColor by animateColorAsState(when {
        !enabled -> colors.disabledContent
        selected == false -> colors.textSecondary
        else -> selectedColors?.content ?: colors.onActionSoft
    }, SauceMotion.feedback())
    val containerColor by animateColorAsState(when {
        !enabled -> colors.disabledContainer
        selected == false -> colors.surfaceSubtle
        else -> selectedColors?.container ?: colors.actionSoft
    }, SauceMotion.feedback())
    val action = if (selected == null) {
        Modifier.clickable(interactions, indication = null, enabled = enabled, role = Role.Button, onClick = onClick)
    } else {
        Modifier.selectable(selected, interactions, indication = null, enabled = enabled, role = Role.Checkbox, onClick = onClick)
    }
    Box(
        modifier = modifier.sizeIn(minWidth = SauceSizes.touchTarget, minHeight = SauceSizes.touchTarget).then(action),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier
                .then(if (trailingContent != null) Modifier.width(IntrinsicSize.Max) else Modifier)
                .heightIn(min = 32.dp)
                .sauceFocusOutline(interactions, shape, colors.action, enabled)
                .clip(shape)
                .background(containerColor)
                .animateContentSize(SauceMotion.feedback(), alignment = Alignment.CenterStart)
                .indication(interactions, ripple())
                .padding(horizontal = if (compact) SauceSpacing.small else SauceSpacing.medium,
                    vertical = SauceSpacing.extraSmall),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            val labelModifier = if (trailingContent != null) {
                Modifier.weight(1f, fill = false)
            } else {
                val measured = rememberTextMeasurer().measure(label, style = labelStyle)
                // Allow for fractional glyph advances at large font scales on Skia.
                Modifier.width(with(LocalDensity.current) { measured.size.width.toDp() } + 1.dp)
            }
            CompositionLocalProvider(LocalContentColor provides contentColor) {
                leadingIcon?.invoke()
                Text(
                    text = label,
                    modifier = labelModifier,
                    style = labelStyle,
                    color = contentColor,
                    maxLines = maxLines,
                    overflow = TextOverflow.Ellipsis,
                )
                trailingContent?.invoke()
            }
        }
    }
}
