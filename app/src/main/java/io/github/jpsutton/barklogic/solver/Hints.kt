package io.github.jpsutton.barklogic.solver

import io.github.jpsutton.barklogic.game.CellState
import io.github.jpsutton.barklogic.game.GameState
import io.github.jpsutton.barklogic.game.Status

/** What the Hint button shows (spec/v0-decisions.md, 5). */
sealed interface Hint {
    /** A dog goes on [cell]. */
    data class Dog(val cell: Int, val deduction: Deduction) : Hint

    /** No dog can go on [cell]; the player may mark it. */
    data class NoDog(val cell: Int, val deduction: Deduction) : Hint

    /** The player's X marks cover cells of the solution, so no hint is given. [cells] are those cells. */
    data class MarksContradict(val cells: List<Int>) : Hint

    /** The level is over, or the solver found no step. */
    data object None : Hint
}

object Hints {
    /**
     * The next step the solver can take on the player's board. Placed dogs and X marks count as decided:
     * cells that a placed dog rules out are not offered as hints, because that needs no reasoning.
     */
    fun hint(state: GameState): Hint {
        if (state.status != Status.PLAYING) return Hint.None
        val board = state.board
        val level = state.level
        val wrongMarks = (0 until board.size * board.size).filter {
            board[it / board.size, it % board.size] == CellState.MARK && level.isSolutionCell(it / board.size, it % board.size)
        }
        if (wrongMarks.isNotEmpty()) return Hint.MarksContradict(wrongMarks)

        val solver = SolverState(Geometry(level.size, level.regionMap))
        board.dogs().forEach { solver.place(it) }
        for (i in 0 until board.size * board.size) {
            val cell = board[i / board.size, i % board.size]
            if (cell == CellState.MARK || cell == CellState.WRONG) solver.cand[i] = false
        }
        val step = Solver.next(solver) ?: return Hint.None
        step.dog?.let { return Hint.Dog(it, step) }
        return Hint.NoDog(step.eliminated.min(), step)
    }
}
