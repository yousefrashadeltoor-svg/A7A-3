package com.dayflow.feature.today

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.dayflow.data.db.ActivityEntity
import com.dayflow.data.repo.ActivityDraft
import com.dayflow.data.repo.ActivityRepository
import com.dayflow.data.repo.ActivityStatus
import com.dayflow.data.repo.OccasionRepository
import com.dayflow.data.settings.SettingsStore
import com.dayflow.designsystem.EmptyState
import com.dayflow.designsystem.SectionHeader
import com.dayflow.designsystem.SeasonalBackdrop
import com.dayflow.designsystem.TaskRow
import com.dayflow.domain.nlp.QuickAddDraft
import com.dayflow.domain.nlp.QuickAddParser
import com.dayflow.domain.occasions.OccasionOccurrence
import com.dayflow.i18n.DateText
import com.dayflow.i18n.DayflowLocale
import com.dayflow.i18n.NumeralStyle
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject
import com.dayflow.feature.today.R

public data class TodayState(
    public val dateLabel: String = "",
    public val tripleLabel: String = "",
    public val tasks: List<ActivityEntity> = emptyList(),
    public val completed: Int = 0,
    public val total: Int = 0,
    public val occasion: String? = null,
    public val locale: DayflowLocale = DayflowLocale.Default,
    public val numerals: NumeralStyle = NumeralStyle.LATIN,
)

@HiltViewModel
public class TodayViewModel @Inject constructor(
    private val activities: ActivityRepository,
    private val occasions: OccasionRepository,
    private val settings: SettingsStore,
) : ViewModel() {

    private val today = MutableStateFlow(LocalDate.now())
    private val draft = MutableStateFlow<QuickAddDraft?>(null)

    public val state: StateFlow<TodayState> = combine(
        today,
        settings.flow,
        activities.observeDay(today.value),
    ) { date, snapshot, tasks ->
        val next = occasions.occurrences(date, date.plusDays(14)).firstOrNull()
        TodayState(
            dateLabel = DateText.dayWithWeekday(snapshot.locale, date, snapshot.numerals),
            tripleLabel = DateText.tripleLine(snapshot.locale, date, snapshot.numerals),
            tasks = tasks.sortedBy { it.startMinute ?: Int.MAX_VALUE },
            completed = tasks.count { it.status == ActivityStatus.DONE.name },
            total = tasks.size,
            occasion = next?.let { label(it, snapshot.locale) },
            locale = snapshot.locale,
            numerals = snapshot.numerals,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TodayState())

    public val parsed: StateFlow<QuickAddDraft?> = draft.asStateFlow()

    public fun onQuickAddChanged(text: String) {
        draft.value = if (text.isBlank()) null else QuickAddParser.parse(text, today.value)
    }

    public fun saveQuickAdd(text: String) {
        val parsedDraft = QuickAddParser.parse(text, today.value)
        if (parsedDraft.title.isBlank()) return
        viewModelScope.launch {
            activities.save(
                ActivityDraft(
                    title = parsedDraft.title,
                    date = parsedDraft.date ?: today.value,
                    startMinuteOfDay = parsedDraft.time?.let { it.hour * 60 + it.minute },
                    durationMinutes = parsedDraft.durationMinutes ?: 30,
                    priority = parsedDraft.priority ?: 1,
                ),
            )
            draft.value = null
        }
    }

    public fun toggle(task: ActivityEntity) {
        viewModelScope.launch {
            if (task.status == ActivityStatus.DONE.name) activities.reopen(task.id) else activities.complete(task.id)
        }
    }

    private fun label(occurrence: OccasionOccurrence, locale: DayflowLocale): String =
        if (locale == DayflowLocale.AR) occurrence.definition.id else occurrence.definition.id
}

@Composable
public fun TodayRoute(onOpenPlanner: () -> Unit, viewModel: TodayViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val parsed by viewModel.parsed.collectAsStateWithLifecycle()
    var input by remember { mutableStateOf("") }

    SeasonalBackdrop {
        LazyColumn(modifier = Modifier.fillMaxSize()) {
            item {
                Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 24.dp)) {
                    Text(state.dateLabel, style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onBackground)
                    Text(
                        state.tripleLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.75f),
                        modifier = Modifier.padding(top = 6.dp),
                    )
                    if (state.occasion != null) {
                        Row(
                            modifier = Modifier.padding(top = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            AssistChip(onClick = onOpenPlanner, label = { Text(state.occasion.orEmpty()) })
                        }
                    }
                }
            }
            item {
                OutlinedTextField(
                    value = input,
                    onValueChange = {
                        input = it
                        viewModel.onQuickAddChanged(it)
                    },
                    label = { Text(stringResource(R.string.today_quick_add_label)) },
                    placeholder = { Text(stringResource(R.string.today_quick_add_hint)) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    singleLine = true,
                )
            }
            if (parsed != null) {
                item {
                    val preview = parsed ?: return@item
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = listOfNotNull(
                                preview.date?.let { DateText.shortDate(state.locale, it, state.numerals) },
                                preview.time?.let { DateText.time(state.locale, it, hour12 = true, numerals = state.numerals) },
                                preview.durationMinutes?.let { "${it}m" },
                            ).joinToString(" · "),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.75f),
                        )
                        Button(onClick = {
                            viewModel.saveQuickAdd(input)
                            input = ""
                        }) { Text(stringResource(R.string.today_quick_add_save)) }
                    }
                }
            }
            item {
                SectionHeader(
                    title = stringResource(R.string.today_section_tasks),
                    action = "${state.completed}/${state.total}",
                )
            }
            if (state.tasks.isEmpty()) {
                item {
                    EmptyState(
                        title = stringResource(R.string.today_empty_title),
                        body = stringResource(R.string.today_empty_body),
                        action = stringResource(R.string.today_empty_action),
                        onAction = onOpenPlanner,
                    )
                }
            } else {
                items(state.tasks, key = { it.id }) { task ->
                    TaskRow(
                        title = task.title,
                        timeLabel = task.startMinute?.let { minute ->
                            DateText.time(state.locale, com.dayflow.domain.calendar.TimeOfDay(minute / 60, minute % 60), hour12 = true, numerals = state.numerals)
                        },
                        done = task.status == ActivityStatus.DONE.name,
                        onToggle = { viewModel.toggle(task) },
                        supporting = task.notes,
                    )
                }
            }
            item {
                Text(
                    text = stringResource(R.string.today_footer),
                    style = MaterialTheme.typography.labelSmall,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.55f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                )
            }
        }
    }
}
