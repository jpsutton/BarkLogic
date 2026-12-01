package io.github.jpsutton.barklogic.game

import io.github.jpsutton.barklogic.game.TestLevels.cell
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Uses [TestLevels.FOUR]: dogs at (0,1), (1,3), (2,0), (3,2); regions 0 and 1 are the top rows. */
class GameTest {
    private val start = Game.start(TestLevels.FOUR)

    @Test
    fun startsWithThreeHeartsAndNoMoves() {
        assertEquals(3, start.hearts)
        assertEquals(0, start.moves)
        assertEquals(Status.PLAYING, start.status)
        assertFalse(start.canUndo)
    }

    @Test
    fun tapMarksThenUnmarks() {
        val marked = Game.tap(start, 0, 0)
        assertEquals(CellState.MARK, marked.board[0, 0])
        assertEquals(1, marked.moves)
        val cleared = Game.tap(marked, 0, 0)
        assertEquals(CellState.EMPTY, cleared.board[0, 0])
        assertEquals(2, cleared.moves)
    }

    @Test
    fun tapOnDogDoesNothing() {
        val placed = Game.placeDog(start, 0, 1, autoMark = false)
        assertEquals(placed, Game.tap(placed, 0, 1))
    }

    @Test
    fun dragMarksOnlyEmptyCellsAsOneMove() {
        val dog = Game.placeDog(start, 0, 1, autoMark = false)
        val state = Game.tap(dog, 1, 0)
        val dragged = Game.drag(state, listOf(0 to 0, 1 to 0, 0 to 1, 2 to 3, 2 to 3))
        assertEquals(CellState.MARK, dragged.board[0, 0])
        assertEquals(CellState.MARK, dragged.board[1, 0])
        assertEquals(CellState.DOG, dragged.board[0, 1])
        assertEquals(CellState.MARK, dragged.board[2, 3])
        assertEquals(state.moves + 1, dragged.moves)
        // One undo step takes back the whole drag.
        val undone = Game.undo(dragged)
        assertEquals(CellState.EMPTY, undone.board[0, 0])
        assertEquals(CellState.EMPTY, undone.board[2, 3])
        assertEquals(CellState.MARK, undone.board[1, 0])
    }

    @Test
    fun dragStartingOnAnXErasesXsAsOneMove() {
        var state = Game.placeDog(start, 0, 1, autoMark = false)
        state = Game.drag(state, listOf(1 to 0, 2 to 1, 3 to 3))
        val moves = state.moves
        // Starts on an X: erases the Xs it crosses, leaves empty cells and the dog alone.
        val erased = Game.drag(state, listOf(2 to 1, 0 to 0, 0 to 1, 1 to 0))
        assertEquals(CellState.EMPTY, erased.board[2, 1])
        assertEquals(CellState.EMPTY, erased.board[1, 0])
        assertEquals(CellState.EMPTY, erased.board[0, 0])
        assertEquals(CellState.DOG, erased.board[0, 1])
        assertEquals(CellState.MARK, erased.board[3, 3])
        assertEquals(moves + 1, erased.moves)
        val undone = Game.undo(erased)
        assertEquals(CellState.MARK, undone.board[2, 1])
        assertEquals(CellState.MARK, undone.board[1, 0])
        assertEquals(moves, undone.moves)
    }

    @Test
    fun dragStartingOnAnEmptyCellDoesNotEraseXs() {
        val state = Game.tap(start, 1, 0)
        val dragged = Game.drag(state, listOf(0 to 0, 1 to 0, 2 to 0))
        assertEquals(CellState.MARK, dragged.board[0, 0])
        assertEquals(CellState.MARK, dragged.board[1, 0])
        assertEquals(CellState.MARK, dragged.board[2, 0])
    }

    @Test
    fun doubleTapTakesBackTheFirstTapAndPlacesTheDog() {
        val tapped = Game.tap(start, 0, 1)
        val placed = Game.doubleTap(tapped, 0, 1, autoMark = false)
        assertEquals(CellState.DOG, placed.board[0, 1])
        assertEquals(1, placed.moves)
        assertEquals(1, placed.history.size)
    }

