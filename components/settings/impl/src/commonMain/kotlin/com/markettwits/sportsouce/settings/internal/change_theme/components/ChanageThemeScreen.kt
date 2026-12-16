package com.markettwits.sportsouce.settings.internal.change_theme.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.geometry.Offset
import com.markettwits.core.theme.components.LocalThemeChangeAnimation
import com.markettwits.sportsouce.settings.internal.change_theme.component.ChangeThemeComponent
import com.markettwits.sportsouce.settings.internal.change_theme.store.ChangeThemeStore
import kotlinx.coroutines.isActive

@Composable
fun ChangeThemeScreen(component: ChangeThemeComponent, originOnScreen: Offset? = null) {
    val state by component.state.collectAsState()
    val animation = LocalThemeChangeAnimation.current
    val dialogScope = rememberCoroutineScope()

    var marker by remember { mutableStateOf<Offset?>(null) }
    ChangeThemeDialog(
        onDismissRequest = { component.obtainEvent(ChangeThemeStore.Intent.Dismiss) },
        items = state.items,
        onOrigin = { marker = it },
    ) {
        val apply = applyTheme@{
            if (!dialogScope.isActive) return@applyTheme false
            component.obtainEvent(ChangeThemeStore.Intent.OnClickTheme(it))
            true
        }
        if (animation == null) apply() else animation.changeTheme(it.theme, marker ?: originOnScreen, apply)
    }
}
