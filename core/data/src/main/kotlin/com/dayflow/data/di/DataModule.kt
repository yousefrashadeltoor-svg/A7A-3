package com.dayflow.data.di

import android.content.Context
import androidx.room.Room
import com.dayflow.data.backup.BackupManager
import com.dayflow.data.db.AlarmDao
import com.dayflow.data.db.ActivityDao
import com.dayflow.data.db.DayflowDatabase
import com.dayflow.data.db.DiagnosticDao
import com.dayflow.data.db.HabitDao
import com.dayflow.data.db.JournalDao
import com.dayflow.data.db.NoteDao
import com.dayflow.data.db.OccasionDao
import com.dayflow.data.db.ReviewDao
import com.dayflow.data.db.RoutineDao
import com.dayflow.data.db.SoundDao
import com.dayflow.data.db.ThemeStateDao
import com.dayflow.data.db.WidgetConfigDao
import com.dayflow.data.repo.ActivityRepository
import com.dayflow.data.repo.AlarmRepository
import com.dayflow.data.repo.OccasionRepository
import com.dayflow.data.repo.ReviewRepository
import com.dayflow.data.settings.SettingsStore
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import java.time.Instant
import javax.inject.Qualifier
import javax.inject.Singleton

/** Marks the clock the whole app reads, so a test can freeze time in one place. */
@Qualifier
@Retention(AnnotationRetention.RUNTIME)
public annotation class DayflowClock

@Qualifier
@Retention(AnnotationRetention.RUNTIME)
public annotation class ApplicationScope

@Module
@InstallIn(SingletonComponent::class)
public object DataModule {

    @Provides
    @Singleton
    public fun database(@ApplicationContext context: Context): DayflowDatabase =
        Room.databaseBuilder(context, DayflowDatabase::class.java, DayflowDatabase.Name)
            // No destructive fallback, in any build type: a version bump must never erase a journal.
            .build()

    @Provides public fun activityDao(db: DayflowDatabase): ActivityDao = db.activityDao()
    @Provides public fun alarmDao(db: DayflowDatabase): AlarmDao = db.alarmDao()
    @Provides public fun habitDao(db: DayflowDatabase): HabitDao = db.habitDao()
    @Provides public fun routineDao(db: DayflowDatabase): RoutineDao = db.routineDao()
    @Provides public fun noteDao(db: DayflowDatabase): NoteDao = db.noteDao()
    @Provides public fun journalDao(db: DayflowDatabase): JournalDao = db.journalDao()
    @Provides public fun occasionDao(db: DayflowDatabase): OccasionDao = db.occasionDao()
    @Provides public fun soundDao(db: DayflowDatabase): SoundDao = db.soundDao()
    @Provides public fun themeStateDao(db: DayflowDatabase): ThemeStateDao = db.themeStateDao()
    @Provides public fun reviewDao(db: DayflowDatabase): ReviewDao = db.reviewDao()
    @Provides public fun widgetConfigDao(db: DayflowDatabase): WidgetConfigDao = db.widgetConfigDao()
    @Provides public fun diagnosticDao(db: DayflowDatabase): DiagnosticDao = db.diagnosticDao()

    @Provides
    @Singleton
    public fun settingsStore(@ApplicationContext context: Context): SettingsStore = SettingsStore(context)

    @Provides
    @DayflowClock
    public fun clock(): () -> Instant = { Instant.now() }

    @Provides
    @ApplicationScope
    @Singleton
    public fun applicationScope(): CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @Provides
    @Singleton
    public fun activityRepository(dao: ActivityDao, @DayflowClock clock: () -> Instant): ActivityRepository =
        ActivityRepository(dao, clock)

    @Provides
    @Singleton
    public fun alarmRepository(dao: AlarmDao, @DayflowClock clock: () -> Instant): AlarmRepository =
        AlarmRepository(dao, clock)

    @Provides
    @Singleton
    public fun occasionRepository(dao: OccasionDao): OccasionRepository = OccasionRepository(dao)

    @Provides
    @Singleton
    public fun reviewRepository(
        activityDao: ActivityDao,
        habitDao: HabitDao,
        journalDao: JournalDao,
        alarmDao: AlarmDao,
        reviewDao: ReviewDao,
    ): ReviewRepository = ReviewRepository(activityDao, habitDao, journalDao, alarmDao, reviewDao)

    @Provides
    @Singleton
    public fun backupManager(database: DayflowDatabase): BackupManager = BackupManager(database)
}
