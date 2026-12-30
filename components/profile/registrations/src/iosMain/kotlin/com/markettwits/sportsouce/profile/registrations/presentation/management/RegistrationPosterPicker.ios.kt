package com.markettwits.sportsouce.profile.registrations.presentation.management

import androidx.compose.runtime.*
import kotlinx.coroutines.*
import com.markettwits.IosPresenter
import com.markettwits.selectedBytes
import com.markettwits.selectedFileTime

@Composable
internal actual fun rememberRegistrationPosterPicker(
    onReading: () -> Unit,
    onPicked: (RegistrationPoster?, String?) -> Unit,
): () -> Unit {
    val reading by rememberUpdatedState(onReading)
    val callback by rememberUpdatedState(onPicked)
    val scope = rememberCoroutineScope()
    return {
        IosPresenter.current?.pick(false, MaxPosterBytes, false) { data, name, _, error ->
            scope.launch {
                if (error != null) callback(null, error)
                if (data == null) return@launch
                reading()
                val poster = try {
                    withContext(Dispatchers.Default) {
                        checkedRegistrationPoster(name, data.selectedBytes(MaxPosterBytes), selectedFileTime())
                    }
                } catch (e: IllegalArgumentException) {
                    callback(null, e.message ?: "Не удалось прочитать файл")
                    return@launch
                }
                callback(poster, null)
            }
        }
    }
}
