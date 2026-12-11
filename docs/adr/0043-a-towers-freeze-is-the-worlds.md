# 0043. A tower's freeze is the world's, apart from jam and from statuses

- Status: Accepted
- Date: 2026-12-10

## Context
A boss freezes towers: for some seconds each neither turns nor acts. Three things already reach a tower: a jam or a
blinding, which its place on the board gives it every tick and which a Beacon's light weakens; a `TowerStatus`, which
changes its stats or primes its next shot and ends with the wave; and what other towers give it. The freeze is none of
them: the light must not weaken it, no stat stops a Beacon or a turret's turn, and a tower built inside a blizzard
must freeze too. A saved game never holds one.

## Decision
- **The world holds the freezes** (`TowerFreezes` in `td.stat`): an enemy lays one on towers by their origin or on a
  circle of the board, with the tick it ends, and knows no tower. It runs out by itself and outlives who laid it. A wave
  starts with none, and so does a level.
- **A tower asks as its turn begins**, where it reads its jam (`ComposedTower.beginTick`). While frozen its kind gets
  `settle` and then `standFrozen` in place of `act`, and it gives other towers nothing. Its statuses still run out, its jam is still read,
  and what it has in flight still lands.
- **A blackout is a freeze of the towers that light others** (`Blackouts`, which `TowerFreezes` holds): it lasts until
  who laid it lets go of them, a share at a time, or is gone: it keeps them dark anew each tick. A tower that lights others asks for it each tick, which is also how
  those that stand are counted.

The freezes are in `td.stat`, though they are no stat, because it is the lowest package that both `td.enemy`, which lays
them, and `td.tower`, which asks, may import (ADR 0030).

## Consequences
- What next disables towers lays a freeze; it adds no way of its own to stop one.
- A kind lands what flies on its own turn in `settle`, which comes frozen or not, and ends what runs, as a stream, in
  `standFrozen`.

## Rejected
- *A jam that stops the tower*: a Beacon's light would weaken it, and an attack rate of nothing stops neither a turret's
  turn nor a Beacon's light.
- *A status granted to each tower*: an enemy would have to reach the towers, one built in the blizzard would miss it,
  and a wave's end would cut it short.
- *A zone on the board*: it ends and fades with its wave and goes by place, so it cannot hold one tower among others.
