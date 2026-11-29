package com.dayflow.domain.review

import java.time.DayOfWeek
import kotlin.math.abs
import kotlin.math.ln

/**
 * Turns daily aggregates into one period snapshot.
 *
 * Every ratio guards its own denominator: a day with nothing planned contributes nothing rather
 * than dragging an average towards zero. That single rule is the difference between a review that
 * feels fair and one that punishes a quiet Sunday.
 */
public object MetricsEngine {

    public fun snapshot(
        period: ReviewPeriod,
        days: List<DayMetrics>,
        previous: MetricsSnapshot? = null,
        wakingMinutesPerDay: Int = 960,
        /** Used when only a stored summary of the previous period exists, as in the database. */
        previousSummary: PeriodSummary? = null,
    ): MetricsSnapshot {
        val withData = days.filter { it.hasData }
        val totals = withData.fold(DayMetrics(date = period.start)) { acc, day -> acc.plus(day) }
        val scheduledDayCount = withData.size
        val divisor = maxOf(scheduledDayCount, 1)
        val average = totals.averaged(divisor)

        val completionRate = ratio(totals.completedCount.toDouble(), totals.plannedCount.toDouble())
        val onTimeRate = ratio(totals.onTimeStarts.toDouble(), (totals.onTimeStarts + totals.lateStarts).toDouble())
        val postponementRate = ratio(totals.postponedCount.toDouble(), totals.plannedCount.toDouble())
        val skipRate = ratio(totals.skippedCount.toDouble(), totals.plannedCount.toDouble())
        val estimateAccuracy = if (totals.plannedMinutes > 0 && totals.actualMinutes > 0) {
            val error = abs(totals.actualMinutes - totals.plannedMinutes).toDouble() / totals.plannedMinutes
            (1.0 - error.coerceIn(0.0, 1.0)) * 100.0
        } else {
            MetricsSnapshot.Unavailable
        }
        val scheduleLoadRatio = if (scheduledDayCount == 0) 0.0 else {
            totals.busyMinutes.toDouble() / (wakingMinutesPerDay.toDouble() * scheduledDayCount)
        }
        val freeTimeRatio = if (scheduledDayCount == 0) 0.0 else {
            totals.freeMinutes.toDouble() / (wakingMinutesPerDay.toDouble() * scheduledDayCount)
        }
        val habitConsistency = ratio(totals.habitsCompleted.toDouble(), totals.habitsScheduled.toDouble())
        val routineAdherence = ratio(totals.routinesCompleted.toDouble(), totals.routinesScheduled.toDouble())
        val hydrationRate = ratio(totals.waterGlasses.toDouble(), totals.waterTarget.toDouble())
        val workoutDenominator = withData.count { it.workoutPlanned }.takeIf { it > 0 } ?: scheduledDayCount
        val workoutConsistency = ratio(
            withData.count { it.workoutDone }.toDouble(),
            workoutDenominator.toDouble(),
        )
        val journalRate = if (scheduledDayCount == 0) 0.0 else {
            withData.count { it.journalEntries > 0 }.toDouble() / scheduledDayCount * 100.0
        }
        val moods = withData.mapNotNull { it.moodScore }
        val bedtimes = withData.mapNotNull { it.bedtimeMinuteOfDay }
        val snoozeRate = ratio(totals.alarmSnoozes.toDouble(), totals.alarmRings.toDouble())
        val dismissLatencies = withData.mapNotNull { it.dismissLatencySeconds }
        val deadlineTotal = totals.deadlineMet + totals.deadlineMissed
        val averageFocusPerDay = if (scheduledDayCount == 0) 0.0 else {
            totals.focusMinutes.toDouble() / scheduledDayCount
        }

        return MetricsSnapshot(
            period = period,
            daysWithData = scheduledDayCount,
            totals = totals,
            average = average,
            completionRate = completionRate,
            onTimeRate = onTimeRate,
            postponementRate = postponementRate,
            skipRate = skipRate,
            estimateAccuracy = estimateAccuracy,
            focusMinutesTotal = totals.focusMinutes,
            focusSessionsTotal = totals.focusSessions,
            longestFocusMinutes = days.maxOfOrNull { it.longestFocusMinutes } ?: 0,
            averageFocusMinutesPerDay = averageFocusPerDay,
            scheduleLoadRatio = scheduleLoadRatio,
            freeTimeRatio = freeTimeRatio,
            categoryBalance = categoryBalance(totals.categoryMinutes),
            habitConsistency = habitConsistency,
            routineAdherence = routineAdherence,
            sleepRegularityMinutes = standardDeviation(bedtimes.map { it.toDouble() }),
            hydrationRate = hydrationRate,
            workoutConsistency = workoutConsistency,
            studyMinutesTotal = totals.studyMinutes,
            journalRate = journalRate,
            moodAverage = if (moods.isEmpty()) null else moods.average(),
            alarmSnoozeRate = snoozeRate,
            dismissLatencySeconds = if (dismissLatencies.isEmpty()) null else dismissLatencies.average(),
            deadlineSuccessRate = ratio(totals.deadlineMet.toDouble(), deadlineTotal.toDouble()),
            bestWeekday = bestDay(days) { day -> day.completedCount.toDouble() / maxOf(day.plannedCount, 1) },
            busiestWeekday = busiestDay(days),
            peakHourStart = peakHour(days),
            deltaCompletionRate = (previous?.completionRate ?: previousSummary?.completionRate)
                ?.let { completionRate - it },
            deltaFocusMinutesPerDay = (previous?.averageFocusMinutesPerDay ?: previousSummary?.averageFocusMinutesPerDay)
                ?.let { averageFocusPerDay - it },
            dataSufficiency = sufficiency(period, scheduledDayCount),
        )
    }

