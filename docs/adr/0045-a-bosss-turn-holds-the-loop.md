# 0045. A boss's turn holds the loop on the wall clock

- Status: Accepted; amended by 0047, 0049, [0064](0064-a-fast-game-slows-for-its-big-moments.md), [0052](0052-after-the-outcome-the-game-plays-on-and-the-ledger-is-closed.md)
- Date: 2026-12-11
- Amends: [0019](0019-edt-commands-are-requests.md), [0027](0027-the-presentation-times-its-moments.md)

## Context
The game stands still as a boss enters its last phase, and as some fights end, so that everyone sees it happen. Nothing
may fire or walk meanwhile, so there is no tick to time it by; and it is a moment for the player, as long at every speed.

## Decision
- **The domain reports the turn.** A mob whose still phase begins, or whose fight ends still, begins the world's
  `PhaseTurn` and names the occasion. It decides neither how long that is nor when it is over.
- **The loop stands still for it.** `LoopDriver` holds `GameLoop` after a tick that began a turn; `Standstill` takes the
  turn on at each render pulse, on `animationSeconds`, and the loop goes on when it is through. The end of a level is
  told only then. A load or a restart ends it.
- **The presentation gives the lengths** (`TurnLengths`, in `MomentLength` steps). Whatever is drawn of the turn is
  drawn by its share, never by seconds of its own.
- **Skipping it is a request the next render pulse takes**, not a tick, since none runs.

## Consequences
- A simulation with no loop (a test, the balance tools) never stands still: its ticks run on.
- `PhaseTurn` keeps the share in the domain: what a mob shows of its phase (`MobPhase.shown`, its mood, its marks) turns
  on it. Moving that to `td.ui` would hand the turn to every painter that asks a mob for its phase, for no gain.

## Rejected
- *A pause counted in ticks*: it would run faster on fast-forward, and every actor would have to sit it out.
- *An overlay of the UI alone*: the towers would fire and the boss walk under it.
- *The lengths in `td.enemy`*: retiming a look would edit the rules, and the painters retyped them.
