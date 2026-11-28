package io.github.jpsutton.barklogic.data

import android.content.Context

/** What survives between launches: the level the player is on and the settings. */
class Store(context: Context) {
    private val prefs = context.getSharedPreferences("barklogic", Context.MODE_PRIVATE)

    /** The level number to play next, starting at 1. */
    fun level(): Int = prefs.getInt(LEVEL, 1).coerceAtLeast(1)

    fun setLevel(number: Int) {
        prefs.edit().putInt(LEVEL, number).apply()
    }

    /** The game in progress as text (see `GameCodec`), or null when there is none. */
    fun savedGame(): String? = prefs.getString(GAME, null)

    fun setSavedGame(text: String?) {
        prefs.edit().apply { if (text == null) remove(GAME) else putString(GAME, text) }.apply()
    }

    /** Setting "Auto-mark", off by default (spec/v0-decisions.md, 3). */
    fun autoMark(): Boolean = prefs.getBoolean(AUTO_MARK, false)

    fun setAutoMark(on: Boolean) {
        prefs.edit().putBoolean(AUTO_MARK, on).apply()
    }

    /** Setting "Pattern Mode": draw a shape on every cell of a region, off by default. */
    fun patternMode(): Boolean = prefs.getBoolean(PATTERN_MODE, false)

    fun setPatternMode(on: Boolean) {
        prefs.edit().putBoolean(PATTERN_MODE, on).apply()
    }

    private companion object {
        const val LEVEL = "level"
        const val GAME = "game"
        const val AUTO_MARK = "auto_mark"
        const val PATTERN_MODE = "pattern_mode"
    }
}