    public fun scores(metrics: MetricsSnapshot): ReviewScores {
        val consistency = clamp(
            metrics.habitConsistency * 0.5 + metrics.routineAdherence * 0.3 +
                (100.0 - metrics.skipRate) * 0.2,
        )
        val followThrough = clamp(
            metrics.completionRate * 0.5 + metrics.onTimeRate * 0.3 +
                (100.0 - metrics.postponementRate).coerceIn(0.0, 100.0) * 0.2,
        )
        val focusTargetMinutes = 120.0
        val focus = clamp(
            (metrics.averageFocusMinutesPerDay / focusTargetMinutes * 100.0).coerceIn(0.0, 100.0) * 0.7 +
                (metrics.longestFocusMinutes.coerceAtMost(120) / 120.0 * 100.0) * 0.3,
        )
        val balance = clamp(
            (metrics.freeTimeRatio.coerceIn(0.0, 0.5) / 0.5 * 100.0) * 0.4 +
                metrics.categoryBalance * 0.6 - overPackingPenalty(metrics.scheduleLoadRatio),
        )
        val sleepComponent = ((120.0 - metrics.sleepRegularityMinutes.coerceIn(0.0, 120.0)) / 120.0) * 100.0
        val wellbeing = clamp(
            sleepComponent * 0.35 +
                metrics.hydrationRate * 0.20 + metrics.workoutConsistency * 0.20 +
                (metrics.moodAverage?.let { it / 5.0 * 100.0 } ?: 50.0) * 0.15 +
                metrics.journalRate * 0.10,
        )
        return ReviewScores.from(consistency, followThrough, focus, balance, wellbeing)
    }

    private fun overPackingPenalty(load: Double): Double = when {
        load <= 0.6 -> 0.0
        load <= 0.85 -> (load - 0.6) * 60.0
        else -> 15.0 + (load - 0.85) * 100.0
    }

    /** Shannon entropy of the time-budget split, normalised to 0..100. */
    private fun categoryBalance(minutes: Map<String, Int>): Double {
        val values = minutes.values.filter { it > 0 }.map { it.toDouble() }
        if (values.isEmpty()) return 0.0
        if (values.size == 1) return 25.0
        val total = values.sum()
        val entropy = -values.sumOf { value ->
            val p = value / total
            p * ln(p)
        }
        val maxEntropy = ln(values.size.toDouble())
        return if (maxEntropy <= 0.0) 0.0 else (entropy / maxEntropy) * 100.0
    }

    private fun bestDay(days: List<DayMetrics>, score: (DayMetrics) -> Double): DayOfWeek? =
        days.filter { it.plannedCount > 0 }
            .groupBy { it.date.dayOfWeek }
            .maxByOrNull { entry -> entry.value.map(score).average() }
            ?.key

    private fun busiestDay(days: List<DayMetrics>): DayOfWeek? =
        days.filter { it.busyMinutes > 0 }
            .groupBy { it.date.dayOfWeek }
            .maxByOrNull { entry -> entry.value.map { it.busyMinutes }.average() }
            ?.key

