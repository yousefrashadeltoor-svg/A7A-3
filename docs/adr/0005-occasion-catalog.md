# ADR-0005: occasions are generated from a versioned catalogue

**Status:** accepted · **Date:** 2026-11-23

## Context

Occasions combine fixed dates, religious calendars, computus, decrees, commemorations and personal
dates. They change: a decree moves a holiday; a commemoration is suspended; a new national day appears.

## Decision

- One authored source: `assets-src/catalog/occasions.json`, 65 entries, Arabic and English, each with
  sources and a verification state.
- A generator emits the Kotlin catalogue, both string files and a verification report; CI runs it with
  `--check` so the artefacts cannot drift from the source.
- Per-year civil changes are **overrides in the database**, not catalog edits.
- `UNVERIFIED` entries ship disabled and are listed in the generated report.

## Consequences

- Provenance survives; a moved holiday never rewrites history.
- Adding an occasion is a data change with a reviewable diff in both languages.
- The validator is strict: it rejects duplicate ids, missing translations, verified-but-URL-less
  entries and unverified-but-enabled entries.

## Alternatives rejected

- Hard-coded Kotlin: no place for sources, no parity guarantee.
- Runtime JSON from the network: there is no network.
