package com.markettwits.core_ui.items.components.filter

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.markettwits.core_ui.items.components.bottom_sheet.DefaultModalBottomSheet
import com.markettwits.core_ui.items.components.bottom_sheet.SheetHeader
import com.markettwits.core_ui.items.components.buttons.SauceButton
import com.markettwits.core_ui.items.components.buttons.SauceButtonVariant
import com.markettwits.core_ui.items.components.navigation.sauceKeyboardShortcuts
import com.markettwits.core_ui.items.components.navigation.sauceVerticalScroll
import com.markettwits.core_ui.items.theme.SauceSizes
import com.markettwits.core_ui.items.theme.SauceTheme

/** Unified modal filter bottom sheet with consistent header, scrollable body, and pinned action bar. */
@Composable
fun SauceFilterSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    title: String = "Фильтры",
    onReset: (() -> Unit)? = null,
    onApply: (() -> Unit)? = null,
    resetEnabled: Boolean = true,
    applyEnabled: Boolean = true,
    resetLabel: String = "Сбросить",
    applyLabel: String = "Применить",
    content: @Composable ColumnScope.() -> Unit,
) {
    DefaultModalBottomSheet(
        modifier = modifier.sauceKeyboardShortcuts(onEscape = onDismissRequest),
        title = title,
        onDismissRequest = onDismissRequest,
        edgeToEdgeContent = false,
    ) {
        SauceFilterSheetLayout(
            onReset = onReset,
            onApply = onApply,
            resetEnabled = resetEnabled,
            applyEnabled = applyEnabled,
            resetLabel = resetLabel,
            applyLabel = applyLabel,
            content = content,
        )
    }
}

@Composable
fun SauceFilterSidePanel(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    title: String = "Фильтры",
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier.width(SauceSizes.filterPanelWidth).fillMaxHeight(),
        color = SauceTheme.colors.surface,
        contentColor = SauceTheme.colors.textPrimary,
    ) {
        Column(Modifier.fillMaxSize().sauceKeyboardShortcuts(onEscape = onDismissRequest)) {
            SheetHeader(dismiss = onDismissRequest, title = title, closeLabel = "Закрыть фильтры")
            HorizontalDivider(color = SauceTheme.colors.border)
            content()
        }
    }
}

/** Unified filter sheet body with centered max width, scrollable content, and pinned footer actions. */
@Composable
fun SauceFilterSheetLayout(
    modifier: Modifier = Modifier,
    onReset: (() -> Unit)? = null,
    onApply: (() -> Unit)? = null,
    resetEnabled: Boolean = true,
    applyEnabled: Boolean = true,
    resetLabel: String = "Сбросить",
    applyLabel: String = "Применить",
    content: @Composable ColumnScope.() -> Unit,
) {
    val density = LocalDensity.current
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(Modifier.widthIn(max = 640.dp).fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .fillMaxWidth()
                    .sauceVerticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(top = 8.dp, bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
                content = content,
            )
            if (onReset != null || onApply != null) {
                HorizontalDivider(color = SauceTheme.colors.border)
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                ) {
                    val stacked = onReset != null && onApply != null && maxWidth < 280.dp * density.fontScale
                    if (stacked) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            SauceButton(
                                title = applyLabel,
                                onClick = onApply,
                                modifier = Modifier.fillMaxWidth(),
                                enabled = applyEnabled,
                            )
                            SauceButton(
                                title = resetLabel,
                                onClick = onReset,
                                modifier = Modifier.fillMaxWidth(),
                                variant = SauceButtonVariant.Outlined,
                                enabled = resetEnabled,
                            )
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            onReset?.let {
                                SauceButton(
                                    title = resetLabel,
                                    onClick = it,
                                    modifier = Modifier.weight(1f),
                                    variant = SauceButtonVariant.Outlined,
                                    enabled = resetEnabled,
                                )
                            }
                            onApply?.let {
                                SauceButton(
                                    title = applyLabel,
                                    onClick = it,
                                    modifier = Modifier.weight(1f),
                                    enabled = applyEnabled,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
