package com.markettwits.sportsouce.settings.internal.settings_menu.screen

import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.markettwits.core_ui.items.components.buttons.SauceButton
import com.markettwits.core_ui.items.components.buttons.SauceButtonVariant
import com.markettwits.core_ui.items.components.dialog.SauceDialog
import com.markettwits.core_ui.items.components.dialog.SauceDialogContent
import com.markettwits.core_ui.items.components.topbar.TopBarWithClip
import com.markettwits.core_ui.items.theme.LocalDarkOrLightTheme
import com.markettwits.core_ui.items.theme.SauceTheme
import com.markettwits.sportsouce.settings.internal.settings_menu.component.SettingsComponent
import com.markettwits.sportsouce.settings.internal.settings_menu.components.ADVANCED_SETTINGS_ITEM_ID
import com.markettwits.sportsouce.settings.internal.settings_menu.components.AdvancedSettingsDialog
import com.markettwits.sportsouce.settings.internal.settings_menu.components.SettingsContent
import com.markettwits.sportsouce.settings.internal.settings_menu.components.defaultApplicationElements
import com.markettwits.sportsouce.settings.internal.settings_menu.components.defaultSocialElements
import com.markettwits.sportsouce.settings.internal.settings_menu.components.isHapticFeedbackSettingAvailable
import com.markettwits.sportsouce.settings.internal.settings_menu.store.SettingsStore
import com.markettwits.core_ui.items.components.topbar.SauceScaffold as Scaffold

@Composable
fun SettingsScreen(component: SettingsComponent) {
    SettingsScreen(component, showAdvancedSettings = isHapticFeedbackSettingAvailable)
}

@Composable
internal fun SettingsScreen(component: SettingsComponent, showAdvancedSettings: Boolean) {
    val isSystemInDarkTheme = LocalDarkOrLightTheme.current
    val state by component.state.collectAsState()
    val applicationItems = defaultApplicationElements(isSystemInDarkTheme, state.cacheSize, showAdvancedSettings)
    var advancedSettingsOpen by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopBarWithClip(title = "Настройки") {
                component.obtainEvent(SettingsStore.Intent.GoBack)
            }
        },
        containerColor = SauceTheme.colors.background
    ) {
        SettingsContent(
            modifier = Modifier.padding(it).consumeWindowInsets(it),
            applicationsMenu = applicationItems,
            socialMenu = defaultSocialElements(),
            versionName = state.version?.versionName ?: "",
            versionBuildNumber = state.version?.versionBuildNumber ?: "",
            onClickMenu = {
                if (it.id == ADVANCED_SETTINGS_ITEM_ID) advancedSettingsOpen = true
                else component.obtainEvent(SettingsStore.Intent.OnClickItemMenu(it.id))
            }
        )
    }

    if (showAdvancedSettings && advancedSettingsOpen) {
        AdvancedSettingsDialog(
            hapticFeedbackEnabled = state.hapticFeedbackEnabled,
            hapticFeedbackSaveFailed = state.hapticFeedbackSaveFailed,
            onHapticFeedbackChanged = { component.obtainEvent(SettingsStore.Intent.SetHapticFeedbackEnabled(it)) },
            onDismiss = { advancedSettingsOpen = false },
        )
    }

    if (state.showClearCacheDialog) {
        val dismiss = { component.obtainEvent(SettingsStore.Intent.HideClearCacheDialog) }
        SauceDialog(onDismissRequest = dismiss) {
            SauceDialogContent(
                title = "Очистить кеш?",
                actions = {
                    SauceButton(
                        "Очистить",
                        onClick = { component.obtainEvent(SettingsStore.Intent.ClearCache) },
                        variant = SauceButtonVariant.Destructive,
                    )
                    SauceButton("Отмена", dismiss, variant = SauceButtonVariant.Text)
                },
            ) {
                Text(
                    text = "Будут удалены временные файлы приложения. Размер кеша: ${state.cacheSize}",
                    style = MaterialTheme.typography.bodyLarge,
                    color = SauceTheme.colors.textSecondary,
                )
            }
        }
    }
}
