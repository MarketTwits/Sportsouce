package com.markettwits.sportsouce.starts.favorites.presentation.components

import androidx.compose.runtime.mutableIntStateOf

import com.markettwits.core_ui.items.theme.rememberSaucePulse

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.markettwits.core.errors.api.throwable.mapToSauceError
import com.markettwits.core.errors.api.throwable.mapToString
import com.markettwits.core_ui.items.components.bottom_sheet.SauceModalBottomSheet
import com.markettwits.core_ui.items.components.buttons.SauceButton
import com.markettwits.core_ui.items.components.buttons.SauceButtonVariant
import com.markettwits.core_ui.items.components.buttons.SauceClickTarget
import com.markettwits.core_ui.items.components.navigation.sauceVerticalScroll
import com.markettwits.core_ui.items.haptics.rememberSauceHaptics
import com.markettwits.core_ui.items.text.HtmlText
import com.markettwits.core_ui.items.theme.SauceShapes
import com.markettwits.core_ui.items.theme.SauceSpacing
import com.markettwits.core_ui.items.theme.SauceTheme
import com.markettwits.sportsouce.auth.service.api.requiresSignIn
import com.markettwits.sportsouce.starts.common.domain.StartsListItem
import com.markettwits.sportsouce.starts.common.presentation.LocalOpenStartCardDetails
import com.markettwits.sportsouce.starts.common.presentation.StartStatusBadge
import com.markettwits.sportsouce.starts.favorites.domain.StartFavoritesRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

@Composable
fun StartCardDetailsHost(favorites: StartFavoritesRepository, content: @Composable () -> Unit) {
    var selectedStart by remember { mutableStateOf<StartsListItem?>(null) }
    val openDetails = remember { { start: StartsListItem -> selectedStart = start } }
    val scope = rememberCoroutineScope()
    CompositionLocalProvider(LocalOpenStartCardDetails provides openDetails, content = content)

    selectedStart?.let { start ->
        key(start.id) {
            StartCardDetailsSheet(start, favorites, scope) { selectedStart = null }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StartCardDetailsSheet(
    start: StartsListItem,
    favorites: StartFavoritesRepository,
    scope: CoroutineScope,
    onDismiss: () -> Unit,
) {
    val colors = SauceTheme.colors
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    )
    val dismissScope = rememberCoroutineScope()
    var closing by remember { mutableStateOf(false) }
    SauceModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = SauceShapes.sheet,
        containerColor = colors.surface,
        contentColor = colors.textPrimary,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = SauceSpacing.large),
            verticalArrangement = Arrangement.spacedBy(SauceSpacing.medium),
        ) {
            Column(
                modifier = Modifier.weight(1f, fill = false).fillMaxWidth().sauceVerticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(SauceSpacing.medium),
            ) {
                Text(
                    text = start.name,
                    modifier = Modifier.semantics { heading() },
                    style = MaterialTheme.typography.titleLarge,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(SauceSpacing.small),
                    verticalArrangement = Arrangement.spacedBy(SauceSpacing.extraSmall),
                ) {
                    if (start.displayDate.isNotBlank()) {
                        Text(
                            text = start.displayDate,
                            modifier = Modifier.align(Alignment.CenterVertically),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary,
                        )
                    }
                    StartStatusBadge(statusCode = start.statusCode.id)
                }
                FavoriteAction(start, favorites, scope)
                StartMetadata(start)
            }
            SauceButton(
                title = "Закрыть",
                onClick = {
                    if (!closing) {
                        closing = true
                        dismissScope.launch {
                            try {
                                sheetState.hide()
                                if (!sheetState.isVisible) onDismiss()
                            } finally {
                                closing = false
                            }
                        }
                    }
                },
                modifier = Modifier.padding(bottom = SauceSpacing.large),
                variant = SauceButtonVariant.Outlined,
            )
        }
    }
}

@Composable
private fun FavoriteAction(start: StartsListItem, favorites: StartFavoritesRepository, scope: CoroutineScope) {
    var additions by remember(start.id) { mutableIntStateOf(0) }
    val pulse = rememberSaucePulse(additions)
    var state by remember(favorites) { mutableStateOf<FavoriteState>(FavoriteState.Checking) }
    val haptics = rememberSauceHaptics()
    val colors = SauceTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(SauceSpacing.extraSmall)) {
        when (val current = state) {
            FavoriteState.Checking -> {
                LaunchedEffect(favorites, start.id) {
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
                        scope.launch {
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
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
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
    title: String = if (isFavorite) "Убрать из избранного" else "Добавить в избранное",
    loading: Boolean = false,
    pulse: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    val colors = SauceTheme.colors
    SauceClickTarget(
        modifier = Modifier.fillMaxWidth().background(colors.surfaceSubtle, SauceShapes.field)
            .semantics { if (loading) stateDescription = "Загрузка" },
        enabled = onClick != null,
        onClick = { onClick?.invoke() },
    ) {
        Row(
            modifier = Modifier.padding(horizontal = SauceSpacing.medium, vertical = SauceSpacing.small),
            horizontalArrangement = Arrangement.spacedBy(SauceSpacing.medium),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (loading) {
                CircularProgressIndicator(Modifier.size(24.dp), color = colors.action, strokeWidth = 2.dp)
            } else {
                Icon(
                    modifier = pulse,
                    imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = null,
                    tint = if (isFavorite) colors.danger.content else colors.textSecondary,
                )
            }
            Text(title, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
        }
    }
}

@Composable
private fun FavoriteError(message: String) {
    Text(
        text = message,
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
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
