package io.github.jpsutton.barklogic.game

/**
 * One puzzle: an N x N grid split into N colored regions, and its single solution.
 * Cells are indexed row-major: `index = row * size + col`. See spec/rules.md and spec/generator.md.
 *
 * @property regionMap region id (0 until size) of every cell, length size * size.
 * @property solution column of the dog in each row, length size.
 * @property rank difficulty 1..5 (the highest technique level needed), 0 when unknown.
 */
class Level(
    val size: Int,
    val regionMap: IntArray,
    val solution: IntArray,
    val rank: Int = 0,
    val seed: Long = 0,
) {
    init {
        val problems = problems(size, regionMap, solution)
        require(problems.isEmpty()) { "invalid level: ${problems.first()}" }
    }

    fun regionOf(row: Int, col: Int): Int = regionMap[row * size + col]

    /** True when the solution puts a dog on this cell. */
    fun isSolutionCell(row: Int, col: Int): Boolean = solution[row] == col

    companion object {
        const val MIN_SIZE = 4
        const val MAX_SIZE = 12

        /**
         * Structural problems of a level, empty when it is well formed: size range, region ids,
         * region count, 4-connected regions, and a solution that follows the placement rules.
         * Uniqueness of the solution is not checked here; the level tools do that offline.
         */
        fun problems(size: Int, regionMap: IntArray, solution: IntArray): List<String> {
            val out = mutableListOf<String>()
            if (size !in MIN_SIZE..MAX_SIZE) {
                return listOf("size $size is outside $MIN_SIZE..$MAX_SIZE")
            }
            if (regionMap.size != size * size) {
                return listOf("regionMap has ${regionMap.size} cells, expected ${size * size}")
            }
            if (solution.size != size) {
                return listOf("solution has ${solution.size} entries, expected $size")
            }
            if (regionMap.any { it !in 0 until size }) {
                return listOf("region ids must be in 0 until $size")
            }
            for (id in 0 until size) {
                val cells = regionMap.indices.filter { regionMap[it] == id }
                if (cells.isEmpty()) {
                    out += "region $id has no cells"
                } else if (!isConnected(size, cells.toSet())) {
                    out += "region $id is not 4-connected"
                }
            }
            if (solution.any { it !in 0 until size }) {
                return out + "solution columns must be in 0 until $size"
            }
            if (solution.toSet().size != size) out += "solution does not use each column once"
            val regions = solution.indices.map { regionMap[it * size + solution[it]] }
            if (regions.toSet().size != size) out += "solution does not use each region once"
            for (row in 1 until size) {
                if (kotlin.math.abs(solution[row] - solution[row - 1]) <= 1) {
                    out += "dogs in rows ${row - 1} and $row touch"
                }
            }
            return out
        }

        private fun isConnected(size: Int, cells: Set<Int>): Boolean {
            val seen = HashSet<Int>()
            val stack = ArrayDeque<Int>()
            stack.add(cells.first())
            seen.add(cells.first())
            while (stack.isNotEmpty()) {
                val cell = stack.removeLast()
                val row = cell / size
                val col = cell % size
                for ((dr, dc) in STEPS) {
                    val r = row + dr
                    val c = col + dc
                    if (r !in 0 until size || c !in 0 until size) continue
                    val next = r * size + c
                    if (next in cells && seen.add(next)) stack.add(next)
                }
            }
            return seen.size == cells.size
        }

        private val STEPS = listOf(-1 to 0, 1 to 0, 0 to -1, 0 to 1)
    }
}
