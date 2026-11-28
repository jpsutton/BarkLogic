# Tools

Everything here is Python 3 (3.14 used), run from the repo, standard library only.

Layout:

```
tools/
  levelgen/      level generation and validation (ships with the game's content pipeline)
data/levels/     generated level banks
```

## levelgen

### `tools/levelgen/solver.py`

Deduction solver and exhaustive solution counter. Library, no CLI.

- `solve(n, region_map, ladder=None)` returns `{solved, rank, steps, r:[r1..r5], dogs}`. Applies techniques lowest level first, one deduction per step, and counts steps per level. `rank` = highest level used. Placements are L1 steps, so `r1 == N`.
- `count_solutions(n, region_map, cap=2)` exhaustive backtracking, returns `min(count, cap)`. Used for the uniqueness check.
- `DEFAULT_LADDER` is the calibrated ladder (see `generator.md`). A ladder is a list of levels, each a list of technique names tried in order.
- Techniques: `single`, `reg_line`, `line_reg`, `sub2`, `sub3`, `ctr:<props>` (contradiction after assuming a dog; props = `+`-joined technique names to propagate; empty = immediate contradiction), plus `ctrR:` and `ctrL:` variants that check regions only or lines only.
- Region maps are row-major lists of N*N region ids; cell index = `row * N + col`.

### `tools/levelgen/generate.py`

Level generator CLI.

```
python3 generate.py --sizes 6,7,8 --per-rank 40 --ranks 1,2,3,4,5 --out bank.json --seed 1
```

Options: `--sizes`, `--per-rank`, `--ranks`, `--out`, `--seed`, `--max-tries`, `--time-limit SECONDS` (per size; stops and writes whatever it has, needed for 12x12). Output is a bank JSON (format below). Method, in order:

