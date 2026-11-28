# Known gaps, future work and feature ideas

All the work still open, in one place. The source carries no inline `TODO`; a gap is an entry here.

- **A known gap** is a section under its area with **Where** and **Approach**. Closing it deletes the entry.
- **A feature idea** is one line under "Feature ideas": what it is for and where it stands, with a link to its
  brainstorm or feature request once one exists. It leaves the list when its feature request ships.

## Feature ideas

- **An enemy in the fire as a silhouette** (`docs/features/shipped/FEATURE-board-draw-layers.md`, "Still wanted"):
  an enemy deep in a burning ground darkens to a silhouette among the flames. Not started.
- **Balance after the next-gen towers** (`docs/features/FEATURE-balance-after-next-gen-towers.md`): the second pass,
  played by the built towers: the game's absolute difficulty, the floor and ceiling in play, lives, the bosses.
  Request written; the towers are built.
- **The White tower** (`docs/features/shipped/FEATURE-tower-visual-polish.md`): a third Aerie identity, pure and white; its
  look (`TowerLook.WHITE`, eagles for birds) comes with the visual polish, unused on purpose. It needs a name, a node
  and a missile of its own. Idea only.
- **Call-to-arms banner**: wherever an enemy will call reinforcements (a Relay, a Knight boss, a Keeper), a banner on
  the board, clickable for what will come and when, with a bar to the next call and a count of the calls left.
  Idea only.

- **A tenacity debuff**: a debuff that lowers tenacity; it lengthens every debuff applied afterwards and multiplies
  pool damage, so it belongs on a crowd-control tower, with small per-stack values. Idea only.

## Feature request implementation order

The tower rework, in this order (each needs the ones before it):

1. `FEATURE-tower-progression.md` (implemented): Attune -> Awaken -> Transcendent, level IV,
   the extra head node, two special slots, the exclusive-choice mark, price rules.
2. `FEATURE-xp-and-purpose-gates.md` (implemented): XP from bounty and one purpose gate per tower
   replace kill and damage gates.
3. `FEATURE-sniper-and-sonar.md` (implemented): crit per tower, the hit / periodic rule, the
   first debuffs and the effect rules every tower follows.
4. `FEATURE-splash-stormcaller-and-hexer.md` (implemented): Dazed and the hex pool.
5. `FEATURE-pulse-and-seeker.md` (implemented): Silenced, Anchored, Unraveled, Brittle, the nest.
6. `FEATURE-ground-zones-mortar-and-cinder.md` (implemented): ground zones, the Mortar and the Cinder, and
   the fire-and-ice rules.
7. `FEATURE-aura-and-balance-pass.md` (implemented, except the repricing): the Aura, harness pricing, display
   names, the README.

`FEATURE-balance-verification.md` (first version implemented): headless players, a tower lab and a
balance report with a check for one change, to tune the placeholder entries below with. Its first
findings are in the doc.

