package com.markettwits.sportsouce.start.presentation.start.components

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.automirrored.outlined.List
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import com.markettwits.core_ui.items.components.bottom_sheet.DefaultModalBottomSheet
import com.markettwits.core_ui.items.components.buttons.SauceClickTarget
import com.markettwits.core_ui.items.components.list.SauceActionRow
import com.markettwits.core_ui.items.components.navigation.sauceVerticalScroll
import com.markettwits.core_ui.items.haptics.rememberSauceHaptics
import com.markettwits.core_ui.items.theme.*
import kotlin.math.roundToInt

internal enum class StartSection(val title: String, val icon: ImageVector) {
    Distances("Дистанции", Icons.AutoMirrored.Filled.DirectionsRun),
    Program("Программа", Icons.Outlined.Event),
    About("О старте", Icons.Outlined.Info),
    Protocols("Результаты", Icons.Outlined.EmojiEvents),
    Documents("Документы", Icons.Outlined.Description),
    Links("Полезные ссылки", Icons.Outlined.Link),
    DocumentsAndLinks("Документы и ссылки", Icons.Outlined.Description),
    Contacts("Организаторы", Icons.Outlined.People),
    Rating("Рейтинг", Icons.Outlined.StarOutline),
    Albums("Фотоальбомы", Icons.Outlined.PhotoLibrary),
    Comments("Отзывы и комментарии", Icons.Outlined.ChatBubbleOutline),
}

/** Keep coordinates, not scroll offsets. Expanding a section or loading an image can move every heading. */
internal class StartSections {
    private val anchors = mutableStateMapOf<StartSection, LayoutCoordinates>()
    var viewport: LayoutCoordinates? = null
    var expanded by mutableStateOf(false)
    val available get() = StartSection.entries.filter { it in anchors }

    @Composable
    fun Anchor(section: StartSection, content: @Composable () -> Unit) {
        DisposableEffect(section) { onDispose { anchors.remove(section) } }
        Column(Modifier.onPlaced { position ->
            if (position.size.height > 0) anchors[section] = position else anchors.remove(section)
        }) { content() }
    }

    suspend fun navigate(section: StartSection, scroll: ScrollState, inset: Float, effects: SauceEffects) {
        val window = viewport?.takeIf { it.isAttached } ?: return
        val target = anchors[section]?.takeIf { it.isAttached } ?: return
        val y = window.localPositionOf(target, Offset.Zero).y
        val offset = (scroll.value + y - inset).roundToInt().coerceIn(0, scroll.maxValue)
        if (effects == SauceEffects.Minimal) scroll.scrollTo(offset)
        else scroll.animateScrollTo(offset, SauceMotion.resize())
    }
}

@Composable
internal fun StartSectionPicker(sections: StartSections, navigate: (StartSection) -> Unit) {
    val items = sections.available
    if (items.size < 2) {
        if (sections.expanded) SideEffect { sections.expanded = false }
        return
    }

    val title = "Разделы старта"
    val colors = SauceTheme.colors
    val haptics = rememberSauceHaptics()
    val iconSize = SauceSizes.icon - SauceSpacing.extraSmall
    val style = MaterialTheme.typography.labelLarge
    val labelSize = rememberTextMeasurer().measure(title, style = style).size
    // Round up the text slot, keeping the trailing chevron visible at large font scales.
    val labelWidth = with(LocalDensity.current) { (labelSize.width + 1).toDp() }
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = SauceSpacing.large),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        HorizontalDivider(Modifier.weight(1f), color = colors.border)
        SauceClickTarget(
            onClick = { sections.expanded = true },
            shape = SauceShapes.button,
        ) {
            Row(
                Modifier.padding(horizontal = SauceSpacing.medium, vertical = SauceSpacing.small),
                horizontalArrangement = Arrangement.spacedBy(SauceSpacing.small),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.AutoMirrored.Outlined.List, null, Modifier.size(iconSize), tint = colors.action)
                Text(
                    title, Modifier.weight(1f, fill = false).width(labelWidth),
                    style = style,
                    textAlign = TextAlign.Center,
                    color = colors.action,
                )
                Icon(Icons.Outlined.KeyboardArrowDown, null, Modifier.size(iconSize), tint = colors.action)
            }
        }
        HorizontalDivider(Modifier.weight(1f), color = colors.border)
    }

    if (sections.expanded) {
        DefaultModalBottomSheet(title = title, onDismissRequest = { sections.expanded = false }) {
            Column(
                Modifier.fillMaxWidth().sauceVerticalScroll(rememberScrollState())
                    .padding(horizontal = SauceSpacing.small).padding(bottom = SauceSpacing.medium),
            ) {
                items.forEach { section ->
                    key(section) {
                        SauceActionRow(
                            title = section.title,
                            icon = section.icon,
                            iconTint = colors.action,
                            contentPadding = PaddingValues(horizontal = SauceSpacing.large, vertical = SauceSpacing.medium),
                            onClick = {
                                haptics.selection()
                                sections.expanded = false
                                navigate(section)
                            },
                        )
                    }
                }
            }
        }
    }
}
