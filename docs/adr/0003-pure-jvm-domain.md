# ADR-0003: the domain is pure JVM

**Status:** accepted · **Date:** 2026-11-23

## Context

Most of the product's promises are arithmetic: dates, prayer times, occasion rules, theme distance,
review metrics, recurrence. Android types would make all of it untestable without a device.

## Decision

`core:domain` and `core:i18n` are `kotlin("jvm")` modules with `explicitApi()`. No Android imports, no
`androidx` dependency, `java.time` only.

## Consequences

- 47 checks run with `java -cp …` in a sandbox with no SDK.
- The Android layer cannot accidentally put a `Context` inside a calendar.
- Platform services are reached through interfaces (`AlarmScheduling`) implemented in `:app`.
- Some duplication: `TimeOfDay` exists in the domain with a separate Compose-side formatting path in
  `core:designsystem`, rather than sharing an Android type.

## Alternatives rejected

- Android library domain with Robolectric tests: slower, and unavailable in this environment.
