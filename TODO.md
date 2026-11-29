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

- **More affixes** (`docs/features/shipped/FEATURE-affix-families.md`, "Out of scope"), each an idea only:
  - Splitting: dies into two smaller copies of itself.
  - Deadly (a leak costs more lives) and Harmless (a leak costs none).
  - The auras Hiding (allies near it are invisible) and Hurrying (allies near it Sprint).
- **An affix sheet in the enemy power report**: each affix's power, unprepared and against its best answer. Idea only.
- **A round's shared affix in the Waves panel**: the affix a round's enemies share, shown on its row. Idea only.
- **A tenacity debuff**: a debuff that lowers tenacity; it lengthens every debuff applied afterwards and multiplies
  pool damage, so it belongs on a crowd-control tower, with small per-stack values. Idea only.

## Architecture and correctness

The structural entries below are scheduled in `docs/quality/`, one document per module; an entry here says what
is wrong, the document says in which order it is paid.

### The quality run was never seen in the live window

**Where:** the cleanup of November 2026 (`docs/quality/PROGRESS.md`) changed about a thousand files and was checked by
tests, the harness, the balance sheets and headless pictures only. The live `Driver` (`.claude/skills/run-jtd`) reaches
the window by reflection and was repaired blind twice; four class names it reads moved to `td.ui.hud` and
`td.ui.upgrade`.
**Approach:** one `run-jtd` pass; its first run tests the `Driver` itself. Then: keys (menu digit starts a level; in
play digits buy singles, tower letters place, Esc cancels, Space/P pause or send, D/F/G speeds, Del sells; no game key
acts with a question open; level over: M, Z, Esc only; dev panel with a field focused: Alt chips, Ctrl+Shift+D); level
start, a fast double-click on two level cards, back to menu through the confirm and Cancel, restart from button, key
and overlay; board clicks (select, build, build short of cash, empty ground inspects an enemy); tooltips on header,
console, dev panel and shop; won and lost overlays; the dev panel's six rows, its shortcuts, Enter and Esc on a field,
Observe, step and nudge, save and load; the Upgrades panel. A regression found here is bisected on the fine history;
never bisect onto `d911ffc1`, `6c084c4d` or `7a061207` (green in verify, but the frame build recurses; fixed in
`30862c67`). Delete this entry after the pass.

### Thirteen files still owe a Checkstyle rule

**Where:** `checkstyle-debts.xml`. No line may be added; each is paid by the change named here, when that code is next
worked on, not as a job of its own. The delegates' findings are in `docs/plans/shipped/quality/reports/`.
**Approach:**
- **With the next enemy feature:** `td.enemy.DefinedEnemyMob` (`fileLength` 683 of 600, `fanOut` 41 of 30). It composes
  thirteen parts and answers 26 interface methods, plus read forwarders only the frame builders call (`getPrevX/Y`,
  `getDrawScale`, `getFacingRadians`, `lastIce`, `effectFullness`, `healingPerSecond`, `shieldGauge`, `archetype`,
  `inDaylight`). Give the frame builders a part that answers the interpolated pose and the drawn gauges, handed out
  like `moments()`; the forwarders and their types leave the mob. `reports/Package_15.md`.
- **With the next change to how an enemy is drawn:** `td.ui.enemy.EnemyFrameBuilder` (`fileLength` 619, `fanOut` 34).
  The badge row and the cloak are out (`EnemyBadgeFrameBuilder`); split the rest by overlay family (bars and gauges;
  effect marks and dots; moments such as crit sparks, miss marks, shield flashes), each a builder the body builder
  calls, as the towers' `*EffectFrameBuilder` are.
- **With the next change to the info pane:** `td.ui.sheet.InfoSheetDocument` (`fileLength` 640, `fanOut` 53) and
  `td.ui.sheet.TowerSheetText` (`fanOut` 45). Split by row family (heading, stat rows, term and ability entries); a
  class per family that turns its rows into document parts.
- **With the next change to the Upgrades panel:** `td.ui.upgrade.PanelUpgradeTree` (`fanOut` 38) and
  `UpgradeTreePainter` (`fanOut` 36). Split the painter by what it draws (links, nodes, tier headers); the panel
  keeps input and layout.
