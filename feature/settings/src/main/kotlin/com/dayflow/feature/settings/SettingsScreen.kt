package com.dayflow.feature.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.dayflow.data.backup.BackupManager
import com.dayflow.data.settings.SettingsStore
import com.dayflow.designsystem.SeasonalBackdrop
import com.dayflow.domain.astro.PrayerMethod
import com.dayflow.domain.decor.DecorIntensity
import com.dayflow.domain.occasions.OccasionCatalogData
import com.dayflow.i18n.DayflowLocale
import com.dayflow.i18n.NumeralStyle
import com.dayflow.platform.permission.Capability
import com.dayflow.platform.permission.CapabilityGate
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import javax.inject.Inject
import com.dayflow.feature.settings.R

public data class SettingsUiState(
    public val locale: DayflowLocale = DayflowLocale.Default,
    public val numerals: NumeralStyle = NumeralStyle.LATIN,
    public val weekStart: DayOfWeek = DayOfWeek.SATURDAY,
    public val hour12: Boolean = true,
    public val hijriOffsetDays: Int = 0,
    public val prayerMethod: PrayerMethod = PrayerMethod.EGYPTIAN,
    public val decorIntensity: DecorIntensity = DecorIntensity.STANDARD,
    public val seasonalIcons: Boolean = false,
    public val notifications: Boolean = true,
    public val occasionNotifications: Boolean = true,
    public val quietStart: Int = 22 * 60 + 30,
    public val quietEnd: Int = 7 * 60,
    public val capabilities: List<Pair<Capability, Boolean>> = emptyList(),
    public val catalogVersion: String = OccasionCatalogData.catalogVersion,
    public val backupMessage: String? = null,
)

@HiltViewModel
public class SettingsViewModel @Inject constructor(
    private val settings: SettingsStore,
    private val capabilities: CapabilityGate,
    private val backups: BackupManager,
) : ViewModel() {

    private val _state = MutableStateFlow(SettingsUiState())
    public val state: StateFlow<SettingsUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            settings.flow.collect { snapshot ->
                _state.value = SettingsUiState(
                    locale = snapshot.locale,
                    numerals = snapshot.numerals,
                    weekStart = snapshot.weekStart,
                    hour12 = snapshot.hour12,
                    hijriOffsetDays = snapshot.hijriOffsetDays,
                    prayerMethod = snapshot.prayerMethod,
                    decorIntensity = snapshot.decorIntensity,
                    seasonalIcons = snapshot.seasonalIcons,
                    notifications = snapshot.notificationsEnabled,
                    occasionNotifications = snapshot.occasionNotifications,
                    quietStart = snapshot.quietHoursStart,
                    quietEnd = snapshot.quietHoursEnd,
                    capabilities = capabilities.statuses().map { it.capability to it.granted },
                    backupMessage = _state.value.backupMessage,
                )
            }
        }
    }

    public fun setLocale(locale: DayflowLocale) = viewModelScope.launch { settings.setLocale(locale.tag) }
    public fun setNumerals(style: NumeralStyle) = viewModelScope.launch { settings.setNumerals(style) }
    public fun setWeekStart(day: DayOfWeek) = viewModelScope.launch { settings.setWeekStart(day) }
    public fun setHour12(enabled: Boolean) = viewModelScope.launch { settings.setHour12(enabled) }
    public fun setHijriOffset(days: Int) = viewModelScope.launch { settings.setHijriOffset(days) }
    public fun setPrayerMethod(method: PrayerMethod) = viewModelScope.launch { settings.setPrayerMethod(method) }
    public fun setDecorIntensity(intensity: DecorIntensity) = viewModelScope.launch { settings.setDecorIntensity(intensity) }
    public fun setSeasonalIcons(enabled: Boolean) = viewModelScope.launch { settings.setSeasonalIcons(enabled) }
    public fun setNotifications(enabled: Boolean) = viewModelScope.launch { settings.setNotificationsEnabled(enabled) }
    public fun setOccasionNotifications(enabled: Boolean) = viewModelScope.launch { settings.setOccasionNotifications(enabled) }
    public fun setQuietHours(start: Int, end: Int) = viewModelScope.launch { settings.setQuietHours(start, end) }

    public fun refreshCapabilities() {
        _state.value = _state.value.copy(capabilities = capabilities.statuses().map { it.capability to it.granted })
    }

    public fun capabilityIntent(capability: Capability): android.content.Intent = capabilities.settingsIntent(capability)

    public fun exportBackup(output: java.io.OutputStream) {
        viewModelScope.launch {
            val result = runCatching { backups.exportTo(output, "1.0.0") }
            _state.value = _state.value.copy(
                backupMessage = if (result.isSuccess) {
                    "Backup written: ${result.getOrNull()?.payload?.totalRows ?: 0} rows."
                } else {
                    "Backup failed: ${result.exceptionOrNull()?.message}"
                },
            )
        }
    }

    public fun importBackup(input: java.io.InputStream) {
        viewModelScope.launch {
            val result = backups.importFrom(input, "1.0.0")
            _state.value = _state.value.copy(backupMessage = result.message)
        }
    }
}

