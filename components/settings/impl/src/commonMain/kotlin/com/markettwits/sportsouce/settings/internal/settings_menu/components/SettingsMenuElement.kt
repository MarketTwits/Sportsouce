package com.markettwits.sportsouce.settings.internal.settings_menu.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Message
import androidx.compose.material.icons.outlined.Error
import androidx.compose.material.icons.outlined.Gite
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.runtime.Stable
import androidx.compose.ui.graphics.vector.ImageVector
import com.markettwits.sportsouce.settings.api.api.params.ColorTheme
import com.markettwits.sportsouce.settings.internal.change_theme.components.DEEP_BLACK_TITLE

@Stable
sealed interface SettingsMenuElement {
    val id: Int
    val title: String
    val icon: ImageVector

    @Stable
    data class Base(
        override val id: Int,
        override val title: String,
        override val icon: ImageVector
    ) : SettingsMenuElement

    @Stable
    data class WithDescription(
        val description: String,
        override val id: Int,
        override val title: String,
        override val icon: ImageVector
    ) : SettingsMenuElement
}

internal fun defaultApplicationElements(
    isDarkTheme: Boolean,
    showAdvancedSettings: Boolean = isHapticFeedbackSettingAvailable,
    theme: ColorTheme = ColorTheme.System,
): List<SettingsMenuElement> = buildList {
    add(SettingsMenuElement.WithDescription(
        description = when {
            theme == ColorTheme.DeepBlack -> DEEP_BLACK_TITLE
            isDarkTheme -> "Включена"
            else -> "Выключена"
        },
        id = THEME_SETTINGS_ITEM_ID,
        title = "Темная тема",
        icon = Icons.Outlined.NightsStay,
    ))
    add(SettingsMenuElement.Base(
        id = DATA_AND_CACHE_ITEM_ID,
        title = "Данные и кэш",
        icon = Icons.Outlined.Storage,
    ))
    if (showAdvancedSettings) {
        add(SettingsMenuElement.Base(
            id = ADVANCED_SETTINGS_ITEM_ID,
            title = "Дополнительно",
            icon = Icons.Outlined.Tune,
        ))
    }
}

internal const val THEME_SETTINGS_ITEM_ID = 0
internal const val DATA_AND_CACHE_ITEM_ID = 1
internal const val ADVANCED_SETTINGS_ITEM_ID = 2

internal fun defaultSocialElements(): List<SettingsMenuElement> = listOf(
    SettingsMenuElement.Base(
        id = 4,
        title = "Сообщество",
        icon = Icons.AutoMirrored.Outlined.Message
    ),
    SettingsMenuElement.Base(
        id = 5,
        title = "GitHub",
        icon = Icons.Outlined.Gite
    ),
    SettingsMenuElement.Base(
        id = 7,
        title = "Проверить обновления",
        icon = Icons.Outlined.Error
    ),
)
