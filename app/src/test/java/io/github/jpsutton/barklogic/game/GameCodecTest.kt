package io.github.jpsutton.barklogic.game

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class GameCodecTest {
    private val bank = LevelBank.parse(File("../data/levels/bank.json").readText())
    private val levelFor = { n: Int -> Progression.levelFor(bank, n) }

    /** A game with every kind of cell and several history entries. */
    private fun played(number: Int): GameState {
        val level = levelFor(number)
        var state = Game.start(level)
        state = Game.tap(state, 0, 0)
        state = Game.drag(state, listOf(1 to 0, 2 to 0, 3 to 0))
        val wrongCol = (0 until level.size).first { it != level.solution[0] && it != 0 }
        state = Game.placeDog(state, 0, wrongCol, autoMark = false)
        state = Game.placeDog(state, 1, level.solution[1], autoMark = true)
        return state
    }

    private fun assertSame(expected: GameState, actual: GameState) {
        assertEquals(expected.board.cells(), actual.board.cells())
        assertEquals(expected.hearts, actual.hearts)
        assertEquals(expected.moves, actual.moves)
        assertEquals(expected.status, actual.status)
        assertEquals(expected.history, actual.history)
    }

    @Test
    fun roundTripKeepsEverythingButTheFlash() {
        val state = played(7)
        val saved = GameCodec.decode(GameCodec.encode(7, state), levelFor)
        assertNotNull(saved)
        assertEquals(7, saved!!.number)
        assertSame(state, saved.state)
        assertNull(saved.state.wrongDog)
    }

    @Test
    fun restoredGameKeepsPlaying() {
        val saved = GameCodec.decode(GameCodec.encode(7, played(7)), levelFor)!!
        // Undo still works on the restored history, and the wrong marker stays.
        val undone = Game.undo(saved.state)
        assertEquals(saved.state.moves - 1, undone.moves)
        assertEquals(CellState.WRONG, undone.board.cells().first { it == CellState.WRONG })
    }

    @Test
    fun freshGameRoundTrips() {
        val state = Game.start(levelFor(1))
        assertSame(state, GameCodec.decode(GameCodec.encode(1, state), levelFor)!!.state)
    }

    @Test
    fun endlessLevelRoundTrips() {
        val number = 80
        val state = played(number)
        assertSame(state, GameCodec.decode(GameCodec.encode(number, state), levelFor)!!.state)
    }

    @Test
    fun rejectsASaveWhoseLevelChanged() {
        val text = GameCodec.encode(7, played(7))
        // Same number, but the level there has another seed now.
        assertNull(GameCodec.decode(text) { n -> levelFor(n + 1) })
    }

    @Test
    fun rejectsDamagedText() {
        val text = GameCodec.encode(7, played(7))
        assertNull(GameCodec.decode("", levelFor))
        assertNull(GameCodec.decode("garbage", levelFor))
        assertNull(GameCodec.decode(text.replace("barklogic-save-v1", "other"), levelFor))
        assertNull(GameCodec.decode(text.substringBeforeLast(";"), levelFor))
        assertNull(GameCodec.decode(text.replace(Regex(";[emdw]{16,}"), ";zzzz"), levelFor))
    }

    @Test
    fun rejectsZeroHearts() {
        val parts = GameCodec.encode(7, played(7)).split(";").toMutableList()
        parts[4] = "0"
        assertNull(GameCodec.decode(parts.joinToString(";"), levelFor))
    }

    @Test
    fun rejectsHistoryOutsideTheBoard() {
        val parts = GameCodec.encode(7, played(7)).split(";").toMutableList()
        parts[7] = "9999.e.m"
        assertNull(GameCodec.decode(parts.joinToString(";"), levelFor))
    }
}
