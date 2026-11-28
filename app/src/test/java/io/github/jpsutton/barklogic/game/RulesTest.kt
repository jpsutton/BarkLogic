package io.github.jpsutton.barklogic.game

import io.github.jpsutton.barklogic.game.TestLevels.cell
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RulesTest {
    private val level = TestLevels.FOUR

    @Test
    fun touchingIncludesDiagonals() {
        assertTrue(Rules.touches(2, 2, 3, 3))
        assertTrue(Rules.touches(2, 2, 2, 3))
        assertTrue(Rules.touches(2, 2, 1, 2))
        assertFalse(Rules.touches(2, 2, 4, 2))
        assertFalse(Rules.touches(2, 2, 3, 4))
        assertFalse("a cell does not touch itself", Rules.touches(2, 2, 2, 2))
    }

    @Test
    fun clashOnSameRow() = assertTrue(Rules.clash(level, cell(4, 0, 0), cell(4, 0, 3)))

    @Test
    fun clashOnSameColumn() = assertTrue(Rules.clash(level, cell(4, 0, 1), cell(4, 3, 1)))

    @Test
    fun clashOnSameRegion() {
        val a = cell(4, 0, 3)
        val b = cell(4, 2, 2)
        assertEquals(level.regionMap[a], level.regionMap[b])
        assertTrue(Rules.clash(level, a, b))
    }

    @Test
    fun clashOnDiagonalTouch() = assertTrue(Rules.clash(level, cell(4, 1, 1), cell(4, 2, 2)))

    @Test
    fun noClashForFarCellsInOtherRegions() = assertFalse(Rules.clash(level, cell(4, 0, 1), cell(4, 2, 3)))

    @Test
    fun solutionHasNoConflicts() {
        val dogs = level.solution.indices.map { cell(4, it, level.solution[it]) }
        assertEquals(emptySet<Int>(), Rules.conflicts(level, dogs))
    }

    @Test
    fun conflictsListsOnlyClashingDogs() {
        val dogs = listOf(cell(4, 0, 1), cell(4, 1, 3), cell(4, 3, 2), cell(4, 2, 2))
        // (2,2) touches (1,3) and shares column 2 with (3,2); (0,1) clashes with nothing.
        assertEquals(setOf(cell(4, 1, 3), cell(4, 3, 2), cell(4, 2, 2)), Rules.conflicts(level, dogs))
    }
}
