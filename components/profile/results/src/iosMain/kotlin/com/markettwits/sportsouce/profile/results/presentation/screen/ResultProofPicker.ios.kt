package com.markettwits.sportsouce.profile.results.presentation.screen

import androidx.compose.runtime.*
import com.markettwits.sportsouce.profile.results.domain.*
import kotlinx.coroutines.*
import com.markettwits.IosPresenter
import com.markettwits.selectedBytes
import com.markettwits.selectedFileTime

@Composable
internal actual fun rememberResultProofPicker(imagesOnly: Boolean, onResult: (ResultProofFile?, String?) -> Unit): () -> Unit {
    val callback by rememberUpdatedState(onResult)
    val scope = rememberCoroutineScope()
    return {
        IosPresenter.current?.pick(!imagesOnly, MAX_PROOF_BYTES, false) { data, name, mime, error ->
            scope.launch {
                if (error != null) callback(null, error)
                if (data == null) return@launch
                val proof = withContext(Dispatchers.Default) {
                    ResultProofFile(name, mime, data.selectedBytes(MAX_PROOF_BYTES), selectedFileTime())
                }
                callback(proof, proof.validationError())
            }
        }
    }
}