@Composable
public fun SettingsRoute(viewModel: SettingsViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            context.contentResolver.openOutputStream(uri)?.use(viewModel::exportBackup)
        }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            context.contentResolver.openInputStream(uri)?.use(viewModel::importBackup)
        }
    }

    SeasonalBackdrop {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item { Text(stringResource(R.string.settings_title), style = MaterialTheme.typography.headlineMedium) }
            item { SettingsCard(stringResource(R.string.settings_language)) {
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
                    NumeralStyle.entries.forEach { style ->
                        FilterChip(
                            selected = state.numerals == style,
                            onClick = { viewModel.setNumerals(style) },
                            label = { Text(stringResource(if (style == NumeralStyle.LATIN) R.string.settings_numerals_latin else R.string.settings_numerals_arabic)) },
                        )
                    }
                }
            } }
            item { SettingsCard(stringResource(R.string.settings_time)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY, DayOfWeek.MONDAY).forEach { day ->
                        FilterChip(
                            selected = state.weekStart == day,
                            onClick = { viewModel.setWeekStart(day) },
                            label = { Text(day.name.take(3)) },
                        )
                    }
                }
                LabeledSwitch(stringResource(R.string.settings_hour12), state.hour12, viewModel::setHour12)
            } }
            item { SettingsCard(stringResource(R.string.settings_hijri)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    Text("-1")
                    listOf(-1, 0, 1).forEach { offset ->
                        FilterChip(
                            selected = state.hijriOffsetDays == offset,
                            onClick = { viewModel.setHijriOffset(offset) },
                            label = { Text("${offset}m") },
                        )
                    }
                    Text("+1")
                }
                Text(
                    stringResource(R.string.settings_hijri_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } }
            item { SettingsCard(stringResource(R.string.settings_prayer)) {
                PrayerMethod.entries.take(6).chunked(3).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEach { method ->
                            FilterChip(
                                selected = state.prayerMethod == method,
                                onClick = { viewModel.setPrayerMethod(method) },
                                label = { Text(method.name.lowercase().replace('_', ' ')) },
                            )
                        }
                    }
                }
            } }
            item { SettingsCard(stringResource(R.string.settings_seasons)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DecorIntensity.entries.forEach { intensity ->
                        FilterChip(
                            selected = state.decorIntensity == intensity,
                            onClick = { viewModel.setDecorIntensity(intensity) },
                            label = { Text(intensity.name.lowercase()) },
                        )
                    }
                }
                LabeledSwitch(stringResource(R.string.settings_seasonal_icons), state.seasonalIcons, viewModel::setSeasonalIcons)
            } }
            item { SettingsCard(stringResource(R.string.settings_notifications)) {
                LabeledSwitch(stringResource(R.string.settings_notifications_all), state.notifications, viewModel::setNotifications)
                LabeledSwitch(stringResource(R.string.settings_notifications_occasions), state.occasionNotifications, viewModel::setOccasionNotifications)
                Text(
                    text = stringResource(R.string.settings_quiet_hours, "%02d:%02d".format(state.quietStart / 60, state.quietStart % 60), "%02d:%02d".format(state.quietEnd / 60, state.quietEnd % 60)),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } }
            item { SettingsCard(stringResource(R.string.settings_capabilities)) {
                state.capabilities.forEach { (capability, granted) ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                    ) {
                        Text(
                            text = capability.name.lowercase().replace('_', ' '),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        if (granted) {
                            Text(stringResource(R.string.settings_granted), color = MaterialTheme.colorScheme.primary)
                        } else {
                            TextButton(onClick = {
                                context.startActivity(viewModel.capabilityIntent(capability))
                            }) { Text(stringResource(R.string.settings_fix)) }
                        }
                    }
                }
                TextButton(onClick = { viewModel.refreshCapabilities() }) {
                    Text(stringResource(R.string.settings_refresh))
                }
            } }
            item { SettingsCard(stringResource(R.string.settings_backup)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = { exportLauncher.launch("dayflow-backup.dayflow") }) {
                        Text(stringResource(R.string.settings_export))
                    }
                    TextButton(onClick = { importLauncher.launch(arrayOf("application/json")) }) {
                        Text(stringResource(R.string.settings_import))
                    }
                }
                state.backupMessage?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall)
                }
            } }
            item { SettingsCard(stringResource(R.string.settings_about)) {
                Text(
                    text = stringResource(R.string.settings_catalog_version, state.catalogVersion),
                    style = MaterialTheme.typography.bodySmall,
                )
                Text(
                    text = stringResource(R.string.settings_privacy),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } }
        }
    }
}

@Composable
private fun SettingsCard(title: String, content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            content()
        }
    }
}

@Composable
private fun LabeledSwitch(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
