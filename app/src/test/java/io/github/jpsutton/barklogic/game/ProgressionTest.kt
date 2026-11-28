package io.github.jpsutton.barklogic.game

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ProgressionTest {
    private val bank by lazy { LevelBank.parse(File("../data/levels/bank.json").readText()) }

    @Test
    fun fixedScheduleMatchesTheSpecTable() {
        fun spec(n: Int) = Progression.specOf(n, bank)
        assertEquals(LevelSpec(4, 1), spec(1))
        assertEquals(LevelSpec(4, 4), spec(4))
        assertEquals(LevelSpec(5, 1), spec(5))
        assertEquals(LevelSpec(5, 5), spec(9))
        assertEquals(listOf(1, 1, 2, 2, 3, 3, 4, 4, 5, 5), (10..19).map { spec(it).rank })
        assertTrue((10..19).all { spec(it).size == 6 })
        assertTrue((20..29).all { spec(it).size == 7 })
        assertTrue((30..39).all { spec(it).size == 8 })
        assertTrue((40..49).all { spec(it).size == 9 })
        assertEquals(listOf(2, 2, 3, 3, 4, 4, 5, 5), (50..57).map { spec(it).rank })
        assertTrue((50..57).all { spec(it).size == 10 })
        assertEquals((58..61).map { LevelSpec(12, it - 56) }, (58..61).map { spec(it) })
    }

    @Test
    fun endlessLevelsAreSize8To12AndRank3To5() {
        for (n in 62..400) {
            val spec = Progression.specOf(n, bank)
            assertTrue(spec.size in 8..12)
            assertTrue(spec.rank in 3..5)
        }
    }

    @Test
    fun everyScheduledLevelExistsInTheBank() {
        for (n in 1..Progression.FIXED_LEVELS) {
            val spec = Progression.specOf(n, bank)
            val level = Progression.levelFor(bank, n)
            assertEquals(spec.size, level.size)
            assertEquals(spec.rank, level.rank)
        }
    }

    @Test
    fun repeatedSpecsTakeConsecutiveBankLevels() {
        val pool = bank.levels(6, 1)
        assertTrue(pool[0] === Progression.levelFor(bank, 10))
        assertTrue(pool[1] === Progression.levelFor(bank, 11))
    }

    @Test
    fun endlessLevelIsStablePerNumber() {
        assertTrue(Progression.levelFor(bank, 100) === Progression.levelFor(bank, 100))
        val distinct = (62..120).map { Progression.levelFor(bank, it) }.toSet().size
        assertTrue("endless levels should vary", distinct > 20)
        assertNotEquals(Progression.levelFor(bank, 62), Progression.levelFor(bank, 63))
    }

    @Test(expected = IllegalArgumentException::class)
    fun levelNumbersStartAtOne() {
        Progression.specOf(0, bank)
    }
}