- **With the next Burst or Mortar work:** `td.tower.burst.BurstTower` (`fanOut` 37) and `td.tower.mortar.MortarTower`
  (43). What is left is the kind's fixed surface: the records `td.ui` reads, the statics the save and the bench call,
  the collaborators its blueprint hands over. They fall when the UI and the save read a part's records from the part
  instead of from the kind. `reports/Package_23B.md`.
- **Accepted, not to be paid:** `td.TowerDefense` (`fanOut` 39): it is the composition root of the window and what
  is left is wiring. `td.ui.render.DrawHeight` (`fanOut` 58): one exhaustive switch over every draw record is its
  job. Their lines stay as the record of the exception; do not add to either.

### Small structural leftovers of the quality run

**Where and approach,** each small enough to do in passing when its file is open:
- `td.stat.DisruptionAura.radius` is pixels divided by the cell size where every other radius is held in cells: about
  twenty sites (`AuraAffix`, `KeeperEnemy`, `StormTwinsEnemy`, `LabyrinthLevel`, `DevEffects`, `AbilityText`,
  `EnemyFrameBuilder`, `DisruptionField`, nine test literals). Convert as the enemy's radii were
  (`docs/plans/shipped/quality/reports/Package_32F.md`).
- Frame builders read the painting side's geometry (`ZoneFrameBuilder.placeStanding` reads `GroundArt.pieces`;
  `MortarEffectFrameBuilder`, `ScorcherEffectFrameBuilder`, `AerieEffectFrameBuilder`, `TowerSpriteFrameBuilder` and
  `EnemyFrameBuilder` read `*Foundation`, `*Art` and `EnemyEffects` constants). An AWT-free geometry table both sides
  read would let the rule say a builder never touches the painting side.
- One retime method on `Effect` that scales a pool's fuel and any other kind's time, so `EffectAdmission.retimed` makes
  one call (`docs/plans/shipped/quality/effect.md`, hand-offs).
- `FakeEnemyMob` (462 lines) stays whole until `TargetSelector.selectFrom`, `TargetQuery.matching`,
  `HitContext.target` and `ProcPayload.run` take the enemy's narrow interfaces (reports `Package_20.md`, and
  `Package_23B.md` section 4).

### The zones loadout is over budget in the paint

**Where:** `td.PerformanceHarness zones` reports a paint p99 of about 10.1-10.6 ms against 10 ms (measured at
`41c7c5c9`), so the harness fails in that loadout.
**Approach:** a `--jfr` profile found nothing alike every frame that is still painted live and could be kept without
changing pixels: a kept picture composites translucent fills differently from painting them in place (a payload
ground's fill and edge, kept and placed, moves about 5% of its pixels by up to 36 levels a channel), and flames and
puffs are already `Stamps`. Of the paint's CPU samples about a fifth is the zone patches: two thirds of that is
`KeptPatches` drawing a Flare patch anew, since a disc in its last share shrinks every tick and so changes the
patch's key; one third is the payload grounds `GroundArt` paints live. The rest is what moves (blasts, puffs, shell
trails, blast rings). What is left is a look decision: shrink an ending disc in steps, so a kept patch lasts several
ticks, or keep a payload ground's still layer (fill, edge, rime, sheen) and accept its new pixels; judge either with
a `PreviewBoard` render against `docs/UI.md`.

Findings from the architecture audits of 2026-09-17, highest-severity first. The threading
group and the external audit's critical/high/moderate findings have landed; what remains is
listed below.

### The game still asks Swing for the operating system's look

**Where:** `td.ui.hud.GameScreen`'s constructor calls `UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName())`.
The UI is meant to look the same on every OS (`docs/UI.md`), and the game's own controls do: each paints itself
(`td.ui.control`). Whatever Swing still draws by its own look follows the OS, and nobody has listed which parts those
are.
**Approach:** check and evaluate before changing anything. List what is not self-painted (scroll bars and their
panes, the text caret and selection in `HudTextField`, popups, default fonts, margins and focus rings a look sets
through `UIManager` defaults). Then remove the call (Swing falls back to its cross-platform look) and compare
`run-jtd` shots of the menu, a game with the info pane and the Upgrades panel open, the dev panel and a tooltip,
before and after, on Windows first and on macOS and Linux where they can be reached. If nothing moves, delete the
call and its `try`; if something does, paint that part ourselves or set its `UIManager` defaults by hand, so no
platform look is left to inherit. Then `td/ui/CLAUDE.md` can say again that nothing inherits the platform look.

