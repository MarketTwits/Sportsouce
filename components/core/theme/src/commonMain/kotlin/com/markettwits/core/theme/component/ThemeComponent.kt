package com.markettwits.core.theme.component

import com.markettwits.sportsouce.settings.api.api.params.ApplicationSettings
import kotlinx.coroutines.flow.StateFlow

interface ThemeComponent {
    val settings: StateFlow<ApplicationSettings>
}
