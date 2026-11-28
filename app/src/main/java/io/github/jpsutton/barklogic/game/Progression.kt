package io.github.jpsutton.barklogic.game

import kotlin.random.Random

/** The size and rank a level number asks for. */
data class LevelSpec(val size: Int, val rank: Int)

/**
 * The v0 level schedule of spec/v0-decisions.md, 7: a fixed table for levels 1 to 61, then endless levels
 * of random size 8 to 12 and rank 3 to 5. The bank has no 11x11 levels, so an endless level only draws from
 * the sizes and ranks it does have (see Assumptions in spec/v0-decisions.md).
 *
 * A fixed level takes the next unused level of its (size, rank) from the bank, in file order, and wraps
 * around when the bank runs out. An endless level draws its spec and level from a [Random] seeded with the
 * level number, so a level number always gives the same board.
 */
object Progression {
    const val FIXED_LEVELS = 61

    private val SCHEDULE: List<LevelSpec> = buildList {
        for (rank in 1..4) add(LevelSpec(4, rank))
        for (rank in 1..5) add(LevelSpec(5, rank))
        for (size in 6..9) for (rank in 1..5) repeat(2) { add(LevelSpec(size, rank)) }
        for (rank in 2..5) repeat(2) { add(LevelSpec(10, rank)) }
        for (rank in 2..5) add(LevelSpec(12, rank))
    }

    init {
        check(SCHEDULE.size == FIXED_LEVELS) { "schedule has ${SCHEDULE.size} levels" }
    }

    /** The size and rank of level [number] (1-based). Endless levels draw from what [bank] has. */
    fun specOf(number: Int, bank: LevelBank, random: Random = Random(number.toLong())): LevelSpec {
        require(number >= 1) { "level numbers start at 1" }
        if (number <= FIXED_LEVELS) return SCHEDULE[number - 1]
        val choices = (8..12).flatMap { size -> (3..5).map { rank -> LevelSpec(size, rank) } }
            .filter { bank.levels(it.size, it.rank).isNotEmpty() }
        check(choices.isNotEmpty()) { "the bank has no level for endless play" }
        return choices[random.nextInt(choices.size)]
    }

    /** The level for [number] (1-based) from [bank]. */
    fun levelFor(bank: LevelBank, number: Int): Level {
        val random = Random(number.toLong())
        val spec = specOf(number, bank, random)
        val pool = bank.levels(spec.size, spec.rank)
        check(pool.isNotEmpty()) { "the bank has no level of size ${spec.size}, rank ${spec.rank}" }
        if (number > FIXED_LEVELS) return pool[random.nextInt(pool.size)]
        val earlier = (1 until number).count { SCHEDULE[it - 1] == spec }
        return pool[earlier % pool.size]
    }
}
