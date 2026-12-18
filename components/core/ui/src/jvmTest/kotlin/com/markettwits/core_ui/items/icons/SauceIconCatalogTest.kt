package com.markettwits.core_ui.items.icons

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.InternalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.Density
import androidx.compose.ui.use
import com.markettwits.core_ui.items.catalog.SauceIconCatalog
import com.markettwits.core_ui.items.theme.*
import dev.chrisbanes.haze.glass.GlassAccessibilitySettings
import dev.chrisbanes.haze.glass.LocalGlassAccessibilitySettings
import java.io.File
import kotlin.test.*

@OptIn(ExperimentalComposeUiApi::class, InternalComposeUiApi::class)
class SauceIconCatalogTest {
    @Test
    fun searchAndSizeSelectionWorkTogether() {
        val total = sauceIconCatalog.size
        for ((theme, colors) in listOf("light" to LightSauceColors, "dark" to DarkSauceColors, "black" to DeepBlackSauceColors)) {
            val large = theme == "black"
            ImageComposeScene(if (large) 360 else 880, 720, density = Density(1f, if (large) 2f else 1f)) {
                SauceTheme(colors = colors, darkTheme = colors != LightSauceColors) {
                    CompositionLocalProvider(
                        LocalGlassAccessibilitySettings provides GlassAccessibilitySettings(reduceTransparency = true),
                    ) {
                        Surface(color = colors.background) {
                            SauceIconCatalog(Modifier.fillMaxSize().padding(SauceSpacing.large))
                        }
                    }
                }
            }.use { scene ->
                scene.settle()
                assertNotNull(scene.text("$total / $total"))
                assertTrue(scene.tab("24 dp").config[SemanticsProperties.Selected])
                scene.save("icons-$theme")
                assertTrue(scene.editor().config[SemanticsActions.RequestFocus].action!!.invoke())
                scene.settle()
                assertTrue(scene.editor().config[SemanticsProperties.Focused])
                scene.search("  fAvOrItE ")
                assertNotNull(scene.text("2 / $total"))
                assertNotNull(scene.text("Favorite"))
                assertNotNull(scene.text("FavoriteFilled"))
                assertNull(scene.text("Add"))
                for (size in listOf(14, 16, 20, 24, 32, 48)) {
                    val label = "$size dp"
                    assertTrue(scene.tab(label).config[SemanticsActions.OnClick].action!!.invoke())
                    scene.settle()
                    assertTrue(scene.tab(label).config[SemanticsProperties.Selected])
                    assertNotNull(scene.text("FavoriteFilled"))
                }
                scene.save("icons-$theme-filtered")
                scene.search("SauceIcons.FavoriteFilled")
                assertNotNull(scene.text("1 / $total"))
                assertNull(scene.text("Favorite"))
                scene.search("notAnIcon")
                assertNotNull(scene.text("Иконки не найдены"))
                val clear = scene.nodes().single {
                    "Очистить поиск" in it.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty()
                }
                assertTrue(clear.config[SemanticsActions.OnClick].action!!.invoke())
                scene.settle()
                assertNotNull(scene.text("$total / $total"))
                assertTrue(scene.tab("48 dp").config[SemanticsProperties.Selected])
            }
        }
    }

    private var time = System.nanoTime()

    private fun ImageComposeScene.settle() {
        repeat(5) { time += 100_000_000L; render(time).close() }
    }

    private fun ImageComposeScene.save(name: String) {
        render(time + 1).use { image ->
            checkNotNull(image.encodeToData()).use { data ->
                File("build/design-system/$name.png").apply { parentFile.mkdirs(); writeBytes(data.bytes) }
            }
        }
    }

    private fun ImageComposeScene.nodes(): List<SemanticsNode> {
        fun walk(node: SemanticsNode): List<SemanticsNode> = listOf(node) + node.children.flatMap(::walk)
        return semanticsOwners.flatMap { walk(it.unmergedRootSemanticsNode) }
    }

    private fun ImageComposeScene.text(label: String) = nodes().firstOrNull {
        it.config.getOrNull(SemanticsProperties.Text).orEmpty().any { value -> value.text == label }
    }

    private fun ImageComposeScene.tab(label: String): SemanticsNode {
        var node = assertNotNull(text(label))
        while (!node.config.contains(SemanticsActions.OnClick)) node = checkNotNull(node.parent)
        return node
    }

    private fun ImageComposeScene.editor() = nodes().single { it.config.contains(SemanticsActions.SetText) }

    private fun ImageComposeScene.search(query: String) {
        assertTrue(editor().config[SemanticsActions.SetText].action!!.invoke(AnnotatedString(query)))
        settle()
    }
}
