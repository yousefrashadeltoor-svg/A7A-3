# ADR-0008: decoration is a plan over slots, not an image swap

**Status:** accepted · **Date:** 2026-11-23

## Context

A "seasonal identity" that is one background image per season is wallpaper, not identity. The brief
asks for three tiers of season, placement plans, and deterministic per-day selection.

## Decision

- 32 named slots (`DecorSlot`) across the app, each with composition rules: at most three foreground
  ornaments, at most one ambient layer, no duplicate background texture.
- Five archetypes (`garland`, `corners`, `hanging`, `hero`, `edges`), each painting a **different set**
  of slots for every season.
- Per-season instantiation derives motif keys, scale and alignment from the season id, so no two
  seasons render identically.
- Selection is a seeded FNV-1a hash of `date|seasonId` over the screen id: stable within a day,
  different across screens.
- Intensity (OFF / SUBTLE / STANDARD / RICH) filters placements rather than swapping plans.

## Consequences

- Season identity reaches every screen without duplicating layouts per season.
- A season with no ornament assets still has a valid plan (the designed fallback), which is what ships
  today.
- Composition validity is enforced at construction time, so an invalid plan fails a test, not a user.

## Alternatives rejected

- A full-bleed background image per season: heavy, and indistinguishable from a theme.
- Random placement per render: visually unstable and untestable.
