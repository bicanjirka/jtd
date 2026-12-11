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
  anonymous is authored with `withTraits`/`withAbilities`, never by wrapping each in `anonymous(...)`.
- A new immunity or effect scaling is a rule in `EffectAdmission`, never a check in the mob.
- An ability that leaves ground behind it is a `LeaveZoneAction` (`td.zone` does the rest); never a new mob or a
  hand-rolled tick.
- A mob that leaves the board and comes back, as between the pieces of its course (`Way`), is *away* (`MobErrand`): alive in the roster, no valid target, untouched
  and unticked. It is never taken out of the roster and put back, which reads as a cleared wave.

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
