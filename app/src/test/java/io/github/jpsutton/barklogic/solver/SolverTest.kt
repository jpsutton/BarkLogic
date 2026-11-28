package io.github.jpsutton.barklogic.solver

import io.github.jpsutton.barklogic.game.LevelBank
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SolverTest {
    private val bankText = File("../data/levels/bank.json").readText()
    private val bank = LevelBank.parse(bankText)

    /** The python tools store the step counts of each level; the port must give the same numbers. */
    @Test
    fun matchesTheStepCountsStoredInTheBank() {
        val stored = org.json.JSONObject(bankText).getJSONObject("sizes")
        var checked = 0
        for (sizeKey in stored.keys()) {
            val ranks = stored.getJSONObject(sizeKey)
            for (rankKey in ranks.keys()) {
                val entries = ranks.getJSONArray(rankKey)
                for (i in 0 until entries.length()) {
                    val e = entries.getJSONObject(i)
                    val level = bank.levels(sizeKey.toInt(), rankKey.toInt())[i]
                    val result = Solver.solve(level.size, level.regionMap)
                    val label = "size $sizeKey rank $rankKey #$i"
                    assertTrue("$label unsolved", result.solved)
                    assertEquals("$label rank", e.getInt("r"), result.rank)
                    assertEquals("$label steps", e.getInt("steps"), result.totalSteps)
                    for (l in 1..5) assertEquals("$label r$l", e.getInt("r$l"), result.steps[l - 1])
                    assertEquals("$label dogs", level.solution.indices.map { it * level.size + level.solution[it] }.toSet(), result.dogs.toSet())
                    checked++
                }
            }
        }
        assertEquals(bank.count, checked)
    }
}
