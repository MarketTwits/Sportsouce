package com.markettwits.sportsouce.profile.results.presentation.screen

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.request.crossfade
import com.markettwits.capturable.*
import com.markettwits.core_ui.items.components.bottom_sheet.DefaultModalBottomSheet
import com.markettwits.core_ui.items.components.buttons.*
import com.markettwits.core_ui.items.components.navigation.sauceVerticalScroll
import com.markettwits.core_ui.items.components.selection.SauceSegmentedTabs
import com.markettwits.core_ui.items.image.imageRequestCrossfade
import com.markettwits.core_ui.items.theme.*
import com.markettwits.intent.composable.rememberIntentActionByPlatform
import com.markettwits.sportsouce.profile.results.domain.ResultPoster
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class Export { Save, Share }

@Composable
fun ResultPosterSheet(result: ResultPoster, close: () -> Unit) {
    DefaultModalBottomSheet(title = "Карточка результата", onDismissRequest = close) {
        ResultPosterEditor(result)
    }
}

@Composable
private fun ResultPosterEditor(result: ResultPoster) {
    val controller = rememberCaptureController()
    val intent = rememberIntentActionByPlatform()
    val scope = rememberCoroutineScope()
    var style by remember { mutableIntStateOf(0) }
    var story by remember { mutableStateOf(false) }
    var photo by remember { mutableStateOf<ByteArray?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var action by remember { mutableStateOf<Export?>(null) }
    val image = if (style == 2) photo ?: result.cover.takeIf { it.isNotBlank() } else null
    var ready by remember(image) { mutableStateOf(image == null) }
    val pick = rememberResultProofPicker(imagesOnly = true) { file, problem ->
        when {
            problem != null -> error = problem
            file != null && file.mimeType.startsWith("image/") -> {
                error = null
                photo = file.bytes
                style = 2
            }
            else -> error = "Выберите фотографию"
        }
    }
    fun failed() {
        action = null
        error = "Не удалось подготовить карточку. Попробуйте ещё раз."
    }
    fun export(request: Export) {
        if (!ready || action != null) return
        error = null
        action = request
        controller.capture()
    }
    val colors = SauceTheme.colors
    Column(Modifier.fillMaxWidth().sauceVerticalScroll(rememberScrollState()).padding(SauceSpacing.large),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(SauceSpacing.medium)) {
        SauceSegmentedTabs(listOf("Графика", "Классика", "Фото"), style, { choice ->
            error = null
            if (choice == 2 && result.cover.isBlank() && photo == null) pick() else style = choice
        }, enabled = action == null)
        PosterFrame(story, Modifier.widthIn(max = if (story) 265.dp else 380.dp).fillMaxWidth()
            .clip(SauceShapes.card).border(1.dp, colors.border, SauceShapes.card)) {
            Capturable(captureController = controller, onFailure = { failed() }, onCaptured = { bitmap ->
                val request = action
                if (request != null) scope.launch {
                    try {
                        val bytes = withContext(Dispatchers.Default) { bitmap.toByteArray(CompressionFormat.PNG, QualityFormat.MAX.value) }
                        check(bytes.isNotEmpty())
                        val file = if (story) "sportsauce-result-story" else "sportsauce-result"
                        if (request == Export.Save) intent.saveImage(bytes, file) else intent.shareImage(bytes, file)
                        action = null
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (_: Exception) { failed() }
                }
            }) {
                ResultPosterArt(result, style, story, image) { success ->
                    ready = success
                    if (!success) error = "Не удалось открыть фото. Выберите другое изображение."
                }
            }
        }
        if (style == 2) SauceButton("Выбрать своё фото", pick, variant = SauceButtonVariant.Text, enabled = action == null)
        SauceSegmentedTabs(listOf("Квадрат", "История 9:16"), if (story) 1 else 0, { story = it == 1 }, enabled = action == null)
        if (error != null) Text(error.orEmpty(), color = colors.danger.content, style = MaterialTheme.typography.bodyMedium)
        val enabled = ready && action == null
        SauceButton("Поделиться", { export(Export.Share) }, enabled = enabled, loading = action == Export.Share)
        SauceButton("Скачать PNG", { export(Export.Save) }, variant = SauceButtonVariant.Outlined,
            enabled = enabled, loading = action == Export.Save)
    }
}

/** Measure artwork at the final PNG resolution. Only the preview is scaled to the viewport. */
@Composable
internal fun PosterFrame(story: Boolean, modifier: Modifier, content: @Composable () -> Unit) {
    val height = if (story) 1920 else 1080
    Layout(modifier = modifier, content = {
        CompositionLocalProvider(LocalDensity provides Density(3f, 1f)) { Box(Modifier.fillMaxSize()) { content() } }
    }) { children, constraints ->
        val art = children.single().measure(Constraints.fixed(1080, height))
        val scale = constraints.maxWidth / 1080f
        layout(constraints.maxWidth, (height * scale).toInt()) {
            art.placeWithLayer(0, 0) {
                transformOrigin = TransformOrigin(0f, 0f)
                scaleX = scale
                scaleY = scale
            }
        }
    }
}

@Composable
internal fun ResultPosterArt(
    result: ResultPoster, style: Int, story: Boolean, image: Any? = null, onImage: (Boolean) -> Unit = {},
) {
    val palette = SauceTheme.colors
    val type = MaterialTheme.typography
    val classic = style == 1
    val ink = when (style) {
        0 -> palette.onAction
        1 -> palette.textPrimary
        else -> LightSauceColors.surface
    }
    val accent = if (classic) palette.action else ink
    val base = if (classic) palette.surface else palette.action
    Box(Modifier.fillMaxSize().background(base)) {
        if (image != null) {
            val request = imageRequestCrossfade(image, sampleColors = true)
            AsyncImage(model = remember(request) { request.newBuilder().crossfade(false).build() },
                contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop,
                onSuccess = { onImage(true) }, onError = { onImage(false) })
            val scrim = palette.material.scrim
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(
                scrim.copy(alpha = .73f), scrim.copy(alpha = if (story) .18f else .45f),
                scrim.copy(alpha = .76f), scrim.copy(alpha = .87f)
            ))))
        } else if (!classic) {
            Canvas(Modifier.fillMaxSize()) {
                val center = Offset(size.width * 1.07f, size.height * .25f)
                repeat(9) { i ->
                    drawCircle(ink.copy(alpha = .14f), size.width * (.14f + i * .041f), center,
                        style = Stroke(size.width * .004f))
                }
            }
        }
        Column(Modifier.fillMaxSize().padding(horizontal = SauceSpacing.extraLarge,
            vertical = if (story) 62.dp else SauceSpacing.extraLarge)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(SauceSpacing.small)) {
                Icon(Icons.Outlined.Flag, null, tint = accent, modifier = Modifier.size(SauceSizes.icon))
                Text("SportSauce", style = type.titleSmall, color = accent)
                Spacer(Modifier.weight(1f))
                Text(result.date, style = type.labelMedium, color = ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.height(if (story) SauceSpacing.section else SauceSpacing.large))
            Text(result.title, style = if (story) type.headlineMedium else type.titleLarge, maxLines = if (story) 4 else 2,
                overflow = TextOverflow.Ellipsis, color = ink)
            if (result.athlete.isNotBlank()) Text(result.athlete, style = type.bodyMedium, color = ink.copy(alpha = .9f),
                maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.weight(1f))
            if (result.isBest) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(SauceSpacing.extraSmall)) {
                Icon(Icons.Outlined.EmojiEvents, null, Modifier.size(SauceSpacing.large), tint = accent)
                Text("Личный рекорд", style = type.labelLarge, color = accent)
            }
            Text(result.distance, style = type.titleMedium, color = ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
            val measurer = rememberTextMeasurer()
            val timing = listOf(type.displayLarge, type.displayMedium, type.displaySmall, type.headlineLarge)
                .map { it.copy(fontFeatureSettings = "tnum") }.firstOrNull {
                    measurer.measure(result.time, it).size.width <= with(LocalDensity.current) { 310.dp.roundToPx() }
                } ?: type.titleLarge
            Text(result.time, style = timing, color = accent, maxLines = 1)
            val metrics = listOfNotNull(result.pace?.let { "Темп / км" to it },
                result.overall?.let { "Место" to it }, result.group?.let { "В группе" to it })
            if (metrics.isNotEmpty()) {
                HorizontalDivider(Modifier.padding(vertical = SauceSpacing.medium), color = ink.copy(alpha = .28f))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    metrics.forEach { (label, value) ->
                        Column {
                            Text(value, style = type.titleSmall.copy(fontFeatureSettings = "tnum"), color = ink)
                            Text(label, style = type.bodySmall, color = ink.copy(alpha = .85f))
                        }
                    }
                }
            }
        }
    }
}
