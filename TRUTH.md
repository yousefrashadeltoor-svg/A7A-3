# TRUTH

This file is the honest ledger. It separates what was executed and verified in this sandbox from what
was written but never compiled, and from what is simply not there.

Environment of record: Debian 12, 2 vCPU, 3.8 GB RAM, no Android SDK, no Gradle distribution, no
`java` on PATH. Outbound network limited to `github.com`, `codeload.github.com`, `api.github.com`,
`registry.npmjs.org`, `pypi.org`, `files.pythonhosted.org` (plus read-only page fetches for vendor
metadata). JDK 21.0.13.1 (pip `jdk4py`) and Kotlin 2.4.21 (npm `kotlin-compiler`) were installed to
compile and run the JVM modules.

## Verified by execution

1. **Domain module compiles** with Kotlin 2.4.21: `kotlinc core/domain/src/main/kotlin` → exit 0.
2. **i18n module compiles** together with the domain → exit 0.
3. **Domain check suite: 47 checks, 47 passed.** Run with
   `java -cp domain.jar:kotlin-stdlib.jar:checks.jar com.dayflow.domain.DomainChecksKt`.
   Covers calendar anchors and 109,207-day round trips in both Coptic and Hijri, occasion dates for
   2026, Lent length, Apostles' Fast end, Ramadan start, solar markers, prayer times (Cairo and the
   Oslo high-latitude fallback), seasons, decoration composition, theme contrast and distinctness,
   DST-stable recurrence, review metrics and narrative, the numeric validator, the quick-add parser
   and the widget/sound catalogues.
4. **Static gate: 11 checks, 11 passed** (`scripts/verify/verify_all.py --strict`): occasion
   catalogue, widget catalogue, 240 XML files parsed, 12 string files in Arabic/English parity, no
   forbidden content, no emoji in UI strings, asset manifests consistent, season-pack hashes recorded,
   dependency catalogue pinned (28 versions; 9 Compose artifacts intentionally BOM-managed), every
   manifest-declared class resolves to a source file in the right package (8 components), and the
   widget launch target matches the app's `applicationId` and real activity.
5. **Occasion catalogue is generated**, not hand-maintained: JSON → Kotlin + two string files +
   report, with 65 entries and a validator that rejects unverified-but-enabled entries.

## Written but NOT compiled

Every Android module. There is no Android SDK and no Gradle distribution in this environment, and
`dl.google.com` release downloads are blocked for direct `curl`. Therefore:

- `app`, `core:data`, `core:designsystem`, `core:platform`, all seven `feature` modules, `widgets`,
  `tile`, `assets-seasons`, `assets-art` and `benchmark` **have never been compiled**.
- Compose code, Room code, Glance code and the manifest have never been linked or linted.
- The JUnit wrapper classes (`DomainSuiteTest.kt`) were compiled **against API-shape stubs** for
  `org.junit.jupiter.api` (47 `@Test` methods), not against the real JUnit artifact.

Expect compile errors on a real build machine. They are ordinary integration errors (imports, Glance
and Room API details), not architectural placeholders — but they are errors, and this file does not
pretend otherwise.

## Known functional gaps