    private fun peakHour(days: List<DayMetrics>): Int? =
        days.mapNotNull { it.peakHourStart }
            .groupBy { it }
            .maxByOrNull { it.value.size }
            ?.key

    private fun standardDeviation(values: List<Double>): Double {
        if (values.size < 2) return 0.0
        val mean = values.average()
        return Math.sqrt(values.sumOf { (it - mean) * (it - mean) } / (values.size - 1))
    }

    private fun sufficiency(period: ReviewPeriod, daysWithData: Int): DataSufficiency = when {
        daysWithData == 0 -> DataSufficiency.INSUFFICIENT
        daysWithData * 3 < period.days -> DataSufficiency.INSUFFICIENT
        daysWithData * 4 < period.days * 3 -> DataSufficiency.PARTIAL
        else -> DataSufficiency.SUFFICIENT
    }

    private fun ratio(numerator: Double, denominator: Double): Double =
        if (denominator <= 0.0) 0.0 else (numerator / denominator * 100.0).coerceIn(0.0, 100.0)

    private fun clamp(value: Double): Double = value.coerceIn(0.0, 100.0)

    private fun DayMetrics.plus(other: DayMetrics): DayMetrics = DayMetrics(
        date = date,
        plannedCount = plannedCount + other.plannedCount,
        completedCount = completedCount + other.completedCount,
        skippedCount = skippedCount + other.skippedCount,
        postponedCount = postponedCount + other.postponedCount,
        onTimeStarts = onTimeStarts + other.onTimeStarts,
        lateStarts = lateStarts + other.lateStarts,
        plannedMinutes = plannedMinutes + other.plannedMinutes,
        actualMinutes = actualMinutes + other.actualMinutes,
        focusMinutes = focusMinutes + other.focusMinutes,
        focusSessions = focusSessions + other.focusSessions,
        longestFocusMinutes = maxOf(longestFocusMinutes, other.longestFocusMinutes),
        freeMinutes = freeMinutes + other.freeMinutes,
        busyMinutes = busyMinutes + other.busyMinutes,
        categoryMinutes = mergeCategories(categoryMinutes, other.categoryMinutes),
        habitsScheduled = habitsScheduled + other.habitsScheduled,
        habitsCompleted = habitsCompleted + other.habitsCompleted,
        routinesScheduled = routinesScheduled + other.routinesScheduled,
        routinesCompleted = routinesCompleted + other.routinesCompleted,
        waterGlasses = waterGlasses + other.waterGlasses,
        waterTarget = waterTarget + other.waterTarget,
        sleepMinutes = sleepMinutes.nullablePlus(other.sleepMinutes),
        bedtimeMinuteOfDay = bedtimeMinuteOfDay ?: other.bedtimeMinuteOfDay,
        wakeMinuteOfDay = wakeMinuteOfDay ?: other.wakeMinuteOfDay,
        workoutDone = workoutDone || other.workoutDone,
        workoutPlanned = workoutPlanned || other.workoutPlanned,
        studyMinutes = studyMinutes + other.studyMinutes,
        journalEntries = journalEntries + other.journalEntries,
        moodScore = listOfNotNull(moodScore, other.moodScore).averageOrNull(),
        alarmSnoozes = alarmSnoozes + other.alarmSnoozes,
        alarmRings = alarmRings + other.alarmRings,
        dismissLatencySeconds = dismissLatencySeconds.nullablePlus(other.dismissLatencySeconds),
        deadlineMet = deadlineMet + other.deadlineMet,
        deadlineMissed = deadlineMissed + other.deadlineMissed,
        peakHourStart = peakHourStart ?: other.peakHourStart,
    )

    private fun DayMetrics.averaged(divisor: Int): DayMetrics = copy(
        plannedCount = plannedCount / divisor,
        completedCount = completedCount / divisor,
        plannedMinutes = plannedMinutes / divisor,
        actualMinutes = actualMinutes / divisor,
        focusMinutes = focusMinutes / divisor,
        freeMinutes = freeMinutes / divisor,
        busyMinutes = busyMinutes / divisor,
    )

    private fun mergeCategories(first: Map<String, Int>, second: Map<String, Int>): Map<String, Int> =
        (first.keys + second.keys).associateWith { (first[it] ?: 0) + (second[it] ?: 0) }

    private fun Int?.nullablePlus(other: Int?): Int? = when {
        this == null -> other
        other == null -> this
        else -> this + other
    }

    private fun List<Int>.averageOrNull(): Int? = if (isEmpty()) null else (sum().toDouble() / size).toInt()
}
