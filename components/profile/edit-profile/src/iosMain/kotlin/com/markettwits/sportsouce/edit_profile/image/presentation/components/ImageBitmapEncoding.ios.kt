package com.markettwits.sportsouce.edit_profile.image.presentation.components

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asSkiaBitmap
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import org.jetbrains.skia.impl.use

internal actual fun ImageBitmap.encodeToByteArray(
    format: ImageBitmapEncodingFormat,
    quality: Int,
): ByteArray {
    val skiaBitmap = asSkiaBitmap()
    val encodedFormat = when (format) {
        ImageBitmapEncodingFormat.JPEG -> EncodedImageFormat.JPEG
        ImageBitmapEncodingFormat.PNG -> EncodedImageFormat.PNG
    }
    return Image.makeFromBitmap(skiaBitmap).use { image ->
        checkNotNull(image.encodeToData(encodedFormat, quality.coerceIn(0, 100))).use { it.bytes }
    }
}
