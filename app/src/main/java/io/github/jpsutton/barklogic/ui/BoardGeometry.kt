package io.github.jpsutton.barklogic.ui

/** Maps touch positions to cells. Pure, so it is unit tested. */
object BoardGeometry {
    /**
     * The (row, col) under a touch at ([x], [y]) on a square board [boardPx] wide with [n] cells per side.
     * A touch up to [slopPx] outside the board counts as the nearest edge cell, so taps near the edge register.
     * Returns null for a touch farther out.
     */
    fun cellAt(x: Float, y: Float, boardPx: Float, n: Int, slopPx: Float = 0f): Pair<Int, Int>? {
        if (x < -slopPx || y < -slopPx || x > boardPx + slopPx || y > boardPx + slopPx) return null
        val cell = boardPx / n
        val col = (x / cell).toInt().coerceIn(0, n - 1)
        val row = (y / cell).toInt().coerceIn(0, n - 1)
        return row to col
    }
}
