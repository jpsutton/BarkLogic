"""Validate a BarkLogic level bank against the invariants in spec/generator.md.

Usage: python3 validate.py bank.json

Checks per level: size, region ids 0..N-1, 4-connected regions, valid solution (one per row,
column, region, no touching), exhaustive uniqueness, stored rank/steps/r1..r5 match the solver,
rank == highest level used, steps == sum(r), r1 == N. Also reports duplicates, including
duplicates under the 8 board symmetries, near-duplicates (distance <= similarity.THRESH[size], best
symmetry, regions labeled by dog row) and reused seeds within a size. Exit code 1 on any violation.
"""
import collections
import json
import sys

import similarity
import solver


def contiguous(n, reg):
    by = collections.defaultdict(set)
    for i, g in enumerate(reg):
        by[g].add(i)
    for cells in by.values():
        start = next(iter(cells))
        seen = {start}
        stack = [start]
        while stack:
            i = stack.pop()
            r, c = divmod(i, n)
            for dr, dc in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                rr, cc = r + dr, c + dc
                j = rr * n + cc
                if 0 <= rr < n and 0 <= cc < n and j in cells and j not in seen:
                    seen.add(j)
                    stack.append(j)
        if seen != cells:
            return False
    return True


def canonical(n, reg):
    """Canonical form of a region map under the 8 symmetries and region relabeling."""
    grid = [reg[r * n:(r + 1) * n] for r in range(n)]
    forms = []
    g = grid
    for _ in range(4):
        g = [list(row) for row in zip(*g[::-1])]  # rotate
        for h in (g, [row[::-1] for row in g]):
            flat = [x for row in h for x in row]
            lab = {}
            out = []
            for x in flat:
                if x not in lab:
                    lab[x] = len(lab)
                out.append(lab[x])
            forms.append(tuple(out))
    return min(forms)


def check_entry(e):
    errs = []
    n = e["size"]
    reg, sol = e["regionMap"], e["solution"]
    if len(reg) != n * n:
        return ["regionMap length"]
    if sorted(set(reg)) != list(range(n)):
        errs.append("region ids are not 0..N-1")
    if not contiguous(n, reg):
        errs.append("non-contiguous region")
    if len(sol) != n or sorted(sol) != list(range(n)):
        errs.append("solution is not a column permutation")
    else:
        if any(abs(sol[i] - sol[i + 1]) <= 1 for i in range(n - 1)):
            errs.append("dogs touch")
        if len({reg[i * n + sol[i]] for i in range(n)}) != n:
            errs.append("two dogs share a region")
    if solver.count_solutions(n, reg, 2) != 1:
        errs.append("solution not unique")
    res = solver.solve(n, reg)
    if not res["solved"]:
        errs.append("ladder cannot solve")
    else:
        r = [e["r1"], e["r2"], e["r3"], e["r4"], e["r5"]]
        if r != res["r"]:
            errs.append("r1..r5 mismatch")
        if e["steps"] != res["steps"] or e["steps"] != sum(r):
            errs.append("steps mismatch")
        if e["r"] != res["rank"]:
            errs.append("rank mismatch")
        if r[0] != n:
            errs.append("r1 != N")
        if [res["dogs"][i] for i in range(n)] and sorted(d % n for d in res["dogs"]) != list(range(n)):
            errs.append("solver dogs invalid")
    return errs


def main():
    bank = json.load(open(sys.argv[1]))
    bad = 0
    total = 0
    canon = {}
    dup = 0
    near = 0
    kept = {}
    sizes_order = sorted(bank["sizes"], key=int)
    for n in sizes_order:
        ranks = bank["sizes"][n]
        for rk, entries in ranks.items():
            for e in entries:
                total += 1
                errs = check_entry(e)
                if str(e["r"]) != rk:
                    errs.append("filed under wrong rank")
                c = canonical(e["size"], e["regionMap"])
                if c in canon:
                    dup += 1
                    errs.append("duplicate of an earlier level")
                canon[c] = True
                k = kept.setdefault(e["size"], similarity.Kept(e["size"]))
                if e["seed"] in k.seeds:
                    errs.append("seed reused within size")
                if k.too_close(e):
                    near += 1
                    errs.append("near-duplicate of an earlier level")
                k.add(e)
                if errs:
                    bad += 1
                    print("BAD", n, rk, e["seed"], errs)
    print("checked %d levels, %d with violations, %d duplicates, %d near-duplicates" % (total, bad, dup, near))
    sys.exit(1 if bad else 0)


if __name__ == "__main__":
    main()