### A command queue would make the simulation a true single writer

Not a defect - an option, recorded with the condition that would make it worth taking.

Every mutation originating on the EDT (placing or selling a tower, buying an upgrade path or
downgrading one, loading a level, requesting a wave) currently reaches the simulation by one of three ad-hoc
routes: a volatile flag `doTick` consumes (`requestNextWave`), direct mutation under a stopped
loop (`loadLevel`), or direct mutation while the loop runs (tower placement). Each is
individually safe, but there are three of them, and the third is why `TowerStatPublisher`,
`Cell` and `GameWorld` all carry publication rules of their own. A downgrade already hands
what the tower holds for a removed node to the tick thread (`TowerUpgrades.takeRemoved`).

The second route is now genuinely guaranteed rather than best-effort: `GameLoop.stop()` joins
without bound and `LevelLifecycle.stopLoopThen` runs it off the EDT, so `loadLevel` provably has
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

### Nothing finds production code that only tests call

No build check finds it, and IntelliJ's on-the-fly inspection counts a test's call as a use.

- **Where:** the whole of `src/main/java`.
- **Approach:** in the IDE, run the whole-project inspection *Unused declaration* with its entry point option "When
  entry points are in test sources, mark callees as used" unchecked, and also grep `.claude/skills`, whose tools are
  compiled by hand. Delete what is dead with the test that alone calls it. The read-only seams a test watches the game
  through stay; the last run's list of them is in the body of the commit "Rewrite the dead-code entry as its recipe".

## Levels

### The late game is over-supplied: the order of work

A credit spent in the team of every tower holds about twenty times at Tier III what it holds bare (`towers.html`,
Teams: 1.1, 1.4, 2.4, then 5.3 times from tier to tier), while a round's strength per credit it pays grows two to
three times. So the last third of every level is won with credits to spare: on Iron Crossing the play check's best
effort clears with no leak holding a third to a half of its credits from round 9 on. The entries below are the
parts; this is their order, each step read in `book.html` (Overview and Teams) before the next.

- **Where:** the entries "The Obelisk is not retuned", "Tier III runs away in the team", "No rank carries tenacity
  as a rule", "One of every tower beats every named team" and "Iron Crossing's rounds 8 to 15 pay several times what
  they ask" below; `docs/BALANCE.md` for the method.
- **Approach:** (1) retune the Obelisk, on the Team shares table as well as its own rows; (2) bring Tier III's climb
  in the Teams table under the judge's bound, by the picks named there and by Tier II and III prices, in that
  order, and only then write prices with `TowerPriceWriter`; (3) add the tenacity rule and rerun `EnemyPowerReport`;
  (4) retune Iron Crossing's rounds 8 to 15 to the room line and the play check's `idle`; (5) the other five
  levels; (6) only then a fifth tier, which the same tables judge with no change to the tools.

### The Obelisk is not retuned

Every other judged tower went through the nerf retune (`.claude/skills/tower-retune`). The Obelisk bare is the best
buy against three quarters of a mixed wave and pays 2.4 times its rivals, so it bends the going rate, every median
and the wave yardstick; and the team of every tower, bought whole, holds under half without it (`towers.html`, Team
shares): its Drag, which deepens with Toll, and Toll's Frailty are what every other tower's damage runs on.

- **Where:** `td.tower.obelisk.ObeliskTower` and `ObeliskUpgrades`; `towers.html` Stages, Climbs, Team shares and
  Teams; `book.html`, Teams.
- **Approach:** the retune skill, step by step, with one more reading per step: the Team shares row of the Obelisk
  and the Teams table's "vs tier below". Deep Toll (Toll to ten stacks) is one of the two picks that lift the Tier
  III team most; the user has agreed to trim it. Afterwards a full `TowerBench`, `TowerReport` and
  `WavePowerReport`, since the yardstick moves with it.

