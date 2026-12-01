package io.github.jpsutton.barklogic.ui

/** What the board should do after a tap. */
sealed interface TapAction {
    /** A tap. Applied at once, so the cell reacts with no delay. */
    data class Tap(val row: Int, val col: Int) : TapAction

    /** The second tap of a double tap. The first tap was already applied as a [Tap] and must be taken back. */
    data class DoubleTap(val row: Int, val col: Int) : TapAction
}

/**
 * Tells a single tap from a double tap on the board without making a single tap wait. Every tap is
 * reported at once as [TapAction.Tap]. A second tap on the same cell within [timeoutMs] is reported as
 * [TapAction.DoubleTap], which replaces the first tap's effect. A tap on a different cell, or after the
 * timeout, is a new tap.
 */
class TapResolver(private val timeoutMs: Long) {
    private var lastCell: Pair<Int, Int>? = null
    private var lastAt = 0L

    /** A tap on ([row], [col]) at [nowMs]. */
    fun tap(row: Int, col: Int, nowMs: Long): TapAction {
        val cell = row to col
        if (lastCell == cell && nowMs - lastAt <= timeoutMs) {
            lastCell = null
            return TapAction.DoubleTap(row, col)
        }
        lastCell = cell
        lastAt = nowMs
        return TapAction.Tap(row, col)
    }

    /** Forget the last tap, for example when a drag starts, so it cannot pair with the next tap. */
    fun reset() {
        lastCell = null
    }
}