`FEATURE-obelisk-support-role.md` (implemented, except the levels' retune; see Levels below): the Obelisk is a
support tower, and the balance tools price support. Its tree is being rebuilt as a kill box:
`FEATURE-obelisk-kill-box.md`.

`FEATURE-curly-path-retune.md` (implemented, but for the anti-sustain check; see Tower features): Curly Path's
eighteen waves rebuilt around five signature checks and the Warden, with the tools to prove each check. The level has
since been reworked into The Amber Hive, with waves of its own.

`docs/plans/shipped/stat-driven-buffs.md` (phases 1 to 9) and `FEATURE-agility-and-dodge.md` are implemented.

Every earlier feature request has shipped (see each doc's own status line) except the draft
`FEATURE-effect-interactions.md`, whose scope has landed in part (vulnerable, poison, revealed,
freeze-burn, universal freeze diminishing returns) and is closed out in its own status line.

Implemented, for reference: `FEATURE-enemy-spawn-types.md`, `FEATURE-multiple-enemy-paths.md`,
`FEATURE-playtesting-and-balance-tooling.md`, `FEATURE-enemy-rank-system.md`,
`FEATURE-effect-visuals.md`, `FEATURE-tower-upgrades.md`, `FEATURE-critical-damage.md`,
`FEATURE-damage-types-and-projectiles.md`, `FEATURE-enemy-traits-and-effects.md`,
`FEATURE-wave-preview-cleanup.md`, `FEATURE-effect-diminishing-returns.md`,
`FEATURE-tower-upgrade-trees.md`.

## Architecture and correctness

### The zones loadout is over budget in the frame build and the paint

**Where:** `td.PerformanceHarness zones` reports a frame-build allocation p99 of about 540-546 KB against 512 KB and
a paint p99 of about 11 ms against 10 ms (measured at `c687a965`; the allocation read 517 KB before), so the harness
fails in that loadout. The default loadout stays within budget.
**Approach:** profile it with `--jfr`, find what the zone frames allocate per disc (`ZoneFrameBuilder`,
`ZoneOutlineTracer`) and build those without a copy per frame; for the paint, see what of the zone patches and the
flames is painted live rather than kept (`KeptPatches`, `Stamps`).

Findings from the architecture audits of 2026-09-17, highest-severity first. The threading
group and the external audit's critical/high/moderate findings have landed; what remains is
listed below.

### A command queue would make the simulation a true single writer

Not a defect - an option, recorded with the condition that would make it worth taking.

Every mutation originating on the EDT (placing or selling a tower, buying an upgrade path or
downgrading one, loading a level, requesting a wave) currently reaches the simulation by one of three ad-hoc
routes: a volatile flag `doTick` consumes (`requestNextWave`), direct mutation under a stopped
loop (`loadLevel`), or direct mutation while the loop runs (tower placement). Each is
individually safe, but there are three of them, and the third is why `AbstractTower`,
`Cell` and `GameWorld` all carry publication rules of their own. A downgrade already hands
what the tower holds for a removed node to the tick thread (`AbstractTower.removedSinceTick`).

The second route is now genuinely guaranteed rather than best-effort: `GameLoop.stop()` joins
without bound and `TowerDefense.stopLoopThen` runs it off the EDT, so `loadLevel` provably has
no tick in flight. The third is the one a queue would still replace.

A single `ConcurrentLinkedQueue<Runnable>` drained at the top of `doTick` would replace all
three: the simulation thread becomes the only writer, most of the volatile markers become
unnecessary, and every mutation lands on a deterministic tick boundary.

- **Where:** `td.GameEngine.doTick`, `td.TowerPlacement`, `td.TowerDefense`'s listeners.
- **Why not yet:** buying a tower deducts credits and reports success synchronously, and the
  UI uses that answer immediately. Through a queue, click feedback waits for the next tick -
  up to 50ms at normal speed, and unbounded while paused, where the queue never drains. That
  needs optimistic UI or a second synchronous path for purchases, which puts two mechanisms
  back.
- **The trigger:** recording live play. Headless runs already replay exactly from an action log
  (`td.balance.ScriptedPlayer`), since they have one thread; a person's session cannot be recorded
  the same way while the EDT mutates the world directly. If recorded human sessions become a goal,
  this stops being indirection and starts being the feature - do it then, and not before.

### `Tower` is a forty-method interface

`CLAUDE.md`'s code style asks for interfaces of one to five methods. `Tower` has over forty:
identity, position, rendering, selection, economy, damage accounting, upgrade paths and buff
contribution, all on one type. It is what every consumer depends on, so every consumer depends
on all of it — `PanelTowerInfo` wants the upgrade and accounting half, `BoardRenderer` wants
position and the visitor, `AuraTower` wants position and type.

- **Where:** `td.tower.Tower`, and its consumers in `td.ui` and `td.tower`.
- **Approach:** split along the lines the consumers already use rather than inventing a
  taxonomy — most likely a small `TowerView` (position, type, range, visitor) that rendering
  and targeting take, leaving the mutating lifecycle on `Tower`. Do it when a consumer is
  actually hurt by the width, not as a tidying exercise: a wide interface with one
  implementation hierarchy costs far less than a wrong split.

### `HitReceiver` is a wide interface too

`HitReceiver` carries everything a hit, an effect or a tower's hit bonus asks of an enemy.

- **Where:** `td.enemy.HitReceiver` (and `FakeEnemyMob`).
- **Approach:** as for `Tower`: split along the lines its consumers already use (a hit, an effect, a
  query a bonus reads) when one is actually hurt by the width.

### `td.util` mixes leaves and the world

`td.util` holds small leaf helpers beside `GameWorld` and `GameHost`, so importing a helper looks the
same as depending on the whole world.

- **Where:** `td.util`.
- **Approach:** split it into leaves and a `td.world` package. Almost every package imports it, so do it
  only together with a full layer map of the packages, which has been decided against for now.

### Path geometry lives in `td.wave`

`Vec2`, `Point`, the `Path*` types, `ArcLengthPath` and the smoothing are geometry, not wave scripts,
yet everything that moves along a path imports `td.wave` for them.

- **Where:** `td.wave`.
- **Approach:** move them into a geometry package. About 70 files import them, so do it only with the
  same layer map.

### `EnemyMob`/`Tower`/`Projectile` use Visitor, not a sealed type + switch

Sealing would drop the `accept()` methods and the visitor interfaces, but `permits` cannot name
test classes, so the hand-written `EnemyMob` and `AbstractTower` fakes would stop compiling.

- **Where:** `EnemyMobVisitor`, `TowerVisitor`, `ProjectileVisitor` and their `td.ui` frame
  builders.
- **Approach:** only if the fakes go away first (tests built on real mobs/towers from
  `td.fixtures`). `Projectile` has no fakes but alone would leave two dispatch styles.
- **Where the visitor is still a cast:** `DevControls` (observing, clearing effects, healing) and the balance
  tools' `RunRecorder` and `TowerWorkTally` (definition id, abilities cast) visit an `EnemyMob` only to reach
  `DefinedEnemyMob`. Each needs the real mob, not a query every mob should answer, so they stay until sealing.

### Nothing finds production code that only tests call

The build has no dead-code check, and IntelliJ's on-the-fly inspection counts a test's call as a use, so
a method only its own test calls looks alive.

- **Where:** the whole of `src/main/java`.
- **Approach:** to find such members, run IntelliJ's
  whole-project inspection *Unused declaration* with its entry point option "When entry points are in test sources, mark callees as used" unchecked; most of what
  it lists are read-only seams tests watch a tower through (`getSplashRadius`, `spotOf`), which stay.

## Design follow-ups, each done with the change that touches it

From the design review (`docs/plans/shipped/design-review/README.md`, section 7.4; the F labels are its).
Each entry names its trigger: do it in the same work, as its own commits, not before.

### A board look is a switch in the painter, not a table row (ADR 0018)

**Trigger:** the next change to a marker's, a zone's or a tower effect's look. (Design review F16-A.) Enemy
bodies and towers are done: `EnemyLook`/`EnemyLooks` and `TowerLook`/`TowerLooks` are the pattern to follow.

`td.ui.render.Palette` is still one flat enum for every other look: markers, zones, beams and projectiles,
terms, interface colours. `Java2DFrameRenderer.colorFor` maps every constant to a colour, and the shape
switches cover only their own slice of the enum (`paintZoneDetail` with a `default` that draws nothing), so
every look change edits the painter.

- **Where:** `Palette`; `Java2DFrameRenderer` (`colorFor` and the per-slice switches); the draw records
  that carry a `Palette` (`BeamDraw`, `CannonballDraw` and others in `td.ui.render`);
  the frame builders that choose one (`EnemyFrameBuilder.markerPaletteFor`, `TowerEffectFrameBuilder`,
  `ProjectileFrameBuilder`, `ZoneFrameBuilder`).
- **Approach:** ADR 0018 is the decision; read it first. One role per commit, markers first:
  1. An AWT-free role enum in `td.ui.render`, one constant per look.
  2. A table in `td.ui`: an `EnumMap` from role to its colour and shapes, built once, that throws
     `IllegalStateException` naming any role without a row when the class loads.
  3. The draw record's field changes from `Palette` to the role, with the frame builder that sets it.
  4. The painter looks the row up. That role's `Palette` constants, its `colorFor` cases and its
     shape switch go; a colour text also uses stays a `Palette` tone whose `colorFor` case reads the row,
     as the tower tones do.
  5. `mvn verify`, a `PreviewBoard` render of the same scene before and after, and
     `td.PerformanceHarness` (draw records and builders change).

  When `Palette` holds only interface tones, update `ui/CLAUDE.md` (the colour rule and the exhaustive-switch
  list) and `effect/CLAUDE.md` ("Adding a kind", step 4) in the commit that makes their lines false.

### An attack can read the stats its shot already spent

**Trigger:** the next change to the Obelisk's field. (Design review F15b.)

`AbstractTower.beginShot()` spends the tower's next-shot charges (a `TowerStatus` granted with
`grantStatus`, such as a primed round), republishes the live stats without them, and returns the
`TowerStats` the attack should use. The Sniper's bullet, the Mortar's shell, the Burst's stone and the Aerie's missile
carry those stats to where they land, and the Scorcher keeps its stream's; the Obelisk's field
still reads the live stats (`damageCurrent()`, `stats()`), which is right only while no charge was
spent. Only the Sniper and the Burst grant themselves charges today, so nothing is lost in play yet.

- **Where:** the caller of `AbstractTower.beginShot` in `PulseTower`.
- **Approach:** as the Sniper's `Bullet` and the Mortar's `Shell` do: what the field deals keeps the
  `TowerStats` its shot began with, with a test first on the model of
  `MortarTowerTest.aShellLandsWithTheStatsItWasFiredWithThoughTheChargeItSpentIsGone`.

### A tower's price is recorded by a constructor duty

**Trigger:** the next change to the leaf towers' constructors.

`AbstractTower`'s constructor reads `TowerRoster.priceOf`, which grows with each copy on the board, so
a tower must be built after its price is charged and before `TowerRoster.add`. Only `createTower`'s
Javadoc says so; `TowerPlacement` keeps the order by hand.

- **Where:** `TowerFactory.createTower`, `AbstractTower`'s constructor (the price field),
  `TowerPlacement`'s place branch.
- **Approach:** when a change touches the leaf constructors anyway: pass the price paid into `createTower`,
  so the order can't be got wrong (the toolbar's preview passes the list price). That also lets a tower
  rebuilt from a save be built at its saved price, so `AbstractTower.price` can be `final` again and
  `restore(TowerRecord)` stops setting it. Tests build towers with `new` in about 200 places: route them
  through a `TowerFixtures` factory first, so the new parameter lands in one place.