1. Random valid dog arrangement (`random_solution`).
2. Grow N contiguous regions, one per dog, with per-region lognormal growth rates (`grow_regions`, spread = `SIGMA[n]`) for uneven sizes.
3. Repair to a unique solution by moving single boundary cells between adjacent regions (`propose_move`: keeps both regions contiguous, never moves a dog's cell), minimizing the capped solution count.
4. Walk over unique boards by the same moves, annealing toward the target rank and the reference mean step count (`STEP_MEAN`). Reject moves that lose uniqueness, make the ladder fail, or grow a region beyond `FRAC_CAP[n]` of the board.
5. Keep a board when its rank is wanted, its steps are inside `STEP_WINDOW` of the reference mean for that size and rank, and (rank 4, size 6+) its level-4 step count is at least `RANK4_MIN_SHARE * R4_MEAN[n]`; deduplicate on the way.

Tuning tables are at the top of the file: `SIGMA`, `FRAC_CAP`, `STEP_WINDOW`, `STEP_MEAN`, `R4_MEAN`, `RANK4_MIN_SHARE`. Cost grows quickly with size (the contradiction techniques dominate): about 10 s for 40 levels per rank at 7x7, several minutes at 10x10, longer at 12x12. Run in parallel, one process per size or seed, then merge.

### `tools/levelgen/validate.py`

```
python3 validate.py bank.json
```

Independent check of a bank. Per level: region ids 0..N-1, 4-connected regions, solution is a column permutation, no touching dogs, one dog per region, exhaustive uniqueness, stored `r`, `steps` and `r1..r5` equal the solver's output, `rank == highest level used`, `steps == sum(r1..r5)`, `r1 == N`. Also flags duplicate boards under the 8 board symmetries and region relabeling (`canonical`), near-duplicates (see `similarity.py`) and reused seeds within a size. Exit code 1 on any violation.

### `tools/levelgen/merge.py`

```
python3 merge.py data/levels/bank.json part1.json part2.json ...
```

Merges per-size bank files in input order. Drops exact duplicates (same canonical form), near-duplicates of an already kept board of the same size (`similarity.py`) and reused seeds; prints counts per size and rank and how many it dropped for each reason.

### `tools/levelgen/similarity.py`

Near-duplicate metric (rule in `generator.md`, "Near-duplicate rule"). `forms(n, reg, sol)` returns the 8 symmetry label grids of a board (each cell labeled with the row of its region's dog); `dist(n, a, b)` is the smallest fraction of differing cells over the symmetries, taken in both directions; `layout_key(n, sol)` is the canonical dog layout; `Kept(n)` holds the kept boards of one size and answers `too_close(entry)` using `THRESH` (minimum distance per size) and, from size `LAYOUT_MIN` (8) up, the distinct-layout rule. Library only, no command line.

### `tools/levelgen/build_v3.py`

Rebuilds a bank without near-duplicates and keeps level positions stable.

```
python3 build_v3.py plan   old.json plan.json
python3 build_v3.py fill   plan.json out.json --size N --rank R --want K --time-limit S --seed X
python3 build_v3.py merge  plan.json new.json cand1.json cand2.json ...
```

`plan` visits levels in order (index first, then rank) and keeps a level only if it is far enough from all kept levels of its size; the rest become open slots. `fill` generates replacement candidates for one (size, rank) with the same generator (`one_per_seed`, `accept` hook), checking each against the kept set. `merge` re-tests every filled slot with the current metric, fills the open slots in place from the candidate files (in order, each checked against everything kept so far), and writes the bank plus `new.json.plan.json`. Slots that cannot be filled are removed; the command prints which (size, rank) lists shifted. Run `fill` for many (size, rank, seed) combinations in parallel; large boards are slow (about one level per 10 to 25 minutes of CPU at 12x12).

### Bank format (`barklogic-bank-v1`)

```json
{
  "format": "barklogic-bank-v1",
  "ladder": [["single"], ["reg_line"], ...],
  "sizes": { "8": { "1": [ <entry>, ... ], "2": [ ... ] } }
}
```

Entry: `seed`, `size`, `regionMap` (N*N ints, row-major), `solution` (N ints, column per row), `r` (rank), `steps`, `r1`..`r5`. Field names match the reference game's level data. The reference also stores difficulty ratings and bookkeeping fields; BarkLogic does not (yet).

## Reproduce the generated bank

Bank v3 (current) is bank v2 with near-duplicates replaced. Bank v2 was generated in passes (sizes 4 to 10, then rank 4 and 12x12 again after the rank-4 rule and the 12x12 region cap) with `generate.py`, `merge.py` and `validate.py`; that history is below. To rebuild v3 from a v2-style bank:

```
python3 build_v3.py plan ../../data/levels/bank-v2.json /tmp/plan.json
# one fill task per (size, rank) that has open slots, many seeds in parallel for 11x11 and 12x12
python3 build_v3.py fill /tmp/plan.json /tmp/r1/s7_r3.json --size 7 --rank 3 --time-limit 600 --seed 73
python3 build_v3.py merge /tmp/plan.json /tmp/bank-v3.json /tmp/r1/s*.json
# repeat fill with the new /tmp/bank-v3.json.plan.json for sizes that still have open slots, then merge again
python3 validate.py /tmp/bank-v3.json
```

History of the v2 passes:

The shipped bank was built in two passes: sizes 4 to 10 first, then rank 4 (sizes 6 to 10) and all of 12x12 regenerated after the rank-4 rule and the 12x12 region cap were added. Run from `tools/levelgen`; seeds are fixed so results repeat on the same Python version.

```
python3 generate.py --sizes 4 --per-rank 3 --ranks 1,2,3,4 --out /tmp/n4.json --seed 101 --max-tries 60000
python3 generate.py --sizes 5 --per-rank 6 --out /tmp/n5.json --seed 102
python3 generate.py --sizes 6 --per-rank 40 --out /tmp/n6.json --seed 116     # same for 7, 8, 9 (seeds 117, 118, 119)
python3 generate.py --sizes 10 --per-rank 40 --ranks 2,3,4,5 --out /tmp/n10.json --seed 120
# rank 4 redo, sizes 6..10
python3 generate.py --sizes 8 --ranks 4 --per-rank 40 --out /tmp/r4_n8.json --seed 158 --time-limit 900
# 11x11 and 12x12 (second pass, appended to the first bank): 8 and 14 seeds in parallel, a few levels per rank each
python3 generate.py --sizes 11 --per-rank 4 --ranks 2,3,4,5 --out /tmp/n11_1.json --seed 171 --time-limit 900
# first pass 12x12, 16 seeds in parallel (161..1616), 3 levels per rank each
python3 generate.py --sizes 12 --per-rank 3 --ranks 2,3,4,5 --out /tmp/n12_1.json --seed 161 --time-limit 900
python3 merge.py ../../data/levels/bank.json /tmp/n*.json /tmp/r4_n*.json   # after dropping the superseded rank-4 and 12x12 entries
python3 validate.py ../../data/levels/bank.json
```

Exact seed lists are not essential: any run of these commands gives a valid bank with the same statistics.
