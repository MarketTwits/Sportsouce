package com.markettwits.sportsouce.app.desktop

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Density
import androidx.compose.ui.use
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import com.markettwits.core_ui.items.catalog.SauceComponentCatalog
import com.markettwits.core_ui.items.catalog.SauceIconCatalog
import com.markettwits.core_ui.items.catalog.SauceSearchFlowCatalog
import com.markettwits.core_ui.items.theme.SauceSpacing
import com.markettwits.core_ui.items.theme.SauceTheme
import java.io.File
import org.jetbrains.skia.EncodedImageFormat

/** Offline rendering of the actual Compose components, without bootstrapping the application. */
fun main(args: Array<String>) {
    if (args.singleOrNull() == "--icons") {
        application {
            Window(onCloseRequest = ::exitApplication, title = "SportSauce · Иконки") {
                SauceTheme {
                    Surface(color = SauceTheme.colors.background) {
                        SauceIconCatalog(Modifier.fillMaxSize().padding(SauceSpacing.extraLarge))
                    }
                }
            }
        }
        return
    }
    val output = File(args.firstOrNull() ?: "build/design-system").apply { mkdirs() }
    for (dark in listOf(false, true)) {
        val theme = if (dark) "dark" else "light"
        for (blur in listOf(true, false)) {
            val mode = if (blur) theme else "$theme-no-blur"
            for (scale in listOf(1f, 2f)) {
                val name = if (scale == 1f) mode else "$mode-large-text"
                val width = if (scale == 1f) 440 else 390
                val fullCatalogHeight = if (scale == 1f) 5320 else 9200
                renderCatalog(output, "$name.png", width, fullCatalogHeight, scale) {
                    SauceComponentCatalog(darkTheme = dark, blurEnabled = blur)
                }
                renderCatalog(output, "start-actions-$name.png", width, if (scale == 1f) 640 else 980, scale) {
                    SauceComponentCatalog(darkTheme = dark, blurEnabled = blur, interactionsOnly = true)
                }
            }

            val searchSuffix = if (blur) theme else "no-blur-$theme"
            renderCatalog(output, "search-flow-$searchSuffix.png", 440, 760) {
                SauceSearchFlowCatalog(darkTheme = dark, blurEnabled = blur)
            }
        }

        renderCatalog(output, "sheet-$theme.png", 440, 960) {
            SauceComponentCatalog(darkTheme = dark, initialSheetOpen = true)
        }
        renderCatalog(output, "search-flow-wide-$theme.png", 1280, 900) {
            SauceSearchFlowCatalog(
                darkTheme = dark, blurEnabled = false, initialSheetOpen = true, initialFilters = emptySet(),
            )
        }
    }
    println("Compose component catalog rendered to ${output.absolutePath}")
}

private fun renderCatalog(
    output: File,
    name: String,
    width: Int,
    height: Int,
    scale: Float = 1f,
    content: @Composable () -> Unit,
) {
    ImageComposeScene(width, height, density = Density(1f, fontScale = scale), content = content).use { scene ->
        val time = System.nanoTime()
        repeat(12) { frame -> scene.render(time + frame * 100_000_000L).close() }
        scene.render(time + 1_500_000_000L).use { image ->
            checkNotNull(image.encodeToData(EncodedImageFormat.PNG)).use { data ->
                File(output, name).writeBytes(data.bytes)
            }
        }
    }
}
