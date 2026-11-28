# Rules

Reference: an existing Queens-style mobile puzzle game ("the reference"). BarkLogic follows its rules with a dog skin: the pieces are dogs.

## Board model

- Square grid, N x N. Sizes in the reference: 4 through 12. `[observed]`
- Grid is partitioned into colored regions. Region count equals N. `[data]` (verified on all 5,708 core level entries)
- Regions are contiguous (4-connected). `[data]`
- Region sizes are uneven; singleton regions occur. See `generator.md`. `[data]`
- Region boundary is shown by color only, no border lines. `[store]` (third-party description of the reference)
- Some levels start with locked/fixed pieces ("starter pieces"). `[store]` Core bank levels have no prefill field; a small seeded source has 1 prefilled piece. `[data]`
- Every puzzle has exactly one solution, solvable by deduction with no guessing. `[store]` Uniqueness verified for all core entries. `[data]`

## Placement constraints

A solved board has exactly N dogs such that:

1. Exactly one dog in each row.
2. Exactly one dog in each column.
3. Exactly one dog in each colored region.
4. No two dogs touch, including diagonally (8-neighborhood). `[store]`

Rules 1-3 imply N dogs. Rule 4 is the "personal space" rule.

## Input model

- Tap a cell once: mark it as "no dog here" (X). `[store]`
- Double-tap a cell: place a dog. `[store]`
- Drag across cells: mark many X at once. `[store]` (web/dog-clone descriptions; reference has swipe recognizers, `[observed]`)
- Placing a dog is a commitment checked against the solution; see mistakes below. `[store]`
- Optional draft/pencil mode for candidate notes. `[observed]`

## Mistakes and lives

- Placing a dog on a wrong cell costs a heart. Reference starts with 3 hearts. `[store]`
- Out of hearts = level failed. `[guess]` (heal/undo mechanic exists, so a rescue path likely: `[observed]`)
- Open: does a wrong placement stay on the board or get rejected? See `open-questions.md`.

## Assists (tools)

| Tool | Behavior | Tag |
|---|---|---|
| Hint | Points at a cell the rules have already decided, with a short explanation of why | `[store]` (clone text), `[observed]` (free uses per day) |
| Locate | Highlights a region/row/column to focus on ("A Color Region", "This Area", "Column %d" strings) | `[observed]` `[guess]` |
| Undo / heal | Undo last action, possibly refunding a lost heart | `[observed]` |
| Draft | Pencil-style notes | `[observed]` |
| Auto-mark after placement | Placing a dog could auto-X its row, column, region, and 8 neighbors | `[guess]` (not verified; decide for BarkLogic) |

## Progress and scoring

- Level number shown ("Level %d") and a move counter ("%d Moves"). `[observed]`
- Progress bar of dogs placed, with wrong-mark indicators. `[observed]`
- Win toasts in tiers by performance, e.g. perfect = no wasted moves. `[observed]`
- Timer art exists, but store text says no timer pressure. Unverified whether it is shown. `[observed]`

## Meta (outside core rules)

Reference has: daily puzzle, streaks, ranking/leaderboard events, a fish-themed currency, a home-screen companion character that is fed, profile with country/emoji, ads. `[observed]` Out of scope for v0 of BarkLogic unless decided otherwise.

## BarkLogic variation ideas

Not in reference. Keep rules identical (family-compatible, solvable by the same deduction), vary theme:

- Regions are "yards" or "kennels"; touching rule = dogs bark at each other.
- Bone as a bonus collectible instead of a fish currency.
