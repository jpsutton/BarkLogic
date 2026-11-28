"""Merge per-size bank files into one bank, drop duplicates and near-duplicates, and print counts.

Usage: python3 merge.py out.json in1.json in2.json ...

Boards are taken in input order. A board is dropped when it is an exact duplicate (8 symmetries,
relabeling), a near-duplicate of an already kept board of the same size (see similarity.py), or
reuses a seed already kept at that size.
"""
import json
import sys

import similarity
import solver
from validate import canonical

out = {}
seen = set()
kept = {}
dropped = {"exact": 0, "near": 0, "seed": 0}
for f in sys.argv[2:]:
    for n, ranks in json.load(open(f))["sizes"].items():
        for rk, entries in ranks.items():
            for e in entries:
                c = canonical(e["size"], e["regionMap"])
                if c in seen:
                    dropped["exact"] += 1
                    continue
                k = kept.setdefault(e["size"], similarity.Kept(e["size"]))
                if e["seed"] in k.seeds:
                    dropped["seed"] += 1
                    continue
                if k.too_close(e):
                    dropped["near"] += 1
                    continue
                seen.add(c)
                k.add(e)
                out.setdefault(n, {}).setdefault(rk, []).append(e)
bank = {"format": "barklogic-bank-v1", "ladder": solver.DEFAULT_LADDER,
        "sizes": {n: {rk: out[n][rk] for rk in sorted(out[n])} for n in sorted(out, key=int)}}
json.dump(bank, open(sys.argv[1], "w"), separators=(",", ":"))
for n in bank["sizes"]:
    print(n, {rk: len(v) for rk, v in bank["sizes"][n].items()})
print("dropped:", dropped)
