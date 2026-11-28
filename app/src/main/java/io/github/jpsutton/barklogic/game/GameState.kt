package io.github.jpsutton.barklogic.game

enum class Status { PLAYING, WON, FAILED }

/** One cell change made by an action; undo puts [before] back. */
data class CellChange(val index: Int, val before: CellState, val after: CellState)

/**
 * Everything the player has done on a level. Immutable: [Game] functions return the next state.
 *
 * @property history undoable actions, newest last. Each entry is every cell change of one action.
 * @property wrongDog cell of the wrong dog placed by the latest action, null otherwise. The UI uses it
 *   for the red flash (spec/v0-decisions.md, 1).
 */
data class GameState(
    val board: Board,
    val hearts: Int = Game.START_HEARTS,
    val moves: Int = 0,
    val status: Status = Status.PLAYING,
    val history: List<List<CellChange>> = emptyList(),
    val wrongDog: Int? = null,
) {
    val level: Level get() = board.level
    val dogsPlaced: Int get() = board.dogs().size
    val canUndo: Boolean get() = status == Status.PLAYING && history.isNotEmpty()
}
