# 0040. Damage numbers are kept by the frame build, on the wall clock, from a feed the world holds

- Status: Accepted
- Date: 2026-12-07
- Amends: [0027](0027-the-presentation-times-its-moments.md)

## Context
Floating damage numbers (`docs/features/shipped/FEATURE-floating-damage-numbers.md`) show each hit's worth over the enemy it
hit, and a counter that sums an enemy's damage over time. Two of their parts have no owner under ADR 0027, where the
frame build remembers nothing and a moment is a tick stamp its owner keeps: a number that outlives its enemy, and a
counter's running total. The request decided they live in screen time, which breaks the rule that every moment runs on
the tick clock (`td/ui/CLAUDE.md`, "Two clocks").

Only the mob's hit landing knows both the hit's result and the mob. Periodic damage lands every tick per source per
enemy (about 1,900 landings a second on the budget's board), the balance tools play thousands of rounds headlessly
with nobody looking, and the tick budget is 1 ms.

## Decision
- **A feed the world holds.** `td.enemy.HitFeed`, game-loop confined, held by `GameWorld` (`world.hitFeed()`) like
  `DamageTally`. Every landing reports to it. Unwatched, the default for every test, balance play and tool, a landing
  returns at its first branch. Watched, a hit is kept as one immutable `LandedHit` (the mob, its `HitResult`, whether
  it killed) in a bounded list, and periodic damage is summed per mob and type, never a row per landing. Its one
  consumer drains it once a frame. The level's unload clears it and moves its generation on.
- **A store in the frame build.** `td.ui.number.DamageNumbers`, owned by `BoardRenderer` on the game loop, keeps the
  numbers in the air and the counters, aged by `animationSeconds`. A hit's number is born at its enemy's place and from
  then on is independent of it; a counter holds its mob and follows it until it leaves. The density rule acts only when
  a number is born. The clock never runs backwards: a frame built for an earlier moment ages nothing.
- **The mode and the tuning cross as two bare volatiles**, set from the EDT. Off clears the store and stops watching
  the feed.

## Consequences
- The second recorded deviation from ADR 0027 after the Nuke's light (ADR 0036): the frame build keeps two things
  from frame to frame, `BoardLightClock` and `DamageNumbers`, and nothing else joins them without an ADR.
- The recorded exception to the two-clocks rule: damage numbers live in screen time at every speed. Paused, no hit
  lands; the numbers in the air finish and the counters leave after their gap.
- The feed holds mob references until drained or cleared; it is bounded (`HitFeed.MOST_HITS`). It has one consumer: a
  second renderer on the same world must leave its numbers Off, and a new `BoardRenderer` starts Off.
- A number is born where its enemy stands at the frame, not at the tick: at super fast up to a frame later, still over
  the enemy.

## Rejected
- *Keeping the numbers in the engine*: the engine would own presentation, and wall-clock state in the tick.
- *Numbers on the tick clock*: the request turned it down (Q6); at fast the feature would be off.
- *A store on the EDT*: frames are built on the game loop; the EDT only paints.
- *Tick stamps on the mob*: they die with the mob, and a counter's total is not a stamp.
- *A row per periodic landing*: about 1,900 allocations a second for one counter each.
- *Totals kept in the mob and diffed by the UI*: every mob pays two fields and the UI scans all mobs every frame.
- *A `GameHost` method or a `MobObserver`*: the engine needs nothing from the UI here, and an observer is per mob and
  builds text.
