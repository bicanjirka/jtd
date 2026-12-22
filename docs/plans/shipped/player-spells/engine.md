# Player spells: engine design

Exact names. Where a name of today's code is given from reading, confirm it when the phase starts.

## Packages and the layer map

| Package | Layer | Holds | May import |
|---|---|---|---|
| `td.tower.spell` (new) | values under `td.tower` | `SpellCaster`, `SpellOffer`, `AimShape`, `SpellAim`, `AimPreview`, `AimMark` | itself, `td.tower.ability`, `td.enemy`, `td.path`, `td.term`, `td.util`; nothing else of `td` |
| `td.spell` (new) | actors and the world | `PlayerSpells`, `SpellSource`, `LevelSpell`, `LevelSpellSet`, `CastRequest`, `AimInput`, `SpellAiming`, `AimSight`, `SpellBar`, `AutoCaster`, `TetherSpell`, `BreachSpell` | itself, `td.tower` and `td.tower.spell`, `td.tower.ability`, `td.enemy`, `td.effect`, `td.path`, `td.board`, `td.cell`, `td.wave`, `td.term`, `td.stat`, `td.util`; **not** `td.world`, no tower kind |

- Both get their block in `checkstyle-imports.xml`, shaped as the neighbouring blocks (`targeting` is the model for
  "takes registries, never the world"), and their row in `docs/DESIGN.md` §2, in phase 2's commit.
- `td.spell` gets a `CLAUDE.md`: casts only from `castDue`; validity and preview are one function; nothing here is read
  from the EDT but the two published snapshots.
- `td.world.GameWorld` holds one `PlayerSpells`, as it holds `TowerRoster`. `td.level` imports only
  `td.spell.LevelSpell` and `td.spell.LevelSpellSet`.
- `td.save` gets `SpellsSave(int stock, List<String> slots)`: plain words, no import of `td.spell`.

## Types

### `td.tower.spell`

```java
public enum AimShape { GLOBAL, CIRCLE, LINE_FROM_CASTER, LINE_FREE, ENEMY, UNIT, PATH_CELL }

/** What a tower offers the player now. */
public record SpellOffer(Term spell, AimShape shape, boolean ready, int readySince) { }

/** An aim the engine resolved: where, from where for a line, and whom for a unit. */
public record SpellAim(Vec2 at, Optional<Vec2> from, Optional<EnemyMob> enemy) { }

public record AimPreview(boolean valid, List<AimMark> marks) { }

public sealed interface AimMark {
    record Ring(Vec2 at, float radiusCells, Role role) implements AimMark { }
    record Lane(Vec2 from, Vec2 to, float widthCells) implements AimMark { }
    record Unit(EnemyMob enemy) implements AimMark { }
    record Cell(int cellX, int cellY) implements AimMark { }
    record Stretch(int pathIndex, double from, double to) implements AimMark { }
    enum Role { REACH, SNAP, LANDING, CALLED }
}

public interface SpellCaster {
    SpellOffer offer(int gameTime);
    AimPreview preview(SpellAim aim);
    /** Casts if the aim is valid; answers whether it did. Spends its bar only when it did. */
    boolean cast(SpellAim aim, int gameTime);
    /** Where its own targeting would cast now: the balance pipeline's caster only. */
    Optional<SpellAim> ownAim();
}
```

- `UNIT` is an enemy or a tower and is used only by the Tether; a tower's spell uses `ENEMY`.
- `TowerKind.spellCaster()` answers `Optional<SpellCaster>`, empty by default. `Tower` shows it through a new part
  interface `SpellHolder`. `ComposedTower` wraps the kind's answer: while the tower is frozen or blacked out, `ready` is
  false and `cast` refuses.
- `ready` is: the bar is full, the tower is not frozen or dark, and the spell is not at work. "At work" per spell is in
  the table under "The hand-over".

### `td.tower.ability` (existing, changed)

