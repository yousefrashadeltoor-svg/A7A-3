# PROGRESS

Chronological record. Each phase lists what was produced and how it was checked. Only work that
actually ran is marked verified.

## Phase 0 — environment and toolchain

- Audited the sandbox: Debian 12, 2 cores, 3.8 GB RAM, no JDK, no Gradle, no Android SDK.
- GitHub release assets are blocked; pypi and npm work. Installed JDK 21.0.13.1 (`jdk4py`) and Kotlin
  2.4.21 (`kotlin-compiler`) — enough to compile and execute the JVM modules.
- Verified dependency versions against vendor metadata (see `docs/DEPENDENCY_AUDIT.md`).

## Phase 1 — project skeleton

- Root Gradle files, `settings.gradle.kts` (20 projects), `gradle.properties`, detekt config,
  `.editorconfig`, `.gitignore`, version catalogue.
- Module build files for every module, including the two asset modules and the macrobenchmark.

## Phase 2 — calendar core (verified)

- `DateKey`, `JulianDay`, `TimeOfDay` + `WallClock` (documented DST policy), `WeekModel`,
  `CalendarSystem`, `CopticCalendar`, `HijriCalendar` (Umm al-Qura table + offsets + tabular fallback),
  `CalendarConverter` (triple date), date/range types.
- Checks: 3 Coptic anchors, 4 Hijri anchors, 109,207-day round trips in both directions (0 failures).

## Phase 3 — occasions and astronomy (verified)

- Rule model: fixed Gregorian/Hijri/Coptic, Hijri monthly days, offset-from-anchor, Easter computus
  (Western and Orthodox), solar terms, and an "until rule" for fasts that end on a fixed date.
- Engine with overrides (civil decree moves, opt-outs), enabled filters and next/upcoming queries.
- Solar position (NOAA), sunrise/sunset, 11 prayer conventions, high-latitude fallback.
- Checks: 2026 national dates, Coptic Easter + Sham El-Nessim, Lent = 55 days, Apostles' Fast ends the
  day before 29 Paoni, Ramadan 2026 starts 18 February, four solar markers, six Cairo prayer times,
  Oslo fallback triggers and Cairo never does.

## Phase 4 — seasons, decoration, themes (verified)

- 26 seasons across three tiers with windows (length or until-rule), priorities and default-enabled set.
- 32 decoration slots, composition rules, five archetypes per season, intensity filtering.
- 66 themes / 16 families on 7 axes with derived colour roles, WCAG contrast gate and weighted
  distinctness gate.
- Fixes made in this phase, each forced by a failing check: five hand edits to specific theme
  families (NEON_POP_SOFT, NILE_DESERT, MATERIAL_YOU, ROYAL_CLASSIC, ISLAMIC_GEOMETRY) and a
  contrast-corrected colour derivation. Blind and preference-weighted search for distinctness was
  tried and rejected — documented in `docs/adr/0011-theme-distinctness.md`.

## Phase 5 — recurrence, scheduling, review, NLP, catalogues (verified)

- Recurrence rules, schedule spec, expander (DST authority, 512 cap, skip/pause windows).
- Trigger planner, request-code bands, reconciler diff.
- Review: period metrics with guarded denominators, sufficiency, weighted scores, bilingual narrator
  with authored Arabic, numeric validator, style and focus suggestions.
- Quick-add parser for Arabic and English.
- Widget catalogue (92) and sound taxonomy (124 target) as domain data.
- Checks: DST-stable 07:00 across the Cairo change, weekly/once/limit, review snapshot and scores,
  empty-day handling, narrative numbers matching metrics, Arabic narrative, reproducibility,
  invented-number rejection, Arabic-Indic digit parsing, three parser behaviours, catalogue sizes.

## Phase 6 — occasion catalogue as generated data

- Authored `assets-src/catalog/occasions.json` (65 entries, both languages, sources, verification
  states), generator producing Kotlin + two string files + a verification report, validator gating
  the build.

## Phase 7 — i18n module (verified)

- Locale resolution, CLDR plural rules (six Arabic categories), numeral styles with parsing,
  hand-written date/time text for three calendars, plural-aware relative time.
- Compiles together with the domain.

## Phase 8 — Android layers (written, not compiled)

- `core:data`: 15-entity Room schema, DAOs, converters, recurrence codec, DataStore settings,
  repositories, checksummed backup, Hilt module.
- `core:platform`: exact-alarm scheduler, alarm planner, ring player, notification channels and
  builders, quiet-hours policy, capability gate, sound resolver with SAF import.
- `core:designsystem`: ThemeSpec → Material 3 mapping, tokens, six shared components.
- `app`: application, shell activity, locale controller, navigation, alarm receiver/service/ring
  screen, boot reconciliation, notification actions, widget refresh, maintenance worker, DI.
- Seven feature modules with ViewModels and Compose screens.
- `widgets`: 92 providers generated from the catalogue, with info XMLs, previews, strings and a
  manifest. `tile`: Quick Settings tile.

## Phase 9 — verification tooling and documentation

- `scripts/verify/verify_all.py`: 11 static checks (manifest components and the widget launch target
  were added after an inspection pass found the defects listed in TRUTH.md), report written to
  `docs/verification/latest.md`.
- Fixed the seven integration defects found by reading the Android modules: widget imports and
  rendering, tile imports and the API-34 branch, the worker's `applicationContext`, the Library
  `clickable` extension, the missing `:tile` manifest, the missing maintenance scheduling, and the
  phantom components in the app manifest.
- Icon alias generator (12 aliases, capped by ADR-0009).
- Documentation set, ADRs, decision log, truth ledger.

## Next (in order)

1. Compile the Android modules on a machine with the SDK; fix integration errors; run lint and detekt.
2. Acquire licensed audio and art; populate the manifests; regenerate.
3. Implement the remaining screens (habits, routines, occasions, sounds) and notification actions.
4. Split widget rendering per widget; add per-widget previews that reflect real content.
5. Run the macrobenchmark on a device and publish measured numbers.
