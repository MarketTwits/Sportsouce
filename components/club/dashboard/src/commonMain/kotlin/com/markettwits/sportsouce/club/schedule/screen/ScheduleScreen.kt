package com.markettwits.sportsouce.club.schedule.screen

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import com.markettwits.core_ui.items.components.buttons.*
import com.markettwits.core_ui.items.components.cards.OnBackgroundCard
import com.markettwits.core_ui.items.components.checkbox.FilterChipBase
import com.markettwits.core_ui.items.components.navigation.SauceLazyColumn
import com.markettwits.core_ui.items.components.progress.SauceSkeleton
import com.markettwits.core_ui.items.components.progress.SauceSkeletonGroup
import com.markettwits.core_ui.items.components.progress.SauceSkeletonLine
import com.markettwits.core_ui.items.components.selection.SauceSegmentedTabs
import com.markettwits.core_ui.items.components.topbar.*
import com.markettwits.core_ui.items.components.status.*
import com.markettwits.core_ui.items.screens.AdaptivePane
import com.markettwits.core_ui.items.text.HtmlText
import com.markettwits.core_ui.items.theme.*
import com.markettwits.sportsouce.club.common.presentation.*
import com.markettwits.sportsouce.club.info.domain.models.Schedule
import com.markettwits.sportsouce.club.schedule.component.ScheduleComponent
import com.markettwits.sportsouce.club.schedule.store.ScheduleStore
import kotlinx.datetime.*
import kotlin.time.Clock

@Composable
fun ScheduleScreen(component: ScheduleComponent) {
    val state by component.state.collectAsState()
    SauceScaffold(topBar = { TopBarWithClip(title = "Расписание тренировок", goBack = { component.obtainEvent(ScheduleStore.Intent.OnClickBack) }) }) { padding ->
        AdaptivePane(Modifier.fillMaxSize().padding(padding)) { ScheduleContent(state, component::obtainEvent) }
    }
}

@Composable
internal fun ScheduleContent(state: ScheduleStore.State, event: (ScheduleStore.Intent) -> Unit,
    today: LocalDate = Clock.System.now().toLocalDateTime(
        if (state.hasDatedSchedule) TimeZone.of("Asia/Novosibirsk") else TimeZone.currentSystemDefault()
    ).date) {
    var dateString by rememberSaveable { mutableStateOf(today.toString()) }
    var view by rememberSaveable { mutableStateOf(ClubCalendarView.Week) }
    val date = LocalDate.parse(dateString)
    val week = date.clubWeek()
    val visiblePeriod = if (view == ClubCalendarView.Month) date.clubMonthGrid() else week
    if (state.hasDatedSchedule) {
        val from = visiblePeriod.first()
        val to = visiblePeriod.last()
        LaunchedEffect(from, to) { event(ScheduleStore.Intent.ShowPeriod(from, to)) }
    }
    val sessionsByDay = remember(visiblePeriod, state.schedules) {
        visiblePeriod.associateWith { state.schedules.clubSessions(it) }
    }
    val dates = if (view == ClubCalendarView.List) week else listOf(date)
    val inset = Modifier.padding(horizontal = SauceSpacing.large)
    SauceLazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(vertical = SauceSpacing.large),
        verticalArrangement = Arrangement.spacedBy(SauceSpacing.medium),
    ) {
        item(key = "view") {
            SauceSegmentedTabs(
                modifier = inset,
                labels = ClubCalendarView.entries.map { it.title },
                selectedIndex = view.ordinal,
                onSelected = { view = ClubCalendarView.entries[it] },
            )
        }
        item(key = "calendar") {
            Box(inset) { ScheduleCalendar(date, today, view, visiblePeriod, sessionsByDay) { dateString = it.toString() } }
        }
        if (state.allSchedules.isNotEmpty()) item(key = "filters") {
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).then(inset), horizontalArrangement = Arrangement.spacedBy(SauceSpacing.small)) {
                FilterChipBase(selected = state.selectedWorkoutId == null, onClick = { event(ScheduleStore.Intent.OnClickWorkoutType(null)) }, label = "Все направления")
                state.allSchedules.distinctBy { it.workoutId }.filter { it.workoutId > 0 }.sortedBy { it.workoutTitle }.forEach { workout ->
                    FilterChipBase(selected = state.selectedWorkoutId == workout.workoutId,
                        onClick = { event(ScheduleStore.Intent.OnClickWorkoutType(workout.workoutId)) }, label = workout.workoutTitle.ifBlank { workout.kindOfSport },
                        selectedColors = workout.accent().clubColors().selectionColors)
                }
            }
        }
        if (state.error != null) item(key = "error") {
            Box(inset) {
                ClubNotice("Не удалось загрузить расписание", "Попробуйте обновить данные.", { event(ScheduleStore.Intent.RetryRequest) })
            }
        }
        if (state.isLoading && state.allSchedules.isEmpty()) item(key = "loading") { Box(inset) { ScheduleLoading() } }
        else if (state.error == null || state.schedules.isNotEmpty()) {
            dates.forEach { day ->
                val sessions = sessionsByDay.getValue(day)
                item(key = "day-$day") {
                    Column(inset, verticalArrangement = Arrangement.spacedBy(SauceSpacing.extraSmall)) {
                        Text(
                            "${clubWeekdays[day.dayOfWeek.ordinal]}, ${day.clubDateLabel()}",
                            Modifier.semantics { heading() },
                            style = MaterialTheme.typography.titleMedium,
                            color = SauceTheme.colors.textPrimary,
                        )
                        if (sessions.isEmpty()) Text("Занятий нет", style = MaterialTheme.typography.bodyMedium, color = SauceTheme.colors.textMuted)
                    }
                }
                items(sessions, key = { "session-$day-${it.id}" }) { schedule ->
                    Box(inset) {
                        ScheduleSessionCard(schedule) {
                            event(ScheduleStore.Intent.OnClickScheduleItem(schedule.id.toString(), schedule.workoutTitle))
                        }
                    }
                }
            }
        }
        if (!state.hasDatedSchedule && state.schedules.isNotEmpty()) item(key = "hint") {
            Text("Занятия повторяются еженедельно. Место и тренера уточняйте при записи.", inset,
                style = MaterialTheme.typography.bodySmall, color = SauceTheme.colors.textMuted)
        }
    }
}

