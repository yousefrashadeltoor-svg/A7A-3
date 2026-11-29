# ADR-0006: alarms are `setAlarmClock` + a foreground service

**Status:** accepted · **Date:** 2026-11-23

## Context

"An alarm that does not ring is worse than no app." Android throttles background work, Doze delays
inexact alarms, and a broadcast receiver cannot reliably hold audio playback.

## Decision

1. Schedule with `AlarmManager.setAlarmClock` — the only API that is exempt from Doze throttling and
   presents the system clock icon.
2. Ring in a foreground service (`mediaPlayback`) that posts its notification before starting audio.
3. Reconcile on boot, time change, time-zone change, locale change and app update from one receiver.
4. Snooze by rescheduling the **same** request code, so the PendingIntent is replaced rather than
   duplicated.
5. Treat a missing exact-alarm permission as a typed failure with a settings intent, never as a silent
   no-op.

## Consequences

- Alarms survive reboots and time-zone changes because one code path handles every invalidation.
- The app declares `USE_EXACT_ALARM`, which is appropriate only for alarm-clock-class apps; the store
  listing must say so.
- A ring that ignores the user for 15 minutes stops itself (bounded ring) instead of ringing forever.

## Alternatives rejected

- `WorkManager`: minimum interval and no exactness; unusable for alarms.
- `setExactAndAllowWhileIdle`: throttled to once per 9 minutes on modern Android.
- Playing audio in the receiver: process death mid-ring.
