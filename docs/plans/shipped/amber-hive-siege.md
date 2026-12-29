# Plan: The Amber Hive, siege and swarming

> **Status: built, 2026-12-29**, but for the long play and the boss checks of the rounds, which wait for the two levels of spells (`TODO.md`,
> "The Amber Hive's rounds wait for the long play"). The river, the kinds of road and the menu's way out came after it was written.
> The branch it names is gone.

Implements [`docs/features/shipped/FEATURE-amber-hive-siege-and-swarming.md`](../../features/shipped/FEATURE-amber-hive-siege-and-swarming.md).
Written on 2026-12-28 against `b078594f2` (branch `amber-hive-siege`, base `71c571367`). The approved look of both halves:
[`concept-siege.png`](../../features/shipped/amber-hive-siege-art/concept-siege.png),
[`concept-swarming.png`](../../features/shipped/amber-hive-siege-art/concept-swarming.png); where things lie:
[`map-draft.png`](../../features/shipped/amber-hive-siege-art/map-draft.png).

Marks as in the request: ✅ the owner's decision, ⭐ the plan's pick, open to its builder with a reason. A round is counted as the
player counts it, from 1; "rounds past" counts from 0.

## 1. The design in short

1. **A level is played in acts.** An act is a named part of a level with roads of its own; inside an act a road may open with a
   later round and then stays open. The hive has two: The Siege (rounds 1 to 10, three roads) and The Swarming (rounds 11 to 16,
   four roads). The five other levels are one act each and say nothing new.
2. **The lanes in play are published, never asked for.** `LoadedLevel.paths()` goes on meaning "the lanes enemies walk now", so
   the forty readers that take it today (towers, selectors, frame builders, panels) stay as they are. The level also holds every
   act as authored, and answers `lanesAt(round)` for whoever looks at another round than the present one.
3. **The round decides the lanes, through one door.** The lanes in play are always those of the rounds past. The engine sets
   its round in one private method that also publishes the lanes, so a wave won, sent, skipped, jumped to, restarted or loaded
   cannot leave the two apart. Nothing is saved for the turn and no event announces it.
4. **No cell changes its use.** The cells of every act's roads and of every landmark are closed from the load on. A tower's rest
   heading reads all roads as authored, so it does not move at the turn and a replay stays tick for tick.
5. **One measure to an exit.** Lanes of an act that end on the same corner are measured on the longest of them: an enemy that
   joined from a side road is as far along as the one beside it, for every selector, the alarm at a road's end and the panels.
6. **Shared ground is marked once.** Where a later lane runs on an earlier one's ground in the same direction, only the earlier
   one's dashes and chevrons are drawn.
7. **What lies is the place's relief; what stands is scenery in the scene.** Comb, moss, roads, river, village lanes, pond and
   meadow lie in the ground's kept picture. Peaks, trees, houses, the city, the bridge, the amber and the village hive are draws
   of the scene, sorted by their foot like a tower, so each is before or behind a tower or an enemy as it stands, and reaches over
   the board's top edge. Scenery decides nothing in the engine.
8. **Who is under or inside is known from the road walked.** For each road the board works out, once a stage, the covered
   grounds it runs over: under the bridge, inside a gate, the amber or the village hive's mouth. A walker of that road standing
   on such a ground is placed behind that piece's front; a boss never is. Bars and badges stay signals, above all scenery.
9. **Landmarks are data.** The level lists what stands where (`Landmark`: a kind and the rectangle of cells it takes); the builder closes their
   cells and the place decides how each kind is drawn. A landmark beyond the top edge closes nothing: it is skyline.
10. **The place** is a fourth `Place`, `HivePlace`, under the motif the level already has. Its stage knows the act, the roads
    open in the round that comes and all roads of the level. The turn is a change of stage with a scene between; a game loaded or
    jumped to shows its half at once.
11. **Today's board stays as the bench.** The coil as it is today is kept as a hidden level, The Coil, which the boss benchmark,
    the round bench and the performance harness name. What they measured stays comparable.

## 2. What the design stands on

Checked in the code by the planner unless a line says who reported it.

