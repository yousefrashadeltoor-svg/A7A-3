# Architecture

## Shape

```
┌─────────────────────────────────────────────────────────────┐
│ app            1 activity · nav graph · ring screen · DI    │
├─────────────────────────────────────────────────────────────┤
│ feature:*      today calendar alarms library review         │
│                settings onboarding                          │
├─────────────────────────────────────────────────────────────┤
│ core:designsystem   ThemeSpec → Material 3 · components     │
│ core:platform       AlarmManager · ring · notifications     │
│ core:data           Room · DataStore · repositories · backup│
├─────────────────────────────────────────────────────────────┤
│ core:i18n      locales · plurals · numerals · date text     │
│ core:domain    pure Kotlin/JVM: calendars, occasions,       │
│                astronomy, seasons, themes, recurrence,      │
│                review, NLP, catalogues                     │
└─────────────────────────────────────────────────────────────┘
```

Dependency rule: arrows point downward only. `core:domain` depends on the Kotlin standard library and
`kotlinx-datetime`; it has no Android types, which is why its 47 checks execute in this sandbox.

## Why the domain is Android-free

Every algorithmic behaviour the product promises — a Coptic date, a Ramadan start, a prayer time, the
distinctness of two themes, whether a week's review is statistically meaningful — is arithmetic over
data. Keeping it out of Android means it can be executed, diffed and regression-tested without a
device, and it means the Android layer contains only the things Android is actually needed for:
scheduling, audio, notifications and drawing.

## Data flow

```
UI (Compose) ── Flow<State> ── ViewModel ── Repository ── Room / DataStore
                                   │
                                   └── domain engines (pure functions)
Scheduling:  ViewModel → AlarmScheduling (platform interface) → AlarmCoordinator (app)
             → AlarmPlanner (pure) → ExactAlarmScheduler → AlarmManager
Ringing:     AlarmReceiver → AlarmRingService → RingPlayer + notifications → RingActivity
Recovery:    BootReceiver (boot, time, zone, locale, update) → AlarmCoordinator.reconcileAll
```

Scheduling is split so that the arithmetic (`AlarmPlanner`, a pure class over the database and a
zone) is separable from the platform calls (`ExactAlarmScheduler`). Feature modules depend on the
`AlarmScheduling` interface, never on the implementation, which lives in the app module where the
intents are.

## Seasons and decoration

`SeasonResolver` stacks active seasons by tier (SEASON → OCCASION → DAY_OF) and weight. Decoration is a
second, independent layer: `DecorPlanLibrary` instantiates five archetypes per season, each painting a
different set of the 32 slots, and `DecorPlanSelector` picks one per screen per day with an FNV-1a seed
of `date|seasonId`, so the choice is stable within a day and different across screens.

## Themes

`ThemeSpec` specifies seven axes. Colour roles are derived from four authored colours and then
contrast-corrected; the gate (`ContrastGate`) fails the build if any role pair drops below WCAG AA. The
distinctness gate (`ThemeDistinctness`) computes a weighted distance over the axes and fails if any
same-family pair is below 2.5 or any cross-family pair below 5.0. Both gates run in the domain check
suite, so a theme edit that breaks either is caught before a build.

## Review

Three layers, strictly separated:

1. `MetricsEngine` — numbers only, with guarded denominators (an empty day contributes nothing rather
   than a zero that looks like failure).
2. `ReviewNarrative` — word selection only, from an authored bilingual phrase bank, seeded by period,
   locale and tone.
3. `NarrativeValidator` — proves the text's integers all exist in the metrics. This is what makes the
   optional on-device model safe: its output is validated and discarded if it invents a number.

## Widgets, tile and shortcuts

The widget catalogue is domain data (92 definitions). `scripts/widgets/generate_widgets.py` reads it and
emits providers, metadata, previews, strings and the module manifest. The tile reads
`AlarmManager.nextAlarmClock()` directly — one call, no service, no polling.

## Failure philosophy

Every subsystem answers three questions in code, not in documentation: what happens if the permission
is missing (typed result plus a settings intent), what happens if the data is absent (an honest empty
state or `INSUFFICIENT` verdict), and what happens after a reboot or a time-zone change (one
reconciler, invoked from one receiver).

## Testing strategy

| Layer | How it is tested | Where |
| --- | --- | --- |
| Domain | 47 executable checks, framework-free; JUnit wrappers for CI | `core/domain/src/test` |
| Generated data | Validators with hard failures | `scripts/catalog`, `scripts/widgets` |
| Repository hygiene | 11 static checks | `scripts/verify/verify_all.py` |
| Android UI | Compose UI tests + Robolectric (written for the modules that have view models) | `feature/*/src/test` |
| Device behaviour | Manual matrix | `docs/QA_MATRIX.md` |
| Performance | Macrobenchmark module | `benchmark/` |
