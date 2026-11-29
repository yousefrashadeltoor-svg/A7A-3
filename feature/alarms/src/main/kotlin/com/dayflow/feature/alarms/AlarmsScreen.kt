package com.dayflow.feature.alarms

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.dayflow.data.db.AlarmEntity
import com.dayflow.data.repo.AlarmDraft
import com.dayflow.data.repo.AlarmRepository
import com.dayflow.data.settings.SettingsStore
import com.dayflow.designsystem.EmptyState
import com.dayflow.designsystem.SeasonalBackdrop
import com.dayflow.domain.calendar.TimeOfDay
import com.dayflow.domain.recurrence.RecurrenceRule
import com.dayflow.i18n.DateText
import com.dayflow.i18n.DayflowLocale
import com.dayflow.i18n.NumeralStyle
import com.dayflow.platform.alarm.AlarmScheduling
import com.dayflow.platform.permission.Capability
import com.dayflow.platform.permission.CapabilityGate
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import javax.inject.Inject
import com.dayflow.feature.alarms.R

public data class AlarmListItem(
    public val id: String,
    public val label: String,
    public val time: String,
    public val enabled: Boolean,
    public val recurrence: String,
)

public data class AlarmsState(
    public val items: List<AlarmListItem> = emptyList(),
    public val nextTrigger: String? = null,
    public val exactAlarmMissing: Boolean = false,
    public val locale: DayflowLocale = DayflowLocale.Default,
    public val numerals: NumeralStyle = NumeralStyle.LATIN,
)

@HiltViewModel
public class AlarmsViewModel @Inject constructor(
    private val repository: AlarmRepository,
    private val scheduling: AlarmScheduling,
    private val settings: SettingsStore,
    private val capabilities: CapabilityGate,
) : ViewModel() {

    private val nextTrigger = MutableStateFlow<Instant?>(null)
    private val _state = MutableStateFlow(AlarmsState())
    public val state: StateFlow<AlarmsState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            combine(repository.observeAll(), settings.flow, nextTrigger) { alarms, snapshot, next ->
                AlarmsState(
                    items = alarms.map { alarm ->
                        AlarmListItem(
                            id = alarm.id,
                            label = alarm.label,
                            time = DateText.time(
                                snapshot.locale,
                                TimeOfDay(alarm.hour, alarm.minute),
                                snapshot.hour12,
                                snapshot.numerals,
                            ),
                            enabled = alarm.enabled,
                            recurrence = recurrenceLabel(alarm.recurrenceJson, snapshot.locale),
                        )
                    },
                    nextTrigger = next?.let { instant ->
                        val local = instant.atZone(snapshot.zone)
                        DateText.time(
                            snapshot.locale,
                            TimeOfDay(local.hour, local.minute),
                            snapshot.hour12,
                            snapshot.numerals,
                        ) + " · " + DateText.weekday(snapshot.locale, local.dayOfWeek)
                    },
                    exactAlarmMissing = !capabilities.isGranted(Capability.EXACT_ALARMS),
                    locale = snapshot.locale,
                    numerals = snapshot.numerals,
                )
            }.collect { _state.value = it }
        }
        refreshSchedule()
    }

    public fun refreshSchedule() {
        viewModelScope.launch {
            val result = scheduling.reconcileAll()
            nextTrigger.value = result.next
            _state.value = _state.value.copy(exactAlarmMissing = result.exactAlarmPermissionMissing)
        }
    }

    public fun setEnabled(id: String, enabled: Boolean) {
        viewModelScope.launch {
            repository.setEnabled(id, enabled)
            refreshSchedule()
        }
    }

    public fun create(hour: Int, minute: Int, label: String, repeatDaily: Boolean) {
        viewModelScope.launch {
            repository.save(
                AlarmDraft(
                    label = label,
                    hour = hour,
                    minute = minute,
                    recurrence = if (repeatDaily) {
                        RecurrenceRule.Daily(1)
                    } else {
                        RecurrenceRule.Once(java.time.LocalDate.now().plusDays(1))
                    },
                ),
            )
            refreshSchedule()
        }
    }

    public fun delete(id: String) {
        viewModelScope.launch {
            repository.delete(id)
            refreshSchedule()
        }
    }

    private fun recurrenceLabel(json: String, locale: DayflowLocale): String {
        val spec = runCatching { com.dayflow.data.schedule.RecurrenceCodec.decodeSpec(json) }.getOrNull() ?: return ""
        return when (spec.recurrence) {
            is RecurrenceRule.Daily -> if (locale == DayflowLocale.AR) "كل يوم" else "Every day"
            is RecurrenceRule.Weekly -> if (locale == DayflowLocale.AR) "أيام محددة" else "Selected days"
            is RecurrenceRule.Once -> if (locale == DayflowLocale.AR) "مرة واحدة" else "Once"
            else -> if (locale == DayflowLocale.AR) "متكرر" else "Repeating"
        }
    }
}