| Fact | Where | What follows |
|---|---|---|
| The scene is painted after ground, place life, path marks and zone patches; the clip to the board is released at the first draw that does not lie on the ground | `td/ui/board/Java2DFrameRenderer.paintFrame` | What stands cannot lie in the ground's picture: it would be cut at the top edge and the path marks would be painted over it |
| `PlacedDraw` sorts by `DrawHeight`, then by the foot's row | `td/ui/render/PlacedDraw` | Before and behind follow from a foot; under and inside do not, and need the road |
| The strip over the top edge is one cell tall and bare; an enemy over the edge fades in through `EdgeDraw` | `td/ui/board/Headroom`, `EdgeLayer`, `td/ui/render/EdgeDraw` | A standing draw reaches the strip with no new mechanism; the strip stays bare where no level puts scenery |
| `PlaceStage` knows the motif, the lanes, marks, rounds past, the round count and one flag, `opened` | `td/ui/render/PlaceStage` | It must learn the act, the open roads and all roads |
| `LaneGaps` measures the lanes its stage holds | `td/ui/place/LaneGaps` | Given only the lanes in play, the relief would change shape at the turn |
| A coming stage is laid a little each paint and spreads from the middle; it waits while a boss's dark sweeps | `td/ui/board/GroundMoods`, `GroundPainter` | The turn can use the spread as it is; "the light comes back swapped" needs the wait looked at |
| A lane may begin or end inside the board | `td/level/RiftLevel` (three lanes at 8,7) | The gate, the amber and the village hive's mouth need no new rule of motion |
| A level's lane count is one number for all its rounds | `LevelDefinition` constructor, `WaveFileText`, `LevelSource.lanes()`, `GameEngine.changeRounds` | Counts become per round |
| Mortar and Menhir read the lanes live; a tower's rest heading is read once, at placement | `td/tower/TowerFactory`, `TowerSite` (Sonnet's report) | Live readers follow the turn by themselves; the rest heading must not depend on the act |
| No two lanes of a built-in level end on one corner today | technical review, F16 | The shared measure changes nothing on the other five levels |
| 83 road cells, 49 landmark cells, none on a road, 128 free, 50 of them in columns 0 to 5 | scratch count on the engine's `PathBuilder` and `PathCoverage` | The request's figures hold |
| Two waves panels and the round strip size themselves from the lane count; four lanes fit the least window height on paper, the tower info shrinks | `td/ui/hud/RoundGrid`, `RoundRows`, `LiveRoundView`, `RoundStrip` (Sonnet's report, computed from constants, nothing rendered) | Checked live at the end |
| No best play, no boss sheet row for this level is stored; the worktree has no `target/balance` | `C:/Users/juras/dev/jtd/target/balance` (Sonnet's report) | The rounds package copies the tower sheets in and plays the level's first best play |

## 3. The object design

### 3.1 Types

| Type | Package | New or changed | Answers for |
|---|---|---|---|
| `ActDefinition(name, openings)` | `td.level` | new | One act as authored: its name, its lanes in opening order, the round each opens with. `of(name, LaneOpening...)`, `whole(name, lanes)`, `firstRound()`, `lanes()`, `lanesIn(round)` |
| `LaneOpening(round, lane)` | `td.level` | new | "This lane opens with this round." `LaneOpening.in(round, lane)` |
| `LevelDefinition` | `td.level` | changed | Component `paths` becomes `acts`. `paths()` is gone: a reader says `roads()` (every lane of every act, as authored) or `lanesIn(round)`. `of(name, w, h, paths, rounds)` stays and makes one act named after the level. `fromRound(round)`: the level from that round on, acts and openings moved with it. A round's script count is checked against the lanes open in it |
| `WaveFileText`, `LevelSource` | `td.level` | changed | The lane count is asked per round |
| `Acts(all, now, inPlay)` | `td.world` | new | The acts of a loaded level and where play stands in them: which act, and its open lanes as they run now. It holds the lanes in play itself, so the level has one state for them and not a count beside a list. `after(roundsPast)`, `roads()` |
| `ActRuntime(name, lanes, opensAfter)` | `td.world` | new | One act built: its `PathRuntime`s whole and forward, and how many rounds are past when each opens |
| `PathRuntime(lane, color, pace)` | `td.world` | changed | Loses its waves: a lane that opens late has none for the rounds before, and absence would need a value |
| `LoadedLevel` | `td.world` | changed | Component `paths` becomes `acts`, and it gains `waves`, a list per round with one wave for each lane open in it. `paths()` is `acts.inPlay()`. `inRound(roundsPast)`, `lanesAt(round)`, `roads()`, `plays(index, lane)`; `wavesAt(round)` as before |
| `GameWorld.changeRound(roundsPast)` | `td.world` | new method | Publishes the level in that round, on the game loop or while it is stopped (a restore and a load run on the EDT then), beside `changeLane` and `changeEveryLane` |
| `GameEngine` | `td` | changed | One private method, `stand`, assigns the round and publishes its lanes; a loss publishes none |
| `Lane.measure()`, `measureOf(length)` | `td.path` | new | The length this lane's progress is counted on: its own, or the longest of the lanes that share its exit (`rankedOn(length)`), and never less than the course walked |
| `Landmark(kind, x, y, wide, tall)`, `LandmarkKind` | `td.board` | new | What stands or lies on a level's board, as data: `Landmark.at(kind, x, y).over(wide, tall)`, `takes(cellX, cellY)`; `BoardGround.withLandmarks(...)`. A rectangle, since `td.board` is a leaf of the layer map and may not hold a `td.path.Point`, and every landmark of the request is one once road cells count |
| `PlaceStage` | `td.ui.render` | changed | `of(motif, lanes, rounds)` and copies: `lanes` is every road of the level; gains `act`, `began`, `first` and `open` (the act in play in the round that comes, how many rounds were past when it began, where its lanes begin among all, how many are open) and `landmarks` |
| `PlaceDraw` | `td.ui.render` | changed | Gains `scene`, the `PlaceScene` this stage came in, if it came in one; `left`, how far the last round's boss is out of the piece it waited in; and `blown`, how far the wind has turned what it turns |
| `WindClock` | `td.ui.place` | new | The wind that has turned the mill's sails, summed from frame to frame (ADR 0063) |
| `PlaceScene(before, seconds)` | `td.ui.render` | new | The stage the place turns from, and how far the scene has run on the game's clock |
| `WaveClock.cleared` | `td.wave` | changed | How many rounds were past once the last wave was played to its end; 0 where the board was only cleared of it |
| `SceneryDraw(piece, part)` | `td.ui.render` | new | One standing piece of a place, or its back, as a draw of the scene |
| `SceneryPiece(landmark, row, cover)` | `td.ui.render` | new | A landmark as the scene holds it: the row it sorts at (`of`, `sortedAt`, `SKYLINE`), and the ground it covers of a road, if any (`over(Cover)`; `Cover.Way` says which roads over that ground are under it) |
| `Underpasses` | `td.ui.render` | new | For each road as authored, the covered grounds it passes under, and the row that puts a walker standing there between the piece's back and front (`inside`) or a boss before it (`before`); `none()` on every other level |
| `Scenery(draws, underpasses)` | `td.ui.render` | new | What stands in one stage as a frame takes it, built once: `PlaceStages.standing(past)` |
| `SharedGround` | `td.ui.board` | new | The stretches of each lane in play that run on the ground of a lane before it, the same way |
| `SceneryPlace.paintStanding`, `PlacePainter.Seen`, `Coming` | `td.ui.place` | new | A place paints one piece as it is seen: the frame's `PlaceDraw`, the dark on the ground there, and the stage before while the ground still spreads. `paintLight` is the light on the ground that changes within a stage |
| `HivePlace`, `HiveTimes`, `HiveLife` | `td.ui.place` | new | The hive's relief and its life between waves: `VillageLife` while the village lives, `BroodLife` while the hive does, `KeptBees` for both |
| `TurnTimes`, `HiveTurn` | `td.ui.place` | new | When each thing happens in the scene that turns the place over, and how what stands turns in it |
| `HiveScenery` (and its pieces' art) | `td.ui.place` | new | Which pieces stand in a stage and how each is painted |
| `RoundActs(acts)` | `td.ui.hud` | new | The acts as the panels name them: `nameAt(round)` (empty on a level of one act), `titled(panel, round)`, `turnsAt(round)`, `turnsBetween(from, to)`, `spans(rounds)` |
| `CoilLevel` | `td.level` | new | Today's hive board and rounds, frozen as the bench |
| `BuiltInLevelCatalog.bench()` | `td.level` | new method | The one level tools measure on and the player never sees |
| `HiveBrood` | `td.level` | new | The hive's own enemies, for `AmberHiveLevel` at twice their health and wards (`BROOD_TOUGHNESS`) and the same pay (`BROOD_PAY`) and for `CoilLevel` as they were. The Warden's Drones and Nurses are clones of their own (`wardenDrone`, `wardenNurse`), as tough as before on both |
| `BuiltInLevels.asked(words)` | `td.balance` | new method | The levels a tool's `--levels` names, the bench among them only when named; `WavePowerReport` asks it |
| `LevelDefinition.scatterSeed`, `withScatterOf(levelName)` | `td.level` | new | What a level's swarms are scattered by, its name's hash unless told: The Coil under a new name scattered them anew, and its round 9 read 255.31 Walkers for 256.49 |

Removed once nothing reads them: the flat comb in `GroundMotifs`, `GroundSign.HUSKS` with `SignFrameBuilder`'s and `GroundSignDraw`'s
part of it, and `HarnessLoadout.mostBuildable`.

```mermaid
flowchart TD
    AHL[AmberHiveLevel] --> LD[LevelDefinition]
    LD --> AD[ActDefinition]
    AD --> LO[LaneOpening]
    LD --> BG[BoardGround]
    BG --> LM[Landmark]
    LB[LevelBuilder] --> LD
    LB --> LL[LoadedLevel]
    LL --> AC[Acts]
    AC --> AR[ActRuntime]
    GE[GameEngine] --> GW[GameWorld]
    GW --> LL
    LS[LaneSketch] --> LL
    LS --> PS[PlaceStage]
    LS --> PST[PlaceStages]
    PST --> SC[Scenery]
    SC --> UP[Underpasses]
    SC --> SD[SceneryDraw]
    EFB[EnemyFrameBuilder] --> UP
    HP[HivePlace] --> PS
    HS[HiveScenery] --> PS
    R[Java2DFrameRenderer] --> SD
    R --> HS
```

### 3.2 Acts and openings

`ActDefinition.of("The Siege", LaneOpening.in(1, CITY_ROAD), LaneOpening.in(4, MOUNTAIN_ROAD), LaneOpening.in(6, FARM_ROAD))`.

- An act's openings are listed in the order they open, and the constructor refuses any other order. So the lanes in play are
  always the first few of the act's list, and a lane keeps its index for the whole act. Panels, saves (`breach <lane> ...`),
  `Wave.getPathIndex()`, the scatter seed and the clear bonus on a round's first lane all hold an index; none of them has to
  learn of acts, and the five other levels keep their rounds' luck.
- The act in play in a round is **the last act that has begun**, and a lane is open once its round has come. Nothing requires
  the first act to begin with round 1 or the last to be reached. That is what makes `fromRound` three lines: a tool that measures
  round 12 alone moves every opening eleven rounds down and keeps the level's cells, because every act is still there.
- `LevelDefinition` checks: at least one act has begun by round 1; acts are in the order they begin; the card's colour is one of
  its lanes'; **round N names as many wave scripts as lanes are open in it**.
- The level's wave file has, for each round, one line per open lane, in the act's order. A closed road has no line.
  `WaveFileText` reports a wrong count as it does today, against that round's number.

```mermaid
stateDiagram-v2
    [*] --> Siege1 : level loaded
    Siege1 --> Siege2 : round 3 over
    Siege2 --> Siege3 : round 5 over
    Siege3 --> Swarming2 : round 10 over, not lost
    Swarming2 --> Swarming3 : round 11 over
    Swarming3 --> Swarming4 : round 13 over
    Swarming4 --> [*] : round 16 over
    Siege3 --> Siege3 : round 10 lost
```

`Siege2` reads "the Siege with two roads open". A jump, a restart or a load goes to the state of its rounds past from any state.

**The invariant.** `world.level().paths()` are the lanes of `RoundState.roundsBefore()`: the round that comes while the board
waits, the round that is out while one runs, the last round once the level is won. A level lost keeps the lanes it was lost on.

- `GameEngine` assigns `this.round` in one private method, `stand`, which calls `world.changeRound(next.roundsBefore())`
  unless the level is lost: `roundsBefore()` of a level lost while the board waited is one less, and its enemies still walk.
  Every place that assigns it today (a wave settled, sent, skipped, jumped to, a restore, an unload, a load, a change of
  the rounds) goes through it.
- `LoadedLevel.inRound` returns the same instance when act and open count stay, so the frame pipeline's per-level caches
  (`LaneSketch`) are rebuilt only when lanes change. Inside an act it keeps the lanes that are in play as they are, walls and
  all, and adds the opened one as authored. At a new act it takes that act's lanes as authored.
- `GameRestorer` puts the level in the saved round first, then makes every lane whole and forward, then replays the breaches.
- The lanes change only when a round is over, so with no enemy alive. What outlives its round and still names a lane, as
  package A found it: a body lies on in the roster until the next wave is sent and still ticks, so it does nothing more once
  its lane is out of play (`DefinedEnemyMob.lanePlayed`: a wall it aimed at as it fell would else come down on the next
  act's lane of the same number); remains on the ground are the breaches of the lanes in play and go with them at an act's
  beginning; the live round's meter sizes its lanes when its round is sent, and its view colours them by that round's
  lanes; the results sheet draws every road.
- A tool that puts an empty round behind a round it took out sizes it by the lanes of the round after (`PowerBench.quiet`).

### 3.3 Cells, landmarks and the rest heading

- `LevelBuilder.markUnbuildableCells` closes the cells of `roads()` and of every landmark whose cell lies on the board.
- `TowerSite`'s rest heading is taken from `roads()`. A tower beside a road that is closed now may rest facing it; that is the
  price of a heading that never moves.
- `LandmarkKind` names what the level's place can draw: `CITY`, `CHAMBER`, `POND`, `RIVER`, `VILLAGE_HIVE`, `HOUSE`, `MILL`, `PEAK`, `TREE`,
  `BRIDGE`, `BARRICADE`, `HURDLE`, `CART`, `RUBBLE`, `WAX`. The last six sit on road cells and close nothing new. The last five bar the
  road they lie on: they are there while it is closed, so a landmark needs to name no act (`HiveRoads.isClosedAt`). ⭐ The list is the art
  packages' to change; a kind no place draws is a build error in the place, not a silent gap.
- A landmark with a cell in row -1 stands beyond the top edge: skyline. It closes nothing and no tower, enemy or bar is ever
  behind it.

### 3.4 One measure to an exit

`LevelBuilder` gives every lane of an act that ends on the same authored corner the longest length among them
(`lane.rankedOn(length)`), counted over the act's whole list, so an opening does not move anybody's progress. Only a lane
that shares its last corner with another is ranked, so every lane with an exit of its own counts bit for bit as before.
`PathMotion` takes `lane.measureOf(length)` where it took the course's length for progress, which is never less than the
course walked: a course in pieces or of several laps keeps its own. `FinishLine.lanesEndFrom` takes the measure for
the end band. A side road's enemy is then as far along as its remaining way says. The forest track's enemies are further along
than the main road's beside them before the track leaves, which is true: they have less road left.

### 3.5 Marks on shared ground

`LaneSketch` builds the dashes and chevrons lane by lane. A later lane's marks are left out where a point of it lies within
0.42 cell of an earlier lane in play **and** the two run the same way there (`SharedGround`, within an eighth of a turn). The distance is the concept drawer's measured
figure; the heading keeps both marks at a crossing, which other levels have. The marks are laid on each stretch of a
lane's own ground for itself, at least one chevron a stretch, so a short side road still shows its way. The end band and the alarm stay each lane's own.

### 3.6 Scenery

| Piece | Lies or stands | Sorts at | Covers a road | States |
|---|---|---|---|---|
| Comb, moss, roads, the river with its footbridge and ford, village lanes, pond, meadow, the wax over the lower opening, the thicket on the forest track | lies: relief | (ground picture) | | by half and by round |
| Peaks, trees, houses | stands | foot | | houses: lit, dark |
| Windmill, in a house's place at 18,4 | stands | foot | | lit; dark with a torn sail |
| City and its wall | stands, tallest; rises into the strip | foot | | windows dark in the Siege, lit once its gate is shut |
| City gate | stands, part of the city | foot | the main road's end, about a cell | open and lit, shut |
| Bridge | stands | its far edge | the mountain road under it | whole, rubble under the arch |
| Queen's chamber (amber) | stands | foot | the main road's other end, about a cell | sealed and dull, open, glowing more from round 14, at its brightest before 16; dark and empty once the Warden has stepped out of it, and when the level is won |
| Village hive | stands | foot | the first of its road | still, stirring in 13, open from 14 |
| Barricade, hurdle, cart, rubble | stands, low | foot | | there while its road is closed |
| Skyline: more peaks, the city's far roofs | stands beyond the edge | before everything | | as its half |

- A piece is one `SceneryDraw` at `DrawHeight.STANDING`. A piece that covers a road has two: its **back** (the dark inside of
  an arch or a mouth) and its **front** (the piece itself, with the opening cut out), the back just before the front.
- **A walker under or inside** is placed between the two. `PlaceStages`, made with the lane sketch, asks for the pieces of each
  stage and finds, for each road as authored, the covered grounds it runs over the cover's way: `Underpasses`.
  `EnemyFrameBuilder` asks it for a walker's row with the walker's own road (`MobAppearance.lane().authored()`) and where it
  stands; off covered ground the row is the walker's own, as today. Not the distance walked along the level's lane: an enemy's
  course is its own (ADR 0044), with its place in the formation, a flight, a carry, a wall fallen behind it and the act before.
- The bridge sorts at its far edge: who walks the city road over it has a foot further down and is painted on it; who walks the
  mountain road under it is on ground the bridge covers for a road that runs down the screen.
- **A boss is never placed inside,** nor a body that flies a cut of its lane or is carried. On covered ground it gets the row
  just after the front: it is seen whole.
- Bars, badges and pips are `DrawHeight.SIGNAL` and stay over all of it. A hidden walker's bar says where it is; it can be hit.
- The draws of a stage are built once and handed out again each frame (`Scenery`); the painter hands the place each piece with
  the frame's `PlaceDraw`, the dark on the ground under it and the stage before while the ground spreads (`SceneryPlace.Moment`). Each piece
  is a kept picture per state (`KeptPictures`), about thirty blits a frame.
- Whatever is laid on a walker's body or wraps it (a freeze's ice, a shield's egg, a hex) is placed through the row of that
  body (`BodyRow`), so the opening shows and hides it as it does the body. Shots and blasts in the air are over all that stands.
- **A standing piece changes with the stage**, never on the wall clock: it is a still picture per state. Life on it, a
  lit door or a bee, is painted before or after that picture, between waves only.
  The one exception is the amber: in the last round, once it is out, it empties by how far the Warden has walked from it.
- As a new stage spreads, a piece goes from its state of the stage before into its new one while the ground passes its foot. In
  the turn the gate, the barricade and the amber move by `HiveTurn` instead. A piece's state is a function of the stage, so the stage before is the round before's.

### 3.7 The place and its stages

- `GroundMotif.COMB` stays the level's motif: the music set, the menu's sounding and the menu's scene are keyed by it.
  `PlaceStages.hasPlace` and `Place.Site` learn `HivePlace`. `PlaceStirs` gives the comb no stirs: no new sound is built.
- `PlaceStages.of` builds a round's stage from `level.inRound(round)`, `level.roads()`, the act and the landmarks. Stages are
  equal by value, so a level republished with the same lanes keeps the ground's kept picture. The open lanes are two numbers on
  the stage, not a second list: the kept place is looked up by the stage in every paint.
- A stage shows **the round that comes**: a side road reads as open from the moment the round before it is over.
- The turn is the stage of ten rounds past after the stage of nine: the one stage of the second act whose `past` is its
  `began`. Its scene is timed from the tick the round ended on (`PlaceDraw.scene`), and what stands turns by the scene's own
  clock, since under the Grandmaster's dark the ground beneath may be all turned already. A game
  begun or loaded past it has `begun`, keeps no ground before, and shows the second half at once; so does a dev jump over it:
  the scene plays only when the act's last round is over in play.
- A level won is `past == rounds`: after a loss the wave never ends, so the last stage is not reached.
- The amber's shape is the Warden's. If `HiveScenery` shares geometry with `td.ui.enemy.AmberLump`, the shared part moves down
  to `td.ui.paint`; the layer map is not widened.

### 3.8 Who reads which lanes

| Reader | Takes | Why |
|---|---|---|
| Towers, selectors, spells, `WallFrameBuilder`, `HeldAim`, `RemainsFrameBuilder`, `DevSpawnSection`, `DevControls`, `EnemyCrowd`, `PairedTowers`, `WaveSheetComposer` (only while its round is out) | `LoadedLevel.paths()`, unchanged | the lanes enemies walk now: a crowd or a dev spawn is sent down a lane in play |
| `LevelBuilder` cells, `TowerSite`, `PlaceStages` (gaps, strips), `LevelCard`, `ResultsSheetText`, `LookChecks`, the lane count on `WavePage` and `BookPage`, whether `RoundGrid` keeps a column for lanes | `roads()` | everything the board holds |
| `RoundGrid`, `PathWaveRow` (through `RoundEditor` and `LaneEditor`), `LiveRoundView`, `SignFrameBuilder` (the boss round's lanes), `EarlierRoundsXp`, `RoundCheck`, `WavePowerReport` and `RoundJudge` (XP by road), `RoundMeter`, `HuntSetup`, `BossCheck` (the last round's) | `lanesAt(round)` or `lanesIn(round)` | a round other than the present one |
| `RoundStage`, `PowerBench.oneRound` and `oneLane` | `fromRound(round)`, then as today | one round taken out of its level. `HarnessLoadout.boss` is package C's |
| `BoardSurvey.inRound`, read through `Turn.survey()` by every player, and `DefencePricer.Ground.ofRounds` | a survey per set of lanes in play | a player in code places for the roads of the round |

### 3.9 Decision records

**D1. Two named acts with openings.**
Context: seven roads, at most four open, two halves that never mix, side roads that open one by one.
Decision: an act owns its roads; a road opens with a round and stays open.
Rejected: six unnamed acts, one per set of open roads (the technical review's shape: the halves' names, "an opened road stays
open" and walls kept across an opening would each need a rule on top); seven lanes with an open flag (every reader of lanes
would filter); the main lane turned round (ADR 0050 gives a turned lane to a fight, and it runs forward again with each wave);
openings read from the wave file's line counts (a missing line could not be told from a closed road).
Consequences: one more concept in `LevelDefinition`. The Rift's third lane could open the same way later; nothing is built for it now.

**D2. `LoadedLevel.paths()` stays "the lanes in play"; `LevelDefinition.paths()` goes.**
Context: forty-six uses of `paths()` in thirty-two files.
Decision: the runtime query keeps its meaning, which was always "what enemies walk". The authored query would have two
meanings, and is replaced by two names.
Rejected: keeping `LevelDefinition.paths()` as "the first act's lanes" (the technical review's shape): every tool that reads it
would be right on five levels and silently wrong on the sixth.
Consequences: every call site on a `LevelDefinition` chooses a name once; the compiler finds them all.

**D3. The engine's round has one door.**
Context: the round is assigned in eight places, and the lanes must follow each.
Decision: one private method assigns and publishes.
Rejected: a listener on the round (the order of listeners would decide what a frame sees); deriving the lanes at every read
(`paths()` is read every tick by every tower).
Consequences: a ninth place cannot forget it.

**D4. All roads close their cells, and the rest heading reads all roads.**
Context: no cell may change its use; a replay must be tick for tick (ADR 0021).
Rejected: a rest heading from the lanes in play (a tower built in round 9 and one built in round 11 on the same cell would rest
differently, and a load would have to know when each was built).
Consequences: a tower may rest facing a closed road.

**D5. What stands is scenery in the scene.** Departs from the technical review, which laid houses, trees and peaks flat in the
ground's picture and guessed "under" from position and heading.
Context: the ground's picture is clipped at the top edge and the path marks are painted over it; the owner wants the city and
the peaks to rise into the strip; a tower north of a house must be behind it and one south of it before it.
Decision: standing pieces are draws sorted by foot; lying things are relief.
Rejected: one kept picture of all scenery painted after the path marks (it is before or behind everything at once, and a
board-sized translucent blit costs more than thirty small ones); scenery as towers or enemies of a special kind (the engine
would hold looks).
Consequences: about thirty more draws to sort on this level, none on the others. Speed is measured in the closing step.

**D6. Under and inside come from the road walked.**
Context: `PlacedDraw` knows a foot, not what a walker is doing. On the bridge and under it are the same cells.
Decision: for each road as authored, the covered grounds it passes under, found once a stage; a walker of that road is under
the piece while it stands on that ground. The road is the walker's own lane as authored, which it keeps through all a fight
does.
Rejected: stretches of the level's lane by distance walked (an enemy's course is its own, ADR 0044: a place in the formation,
a flight, a carry, a wall fallen behind it, a turned lane and a body of the act before each leave the level's lane); a test of
position and heading with no road (wrong where the roads cross under the bridge).
Consequences: a few comparisons per walker per frame on a level with covered ground, none elsewhere. A road that ran both
under a piece and over it on the same ground could not be told apart there.

**D7. Skyline is a landmark beyond the edge.**
Context: the city rises over the top edge; the board must get no fuller.
Decision: a landmark in row -1 is drawn in the strip, sorted before everything, and closes nothing. Pieces of row 0 simply
are as tall as they are.
Rejected: a painter of the strip of its own in `Headroom` (a second place that knows the level's look).
Consequences: `Headroom` is untouched and the strip stays bare on the other levels.

**D8. The bench keeps today's board.**
Context: `BossArena`, `RoundBench` and the harness's crowded boards measure on the hive's coil; the harness picks "the level with
the most free cells", which would move by itself.
Decision: `CoilLevel`, named by the tools, outside `levels()`.
Rejected: a bench lane hidden inside the new level; re-measuring every boss on a new board (weeks of stored figures stale).
Consequences: one hidden level to keep compiling. Its class comment and `docs/BALANCE.md` say why it exists.

**D9. The turn is a change of stage.**
Context: nothing may be saved; a load after the turn shows the second half at once; the scene must not delay a round.
Decision: the stage follows the rounds past, like every growth of a place; the scene is how the new stage arrives.
Rejected: an event "the level turned" (a second source for what the round already says).
Consequences: the scene cannot depend on how round 10 ended, which is the request's rule.

### 3.10 Decision records in `docs/adr`

| Record | Package | Status of others |
|---|---|---|
| **0061 A level is played in acts, and its lanes follow the round** | A | 0044 becomes `Accepted; amended by 0061` (a lane also changes by the round); 0006 is named (every act's roads close their cells) |
| **0062 What stands on a place is scenery in the scene** | B | 0029 becomes `Accepted; amended by 0046, 0062` (a walker's row may come from its road) |

The bench level, the landmarks and the shared measure are held by their class comments and `docs/BALANCE.md`: no record.
`CLAUDE.md`'s line on who changes a lane gains `GameWorld.changeRound` and ADR 0061 in package A.

## 4. The acts and their roads

Corners by cell, as the request's "The agreed roads" gives them. `M` is the main road in the Siege's direction:
17,1 · 8,1 · 7,2 · 7,6 · 9,6 · 10,4 · 12,3 · 14,3 · 16,4 · 17,6 · 17,8 · 16,10 · 14,11 · 12,11 · 10,10 · 7,10 · 2,10 · 1,9 ·
1,3 · 2,2 · 4,2 · 5,3 · 5,5 · 4,6 · 3,6. Smoothing as today, `CornerSmoothing.arc(0.22, 8)`.

| Act | Lane | Road | Opens with round | Corners | Length, share of `M` |
|---|---|---|---|---|---|
| The Siege | 1 | City road | 1 | `M` | 61.9 cells, 100% |
| | 2 | Mountain road | 4 | 13,-1 · 13,3 · 14,3, then `M` from 14,3 | 44.3, 72% |
| | 3 | Farm road | 6 | 20,7 · 18,7 · 17,8, then `M` from 17,8 | 36.4, 59% |
| The Swarming | 1 | Hive road | 11 | `M` reversed | 61.9, 100% |
| | 2 | Forest track | 11 | `M` reversed to 7,10, then 7,6 · 7,2 · 8,1 · 17,1 | 39.4, 64% |
| | 3 | Lower opening | 12 | -1,12 · 5,12 · 6,11 · 7,10, then `M` reversed from 7,10 | 49.3, 80% |
| | 4 | Village hive | 14 | 18,11 · 17,11 · 16,10, then `M` reversed from 16,10 | 33.4, 54% |

⭐ The main road keeps today's honey colour, `PathColor.of(240, 175, 40)`, in both acts: it is one road, and the card's colour is
a lane's. The five side roads each have a colour of their own by `docs/UI.md` §6 and §7, at least 15 CIEDE2000 from every other road's; package C picked them, and package D
measures a chevron's 2.5:1 on the dull comb and on the lit honey with `LookChecks` and may move them.

| Round | Lines in the wave file, in order | What changes on the board before it |
|---|---|---|
| 1, 2, 3 | city | |
| 4, 5 | city, mountain | the mountain road opens |
| 6, 7, 8, 9 | city, mountain, farm | the farm road opens |
| 10 | city, mountain, farm (the side roads empty) | |
| 11 | hive, forest | **the turn** |
| 12, 13 | hive, forest, lower | the lower opening opens |
| 14, 15, 16 | hive, forest, lower, village hive | the village hive opens |

What each round sends is the request's table of rounds. Landmark cells are the request's table: 49 cells, 128 free.

## 5. Packages

Each is one commit on `amber-hive-siege` that leaves `mvn verify` green and the other five levels as they are. Sizes: S up to
ten files, M up to twenty-five, L more.

```mermaid
flowchart LR
    A[A acts] --> B[B scene]
    A --> C[C bench and map]
    B --> D[D ground]
    C --> D
    D --> E[E scenery]
    E --> F[F life and turn]
    C --> G[G panels and card]
    C --> H[H rounds]
    F --> Z[Closing]
    G --> Z
    H --> Z
```

| | Package | Builder, effort | Size | After | May run beside |
|---|---|---|---|---|---|
| A | Acts in the model, the engine and the tools | Fable, high | L | | |
| B | Marks on shared ground and scenery in the scene | Fable, high | M | A | C |
| C | The bench level and the new map | Opus, medium | M | A | B |
| D | The ground: what lies | Opus, medium | L | B, C | G, H |
| E | The scenery: what stands, and the skyline | Opus, medium | L | D | G, H |
| F | Life between waves, and the turn | Opus, medium | M | E | G, H |
| G | Panels, the strip of rounds and the card | Opus, medium | M | C | D, E, F, H |
| H | The rounds | Opus, medium ✅ | M | C | B, D, E, F, G |

One Fable builds at a time: A, then B. D, E and F are one chain, one after another; E begins while D is reviewed, since they own different
files. C, G and H each have a worktree of their own.

**Every brief** says, beside its section below: "You are the owner and long-term maintainer of jTD; its design is yours.
Technical debt paid today multiplies in value over time." Start from the files the section names and read on where the change
needs it; leave finished history unread. Follow `CLAUDE.md`, `docs/DESIGN.md` before a structural choice, and
`src/test/java/td/CLAUDE.md` before a test. No command over 4 minutes; targeted tests while working; `mvn verify` once before
the commit, in the foreground on the fast cores. No `td.PerformanceHarness`, no `git stash`, no push, no polling loop. A script
that edits files keeps their line endings. Stage your own files by name; one commit, imperative subject, no footer lines. Hand
back once, with every question, after doing all that the questions do not block. Report the model ID your system prompt names,
what you did not check, and any departure from this plan with its reason.

### A. Acts in the model, the engine and the tools

**Scope.** Sections 3.1 to 3.4 and every row of 3.8, without any content: `AmberHiveLevel` stays one act on today's
coil. `Landmark` and `BoardGround.withLandmarks` with the builder closing their cells. ADR 0061, the amendment of 0044,
`CLAUDE.md`'s threading line, `docs/ARCHITECTURE.md`, `docs/WAVE-SCRIPTS.md` (a round's lines are its open lanes).

**Start from.** `td/level/LevelDefinition.java`, `td/world/LoadedLevel.java`, `td/world/GameWorld.java`, `td/LevelBuilder.java`,
`td/GameEngine.java` (every assignment of `round`), `td/RoundState.java`, `td/GameRestorer.java` (`breach`),
`td/level/WaveFileText.java`, `td/level/LevelSource.java`, `td/tower/TowerSite.java`, `td/path/Lane.java`,
`td/enemy/PathMotion.java`, `td/path/FinishLine.java`, `td/balance/RoundStage.java`, `PowerBench.java`, `BoardSurvey.java`,
`SearchingPlayer.java`; ADRs 0021, 0044, 0050, 0059.

**Owns.** `td.level` but the level classes, `td.world`, `td.path`, `td.wave`, `td.board`, `td.enemy.PathMotion`, `td.tower`,
`td.balance` but `BossArena` and `RoundBench`, `td.dev`, `GameEngine`, `GameRestorer`, `LevelBuilder`, `PairedTowers`,
`EnemyCrowd`, the skills' Java that reads a level's lanes, and in `td.ui` only the call sites of 3.8, each changed to the name
that keeps today's behaviour. Their tests.

**Checks.** Tests T1 to T8 of section 8 on definitions built in the test. `BuiltInLevelCatalogEngineTest` and the random-play
test unchanged and green. For "the other levels as they are", scratch and not kept: copy the tower sheets from
`C:/Users/juras/dev/jtd/target/balance` into the worktree's `target/balance`, run `WavePowerReport --levels <it>` for each of the
six levels before the first change and after the last, and compare the rows; render each level once with `PreviewBoard` before
and after and compare the files byte for byte.

**Stop and report when** a count rule stops the build and `docs/DESIGN.md` §6 gives no honest answer; a reader of lanes fits
none of the rows of 3.8; a save written before the change no longer loads; the two comparisons differ on any level.

### B. Marks on shared ground and scenery in the scene

**Scope.** Sections 3.5, 3.6 and the stage's new fields of 3.7, as mechanism: `SceneryDraw`, `SceneryPiece`, `Underpasses`, the
walker's row in `EnemyFrameBuilder`, the boss's rule, the renderer's dispatch to the place, `PlaceStage`'s growth by `withX`
copies, `PlaceStages.of` per round. (`LaneGaps` on all roads and the end band on the shared measure came with package A.) No
place draws scenery yet, so no level shows any. ADR 0062, the amendment of 0029, `docs/ARCHITECTURE.md` §5, `docs/UI.md` §8 (what stands on a place; the
strip).

**Start from.** `td/ui/board/LaneSketch.java`, `PathMarkerFrameBuilder.java`, `LaneFrameBuilder.java`,
`Java2DFrameRenderer.java` (`paintFrame`, `paintOverEdge`), `Headroom.java`, `td/ui/render/PlacedDraw.java`, `DrawHeight.java`,
`PlaceStage.java`, `PlaceDraw.java`, `EdgeDraw.java`, `td/ui/enemy/EnemyFrameBuilder.java` (the two places a row is taken),
`td/ui/place/PlaceStages.java`, `Place.java`, `PlaceFrameBuilder.java`, `LaneGaps.java`; ADRs 0029, 0046; `td/ui/CLAUDE.md`.

**Owns.** `td.ui.render`, `td.ui.board` but `GroundMotifs`, `td.ui.place` but the three places and their art,
`EnemyFrameBuilder`.

**Design points to settle in code.** If scenery takes `Place` past five methods, a place hands out its scenery as a type of its
own. No allocation per frame for scenery: the draws of a stage are built once. A boss's row comes from the same question as a
walker's, with the other answer.

**Checks.** T9 to T11. A scratch place in a test source, not kept, that stands one piece over a lane: `PreviewBoard` shows a
walker under it and a boss before it. The other levels' renders byte for byte as before. The frame build allocates nothing new
on a level without scenery: read it in the code, the harness is the closing step's.

**Stop and report when** before and behind cannot both be right with one row per piece; a walker's row from its road costs a
lookup per walker that is more than a comparison of a few numbers; the layer map would have to widen.

### C. The bench level and the new map

**Scope.** (1) `CoilLevel`: today's `COIL_PATH`, enemies, floor colour and light, without motif or sign; `coil.waves` is today's
`amber-hive.waves`, moved. `BuiltInLevelCatalog.bench()`; `BuiltInLevels.named` finds bench levels too. `BossArena.LEVEL`,
`RoundBench`'s rounds (`coil/4,5,6,7,12,14,15`) and `HarnessLoadout`'s crowded boards name it; `mostBuildable` goes, and a boss's board is placed for the lanes of its round. Docs and
skills that say `hive/...` for a bench say `coil/...` (`docs/BALANCE.md`, `docs/TUNING.md`, `jtd-balance-tools`, `jtd-run`).
(2) `AmberHiveLevel` on the new map: the two acts and seven roads of section 4, the landmarks of the request's table plus
bridge, barricade, cart, rubble and wax where the stills have them, five new lane colours, the Siege's cast from the enemies the
game has. `amber-hive.waves` with sixteen rounds that send what the request's table says on the lines of section 4; counts and
ranks are a first draft, and package H tunes them. The Swarming's ranks follow the brood's doubled health: Soldier in rounds 11 and 12, Veteran with few
Elites in 13 and 14, Elites round the Champion in 15, Veteran and Elite files round the Warden in 16. The sound script that plays the
Warden sealing herself names this level and her round: it is run once on the new road and fitted if it no longer plays her
sealing (`jtd-sound`).
`docs/CONTENT.md`, `docs/GAMEPLAY.md`'s level text, `TODO.md` entries that name the hive.

**Start from.** `td/level/AmberHiveLevel.java`, `src/main/resources/td/level/amber-hive.waves`, `BuiltInLevelCatalog.java`,
`td/balance/BuiltInLevels.java`, `BossArena.java`, `RoundBench.java`, `td/HarnessLoadout.java`, `td/level/RiftLevel.java` (lanes
that begin inside the board), `td/enemy/KnightEnemy.java`, `GolemEnemy.java`, `docs/WAVE-SCRIPTS.md`, the request's two tables.

**Owns.** `td.level`'s level classes and wave files, `BossArena`, `RoundBench`, `HarnessLoadout`, `BuiltInLevels`, the sound
script's Java, `docs/BALANCE.md`, `docs/TUNING.md`, `docs/CONTENT.md`, `docs/GAMEPLAY.md`, `TODO.md`, the skills' text.

**Checks.** `WavePowerReport --levels coil` gives, row for row, what `--levels hive` gave before the change (scratch). One
`RoundBench` row on `coil/14` equals the same row on `hive/14` before. A scratch count through `LevelBuilder`: 128 free cells, 50
in columns 0 to 5. `PreviewBoard` of the hive at `jump 1`, `jump 7`, `jump 11`, `jump 14`: the roads of section 4 and no other,
marks once where roads share ground once B is in. The index-dependent spots of the skills still mean the level they meant.

**Stop and report when** a bench figure differs; an enemy the table of rounds names does not exist at the rank it needs; the
count of free cells is not 128.

### D. The ground: what lies

**Scope.** `HivePlace` as a fourth `Place`: the relief of both halves and of every round's stage, the worn strip under every
road, closed and open side roads, the village's lanes, pond and meadow, the comb dead and alive. The stage changes by the
ordinary spread; the turn's scene is package F's. The flat comb in `GroundMotifs`, the husks sign and their draw go.
`docs/UI.md` §8 says how a closed road looks. `docs/art` shows no ground of this level, so no sheet changes.

**As built.** `HivePlace` lays, in this order, `HiveLand` (grass, the mountains' stone, meadow), `HiveWood`, `HiveRiver`, `HiveComb`, `HiveVillage` (yards,
lanes, pond, the city's court), the traces of each region, `HiveStrips` (the roads), `RiverCrossings` and the wax, then `HiveLights` (the gate's light on the road, the amber's on the comb).
`HiveMap` tells where each part lies from landmarks and roads alone; `HiveRoads` cuts the seven lanes into stretches of ground, each open
or closed. Departures: the husks sign is gone with nothing in its place; the wax and the thicket are ground, not scenery; the comb
fills with honey round by round; the queen's cell is one large hollow; rounds of the Siege that open no road share one stage, so no
ground is laid again to look the same; a level won shows the village alive and the comb dull.

**Start from.** The skill `jtd-visual-polish`; `td/ui/place/RiftPlace.java` and `StormPlace.java` as the two nearest;
`Place.java`, `PlacePainter.java`, `LaneGaps.java`, `td/ui/board/GroundPainter.java`, `GroundMotifs.java`, `ComingGround.java`;
`docs/UI.md` §8, "A finished level's ground"; the two concept stills; the concept's scratch source in
`C:/Users/juras/AppData/Local/Temp/claude/s/384395459749/scratchpad/still` while it exists (a starting point, not code to keep).

**Owns.** `HivePlace` and its relief classes, `GroundMotifs`, `GroundSign`, `SignFrameBuilder`, `GroundSignDraw`, `docs/art`.

**Briefs.** Section 9: V1 to V5.

**Checks.** `PreviewBoard` stills at 1x and 2x of rounds 1, 4, 6, 10, 11, 12, 14 and 16 and of the level won, each plain and with a
full board of towers; `squint`; `LookChecks` (rule 6 on the lightest tone of each half, the chevron's 2.5:1 on dull comb and on
lit honey, which the concept did not measure). The other levels' renders byte for byte as before.

**Stop and report when** the lit honey cannot hold rule 6 and the chevron's rule together with the approved palette; the relief
needs a sixth tone; a stage's kept picture is rebuilt in a wave.

### D2. The ground's details

**Scope.** V18, on the ground package D laid and round what package E stands: comb, forest, village, roads, the mountains' foot, field
and meadow, in both halves. Kept in the stage's relief, so a frame pays nothing for it. A draft goes to the owner before the finish.

**Owns.** The ground's classes of package D and new ones beside them. Runs beside F, which owns what moves.

**As built.** The open land is grass, green in the Siege and once won, ashen in the Swarming; earth is bare only where people tread or dig, and
rock runs out into the grass round the peaks. A region's traces say what lies where (`CombTraces`, `WoodTraces`, `VillageTraces`, `LandTraces`), told from the
landmark each thing belongs to; the things themselves are drawn round their own foot in `YardThings`, `Gardens`, `WoodThings` and `FieldThings`, each as
it is kept or as it was left. `Fields` lays the village's fields, each under another crop, one of them ripe and yellow by the farm road;
`Clearings` finds the roomiest spots of the forest and the open land, so that nothing there stands at a typed place. All is laid
before the roads. `MainRoad` and `SideRoad` lay each road of the ground it comes over: `Pavement`, a `Soil`, or the `CombTrail` the brood has worn; a
`Ribbon` is the line they follow, and `RoadLayers` keeps the roads' shoulders under all their beds, so that they join without a seam. A cell of the comb with room to spare has one of seven
states, none that a neighbour has, two of them quiet; new wax goes a little further into the forest each round of the Swarming, ivy over the comb's edge in the
Siege.

### E. The scenery: what stands, and the skyline

**Scope.** `HiveScenery`: every standing piece of 3.6 in its states, as kept pictures; back and front for the gate, the bridge,
the amber and the village hive; the skyline over the top edge, the city first; the level's landmarks gain their skyline cells.
If the amber shares its shape with the Warden's, the shared geometry moves to `td.ui.paint`.

**As built.**
- `HiveStanding` (no AWT) names the pieces, the row each sorts at and what it covers; `HiveScenery` holds each piece's state in a stage
  and its pictures. The art: `HiveCity` with `HiveGate` and its `City...` pieces, `HiveBridge`, `HiveAmber`, `KeptHive`, `HiveHouses`, `HiveWilds`, `RoadBars`, each cut as
  `StandingPieces`: a shadow, a back, a front, and what of the front is ground and goes dark with it.
- The same pieces are listed all level long. A bar whose road is open is a piece that shows nothing, so it goes when the
  spreading ground reaches it, not a second before; the barricade goes with its beams at both ends of its cells.
- What stands casts its shadow into the ground's relief: a shadow is under every body, and costs no frame anything.
- **A shut door is all in the back.** The sealed amber and the shut gate have no front, so whoever ends there is seen whole before
  it until the leak: a soldier has reached the amber, a bee goes over the wall. An open one has a front it comes out from under.
- The gate, the amber and the village hive sort at the row their mouth begins in, not at their foot: a boss just out of the gate
  was cut by the city's near turret and wall, which reach a row further down.
- The amber's shape and the queen's outline in it are `td.ui.paint.QueenAmber`, which `AmberLump` and `WardenBeing` read too.
- The deck of the bridge is road: it is paved, bears the main road's dashes, and darkens with the ground (`GroundPainter.dark`, as it sweeps over the board) while the
  stone keeps its light. The lane's chevrons pass under it.
- The skyline is one landmark of trees over 6..8 and two of peaks over 10..12 and 14..16; 13 is bare, where the mountain road comes in.
- The queen is in the amber until the Warden steps out: `WaitingBoss` tells how far the boss is out, `PlaceDraw.left` carries it, asked
  for in the stage of the last round alone, and `HiveScenery` fades the full one by it over the empty shell. The amber's light on the ground (`HiveLights`) goes by the same: in that
  stage it is painted in the moment and not laid in the relief (`SceneryPlace.paintLight`).
- A walker counts as under the bridge half a cell before its far edge: its shield's egg reaches that far below its feet.
- Once the level is won the gate stays shut and the amber empty; the houses light, and the city's windows stay lit.

**What the ground expects.**
- A bar stands while its road is closed: `HiveRoads.isClosedAt(landmark)`, for `BARRICADE`, `HURDLE`, `CART`, `RUBBLE`. `WAX` is already drawn by the ground and stands nothing. The thicket on the forest track is ground
  too: the barricade needs only its beams, at both ends of cells 7,7 to 7,9.
- Which side lives: `HiveMap.swarms()`, false again once the level is won. Take it from there, so that windows, amber and ground turn together.
- The city covers its court, a flat grey block over 17..20, 0..3, and the road's round end at 17.5,1.5. The gate's light starts there and
  falls 2.6 cells along the road; in the Swarming there is none.
- The amber stands in the queen's cell, a hollow round 3,6.1 that reaches 1.2 cells to its sides, and covers the road's round end
  at 3.5,6.5. Its light on the ground is a glow round 3,6 that grows over the last rounds and is out once the Warden is. What the
  Warden's fall leaves (`RemainsFrameBuilder`) may lie beside it: look at both together.
- A house stands with its foot at the bottom middle of its cell, on a yard that reaches 0.7 cell to both sides; village lanes end
  there. The village hive hides the end of its road at 18.5,11.5 and the lane from the house at 19,8.
- No light of a window lies on the ground: it belongs to the house's picture or to package F's life.

**Start from.** `jtd-visual-polish`; `td/ui/render/SceneryDraw.java`, `SceneryPiece.java`, `Scenery.java`, `Underpasses.java`,
`td/ui/place/PlaceStages.java` (`standingIn`, where a place's pieces are entered), `SceneryPlace.paintStanding` and `PlacePainter.Seen`
from package B; ADR 0062; `td/ui/board/Headroom.java`, `KeptPictures.java`; `td/ui/enemy/AmberLump.java`; `docs/UI.md` §8
rules 2, 4, 6, 8, 13 to 18; the stills.

**Owns.** `HiveScenery` and its art classes, `td.ui.enemy.AmberLump` if it moves, the landmark list in `AmberHiveLevel`.

**Briefs.** V6 to V11.

**Checks.** The stills of package D again with scenery. Added: a tower on every free cell of rows 0 and 1; a boss, a Champion
Golem and a file of Walkers at the gate, in the amber, under the bridge and at the village hive's mouth, coming out and going in;
an enemy coming over the top edge at 13,-1 before the skyline; a boss's dark phase over both halves. `LookChecks`.

**Stop and report when** a piece hides a bar, a leak or an enemy for longer than its passing; a boss is cut by a front; a
top-row tower does not read before the skyline at 1x.

### F. Life between waves, and the turn

**Scope.** `HiveTimes` and the place's life in both halves, on the ground and on the wall clock, thinning within a second of
a send: what lives is named in V12 and V13. The amber's glow on the ground, growing from round 14. The turn's scene. The moment
the windows light again once the level is won. ✅ This package is part of the feature and is not what is left out: the feature
is not done without it, and the closing step does not begin before its film review has passed.

**What the scenery leaves to it.**
- Something that moves on a piece is painted before or after its kept picture, in `HivePlace.paintStanding`, which has the frame's `PlaceDraw`
  in its `Moment`. It must not go into `HiveScenery`'s pictures: each is kept by the piece's state, and a state that runs would be a picture a frame.
- The windmill's sails turn slowly between waves in the Siege and once the level is won, and stand still while a wave is out
  and all through the Swarming. They are one kept picture (`HiveMill.sails`) placed turned round `HiveMill.HUB`, at the heading the
  wind has brought them to (`HiveMill.heading`, `WindClock`, ADR 0063): they rest where a send finds them.
- The stirring hive (`KeptHive.State.STIRRING`) is a light in its mouth and no more; its bees are `KeptBees`.
- The amber's glow on the ground is `HiveLights`, by the same count of rounds left as the amber itself: strongest before round 16,
  where the queen still breathes, and gone with the Warden.

**Start from.** `jtd-visual-polish` (films); `td/ui/place/StormTimes.java`, `HourTimes.java`, `RiftTimes.java` and how each
place's `paintLife` reads them; `PlaceFrameBuilder.java` (`life`, `spread`, `begun`); `td/ui/board/GroundMoods.java` and
`GroundPainter.java` (a coming stage waits while the dark sweeps); `PlaceStirs.java`; `docs/UI.md` §8, "Alive between waves" and
"Still while a wave is out".

**As built, where it departs from the above.**
- The turn's ground spreads from the city's gate, not from the board's middle, over 4.5 seconds: life leaves by the gate and
  crosses to the hive, so the houses go dark one by one and the hive wakes last. The level won spreads the same way. A
  road that opens still changes the ground from the middle in 1.6 seconds.
- The scene is 6.6 seconds of the game's clock: the arrows of the old roads fade, the gate shuts by 1.1, the village is dark by 3, the comb
  fills from 3.2, the barricade bursts at 4, the amber glows and opens from 4.4 to 5, then the new arrows run out of it.
  After the Grandmaster's fall as the last kill his squares lie over the first four seconds of it.
- Once the level is won its arrows fade as the old roads' do and none come back, and the results wait until the ground has turned:
  5.3 seconds after an ordinary last kill, 8.9 after the Warden, whose fall holds the game for 3.6 of them.
- A round sent into it runs the rest out twenty times as fast, so nothing jumps and it is over in a third of a second.
- While a boss's last dark still holds the board the old ground stays under it, so her light comes back on the hive as it was
  and the level won spreads after that (`GroundMoods.Spread.isAwaited`).
- The city's windows are lit whenever its gate is shut, so once the level is won too.
- Whether it plays is `WaveClock.cleared`, so a load, a jump and a skipped round show the second half at once.
- The Siege's hive side is wholly still, and the Swarming's village has only wind.
- A cell of the comb that holds brood or pollen keeps it: only the others fill with honey and drain (`CombTraces.isTaken`).

**Owns.** `HiveTimes`, the life in `HivePlace` and `HiveScenery`, and in `td.ui.board` only what the turn's light needs.

**Briefs.** V12 to V15.

**Checks.** Films at the live loop's pace: a building phase of each half, half a minute; the send and the clear of a round in
each half; the turn after the Grandmaster's fall as the round's last kill, after a remnant's fall, and after a round cleared by
hand; a load into round 11; the amber over rounds 14 to 16; the level won. A calm board between waves under half the paint
limit: by the skill's speed check, reported, the harness is the closing step's.

**Stop and report when** life needs a stored state; anything of it is still moving two seconds into a wave; the turn's scene
would hold a round or an input.

**Sound, in D, E and F.** No sound is built. For whatever new thing moves, opens, breaks or stirs, the builder adds one line to
`docs/features/sound/amber-hive.md` (the coordinator's file; do not create it): the thing, its moment and length, and where the
code would tell the sound scene of it (`PlaceStirs` and a `GroundStir` for life on the wall clock; a `SoundRequest` for the turn).

### G. Panels, the strip of rounds and the card

**Scope.** The bottom waves panel and the dev waves panel show the lanes of the round they show, in that round's colours, and
no row for a closed road; the act's name where a level has more than one. The strip of rounds stands in two groups with the turn
marked between them, and its hover says the act. The level's card says in one line that the level turns, and its small map shows
the place. The results card's map. The dev spawn list follows the round. The round editor writes each round with its own count
of lines. The menu's scene for this level shows the same place. `docs/GAMEPLAY.md`'s controls and panels.

**Start from.** `td/ui/hud/RoundGrid.java`, `RoundRows.java`, `PathWaveRow.java`, `WaveHeading.java`, `LiveRoundView.java`,
`RoundStrip.java`, `StatusIcon.java` (`paintRounds`), `StatusSheetText.java`, `LevelCard.java`, `ResultsCard.java`,
`DevSpawnSection.java`, `td/dev/RoundCheck.java`, `RoundEditor.java`, `td/ui/menu/HiveScene.java`, `MenuScenes.java`;
`docs/UI.md` §4.

**As built.** The acts reach the panels as one plain value, `RoundActs` (`td.ui.hud`), made when a level is shown. The layer map
lets no menu scene read `td.ui.place`, so the place on the card and in the menu is a scene painted for it, as every finished
level's is: `HiveScene`, with `CombWall`, `CitySide` and `HiveTraffic`, in place of `CombScene`. It is seen from the front and
turns with the level; nothing in it waits for `HivePlace`. The results card's map needed no change: it draws `roads()`. An open
lane that sends nothing in a round has no row in the bottom panel, as on every level, and has its field in the wave panel.
Four lanes fit the bottom panel at the least window height; what gives way there is the Info pane, which scrolls. In the wave
panel only the lanes scroll, as they did with three.

**Owns.** `td.ui.hud`, `td.ui.menu`, `td.ui.sheet`, the dev panels' Swing.

**Briefs.** V16, V17.

**Checks.** Layout and wrapping math on plain values where it is new (T12). `jtd-run` shots of both panels in rounds 3, 7, 11
and 15 at the least window height and at the default; the strip at rounds 1, 10 and 11; the card beside the five others.

**Stop and report when** four lanes do not fit the least window height without a scroll bar or a smaller row.

### H. The rounds

**Scope.** `amber-hive.waves` only, and what the docs say of it: every round's counts, ranks, order and pay, to the request's
table of rounds and its rules below the table; the starting credits; the Grandmaster's power for this purse; the Warden's round
on a road an eighth shorter. `docs/CONTENT.md`, `docs/WAVE-SCRIPTS.md`, `docs/TUNING.md`, `docs/BALANCE.md`'s gates row,
`TODO.md` ("The late game is over-supplied" and the entries on the two bosses, where they name this level).

**Start from.** `docs/BALANCE.md` ("Which run a change needs", the gates, the room line), the request's "The rounds",
`review-game-design.md` in the scratchpad if it still exists, `docs/TUNING.md`, the skill `jtd-balance-tools`.

**Runs.** For this level only; none but the last over fifteen minutes; no `--full` of any tool.

| Run | When | Time | Proves |
|---|---|---|---|
| `WavePowerReport --levels hive` | after each edit of the file | half a minute | each round's need against its room, relative to the round before. It reads too high where roads share ground: no absolute verdict from it |
| `RoundBench --rounds hive/8,10,13,15,16` with the builds each gate asks for | when a gate's round changes | a minute or two | a gate asks what its row in the request says, and nothing cheaper passes it |
| `BossCheck --level hive --boss knight`, then `--boss warden` | once a best play is stored | minutes each | the two bosses' power for this level's purse |
| `PlayCheck --level hive --replay` | after each later edit | seconds | the level did not get harder |
| `PlayCheck --level hive --players best` | **once, at the end**, in the background, its error stream to a file | twenty minutes or more by the doc, to its end | the level can be cleared without a leak by a player that only tries; it stores the level's first best play |

**Checks.** The request's rules: a side road's first round is light: a defence that already stands at the join holds it, with no tower built for it alone; each side road carries its
round's main threat once; each hive enemy is met once at a low rank; fire does not carry the Swarming alone; no leak for the
best-effort player.

**Stop and report when** a gate cannot be both passable for the purse and closed to the cheaper answer; the Grandmaster's power
would have to change his fight, which this feature does not touch.

## 6. Reviews

| After | By | Against |
|---|---|---|
| A | the coordinator | 3.1 to 3.4, D1 to D4, T1 to T8, the two comparisons of the other levels; the invariant of 3.2 read in the code, not in the tests |
| B and C | the coordinator | B: 3.5 to 3.7, D5 to D7, no allocation per frame, the layer map. C: section 4's tables, the three bench checks, 128 cells |
| D | an Opus at high effort on the stills (`jtd-visual-polish`, step 5), given the request, V1 to V5 and the two concept stills, not the builder's reasons; the coordinator on the code | the briefs' "judged by" lines; rule 6 and the chevron's rule as measured |
| E | the same way, a fresh Opus | V6 to V11; the top row, the four covered places, a boss at each |
| F | a fresh Opus at high effort, on the films | V12 to V15, `docs/UI.md` "Alive between waves" and "Still while a wave is out" |
| G and H | the coordinator; G's shots are looked at once by the Opus that reviews F | G: the request's "The player never sees more than four open roads" and its two lines on the card and the strip. H: `docs/BALANCE.md`'s gates and the request's rules for the rounds |

✅ At most three rounds of fixes follow a review, the two final gates' too. Each round's fixes go to a fresh fixer and are checked by a fresh
reviewer, who gets the brief, the decisions, the findings to be fixed and the old beside the new, and opens no new matter of taste: a
finished agent is never woken for it. What the third round leaves goes into `TODO.md`; a defect of the rules, or what hides something
the player acts on, does not: it is fixed.

A finding has file and line, why it costs, the change, how to verify it and its size. Small ones the coordinator fixes; anything
larger goes back to a fresh builder.

## 7. Closing, and the final gates

By the coordinator, after every package is in:

1. `td.PerformanceHarness` (section 8, "Speed").
2. One live pass with `jtd-run` (section 8, "Live checks").
3. `TODO.md`: what review rounds left, each with **Where** and **Approach**; the request moves to `docs/features/shipped`, this
   plan to `docs/plans/shipped`, marked built.
4. ✅ **Gate 1: an Opus at high effort approves all graphics**: stills and films of both halves, every state of section 9,
   beside the three finished levels.
5. ✅ **Gate 2: a Fable at high effort that saw none of the work approves the whole software solution and object design**,
   against the request, this plan and its decision records, on the diff from `71c571367`.

## 8. Verification

### Tests that guard harm (ADR 0025)

Each on a definition built in the test; none names a built-in level.

| | Invariant | Where |
|---|---|---|
| T1 | The lanes in play are the lanes of the rounds past, after a wave is won, sent, skipped, jumped to in either direction, restarted and loaded; a level lost in an act's last round keeps that act | `GameEngineTest` |
| T2 | A wave restarted from its save replays tick for tick on either side of an act's beginning and of an opening | the save tests |
| T3 | A level is refused when a round names another count of scripts than lanes are open in it; a wave file with a line for a closed road, or one line short, is a fault that names its round | `LevelDefinitionTest`, `WaveFileTextTest` |
| T4 | A cell of any act's road or of a landmark is closed from the load on, and the set of closed cells is the same in every round | `LoadedLevelTest` or the builder's |
| T5 | A wall stands across an opening in its act and is gone when the next act begins; a save's breaches come back on the lanes of its round | the lane tests, the save tests |
| T6 | Two enemies with the same way left to the same exit have the same progress, whichever lane they came by; with one lane to an exit, progress is what it was | a test of `PathMotion` or `Lane` |
| T7 | A tower's rest heading on a cell is the same whichever round it is built in | a tower test |
| T8 | `fromRound` keeps the closed cells and the scripts of the rounds it keeps, and puts that round's lanes in play from its first round | `LevelDefinitionTest` |
| T9 | A walker on covered ground sorts between the piece's back and its front, and off it at its own row; a boss there sorts after the front | plain values, `td.ui.render`; the wiring once in `EnemyFrameBuilderTest` |
| T10 | Of two roads through the same cells only the one that runs the cover's way is under the piece; every road over a mouth's ground is inside it | plain values |
| T11 | A later lane's marks are left out only where it runs on an earlier lane's ground the same way; at a crossing both stay | plain values, the sketch's math |
| T12 | A round's rows and its text name the lanes open in that round and no other | plain values, `td.ui.hud` |

T9 and T12 guard what the player may know: an enemy or a boss not hidden, and no row that tells of a road that is closed. No test
for looks, draw order beyond T9, wording, or content. The bench's figures and "the other levels as they are" are proved by the
scratch comparisons of packages A and C, which are not kept.

### Live checks, once, at the end

Each names what no test can assert.

1. Both waves panels with four lanes at the least window height: nothing clipped, the tower info still readable. Swing layout.
2. The strip of rounds: two groups, the turn's mark, the hover's text in rounds 10 and 11. Painting and hover routing.
3. The turn in play: buy, sell and upgrade while the scene runs, and send round 11 in the middle of it. Input routing during a
   scene.
4. From round 12, restart the wave, then jump to round 9 and back to 14 from the dev panel: board and both panels show the right
   half each time, and the dev spawn list its lanes. Panel refresh on a round that changes lanes.
5. The round editor: change round 12, save, reload: three lines in the file. The editor's Swing to the file.
6. Point at and select an enemy under the bridge and one inside the amber; hover a tower of the top row before the skyline.
   Hit-testing under what is painted over it.
7. The level's card on the menu, its one line and its scene, beside the five others. Layout.

### Speed

`td.PerformanceHarness`, by the coordinator only, on the fast cores (`docs/TOOLING.md`, "Which run when").

| When | Run | Against |
|---|---|---|
| Before package A | `--store`; and `boss=warden --store` | the branch's base, `71c571367` |
| After A, after B | the short run | that base: tick and frame build no slower; a slower one gets a fix |
| After C | the short run, then `--store` again | the crowded boards now stand on The Coil, which has no motif and no sign: tick and frame build no slower than the first base; its paint becomes the new base |
| After E, after F | the short run; `boss=knight`; `boss=warden` | the short run against the base (the other boards got no slower); the two fights against the budget, and `boss=warden` against its base as the price of a finished ground, said in the commit |
| Before the last commit | `--full`, once, in the background | the budget |

"Between waves a calm board stays under half the paint limit" and "nothing slower in a wave" for this place are measured by the
speed check of `jtd-visual-polish` in packages D to F and confirmed by the two boss runs.

## 9. Art briefs

✅ The art direction is settled by the two concept stills; their known weak spots are the builders' to fix. Each brief says the
aim; shapes are the builder's.

**The palette.** The matters lie on one board at nearly one lightness, told apart by shape and hue: the hive brown or honey, the forest a
cool dark green, the open land a warm and lighter one, the mountains' foot grey. The stills are a draft: the built ground is richer in detail
than they are, by V18, and as calm.

| Matter | Tones |
|---|---|
| Floor | `#26190D` |
| Roads | bed and lighter middle: track `#2B1E11`, `#392918`; forest `#261B0F`, `#362716`; stony `#2A241C`, `#393127`; paving `#32291F` to `#3B3126`; over the comb `#2D2418`, `#35291C`, alive `#3B250B`, `#452E11` |
| River | `#0B1314`, `#121F21`, run `#182A2D`, glint `#22383B`; cliff `#1B1713` to `#302A21`; footbridge `#32251A` to `#3B2C1C`; ford stones `#36322A` |
| Grass | hollow `#1C200A`, flat `#20240C`, swells `#24290E` and `#292D10`; deserted `#1F1C15`, `#231F17`, `#27231A`, `#2B271D` |
| Fields | ploughed `#2C1E11`, green `#2C3512`, stubble `#322B12`, one ripe `#40340C` and `#4A3C10`; deserted all ashen |
| Stone at the mountains' foot | `#282725`, lit `#2C2B29`: hardly warmer than the peaks and off their lower tones |
| Hive, dead | `#271E14`, sunk `#20180F`, rim `#372F21`; no glow |
| Hive, alive | `#342007`, honey `#452800`, empty `#2E1A03`, rim `#523B12`; a soft glow round the amber only |
| Forest | `#12170E`, moss `#161D11` and `#1A2415`, trees `#28371C` and `#101D0D` |
| Village | roofs `#492E23` and `#392018`, one lit window `#C49548`; deserted `#342721` and `#261B17`, windows black |
| Pond | `#111B1C`, shine `#162425` |
| City | its own warm stone, `#26201C` to `#413B33`; windows lit once its gate is shut |
| Peaks, rubble | plain grey stone, `#20201F` to `#474745`, the summit `#585855`; those beyond the edge `#262524` and `#302F2E`, quieter |
| Meadow, village hive | `#2A270A`, under flowers `#342F0E`; deserted `#242013`, `#2C2716`; hive `#382A14` |

Rules that came with it: honey is a flat colour and never shines; no honey under a road; an open door is lit and a shut one is
not; one side of the board is alive at a time; one window and a door to the side on a house, or it makes a face; an uneven
shore, or the pond reads as a ring; the city is the heaviest thing on the board, five or six roofs at most; the lower opening is
sealed with a row of small capped cells; the tree at 8,9 is drawn low, since it reaches over a free cell.

| | Visual | It must say | Judged by | States |
|---|---|---|---|---|
| V1 | The relief of both halves | One place seen from above: a hive, a forest, a village, a city, a meadow, and which of the two sides lives | Beside the three finished levels on one sheet; squinted, ground and what stands are two bands; five flat tones a half; calm along every road | Siege, Swarming |
| V2 | The roads, open and closed | Each road is of its place, the city's the main one; closed: "a road runs here, and nobody comes by it now": a closed road's cells never look free, and never look open | A player asked where towers can stand points at no road cell; asked where enemies come from, at no closed road | open; closed by wax, by barricade and undergrowth, by cart, by rubble; the overgrown forest track, whose bed does not show |
| V3 | A side road about to open | Which way the next round comes, one building phase ahead | A still of rounds 3 and 4 side by side: the difference is found at a glance, without a ring or an arrow | closed, open, for each of the five side roads |
| V4 | The comb | Dead: dull and still, "as if dead". Alive: lit, full, the brood's home | Rule 6 on the lit honey's lightest tone and the chevron's 2.5:1 on it, measured; a tower and an enemy read on both | dead, alive |
| V5 | Village lanes, pond, meadow | People live here; none of it is a road or an area that acts | The lanes are never mistaken for a lane of the game; the pond is not a ring | Siege, Swarming |
| V6 | Houses, trees, peaks | Height and depth: each stands on its cell and hides what is behind it, no more | A tower behind and one before each kind read right; nothing reads as a face, a badge or a tower | houses lit, dark |
| V7 | The city, its wall and gate, and the skyline | The far, heavy place the Order comes from and the brood goes for. ✅ It rises over the board's top edge and gives the board depth | The city is the first thing the eye finds in the top right and the last thing it stays on; a boss, a bar and a top-row tower read before it at 1x; the strip is bare on the other levels | gate open and lit, shut; windows dark, lit; an enemy that leaks at the shut gate is seen to get through |
| V8 | The bridge | Two roads at two heights: over it and under it | A file under it is seen going in and coming out and is counted by its bars meanwhile; a Champion Golem passes under whole; a blast on it reads as on both roads | whole; rubble under the arch |
| V9 | The queen's chamber | The Warden's sealed amber, with the queen in it: the level's end in the Siege, its source in the Swarming | It is the Warden's amber at a glance and has no face; a boss comes out whole; no enemy fights inside it unseen for more than a cell | sealed and dull; open; glowing a little more each round from 14; dark and empty once the Warden is out |
| V10 | The village hive | A thing the villagers keep, which turns on them | From 13 a player expects something of it before its road opens in 14 | still, with a few bees; stirring; open |
| V11 | A boss's dark phase over this ground | The dark is the boss's, and the place stays readable in it | Both bosses' last phases over their half: lanes glow, scenery keeps the level's light, the amber does not compete with the Warden | Grandmaster in the Siege, Warden in the Swarming |
| V12 | Life in the Siege | The village lives and the hive lies dead. What lives: the light a window and an open door throw on the ground, coming and going; a ripple on the pond; a few bees as specks round the village hive; the gate's light on the road | A film of half a minute: one loud event at a time, seconds apart; nothing reads as an enemy or as something that acts; gone a second after the send, back after the clear | between waves; a wave out; from 13 the village hive stirs |
| V13 | Life in the Swarming | The hive lives and the village lies dark. What lives: cells of the comb filling and emptying, specks crossing the comb, the amber's glow on the ground breathing; in the village only grass and water move | The same film; the honey never shines; the bees of the place are never taken for the brood | between waves; a wave out; the amber's growth from 14; its dark once the Warden is out |
| V14 | The turn | "The Order is broken and the hive wakes": the barricade breaks, the gate shuts, the amber opens, life crosses from the village to the hive | One short scene, read at normal speed without a pause, that never holds an input. ⭐ After the Grandmaster's fall as the last kill, the light that returns is already the other half's; otherwise the ground spreads from the middle as every stage does | after his fall; after a remnant's; after a round cleared by hand; none on a load or a jump |
| V15 | The level won | The village is safe: its windows light again, the city's too | A still and the film's last seconds | won |
| V16 | The strip of rounds and the waves panels | The level has two parts and where the turn is; which roads the next round uses | The turn is found on the strip without the hover; four lanes read at the least height | rounds 1, 10, 11, 16 |
| V17 | The card and the menu's scene | "This level turns", before the first purchase, and the same place as the board | Beside the five other cards; the line fits and is read first | |
| V18 | ✅ Details on the ground | Who lives here and what became of them: small flat things, each with a story and a silhouette of its own, in few tones; never texture or speckle | The first look is as calm as before, the second finds something new; densest inside a region and round what stands, sparse along a road; nothing reads as an enemy, a tower, a pickup, a zone or a cell that is taken; the comb is no lighter | Siege; Swarming: the same things tended or left behind |

## 10. Risks

| Risk | What holds it |
|---|---|
| A reader of lanes that outlives its round (remains, a meter, the results sheet) meets other lanes after the turn | Package A lists every reader that holds a lane index past a round; the invariant test jumps across the turn with bodies on the ground |
| Package A is large and touches the tools' Java | It has no content and two byte-for-byte comparisons of the other levels; its stop rules name the cases |
| Thirty scenery draws and a place's paint cost more than the budget | Kept pictures per state, draws built once a stage; measured after E and F; what stands may thin to fewer pieces before anything else is cut |
| A hidden walker reads as a missing one | Bars stay signals; a cover is about a cell; the bridge's arch faces the viewer; Opus reviews the four covered places with a boss at each |
| Rule 6 and the chevron's rule on the lit honey were not measured by the concept | `LookChecks` in package D, with a stop rule |
| The wave report reads too high on shared roads, so its need is no verdict | The rounds are judged relatively, gate by gate on `RoundBench`; the long play and the owner's play close it |
| The Coil drifts from what the benches measured | Three row-for-row checks in package C; nothing else may edit `CoilLevel` or `coil.waves` |
| The concept's scratch source is in a temporary folder | The coordinator keeps it until package E is in; the two stills are in the repository |
| "The light comes back swapped" fights the rule that a coming stage waits for the dark | It is ⭐ with a stated fallback, the ordinary spread |
| A player in code places for one act and plays the other | A survey per set of lanes in play, in package A; `PlayCheck`'s per-round log shows where it placed |

## 11. For the owner

None. The long play may run to its end, once, after the last edit of the rounds: it is the only run that proves "no leak" for the whole level, and it
stores the best play that `BossCheck` and every later `--replay` need.

## 12. Not checked while planning

- Nothing was built or run but a scratch count of cells: no `mvn verify`, no test, no balance tool, no harness, no render.
- The side panels with four lanes were computed from constants by a gathering agent (give or take 20 px), not rendered.
- Line numbers and behaviours in the two gathering agents' reports were not opened again by the planner, but for those in
  section 2 without that note.
- How `GroundMoods` and a boss's dark interplay at the moment of the turn was read in the comments, not traced.
- The menu's scenes, `LevelCard` and `HarnessLoadout` were read at their heads only.
- Whether `SearchingPlayer` and `BoardSurvey` can take a survey per set of lanes without a new cost per round.
- Whether every enemy the table of rounds names exists at the rank it asks for.
- Which level the harness's `boss=knight` plays today, and so whether its base compares; whether `--store` takes `boss=`.
- Where the sound script of the Warden's sealing lives and what it needs of her road.
