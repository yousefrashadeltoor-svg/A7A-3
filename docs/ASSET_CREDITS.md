# Asset credits

**This build bundles no third-party artwork, audio or fonts.**

That is a deliberate, recorded state, not an oversight:

- The brief forbids bundling any asset whose licence is not documented.
- It also forbids synthesised or generated audio, and forbids weak hand-drawn ornaments.
- No licensed library could be acquired from this environment (asset hosts are outside the allowed
  network, and the acquisition list exists precisely so the work is not lost).

## Planned and credited here only when licensed

| Slot | Source | Licence | Status |
| --- | --- | --- | --- |
| Launcher mark | drawn for this project (ring + hand, geometric) | project asset | present, and honestly described as a mark, not finished artwork |
| Season ornaments (26 seasons × 5 plans) | to be licensed | — | absent; fallback is the theme gradient |
| Occasion illustrations (65 occasions) | to be licensed | — | absent |
| Sound library (124 target) | to be licensed | — | absent |
| Type families | system fonts only (`FontFamily.SansSerif/Serif/Monospace`) | platform | no font files bundled |

## Rule for adding an asset

1. Record it in `assets-src/assets.json` (or `assets-src/sounds/manifest.json` for audio) with creator,
   source URL, licence name and URL, retrieval date and any modification.
2. `scripts/verify/verify_all.py` fails if an entry lacks a licence, or if audio exists without a
   manifest.
3. Update this file in the same commit.

Attribution text must be shown in-app where the licence requires it (e.g. CC BY). The About screen has
a placeholder section wired to `ASSET_CREDITS.md` generation; it is currently empty because there is
nothing to attribute.
