# Known gaps, future work and feature ideas

All the work still open, in one place. The source carries no inline `TODO`; a gap is an entry here.

- **A known gap** is a section under its area with **Where** and **Approach**. Closing it deletes the entry.
- **A feature idea** is one line under "Feature ideas": what it is for and where it stands, with a link to its
  brainstorm or feature request once one exists. It leaves the list when its feature request ships.

## Feature ideas

- **Player spells**: spells beside the tower buy buttons, as in Treasure Hunt TD, so that the player takes part while a
  wave walks. One of them could be the focus mark: click an enemy and every tower that picks one target takes it first.
  Idea only.
- **Balance after the next-gen towers** (`docs/features/FEATURE-balance-after-next-gen-towers.md`): the second pass,
  played by the built towers: the game's absolute difficulty, the floor and ceiling in play, lives, the bosses.
  Request written; the towers are built.
- **The White tower and Bloodstone** (`docs/features/shipped/FEATURE-tower-visual-revamp.md`): two Aerie identities that are
  drawn but no node buys yet: the White tower, pure and white, with eagles for birds and four more places in its nest,
  and Bloodstone, a blend of Ruby and Shade (`TowerLook.WHITE`, `TowerLook.BLOODSTONE`). Each will be a Tier IV node
  and needs its node, Bloodstone a missile of its own (the White missile and its eggs are drawn,
  `LoadedMissile.WHITE`), and the White tower a name. Idea only.
- **A tower node that breaks casts by hitting**: the hit interrupt from enemy casting, adopted by an upgrade node.
  Idea only.
- **Casts that shorten with rank**: a Boss winds up faster than a Grunt. Idea only.
- **The host's eyes** (`docs/features/shipped/FEATURE-champion-rank-and-type-bosses.md`, "The board's mood"): the eyes of the
  host whose hood the dark of a boss's phase is, waiting for how the bosses look. Idea only.
