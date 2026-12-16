package com.markettwits.sportsouce.starts.favorites.presentation.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.input.key.*
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import com.markettwits.core.errors.api.throwable.mapToSauceError
import com.markettwits.core.errors.api.throwable.mapToString
import com.markettwits.core_ui.items.components.bottom_sheet.SauceModalBottomSheet
import com.markettwits.core_ui.items.components.buttons.SauceButton
import com.markettwits.core_ui.items.components.buttons.SauceButtonVariant
import com.markettwits.core_ui.items.components.buttons.SauceClickTarget
import com.markettwits.core_ui.items.components.navigation.sauceVerticalScroll
import com.markettwits.core_ui.items.components.topbar.LocalSauceTopBar
import com.markettwits.core_ui.items.components.topbar.SauceTopBarBackdrop
import com.markettwits.core_ui.items.components.topbar.rememberSauceTopBarState
import com.markettwits.core_ui.items.components.topbar.sauceLiquidGlassSurface
import com.markettwits.core_ui.items.haptics.rememberSauceHaptics
import com.markettwits.core_ui.items.image.CoverBackdrop
import com.markettwits.core_ui.items.image.SauceCoverImage
import com.markettwits.core_ui.items.text.HtmlText
import com.markettwits.core_ui.items.theme.LocalSauceEffects
import com.markettwits.core_ui.items.theme.SauceEffects
import com.markettwits.core_ui.items.theme.SauceMotion
import com.markettwits.core_ui.items.theme.SauceShapes
import com.markettwits.core_ui.items.theme.SauceSizes
import com.markettwits.core_ui.items.theme.SauceSpacing
import com.markettwits.core_ui.items.theme.SauceTheme
import com.markettwits.intent.composable.rememberIntentActionByPlatform
import com.markettwits.sportsouce.auth.service.api.requiresSignIn
import com.markettwits.sportsouce.starts.common.domain.StartsListItem
import com.markettwits.sportsouce.starts.common.domain.startWebsiteUrl
import com.markettwits.sportsouce.starts.common.presentation.LocalOpenStartCardDetails
import com.markettwits.sportsouce.starts.common.presentation.StartCardPreview
import com.markettwits.sportsouce.starts.common.presentation.StartDateBadge
import com.markettwits.sportsouce.starts.common.presentation.StartStatusBadge
import com.markettwits.sportsouce.starts.common.presentation.rememberFavoriteFeedback
import com.markettwits.sportsouce.starts.favorites.domain.StartFavoritesRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

