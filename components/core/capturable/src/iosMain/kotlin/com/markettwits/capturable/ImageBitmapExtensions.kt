package com.markettwits.capturable

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asSkiaBitmap
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import org.jetbrains.skia.impl.use

actual fun ImageBitmap.toByteArray(
    compressionFormat: CompressionFormat,
    quality: Int
): ByteArray {
    val skiaBitmap = this.asSkiaBitmap()
    val format = when (compressionFormat) {
        CompressionFormat.JPEG -> EncodedImageFormat.JPEG
        CompressionFormat.PNG -> EncodedImageFormat.PNG
    }
    return Image.makeFromBitmap(skiaBitmap).use { image ->
        checkNotNull(image.encodeToData(format, quality.coerceIn(0, 100))).use { it.bytes }
    }
}