### A tower's fight state is written twice and reset by hand

**Trigger:** each tower's turn in the next-gen bundle (`FEATURE-next-gen.md`), which edits its leaf class anyway.

A leaf tower's fight state (its `FireClock`, targets, counters, stores) starts in its field initialisers
and is set again, to the same values, in `endFight()`. Only `tower/CLAUDE.md` says that a new field a
fight changes resets there, so a field that misses it carries one wave into the next.

- **Where:** the leaf towers' fight fields and `endFight()` overrides; the rule in `tower/CLAUDE.md`.
- **Approach:** gather each leaf's fight fields into a small `*Fight` holder that its constructor and
  `endFight()` both build with `new`, so a new fight field is reset by being in it. Delete the
  `tower/CLAUDE.md` rule once every leaf has one.

### A cache kept until what it was worked out for changes is written six ways

Each keeps the last answer with the key it was worked out for and works it out again when the key moves: by identity
(`AbstractTower.offeredUpgrades`, `cachedForUpgrades`, `AuraTower.spec`) or by equality (`MortarTower.loadableKinds`,
`shellChances`), behind a `volatile`, some with `null` for "none yet".

- **Where:** those five methods and their record holders (`OfferedUpgrades`, `InspectionCache`, `FoldedSpec`,
  `LoadableKinds`, `ShellOdds`).
