package com.markettwits.core_ui.items.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

// Illustration pigments keep their hue across palettes. Use stronger edges on pale surfaces.
private val SauceColors.lightSurface get() = background.luminance() > .5f
internal val SauceColors.snow get() = if (lightSurface) Color(0xFFF4FCFF) else Color(0xFFF6FBFF)
internal val SauceColors.frost get() = if (lightSurface) Color(0xFF427AD4) else Color(0xFFA8DFFF)
internal val SauceColors.candle get() = Color(0xFFFFF6AA)
internal val SauceColors.pumpkinHighlight get() = if (lightSurface) Color(0xFFFFAC32) else Color(0xFFFFBE46)
internal val SauceColors.pumpkin get() = if (lightSurface) Color(0xFFF2660C) else Color(0xFFFF7922)
internal val SauceColors.pumpkinShade get() = Color(0xFF9A2D12)
internal val SauceColors.pumpkinCut get() = Color(0xFF501829)
internal val SauceColors.santaHighlight get() = Color(0xFFFF6663)
internal val SauceColors.santaShade get() = Color(0xFFBA213F)
