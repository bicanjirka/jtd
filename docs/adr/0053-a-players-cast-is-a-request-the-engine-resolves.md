# 0053. A player's cast is a request of board points, and the engine alone resolves it

- Status: Accepted
- Date: 2026-12-21

## Context
The player casts a tower's spell from the window: a key or a tile, then a point or a line on the board. The EDT knows
the cursor; only the game loop may read enemies and the towers' fight state (the threading rules). A cast must land
on what the board holds when it lands, and a frame shows beforehand whether it would.

## Decision
- **A cast crosses as a request of points** (`td.spell.CastRequest`): the spell's source, how often the player passed
  to the next ready tower, and the aim as board coordinates (`AimInput`). It names no enemy and no tower.
- **The engine resolves it in the tick** (`PlayerSpells.castDue`): which ready tower casts, which enemy a point takes,
  and whether the cast is valid, then the tower's `SpellCaster` casts. A cast with nothing valid to land on spends
  nothing and is counted refused.
- **The frame's preview runs the same check** (`PlayerSpells.sight`, at frame build), so what the board shows as
  valid is what a cast lands.
- **A request lands only on a tick with enemies out**, a wave's or ones no wave sent (the dev panel's). One met on a
  clear board between rounds, after the outcome or across a load is dropped, not kept.

## Consequences
- A cast aimed one frame ago may be refused when the board has moved since; it spends nothing.
- A paused game casts nothing: the request waits for the next tick.
- The towers keep their own targeting for a cast as `SpellCaster.ownAim`, which the house caster uses when no player
  casts (the balance tools, the harness, a playtest rule).

## Rejected
- *The EDT picks the enemy and sends it*: a live enemy read on the EDT, and stale by the tick it lands on.
- *The UI decides whether a cast is valid*: two truths about one cast, which drift apart.
- *Casts as commands `applyRequests` runs*: those run while the game is paused, and a spell would land on a frozen
  board.