@Composable
fun StartCardDetailsHost(
    favorites: StartFavoritesRepository,
    onShare: (String) -> Unit = rememberIntentActionByPlatform()::sharePlainText,
    content: @Composable () -> Unit,
) {
    var selected by remember { mutableStateOf<StartCardPreview?>(null) }
    val openDetails = remember {
        { preview: StartCardPreview -> if (selected == null && preview.isAttached()) selected = preview }
    }
    val scope = rememberCoroutineScope()
    val writes = remember(favorites) { mutableMapOf<Int, Job>() }
    CompositionLocalProvider(LocalOpenStartCardDetails provides openDetails, content = content)

    val preview = selected ?: return
    if (!preview.isAttached()) {
        SideEffect { selected = null }
        return
    }
    StartCardDetailsSheet(preview, favorites, scope, writes, onShare) { navigate ->
        if (selected === preview) {
            selected = null
            scope.launch {
                // Remove the modal before restoring focus or capturing the visible card.
                withFrameNanos { }
                if (selected == null && preview.isAttached()) {
                    if (navigate) preview.open() else preview.restoreFocus()
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StartCardDetailsSheet(
    preview: StartCardPreview,
    favorites: StartFavoritesRepository,
    scope: CoroutineScope,
    writes: MutableMap<Int, Job>,
    onShare: (String) -> Unit,
    onDismiss: (navigate: Boolean) -> Unit,
) {
    val colors = SauceTheme.colors
    val start = preview.start
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    )
    val dismissScope = rememberCoroutineScope()
    var closing by remember { mutableStateOf(false) }
    fun close(navigate: Boolean = false) {
        if (closing) return
        closing = true
        dismissScope.launch {
            try {
                sheetState.hide()
                if (!sheetState.isVisible) onDismiss(navigate)
            } finally {
                closing = false
            }
        }
    }
    SauceModalBottomSheet(
        onDismissRequest = { onDismiss(false) },
        sheetState = sheetState,
        shape = SauceShapes.sheet,
        containerColor = colors.surface,
        contentColor = colors.textPrimary,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = SauceSpacing.large).onPreviewKeyEvent {
                if (it.key != Key.Escape) false else {
                    if (it.type == KeyEventType.KeyDown) close()
                    true
                }
            },
            verticalArrangement = Arrangement.spacedBy(SauceSpacing.medium),
        ) {
            Column(
                modifier = Modifier.weight(1f, fill = false).fillMaxWidth().sauceVerticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(SauceSpacing.medium),
            ) {
                StartPreviewPanel(start, preview.poster) {
                    FavoriteAction(start, favorites, scope, writes)
                    HorizontalDivider(
                        modifier = Modifier.padding(start = SauceSpacing.medium * 2 + SauceSizes.icon, end = SauceSpacing.medium),
                        color = colors.border,
                    )
                    PreviewAction(title = "Поделиться", onClick = {
                        onShare(startWebsiteUrl(start.id, start.slug))
                    }) {
                        Icon(Icons.Rounded.Share, contentDescription = null, tint = colors.textSecondary)
                    }
                }
                StartMetadata(start)
            }
            val footer = Modifier.fillMaxWidth().padding(bottom = SauceSpacing.medium)
            if (LocalDensity.current.fontScale >= 1.3f) {
                Column(footer, verticalArrangement = Arrangement.spacedBy(SauceSpacing.extraSmall)) {
                    SauceButton("Открыть старт", { close(true) })
                    SauceButton("Закрыть", { close() }, variant = SauceButtonVariant.Text)
                }
            } else {
                Row(footer, horizontalArrangement = Arrangement.spacedBy(SauceSpacing.small)) {
                    SauceButton("Закрыть", { close() }, Modifier.weight(1f), variant = SauceButtonVariant.Outlined)
                    SauceButton("Открыть старт", { close(true) }, Modifier.weight(1.5f))
                }
            }
        }
    }
}

/** The sheet owns dragging, dismissal and focus. Reveal the preview without moving its anchors. */
@Composable
private fun StartPreviewPanel(start: StartsListItem, poster: Painter?, actions: @Composable () -> Unit) {
    val colors = SauceTheme.colors
    val minimal = LocalSauceEffects.current == SauceEffects.Minimal
    val reveal = remember { Animatable(if (minimal) 1f else 0f) }
    LaunchedEffect(minimal) {
        if (minimal) reveal.snapTo(1f)
        else reveal.animateTo(1f, tween(SauceMotion.progressMillis, easing = SauceMotion.feedbackEasing))
    }
    CoverBackdrop(start.image) { tint, onColor ->
        Column(
            modifier = Modifier.fillMaxWidth()
                .graphicsLayer {
                    transformOrigin = TransformOrigin(.2f, 0f)
                    scaleX = .94f + .06f * reveal.value
                    scaleY = scaleX
                }
                .clip(SauceShapes.card)
                .drawWithCache {
                    val wash = Brush.horizontalGradient(listOf(tint.value, colors.surfaceSubtle))
                    onDrawBehind { drawRect(wash) }
                }
                .padding(SauceSpacing.medium),
            verticalArrangement = Arrangement.spacedBy(SauceSpacing.medium),
        ) {
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                val wide = maxWidth >= SauceSizes.touchTarget * 6 && LocalDensity.current.fontScale < 1.3f
                val frame = Modifier.width(SauceSizes.touchTarget * 2).aspectRatio(.8f).clip(SauceShapes.field)
                val image: @Composable (Modifier) -> Unit = { modifier ->
                    SauceCoverImage(
                        start.image, modifier, preview = poster,
                        onCoverColor = if (!minimal && colors.imageBackdropTintEnabled) onColor else null,
                    )
                }
                if (wide) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(SauceSpacing.medium),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        image(frame)
                        StartPreviewTitle(start)
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(SauceSpacing.medium)) {
                        if (start.image.isNotBlank()) image(frame.align(Alignment.CenterHorizontally))
                        StartPreviewTitle(start)
                    }
                }
            }
            PreviewMenu(tint, Modifier.graphicsLayer {
                val progress = ((reveal.value - .3f) / .7f).coerceIn(0f, 1f)
                translationY = -SauceSpacing.medium.toPx() * (1f - progress)
                alpha = progress
            }, actions)
        }
    }
}

