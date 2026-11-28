package io.github.jpsutton.barklogic.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LevelTest {
    private val regions = TestLevels.FOUR.regionMap
    private val solution = TestLevels.FOUR.solution

    @Test
    fun wellFormedLevelHasNoProblems() {
        assertEquals(emptyList<String>(), Level.problems(4, regions, solution))
    }

    @Test
    fun rejectsSizeOutsideRange() {
        assertTrue(Level.problems(3, IntArray(9), IntArray(3)).isNotEmpty())
        assertTrue(Level.problems(13, IntArray(169), IntArray(13)).isNotEmpty())
    }

    @Test
    fun rejectsWrongLengths() {
        assertTrue(Level.problems(4, IntArray(15), solution).isNotEmpty())
        assertTrue(Level.problems(4, regions, IntArray(3)).isNotEmpty())
    }

    @Test
    fun rejectsRegionIdOutOfRange() {
        val bad = regions.copyOf().also { it[0] = 4 }
        assertTrue(Level.problems(4, bad, solution).isNotEmpty())
    }

    @Test
    fun rejectsDisconnectedRegion() {
        // Region 2 split into the left column bottom and a cell on the right.
        val bad = regions.copyOf().also { it[7] = 2; it[11] = 1; it[10] = 1 }
        assertTrue(Level.problems(4, bad, solution).any { "not 4-connected" in it })
    }

    @Test
    fun rejectsEmptyRegion() {
        val bad = regions.map { if (it == 3) 2 else it }.toIntArray()
        assertTrue(Level.problems(4, bad, solution).any { "has no cells" in it })
    }

    @Test
    fun rejectsSolutionThatReusesColumn() {
        assertTrue(Level.problems(4, regions, intArrayOf(1, 3, 1, 3)).isNotEmpty())
    }

    @Test
    fun rejectsTouchingSolution() {
        assertTrue(Level.problems(4, regions, intArrayOf(0, 1, 3, 2)).any { "touch" in it })
    }

    @Test
    fun rejectsSolutionThatReusesRegion() {
        // Columns 1,3,0,2 are valid, but with this map rows 2 and 3 land in region 2.
        val bad = regions.copyOf().also { it[14] = 2; it[15] = 2 }
        assertTrue(Level.problems(4, bad, solution).any { "region" in it })
    }

    @Test(expected = IllegalArgumentException::class)
    fun constructorThrowsOnInvalidLevel() {
        Level(4, regions, intArrayOf(0, 1, 3, 2))
    }
}
