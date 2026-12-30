# 0049. An event of a fight may hold the loop

- Status: Accepted; amended by [0064](0064-a-fast-game-slows-for-its-big-moments.md) (the regular turn of time holds the game again)
- Date: 2026-12-12
- Supersedes: [0047](0047-a-bosss-cast-may-hold-the-loop-once.md)
- Amends: [0045](0045-a-bosss-turn-holds-the-loop.md)

## Context
0047 let one cast hold the loop, the first of its fight. The finales now stand still for things that are neither a
phase nor a cast: a wall broken through, a shell thrown as its boss dies, a long turn of time as a boss comes to its
stand, and another as its glass turns. The regular turn of time, the cast 0047 was for, no longer holds the game at all.

## Decision
- **Whatever a fight does may begin the world's `PhaseTurn`** under an occasion of its own, through
  `MobPhase.holdsStill`, which begins it every time it is called. Whoever calls it, a rule or an action, decides how
  often; which events do is the boss's content.
- **The loop, `Standstill` and `TurnLengths` treat it as any occasion.** Several begun at once last as long as the
  longest.
- **What is drawn of it is drawn by its share**, read through `MobPhase.stillFor` for the tick it began on (0045).
- A broken cast begins nothing: no action ran.

## Consequences
- A boss's content can make a fight stand still too often; each event that does is chosen in its feature request.
- A turn begun during another starts the share again. Two bosses do not fight at once, so this is accepted.
- A simulation with no loop still never stands still.

## Rejected
- *Keeping "once a fight"*: two of the new events come more than once (each wall broken), and two are distinct
  moments of one fight.
- *A standstill type of its own for events*: a second hold of the loop beside `PhaseTurn`, with its own skip and its
  own end at a load (as 0047 rejected).
