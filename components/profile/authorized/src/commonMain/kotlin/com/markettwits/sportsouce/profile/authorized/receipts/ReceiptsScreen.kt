package com.markettwits.sportsouce.profile.authorized.receipts

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForwardIos
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.markettwits.core.errors.api.composable.SauceErrorMessage
import com.markettwits.core_ui.items.components.buttons.*
import com.markettwits.core_ui.items.components.cards.OnBackgroundCard
import com.markettwits.core_ui.items.components.list.SauceEmptyIllustration
import com.markettwits.core_ui.items.components.list.SauceEmptyState
import com.markettwits.core_ui.items.components.navigation.SauceLazyColumn
import com.markettwits.core_ui.items.components.progress.SauceSkeleton
import com.markettwits.core_ui.items.components.progress.SauceSkeletonLine
import com.markettwits.core_ui.items.components.progress.SauceSkeletonGroup
import com.markettwits.core_ui.items.components.topbar.*
import com.markettwits.core_ui.items.screens.AdaptivePane
import com.markettwits.core_ui.items.screens.PullToRefreshScreen
import com.markettwits.core_ui.items.theme.SauceSpacing
import com.markettwits.core_ui.items.theme.SauceTheme
import com.markettwits.sportsouce.profile.cloud.model.receipts.PaidReceipt

@Composable
fun ReceiptsScreen(component: ReceiptsComponent) {
    val state by component.state.collectAsState()
    SauceScaffold(topBar = { TopBarWithClip(title = "Оплаченные квитанции", goBack = component.back) }) { padding ->
        AdaptivePane(Modifier.fillMaxSize().padding(padding)) {
            ReceiptsContent(state, component::reload, component.open)
        }
    }
}

@Composable
internal fun ReceiptsContent(state: ReceiptLoadState<List<PaidReceipt>>, reload: () -> Unit, open: (PaidReceipt) -> Unit) {
    PullToRefreshScreen(isRefreshing = state.loading && state.data != null, onRefresh = reload) {
        SauceLazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(SauceSpacing.large),
            verticalArrangement = Arrangement.spacedBy(SauceSpacing.medium)) {
            item(key = "intro") {
                Text("Квитанции по завершённым регистрациям на старты.", style = MaterialTheme.typography.bodyMedium,
                    color = SauceTheme.colors.textSecondary)
            }
            state.error?.let { message -> item(key = "error") { ReceiptError(message, reload, state.loading) } }
            when {
                state.data == null && state.loading && state.error == null -> item(key = "loading") { ReceiptSkeletons() }
                state.data?.isEmpty() == true -> item(key = "empty") {
                    SauceEmptyState(
                        title = "Квитанций пока нет",
                        description = "Здесь появятся квитанции по завершённым регистрациям.",
                        illustration = SauceEmptyIllustration.Inbox,
                    )
                }
                else -> items(state.data.orEmpty(), key = { "receipt-${it.id}" }) { receipt -> ReceiptCard(receipt) { open(receipt) } }
            }
        }
    }
}

@Composable
internal fun ReceiptCard(receipt: PaidReceipt, open: () -> Unit) {
    ReceiptLayout(receipt, open)
}

