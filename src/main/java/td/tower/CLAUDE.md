# `td.tower` (+ `targeting`, `upgrade`, `proc`, `ability`, `beacon`, `scorcher`, `mortar`, `obelisk`, `aerie`, `sniper`, `burst`)

## Towers

- Every tower is one `ComposedTower`: the parts `TowerAssembly` wires and one `TowerKind`, the behaviour of its kind
  (`SniperTower`, ...). No class here extends another (ADR 0031). A kind is built only by `TowerFactory`, its
  constructor names the parts it uses (never `TowerParts` whole) and it never knows the tower it is built into: a job
  every tower shares is a part, never a method added to `ComposedTower` for a kind's sake.
- A tower's class, package, `TowerFactory.Type` constant and node id prefix carry the name the game shows
  (`TowerFactory.Type.displayName()`): `BurstTower` in `td.tower.burst`, `BURST`, `burst.hex_of_doom`. Renaming a tower
  renames all four and raises `GameSaveText.FORMAT`.
- Every hit goes through the `TowerHits` a tower is handed (`hits.deal`, `hits.land`), never `enemy.doDamage`. It accumulates the
  damage that *landed* (what `doDamage` returns) and won't count a kill on an already-dead mob,
  and it stamps the tower's own `AttackOrigin` on the attack, so an effect can tell this tower's
  hits from another's.
- After `doCleanup` (sell or teardown), nothing lands through `TowerHits`, because a burn the tower applied
  keeps ticking. A tower that subscribes to anything unsubscribes in `doCleanup`.
- A kind's turn is `act(gameTime)`; what its turn reaches reads the tick through the `TurnClock` it is handed, never
  a tick field of its own. A projectile lands before the towers act, so its hook (`PointImpact`, `MissileGuide.land`) takes the tick
  it is passed.
- What a tower has in flight (bullets, stones, hops, curses) lands through `Arrivals.takeDue`, never by popping the
  head of its list: a shot fired later may land sooner.
- What the renderer reads of a tower's shots, traces and marks is a record in the tower's sub-package, never one nested
  in the tower class, and a point in it is a `Vec2`; a record only the tower reads stays private in it.
- What every tower measures from comes from its `TowerSite`: `cellPixels()` for the board scale, `viewpoint(range)` for
  its spec's reach, `bearingTo` and `turn` for a turret. A kind never reads `getBoard().scale()` or builds a
  `Viewpoint` of its own.
- Range checks compare squared distances (`rangeReal2()`); no `Math.sqrt` in per-tick scans.
- A tower that hits every tick passes `coolDownMax = 0`; one whose cadence is not a cooldown also builds its own
  cadence row in `attackRows`.
- Every tower's cadence is its `FireClock` run at `attackRate()`, never a cooldown counted in whole
  ticks: the clock keeps the fraction a rate leaves over, so a buff is exact (a 10% faster Obelisk hits 22
  times in 20 ticks, a second hit in the tick the remembered tenths reach a whole). A shot that waits
  longer or shorter than the base spends more or less than one period. No counter that carries an attack rate
  may round to a tick.
- Every wave starts with every tower ready (ADR 0021): `endWave()` at the clear and `readyForWave()` at the send drop
  what the wave built up. Shared state resets in `ComposedTower.endWave`, mechanics are renewed, and each kind's own fight state
  (its `FireClock`, targets, counters, stores) is one `*Fight` holder that `endFight()` replaces whole; a part of the
  kind that keeps fight state of its own holds it the same way and replaces it in its own `endFight()`, which the
  kind's calls. Ready is
  what waiting with nothing in reach leaves (a full nest), never what the wait's length leaves.
- A turret or beam starts at `TowerSite.restHeading()` (toward the nearest path point) and, between waves with nothing to aim at,
  `settle()`s back to it; `takeRestPose()` snaps it there as a wave starts. A beat on a clock counts
  `waves().tickOfWave(gameTime)`, never the bare game time, so a loaded game beats on the same ticks.
- Each tower's own constraints are in its sub-package's `CLAUDE.md` (`burst/`,
  `aerie/`, `obelisk/`, `mortar/`, `scorcher/`, `beacon/`, `sniper/`).
- A tower whose fork renames it says so in its kind's `displayName()`; the id and `TowerFactory.Type` stay.
- A missile's speed and size are tower stats: `TowerStat.PROJECTILE_SPEED` in cells a second, so it holds at any
  board scale, turned into pixels a tick only through `pixelsPerTick`, and `PROJECTILE_SIZE`. Shown as
  `TowerStatRow.PROJECTILE_SPEED` and `PROJECTILE_SIZE`, and drawn from the same `ProjectileStats`.
