package com.markettwits.sportsouce.profile.registrations.presentation.management

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.EventNote
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.markettwits.core_ui.items.components.buttons.SauceButton
import com.markettwits.core_ui.items.components.buttons.SauceButtonVariant
import com.markettwits.core_ui.items.components.list.SauceListStateCard
import com.markettwits.core_ui.items.components.list.SauceStateAction
import com.markettwits.core_ui.items.components.menu.SauceActionMenu
import com.markettwits.core_ui.items.components.menu.SauceActionMenuItem
import com.markettwits.core_ui.items.components.navigation.SauceLazyVerticalGrid
import com.markettwits.core_ui.items.components.progress.SauceListPlaceholder
import com.markettwits.core_ui.items.components.progress.SauceSkeletonGroup
import com.markettwits.core_ui.items.components.progress.SauceSkeletonVariant
import com.markettwits.core_ui.items.theme.SauceShapes
import com.markettwits.core_ui.items.theme.SauceSpacing
import com.markettwits.core_ui.items.theme.SauceTheme
import com.markettwits.sportsouce.profile.cloud.model.registrations.ExternalRegistration
import com.markettwits.sportsouce.profile.registrations.presentation.management.RegistrationManagementComponent.Intent
import com.markettwits.sportsouce.profile.registrations.presentation.management.RegistrationManagementComponent.Sheet
import com.markettwits.sportsouce.profile.registrations.presentation.management.RegistrationManagementComponent.State
import kotlinx.coroutines.flow.first

@Composable
internal fun ExternalRegistrationList(
    state: State,
    gridState: LazyGridState,
    topContentPadding: Dp = 0.dp,
    onIntent: (Intent) -> Unit,
) {
    val entries = state.external.orEmpty()
    val add = { onIntent(Intent.Open(Sheet.External())) }
    if (state.externalHasMore && !state.externalLoading && state.externalError == null && entries.isNotEmpty()) {
        val nearEnd = entries.takeLast(2).map { it.id }
        val dispatch by rememberUpdatedState(onIntent)
        LaunchedEffect(gridState, nearEnd, state.externalNextOffset) {
            snapshotFlow { gridState.layoutInfo.visibleItemsInfo.any { it.key in nearEnd } }.first { it }
            dispatch(Intent.ExternalList(more = true))
        }
    }
    SauceLazyVerticalGrid(
        columns = GridCells.Adaptive(320.dp * LocalDensity.current.fontScale),
        state = gridState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = SauceSpacing.large,
            top = topContentPadding + SauceSpacing.medium,
            end = SauceSpacing.large,
            bottom = SauceSpacing.medium,
        ),
        verticalArrangement = Arrangement.spacedBy(SauceSpacing.medium),
        horizontalArrangement = Arrangement.spacedBy(SauceSpacing.medium),
    ) {
        item(key = "external-header", span = { GridItemSpan(maxLineSpan) }) {
            when {
                state.external?.isEmpty() == true && state.externalError == null -> SauceListStateCard(
                    title = "Внешних регистраций пока нет",
                    description = "Добавьте старт, на который зарегистрировались на другом сайте.",
                    icon = Icons.AutoMirrored.Outlined.EventNote,
                    primaryAction = SauceStateAction(
                        label = "Добавить регистрацию",
                        onClick = add,
                        variant = SauceButtonVariant.Primary,
                    ),
                    compact = true,
                )
                else -> SauceButton("Добавить регистрацию",
                    variant = SauceButtonVariant.Soft, onClick = add)
            }
        }
        if (state.externalLoading && state.external == null) item(key = "external-loading", span = { GridItemSpan(maxLineSpan) }) {
            SauceSkeletonGroup(
                modifier = Modifier.fillMaxWidth(),
                contentDescription = "Загрузка внешних регистраций",
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(SauceSpacing.medium)) {
                    repeat(3) {
                        SauceListPlaceholder(
                            variant = SauceSkeletonVariant.HorizontalItem,
                            showSecondaryLine = true,
                        )
                    }
                }
            }
        }
        if (state.externalError != null && !state.externalRetryMore) item(key = "external-error", span = { GridItemSpan(maxLineSpan) }) {
            ExternalRegistrationListError(state.externalError) { onIntent(Intent.ExternalList()) }
        }
        items(entries, key = { it.id }) { entry ->
            ExternalRegistrationCard(entry, onIntent)
        }
        if (state.externalRetryMore) {
            when {
                state.externalError != null -> item(key = "external-page-error", span = { GridItemSpan(maxLineSpan) }) {
                    ExternalRegistrationListError(state.externalError) { onIntent(Intent.ExternalList(more = true)) }
                }
                state.externalLoading -> item(key = "external-page-loading", span = { GridItemSpan(maxLineSpan) }) {
                    SauceSkeletonGroup(
                        modifier = Modifier.fillMaxWidth().padding(vertical = SauceSpacing.small),
                        contentDescription = "Загрузка следующих регистраций",
                    ) {
                        SauceListPlaceholder(variant = SauceSkeletonVariant.HorizontalItem)
                    }
                }
            }
        }
    }
}

