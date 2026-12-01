# v0 decisions

Answers to the open questions that block input and mistake handling. Tags:

- `[store]` known from public descriptions of the reference game.
- `[decision]` BarkLogic choice for v0. **Not a claim about the reference.** Change freely; the reference's real behavior is unverified (see `open-questions.md`).

## 1. Wrong dog placement

- A heart is lost on a wrong placement. `[store]`
- `[decision]` The wrong dog is not kept. The cell shows a short red flash, then keeps a permanent marker that looks different from a normal X (a warm orange X in a ring). One heart is lost. The marker cannot be tapped, dragged over, replaced or undone, so the cell is never retried. (Confirmed by observation, see `handoff-observed-update.md`, items 1 and 2.)
- Checking is against the stored solution. A dog that is legal under the rules but not in the solution is also wrong (the puzzle has one solution).

## 2. Hearts

- Player starts with 3 hearts. `[store]`
- `[decision]` At 0 hearts the level fails. The fail screen offers Restart (same level, fresh board and 3 hearts) and Back. No heal, revive or refund in v0. Undo never refunds a heart.

## 3. Auto-X

- `[decision]` A setting named "Auto-mark", default off. When on, placing a correct dog marks X on every other empty cell in its row, its column, its region, and its 8 neighbors. Those X marks are removed again if the dog is undone.

## 4. Undo

- `[decision]` Undo reverses the last player action: an X mark, a removed X, or a correct dog (with any auto-marks it caused). Unlimited depth, no cost. A wrong-dog event (heart lost, permanent marker) is not undoable.

## 5. Hint

- A hint points at a cell the rules have already decided and explains why. `[store]`
- `[decision]` One tier in v0. Pressing Hint runs the solver (`tools/levelgen/solver.py` logic) on the current board and shows one decided cell: either "dog here" or "no dog here" (X), highlighted, with a one-sentence reason that names the technique (single, region in one line, line in one region, subset, contradiction). Unlimited, free in v0. No locate tool in v0.
- The hint must be correct for the board as the player has it. If the player's marks contradict the solution, say so instead of hinting.

## 6. Counters and UI chrome

- `[decision]` No timer. `[store]` (store text stresses no time pressure)
- `[decision]` Show: level number, hearts (3), a move counter (count of dog placements and mark changes), and dogs placed out of N.

## 7. Progression

- The reference's level curve is unknown. `[decision]` For v0 use this fixed schedule, then endless mode.
- Level L is drawn from the bank by (size, rank), cycling through the bank's levels for that cell in file order.

| Levels | Size | Ranks |
|---|---|---|
| 1-4 | 4x4 | 1, 2, 3, 4 |
| 5-9 | 5x5 | 1, 2, 3, 4, 5 |
| 10-19 | 6x6 | 1,1,2,2,3,3,4,4,5,5 |
| 20-29 | 7x7 | same pattern |
| 30-39 | 8x8 | same pattern |
| 40-49 | 9x9 | same pattern |
| 50-57 | 10x10 | 2,2,3,3,4,4,5,5 |
| 58-61 | 12x12 | 2, 3, 4, 5 |
| 62+ | endless | random size 8 to 12, rank 3 to 5 |

- Rank 1 and 2 are tutorial-like; show a one-line rules tip on levels 1 to 4. No daily puzzle in v0.

## 8. Draft / pencil mode

- `[decision]` Later (not in v0).

## 9. Cell size and 12x12

- `[decision]` Board fits the screen width with a 16 dp margin on each side. On a 360 dp wide phone that gives about 27 dp cells at 12x12, which is acceptable; no scrolling or zoom in v0. Use an expanded touch area so taps near cell edges still register. Revisit pinch zoom if testing shows missed taps.

## Assumptions made by the implementation

Choices the clean side made where this file was silent. They are not claims about the reference. Correct any that are wrong.

- Tap on an X removes it (the X toggles). Tap on a dog does nothing; v0 has no way to remove a dog.
- Drag marks empty cells, or erases X's if it starts on an X (user request: clearing by swiping should be as easy as marking). The start cell decides the mode. Dogs and wrong markers are never touched. It is one move and one undo step, however many cells it changes.
- A tap acts at once, with no wait for a possible second tap. The second tap of a double tap takes the first tap back, then places the dog. The net result is one move.
- Double-tap on a cell that holds an X is allowed and checked like any other placement. A correct dog replaces the X. A wrong dog leaves the X and still costs a heart.
- Move counter: each tap, drag, dog placement and wrong dog adds 1. Undo subtracts 1. The counter never goes below 0. A wrong dog is not undoable, so the counter does not return to 0 after a wrong dog.
- A wrong dog on a cell that already has an X replaces the X with the permanent marker.
- Auto-mark leaves existing X marks and dogs alone. Undo of the dog removes only the marks that auto-mark added.
- Winning or failing ends the level: no further taps, drags, placements or undo.
- Endless levels (62+): size is drawn from the bank's sizes in 8 to 12 and rank from 3 to 5, then the level from that pool. The draw is seeded by the level number, so a level number always gives the same board and Retry replays it. (Bank v1 had no 11x11 levels; bank v2 does.)
- Fixed levels take the next level of their (size, rank) from the bank in file order. A repeated spec (for example 6x6 rank 1 on levels 10 and 11) takes consecutive levels. When the pool runs out it wraps.

- `[decision]` A game in progress is kept. Leaving a level for the menu does not reset it, and it survives closing the app: the menu shows "Resume level N" and "Restart level N". Won and failed games are not kept. (This replaces the earlier v0 choice of restarting the level; the user found the reset undesirable.)
- `[decision]` Winning a level unlocks the next one at once, even if the player leaves the win dialog with the Menu button.
- `[decision]` Rules tip on levels 1 to 4: "Tap to cross a cell out. Double-tap to place a dog."
- `[decision]` Hints do not point at cells that a placed dog already rules out (its row, column, region or neighbors). Those need no reasoning. The player's own X marks count as decided cells for the solver.
- `[decision]` If any X mark covers a cell of the solution, Hint reports that and gives no step.

## Additions from the observed-behavior update

- `[decision]` Pattern Mode: a setting, off by default. When on, every cell shows a simple shape that is the same for all cells of a region and different for every region. It is a colour-blind aid.
- `[decision]` Last-heart warning: when one heart is left, a dim overlay with a short message shows once per level attempt. The tap that dismisses it does not reach the board.
- `[decision]` Not built in v0: the rules card with violated-rule highlight, the region progress strip, the instant-place tool, given dogs, score, sound and haptic settings, daily streak, guided tutorial. The violated-rule feedback does not apply: the engine checks every dog against the solution, so a wrong dog is never kept on the board.

## Still open (not decided here)

Win screen content, encouragement text, sounds, haptics, settings beyond Auto-mark, localization, meta features. Ask before inventing.
