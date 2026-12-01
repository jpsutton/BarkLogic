package io.github.jpsutton.barklogic.ui

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import io.github.jpsutton.barklogic.data.Store
import io.github.jpsutton.barklogic.game.Game
import io.github.jpsutton.barklogic.game.GameCodec
import io.github.jpsutton.barklogic.game.GameState
import io.github.jpsutton.barklogic.game.LevelBank
import io.github.jpsutton.barklogic.game.Progression
import io.github.jpsutton.barklogic.game.SavedGame
import io.github.jpsutton.barklogic.game.Status
import io.github.jpsutton.barklogic.solver.Hint
import io.github.jpsutton.barklogic.solver.Hints

class GameViewModel(app: Application) : AndroidViewModel(app) {
    private val store = Store(app)
    private val bank: LevelBank by lazy {
        LevelBank.parse(app.assets.open("levels/bank.json").bufferedReader().use { it.readText() })
    }

    /** The level number the Play button starts. */
    var levelNumber: Int by mutableIntStateOf(store.level())
        private set

    /** The game left unfinished, offered as "Resume" on the menu. Kept across app restarts. */
    var saved: SavedGame? by mutableStateOf(store.savedGame()?.let { GameCodec.decode(it) { n -> Progression.levelFor(bank, n) } })
        private set

    /** The level being played, or null on the menu. */
    var game: GameState? by mutableStateOf(null)
        private set

    /** The number of the level being played. */
    var playing: Int by mutableIntStateOf(0)
        private set

    var autoMark: Boolean by mutableStateOf(store.autoMark())
        private set

    var patternMode: Boolean by mutableStateOf(store.patternMode())
        private set

    /** True once the player has dismissed the last-heart warning of this attempt. */
    var lowLifeDismissed: Boolean by mutableStateOf(false)
        private set

    fun dismissLowLifeWarning() {
        lowLifeDismissed = true
    }

    /** The hint on screen, cleared by the next action. */
    var hint: Hint? by mutableStateOf(null)
        private set

    fun chooseAutoMark(on: Boolean) {
        autoMark = on
        store.setAutoMark(on)
    }

    fun choosePatternMode(on: Boolean) {
        patternMode = on
        store.setPatternMode(on)
    }

    /** Resume the unfinished game if there is one, else start the current level. */
    fun play() {
        val resume = saved
        if (resume == null) {
            start(levelNumber)
        } else {
            playing = resume.number
            hint = null
            lowLifeDismissed = false
            game = resume.state
        }
    }

    /** Start the level of the unfinished game (or the current level) again from a fresh board. */
    fun restartLevel() = start(saved?.number ?: levelNumber)

    fun retry() = start(playing)

    fun next() {
        levelNumber = playing + 1
        store.setLevel(levelNumber)
        start(levelNumber)
    }

    fun toMenu() {
        game = null
        hint = null
    }

    private fun start(number: Int) {
        playing = number
        hint = null
        lowLifeDismissed = false
        game = Game.start(Progression.levelFor(bank, number)).also { remember(number, it) }
    }

    fun tap(row: Int, col: Int) = act { Game.tap(it, row, col) }

    fun doubleTap(row: Int, col: Int) = act { Game.doubleTap(it, row, col, autoMark) }

    fun drag(cells: List<Pair<Int, Int>>) = act { Game.drag(it, cells) }

    fun undo() = act { Game.undo(it) }

    fun showHint() {
        val state = game ?: return
        hint = Hints.hint(state)
    }

    private fun act(action: (GameState) -> GameState) {
        val before = game ?: return
        val after = action(before)
        if (after === before || after == before) return
        hint = null
        game = after
        remember(playing, after)
        if (after.status == Status.WON && before.status != Status.WON && playing >= levelNumber) {
            // The next level is unlocked as soon as this one is won, so leaving the win dialog keeps it.
            levelNumber = playing + 1
            store.setLevel(levelNumber)
        }
    }

    /** Keep a game that is still going, so leaving the level or the app does not lose it. */
    private fun remember(number: Int, state: GameState) {
        if (state.status == Status.PLAYING) {
            saved = SavedGame(number, state)
            store.setSavedGame(GameCodec.encode(number, state))
        } else {
            saved = null
            store.setSavedGame(null)
        }
    }
}
