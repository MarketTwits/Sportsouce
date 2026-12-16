package com.markettwits.sportsouce.settings.internal.change_theme

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.InternalComposeUiApi
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.unit.Density
import androidx.compose.ui.use
import com.markettwits.core_ui.items.theme.DarkSauceColors
import com.markettwits.core_ui.items.theme.DeepBlackSauceColors
import com.markettwits.core_ui.items.theme.LightSauceColors
import com.markettwits.core_ui.items.theme.SauceTheme
import com.markettwits.sportsouce.settings.api.api.params.ColorTheme
import com.markettwits.sportsouce.settings.internal.change_theme.components.ChangeThemeDialog
import com.markettwits.sportsouce.settings.internal.change_theme.components.DEEP_BLACK_TITLE
import com.markettwits.sportsouce.settings.internal.change_theme.components.themeOptions
import dev.chrisbanes.haze.glass.GlassAccessibilitySettings
import dev.chrisbanes.haze.glass.LocalGlassAccessibilitySettings
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalComposeUiApi::class, InternalComposeUiApi::class)
class ChangeThemeDialogTest {
    @Test
    fun deepBlackIsAvailableWithKeyboardFocusAndLargeTextInAllPalettes() {
        for (colors in listOf(LightSauceColors, DarkSauceColors, DeepBlackSauceColors)) {
            var origin: androidx.compose.ui.geometry.Offset? = null
            var selected by mutableStateOf<ColorTheme>(ColorTheme.System)
            ImageComposeScene(320, 720, density = Density(1f, 1.8f)) {
                SauceTheme(colors = colors, darkTheme = colors != LightSauceColors) {
                    CompositionLocalProvider(
                        LocalGlassAccessibilitySettings provides GlassAccessibilitySettings(reduceTransparency = true),
                    ) {
                        ChangeThemeDialog(
                            onDismissRequest = {},
                            items = themeOptions(selected),
                            onOrigin = { origin = it },
                            onClick = { selected = it.theme },
                        )
                    }
                }
            }.use { scene ->
                scene.settle()
                fun options() = scene.semanticsOwners.flatMap { it.rootSemanticsNode.radioRows() }
                fun deepBlack() = options().single { it.hasText(DEEP_BLACK_TITLE) }
                assertEquals(4, options().size)
                assertFalse(deepBlack().config[SemanticsProperties.Selected])
                assertEquals(listOf(DEEP_BLACK_TITLE), deepBlack().config[SemanticsProperties.Text].map { it.text })
                assertTrue(deepBlack().config[SemanticsActions.RequestFocus].action!!.invoke())
                scene.settle()
                assertTrue(deepBlack().config[SemanticsProperties.Focused])
                scene.sendKeyEvent(KeyEvent(Key.Enter, KeyEventType.KeyDown))
                scene.sendKeyEvent(KeyEvent(Key.Enter, KeyEventType.KeyUp))
                scene.settle()
                assertEquals(ColorTheme.DeepBlack, selected)
                val point = checkNotNull(origin)
                assertTrue(point.x in 0f..160f && point.y in 0f..720f, "Marker outside the dialog: $point")
                assertTrue(deepBlack().config[SemanticsProperties.Selected])
                assertEquals(1, options().count { it.config[SemanticsProperties.Selected] })
            }
        }
    }

    private fun SemanticsNode.radioRows(): List<SemanticsNode> =
        if (config.getOrNull(SemanticsProperties.Role) == Role.RadioButton) listOf(this)
        else children.flatMap { it.radioRows() }

    private fun SemanticsNode.hasText(value: String): Boolean =
        config.getOrNull(SemanticsProperties.Text).orEmpty().any { it.text == value }

    private fun ImageComposeScene.settle() {
        val time = System.nanoTime()
        repeat(10) { render(time + it * 100_000_000L).close() }
    }
}
