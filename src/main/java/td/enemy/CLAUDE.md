# `td.enemy`

## Model

- Everything about an enemy comes from its `EnemyDefinition`, never from a Java override: a new enemy is a
  definition, not a mob class. Built-in content is one `XxxEnemy` class holding everything it needs (its ladder, its
  spawnlings, its eggs) with a `registerIn(EnemyCatalog)` that `EnemyCatalog.builtIn()` calls; one-level content goes
  in `LevelDefinition.customEnemies()` / `customRankedEnemies()`. Write values straight into the factory calls; a
  private helper method (`MenderEnemy.heal`) takes the place of a constant that several steps share.
- A number every enemy has is a **base stat**, authored with its named method (`withArmor`, `withPlating`, ...) or all
  at once with `withStats`, never followed by a named method for one of them; never a trait. A **trait** is passive
  identity an enemy has or hasn't (an immunity, regeneration, a stat that follows its state or adapts to the level);
  an **ability** is a trigger and an action, at a moment; an **effect** is a timed status a tower or an ability puts on.

## Traits and abilities

- A trait acts only through its `Trait` methods; event-shaped behaviour is an ability, never a new hook on the hit or
  speed path. Spawn-time variation is a new `TraitTemplate`, never a new `EnemyDefinition` component.
- Name a trait or ability (`TraitId.named(...)`) only when a later step replaces it; a list whose entries are all
  anonymous is authored with `withTraits`/`withAbilities`, or on top of a step before with
  `withMoreTraits`/`withMoreAbilities`, never by wrapping each in `anonymous(...)`.
- A new immunity or effect scaling is a rule in `EffectAdmission`, never a check in the mob.
- An ability that leaves ground behind it is a `LeaveZoneAction` (`td.zone` does the rest); never a new mob or a
  hand-rolled tick.
- A mob that leaves the board and comes back, as between the pieces of its course (`Way`) or taken by the opening floor
  (`FloorErrands`) or dragged by a wall (`WallErrands`), is *away* (`MobErrand`): alive in the roster, no valid target, untouched
  and unticked. It is never taken out of the roster and put back, which reads as a cleared wave.
- A stone on the lanes stops walking only: `MobTick` asks `LaneBlocks` how far a mob may walk, never `PathMotion`, and
  waiting is no effect, so a mob's casts, traits and timers go on. A shove, throw, carry or flight ignores stones.

## Adding a mechanic, a trigger or an action

Each rung is for what the one before cannot say.

- **A moment of the fight something answers** is a `Moment` whoever sees it records, and a factory of `MomentTrigger`
  (`MomentCameTrigger` where it comes once and must not be lost to a hold).
  A trigger that waits on more than a moment is a record of its own and what the compiler then asks for; what it is
  (its `Occasion`, whether it fires while held) it answers itself.
- **A rule that remembers how the fight goes** is an `EnemyMechanic` the definition lists (`withMechanics`) and the
  `MobMechanic` it begins for each mob. It does its own work as it `follow`s its mob, and says on the sheet what it does.
  Where it casts, so that it can be silenced, held or broken, it is a `CastMechanic` that an ability sets off with a
  `MechanicAction`. No other type learns of it: whoever needs its state asks for it by type
  (`mechanics().find`, from the board `appearance().mechanic`).
- **An action** that needs no memory, and that any enemy might do, is an `AbilityAction`: the compiler names the places.
- What holds only in some phases is a `PhaseSpan` on the `Ability`, or a `PhasedTrait` round the trait; never a
  phase inside the trigger, the action or the trait.

## Adding a type's boss

1. Its rung: `thenBoss` on its type's ladder, changing the Champion. What the boss drops of it goes by name
   (`withoutAbility`, `withoutTrait`), so a part a boss drops is named on the Champion.
2. Its fight: `withPhases`, a `BoardMood` for each phase; `withGroundOpened` only for a boss that belongs to one level.
   A phase is not an ability: nothing that holds the boss holds a phase back.
3. What a phase starts: an ability on a `PhaseBeganTrigger`, which fires though its boss is held and answers the phase
   reached, not health now. `waitingOutHolds()` puts it off until the boss is free.
4. A shield or heal it gives itself is a share of its health (`ofHealth`, `ofHealthUntilBroken`), never points, so a
   change of its health carries over.
5. A trait that works only in some state reads it from `TraitContext` and names what it reads in `reads()`, or sees
   none of it; `worksIn` says when it is dormant.
6. Its drawing: `td.ui.enemy`'s `CLAUDE.md`. Its row in `docs/CONTENT.md`. A type boss's health is its health at
   power 100, from `BossBench`; a level boss's is the owner's, from play (`docs/BALANCE.md`).

## Adding a level's boss

The steps above, then:

1. Each body is `RankedEnemy.unique(definition, score)`, registered in the level after every enemy it calls, so each
   id it names is registered; what it calls or leaves is unpaid.
2. Each body says what its leak costs: one the level is lost by stays under the Boss's rules, any other body takes
   `withLeakCost`.
3. The mood its fall leaves the board in, if not the level's own: `withMoodLeft`; how
   long the mood it fell in holds before that: `withMoodHeld`.
4. The level's sign from round one: a `GroundSign` on its ground (`withSign`).
5. Its drawing as a level's own: `FinaleArt`, its draw extending `FinaleBossDraw` (`td.ui.enemy`'s `CLAUDE.md`).

## Observation

- An unobserved mob must cost nothing. A change a trace should show is handed to its `MobObserver` as values the mob
  already holds; the observer builds the `MobEvent` and names the cause only once `isOn()`.
- The `HitFeed` costs an unwatched landing one branch. It records values the mob already holds, and never a row per
  periodic landing.

## Adding a `BodyArchetype`

1. Add the constant.
2. Add its cases in `BodyArchetype.radiusAt` and `EnemyBodyLooks.lookFor`; the compiler forces these.
3. Add its `EnemyLook` and its being: a design in its family's file in `td.ui.enemy` (that package's `CLAUDE.md`). A
   look without a being fails `mvn verify` by name.
4. Add its id to `docs/WAVE-SCRIPTS.md`'s "Enemy ids" table and its row to `docs/CONTENT.md`'s enemy table.
