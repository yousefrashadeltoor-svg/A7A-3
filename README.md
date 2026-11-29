# DAYFLOW

An offline-first day planner, alarm clock and seasonal calendar for Egypt — native Android, Kotlin,
Jetpack Compose, no account, no cloud, no ads, no analytics, and **no `INTERNET` permission**.

Every number in this README was produced by a command in this repository. Where something is not
finished, it says so; see [TRUTH.md](TRUTH.md) for the itemised state of every subsystem.

---

## What exists today

| Area | State | Evidence |
| --- | --- | --- |
| Multi-calendar engine (Gregorian, Hijri Umm al-Qura + offset, Coptic, 1900–2200) | Working, tested | 47 domain checks, 109,207-day round trips both directions, 4 Hijri + 3 Coptic anchors |
| Occasion catalogue (65 entries, sources, version, verification states) | Working, generated | `scripts/catalog/generate_occasions.py`; 13 `VERIFIED`, 43 enabled by default |
| Occasion rules (fixed, Hijri monthly, Coptic, Easter-based, offset, solar term, "until" ranges) | Working, tested | Lent = 55 days, Apostles' Fast ends the day before 29 Paoni |
| Prayer times (11 conventions, high-latitude fallback) | Working, tested | Cairo 2026-11-23: 04:56 / 06:26 / 11:42 / 14:36 / 16:58 / 18:17 |
| Seasons (3 tiers, 26 seasons, 5 decor plans each) | Working, tested | Overlap ordering, all seasons resolve, composition rules enforced |
| Themes (66 specs, 16 families, 7 axes) | Working, tested | Contrast gate 0 issues; distinctness 2,145 pairs, 0 violations, min cross-family 5.00 |
| Recurrence + scheduling + reconciler | Working, tested | DST-stable expansion, 512-trigger cap, request-code bands |
| Local review (metrics + bilingual narrator + number validator) | Working, tested | Scores, narrative, Arabic authored, invented-number detection |
| Quick-add parser (Arabic + English) | Working, tested | Relative days, times with meridiem, durations, tags, priorities |
| Widget catalogue | 92 providers registered and generated; family-level rendering, no live data yet | `widgets/` — 92 info XMLs, 92 previews, one manifest; gap recorded in TRUTH.md |
| Android app (data, platform, design system, 7 feature modules) | Written, **not compiled here** | No Android SDK in this environment; see TRUTH.md |
| Bundled sound library | **Empty** | No licensed audio was available; nothing synthesised or invented |
| Seasonal ornament packs | **Empty** | Designed fallback active; acquisition list in docs |
| Signed APK | **Not built** | No SDK, no signing key; BUILD_APK.md is the exact procedure |

## Verification, as run in this sandbox

```
$ kotlinc core/domain/src/main/kotlin -d domain.jar                  # compiles clean
$ java -cp domain.jar:kotlin-stdlib.jar:checks.jar DomainChecksKt
checks=47 passed=47 failed=0
$ python3 scripts/verify/verify_all.py --strict
checks=11 passed=11 failed=0
```

Static gate detail (resource XML parsed, localization parity, forbidden content, asset licences, season
pack hashes, dependency pins, manifest components resolving to real sources, widget launch target):
`docs/verification/latest.md`.
Occasion verification table: `docs/catalog/occasions_report.md`.

## Architecture

```
app                    single activity, navigation, DI graph, ring screen, receivers, tile
core:domain   (JVM)    calendars, occasions, astronomy, seasons, themes, recurrence, review, NLP
core:i18n     (JVM)    locales, Arabic plurals, numerals, date/time text
core:data     (Android) Room schema + DAOs + repositories + DataStore settings + backup
core:platform (Android) AlarmManager, ring player, notifications, capabilities, sound resolution
core:designsystem      ThemeSpec → Material 3, shared components
feature:{today,calendar,alarms,library,review,settings,onboarding}
widgets                92 Glance providers, generated from the domain catalogue
tile                   Quick Settings tile
assets-seasons, assets-art   isolated asset packs with recorded hashes
benchmark              macrobenchmark module (requires a device)
```

Domain code has no Android dependency; that is deliberate, because it is the part that can be — and
is — executed here.

## Build

`BUILD_APK.md` has the full procedure. In short, with the Android SDK installed:

```bash
./gradlew :core:domain:test :core:data:test :core:i18n:test
./gradlew :app:assembleDebug
```

## Documentation

- [ARCHITECTURE.md](docs/ARCHITECTURE.md) — modules, boundaries, data flow
- [DATA_MODEL.md](docs/DATA_MODEL.md) — schema, migration policy, backup format
- [DECISIONS.md](DECISIONS.md) — decision log with rationale and alternatives
- [PROGRESS.md](PROGRESS.md) — phase-by-phase record of what was done
- [TRUTH.md](TRUTH.md) — what is verified, what is not, what is missing
- [docs/adr/](docs/adr) — eleven architecture decision records
- [DEPENDENCY_AUDIT.md](docs/DEPENDENCY_AUDIT.md) — every version with its source
- [THIRD_PARTY_LICENSES.md](docs/THIRD_PARTY_LICENSES.md), [ASSET_CREDITS.md](docs/ASSET_CREDITS.md)
- [ASSET_ACQUISITION_MANIFEST.md](docs/ASSET_ACQUISITION_MANIFEST.md) — what to buy or license, and why
- [QA_MATRIX.md](docs/QA_MATRIX.md) — what must be checked on a real device
- [PERMISSIONS.md](docs/PERMISSIONS.md) — every permission and the sentence that justifies it
- [CHANGELOG.md](CHANGELOG.md)

## Licence

Application code: no licence is granted — see [LICENSE](LICENSE), which states the reserved position
explicitly instead of leaving it implied. Choosing a licence is the owner's decision and is tracked in
TRUTH.md.
Bundled assets: none yet — the library is empty rather than unlicensed.
