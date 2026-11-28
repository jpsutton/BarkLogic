package io.github.jpsutton.barklogic.game

import org.json.JSONArray
import org.json.JSONObject

/**
 * The shipped levels, from `data/levels/bank.json` (format `barklogic-bank-v1`, see spec/tools.md).
 * Gradle packages that file as the asset `levels/bank.json`.
 */
class LevelBank(private val bySizeAndRank: Map<Int, Map<Int, List<Level>>>) {
    val sizes: List<Int> get() = bySizeAndRank.keys.sorted()

    fun ranks(size: Int): List<Int> = bySizeAndRank[size]?.keys?.sorted().orEmpty()

    fun levels(size: Int, rank: Int): List<Level> = bySizeAndRank[size]?.get(rank).orEmpty()

    val count: Int get() = bySizeAndRank.values.sumOf { ranks -> ranks.values.sumOf { it.size } }

    companion object {
        const val FORMAT = "barklogic-bank-v1"

        fun parse(json: String): LevelBank {
            val root = JSONObject(json)
            require(root.getString("format") == FORMAT) { "unknown bank format '${root.getString("format")}'" }
            val sizes = root.getJSONObject("sizes")
            val out = mutableMapOf<Int, Map<Int, List<Level>>>()
            for (sizeKey in sizes.keys()) {
                val ranks = sizes.getJSONObject(sizeKey)
                val byRank = mutableMapOf<Int, List<Level>>()
                for (rankKey in ranks.keys()) {
                    val entries = ranks.getJSONArray(rankKey)
                    byRank[rankKey.toInt()] = List(entries.length()) { entry(entries.getJSONObject(it)) }
                }
                out[sizeKey.toInt()] = byRank
            }
            return LevelBank(out)
        }

        private fun entry(o: JSONObject) = Level(
            size = o.getInt("size"),
            regionMap = ints(o.getJSONArray("regionMap")),
            solution = ints(o.getJSONArray("solution")),
            rank = o.getInt("r"),
            seed = o.optLong("seed"),
        )

        private fun ints(a: JSONArray) = IntArray(a.length()) { a.getInt(it) }
    }
}
