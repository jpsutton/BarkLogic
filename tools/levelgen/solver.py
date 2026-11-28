"""Deduction solver with a 5-level technique ladder for the BarkLogic puzzle.

Board: N x N, regionMap = list of N*N region ids (0..N-1), row-major.
Rules: one dog per row, column and region; no two dogs touch (8-neighborhood).

Techniques (see TECH and DEFAULT_LADDER):
  single    row/column/region with exactly one candidate -> place dog
  reg_line  region confined to one row/column -> clear the rest of that line
  line_reg  row/column confined to one region -> clear the rest of that region
  sub2/sub3 k regions confined to k rows (or columns), and the reverse
  ctr:...   assume a dog in a cell, propagate the listed techniques; a contradiction
            eliminates the cell. "ctr:" = no propagation (immediate contradiction).

Solve policy: always apply the lowest-level technique that makes progress, one
deduction per step. Placements are L1 steps, so r1 == N for any solved puzzle.
Eliminations forced by a placement (row, column, region, neighbors) are free and
not counted. rank = highest level used.
"""
from itertools import combinations


class Board:
    def __init__(self, n, region_map):
        self.n = n
        self.reg = list(region_map)
        self.rows = [[r * n + c for c in range(n)] for r in range(n)]
        self.cols = [[r * n + c for r in range(n)] for c in range(n)]
        self.regs = [[] for _ in range(n)]
        for i, g in enumerate(self.reg):
            self.regs[g].append(i)
        self.nbr = []
        for i in range(n * n):
            r, c = divmod(i, n)
            s = []
            for dr in (-1, 0, 1):
                for dc in (-1, 0, 1):
                    rr, cc = r + dr, c + dc
                    if 0 <= rr < n and 0 <= cc < n:
                        s.append(rr * n + cc)
            self.nbr.append(s)


class State:
    __slots__ = ("b", "cand", "row_done", "col_done", "reg_done", "dogs")

    def __init__(self, b):
        self.b = b
        self.cand = [True] * (b.n * b.n)
        self.row_done = [False] * b.n
        self.col_done = [False] * b.n
        self.reg_done = [False] * b.n
        self.dogs = []

    def copy(self):
        s = State.__new__(State)
        s.b = self.b
        s.cand = self.cand[:]
        s.row_done = self.row_done[:]
        s.col_done = self.col_done[:]
        s.reg_done = self.reg_done[:]
        s.dogs = self.dogs[:]
        return s

    def place(self, i):
        b = self.b
        n = b.n
        r, c = divmod(i, n)
        g = b.reg[i]
        self.dogs.append(i)
        self.row_done[r] = self.col_done[c] = self.reg_done[g] = True
        cand = self.cand
        for j in b.rows[r]:
            cand[j] = False
        for j in b.cols[c]:
            cand[j] = False
        for j in b.regs[g]:
            cand[j] = False
        for j in b.nbr[i]:
            cand[j] = False

    def eliminate(self, cells):
        for j in cells:
            self.cand[j] = False

    def contradiction(self, mode="all"):
        b, cand = self.b, self.cand
        for r in range(b.n):
            if mode != "reg":
                if not self.row_done[r] and not any(cand[j] for j in b.rows[r]):
                    return True
                if not self.col_done[r] and not any(cand[j] for j in b.cols[r]):
                    return True
            if mode != "line" and not self.reg_done[r] and not any(cand[j] for j in b.regs[r]):
                return True
        return False

    def solved(self):
        return len(self.dogs) == self.b.n


def _lines(b):
    """All unit groups as (kind, index, cells)."""
    for r in range(b.n):
        yield "row", r, b.rows[r]
    for c in range(b.n):
        yield "col", c, b.cols[c]
    for g in range(b.n):
        yield "reg", g, b.regs[g]


def t_single(s):
    b, cand = s.b, s.cand
    for kind, idx, cells in _lines(b):
        done = (s.row_done if kind == "row" else s.col_done if kind == "col" else s.reg_done)[idx]
        if done:
            continue
        cs = [j for j in cells if cand[j]]
        if len(cs) == 1:
            return ("place", cs[0])
    return None


