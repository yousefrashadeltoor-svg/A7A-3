package com.dayflow.feature.review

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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.dayflow.data.repo.ReviewRepository
import com.dayflow.data.settings.SettingsStore
import com.dayflow.designsystem.ScoreRing
import com.dayflow.designsystem.SeasonalBackdrop
import com.dayflow.domain.review.DataSufficiency
import com.dayflow.domain.review.NarrativeLocale
import com.dayflow.domain.review.ReviewInsight
import com.dayflow.domain.review.ReviewPeriod
import com.dayflow.domain.review.ReviewPeriodKind
import com.dayflow.domain.review.ReviewReport
import com.dayflow.i18n.DayflowLocale
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import javax.inject.Inject
import com.dayflow.feature.review.R

public data class ReviewUiState(
    public val loading: Boolean = true,
    public val report: ReviewReport? = null,
    public val locale: DayflowLocale = DayflowLocale.Default,
    public val periodKind: ReviewPeriodKind = ReviewPeriodKind.WEEKLY,
    public val error: String? = null,
)

@HiltViewModel
public class ReviewViewModel @Inject constructor(
    private val repository: ReviewRepository,
    private val settings: SettingsStore,
) : ViewModel() {

    private val _state = MutableStateFlow(ReviewUiState())
    public val state: StateFlow<ReviewUiState> = _state.asStateFlow()

    init {
        generate(ReviewPeriodKind.WEEKLY)
    }

    public fun generate(kind: ReviewPeriodKind) {
        viewModelScope.launch {
            _state.value = _state.value.copy(loading = true, error = null, periodKind = kind)
            runCatching {
                val snapshot = settings.flow.first()
                val period = periodFor(kind, LocalDate.now(), snapshot.weekStart)
                val report = repository.buildReport(period, snapshot.wakingMinutesPerDay, snapshot.reviewTone)
                _state.value = ReviewUiState(
                    loading = false,
                    report = report,
                    locale = snapshot.locale,
                    periodKind = kind,
                )
            }.onFailure { failure ->
                _state.value = _state.value.copy(
                    loading = false,
                    error = failure.message ?: "The review could not be generated.",
                )
            }
        }
    }

    private fun periodFor(kind: ReviewPeriodKind, today: LocalDate, weekStart: DayOfWeek): ReviewPeriod = when (kind) {
        ReviewPeriodKind.DAILY -> ReviewPeriod(kind, today, today)
        ReviewPeriodKind.WEEKLY -> {
            val offset = (today.dayOfWeek.value - weekStart.value + 7) % 7
            val start = today.minusDays(offset.toLong())
            ReviewPeriod(kind, start, start.plusDays(6))
        }
        ReviewPeriodKind.MONTHLY -> ReviewPeriod(kind, today.withDayOfMonth(1), today.withDayOfMonth(today.lengthOfMonth()))
        ReviewPeriodKind.YEARLY -> ReviewPeriod(kind, today.withDayOfYear(1), today.withDayOfYear(today.lengthOfYear()))
    }
}

@Composable
public fun ReviewRoute(viewModel: ReviewViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    SeasonalBackdrop {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Text(stringResource(R.string.review_title), style = MaterialTheme.typography.headlineMedium)
                Row(
                    modifier = Modifier.padding(top = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ReviewPeriodKind.entries.forEach { kind ->
                        FilterChip(
                            selected = state.periodKind == kind,
                            onClick = { viewModel.generate(kind) },
                            label = { Text(periodLabel(kind)) },
                        )
                    }
                }
            }
            val report = state.report
            if (state.loading) {
                item { Text(stringResource(R.string.review_loading), style = MaterialTheme.typography.bodyMedium) }
            } else if (state.error != null) {
                item {
                    Text(
                        text = stringResource(R.string.review_error, state.error.orEmpty()),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            } else if (report != null) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            ScoreRing(report.scores.composite, stringResource(R.string.review_score))
                            Column {
                                ScoreLine(stringResource(R.string.review_consistency), report.scores.consistency)
                                ScoreLine(stringResource(R.string.review_followthrough), report.scores.followThrough)
                                ScoreLine(stringResource(R.string.review_focus), report.scores.focus)
                                ScoreLine(stringResource(R.string.review_balance), report.scores.balance)
                                ScoreLine(stringResource(R.string.review_wellbeing), report.scores.wellbeing)
                            }
                        }
                    }
                }
                item {
                    Text(
                        text = stringResource(R.string.review_days, report.metrics.daysWithData, report.period.days),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f),
                    )
                }
                if (report.metrics.dataSufficiency == DataSufficiency.INSUFFICIENT) {
                    item { Text(stringResource(R.string.review_insufficient), style = MaterialTheme.typography.bodyMedium) }
                } else {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = report.narrative.getValue(
                                    if (state.locale == DayflowLocale.AR) NarrativeLocale.AR else NarrativeLocale.EN,
                                ),
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier.padding(16.dp),
                            )
                        }
                    }
                    item { InsightList(stringResource(R.string.review_strengths), report.strengths, state.locale) }
                    item { InsightList(stringResource(R.string.review_improve), report.improvements, state.locale) }
                    item {
                        Text(
                            text = if (state.locale == DayflowLocale.AR) {
                                "تركيزك القادم: ${report.focus.suggestedTaskTitleAr}"
                            } else {
                                "Next focus: ${report.focus.suggestedTaskTitleEn}"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier.padding(vertical = 8.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ScoreLine(label: String, value: Double) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 1.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, style = MaterialTheme.typography.labelMedium)
        Text("${value.toInt()}", style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
private fun InsightList(title: String, insights: List<ReviewInsight>, locale: DayflowLocale) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(title, style = MaterialTheme.typography.titleSmall)
        if (insights.isEmpty()) {
            Text(
                text = if (locale == DayflowLocale.AR) "لا توجد ملاحظة في هذه الفترة." else "Nothing to report for this period.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
            )
        }
        insights.forEach { insight ->
            Text(
                text = "• ${insight.phraseKey} (${insight.primaryMetric ?: ""})",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.8f),
            )
        }
    }
}

@Composable
private fun periodLabel(kind: ReviewPeriodKind): String = when (kind) {
    ReviewPeriodKind.DAILY -> stringResource(R.string.review_period_daily)
    ReviewPeriodKind.WEEKLY -> stringResource(R.string.review_period_weekly)
    ReviewPeriodKind.MONTHLY -> stringResource(R.string.review_period_monthly)
    ReviewPeriodKind.YEARLY -> stringResource(R.string.review_period_yearly)
}
