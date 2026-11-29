package com.dayflow.domain.review

import kotlin.math.roundToInt

/**
 * The narrative layer.
 *
 * Two rules govern everything here:
 *
 * 1. **It never computes.** Every number is read from a [MetricsSnapshot] or [ReviewScores] and
 *    formatted by [formatted]; the phrase bank receives already-final values.
 * 2. **Arabic is authored, not translated.** Each phrase was written twice, so the Arabic version
 *    reads like Arabic rather than like English word order with Arabic words.
 *
 * Phrasing varies by a seeded index (period + locale + tone), so two consecutive weeks do not open
 * with the same sentence, while a report remains reproducible from its seed.
 */
public object ReviewNarrative {

    private data class Phrase(
        val en: List<String>,
        val ar: List<String>,
    ) {
        init {
            require(en.size == ar.size) { "Every phrase needs the same number of variants in both locales" }
            require(en.isNotEmpty()) { "A phrase needs at least one variant" }
        }
    }

    private val bank: Map<String, Phrase> = mapOf(
        // ---- completion -------------------------------------------------------------
        "completion_strong" to Phrase(
            en = listOf("You finished {v}% of what you planned.", "Plans turned into done work {v}% of the time."),
            ar = listOf("أنجزت {v}% من ما خططت له.", "تحوّل التخطيط إلى إنجاز في {v}% من الحالات."),
        ),
        "completion_good" to Phrase(
            en = listOf("You completed {v}% of your planned items — most of the day held together.", "About {v}% of the plan was completed."),
            ar = listOf("أكملت {v}% من العناصر المخططة، وأغلب اليوم سار كما أردت.", "أُنجز نحو {v}% من الخطة."),
        ),
        "completion_weak" to Phrase(
            en = listOf("You completed {v}% of planned items; the gaps are worth looking at calmly.", "The plan was heavier than the day: {v}% completed."),
            ar = listOf("أكملت {v}% من العناصر المخططة، ويستحق أن تنظر إلى الفجوات بهدوء.", "كانت الخطة أثقل من اليوم: {v}% فقط أُنجز."),
        ),
        // ---- on time ----------------------------------------------------------------
        "ontime_strong" to Phrase(
            en = listOf("You started on time {v}% of the time.", "Starts were punctual in {v}% of cases."),
            ar = listOf("بدأت في وقتك {v}% من المرات.", "كانت البدايات في موعدها في {v}% من الحالات."),
        ),
        "ontime_weak" to Phrase(
            en = listOf("Only {v}% of items started on time — a gentler first block may help.", "On-time starts were {v}%; the first hour is where the drift begins."),
            ar = listOf("{v}% فقط من العناصر بدأت في موعدها، وقد تساعدك بداية أخف.", "البدايات في الموعد كانت {v}%، والساعة الأولى هي موضع الانزلاق."),
        ),
        // ---- habits and routines ----------------------------------------------------
        "habits_strong" to Phrase(
            en = listOf("Habits held at {v}%.", "You kept {v}% of your habit targets."),
            ar = listOf("ثبتت العادات عند {v}%.", "حافظت على {v}% من أهداف عاداتك."),
        ),
        "habits_weak" to Phrase(
            en = listOf("Habits landed at {v}% — one habit at a time is the steadier route.", "Habit consistency was {v}% this period."),
            ar = listOf("استقرت العادات عند {v}%، وعادة واحدة في كل مرة طريق أثبت.", "ثبات العادات كان {v}% في هذه الفترة."),
        ),
        "routines_strong" to Phrase(
            en = listOf("Your routines ran at {v}%.", "Routine steps were completed {v}% of the time."),
            ar = listOf("جرت روتيناتك بنسبة {v}%.", "أُكملت خطوات الروتين في {v}% من المرات."),
        ),
        "routines_weak" to Phrase(
            en = listOf("Routines reached {v}%, which is where a small reset usually helps most.", "Routine completion was {v}%."),
            ar = listOf("بلغت الروتينات {v}%، وهنا يفيد إعادة الضبط الصغيرة أكثر من غيرها.", "اكتمال الروتين كان {v}%."),
        ),
        // ---- focus ------------------------------------------------------------------
        "focus_strong" to Phrase(
            en = listOf("You focused for {v} minutes, with a longest stretch of {w} minutes.", "{v} focused minutes this period; the longest block was {w} minutes."),
            ar = listOf("ركّزت {v} دقيقة، وأطول مدة متصلة كانت {w} دقيقة.", "{v} دقيقة من التركيز في هذه الفترة، وأطول جلسة {w} دقيقة."),
        ),
        "focus_weak" to Phrase(
            en = listOf("Focus totalled {v} minutes — shorter sessions may suit this period better.", "Focused time was {v} minutes in total."),
            ar = listOf("بلغ مجموع التركيز {v} دقيقة، وقد تناسبك جلسات أقصر في هذه الفترة.", "كان زمن التركيز {v} دقيقة إجمالًا."),
        ),
        // ---- balance ----------------------------------------------------------------
        "balance_overpacked" to Phrase(
            en = listOf("The calendar carried {v}% of your waking hours — leaving buffer space is the next gain.", "Booked time reached {v}% of waking hours."),
            ar = listOf("حمل التقويم {v}% من ساعات يقظتك، وترك مساحة مرنة هو المكسب القادم.", "بلغ الوقت المحجوز {v}% من ساعات اليقظة."),
        ),
        "balance_strong" to Phrase(
            en = listOf("Your time split stayed varied, with {v}% free time.", "Balance held: {v}% of waking hours stayed unbooked."),
            ar = listOf("بقي توزيع وقتك متنوعًا مع {v}% وقت حر.", "استقر التوازن: بقي {v}% من ساعات اليقظة غير محجوز."),
        ),
        // ---- wellbeing --------------------------------------------------------------
        "sleep_regular" to Phrase(
            en = listOf("Your bedtime varied by {v} minutes — a steady rhythm.", "Bedtime drifted only {v} minutes on average."),
            ar = listOf("تفاوت موعد نومك {v} دقيقة فقط، وهو إيقاع ثابت.", "تغيّر موعد النوم {v} دقيقة في المتوسط."),
        ),
        "sleep_irregular" to Phrase(
            en = listOf("Bedtime moved by {v} minutes across the period; a fixed wind-down hour tends to help.", "Sleep timing varied by {v} minutes."),
            ar = listOf("تغيّر موعد النوم {v} دقيقة خلال الفترة، وثبات ساعة الاسترخاء يساعد عادة.", "تفاوت توقيت النوم {v} دقيقة."),
        ),
        "hydration_strong" to Phrase(
            en = listOf("Water targets were met {v}% of the way.", "You reached {v}% of your water goal."),
            ar = listOf("بلغت أهداف الماء {v}%.", "وصلت إلى {v}% من هدف الماء."),
        ),
        "hydration_weak" to Phrase(
            en = listOf("Water reached {v}% of target — one cup per routine step is the easiest fix.", "Hydration sat at {v}% of target."),
            ar = listOf("بلغ الماء {v}% من الهدف، وأسهل حل كوب مع كل خطوة روتين.", "استقر شرب الماء عند {v}% من الهدف."),
        ),
        "workout_strong" to Phrase(
            en = listOf("Workouts happened {v}% of the days you planned them.", "You trained on {v}% of planned days."),
            ar = listOf("أدّيت التمارين في {v}% من الأيام التي خططتها.", "تدرّبت في {v}% من الأيام المخططة."),
        ),
        "workout_weak" to Phrase(
            en = listOf("Workouts landed on {v}% of planned days.", "Training happened {v}% of the time."),
            ar = listOf("أُدّيت التمارين في {v}% من الأيام المخططة.", "حدث التدريب في {v}% من المرات."),
        ),
        // ---- journal and mood -------------------------------------------------------
        "journal_strong" to Phrase(
            en = listOf("You wrote on {v}% of days — that record is what makes a review possible.", "Journaling covered {v}% of days."),
            ar = listOf("كتبت في {v}% من الأيام، وهذا السجل هو ما يجعل المراجعة ممكنة.", "غطّت المذكرات {v}% من الأيام."),
        ),
        "journal_weak" to Phrase(
            en = listOf("Journaling covered {v}% of days; two lines are enough.", "Journal entries appeared on {v}% of days."),
            ar = listOf("غطّت المذكرات {v}% من الأيام، وسطران يكفيان.", "ظهرت تدوينات في {v}% من الأيام."),
        ),
        "mood_up" to Phrase(
            en = listOf("Mood averaged {v} out of 5.", "Your mood sat at {v} of 5 on average."),
            ar = listOf("كان متوسط المزاج {v} من 5.", "استقر مزاجك عند {v} من 5 في المتوسط."),
        ),
        // ---- alarms -----------------------------------------------------------------
        "snooze_high" to Phrase(
            en = listOf("You snoozed {v}% of alarms; moving the alarm later may beat snoozing it.", "Snooze rate reached {v}%."),
            ar = listOf("أجّلت {v}% من المنبهات، وقد يكون تأخير موعد المنبه أفضل من تأجيله.", "بلغت نسبة التأجيل {v}%."),
        ),
        // ---- deadlines --------------------------------------------------------------
        "deadlines_strong" to Phrase(
            en = listOf("{v}% of deadlines were met.", "Deadlines were met {v}% of the time."),
            ar = listOf("أُنجز {v}% من المواعيد النهائية.", "تم الوفاء بالمواعيد النهائية في {v}% من المرات."),
        ),
        "deadlines_weak" to Phrase(
            en = listOf("{v}% of deadlines were met; earlier estimates would soften this.", "Deadline success was {v}%."),
            ar = listOf("أُنجز {v}% من المواعيد النهائية، وتقدير أوسع للوقت يخفف ذلك.", "نجاح المواعيد النهائية كان {v}%."),
        ),
        // ---- style observations -----------------------------------------------------
        "style_steady" to Phrase(
            en = listOf("Your planning looks steady rather than reactive: the same load, the same follow-through."),
            ar = listOf("يبدو تخطيطك ثابتًا لا تفاعليًا: الحمل نفسه والالتزام نفسه."),
        ),
        "style_sprinter" to Phrase(
            en = listOf("You tend to start late and finish under pressure — a shorter first block may suit you better."),
            ar = listOf("تميل إلى البدء متأخرًا والانتهاء تحت الضغط، وقد تناسبك كتلة أولى أقصر."),
        ),
        "style_overplanner" to Phrase(
            en = listOf("You plan more than the day can hold; trimming one block per day usually lifts completion."),
            ar = listOf("تخطط أكثر مما يحتمله اليوم، وحذف كتلة واحدة يوميًا يرفع الإنجاز عادة."),
        ),
        "style_morning" to Phrase(
            en = listOf("Your strongest hours sit in the morning — protect them from meetings."),
            ar = listOf("أقوى ساعاتك في الصباح، فاحمها من الاجتماعات."),
        ),
        "style_evening" to Phrase(
            en = listOf("Your strongest hours arrive later in the day; mornings may be better for setup than deep work."),
            ar = listOf("أقوى ساعاتك تأتي متأخرة في اليوم، وقد تكون الصباحات للترتيب لا للعمل العميق."),
        ),
        // ---- focus suggestions ------------------------------------------------------
        "focus_consistency" to Phrase(
            en = listOf("Next period, pick one routine and keep it every day."),
            ar = listOf("في الفترة القادمة اختر روتينًا واحدًا وحافظ عليه كل يوم."),
        ),
        "focus_followthrough" to Phrase(
            en = listOf("Next period, plan fewer items and finish them."),
            ar = listOf("في الفترة القادمة خطط لعناصر أقل وأكملها."),
        ),
        "focus_attention" to Phrase(
            en = listOf("Next period, add one thirty-minute focus block and protect it."),
            ar = listOf("في الفترة القادمة أضف جلسة تركيز واحدة مدتها ثلاثون دقيقة واحمها."),
        ),
        "focus_balance" to Phrase(
            en = listOf("Next period, leave one free hour unbooked every day."),
            ar = listOf("في الفترة القادمة اترك ساعة حرة غير محجوزة كل يوم."),
        ),
        "focus_wellbeing" to Phrase(
            en = listOf("Next period, keep a fixed bedtime and a glass of water with each routine."),
            ar = listOf("في الفترة القادمة ثبّت موعد النوم واجعل كوب ماء مع كل روتين."),
        ),
        // ---- insufficiency ----------------------------------------------------------
        "insufficient" to Phrase(
            en = listOf("There is not enough data to judge this period yet. A few planned days is all it takes."),
            ar = listOf("لا توجد بيانات كافية لتقييم هذه الفترة بعد، ويكفي أن تخطط لبعض الأيام."),
        ),
        "section_strengths" to Phrase(
            en = listOf("What went well", "Strengths"),
            ar = listOf("ما سار جيدًا", "نقاط القوة"),
        ),
        "section_improve" to Phrase(
            en = listOf("What to improve", "Where to aim next"),
            ar = listOf("ما يمكن تحسينه", "إلى أين تتجه بعد ذلك"),
        ),
        "section_style" to Phrase(
            en = listOf("How you plan", "Your planning style"),
            ar = listOf("كيف تخطط", "أسلوب تخطيطك"),
        ),
        "section_focus" to Phrase(
            en = listOf("One focus", "Your next focus"),
            ar = listOf("تركيز واحد", "تركيزك القادم"),
        ),
    )