- A flat damage figure a shot or missile kind adds to the tower's is a `TowerStat` with `StatUnit.DAMAGE_PER_HIT`, set
  through a `TowerModifiers` factory that takes points (as `HEAVY_DAMAGE`); never a field added to `stats.damage()`,
  which is in damage units.
- Never `instanceof`/cast a tower. Use `TowerVisitor`, or ask the tower (`Tower.buffFor`, `Tower.prismMark`).
  `BeaconTower.lights`' single "is this a Beacon" check stays the only type check; a kind finds a tower of its own kind
  only through `TowerVisitor.beaconOf`/`mortarOf`, never a visitor of its own (it would name every kind).

## Targeting

- Compose a `TargetQuery` (filter; `and`, `or`, identity `all()`, absorber `none()`) with a
  `TargetSelector` (picks one). Don't hand-roll a scan over `EnemyRegistry.getEnemies()`.
- Targeting takes an `EnemyRegistry`, never `GameWorld`, so `td.projectile` can reuse it.
- `InRangeTargetQuery` only through `visible` (what a tower may aim at or be triggered by),
  `everyone` (what an area effect touches, hidden enemies included) or `around` (everyone near an enemy but itself);
  a point the caller holds goes in as a `Vec2`, never cut with `(int)` to ask. Test invisibility nowhere else:
  a tower picks per action, never per tower kind. `NearestSelector` is centred on any point
  (missiles retarget around themselves). `RandomSelector` takes a `RandomSource`. A tower that picks
  one target wraps its selector in `PreferringSelector.priority`, so an enemy under `PRIORITY` wins
  while in range, then one past `td.path.FinishLine`, then a taunter; the preference is enemy state, never a player
  choice. A `TargetPriority` picks from what the tower tells it in a `PickContext`.
- A hit bonus that holds on every hit and scales by focus alone is standing (`HitBonus.standing`): it is part of the
  tower's stats at the focus the tower holds (`published.holdFocus`), never folded into a hit, so the Info pane shows it live.
  A hit bonus's range (`HitAdjustment.range`) picks and reaches the target, so only a standing bonus may add it
  (`HitBonus` rejects any other).
- `InWedgeTargetQuery` tests the *current* heading from `TurretAim.currentRadians()`, the same
  angle the head is drawn at. It is deliberately not built on `SonarSweep`.

## Stats and buffs

- A tower's stats are `TowerStat` keys resolved by the shared `td.stat` formula into one immutable
  `TowerStats` (correlated fields, read by the tick thread). A tower reads them from the `TowerStatPublisher` it
  is handed (`published.stats()`), which publishes them with the nodes they were worked out for as one value.