### Tier III runs away in the team

`towers.html` warns `runaway` for the judged team at Tier II (a credit holds 2.4 times the tier below) and Tier III
(5.3 times), and `cheap tier` for Tier III of every tower alone (1.3 to 1.7 times). The team's builds as the search
picked them are the Hexer, Ricochet, Dragon's Breath, Rich Mix and Deep Toll; putting any one back to its
cluster's first member costs the team a tenth to a third, and they multiply. Team shares warns `keystone` twice:
the team holds 27% without the Obelisk and 45% without the Burst. In the team the Hexer's Doom build
holds half again what the Stormcaller does on a stream and on a group alike, and twice on a boss; the user means
Doom as the answer to one strong enemy, so its worth on a group is the part to look at (Reckoning, Contagion, Twin
Hex spread it). The nerf retune kept each tower's top state near what it was and cut the early ones, which is what
steepened the climb.

- **Where:** the Tier II and III nodes of every `*Upgrades`; `TowerJudge.TEAM_GROWTH` and `STRONG` are the bounds;
  `StrategyTeams` for what the search may pick; the prices `TowerReport` suggests (`tower-prices.tsv`): about twice
  the written price for most Tier II and III nodes of the Sniper, Mortar and Scorcher, Hard Stones 10 to 50, Heavy
  Rounds 20 to 60, Blue Flame 20 to 40.
- **Approach:** first what the nodes do (Deep Toll with the Obelisk; how far a Doom spreads), each change read in
  the Teams table from one `TowerBench --towers <it>` and `TowerReport`; then prices, shown to the user as a list
  of price, worth and suggestion before `TowerPriceWriter` writes them. A price moves cost only, so the team's
  "a credit holds" answers at once.

### No rank carries tenacity as a rule

Tenacity shortens every debuff and the hold of every stack, and shrinks burn and poison pools; most enemies carry
0 to 45 of it at every rank. Measured once on a scratch lane (two seeds): against Walkers with 100 tenacity the
Tier III team holds 40% to 45% of what it holds of plain ones, with or without the Obelisk; against Walkers no
slow holds (Unstoppable) about 30%; against both about 12%. So tenacity is the stat that answers a stack of marks
and stops without touching a tower, where more armor or resist only makes a shred worth more.

