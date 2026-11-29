# ADR-0010: the review is three isolated layers

**Status:** accepted · **Date:** 2026-11-23

## Context

A review that invents numbers is worse than no review, and an on-device language model can invent
them. The brief also asks for a metrics layer that is pure and testable.

## Decision

1. **Metrics** (`MetricsEngine`): numbers only. Every ratio has a guarded denominator; an empty day
   contributes nothing. Sufficiency is `INSUFFICIENT` under a third of days with data, `PARTIAL` under
   three quarters, `SUFFICIENT` above.
2. **Narrative** (`ReviewNarrative`): word selection from an authored Arabic/English phrase bank,
   seeded by period, locale and tone. It performs no arithmetic.
3. **Validator** (`NarrativeValidator`): every integer in the text must exist in the metric snapshot.
   An optional on-device model may rephrase; its output passes through this gate or is discarded.

Scores are weighted: consistency .30, follow-through .25, focus .20, balance .15, wellbeing .10.

## Consequences

- A language model cannot change a percentage without being caught, including Arabic-Indic digits.
- The same inputs produce the same sentences, so a report is reproducible and diffable.
- The phrase bank is authored twice; adding a locale means writing, not translating.

## Alternatives rejected

- Letting the model generate the numbers: unverifiable by construction.
- Computing inside the templates: the validator would have nothing stable to compare against.
