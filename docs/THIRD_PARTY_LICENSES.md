# Third-party licences

DAYFLOW ships no third-party source code and, in this build, **no third-party assets**. The libraries
below are consumed as Maven dependencies; their licences are listed so the distribution notices can be
generated at release time.

| Component | Licence | Notes |
| --- | --- | --- |
| Kotlin standard library, kotlinx-datetime, kotlinx-coroutines, kotlinx-serialization | Apache-2.0 | JetBrains |
| AndroidX (core, activity, lifecycle, navigation, room, work, datastore, glance, media3, compose, test) | Apache-2.0 | Google |
| Jetpack Compose (Compose UI, Material 3, icons) | Apache-2.0 | Google |
| Hilt / Dagger | Apache-2.0 | Google |
| Coil | Apache-2.0 | Coil contributors |
| JUnit 5 | Eclipse Public License 2.0 | test only |
| Turbine | Apache-2.0 | test only |
| MockK | Apache-2.0 | test only |
| Roborazzi | Apache-2.0 | test only |
| detekt | Apache-2.0 | build only |
| ktlint | Apache-2.0 | build only |

## What is *not* here

- No GPL, AGPL or other copyleft runtime dependency.
- No analytics, crash-reporting or advertising SDK.
- No proprietary vendor tone or font.

## Release obligation

`assembleRelease` must produce a merged `META-INF` notice file. Because R8 and resource shrinking may
remove unused libraries, the notice must be generated from the resolved runtime classpath, not from
this document. The task is not yet written; it is recorded in TRUTH.md's open items rather than
described as done.
