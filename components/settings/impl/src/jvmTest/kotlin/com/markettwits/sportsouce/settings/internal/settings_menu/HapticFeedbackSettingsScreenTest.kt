package com.markettwits.sportsouce.settings.internal.settings_menu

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
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.Density
import androidx.compose.ui.use
import com.markettwits.core_ui.items.theme.SauceTheme
import com.markettwits.core_ui.items.theme.DeepBlackSauceColors
import com.markettwits.core_ui.items.theme.LightSauceColors
import com.markettwits.core_ui.items.theme.DarkSauceColors
import com.markettwits.sportsouce.settings.api.api.params.VisualEffectsMode
import com.markettwits.sportsouce.settings.internal.settings_menu.component.SettingsComponent
import com.markettwits.sportsouce.settings.internal.settings_menu.screen.SettingsScreen
import com.markettwits.sportsouce.settings.internal.settings_menu.store.SettingsStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalComposeUiApi::class, InternalComposeUiApi::class)
class HapticFeedbackSettingsScreenTest {
    @Test
    fun desktopOffersEffectsWithoutTheMobileHapticSwitch() {
        for (colors in listOf(LightSauceColors, DarkSauceColors, DeepBlackSauceColors)) {
            val component = FakeSettingsComponent()
            ImageComposeScene(390, 740, density = Density(1f, 1.5f)) {
                SauceTheme(colors = colors, darkTheme = colors != LightSauceColors) { SettingsScreen(component) }
            }.use { scene ->
                scene.settle()
                scene.click("Дополнительно")
                scene.settle()
                assertFalse(scene.nodes().any { it.hasText("Виброотклик") })
                fun seasonal() = scene.nodes().single { it.hasText("Праздничное оформление") }
                assertEquals(ToggleableState.On, seasonal().config[SemanticsProperties.ToggleableState])
                assertTrue(seasonal().config[SemanticsActions.RequestFocus].action!!.invoke())
                scene.settle()
                scene.sendKeyEvent(KeyEvent(Key.Enter, KeyEventType.KeyDown))
                scene.sendKeyEvent(KeyEvent(Key.Enter, KeyEventType.KeyUp))
                scene.settle()
                assertEquals(ToggleableState.Off, seasonal().config[SemanticsProperties.ToggleableState])
                scene.click("Визуальные эффекты")
                scene.settle()
                val savedMode = component.state.value.visualEffects
                fun preview() = scene.nodes().filter { it.config.getOrNull(SemanticsProperties.Role) == Role.Tab }
                assertEquals(3, preview().size)
                assertTrue(preview()[1].config[SemanticsProperties.Selected])
                assertTrue(preview()[2].config[SemanticsActions.OnClick].action!!.invoke())
                scene.settle()
                assertTrue(preview()[2].config[SemanticsProperties.Selected])
                assertEquals(savedMode, component.state.value.visualEffects)
                val choice = scene.nodes().single { it.hasText("Минимальные") }
                assertTrue(choice.config[SemanticsActions.RequestFocus].action!!.invoke())
                scene.settle()
                assertTrue(scene.nodes().single { it.hasText("Минимальные") }.config[SemanticsProperties.Focused])
                scene.sendKeyEvent(KeyEvent(Key.Enter, KeyEventType.KeyDown))
                scene.sendKeyEvent(KeyEvent(Key.Enter, KeyEventType.KeyUp))
                scene.settle()
                assertEquals(VisualEffectsMode.Minimum, component.state.value.visualEffects)
                scene.click("Готово")
                scene.settle()
                assertTrue(scene.nodes().any { it.hasText("Минимальные") })
            }
        }
    }

    @Test
    fun advancedRowOpensDialogWithKeyboardAccessibleSwitchInBothThemesAtLargeFontSize() {
        for (dark in listOf(false, true)) {
            val component = FakeSettingsComponent()
            ImageComposeScene(320, 720, density = Density(1f, 2f)) {
                SauceTheme(darkTheme = dark) {
                    SettingsScreen(component, showHaptics = true)
                }
            }.use { scene ->
                fun toggle() = scene.nodes().single { it.hasText("Виброотклик") && it.config.getOrNull(SemanticsProperties.Role) == Role.Switch }
                scene.settle()
                assertFalse(scene.nodes().any { it.hasText("Виброотклик") })
                scene.click("Дополнительно")
                scene.settle()
                assertTrue(toggle().hasText("Виброотклик"))
                assertTrue(toggle().hasText("Лёгкая вибрация при выборе вкладок, фильтров и обновлении списков."))
                assertEquals(ToggleableState.On, toggle().config[SemanticsProperties.ToggleableState])
                assertTrue(toggle().config[SemanticsActions.RequestFocus].action!!.invoke())
                scene.settle()
                assertTrue(toggle().config[SemanticsProperties.Focused])
                scene.sendKeyEvent(KeyEvent(Key.Enter, KeyEventType.KeyDown))
                scene.sendKeyEvent(KeyEvent(Key.Enter, KeyEventType.KeyUp))
                scene.settle()
                assertEquals(ToggleableState.Off, toggle().config[SemanticsProperties.ToggleableState])
                scene.click("Готово")
                scene.settle()
                assertFalse(scene.nodes().any { it.hasText("Виброотклик") })
                scene.click("Дополнительно")
                scene.settle()
                assertEquals(ToggleableState.Off, toggle().config[SemanticsProperties.ToggleableState])
            }
        }
    }

    private class FakeSettingsComponent : SettingsComponent {
        override val state = MutableStateFlow(SettingsStore.State(version = null, hapticFeedbackEnabled = true))

        override fun obtainEvent(intent: SettingsStore.Intent) {
            if (intent is SettingsStore.Intent.SetSeasonalDecorations) {
                state.value = state.value.copy(seasonalDecorations = intent.enabled)
            }
            if (intent is SettingsStore.Intent.SetVisualEffects) {
                state.value = state.value.copy(visualEffects = intent.mode)
            }
            if (intent is SettingsStore.Intent.SetHapticFeedbackEnabled) {
                state.value = state.value.copy(hapticFeedbackEnabled = intent.enabled)
            }
        }
    }

    private fun ImageComposeScene.click(label: String) {
        val node = nodes().single { it.hasText(label) && it.config.contains(SemanticsActions.OnClick) }
        assertTrue(node.config[SemanticsActions.OnClick].action!!.invoke())
    }

    private fun SemanticsNode.hasText(text: String): Boolean =
        config.getOrNull(SemanticsProperties.Text).orEmpty().any { it.text == text }

    private fun ImageComposeScene.nodes(): List<SemanticsNode> {
        fun walk(node: SemanticsNode): List<SemanticsNode> = listOf(node) + node.children.flatMap(::walk)
        return semanticsOwners.flatMap { walk(it.rootSemanticsNode) }
    }

    private fun ImageComposeScene.settle() {
        val time = System.nanoTime()
        repeat(10) { render(time + it * 100_000_000L).close() }
    }
}
