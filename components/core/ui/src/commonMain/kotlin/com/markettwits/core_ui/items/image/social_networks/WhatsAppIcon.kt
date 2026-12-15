package com.markettwits.core_ui.items.image.social_networks

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.graphics.vector.group
import com.markettwits.core_ui.items.theme.SauceSizes

// https://commons.wikimedia.org/wiki/File:WhatsApp.svg
val WhatsappIcon: ImageVector by lazy {
    ImageVector.Builder("WhatsApp", SauceSizes.icon, SauceSizes.icon, 149f, 149f).apply {
        val bubble = addPathNodes(
            "m 12.966 161.238 10.439 -38.114 a 73.42 73.42 0 0 1 -9.821 -36.772 c 0.017 -40.556 33.021 -73.55 " +
                "73.578 -73.55 19.681 0.01 38.154 7.669 52.047 21.572 s 21.537 32.383 21.53 52.037 c -0.018 40.553 " +
                "-33.027 73.553 -73.578 73.553 h -0.032 c -12.313 -0.005 -24.412 -3.094 -35.159 -8.954 z",
        )
        val interior = addPathNodes(
            "M 87.184 25.227 c -33.733 0 -61.166 27.423 -61.178 61.13 a 60.98 60.98 0 0 0 9.349 32.535 l 1.455 " +
                "2.313 -6.179 22.558 23.146 -6.069 2.235 1.324 c 9.387 5.571 20.15 8.517 31.126 8.523 h 0.023 c " +
                "33.707 0 61.14 -27.426 61.153 -61.135 a 60.75 60.75 0 0 0 -17.895 -43.251 60.75 60.75 0 0 0 -43.235 " +
                "-17.928 z",
        )
        val receiver = addPathNodes(
            "M 68.772 55.603 c -1.378 -3.061 -2.828 -3.123 -4.137 -3.176 l -3.524 -0.043 c -1.226 0 -3.218 0.46 " +
                "-4.902 2.3 s -6.435 6.287 -6.435 15.332 6.588 17.785 7.506 19.013 12.718 20.381 31.405 27.75 c " +
                "15.529 6.124 18.689 4.906 22.061 4.6 s 10.877 -4.447 12.408 -8.74 1.532 -7.971 1.073 -8.74 -1.685 " +
                "-1.226 -3.525 -2.146 -10.877 -5.367 -12.562 -5.981 -2.91 -0.919 -4.137 0.921 -4.746 5.979 -5.819 " +
                "7.206 -2.144 1.381 -3.984 0.462 -7.76 -2.861 -14.784 -9.124 c -5.465 -4.873 -9.154 -10.891 -10.228 " +
                "-12.73 s -0.114 -2.835 0.808 -3.751 c 0.825 -0.824 1.838 -2.147 2.759 -3.22 s 1.224 -1.84 1.836 " +
                "-3.065 0.307 -2.301 -0.153 -3.22 -4.032 -10.011 -5.666 -13.647",
        )
        group(translationX = -13f, translationY = -13f) {
            addPath(bubble, fill = SolidColor(Color.White))
            addPath(interior, fill = Brush.linearGradient(
                colors = listOf(Color(0xFF57D163), Color(0xFF23B33A)),
                start = Offset(85.915f, 32.567f), end = Offset(86.535f, 137.092f),
            ))
            addPath(receiver, fill = SolidColor(Color.White))
        }
    }.build()
}
