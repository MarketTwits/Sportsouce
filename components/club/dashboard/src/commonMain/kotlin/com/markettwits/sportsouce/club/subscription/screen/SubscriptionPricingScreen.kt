package com.markettwits.sportsouce.club.subscription.screen

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.RadioButtonChecked
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.markettwits.core_ui.items.components.buttons.SauceButton
import com.markettwits.core_ui.items.components.buttons.SauceButtonVariant
import com.markettwits.core_ui.items.components.buttons.SauceClickTarget
import com.markettwits.core_ui.items.components.cards.OnBackgroundCard
import com.markettwits.core_ui.items.components.checkbox.FilterChipBase
import com.markettwits.core_ui.items.components.divider.BaseDivider
import com.markettwits.core_ui.items.components.commerce.SauceQuantityStepper
import com.markettwits.core_ui.items.components.list.SauceEmptyIllustration
import com.markettwits.core_ui.items.components.list.SauceListGroup
import com.markettwits.core_ui.items.components.navigation.SauceLazyColumn
import com.markettwits.core_ui.items.components.progress.SauceSkeleton
import com.markettwits.core_ui.items.components.progress.SauceSkeletonGroup
import com.markettwits.core_ui.items.components.progress.SauceSkeletonLine
import com.markettwits.core_ui.items.components.topbar.SauceScaffold
import com.markettwits.core_ui.items.components.topbar.TopBarWithClip
import com.markettwits.core_ui.items.extensions.formatRubles
import com.markettwits.core_ui.items.screens.AdaptivePane
import com.markettwits.core_ui.items.text.HtmlText
import com.markettwits.core_ui.items.theme.LocalSauceEffects
import com.markettwits.core_ui.items.theme.SauceEffects
import com.markettwits.core_ui.items.theme.SauceExpansion
import com.markettwits.core_ui.items.theme.SauceMotion
import com.markettwits.core_ui.items.theme.SauceShapes
import com.markettwits.core_ui.items.theme.SauceSizes
import com.markettwits.core_ui.items.theme.SauceSpacing
import com.markettwits.core_ui.items.theme.SauceTheme
import com.markettwits.sportsouce.club.common.presentation.ClubActionButton
import com.markettwits.sportsouce.club.common.presentation.ClubActionTheme
import com.markettwits.sportsouce.club.common.presentation.ClubNotice
import com.markettwits.sportsouce.club.common.presentation.clubColors
import com.markettwits.sportsouce.club.dashboard.domain.Subscription
import com.markettwits.sportsouce.club.subscription.component.SubscriptionPricingComponent
import com.markettwits.sportsouce.club.subscription.store.SubscriptionPricingStore

private val pageInset = Modifier.padding(horizontal = SauceSpacing.large)

@Composable
fun SubscriptionPricingScreen(component: SubscriptionPricingComponent) {
    val state by component.state.collectAsState()
    SauceScaffold(topBar = {
        TopBarWithClip(title = "Абонементы и цены", goBack = {
            component.obtainEvent(SubscriptionPricingStore.Intent.OnClickBack)
        })
    }) { padding ->
        AdaptivePane(Modifier.fillMaxSize().padding(padding)) { SubscriptionPricingContent(state, component::obtainEvent) }
    }
}

