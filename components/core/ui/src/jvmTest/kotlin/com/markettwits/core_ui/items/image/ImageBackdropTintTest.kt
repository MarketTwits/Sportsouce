package com.markettwits.core_ui.items.image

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