- **Approach:** one small holder (the key, the value, one `volatile`) with `get(key, compute)`, the key compared as
  each site does now; `AbstractTower`'s `null` goes with it.

### Ability radii are in pixels, the rest of the engine in cells

`RadiusTarget`, the radii a cast reaches and the aura rings drawn from them are pixels, while zones, towers and the
text that describes them speak in cells, so every ability radius is divided by the cell size wherever it is shown.

- **Where:** `RadiusTarget`, the `RadiusTarget(...)` call sites in the enemy and level classes, `AbilityText`,
  `EnemyDefinition.supportAura` and what reads it.
- **Approach:** make `RadiusTarget` take cells and convert once where the mob measures distance, then let the
  compiler find every call site; no save or wave-script format holds a radius.

### The round tables undercount a cheap build once a higher tier's bonus is open

`TowerRounds` picks a round's best defence from builds the bench measured at their own top tier, so a build of tier
0 still counts without tier I's free bonus in a round whose XP has opened tier I. Harmless while no tower sets a tier
bonus; once one does, the Rounds tables read early cheap defences too low.

- **Where:** `TowerRounds.best`, `TowerBench.buildsOf` (each build's `xp`).
- **Approach:** have the bench measure each stage's whole build at every higher tier's XP as well (one more row per
  stage and tier), and let `best` take the row at the round's open tier.

### Brittle, Mark, Charge and Unravel are dead content

`BRITTLE`, `MARKED`, `CHARGED` and `UNRAVELED` are effect kinds with rules, sentences, pictograms and tests, but no
built-in tower, node or enemy ability applies them; only the dev panel and tests reach them.

- **Where:** `EffectKind` rows `BRITTLE`, `MARKED`, `CHARGED`, `UNRAVELED`; `Effect.brittle`, `Effect.marked`,
  `Effect.charged`, `Effect.unraveled`, `StackingDebuff.UNRAVELED`; `ProcPayload.Charge`; `DevEffects`.
- **Approach:** Unravel gets its source in the next feature; keep it. Give the other three a source (a node, a proc
  or an ability) when their tower is next reworked, or delete the kind with its sentence, pictogram and tests; do not
  leave a kind half-wired once it has a source.

## Levels

### Only Iron Crossing is tuned on the measured towers

Iron Crossing's waves and starting credits follow the room line on the yardstick of measured towers
(`docs/BALANCE.md`). The other five levels were tuned against the paper reference tower that yardstick replaced:
measured, their banks are two to six times what their rounds need, their first rounds leave credits for seven or
more towers, and their bosses' rounds stand far under their lines (the Warden, The Labyrinth's long rounds, The
Rift's lone walker).

- **Where:** the wave scripts, starting credits and clear bonuses in `td.level.*Level` other than
  `IronCrossingLevel`; `WardenEnemy`, `StormTwinsEnemy`, `KeeperEnemy` and the other bosses' numbers.
- **Approach:** per level, `WavePowerReport --levels <it>` and the targets in `docs/BALANCE.md`: cut the starting
  credits to about 1.4 times the first round's need, raise ranks in place of counts until room follows 1.4 down to
  1.0, drop the clear bonuses the line no longer needs; then the play check.

### Iron Crossing pays about twice what its late rounds ask

The play check's best effort clears the level with no leak and has 733 of the 1990 credits paid before the last
round unspent as it starts (37%; the slack verdict warns over 5%). Its idle credits by round: 30 39 32 39 59 56 43,
then 181 275 363 620 757 283 605 733. Rounds 1 to 7 take what the level has paid (round 7, two Veteran Ghosts on the
rush lane, is held only after an earlier round is replayed); rounds 8 to 15 do not. The wave stage's yardstick
overstates the need there about twofold (2325 at round 15 against 1257 spent in the whole play): it buys average
towers that serve one lane, and the play buys counters, stands them where the lanes cross and puts 71% into
upgrades. Not done with the play check because the enemies' higher ranks are to be retuned first, which moves
every round's strength.

- **Where:** `IronCrossingLevel` rounds 8 to 15; the room line in `docs/BALANCE.md` ("The targets");
  `WavePowerReport` (the line the `even` column follows); `PlayCheck.slackVerdict` is the judge.
- **Approach:** after the enemy retune below, harder for the same pay: rank (Veteran to Elite) and affixes
  (warding, armored, steadfast, unstoppable) in place of counts, about 1.6 to 1.8 times the strength of rounds 8
  to 15 as they stand. Loop `WavePowerReport --levels iron`, then `PlayCheck --players best --verbose`, until the
  best effort still clears with no leak and its `idle` column stays under about 0.1 from round 8 on and under 0.05
  at the last round. Then set the room line to what those rounds measure (about 1.4 falling to about 0.55, not to
  1.0), and run the full `PlayCheck`: bare towers and every single tower must still lose. The Mortar alone loses
  only in round 10 on three leaks, so watch it first.

### The rank retune has not reached the tower sheets

Every ladder and level enemy now gives its higher ranks stronger stats, traits and abilities, and `EnemyPowerReport`
and `WavePowerReport` were rerun on it; the sheets downstream were not. The tower bench's defence scenarios are
Veteran Knights, Juggernauts, Templars, Ghosts and Runners, so tower worths and prices are measured against the old
enemies. The Warden, the Keeper of Hours and Talos were left as they were.

- **Where:** `TowerBench`, `TowerReport`, `TowerPriceWriter`, `PlayCheck`; the Warden in `WardenEnemy`, the Keeper in
  `KeeperEnemy`, Talos in `LabyrinthLevel`.
- **Approach:** run the pipeline in order (`TowerBench`, `TowerReport`, `TowerPriceWriter`, then `WavePowerReport`
  and `PlayCheck`) and read what moved. For a boss, change it and run `EnemyPowerReport --kinds <it>`; the verdict
  only asks that it not fall below the Walker of its rank, and its bounty is written against `fair`, under it.

### A round always pays its full bounty

A level's last round pays for nothing: no round is left to spend it on. A wave should take a pay ratio (1 by
default, 0 for nothing) that scales the bounty of its kills, for the last round to use.

