package io.github.jpsutton.barklogic.solver

/**
 * Deduction solver with a 5-level technique ladder: a Kotlin port of `tools/levelgen/solver.py`, so the
 * app can explain hints and the tests can check it against the ranks stored in the level bank.
 * The ladder is described in spec/generator.md.
 *
 * Solve policy: apply the lowest-level technique that makes progress, one deduction per step.
 * Cells that a placed dog rules out (its row, column, region and 8 neighbors) are removed for free and
 * do not count as steps.
 */

enum class GroupKind { ROW, COLUMN, REGION }

/** A row, a column or a region of the board. */
data class Group(val kind: GroupKind, val index: Int)

enum class Technique(val level: Int) {
    /** A group has one candidate cell left: the dog goes there. */
    SINGLE(1),

    /** All candidates of a region lie in one row or column: no other region can use that line. */
    REGION_IN_LINE(2),

    /** All candidates of a row or column lie in one region: that region cannot use cells outside the line. */
    LINE_IN_REGION(3),

    /** Two regions fit only in two lines, or two lines only in two regions. */
    SUBSET2(3),

    /** A dog on this cell would leave a group with no candidate. */
    CONTRADICTION(4),

    /** Three regions fit only in three lines, or three lines only in three regions. */
    SUBSET3(4),

    /** A dog on this cell forces other dogs, and then a group has no candidate. */
    CONTRADICTION_SINGLES(5),
}

/**
 * One step of reasoning.
 *
 * @property dog cell where a dog must go, or null for an elimination.
 * @property eliminated cells that cannot hold a dog (empty for a placement).
 * @property groups the groups the reasoning is about, in the order the technique names them. For a
 *   contradiction, the one group left without a candidate.
 */
class Deduction(
    val technique: Technique,
    val dog: Int?,
    val eliminated: List<Int>,
    val groups: List<Group>,
)

/** Row, column, region and neighbor lists for one board. Cells are row-major indices. */
class Geometry(val n: Int, val region: IntArray) {
    val rows: Array<IntArray> = Array(n) { r -> IntArray(n) { c -> r * n + c } }
    val cols: Array<IntArray> = Array(n) { c -> IntArray(n) { r -> r * n + c } }
    val regions: Array<IntArray> = Array(n) { g -> region.indices.filter { region[it] == g }.toIntArray() }
    val neighbors: Array<IntArray> = Array(n * n) { i ->
        val r = i / n
        val c = i % n
        buildList {
            for (dr in -1..1) for (dc in -1..1) {
                val rr = r + dr
                val cc = c + dc
                if (rr in 0 until n && cc in 0 until n) add(rr * n + cc)
            }
        }.toIntArray()
    }

    fun cells(group: Group): IntArray = when (group.kind) {
        GroupKind.ROW -> rows[group.index]
        GroupKind.COLUMN -> cols[group.index]
        GroupKind.REGION -> regions[group.index]
    }
}

/** Which cells can still hold a dog, and which groups already have theirs. */
class SolverState(val geo: Geometry) {
    val n: Int = geo.n
    val cand = BooleanArray(n * n) { true }
    val rowDone = BooleanArray(n)
    val colDone = BooleanArray(n)
    val regDone = BooleanArray(n)
    val dogs = mutableListOf<Int>()

    fun copy(): SolverState {
        val s = SolverState(geo)
        cand.copyInto(s.cand)
        rowDone.copyInto(s.rowDone)
        colDone.copyInto(s.colDone)
        regDone.copyInto(s.regDone)
        s.dogs.addAll(dogs)
        return s
    }

    fun place(i: Int) {
        val r = i / n
        val c = i % n
        val g = geo.region[i]
        dogs += i
        rowDone[r] = true
        colDone[c] = true
        regDone[g] = true
        for (j in geo.rows[r]) cand[j] = false
        for (j in geo.cols[c]) cand[j] = false
        for (j in geo.regions[g]) cand[j] = false
        for (j in geo.neighbors[i]) cand[j] = false
    }

    fun eliminate(cells: List<Int>) {
        for (j in cells) cand[j] = false
    }

    fun isDone(group: Group): Boolean = when (group.kind) {
        GroupKind.ROW -> rowDone[group.index]
        GroupKind.COLUMN -> colDone[group.index]
        GroupKind.REGION -> regDone[group.index]
    }

    fun solved(): Boolean = dogs.size == n

