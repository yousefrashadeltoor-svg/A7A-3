package com.dayflow.feature.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.dayflow.data.db.ActivityEntity
import com.dayflow.data.repo.ActivityRepository
import com.dayflow.data.repo.ActivityStatus
import com.dayflow.data.repo.OccasionRepository
import com.dayflow.data.settings.SettingsStore
import com.dayflow.designsystem.SeasonalBackdrop
import com.dayflow.domain.calendar.CalendarConverter
import com.dayflow.domain.calendar.TimeOfDay
import com.dayflow.i18n.DateText
import com.dayflow.i18n.DayflowLocale
import com.dayflow.i18n.NumeralStyle
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject
import com.dayflow.feature.calendar.R

public data class DayCell(
    public val date: LocalDate,
    public val hijriDay: Int,
    public val copticDay: Int,
    public val isToday: Boolean,
    public val taskCount: Int,
    public val occasionLabel: String?,
)

public data class CalendarState(
    public val monthLabel: String = "",
    public val weekStart: java.time.DayOfWeek = java.time.DayOfWeek.SATURDAY,
    public val cells: List<DayCell?> = emptyList(),
    public val selected: LocalDate = LocalDate.now(),
    public val selectedTriple: String = "",
    public val selectedTasks: List<ActivityEntity> = emptyList(),
    public val locale: DayflowLocale = DayflowLocale.Default,
    public val numerals: NumeralStyle = NumeralStyle.LATIN,
)

@HiltViewModel
public class CalendarViewModel @Inject constructor(
    private val activities: ActivityRepository,
    private val occasions: OccasionRepository,
    private val settings: SettingsStore,
) : ViewModel() {

    private val month = MutableStateFlow(YearMonth.now())
    private val selected = MutableStateFlow(LocalDate.now())

    public val state: StateFlow<CalendarState> = month.flatMapLatest { currentMonth ->
        val first = currentMonth.atDay(1)
        val last = currentMonth.atEndOfMonth()
        combine(
            settings.flow,
            activities.observeRange(first, last),
            selected,
        ) { snapshot, tasks, selectedDate ->
            val byDate = tasks.groupBy { LocalDate.ofEpochDay(it.dateEpochDay) }
            val cells = buildCells(currentMonth, snapshot.weekStart, byDate, selectedDate)
            CalendarState(
                monthLabel = DateText.gregorianMonth(snapshot.locale, currentMonth.monthValue, snapshot.numerals) +
                    " " + NumeralStyle.format(currentMonth.year, snapshot.numerals),
                weekStart = snapshot.weekStart,
                cells = cells,
                selected = selectedDate,
                selectedTriple = DateText.tripleLine(snapshot.locale, selectedDate, snapshot.numerals),
                selectedTasks = tasks.filter { it.dateEpochDay == selectedDate.toEpochDay() },
                locale = snapshot.locale,
                numerals = snapshot.numerals,
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CalendarState())

    private fun buildCells(
        month: YearMonth,
        weekStart: java.time.DayOfWeek,
        byDate: Map<LocalDate, List<ActivityEntity>>,
        selectedDate: LocalDate,
    ): List<DayCell?> {
        val leading = (month.atDay(1).dayOfWeek.value - weekStart.value + 7) % 7
        val cells = mutableListOf<DayCell?>()
        repeat(leading) { cells += null }
        for (day in 1..month.lengthOfMonth()) {
            val date = month.atDay(day)
            val triple = CalendarConverter.triple(date)
            cells += DayCell(
                date = date,
                hijriDay = triple.hijri.day,
                copticDay = triple.coptic.day,
                isToday = date == LocalDate.now(),
                taskCount = byDate[date].orEmpty().count { it.status != ActivityStatus.DONE.name },
                occasionLabel = null,
            )
        }
        while (cells.size % 7 != 0) cells += null
        return cells
    }

    public fun select(date: LocalDate) {
        selected.value = date
    }

    public fun previousMonth() {
        month.value = month.value.minusMonths(1)
    }

    public fun nextMonth() {
        month.value = month.value.plusMonths(1)
    }

    public fun complete(task: ActivityEntity) {
        viewModelScope.launch {
            if (task.status == ActivityStatus.DONE.name) activities.reopen(task.id) else activities.complete(task.id)
        }
    }
}

@Composable
public fun CalendarRoute(viewModel: CalendarViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    SeasonalBackdrop {
        LazyColumn(modifier = Modifier.fillMaxSize()) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "‹",
                        style = MaterialTheme.typography.headlineSmall,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { viewModel.previousMonth() }
                            .padding(12.dp),
                    )
                    Text(state.monthLabel, style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = "›",
                        style = MaterialTheme.typography.headlineSmall,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { viewModel.nextMonth() }
                            .padding(12.dp),
                    )
                }
            }
            item {
                Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp)) {
                    val weekdays = (0 until 7).map { offset ->
                        java.time.DayOfWeek.of((state.weekStart.value - 1 + offset) % 7 + 1)
                    }
                    weekdays.forEach { day ->
                        Text(
                            text = DateText.weekday(state.locale, day).take(3),
                            style = MaterialTheme.typography.labelSmall,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f),
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
                        )
                    }
                }
            }
            item {
                Column(modifier = Modifier.padding(horizontal = 8.dp)) {
                    state.cells.chunked(7).forEach { week ->
                        Row(modifier = Modifier.fillMaxWidth()) {
                            week.forEach { cell ->
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                        .padding(2.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (cell != null) {
                                        val isSelected = cell.date == state.selected
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            modifier = Modifier
                                                .clip(MaterialTheme.shapes.small)
                                                .background(
                                                    if (isSelected) {
                                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                                                    } else {
                                                        androidx.compose.ui.graphics.Color.Transparent
                                                    },
                                                )
                                                .clickable { viewModel.select(cell.date) }
                                                .padding(4.dp),
                                        ) {
                                            Text(
                                                text = NumeralStyle.format(cell.date.dayOfMonth, state.numerals),
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = if (cell.isToday) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    MaterialTheme.colorScheme.onBackground
                                                },
                                            )
                                            Text(
                                                text = NumeralStyle.format(cell.hijriDay, state.numerals),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f),
                                            )
                                            if (cell.taskCount > 0) {
                                                Text(
                                                    text = "•".repeat(minOf(cell.taskCount, 3)),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.primary,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            item {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(state.selectedTriple, style = MaterialTheme.typography.bodyMedium)
                    Text(
                        text = stringResource(R.string.calendar_selected),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
            }
            if (state.selectedTasks.isEmpty()) {
                item {
                    Text(
                        text = stringResource(R.string.calendar_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f),
                        modifier = Modifier.padding(horizontal = 20.dp),
                    )
                }
            } else {
                items(state.selectedTasks, key = { it.id }) { task ->
                    com.dayflow.designsystem.TaskRow(
                        title = task.title,
                        timeLabel = task.startMinute?.let { minute ->
                            DateText.time(
                                state.locale,
                                TimeOfDay(minute / 60, minute % 60),
                                hour12 = true,
                                numerals = state.numerals,
                            )
                        },
                        done = task.status == ActivityStatus.DONE.name,
                        onToggle = { viewModel.complete(task) },
                    )
                }
            }
        }
    }
}