    // ---- insight selection ---------------------------------------------------------------

    public fun strengths(metrics: MetricsSnapshot, scores: ReviewScores): List<ReviewInsight> =
        insights(metrics, scores).filter { it.band == MetricBand.STRONG || it.band == MetricBand.GOOD }
            .sortedByDescending { bandWeight(it.band) }
            .distinctBy { it.phraseKey }
            .take(3)

    public fun improvements(metrics: MetricsSnapshot, scores: ReviewScores): List<ReviewInsight> =
        insights(metrics, scores).filter { it.band == MetricBand.WEAK || it.band == MetricBand.MIXED }
            .sortedBy { bandWeight(it.band) }
            .distinctBy { it.phraseKey }
            .take(3)

    private fun bandWeight(band: MetricBand): Int = when (band) {
        MetricBand.STRONG -> 4
        MetricBand.GOOD -> 3
        MetricBand.MIXED -> 2
        MetricBand.WEAK -> 1
        MetricBand.MISSING -> 0
    }

    private fun insights(metrics: MetricsSnapshot, scores: ReviewScores): List<ReviewInsight> = buildList {
        if (metrics.daysWithData > 0) {
            add(rateInsight("completion_strong", "completion_good", "completion_weak", metrics.completionRate, "completion_rate", 80.0, 60.0))
            add(rateInsight("ontime_strong", null, "ontime_weak", metrics.onTimeRate, "on_time_rate", 75.0, 55.0))
            add(rateInsight("habits_strong", null, "habits_weak", metrics.habitConsistency, "habit_consistency", 80.0, 55.0))
            add(rateInsight("routines_strong", null, "routines_weak", metrics.routineAdherence, "routine_adherence", 80.0, 55.0))
            add(rateInsight("hydration_strong", null, "hydration_weak", metrics.hydrationRate, "hydration_rate", 80.0, 55.0))
            add(rateInsight("deadlines_strong", null, "deadlines_weak", metrics.deadlineSuccessRate, "deadline_success_rate", 80.0, 55.0))
            add(
                ReviewInsight(
                    phraseKey = if (metrics.scheduleLoadRatio > 0.8) "balance_overpacked" else "balance_strong",
                    band = if (metrics.scheduleLoadRatio > 0.8) MetricBand.WEAK else MetricBand.GOOD,
                    evidence = listOf(
                        MetricEvidence(
                            metricKey = if (metrics.scheduleLoadRatio > 0.8) "schedule_load_ratio" else "free_time_ratio",
                            value = if (metrics.scheduleLoadRatio > 0.8) {
                                metrics.scheduleLoadRatio * 100.0
                            } else {
                                metrics.freeTimeRatio * 100.0
                            },
                            unit = EvidenceUnit.PERCENT,
                        ),
                    ),
                ),
            )
            if (metrics.sleepRegularityMinutes > 0.0) {
                add(
                    ReviewInsight(
                        phraseKey = if (metrics.sleepRegularityMinutes <= 45.0) "sleep_regular" else "sleep_irregular",
                        band = if (metrics.sleepRegularityMinutes <= 45.0) MetricBand.GOOD else MetricBand.MIXED,
                        evidence = listOf(
                            MetricEvidence("sleep_regularity_minutes", metrics.sleepRegularityMinutes, EvidenceUnit.MINUTES),
                        ),
                    ),
                )
            }
            if (metrics.focusMinutesTotal > 0) {
                add(
                    ReviewInsight(
                        phraseKey = if (metrics.averageFocusMinutesPerDay >= 60.0) "focus_strong" else "focus_weak",
                        band = if (metrics.averageFocusMinutesPerDay >= 60.0) MetricBand.STRONG else MetricBand.MIXED,
                        evidence = listOf(
                            MetricEvidence("focus_minutes_total", metrics.focusMinutesTotal.toDouble(), EvidenceUnit.MINUTES),
                            MetricEvidence("longest_focus_minutes", metrics.longestFocusMinutes.toDouble(), EvidenceUnit.MINUTES),
                        ),
                    ),
                )
            }
            if (metrics.workoutConsistency > 0.0 || metrics.totals.workoutPlanned) {
                add(rateInsight("workout_strong", null, "workout_weak", metrics.workoutConsistency, "workout_consistency", 70.0, 45.0))
            }
            if (metrics.journalRate > 0.0) {
                add(rateInsight("journal_strong", null, "journal_weak", metrics.journalRate, "journal_rate", 60.0, 30.0))
            }
            metrics.moodAverage?.let { mood ->
                add(
                    ReviewInsight(
                        phraseKey = "mood_up",
                        band = if (mood >= 3.5) MetricBand.GOOD else MetricBand.MIXED,
                        evidence = listOf(MetricEvidence("mood_average", mood, EvidenceUnit.SCORE)),
                    ),
                )
            }
            if (metrics.alarmSnoozeRate >= 50.0) {
                add(
                    ReviewInsight(
                        phraseKey = "snooze_high",
                        band = MetricBand.WEAK,
                        evidence = listOf(MetricEvidence("alarm_snooze_rate", metrics.alarmSnoozeRate, EvidenceUnit.PERCENT)),
                    ),
                )
            }
        }
    }.sortedByDescending { bandWeight(it.band) }