    @Test
    fun doubleTapOnAnXAfterTheFirstTapRemovedIt() {
        val marked = Game.tap(start, 0, 0)
        // Double tap on the X: first tap clears it, second tap checks a dog there (wrong).
        val first = Game.tap(marked, 0, 0)
        val wrong = Game.doubleTap(first, 0, 0, autoMark = false)
        assertEquals(CellState.WRONG, wrong.board[0, 0])
        assertEquals(2, wrong.hearts)
        assertEquals(2, wrong.moves)
        // Only the earlier X is undoable; undoing it must not wipe the wrong marker.
        assertEquals(1, wrong.history.size)
        assertEquals(CellState.WRONG, Game.undo(wrong).board[0, 0])
    }

    @Test
    fun doubleTapWithNoFirstTapEffectUndoesNothing() {
        val dog = Game.placeDog(start, 0, 1, autoMark = false)
        val marked = Game.tap(dog, 0, 0)
        // The first tap landed on the dog and changed nothing; the dog must not be undone.
        val again = Game.doubleTap(marked, 0, 1, autoMark = false)
        assertEquals(marked, again)
    }

    @Test
    fun dragOverNothingNewIsNotAMove() {
        val state = Game.placeDog(start, 0, 1, autoMark = false)
        assertEquals(state, Game.drag(state, listOf(0 to 1)))
    }

    @Test
    fun correctDogStays() {
        val state = Game.placeDog(start, 0, 1, autoMark = false)
        assertEquals(CellState.DOG, state.board[0, 1])
        assertEquals(3, state.hearts)
        assertEquals(1, state.dogsPlaced)
        assertNull(state.wrongDog)
        assertEquals(CellState.EMPTY, state.board[0, 0])
    }

    @Test
    fun correctDogOverAMarkReplacesIt() {
        val state = Game.placeDog(Game.tap(start, 0, 1), 0, 1, autoMark = false)
        assertEquals(CellState.DOG, state.board[0, 1])
        assertEquals(CellState.MARK, Game.undo(state).board[0, 1])
    }

    @Test
    fun wrongDogLeavesAPermanentMarkerAndCostsAHeart() {
        val state = Game.placeDog(start, 0, 0, autoMark = false)
        assertEquals(CellState.WRONG, state.board[0, 0])
        assertEquals(2, state.hearts)
        assertEquals(cell(4, 0, 0), state.wrongDog)
        assertEquals(Status.PLAYING, state.status)
    }

    @Test
    fun legalButNotSolutionDogIsWrong() {
        // (0,2) breaks no rule on an empty board, but the solution has the dog at (0,1).
        val state = Game.placeDog(start, 0, 2, autoMark = false)
        assertEquals(CellState.WRONG, state.board[0, 2])
        assertEquals(2, state.hearts)
    }

    @Test
    fun wrongDogOnAnExistingMarkReplacesIt() {
        val marked = Game.tap(start, 0, 0)
        val state = Game.placeDog(marked, 0, 0, autoMark = false)
        assertEquals(CellState.WRONG, state.board[0, 0])
        assertEquals(2, state.hearts)
    }

    @Test
    fun wrongMarkerCannotBeTappedDraggedOrRetried() {
        val wrong = Game.placeDog(start, 0, 0, autoMark = false)
        assertEquals(wrong, Game.tap(wrong, 0, 0))
        assertEquals(wrong, Game.drag(wrong, listOf(0 to 0)))
        assertEquals(wrong, Game.placeDog(wrong, 0, 0, autoMark = false))
        assertEquals(2, Game.placeDog(wrong, 0, 0, autoMark = false).hearts)
    }

    @Test
    fun wrongMarkerSurvivesUndoOfEarlierMoves() {
        var state = Game.tap(start, 3, 3)
        state = Game.placeDog(state, 0, 0, autoMark = false)
        assertTrue(state.canUndo)
        state = Game.undo(state)
        assertEquals(CellState.EMPTY, state.board[3, 3])
        assertEquals(CellState.WRONG, state.board[0, 0])
        assertFalse(state.canUndo)
    }

    @Test
    fun autoMarkLeavesWrongMarkersAlone() {
        val wrong = Game.placeDog(start, 0, 0, autoMark = true)
        val state = Game.placeDog(wrong, 0, 1, autoMark = true)
        assertEquals(CellState.WRONG, state.board[0, 0])
    }

    @Test
    fun wrongDogFlashClearsOnNextAction() {
        val state = Game.tap(Game.placeDog(start, 0, 0, autoMark = false), 3, 3)
        assertNull(state.wrongDog)
    }