@Composable
private fun ScheduleCalendar(
    date: LocalDate,
    today: LocalDate,
    view: ClubCalendarView,
    period: List<LocalDate>,
    sessionsByDay: Map<LocalDate, List<Schedule>>,
    select: (LocalDate) -> Unit,
) {
    val start = period.first()
    val end = period.last()
    val title = when {
        view == ClubCalendarView.Month -> date.clubMonthLabel()
        start.month == end.month -> "${start.day} — ${end.clubDateLabel()}"
        else -> "${start.clubDateLabel()} — ${end.clubDateLabel()}"
    }
    Column(verticalArrangement = Arrangement.spacedBy(SauceSpacing.extraSmall)) {
        FlowRow(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = SauceTheme.colors.textPrimary)
            Row(verticalAlignment = Alignment.CenterVertically) {
                SauceClickTarget(onClick = { select(today) }, shape = SauceShapes.button) {
                    Text(
                        "Сегодня", Modifier.padding(horizontal = SauceSpacing.small),
                        style = MaterialTheme.typography.labelLarge, color = SauceTheme.colors.action,
                    )
                }
                SauceIconButton(onClick = { select(date.clubMovePeriod(view, -1)) }, label = "Предыдущий период") {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, null, tint = SauceTheme.colors.textSecondary)
                }
                SauceIconButton(onClick = { select(date.clubMovePeriod(view, 1)) }, label = "Следующий период") {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = SauceTheme.colors.textSecondary)
                }
            }
        }
        if (view != ClubCalendarView.List) {
            Row(Modifier.fillMaxWidth()) {
                clubShortDays.forEach {
                    Text(it, Modifier.weight(1f), textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.labelSmall, color = SauceTheme.colors.textMuted)
                }
            }
            period.chunked(7).forEach { row ->
                Row(Modifier.fillMaxWidth()) {
                    row.forEach { day ->
                        CalendarDay(day, selected = day == date, today = day == today, inMonth = day.month == date.month,
                            sessions = sessionsByDay.getValue(day), modifier = Modifier.weight(1f)) { select(day) }
                    }
                }
            }
        }
    }
}

@Composable
private fun CalendarDay(date: LocalDate, selected: Boolean, today: Boolean, inMonth: Boolean, sessions: List<Schedule>,
    modifier: Modifier, onClick: () -> Unit) {
    val palette = SauceTheme.colors
    val directions = sessions.map { it.accent() }
        .distinct().sortedBy { it.ordinal }
    val background by animateColorAsState(if (selected) palette.actionSoft else palette.background, SauceMotion.feedback())
    SauceClickTarget(
        onClick = onClick,
        modifier = modifier.background(background, SauceShapes.field).semantics {
            contentDescription = "${date.clubDateLabel()} ${date.year}"
            this.selected = selected
            stateDescription = if (sessions.isEmpty()) "Нет тренировок" else sessions
                .map { it.workoutTitle.ifBlank { it.kindOfSport } }.filter(String::isNotBlank)
                .distinct().joinToString(", ").ifBlank { "Есть тренировки" }
        },
    ) {
        Column(
            Modifier.fillMaxWidth().padding(vertical = SauceSpacing.extraSmall),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(SauceSpacing.extraSmall),
        ) {
            Text(
                date.day.toString(),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (selected || today) FontWeight.Bold else FontWeight.Normal,
                color = when {
                    selected -> palette.onActionSoft
                    today -> palette.action
                    !inMonth -> palette.textMuted
                    else -> palette.textPrimary
                },
            )
            Row(Modifier.height(SauceSpacing.extraSmall), horizontalArrangement = Arrangement.spacedBy(SauceSpacing.extraSmall)) {
                directions.forEach { direction ->
                    Box(Modifier.size(SauceSpacing.extraSmall).background(direction.clubColors().content, SauceShapes.button))
                }
            }
        }
    }
}

