package io.github.jpsutton.barklogic.game

/** A game in progress, and the level number it belongs to. */
class SavedGame(val number: Int, val state: GameState)

/**
 * Text form of a game in progress, for saving between launches. Only the level number is stored for the
 * board layout; the level itself is looked up again, and the save is dropped if the level there is not the
 * one that was saved (checked by size and seed).
 *
 * Format: `barklogic-save-v1;number;seed;size;hearts;moves;cells;history`. Cells are one letter each, row by
 * row: e empty, m X mark, d dog, w wrong-dog marker. History entries are separated by `|`, the changes of
 * an entry by `,`, and a change is `index.before.after`.
 */
object GameCodec {
    private const val VERSION = "barklogic-save-v1"

    private val LETTER = mapOf(
        CellState.EMPTY to 'e', CellState.MARK to 'm', CellState.DOG to 'd', CellState.WRONG to 'w',
    )
    private val STATE = LETTER.entries.associate { (state, letter) -> letter to state }

    fun encode(number: Int, state: GameState): String {
        val level = state.level
        val cells = state.board.cells().map { LETTER.getValue(it) }.joinToString("")
        val history = state.history.joinToString("|") { entry ->
            entry.joinToString(",") { "${it.index}.${LETTER.getValue(it.before)}.${LETTER.getValue(it.after)}" }
        }
        return listOf(VERSION, number, level.seed, level.size, state.hearts, state.moves, cells, history).joinToString(";")
    }

    /** The saved game, or null when [text] is damaged or its level is no longer the one saved. */
    fun decode(text: String, levelFor: (Int) -> Level): SavedGame? = try {
        val parts = text.split(";")
        require(parts.size == 8 && parts[0] == VERSION)
        val number = parts[1].toInt()
        val level = levelFor(number)
        require(level.seed == parts[2].toLong() && level.size == parts[3].toInt())
        val hearts = parts[4].toInt()
        require(hearts in 1..Game.START_HEARTS)
        val moves = parts[5].toInt()
        require(moves >= 0)
        val cells = parts[6].map { STATE.getValue(it) }
        val board = Board.of(level, cells)
        val history = if (parts[7].isEmpty()) {
            emptyList()
        } else {
            parts[7].split("|").map { entry ->
                entry.split(",").map { change ->
                    val (index, before, after) = change.split(".")
                    require(index.toInt() in cells.indices)
                    CellChange(index.toInt(), STATE.getValue(before.single()), STATE.getValue(after.single()))
                }
            }
        }
        SavedGame(number, GameState(board, hearts, moves, Status.PLAYING, history))
    } catch (_: RuntimeException) {
        null
    }
}