    private fun rateInsight(
        strongKey: String,
        goodKey: String?,
        weakKey: String,
        value: Double,
        metricKey: String,
        strongThreshold: Double,
        weakThreshold: Double,
    ): ReviewInsight {
        val key = when {
            value >= strongThreshold -> strongKey
            goodKey != null && value >= weakThreshold -> goodKey
            value >= weakThreshold -> weakKey
            else -> weakKey
        }
        val band = when {
            value >= strongThreshold -> MetricBand.STRONG
            value >= weakThreshold -> MetricBand.MIXED
            else -> MetricBand.WEAK
        }
        return ReviewInsight(key, band, listOf(MetricEvidence(metricKey, value, EvidenceUnit.PERCENT)))
    }

    public fun styleInsight(metrics: MetricsSnapshot): StyleInsight? {
        val peak = metrics.peakHourStart
        return when {
            metrics.scheduleLoadRatio > 0.9 -> StyleInsight(
                "style_overplanner",
                listOf(MetricEvidence("schedule_load_ratio", metrics.scheduleLoadRatio * 100.0, EvidenceUnit.PERCENT)),
            )
            metrics.postponementRate > 25.0 && metrics.onTimeRate < 60.0 -> StyleInsight(
                "style_sprinter",
                listOf(MetricEvidence("postponement_rate", metrics.postponementRate, EvidenceUnit.PERCENT)),
            )
            peak != null && peak < 12 -> StyleInsight(
                "style_morning",
                listOf(MetricEvidence("peak_hour_start", peak.toDouble(), EvidenceUnit.COUNT)),
            )
            peak != null && peak >= 17 -> StyleInsight(
                "style_evening",
                listOf(MetricEvidence("peak_hour_start", peak.toDouble(), EvidenceUnit.COUNT)),
            )
            metrics.daysWithData >= 3 -> StyleInsight(
                "style_steady",
                listOf(MetricEvidence("completion_rate", metrics.completionRate, EvidenceUnit.PERCENT)),
            )
            else -> null
        }
    }

