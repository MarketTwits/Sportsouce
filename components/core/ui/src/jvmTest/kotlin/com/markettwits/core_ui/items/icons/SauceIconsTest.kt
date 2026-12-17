package com.markettwits.core_ui.items.icons

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.VectorPath
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.use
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
        assertPair(SauceIcons.Star, SauceIcons.StarFilled)
        assertPair(SauceIcons.Flag, SauceIcons.FlagFilled)
    }

    @Test
    fun allVectorsAreCachedMonochromeIconsOnTheSameGrid() {
        val getters = SauceIcons::class.java.methods.filter { it.returnType == ImageVector::class.java }
        assertTrue(getters.isNotEmpty())
        val icons = getters.sortedBy { it.name }.map { getter ->
            val vector = getter.invoke(SauceIcons) as ImageVector
            assertSame(vector, getter.invoke(SauceIcons))
            assertSame(vector, sauceIconCatalog.getValue(getter.name.removePrefix("get"))())
            assertEquals(24f, vector.viewportWidth)
            assertEquals(24f, vector.viewportHeight)
            assertTrue(vector.root.size > 0)
            vector.root.forEach {
                val path = it as VectorPath
                assertTrue(path.pathData.isNotEmpty())
                if (path.stroke != null) assertEquals(1.8f, path.strokeLineWidth)
            }
            vector
        }
        assertEquals(icons.size, icons.distinctBy { it.name }.size)
        assertEquals(getters.map { it.name.removePrefix("get") }.toSet(), sauceIconCatalog.keys)

        val rows = icons.chunked(10)
        ImageComposeScene(480, 48 * rows.size) {
            SauceTheme(darkTheme = false) {
                Surface(color = SauceTheme.colors.background) {
                    Column {
                        for (row in rows) Row {
                            for (icon in row) Icon(icon, null, Modifier.padding(12.dp).size(24.dp), tint = SauceTheme.colors.textPrimary)
                        }
                    }
                }
            }
        }.use { scene ->
            scene.render(System.nanoTime()).use { img ->
                checkNotNull(img.encodeToData()).use { data ->
                    File("build/design-system/all-icons.png").apply { parentFile.mkdirs(); writeBytes(data.bytes) }
                }
            }
        }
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
        val sample = listOf("Search", "Close", "Back", "Next", "User", "Trophy", "Participants", "Favorite")
        ImageComposeScene(384, 192 * palettes.size * 2) {
            Column {
                for (colors in palettes) {
                    SauceTheme(colors, darkTheme = colors != LightSauceColors) {
                        for (direction in LayoutDirection.entries) {
                            CompositionLocalProvider(LocalLayoutDirection provides direction) {
                                Surface(color = colors.background) {
                                    Column {
                                        for (size in listOf(14, 16, 20, 24)) Row {
                                            for (name in sample) Icon(
                                                sauceIconCatalog.getValue(name)(), null,
                                                Modifier.size(48.dp).padding(((48 - size) / 2).dp),
                                                tint = colors.textPrimary,
                                            )
                                        }
                                    }
                                }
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
