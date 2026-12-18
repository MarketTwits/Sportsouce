package com.markettwits.core_ui.items.image.social_networks

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.graphics.vector.group
import com.markettwits.core_ui.items.theme.SauceSizes

/** Full-colour contact icons. Use Image or Icon with Color.Unspecified to preserve the artwork. */
enum class SocialBrand(val label: String, val icon: ImageVector) {
    Telegram("Telegram", telegramLogo()),
    VK("ВКонтакте", vkLogo()),
    Instagram("Instagram", InstagramIcon),
    WhatsApp("WhatsApp", WhatsappIcon);

    companion object {
        fun fromCode(code: String): SocialBrand? = when (code.trim().lowercase()) {
            "telegram", "tg" -> Telegram
            "vk", "vkontakte" -> VK
            "instagram", "insta", "inst", "ig" -> Instagram
            "whatsapp", "wa" -> WhatsApp
            else -> null
        }
    }
}

// https://telegram.org/img/t_logo.svg
private fun telegramLogo(): ImageVector =
    ImageVector.Builder("Telegram", SauceSizes.icon, SauceSizes.icon, 128f, 128f).apply {
        val disk = addPathNodes("M64 0 A64 64 0 1 1 64 128 A64 64 0 1 1 64 0 Z")
        val plane = addPathNodes(
            "M 28.97 63.324 C 47.627 55.196 60.068 49.837 66.293 47.248 C 84.067 39.855 87.76 38.571 90.167 " +
                "38.528 C 90.697 38.519 91.88 38.65 92.647 39.273 C 93.295 39.798 93.473 40.508 93.558 41.006 C " +
                "93.643 41.504 93.749 42.639 93.665 43.525 C 92.702 53.645 88.534 78.203 86.414 89.538 C 85.517 " +
                "94.334 83.751 95.942 82.04 96.099 C 78.324 96.441 75.502 93.643 71.902 91.284 C 66.269 87.591 " +
                "63.087 85.293 57.619 81.69 C 51.3 77.526 55.397 75.237 58.998 71.497 C 59.94 70.518 76.316 55.623 " +
                "76.632 54.272 C 76.672 54.103 76.709 53.473 76.335 53.141 C 75.96 52.808 75.408 52.922 75.01 53.012 " +
                "C 74.445 53.14 65.446 59.088 48.014 70.855 C 45.46 72.609 43.146 73.464 41.073 73.419 C 38.788 " +
                "73.37 34.393 72.127 31.125 71.065 C 27.117 69.762 23.931 69.073 24.209 66.86 C 24.353 65.708 25.94 " +
                "64.529 28.97 63.324 Z",
        )
        addPath(disk, fill = Brush.verticalGradient(
            colors = listOf(Color(0xFF2AABEE), Color(0xFF229ED9)), endY = 127.05f,
        ))
        addPath(plane, fill = SolidColor(Color.White))
    }.build()

// @vkontakte/icons, logo_vk_color_24. Exclude the asset's 3-unit outer padding.
private fun vkLogo(): ImageVector =
    ImageVector.Builder("VK", SauceSizes.icon, SauceSizes.icon, 18f, 18f).apply {
        val tile = addPathNodes(
            "m 4.265 4.265 c -1.265 1.265 -1.265 3.302 -1.265 7.375 v 0.72 c 0 4.073 0 6.109 1.265 7.375 s 3.302 " +
                "1.265 7.375 1.265 h 0.72 c 4.073 0 6.109 0 7.375 -1.265 s 1.265 -3.302 1.265 -7.375 v -0.72 c 0 " +
                "-4.073 0 -6.109 -1.265 -7.375 s -3.302 -1.265 -7.375 -1.265 h -0.72 c -4.073 0 -6.109 0 -7.375 " +
                "1.265 z",
        )
        val letters = addPathNodes(
            "m 12.61 16 c -4.054 0 -6.513 -2.818 -6.609 -7.5 h 2.053 c 0.064 3.439 1.626 4.897 2.823 5.197 v " +
                "-5.197 h 1.968 v 2.968 c 1.155 -0.128 2.364 -1.478 2.77 -2.968 h 1.937 c -0.31 1.832 -1.626 3.182 " +
                "-2.556 3.739 0.93 0.45 2.428 1.629 3.005 3.761 h -2.129 c -0.45 -1.425 -1.55 -2.529 -3.027 -2.679 v " +
                "2.679 z",
        )
        group(translationX = -3f, translationY = -3f) {
            addPath(tile, fill = SolidColor(Color(0xFF0077FF)))
            addPath(letters, fill = SolidColor(Color.White))
        }
    }.build()
