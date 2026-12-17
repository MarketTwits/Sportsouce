package com.markettwits.sportsouce.review.review.presentation.components.review_menu

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.constrainHeight
import com.markettwits.core_ui.items.components.focus.sauceFocusOutline
import com.markettwits.core_ui.items.haptics.rememberSauceHaptics
import com.markettwits.core_ui.items.icons.SauceIcons
import com.markettwits.core_ui.items.theme.*
import com.markettwits.sportsouce.review.review.presentation.ReviewDestination

@Immutable
internal data class ReviewShortcut(val destination: ReviewDestination, val title: String, val icon: ImageVector)

internal val reviewShortcuts = listOf(
    ReviewShortcut(ReviewDestination.Popular, "Популярные", SauceIcons.Flame),
    ReviewShortcut(ReviewDestination.News, "Новости", SauceIcons.Article),
    ReviewShortcut(ReviewDestination.Club, "Клуб", SauceIcons.Users),
    ReviewShortcut(ReviewDestination.Albums, "Фотоархив", SauceIcons.LibraryPhoto),
    ReviewShortcut(ReviewDestination.Shop, "Магазин", SauceIcons.ShoppingBag),
)

@Composable
internal fun ReviewMenu(
    modifier: Modifier = Modifier,
    items: List<ReviewShortcut> = reviewShortcuts,
    onClick: (ReviewDestination) -> Unit,
) {
    if (items.isEmpty()) return
    val haptics = rememberSauceHaptics()
    Layout(
        modifier = modifier.fillMaxWidth().padding(horizontal = SauceSpacing.small, vertical = SauceSpacing.medium),
        content = {
            items.forEach { item ->
                key(item.destination) {
                    ShortcutButton(item) {
                        haptics.selection()
                        onClick(item.destination)
                    }
                }
            }
        },
    ) { buttons, constraints ->
        val gap = (SauceSpacing.extraSmall * fontScale.coerceAtLeast(1f)).roundToPx()
        val rowGap = SauceSpacing.large.roundToPx()
        val width = constraints.maxWidth
        // Measure the actual labels, including the user's font scale. Prefer 3+3 over 5+1.
        val minimums = buttons.map { it.maxIntrinsicWidth(Constraints.Infinity).coerceAtMost(width) }
        val groups = (1..buttons.size).firstNotNullOf { rowCount ->
            val perRow = buttons.size / rowCount
            val remainder = buttons.size % rowCount
            List(rowCount) { row ->
                val start = row * perRow + minOf(row, remainder)
                val count = perRow + if (row < remainder) 1 else 0
                start until start + count
            }.takeIf { rows ->
                rows.all { row -> row.sumOf { minimums[it] } + gap * (row.count() - 1) <= width }
            }
        }
        val maxCell = (SauceSizes.fieldMinHeight * 2).roundToPx()
        val rows = groups.map { indices ->
            // Reserve wider labels first, sharing the remaining space equally between shorter ones.
            var free = width - gap * (indices.count() - 1)
            val widths = IntArray(indices.count())
            indices.sortedByDescending { minimums[it] }.forEachIndexed { index, i ->
                val ideal = minOf(free / (widths.size - index), maxCell)
                val cell = maxOf(ideal, minimums[i])
                widths[i - indices.first()] = cell
                free -= cell
            }
            indices.mapIndexed { index, i -> buttons[i].measure(Constraints.fixedWidth(widths[index])) }
        }
        val height = rows.sumOf { row -> row.maxOf { it.height } } + rowGap * (rows.size - 1)
        layout(width, constraints.constrainHeight(height)) {
            var y = 0
            rows.forEach { row ->
                var x = (width - row.sumOf { it.width } - gap * (row.size - 1)) / 2
                row.forEach { button ->
                    button.placeRelative(x, y)
                    x += button.width + gap
                }
                y += row.maxOf { it.height } + rowGap
            }
        }
    }
}

@Composable
private fun ShortcutButton(item: ReviewShortcut, onClick: () -> Unit) {
    val colors = SauceTheme.colors
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val hovered by source.collectIsHoveredAsState()
    val minimal = LocalSauceEffects.current == SauceEffects.Minimal
    val scale by animateFloatAsState(
        targetValue = when {
            minimal -> 1f
            pressed -> .91f
            hovered -> 1.05f
            else -> 1f
        },
        animationSpec = if (pressed) SauceMotion.press() else SauceMotion.feedback(),
        label = "shortcutScale",
    )
    val shape = SauceShapes.field
    val tint = when {
        pressed -> .19f
        hovered -> .12f
        else -> .04f
    }
    val base = lerp(colors.surfaceRaised, colors.action, tint)
    Column(
        modifier = Modifier.clickable(source, indication = null, role = Role.Button, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(SauceSpacing.small),
    ) {
        Box(
            modifier = Modifier.size(SauceSizes.touchTarget)
                .sauceFocusOutline(source, shape, colors.action)
                .graphicsLayer { scaleX = scale; scaleY = scale }
                .then(
                    if (minimal) Modifier.background(base, shape)
                    else Modifier.background(
                        Brush.linearGradient(listOf(lerp(base, colors.surface, .58f), base, lerp(base, colors.action, .05f))),
                        shape,
                    ).border(SauceSpacing.extraSmall / 4, colors.action.copy(alpha = .09f), shape)
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(item.icon, contentDescription = null, tint = colors.action, modifier = Modifier.size(SauceSizes.icon))
        }
        Text(
            modifier = Modifier.fillMaxWidth(),
            text = item.title,
            style = MaterialTheme.typography.labelMedium,
            textAlign = TextAlign.Center,
            color = if (pressed || hovered) colors.action else colors.textPrimary,
        )
    }
}
