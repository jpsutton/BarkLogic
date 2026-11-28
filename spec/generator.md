# Generator spec

Goal: BarkLogic level generator that produces boards with the same structural properties and difficulty profile as the reference game's curated level banks. Facts below were measured from the reference game's level banks and checked with the solver in `tools/levelgen/`. Tags as in `README.md`; `[data]` = measured from the reference banks.

## What the reference does

- Levels are **pre-generated offline** and shipped as banks, not generated on the device. `[data]` (85,829 entries across all banks; 5,708 in the core size banks 4x4..12x12.)
- Each core bank is keyed by **rank 1..5**. `[data]`
- A separate small seeded-JSON source exists (`size`, `seed`, `regionSeed`, `bias`, prefill, `maxTech`, `steps`, `tier`). It carries no region grid, so the app has a runtime generator for that source. Not used for core levels. `[data]`
- Extra banks for special modes: single-region-heavy boards, "chained strategy", "hidden single L1" starters, "one fish" levels (a mode tied to the fish currency), color challenge, daily shape/digit puzzles, larger sizes (9 to 12). `[observed]` `[data]`

## Hard invariants (all 5,708 core entries satisfy these) `[data]`

1. Board is N x N, N in {4,5,6,7,8,9,10,12} for core banks. (11 appears in other banks.)
2. Region map has exactly **N regions**, ids 0..N-1, every cell assigned.
3. Every region is **4-connected** (contiguous).
4. Solution is stored as one column per row (length N). It is a valid arrangement: one dog per row, column and region, and no two dogs touch (adjacent rows differ by at least 2 columns).
5. The solution is **unique**. Checked with a full backtracking solver on every core entry: zero violations.
6. Region sizes range from 1 up. Singleton regions are allowed and common on large boards (see stats).

Generator rule: reject any candidate that fails 1-6. Uniqueness must be verified by an exhaustive solver, not by the deduction solver alone.

## Difficulty model `[data]`

Each entry stores `r` (1..5), per-level step counts `r1..r5`, and `steps`.

Verified relations over all core entries, zero exceptions:

- `rank == r == highest technique level used`.
- `steps == r1 + r2 + r3 + r4 + r5`.
- `r1 == N` always. Reading: the solver solves the board as a sequence of deduction steps; exactly N of them are level-1 steps (one per dog). Higher-level steps are extra deductions needed before those placements are possible. This reading is a `[guess]`; the numbers fit it.

Mean step profile by rank (N=8 as example, other sizes similar):

| Rank | Steps (N=8) | r1 | r2 | r3 | r4 | r5 |
|---|---|---|---|---|---|---|
| 1 | 8 | 8 | 0 | 0 | 0 | 0 |
| 2 | 9.5 | 8 | 1.5 | 0 | 0 | 0 |
| 3 | 10.9 | 8 | 1.7 | 1.2 | 0 | 0 |
| 4 | 16.5 | 8 | 2.8 | 1.5 | 4.3 | 0 |
| 5 | 22.3 | 8 | 2.3 | 1.5 | 8.7 | 1.9 |

Observations:

- Rank 1 has no deduction beyond direct singles: steps == N. Rank 2 adds about 1 to 3 level-2 steps. Rank 3 adds level-3 steps. Rank 4 and 5 jump in step count (level 4 steps dominate, level 5 appears only at rank 5).
- Step count grows with N: rank 5 averages about 12 at N=4, 16 at N=6, 22 at N=8, 26 at N=12. Maximums reach 40 to 53 at N=8 to 10.
- A numeric `rating` exists for ranks 3+: about 3,000 (rank 3), 7,100 (rank 4), 15,000 to 15,500 (rank 5). Looks like a scaled difficulty/Elo-style score. Rank 1 and 2 have none. Formula unknown.
- Level counts per rank are roughly even (100 to 300 per rank per size), with extra rank 4. Rank 1 is thin at large sizes (14 at N=10, none at N=12). Bigger boards start at rank 2.

Generator requirement: implement a human-style deduction solver with a **technique ladder of 5 levels**, and report per-level step counts. The reference's own technique definitions are not known (its banks store only counts per level). BarkLogic defines its own ladder and calibrates it against the reference (next section). Keep `rank = highest level used` and `steps = total deductions` so difficulty numbers stay comparable with the reference profile above.

