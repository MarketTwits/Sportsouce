package com.markettwits.sportsouce.edit_profile.image.presentation.screen

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import com.markettwits.core_ui.items.components.dialog.SauceDialog
import com.attafitamim.krop.core.crop.CropResult
import com.attafitamim.krop.core.crop.crop
import com.attafitamim.krop.core.crop.rememberImageCropper
import com.markettwits.sportsouce.edit_profile.image.presentation.component.EditProfileImageComponent
import com.markettwits.sportsouce.edit_profile.image.presentation.components.*
import com.markettwits.sportsouce.edit_profile.image.presentation.store.EditProfileImageStore
import com.markettwits.IosPresenter
import com.markettwits.selectedBytes
import com.markettwits.selectedFileTime
import androidx.compose.ui.graphics.toComposeImageBitmap
import kotlinx.coroutines.*
import org.jetbrains.skia.Image

@Composable
actual fun NewEditProfileImageScreen(component: EditProfileImageComponent) {
    SauceDialog(onDismissRequest = {
        component.obtainEvent(EditProfileImageStore.Intent.Dismiss)
    }) {
        val state by component.state.collectAsState()
        val scope = rememberCoroutineScope()
        val imageCropper = rememberImageCropper()
        imageCropper.cropState?.let { CropperDialog(cropState = it) }
        EditProfileImageScreenContent(
            state = state,
            dismiss = { component.obtainEvent(EditProfileImageStore.Intent.Dismiss) },
            onClickImageBox = {
                val presenter = IosPresenter.current
                val limit = 20 * 1024 * 1024
                presenter?.pick(allowPdf = false, maxBytes = limit, avatar = true) { data, name, mime, error ->
                    scope.launch {
                        if (error != null) presenter.showError(error)
                        if (data == null) return@launch
                        try {
                            val image = withContext(Dispatchers.Default) {
                                Image.makeFromEncoded(data.selectedBytes(limit)).toComposeImageBitmap()
                            }
                            val result = imageCropper.crop(bmp = image)
                            if (result is CropResult.Success) {
                                component.updateCroppedImage(
                                    bitmap = result.bitmap,
                                    lastModified = selectedFileTime(),
                                    sourceFileName = name,
                                    sourceContentType = mime,
                                )
                            }
                        } catch (e: CancellationException) {
                            throw e
                        } catch (_: Exception) {
                            presenter.showError("Не удалось обработать изображение")
                        }
                    }
                }
            }
        )
    }
}