- `Ability` gains `byPlayer`, set by a `castByPlayer()` copy on the mechanic's ability.
- A bar of such an ability takes no unit past its cost. `AbilityBars.earn` is the one place that fills it and stays so.
- `AbilityBars` stamps `readySince`: the tick `earn` made the bar ready, or the wave's first tick for a bar that starts
  full (Full Bars, the Aerie's kept bar).
- `AbilityBars.castReady` skips abilities the player casts. `AbilityBars.spend(ability)` is new and is called only by a
  `SpellCaster.cast` that cast.

### `td.spell`

```java
public sealed interface SpellSource {
    record OfLevel(LevelSpell spell) implements SpellSource { }
    record OfTower(TowerFactory.Type type) implements SpellSource { }
    /** '1' basic, '2' advanced, '3' + the type's place in the toolbar. */
    char key();
    /** The word a save names it by: "level.tether", "SNIPER". */
    String word();
}

public enum LevelSpell { TETHER, BREACH }          // each: its term, its shape, BASIC or ADVANCED
public record LevelSpellSet(Optional<LevelSpell> basic, Optional<LevelSpell> advanced, int advancedAfterWave) { }

public sealed interface AimInput {
    record None() implements AimInput { }
    record AtPoint(Vec2 at) implements AimInput { }
    record Drawn(Vec2 from, Vec2 to) implements AimInput { }
    record AtSelection(Selected what) implements AimInput { }   // ENEMY or TOWER, whichever was selected last
}

public record CastRequest(SpellSource source, int skip, AimInput aim) { }
public record SpellAiming(SpellSource source, int skip, AimInput aim) { }   // an aim in progress; none() while idle

/** What a frame draws of an aim. */
public record AimSight(boolean valid, Optional<Point> casterCell, List<AimMark> marks, Optional<String> label) { }

/** The bar as the EDT shows it. */
public record SpellBar(List<Slot> slots) {
    public record Slot(SpellSource source, Term spell, AimShape shape, State state, int ready,
                       boolean castsOnSelection, int refusals) { }
    public enum State { READY, CHARGING, LOCKED, EMPTY }
}
```

`PlayerSpells` (game loop, but for `request` and the two published values):

| Method | Called by | Does |
|---|---|---|
| `request(CastRequest)` | EDT | adds to a `ConcurrentLinkedQueue` |
| `castDue(int gameTime, boolean roundRuns)` | `GameEngine.doTick` | drains the queue; refuses and drops everything unless the round runs and the ledger is open; else resolves and casts each; then runs `AutoCaster` if the rule is on |
| `sight(SpellAiming)` | frame build | the same resolving and checking as a cast, without casting |
| `publishBar(CellHighlight selection)` | render pulse, game loop | builds the bar; replaces the published one only if it differs |
| `bar()` | EDT | the published `SpellBar`, one `volatile` |
| `levelLoaded(LevelSpellSet)`, `waveStarted(int wave, int gameTime)`, `waveWon()`, `clear()` | `GameEngine` | slots of the level's spells; the Breach's once-a-wave; the Tether's stock; fight state gone |
| `save()`, `restore(SpellsSave)` | `GameEngine.save`, `restore` | D5; `restore` also empties the queue |

## Where a cast runs in the tick

`GameEngine.doTick` keeps its order: enemies, projectiles, zones, playtest hooks, towers. `castDue` is the first step
of the towers' part: every tower has begun its tick (its frozen flag and its clock are this tick's), then `castDue`,
then every tower's turn. So a spell cast in tick *n* is acted on by its tower in tick *n*.

- While paused or while a boss's turn holds the loop no tick runs, so the queue waits. Frames are still built, so the
  aim is still drawn.
- `GameEngine` gains about ten lines: the call, the wave hooks, two lines each in `save` and `restore`. It stays under
  600 lines.
- `restartWave`, `restore` and `unloadCurrentLevel` empty the queue. The EDT side cancels its aim on the same events
  (`ui.md`).

## Resolving a request

1. **Slot:** the source must have a slot in state `READY`; else refuse.
2. **Caster** (a tower source): the ready towers of the type, ordered: the selected tower first if it is one of them,
   then by `readySince`, then by build order. The caster is the one at `skip` modulo the list's length. The selected
   tower is read from the published `CellHighlight`, as the frame build reads it.
3. **Aim:** `AtPoint` becomes a `SpellAim` by the shape:
   - `ENEMY`, `UNIT`: the enemy nearest the point by `EnemySelection`'s picking rule (the same radii a click uses);
     for `UNIT`, else the tower on the point's cell.
   - `PATH_CELL`: the path cell nearest the point, within one cell; else no aim.
   - `CIRCLE`, `LINE_FROM_CASTER`: the point. `LINE_FREE` takes `Drawn`.
   - `AtSelection`: the enemy `EnemySelection` holds, or the selected tower.