## BarkLogic technique ladder (implemented, calibrated)

Defined in `tools/levelgen/solver.py` (`DEFAULT_LADDER`). Solve policy: apply the lowest-level technique that makes progress, one deduction per step. Eliminations forced by a placement (its row, column, region, and 8 neighbors) are free and not counted.

| Level | Technique | Meaning |
|---|---|---|
| 1 | single | A row, column or region has exactly one candidate cell: place a dog. Every placement is one L1 step, so `r1 == N`. |
| 2 | reg_line | A region's candidates all lie in one row (or column): clear that row (column) in every other region. |
| 3 | line_reg, sub2 | A row (column) whose candidates all lie in one region: clear that region elsewhere. Or two regions confined to the same two rows (columns), and the reverse. |
| 4 | ctr (immediate), sub3 | Assume a dog in a cell. If a row, column or region is left with no candidate, remove that cell. Also three-region/three-line subsets. |
| 5 | ctr:single | Assume a dog in a cell, propagate L1 placements; a contradiction removes the cell. |

How it was chosen: I ran candidate ladders over a sample of reference levels and compared the solver's rank with the stored rank and the mean `r2..r5` profile. Things learned:

- Ranks 1 and 2 matched the reference on every sampled level.
- Reference level 3 needs "line confined to one region" and pair subsets, but not contradiction.
- Reference levels 4 and 5 are solved by contradiction reasoning, and the stronger propagation does not split them further. They separate by amount: step counts and the share of level-5 steps. The split above (immediate contradiction vs contradiction with singles propagated) reproduces the level-4 and level-5 step profile best.
- Rank agreement on samples: 0.86 to 0.89 (sizes 5-6: 0.86, 7-8: 0.89, 9-12: 0.83). About 40% of reference rank-5 levels are solved by my solver at rank 4, so my rank 5 is a bit stricter than theirs.
- Mean step profile per rank matches the reference within noise at every size tested (e.g. 8x8 rank 5: reference steps 22.3, r4 8.7, r5 1.9; generated 22.1, 7.0, 2.1).

Treat the exact technique definitions as BarkLogic's own. The reference's rank labels are not reproduced level for level, only statistically.

## Region shape statistics `[data]`

Core banks, per size N: mean singleton regions per board, mean largest-region fraction of the board, and median sorted region sizes.

| N | Singletons (mean / max) | Largest region (mean / max frac) | Median sorted sizes |
|---|---|---|---|
| 4 | 0.31 / 2 | 0.46 / 0.69 | 2,3,4,7 |
| 5 | 0.61 / 3 | 0.38 / 0.56 | 2,3,4,7,9 |
| 6 | 0.84 / 3 | 0.33 / 0.56 | 1,3,5,7,9,12 |
| 7 | 0.93 / 3 | 0.29 / 0.49 | 1,3,5,7,9,11,14 |
| 8 | 0.95 / 4 | 0.25 / 0.41 | 1,3,5,7,9,11,12,16 |
| 9 | 0.93 / 3 | 0.24 / 0.42 | 1,3,4,6,8,10,12,15,19 |
| 10 | 1.55 / 4 | 0.22 / 0.47 | 1,1,3,6,9,11,13,15,18,21 |
| 12 | 2.72 / 6 | 0.22 / 0.62 | 1,1,1,2,2,7,11,15,19,23,27,31 |

So the sizes are strongly uneven: one big region (about a quarter of the board) and a spread of small ones, with a few singletons. Generator should produce this skew, not equal-size regions. At 12x12 a region can cover 62% of the board.

## Generation pipeline for BarkLogic

Implemented in `tools/levelgen/generate.py` (see `tools.md`):

1. Pick N and a target rank.
2. Place N dogs: random valid arrangement (one per row/column, no touching).
3. Grow N contiguous regions around the dogs, one dog per region, until the board is full. Per-region lognormal growth rates give the uneven sizes (one large region, several small, occasional singleton).
4. Random growth is rarely unique (about 17% at 6x6, 2% at 8x8, 1% at 10x10), so repair instead of rejecting: move single boundary cells between adjacent regions (both stay contiguous, dog cells never move) until the exhaustive solver counts one solution.
5. Walk over unique boards with the same moves, annealing toward the target rank and the reference mean step count. Reject moves that lose uniqueness, break solvability by the ladder, or grow a region past a cap (`FRAC_CAP`).
6. Keep a board when its rank is wanted and its step count is within 0.75x to 1.35x of the reference mean for that size and rank. For rank 4 (sizes 6 and up) also require at least 65% of the reference mean number of level-4 steps, otherwise rank-4 boards turn out to be rank-3 boards with one contradiction. Store `size`, `regionMap`, `solution`, `r`, `steps`, `r1..r5`, `seed`.
7. Offline: generate a pool per size and rank, then pick by the progression curve.

