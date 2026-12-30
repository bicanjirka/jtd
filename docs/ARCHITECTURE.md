# jTD architecture overview

This describes the system as it is now: its main parts, how a tick and a frame flow, and what
crosses between threads. Why each structure was chosen, and what was rejected, is in the decision
records in [`docs/adr/`](adr/README.md). How to choose a design is in [`DESIGN.md`](DESIGN.md).
The rules are in the root and package `CLAUDE.md` files. If this file contradicts them, the rule
wins and this file is stale: fix it in the same commit.

This file is not loaded automatically. Keep it to the current shape, with no history and no
counts that drift.

## 1. The two sides

```mermaid
flowchart LR
    subgraph swing[Swing side]
        frame[TowerDefense<br/>JFrame, wiring, implements GameHost]
        ui[td.ui panels]
    end
    subgraph headless[Headless engine]
        engine[GameEngine<br/>state and input semantics]
        world[GameWorld<br/>hands out collaborators]
        domain[domain packages]
    end
    frame -->|input in board-relative pixels, requests| engine
    ui -.->|polls outcome, wave progress, snapshots| engine
    engine --> world --> domain
    domain -->|GameHost| frame
```

- `GameEngine` owns game state and input semantics, and runs headless in tests and in the balance
  tools. `TowerDefense` is the one class on both sides: wiring, never rules.
- `GameHost` is the engine's only channel to the UI. `GameHost.noOp()` serves displays that don't
  exist (previews, tests, harnesses).
- Records: [0002](adr/0002-headless-engine.md).

## 2. A tick

`GameLoop` runs on the `game-loop` thread with two cadences: ticks (none while paused, several between two
frames when fast) and frames (a steady rate, so the board redraws while paused). Falling behind runs
one tick and resyncs. A boss's turn holds the ticks too: `LoopDriver` holds the loop after a tick that began the
world's `PhaseTurn`, `Standstill` carries the turn on the wall clock at each frame, the same at every speed
([0045](adr/0045-a-bosss-turn-holds-the-loop.md)). What plays on the ticks and is too big to miss (a phase that breaks out in play, a
boss's fall in play, a place turning over) slows a fast loop to normal speed instead (`ShowLengths.SlowMoments`, asked after each
tick and frame of a fast game; [0064](adr/0064-a-fast-game-slows-for-its-big-moments.md)).

The end of a level holds them once more. `LoopDriver` tells the EDT that the level is decided and runs no tick until the
EDT has set the speed of what follows: a lost game pauses, a won one runs at normal speed. Then ticks run on. The EDT is
told that the results are due as soon as no boss holds the game still, and in a won level once the last death has read
(`EndingLengths`) and the board is at rest (`RenderFrame.isAtRest`: its light settled, and the scene in which its place turns over told), or the player asks for them. What is told of an end does nothing once another
game is in play.

`GameEngine.doTick` runs in a fixed order: **enemies, projectiles, zones, playtest hooks, towers.** The towers' part
runs in three steps: every tower begins its tick, then the player's casts land (`PlayerSpells.castDue`), then every tower
takes its turn.
- Projectiles move after enemies, so a homing missile aims at this tick's positions. A projectile
  fired during the towers phase first moves on the next tick.
