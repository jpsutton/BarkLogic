"""Build bank v3: drop near-duplicate levels from a bank and refill the freed slots in place.

Usage:
  python3 build_v3.py plan   old.json plan.json
  python3 build_v3.py fill   plan.json round.json --size N --rank R --time-limit S --seed X
  python3 build_v3.py merge  plan.json out.json round1.json [round2.json ...]
See spec/generator.md ("Near-duplicate rule").
"""
import argparse
import json
import random
import sys
import time

import generate
import similarity as S
import solver


def order_key(rank, idx):
    return (idx, rank)  # earlier index first, so the fixed-progression levels win ties


def plan(old):
    """Greedy keep in order. Returns plan dict: kept entries per (size, rank, idx) and open slots."""
    out = {"ladder": old["ladder"], "sizes": {}}
    for n_s, ranks in old["sizes"].items():
        n = int(n_s)
        kept = S.Kept(n)
        ents = [(int(rk), i, e) for rk, lst in ranks.items() for i, e in enumerate(lst)]
        ents.sort(key=lambda t: order_key(t[0], t[1]))
        slots = {rk: [None] * len(lst) for rk, lst in ranks.items()}
        open_ = []
        for rk, i, e in ents:
            if e["seed"] in kept.seeds or kept.too_close(e):
                open_.append([rk, i])
            else:
                kept.add(e)
                slots[str(rk)][i] = e
        out["sizes"][n_s] = {"slots": slots, "open": open_}
    return out


def kept_from_plan(pl, n):
    k = S.Kept(n)
    for rk, lst in pl["sizes"][str(n)]["slots"].items():
        for e in lst:
            if e is not None:
                k.add(e)
    return k


def fill(pl, n, rk, time_limit, seed, want=None):
    need = sum(1 for r, _ in pl["sizes"][str(n)]["open"] if r == rk)
    if need == 0:
        return []
    kept = kept_from_plan(pl, n)
    mine = []

    def accept(e):
        if e["seed"] in kept.seeds or kept.too_close(e):
            return False
        kept.add(e)  # later candidates in this task must also differ from this one
        mine.append(e)
        return True

    generate.DEADLINE = time.time() + time_limit
    rng = random.Random(seed)
    want = want or need + max(2, need // 2)  # surplus: cross-rank conflicts are resolved at merge
    generate.generate(n, {rk: want}, rng, max_tries=10 ** 9, accept=accept, one_per_seed=True)
    return mine


def revalidate(d, n):
    """Re-test every filled slot in order with the current metric; reopen any that fail. Returns Kept."""
    kept = S.Kept(n)
    cells = sorted(((int(rk), i) for rk, lst in d["slots"].items() for i in range(len(lst))),
                   key=lambda t: order_key(*t))
    for rk, i in cells:
        e = d["slots"][str(rk)][i]
        if e is None:
            continue
        if e["seed"] in kept.seeds or kept.too_close(e):
            d["slots"][str(rk)][i] = None
            d["open"].append([rk, i])
        else:
            kept.add(e)
    return kept


def merge(pl, rounds):
    for n_s, d in pl["sizes"].items():
        n = int(n_s)
        d["open"] = [list(x) for x in {tuple(x) for x in d["open"]}]
        kept = revalidate(d, n)
        cands = {}
        for rd in rounds:
            for e in rd.get(n_s, []):
                cands.setdefault(e["r"], []).append(e)
        still = []
        for rk, i in sorted(d["open"], key=lambda t: order_key(t[0], t[1])):
            placed = False
            lst = cands.get(rk, [])
            while lst:
                e = lst.pop(0)
                if e["seed"] in kept.seeds or kept.too_close(e):
                    continue
                kept.add(e)
                d["slots"][str(rk)][i] = e
                placed = True
                break
            if not placed:
                still.append([rk, i])
        d["open"] = still
    return pl


def assemble(pl):
    """Bank with slots in place; unfilled slots are dropped (later indexes shift)."""
    sizes = {}
    shifted = {}
    for n_s in sorted(pl["sizes"], key=int):
        d = pl["sizes"][n_s]
        sizes[n_s] = {}
        for rk in sorted(d["slots"]):
            lst = d["slots"][rk]
            out = [e for e in lst if e is not None]
            if len(out) != len(lst):
                first_gap = next(i for i, e in enumerate(lst) if e is None)
                shifted[(n_s, rk)] = (first_gap, len(lst) - len(out))
            sizes[n_s][rk] = out
    return {"format": "barklogic-bank-v1", "ladder": pl["ladder"], "sizes": sizes}, shifted


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("cmd")
    ap.add_argument("files", nargs="+")
    ap.add_argument("--size", type=int)
    ap.add_argument("--rank", type=int)
    ap.add_argument("--time-limit", type=float, default=600)
    ap.add_argument("--seed", type=int, default=1)
    ap.add_argument("--want", type=int, default=None, help="stop after this many levels (default: open slots x1.5)")
    a = ap.parse_args()
    if a.cmd == "plan":
        pl = plan(json.load(open(a.files[0])))
        json.dump(pl, open(a.files[1], "w"), separators=(",", ":"))
        for n_s, d in pl["sizes"].items():
            tot = sum(len(v) for v in d["slots"].values())
            print("size", n_s, "levels", tot, "open slots", len(d["open"]), file=sys.stderr)
    elif a.cmd == "fill":
        pl = json.load(open(a.files[0]))
        got = fill(pl, a.size, a.rank, a.time_limit, a.seed, a.want)
        json.dump({str(a.size): got}, open(a.files[1], "w"), separators=(",", ":"))
        print("size", a.size, "rank", a.rank, "generated", len(got), file=sys.stderr)
    elif a.cmd == "merge":
        pl = json.load(open(a.files[0]))
        rounds = [json.load(open(f)) for f in a.files[2:]]
        # per-size candidate lists may come in several files; combine them
        comb = {}
        for rd in rounds:
            for n_s, lst in rd.items():
                comb.setdefault(n_s, []).extend(lst)
        pl = merge(pl, [comb])
        pl_path = a.files[1] + ".plan.json"
        json.dump(pl, open(pl_path, "w"), separators=(",", ":"))
        bank, shifted = assemble(pl)
        json.dump(bank, open(a.files[1], "w"), separators=(",", ":"))
        for n_s, d in pl["sizes"].items():
            print("size", n_s, "still open", len(d["open"]), file=sys.stderr)
        print("index shifts (size,rank)->(first gap, removed):", shifted, file=sys.stderr)


if __name__ == "__main__":
    main()
