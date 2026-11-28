package io.github.jpsutton.barklogic.ui

import androidx.compose.ui.graphics.Color
import io.github.jpsutton.barklogic.game.Level

/** One color per region. A level has at most 12 regions, and the palette has 12 colors. */
object RegionColors {
    val PALETTE: List<Color> = listOf(
        Color(0xFFEF6F6C), Color(0xFFF4A259), Color(0xFFF2D95C), Color(0xFFB5D96B),
        Color(0xFF5DBB7A), Color(0xFF5CC8B6), Color(0xFF5BB5E0), Color(0xFF6C8EEF),
        Color(0xFFA78BEA), Color(0xFFE48BC7), Color(0xFFC9A27E), Color(0xFFA9B0B8),
    )

    private fun distance(a: Color, b: Color): Float {
        val dr = a.red - b.red
        val dg = a.green - b.green
        val db = a.blue - b.blue
        return dr * dr + dg * dg + db * db
    }

    /**
     * Palette index for every region, all different. Regions are handled largest first; each takes the unused
     * color that is least like the colors of the regions it touches, so neighbors stay easy to tell apart.
     */
    fun assign(level: Level): IntArray {
        val n = level.size
        val touches = Array(n) { mutableSetOf<Int>() }
        for (r in 0 until n) for (c in 0 until n) {
            val g = level.regionOf(r, c)
            if (c + 1 < n) level.regionOf(r, c + 1).let { if (it != g) { touches[g] += it; touches[it] += g } }
            if (r + 1 < n) level.regionOf(r + 1, c).let { if (it != g) { touches[g] += it; touches[it] += g } }
        }
        val size = IntArray(n)
        level.regionMap.forEach { size[it]++ }
        val color = IntArray(n) { -1 }
        for (g in (0 until n).sortedByDescending { size[it] }) {
            val neighborColors = touches[g].map { color[it] }.filter { it >= 0 }
            val free = PALETTE.indices.filter { it !in color }
            color[g] = free.maxBy { candidate ->
                neighborColors.minOfOrNull { distance(PALETTE[candidate], PALETTE[it]) } ?: Float.MAX_VALUE
            }
        }
        return color
    }
}
