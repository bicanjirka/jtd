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

## Observation

- An unobserved mob must cost nothing. A change a trace should show is handed to its `MobObserver` as values the mob
  already holds; the observer builds the `MobEvent` and names the cause only once `isOn()`.

## Adding a `BodyArchetype`

1. Add the constant.
2. Add its cases in `BodyArchetype.radiusAt` and `EnemyFrameBuilder.lookFor`; the compiler forces these.
3. Add its `EnemyLook` and that look's row in `EnemyLooks`: colour, shape, any detail. A look without a row fails
   `mvn verify` by name. Its being is a design in its family's file in `td.ui.enemy` (that package's `CLAUDE.md`);
   until it has one, it is drawn from the row's shape and its death fade draws that shape's outline.
4. Add its id to `docs/WAVE-SCRIPTS.md`'s "Enemy ids" table and its row to `docs/CONTENT.md`'s enemy table.
