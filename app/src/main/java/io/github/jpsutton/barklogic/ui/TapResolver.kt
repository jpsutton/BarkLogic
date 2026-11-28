package io.github.jpsutton.barklogic.ui

/** What the board should do after resolving taps. */
sealed interface TapAction {
    data class Tap(val row: Int, val col: Int) : TapAction
    data class DoubleTap(val row: Int, val col: Int) : TapAction
}

/**
 * Tells a single tap from a double tap on the board. A double tap is two taps on the same cell within
 * [timeoutMs]. A tap on a different cell, or after the timeout, is not the second half of a double tap:
 * the earlier tap counts as a single tap and the new tap starts waiting.
 *
 * The caller starts a timer after each [tap] that left a tap [pending] and calls [timeout] with the
 * [serial] it saw when the timer expires.
 */
class TapResolver(private val timeoutMs: Long) {
    private var pendingCell: Pair<Int, Int>? = null
    private var pendingAt = 0L

    /** Changes with every event, so a timer started for an older tap does nothing. */
    var serial = 0
        private set

    val pending: Boolean get() = pendingCell != null

    /** A tap on ([row], [col]) at [nowMs]. Returns what to do right now. */
    fun tap(row: Int, col: Int, nowMs: Long): List<TapAction> {
        serial++
        val cell = row to col
        val earlier = pendingCell
        if (earlier == cell && nowMs - pendingAt <= timeoutMs) {
            pendingCell = null
            return listOf(TapAction.DoubleTap(row, col))
        }
        pendingCell = cell
        pendingAt = nowMs
        return if (earlier == null) emptyList() else listOf(TapAction.Tap(earlier.first, earlier.second))
    }

    /** The timer for [forSerial] expired: the waiting tap was a single tap. */
    fun timeout(forSerial: Int): TapAction? {
        if (forSerial != serial) return null
        return flush()
    }

    /** Settle the waiting tap now, for example when a drag starts. */
    fun flush(): TapAction? {
        val cell = pendingCell ?: return null
        pendingCell = null
        serial++
        return TapAction.Tap(cell.first, cell.second)
    }
}
