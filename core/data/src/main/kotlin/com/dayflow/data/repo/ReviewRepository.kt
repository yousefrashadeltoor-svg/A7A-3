package com.dayflow.data.repo

import com.dayflow.data.db.ActivityDao
import com.dayflow.data.db.AlarmDao
import com.dayflow.data.db.HabitDao
import com.dayflow.data.db.JournalDao
import com.dayflow.data.db.ReviewDao
import com.dayflow.data.db.ReviewSnapshotEntity
import com.dayflow.domain.review.DayMetrics
import com.dayflow.domain.review.MetricsEngine
import com.dayflow.domain.review.MetricsSnapshot
import com.dayflow.domain.review.ReviewEngine
import com.dayflow.domain.review.ReviewPeriod
import com.dayflow.domain.review.ReviewReport
import com.dayflow.domain.review.ReviewScores
import com.dayflow.domain.review.PeriodSummary
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import java.time.Instant
import java.time.LocalDate

/**
 * Assembles the daily aggregates the review engine consumes, from the tables that already hold the
 * raw truth. Nothing is stored twice: the aggregates are computed on demand and only the finished
 * report is cached, so a corrected log immediately changes next week's review.
 */
public class ReviewRepository(
    private val activityDao: ActivityDao,
    private val habitDao: HabitDao,
    private val journalDao: JournalDao,
    private val alarmDao: AlarmDao,
    private val reviewDao: ReviewDao,
    private val engine: ReviewEngine = ReviewEngine(),
) {

    public fun observeSnapshots(kind: String): Flow<List<ReviewSnapshotEntity>> = reviewDao.observe(kind)

    public suspend fun dayMetrics(period: ReviewPeriod): List<DayMetrics> = (0 until period.days).map { offset ->
        val date = period.start.plusDays(offset.toLong())
        val day = date.toEpochDay()
        val planned = activityDao.plannedOn(day)
        val completed = activityDao.completedOn(day)
        val habitLogs = habitDao.logsOn(day)
        val entry = journalDao.forDay(day)
        val alarms = alarmDao.enabled()
        DayMetrics(
            date = date,
            plannedCount = planned,
            completedCount = completed,
            journalEntries = if (entry != null) 1 else 0,
            moodScore = entry?.moodScore,
            habitsScheduled = habitLogs.size,
            habitsCompleted = habitLogs.count { it.completed },
            alarmRings = alarms.size,
            deadlineMet = completed,
            deadlineMissed = (planned - completed).coerceAtLeast(0),
        )
    }

    public suspend fun buildReport(
        period: ReviewPeriod,
        wakingMinutesPerDay: Int,
        tone: com.dayflow.domain.review.ReviewTone,
    ): ReviewReport {
        val days = dayMetrics(period)
        val previousSummary = reviewDao.find(period.kind.name, period.previous().start.toEpochDay())
            ?.let(::decodeSummary)
        val report = engine.build(
            period = period,
            days = days,
            tone = tone,
            previousSummary = previousSummary,
        )
        reviewDao.upsert(
            ReviewSnapshotEntity(
                id = "${period.kind.name}:${period.start.toEpochDay()}",
                periodKind = period.kind.name,
                periodStartEpochDay = period.start.toEpochDay(),
                periodEndEpochDay = period.endInclusive.toEpochDay(),
                compositeScore = report.scores.composite,
                payloadJson = encodeSummary(report.metrics, report.scores),
                generatedAt = report.generatedAt,
                modelVersion = "metrics-1",
            ),
        )
        return report
    }

    private fun encodeSummary(metrics: MetricsSnapshot, scores: ReviewScores): String = buildJsonObject {
        put("v", JsonPrimitive(1))
        put("daysWithData", JsonPrimitive(metrics.daysWithData))
        put("completionRate", JsonPrimitive(metrics.completionRate))
        put("averageFocusMinutesPerDay", JsonPrimitive(metrics.averageFocusMinutesPerDay))
        put("composite", JsonPrimitive(scores.composite))
    }.toString()

    /** A stored summary that cannot be read is treated as absent, never as zero. */
    private fun decodeSummary(stored: ReviewSnapshotEntity): PeriodSummary? = runCatching {
        val root = Json.parseToJsonElement(stored.payloadJson).jsonObject
        require((root.getValue("v").jsonPrimitive.content.toIntOrNull() ?: 0) == 1) { "unsupported summary version" }
        PeriodSummary(
            daysWithData = root.getValue("daysWithData").jsonPrimitive.content.toInt(),
            completionRate = root.getValue("completionRate").jsonPrimitive.content.toDouble(),
            averageFocusMinutesPerDay = root.getValue("averageFocusMinutesPerDay").jsonPrimitive.content.toDouble(),
            composite = root.getValue("composite").jsonPrimitive.content.toDouble(),
        )
    }.getOrNull()

}
