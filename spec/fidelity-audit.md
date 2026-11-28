# Fidelity audit

Question: does this spec hold enough to build a faithful clone of the reference game?

**Yes for the puzzle core** (rules, boards, level generation, difficulty ladder). **No for the look, feel, and meta game.**

## Ready

- Rules and board model (`rules.md`), verified against thousands of reference levels.
- Level data model, invariants, difficulty ranks 1 to 5 and step profile, region statistics (`generator.md`).
- Working solver, generator, validator and a generated bank (`tools.md`, `tools/levelgen/`, `data/levels/bank.json`).
- Input scheme: tap = X, double-tap = dog, drag = multi-X (`rules.md`).

## Not specified yet

1. Visual design: palette, fonts, spacing, animation timing, sounds. `ui-layout.md` is structural only.
2. Exact interaction behavior: wrong-placement handling, heart and fail rules, auto-X after a placement, undo semantics, double-tap timing, swipe handling, what each hint tier reveals (see `open-questions.md`).
3. Progression: which size and rank each level number uses, tutorial levels, daily puzzle selection, difficulty adaptation.
4. Win/lose flow and feedback text.
5. Meta game: daily puzzle, streaks, ranking events, currency, free hints per day, ads, companion, profile. Out of scope for v0 unless decided.
6. Special modes: color challenge, single-fish levels, single-region boards, shape/digit daily boards.
7. Audio, haptics, localization, accessibility beyond the colorblind pattern mode.
8. Product decisions: name, engine and platform, monetization, dog art style.

## What to do

Build the puzzle core and the level pipeline first. For anything under "Not specified yet", ask for a spec update. Do not invent behavior and present it as faithful.
