package io.github.jpsutton.barklogic.game

import kotlin.math.abs

/** The placement rules of spec/rules.md. */
object Rules {
    /** True when two different cells touch, diagonals included. */
    fun touches(rowA: Int, colA: Int, rowB: Int, colB: Int): Boolean =
        !(rowA == rowB && colA == colB) && abs(rowA - rowB) <= 1 && abs(colA - colB) <= 1

    /** True when dogs on these two different cells break a rule: row, column, region or touching. */
    fun clash(level: Level, a: Int, b: Int): Boolean {
        val n = level.size
        val rowA = a / n
        val colA = a % n
        val rowB = b / n
        val colB = b % n
        return rowA == rowB || colA == colB ||
            level.regionMap[a] == level.regionMap[b] ||
            touches(rowA, colA, rowB, colB)
    }

    /** Dogs (row-major indices) that clash with at least one other dog in [dogs]. */
    fun conflicts(level: Level, dogs: List<Int>): Set<Int> {
        val out = linkedSetOf<Int>()
        for (i in dogs.indices) {
            for (j in i + 1 until dogs.size) {
                if (clash(level, dogs[i], dogs[j])) {
                    out += dogs[i]
                    out += dogs[j]
                }
            }
        }
        return out
    }
}
