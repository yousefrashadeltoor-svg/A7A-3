# ADR-0004: Coptic algorithmic, Hijri tabulated with offsets

**Status:** accepted · **Date:** 2026-11-23

## Context

Egyptians plan across three calendars. The Gregorian side is `java.time`. The Coptic calendar is
thirteen months with a leap rule tied to the Julian year. The Hijri calendar is observational in
principle and tabulated in practice.

## Decision

- **Coptic**: computed from a Julian-day epoch (`CopticCalendar`), valid 1900–2200, round-trip tested
  over 109,207 days in both directions.
- **Hijri**: Umm al-Qura month-start table for 1900–2200, plus a per-user offset (−3…+3 days) and
  per-month corrections; outside the table, a tabular arithmetic fallback that is flagged, not hidden.

## Consequences

- No opaque feast tables: every Coptic date is derivable and testable.
- A user whose community sighted the moon a day earlier can shift the month start without breaking the
  catalogue's provenance.
- Umm al-Qura and the tabular fallback disagree outside the table; the UI must not present the fallback
  as authoritative. The converter exposes which oracle was used (`hijriOracle`).

## Alternatives rejected

- **Bundled Hijri tables per year**: unverifiable row by row and stale within two years.
- **Astronomical crescent calculation**: more "correct" but disagrees with the calendars Egyptians
  actually use, and would need ephemeris data the app cannot ship honestly.
