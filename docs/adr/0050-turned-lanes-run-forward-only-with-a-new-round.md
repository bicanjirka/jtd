# 0050. Turned lanes run forward only with a new round

- Status: Accepted
- Date: 2026-12-12
- Amends: [0048](0048-a-lane-turned-over-is-a-fights-and-never-saved.md)

## Context
0048 runs the lanes forward again three ways: as the boss that turned them falls, as the next wave is sent, and as a
game is loaded. The boss that turns them now leaves its fight's end on a board still running backwards: what it called
and what was on the board when it fell walks on the way it turned.

## Decision
- **The lanes run forward again two ways:** as the next wave is sent, and as a game is loaded. A boss's fall leaves
  them as they are.
- Everything else in 0048 stands: one publish, never saved, a turn never outlives its round.

## Consequences
- No rule of a fight sets the lanes forward: only the next wave sent (`GameEngine`) and a load (`GameRestorer`) do.
- The end of a round, cleared by kills or by hand, still finds them turned; nothing reads that but the next wave sent.

## Rejected
- *Righting the lanes as the boss falls*, 0048's first way: the simpler-looking tidy end, but it turns back about
  everything left on the board at the moment of the kill, against the fight as decided.
