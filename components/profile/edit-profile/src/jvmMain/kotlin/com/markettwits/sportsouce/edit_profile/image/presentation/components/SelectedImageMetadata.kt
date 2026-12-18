package com.markettwits.sportsouce.edit_profile.image.presentation.components

import java.io.File
import java.net.URLConnection

internal fun File.selectedImageMetadata(): SelectedImageMetadata =
    SelectedImageMetadata(
        fileName = name,
        contentType = URLConnection.guessContentTypeFromName(name)
    )
