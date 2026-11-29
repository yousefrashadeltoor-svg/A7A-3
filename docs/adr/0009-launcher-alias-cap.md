# ADR-0009: at most twelve seasonal launcher aliases

**Status:** accepted · **Date:** 2026-11-23

## Context

`activity-alias` is the only supported way to switch a launcher icon. Some launchers cache the alias
list at install time, and a large alias set causes the app to appear multiple times or to disappear
from the drawer after a season change. There are 26 seasons.

## Decision

Twelve aliases: `default`, `winter`, `spring`, `summer`, `autumn`, `ramadan`, `eid_al_fitr`,
`eid_al_adha`, `coptic_christmas`, `jan25`, `october_victory`, `new_year_holidays`. Every other season
reuses the nearest alias through its icon set key. The default alias is enabled; the rest are disabled
until the user opts in.

## Consequences

- The logo is always visible: every alias shares the same foreground, and only the background colour
  changes.
- A season outside the twelve still gets a themed in-app identity, just not its own launcher icon.
- Switching requires disabling one alias and enabling another, which can take a second or two; the
  settings toggle states that plainly.

## Alternatives rejected

- 26 aliases (launcher breakage reported widely).
- A dynamic icon via a third-party shortcut API (not portable, not native).
