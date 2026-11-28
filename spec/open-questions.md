# Open questions

## Rules

1. ~~Region count = N?~~ Resolved: yes, verified on all core levels (see `generator.md`).
2. Wrong placement: rejected immediately, or kept on board and flagged? Affects undo and heart logic.
3. Out of hearts: fail, or can the player heal/revive (ad or currency)? The reference appears to have a heal/undo mechanic.
4. Auto-X after placing a dog (row, column, region, neighbors): on, off, or setting?
5. Is a timer shown? Store text says no timer; asset exists.
6. Starter/locked dogs: how many, which board sizes?
7. Hint tiers: the reference has more than one hint type plus a separate locate tool. What does each reveal?
8. Largest board size on phone (12x12?) and minimum tap target.

## Product

9. Name. "BarkLogic" is a registered trademark (Reg. No. 4222722, Class 3, dog grooming) and sold on Amazon. Class differs from games, but not cleared. Other names checked and found taken: Woofdoku, Pawdoku, Barkdoku, Dogdoku, Pupdoku, Barkle, Bark Park (game plus many dog-business uses). Needs clearance on USPTO classes 9/41, app stores, domains.
10. Level generator: spec drafted in `generator.md`. Open: define BarkLogic's 5-level technique ladder, the rating formula, and the progression curve. Reference level data is not reusable.
10a. Progression policy: how the reference picks rank and size per level (dynamic difficulty, A/B variants). Not yet observed.
11. Scope of meta features (daily, streaks, leaderboards, currency, companion). Default: none in v0.
12. Monetization: none decided.
13. Platform and engine: not decided.

## Verification still to do

- Screenshots of the reference (store listing or a play session) to confirm `ui-layout.md`.
- Play the first ~20 levels to confirm tutorial flow, hint behavior, win toasts.