@Composable
public fun AlarmsRoute(viewModel: AlarmsViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var showEditor by remember { mutableStateOf(false) }
    var hour by remember { mutableStateOf("7") }
    var minute by remember { mutableStateOf("00") }
    var label by remember { mutableStateOf("") }
    var repeatDaily by remember { mutableStateOf(true) }

    SeasonalBackdrop {
        androidx.compose.material3.Scaffold(
            containerColor = androidx.compose.ui.graphics.Color.Transparent,
            floatingActionButton = {
                ExtendedFloatingActionButton(onClick = { showEditor = true }) {
                    Text(stringResource(R.string.alarms_add))
                }
            },
        ) { padding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
            ) {
                item {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text(stringResource(R.string.alarms_title), style = MaterialTheme.typography.headlineMedium)
                        Text(
                            text = state.nextTrigger?.let { stringResource(R.string.alarms_next, it) }
                                ?: stringResource(R.string.alarms_none),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.75f),
                            modifier = Modifier.padding(top = 6.dp),
                        )
                        if (state.exactAlarmMissing) {
                            Text(
                                text = stringResource(R.string.alarms_permission_missing),
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(top = 8.dp),
                            )
                        }
                    }
                }
                if (state.items.isEmpty()) {
                    item {
                        EmptyState(
                            title = stringResource(R.string.alarms_empty_title),
                            body = stringResource(R.string.alarms_empty_body),
                            action = null,
                            onAction = null,
                        )
                    }
                } else {
                    items(state.items, key = { it.id }) { item ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 4.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column {
                                    Text(item.time, style = MaterialTheme.typography.headlineSmall)
                                    if (item.label.isNotBlank()) {
                                        Text(item.label, style = MaterialTheme.typography.bodyMedium)
                                    }
                                    Text(
                                        item.recurrence,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Switch(checked = item.enabled, onCheckedChange = { viewModel.setEnabled(item.id, it) })
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditor) {
        AlertDialog(
            onDismissRequest = { showEditor = false },
            title = { Text(stringResource(R.string.alarms_new)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = hour,
                            onValueChange = { hour = it.filter(Char::isDigit).take(2) },
                            label = { Text(stringResource(R.string.alarms_hour)) },
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = minute,
                            onValueChange = { minute = it.filter(Char::isDigit).take(2) },
                            label = { Text(stringResource(R.string.alarms_minute)) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    OutlinedTextField(
                        value = label,
                        onValueChange = { label = it },
                        label = { Text(stringResource(R.string.alarms_label)) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Switch(checked = repeatDaily, onCheckedChange = { repeatDaily = it })
                        Text(
                            text = stringResource(R.string.alarms_repeat_daily),
                            modifier = Modifier.padding(start = 12.dp),
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val parsedHour = hour.toIntOrNull()
                    val parsedMinute = minute.toIntOrNull()
                    if (parsedHour != null && parsedMinute != null && parsedHour in 0..23 && parsedMinute in 0..59) {
                        viewModel.create(parsedHour, parsedMinute, label, repeatDaily)
                        showEditor = false
                    }
                }) { Text(stringResource(R.string.alarms_save)) }
            },
            dismissButton = {
                TextButton(onClick = { showEditor = false }) { Text(stringResource(R.string.alarms_cancel)) }
            },
        )
    }
}
