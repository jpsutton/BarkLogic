"""Near-duplicate metric for level boards.

Two boards of the same size are compared after applying the best of the 8 board symmetries. Each
region is labeled by the row of its dog (after the symmetry), so relabeling is free. The distance
is the fraction of cells whose label differs, minimized over the symmetries. 0 = same board.
"""


def _transforms(n):
    """Index maps for the 8 symmetries: new_index -> old_index."""
    maps = []
    for rot in range(4):
        for flip in (False, True):
            m = []
            for r in range(n):
                for c in range(n):
                    rr, cc = r, c
                    if flip:
                        cc = n - 1 - cc
                    for _ in range(rot):
                        rr, cc = cc, n - 1 - rr
                    m.append(rr * n + cc)
            maps.append(m)
    return maps


_T = {}


def transforms(n):
    if n not in _T:
        _T[n] = _transforms(n)
    return _T[n]


def forms(n, reg, sol):
    """The 8 label grids of a board. Label of a cell = row of its region's dog (in that frame)."""
    dogs = {r * n + sol[r] for r in range(n)}
    out = []
    for m in transforms(n):
        g = [reg[i] for i in m]
        drow = {}
        for new_i, old_i in enumerate(m):
            if old_i in dogs:
                drow[g[new_i]] = new_i // n
        out.append(tuple(drow[x] for x in g))
    return out


def dist_forms(a_identity, b_forms):
    n2 = len(a_identity)
    best = n2
    for f in b_forms:
        d = 0
        for x, y in zip(a_identity, f):
            if x != y:
                d += 1
                if d >= best:
                    break
        if d < best:
            best = d
    return best / n2


def dist(n, ea, eb):
    """Symmetric distance: the smaller of the two directions."""
    fa = forms(n, ea["regionMap"], ea["solution"])
    fb = forms(n, eb["regionMap"], eb["solution"])
    return min(dist_forms(fa[0], fb), dist_forms(fb[0], fa))


def layout_key(n, sol):
    """Canonical dog layout under the 8 symmetries."""
    dogs = {r * n + sol[r] for r in range(n)}
    return min(tuple(sorted(i for i in range(n * n) if m[i] in dogs)) for m in transforms(n))


# Minimum distance between any two kept levels of the same size (fraction of cells that must
# differ after the best symmetry). Small boards have few distinct layouts, so they get a lower bar.
THRESH = {4: 0.20, 5: 0.25, 6: 0.30, 7: 0.30, 8: 0.30, 9: 0.30, 10: 0.30, 11: 0.30, 12: 0.30}


# From this size up the number of dog layouts is huge, so every kept level must also have a dog layout
# (modulo the 8 symmetries) that no other kept level of that size has: no two levels share a solution.
LAYOUT_MIN = 8


class Kept:
    """Set of kept boards of one size, with a fast near-duplicate test."""

    def __init__(self, n):
        self.n = n
        self.t = THRESH[n]
        self.forms = []  # 8 label grids per kept board
        self.seeds = set()
        self.layouts = set()  # canonical dog layouts; used for sizes >= LAYOUT_MIN

    def too_close(self, e):
        if self.n >= LAYOUT_MIN and layout_key(self.n, e["solution"]) in self.layouts:
            return True
        f0 = forms(self.n, e["regionMap"], e["solution"])
        for other in self.forms:
            # labels depend on each board's own frame, so test both directions
            if dist_forms(f0[0], other) <= self.t or dist_forms(other[0], f0) <= self.t:
                return True
        return False

    def add(self, e):
        self.forms.append(forms(self.n, e["regionMap"], e["solution"]))
        self.seeds.add(e["seed"])
        if self.n >= LAYOUT_MIN:
            self.layouts.add(layout_key(self.n, e["solution"]))