4. **Check and cast:** `caster.cast(aim)`. Refused: the slot's `refusals` goes up by one, nothing else changes.

`sight` runs steps 1 to 3 and `caster.preview(aim)`; step 1 failing gives an invalid sight with no marks.

## Saves and `z`

- `GameSave` gains `spells` (`SpellsSave`), with a `withSpells` copy. `GameSaveText` writes one line:
  `spells <stock> <slot word>...`, and reads it; `FORMAT` goes from 23 to 24 in phase 2. The stock is 0 until phase 6.
- `GameEngine.checkpoint` is the save taken as a wave is sent, so `z` puts back the slots and the stock of that moment.
  Ready charges come back as every wave start gives them.
- Phases 8, 9 and 10 each add a node, so each raises `FORMAT` (`td/tower/CLAUDE.md`).
- A slot appears when its source first has something to offer: the level's spells as the level loads, a tower type as
  its first tower owns its spell node. It never leaves; with no tower left it is `EMPTY`.

## The hand-over of the existing spells

Each kind keeps its code that *does* the spell. What changes is who starts it and what picks the target.

| Spell | Today's picker, kept as `ownAim()` | The player's cast | At work (not ready) while |
|---|---|---|---|
| Long Shot | `SniperSights.healthiestInSight()` | `ENEMY`: an enemy the sights see (alive, not hidden), anywhere. Starts the 2 s aim; what breaks it and keeps the charge is unchanged | the rifle aims |
| Storm Cloud | the centre of the thickest crowd in reach (`BurstClouds.form`) | `CIRCLE`: the visible enemy nearest the point within `V-STORM-SNAP` is followed; with none the cloud stands at the point | a cloud stands |
| Effigy | `BurstEffigies.bind`'s pick | `ENEMY`: visible, carries no Effigy (Q12) | never |
| Soul Hunt | `LooseCaptives.biggestCrowd()` | `ENEMY`: visible; the head starts on it | the captive is loose |
| The Dragon's flight | bearing to the biggest crowd | `LINE_FROM_CASTER`: the heading is from the tower toward the point; the preview's lane is the whole flight, edge to edge | the captive is loose |
| Whiteout | the biggest crowd | `CIRCLE` at the point | the captive is loose |
| Eagles (phase 5) | `ExitWatch.nearestItsExit` | `ENEMY`: never a Boss, not carried, and within `V-EAGLE-NEAR` of its exit along its lane; the preview has a `Stretch` per lane | birds are out |
| Ice Shockwave (phase 5) | cast when an enemy is in reach | `GLOBAL` | the ring grows |

- In each kind's `act`, the call that cast a ready spell stays for the spells the tower still casts itself (Snap Shot,
  the Burst's Tier I to III spells) and no longer sees the player's. Each kind gets a small class implementing
  `SpellCaster` beside its spell code (`SniperSpellCaster`, `BurstSpellCaster`, `ScorcherSpellCaster`,
  `AerieSpellCaster`), so the tower class gains one accessor and no fan-out.
- `ownAim()` answers empty where the tower would not have cast today (a Burst with no enemy in reach), so the house
  caster casts when and where the tower did.
- A bar that Unchained replaces when the captive changes behaves as today.
- **`BurstTower`'s Checkstyle debt is paid in phase 2** (`TODO.md`, "Four files still owe a Checkstyle rule"): what the
  UI and the save read from the kind is read from its parts, its line leaves `checkstyle-debts.xml`. Read
  `docs/plans/shipped/quality/reports/Package_23B.md` first. It is a commit of its own before the hand-over's edits,
  with no change of behaviour. The same holds for `MortarTower` in phase 9.

## The house caster

`AutoCaster.castAll(gameTime)`: for every tower in build order whose offer is ready and whose `ownAim()` is present,
`cast(ownAim)`. Level spells are cast by their own fixed rule (Q7, `values.md`). It runs at the end of `castDue` only
while `PlaytestRules.spellsCastThemselves()`.

- Phase 2 sets the rule's default to on, so play is unchanged. Phase 4 sets it to off and turns it on in `LevelPlay`,
  `BenchLane` and every other place a balance tool builds an engine (search for `setUpgradeGatesIgnored`), and in
  `PerformanceHarness`. Tests that need a tower to cast set the rule or send a request.
