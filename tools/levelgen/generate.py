"""BarkLogic level generator.

Pipeline (see spec/generator.md):
  1. random valid dog arrangement (one per row/column, no touching)
  2. grow N contiguous regions, one per dog, with uneven sizes
  3. keep only boards with exactly one solution
  4. grade with the deduction ladder in solver.py; keep boards whose rank matches the target

Usage:
  python3 generate.py --sizes 6,7,8 --per-rank 10 --out ../../data/levels/bank.json --seed 1
"""
import argparse
import json
import math
import random
import sys
import time

import solver

# Region growth skew per board size, fitted against the reference banks' region-size
# statistics (see spec/generator.md). sigma is the lognormal spread of per-region growth rates.
SIGMA = {4: 0.9, 5: 0.9, 6: 0.9, 7: 0.8, 8: 0.7, 9: 0.7, 10: 0.8, 11: 0.9, 12: 1.0}

# Largest-region cap as a fraction of the board (reference maxima, rounded).
FRAC_CAP = {4: 0.69, 5: 0.56, 6: 0.56, 7: 0.45, 8: 0.38, 9: 0.38, 10: 0.40, 11: 0.40, 12: 0.40}

# Accept a board for rank k only if its step count is within this window of the mean.
STEP_WINDOW = (0.75, 1.35)

# Mean number of level-4 steps in reference rank-4 levels. Rank-4 boards must use level 4 at
# least RANK4_MIN_SHARE of this, otherwise they are just rank-3 boards with one contradiction.
R4_MEAN = {4: 3.1, 5: 4.0, 6: 3.6, 7: 4.9, 8: 4.3, 9: 4.1, 10: 4.1, 11: 4.5, 12: 4.8}
RANK4_MIN_SHARE = 0.65

DEADLINE = None  # wall-clock limit set by --time-limit; generation stops and returns what it has


def random_solution(n, rng):
    """Column per row; adjacent rows differ by at least 2 columns (no touching)."""
    cols = [0] * n
    used = [False] * n

    def rec(r):
        if r == n:
            return True
        order = list(range(n))
        rng.shuffle(order)
        for c in order:
            if used[c] or (r and abs(cols[r - 1] - c) <= 1):
                continue
            cols[r] = c
            used[c] = True
            if rec(r + 1):
                return True
            used[c] = False
        return False

    if not rec(0):
        raise RuntimeError("no arrangement for n=%d" % n)
    return cols


def grow_regions(n, sol, rng, sigma):
    """Grow one contiguous region per dog until the grid is full."""
    reg = [-1] * (n * n)
    rate = [math.exp(rng.gauss(0, sigma)) for _ in range(n)]
    frontier = [set() for _ in range(n)]

    def add_frontier(g, i):
        r, c = divmod(i, n)
        for dr, dc in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            rr, cc = r + dr, c + dc
            if 0 <= rr < n and 0 <= cc < n and reg[rr * n + cc] < 0:
                frontier[g].add(rr * n + cc)

    for g in range(n):
        i = g * n + sol[g]
        reg[i] = g
    for g in range(n):
        add_frontier(g, g * n + sol[g])
    left = n * n - n
    while left:
        live = [g for g in range(n) if frontier[g]]
        g = rng.choices(live, weights=[rate[x] for x in live])[0]
        i = rng.choice(tuple(frontier[g]))
        reg[i] = g
        for h in range(n):
            frontier[h].discard(i)
        add_frontier(g, i)
        left -= 1
    # shuffle region ids so id order does not leak row order
    perm = list(range(n))
    rng.shuffle(perm)
    return [perm[g] for g in reg]


def make_entry(n, reg, res, seed):
    r = res["r"]
    return {
        "seed": seed,
        "size": n,
        "regionMap": reg,
        "solution": None,  # filled by caller
        "r": res["rank"],
        "steps": res["steps"],
        "r1": r[0], "r2": r[1], "r3": r[2], "r4": r[3], "r5": r[4],
    }