- Zones pulse after the projectiles, so a shell that lands this tick already pulses.
- The playtest hooks (the dev panel's own work) act like a tower that ticks first. A jam they hold
  joins the enemies' disruption before the towers sample it.
- A cast lands after every tower has begun its tick, so it sees each tower frozen or not as its turn will, and the
  casting tower acts on it in that turn.
- At the end of the tick the engine settles the round: a loss before a clear, so a last enemy
  leaking the last life loses. The tick that decides the level reads every figure of its end into one `LevelResult`
  and closes the `EconomyLedger`; a tick after it still moves everything, with the towers standing down, and counts nothing
  ([0052](adr/0052-after-the-outcome-the-game-plays-on-and-the-ledger-is-closed.md)).

Records: [0007](adr/0007-owner-publishes-snapshots.md).

## 3. Threads, and what crosses them

```mermaid
flowchart LR
    subgraph loop[game-loop thread]
        tick[GameEngine.doTick]
        subgraph pulse[RenderPulse.run]
            build[BoardRenderer.buildFrame]
            listen[SoundSceneBuilder]
        end
        driver[LoopDriver]
    end
    subgraph edt[EDT]
        input[clicks: place, sell, upgrade]
        paint[paintBoard]
        panels[side panels]
    end
    subgraph sound[sound thread]
        desk[SoundDesk.next]
        output[RetryingOutput.write]
    end
    subgraph loader[sound-loader thread]
        decode[SampleLoader]
    end
    subgraph watcher[sound-watch thread]
        watch[RetryingOutput.watch]
    end
    scene[(SoundScene<br/>one volatile)]
    bank[(SoundBank<br/>one volatile)]
    levels[(SoundLevels<br/>one volatile)]
    asked[(SoundRequest<br/>one queue)]
    heard[(SoundLog<br/>list, count, watched:<br/>a volatile each)]
    driving[(the line and since when<br/>one volatile)]
    listen --> driver -->|publishes| scene -->|reads| desk
    desk --> output -->|publishes| driving -->|reads| watch
    watch -.->|closes a line that hangs| output
    input -->|mute, volumes, window left and entered| levels -->|reads| desk
    ledger -.->|a refused payment| asked -->|drains| desk
    panels -->|the dev panel plays, reloads| asked
    desk -->|what was heard, blocks too late| heard -->|the dev panel reads| panels
    panels -->|whether its sounds show| heard
    desk -->|names wanted| decode -->|publishes| bank -->|reads| desk
    frame[(RenderFrame<br/>one volatile)]
    stats[(TowerStats<br/>one AtomicReference per tower)]
    cells[(cells)]
    ledger[(EconomyLedger<br/>computes under its lock)]
    tick --> build --> listen
    build --> driver -->|publishes| frame -->|reads| paint
    input -->|recalculates| stats
    tick -->|statuses| stats
    stats -->|reads| tick
    stats -->|reads| panels
    input -->|writes| cells -->|reads| build
    tick -->|kills, leaks| ledger
    input -->|doPay| ledger
    ledger -.->|listeners, outside the lock| panels
```

- The owning thread publishes, and the other reads only what was published. Correlated fields
  cross as one immutable snapshot behind one `volatile`; a tower's stats, which both threads republish, behind one
  `AtomicReference`.
- The EDT owns the cells and recalculates tower stats; the game loop owns everything else and
  builds each frame.
- `EconomyLedger` is written from both threads, computes under its lock, and fires outside it.
- A level's end crosses as one `LevelResult`, built on the deciding tick and never changed (`GameEngine.result()`).
- The engine's round state crosses as one `RoundState`, and the dev panel's round commands are
  requests the tick applies ([0019](adr/0019-edt-commands-are-requests.md)); a rebuild of the level
  stops the loop instead ([0022](adr/0022-rebuilding-the-level-stops-the-loop.md)), and `LevelLifecycle` waits for that on a
  thread of its own, never on the EDT. The hover and
  selection highlight crosses as one `CellHighlight`, which `TowerPlacement` publishes. A player's cast crosses as a
  request of board points the next tick resolves, or refuses while no enemy is out, and the spell bar comes back as one `SpellBar`
  the game loop publishes ([0053](adr/0053-a-players-cast-is-a-request-the-engine-resolves.md)). The spell in hand
  crosses the other way as one `Optional<CastRequest>` behind one `volatile` (`SpellInput.shown()`), which the frame
  build resolves through `PlayerSpells.sight` exactly as a cast would; whether that last aim would land comes back as an
  independent scalar, so a click on a red aim casts nothing, and whether it is blocked as another, which turns the mouse pointer into
  its X. A view setting the frame
  build reads (the cell grid, the damage numbers' mode, the board readouts) is an independent scalar the EDT sets.
- The sound thread reads the newest scene and levels for each block it makes and never hands the game anything. What the player
  sets (the mute, two volumes) and the window left and entered reach it as one `SoundLevels`; a refused payment and what the
  dev panel's Sound section asks for are requests in its queue. That section reads back what was heard, a list published only while the
  row shows, and how many blocks came late (`SoundLog`). The loader's thread only decodes.
- The watch has a thread of its own, since a driver that hangs may hold it for good. It reads what the sound thread asks of the
  driver (to open, to play, to close) as one object together with since when, tells in the log of a call that hangs, and then
  closes the line if one plays (§10).
- Two threads live for a moment only, and nothing in play waits for either. `ground-cut` (`GroundCut`) cuts the first ground of
  a level while the menu is on its way out: it is given the immutable `GroundPainter.Layout` of the first published frame, paints
  with kept pictures of its own, and hands over the finished picture and the place it was cut from, once; `GroundPainter`
  polls for them on the EDT, runs one cut at a time and takes only the one of the layout asked for last. A ground needed at once,
  as when the entrance is ended by a click, is cut in the paint as in play, and so is one whose cut failed, which the thread logs. `level-rehearsal` (`LevelRehearsal`) plays the first
  moments of each level with engines and boards of its own (`HiddenBoard`) while the player looks at the menu, so that the first
  level of a run finds its classes loaded and its code run in; it hands over nothing and ends with the first pick.
- Records: [0007](adr/0007-owner-publishes-snapshots.md).

## 4. The world

`GameWorld` is the composition root. It hands out its collaborators rather than wrapping them,
and its own state is the installed `LoadedLevel` (one `volatile`) and the `RandomSource`. Among the
collaborators it hands out:

| Collaborator | Package | Owns |
|---|---|---|
| `BoardGeometry` | `board` | scale, board size, cell↔pixel conversion (an immutable value) |
| `EconomyLedger` | `economy` | credits, score and lives, and their listeners |
| `EnemyRoster` (an `EnemyRegistry`) | `enemy` | the live enemies, the alive count, walk-end listeners, how the Boss fights ended (`BossLog`) |
| `TowerRoster` | `tower` | the towers, and what those sold did; buying, selling and clearing |
| `PlayerSpells` | `spell` | the player's spell bar, the casts asked for, and which tower casts each |
| `LevelSpells` | `spell` | the spells the act in play gives, the casts there are of them, and what they have on the board |
| `ProjectileRoster` | `projectile` | shells, missiles and arrows in flight |
| `ZoneRoster` | `zone` | ground zones and mines |
| `WaveAnnouncer` | `wave` | where the game is in its waves (`WaveClock`) |
| `DisruptionField` | `stat` | the enemies' disruption, which towers sample |
| `TowerFreezes` | `stat` | where enemies have frozen towers, which towers ask (ADR 0043) |
| `EnemyWatches` | `enemy` | who stands at a lane's end (`ExitWatch`) and who winds up a cast a shot may break and claim (`CastWatch`), each read from the roster once a tick however many towers ask |
| `StoneSky` | `tower.obelisk` | what every Obelisk must agree on: the sun's and the moon's Toll a day, which rune answered a strike, whom Yesterday put back; it ends with the wave |

`GameWorld`, `GameHost` and `LoadedLevel` live in `td.world`; `td.util` holds only thread, tick and
chance primitives and the startup failure. The actor packages and the world depend on each other: one cycle, accepted by
design. Everything under and over it is layered, and `checkstyle-imports.xml` checks the whole map.

Records: [0004](adr/0004-gameworld-hands-out-collaborators.md),
[0030](adr/0030-the-layer-map-is-checked.md). Layers: [`DESIGN.md`](DESIGN.md) §2.

## 5. A frame

```
BoardRenderer.buildFrame(gameTime, interpolationAlpha, animationSeconds)   on game-loop
    -> one frame builder per domain type, through that type's visitor or its sealed switch
    -> RenderFrame (immutable, AWT-free draw records in td.ui.render)
    -> BoardRenderer sorts everything over the ground into one scene: by height, then depth (ADR 0029)
        -> Java2DFrameRenderer.paint(g2, frame)   pixels, on the EDT
        -> AsciiBoardRenderer                     text, for DEBUG logging
```

The UI is one package per subject, each importing only those above it in this table (`checkstyle-imports.xml`):

| Package | Holds |
|---|---|
| `td.ui.render` | the frame's records and their order |
| `td.ui.paint` | what every painter shares: role colours, tones and type, light, kept pictures, pictograms |
| `td.ui.being` | the beings' painter: a being's masses, how they are painted, and the pictures kept of them |
| `td.ui.place` | the place a finished level lies in, from above: its stages, its still relief, its life between waves, what stands on it |
| `td.ui.enemy` | an enemy's frame builder, looks, sprites and painters |
| `td.ui.tower` | a tower's builders, works, sprites and art; its projectiles, effects and zones |
| `td.ui.number` | which hits earn a damage number, the numbers in the air, their painter |
| `td.ui.control` | the controls panels are made of |
| `td.ui.sheet` | an info sheet's text, layout and pane; tooltips and the question popup |
| `td.ui.upgrade` | the upgrade tree: plan, layout, painter and panel |
| `td.ui.board` | `BoardRenderer`, `Java2DFrameRenderer`, the ground, cells and path marks |
| `td.ui.menu` | what lies behind the level select: each level's place, and the game's name |
| `td.ui.hud` | the screen, its panels, the board's component, the readouts, the dev panel |

A builder and the painter of what it describes sit in one package and meet only in `td.ui.render` records.

| Builder | Describes | Dispatch |
|---|---|---|
| `CellFrameBuilder` | the placement or selection highlight, the cross over a cell that refuses a tower | one `CellHighlight` and its cell |
| `ZoneFrameBuilder` | ground zones as one patch per kind, under everything that stands | — |
| `EnemyFrameBuilder` | bodies, death fades, overlays | `EnemyMobVisitor` |
| `TowerSpriteFrameBuilder` | tower look, tier, pose, head heading, upgrade arrow, life (wake, drained, glint, change); towers sinking away | `TowerVisitor` |
| `TowerEffectFrameBuilder` | beams, blasts, pulses, auras, cones, each through its kind's `*EffectFrameBuilder`; the gauge at a tower's foot (`TowerGaugeFrameBuilder`) | `TowerVisitor` |
| `ProjectileFrameBuilder` | shells, missiles and arrows in flight, an arrow also stuck where it struck | a `switch` over the sealed `Projectile` |
| `LaneFrameBuilder` | the lanes: their markers, the signals running along them, their walls, the level's sign, what bosses left at them, the ends an Alarm lights, and what stands on the level's place | geometry, and the enemies on them |
| `PathMarkerFrameBuilder` | the path trail and moving chevrons, run back while a boss winds time up; none of a lane's own where it runs on the ground of a lane before it, the same way (`SharedGround`) | geometry, and each enemy's `MobCasting` |
| `HeldAim` | the spell in hand: its marks on the ground, the units it would take, the tower that would cast, how far its lock has closed | one `AimSight`, and the one clock of ADR 0056 |
| `LevelSpellFrameBuilder` | what the level's own spells show: Morale's marks, the Breach's opening, and by `HiveSpellFrameBuilder` the hive's amber, honey, bowmen and splash | the marks `LevelSpells` keeps |

- All art is vector, keyed by a role, each role a table of rows: `EnemyLook` for enemy bodies (a being per look,
  `EnemyBeings`, and `EnemyLooks` for what every look shares),
  `TowerLook` for towers (`TowerLooks`, `TowerMarks` for its symbol in the panels, and `TowerWorks`, which names the one family that draws each
  look), `MarkerLook` for marks on and round them
  (`MarkerLooks`), `ZoneLook` for zones and fields (`ZoneLooks`, and `ZoneDetails` beside their painter), `EffectLook` for
  what towers send and do (`EffectLooks`), and `Palette` for interface tones.
- **A tower is a work.** `TowerWorks` names one family per look, checked when it loads; the family's `WorkDesign`
  builds the `Work` of each `WorkPose` (tier, stance, the cues it has bought), and `WorkSprites` paints it in layers of
  kept pictures: shadow, body with its footing, the head turned to its aim, cue marks, lamps. A moment moves a picture
  rather than making one. `TowerAnchors` places what moves round a tower (muzzle, top), and `TowerLives` derives
  its life in the frame build: awake by the wave clock, drained, lit.
- **Kept pictures.** What is drawn alike again and again is drawn once into an image and placed whole: beings and the
  effects' motifs per pose, tone and light (`BeingStamps`), shared small pictures and symbols (`Stamps`), still ground
  patches (`KeptPatches`), what stands still while a boss's turn or a pause holds the game (`StillPictures`), and the floor with the settled towers' shadows and the Obelisks' fields laid on it
  (`GroundPainter`, `GroundCoverLayer`): a settled tower's shadow travels as one of the frame's `shadows`, a field as
  one of its `zones`, and the ground is laid anew only where one came, went or changed, or whole when the ground changes; a tower landing or rising casts its shadow live,
  with its ground draw. The moods a fight puts the ground in lately are a picture each (`GroundMoods`); one that comes is
  laid over a few paints, outside the allowance, while the ground shows the one before. A finished level's place (`PlaceStage`, one a count of rounds past) lies in the same picture; its next stage is
  laid the same way (`ComingGround`) and spreads over the one before, and its life is painted live over the ground and on what stands, between waves only. A maze's walls and the marks of the level's sign lie in the same picture: the frame's `plan`
  holds the walls' plan, worked out from the lanes, what the sign (`GroundSign`, the level's ground declares it) lays
  after the rounds sent, and the cracks in the walls that may still fall, whose light is painted live. A picture is keyed by what it
  shows, never by how strongly it shows: a fade is the composite's. What a painter keeps is its own: `Java2DFrameRenderer` owns one `KeptPictures`,
  which the art reaches only inside the paint it opens, on the one thread that paints with it (ADR 0038); every first
  drawing in a paint of the board takes from its one allowance.
- **Light.** Each level has its own light (`SceneLight`); one of the few values the frame build keeps from frame to
  frame is `BoardLightClock`, a Nuke's brightening on the wall clock, at most one beginning a second.
- **Thump.** A Menhir's strike throws the whole board a few pixels: `RenderFrame.thump`, worked out from the ticks since it
  landed and kept nowhere, moves everything the painter paints by whole device pixels. The panels round the board and the
  pointer's cells stay where they are.
- **Headroom.** Over the board's top edge the view keeps a strip one cell tall (`Headroom`), at negative board pixels, where the
  furthest rows' bodies show their tops; the simulation knows nothing of it. The ground and all that lies on it is clipped to
  the board. What belongs to an enemy still beyond the edge travels as an `EdgeDraw`, which fades in or out over the strip.
- **What stands on a place** is scenery in the scene (ADR 0062): a `SceneryDraw` for each `SceneryPiece` of the stage,
  sorted by its row with the towers and enemies, and painted by the level's `Place`, piece by piece. A piece that covers a
  road is a back and a front, and `Underpasses` gives an enemy on that road the row between the two while it stands on
  the covered ground; a boss, and a body in the air, the row before the front. That row is a `BodyRow`, through which all that
  is laid on a body or wraps it is placed, by the enemies' builders and the towers'. A stage's `Scenery` is built once, with the
  lane sketch (`PlaceStages.standing`), and every frame of the stage takes the same draws: a level on which nothing stands
  takes the one empty `Scenery`. A piece beyond the top edge is skyline, behind everything, and pieces of the top rows
  rise into the strip.
- **Dark.** Another is `BoardDarkClock`, the dark a boss's fight sweeps over the ground, on the wall clock (ADR 0042).
- **Damage numbers.** A third is `DamageNumbers`: the numbers in the air and the counters of damage over time, on
  the wall clock, fed by the world's `HitFeed` while their mode is not Off. A number is a draw of its own at the top
  height, `NUMBER`, over everything else on the board (ADR 0040).
- **Order and families.** `DrawHeight.of` places every board draw in the paint order (height by height, far edge to near, the larger of two
  enemies on one row over the smaller)
  and `PaintFamily.of` charges it to one family, both exhaustive over the sealed draws; the performance harness times
  the paint by family against each family's share.
- Positions interpolate between the last two ticks. Cosmetics and damage numbers run on the wall clock.
- A timed visual starts in the domain, which records the tick something happened (an enemy's `moments()`:
  `ticksSince`, `effectLostWithin`), answered as an `OptionalInt` that is empty when it never happened; the frame
  builder turns it into a 0..1 progress. A tower keeps a moment it made for `MomentMemory.TICKS`.
- `LoopDriver` publishes each frame through one `volatile`, and `TowerDefense.paintBoard` paints only what was
  published. `AsciiBoardRenderer` is a real second backend, which keeps the seam honest.
- The live info sheet of the selected enemy or tower is built with the frame and travels in it.
- Records: [0003](adr/0003-frames-are-described-then-painted.md),
  [0018](adr/0018-board-looks-are-role-tables.md) (looks as tables per role), [0027](adr/0027-the-presentation-times-its-moments.md),
  [0029](adr/0029-the-board-paints-by-height-then-depth.md),
  [0062](adr/0062-what-stands-on-a-place-is-scenery-in-the-scene.md) (what stands on a place, and who is under it),
  [0033](adr/0033-beings-are-painted-by-one-hand.md) (one package paints every being, in one of two hands, from kept pictures),
  [0040](adr/0040-damage-numbers-are-kept-by-the-frame-build.md),
  [0038](adr/0038-kept-pictures-belong-to-their-painter.md) (kept pictures are the painter's).

## 6. Levels and paths

- **Levels.** The game boots into level select (a `CardLayout`: menu card, game card). Levels come
  from a `LevelCatalog`; the built-in one holds one holder class per level. `GameEngine.loadLevel`
  tears down the previous level first, in a fixed order, so any entry point can call it.
- **Paths.** A level authors paths in cells. `td.path`'s `PathBuilder` turns them into pixel `Path`s through
  the level's `PathSmoothing`. `ArcLengthPath` answers "where is distance *d*" for movement and
  markers alike, and buildable cells come from the final geometry (`PathCoverage`).
- **Lanes that change.** A `Lane` is a path and the walls that may come down along it. `LaneBreaks` brings one down in
  play: the world republishes the level with the lane as it now runs, for the frame and the next arrivals, and each
  enemy yet to come to the wall is handed the new course. A lane may also be turned over to run backwards (`LaneTurns`):
  every lane at once in one publish, each enemy but a boss turned about on a course of its own; a wave sent and a game
  restored run forward again. One enemy may fly a straight cut of its lane (`Lane.cut`), on a course of
  its own, Airborne, and land back on its lane's course where the cut ends (`PathMotion.flyTo`).
- **Acts.** A level's lanes belong to acts (`ActDefinition`): the act in play in a round is the last that has begun, and
  a lane of it may open with a later round. `LoadedLevel.paths()` is the lanes enemies walk now, `roads()` every lane of
  every act, which all close their cells, and `lanesAt(round)` those of another round. `GameEngine.stand` is the one
  place the round is set, and it republishes the lanes with it (`GameWorld.changeRound`); within an act they stay as a
  fight left them. Lanes of an act that end on one corner share the longest one's measure, so their enemies rank by
  the way left to the exit.
- **Rounds.** A round has one wave for each lane open in it (`LoadedLevel.wavesAt`), and sending it spawns them all.
- **The rounds' files.** A level's starting credits and rounds are a text file (`LevelWaveFiles`), and the file is the truth.
  `WaveSession` reads it as a level starts or restarts and hands the level to the engine; a faulty one leaves the menu, or
  the game in play, as it was. With Dev on (the `dev` key of `PlayerSettings`) it is read again each time the loop
  is stopped, and an edit goes this way, all on the EDT:

  ```
  WaveSession.applyRound       LevelBuilder.faultOf: a fault changes nothing and leaves the edit open
    -> LevelEdit.write         the file, if it still says what the edit began from
    -> LevelLifecycle          stops the loop; while a round is out, only once it is over or put back
    -> GameEngine.changeRounds the rounds as the file says then
  ```

  Whatever leaves an edit behind (going back, sending, the menu, closing the window) settles it first.
  The panel (`PanelWaves`) only shows the session's `WaveSheet`, one immutable value that is the same object while nothing changed,
  and says what the player asks; `ColumnWiring` joins the two. `RoundCheck` tells it on every key what the scripts typed come to.
- **What is kept of the rounds,** with Dev on only. `LiveRoundMeter` measures the round out on the game loop. `RoundWatch`
  sees at the render pulse that a round was sent or is over, and `RoundNotebook` keeps the state it was sent with and what
  was measured, in `saves/rounds/<level>/`. Each line names by a hash the starting credits and the rounds its game was
  really played with (`RoundBasis`), so an edit makes figures stale with nothing to mark and undoing it makes them fresh
  again. `RoundWatch` carries the hash of the game in play from round to round; a kept state brings its own back with it,
  and a jump begins anew from the rounds as written. `WaveSheetComposer` makes one `WaveSheet` of all this for the panel, and while a
  round is out adds how it goes: the meter's figures as of the last frame, and each tower type's damage as the towers'
  totals less those in the round's checkpoint (`RoundDamage`).
- **Jumping ahead** (`WaveSession.jumpTo`) takes the way of going back: the loop stops, the break is kept, and the round,
  the cash, the towers' XP and Morale's stock are set before the next tick.
- Records: [0005](adr/0005-level-load-tears-down-first.md),
  [0006](adr/0006-paths-are-pixel-geometry.md),
  [0044](adr/0044-a-lane-changes-by-handing-out-courses.md),
  [0048](adr/0048-a-lane-turned-over-is-a-fights-and-never-saved.md),
  [0059](adr/0059-a-levels-waves-are-a-text-file.md),
  [0061](adr/0061-a-level-is-played-in-acts-and-its-lanes-follow-the-round.md).

## 7. Stats, effects and hits

One stat formula (`td.stat`) serves both sides:
- A tower's `TowerStats` folds its base, its owned nodes, its statuses, its standing hit bonuses, what auras emit
  to it, and disruption.
- An enemy's `StatSheet` folds its rank's base stats, its traits and its effects, each through its
  `EffectRule`.
- `HitResolution` is the one hit formula.
- Every hit that lands is reported to the world's `HitFeed`, which keeps it only while the board watches it for its
  damage numbers; unwatched, a landing costs one branch.

A boss's fight is part of its `EnemyDefinition` (`Fight`): its score, its phases, the way it walks and its mechanics. A
mechanic is a rule that remembers how the fight goes: the definition lists it, each mob begins its own state of it
(`MobMechanics`, shared and empty for a mob that has none), and the frame build asks for that state by its type.
`MobTick` is the order in which a mob's parts run.

Upgrade effects are data (procs, hit bonuses, statuses, targeting, capabilities). A mechanic with
its own maths is a named class. Rules between effect kinds are rows of `EffectInteractions`. Every tier's free node,
Tier 0's signature too, is a node of the tree, granted by XP.

A count that several towers must agree on lives on the enemy, never in a tower: each enemy keeps its `Tallies`, one
count per effect kind, which only rise (the stacks of Toll that reached it, the pulses of frost toward a Freeze), read
and raised through `TallyKeeper`; whoever acts on a count acts on the multiples it passes.

What a tower casts itself has a bar and what the player casts through it a cooldown (`td.tower.ability`). What the tower
earns goes into every bar at once through `AbilityBars.earn`, and a bar is spent only through `castReady`. A cooldown is
run by the tower each tick (`SpellCooldowns`), shortened by the kind's work, and started over by the tower's
`SpellCaster` for a cast that took (an aimed one as it fires); starting it over also remembers the cast for
the presentation. Both are
fight state: they live with the mechanic that brought them, replaced as a wave starts.

Records: [0015](adr/0015-stats-drive-buffs-towers-stay-code.md),
[0008](adr/0008-values-that-combine-have-an-algebra.md),
[0028](adr/0028-a-free-tier-brings-mechanics.md) (a free tier's node).

## 8. Tooling around the engine

```mermaid
flowchart LR
    enemies[EnemyPowerReport<br/>probe rig, no tower] --> bench[TowerBench<br/>every build]
    bench --> towers[TowerReport<br/>prices, verdicts]
    bench --> waves[WavePowerReport<br/>every round]
    waves --> check[PlayCheck]
    check --> players
    subgraph players[players]
        search[SearchingPlayer<br/>tries before it buys]
        script[ScriptedPlayer<br/>plays back an action log]
    end
    players -->|actions by round and offset| play[LevelPlay<br/>real credits, unlimited lives]
    play --> engine[GameEngine<br/>GameHost.noOp]
    engine -.->|public state, after every tick| rec[RunRecorder]
```

- **Balance.** `td.balance` measures enemies, bosses, towers and waves headless, each stage reading what the one before
  stored, and plays a level with players that try before they buy (`docs/BALANCE.md`). In the tower stage
  `NodePricer` prices the bench's rows and `TowerJudge` gives their verdicts; neither prints or reads a file.
- **Harnesses.** `td.PerformanceHarness` times ticks, frame builds, paints and the side panels' pulse on a late-game board against the budget in root `CLAUDE.md` and against a stored run of the code before (`HarnessVerdict`, `HarnessBase`), after timing a fixed CPU loop against the fastest this PC has seen (`td.MachineSpeedProbe`), so a slow machine gets no verdict.
  On `--shares` it paints each sampled frame once more at 2x, through a `PaintClock` that `Java2DFrameRenderer`
  tells what it paints, and reports each `PaintFamily`'s time; on `--draws` it does so
  by the kind of draw (`DrawKindReport`). The game paints with `PaintClock.none()`.
- **The dev panel.** `td.dev` holds the playtesting cheats: `DevControls` behind `PanelDev` queues every one for
  the game-loop thread. Each toggle and field that says how the game stands reads it from there on every render pulse
  (`LiveControls`), never from its own last click. The settings' Developer tools switch decides whether any of it is there: with it off
  `KeyInterpreter` answers no developer's key and the left bar has no icon for its panels.
- **Saves.** `td.save` writes a game between waves as text, complete enough to replay the next
  wave tick for tick. The engine keeps one as each wave is sent, the checkpoint a restart puts
  back, and the balance tools start plays from saves.
- **Previews.** The `jtd-run` skill's `PreviewBoard` and `PreviewEnemy` render a board or an enemy
  to PNG, headless; `PreviewBoard` also films a stage of its own, and `LookFilm` one look over its progress. The
  `jtd-sound` skill's `SoundPreview` renders scenes or a real play to a file through the game's own desk, or runs them
  through its sound thread, unheard.
- Logs: one file per run under `logs/`. Tests log quietly.
- Records: [0039](adr/0039-balance-is-measured-in-stages-on-one-scale.md),
  [0021](adr/0021-a-wave-starts-from-its-save.md),
  [0023](adr/0023-saves-load-only-in-their-own-format.md),
  [0009](adr/0009-logging-and-one-fatal-boundary.md).

## 9. Rules and documents

- Checkable rules are Checkstyle, the layer map among them; `checkstyle-debts.xml` lists the files that
  still owe one. `CLAUDE.md` files hold constraints only. Design principles are in `DESIGN.md`, and
  decisions in `docs/adr/`.
- Records: [0012](adr/0012-rules-in-checkstyle-and-lean-docs.md),
  [0013](adr/0013-style-stated-in-repo.md),
  [0014](adr/0014-narrow-factories-and-shared-fixtures.md),
  [0020](adr/0020-design-docs-family.md),
  [0057](adr/0057-a-count-rule-asks-for-an-answer.md).

## 10. A sound

```
RenderPulse.run                                      on game-loop, right after the frame build
    -> SoundSceneBuilder, one reader per subject     what can be heard now, and the situation
    -> SoundScene (immutable), published by LoopDriver
SoundThread, a block at a time                       on sound
    -> SoundDesk.next(scene, levels, block)          follows the scenes, starts and ends voices, sums them
    -> RetryingOutput                                paces the thread
        -> LineOutput                                the machine's audio line, while there is one
        -> NullOutput                                the same pace, unheard
```

- `td.sound.scene` holds the values, `td.sound.listen` reads them from the world, `td.sound.mix` decides what is heard and knows
  no thread, file or device, and `td.sound.play` is the machine. Nothing in the engine or the domain knows of sound.
- While the menu shows, `GameSound` hands on a scene of its own in place of the level's: `MenuSoundings` makes it of the places' `LivingGround`s, on the EDT, which owns
  what the menu shows, from the place that moves there. From the choice of a level on, that scene names the level's ground.
- A level's music is keyed by the ground it lies on, and the menu, on none, is a place like the others; a boss's by whose fight it
  is (`FightTheme`), wherever that is fought. A place whose set has a way
  out (`MusicSet.withWayOut`) keeps the music until that is over, though the scenes are of the next place already: `MusicPlayer`
  loads the next music meanwhile. A fight's set may lead over in the same way as the fight grows harder (`MusicSet.withTurns`).
- What sounds once starts as it appears in a scene or as its number rises; what loops sounds while it is listed, and so does what is held, though it plays only once. So sound that is
  muted, or has no device, runs on underneath and never bursts when it comes back.
- `GameSound` is what `TowerDefense` holds of it: it puts the machine's parts together, starts the sound thread before the rest of the window is made, so that the theme begins as it shows, and fades the sound
  out as the program exits. It keeps what the player chose and whether the window is away as one value (`SoundChoice`) and makes the
  levels from it, puts a refused payment and the dev panel's sound requests into the queue, and hands that panel the log as plain values. Each part makes the thread it needs: the loader its own
  with the first sound asked for, the output its watch as it first tries for a line.
- A line that fails, hangs or got no block while the machine slept is closed, and another is tried for; until one opens the blocks go to
  the null output. A driver that never answers again costs the sound of that run and one warning in the log, and the game goes on. A tool sets `jtd.sound=off` and has the null output for good.
- `SampleLoader` decodes the files of `src/main/resources/sound` as the desk asks for them by name, and keeps them. The effects are asked for once the menu shows. A long file
  can be heard from its first seconds on, while the rest of it is decoded.
- Records: [0054](adr/0054-sound-ships-as-finished-files.md),
  [0055](adr/0055-a-sound-scene-is-described-then-played.md),
  [0060](adr/0060-the-menu-describes-its-own-sound-scene.md).