- **Where:** `td.enemy.RankedEnemy` (where a ladder's ranks are built) or `RankGrowth`; `StatAffix.STUBBORN` and
  `ProofAffix.UNSTOPPABLE` for a wave that asks for it by name; `BenchScenarios` for a scenario that measures it.
- **Approach:** one rule in one place, a value for each rank added to whatever tenacity an enemy's own ladder
  writes (a start: nothing to Veteran, 60 at Elite, 100 at Boss), so an identity such as the Magma's stays its own;
  not thirty ladders edited by hand. Add a bench scenario of Stubborn Walkers so tower prices see it, then
  `EnemyPowerReport` and the full pipeline. Late waves that should force a second plan carry `unstoppable` or
  `stubborn2` on their Elites.

### One of every tower beats every named team

`towers.html`, Team strategies: a credit holds 2.75 Walkers in the team of all six, and 0.46 to 0.64 in control,
shred, burn and hex, and the six lead every scenario. Nothing favours a narrow team: the copy surcharge taxes a
second tower of a kind, never a sixth kind, and a tower earns the whole bounty of every enemy it reached as XP
however many towers reached it, so a wide defence opens its tiers as fast as a narrow one. At equal cost a narrow
team a tier ahead is already level with the wide one (hex at Tier III holds 418 for 685 credits, all six at Tier II
351 for 675).

- **Where:** `td.tower.ExperienceAwarder` (what a tower earns of a walk's bounty); the gates in
  `td.tower.upgrade.UpgradeTier`; `StrategyTeams` for the teams measured; the proof affixes for waves.
- **Approach:** ask the user first; the proposal is to share a walk's XP among the towers that reached it (each
  earns the bounty over the square root of their number, say), so a narrow defence reaches the next tier a round or
  two before a wide one, and what is built first matters. Then read Team strategies at the tier each team would have
  open by a given round, not all at the top. Fewer credits alone do not do it: under any budget the six still hold
  four times as much for a credit.

### Only Iron Crossing's opening follows the room line

Iron Crossing starts on 80 credits and its rounds 1 to 8 stand at rooms 1.2 to 1.6 on the team yardstick; the play
check's best effort clears the level with no leak. The other five levels were tuned against the paper reference
tower: they open at 1.3 to 2.6 and end at 2.4 to 7.3, and their bosses' rounds were never played by the check.

- **Where:** the wave scripts, starting credits and clear bonuses in `td.level.*Level` other than
  `IronCrossingLevel`; `WardenEnemy`, `StormTwinsEnemy`, `KeeperEnemy` and the other bosses' numbers.
- **Approach:** after the steps above it in "the order of work". Per level, `WavePowerReport --levels <it>` and the
  targets in `docs/BALANCE.md`: set the starting credits to about 1.4 times the first round's need, raise ranks in
  place of counts until room follows 1.4 down to 1.0, drop the clear bonuses the line no longer needs; then
  `PlayCheck --level <it>`.

### Iron Crossing's rounds 8 to 15 pay several times what they ask

On the team yardstick its rooms climb from 1.2 at round 8 to about 4 at round 15, and the play check's best effort
has 29% to 58% of everything paid unspent from round 7 on (1114 credits as the last round starts): once Tier II
opens a credit holds several times what it held, and the rounds grow by count, which pays for itself.

- **Where:** `IronCrossingLevel` rounds 8 to 15; the room line in `docs/BALANCE.md` ("The targets");
  `PlayJudge.slackVerdict` is the judge.
- **Approach:** after the towers and the tenacity rule above, which move every round's need. Harder for the same
  pay: rank (Veteran to Elite) and affixes (`stubborn2`, `unstoppable`, `armored2`, `warding`) in place of counts.
  Loop `WavePowerReport --levels iron`, then `PlayCheck --players best`, until room follows the line, the best
  effort still clears with no leak and its `idle` column stays under about 0.1 from round 8 on and under 0.05 at
  the last round. Then the full `PlayCheck`: bare towers and every single tower must still lose.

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

- **Where:** `WaveDefinition` (beside `withClearBonus`), where a kill's bounty is paid in the engine, the wave
  preview's pay line, `WavePowerReport`'s `bounty` and `pays`, the save format if a round's pay is stored.
- **Approach:** `WaveDefinition.withPay(ratio)`; the engine multiplies a kill's bounty by its wave's ratio, spawns
  included; the preview shows the scaled pay. It changes no verdict by itself: the play check already leaves the
  last round's pay out of the slack, and the credits idle before the last round were paid by rounds 8 to 14, not
  by the last one, so it does not replace the entry above.

### The level-select screen fits six levels

Every card sits in one row, because a second row leaves a card too little height at the menu's size for its preview,
name, description and stats; a seventh level would make each card too narrow for its stats.

- **Where:** `td.ui.hud.PanelLevelSelect` (`CARDS_PER_ROW`), `td.TowerDefense` (`MENU_WIDTH`, `MENU_HEIGHT`)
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

### Tower stats and modifiers wait for a node that uses them

Kept on purpose when the unused mechanics were deleted: each is a small seam a planned node would need. A dead-code
sweep finds them again; they stay until the node lands or the plan is dropped.

- **Where:**
  - `TowerStat.BUFF_DURATION` (read through `TowerStats.timedBuffLength`, by a status built with
    `TowerStatus.lengthenedByBuffs`): nothing changes it. Meant for a Beacon node that lengthens the timed buffs of
    the towers it lights, or a tower's own node.
  - `TowerModifiers.armorPenetration` and `flatPenetration`: only a test calls them. Meant for a share of armor
    ignored against heavily armored ranks, and for a node against plating on a tower of many small hits.
  - `TowerStat.CHAIN_LOAD`, `PAYLOAD_LOAD`, `HEAVY_LOAD`, `NUKE_LOAD` and `PROJECTILE_SIZE`: the Mortar reads and
    shows them, and no node changes them. Meant for Mortar nodes that speed one kind of shell.
  - `ShieldPiercing` holds two values, so it is a yes or no: fold it into `AttackProfile` when that record next
    changes, unless a hit that pierces only sometimes is planned.
- **Approach:** a content decision per item, in the tower's retune: the node that uses it lands, or the item goes
  with the tests that alone reach it. The load stats and the buff duration then leave the sheet rows and
  `td/tower/CLAUDE.md` too.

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

- **Where:** `td.ui.enemy.EnemyFrameBuilder` (the Toll ring), `td.ui.tower.ObeliskEffectFrameBuilder.add`,
  `td.ui.tower.TowerSpriteFrameBuilder.poseOf(ObeliskTower, int)`, `td.ui.tower.ObeliskFoundation.obelisk`.
- **Approach:** the ripple and the flash follow the timed-visual idiom: the enemy records the tick it last gained a
  stack and the tower the tick and place of each shadow hit, answered as an `OptionalInt`; Deep Toll's glow is a
  `TowerCue` the pose sends when the tower's `ObeliskSpec.deepToll()` and the field holds an enemy past the plain cap.

### Dragon's Breath streams in the Scorcher's own cone

The feature doc draws Dragon's Breath as a cone a third as wide and half again as long, with a short breath between
streams; the node lengthens the stream and shortens the reload, but the cone it pours into and the one drawn are the
tower's own.

- **Where:** `td.tower.scorcher.DragonsBreathMechanic`, `ScorcherTower.halfWidthRadians` and its reach,
  `td.ui.tower.FlameArt.tongue`.
- **Approach:** a cone and reach factor on `ScorcherSpec` from the mechanic, read by the cone test and the stream's
  look alike, so what is drawn is what pours; then measure it again with `TowerBench --towers scorcher`, since a narrower
  cone reaches fewer enemies.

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

- **Where:** `ObeliskTower`'s Ward (`WardMechanic`, Silence in its field), the Hexer's Blight and
  Backlash, `CauterizeMechanic`, `EmpPayload`, the Nullifier.
- **Approach:** decide first whether any wave should require it. If one should, a design pass: one answer that reaches
  a stretch of path wide enough to matter, then prove it on that wave with `PlayCheck` (`docs/BALANCE.md`). The wave
  has to pressure the best player, or the answer has nothing to improve. Iron Crossing and The Last Hour's Rewind are
  not measured.

### Upgrade-tree node numbers are unbalanced placeholders

Every tower's `UpgradeNode`s carry real prices and stat bonuses, but none of them have been played
against actual waves. Prices are each node's own; the stat bonuses still follow the placeholder rule of the
first trees (an unquantified "+X" in the source doc became +25%, an unquantified crit bonus +10%). The tiers' XP
(`UpgradeTier.standard()`) is a first guess, not checked against play.
Feature 7's balance pass sets the final numbers.

- **Where:** `UpgradeTier.standard()`, and the `private static final UpgradeNode` constants in every
  leaf under `td.tower` (`SniperTower`/`BurstTower`/`ObeliskTower`/`MortarTower`/`AerieTower`/
  `ScorcherTower`/`BeaconTower`).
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

- **Where:** the `private static final` constants in `MortarTower`, `ScorcherTower`, `td.zone.Zone`,
  `td.zone.ZoneEffects`, `td.tower.mortar.ShellKind` and the mechanics under `td.tower.mortar` and
  `td.tower.scorcher`.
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
- **Where:** the named constants in `td.effect.ActiveEffects`, `td.effect.PoolBurner` and each tower.
- **Approach:** tune through play or the balance pipeline with the other placeholder entries; decide
  whether a long burn's resilience loss (crit damage up to double at the floor) is too strong.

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

Every affix number (each stat affix's strongest value and how its tiers and the rank ladder share it, Huge's
health, speed and size, the Kinds' strengths and weaknesses, the health shares of Shielded and Rotting, the auras'
values per rank and reach, Enraged's top speed, Blinding's field, United's armor per ally) is a starting value. The
built-in waves were only kept near their old strength when the families came in, never balanced for the new rows.

- **Where:** the family enums beside `td.enemy.Affix` (`AuraAffix`, `TrickAffix`, `StatAffix`, `ProofAffix`,
  `KindAffix`): each row holds its numbers, a value for each rank where they grow with rank.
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
