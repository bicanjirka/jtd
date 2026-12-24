# 0056. The aim's lock closes on the wall clock, kept by the frame build

- Status: Accepted
- Date: 2026-12-24
- Amends: [0027](0027-the-presentation-times-its-moments.md)

## Context
A spell on a unit takes the nearest one near the pointer, so what it takes changes while the hand moves less than a body's
width. A lock that only jumps from one body to the next is easily missed; one that closes on the new body is not. Under
ADR 0027 its start would be a tick stamp its owner keeps, but nobody owns it: the engine resolves an aim anew each frame and
keeps none of it, and the player aims while the game is paused, when no tick runs.

## Decision
- **The change is kept by the frame build.** `AimLockClock`, owned by `HeldAim` on the game loop, remembers the one unit the
  last frame's aim took and since when, on `animationSeconds`. Another unit, or none, starts it over.
- **It is only shown.** The engine resolves a cast from the aim's point as before (ADR 0053): a click while the lock still closes
  lands.

## Consequences
- The lock closes alike at any speed and in a pause.
- An aim on several units at once has no lock that closes: each is marked as held.

## Rejected
- *A stamp in the engine*: the aim is the hand's, and an engine that remembers it would have to be told when it ends.
- *Easing on the EDT*: the painter would keep state, and skip frames of it.