| Gap | Detail |
| --- | --- |
| Sound library | 0 bundled files. The taxonomy and the 124-sound target exist; the acquisition slots are in `docs/ASSET_ACQUISITION_MANIFEST.md`. Nothing was synthesised. |
| Seasonal ornaments | 0 packs. The designed fallback (theme gradient + motif keys) ships; no ornament was drawn. |
| Widget rendering | 92 registered providers; rendering is shared across 11 category families with a per-widget accent tint derived from the widget id, so no two are identical, but **no live data is bound** — a clock widget does not yet show the time. The catalogue is real; the data binding is the gap. |
| Ring screen actions | The ring screen posts no snooze/dismiss notification actions yet (`DayflowNotifications` accepts them; the service passes null). Buttons on the screen work through the coordinator. |
| Habit/routine UI | Schema, DAOs and review aggregation exist; no screens yet. |
| Occasion notifications | Policy and builders exist; the scheduler that posts them is not wired. |
| Alarm "skip next" | Persisted and honoured by the planner; no UI to set it. |
| Benchmark results | Module exists; needs a device and `assembleRelease`. No numbers are claimed. |
| Backup UI | Export/import wired through SAF in Settings; has never run. |
| Migrations | Schema is version 1 with `exportSchema = true`; no migration exists yet because there is no version 2. Destructive fallback is disabled. |
| App icon art | The launcher mark is a simple vector (ring + hand), not designed artwork. Recorded as a gap rather than described as final art. |
| `LICENSE` | Present, but it grants nothing: it states that all rights are reserved, which is the true default. Picking an open-source licence is the owner's decision; until then the honest file is this one, not a guessed MIT text. |
| Gradle wrapper | `gradle-wrapper.properties` is pinned to 8.14.3 with its SHA-256, but `gradlew` and `gradle-wrapper.jar` could not be downloaded (GitHub release assets blocked). Run `gradle wrapper --gradle-version 8.14.3` on a machine with Gradle. Note: the AGP version in this repo is 9.3.3, which requires Gradle 9 — see the open item below. |

## Integration defects found by inspection, and fixed

The Android modules cannot be compiled here, so they were read line by line instead. Seven defects
were found that way and are now fixed; they are listed because "written" would otherwise hide that
they were broken:

| # | Defect | Fix |
| --- | --- | --- |
| 1 | `GeneratedWidgets.kt` used `WidgetCategory` with no import, plus four unused Compose/Glance imports | Generator header rewritten, file regenerated (92 providers) |
| 2 | `WidgetCanvas.kt` imported DataStore, `GlanceId`, `GlanceStateDefinition` and `currentState`; rendered the raw widget id as if it were content; English strings hard-coded | Rewritten: localized strings (new `values{-ar}/strings_widget_canvas.xml`), explicit launch intent, accent tint derived from id |
| 3 | `DayflowTileService.kt` used `AlarmManager` with no import, had an unused `updateAll` import, and called the API-34-only `startActivityAndCollapse(PendingIntent)` on API 26 | Imported, unused import removed, version branch added |
| 4 | `MaintenanceWorker.kt` called `context.sendBroadcast` (`CoroutineWorker` exposes `applicationContext`), and injected an unused `SettingsStore` | Fixed; unused dependency removed |
| 5 | `LibraryScreen.kt` had `.androidx.compose.foundation.clickable { }` — a fully-qualified `Modifier` extension, which does not exist in that form | Imported as an extension, called as `.clickable { }` |
| 6 | `:tile` had **no manifest**, so the `TileService` could never be registered; nothing scheduled `MaintenanceWorker` | `tile/src/main/AndroidManifest.xml` added; `DayflowApplication.onCreate` enqueues the unique daily job |
| 7 | App manifest declared `.alarm.AlarmRescheduleService` and `.alarm.AlarmActionReceiver` (no such classes), declared the tile with the wrong package (`.tile.…` resolves to `com.dayflow.app.tile`), and carried an invalid `android:minSdkVersion` attribute on a `uses-permission` | Phantom components and the misplaced tile block removed; permission declared plainly |

Two of those (7 and the tile registration) are now covered by the new static checks, so the class of
error cannot return silently.

## Open technical items

1. **AGP 9.3.3 vs wrapper 8.14.3.** AGP 9 requires Gradle 9.x. The wrapper property file still pins
   8.14.3 (the last checksum that could be verified offline). Resolve by pinning Gradle 9.9.2 and its
   checksum at the first real build. Recorded in DECISIONS.md.
2. **compileSdk/targetSdk 37** reflects Android 17 being the current stable level (apilevels.com,
   fetched 2026-11-23). The SDK platform number itself could not be downloaded to confirm
   build-tools availability.
3. **Coptic Christmas date.** Strict Coptic reckoning puts 29 Koiak 1740 on 2024-01-08; Egypt
   observes 7 January. The catalogue models the strict date as PARTIAL/VERIFIED-with-note and treats
   the civil day as a decree date. DECISIONS.md records this.
4. **Hijri table coverage.** Umm al-Qura data covers 1900–2200 with a tabular fallback outside it; the
   fallback is tested but is not the Umm al-Qura calendar.