@Composable
private fun ExternalRegistrationListError(message: String, retry: () -> Unit) {
    val colors = SauceTheme.colors
    SauceListStateCard(
        title = "Не удалось загрузить регистрации",
        description = message,
        icon = Icons.Outlined.ErrorOutline,
        iconTint = colors.textMuted,
        iconContainerColor = colors.surfaceSubtle,
        primaryAction = SauceStateAction(
            label = "Повторить",
            onClick = retry,
            variant = SauceButtonVariant.Outlined,
        ),
        compact = true,
    )
}

@Composable
private fun ExternalRegistrationCard(entry: ExternalRegistration, accept: (Intent) -> Unit) {
    val colors = SauceTheme.colors
    val link = externalRegistrationUrl(entry.url)
    var showActions by remember { mutableStateOf(false) }
    Surface(Modifier.fillMaxWidth(), color = colors.surface, shape = SauceShapes.card) {
        Column {
            entry.poster?.url?.let { url ->
                AsyncImage(url, null, Modifier.fillMaxWidth().aspectRatio(16f / 9f)
                    .background(colors.surfaceSubtle), contentScale = ContentScale.Crop)
            }
            Column(Modifier.padding(SauceSpacing.large), verticalArrangement = Arrangement.spacedBy(SauceSpacing.small)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(entry.startName, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    Box {
                        IconButton(onClick = { showActions = true }) {
                            Icon(Icons.Default.MoreVert, "Действия с регистрацией", tint = colors.textSecondary)
                        }
                        SauceActionMenu(
                            expanded = showActions,
                            onDismissRequest = { showActions = false },
                            items = listOf(
                                SauceActionMenuItem(
                                    title = "Редактировать",
                                    onClick = { accept(Intent.Open(Sheet.External(entry))) },
                                    icon = Icons.Default.Edit,
                                ),
                                SauceActionMenuItem(
                                    title = "Удалить",
                                    onClick = { accept(Intent.Open(Sheet.Delete(entry))) },
                                    icon = Icons.Default.DeleteOutline,
                                    destructive = true,
                                ),
                            ),
                        )
                    }
                }
                SheetText("${entry.distanceName} · ${displayRegistrationDate(entry.startDate.take(10))}")
                listOfNotNull(entry.ageGroup, entry.team).filter(String::isNotBlank).takeIf { it.isNotEmpty() }
                    ?.let { SheetText(it.joinToString(" · ")) }
                if (link != null) {
                    SauceButton("Открыть страницу старта", variant = SauceButtonVariant.Outlined,
                        onClick = { accept(Intent.OpenUrl(link)) })
                }
            }
        }
    }
}