Bank file format is in `tools.md`. It is not required to mimic the reference's container.

### Near-duplicate rule (bank v3)

Exact-duplicate checks (8 symmetries, relabeling) are not enough. Boards that share a start seed share their dog layout and early region growth, and the annealing walk then keeps boards that differ by one or two cells. Players see these as the same level twice. Bank v2 had 4,314 such pairs (774 of 1,334 levels were in at least one pair).

Rule, implemented in `tools/levelgen/similarity.py` and used by `generate.py`, `build_v3.py`, `merge.py` and `validate.py`:

- Distance between two boards of the same size: apply each of the 8 board symmetries to one board, label every cell with the row of its region's dog (so region ids do not matter), count the cells whose labels differ, divide by N*N, take the minimum over the symmetries.
- Two kept levels of the same size need a distance above `THRESH[size]`: 0.30 for sizes 6 and up, 0.25 at 5x5, 0.20 at 4x4 (small boards have few distinct layouts).
- Applies across the whole size, all ranks together, not per rank.
- From size 8 up, no two kept levels of a size may share a dog layout (modulo the 8 symmetries), so no two levels have the same solution.
- Seeds are never reused by two kept levels of a size. The generator keeps at most one board per start seed (`one_per_seed`).

Fixed levels stay in place: `build_v3.py` visits levels in order (earlier index first), keeps a level if it is far enough from all kept ones, and refills the others in place at the same index and rank. If a slot cannot be refilled, it is removed and later indexes of that (size, rank) shift down.

Result (`data/levels/bank.json`, bank v3, 1,333 levels, all validated, no near-duplicates, none duplicating a reference board):

| Size | Levels per rank (1..5) |
|---|---|
| 4 | 3, 3, 3, 3, - |
| 5 | 6 each |
| 6 to 9 | 40 each |
| 10 | 40 each for ranks 2..5 |
| 11 | 32 each for ranks 2..5 |
| 12 | 54, 61, 67, 21 for ranks 2..5 (time-limited; more needs longer runs) |

Fit against the reference (rank 4 and 5, mean steps and mean level-4 / level-5 steps): within noise at sizes 6 to 9 and rank 4 at 10 and 12 (e.g. 8x8 rank 4: 17.1 steps, 4.5 level-4 steps vs reference 16.5 and 4.3). Weaker spots: 10x10 rank 5 runs short (20.7 steps vs 24.1) and 12x12 rank 4 runs long (23.5 vs 20.1). Region shape: singletons per board 1.04 / 1.54 / 1.86 at 8 / 10 / 12 (reference 0.95 / 1.55 / 2.72); largest region fraction 0.30 / 0.28 / 0.31 (reference 0.25 / 0.22 / 0.22), so large regions run a little big. Tune `SIGMA` and `FRAC_CAP` to tighten.

Known limits:
- 4x4: rank 5 is not reachable (the reference has 3 such levels). Ranks 1 to 4 are fine.
- 11x11 and 12x12: generation is slow (the contradiction levels run on every candidate): about 15 minutes of CPU for a few dozen levels. Rank 1 does not exist at that size, matching the reference.

## Special level types worth considering later `[data]`

- Single-region-heavy: one region is unusually big (field `maxRegionFrac`, about 0.2 on 8x8).
- Shape/digit boards: regions drawn as glyphs (a digit pattern field exists). Fun for daily puzzles. Dog version: paw or bone shaped regions.
- Starter dogs: the seeded JSON source has a prefill (1 piece) but no core bank entry has a prefill field. So core levels start empty.

## Open items

- The reference's own technique definitions and the `rating` formula are not recovered. BarkLogic uses its own calibrated ladder (above) and no rating.
- Progression policy (which rank at which level, how difficulty adapts) is in the game scripts and A/B configs; not covered here. See `open-questions.md`.