    public fun focus(metrics: MetricsSnapshot, scores: ReviewScores): FocusSuggestion {
        val weakest = listOf(
            "focus_consistency" to scores.consistency,
            "focus_followthrough" to scores.followThrough,
            "focus_attention" to scores.focus,
            "focus_balance" to scores.balance,
            "focus_wellbeing" to scores.wellbeing,
        ).minByOrNull { it.second } ?: ("focus_consistency" to 0.0)
        val titles = when (weakest.first) {
            "focus_consistency" -> "Keep one daily routine" to "حافظ على روتين يومي واحد"
            "focus_followthrough" -> "Plan three items and finish them" to "خطط لثلاثة عناصر وأكملها"
            "focus_attention" -> "One 30-minute focus block" to "جلسة تركيز واحدة لمدة 30 دقيقة"
            "focus_balance" -> "Leave one free hour" to "اترك ساعة حرة"
            else -> "Fix a bedtime" to "ثبّت موعد النوم"
        }
        return FocusSuggestion(
            phraseKey = weakest.first,
            metricKey = weakest.first.removePrefix("focus_"),
            suggestedTaskTitleAr = titles.second,
            suggestedTaskTitleEn = titles.first,
        )
    }

    // ---- composition ---------------------------------------------------------------------

    public fun compose(
        locale: NarrativeLocale,
        tone: ReviewTone,
        metrics: MetricsSnapshot,
        scores: ReviewScores,
        strengths: List<ReviewInsight>,
        improvements: List<ReviewInsight>,
        style: StyleInsight?,
        focus: FocusSuggestion,
        seed: Long,
    ): String {
        if (metrics.dataSufficiency == DataSufficiency.INSUFFICIENT) {
            return render("insufficient", locale, seed) { emptyMap() }
        }
        val builder = StringBuilder()
        val summaryKey = when {
            metrics.completionRate >= 80.0 -> "completion_strong"
            metrics.completionRate >= 60.0 -> "completion_good"
            else -> "completion_weak"
        }
        builder.appendLine(render(summaryKey, locale, seed) { valuesFor(summaryKey, metrics, scores) })

        builder.appendLine(render("section_strengths", locale, seed) { emptyMap() })
        val strengthList = if (strengths.isEmpty()) listOf(fallbackInsight(metrics)) else strengths
        strengthList.take(toneLimit(tone)).forEach { insight ->
            builder.appendLine("• " + render(insight.phraseKey, locale, seed) { valuesFor(insight.phraseKey, metrics, scores) })
        }

        builder.appendLine(render("section_improve", locale, seed) { emptyMap() })
        improvements.take(toneLimit(tone)).forEach { insight ->
            builder.appendLine("• " + render(insight.phraseKey, locale, seed) { valuesFor(insight.phraseKey, metrics, scores) })
        }

        style?.let {
            builder.appendLine(render("section_style", locale, seed) { emptyMap() })
            builder.appendLine(render(it.phraseKey, locale, seed) { valuesFor(it.phraseKey, metrics, scores) })
        }

        builder.appendLine(render("section_focus", locale, seed) { emptyMap() })
        builder.appendLine(render(focus.phraseKey, locale, seed) { emptyMap() })
        return builder.toString().trim()
    }