- Layers: base, held nodes (`UpgradeTree.heldModifiers`: owned ones and earned tiers'), held statuses, standing hit
  bonuses at the focus held, then received
  emissions (`buffFor`), then disruption × `DISRUPTION_TAKEN`. An aura never receives an emission.
- What a tower receives is **derived, never stored**: a fold of `buffFor(this)` over every tower that
  `emitsBuffs()`, so a tower that gives anything says so there.
  `recalculateStats()` runs on every tower whenever the roster or any upgrade changes, and in the
  towers phase whenever a tower that `emitsBuffs()` republished in `beginTick`.
- Author bonuses with `TowerModifiers`. Attack speed is a fraction that adds: `rate = 1 + Σ`, held
  to `[-0.75, 9]`. Every tower's cadence is its `FireClock` advanced by `attackRate()`.
- Enemy disruption reaches a tower only through `GameWorld.disruptions()`, sampled at its centre in
  `beginTick`, and folds in as negative attack speed and range in cells, times `DISRUPTION_TAKEN`. Blinding fields
  (`GameWorld.zones().disruptionAt`) add to it a miss chance: `TowerHits.land` rolls it for every hit, and a miss
  reads as a dodge.

- A temporary or next-shot self-buff is a `TowerStatus` granted with `statuses.grant` (another tower's
  with `receiveStatus`): the same `TowerTerm` restarts, different terms stack. A named buff, debuff or
  mechanic is a `TowerTerm` (title, side, sentence from effect mentions).
  Every attack starts with `arming.beginShot()`, which spends shot charges and returns the stats for that
  attack; use them, not the published ones. A hit that lands ticks after its shot (a bullet, a shell)
  carries those stats to where it lands and never reads the live ones there.
- How long a tower's timed buffs last is a stat (`BUFF_DURATION`). Every effect goes through `hits.apply`; nothing
  on the tower scales how long it lasts.
- `hits.deal` sends the hit with `TowerStats.attack()`; a special shot passes a one-off profile.
  Damage that ticks goes through `hits.dealPeriodic` and never crits.

## Abilities

- An ability that charges up (`td.tower.ability`) is an `Ability` (its term, its currency's term, a whole cost) in an
  `AbilityCharge` that the node's mechanic holds and hands out through `Mechanic.ability()`. Living with the mechanic,
  its bar starts over whenever the mechanics are renewed, so every wave starts it at one unit (ADR 0021).
- The tower earns through `abilityBars.earn`, which fills every owned ability's bar at once, and casts through
  `abilityBars.castReady`, which tries each full one in purchase order and pays only for a cast that found a target. A
  cast never takes the place of the normal attack. Never fill or spend a bar another way.
- Every number of an ability is authored in units (`AbilityUnits.whole`, `of`, `forDamage`); the finer count the
  value keeps is never shown or tuned.
- A cast that primes the next shot grants `TowerStatus.primedShot`: casts queue, and each shot spends one.

## Experience

- XP comes only from `ExperienceAwarder` (and a Beacon's Breakthrough, `beacon/`), once per finished walk (`WalkEndListener`): the bounty
  to every tower that `reached` the mob, and once to every tower buffing one of those. Never per
  hit, per kill or per tick.
- `reached` is decided at walk end, never tracked per tick: the mob went live after the tower was
  built (`entryOrdinal` against the count the tower recorded) and its walked stretch passed within
  `TowerStats.reachReal()` (range before disruption). A tower with no reach on the path (the Beacon)
  returns `false` and earns through the towers it lights.
- What a tower adds to another's XP is derived like a buff: `Tower.xpBonusFor(earner)` summed over every
  tower at award time (Kinship, Mentor). The fraction XP cannot hold carries in the earner
  (`earnXp(bounty, bonus)`), so a small bonus is never rounded away.
- `ExperienceAwarder` runs on a tick for every finished walk, so it stays a pass or two over the towers, never
  a pass over towers inside a pass over towers inside a pass over the reached ones.
- `TowerExperience` publishes XP through one `volatile`; only the game loop earns.

## Upgrade tree

- A tree is tiers (`UpgradeTier`: the XP that opens it, a `bonus` of any stats, `perks`, procs, and
  `withMechanics()`; `standard()` for every tower; tier 0 has none of them). A tier above 0 with a bonus, a
  perk or mechanics has its own node, which the tree makes (`tierNodeOf`, `tier.N`) and which carries them; its
  mechanics are the catalogue's entries under `UpgradeTree.tierNodeId(n)`. A tower reads procs from `heldNodes`, and
  `OwnedMechanics.grant` holds the earned tiers' mechanics, which it syncs on the game loop as the earned count moves,
  so a granted tier's perk and mechanics act from its XP, are renewed with the rest and come back with a loaded game's
  XP. A tier's node is granted (`isGranted`): held from its XP, never offered, owned, sold or
  saved. `xpMet`/`isOpen` are the one check for a tier: never compare XP to a tier's number elsewhere.
- A tier's node counts from `tiersEarned` (earned XP, never playtesting's waiver): `heldNodes` is the
  one list of what a tower's own stats, procs, applied effects, the info pane's parts and the node previews read. It is never refunded.
  `earnXp` republishes every tower's stats when it opens a tier.
- Build a node with `UpgradeNode.of(id, name, PRICE)`, then `inTier(n)` and `after(previous)` for a follow-up in the
  same tier or a later one. A node with nothing before it and nothing after is an orphan. A tower's range upgrades
  are its own nodes under the shared `RangeNodes` ids.
- One-of choices are an `UpgradeCluster` on the tree (its clusters), never a condition in `requires`: members share
  a tier and a price, one is active, and switching between waves sells what followed the old one
  (`switchFor`). A tower whose identity is a fork has one fork cluster (`UpgradeTree.forked`), which
  renames the tower; it buys, switches and shows as any other cluster.
- A tier's singles are its nodes in no cluster (`singlesIn`); `Tower.buyEach` buys them in the order the panel shows
  them, passing over what is not on offer or not affordable.
- Never hand-write a node's bonus into a tower's description: `UpgradeNode.bonuses()` derives it
  and the Upgrades panel shows every node's.
- A mechanic says what it adds (`describe()`), built from its own constants; a node carries no note. A node's hover
  lists `Tower.wordsOf(node)`: the node's data rows, then its mechanics' words. A number a mechanic's words quote lives in the mechanic, or in the delegate or effect
  rule it describes, never in the tower class.
- `buyUpgrade` (one node) and `buyPath` (a node with every node it needs, one charge) are the only ways in,
  and `downgrade` the only way out; all three are check-and-act (they return `false` without effect).
  Don't pre-check affordability.
- Saves store the ids a tower owns (`TowerSave.nodes`): keep a surviving node's id, and raise
  `GameSaveText.FORMAT` when a change moves, removes or re-gates nodes (ADR 0023).
- A node is data: `withModifiers` (its own stats, flat, through `TowerModifiers`), `withEmission`
  (what an aura gives). A number a node changes is a
  `TowerStat` when the tower has it from the start or it belongs to the Attune mechanic; any other
  number belongs to the mechanic a node adds, in that mechanic's spec, set by its mechanic. Never add a
  field a node mutates. `TowerStatCatalogueTest` rejects a node that changes a stat its tower
  doesn't set.
- An upgrade that applies a generic effect, grants a status, changes a hit conditionally, picks a target
  or flips a capability is data on its node: `withProc`, `withHitBonus`, `withTargeting` (the first
  owned node that sets one decides), `withCapability`. Every attacking tower applies
  `arming.adjustment(...)` to each hit it computes and reports each landed attack with `arming.report(...)` after
  its mechanics settled it; hit bonuses add. A hit aimed at one enemy is `asAimed()` and lands through `hits.land`;
  a dodge is never reported nor settled by mechanics that answer a landed hit.
- Never check `owns(...)` in tower code; Checkstyle rejects it.
- A node that adds a mechanic brings a `*Mechanic` class, in the tower's own package. A static `MechanicCatalogue`
  says which mechanics each node brings, and the kind's `OwnedMechanics`, which it hands over through
  `ownedMechanics()`, builds its own as tiers are earned and nodes are bought and downgraded. Mechanics run in
  `heldNodes` order (earned tiers', then purchase order) through `refineSpec` (and the tower's per-hit hooks); they are pure (no tower, no
  `GameWorld`).
- Mechanics widen or narrow whom a tower may hit through its `Reach`. A dead zone goes on the `Reach`
  (`withDeadZone`), which applies it last, so it holds whatever order the mechanics were bought in;
  never `and` one onto the query.
- The UI reads the tree's queries and `upgrades()`, and changes nodes only through `buyUpgrade`, `buyPath`
  and `downgrade`; the tower is the source of truth.

## Adding a tower

1. A `final` `TowerKind` in the tower's own package, composing `td.tower.targeting` pieces, with a `BASE`
   (`TowerBaseStats`) that sets every non-universal stat the tower reads (`withCritChance`/`withCritMultiplier` for
   innate crit), a package-private constructor that names the parts it uses, and a public static `blueprint(...)`
   (the `TowerBlueprint`: which parts the kind is handed, and what of the world).
2. A `TowerFactory.Type` constant, its typed factory there (which builds the kind's `blueprint`), its `createTower`
   branch, and its typed factory in `TowerFixtures`.
3. A `TowerVisitor` method; the compiler then leads to `TowerSpriteFrameBuilder` and
   `TowerEffectFrameBuilder`, whose method hands the tower to its own effect builder (`SniperEffectFrameBuilder`
   and so on), all in `td.ui.tower`.
4. A `TowerLook`, its row in `TowerLooks` (colour, a colour per tier), in `TowerIcons` (its toolbar mark) and in
   `TowerFoundations` (naming its builder: a foundation per tier and pose, a head if it aims, in the tower's own
   `td.ui.tower` class, `SniperFoundation` and so on), the cases in
   `TowerSpriteFrameBuilder.lookFor` and `bodyPaletteFor`, and that tone's `Palette` constant, whose
   `RoleColors.colorFor` case reads the row.
5. Its tree, named in its blueprint: one static `UpgradeTree.of(tiers, nodes, clusters)` (`forked` with a fork), its
   nodes listed tier 0 first, in a content class of the tower's package (`*Upgrades`) beside
   the `MechanicCatalogue` of what its nodes bring. The tower reads the few nodes it needs from there by name. Anything the tower does beyond its basic attack is a tier 0 node, never
   built into the bare tower.
6. Its `TowerSheetContent` answers, a "none" included: `attackRows`, `unlistedRows`, `baseApplies`, `readout`, and a
   `heading()` whose targeting says whom it aims at and whose description, for the shop only, what no row does. The
   sheet is a `*Sheet` class in the tower's package, which `sheet()` hands over; what it reads of the fight it asks of
   the part that holds it.
7. `docs/CONTENT.md`'s tower table.
8. A `CLAUDE.md` in the tower's sub-package for its own constraints, and its name in this file's pointer.
