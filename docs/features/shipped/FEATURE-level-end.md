# Feature Request: The end of a level

> **Status: implemented** (2026-12-19), by `docs/plans/shipped/level-end.md`; the rule over both ends is ADR 0052.
> Settled with the owner on 2026-12-18 in one grilling, four more answers on 2026-12-19. "Current state" below is
> the state before the feature.

## Summary

The moment a level ends, won or lost, plays out instead of freezing. A win lets the deciding death read (the last
boss's fall in full, the light coming back) before the end screen. A loss stops the game at once so the board that
broke can be studied. The end screen becomes a results sheet: the score and the level's figures, how each tower type
did, the MVP tower, the bosses, the damage mix and the level's records. The result itself never moves: it is settled
on the tick that decides it.

## Current state (what exists today)

- **The end freezes.** `GameEngine.doTick` and `LoopDriver.tick` do nothing once `outcome().isOver()`. Frames are
  still built, on the last tick's time, so everything drawn by ticks stops where it was: a boss's fall timed from its
  death (`BossFight.fallen`), shots in flight, the ticks a fallen boss holds its mood. What runs on the wall clock
  goes on (`td/ui/CLAUDE.md`, "Two clocks"), so the two drift apart: the light comes back over a fall that stands
  still. Seen on the Vigil; every fall drawn by ticks has it. `TODO.md`, "The game freezes in the moment it ends".
- **Falls drawn by ticks** run from about 0.5 s (the Landslide's links) to about 9 s (the Citadel's remains: a
  collapse of about 1.2 s, then a slow fade).
- **Some deaths stand the game still** (`PhaseTurn.Occasion.FIGHT_ENDED`, `LAST_THROW`; ADR 0045, 0049). Their fall is
  drawn by the standstill's share on the wall clock and plays in full; `LoopDriver.reportEnd` tells the end only once
  the standstill is over. Space skips a standstill (`TransportControl.pausePressed`).
- **The light** is the one look with a wall-clock fallback for stopped ticks (`BoardDarkClock`, ADR 0042).
- **The end screen** (`BoardOverlays`) is a small dark plate pinned near the top of the board: "Congratulations!" or
  "Game Over!", Replay or Retry wave N (Z: the checkpoint of the last wave sent) and Back to menu (M: the level
  select). It is small on purpose, so the final board stays visible and its towers selectable. The speed buttons go
  dim once the level ends (`TowerDefense.syncTransportButtons`); placing a tower is refused.
- **What is already counted:** each tower's damage dealt and kills (`TowerAccount`, shown in the tower panel and kept
  in the save); the level's damage mix by kind (`DamageTally`); score, lives and credits (the economy); waves held and
  rounds with a leak (`RoundState`); a boss's score for its kill (`BossScore`, more the earlier it dies). Not counted:
  a sold tower's totals (they go with it), a boss's kill time once it has left the board, the biggest hit.
- **Headless play** (`PlayCheck`, the bench, the balance tools, tests) stops at the outcome, and per ADR 0045 never
  stands still.
- Nothing outlives a level but a saved game: no unlocks, no high scores, no order of levels.

## What this feature adds

### The rule over both ends

- The result is settled on the deciding tick, the kill or leak that wins or loses. Whatever plays on changes no life,
  credit, score, XP, wave, save or statistic, and starts no wave.
- Ticks keep running after the outcome: an **epilogue**, in which what was moving moves on by the clock it already
  uses. Placing, selling and upgrading stay refused.

### A won level

- Every enemy is dead. What moves on: the deciding death (a boss's fall, an ordinary enemy's death), shots in flight,
  zones, the light.
- The results sheet comes once the deciding death has read: a boss's fall to its end (its collapse; a slow fade of
  remains may finish under the sheet) and the light settled; a beat of about 1 s after an ordinary last kill. Shots
  and zones never lengthen the wait.
- A death that stands the game still plays its standstill as today; the epilogue follows it, and the death has read
  once the standstill is over.
- The epilogue and what plays under the sheet run at normal speed whatever speed the player had: the ending is a
  moment, as long at every speed. The speed buttons are dim.
- **Space** (and P) skips to the sheet at once, the standstill included: one press for the whole ending. A click on
  the board keeps selecting a tower.

### A lost level

- The game pauses itself on the deciding tick: the normal pause, with the wall clock's idle life going on as in any
  pause. The sheet comes at once.
- Every speed button works. Unpaused, the enemies act in full (walk, change phase, cast, call, spawn, stand the game
  still) and slip off the board for nothing; the towers fall silent. Shots already in flight and zones still land, and
  may kill, even a boss, whose fall then plays; none of it pays, scores, costs a life or counts in the statistics.

### The results sheet

- **How it comes:** over a short beat a flat dark veil fades over the whole board and a card fades in at its centre.
  The board stays visible beneath, dimmed: moving after a win, paused after a loss. The card covers the middle of the
  board (about 660 × 420 of 850 × 613 at 1x).
