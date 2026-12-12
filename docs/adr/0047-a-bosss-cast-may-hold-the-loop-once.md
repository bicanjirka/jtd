# 0047. A boss's cast may hold the loop, once a fight

- Status: Superseded by 0049
- Date: 2026-12-11
- Amends: [0045](0045-a-bosss-turn-holds-the-loop.md)

## Context
0045 lets the game stand still as a boss's phase begins or its fight ends. The Keeper's Rewind is a cast, not a phase:
it turns the whole board back in one tick, and the player has to see what was undone. It comes about every ten
seconds, so standing still for each would stop a fight five or six times.

## Decision
- **A cast may begin the world's `PhaseTurn`**, under an occasion of its own (`TIME_TURNED`), as a phase does. The
  loop, `Standstill` and `TurnLengths` treat it as they treat any occasion.
- **Only the first of a fight does.** The body remembers that it has (`MobPhase.turnedTime`); every later cast happens
  in motion and its look plays in game time, short, with the same strokes.
- A broken cast begins nothing: no action ran.

## Consequences
- Whatever is drawn of the first cast is drawn by the turn's share (0045); the later ones by ticks since the cast.
- A simulation with no loop still never stands still.

## Rejected
- *Standing still for every cast*: five or six standstills a fight; the owner chose the first only.
- *A standstill type of its own for casts*: it would be a second hold of the loop beside `PhaseTurn`, with its own
  skip and its own end at a load.
