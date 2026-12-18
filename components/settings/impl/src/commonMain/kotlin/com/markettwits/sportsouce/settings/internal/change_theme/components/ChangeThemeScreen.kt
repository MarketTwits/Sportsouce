package com.markettwits.sportsouce.settings.internal.change_theme.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.markettwits.core.theme.components.LocalThemeChangeAnimation
import com.markettwits.core_ui.items.components.focus.sauceFocusOutline
import com.markettwits.core_ui.items.components.navigation.bottomNavigationOverlap
import com.markettwits.core_ui.items.components.navigation.sauceVerticalScroll
import com.markettwits.core_ui.items.components.topbar.SauceScaffold
import com.markettwits.core_ui.items.components.topbar.TopBarWithClip
import com.markettwits.core_ui.items.haptics.rememberSauceHaptics
import com.markettwits.core_ui.items.theme.*
import com.markettwits.sportsouce.settings.internal.change_theme.component.ChangeThemeComponent
import com.markettwits.sportsouce.settings.internal.change_theme.store.ChangeThemeStore
import kotlinx.coroutines.isActive

@Composable
fun ChangeThemeScreen(component: ChangeThemeComponent) {
    val state by component.state.collectAsState()
    val animation = LocalThemeChangeAnimation.current
    val scope = rememberCoroutineScope()
    ThemePicker(
        items = state.items,
        saveFailed = state.saveFailed,
        onBack = { component.obtainEvent(ChangeThemeStore.Intent.Dismiss) },
    ) { item, origin ->
        val apply = applyTheme@{
            if (!scope.isActive) return@applyTheme false
            component.obtainEvent(ChangeThemeStore.Intent.OnClickTheme(item))
            true
        }
        if (animation == null) {
            component.obtainEvent(ChangeThemeStore.Intent.OnClickTheme(item))
        } else {
            animation.changeTheme(item.theme, origin, apply)
        }
    }
}

@Composable
internal fun ThemePicker(
    items: List<ColorThemeUi>,
    onBack: () -> Unit,
    saveFailed: Boolean = false,
    device: PreviewDevice? = null,
    onSelect: (ColorThemeUi, Offset?) -> Unit,
) {
    val density = LocalDensity.current
    val window = LocalWindowInfo.current.containerSize
    SauceScaffold(
        topBar = { TopBarWithClip(title = "Тема оформления", goBack = onBack) },
        containerColor = SauceTheme.colors.background,
    ) { insets ->
        BoxWithConstraints(Modifier.fillMaxSize().padding(insets).consumeWindowInsets(insets)) {
            val screen = with(density) {
                if (window.width > 0 && window.height > 0) DpSize(window.width.toDp(), window.height.toDp())
                else DpSize(maxWidth, maxHeight)
            }
            val model = device ?: currentPreviewDevice(screen)
            val viewport = (maxHeight - bottomNavigationOverlap()).coerceAtLeast(0.dp)
            val columns = when {
                maxWidth < 280.dp || maxWidth / density.fontScale < 190.dp -> 1
                viewport < 420.dp && maxWidth >= 680.dp && density.fontScale <= 1.2f -> 4
                else -> 2
            }
            val gap = SauceSpacing.large
            val caption = MaterialTheme.typography.titleSmall
            val measurer = rememberTextMeasurer()
            val labelWidth = with(density) {
                items.maxOfOrNull { measurer.measure(it.title, caption, softWrap = false).size.width }?.toDp() ?: 0.dp
            }
            val cellWidth = minOf(
                ((maxWidth - gap * (columns + 1)) / columns).coerceAtLeast(SauceSizes.touchTarget),
                if (model.aspect < .7f) 208.dp else 440.dp,
            )
            val stacked = labelWidth + SauceSizes.iconSmall + SauceSpacing.medium > cellWidth
            val labelSpace = with(density) { caption.lineHeight.toDp() } + if (stacked) SauceSpacing.section else 0.dp
            val rows = (items.size + columns - 1).coerceAtLeast(columns) / columns
            val rowHeight = (viewport - gap * (rows + 1)) / rows
            val height = minOf(
                (cellWidth - gap) / model.aspect,
                (rowHeight - labelSpace - SauceSpacing.section).coerceIn(156.dp, 320.dp),
            )
            Column(
                modifier = Modifier.fillMaxSize().sauceVerticalScroll(rememberScrollState())
                    .heightIn(min = viewport).selectableGroup().padding(vertical = gap),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(gap, Alignment.CenterVertically),
            ) {
                items.chunked(columns).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                        row.forEach { item ->
                            ThemeOption(item, model, height, stacked, Modifier.width(cellWidth), onSelect)
                        }
                    }
                }
                if (saveFailed) Text(
                    "Не удалось сохранить тему. Попробуйте ещё раз.",
                    modifier = Modifier.padding(horizontal = gap),
                    color = SauceTheme.colors.danger.content,
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun ThemeOption(
    item: ColorThemeUi,
    device: PreviewDevice,
    height: Dp,
    stacked: Boolean,
    modifier: Modifier,
    onSelect: (ColorThemeUi, Offset?) -> Unit,
) {
    val colors = SauceTheme.colors
    val haptics = rememberSauceHaptics()
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val motion = LocalSauceEffects.current != SauceEffects.Minimal
    val scale by animateFloatAsState(
        if (pressed && motion) .96f else 1f, SauceMotion.press(), label = "themePress",
    )
    var coordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
    Column(
        modifier = modifier.sauceFocusOutline(interaction, SauceShapes.card, colors.action)
            .selectable(item.checked, interaction, indication = null, role = Role.RadioButton) {
                if (!item.checked) {
                    haptics.selection()
                    val center = coordinates?.takeIf { it.isAttached }?.let {
                        it.localToScreen(Offset(it.size.width / 2f, it.size.height / 2f)).takeIf { p -> p.isSpecified }
                    }
                    onSelect(item, center)
                }
            }.padding(vertical = SauceSpacing.small),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(SauceSpacing.large),
    ) {
        ThemeDeviceArt(
            item, device, motion,
            Modifier.size(height * device.aspect, height)
                .graphicsLayer { scaleX = scale; scaleY = scale }
                .onGloballyPositioned { coordinates = it },
        )
        val indicator = @Composable {
            RadioButton(
                selected = item.checked, onClick = null,
                colors = RadioButtonDefaults.colors(selectedColor = colors.action, unselectedColor = colors.controlBorder),
            )
        }
        val label = @Composable {
            Text(item.title, textAlign = TextAlign.Center, style = MaterialTheme.typography.titleSmall,
                color = if (item.checked) colors.action else colors.textPrimary)
        }
        if (stacked) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(SauceSpacing.small)) {
                indicator()
                label()
            }
        } else {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(SauceSpacing.small)) {
                indicator()
                label()
            }
        }
    }
}
