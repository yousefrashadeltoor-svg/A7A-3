# ADR-0002: module structure

**Status:** accepted · **Date:** 2026-11-23

## Context

The brief requires a multi-module Gradle project with `:app`, five `core` modules, many `:feature:*`
modules, `:widgets`, `:tile`, asset modules and `:benchmark`.

## Decision

20 modules: `app`, `core:{domain,data,designsystem,i18n,platform}`, seven features
(`today, calendar, alarms, library, review, settings, onboarding`), `widgets`, `tile`,
`assets-seasons`, `assets-art`, `tools:verify`, `benchmark`.

Dependencies point one way: features → core → domain. Feature modules may not depend on each other;
navigation lives in `:app`.

## Consequences

- A feature can be deleted without touching any other feature.
- The domain module compiles in under 20 seconds without an Android SDK, which is what makes the
  verification story in this repository possible.
- Build times grow with module count; configuration cache and parallel builds are enabled.

## Alternatives rejected

- One `:feature` module with packages: cheaper to build, but the brief asks for module separation and
  the boundary is what keeps the seasonal/theme system from leaking into screens.
- A single `:core` module: would put Android types next to the calendar engine, forbidding the JVM-only
  test path used here.
