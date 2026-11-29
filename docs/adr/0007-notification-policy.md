# ADR-0007: nine channels, content-derived ids, transactional actions

**Status:** accepted · **Date:** 2026-11-23

## Context

Channels are a contract with the user: renaming one resets their settings. Notification actions must
not double-apply. Quiet hours must not silence an alarm.

## Decision

- Exactly nine channels, stable ids with `_v1` suffixes; new behaviour chooses an existing channel.
- Notification ids are derived from content (`occasion:<id>:<epochDay>`, `alarm:<id>`), so re-posting
  replaces instead of stacking.
- Actions are handled by one receiver that performs a transactional change and re-renders; completing
  an already-complete task is a no-op.
- Only `alarms_v1` bypasses DND.
- Quiet hours are a pure policy (`NotificationPolicy`) with tests; alarms and user-marked major
  occasions are exempt.

## Consequences

- Users keep their per-channel configuration across updates.
- A double tap cannot inflate the review numbers.
- The channel count is checkable in the diagnostics screen and in QA (N3).

## Alternatives rejected

- A channel per feature (unbounded, user-hostile).
- Cancelling and re-posting to "refresh" a notification (flicker, sound repeats).
