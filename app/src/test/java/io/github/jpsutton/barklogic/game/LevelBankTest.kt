package io.github.jpsutton.barklogic.game

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LevelBankTest {
    /** Gradle runs unit tests with the module directory (`app/`) as the working directory. */
    private val bankFile = File("../data/levels/bank.json")

    @Test
    fun everyShippedLevelIsWellFormed() {
        // Level's constructor validates structure, so parsing alone checks all of them.
        val bank = LevelBank.parse(bankFile.readText())
        assertTrue("bank is empty", bank.count > 0)
        assertEquals(listOf(4, 5, 6, 7, 8, 9, 10, 12), bank.sizes)
    }

    @Test
    fun levelsKeepTheirSizeAndRank() {
        val bank = LevelBank.parse(bankFile.readText())
        for (size in bank.sizes) for (rank in bank.ranks(size)) {
            val levels = bank.levels(size, rank)
            assertTrue("no levels for $size/$rank", levels.isNotEmpty())
            for (level in levels) {
                assertEquals(size, level.size)
                assertEquals(rank, level.rank)
            }
        }
    }

    @Test
    fun solutionOfEveryLevelSolvesItsBoard() {
        val bank = LevelBank.parse(bankFile.readText())
        for (size in bank.sizes) for (rank in bank.ranks(size)) for (level in bank.levels(size, rank)) {
            var board = Board(level)
            for (row in 0 until size) board = board.with(row, level.solution[row], CellState.DOG)
            assertTrue(board.conflicts().isEmpty())
            assertTrue(board.isSolved())
        }
    }

    @Test
    fun parseRejectsUnknownFormat() {
        try {
            LevelBank.parse("""{"format":"other","sizes":{}}""")
            throw AssertionError("expected IllegalArgumentException")
        } catch (_: IllegalArgumentException) {
        }
    }

    @Test
    fun emptyLookupsGiveEmptyLists() {
        val bank = LevelBank(emptyMap())
        assertTrue(bank.levels(8, 3).isEmpty())
        assertTrue(bank.ranks(8).isEmpty())
    }
}
