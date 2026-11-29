package com.dayflow.feature.library

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import com.dayflow.data.db.JournalEntryEntity
import com.dayflow.data.db.NoteEntity
import com.dayflow.data.db.SoundAssignmentEntity
import com.dayflow.data.settings.SettingsStore
import com.dayflow.designsystem.SeasonalBackdrop
import com.dayflow.domain.seasons.SeasonCatalogData
import com.dayflow.domain.themes.ThemeCatalogData
import com.dayflow.domain.themes.ThemeSpec
import com.dayflow.i18n.DayflowLocale
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject
import com.dayflow.feature.library.R

public enum class LibraryTab { NOTES, JOURNAL, THEMES, SEASONS }

public data class LibraryState(
    public val tab: LibraryTab = LibraryTab.NOTES,
    public val notes: List<NoteEntity> = emptyList(),
    public val todayEntry: JournalEntryEntity? = null,
    public val themes: List<ThemeSpec> = ThemeCatalogData.themes,
    public val selectedThemeId: String = ThemeCatalogData.defaultTheme.id,
    public val locale: DayflowLocale = DayflowLocale.Default,
    public val sounds: List<SoundAssignmentEntity> = emptyList(),
)

@HiltViewModel
public class LibraryViewModel @Inject constructor(
    private val notesDao: com.dayflow.data.db.NoteDao,
    private val journalDao: com.dayflow.data.db.JournalDao,
    private val soundDao: com.dayflow.data.db.SoundDao,
    private val settings: SettingsStore,
) : ViewModel() {

    private val tab = MutableStateFlow(LibraryTab.NOTES)
    private val today = LocalDate.now()

    public val state: StateFlow<LibraryState> = combine(
        tab,
        notesDao.observeAll(),
        settings.flow,
    ) { currentTab, notes, snapshot ->
        LibraryState(
            tab = currentTab,
            notes = notes,
            todayEntry = runCatching { journalDao.forDay(today.toEpochDay()) }.getOrNull(),
            selectedThemeId = snapshot.themeId,
            locale = snapshot.locale,
            sounds = runCatching { soundDao.all() }.getOrDefault(emptyList()),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LibraryState())

    public fun selectTab(value: LibraryTab) {
        tab.value = value
    }

    public fun addNote(title: String, body: String) {
        if (title.isBlank() && body.isBlank()) return
        viewModelScope.launch {
            val now = Instant.now()
            notesDao.upsert(
                NoteEntity(
                    id = UUID.randomUUID().toString(),
                    title = title.ifBlank { body.take(40) },
                    body = body,
                    pinned = false,
                    colorKey = "default",
                    createdAt = now,
                    updatedAt = now,
                    deletedAt = null,
                ),
            )
        }
    }

    public fun saveJournal(body: String, mood: Int?) {
        viewModelScope.launch {
            val now = Instant.now()
            val existing = journalDao.forDay(today.toEpochDay())
            journalDao.upsert(
                JournalEntryEntity(
                    id = existing?.id ?: UUID.randomUUID().toString(),
                    dateEpochDay = today.toEpochDay(),
                    body = body,
                    moodScore = mood,
                    energyScore = existing?.energyScore,
                    gratitude = existing?.gratitude,
                    createdAt = existing?.createdAt ?: now,
                    updatedAt = now,
                ),
            )
        }
    }

    public fun selectTheme(themeId: String) {
        viewModelScope.launch { settings.setTheme(themeId) }
    }
}

@Composable
public fun LibraryRoute(viewModel: LibraryViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    SeasonalBackdrop {
        Column(modifier = Modifier.fillMaxSize()) {
            Text(
                text = stringResource(R.string.library_title),
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                LibraryTab.entries.forEach { tab ->
                    FilterChip(
                        selected = state.tab == tab,
                        onClick = { viewModel.selectTab(tab) },
                        label = { Text(stringResource(tab.labelRes())) },
                    )
                }
            }
            when (state.tab) {
                LibraryTab.NOTES -> NotesTab(state, viewModel)
                LibraryTab.JOURNAL -> JournalTab(state, viewModel)
                LibraryTab.THEMES -> ThemesTab(state, viewModel)
                LibraryTab.SEASONS -> SeasonsTab(state)
            }
        }
    }
}

private fun LibraryTab.labelRes(): Int = when (this) {
    LibraryTab.NOTES -> R.string.library_notes
    LibraryTab.JOURNAL -> R.string.library_journal
    LibraryTab.THEMES -> R.string.library_themes
    LibraryTab.SEASONS -> R.string.library_seasons
}

@Composable
private fun NotesTab(state: LibraryState, viewModel: LibraryViewModel) {
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    Column(modifier = Modifier.fillMaxSize()) {
        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text(stringResource(R.string.library_note_title)) },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            singleLine = true,
        )
        OutlinedTextField(
            value = body,
            onValueChange = { body = it },
            label = { Text(stringResource(R.string.library_note_body)) },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            minLines = 2,
        )
        TextButton(
            onClick = {
                viewModel.addNote(title, body)
                title = ""
                body = ""
            },
            modifier = Modifier.padding(horizontal = 16.dp),
        ) { Text(stringResource(R.string.library_note_save)) }
        LazyColumn(modifier = Modifier.fillMaxSize()) {
            items(state.notes, key = { it.id }) { note ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(note.title, style = MaterialTheme.typography.titleSmall)
                        if (note.body.isNotBlank()) {
                            Text(
                                note.body,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun JournalTab(state: LibraryState, viewModel: LibraryViewModel) {
    var body by remember { mutableStateOf(state.todayEntry?.body.orEmpty()) }
    var mood by remember { mutableStateOf(state.todayEntry?.moodScore) }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(stringResource(R.string.library_journal_today), style = MaterialTheme.typography.titleMedium)
        OutlinedTextField(
            value = body,
            onValueChange = { body = it },
            label = { Text(stringResource(R.string.library_journal_prompt)) },
            modifier = Modifier.fillMaxWidth(),
            minLines = 5,
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
        ) {
            (1..5).forEach { score ->
                FilterChip(
                    selected = mood == score,
                    onClick = { mood = score },
                    label = { Text(score.toString()) },
                )
            }
        }
        TextButton(onClick = { viewModel.saveJournal(body, mood) }) {
            Text(stringResource(R.string.library_journal_save))
        }
    }
}

@Composable
private fun ThemesTab(state: LibraryState, viewModel: LibraryViewModel) {
    LazyColumn(modifier = Modifier.fillMaxSize()) {
        items(state.themes, key = { it.id }) { theme ->
            val selected = theme.id == state.selectedThemeId
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (selected) {
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                    } else {
                        MaterialTheme.colorScheme.surface
                    },
                ),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp)
                        .clickable { viewModel.selectTheme(theme.id) },
                ) {
                    Text(theme.id.replace('_', ' '), style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = "${theme.family.name} · ${theme.material.name} · ${theme.shape.name} · ${theme.typography.name}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun SeasonsTab(state: LibraryState) {
    LazyColumn(modifier = Modifier.fillMaxSize()) {
        items(SeasonCatalogData.seasons, key = { it.id }) { season ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(season.id.replace('_', ' '), style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = "${season.tier.name} · ${if (season.enabledByDefault) "on" else "off"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