- **Where:** `WaveDefinition` (beside `withClearBonus`), where a kill's bounty is paid in the engine (the playtest
  rules' bounty percent already scales it for a whole play), the wave preview's pay line, `WavePowerReport`'s
  `bounty` and `pays`, the save format if a round's pay is stored.
- **Approach:** `WaveDefinition.withPay(ratio)`; the engine multiplies a kill's bounty by its wave's ratio, spawns
  included; the preview shows the scaled pay. It changes no verdict by itself: the play check already leaves the
  last round's pay out of the slack, and the credits idle before the last round were paid by rounds 8 to 14, not
  by the last one, so it does not replace the entry above.

### The level-select screen fits six levels

Every card sits in one row, because a second row leaves a card too little height at the menu's size for its preview,
name, description and stats; a seventh level would make each card too narrow for its stats.

- **Where:** `td.ui.PanelLevelSelect` (`CARDS_PER_ROW`), `td.TowerDefense` (`MENU_WIDTH`, `MENU_HEIGHT`)
- **Approach:** past six, page the row with `HudButton` arrows (and the digit keys moving the page), or switch to a
  list of one-line rows - preview thumbnail, name, stats - with the description in the hovered row only.

### Only a Java-code level catalog exists

`LevelCatalog` is the abstraction levels are meant to be sourced through, but `BuiltInLevelCatalog` (levels defined as
Java code, e.g. `LevelDefinition` constants built from a hand-authored `List<Point>` of corners) is the only
implementation. There is no way to add or edit a level without a code change and a rebuild.