    @Test
    fun threeWrongDogsFailTheLevel() {
        var state = start
        state = Game.placeDog(state, 0, 0, false)
        state = Game.placeDog(state, 0, 2, false)
        assertEquals(Status.PLAYING, state.status)
        state = Game.placeDog(state, 0, 3, false)
        assertEquals(0, state.hearts)
        assertEquals(Status.FAILED, state.status)
        // A failed level takes no more actions.
        assertEquals(state, Game.tap(state, 1, 1))
        assertEquals(state, Game.placeDog(state, 0, 1, false))
        assertEquals(state, Game.undo(state))
    }

    @Test
    fun undoNeverRefundsAHeart() {
        val wrong = Game.placeDog(start, 0, 0, autoMark = false)
        val undone = Game.undo(wrong)
        assertEquals(wrong, undone)
        assertEquals(2, undone.hearts)
    }

    @Test
    fun undoReversesDogAndMoveCount() {
        val dog = Game.placeDog(start, 0, 1, autoMark = false)
        val undone = Game.undo(dog)
        assertEquals(start.board.dogs(), undone.board.dogs())
        assertEquals(0, undone.moves)
        assertFalse(undone.canUndo)
        assertEquals(undone, Game.undo(undone))
    }

    @Test
    fun undoIsUnlimited() {
        var state = start
        for (r in 0 until 4) for (c in 0 until 4) state = Game.tap(state, r, c)
        assertEquals(16, state.moves)
        repeat(16) { state = Game.undo(state) }
        assertEquals(start.board.dogs(), state.board.dogs())
        for (r in 0 until 4) for (c in 0 until 4) assertEquals(CellState.EMPTY, state.board[r, c])
        assertEquals(0, state.moves)
    }

    @Test
    fun autoMarkOffLeavesOtherCellsAlone() {
        val state = Game.placeDog(start, 0, 1, autoMark = false)
        assertEquals(1, state.board.dogs().size)
        for (r in 0 until 4) for (c in 0 until 4) if (r != 0 || c != 1) assertEquals(CellState.EMPTY, state.board[r, c])
    }

    @Test
    fun autoMarkMarksRowColumnRegionAndNeighbors() {
        val state = Game.placeDog(start, 0, 1, autoMark = true)
        val board = state.board
        fun marked(r: Int, c: Int) = board[r, c] == CellState.MARK
        // Row 0, column 1, region 0 ((0,0), (1,0), (1,1)), neighbors (1,0), (1,1), (1,2).
        assertTrue(marked(0, 0) && marked(0, 2) && marked(0, 3))
        assertTrue(marked(1, 1) && marked(2, 1) && marked(3, 1))
        assertTrue(marked(1, 0) && marked(1, 2))
        // Untouched: other region, other row and column, not a neighbor.
        assertEquals(CellState.EMPTY, board[1, 3])
        assertEquals(CellState.EMPTY, board[2, 0])
        assertEquals(CellState.EMPTY, board[3, 2])
        assertEquals(CellState.EMPTY, board[2, 3])
        assertEquals(1, state.moves)
    }

    @Test
    fun autoMarkKeepsExistingMarksAndDogs() {
        val before = Game.tap(start, 0, 0)
        val state = Game.placeDog(before, 0, 1, autoMark = true)
        assertEquals(CellState.MARK, state.board[0, 0])
        // Undo restores the player's own mark and removes only the auto-marks.
        val undone = Game.undo(state)
        assertEquals(CellState.MARK, undone.board[0, 0])
        assertEquals(CellState.EMPTY, undone.board[0, 2])
        assertEquals(CellState.EMPTY, undone.board[0, 1])
    }

    @Test
    fun autoMarkIsRemovedByUndo() {
        val undone = Game.undo(Game.placeDog(start, 0, 1, autoMark = true))
        for (r in 0 until 4) for (c in 0 until 4) assertEquals(CellState.EMPTY, undone.board[r, c])
    }

    @Test
    fun lastCorrectDogWinsTheLevel() {
        var state = start
        for (row in 0 until 4) {
            assertEquals(Status.PLAYING, state.status)
            state = Game.placeDog(state, row, TestLevels.FOUR.solution[row], false)
        }
        assertEquals(Status.WON, state.status)
        assertEquals(3, state.hearts)
        assertEquals(4, state.moves)
        // A won level takes no more actions.
        assertEquals(state, Game.undo(state))
        assertEquals(state, Game.tap(state, 0, 0))
    }

    @Test(expected = IllegalArgumentException::class)
    fun offBoardTapIsRejected() {
        Game.tap(start, 4, 0)
    }
}
