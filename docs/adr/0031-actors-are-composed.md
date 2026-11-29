# 0031. Actors are composed: a base class is not how code is shared

- Status: Accepted (towers composed 2026-11-29; the two small bases still stand)
- Date: 2026-11-28

## Context
The codebase has two models for an actor with variants.

- **Enemies are composed.** One concrete class, `DefinedEnemyMob`, holds its parts (`PathMotion`,
  `MobMoments`, `MobHealth`, `ActiveEffects`) and delegates to them; what varies arrives as a
  definition. `docs/DESIGN.md` §6 names it as the pattern: "Don't put a base class back in to
  share code."
- **Towers inherit.** Seven leaves extend `AbstractTower`, which the same section named as the
  allowed case: "a base class that does what every leaf needs".

Measured on 2026-11-28, the base class is where the tower module's coupling lives:

- `AbstractTower` has 1,583 lines, 158 methods and 81 `protected` members, 13 of them fields. That
  set is the interface between the base and its leaves, and nothing narrows it: every leaf can
  reach all of it.
- A leaf overrides between 9 and 26 of its methods. The order in which the base calls them is
  the contract, and it is written in `td/tower/CLAUDE.md` because the code cannot show it.
- The base knows 74 other types, and every leaf inherits that dependence.
- Every shared helper a review extracts lands in the base, because it is the only place all leaves
  can reach. So the class grows by design.

Median class length in the repository is 35 lines and the 95th percentile is 362. The code that
works well here is small values, small strategies composed into an owner, and pure functions over
them. The base class is the one large structure that follows a different idea.

## Decision
- Code is shared by a part the owner holds and delegates to, never by a base class. Checkstyle
  rejects a new `abstract class` and a `protected` field.
- A tower becomes a composition, as an enemy is: the shared jobs are parts (stat publication,
  the hit path, statuses and shot charges, abilities, upgrades, accounting, the sheet's content),
  each with its own state and a small interface. What a tower kind brings is a behaviour object
  that is handed the parts it uses and implements the small interfaces the parts call back.
- The steps and their order are `docs/quality/tower.md`. Each step stands alone: a part
  extracted from the base is useful while the base still exists.
- The same holds for the two small bases: `AbstractProjectile` (two leaves) and
  `AbstractCornerSmoothing` (two leaves, whose variation is one function).

## Consequences
- A new tower names the parts it uses, so its dependencies are visible in its constructor and
  its fan-out is its own.
- A part is tested on its own with values; a tower's behaviour is tested with real parts or a
  narrow fake of one, not a 177-line `FakeTower`.
- `Tower` stops being one 54-method interface the base implements: each part answers the few
  methods its consumers use.
- The per-tick path gains a delegation per call. `td.PerformanceHarness` decides whether any
  one of them is bent back (`docs/DESIGN.md` §13); the tick runs at 0.69 ms of a 1 ms budget.
- `docs/DESIGN.md` §6 no longer offers inheritance for a closed set of variants. A closed set is
  a sealed type or a set of strategies.

## Rejected
- *Keeping the base and only shrinking it.* It removes lines, not the 81-member interface or
  the override contract; the next shared helper lands there again.
- *Data-defined towers.* Rejected in 0015 and still: a mechanic with its own maths stays a class.
  Composition changes how those classes are joined, not what they are.
- *Converting in one step.* Seven leaves and 576 tests at once cannot be reviewed. The parts
  come out one at a time while the base still stands.