    private fun toneLimit(tone: ReviewTone): Int = when (tone) {
        ReviewTone.GENTLE -> 2
        ReviewTone.BALANCED -> 3
        ReviewTone.DIRECT -> 3
    }

    private fun fallbackInsight(metrics: MetricsSnapshot): ReviewInsight = ReviewInsight(
        phraseKey = "completion_good",
        band = MetricBand.GOOD,
        evidence = listOf(MetricEvidence("completion_rate", metrics.completionRate, EvidenceUnit.PERCENT)),
    )

    private fun render(key: String, locale: NarrativeLocale, seed: Long, values: () -> Map<String, String>): String {
        val phrase = bank[key] ?: return ""
        val variants = if (locale == NarrativeLocale.AR) phrase.ar else phrase.en
        val index = Math.floorMod(seed xor key.hashCode().toLong(), variants.size.toLong()).toInt()
        var text = variants[index]
        values().forEach { (token, value) -> text = text.replace("{$token}", value) }
        return text
    }

    private fun valuesFor(key: String, metrics: MetricsSnapshot, scores: ReviewScores): Map<String, String> = when (key) {
        "completion_strong", "completion_good", "completion_weak" ->
            mapOf("v" to formatted(metrics.completionRate))
        "ontime_strong", "ontime_weak" -> mapOf("v" to formatted(metrics.onTimeRate))
        "habits_strong", "habits_weak" -> mapOf("v" to formatted(metrics.habitConsistency))
        "routines_strong", "routines_weak" -> mapOf("v" to formatted(metrics.routineAdherence))
        "hydration_strong", "hydration_weak" -> mapOf("v" to formatted(metrics.hydrationRate))
        "workout_strong", "workout_weak" -> mapOf("v" to formatted(metrics.workoutConsistency))
        "journal_strong", "journal_weak" -> mapOf("v" to formatted(metrics.journalRate))
        "deadlines_strong", "deadlines_weak" -> mapOf("v" to formatted(metrics.deadlineSuccessRate))
        "snooze_high" -> mapOf("v" to formatted(metrics.alarmSnoozeRate))
        "balance_overpacked" -> mapOf("v" to formatted(metrics.scheduleLoadRatio * 100.0))
        "balance_strong" -> mapOf("v" to formatted(metrics.freeTimeRatio * 100.0))
        "sleep_regular", "sleep_irregular" -> mapOf("v" to formatted(metrics.sleepRegularityMinutes))
        "focus_strong", "focus_weak" -> mapOf(
            "v" to formatted(metrics.focusMinutesTotal.toDouble()),
            "w" to formatted(metrics.longestFocusMinutes.toDouble()),
        )
        "mood_up" -> mapOf("v" to formatted(metrics.moodAverage ?: 0.0))
        else -> emptyMap()
    }

