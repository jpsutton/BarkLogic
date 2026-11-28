package io.github.jpsutton.barklogic.game

/** A small hand-made level for unit tests. */
object TestLevels {
    fun cell(size: Int, row: Int, col: Int) = row * size + col

    /**
     * 4x4 with solution columns 1,3,0,2 (dogs at (0,1), (1,3), (2,0), (3,2)), one dog per region:
     *
     *     0 0 1 1
     *     0 0 1 1
     *     2 2 1 1
     *     2 2 3 3
     */
    val FOUR = Level(
        size = 4,
        regionMap = intArrayOf(
            0, 0, 1, 1,
            0, 0, 1, 1,
            2, 2, 1, 1,
            2, 2, 3, 3,
        ),
        solution = intArrayOf(1, 3, 0, 2),
    )
}