    /** The first group that has no dog yet and no candidate cell, or null when none is stuck. */
    fun emptyGroup(): Group? {
        for (k in 0 until n) {
            if (!rowDone[k] && geo.rows[k].none { cand[it] }) return Group(GroupKind.ROW, k)
            if (!colDone[k] && geo.cols[k].none { cand[it] }) return Group(GroupKind.COLUMN, k)
            if (!regDone[k] && geo.regions[k].none { cand[it] }) return Group(GroupKind.REGION, k)
        }
        return null
    }

    fun apply(d: Deduction) {
        if (d.dog != null) place(d.dog) else eliminate(d.eliminated)
    }
}

private typealias Rule = (SolverState) -> Deduction?

private fun allGroups(geo: Geometry): List<Group> = buildList {
    for (r in 0 until geo.n) add(Group(GroupKind.ROW, r))
    for (c in 0 until geo.n) add(Group(GroupKind.COLUMN, c))
    for (g in 0 until geo.n) add(Group(GroupKind.REGION, g))
}

private fun single(s: SolverState): Deduction? {
    for (group in allGroups(s.geo)) {
        if (s.isDone(group)) continue
        val cs = s.geo.cells(group).filter { s.cand[it] }
        if (cs.size == 1) return Deduction(Technique.SINGLE, cs[0], emptyList(), listOf(group))
    }
    return null
}

private fun regionInLine(s: SolverState): Deduction? {
    val geo = s.geo
    val n = s.n
    for (g in 0 until n) {
        if (s.regDone[g]) continue
        val cs = geo.regions[g].filter { s.cand[it] }
        if (cs.isEmpty()) continue
        val rows = cs.map { it / n }.toSet()
        val cols = cs.map { it % n }.toSet()
        if (rows.size == 1) {
            val r = rows.first()
            val el = geo.rows[r].filter { s.cand[it] && geo.region[it] != g }
            if (el.isNotEmpty()) {
                return Deduction(Technique.REGION_IN_LINE, null, el, listOf(Group(GroupKind.REGION, g), Group(GroupKind.ROW, r)))
            }
        }
        if (cols.size == 1) {
            val c = cols.first()
            val el = geo.cols[c].filter { s.cand[it] && geo.region[it] != g }
            if (el.isNotEmpty()) {
                return Deduction(Technique.REGION_IN_LINE, null, el, listOf(Group(GroupKind.REGION, g), Group(GroupKind.COLUMN, c)))
            }
        }
    }
    return null
}

private fun lineInRegion(s: SolverState): Deduction? {
    val geo = s.geo
    for (kind in listOf(GroupKind.ROW, GroupKind.COLUMN)) {
        val lines = if (kind == GroupKind.ROW) geo.rows else geo.cols
        val done = if (kind == GroupKind.ROW) s.rowDone else s.colDone
        for (k in 0 until s.n) {
            if (done[k]) continue
            val cs = lines[k].filter { s.cand[it] }
            if (cs.isEmpty()) continue
            val regs = cs.map { geo.region[it] }.toSet()
            if (regs.size == 1) {
                val g = regs.first()
                val inLine = lines[k].toSet()
                val el = geo.regions[g].filter { s.cand[it] && it !in inLine }
                if (el.isNotEmpty()) {
                    return Deduction(Technique.LINE_IN_REGION, null, el, listOf(Group(kind, k), Group(GroupKind.REGION, g)))
                }
            }
        }
    }
    return null
}

private fun combinations(items: List<Int>, k: Int): Sequence<List<Int>> = sequence {
    if (k > items.size) return@sequence
    val idx = IntArray(k) { it }
    while (true) {
        yield(idx.map { items[it] })
        var i = k - 1
        while (i >= 0 && idx[i] == items.size - k + i) i--
        if (i < 0) return@sequence
        idx[i]++
        for (j in i + 1 until k) idx[j] = idx[j - 1] + 1
    }
}

