# Changelog

Format: [Keep a Changelog](https://keepachangelog.com/en/1.1.0/). Versions follow semantic versioning.

## [Unreleased] — first implementation

### Added

- Multi-calendar engine: Gregorian ↔ Hijri (Umm al-Qura table, per-user offset, tabular fallback) ↔
  Coptic, 1900–2200, with 109,207-day round-trip tests in both directions.
- Occasion engine with seven rule types, per-year civil-decree overrides, opt-outs and 400-day lookahead.
- Versioned occasion catalogue: 65 authored entries in Arabic and English with per-entry sources and
  verification states; generator produces Kotlin, strings and a verification report.
- Astronomy: solar position, sunrise/sunset, 11 prayer conventions with high-latitude fallback, solar
  season markers.
- Seasonal identity engine: 26 seasons in three tiers, weighted stacking, five decoration archetypes
  per season with composition rules, seeded deterministic plan selection.
- Theme system: 66 specifications across 16 families on 7 axes, derived contrast-corrected colour
  roles, WCAG gate, weighted distinctness gate.
- Recurrence and scheduling: ten rule types, DST-stable expansion, bounded trigger planning,
  collision-free request-code bands, reconcile diff.
- Local review: metric engine with guarded denominators and sufficiency, weighted scores, bilingual
  narrator with authored Arabic, numeric validator, style and focus suggestions.
- Quick-add parser for Arabic and English.
- Widget catalogue of 92 widgets, generated providers, previews and manifest.
- Sound taxonomy of twelve categories targeting 124 bundled sounds, with inheritance and licence
  records (library intentionally empty in this build).
- i18n module: locale resolution, six-category Arabic plurals, numeral styles, three-calendar date and
  time text.
- Android layers: Room schema and repositories, DataStore settings, exact-alarm scheduling, foreground
  ring service, notification channels and actions, boot/time-zone reconciliation, capability gate,
  sound resolution with SAF import, checksummed backup, design system, seven feature modules, Quick
  Settings tile, daily maintenance worker.
- Verification tooling: domain check suite (47 checks), static gate (9 checks), catalogue generators,
  icon alias generator.

### Known limitations

See [TRUTH.md](TRUTH.md). Android modules have not been compiled; the sound and ornament libraries are
empty by policy; widget rendering is shared across category families.