def solution_of(n, reg):
    """Unique solution as column per row, via the exhaustive solver."""
    cols = [-1] * n
    out = []

    def rec(r, uc, ug):
        if out:
            return
        if r == n:
            out.append(cols[:])
            return
        for c in range(n):
            if uc >> c & 1 or (r and abs(cols[r - 1] - c) <= 1):
                continue
            g = reg[r * n + c]
            if ug >> g & 1:
                continue
            cols[r] = c
            rec(r + 1, uc | 1 << c, ug | 1 << g)

    rec(0, 0, 0)
    return out[0]


# Mean solve steps per (size, rank) in the reference banks; used as the walk target.
STEP_MEAN = {
    4: {1: 4.0, 2: 5.0, 3: 6.2, 4: 8.9, 5: 12.0},
    5: {1: 5.0, 2: 6.2, 3: 6.8, 4: 11.4, 5: 13.7},
    6: {1: 6.0, 2: 7.4, 3: 8.4, 4: 12.1, 5: 16.0},
    7: {1: 7.0, 2: 8.5, 3: 9.7, 4: 14.9, 5: 19.1},
    8: {1: 8.0, 2: 9.5, 3: 10.9, 4: 16.5, 5: 22.3},
    9: {1: 9.0, 2: 10.7, 3: 12.1, 4: 17.1, 5: 23.3},
    10: {1: 10.0, 2: 11.7, 3: 12.9, 4: 18.1, 5: 24.1},
    11: {1: 11.0, 2: 12.6, 3: 14.0, 4: 19.1, 5: 25.0},
    12: {1: 12.0, 2: 13.6, 3: 15.0, 4: 20.1, 5: 25.8},
}


def neighbors4(n, i):
    r, c = divmod(i, n)
    for dr, dc in ((1, 0), (-1, 0), (0, 1), (0, -1)):
        rr, cc = r + dr, c + dc
        if 0 <= rr < n and 0 <= cc < n:
            yield rr * n + cc


def connected_without(n, reg, g, x):
    cells = [i for i in range(n * n) if reg[i] == g and i != x]
    if not cells:
        return False
    seen = {cells[0]}
    stack = [cells[0]]
    cs = set(cells)
    while stack:
        i = stack.pop()
        for j in neighbors4(n, i):
            if j in cs and j not in seen:
                seen.add(j)
                stack.append(j)
    return len(seen) == len(cs)


def propose_move(n, reg, sol, rng):
    """Move one non-dog boundary cell to a neighboring region. Returns (cell, new_region) or None."""
    dogs = {r * n + sol[r] for r in range(n)}
    for _ in range(30):
        x = rng.randrange(n * n)
        if x in dogs:
            continue
        opts = {reg[j] for j in neighbors4(n, x)} - {reg[x]}
        if not opts:
            continue
        if connected_without(n, reg, reg[x], x):
            return x, rng.choice(sorted(opts))
    return None


def expired():
    return DEADLINE is not None and time.time() > DEADLINE


def too_big(n, reg):
    cnt = {}
    for g in reg:
        cnt[g] = cnt.get(g, 0) + 1
    return max(cnt.values()) > FRAC_CAP[n] * n * n


def in_window(n, res):
    m = STEP_MEAN[n][res["rank"]]
    if not (STEP_WINDOW[0] * m <= res["steps"] <= STEP_WINDOW[1] * m):
        return False
    if res["rank"] == 4 and n >= 6 and res["r"][3] < RANK4_MIN_SHARE * R4_MEAN[n]:
        return False
    return True


def step_score(n, res, target):
    if not res["solved"]:
        return None
    return abs(res["rank"] - target) * 100 + abs(res["steps"] - STEP_MEAN[n][target])


