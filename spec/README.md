# BarkLogic spec

Spec for a dog-themed logic puzzle in the Queens / Star Battle family. It follows an existing mobile puzzle game closely (called "the reference" in this spec), with a dog skin.

Status: draft v1. The puzzle core is specified in full; look, feel and meta features are only partly specified (see `fidelity-audit.md`).

## Files

- `rules.md` - game rules, board model, input model, assists, win/lose.
- `generator.md` - level data model, invariants, difficulty ladder, statistics, generator design.
- `tools.md` - the code in `tools/levelgen/` (solver, generator, validator, merge) and the bank format.
- `ui-layout.md` - screens, game screen layout, cell/region rendering (structural, from observation).
- `fidelity-audit.md` - what is ready, what is missing.
- `open-questions.md` - unverified claims and decisions still needed.
- `v0-decisions.md` - BarkLogic's v0 choices for hearts, hints, undo, progression and layout (not claims about the reference).

Data: `data/levels/bank.json` holds generated levels (original, ladder-graded, validated).

## Confidence tags

Every non-obvious claim carries a tag:

- `[store]` stated in a public store listing or web page for the reference game.
- `[observed]` inferred from structural observation of the reference game (names and structure, not contents).
- `[family]` standard behavior of the Queens / Star Battle puzzle family.
- `[data]` measured from the reference game's level banks (statistics only; no level data is copied here).
- `[guess]` inference, not verified. Do not build on it without asking.

## Ground rules

- The spec describes behavior and layout only. Do not copy the reference's art, audio, text, level data, or code. BarkLogic needs its own art, copy and levels.
- When something is unclear or marked `[guess]`, ask for a spec update instead of guessing.
- Name: "BarkLogic" is a working title only. It is a registered mark in an adjacent class (see `open-questions.md`) and is not cleared for a game.
