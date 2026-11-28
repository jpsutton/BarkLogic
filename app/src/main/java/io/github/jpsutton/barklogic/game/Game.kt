package io.github.jpsutton.barklogic.game

/**
 * The game's actions, as pure functions from one [GameState] to the next. The behavior follows
 * spec/v0-decisions.md. Where that file is silent the choice is listed under "Assumptions" there.
 *
 * Every action does nothing unless the status is [Status.PLAYING].
 */
object Game {
    const val START_HEARTS = 3

    fun start(level: Level): GameState = GameState(Board(level))

    /**
     * Tap: an empty cell gets an X, an X is removed. A dog stays. One move, undoable.
     */
    fun tap(state: GameState, row: Int, col: Int): GameState {
        if (state.status != Status.PLAYING) return state
        val board = state.board
        val cell = index(board, row, col)
        val next = when (board[row, col]) {
            CellState.EMPTY -> CellState.MARK
            CellState.MARK -> CellState.EMPTY
            CellState.DOG, CellState.WRONG -> return state
        }
        return commit(state, listOf(CellChange(cell, board[row, col], next)))
    }

    /**
     * Drag over [cells] (row, col pairs): every empty cell gets an X. Cells that hold an X, a dog or a
     * wrong marker are left alone. One move and one undo step for the whole drag, however many cells it marks.
     */
    fun drag(state: GameState, cells: List<Pair<Int, Int>>): GameState {
        if (state.status != Status.PLAYING) return state
        val board = state.board
        val changes = cells.map { (r, c) -> index(board, r, c) }
            .distinct()
            .filter { board[it / board.size, it % board.size] == CellState.EMPTY }
            .map { CellChange(it, CellState.EMPTY, CellState.MARK) }
        return if (changes.isEmpty()) state else commit(state, changes)
    }

    /**
     * Double-tap: place a dog, checked against the solution.
     *
     * - Correct: the dog stays. With [autoMark], every other empty cell in its row, column and region and
     *   its 8 neighbors gets an X. The last dog wins the level.
     * - Wrong, including a dog that is legal but not in the solution: not kept. The cell gets the permanent
     *   [CellState.WRONG] marker (replacing any X), one heart is lost, and the cell is reported in
     *   [GameState.wrongDog]. At 0 hearts the level fails. Undo cannot take the marker back or refund the heart.
     * - On a cell that already holds a dog or a wrong marker: nothing happens.
     */
    fun placeDog(state: GameState, row: Int, col: Int, autoMark: Boolean): GameState {
        if (state.status != Status.PLAYING) return state
        val board = state.board
        val cell = index(board, row, col)
        val before = board[row, col]
        if (before == CellState.DOG || before == CellState.WRONG) return state

        if (!board.level.isSolutionCell(row, col)) {
            val hearts = state.hearts - 1
            // Not recorded in the history: the marker and the lost heart are permanent.
            val next = apply(state, listOf(CellChange(cell, before, CellState.WRONG)), record = false)
            return next.copy(
                hearts = hearts,
                moves = state.moves + 1,
                status = if (hearts <= 0) Status.FAILED else Status.PLAYING,
                wrongDog = cell,
            )
        }

        val changes = mutableListOf(CellChange(cell, before, CellState.DOG))
        if (autoMark) {
            for (other in 0 until board.size * board.size) {
                val r = other / board.size
                val c = other % board.size
                if (board[r, c] == CellState.EMPTY && other != cell && Rules.clash(board.level, cell, other)) {
                    changes += CellChange(other, CellState.EMPTY, CellState.MARK)
                }
            }
        }
        return commit(state, changes)
    }

    /**
     * Undo the latest undoable action: restore its cells. The move counter goes down by one. Hearts never
     * come back, and a wrong dog's marker stays.
     */
    fun undo(state: GameState): GameState {
        if (!state.canUndo) return state
        val last = state.history.last()
        var board = state.board
        for (change in last.asReversed()) {
            board = board.with(change.index / board.size, change.index % board.size, change.before)
        }
        return state.copy(
            board = board,
            moves = state.moves - 1,
            history = state.history.dropLast(1),
            wrongDog = null,
        )
    }

    /** Apply [changes] as one counted, undoable move, then check for a win. */
    private fun commit(state: GameState, changes: List<CellChange>): GameState {
        val next = apply(state, changes, record = true)
        return next.copy(
            moves = state.moves + 1,
            status = if (next.board.isSolved()) Status.WON else Status.PLAYING,
        )
    }

    private fun apply(state: GameState, changes: List<CellChange>, record: Boolean): GameState {
        var board = state.board
        for (change in changes) {
            board = board.with(change.index / board.size, change.index % board.size, change.after)
        }
        return state.copy(
            board = board,
            history = if (record) state.history + listOf(changes) else state.history,
            wrongDog = null,
        )
    }

    private fun index(board: Board, row: Int, col: Int): Int {
        require(row in 0 until board.size && col in 0 until board.size) { "cell ($row, $col) is off the board" }
        return row * board.size + col
    }
}