@Composable
private fun ReceiptLayout(receipt: PaidReceipt? = null, open: (() -> Unit)? = null) {
    val type = MaterialTheme.typography
    val colors = SauceTheme.colors
    OnBackgroundCard(onClick = open) {
        Column(Modifier.fillMaxWidth().padding(SauceSpacing.large), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(SauceSpacing.medium)) {
                if (receipt == null) {
                    SauceSkeletonLine(type.bodySmall, Modifier.fillMaxWidth(.32f))
                    Spacer(Modifier.weight(1f))
                    SauceSkeletonLine(type.titleMedium, Modifier.fillMaxWidth(.48f))
                } else {
                    Text(receipt.startDate.orEmpty(), Modifier.weight(1f), style = type.bodySmall, color = colors.textMuted)
                    Text(receiptAmount(receipt.amount), style = type.titleMedium, color = colors.textPrimary)
                }
            }
            if (receipt == null) {
                SauceSkeletonLine(type.titleSmall, Modifier.fillMaxWidth(.9f))
                SauceSkeletonLine(type.bodySmall, Modifier.fillMaxWidth(.64f))
            } else {
                Text(receipt.startName?.takeIf(String::isNotBlank) ?: "Старт", style = type.titleSmall,
                    color = colors.textPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                val participants = receipt.participants.filter(String::isNotBlank).joinToString(", ")
                if (participants.isNotEmpty()) Text(participants, style = type.bodySmall,
                    color = colors.textSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            HorizontalDivider(color = colors.border)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(SauceSpacing.medium)) {
                if (receipt == null) {
                    SauceSkeletonLine(type.labelSmall, Modifier.fillMaxWidth(.36f))
                    Spacer(Modifier.weight(1f))
                    SauceSkeletonLine(type.labelMedium, Modifier.fillMaxWidth(.42f))
                    SauceSkeleton(Modifier.size(14.dp))
                } else {
                    Text("№ ${receipt.orderNumber?.takeIf(String::isNotBlank) ?: receipt.id}", Modifier.weight(1f),
                        style = type.labelSmall, color = colors.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("Открыть", style = type.labelMedium, color = colors.action)
                    Icon(Icons.AutoMirrored.Filled.ArrowForwardIos, null, Modifier.size(14.dp), tint = colors.action)
                }
            }
        }
    }
}

@Composable
fun ReceiptDocumentScreen(component: ReceiptDocumentComponent) {
    val state by component.state.collectAsState()
    SauceScaffold(topBar = { TopBarWithClip(title = "Квитанция", goBack = component.back) }) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when {
                state.data != null -> ReceiptDocument(state.data!!, Modifier.fillMaxSize())
                state.loading -> Box(Modifier.padding(16.dp)) { ReceiptSkeletons(document = true) }
                state.error != null -> Box(Modifier.padding(16.dp)) {
                    ReceiptError(state.error!!, component::reload, state.loading, title = "Не удалось загрузить квитанцию")
                }
            }
        }
    }
}

@Composable
private fun ReceiptError(message: String, reload: () -> Unit, loading: Boolean, title: String = "Не удалось загрузить квитанции") {
    SauceErrorMessage(
        title = title,
        description = message,
        retryLabel = "Повторить попытку",
        retryEnabled = !loading,
        onClickRetry = reload,
    )
}

@Composable
internal fun ReceiptSkeletons(document: Boolean = false) {
    SauceSkeletonGroup(contentDescription = if (document) "Загрузка квитанции" else "Загрузка квитанций") {
        if (document) {
            ReceiptDocumentSkeleton()
        } else {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(SauceSpacing.medium)) {
                repeat(4) { ReceiptLayout() }
            }
        }
    }
}

@Composable
private fun ReceiptDocumentSkeleton() {
    val type = MaterialTheme.typography
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
        OnBackgroundCard(Modifier.widthIn(max = 668.dp)) {
            Column(Modifier.fillMaxWidth().padding(SauceSpacing.large), verticalArrangement = Arrangement.spacedBy(SauceSpacing.medium)) {
                SauceSkeletonLine(type.titleMedium, Modifier.align(Alignment.CenterHorizontally).fillMaxWidth(.56f))
                SauceSkeletonLine(type.bodySmall, Modifier.align(Alignment.CenterHorizontally).fillMaxWidth(.36f))
                HorizontalDivider(color = SauceTheme.colors.border)
                repeat(4) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        SauceSkeletonLine(type.bodySmall, Modifier.fillMaxWidth(.32f))
                        SauceSkeletonLine(type.bodySmall, Modifier.fillMaxWidth(.58f))
                    }
                }
                HorizontalDivider(color = SauceTheme.colors.border)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    SauceSkeletonLine(type.titleSmall, Modifier.fillMaxWidth(.24f))
                    SauceSkeletonLine(type.titleSmall, Modifier.fillMaxWidth(.4f))
                }
            }
        }
    }
}
