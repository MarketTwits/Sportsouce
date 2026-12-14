package com.markettwits.core_ui.items.image

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.painter.Painter
import org.jetbrains.compose.resources.imageResource
import org.jetbrains.compose.resources.painterResource
import sportsouce.components.core.ui.generated.resources.Res
import sportsouce.components.core.ui.generated.resources.default_start_image
import sportsouce.components.core.ui.generated.resources.ic_launcher_black_foreground
import sportsouce.components.core.ui.generated.resources.ic_launcher_light_foreground

object DefaultImages {

    @Composable
    fun EmptyImageStart(): Painter {
        val bitmap = imageResource(Res.drawable.default_start_image)
        return remember(bitmap) { BitmapPainter(bitmap) }
    }

    @Composable
    fun SportSauceDarkLogo(): Painter = painterResource(Res.drawable.ic_launcher_black_foreground)

    @Composable
    fun SportSauceLightLogo(): Painter = painterResource(Res.drawable.ic_launcher_light_foreground)

}