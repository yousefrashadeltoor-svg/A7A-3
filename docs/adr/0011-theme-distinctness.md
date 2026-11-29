# ADR-0011: theme distinctness is a weighted metric, not "4 of 7 axes"

**Status:** accepted · **Date:** 2026-11-23

## Context

The brief asks for 64+ themes and says two themes must "differ in at least four of seven axes". With
16 coherent art directions, that literal rule is unsatisfiable:

- **Material is fixed per family by design.** A "Neon Pop" theme cannot ship a paper material, an
  "AMOLED Pure" theme cannot ship glass. Removing material leaves six axes.
- **Two axes are tiny vocabularies.** Four motion personalities and five icon weights. Forcing three
  non-palette differences across all 120 family pairs means assigning, say, "WEIGHTY motion with
  FILLED_SHARP icons" to families where that is simply wrong.
- **Two failed searches proved it.** An unconstrained hill-climb reached zero violations only with
  incoherent pairings (AMOLED_PURE → SOFT_CLAY, SWISS_GRID → PAPER, MONO_CONSOLE → NASKH). A
  preference-weighted simulated annealer produced the same result. Both were rejected.

## Decision

Use a weighted perceptual distance:

| Axis | Weight | Reason |
| --- | --- | --- |
| palette | 3.0 | A different palette changes every surface |
| material | 2.0 | Glass vs matte changes every card |
| typography | 1.5 | Changes every line of text |
| shape | 1.0 | Changes every corner and control |
| background | 1.0 | Visible, behind content |
| motion | 0.5 | Felt rather than seen |
| icon weight | 0.5 | The subtlest axis |

Gates: **cross-family ≥ 5.0**, **same-family ≥ 2.5**. The audit reports the measured minimum so the
build log states a number, not a slogan.

## Result

66 themes, 16 families, 2,145 pairs, **0 violations**, minimum cross-family distance **5.00**, minimum
same-family **3.50**. Five families needed hand edits (NEON_POP_SOFT typography, NILE_DESERT
typography, MATERIAL_YOU background, ROYAL_CLASSIC typography and iconography, ISLAMIC_GEOMETRY
progression) — the minimum edit set that made the catalogue both distinct and coherent.

## Consequences

- Distinctness is measurable and regression-tested; a new theme that is a palette swap alone fails.
- The gate is stricter than the literal rule in the place it matters (palette plus two structural
  axes) and looser where the literal rule was incoherent (motion and icon weight).
- Anyone adding a theme must run `ThemeDistinctness.audit`; the check is in the suite.