- **Where:** `td.level.LevelCatalog`, `td.level.BuiltInLevelCatalog`
- **Approach:** add a `FileLevelCatalog implements LevelCatalog` that parses level files (format TBD — JSON is the
  obvious choice given `LevelDefinition`'s shape) from a resources or config directory into `LevelDefinition`s. A
  malformed level file should throw `td.util.GameStartupException`, which `Main` already catches as the one
  fatal-startup boundary, rather than adding a second error-handling path.

## Tower features

### A tier's paid unlock is still in the upgrade tree

Every gate opens on XP alone (`UpgradeTreeCatalogueTest` holds the built-in trees to it) and the Upgrades panel has
no place for a price at a gate, but the tree can still make a paid tier's unlock node.

- **Where:** `UpgradeTier.unlockPrice`, `UpgradeTree` (`unlockOf`, `isPaidOpen`, `isUnlock`, `unlocksHeld`),
  `PathPlanner`, `UpgradeOffer`, `TowerBench`, and the tests built on
  `TierTrees.PAID_TIERS`.
- **Approach:** delete the unlock with the next change to tier gates, moving `TierTrees` to standard tiers; or, if a
  paid gate comes back, give the panel's floor strip a pay button.

### Coated Shells may be meant for the Normals behind a payload, not every Normal

With Coated Shells every Normal shell carries the loaded payload, and the magazine bands every Normal to match. A
narrower rule, a Normal carrying it only when it follows a payload shell in the magazine, may read better: the band
would then tell shells apart rather than mark them all. It would weaken the node, which was priced on every Normal
carrying.

- **Where:** `MortarTower.carriedPayload` (the rule, read at firing, at impact and for `profileOf`),
  `TowerSheetText.magazineLines` (which slots are banded).
- **Approach:** measure first: the node's worth under each rule with the tuning harnesses, at today's price. Change the
  rule only if the narrower one is still worth its price or the price moves with it; the carry then follows the
  shell, decided when it is drawn, so the pane and the shot agree.

### The Obelisk's smallest cues are not drawn

The feature doc's look has three cues the board does not show yet: a thin ripple from an enemy each time it gains a
stack of Toll, a small flash on an enemy the Sundial's shadow hits (larger inside an Umbra field), and Deep Toll's
rune glowing hotter while it holds an enemy past a plain field's Toll. The stone, its field, the veil, the knell and
the Toll ring all draw.

- **Where:** `td.ui.EnemyFrameBuilder` (the Toll ring), `td.ui.TowerEffectFrameBuilder.visitPulseTower`,
  `td.ui.TowerSpriteFrameBuilder.poseOf(PulseTower, int)`, `td.ui.TowerFoundations.obelisk`.
- **Approach:** the ripple and the flash follow the timed-visual idiom: the enemy records the tick it last gained a
  stack and the tower the tick and place of each shadow hit, answered as an `OptionalInt`; Deep Toll's glow is a
  `TowerCue` the pose sends when the tower's `PulseSpec.deepToll()` and the field holds an enemy past the plain cap.

### Dragon's Breath streams in the Scorcher's own cone

The feature doc draws Dragon's Breath as a cone a third as wide and half again as long, with a short breath between
streams; the node lengthens the stream and shortens the reload, but the cone it pours into and the one drawn are the
tower's own.

- **Where:** `td.tower.cinder.DragonsBreathMechanic`, `CinderTower.halfWidthRadians` and its reach,
  `td.ui.TowerEffectFrameBuilder.streamTongues`.
- **Approach:** a cone and reach factor on `CinderSpec` from the mechanic, read by the cone test and the stream's
  look alike, so what is drawn is what pours; then measure it again with `TowerBench --towers cinder`, since a narrower
  cone reaches fewer enemies.

### Heatstroke's threshold is a hidden number

Heatstroke dazes an enemy whose burn holds 80 fuel, a number picked on the bench (it leads single targets and bosses there) that the player can't read off the board.

- **Where:** `td.tower.cinder.HeatstrokeMechanic.HOT_FUEL_POINTS` and its sentence.
- **Approach:** mark the threshold on the burn bar the player already sees, or move it to a fuel the bar shows (a full bar is 400),
  and re-measure Heatstroke on the bench.

### Effect duration has no source and reaches only some effects

Nothing gives a tower the `EFFECT_DURATION` stat: no node, emission, status or dev grant raises or lowers it from its
base of 100%, and `TowerModifiers.effectDuration` has no caller. Yet `AbstractTower.applyEffect` scales every effect
by it, so the first thing to grant it would quietly lengthen far more than intended. It stretches every timed effect
and every share (Crack, Singe, Expose, Vulnerable, a heal, a shield). It never reaches a pool, which lasts as long as
its fuel, nor a shared count (Sunder, Scorch, Toll and the rest), whose 5 s hold and fade step are the same for every
source. The info pane still shows the row on a tower that applies only those.

- **Where:** `AbstractTower.applyEffect`, `TowerStat.EFFECT_DURATION`, `TowerModifiers.effectDuration`,
  `td.tower.TowerStatRow`'s Effect duration row.
- **Approach:** decide what the stat is for before anything grants it: which modes it lengthens (timed and shares
  only, or a pool's fuel too, through `withFuelScaledBy`), and hide the row on a tower whose effects it never
  reaches. If nothing should grant it, delete the stat and its row.

### No tower denies heals or shields along a whole lane

No wave needs anti-sustain yet. On The Amber Hive (8 seeds) the strong player brings no anti-sustain node to the Brood
Nurse waves 11, 12 and 15 and does not leak heavily on them, and removing other roles matters far more on the wave
where it does lose: denied anti-sustain it leaks heavily on wave 16 in 5 seeds of 8 against 4 with nothing denied,
and denied single-target, area or anti-physical in all 8. Those leaks are mostly Drones and the Warden, not Nurses.
This shows the waves can be beaten without it, not that denial is weak: those players never priced denial, and a free
Dead Zone Obelisk could not show a gain on waves that already hold. Both measures were taken with the retired balance
report.

The earlier measure on the old Curly Path, before the restoration rework: Dead Zone was on an enemy for about 140
enemy-ticks against 1,100 under heals, since it works only inside its field. The answers are either local (a field) or
hit-by-hit (EMP, Nullifier), and raw damage beat a heal-heavy wave sooner than any of them.

- **Where:** `PulseTower`'s Ward (`WardMechanic`, Silence in its field), the Hexer's Blight and
  Backlash, `CauterizeMechanic`, `EmpPayload`, the Nullifier.
- **Approach:** decide first whether any wave should require it. If one should, a design pass: one answer that reaches
  a stretch of path wide enough to matter, then prove it on that wave with `PlayCheck` (`docs/BALANCE.md`). The wave
  has to pressure the best player, or the answer has nothing to improve. Iron Crossing and The Last Hour's Rewind are
  not measured.

### Upgrade-tree node numbers are unbalanced placeholders

Every tower's `UpgradeNode`s carry real prices and stat bonuses, but none of them have been played
against actual waves. Prices are each node's own; the stat bonuses still follow the placeholder rule of the
first trees (an unquantified "+X" in the source doc became +25%, an unquantified crit bonus +10%). The tiers' XP and
unlock price (`UpgradeTier.standard()`) are a first guess, not checked against play.
Feature 7's balance pass sets the final numbers.

- **Where:** `UpgradeTier.standard()`, and the `private static final UpgradeNode` constants in every
  leaf under `td.tower` (`SniperTower`/`SplashTower`/`PulseTower`/`MortarTower`/`SeekerTower`/
  `CinderTower`/`AuraTower`).
- **Approach:** play each of the built-in levels with every node bought at least once, and adjust price and stat-bonus
  values until each node feels like a meaningful, roughly-comparable-in-power choice rather than
  a strictly-better-or-worse one. No code or architecture change needed — every number here is already a named
  constant, not embedded in logic. `TowerBench` and `TowerReport` (each node's worth, fair price and verdict) and the
  dev panel (`README.md`) make this cheap to actually do.

### The Mortar's, Scorcher's and zones' numbers are unbalanced placeholders

The Mortar's prices, damage, cooldowns, radii and node bonuses come from
`FEATURE-ground-zones-mortar-and-cinder.md`, and the numbers that doc leaves open were chosen to be
plausible, not tuned: a zone's radius, length and pulse (twice a second), tar's 40% slow and poison
pulse, frost's chill and the 2 s before it freezes, fallout's Sickened stacks, each shell kind's own points
past a Normal and the Heavy's, how much a Heavy's bleed does, the magazine's weights, each shell kind's flight speed, a
Volley's gap, reload and spacing, and the nuke's flash. Nothing has been played against waves, and the Mortar's slow shell is untested against fast
enemies.

The Scorcher's numbers were weighed on paper (`shipped/FEATURE-next-gen-cinder-tower.md`), never played: its Flame, stream,
reload, cone and range, each node's bonus and price, the Core's width and share, Heatstroke's threshold, reach and
share, Meltdown's share a point and Thermal Shock's bonus. So were the pool rule every burn, poison and Soulfire
follows (100 fuel in 1.75 s, pulses four times a second) and the fuel the Mortar's ground and the Blight now give,
each set to what one application dealt under the old decaying rule.

- **Where:** the `private static final` constants in `MortarTower`, `CinderTower`, `td.zone.Zone`,
  `td.zone.ZoneEffects`, `td.tower.mortar.ShellKind` and the mechanics under `td.tower.mortar` and
  `td.tower.cinder`.
- **Approach:** tune through play or the balance pipeline with the other placeholder entries. The zone roster
  has no cap; `td.PerformanceHarness zones` (Mortars with Barrage, Napalm and Flare) peaks at
  95 zones and sits at about a fifth of the tick budget, so a cap is not needed yet. Re-run it after raising
  a zone's lifetime or radius.

### Effect and specialization numbers are unbalanced placeholders

Every number the effect-interactions and specialization work introduced was chosen to be plausible,
not tuned: vulnerable (+15% per stack, cap 3), the Blight's poison fuel (a share of the tower's damage) and the half-second
stack interval of burning and poisoned, revealed (3 s from Wide Band, 2 s from Resonant Field II),
Momentum's cooldown cut and 5 s, the shatter and explosion share and radius, shrapnel's ring width and
share, Warding Field's 10% chance, and Long Reach II's scaling. Scorch's resilience loss (-1 per stack) and Sicken's spirit loss (-1 per stack) build to 200 stacks, enough to take
either stat to its floor from any enemy. They hold while a pool is active, then lose a stack per second
(`Effect.FADE_STEP_TICKS`). A burning enemy earns 2 stacks per second, so steady burning floors its resilience in
under two minutes.

- Crack and Singe take a flat 5 points of plating or insulation a stack (their `EffectKind` rows), starting values.
- **Where:** the named constants in `td.effect.ActiveEffects`, `AbstractTower` and each tower.
- **Approach:** tune through play or the balance pipeline with the other placeholder entries; decide
  whether a long burn's resilience loss (crit damage up to double at the floor) is too strong.

### The Beacon's tick

**Where**: `AuraTower.act` and `AuraTower.litTowers`, measured with `td.PerformanceHarness` `beacons`.

**Approach**: in a board of Beacons among towers, every one with every node, the tick p99 is about 2 ms against the
1 ms budget and a frame allocates about 685 KB against 512 KB. Each Beacon copies the roster (`TowerRoster.all`) and
filters it every tick, then lists the Lit towers again for Prism and the lessons. Keep the Lit towers as one list the
roster publishes when a tower is built, sold or moved, and let the Beacons read it.

## Enemy features

### A swarm's scatter ignores how big its members are

A swarm's members scatter within one fixed radius whatever their size, so a small swarm of a big-bodied enemy
overlaps into one clump: its members are larger than a big swarm's and get no more room. The body size is right
(it shows the health there is to remove); the room is what is missing.

- **Where:** `Wave` (the radius it hands `SpawnSpread.offsetFor`), `SpawnShape.swarm`.
- **Approach:** widen the scatter radius with the member's size instead of shrinking the bodies, held to what the
  path's width allows. Judge it on a `PreviewBoard` render of a small and a full swarm of every body.

### Enemy traits/abilities numbers are unbalanced placeholders

Every number introduced by the data-driven enemy model - `HurtSpeedTrait`'s factors, and the
Warden/egg chain's health, price, ability intervals, shield percentages/radii and
`EGG_HATCH_DELAY_TICKS` - was chosen to be plausible, not tuned, the same situation the
tower-upgrade and new-tower-numbers entries above were in before their own balance passes.

- Heals are starting values, meant to be visibly significant: the Mender's ally heal, self-heal and last rites,
  the Warden's neglect heal, the Runner boss's idle heal and the Frenzy Spawnling's death heal.
- Shields are absorb pools with starting values: the Warden's magic self-shield, its ally shield and crit-survived
  shield, the Warding affix's ally shield and the Reaver's panic shield.
- Every ranked enemy's health and bounty are no longer placeholders: they are weighed against the Walker
  (`docs/BALANCE.md`). The numbers inside a trait or an ability, and every unique boss's, still are.
- **Where:** the enemy classes (`WardenEnemy` and the others in `td.enemy`), `HurtSpeedTrait`.
- **Approach:** play The Amber Hive through to the Warden encounter (and the other two levels,
  once they get their own late-game content) repeatedly, adjusting values until the chain and
  the migrated traits feel meaningfully tuned rather than placeholder guesses - no code or
  architecture change needed, every number here is already a named constant. `EnemyPowerReport --kinds <it>`
  and the dev panel (`README.md`) make this cheap to actually do: its wave script box spawns the Warden chain's
  stages on demand without playing up to them first.

### Affix numbers are unbalanced placeholders

Every affix number (Hulking's health, speed and size, Elusive's agility per rank, the health shares of
Regenerating, Shielded and Withered, Commanding's Resolve per rank and reach, Vengeful's Sprint per rank)
is a starting value, and the built-in waves that carry one were never rebalanced for it.

- **Where:** `td.enemy.Affix` (its constants and per-rank switches).
- **Approach:** tune the numbers and the affixed waves together with `EnemyPowerReport` and `WavePowerReport`.

### Critical-damage numbers are unbalanced placeholders

Every tower crits for x1.5 (`AttackProfile.DEFAULT_CRIT_MULTIPLIER`), the next-gen Sniper too: its crits
come from Steady Aim's stacks and its tree (Rifling, Keen Eye, Deadeye, the Fourth Shot), whose numbers are
the feature request's paper values and were never measured in play. The Warden's on-crit-survived shield
(30% for 100 ticks) is from the first crit pass.

- **Where:** `AttackProfile.DEFAULT_CRIT_MULTIPLIER`, the Sniper's constants and nodes in `SniperTower`, and
  `WardenEnemy`'s `OnCriticalHitTakenTrigger` ability.
- **Approach:** in the bundle's final balancing, measure each Sniper build with `TowerBench --towers sniper`; every number
  here is a named constant.

### A Larva always pupates at the same moment

A Larva spins its cocoon a fixed time after it appears, so every Larva of a column pupates on the same stretch of
path and the cocoons line up where a player learns to aim.

- **Where:** `OnceTrigger`, `AbilityEvaluator`, the per-mob `AbilityState` built in `DefinedEnemyMob`'s constructor,
  and the Larva in `AmberHiveLevel`.
- **Approach:** a once-trigger over a window of ticks, its moment drawn once per mob at spawn from
  `GameWorld.random()` so headless runs still reproduce; `AbilityText` says "once, after 6 to 14 s". Give the Larva's
  Pupate a window around its present delay.

## Interface

### A tall tower sheet scrolls sideways too

At the default window size a sheet taller than the Info pane (a Mortar's) gets a vertical scrollbar, and the rows laid
out to the pane's full width (stat values, icon rows) then no longer fit beside it, so a horizontal scrollbar shows
as well and the values are cut at the right edge.

- **Where:** `td.ui.InfoSheetDocument` (`this.width`, the full-width icons), `SheetPane.show`, which hands it the width.
- **Approach:** lay the sheet out to the width left beside a vertical scrollbar whenever one may show, or keep the
  scrollbar always shown so the width never changes; check with the Driver at the default size.

### An open tooltip may not grow when its content changes

Reported with the tower visual revamp: with the pointer still on an upgrade node after buying it, the open tooltip
takes the next node's sheet (`TooltipLayer.refreshButtons` -> `TooltipPanel.show`), and a longer text was clipped to
the old size. `TooltipPanel.layOut` sets a new size now, so the bug may be gone, or only its placement may be stale.

- **Where:** `TooltipLayer.refreshButtons`, `TooltipPanel.show`/`layOut`, `TooltipPlacement`.
- **Approach:** reproduce with the run-jtd Driver (hover a node with a short sheet whose next node's is longer, buy it
  with the pointer still there, screenshot). If it still clips or runs off the window, place the panel again after
  `show` changes its size, so it grows and stays inside the window. A live pane's tooltip follows the same path.
