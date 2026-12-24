package com.markettwits.core_ui.items.image

import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.compose.AsyncImage
import coil3.compose.AsyncImagePainter.State
import coil3.compose.LocalPlatformContext
import coil3.compose.SubcomposeAsyncImage
import coil3.compose.SubcomposeAsyncImageContent
import coil3.compose.SubcomposeAsyncImageScope

/** Keep Coil's normal measurement, clipping and crossfade. Recreate only a failed painter. */
@Composable
fun SauceAsyncImage(
    model: Any?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Fit,
    alignment: Alignment = Alignment.Center,
    placeholder: Painter? = null,
    error: Painter? = null,
    onSuccess: ((State.Success) -> Unit)? = null,
    onError: ((State.Error) -> Unit)? = null,
    filterQuality: FilterQuality = FilterQuality.Low,
    imageLoader: ImageLoader = SingletonImageLoader.get(LocalPlatformContext.current),
) {
    val recovery = rememberImageRecovery(model)
    val probe = rememberFrameProbe(model)
    val watched = recovery?.watch(modifier) ?: modifier
    val frame = probe?.track(watched) ?: watched
    var retained by remember(model) { mutableStateOf<Painter?>(null) }
    key(recovery?.attempt) {
        AsyncImage(
            model = probe?.model(model) ?: model, contentDescription = contentDescription, imageLoader = imageLoader,
            modifier = frame, contentScale = contentScale, alignment = alignment, filterQuality = filterQuality,
            transform = { state ->
                when (state) {
                    is State.Loading -> state.copy(painter = retained ?: placeholder ?: state.painter)
                    is State.Error -> state.copy(painter = retained ?: placeholder ?: state.painter ?: error)
                    else -> state
                }
            },
            onState = { state ->
                when (state) {
                    is State.Success -> {
                        probe?.finalReady = true
                        recovery?.success()
                        retained = null
                        onSuccess?.invoke(state)
                    }
                    is State.Error -> {
                        recovery?.failed(state.result.throwable)
                        retained = state.painter
                        onError?.invoke(state)
                    }
                    is State.Loading -> probe?.previewReady = state.painter != null && state.painter !== error
                    else -> Unit
                }
            },
        )
    }
}

@Composable
fun SauceSubcomposeAsyncImage(
    model: Any?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Fit,
    alignment: Alignment = Alignment.Center,
    filterQuality: FilterQuality = FilterQuality.Low,
    onSuccess: ((State.Success) -> Unit)? = null,
    onError: ((State.Error) -> Unit)? = null,
    loading: @Composable (SubcomposeAsyncImageScope.(State.Loading) -> Unit)? = null,
    success: @Composable (SubcomposeAsyncImageScope.(State.Success) -> Unit)? = null,
    error: @Composable (SubcomposeAsyncImageScope.(State.Error) -> Unit)? = null,
) {
    val recovery = rememberImageRecovery(model)
    val probe = rememberFrameProbe(model)
    val watched = recovery?.watch(modifier) ?: modifier
    val frame = probe?.track(watched) ?: watched
    var retained by remember(model) { mutableStateOf<Painter?>(null) }
    key(recovery?.attempt) {
        SubcomposeAsyncImage(
            model = probe?.model(model) ?: model, contentDescription = contentDescription, modifier = frame, alignment = alignment,
            contentScale = contentScale, filterQuality = filterQuality,
            onSuccess = {
                probe?.finalReady = true
                recovery?.success()
                retained = null
                onSuccess?.invoke(it)
            },
            onError = {
                recovery?.failed(it.result.throwable)
                retained = it.painter ?: retained
                onError?.invoke(it)
            },
            loading = {
                val preview = retained ?: it.painter
                if (preview != null) {
                    probe?.previewReady = true
                    SubcomposeAsyncImageContent(painter = preview)
                } else if (loading != null) loading(it) else SubcomposeAsyncImageContent()
            },
            success = success,
            error = {
                val preview = retained ?: it.painter
                if (preview != null) {
                    probe?.previewReady = true
                    SubcomposeAsyncImageContent(painter = preview)
                } else if (error != null) error(it) else SubcomposeAsyncImageContent()
            },
        )
    }
}