@Composable
internal fun SubscriptionPricingContent(state: SubscriptionPricingStore.State, event: (SubscriptionPricingStore.Intent) -> Unit) {
    var selectedName by rememberSaveable { mutableStateOf<String?>(null) }
    val groups = remember(state.subscriptions) { state.subscriptions.filter { it.subscription.isNotEmpty() } }
    val canCompare = remember(groups) {
        groups.size > 1 && groups.all { group -> group.subscription.all { !it.canRegister && !it.priceDependsOnCount } }
    }
    val selected = groups.firstOrNull { it.groupName == selectedName }
    val showAll = canCompare && selected == null
    val activeGroup = selected ?: groups.firstOrNull()
    val plans = activeGroup?.subscription.orEmpty()
    var selectedPlanId by rememberSaveable(activeGroup?.groupName) { mutableStateOf<Int?>(null) }
    val activePlan = plans.firstOrNull { it.id == selectedPlanId } ?: plans.firstOrNull()
    val hasCovers = !canCompare && groups.size in 2..3 && groups.all { it.imageUrl.isNotBlank() }
    SauceLazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = SauceSpacing.small, bottom = SauceSpacing.large),
        verticalArrangement = Arrangement.spacedBy(SauceSpacing.medium),
    ) {
        if (hasCovers) item(key = "cover") {
            ClubActionTheme(activePlan?.color) {
                ClubPlanSelector(groups, groups.indexOf(activeGroup)) { selectedName = it.groupName }
            }
        } else if (groups.size > 1) item(key = "tabs") {
            LazyRow(
                Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = SauceSpacing.large),
                horizontalArrangement = Arrangement.spacedBy(SauceSpacing.small),
            ) {
                if (canCompare) item {
                    FilterChipBase(selected = showAll, label = "Все", onClick = { selectedName = null })
                }
                items(groups) { type ->
                    FilterChipBase(
                        selected = !showAll && type == activeGroup,
                        label = type.groupName,
                        onClick = { selectedName = type.groupName },
                        selectedColors = type.subscription.firstOrNull()?.color?.clubColors()?.selectionColors,
                    )
                }
            }
        }
        if (state.error != null) item(key = "error") {
            Box(pageInset) {
                ClubNotice("Не удалось загрузить абонементы", "Попробуйте обновить данные.", {
                    event(SubscriptionPricingStore.Intent.RetryRequest)
                })
            }
        }
        when {
            showAll -> {
                val note = groups.flatMap { it.subscription }.sharedNote()
                if (note != null) item(key = "note") { Box(pageInset) { PriceNote(note) } }
                items(groups) { group ->
                    ClubPriceList(group.subscription, group.groupName, hideNote = note != null)
                }
            }
            plans.isEmpty() && state.error != null -> Unit
            groups.isEmpty() && state.isLoading -> item(key = "loading") { PricingSkeleton(state.hasSubscriptionCovers) }
            activePlan == null -> item(key = "empty") {
                Box(pageInset) {
                    ClubNotice("Абонементов пока нет", "Доступные форматы можно уточнить при записи на тренировку.",
                        illustration = SauceEmptyIllustration.Calendar)
                }
            }
            plans.all { !it.canRegister && !it.priceDependsOnCount } -> item(key = "prices") {
                ClubPriceList(plans)
            }
            else -> {
                item(key = "plans") {
                    key(activeGroup?.groupName) {
                        ClubPlanList(plans, activePlan, { selectedPlanId = it }, state, event)
                    }
                }
                if (plans.any { it.canRegister }) item(key = "note") {
                    Box(pageInset) { PriceNote("После заявки клуб свяжется с вами и расскажет об оплате.") }
                }
            }
        }
    }
}

private fun List<Subscription>.sharedNote() = firstOrNull()?.priceNote?.takeIf { note ->
    note.isNotBlank() && all { it.priceNote == note }
}

@Composable
private fun ClubPriceList(plans: List<Subscription>, title: String? = null, hideNote: Boolean = false) {
    val commonNote = plans.sharedNote()
    Column(pageInset, verticalArrangement = Arrangement.spacedBy(SauceSpacing.medium)) {
        SauceListGroup(title = title, contentPadding = PaddingValues(SauceSpacing.small), dividerStartIndent = SauceSpacing.small) {
            plans.forEach { plan ->
                item {
                    Column(
                        Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}.padding(SauceSpacing.small),
                        verticalArrangement = Arrangement.spacedBy(SauceSpacing.extraSmall),
                    ) {
                        PriceRow(
                            name = {
                                Text(plan.name, style = MaterialTheme.typography.titleSmall, color = SauceTheme.colors.textPrimary)
                            },
                            price = { PlanPrice(plan) },
                        )
                        PlanDescription(plan)
                        if (commonNote == null) PriceNote(plan.priceNote)
                    }
                }
            }
        }
        if (!hideNote && commonNote != null) PriceNote(commonNote)
    }
}

@Composable
private fun PriceRow(name: @Composable () -> Unit, price: @Composable () -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        if (maxWidth < 240.dp * LocalDensity.current.fontScale) {
            Column(verticalArrangement = Arrangement.spacedBy(SauceSpacing.extraSmall)) {
                name()
                price()
            }
        } else {
            val maxPriceWidth = maxWidth / 2
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(SauceSpacing.medium),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.weight(1f)) { name() }
                Box(Modifier.widthIn(max = maxPriceWidth)) { price() }
            }
        }
    }
}

