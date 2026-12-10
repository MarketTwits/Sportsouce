package com.markettwits.core_ui.items.catalog

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material.icons.outlined.WifiOff
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.markettwits.core_ui.items.components.buttons.SauceButtonVariant
import com.markettwits.core_ui.items.components.cards.OnBackgroundCard
import com.markettwits.core_ui.items.components.checkbox.FilterChipBase
import com.markettwits.core_ui.items.components.filter.SauceFilterSheet
import com.markettwits.core_ui.items.components.filter.SauceFilterSummaryBar
import com.markettwits.core_ui.items.components.list.SauceListStateCard
import com.markettwits.core_ui.items.components.list.SauceStateAction
import com.markettwits.core_ui.items.components.navigation.SauceLazyColumn
import com.markettwits.core_ui.items.components.progress.SauceLinearProgressIndicator
import com.markettwits.core_ui.items.components.progress.SauceListPlaceholder
import com.markettwits.core_ui.items.components.progress.SauceSkeletonGroup
import com.markettwits.core_ui.items.components.progress.SauceSkeletonVariant
import com.markettwits.core_ui.items.components.selection.SauceScrollableTabs
import com.markettwits.core_ui.items.components.selection.SauceSegmentedTabs
import com.markettwits.core_ui.items.components.status.SauceStatusBadge
import com.markettwits.core_ui.items.components.status.SauceStatusTone
import com.markettwits.core_ui.items.components.topbar.SauceScaffold
import com.markettwits.core_ui.items.components.topbar.SauceSearchBar
import com.markettwits.core_ui.items.components.topbar.SauceTopBarFilterButton
import com.markettwits.core_ui.items.theme.SauceTheme
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.LocalHazeBlurStyle
import dev.chrisbanes.haze.glass.GlassAccessibilitySettings
import dev.chrisbanes.haze.glass.LocalGlassAccessibilitySettings

enum class CatalogSearchPhase(val label: String) {
    FirstLoad("Загрузка"),
    Results("Результаты"),
    Refreshing("Обновление"),
    Empty("Пусто"),
    Error("Ошибка"),
}

enum class CatalogCardKind(val label: String) {
    Starts("Старты"),
    Albums("Фотоархив"),
}

private data class CatalogSearchEntry(
    val id: Int,
    val title: String,
    val subtitle: String,
    val meta: String,
    val status: String,
    val tone: SauceStatusTone,
    val tags: Set<String>,
)

private val SampleCatalogEntries = listOf(
    CatalogSearchEntry(
        id = 1,
        title = "Осенний трейл в Заельцовском парке",
        subtitle = "Новосибирск · 25 октября 2026",
        meta = "Бег · 12 км · 420 фото",
        status = "Регистрация открыта",
        tone = SauceStatusTone.Success,
        tags = setOf("Бег", "Трейл", "2026"),
    ),
    CatalogSearchEntry(
        id = 2,
        title = "Лыжный марафон «Сосновый бор»",
        subtitle = "Новосибирск · 14 февраля 2026",
        meta = "Лыжи · 30 км · 680 фото",
        status = "Скоро старт",
        tone = SauceStatusTone.Warning,
        tags = setOf("Лыжи", "2026"),
    ),
    CatalogSearchEntry(
        id = 3,
        title = "Весенний полумарафон",
        subtitle = "Бердск · 18 мая 2025",
        meta = "Бег · 21 км · 510 фото",
        status = "Завершён",
        tone = SauceStatusTone.Neutral,
        tags = setOf("Бег", "2025"),
    ),
)

private val CatalogFilterOptions = listOf("Бег", "Лыжи", "Трейл", "2026", "2025")

/** Standalone catalog view of the search, filter, loading, and empty/error lifecycle. */
@Composable
fun SauceSearchFlowCatalog(
    darkTheme: Boolean = false,
    blurEnabled: Boolean = true,
    initialPhase: CatalogSearchPhase = CatalogSearchPhase.Results,
    initialCardKind: CatalogCardKind = CatalogCardKind.Starts,
    initialSheetOpen: Boolean = false,
) {
    SauceTheme(darkTheme = darkTheme) {
        val colors = SauceTheme.colors
        CompositionLocalProvider(
            LocalGlassAccessibilitySettings provides GlassAccessibilitySettings(
                reduceTransparency = !blurEnabled,
                reducedTransparencyFallbackColor = colors.surface,
            ),
            LocalHazeBlurStyle provides HazeBlurStyle { blurEnabled(blurEnabled) },
        ) {
            Surface(color = colors.background, contentColor = colors.textPrimary) {
                SauceSearchFlowScenario(
                    modifier = Modifier.fillMaxSize(),
                    initialPhase = initialPhase,
                    initialCardKind = initialCardKind,
                    initialSheetOpen = initialSheetOpen,
                )
            }
        }
    }
}

