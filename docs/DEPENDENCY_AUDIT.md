# Dependency audit

Every version below was read from the vendor's own metadata on 2026-11-23, not from memory. Maven
metadata URLs are given so the check can be repeated.

| Artifact | Version | Source |
| --- | --- | --- |
| Kotlin | 2.4.21 | npm `kotlin-compiler@2.4.21` (used to compile the domain here) |
| Android Gradle Plugin | 9.3.3 | `dl.google.com/.../com/android/tools/build/gradle/maven-metadata.xml` |
| Gradle | 9.9.2 | `services.gradle.org/versions/current` (wrapper still pins 8.14.3, see Open items) |
| Compose BOM | 2026.11.01 | `dl.google.com/.../androidx/compose/compose-bom/maven-metadata.xml` |
| activity-compose | 1.12.4 | `dl.google.com/.../androidx/activity/activity-compose/maven-metadata.xml` |
| lifecycle | 2.11.1 | `dl.google.com/.../androidx/lifecycle/lifecycle-runtime-compose/maven-metadata.xml` |
| core-ktx | 1.19.1 | `dl.google.com/.../androidx/core/core-ktx/maven-metadata.xml` |
| datastore-preferences | 1.3.0 | `dl.google.com/.../androidx/datastore/datastore-preferences/maven-metadata.xml` |
| Room | 2.8.5 | `dl.google.com/.../androidx/room/room-runtime/maven-metadata.xml` |
| navigation-compose | 2.10.2 | `dl.google.com/.../androidx/navigation/navigation-compose/maven-metadata.xml` |
| WorkManager | 2.12.0 | `dl.google.com/.../androidx/work/work-runtime-ktx/maven-metadata.xml` |
| Glance | 1.2.0 | `dl.google.com/.../androidx/glance/glance-appwidget/maven-metadata.xml` |
| media3 | 1.11.1 | `dl.google.com/.../androidx/media3/media3-exoplayer/maven-metadata.xml` |
| coil3 | 3.6.3 | `repo1.maven.org/.../io/coil-kt/coil3/coil-compose/maven-metadata.xml` |
| Hilt | 2.60.1 | `repo1.maven.org/.../com/google/dagger/hilt-android/maven-metadata.xml` |
| hilt-navigation-compose | 1.4.0 | `dl.google.com/.../androidx/hilt/hilt-navigation-compose/maven-metadata.xml` |
| KSP | 2.3.14 | `repo1.maven.org/.../com/google/devtools/ksp/symbol-processing-api/maven-metadata.xml` |
| kotlinx-serialization-json | 1.13.0 | `repo1.maven.org/.../org/jetbrains/kotlinx/kotlinx-serialization-json/maven-metadata.xml` |
| kotlinx-datetime | 0.8.0 | `repo1.maven.org/.../org/jetbrains/kotlinx/kotlinx-datetime/maven-metadata.xml` |
| coroutines | 1.11.0 | `repo1.maven.org/.../kotlinx-coroutines-android/maven-metadata.xml` |
| JUnit Jupiter | 6.1.3 | `repo1.maven.org/.../org/junit/jupiter/junit-jupiter/maven-metadata.xml` |
| junit-platform-launcher | 6.1.3 | `repo1.maven.org/.../org/junit/platform/junit-platform-launcher/maven-metadata.xml` |
| Turbine | 1.2.1 | `repo1.maven.org/.../app/cash/turbine/turbine/maven-metadata.xml` |
| MockK | 1.14.12 | `repo1.maven.org/.../io/mockk/mockk/maven-metadata.xml` |
| Roborazzi | 1.79.0 | `repo1.maven.org/.../io/github/takahirom/roborazzi/maven-metadata.xml` |
| detekt | 1.23.8 | `repo1.maven.org/.../io/gitlab/arturbosch/detekt/detekt-gradle-plugin/maven-metadata.xml` |
| ktlint CLI | 1.8.0 | `repo1.maven.org/.../com/pinterest/ktlint/ktlint-cli/maven-metadata.xml` |
| benchmark-macro-junit4 | 1.5.0 | `dl.google.com/.../androidx/benchmark/benchmark-macro-junit4/maven-metadata.xml` |
| androidx.test.ext:junit | 1.3.0 | `dl.google.com/.../androidx/test/ext/junit/maven-metadata.xml` |
| espresso-core | 3.7.0 | `dl.google.com/.../androidx/test/espresso/espresso-core/maven-metadata.xml` |
| uiautomator | 2.4.1 | `dl.google.com/.../androidx/test/uiautomator/uiautomator/maven-metadata.xml` |

Compose artifacts without an explicit version (ui, ui-graphics, material3, icons, tooling, test) are
managed by the BOM. The static gate allows exactly those and flags any other version-less alias.

## Not verified

| Item | Why | Consequence |
| --- | --- | --- |
| Android SDK platform/build-tools numbers | `dl.google.com` release archives are blocked from this sandbox; only Maven metadata is reachable | `compileSdk 37` comes from the API level (Android 17, apilevels.com), but the exact build-tools version is unconfirmed |
| LeakCanary, Paparazzi, baseline-profile artifacts | not needed by any module currently | none |
| `appcompat` | not used: locale switching is hand-written (ADR-0010 alternatives) | none |
| Gradle 9.9.2 checksum | cannot fetch `services.gradle.org` distribution hashes directly | wrapper stays at 8.14.3 until the first real build |

## Updating this file

When a version changes, fetch the artifact's `maven-metadata.xml`, take the newest non-alpha, and add
the row with the URL you used. A version that cannot be traced back to a fetched metadata file must not
be committed — that rule is what keeps this table honest.
