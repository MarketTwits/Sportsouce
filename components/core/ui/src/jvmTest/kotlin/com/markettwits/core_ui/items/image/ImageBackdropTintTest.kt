package com.markettwits.core_ui.items.image

import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import com.markettwits.core_ui.items.theme.LightSauceColors
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.use
import com.markettwits.core_ui.items.theme.DarkSauceColors
import com.markettwits.core_ui.items.theme.DeepBlackSauceColors
import com.markettwits.core_ui.items.theme.SauceTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

@OptIn(ExperimentalComposeUiApi::class)
class ImageBackdropTintTest {
    @Test
    fun oneSampleFindsDistinctPosterColorsButRejectsNoiseAndNearDuplicates() {
        fun sample(width: Float, color: Color) = object : Painter() {
            override val intrinsicSize = Size(32f, 18f)
            override fun DrawScope.onDraw() {
                drawRect(Color.Red)
                drawRect(color, size = Size(width, size.height))
            }
        }.imagePalette(Density(1f), LayoutDirection.Ltr)
        assertEquals(ImagePalette(Color.Red, Color.Blue), sample(10f, Color.Blue))
        assertEquals(Color.Unspecified, sample(1f, Color.Blue).accent)
        assertEquals(Color.Unspecified, sample(9f, Color(0xFFFF0077)).accent)
    }

    @Test
    fun neutralAndTransparentPostersHaveNoTint() {
        for (color in listOf(Color.Gray, Color.White, Color.Black, Color.Transparent)) {
            assertEquals(Color.Unspecified, ColorPainter(color).dominantImageColor(Density(1f), LayoutDirection.Ltr))
        }
    }

    @Test
    fun replacingCoverDiscardsOldCallbacksAndFailedImagesCanRetry() {
        for (palette in listOf(LightSauceColors, DarkSauceColors, DeepBlackSauceColors)) {
            var url by mutableStateOf("A")
            lateinit var deliver: (Color) -> Unit
            var tint = Color.Unspecified
            ImageComposeScene(120, 120) {
                SauceTheme(colors = palette, darkTheme = palette != LightSauceColors) {
                    CoverBackdrop(url) { value, onColor ->
                        val rendered = value.value
                        SideEffect {
                            deliver = onColor
                            tint = rendered
                        }
                    }
                }
            }.use { scene ->
                var t = System.nanoTime()
                fun frames(count: Int = 10) = repeat(count) { t += 100_000_000L; scene.render(t).close() }
                frames()
                val old = deliver
                old(Color.Red)
                frames()
                assertEquals(palette.imageBackdropTintEnabled, tint != palette.background)
                url = "B"
                frames(1)
                assertEquals(palette.background, tint)
                old(Color.Green)
                frames()
                assertEquals(palette.background, tint)
                deliver(Color.Blue)
                frames()
                val blue = tint
                assertEquals(palette.imageBackdropTintEnabled, blue != palette.background)
                deliver(Color.Unspecified)
                frames()
                assertEquals(palette.background, tint)
                deliver(Color.Blue)
                frames()
                assertEquals(blue, tint)
            }
        }
    }

    @Test
    fun deepBlackSuppressesImageTintAsSoonAsThePaletteChanges() {
        var colors by mutableStateOf(DarkSauceColors)
        var renderedTint = Color.Unspecified
        ImageComposeScene(32, 32) {
            SauceTheme(colors = colors, darkTheme = true) {
                val tint by rememberImageBackdropTint(Color.Red)
                SideEffect { renderedTint = tint }
            }
        }.use { scene ->
            val start = System.nanoTime()
            scene.render(start).close()
            assertNotEquals(DarkSauceColors.background, renderedTint)
            colors = DeepBlackSauceColors
            scene.render(start + 16_000_000L).close()
            assertEquals(Color.Black, renderedTint)
            colors = DarkSauceColors
            scene.render(start + 32_000_000L).close()
            assertNotEquals(DarkSauceColors.background, renderedTint)
        }
    }
}