def generate(n, want, rng, max_tries=200000, sigma=None, per_start=400, accept=None, one_per_seed=False):
    """Return (dict rank -> entries, iterations). `want` maps rank -> count.

    Start from a random board, repair it to a unique solution by boundary moves, then walk
    over unique boards (annealing toward the target rank and mean step count), collecting
    every distinct board whose rank matches a requested rank.

    accept(entry) -> bool, if given, can veto a candidate (used for near-duplicate filtering; it may
    record the entry as a side effect when it returns True). With one_per_seed, a start seed
    contributes at most one board, so no two kept levels share a seed.
    """
    sigma = SIGMA[n] if sigma is None else sigma
    got = {rk: [] for rk in want}
    seen = set()
    iters = 0
    while any(len(got[rk]) < want[rk] for rk in want) and iters < max_tries and not expired():
        open_ranks = [rk for rk in want if len(got[rk]) < want[rk]]
        target = rng.choice(open_ranks)
        seed = rng.getrandbits(32)
        brng = random.Random(seed)
        sol = random_solution(n, brng)
        reg = grow_regions(n, sol, brng, sigma)
        # repair: minimize solution count (capped)
        cnt = solver.count_solutions(n, reg, 40)
        for _ in range(per_start):
            iters += 1
            if expired():
                break
            if cnt == 1:
                break
            mv = propose_move(n, reg, sol, brng)
            if not mv:
                continue
            x, g = mv
            old = reg[x]
            reg[x] = g
            c2 = solver.count_solutions(n, reg, 40)
            if c2 <= cnt:
                cnt = c2
            else:
                reg[x] = old
        if cnt != 1:
            continue
        res = solver.solve(n, reg)
        cur = step_score(n, res, target)
        temp = 3.0
        for _ in range(per_start):
            iters += 1
            if expired():
                break
            if (res["solved"] and res["rank"] in want and len(got[res["rank"]]) < want[res["rank"]]
                    and in_window(n, res) and not too_big(n, reg)):
                key = tuple(reg)
                if key not in seen:
                    seen.add(key)
                    e = make_entry(n, list(reg), res, seed)
                    e["solution"] = list(sol)
                    if accept is not None and not accept(e):
                        e = None  # stays in `seen`: kept sets only grow, so a rejection is final
                    if e is not None:
                        got[res["rank"]].append(e)
                        if one_per_seed or res["rank"] == target:
                            break
            mv = propose_move(n, reg, sol, brng)
            if not mv:
                continue
            x, g = mv
            old = reg[x]
            reg[x] = g
            if too_big(n, reg) or solver.count_solutions(n, reg, 2) != 1:
                reg[x] = old
                continue
            r2 = solver.solve(n, reg)
            sc = step_score(n, r2, target)
            if sc is None:
                reg[x] = old
                continue
            if cur is None or sc <= cur or brng.random() < math.exp(-(sc - cur) / temp):
                res, cur = r2, sc
            else:
                reg[x] = old
    return got, iters


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--sizes", default="6,7,8")
    ap.add_argument("--per-rank", type=int, default=10)
    ap.add_argument("--ranks", default="1,2,3,4,5")
    ap.add_argument("--out", required=True)
    ap.add_argument("--seed", type=int, default=1)
    ap.add_argument("--max-tries", type=int, default=200000)
    ap.add_argument("--time-limit", type=float, default=None, help="seconds per size; return what exists when hit")
    a = ap.parse_args()
    rng = random.Random(a.seed)
    ranks = [int(x) for x in a.ranks.split(",")]
    bank = {}
    for n in [int(x) for x in a.sizes.split(",")]:
        t0 = time.time()
        global DEADLINE
        DEADLINE = t0 + a.time_limit if a.time_limit else None
        got, tries = generate(n, {rk: a.per_rank for rk in ranks}, rng, a.max_tries)
        bank[str(n)] = {str(rk): got[rk] for rk in ranks}
        print("n=%d iters=%d %.1fs counts=%s" % (n, tries, time.time() - t0,
              {rk: len(got[rk]) for rk in ranks}), file=sys.stderr)
    with open(a.out, "w") as f:
        json.dump({"format": "barklogic-bank-v1", "ladder": solver.DEFAULT_LADDER, "sizes": bank}, f)


if __name__ == "__main__":
    main()