/** Interactive scenario demonstrating search bar, pinned filter summary, skeletons, refresh, empty/error states, and filter sheet. */
@Composable
fun SauceSearchFlowScenario(
    modifier: Modifier = Modifier,
    initialPhase: CatalogSearchPhase = CatalogSearchPhase.Results,
    initialCardKind: CatalogCardKind = CatalogCardKind.Starts,
    initialFilters: Set<String> = setOf("Бег", "2026"),
    initialSheetOpen: Boolean = false,
) {
    val focus = LocalFocusManager.current
    var query by remember { mutableStateOf("") }
    var filters by remember { mutableStateOf(initialFilters) }
    var draftFilters by remember { mutableStateOf(initialFilters) }
    var phase by remember { mutableStateOf(initialPhase) }
    var cardKind by remember { mutableStateOf(initialCardKind) }
    var sheetOpen by remember { mutableStateOf(initialSheetOpen) }
    var selectedItem by remember { mutableStateOf<String?>(null) }

    val filtered = remember(query, filters) {
        val trimmed = query.trim()
        SampleCatalogEntries.filter { entry ->
            val matchesQuery = trimmed.isEmpty() ||
                entry.title.contains(trimmed, ignoreCase = true) ||
                entry.subtitle.contains(trimmed, ignoreCase = true)
            val matchesFilters = filters.isEmpty() || filters.all { it in entry.tags }
            matchesQuery && matchesFilters
        }
    }
    val effectivePhase = when {
        phase == CatalogSearchPhase.FirstLoad -> CatalogSearchPhase.FirstLoad
        phase == CatalogSearchPhase.Error -> CatalogSearchPhase.Error
        phase == CatalogSearchPhase.Empty -> CatalogSearchPhase.Empty
        filtered.isEmpty() -> CatalogSearchPhase.Empty
        else -> phase
    }

    SauceScaffold(
        modifier = modifier,
        topBar = {
            Column(Modifier.fillMaxWidth()) {
                SauceSearchBar(
                    query = query,
                    placeholder = if (cardKind == CatalogCardKind.Starts) "Поиск старта" else "Поиск фотоальбомов",
                    onQueryChange = {
                        query = it
                        if (phase == CatalogSearchPhase.Empty) phase = CatalogSearchPhase.Results
                    },
                    onBack = {},
                    onClear = {
                        query = ""
                        if (phase == CatalogSearchPhase.Empty) phase = CatalogSearchPhase.Results
                    },
                    onSearch = { focus.clearFocus() },
                    actions = {
                        SauceTopBarFilterButton(
                            active = filters.isNotEmpty(),
                            count = filters.size,
                            onClick = {
                                focus.clearFocus()
                                draftFilters = filters
                                sheetOpen = true
                            },
                        )
                    },
                )
                AnimatedVisibility(visible = filters.isNotEmpty()) {
                    SauceFilterSummaryBar(
                        summary = filters.joinToString(" · "),
                        activeCount = filters.size,
                        onOpenFilters = {
                            focus.clearFocus()
                            draftFilters = filters
                            sheetOpen = true
                        },
                        onReset = {
                            filters = emptySet()
                            if (phase == CatalogSearchPhase.Empty) phase = CatalogSearchPhase.Results
                        },
                    )
                }
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .consumeWindowInsets(padding),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SauceScrollableTabs(
                    labels = CatalogSearchPhase.entries.map { it.label },
                    selectedIndex = phase.ordinal,
                    onSelected = { phase = CatalogSearchPhase.entries[it] },
                    compact = true,
                )
                SauceSegmentedTabs(
                    labels = CatalogCardKind.entries.map { it.label },
                    selectedIndex = cardKind.ordinal,
                    onSelected = { cardKind = CatalogCardKind.entries[it] },
                )
            }

            if (effectivePhase == CatalogSearchPhase.Refreshing) {
                SauceLinearProgressIndicator(
                    label = "Обновление списка",
                    progress = null,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                )
            }

            when (effectivePhase) {
                CatalogSearchPhase.FirstLoad -> {
                    SauceSkeletonGroup(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        contentDescription = "Загрузка",
                    ) {
                        SauceLazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            items(3) {
                                SauceListPlaceholder(
                                    variant = if (cardKind == CatalogCardKind.Starts) {
                                        SauceSkeletonVariant.HorizontalItem
                                    } else {
                                        SauceSkeletonVariant.MediaCard
                                    },
                                    showSecondaryLine = true,
                                )
                            }
                        }
                    }
                }

                CatalogSearchPhase.Results, CatalogSearchPhase.Refreshing -> {
                    SauceLazyColumn(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        if (selectedItem != null) {
                            item(key = "selected-banner") {
                                Text(
                                    text = "Открыт элемент: $selectedItem",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = SauceTheme.colors.action,
                                )
                            }
                        }
                        items(filtered, key = { it.id }) { entry ->
                            OnBackgroundCard(onClick = { selectedItem = entry.title }) { inner ->
                                Column(
                                    modifier = inner.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(entry.title, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        entry.subtitle,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = SauceTheme.colors.textSecondary,
                                    )
                                    Text(
                                        entry.meta,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SauceTheme.colors.textMuted,
                                    )
                                    SauceStatusBadge(entry.status, tone = entry.tone)
                                }
                            }
                        }
                    }
                }

                CatalogSearchPhase.Empty -> {
                    Box(
                        modifier = Modifier.weight(1f).fillMaxWidth().padding(16.dp),
                        contentAlignment = Alignment.TopCenter,
                    ) {
                        SauceListStateCard(
                            title = "Ничего не найдено",
                            description = "Попробуйте сбросить фильтры или изменить поисковый запрос.",
                            icon = Icons.Outlined.SearchOff,
                            iconTint = SauceTheme.colors.textMuted,
                            iconContainerColor = SauceTheme.colors.surfaceSubtle,
                            primaryAction = SauceStateAction(
                                label = "Сбросить фильтры",
                                onClick = {
                                    filters = emptySet()
                                    query = ""
                                    phase = CatalogSearchPhase.Results
                                },
                                variant = SauceButtonVariant.Soft,
                            ),
                            secondaryAction = if (query.isNotBlank()) {
                                SauceStateAction(
                                    label = "Очистить поиск",
                                    onClick = {
                                        query = ""
                                        phase = CatalogSearchPhase.Results
                                    },
                                    variant = SauceButtonVariant.Outlined,
                                )
                            } else {
                                null
                            },
                        )
                    }
                }

                CatalogSearchPhase.Error -> {
                    Box(
                        modifier = Modifier.weight(1f).fillMaxWidth().padding(16.dp),
                        contentAlignment = Alignment.TopCenter,
                    ) {
                        SauceListStateCard(
                            title = "Не удалось загрузить список",
                            description = "Проверьте подключение и повторите попытку.",
                            icon = Icons.Outlined.WifiOff,
                            iconTint = SauceTheme.colors.textMuted,
                            iconContainerColor = SauceTheme.colors.surfaceSubtle,
                            primaryAction = SauceStateAction(
                                label = "Повторить",
                                onClick = { phase = CatalogSearchPhase.Results },
                                variant = SauceButtonVariant.Primary,
                            ),
                        )
                    }
                }
            }
        }
    }

    if (sheetOpen) {
        SauceFilterSheet(
            onDismissRequest = { sheetOpen = false },
            onReset = { draftFilters = emptySet() },
            onApply = {
                filters = draftFilters
                sheetOpen = false
                if (phase == CatalogSearchPhase.Empty) phase = CatalogSearchPhase.Results
            },
            resetEnabled = draftFilters.isNotEmpty(),
        ) {
            Text("Параметры поиска", style = MaterialTheme.typography.titleMedium)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CatalogFilterOptions.forEach { option ->
                    val selected = option in draftFilters
                    FilterChipBase(
                        selected = selected,
                        label = option,
                        onClick = {
                            draftFilters = if (selected) draftFilters - option else draftFilters + option
                        },
                    )
                }
            }
        }
    }
}

@Preview
@Composable
private fun LightSearchFlowCatalogPreview() = SauceSearchFlowCatalog(darkTheme = false, blurEnabled = true)

@Preview
@Composable
private fun DarkSearchFlowCatalogPreview() = SauceSearchFlowCatalog(darkTheme = true, blurEnabled = true)

@Preview
@Composable
private fun NoBlurSearchFlowCatalogPreview() = SauceSearchFlowCatalog(darkTheme = false, blurEnabled = false)
