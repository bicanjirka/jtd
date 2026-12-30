# 0064. A fast game slows for its big moments

- Status: Accepted
- Date: 2026-12-30
- Amends: [0045](0045-a-bosss-turn-holds-the-loop.md), [0049](0049-an-event-of-a-fight-may-hold-the-loop.md)

## Context
A standstill lasts as long at every speed (0045), but what plays on the ticks beside it does not. At super fast (16.7
times) a phase that breaks out in play passed in 0.07 s, a boss's fall in play in under 0.3 s and the turn of a place between two acts,
6.6 s long, in 0.4 s. Sounds play in real time, so the signals held back for a fall came on top of it.

0049 says that the Keeper's regular turn of time no longer holds the game. Since 2026-12-13 it does again, for as long as
the turn takes to be seen.

## Decision
- **The loop runs no faster than normal speed while such a moment shows**: a boss breaking out into a phase it does not
  stand still for, a boss's fall it does not stand still for, a place turning over while the next round waits.
- **The presentation says when one shows** (`ShowLengths.SlowMoments`, `SlowBossMoments`; for how long a fall is heard, `FallWait`), and `LoopDriver` slows the
  loop. The speed the player chose is never touched: it stays shown, and it is what runs on.
- **The player may run on at once**, by any speed control or by sending the next round. That passes over what shows now; the
  next moment slows the game again.
- **Once the level is over nothing slows**: a won one plays its ending at normal speed anyway, a lost one at the player's.
- **Casts, hits and broken shields slow nothing.** They come all through a fight.
- **The Keeper's regular turn of time holds the game still, briefly**, each time (`TIME_REWOUND`).

## Consequences
- The simulation runs the same ticks, so no rule or number moves.
- Lengths told in ticks of such a moment are lengths on the wall clock too: `FallWait` counts on it, and lets the signals go
  sooner where the player runs on.
- A new moment that must not be missed joins `SlowMoments`; one that comes often does not.

## Rejected
- *Setting the speed itself, as a won level's ending does*: the player's choice would be lost or put back over a newer one.
- *A standstill for each*: it would stop players at normal speed too, and make the last phase's no greater than the rest.
- *Drawing them on the wall clock*: the frame build would keep state for each, and the boss walks and is hit on the ticks.
- *A wall clock for `FallWait`*: the sound scene keeps nothing from pulse to pulse, and it would run on while paused.
