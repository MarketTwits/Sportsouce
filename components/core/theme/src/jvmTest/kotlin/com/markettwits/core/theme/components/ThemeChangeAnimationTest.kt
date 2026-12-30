package com.markettwits.core.theme.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.CompositionLocalProvider
import com.markettwits.core_ui.items.theme.LocalSauceEffects
import com.markettwits.core_ui.items.theme.SauceEffects
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.use
import com.markettwits.sportsouce.settings.api.api.params.ColorTheme
import kotlinx.coroutines.Dispatchers
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalComposeUiApi::class)
class ThemeChangeAnimationTest {
    @Test
    fun onlyExplicitChangesRevealAndKeepTheDarkerPaletteInsideTheCircle() {
        var mode by mutableStateOf<ColorTheme>(ColorTheme.System)
        var systemIsDark by mutableStateOf(false)
        lateinit var animation: ThemeChangeAnimation
        val origin = Offset(24f, 60f)
        fun palette(theme: ColorTheme) = resolveSauceColors(theme, systemIsDark).background

        ImageComposeScene(240, 360) {
            ThemeChangeAnimationHost(mode, systemIsDark) {
                val current = checkNotNull(LocalThemeChangeAnimation.current)
                SideEffect { animation = current }
                Box(Modifier.fillMaxSize().background(palette(mode)))
            }
        }.use { scene ->
            var time = System.nanoTime()
            fun frame(): Pair<Color, Color> {
                time += 20_000_000L
                return scene.render(time).use {
                    val pixels = it.toComposeImageBitmap().toPixelMap()
                    pixels[24, 60] to pixels[225, 340]
                }
            }

            val light = palette(ColorTheme.LightTheme)
            val dark = palette(ColorTheme.DarkTheme)
            val black = palette(ColorTheme.DeepBlack)
            assertEquals(light to light, frame())
            systemIsDark = true
            assertEquals(dark to dark, frame())
            systemIsDark = false
            assertEquals(light to light, frame())

            var changes = 0
            animation.changeTheme(ColorTheme.LightTheme, origin) {
                changes++
                mode = ColorTheme.LightTheme
                true
            }
            assertEquals(1, changes)
            assertEquals(light to light, frame())

            fun reveal(target: ColorTheme, inside: Color, outside: Color, end: Color): Int {
                animation.changeTheme(target, origin) {
                    changes++
                    mode = target
                    true
                }
                animation.changeTheme(target, origin) { error("Queued a second change during the transition") }
                val frames = List(36) { frame() }
                assertTrue(inside to outside in frames, "No circular intermediate frame for $target: $frames")
                assertEquals(end to end, frames.last())
                return frames.indexOfFirst { it == (end to end) }
            }

            val toDark = reveal(ColorTheme.DarkTheme, dark, light, dark)
            val toBlack = reveal(ColorTheme.DeepBlack, black, dark, black)
            assertTrue(toDark >= toBlack + 3, "Light to dark should take a few more frames at 50 fps")
            reveal(ColorTheme.LightTheme, black, light, light)
            assertEquals(4, changes)
        }
    }

    @Test
    fun manualThemeRevealKeepsTheHighlightOnTheMovingEdgeOnly() {
        for (effects in SauceEffects.entries) {
            var mode by mutableStateOf<ColorTheme>(ColorTheme.LightTheme)
            lateinit var animation: ThemeChangeAnimation
            ImageComposeScene(200, 80) {
                CompositionLocalProvider(LocalSauceEffects provides effects) {
                    ThemeChangeAnimationHost(mode, systemIsDark = false) {
                        animation = checkNotNull(LocalThemeChangeAnimation.current)
                        Box(Modifier.fillMaxSize().background(if (mode == ColorTheme.LightTheme) Color.White else Color.Black))
                    }
                }
            }.use { scene ->
                var t = System.nanoTime()
                scene.render(t).close()
                animation.changeTheme(ColorTheme.DeepBlack, Offset(0f, 40f)) { mode = ColorTheme.DeepBlack; true }
                var maximum = 0
                repeat(36) {
                    t += 20_000_000L
                    scene.render(t).use { frame ->
                        val pixels = frame.toComposeImageBitmap().toPixelMap()
                        val band = (0 until 200).count {
                            val color = pixels[it, 40]
                            color != Color.Black && color != Color.White
                        }
                        maximum = maxOf(maximum, band)
                        assertTrue(band <= 8)
                        if (it == 35) assertEquals(Color.Black, pixels[199, 40])
                    }
                }
                assertEquals(effects != SauceEffects.Minimal, maximum >= 4)
            }
        }
    }

    @Test
    fun explicitChangeIsImmediateWithSystemAnimationsDisabled() {
        val durationScale = object : MotionDurationScale {
            override val scaleFactor = 0f
        }
        var mode by mutableStateOf<ColorTheme>(ColorTheme.LightTheme)
        lateinit var animation: ThemeChangeAnimation
        ImageComposeScene(120, 200, coroutineContext = Dispatchers.Unconfined + durationScale) {
            ThemeChangeAnimationHost(mode, systemIsDark = false) {
                val current = checkNotNull(LocalThemeChangeAnimation.current)
                SideEffect { animation = current }
                Box(Modifier.fillMaxSize().background(resolveSauceColors(mode, false).background))
            }
        }.use { scene ->
            val start = System.nanoTime()
            scene.render(start).close()
            var attempts = 0
            animation.changeTheme(ColorTheme.DeepBlack, null) {
                attempts++
                false
            }
            assertEquals(1, attempts)
            assertEquals(ColorTheme.LightTheme, mode)
            animation.changeTheme(ColorTheme.DeepBlack, null) {
                attempts++
                mode = ColorTheme.DeepBlack
                true
            }
            assertEquals(2, attempts)
            assertEquals(ColorTheme.DeepBlack, mode)
            scene.render(start + 16_000_000L).use {
                val pixels = it.toComposeImageBitmap().toPixelMap()
                assertEquals(Color.Black, pixels[0, 0])
                assertEquals(Color.Black, pixels[119, 199])
            }
        }
    }
}