def t_reg_line(s):
    """Region confined to one row/column: clear the rest of that line."""
    b, cand, n = s.b, s.cand, s.b.n
    for g in range(n):
        if s.reg_done[g]:
            continue
        cs = [j for j in b.regs[g] if cand[j]]
        if not cs:
            continue
        rows = {j // n for j in cs}
        cols = {j % n for j in cs}
        if len(rows) == 1:
            r = next(iter(rows))
            el = [j for j in b.rows[r] if cand[j] and b.reg[j] != g]
            if el:
                return ("elim", el)
        if len(cols) == 1:
            c = next(iter(cols))
            el = [j for j in b.cols[c] if cand[j] and b.reg[j] != g]
            if el:
                return ("elim", el)
    return None


def t_line_reg(s):
    """Row/column confined to one region: clear the rest of that region."""
    b, cand, n = s.b, s.cand, s.b.n
    for lines, done in ((b.rows, s.row_done), (b.cols, s.col_done)):
        for k in range(n):
            if done[k]:
                continue
            cs = [j for j in lines[k] if cand[j]]
            if not cs:
                continue
            gs = {b.reg[j] for j in cs}
            if len(gs) == 1:
                g = next(iter(gs))
                inl = set(lines[k])
                el = [j for j in b.regs[g] if cand[j] and j not in inl]
                if el:
                    return ("elim", el)
    return None


def t_subset(s, kmin=2, kmax=3):
    b, cand, n = s.b, s.cand, s.b.n
    reg_cs = [[j for j in b.regs[g] if cand[j]] for g in range(n)]
    for k in range(kmin, kmax + 1):
        # k regions inside k rows / cols
        open_regs = [g for g in range(n) if not s.reg_done[g]]
        for axis in (0, 1):
            for combo in combinations(open_regs, k):
                units = set()
                for g in combo:
                    for j in reg_cs[g]:
                        units.add(j // n if axis == 0 else j % n)
                    if len(units) > k:
                        break
                if len(units) != k:
                    continue
                gs = set(combo)
                lines = b.rows if axis == 0 else b.cols
                el = [j for u in units for j in lines[u] if cand[j] and b.reg[j] not in gs]
                if el:
                    return ("elim", el)
        # k rows / cols inside k regions
        for axis in (0, 1):
            lines = b.rows if axis == 0 else b.cols
            done = s.row_done if axis == 0 else s.col_done
            open_l = [u for u in range(n) if not done[u]]
            for combo in combinations(open_l, k):
                gs = set()
                for u in combo:
                    for j in lines[u]:
                        if cand[j]:
                            gs.add(b.reg[j])
                    if len(gs) > k:
                        break
                if len(gs) != k:
                    continue
                inl = set(combo)
                pos = (lambda j: j // n) if axis == 0 else (lambda j: j % n)
                el = [j for g in gs for j in b.regs[g] if cand[j] and pos(j) not in inl]
                if el:
                    return ("elim", el)
    return None


def t_confine(s):
    return t_reg_line(s) or t_line_reg(s)


def _apply(s, act):
    if act[0] == "place":
        s.place(act[1])
    else:
        s.eliminate(act[1])


TECH = {
    "single": t_single,
    "reg_line": t_reg_line,
    "line_reg": t_line_reg,
    "confine": t_confine,
    "sub2": lambda s: t_subset(s, 2, 2),
    "sub3": lambda s: t_subset(s, 3, 3),
    "subset": t_subset,
}


def _propagate(s, names, mode="all"):
    """Apply techniques `names` in order to fixpoint. False on contradiction."""
    while True:
        if s.contradiction(mode):
            return False
        if s.solved():
            return True
        for nm in names:
            act = TECH[nm](s)
            if act:
                _apply(s, act)
                break
        else:
            return True


def t_contradict(s, names, mode="all"):
    cand = s.cand
    for i in range(len(cand)):
        if not cand[i]:
            continue
        t = s.copy()
        t.place(i)
        if not _propagate(t, names, mode):
            return ("elim", [i])
    return None


def _tech_fn(name):
    if name.startswith("ctr"):
        head, _, rest = name.partition(":")
        mode = {"ctr": "all", "ctrR": "reg", "ctrL": "line"}[head]
        names = tuple(x for x in rest.split("+") if x)
        return lambda s: t_contradict(s, names, mode)
    return TECH[name]


# Default ladder, calibrated against the reference banks (see spec/generator.md).
# Each level lists techniques tried in order; a level is applied only when all lower levels fail.
DEFAULT_LADDER = [
    ["single"],                      # L1 placement
    ["reg_line"],                    # L2 region confined to a row/column
    ["line_reg", "sub2"],            # L3 row/col confined to a region, 2-subsets
    ["ctr:", "sub3"],                # L4 immediate contradiction, 3-subsets
    ["ctr:single"],                  # L5 contradiction after propagating singles
]


def solve(n, region_map, ladder=None):
    """Run the ladder. Returns dict(solved, rank, steps, r=[r1..rL], dogs)."""
    ladder = ladder or DEFAULT_LADDER
    fns = [[_tech_fn(nm) for nm in lv] for lv in ladder]
    b = Board(n, region_map)
    s = State(b)
    r = [0] * len(ladder)
    while not s.solved():
        if s.contradiction():
            return dict(solved=False, rank=0, steps=sum(r), r=r, dogs=s.dogs)
        act = None
        for li, lv in enumerate(fns):
            for f in lv:
                act = f(s)
                if act:
                    break
            if act:
                break
        if not act:
            return dict(solved=False, rank=0, steps=sum(r), r=r, dogs=s.dogs)
        _apply(s, act)
        r[li] += 1
    rank = max(i + 1 for i in range(len(r)) if r[i])
    return dict(solved=True, rank=rank, steps=sum(r), r=r, dogs=s.dogs)


def count_solutions(n, region_map, cap=2):
    """Exhaustive backtracking; returns min(count, cap)."""
    cols = [-1] * n
    cnt = 0

    def rec(r, used_c, used_g):
        nonlocal cnt
        if cnt >= cap:
            return
        if r == n:
            cnt += 1
            return
        for c in range(n):
            if used_c >> c & 1:
                continue
            if r and abs(cols[r - 1] - c) <= 1:
                continue
            g = region_map[r * n + c]
            if used_g >> g & 1:
                continue
            cols[r] = c
            rec(r + 1, used_c | 1 << c, used_g | 1 << g)

    rec(0, 0, 0)
    return cnt
