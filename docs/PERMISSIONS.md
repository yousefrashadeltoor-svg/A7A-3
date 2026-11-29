# Permissions

Every permission is listed with the sentence that justifies it. There is no `INTERNET` permission, and
none may be added: offline-only is the product's central claim.

| Permission | Why | What happens without it |
| --- | --- | --- |
| `SCHEDULE_EXACT_ALARM` | An alarm clock must fire at the minute the user chose, including in Doze. | `AlarmPlanner` returns `ExactAlarmPermissionMissing`; the Alarms screen shows a fix button. |
| `USE_EXACT_ALARM` | Declares that the app's core function is alarms, which is the platform's criterion for the exemption. | Play review may require justification; the app still falls back to the typed error. |
| `RECEIVE_BOOT_COMPLETED` | `AlarmManager` forgets everything on reboot. | Alarms are lost after a restart; the boot receiver is the only remedy. |
| `WAKE_LOCK` | Keeps the CPU alive while the ring service starts playback. | The ring may be cut short on a sleeping device. |
| `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_MEDIA_PLAYBACK` | The ring service is long-running audio. | Starting the service throws; the alarm cannot ring. |
| `POST_NOTIFICATIONS` (API 33+) | The ring notification and the full-screen intent are notifications. | No ring screen; alarms are silently reduced to nothing. |
| `USE_FULL_SCREEN_INTENT` | An alarm must be visible over the lock screen. | The ring screen becomes a heads-up notification. |
| `VIBRATE` | Alarm and timer vibration. | Silent vibration-free ring. |
| `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` | Some OEM battery managers delay alarms; the user may choose to exempt the app. | Alarms may drift; the diagnostics card explains it. |
| `READ_MEDIA_AUDIO` (33+) / `READ_EXTERNAL_STORAGE` (≤32) | Listing the device's own alarm and notification sounds in the picker. | Only bundled sounds and SAF-picked files can be used. |
| `ACCESS_NOTIFICATION_POLICY` | Read Do Not Disturb state so the app can tell the user why a reminder was silent. | The app cannot explain a silent notification. |

## Permissions deliberately not requested

- **`ACCESS_FINE_LOCATION` / `ACCESS_COARSE_LOCATION`** — prayer times need coordinates, but CITY
  CHOICE plus manual coordinates covers Egypt; asking for location for a prayer time is a privacy cost
  the product does not need to impose. The coordinates default to Cairo and are user-editable.
- **`INTERNET`** — absent by design.
- **`READ_CONTACTS`, `READ_CALENDAR`, `CAMERA`, `RECORD_AUDIO`** — not needed by any implemented
  feature.
- **`QUERY_ALL_PACKAGES`** — no feature enumerates installed apps.

## Notification channels

Nine channels, stable ids with `_v1` suffixes: `alarms_v1`, `alarm_service_v1`, `timers_v1`,
`occasions_v1`, `tasks_v1`, `routines_v1`, `daily_summary_v1`, `review_v1`, `system_health_v1`. Only
`alarms_v1` bypasses Do Not Disturb, which is the platform's documented allowance for alarm apps.
