package io.github.jpsutton.barklogic.solver

import io.github.jpsutton.barklogic.game.CellState
import io.github.jpsutton.barklogic.game.Game
import io.github.jpsutton.barklogic.game.LevelBank
import io.github.jpsutton.barklogic.game.Status
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HintsTest {
    private val bank = LevelBank.parse(File("../data/levels/bank.json").readText())

    /** Following every hint must finish every level without losing a heart. */
    @Test
    fun followingHintsSolvesEveryLevelWithoutMistakes() {
        for (size in bank.sizes) for (rank in bank.ranks(size)) for ((i, level) in bank.levels(size, rank).withIndex()) {
            var state = Game.start(level)
            var guard = 0
            while (state.status == Status.PLAYING) {
                check(guard++ < 400) { "size $size rank $rank #$i did not finish" }
                state = when (val hint = Hints.hint(state)) {
                    is Hint.Dog -> {
                        assertTrue(level.isSolutionCell(hint.cell / size, hint.cell % size))
                        Game.placeDog(state, hint.cell / size, hint.cell % size, autoMark = false)
                    }
                    is Hint.NoDog -> {
                        assertTrue(!level.isSolutionCell(hint.cell / size, hint.cell % size))
                        assertEquals(CellState.EMPTY, state.board[hint.cell / size, hint.cell % size])
                        Game.tap(state, hint.cell / size, hint.cell % size)
                    }
                    else -> throw AssertionError("no hint for size $size rank $rank #$i")
                }
                assertEquals(3, state.hearts)
            }
            assertEquals(Status.WON, state.status)
        }
    }

    @Test
    fun marksOnSolutionCellsAreReported() {
        val level = bank.levels(5, 1)[0]
        val state = Game.tap(Game.start(level), 0, level.solution[0])
        val hint = Hints.hint(state)
        assertTrue(hint is Hint.MarksContradict)
        assertEquals(listOf(level.solution[0]), (hint as Hint.MarksContradict).cells)
        assertTrue(HintText.reason(hint).isNotBlank())
    }

    @Test
    fun wrongMarkersCountAsRuledOutCells() {
        val level = bank.levels(5, 1)[0]
        val wrongCol = (level.solution[0] + 2) % 5
        val state = Game.placeDog(Game.start(level), 0, wrongCol, autoMark = false)
        val hint = Hints.hint(state)
        val cell = when (hint) {
            is Hint.Dog -> hint.cell
            is Hint.NoDog -> hint.cell
            else -> throw AssertionError("expected a step, got $hint")
        }
        assertTrue(cell != wrongCol)
    }

    @Test
    fun noHintAfterTheLevelEnds() {
        var state = Game.start(bank.levels(4, 1)[0])
        // Three different wrong cells; a wrong marker cannot be retried.
        for (col in (0 until 4).filter { it != state.level.solution[0] }) state = Game.placeDog(state, 0, col, false)
        assertEquals(Status.FAILED, state.status)
        assertEquals(Hint.None, Hints.hint(state))
    }

    @Test
    fun everyTechniqueHasAOneSentenceReason() {
        val seen = mutableSetOf<Technique>()
        for (size in bank.sizes) for (rank in bank.ranks(size)) for (level in bank.levels(size, rank).take(8)) {
            var state = Game.start(level)
            while (state.status == Status.PLAYING) {
                val hint = Hints.hint(state)
                val d = when (hint) {
                    is Hint.Dog -> hint.deduction
                    is Hint.NoDog -> hint.deduction
                    else -> break
                }
                seen += d.technique
                val text = HintText.reason(d)
                assertTrue(text.isNotBlank())
                assertEquals("one sentence: $text", 1, text.count { it == '.' })
                state = if (hint is Hint.Dog) {
                    Game.placeDog(state, hint.cell / size, hint.cell % size, false)
                } else {
                    Game.tap(state, (hint as Hint.NoDog).cell / size, hint.cell % size)
                }
            }
        }
        assertEquals(Technique.entries.toSet(), seen)
    }
}
