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
    fun desktopSettingsHideTheAdvancedEntryEvenWhenAStoredValueExists() {
        ImageComposeScene(390, 720) {
            SauceTheme { SettingsScreen(FakeSettingsComponent()) }
        }.use { scene ->
            scene.settle()
            assertTrue(scene.nodes().any { it.hasText("Темная тема") })
            assertFalse(scene.nodes().any { it.hasText("Дополнительно") })
            assertFalse(scene.nodes().any { it.hasText("Виброотклик") })
        }
    }

    @Test
    fun advancedRowOpensDialogWithKeyboardAccessibleSwitchInBothThemesAtLargeFontSize() {
        for (dark in listOf(false, true)) {
            val component = FakeSettingsComponent()
            ImageComposeScene(320, 720, density = Density(1f, 2f)) {
                SauceTheme(darkTheme = dark) {
                    SettingsScreen(component, showAdvancedSettings = true)
                }
            }.use { scene ->
                fun toggle() = scene.nodes().single { it.config.getOrNull(SemanticsProperties.Role) == Role.Switch }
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
