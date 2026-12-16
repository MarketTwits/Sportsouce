package com.markettwits.core_ui.items.icons

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.VectorPath
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.use
import com.markettwits.core_ui.items.catalog.CatalogIcons
import com.markettwits.core_ui.items.theme.*
import java.io.File
import kotlin.test.*

@OptIn(ExperimentalComposeUiApi::class)
class SauceIconsTest {
    @Test
    fun iconsAreCachedAndPreserveDirectionAndSilhouette() {
        assertSame(SauceIcons.Search, SauceIcons.Search)
        assertTrue(SauceIcons.Back.autoMirror)
        assertTrue(SauceIcons.Next.autoMirror)
        assertFalse(SauceIcons.User.autoMirror)
        assertPair(SauceIcons.Favorite, SauceIcons.FavoriteFilled)
    }

    private fun assertPair(outline: ImageVector, filled: ImageVector) {
        val first = outline.root[0] as VectorPath
        val second = filled.root[0] as VectorPath
        assertEquals(first.pathData, second.pathData)
        assertEquals(1.8f, first.strokeLineWidth)
        assertNull(first.fill)
        assertNotNull(second.fill)
    }

    @Test
    fun rendersCatalogAtSmallSizesInBothDirectionsAndAllPalettes() {
        val palettes = listOf(LightSauceColors, DarkSauceColors, DeepBlackSauceColors)
        ImageComposeScene(384, 192 * palettes.size * 2) {
            Column {
                for (colors in palettes) {
                    SauceTheme(colors, darkTheme = colors != LightSauceColors) {
                        for (direction in LayoutDirection.entries) {
                            CompositionLocalProvider(LocalLayoutDirection provides direction) {
                                Surface(color = colors.background) { CatalogIcons() }
                            }
                        }
                    }
                }
            }
        }.use { scene ->
            scene.render(System.nanoTime()).use { img ->
                checkNotNull(img.encodeToData()).use { data ->
                    File("build/design-system/icons.png").apply { parentFile.mkdirs(); writeBytes(data.bytes) }
                }
            }
        }
    }
}