/** Only the two action rows share a glass layer. Never capture the scrolling sheet or the list below. */
@Composable
private fun PreviewMenu(tint: State<Color>, modifier: Modifier, actions: @Composable () -> Unit) {
    val colors = SauceTheme.colors
    val glass = rememberSauceTopBarState(floating = true, containerColor = colors.surface)
    CompositionLocalProvider(LocalSauceTopBar provides glass) {
        Box(modifier.fillMaxWidth()) {
            if (LocalSauceEffects.current != SauceEffects.Minimal) {
                SauceTopBarBackdrop(Modifier.matchParentSize().clip(SauceShapes.field)) {
                    Spacer(Modifier.matchParentSize().drawWithCache {
                        val backdrop = Brush.horizontalGradient(listOf(tint.value, colors.actionSoft, colors.surface))
                        onDrawBehind { drawRect(backdrop) }
                    })
                }
            }
            Column(
                Modifier.fillMaxWidth().sauceLiquidGlassSurface(
                    shape = SauceShapes.field, shadowElevation = SauceSpacing.extraSmall, showSpecularHighlight = false,
                ),
            ) { actions() }
        }
    }
}

@Composable
private fun StartPreviewTitle(start: StartsListItem) {
    Column(verticalArrangement = Arrangement.spacedBy(SauceSpacing.small)) {
        Text(start.name, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium)
        StartDateBadge(start.displayDate)
        StartStatusBadge(statusCode = start.statusCode.id)
    }
}

@Composable
private fun FavoriteAction(
    start: StartsListItem,
    favorites: StartFavoritesRepository,
    scope: CoroutineScope,
    writes: MutableMap<Int, Job>,
) {
    var additions by remember(start.id) { mutableIntStateOf(0) }
    val pulse = rememberFavoriteFeedback(additions)
    var state by remember(favorites) { mutableStateOf<FavoriteState>(FavoriteState.Checking) }
    val haptics = rememberSauceHaptics()
    val colors = SauceTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(SauceSpacing.extraSmall)) {
        when (val current = state) {
            FavoriteState.Checking -> {
                LaunchedEffect(favorites, start.id) {
                    writes[start.id]?.join()
                    state = favorites.isStartInFavorite(start.id).fold(
                        onSuccess = { FavoriteState.Ready(it) },
                        onFailure = { it.toFavoriteFailure() },
                    )
                }
                FavoriteRow(title = "Проверяем избранное…", loading = true)
            }
            is FavoriteState.Ready -> {
                FavoriteRow(isFavorite = current.isFavorite, pulse = pulse, onClick = {
                    if (state === current) {
                        val wasFavorite = current.isFavorite
                        state = FavoriteState.Saving(wasFavorite)
                        val job = scope.launch {
                            state = try {
                                if (wasFavorite) {
                                    favorites.remove(start)
                                } else {
                                    favorites.add(start)
                                    additions++
                                    haptics.confirm()
                                }
                                FavoriteState.Ready(!wasFavorite)
                            } catch (error: Exception) {
                                error.toFavoriteFailure(wasFavorite)
                            }
                        }
                        writes[start.id] = job
                        job.invokeOnCompletion { writes.remove(start.id) }
                    }
                })
                current.saveError?.let { FavoriteError(it) }
            }
            is FavoriteState.Saving -> {
                FavoriteRow(isFavorite = current.isFavorite, loading = true)
            }
            FavoriteState.SignInRequired -> {
                Text(
                    text = "Войдите в аккаунт, чтобы сохранять старты в избранное.",
                    modifier = Modifier.padding(SauceSpacing.medium).semantics { liveRegion = LiveRegionMode.Polite },
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                )
            }
            is FavoriteState.ReadFailed -> {
                FavoriteError(current.message)
                SauceButton(
                    title = "Повторить",
                    onClick = {
                        if (state === current) {
                            state = FavoriteState.Checking
                        }
                    },
                    variant = SauceButtonVariant.Text,
                    fillWidth = false,
                )
            }
        }
    }
}