- **An outline on a hidden enemy**: while another body or a tower covers most of an enemy, its outline shows through, so
  the player still sees that it is there and can count a tight formation (the Knights under the Grandmaster's cloak). It
  has to look unlike the rim a boon gives, stay quiet in an ordinary crowd, and never show an enemy that is invisible.
  Idea only.
- **Call-to-arms banner**: wherever an enemy will call reinforcements (a Relay, a Knight boss, a Keeper), a banner on
  the board, clickable for what will come and when, with a bar to the next call and a count of the calls left.
  Idea only.
- **Boss ideas offered and not taken**, kept to be looked at again:
  - Walker: can't die while another enemy lives; a second lap; the Champion ability of the last enemy killed.
  - Knight: promotes a nearby enemy a rank every few seconds; immune to holds while its Knights live; a shield per
    Knight killed.
  - Runner: swaps places with the leading enemy; slows stored and released as speed; three Runners on one health pool.
  - Ghost: hides in an enemy until it dies; enemies killed near it rise as weak ghosts; a tower that hits it loses
    sight of it.
  - Mender: a cleansed debuff jams its tower; takes its allies' wounds; raises the dead.
  - Relay: calls the next round's first group early; turns towers to the last enemy; a mast new enemies enter at.
  - Juggernaut: a front plate; rams a tower; eats ground zones for a shield.
  - Salamander: two health bars emptied close together; resists the nearest tower's kind; burns heal it.
  - Yeti: no breath while it burns; grows as it walks and big hits knock it off; freezes every tower of a kind.
  - Magma: a frozen crust one big hit cracks; stored magic damage erupts; stops and erupts Embers.
  - Golem: pieces that touch merge; boulders block empty cells; each piece armors the others.
  - Skirmisher: a duel with one tower; three, one real; a last phase on a map of its own.
  - Templar: safe until a sworn enemy dies; its shield flips type at each break; takes its allies' hits.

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

### The game freezes in the moment it ends

The tick that ends the level, won or lost, is the last one. Whatever runs on ticks stops in that frame: the fall of the
boss whose kill won the level stands at its first moment while the light returns over it, shots hang in the air, and
the end screen comes over a still board. What runs on the wall clock goes on, so the two drift apart. The last boss's
kill, the moment a level builds up to, reads worst. Seen on the Vigil; every fall drawn by ticks has it.

- **Where:** `GameEngine.doTick` does nothing once `outcome().isOver()`; `LoopDriver` tells the end at once, or after a
  boss's standstill (`reportEnd`); `TowerDefense.showOutcome` puts the end screen up; a fall's progress is ticks since
  the death (`BossFight.fallen`), the board's light is on the wall clock (`BoardDarkClock`).
- **Approach:** a feature request of its own, after the type bosses have landed: how a won and a lost game each end,
  from the last kill or leak to the end screen, what moves meanwhile, when the screen comes and how it looks. Keep the
  result settled at the deciding tick: what plays on changes no life, credit, score or save. Then check the fall of
  every boss as the kill that wins, a loss with a boss on the board, and a restart from the end screen.

### Four files still owe a Checkstyle rule

**Where:** `checkstyle-debts.xml`. No line may be added; each is paid by the change named here, when that code is next
worked on, not as a job of its own. The delegates' findings are in `docs/plans/shipped/quality/reports/`.
**Approach:**
- **With the next Burst or Mortar work:** `td.tower.burst.BurstTower` (`fanOut` 37) and `td.tower.mortar.MortarTower`
  (43). What is left is the kind's fixed surface: the records `td.ui` reads, the statics the save and the bench call,
  the collaborators its blueprint hands over. They fall when the UI and the save read a part's records from the part
  instead of from the kind. `reports/Package_23B.md`.
- **Accepted, not to be paid:** `td.TowerDefense` (`fanOut` 40): it is the composition root of the window and what
  is left is wiring. `td.ui.render.DrawHeight` (`fanOut` 59): one exhaustive switch over every draw record is its
  job. Their lines stay as the record of the exception; do not add to either.

### Two effect classes stand at the limit of 600 lines

**Where:** `td.effect.Effect` and `td.effect.ActiveEffects`, kept under the limit by squeezing cases together, so the next
change to effects has to split one under pressure.
**Approach:** with that next change, move what belongs to one family of effects (the fuel pools, the shield's gauge) behind
methods of `EffectDynamics`, until both are well under the limit. Never raise it.

### `FakeEnemyMob` is one fake for every role

**Where:** `td.fixtures.FakeEnemyMob` (462 lines) implements all of `EnemyMob`. The seven tower tests, `ZoneRosterTest`
and `AerieEffectFrameBuilderTest` put it in an `EnemyRegistry` and land hits on it through `TowerHits`, which take the
whole mob, so it stays. The targeting tests use it only because `TargetSelector.selectFrom` and `TargetQuery.matching`
are typed on `EnemyMob`; the proc tests because `ProcPayload.run` is, and payloads reach `TowerHits.applyStacks`.
**Approach:** not in passing, and only if a second fake earns its lines: a selector reads position, path progress,
speed, rank, health and effects, so a generic bound (`<E extends EnemyTarget & HealthReadout & EffectStatus>` plus the
rank) or one named candidate interface, then a `FakeEnemyTarget` for the selector tests. `TargetQuery.matching` narrows
only with a generic `EnemyRegistry`, and `ProcPayload.run` only with `TowerHits` and the damage sink, which report kills
on the mob; leave both on `EnemyMob`.

### The towers' own tones are raw colours in their art

**Where:** `td.ui.tower`: some 190 `new Color(0x...)` constants in the `*Works`, `*Design` and `*Art` files (a lens's
green, a rune's ink, a flame's core), each named for its part in one file, against the rule that a colour is a row in
its role's table (`td.ui` `CLAUDE.md`). Only the wood and iron every family builds with are shared (`WorkMaterials`).
**Approach:** not mechanical, since each tone needs a role to be named: with the next look change of a family, move
its tones into rows of `TowerLooks` or `EffectLooks` by role (a lamp's colour, a cue's mark, a shot's core), and
share a row where two families already paint the same tone; render the art sheets after, which must not change.

### Dark things get lost on dark ground

What is black, dark or a shadow has no look of its own that holds on every ground. The floors are dark, a boss's phase
darkens them further, and dark bodies, plumes, veils and shadows sink into them. Each was lifted by itself, each in
another way. The darker floor that `docs/features/FEATURE-board-clarity.md` plans ("Board") makes it worse, so this is
best settled before that floor or with it.

**Seen in the redraw of shells and missiles (2026-12-17):** a black see-through shadow was a hole on light floors and
nearly invisible on the Rift; the Shade missile's veil vanished on The Last Hour; the Nuke's plume was murky, and the
purple Tar cask sank into the Rift's purple.

**What worked there:**
- A shadow that tells the player something (where a shot lands) is a veil lighter than every floor, one for all
  (`LobShadow`). Black at some alpha has no setting that suits both the lightest floor and the darkest.
- A thin pale rim in the thing's own hue, on its lit side (`SHADE_RIM`), keeps it dark and still shows it.
- A dark mass needs a mid tone as its body, the darkest tone only as its edge, and one bright accent (the Nuke).
- A hue too near a level's floor needs lighter parts (the Tar cask's hoops), not more of its colour.
- Judged on all six floors side by side, at 1x and squinted; one floor hid every one of these faults.

**Where:** `docs/UI.md` section 8, rules 4, 6 and 12: rule 6 asks for 3:1 of what stands, and nothing asks it of an effect,
a shot or a shadow. `LookChecks` reports no effect's contrast, nor any contrast on the ground of a boss's phase (`GroundMoods`).
The colours are in `EffectLooks`, `SceneLight` and the levels' `BoardGround`.
**Approach:** one rule for the dark, chosen by the owner from renders on all six floors and in a boss's darkest phase:
- ⭐ a pale rim in the thing's own hue, with the mid-tone body;
- "dark" drawn as a deep colour of its own (violet or teal, say) instead of black;
- a faint light pool under dark things.

First list what fails today (Dark and Shade enemies, the burnt and the ash, scorches, tower shadows, the Shade tower,
the bosses' phases). A full outline round everything goes against rule 8 (shapes separate by value, not outlines), so
it would mean changing that rule. Then write the rule into section 8 and let `LookChecks` report effects and phase grounds.

### Paint families over their share at 2x

**Where:** `td.PerformanceHarness --shares` times the 2x paint by family against shares that add up to the 16 ms gate.
Every gate holds on every loadout but three boss fights (the next entry), `nukes`, `only=MORTAR`, `zones` and the held
frames of `few-mortars`, yet some families take more than their share
(figures from `docs/plans/shipped/visual-revamp-perf-log.md`, B4): the Stormcaller's shock with its three live arcs a
shocked enemy (shots 6.8 on `only=BURST`), heat coats and crowds on the
Scorcher's and Aerie's boards and the full board (enemies 4.9, 5.7 and 4.4 of 4.0), the Beacon's works on its board
(towers 4.9 of 4.0), and the Obelisk's board, where ground and fields take 4.4 of 2.0 though the fields lie in the
ground's kept picture (2026-12-16; `--draws` says which draw). Since B4 the family-timed painter pays its own
first sight, so the figures read stricter than B3's.
The Nuke is over on purpose: each is painted anew in every frame for 3 ms, 5 at worst, so `nukes`, where up to 25 burn at once,
takes 42.7 ms at 2x and 19.1 at 1x (held 34.4 and 14.8) and its shots 37.4 of 3.5 (2026-12-17). Nukes are rare in play, and
one in every frame of the full board fits the gate (14.7 to 15.3).
The Mortar's other blasts are filled anew in every frame too. They are judged by `few-mortars`, the five a player builds at
most, each with every node, among 181 other towers: 13.6 ms at 2x and 6.4 at 1x in play, its shots 4.3 (13.2, 5.6 and 4.0
before the blasts were redrawn). That run exits 1, for the held frames of the Warden's turn: 16.2 ms at 2x, 15.8 before.
The board holds them at the gate by itself (the slowest: the floor under her light 3.6 ms, her wave 2.9, the towers 2.7);
the blast that burns through her turn takes 0.6 more than the old one and tips them over. The way back under is her
turn's floor and wave, not the blast.
A board of 50 Mortars with every node (`only=MORTAR`) takes 31.9 ms at 2x and 15.8 at 1x, its shots 26.4, and `zones`, 50
towers that leave grounds, 25.5 and 11.7, its shots 20.4 (11.2 at 2x before); accepted, since nobody plays so many. The
full board's shots take 4.4 of 3.5 (all 2026-12-17).
Shells and missiles are filled anew each frame with their tails, which adds 0.1 to 0.3 ms to the shots of `few-mortars`
and the full board. On 52 Aeries (`only=AERIE`) the shots went from 0.4 to 5.7 ms, the whole paint from 11.8 to 15.9 at
2x (2026-12-17, one run each, the new one before the two-part tails were filled as one shape): at the edge of the gate,
accepted since no game has that many.
**Approach:** keep what does not change from frame to frame as a picture: the shock's arcs as pictures per still-pose
body outline in a few sets (about a third off the Burst's shots), the path marks into the ground's kept picture.
Profile each with `--jfr` first. If play ever brings several Nukes at once, let all but the newest few leave out their glows,
coals and climbing puffs and paint the burnt disc alone once their wall has gone; until then, judge the Nuke by one on
the full board, and `nukes` by its other families. Once every family is within its share, make `--gate-shares` the default.
**The full board paints in 12 ms of the 16** (2026-12-16). The default run is the Amber Hive, whose Warden walks with
four Elite Brood Nurses: they live through the fight and keep casting Mend and Ward, so heal glows, shield bubbles and
cast rings are drawn on every drone around her, about 2.5 ms of enemies. Make a restoring effect's look cheap per body
(a kept picture per glow, bubble and ring size) before anything else here.

### Three boss fights are over the paint budget at 2x

**Where:** `td.PerformanceHarness boss=<id> --draws`, one seeded fight against a board of upgraded towers, 2026-12-16,
the 2x paint's p99 against 16 ms. The other seven bosses measured, and the same board without a boss, are within it.
- The Warden (`warden`) in play, 17.3: up to 40 enemies glow and burn at once (`EnemyHeatDraw`, `LitEnemyDraw`,
  `FlameDraw`), over 186 towers.
- The Landslide (`golem`) while its turn holds the game, 21.7: the moving land (`LandslideLandArt.draw`) takes 7 to 9.
- The Long Winter (`yeti`) while its turn holds the game, 19.0: `BlizzardDraw` takes 3, the ice on the towers up to 2.6.

The last two were taken before the ground of a coming mood was laid over several paints, so they read a little high.
Not measured: the type bosses of the Talos, Minotaur, Colossus, Ghost, Salamander, Templar, Juggernaut, Magma and Runner.
**Approach:** the land's cost is the rasteriser along its contours and the blend of its pixels, not overdraw, so filling
each band once saves 4 %: fill it opaque into a picture and blend that once (about a fifth in a scratch measurement),
or write an own row filler. The blizzard: look for what can be a kept picture that moves. The Warden: a kept picture per
glow's size, as the entry above asks for the Brood Nurses.

### A boss's body costs 4 to 10 ms in the frame it first shows a heading

**Where:** `td.ui.being.BeingPictures`, `FirstSightAllowance.affords` (a paint that has spent nothing affords one first
sight of any size), `BeingPainter.paint`. At 2x, 2026-12-16: the Landslide 3.8 ms, the Pilgrimage 4.9, the Long Winter
5.3, the Gale 5.4, the Blackout 9.5, the Citadel 9.7.
**Approach:** paint a body's masses into its picture over several paints, as the ground of a coming mood is laid; until
it is whole, the nearest heading stands in.

### Towers take 3 to 4 ms of the 2x paint on a full board

**Where:** `td.ui.tower.WorkSprites.paint`: per frame for 186 towers, bodies 1.55 ms, heads 0.95, lamps up to 0.95,
marks 0.3 (`board=2 --draws`, 2026-12-16). Every one is already a plain blit of a kept picture.
**Approach:** none found that keeps the look. One picture per tower fails since the head turns, one layer for all towers
since enemies walk between them.

### Path marks and the ward line are blended every frame

**Where:** `td.ui.board.GroundMarkPainter.paintPathMarkers` (0.6 to 1.2 ms at 2x on a full board: a glow, a wake and a
stamp per mark) and `td.ui.tower.WardLineArt` (0.5 to 0.7 ms: the tiles the line crosses).
**Approach:** the marks' still part into the ground's kept picture, as the fields are. The ward line can't lie there:
tar would nearly hide it.

### A boss's wave costs 1 to 2 ms

**Where:** `td.ui.enemy.BossArt.paintWave`: four antialiased strokes, two to four waves at a turn. Without antialiasing,
as ring fills and as row fills it was at most 15 % cheaper.
**Approach:** a kept ring while its radius stands; fewer strokes are a change of look.

### A target query copies the roster

**Where:** `td.enemy.EnemyRoster.getEnemies` returns a fresh array to every `InRangeTargetQuery`: 11 % of what a tick
allocates on a full board.
**Approach:** the roster as one immutable list behind its `volatile`, replaced whole when a mob comes or goes, as
`TowerRoster.all` is; only if the tick's time needs it, since the tick has no allocation budget.

### Damage number density is on dev knobs until the live review

**Where:** `td.ui.number.DamageNumberKnob` and `DamageNumberTuning`, the dev panel's `DevNumbersSection`, and the
request's open questions Q7 and Q8 (`docs/features/FEATURE-floating-damage-numbers.md`). Every parameter of the
density rule, the size share and the least height on screen is a typed knob, so the requester can try each shape live.
**Approach:** after the review, the chosen shape's knobs become constants of the rule; the other knobs, the code only
they reach and its tests are deleted, with `DevNumbersSection` if nothing is left to tune. The request records the
outcome as decisions and moves to `shipped/`, and `docs/GAMEPLAY.md` says what Auto does in the player's words.

Findings from the architecture audits of 2026-09-17, highest-severity first. The threading
group and the external audit's critical/high/moderate findings have landed; what remains is
listed below.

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

### No budget times the side panels

**Where:** `td.PerformanceHarness` times ticks, frame builds and board paint. What the render pulse has the EDT do for
the side panels (`TowerDefense.repaintPublishedFrame`) and their paint it never runs: a Mortar's Upgrades panel once took
14 ms a pulse and no gate saw it.
**Approach:** with a tower of each type selected in turn, time `PanelUpgradeTree.refresh` and the Info pane's sheet on
the EDT, beside the paint, against a budget of their own.

### Twelve frame builders still owe the frame-build lambda rule

**Where:** the `frameBuildLambda` lines in `checkstyle-debts.xml`.
**Approach:** read each `Optional` with `isPresent()`/`get()` and each list in a loop, then delete the file's line.

### The level's own boss is guessed where its sign and remains are drawn

`SignFrameBuilder` and `RemainsFrameBuilder.atLaneEnd` take the level's own boss to be in its first Boss round, on the
first lane that sends one.

**Where:** `td.ui.board.SignFrameBuilder` (`bossRound`, `bossCourse`), `td.ui.enemy.RemainsFrameBuilder.atLaneEnd`.
**Approach:** let `LevelDefinition` say its own boss's round and lane, and read that.

## Levels

### The Keeper's wind-up shows on its threads only

The plan for its look also runs every lane's chevrons backwards while it winds up, and marks on its health bar the
health it will go back to; neither is built.

- **Where:** where the lanes' markers are built and `PathMarkerFrameBuilder` (which way they run);
  `EnemyBarsFrameBuilder.bars` for the mark.
- **Approach:** the chevrons read a board-wide "time turning" share from the casting Keeper as `BoardDarkClock` reads
  a boss's mood; the mark is a `BarMark` at `MobHealth`'s health of the window ago, exposed like `stepsBack`.

### The Keeper's glass leaves the ground as it was

The plan for the glass also turns the arches of the dunes' ripples over as the lanes turn; the ground stays as it is.

- **Where:** `GroundPainter`'s dunes, opened by the fight's ground.
- **Approach:** one repaint of the ground as the glass turns, keyed by whether the level's lanes run backwards, as a
  mood step repaints it.

### The late game is over-supplied: the order of work

A credit spent in the team of every tower holds about twenty times at Tier III what it holds bare (`towers.html`,
Teams: 1.1, 1.9, 2.3, then 4.4 times from tier to tier), while a round's strength per credit it pays grows two to
three times. So the last third of every level is won with credits to spare: on Iron Crossing the play check's best
effort clears with no leak holding a third to a half of its credits from round 9 on. The entries below are the
parts; this is their order, each step read in `book.html` (Overview and Teams) before the next.

- **Where:** the entries "Tier III runs away in the team", "One of every tower beats every named team" and "Iron
  Crossing's rounds 8 to 15 pay several times what they ask" below; `docs/BALANCE.md` for the method.
- **Approach:** (1) bring Tier III's climb
  in the Teams table under the judge's bound, by the picks named there and by Tier II and III prices, in that
  order, and only then write prices with `TowerPriceWriter`; (2) rerun `EnemyPowerReport` with every rank's freeze
  drain; (3) retune Iron Crossing's rounds 8 to 15 to the room line and the play check's `idle`; (4) the other five
  levels; (5) only then a fifth tier, which the same tables judge with no change to the tools.

### Tier III runs away in the team

`towers.html` warns `runaway` for the judged team at Tier II (a credit holds 2.3 times the tier below) and Tier III
(4.4 times), and `cheap tier` for Tier III of every tower alone (1.3 to 1.7 times). The team's builds as the search
picked them are the Hexer, Ricochet, Dragon's Breath, Rich Mix and Deep Toll; putting any one back to its
cluster's first member costs the team a tenth to a third, and they multiply. Team shares warns `keystone` three
times: the team holds 42% without the Obelisk, 46% without the Burst and 48% without the Aerie. In the team the Hexer's Doom build
holds half again what the Stormcaller does on a stream and on a group alike, and twice on a boss; the user means
Doom as the answer to one strong enemy, so its worth on a group is the part to look at (Reckoning, Contagion, Twin
Hex spread it). The nerf retune kept each tower's top state near what it was and cut the early ones, which is what
steepened the climb.

- **Where:** the Tier II and III nodes of every `*Upgrades`; `TowerJudge.TEAM_GROWTH` and `STRONG` are the bounds;
  `StrategyTeams` for what the search may pick; the prices `TowerReport` suggests (`tower-prices.tsv`): about twice
  the written price for most Tier II and III nodes of the Sniper, Mortar and Scorcher, Hard Stones 10 to 50, Heavy
  Rounds 20 to 60, Blue Flame 20 to 40.
- **Approach:** first what the nodes do (Deep Toll with the Obelisk; how far a Doom spreads), each change read in
  the Teams table from one `TowerBench --towers <it> --teams` and `TowerReport`; then prices, shown to the user as a list
  of price, worth and suggestion before `TowerPriceWriter` writes them. A price moves cost only, so the team's
  "a credit holds" answers at once.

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
- **Approach:** after the towers and the ranks' freeze drains above, which move every round's need. Harder for the same
  pay: rank (Veteran to Elite) and affixes (`stubborn50`, `unstoppable`, `armored50`, `warding`) in place of counts.
  Loop `WavePowerReport --levels iron`, then `PlayCheck --players best`, until room follows the line, the best
  effort still clears with no leak and its `idle` column stays under about 0.1 from round 8 on and under 0.05 at
  the last round. Then the full `PlayCheck`: bare towers and every single tower must still lose.

### Three Champions far over their old Boss are unplayed

Their ability lifts the Champion Glass Sentinel to 19.0 Walkers in `EnemyPowerReport` (its old Boss read 6.88; Tempered
hardens it with every crit it survives), the Templar to 6.31 (3.17) and the Bronze Bull to 6.38 (2.95). No built-in
wave sends one as a Champion, so the play check has not met them.

- **Where:** their Champion steps under `td.enemy` and `td.level`; `EnemyPowerReport --kinds <it>`.
- **Approach:** before a wave sends one, play that level with `PlayCheck` and trim the ability if the best effort
  leaks on it, the Glass Sentinel's first.

### The enemy report weighs every ally-shielding enemy as a pure support

Any ability that puts an effect on the allies in a radius makes `EnemyPowerReport` weigh its caster only by what it
adds to five Walkers around it. That fits a Mender, but not a slow tank with a side ward: the Champion Golem, its
Stone Ward on, reads 0.70 Walkers and `BREACH: under the Walker`, while without the ward it reads 1.87.

- **Where:** `td.balance.EnemyMeter.Subject.supports` and `blind`, `EnemyDefinition.supportAura`.
- **Approach:** weigh a support at least as a group of its own kind would weigh (`max` of both), or count as support
  only an aura that keeps working (a periodic cast), not a one-off at a health threshold; reread every support row.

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

- **Where:** `ObeliskTower`'s Hush (`HushMechanic`, Silence in its field), the Hexer's Blight and
  Backlash, `CauterizeMechanic`, `EmpPayload`, the Nullifier.
- **Approach:** decide first whether any wave should require it. If one should, a design pass: one answer that reaches
  a stretch of path wide enough to matter, then prove it on that wave with `PlayCheck` (`docs/BALANCE.md`). The wave
  has to pressure the best player, or the answer has nothing to improve. Iron Crossing and The Last Hour's Rewind are
  not measured.

### Backlash's pool runs out on a steady healer

Backlash turns only the next 400 points that would heal or shield its enemy, then ends. On an ordinary enemy that
keeps healing (a Mender, a regenerator) it may now end before its time, which may weaken the Burst's Backlash in
normal play; it is left for after the boss work. TowerBench, before and after the pool (Dec 13 2026): Hex of Backlash
worth 6.36 then 7.36 (price 30, the report suggests 5); the full Hexer's regen score 12.48 both times (9.31 without
the node), resist 21.92 then 22.16. On the bench's regen scenario the pool does not run out within the hex's time.

- **Where:** `BacklashHex` (`td.tower.burst`, its pool), the Burst's Hex of Backlash node, and what spends the pool
  (`td.effect.RestoreGate`).
- **Approach:** measure the Burst's Backlash builds before and after any change with `TowerBench`, on a scenario whose
  healers outlast 400 points in a hex's time. Options: a pool that refills per cast, the pool lasting its time as
  well, or a pool grown with the tier.

### Two rules of Backlash wait for the owner

1. A Heal strikes at once for all it would give, up to the pool, and what is left lands shorter. The other way is to let
   it land and turn each tick of it as it comes, like Regeneration. That takes about half of the code of Backlash away,
   and a long Heal then strikes only for what falls inside the hex's time.
2. A Shield strikes for its bare points, while a Heal strikes for what the enemy's spirit makes it worth. Under Dead Zone
   a Heal therefore strikes for nothing and a Shield for all its points. One rule for both would be: a restore strikes
   for what it would have given.

- **Where:** the Heal and Shield cases of `td.effect.RestoreGate`.
- **Approach:** the owner decides each, after `TowerBench` on the Hexer's Backlash builds before and after, on a scenario
  with Heals. `docs/GAMEPLAY.md`'s row of Backlash follows the choice.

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

The Scorcher's numbers are tuned on the tower bench (`shipped/FEATURE-scorcher-oil.md`) and not played since it runs on
oil; its prices sit under their worth on purpose, and Thermal Shock and how fast a full tank comes back between
packs are what the bench does not show. Weighed on paper only: the pool rule every burn, poison and Soulfire
follows (100 fuel in 4 s, pulses four times a second) and the fuel the Mortar's ground and the Blight now give,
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

### The bosses' ability numbers are only estimated

The heals and shields of the ranked enemies and the Warding affix are set as shares of the same rank's Walker (an
ally heal about 4% of it a second, a death heal about 40%, a cast or death shield about 30%) or of the enemy's own
health (a self-heal about a fifth a second, a panic shield a quarter), and weighed with `EnemyPowerReport`. What the
report cannot weigh is a boss's: one enemy alone on a test lane says little about a boss fight, and an idle heal
never fires against the rig, which never leaves an enemy alone.

- **Where:** `WardenEnemy` (its seal's term, shell and what it lets through, regrowth and feed, the Frenzy, the Drones
  and Nurses it calls), the Runner
  Champion's Recover in `RunnerEnemy`, the other unique enemies under `td.level`.
- **Approach:** `PlayCheck --level hive` on several seeds for the Warden encounter, reading the last round's leaks
  and how close the best effort comes; the dev panel's wave script box spawns it on demand. Separately, the Mortar
  alone survives The Amber Hive on some seeds (seed 2, before and after this tuning), which the play check's rule
  forbids.

### The Warden's health and price are picks

Its health is the sum of the three bodies it replaced, and its price a first guess; neither has been played.

- **Where:** `WardenEnemy.warden`.
- **Approach:** the owner sets both from play of The Amber Hive's last round, as for every boss's health.

### The Keeper's packs name their members without rank or count

Its sheet lists who its packs bring, but not each pack, nor the ranks and counts, which the squads hold:
`CastMechanic.says` has no enemy names to word them with.

- **Where:** `PackCallRule.says`, `AbilityText` (`MechanicAction`).
- **Approach:** hand `says` the sentence's `Words`, so `PackCallRule` words each pack as `BirthText` words a squad.

### Only one level sends a type boss

The Ghost's boss ends the Rift's last round. The other twelve are reachable only from the dev panel, so how they meet a
round has not been played: one with an escort, one whose company gets through with lives to spare, two at once.

- **Where:** the wave scripts of the levels under `td.level`; the feature request's "Still open"
  (`docs/features/shipped/FEATURE-champion-rank-and-type-bosses.md`).
- **Approach:** the Relay's boss goes only to levels whose defences use Beacons; the owner picks the rest. Each placement gets a boss power of its own (`boss140 walker`, as
  `docs/WAVE-SCRIPTS.md` says), and its level is played again with `PlayCheck`.

### The type bosses' bounty, score and shares are guesses

Each boss's health at 100 is set from `BossBench` (`docs/BALANCE.md`), but its bounty, its score and the shares its
abilities give (the Skirmisher's shield for each point of agility too) are first guesses, and most of the thirteen
have not been played at that health.

- **Where:** each type's boss step in the `td.enemy` type (`thenBoss`, `withHealthAndPrice`).
- **Approach:** the owner plays each where a level sends it, or from the dev panel, and sets them by hand; a placement's
  power goes into its wave script (`BossCheck` gives its limit), never into the health at 100.

### No tool finds a boss's credit boundary

A boss was to have a credit boundary: the least credits that can kill it with the best build, which a level's author
reads to know what the level must pay out before it. `BossCheck` reports the credits the stored play had and searches
none.

- **Where:** `BossTrial`, `BossCheck`.
- **Approach:** the search `PowerLimit.of` does over the power, over the credits instead, with the boss at its own
  health.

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
the feature request's paper values and were never measured in play.

- **Where:** `AttackProfile.DEFAULT_CRIT_MULTIPLIER` and the Sniper's constants and nodes in `SniperTower`.
- **Approach:** in the bundle's final balancing, measure each Sniper build with `TowerBench --towers sniper`; every number
  here is a named constant.