    /** Percentages and scores print as whole numbers; the validator relies on that. */
    public fun formatted(value: Double): String = value.roundToInt().toString()

    /**
     * Every integer a narrative in the current period may legally contain.
     *
     * The validator rejects anything outside this set, which is how "the narrative never invents a
     * number" is enforced rather than promised.
     */
    public fun allowedNumbers(metrics: MetricsSnapshot, scores: ReviewScores): Set<Int> = buildSet {
        addAll(
            listOf(
                metrics.daysWithData,
                metrics.period.days,
                metrics.focusMinutesTotal,
                metrics.focusSessionsTotal,
                metrics.longestFocusMinutes,
                metrics.studyMinutesTotal,
                metrics.totals.plannedCount,
                metrics.totals.completedCount,
                metrics.totals.habitsScheduled,
                metrics.totals.habitsCompleted,
                metrics.totals.routinesScheduled,
                metrics.totals.routinesCompleted,
                metrics.totals.waterGlasses,
                metrics.totals.waterTarget,
                metrics.totals.alarmSnoozes,
                metrics.totals.alarmRings,
                metrics.totals.deadlineMet,
                metrics.totals.deadlineMissed,
                metrics.peakHourStart ?: 0,
                30,
                5,
            ),
        )
        listOf(
            metrics.completionRate, metrics.onTimeRate, metrics.habitConsistency, metrics.routineAdherence,
            metrics.hydrationRate, metrics.workoutConsistency, metrics.journalRate,
            metrics.deadlineSuccessRate, metrics.alarmSnoozeRate, metrics.postponementRate, metrics.skipRate,
            metrics.scheduleLoadRatio * 100.0, metrics.freeTimeRatio * 100.0, metrics.sleepRegularityMinutes,
            metrics.averageFocusMinutesPerDay, metrics.moodAverage ?: 0.0,
            scores.consistency, scores.followThrough, scores.focus, scores.balance, scores.wellbeing,
            scores.composite,
        ).forEach { add(it.roundToInt()) }
    }

    public fun seedFor(period: ReviewPeriod, locale: NarrativeLocale, tone: ReviewTone): Long {
        val raw = "${period.kind}:${period.start}:${period.endInclusive}:${locale.name}:${tone.name}"
        var hash = -0x340d631b7bdddcdbL
        for (byte in raw.encodeToByteArray()) {
            hash = hash xor (byte.toLong() and 0xFF)
            hash *= 0x100000001b3L
        }
        return hash
    }
}