- **What it shows, all on one sheet:**
  - the title: "Congratulations!" or "Game Over!";
  - a row of headline figures: score, lives left of the starting lives, credits left, waves held of the level's,
    rounds cleared with no leak;
  - **towers**, per type: how many were built, total damage, kills, share of all damage as a bar. Towers sold during
    the level count. The **MVP**: the one tower that dealt the most damage, where it stands, its tier, damage and
    kills. A sold tower cannot be the MVP; a Beacon, dealing none, never is;
  - **bosses**: each boss met, how long it took to kill or that it got through, and the score its kill earned;
  - **damage mix**: the share of physical, magic and true damage;
  - **records**: the biggest single hit (its amount and the tower). The biggest area hit (the most one blast dealt
    across the enemies it caught, and how many) too, if planning finds a blast can be counted as one event; if not,
    it goes to `TODO.md` and the sheet ships without it;
  - buttons: Replay or Retry wave N (Z), **Restart level** (new: wave 1, without going through the menu; a key of its
    own) and Back to menu (M).
- The figures are those of the deciding tick, and of the play as it ended: a retried wave rolls the statistics back
  with the checkpoint (sold towers and boss kill times too), so it counts once, from its last try.
- **Esc** lifts the sheet and the veil: the board is fully visible and its towers selectable, to read their figures.
  Esc again, or a small "Results" button left at the top of the board, brings the sheet back.

### Headless

- The end stays immediate: the engine reports the outcome on the deciding tick and headless callers stop there. The
  epilogue, its skip and the sheet exist only in the live game. A test may run ticks past the end to prove that
  nothing in the epilogue counts.

### Out of scope

- Statistics per tower per ability or node (a feature idea in `TODO.md`).
- The money flow over the level (earned, spent, refunded): not counted today, not asked for.
- A chart over the waves; time played; any order of levels or a "Next level" button.
- Any change to how a fall, a standstill or the light looks.

## Interconnections

- **Board clarity** (`docs/features/shipped/FEATURE-board-clarity.md`) darkens the floor to about OKLCH 0.19 and sets the flat
  style. The veil and the card are flat (no gradients, no texture: `docs/UI.md`, "The flat style"); the veil's
  strength is judged on the floor that request leaves, and must still let the board read.
- **Tier IV** (`docs/features/shipped/FEATURE-tier-four.md`) adds nodes and enemy tallies; the sheet counts per
  tower type, so it needs nothing from it. A boss added later is covered by the rule, not by a case of its own.
- **Type bosses and ADR 0045, 0047, 0049**: a standstill that begins in a lost game's epilogue holds the loop as in
  play.

## Constraints and open risks

- The engine is headless and owns the rules: "nothing counts after the outcome" is a rule of the engine, not a mute in
  the UI. Everything that pays, scores, costs a life or gives XP has to respect it, including what a future mechanic
  adds.
- Ticks after the outcome break today's "`doTick` does nothing once the level is over", which several callers and
  the dev panel's commands lean on (`GameEngine` refuses placing and the round commands once over).
- A dev-panel save or load during the epilogue: what state it keeps is for planning to decide.
- A boss's kill time and a sold tower's totals have to survive the checkpoint, and so the save, to roll back with it.
- The sheet's statistics are a figure the player reads after the game; they decide nothing in it, but they must match
  the towers' own figures, which the tower panel shows.
- Esc cancels placing in play; once the level is over no placing is possible, so it is free there. Restart level
  needs a key that no other control uses.
- The veil and the sheet are a panel over the board; what moves on the board under them still goes through the frame
  pipeline. Painting stays within the performance budget while the board moves under the veil.

## Decisions made

- **Ticks keep running after the outcome** (an epilogue that can change no result), rather than freezing the
  simulation and giving each look a wall-clock fallback: one rule fixes every fall, including bosses not yet built.
- **A win waits until the deciding death has read**, not a fixed time for every win.
- **A loss pauses itself**, with the normal pause; unpaused, enemies walk on and towers fall silent.
- **Enemies act in full in a lost game's epilogue**, chosen as the cleaner of the two: one gate on what counts and
  one on the towers, rather than a gate on every kind of ability as well. Its consequence, a kill after the loss, is
  accepted.
- **A win's wait can be skipped with Space only**, as a standstill is; a click keeps selecting.
- **The sheet comes over a dimmed board, centred** rather than as today's plate at the top, which hides the top lane.
- **One full sheet** of statistics rather than a compact card with a Statistics button.
- **The statistics:** headline figures, towers and MVP, bosses, damage mix, records; not the money flow.
- **The MVP is the tower with the most damage**, not the most XP.
- **Sold towers count** in the sheet.
- **A won ending runs at 1x** with the speed buttons dim; a lost one runs at any speed.
- **Restart level** joins the card's buttons; no "Next level".
- **A standstill that ends the game plays first**, and one Space skips it and the epilogue.
- **Headless play ends at once.**
- **Esc hides and brings back the sheet.**
- **Retries roll the statistics back** with the checkpoint.
- **Restart level is X**, and works only once the level is over (2026-12-19).
- **Once the level is over, Z, X and M act at once**, with no question, while a won ending still plays too (2026-12-19).
- **The MVP's place is a small map**: the board's outline, the level's lanes and a dot in the tower's colour (2026-12-19).

## What was built otherwise than asked

- **The biggest area hit ships**: a blast adds up its own hits and reports them once. What a blast sets off counts as
  its own.
- **A Boss list longer than its room** shows the first two and how many more there were; no built-in level fills it.
- **The card has one size.** In a window made smaller than 660 × 420 of board room its edges are cut; the keys still work.
