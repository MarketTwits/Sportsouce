package com.markettwits.core_ui.items.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class SauceColorsTest {
    @Test
    fun readingAndActionPairsHaveAccessibleContrastInEveryPalette() {
        for ((name, colors) in mapOf("light" to LightSauceColors, "dark" to DarkSauceColors, "deep black" to DeepBlackSauceColors)) {
            val pairs = listOf(
                "primary text" to (colors.textPrimary to colors.surface),
                "secondary text" to (colors.textSecondary to colors.surface),
                "muted text" to (colors.textMuted to colors.surface),
                "raised text" to (colors.textPrimary to colors.surfaceRaised),
                "action" to (colors.onAction to colors.action),
                "soft action" to (colors.onActionSoft to colors.actionSoft),
                "brand" to (colors.brand to colors.background),
                "brand container" to (colors.onBrandContainer to colors.brandContainer),
            ) + listOf(colors.success, colors.warning, colors.danger, colors.neutral).map {
                "status" to (it.content to it.container)
            }
            for ((role, pair) in pairs) {
                assertTrue(contrast(pair.first, pair.second) >= 4.5f, "$role in $name")
            }
            assertTrue(contrast(colors.action, colors.surface) >= 3f, "action boundary in $name")
            assertTrue(contrast(colors.controlBorder, colors.surface) >= 3f, "field boundary in $name")
        }
    }

    @Test
    fun darkThemeAdaptsBrandAndActionsWithoutUsingThemAsSurfaces() {
        assertNotEquals(LightSauceColors.action, DarkSauceColors.action)
        assertNotEquals(LightSauceColors.brand, DarkSauceColors.brand)
        for (colors in listOf(LightSauceColors, DarkSauceColors)) {
            assertNotEquals(colors.brand, colors.action)
            assertNotEquals(colors.action, colors.surface)
            assertNotEquals(colors.background, colors.surface)
            assertNotEquals(colors.success.container, colors.danger.container)
        }
    }

    @Test
    fun deepBlackKeepsTonalSurfacesAndReadableColorPairs() {
        val colors = DeepBlackSauceColors
        val material = colors.material
        assertEquals(Color.Black, colors.background)
        assertEquals(Color.Black, material.surfaceContainerLowest)
        val surfaces = listOf(
            colors.background,
            material.surfaceContainerLow,
            colors.surface,
            colors.surfaceRaised,
            colors.surfaceSubtle,
        )
        assertTrue(surfaces.zipWithNext().all { (darker, lighter) -> darker.luminance() < lighter.luminance() })
        for (surface in surfaces) {
            for (foreground in listOf(colors.textPrimary, colors.textSecondary, colors.textMuted)) {
                assertTrue(contrast(foreground, surface) >= 4.5f, "$foreground on $surface")
            }
            assertTrue(contrast(colors.controlBorder, surface) >= 3f, "control boundary on $surface")
            assertTrue(contrast(colors.action, surface) >= 3f, "focus outline on $surface")
        }
        val pairs = mapOf(
            "secondary" to (material.onSecondary to material.secondary),
            "secondary container" to (material.onSecondaryContainer to material.secondaryContainer),
            "tertiary" to (material.onTertiary to material.tertiary),
            "tertiary container" to (material.onTertiaryContainer to material.tertiaryContainer),
            "error" to (material.onError to material.error),
            "error container" to (material.onErrorContainer to material.errorContainer),
            "inverse surface" to (material.inverseOnSurface to material.inverseSurface),
        )
        for ((role, pair) in pairs) {
            assertTrue(contrast(pair.first, pair.second) >= 4.5f, role)
        }
    }

    private fun contrast(a: Color, b: Color): Float {
        val lighter = maxOf(a.luminance(), b.luminance())
        val darker = minOf(a.luminance(), b.luminance())
        return (lighter + 0.05f) / (darker + 0.05f)
    }
}
