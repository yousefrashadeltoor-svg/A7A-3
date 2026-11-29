# DECISIONS

Numbered decisions with the reason, the alternative that was rejected, and where it is recorded in
code. ADRs in `docs/adr/` hold the long forms.

| # | Decision | Why | Rejected alternative |
| --- | --- | --- | --- |
| 1 | minSdk 26 | Adaptive icons, `NotificationChannel`, `java.time` and full RTL support are all available; going lower costs code for devices under 1% of the market. | minSdk 24 with desugaring and channel shims (ADR-0001). |
| 2 | compileSdk and targetSdk 37 | Android 17 is the current stable level (apilevels.com, 2026-11-23); Play requires 36+ for updates from August 2026. | targetSdk 36 (would block new APIs used for full-screen intents). |
| 3 | One `Activity`, Compose navigation | Keeps state in ViewModels and makes seasonal theming a single composition-local change. | Multi-activity (state duplication on every theme change). |
| 4 | Domain module is pure JVM | It is the only part that can be executed in this environment, so everything testable was pushed there. | Android-library domain (would have made all checks unrunnable here). |
| 5 | Coptic calendar is algorithmic | 13 fixed months with a Julian-anchored leap rule; no table needed for 1900–2200. | Bundling a feast table (opaque, unverifiable per row). |
| 6 | Hijri uses Umm al-Qura table with user offset | Matches Egypt's published calendars while letting a user shift a day for local sighting. | Tabular arithmetic only (off by a day too often). |
| 7 | Occasion dates that are decreed are stored as per-year overrides | The catalogue stays verifiable; the user's reality stays correct. | Editing catalogue rows per year (destroys provenance). |
| 8 | `UNVERIFIED` catalogue entries ship disabled | The brief forbids presenting unverified data as fact. | Shipping them enabled with a caveat (still misfires reminders). |
| 9 | Exact alarms via `setAlarmClock` | The only API that is exempt from Doze throttling and shows the system clock icon. | WorkManager or `setExactAndAllowWhileIdle` (both unreliable for an alarm clock). |
| 10 | Alarm sound played in a foreground service | A receiver cannot reliably hold audio on modern Android. | Playing in the receiver (process may die). |
| 11 | Snooze reuses the alarm's request code | Reusing the code replaces the PendingIntent instead of adding a second alarm. | Allocating a new code (double-ring bug). |
| 12 | Bounded, stable notification channels with `_v1` suffixes | Renaming a channel silently resets user settings. | Per-feature channels (unbounded, user-hostile). |
| 13 | Notification actions are transactional and idempotent | A double tap must not double-count a completed task. | Fire-and-forget intents. |
| 14 | Theme distinctness is weighted, not "4 of 7 axes" | The literal rule is arithmetically unsatisfiable with material fixed per family; proof in ADR-0011. | Padded catalogues from search (rejected after two attempts). |
| 15 | Colour roles are derived and contrast-corrected | 66 themes stay coherent, and a derivation bug cannot ship an unreadable theme. | Hand-authoring 12 roles × 132 schemes. |
| 16 | Seasonal icon set capped at 12 aliases | Launchers cache alias lists; dozens break app discovery. | An alias per season (26). |
| 17 | Widgets are event-driven, never periodic | `updatePeriodMillis` wakes the device and is throttled above 30 minutes anyway. | Polling every 30 minutes. |
| 18 | Backup is a checksummed JSON envelope, all-or-nothing | A damaged file must fail loudly and change nothing. | Plain SQLite copy (fails across schema versions). |
| 19 | Preferences excluded from backups | Language and theme belong to the device, not the data. | Backing up everything (flips a second device's language). |
| 20 | Arabic strings are authored, not translated at runtime | Word order and plural rules differ; runtime translation reads wrong. | Machine translation at build time. |
| 21 | Narrative numbers validated against metrics | Stops an on-device model (or a stale template) from inventing figures. | Trusting the template bank. |
| 22 | No `INTERNET` permission | The product promise is verifiable by absence, not by policy. | "We don't upload" claims. |
| 23 | Sounds and ornaments ship empty rather than unlicensed | The brief forbids undocumented licences; synthesised audio is forbidden too. | Placeholder audio (would be a lie and a licence risk). |
| 24 | No destructive Room fallback | Losing a journal to a version bump is unacceptable. | `fallbackToDestructiveMigration()`. |
| 25 | Detekt and ktlint pinned at the root | No module can opt out of static analysis. | Per-module opt-in. |

## Open decisions

- **Gradle version.** The wrapper properties pin 8.14.3 because that was the only checksum obtainable
  offline; AGP 9.3.3 needs Gradle 9.x. Pin 9.9.2 (metadata fetched from services.gradle.org) and its
  checksum at the first real build.
- **Coptic Christmas civil date.** Strict reckoning gives 1740-04-29 = 2024-01-08 while Egypt observes
  7 January. Current handling: strict date from the calendar, civil day treated as a decree date and
  recorded as an override. Alternative: hard-code 7 January as the rule. Revisit when the decree for a
  future year is confirmed.
- **Repository licence.** Not chosen. Recorded in TRUTH.md rather than guessed.
