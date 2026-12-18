# Feature Request: Lethal damage

**Status:** implemented (Dec 18 2026).

## Summary

A hit that is meant to kill outright shows as an absurd figure today: about ten million points, on a Sniper execution
and on a dev kill alike. Such a hit should read as what it is, **LETHAL**, and the engine should stop standing in for
"kill it" with an arbitrary large number.

## Current state (what exists today)

- Two places kill by dealing a fixed huge amount:
  - The Sniper's Executioner: a crit on an enemy under the execute line deals `EXECUTION_DAMAGE` (a billion units,
    ten million points) past armor and plating, as periodic damage, in `SniperFlights`.
  - The dev panel's **Kill all** (`Alt+K`) and the inspected enemy's **Kill**: `Integer.MAX_VALUE / 2` units of
    physical damage through the normal hit, in `DevControls`. The halving is only there so that a multiplier later
    in the hit cannot overflow.
- No other mechanic uses such a sentinel.
- A hit's health loss is already capped at what was left (`HitLanding.land`), so bounty, XP, a tower's credited
  damage and what feeds on it are right. What the hit fired past that is kept as overkill.
- Where the figure leaks:
  - Damage numbers show a hit's worth, its health taken plus overkill (`docs/GAMEPLAY.md`, Damage numbers). The
    execution is periodic, so it goes into the enemy's damage-over-time counter and shows when the counter leaves.
  - An Observe trace prints the raw hit and `KILLED overkill=…`, and the enemy's end totals sum the overkill.
- A shield takes its share of the huge hit first (periodic damage pierces as a drain), and the tower is credited
  with the shield it broke as well as the health it took.
- An enemy with a health floor stops at the floor even under the huge hit.

## What this feature adds

- One kind of hit that kills whatever is left: the Sniper's execution and both dev kills use it.
- A lethal hit that kills shows the word **LETHAL** rising from the enemy, in place of a number, and it never joins a
  damage-over-time counter.
- An Observe trace names a lethal hit as lethal, and its kill shows no overkill.
- Out of scope: new mechanics that kill outright, and any change to who can be executed or when.

## Constraints and open risks

- Balance must not move: a lethal hit is credited exactly as today's huge hit is (the shield it breaks plus the
  health it takes), so XP, credited damage and anything fed by credited damage stay the same.
- A health floor still holds. A lethal hit stopped by a floor is no kill, and then shows as an ordinary number of
  what it took: the word must never stand over an enemy still alive.
- The engine is headless; the word is the damage numbers' business, not the engine's.
- Damage is held in hundredths of a point; nothing about a lethal hit may depend on a magic amount.

## Decisions made

- The word is **LETHAL** for every source (the Sniper and the dev controls alike).
- A shield on a lethally hit enemy behaves as today: the hit breaks it, and the tower is credited with it.

## Open questions

None.
