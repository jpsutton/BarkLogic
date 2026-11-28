# UI layout

Source: structural observations of the reference game plus public store text. No screenshots or runtime capture yet, so layout below is a **structural guess**. Verify against screenshots or a running build before treating as fact.

## Screen inventory `[observed]`

Screens and panels the reference has:

- Home / level entry, with a companion character panel.
- Main play screen.
- Level complete screen with tiered toasts (several tiers by performance).
- Daily puzzle flow: start toast, win page, fail page.
- Settings, with a shared back-and-settings header.
- Level history list.
- In-game feedback and hint banners, encouragement and near-death text.
- Undo/heal panel and motion.
- Tutorial overlays.
- Profile, rank/leaderboard, streak and purchase pages (not needed for v0).

## Game screen `[guess]`, composed from known nodes

Top to bottom:

1. Header: back button, level number ("Level %d"), settings button, hearts (3). Uses the shared back-and-settings header.
2. Progress strip: dogs-placed bar with wrong-mark dots. Likely just above or below the board.
3. Board: square, centered, full width minus margin. The board has glow layers for combo/win feedback.
4. Tool row below board: Hint (lamp), Locate, Undo/heal, Draft (pencil). Each is a tool button with a count badge for free uses. Ad badge on tools when out of free uses.
5. Toasts/banners overlay: hint explanation banner, encouragement text, win toast.

Portrait, one-handed use. `[store]`

## Board and cell rendering

- Cell is filled with its region's color. No grid lines between same-region cells; boundaries read via color only. `[store]`
- Region corners are rounded where a region meets others (corner shapes come from a lookup table). `[observed]`
- Colorblind-safe pattern mode: each region gets a texture icon (reference icons: faces, geometric shapes, simple objects). `[observed]` Dog equivalent: paw, bone, ball, hydrant, collar, etc.
- Cell states: empty, X (ruled out), dog, locked/starter dog, hint-highlighted, region-highlighted. `[observed]`
- Placed piece has idle/celebrate animation (sprite animation frames). `[observed]`
- "Genius mark": arrow + target overlay used by hints to point at a cell. `[observed]`
- Wrong placement feedback: a wrong-zone indicator and a lost heart. `[observed]` `[guess]`

## Input details `[observed]`

Reference has recognizers for: double-tap, swipe, swipe guard (to avoid accidental swipes), cross-pointer double tap. BarkLogic should define one scheme: tap = X, double-tap = dog, drag = multi-X. Keep a setting for single-tap-place later if needed.

## Sizing

- Board sizes 4x4 to 12x12 in reference. Small boards need big tap targets. 12x12 on a phone needs a zoom or at least a minimum cell size, to be decided.

## BarkLogic-specific

- Theme: yard/kennel regions, dog pieces (breed variety as collectibles), paw/bone icons.
- Do not reuse reference sprites, fonts, toasts text, or layout pixel values. Describe only.
