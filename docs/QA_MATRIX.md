# QA matrix

Everything here requires a device or emulator. Each row is a behaviour the code claims; until it has
been run, it is unverified (see TRUTH.md).

## Alarms

| # | Scenario | Expected |
| --- | --- | --- |
| A1 | Create a daily alarm two minutes ahead | Ringtones at the exact minute, full-screen over the lock screen, system clock icon in the status bar |
| A2 | Snooze from the ring screen | Sound stops instantly; the same alarm rings again after the snooze interval; no duplicate alarm |
| A3 | Dismiss | Sound stops; the next day's occurrence is scheduled |
| A4 | Reboot the phone | Alarm still rings; check `adb shell dumpsys alarm \| grep dayflow` before and after |
| A5 | Change time zone (Settings → System → Date & time) | Alarms are recomputed for the new zone; none fires twice |
| A6 | Change the clock manually | Reconciler runs; a trigger now in the past is not fired late |
| A7 | Turn on battery saver / OEM "deep sleep" | Documented OEM exceptions; diagnostics card shows the battery state |
| A8 | Revoke exact-alarm permission, then reopen Alarms | Typed failure shown with a working "Fix" button |
| A9 | Set alarm volume to zero | Ring screen shows the muted-stream warning |
| A10 | Alarm while a call is active | Alarm stream takes priority; no crash |

## Notifications

| # | Scenario | Expected |
| --- | --- | --- |
| N1 | Complete a task from the notification action twice | The task is completed once; the review's completed count increments once |
| N2 | Quiet hours 22:30–07:00 | Non-exempt notifications are deferred to 07:00; alarms are not |
| N3 | Check the channel list | Exactly the nine documented channels, no extras |
| N4 | Deny notification permission | Alarms report the missing capability instead of failing silently |

## Widgets

| # | Scenario | Expected |
| --- | --- | --- |
| W1 | Add ten different widgets | Each appears in the picker with its own label and preview |
| W2 | Change theme and language | All live widgets redraw once, in the new theme and language |
| W3 | Leave a widget on the launcher overnight | It does not poll; it redraws at midnight and on events |
| W4 | Rotate / resize a widget | Content reflows within the declared minimum sizes |
| W5 | Tap an interactive widget action | The action happens without opening the app |

## Tile

| # | Scenario | Expected |
| --- | --- | --- |
| T1 | Add the tile to Quick Settings | Shows the next alarm time or "Nothing scheduled" |
| T2 | Tap the tile | Opens DAYFLOW on Today |

## Calendar and occasions

| # | Scenario | Expected |
| --- | --- | --- |
| C1 | Open 29 Koiak 1743 | Shows the Coptic date and the Coptic Christmas occasion with its verification state |
| C2 | Set the Hijri offset to +1 | Ramadan and Eid move one day; overrides still apply |
| C3 | Move an occasion by decree | The occurrence moves; the note is stored; the countdown follows |
| C4 | Compare 1 Ramadan 1447 with the official Egyptian announcement | Matches the table within the configured offset |

## Prayer

| # | Scenario | Expected |
| --- | --- | --- |
| P1 | Cairo, 2026-11-23 | 04:56 / 06:26 / 11:42 / 14:36 / 16:58 / 18:17 |
| P2 | Change method to Umm al-Qura | Isha becomes a fixed 90 minutes after Maghrib |
| P3 | Set a high-latitude city | Times are estimated and flagged; no crash, no negative interval |

## Themes and decoration

| # | Scenario | Expected |
| --- | --- | --- |
| D1 | Switch across all 66 themes | No unreadable text in either scheme; no crash |
| D2 | Switch to Arabic | Layout flips to RTL; Arabic typography scale applies |
| D3 | Set decoration intensity to OFF | No ornaments render; layout does not shift |
| D4 | Same day, revisit Today | Same decoration plan (seeded) |

## Review

| # | Scenario | Expected |
| --- | --- | --- |
| R1 | Fresh install, open Review | "Not enough data" — no score invented |
| R2 | Log three days, review the week | Scores reflect only days with data |
| R3 | Switch to Arabic | Arabic narrative, Arabic-Indic numerals if selected |
| R4 | Same period twice | Identical phrasing (seeded), numbers unchanged |

## Backup and data

| # | Scenario | Expected |
| --- | --- | --- |
| B1 | Export, wipe app data, restore | All user data returns; language and theme unchanged |
| B2 | Corrupt one character in the file | Import refuses with a clear message; nothing changes |
| B3 | Restore a backup from a "newer" schema | Refused with an explanation |
| B4 | Delete a task, undo within 30 days | Restored exactly once |

## Accessibility and size

| # | Scenario | Expected |
| --- | --- | --- |
| X1 | TalkBack through Today and Alarms | Every control has a label; order is logical |
| X2 | Font scale 200% | No clipped text; scrollable layouts |
| X3 | 1.3× display size | Grids still fit |
| X4 | Measure APK and cold start | Record actual numbers in TRUTH.md; no budget claim without measurement |
