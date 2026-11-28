package io.github.jpsutton.barklogic.game

/**
 * What the player has put on a cell. [WRONG] is the permanent marker a wrong dog leaves behind: it cannot be
 * tapped, dragged over, replaced or undone, so the cell is never retried.
 */
enum class CellState { EMPTY, MARK, DOG, WRONG }

/**
 * The player's marks and dogs on a [Level]. Immutable: every change returns a new board.
 * It holds no rules about mistakes or hearts; those are open questions in spec/open-questions.md.
 */
class Board private constructor(val level: Level, private val cells: Array<CellState>) {
    constructor(level: Level) : this(level, Array(level.size * level.size) { CellState.EMPTY })

    val size: Int get() = level.size

    operator fun get(row: Int, col: Int): CellState = cells[row * size + col]

    fun with(row: Int, col: Int, state: CellState): Board {
        require(row in 0 until size && col in 0 until size) { "cell ($row, $col) is off the board" }
        val next = cells.copyOf()
        next[row * size + col] = state
        return Board(level, next)
    }

    /** Cells holding a dog, as row-major indices. */
    fun dogs(): List<Int> = cells.indices.filter { cells[it] == CellState.DOG }

    /**
     * Dog cells that break a placement rule against another dog: same row, same column, same
     * region, or touching (8-neighborhood). Row-major indices. Empty when no two dogs clash.
     */
    fun conflicts(): Set<Int> = Rules.conflicts(level, dogs())

    /**
     * Solved: exactly the N dogs of the solution are placed. Because every level has one solution,
     * N dogs with no [conflicts] is the same thing.
     */
    fun isSolved(): Boolean {
        val dogs = dogs()
        return dogs.size == size && dogs.all { level.isSolutionCell(it / size, it % size) }
    }
}
