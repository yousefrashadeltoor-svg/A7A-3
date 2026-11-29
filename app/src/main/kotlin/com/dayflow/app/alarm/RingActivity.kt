package com.dayflow.app.alarm

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.dayflow.app.LocaleController
import com.dayflow.data.repo.AlarmRepository
import com.dayflow.data.settings.SettingsStore
import com.dayflow.designsystem.DayflowTheme
import com.dayflow.i18n.DayflowLocale
import dagger.hilt.android.AndroidEntryPoint
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * The ring screen.
 *
 * Shown over the lock screen with the screen turned on, because an alarm clock that requires the user
 * to unlock before it can be dismissed is not an alarm clock. Buttons are large and the snooze action
 * is the primary one, which is the documented behaviour users expect from a clock.
 */
@AndroidEntryPoint
public class RingActivity : ComponentActivity() {

    override fun attachBaseContext(newBase: android.content.Context) {
        super.attachBaseContext(newBase)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(
            WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON or
                WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED,
        )
        setContent {
            val viewModel: RingViewModel = hiltViewModel()
            val state by viewModel.state.collectAsStateWithLifecycle()
            DayflowTheme(locale = state.locale) {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(state.timeLabel, style = MaterialTheme.typography.displayLarge)
                        Text(
                            text = state.label.ifBlank { "DAYFLOW" },
                            style = MaterialTheme.typography.headlineSmall,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(top = 8.dp),
                        )
                        if (state.alarmStreamSilent) {
                            Text(
                                text = state.silentHint,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.error,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(top = 24.dp),
                            )
                        }
                        Button(
                            onClick = { viewModel.snooze(); finish() },
                            enabled = state.canSnooze,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 48.dp, bottom = 12.dp),
                        ) {
                            Text(state.snoozeLabel)
                        }
                        OutlinedButton(
                            onClick = { viewModel.dismiss(); finish() },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onBackground),
                        ) {
                            Text(state.dismissLabel)
                        }
                    }
                }
            }
            LaunchedEffect(Unit) { viewModel.load(intent.getStringExtra(AlarmIntents.ExtraAlarmId)) }
        }
    }
}

public data class RingUiState(
    public val alarmId: String? = null,
    public val timeLabel: String = "",
    public val label: String = "",
    public val canSnooze: Boolean = true,
    public val alarmStreamSilent: Boolean = false,
    public val locale: DayflowLocale = DayflowLocale.Default,
    public val silentHint: String = "The alarm volume is muted on this device.",
    public val snoozeLabel: String = "Snooze",
    public val dismissLabel: String = "Dismiss",
)

@HiltViewModel
public class RingViewModel @Inject constructor(
    private val repository: AlarmRepository,
    private val coordinator: AlarmCoordinator,
    private val settings: SettingsStore,
) : ViewModel() {

    private val _state = MutableStateFlow(RingUiState())
    public val state: StateFlow<RingUiState> = _state.asStateFlow()

    public fun load(alarmId: String?) {
        if (alarmId == null) return
        viewModelScope.launch {
            val alarm = repository.byId(alarmId) ?: return@launch
            val snapshot = settings.snapshot()
            _state.value = RingUiState(
                alarmId = alarm.id,
                timeLabel = "%02d:%02d".format(alarm.hour, alarm.minute),
                label = alarm.label,
                canSnooze = alarm.maxSnoozes > 0 && alarm.snoozeMinutes > 0,
                locale = snapshot.locale,
                snoozeLabel = if (snapshot.locale == DayflowLocale.AR) "تأجيل ${alarm.snoozeMinutes} دقائق" else "Snooze ${alarm.snoozeMinutes} min",
                dismissLabel = if (snapshot.locale == DayflowLocale.AR) "إيقاف" else "Dismiss",
                silentHint = if (snapshot.locale == DayflowLocale.AR) {
                    "صوت المنبه مكتوم على هذا الجهاز."
                } else {
                    "The alarm volume is muted on this device."
                },
            )
        }
    }

    public fun snooze() {
        val alarmId = _state.value.alarmId ?: return
        viewModelScope.launch {
            val alarm = repository.byId(alarmId) ?: return@launch
            coordinator.snooze(alarmId, alarm.snoozeMinutes)
        }
    }

    public fun dismiss() {
        val alarmId = _state.value.alarmId ?: return
        viewModelScope.launch { coordinator.dismiss(alarmId) }
    }
}