/** k regions confined to k lines, or k lines confined to k regions. */
private fun subset(s: SolverState, k: Int): Deduction? {
    val geo = s.geo
    val n = s.n
    val technique = if (k == 2) Technique.SUBSET2 else Technique.SUBSET3
    val regCands = Array(n) { g -> geo.regions[g].filter { s.cand[it] } }
    // k regions inside k rows / columns.
    val openRegs = (0 until n).filter { !s.regDone[it] }
    for (kind in listOf(GroupKind.ROW, GroupKind.COLUMN)) {
        val lines = if (kind == GroupKind.ROW) geo.rows else geo.cols
        for (combo in combinations(openRegs, k)) {
            val units = sortedSetOf<Int>()
            for (g in combo) {
                for (j in regCands[g]) units += if (kind == GroupKind.ROW) j / n else j % n
                if (units.size > k) break
            }
            if (units.size != k) continue
            val gs = combo.toSet()
            val el = units.flatMap { u -> lines[u].filter { s.cand[it] && geo.region[it] !in gs } }
            if (el.isNotEmpty()) {
                val groups = combo.map { Group(GroupKind.REGION, it) } + units.map { Group(kind, it) }
                return Deduction(technique, null, el, groups)
            }
        }
    }
    // k rows / columns inside k regions.
    for (kind in listOf(GroupKind.ROW, GroupKind.COLUMN)) {
        val lines = if (kind == GroupKind.ROW) geo.rows else geo.cols
        val done = if (kind == GroupKind.ROW) s.rowDone else s.colDone
        val openLines = (0 until n).filter { !done[it] }
        for (combo in combinations(openLines, k)) {
            val gs = sortedSetOf<Int>()
            for (u in combo) {
                for (j in lines[u]) if (s.cand[j]) gs += geo.region[j]
                if (gs.size > k) break
            }
            if (gs.size != k) continue
            val inLines = combo.toSet()
            val el = gs.flatMap { g ->
                geo.regions[g].filter { s.cand[it] && (if (kind == GroupKind.ROW) it / n else it % n) !in inLines }
            }
            if (el.isNotEmpty()) {
                val groups = combo.map { Group(kind, it) } + gs.map { Group(GroupKind.REGION, it) }
                return Deduction(technique, null, el, groups)
            }
        }
    }
    return null
}

/**
 * Apply [props] in order until none makes progress. Returns the group left without a candidate when the
 * state is contradictory, null otherwise.
 */
private fun propagate(s: SolverState, props: List<Rule>): Group? {
    while (true) {
        s.emptyGroup()?.let { return it }
        if (s.solved()) return null
        val d = props.firstNotNullOfOrNull { it(s) } ?: return null
        s.apply(d)
    }
}

/** Assume a dog on each candidate cell in turn. A contradiction rules the cell out. */
private fun contradiction(s: SolverState, technique: Technique, props: List<Rule>): Deduction? {
    for (i in s.cand.indices) {
        if (!s.cand[i]) continue
        val t = s.copy()
        t.place(i)
        val stuck = propagate(t, props) ?: continue
        return Deduction(technique, null, listOf(i), listOf(stuck))
    }
    return null
}

/** The ladder of spec/generator.md. A level is used only when every lower level makes no progress. */
private val LADDER: List<List<Rule>> = listOf(
    listOf(::single),
    listOf(::regionInLine),
    listOf(::lineInRegion, { s -> subset(s, 2) }),
    listOf({ s -> contradiction(s, Technique.CONTRADICTION, emptyList()) }, { s -> subset(s, 3) }),
    listOf({ s -> contradiction(s, Technique.CONTRADICTION_SINGLES, listOf(::single)) }),
)

object Solver {
    /** The next step of the ladder for [state], or null when no technique makes progress. */
    fun next(state: SolverState): Deduction? {
        for (level in LADDER) {
            for (rule in level) rule(state)?.let { return it }
        }
        return null
    }

    /** Solve [regionMap] from an empty board and count the steps per level, like `solve` in solver.py. */
    fun solve(n: Int, regionMap: IntArray): SolveResult {
        val s = SolverState(Geometry(n, regionMap))
        val steps = IntArray(LADDER.size)
        while (!s.solved()) {
            if (s.emptyGroup() != null) return SolveResult(false, 0, steps, s.dogs)
            val d = next(s) ?: return SolveResult(false, 0, steps, s.dogs)
            s.apply(d)
            steps[d.technique.level - 1]++
        }
        return SolveResult(true, steps.indexOfLast { it > 0 } + 1, steps, s.dogs)
    }
}

/** @property steps deductions used at level 1..5. */
class SolveResult(val solved: Boolean, val rank: Int, val steps: IntArray, val dogs: List<Int>) {
    val totalSteps: Int get() = steps.sum()
}
