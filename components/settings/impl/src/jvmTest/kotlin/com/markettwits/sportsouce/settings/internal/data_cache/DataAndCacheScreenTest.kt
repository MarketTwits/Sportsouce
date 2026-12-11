package com.markettwits.sportsouce.settings.internal.data_cache

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.InternalComposeUiApi
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.use
import com.markettwits.core_ui.items.theme.SauceTheme
import com.markettwits.core_ui.items.theme.sauceColors
import com.markettwits.sportsouce.settings.api.api.params.ImageCacheSize
import dev.chrisbanes.haze.glass.GlassAccessibilitySettings
import dev.chrisbanes.haze.glass.LocalGlassAccessibilitySettings
import kotlinx.coroutines.Dispatchers
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalComposeUiApi::class, InternalComposeUiApi::class)
class DataAndCacheScreenTest {
    @Test
    fun ringRevealsItsSegmentsAndRespectsTheSystemAnimationScale() {
        for (dark in listOf(false, true)) {
            for (reduceMotion in listOf(false, true)) {
                val colors = sauceColors(dark)
                val segmentColors = listOf(colors.action, colors.success.content, colors.warning.content)
                    .map { it.toArgb() }
                val empty = CacheUsage(0, 0, 0)
                var usage by mutableStateOf(empty)
                val durationScale = object : MotionDurationScale {
                    override val scaleFactor = if (reduceMotion) 0f else 1f
                }
                ImageComposeScene(320, 420, coroutineContext = Dispatchers.Unconfined + durationScale) {
                    SauceTheme(darkTheme = dark) {
                        Column {
                            CacheSettingsContent(usage, ImageCacheSize.Mb256, false, {}, {})
                        }
                    }
                }.use { scene ->
                    val start = System.nanoTime()
                    fun coverage(millis: Long): List<Int> = scene.render(start + millis * 1_000_000L).use { frame ->
                        val pixels = frame.toComposeImageBitmap()
                            .toPixelMap(startX = 88, startY = 8, width = 144, height = 144)
                        val counts = IntArray(segmentColors.size)
                        for (y in 0 until pixels.height) {
                            for (x in 0 until pixels.width) {
                                val index = segmentColors.indexOf(pixels[x, y].toArgb())
                                if (index >= 0) counts[index]++
                            }
                        }
                        counts.toList()
                    }

                    assertEquals(0, coverage(0).sum())
                    usage = CacheUsage(75, 22, 3)
                    coverage(16)
                    coverage(32)
                    val intermediate = coverage(236).sum()
                    val filled = coverage(640)
                    assertTrue(filled[0] > filled[1] && filled[1] > filled[2] && filled[2] > 0, filled.toString())
                    if (reduceMotion) {
                        assertEquals(filled.sum(), intermediate)
                    } else {
                        assertTrue(intermediate in 1 until filled.sum())
                    }
                    scene.assertTextGroup("100 Б", "Занято кэшем")
                    scene.assertTextGroup("Изображения", "75%", "75 Б")
                    scene.assertTextGroup("Данные приложения", "22%", "22 Б")
                    scene.assertTextGroup("Временные файлы", "3%", "3 Б")
                    usage = CacheUsage(995, 4, 1)
                    coverage(660)
                    scene.assertTextGroup("Изображения", ">99%")
                    scene.assertTextGroup("Данные приложения", "<1%")
                    scene.assertTextGroup("Временные файлы", "<1%")
                    usage = CacheUsage(100, 0, 0)
                    scene.render(start + 680_000_000L).use { frame ->
                        val pixels = frame.toComposeImageBitmap().toPixelMap()
                        val topStroke = (16 until 48).count { pixels[160, it].toArgb() == segmentColors.first() }
                        val rightStroke = (192 until 224).count { pixels[it, 80].toArgb() == segmentColors.first() }
                        assertEquals(12, topStroke)
                        assertEquals(topStroke, rightStroke)
                    }
                    usage = empty
                    assertEquals(0, coverage(700).sum())
                    scene.assertTextGroup("Изображения", "0%", "0 Б")
                }
            }
        }
    }

    @Test
    fun sizeCanBeReadAndChangedByKeyboardAtLargeFontInBothThemesWithoutBlur() {
        for (dark in listOf(false, true)) {
            var dialogOpen by mutableStateOf(false)
            var limit by mutableStateOf(ImageCacheSize.Mb256)
            var usage by mutableStateOf(CacheUsage(1_572_864, 262_144, 0))
            ImageComposeScene(320, 720, density = Density(1f, 1.8f)) {
                SauceTheme(darkTheme = dark) {
                    CompositionLocalProvider(
                        LocalGlassAccessibilitySettings provides GlassAccessibilitySettings(
                            reduceTransparency = true,
                            reducedTransparencyFallbackColor = SauceTheme.colors.surface,
                        ),
                    ) {
                        CacheScreenLayout(goBack = {}) {
                            CacheSettingsContent(
                                usage = usage,
                                limit = limit,
                                busy = false,
                                onEditLimit = { dialogOpen = true },
                                onClear = {},
                            )
                            if (dialogOpen) ImageCacheSizeDialog(
                                current = limit,
                                onDismiss = { dialogOpen = false },
                                onSave = {
                                    limit = it
                                    dialogOpen = false
                                },
                            )
                        }
                    }
                }
            }.use { scene ->
                scene.settle()
                for (text in listOf("Изображения", "Данные приложения", "Временные файлы", "1,5 МБ", "256 МБ")) {
                    assertTrue(scene.nodes().any { it.hasText(text) }, text)
                }
                scene.assertTextGroup("1,8 МБ", "Занято кэшем")
                scene.assertTextGroup("Изображения", "86%")
                scene.assertTextGroup("Данные приложения", "14%")
                scene.assertTextGroup("Временные файлы", "0%")
                scene.click("Лимит кэша изображений")
                scene.settle()
                fun option() = scene.nodes().single {
                    it.hasText("128 МБ") && it.config.getOrNull(SemanticsProperties.Role) == Role.RadioButton
                }
                assertTrue(option().config[SemanticsActions.RequestFocus].action!!.invoke())
                scene.settle()
                assertTrue(option().config[SemanticsProperties.Focused])
                scene.sendKeyEvent(KeyEvent(Key.Enter, KeyEventType.KeyDown))
                scene.sendKeyEvent(KeyEvent(Key.Enter, KeyEventType.KeyUp))
                scene.settle()
                assertTrue(option().config[SemanticsProperties.Selected])
                scene.click("Сохранить")
                scene.settle()
                assertEquals(ImageCacheSize.Mb128, limit)
                assertTrue(scene.nodes().any { it.hasText("128 МБ") })

                usage = CacheUsage(956_615_885, 0, 0)
                scene.settle()
                val summary = scene.nodes().single { it.hasText("912,3 МБ") && it.hasText("Занято кэшем") }
                val measured = mutableListOf<TextLayoutResult>()
                assertTrue(summary.config[SemanticsActions.GetTextLayoutResult].action!!.invoke(measured))
                assertTrue(measured.any { it.layoutInput.text.text == "912,3 МБ" && !it.hasVisualOverflow })
            }
        }
    }

    private fun ImageComposeScene.click(text: String) {
        val target = nodes().single { it.hasText(text) && it.config.contains(SemanticsActions.OnClick) }
        assertTrue(target.config[SemanticsActions.OnClick].action!!.invoke())
    }

    private fun ImageComposeScene.assertTextGroup(vararg text: String) {
        assertTrue(nodes().any { node -> text.all { node.hasText(it) } }, text.joinToString())
    }

    private fun SemanticsNode.hasText(text: String) =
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