@Composable
private fun FavoriteRow(
    isFavorite: Boolean = false,
    title: String = if (isFavorite) "Убрать из избранного" else "В избранное",
    loading: Boolean = false,
    pulse: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    val colors = SauceTheme.colors
    PreviewAction(
        title, onClick,
        Modifier.semantics {
            stateDescription = when {
                loading -> "Загрузка"
                isFavorite -> "В избранном"
                else -> "Не в избранном"
            }
        },
    ) {
        if (loading) {
            CircularProgressIndicator(
                Modifier.size(SauceSizes.icon),
                color = colors.action,
                strokeWidth = SauceSpacing.extraSmall / 2,
            )
        } else {
            Icon(
                modifier = pulse,
                imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                contentDescription = null,
                tint = if (isFavorite) colors.danger.content else colors.textSecondary,
            )
        }
    }
}

@Composable
private fun PreviewAction(
    title: String,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    icon: @Composable () -> Unit,
) {
    val colors = SauceTheme.colors
    SauceClickTarget(
        modifier = modifier.fillMaxWidth(),
        enabled = onClick != null,
        onClick = { onClick?.invoke() },
    ) {
        Row(
            modifier = Modifier.padding(horizontal = SauceSpacing.medium, vertical = SauceSpacing.small),
            horizontalArrangement = Arrangement.spacedBy(SauceSpacing.medium),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            icon()
            Text(title, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
        }
    }
}

@Composable
private fun FavoriteError(message: String) {
    Text(
        text = message,
        modifier = Modifier.padding(SauceSpacing.medium).semantics { liveRegion = LiveRegionMode.Polite },
        style = MaterialTheme.typography.bodySmall,
        color = SauceTheme.colors.danger.content,
    )
}

private sealed interface FavoriteState {
    data object Checking : FavoriteState
    data object SignInRequired : FavoriteState
    data class ReadFailed(val message: String) : FavoriteState
    data class Ready(val isFavorite: Boolean, val saveError: String? = null) : FavoriteState
    data class Saving(val isFavorite: Boolean) : FavoriteState
}

private fun Throwable.toFavoriteFailure(previous: Boolean? = null): FavoriteState {
    if (this is CancellationException) throw this
    if (requiresSignIn()) return FavoriteState.SignInRequired
    val message = mapToSauceError().mapToString()
    return if (previous == null) FavoriteState.ReadFailed(message) else FavoriteState.Ready(previous, message)
}

@Composable
private fun StartMetadata(start: StartsListItem) {
    val sports = start.kindOfSports.map { it.name }.filter(String::isNotBlank).distinct().joinToString(", ")
    val organizers = start.organizers.sortedByDescending { it.isMain }
        .map { it.name }.filter(String::isNotBlank).distinct().joinToString(", ")
    val places = start.slots?.let { slots ->
        when {
            slots.isUnlimited -> "Количество мест не ограничено"
            slots.totalSlots.isNotBlank() -> "${slots.openSlots} из ${slots.totalSlots}"
            else -> slots.openSlots
        }
    }.orEmpty()
    val shortDescription = start.shortDescription.orEmpty()
    if (listOf(start.place, sports, start.distance, organizers, places, shortDescription).all(String::isBlank)) return

    HorizontalDivider(color = SauceTheme.colors.border)
    StartMetadataText("Место проведения", start.place)
    StartMetadataText("Виды спорта", sports)
    StartMetadataHtml("Условия участия", start.distance)
    StartMetadataText("Организаторы", organizers)
    StartMetadataText("Свободные места", places)
    StartMetadataHtml("Описание", shortDescription)
}

@Composable
private fun StartMetadataText(label: String, value: String) {
    if (value.isBlank()) return
    StartMetadataField(label) {
        Text(value, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun StartMetadataHtml(label: String, value: String) {
    if (value.isBlank()) return
    StartMetadataField(label) {
        HtmlText(text = value, style = MaterialTheme.typography.bodyMedium, showImages = false)
    }
}

@Composable
private fun StartMetadataField(label: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(SauceSpacing.extraSmall)) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = SauceTheme.colors.textSecondary)
        content()
    }
}
