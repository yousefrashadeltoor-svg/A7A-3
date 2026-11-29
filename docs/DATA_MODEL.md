# Data model

One Room database (`dayflow.db`) and one DataStore file (`dayflow_settings`).

## Conventions

- ids are UUID strings, so a backup can be restored beside existing rows without collisions;
- times inside a day are **minute-of-day integers**, never timestamps — a DST change cannot move an
  activity by an hour;
- instants are epoch milliseconds at the edge, `Instant` in Kotlin;
- user content is soft-deleted (`deletedAt`) so undo is real; purging happens after 30 days in the
  daily maintenance worker;
- `createdAt`/`updatedAt` come from one injected clock.

## Tables

| Table | Purpose | Notable columns |
| --- | --- | --- |
| `activity` | tasks and calendar events | `dateEpochDay`, `startMinute`, `durationMinutes`, `status`, `recurrenceJson`, `deletedAt` |
| `alarm` | alarms | `requestCode` (stable, inside the ALARM band), `recurrenceJson`, `snoozeMinutes`, `skipNextOccurrence` |
| `habit`, `habit_log` | habits and their per-day counts | `weekdayMask`, `targetPerDay`; log keyed by (habit, day) |
| `routine`, `routine_step` | routines and their steps | cascade delete from routine to step |
| `note` | notes | `pinned`, `colorKey`, `deletedAt` |
| `journal_entry` | one entry per day | unique index on `dateEpochDay`, `moodScore`, `energyScore` |
| `occasion_override` | per-year civil decree moves and opt-outs | unique (occasion, year), `movedToEpochDay`, `optedOut` |
| `personal_occasion` | birthdays, anniversaries | `month`, `day`, optional `year` |
| `sound_assignment` | chosen sound per scope | `scope`, `scopeId`, `sourceKind`, `sourceRef` |
| `theme_state` | theme-adjacent key/value | used for values that must be transactional with the UI |
| `review_snapshot` | cached review per period | `payloadJson` holds a `PeriodSummary`, not a full dump |
| `widget_config` | per-instance widget configuration | `widgetId`, `instanceId` |
| `diagnostic_event` | local diagnostics | purged after 90 days |

## Recurrence storage

`recurrenceJson` is produced by `RecurrenceCodec` (data module), a hand-written codec for the ten
domain rule types. The domain carries no serialization annotations; the wire format is versioned
(`v: 1`) and unknown fields are rejected rather than dropped, because silently losing a rule field
makes an alarm fire on the wrong days.

## Migrations

- `exportSchema = true`; committed schema JSON lives in `app/schemas` once the first build runs.
- Destructive fallback is **disabled in every build type**.
- No migration exists yet: the schema is version 1. The first released change must ship a
  `Migration(1, 2)` plus a migration test using the exported schema; the policy is "no schema change
  without a migration that a test exercises".

## Settings (DataStore)

Language, numerals, week start, 12/24-hour, theme id, follow-system-dark, Hijri offset, prayer method,
latitude/longitude, zone, decoration intensity, seasonal icons, review tone, notification toggles,
quiet hours, onboarding completion, waking minutes, season automation. Preferences are deliberately
**excluded** from backups: they describe the phone, not the user's data.

## Backup format

```json
{
  "format": "dayflow-backup",
  "schemaVersion": 1,
  "appVersion": "1.0.0",
  "createdAt": "2026-11-23T10:00:00Z",
  "digest": "<sha256 of the canonical payload JSON>",
  "payload": { "activity": [...], "alarm": [...], "habit": [...], "...": [] }
}
```

Import verifies the format tag, rejects a newer `schemaVersion`, recomputes the digest over the
payload, and only then replaces rows inside a single Room transaction, parents before children. Any
failure leaves the database untouched and returns a message the UI shows verbatim.

## Size expectations

`review_snapshot` keeps one row per generated period (trimmed after 90 days); `diagnostic_event` is
capped by the same window; `activity` grows with the user's own usage and is the only table expected to
reach tens of thousands of rows after years of use.
