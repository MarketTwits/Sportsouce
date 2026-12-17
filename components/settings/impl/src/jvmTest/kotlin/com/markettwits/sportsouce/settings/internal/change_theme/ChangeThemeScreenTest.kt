package com.markettwits.sportsouce.settings.internal.change_theme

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
import com.markettwits.sportsouce.settings.internal.change_theme.components.*
import com.markettwits.core_ui.items.theme.SauceEffects
import com.markettwits.core_ui.items.theme.SauceEffectsProvider
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalComposeUiApi::class, InternalComposeUiApi::class)
class ChangeThemeScreenTest {
    @Test
    fun orientationAndWindowShapeDetermineTheArtwork() {
        assertEquals(DeviceKind.Phone, touchDevice(DpSize(390.dp, 840.dp)).kind)
        assertEquals(2f, touchDevice(DpSize(840.dp, 390.dp)).aspect)
        assertEquals(DeviceKind.Tablet, touchDevice(DpSize(800.dp, 1100.dp)).kind)
        assertEquals(DeviceKind.Desktop, desktopDevice(DpSize(490.dp, 980.dp)).kind)
        assertEquals(1.94f, desktopDevice(DpSize(2400.dp, 900.dp)).aspect)
    }

    @Test
    fun allFourPreviewsAreSelectableAndTheCurrentChoiceIsIdempotent() {
        for ((width, height) in listOf(390 to 680, 800 to 330, 768 to 980, 1024 to 768, 1280 to 760)) {
            val window = DpSize(width.dp, height.dp)
            val desktop = width == 1280
            val device = if (desktop) desktopDevice(window) else touchDevice(window)
            var selected by mutableStateOf<ColorTheme>(ColorTheme.System)
            var changes = 0
            ImageComposeScene(width, height, density = Density(1f)) {
                SauceTheme(darkTheme = desktop) {
                    ThemePicker(themeOptions(selected), onBack = {}, device = device) { item, point ->
                        assertTrue(point != null && point.x in 0f..width.toFloat() && point.y in 0f..height.toFloat())
                        selected = item.theme
                        changes++
                    }
                }
            }.use { scene ->
                scene.settle()
                fun options() = scene.semanticsOwners.flatMap { it.rootSemanticsNode.radioRows() }
                assertEquals(4, options().size)
                options().forEach { node ->
                    assertTrue(node.boundsInRoot.width >= 48 && node.boundsInRoot.height >= 48, "$width: ${node.boundsInRoot}")
                }
                scene.save("theme-$width")
                for ((i, item) in themeOptions(ColorTheme.System).withIndex()) {
                    repeat(2) {
                        assertTrue(options()[i].config[SemanticsActions.OnClick].action!!.invoke())
                        scene.settle()
                    }
                    assertEquals(item.theme, selected)
                    assertEquals(i + 1, changes)
                    assertTrue(options()[i].config[SemanticsProperties.Selected])
                }
            }
        }
    }

    @Test
    fun deepBlackIsAvailableWithKeyboardFocusAndLargeTextInAllPalettes() {
        for (colors in listOf(LightSauceColors, DarkSauceColors, DeepBlackSauceColors)) {
            var origin: androidx.compose.ui.geometry.Offset? = null
            var selected by mutableStateOf<ColorTheme>(ColorTheme.System)
            ImageComposeScene(320, 720, density = Density(1f, 1.8f)) {
                SauceTheme(colors = colors, darkTheme = colors != LightSauceColors) {
                    SauceEffectsProvider(SauceEffects.Minimal) {
                        ThemePicker(
                            items = themeOptions(selected),
                            device = touchDevice(DpSize(320.dp, 720.dp)),
                            onBack = {},
                            onSelect = { item, point -> selected = item.theme; origin = point },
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
                assertTrue(point.x in 0f..320f && point.y in 0f..720f, "Marker outside the screen: $point")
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

    private var time = System.nanoTime()

    private fun ImageComposeScene.settle() {
        repeat(10) { time += 100_000_000L; render(time).close() }
    }

    private fun ImageComposeScene.save(name: String) {
        time += 100_000_000L
        render(time).use { image ->
            image.encodeToData()!!.use { data ->
                File("build/design-system/$name.png").apply { parentFile.mkdirs(); writeBytes(data.bytes) }
            }
        }
    }
}