@Composable
private fun ClubPlanList(
    plans: List<Subscription>,
    active: Subscription,
    onSelect: (Int) -> Unit,
    state: SubscriptionPricingStore.State,
    event: (SubscriptionPricingStore.Intent) -> Unit,
) {
    val sharedDescription = plans.size > 1 && plans.first().description.isNotBlank() &&
        plans.all { it.description == plans.first().description }
    Column(pageInset, verticalArrangement = Arrangement.spacedBy(SauceSpacing.medium)) {
        if (sharedDescription) PlanDescription(plans.first())
        ClubActionTheme(active.color) {
            OnBackgroundCard {
                Column(Modifier.fillMaxWidth().padding(SauceSpacing.small)) {
                    plans.forEachIndexed { index, plan ->
                        val checked = plan.id == active.id
                        if (index > 0) {
                            // Keep the row positions stable when a separator meets the selection.
                            val adjacent = checked || plans[index - 1].id == active.id
                            BaseDivider(Modifier.padding(horizontal = SauceSpacing.small).alpha(if (adjacent) 0f else 1f))
                        }
                        key(plan.id) {
                            val calculation = state.priceCalculations[plan.id.toString()]
                            ClubPlanRow(plan, checked, calculation, onSelect) {
                                ClubPlanDetails(
                                    plan, calculation,
                                    state.isLoading || !checked, sharedDescription, event,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ClubPlanRow(
    plan: Subscription,
    checked: Boolean,
    calculation: SubscriptionPricingStore.PriceCalculationState?,
    onSelect: (Int) -> Unit,
    details: @Composable () -> Unit,
) {
    val colors = SauceTheme.colors
    val minimal = LocalSauceEffects.current == SauceEffects.Minimal
    val selection by animateFloatAsState(if (checked) 1f else 0f, SauceMotion.feedback())
    val highlight = when {
        minimal -> if (checked) Modifier.background(colors.actionSoft, SauceShapes.field) else Modifier
        selection <= 0f -> Modifier
        else -> {
            val tint = plan.color.clubColors().content
            val fill = Brush.linearGradient(listOf(
                tint.copy(alpha = .12f * selection),
                tint.copy(alpha = .035f * selection),
                tint.copy(alpha = .085f * selection),
            ))
            Modifier.background(fill, SauceShapes.field)
                .border(1.dp, tint.copy(alpha = .18f * selection), SauceShapes.field)
        }
    }
    Column(Modifier.fillMaxWidth().then(highlight)) {
        SauceClickTarget(
            onClick = { onSelect(plan.id) },
            modifier = Modifier.fillMaxWidth().semantics { selected = checked },
            onClickLabel = "Выбрать абонемент",
        ) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = SauceSpacing.small, vertical = SauceSpacing.large),
                horizontalArrangement = Arrangement.spacedBy(SauceSpacing.small),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    if (checked) Icons.Outlined.RadioButtonChecked else Icons.Outlined.RadioButtonUnchecked,
                    null, Modifier.size(20.dp),
                    tint = if (checked) colors.action else colors.controlBorder,
                )
                PriceRow(
                    name = {
                        Text(
                            plan.name, style = MaterialTheme.typography.titleSmall,
                            color = if (checked) colors.action else colors.textPrimary,
                        )
                    },
                    price = { PlanPrice(plan, calculation) },
                )
            }
        }
        SauceExpansion(checked) { details() }
    }
}

@Composable
private fun ClubPlanDetails(
    plan: Subscription,
    calculation: SubscriptionPricingStore.PriceCalculationState?,
    disabled: Boolean,
    sharedDescription: Boolean,
    event: (SubscriptionPricingStore.Intent) -> Unit,
) {
    val count = calculation?.monthCount ?: 1
    val busy = disabled || calculation?.isLoading == true
    fun updateCount(amount: Int) = event(SubscriptionPricingStore.Intent.UpdateMonthCount(plan.id, amount))
    Column(
        Modifier.fillMaxWidth().padding(start = SauceSpacing.small, end = SauceSpacing.small, bottom = SauceSpacing.large),
        verticalArrangement = Arrangement.spacedBy(SauceSpacing.medium),
    ) {
        if (!sharedDescription) PlanDescription(plan)
        PriceNote(plan.priceNote)
        if (calculation?.error != null) {
            Text("Не удалось пересчитать стоимость.", style = MaterialTheme.typography.bodySmall, color = SauceTheme.colors.danger.content)
            SauceButton("Повторить расчёт", { updateCount(count) }, variant = SauceButtonVariant.Text, enabled = !busy)
        }
        val stepper: @Composable () -> Unit = {
            SauceQuantityStepper(
                count, onDecrease = { updateCount(count - 1) }, onIncrease = { updateCount(count + 1) },
                canDecrease = count > 1 && !busy, canIncrease = count < plan.maxAmount && !busy,
            )
        }
        val register: @Composable (Modifier) -> Unit = { modifier ->
            if (plan.canRegister) {
                ClubActionButton(
                    "Записаться",
                    { event(SubscriptionPricingStore.Intent.OnClickSubscribe(plan.id, plan.name)) },
                    modifier = modifier,
                    enabled = !busy && calculation?.error == null,
                    loading = calculation?.isLoading == true,
                )
            }
        }
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            if (plan.priceDependsOnCount && maxWidth >= 280.dp * LocalDensity.current.fontScale) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(SauceSpacing.medium),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    stepper()
                    register(Modifier.weight(1f))
                }
            } else {
                Column(
                    Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(SauceSpacing.medium),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    if (plan.priceDependsOnCount) stepper()
                    register(Modifier.fillMaxWidth())
                }
            }
        }
    }
}

@Composable
private fun PlanDescription(plan: Subscription) {
    val description = plan.description.trim()
    if (description.isNotBlank() && description != "<p>.</p>" && description != ".") {
        HtmlText(text = description, style = MaterialTheme.typography.bodyMedium,
            color = SauceTheme.colors.textSecondary, showImages = false)
    }
}

@Composable
private fun PriceNote(note: String) {
    if (note.isNotBlank()) Text(note, style = MaterialTheme.typography.bodySmall, color = SauceTheme.colors.textSecondary)
}

@Composable
private fun PlanPrice(
    plan: Subscription,
    calculation: SubscriptionPricingStore.PriceCalculationState? = null,
    modifier: Modifier = Modifier,
) {
    val price = calculation?.workoutPrice?.totalPrice ?: plan.price
    val priceLabel = plan.publicPriceInKopecks?.let { kopecks ->
        val rubles = (kopecks / 100).toString().reversed().chunked(3).joinToString(" ").reversed()
        val fraction = kopecks % 100
        if (fraction == 0L) rubles else "$rubles,${fraction.toString().padStart(2, '0')}"
    } ?: price.formatRubles()
    Column(modifier) {
        Text("$priceLabel ₽", style = MaterialTheme.typography.titleMedium, color = plan.color.clubColors().content)
        calculation?.workoutPrice?.priceWithoutDiscounts?.takeIf { it > price }?.let { previous ->
            Text("${previous.formatRubles()} ₽", style = MaterialTheme.typography.bodySmall,
                textDecoration = TextDecoration.LineThrough, color = SauceTheme.colors.textMuted)
        }
    }
}

@Composable
private fun PricingSkeleton(withCover: Boolean) {
    SauceSkeletonGroup(modifier = pageInset, contentDescription = "Загрузка абонементов") {
        Column(verticalArrangement = Arrangement.spacedBy(SauceSpacing.medium)) {
            if (!withCover) {
                Row(Modifier.fillMaxWidth().height(SauceSizes.touchTarget), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(SauceSpacing.small)) {
                    repeat(2) { SauceSkeleton(Modifier.weight(1f).height(SauceSpacing.section), SauceShapes.button) }
                }
            } else {
                BoxWithConstraints(Modifier.fillMaxWidth()) {
                    SauceSkeleton(Modifier.fillMaxWidth().height((maxWidth * .6f).coerceIn(180.dp, 280.dp)), SauceShapes.card)
                }
            }
            SauceListGroup(contentPadding = PaddingValues(SauceSpacing.small), dividerStartIndent = SauceSpacing.small) {
                repeat(3) {
                    item {
                        Box(Modifier.padding(SauceSpacing.small)) {
                            PriceRow(
                                name = { SauceSkeletonLine(MaterialTheme.typography.titleSmall, Modifier.fillMaxWidth(.8f)) },
                                price = { SauceSkeletonLine(MaterialTheme.typography.titleMedium, Modifier.width(SauceSizes.touchTarget * 1.5f)) },
                            )
                        }
                    }
                }
            }
            SauceSkeletonLine(MaterialTheme.typography.bodySmall, Modifier.fillMaxWidth(.84f))
        }
    }
}