- The dev panel gets a checkbox "Spells cast themselves" in phase 2.

## Level spells

`LevelDefinition.withSpells(LevelSpellSet)`; `LoadedLevel.spells()` carries it. Only `RiftLevel` sets one:
Tether basic, Breach advanced, after wave 8.

**`TetherSpell`** (phase 6). Shape `UNIT`. Stock: 1 as the level loads, +1 in `waveWon`, at most 2; saved.
- On an enemy, hidden ones too, not away: `Effect.dazed` through the usual admission; `Effect.priority` and the new
  `TETHERED` at full length past tenacity and immunity (D8), all for `V-TETHER-HOLD`.
- On a tower: `TowerStatus.timed(TowerTerm.FRENZY, TowerModifiers.attackSpeed(V-FRENZY), V-TETHER-FRENZY)` through
  `Tower.receiveStatus`. A tower that never attacks (`isPassive()`) is invalid (Q13).
- Adding `EffectKind.TETHERED` means a row in every exhaustive table: `MarkerLook`, `MarkerLooks`, the effect's
  pictogram, its sentence, `docs/GAMEPLAY.md`'s status table.

**`BreachSpell`** (phase 7). Shape `CIRCLE`. Locked until `advancedAfterWave` rounds are won; once per wave.
- Taken: every enemy whose centre is inside, that is a valid target or hidden, is not a Boss (`swayedByOthers`), is
  not flying, Airborne or carried, and walks a course. With nobody to take the cast is invalid (Q27).
- Each is sent away for `V-BREACH-AWAY` by a new `MobErrand` factory that takes a `Homecoming`; the homecoming enters
  the mob by the lane as it is now and puts it at distance 0. `DefinedEnemyMob` gains one method (it has 18 lines of
  room).
- Meanwhile, with no new code: it is no valid target, so selectors and "furthest along" skip it; a missile re-checks
  `validTarget()` and does what it does for a target that hid; hits and effects are refused; zones do not reach it; its
  effects and their clocks stand still; the roster still lists it, so the wave is not cleared.
- `BreachSpell` publishes a `BreachMark` (centre, radius, tick, where each taken mob stood and its look) for the
  frame; it forgets it after `MomentMemory.TICKS` past the return.

## The new tower spells

Each is a `*Mechanic` in its kind's package, in the kind's `MechanicCatalogue`, one Tier IV node outside any cluster and
behind nothing: `beacon.lightfall`, `mortar.air_strike`, `obelisk.menhir`. Follow "Adding a node" in
`td/tower/CLAUDE.md`.

### Lightfall (`td.tower.beacon`)

- **Charge:** `TowerHits` counts landed hits (`Delivery.HIT`, not periodic); `DamageReadout` shows the count. The
  Beacon keeps, per Lit tower, the count it last saw, and earns the difference (Q26).
