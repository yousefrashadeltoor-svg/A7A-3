# Asset acquisition manifest

What must be bought or licensed before the product is complete, with the constraints that decide each
slot. Written so the work can be handed to someone with network access.

## 1. Sound library — 124 files, OGG/Opus, mono or stereo 44.1 kHz

| Category | Target count | Character | Suggested licence |
| --- | --- | --- | --- |
| Classic alarm | 12 | bells, chimes, mechanical | royalty-free with redistribution (e.g. CC0 or paid stock licence) |
| Premium digital | 12 | designed synth tones | paid stock, redistribution permitted |
| Gentle wake | 12 | soft swells, no sharp attack | CC0 / paid |
| Strong reminder | 10 | urgent but not harsh | paid |
| Study | 10 | loops, no vocals | CC0 / paid |
| Workout | 10 | high energy | paid |
| Nature and ambient | 12 | birds, rain, water (Egyptian delta where possible) | CC0 / paid |
| Notification | 14 | short, under 1.5 s | CC0 |
| Occasion | 8 | Ramadan, Eid, Coptic feasts — respectful, no liturgical recording without permission | paid / commissioned |
| Seasonal | 6 | spring/summer/autumn/winter beds | CC0 |
| Calm melodic | 10 | piano, oud, ney — no vocals | paid / commissioned |
| Modern pop | 8 | contemporary energy | paid |

**Hard requirements**

- Licence must permit redistribution inside an app (CC0, CC BY, or a paid stock licence with that
  right). CC BY-NC and "personal use only" are **not** acceptable.
- No manufacturer proprietary tones (iPhone, Samsung, Huawei) — legally and ethically out.
- No synthesised-by-us audio: the brief forbids it.
- Every file: id, category, duration 0.25–120 s, integrated loudness target ≈ −16 LUFS, attribution
  fields. Add to `assets-src/sounds/manifest.json`, run the validator, then regenerate.
- Trim silence, normalise loudness, encode Opus in OGG. Keep the original filename in the manifest.

## 2. Season ornament packs — 26 seasons × 5 archetypes

Each pack needs: garland/divider/accent/particles (archetype A), corners/ground/texture (B),
hanging/flourish/handle/vignette (C), hero/tab accent/bullet (D), corner/glow/scene (E), each in three
motion variants. Vector (SVG → Android vector drawable) so they scale without bitmaps.

Constraints: no religious figure, no text inside the artwork, no approximation of a specific mosque or
church, and nothing that reads as a national emblem used officially. Put packs under
`assets-seasons/src/main/res-season-packs/<season>/`; the isolation hash in `hashes.json` must be
regenerated and reviewed.

## 3. Occasion illustrations — 65 entries

One 1:1 and one 3:2 illustration per occasion, in the season's palette. Coptic and Islamic occasions
need particular care: geometric or architectural motifs, no depictions of prophets or saints, no
liturgical objects used out of context.

## 4. Type

No font is bundled today; the app uses platform families. Licensing a Naskh face for Arabic and a
grotesk for Latin (e.g. an OFL family) would improve typography consistency. OFL requires the licence
file next to the font and a rename if modified.

## 5. Launcher icon

The current mark is a vector drawn for this project. A designer should refine it; every alias shares
the same foreground, so only one asset is needed (see ADR-0009).

## Acceptance checklist for any asset

- [ ] Licence permits redistribution in an app
- [ ] Creator and source URL recorded
- [ ] Retrieval date recorded
- [ ] Modifications described
- [ ] Attribution text prepared if required
- [ ] Manifest updated and validator green
- [ ] `ASSET_CREDITS.md` updated in the same commit
