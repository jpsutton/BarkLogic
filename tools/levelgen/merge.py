"""Merge per-size bank files into one bank, drop duplicates, and print counts.

Usage: python3 merge.py out.json in1.json in2.json ...
"""
import json
import sys

import solver
from validate import canonical

out = {}
seen = set()
dropped = 0
for f in sys.argv[2:]:
    for n, ranks in json.load(open(f))["sizes"].items():
        for rk, entries in ranks.items():
            for e in entries:
                c = canonical(e["size"], e["regionMap"])
                if c in seen:
                    dropped += 1
                    continue
                seen.add(c)
                out.setdefault(n, {}).setdefault(rk, []).append(e)
bank = {"format": "barklogic-bank-v1", "ladder": solver.DEFAULT_LADDER,
        "sizes": {n: {rk: out[n][rk] for rk in sorted(out[n])} for n in sorted(out, key=int)}}
json.dump(bank, open(sys.argv[1], "w"), separators=(",", ":"))
for n in bank["sizes"]:
    print(n, {rk: len(v) for rk, v in bank["sizes"][n].items()})
print("dropped duplicates:", dropped)
