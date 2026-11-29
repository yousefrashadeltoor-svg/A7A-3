package com.dayflow.feature.onboarding

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.dayflow.data.settings.SettingsStore
import com.dayflow.designsystem.SeasonalBackdrop
import com.dayflow.domain.astro.PrayerMethod
import com.dayflow.i18n.DayflowLocale
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject
import com.dayflow.feature.onboarding.R
import android.content.Context

public data class OnboardingState(
    public val step: Int = 0,
    public val locale: DayflowLocale = DayflowLocale.Default,
    public val prayerMethod: PrayerMethod = PrayerMethod.EGYPTIAN,
    public val numeralsArabic: Boolean = false,
)

@HiltViewModel
public class OnboardingViewModel @Inject constructor(
    private val settings: SettingsStore,
    @ApplicationContext private val context: Context,
) : ViewModel() {

    private val _state = MutableStateFlow(OnboardingState())
    public val state: StateFlow<OnboardingState> = _state.asStateFlow()

    public fun setLocale(locale: DayflowLocale) {
        _state.value = _state.value.copy(locale = locale)
        viewModelScope.launch { settings.setLocale(locale.tag) }
    }

    public fun setNumerals(arabic: Boolean) {
        _state.value = _state.value.copy(numeralsArabic = arabic)
        viewModelScope.launch {
            settings.setNumerals(if (arabic) com.dayflow.i18n.NumeralStyle.ARABIC_INDIC else com.dayflow.i18n.NumeralStyle.LATIN)
        }
    }

    public fun setPrayerMethod(method: PrayerMethod) {
        _state.value = _state.value.copy(prayerMethod = method)
        viewModelScope.launch { settings.setPrayerMethod(method) }
    }

    public fun next() {
        _state.value = _state.value.copy(step = (_state.value.step + 1).coerceAtMost(2))
    }

    public fun back() {
        _state.value = _state.value.copy(step = (_state.value.step - 1).coerceAtLeast(0))
    }

    public fun finish(onDone: () -> Unit) {
        viewModelScope.launch {
            settings.setOnboardingDone()
            onDone()
        }
    }

    public fun notificationSettingsIntent(): android.content.Intent =
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            android.content.Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, context.packageName)
                .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
        } else {
            android.content.Intent(android.provider.Settings.ACTION_SETTINGS)
                .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
        }
}

@Composable
public fun OnboardingRoute(onFinished: () -> Unit, viewModel: OnboardingViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var method by remember { mutableStateOf(state.prayerMethod) }

    SeasonalBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(stringResource(R.string.onboarding_title), style = MaterialTheme.typography.headlineMedium)
            Text(
                text = stringResource(R.string.onboarding_step, state.step + 1, 3),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            when (state.step) {
                0 -> {
                    Text(stringResource(R.string.onboarding_language_body), style = MaterialTheme.typography.bodyLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DayflowLocale.entries.forEach { locale ->
                            FilterChip(
                                selected = state.locale == locale,
                                onClick = { viewModel.setLocale(locale) },
                                label = { Text(if (locale == DayflowLocale.AR) "العربية" else "English") },
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = !state.numeralsArabic,
                            onClick = { viewModel.setNumerals(false) },
                            label = { Text("1 2 3") },
                        )
                        FilterChip(
                            selected = state.numeralsArabic,
                            onClick = { viewModel.setNumerals(true) },
                            label = { Text("١ ٢ ٣") },
                        )
                    }
                }
                1 -> {
                    Text(stringResource(R.string.onboarding_prayer_body), style = MaterialTheme.typography.bodyLarge)
                    PrayerMethod.entries.take(6).chunked(2).forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            row.forEach { option ->
                                FilterChip(
                                    selected = method == option,
                                    onClick = {
                                        method = option
                                        viewModel.setPrayerMethod(option)
                                    },
                                    label = { Text(option.name.lowercase().replace('_', ' ')) },
                                )
                            }
                        }
                    }
                    Text(
                        stringResource(R.string.onboarding_prayer_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                else -> {
                    Text(stringResource(R.string.onboarding_notifications_body), style = MaterialTheme.typography.bodyLarge)
                    Text(
                        stringResource(R.string.onboarding_notifications_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    TextButton(onClick = {
                        val context = androidx.compose.ui.platform.LocalContext.current
                        context.startActivity(viewModel.notificationSettingsIntent())
                    }) { Text(stringResource(R.string.onboarding_open_settings)) }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                if (state.step > 0) {
                    TextButton(onClick = viewModel::back) { Text(stringResource(R.string.onboarding_back)) }
                } else {
                    Text("")
                }
                Button(onClick = {
                    if (state.step < 2) viewModel.next() else viewModel.finish(onFinished)
                }) {
                    Text(stringResource(if (state.step < 2) R.string.onboarding_next else R.string.onboarding_begin))
                }
            }
        }
    }
}
