# Spec update: observed behavior of a reference puzzle app (v0 follow-up)

Generic. Tags: [observed] = seen in a reference app; [decision] = our choice.
Replaces nothing in v0; lists confirmations, differences, and optional additions.

## Confirms v0
- Single tap on empty cell toggles X; tap on X removes it. [observed]
- Double-tap places a dog. [observed]
- Drag X-marks every cell traversed, start cell included, as one gesture. [observed]
- No auto-X after placing a dog by default. [observed]
- 3 lives. Lives and score are per level attempt. [observed]
- Hint explains why, then offers to apply. [observed]
- No timer on the game screen. [observed]

## Differences to resolve (clean side to choose; defaults below)
1. Wrong = differs from the unique solution, not only rule-breaking. A legal
   placement that is not the solution is also wrong. Both lose one life.
   Default [decision]: adopt. Check engine compares against solution.
2. Wrong cell keeps a permanent marker, visually distinct from a normal X
   (e.g. warm red-orange). Tapping it does nothing. It never lets the cell be
   retried. Default [decision]: adopt.
3. Rule-violation feedback: both conflicting dogs show an upset face, the
   offending row/column/area glows, the violated rule tile in the rules card
   turns red, then after ~2 s the dog is removed and the marker appears.
   Default [decision]: adopt as polish, not required.
4. Warning at 1 life left: dim overlay, short bubble, tap dismisses (tap not
   passed through). Default [decision]: adopt.
5. At 0 lives: fail modal with Restart. Restart = same puzzle, fresh state,
   3 lives, score 0. Original also sells a revive via rewarded ad: do NOT copy.
   Default [decision]: Restart and Back only (matches v0).
6. Undo: reference gates it behind a later level (~31). v0 keeps unlimited
   undo from level 1. Default [decision]: keep v0.
7. Hints: reference has limited charges and two kinds in sequence:
   (a) exclude hint: card + ghost-X preview on cells ruled out by a placed dog;
       Apply turns them into real X.
   (b) place hint: names the deduction (e.g. "only one cell left in row N"),
       highlights the target; Apply places the dog.
   v0 has one unlimited hint that points at one decided cell. Default
   [decision]: keep v0 behavior; optional: add Apply button and (a)-style
   preview later.
8. Instant-place tool (reference, limited charges): places one correct dog with
   no explanation. Default [decision]: not in v0.

## Optional additions
- Given dogs: some levels start with one dog pre-placed (levels 1 and 2 seen).
  Our bank has none. Default [decision]: skip.
- Pattern Mode setting (default off): draw a distinct glyph per region on all
  cells, for colour-blind players. Default [decision]: add; cheap and useful.
- Region progress strip above the board: one icon per region in region colour;
  solved regions show a dog icon. Default [decision]: optional.
- Rules card above the board: three tiles (one per colour region; one per row
  and column; no touching incl. diagonal), each with a tiny diagram. Tile of
  the violated rule highlights on error. Default [decision]: adopt (fits v0 chrome).
- Settings: music, sound effects, voice sounds, haptics, Pattern Mode.
- Score: per correct placement, increasing (seen +576, +672, +768 on a 4x4;
  steps of 96). Formula unknown. Default [decision]: v0 shows moves, no score.
- Win flow: celebration modal with next-level button; a level thumbs up/down.
- Daily streak (7-day row with gift on day 7) is a retention feature. Skip.
- Tutorial, first run: guided 4x4 with spotlight steps (place on a one-cell
  region; exclude row/column; adjacency rule + drag; last cell of a colour).
  Wrong taps ignored during the tutorial, no HUD. Default [decision]: fits our
  levels 1-4 tip; optional.

## Layout [observed]
- Top row: back button left, level and score centred, settings button right.
- Lives row centred under it. Rules card full width. Region strip. Board:
  full-width rounded panel, square rounded cells, small gaps.
- Bottom row: 4 round tool buttons with count badges or lock + level label.
- Board stays one screen; no scroll.
