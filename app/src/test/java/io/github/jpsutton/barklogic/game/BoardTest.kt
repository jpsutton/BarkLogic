package io.github.jpsutton.barklogic.game

import io.github.jpsutton.barklogic.game.TestLevels.cell
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BoardTest {
    private val level = TestLevels.FOUR

    private fun solved(): Board {
        var board = Board(level)
        for (row in 0 until 4) board = board.with(row, level.solution[row], CellState.DOG)
        return board
    }

    @Test
    fun startsEmpty() {
        val board = Board(level)
        for (r in 0 until 4) for (c in 0 until 4) assertEquals(CellState.EMPTY, board[r, c])
        assertTrue(board.dogs().isEmpty())
        assertFalse(board.isSolved())
    }

    @Test
    fun changesReturnNewBoard() {
        val before = Board(level)
        val after = before.with(1, 2, CellState.MARK)
        assertEquals(CellState.EMPTY, before[1, 2])
        assertEquals(CellState.MARK, after[1, 2])
    }

    @Test
    fun solutionDogsSolveTheBoard() {
        val board = solved()
        assertEquals(4, board.dogs().size)
        assertTrue(board.conflicts().isEmpty())
        assertTrue(board.isSolved())
    }

    @Test
    fun marksDoNotCountAsDogs() {
        var board = solved().with(0, 1, CellState.MARK)
        assertFalse(board.isSolved())
        board = board.with(0, 1, CellState.DOG)
        assertTrue(board.isSolved())
    }

    @Test
    fun wrongDogIsNotSolved() {
        val board = solved().with(0, 1, CellState.EMPTY).with(0, 0, CellState.DOG)
        assertFalse(board.isSolved())
        // (0,0) shares column 0 with the dog at (2,0).
        assertEquals(setOf(cell(4, 0, 0), cell(4, 2, 0)), board.conflicts())
    }

    @Test(expected = IllegalArgumentException::class)
    fun offBoardCellIsRejected() {
        Board(level).with(4, 0, CellState.DOG)
    }
}