- **Cast:** `CIRCLE` at a point. A `ThrownLight` (centre, the Beacon's radius, until tick) joins the Beacon's fight
  state; it ends with the wave.
- **While it stands**, the Beacon's turn does for the thrown circle what it does for its own (Q16): `lights(other)` is
  true for a tower in either circle; enemies in either are revealed, exposed and marked by Prism; Daylight adds its
  second circle. Move the body of `act` that works on "a centre and the enemies inside" into one method called for
  each circle.
- Lit changes as it lands and as it ends, so the towers' stats are settled then: `TowerRoster` gets a public
  `lightChanged()` beside `recalculateAfterTierOf`.
- **As it lands** (Q15): each tower it lights has its lingering jam and blinding cut to the share the light lets
  through.
- At work while a thrown light stands.

### Air Strike (`td.tower.mortar`)

- **Charge:** `MortarImpact.land` knows whether the shell hurt anyone; a shell that did earns `V-AIR-HIT`. A strike's
  shells and shells a strike's Flare called earn nothing (the chain stops here; test it).
- **The strike's shells** are drawn by `MagazineSpec.draw` from the Mortar's spec with the wave's random, front
  first, into a list of its own; `MortarMagazine` is not touched. Plain: 3. Rich Mix: one of each kind owned, in the
  order Flare, Payload, Normal, Heavy. Fusion: one Nuke.
- **Cast:** `LINE_FREE`. Shell *i* lands at `from + i * V-AIR-GAP` along the heading. Fusion: the Nuke lands at
  `from`. A line shorter than half a cell takes its heading from the Mortar toward `from`.
- **The flight** is a new class `AirStrike` run from the Mortar's `settle` (it goes on while the Mortar is frozen):
  the plane enters at the board's edge behind `from`, flies the heading at `V-AIR-SPEED`, and releases each shell so
  that it lands on its point; a shell is a `CannonballProjectile` from the plane's place, landing through
  `MortarImpact.land` as a strike's shell.
- **Fire for Effect:** a strike's Flare that lands is answered by `callFire` as any Flare is, past the Mortar's range.
  The preview marks that Flare's landing with `Role.CALLED`.
- The preview shows a `Ring` with `Role.LANDING` per shell at its blast radius; the kinds are not known before the
  draw, except under Rich Mix and Fusion.
- At work while a plane flies. `MortarTower`'s debt is paid in this phase, as `BurstTower`'s in phase 2.

### Menhir (`td.tower.obelisk` and `td.enemy`)

`td.enemy.LaneBlocks` (world collaborator, game loop) and `LaneBlock` (a stone as the enemies see it):

- `LaneBlocks.isEmpty()`, `stand(LaneBlock)`, `fall(LaneBlock)`, `allowed(DefinedEnemyMob mob, double step)`.
- A `LaneBlock` has a centre, a radius (`V-MENHIR-RADIUS`), an arrival count and its waiting mobs.
- For a course it keeps where that course enters and leaves its circle (`ArcLengthPath` gets a query for that, beside
  `passesWithin`), found once per course and stone.
- `allowed`: a mob that flies, is carried or is Airborne is allowed its whole step. Else, for the next entry ahead of it
  on its course: it may walk to `entry - back`, where `back` is its place in the crowd. A mob inside a circle is
  allowed its whole step.
- **The crowd's spread:** as a mob first comes within `V-MENHIR-SPREAD` of the entry it is given `back`: the
  spread's length times the fraction of (arrival count × the golden ratio). It is seeded by nothing but the order of
  arrival, so a replay is the same. The mob's formation offset across the lane is kept.
- `MobTick.runLive`: `speed` becomes `blocks.isEmpty() ? speed : blocks.allowed(mob, speed)` before
  `motion().advance`. `PathMotion` is not edited: `course()` and `distance()` are enough.

`td.tower.obelisk.Menhir` (the stone as its Obelisk runs it), from the Obelisk's `settle`:

- **Charge:** `StoneSky.look` already reads every enemy's Toll tally once a tick; it also keeps how much each rose.
  The Obelisk earns the rise of the enemies in its field, `V-MENHIR-TOLLS` a unit (Q25). The rise of a mob waiting at
  its own stone earns nothing. `look` now also runs for a stone that owns the Menhir without a rune.
- **Cast:** `PATH_CELL`. Invalid: a cell that holds a stone, or one within `V-MENHIR-SPREAD` of a lane's start along
  that lane (Q2). Two stones on one lane are fine.
- **As it falls:** every mob inside its circle that walks and is swayed by others is shoved back along its own course
  to just outside the entry and Dazed `V-MENHIR-DAZE` through the Obelisk's `TowerHits`. A Boss is not moved and walks
  out.
- **Each tick:** every waiting mob has its Toll held as the Obelisk's field holds it; the Obelisk's rune strikes the
  waiting mobs as it strikes those in its field (a third list beside `inside` and `under` in `strikeRunes`). No field
  damage and no drag. Wear rises by each waiting mob's rate (`V-MENHIR-WEAR`).
- **It ends** at `V-MENHIR-SECONDS` or when wear reaches its strength: every enemy within `V-MENHIR-SPREAD` takes
  `Effect.toll(V-MENHIR-BURST)`, which raises the tally past full Toll too. Then `LaneBlocks.fall`.
- **Its Obelisk sold** (Q5): the stone falls at once, with no burst. **Wave end:** every stone is gone.
- **A lane turned over** (Q4): a stone stops whoever walks into it, from either side. Nothing special is coded.
- The Obelisk publishes `List<MenhirMark>` (place, wear's share, the tick it fell, the tick it ended, its rune) for the
  frame.
- At work never: a second charge may put a second stone down.
