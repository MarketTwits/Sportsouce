package com.markettwits.sportsouce.settings.internal.data_cache

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import coil3.SingletonImageLoader
import coil3.compose.LocalPlatformContext
import com.markettwits.cahce.createCacheManager
import com.markettwits.core.errors.api.composable.SauceErrorNotice
import com.markettwits.core.errors.api.throwable.mapToSauceError
import com.markettwits.core_ui.items.components.navigation.sauceVerticalScroll
import com.markettwits.core_ui.items.components.progress.CircularProgressIndicatorBase
import com.markettwits.core_ui.items.components.topbar.SauceScaffold
import com.markettwits.core_ui.items.components.topbar.TopBarWithClip
import com.markettwits.core_ui.items.image.clearImageCache
import com.markettwits.core_ui.items.image.imageCacheLimit
import com.markettwits.core_ui.items.image.measureDiskImageCache
import com.markettwits.core_ui.items.theme.SauceSizes
import com.markettwits.core_ui.items.theme.SauceSpacing
import com.markettwits.core_ui.items.theme.SauceTheme
import com.markettwits.sportsouce.settings.api.api.MutableSettingsRepository
import com.markettwits.sportsouce.settings.api.api.params.ImageCacheSize
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
internal fun DataAndCacheScreen(settings: MutableSettingsRepository, goBack: () -> Unit) {
    val cache = remember { createCacheManager() }
    CacheScreenLayout(goBack) {
        if (cache == null) {
            Text(
                text = "Размер кэша и его очистка управляются настройками браузера.",
                style = MaterialTheme.typography.bodyLarge,
                color = SauceTheme.colors.textSecondary,
            )
        } else {
            val context = LocalPlatformContext.current
            val loader = remember(context) { SingletonImageLoader.get(context) }
            val scope = rememberCoroutineScope()
            val limitBytes by imageCacheLimit.collectAsState()
            val limit = ImageCacheSize.entries.firstOrNull { it.bytes == limitBytes }
            var usage by remember { mutableStateOf<CacheUsage?>(null) }
            var issue by remember { mutableStateOf<CacheIssue?>(null) }
            var refresh by remember { mutableStateOf(0) }
            var busy by remember { mutableStateOf(false) }
            var dialog by rememberSaveable { mutableStateOf<CacheDialog?>(null) }

            LaunchedEffect(limit, refresh) {
                if (limit == null) return@LaunchedEffect
                if (issue?.retryMeasurement == true) issue = null
                try {
                    val files = cache.measure()
                    usage = CacheUsage(loader.measureDiskImageCache(), files.dataBytes, files.temporaryBytes)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    issue = CacheIssue("Не удалось измерить кэш", e, retryMeasurement = true)
                }
            }

            val currentUsage = usage
            if (currentUsage != null) {
                CacheSettingsContent(
                    usage = currentUsage,
                    limit = limit,
                    busy = busy,
                    onEditLimit = { dialog = CacheDialog.Limit },
                    onClear = { dialog = CacheDialog.Clear },
                )
            } else if (issue == null) {
                CircularProgressIndicatorBase(Modifier.align(Alignment.CenterHorizontally))
            }
            issue?.let { problem ->
                problem.cause.mapToSauceError().SauceErrorNotice(
                    title = problem.title,
                    description = "Попробуйте ещё раз.",
                    compact = true,
                    onClickRetry = if (problem.retryMeasurement) ({ refresh++ }) else null,
                )
            }

            fun runAction(failure: String, remeasure: Boolean = false, action: suspend () -> Unit) {
                if (busy) return
                busy = true
                dialog = null
                issue = null
                scope.launch {
                    try {
                        action()
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        issue = CacheIssue(failure, e)
                    } finally {
                        if (remeasure) refresh++
                        busy = false
                    }
                }
            }

            when (dialog) {
                CacheDialog.Limit -> if (limit != null) {
                    ImageCacheSizeDialog(
                        current = limit,
                        onDismiss = { dialog = null },
                        onSave = { size ->
                            runAction("Не удалось сохранить лимит") {
                                settings.updateSettings { it.copy(imageCacheSize = size) }
                            }
                        },
                    )
                }
                CacheDialog.Clear -> ClearCacheDialog(
                    onDismiss = { dialog = null },
                    onClear = {
                        runAction("Не удалось очистить кэш", remeasure = true) {
                            loader.clearImageCache()
                            cache.clear()
                        }
                    },
                )
                null -> Unit
            }
        }
    }
}

@Composable
internal fun CacheScreenLayout(goBack: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    SauceScaffold(
        topBar = { TopBarWithClip(title = "Данные и кэш", goBack = goBack) },
        containerColor = SauceTheme.colors.background,
    ) { insets ->
        Column(
            modifier = Modifier.fillMaxSize().padding(insets).consumeWindowInsets(insets)
                .sauceVerticalScroll(rememberScrollState()).padding(SauceSpacing.large),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                modifier = Modifier.widthIn(max = SauceSizes.filterPanelWidth * 1.5f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(SauceSpacing.large),
                content = content,
            )
        }
    }
}

private data class CacheIssue(
    val title: String,
    val cause: Throwable,
    val retryMeasurement: Boolean = false,
)

private enum class CacheDialog { Limit, Clear }