private fun Schedule.accent() = accent ?: when {
    publicGroupId != null -> clubDirectionAccent(kindOfSport.ifBlank { workoutTitle })
    else -> clubDirectionAccent(workoutTitle.ifBlank { kindOfSport })
}

@Composable
private fun ScheduleSessionCard(schedule: Schedule, onRegister: () -> Unit) {
    val title = schedule.workoutTitle.ifBlank { schedule.kindOfSport }
    val accent = schedule.accent().clubColors()
    SessionSurface {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(SauceSpacing.medium),
            verticalArrangement = Arrangement.spacedBy(SauceSpacing.extraSmall),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            if (schedule.startDate.isNotBlank()) {
                Surface(color = accent.container, shape = SauceShapes.badge) {
                    Text(
                        schedule.startDate, Modifier.padding(horizontal = SauceSpacing.small, vertical = SauceSpacing.extraSmall),
                        style = MaterialTheme.typography.titleSmall, color = accent.content,
                    )
                }
            }
            Text(title, style = MaterialTheme.typography.titleMedium, color = SauceTheme.colors.textPrimary)
        }
        if (schedule.description.isNotBlank()) {
            HtmlText(text = schedule.description, style = MaterialTheme.typography.bodyMedium, color = SauceTheme.colors.textSecondary, showImages = false)
        }
        if (schedule.address.isNotBlank() || schedule.trainerFullName.isNotBlank()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(SauceSpacing.large),
                verticalArrangement = Arrangement.spacedBy(SauceSpacing.small),
            ) {
                if (schedule.address.isNotBlank()) SessionDetail(Icons.Outlined.LocationOn, schedule.address)
                if (schedule.trainerFullName.isNotBlank()) SessionDetail(Icons.Outlined.PersonOutline, schedule.trainerFullName)
            }
        }
        if (schedule.note.isNotBlank()) {
            HtmlText(text = schedule.note, style = MaterialTheme.typography.bodySmall, color = SauceTheme.colors.textSecondary, showImages = false)
        }
        if (schedule.isTempDisabled) {
            SauceStatusBadge("Временно недоступно", tone = SauceStatusTone.Neutral, showIndicator = false)
        } else if (schedule.canRegister) {
            ClubActionTheme(schedule.accent()) {
                ClubActionButton("Записаться", onRegister, primary = false)
            }
        }
    }
}

@Composable
private fun SessionDetail(icon: ImageVector, text: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(SauceSpacing.extraSmall)) {
        Icon(icon, null, Modifier.size(SauceSpacing.large), tint = SauceTheme.colors.textMuted)
        Text(text, style = MaterialTheme.typography.bodySmall, color = SauceTheme.colors.textSecondary)
    }
}

@Composable
private fun SessionSurface(content: @Composable ColumnScope.() -> Unit) {
    OnBackgroundCard {
        Column(
            Modifier.fillMaxWidth().padding(SauceSpacing.large),
            verticalArrangement = Arrangement.spacedBy(SauceSpacing.small),
            content = content,
        )
    }
}

@Composable
private fun ScheduleLoading() {
    SauceSkeletonGroup(contentDescription = "Загрузка расписания") {
        Column(verticalArrangement = Arrangement.spacedBy(SauceSpacing.medium)) {
            SauceSkeletonLine(MaterialTheme.typography.titleMedium, Modifier.fillMaxWidth(.56f))
            repeat(2) {
                SessionSurface {
                    Row(horizontalArrangement = Arrangement.spacedBy(SauceSpacing.medium), verticalAlignment = Alignment.CenterVertically) {
                        SauceSkeleton(Modifier.width(SauceSizes.fieldMinHeight).height(SauceSpacing.section))
                        SauceSkeletonLine(MaterialTheme.typography.titleMedium, Modifier.fillMaxWidth(.6f))
                    }
                    SauceSkeletonLine(MaterialTheme.typography.bodyMedium, Modifier.fillMaxWidth(.8f))
                    SauceSkeletonLine(MaterialTheme.typography.bodySmall, Modifier.fillMaxWidth(.65f))
                }
            }
        }
    }
}
