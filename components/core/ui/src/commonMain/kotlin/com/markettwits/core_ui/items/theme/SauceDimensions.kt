package com.markettwits.core_ui.items.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

object SauceSpacing {
    val extraSmall = 4.dp
    val small = 8.dp
    val medium = 12.dp
    val large = 16.dp
    val extraLarge = 24.dp
    val section = 32.dp
}

object SauceSizes {
    val touchTarget = 48.dp
    val fieldMinHeight = 56.dp
    val iconSmall = 20.dp
    val icon = 24.dp
    val compactButtonSurface = 36.dp
    val wideFilterBreakpoint = 1024.dp
    val filterPanelWidth = 384.dp
    val authFormMaxWidth = 512.dp
    val authLogoWidth = 160.dp
    val authLogoHeight = 60.dp
    val seasonalAtmosphereHeight = 320.dp
}

object SauceShapes {
    internal val cardCornerRadius = 22.dp
    val badge = RoundedCornerShape(10.dp)
    val field = RoundedCornerShape(14.dp)
    val card = RoundedCornerShape(cardCornerRadius)
    val drawer = RoundedCornerShape(topEnd = cardCornerRadius, bottomEnd = cardCornerRadius)
    val button = CircleShape
    val sheet = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)
}
