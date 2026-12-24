# `td.tower` (+ `targeting`, `upgrade`, `proc`, `ability`, `spell`, and a package per kind: `burst`, `obelisk`, `aerie`, `scorcher`, `beacon`, `sniper`, `mortar`)

Each kind's own constraints are in its package's `CLAUDE.md`.

## Towers

- A kind is put together by its `<Kind>Factory.of`, the one class of its package that names `TowerParts` (ADR 0058): it
  builds every part that is handed a shared part or a collaborator of the world. The kind's constructor keeps what it is
  handed and builds only its own state, from values. What a kind's nodes make of it now is a part its other parts read
  (`AerieSpecCache`), never a lambda into the tower. A job every tower shares is a part, never a method added to
  `ComposedTower` for a kind's sake.
- A tower's class, package, `TowerFactory.Type` constant and node id prefix carry the name the game shows (`BurstTower`
  in `td.tower.burst`, `BURST`, `burst.hex_of_doom`): renaming a tower renames all four and raises
  `GameSaveText.FORMAT`. A fork that renames the tower says so in its kind's `displayName()`; the id and `Type` stay.
- Every hit and effect goes through the `TowerHits` a tower is handed, never `enemy.doDamage`.
- What a kind's turn reaches reads the tick through its `TurnClock`, never a tick field of its own. A beat on a clock
  counts `waves().tickOfWave(gameTime)`, never the bare game time, so a loaded game beats on the same ticks.
- What a tower has in flight lands through `Arrivals.takeDue`, never by popping the head of its list.
- What the renderer reads of a tower's shots, traces and marks is a record in the kind's package, or beside the
  shared part that leaves it (`ShatterMark`), never one nested in the tower class, and a point in it is a `Vec2`.
- What rides the ice a tower made reads that tower's own `IceLedger`, never the freeze on the enemy alone; a Shatter
  bursts through a `ShatterBurst`, whichever tower's ice it is.
- Every tower's cadence is its `FireClock` (the Scorcher's its `Tank`) run at `attackRate()`, the Aerie's nest
  faster while its Alarm sounds: no counter that carries an attack rate rounds to a
  tick.
- Every wave starts with every tower ready (ADR 0021): a kind's fight state (its `FireClock`, targets, counters,
  stores) is one `*Fight` holder that `endFight()` replaces whole, and a part of the kind with fight state of its own
  does the same in its own `endFight()`, which the kind's calls. Ready is what waiting with nothing in reach leaves (a
  full nest), never what the wait's length leaves. A mark of a moment the tower made, kept by `MomentMemory` for the
  presentation, is no fight state, since nothing in the game reads it (ADR 0027): it may outlast `endFight()`.
- A flat damage figure a shot or missile kind adds is a `TowerStat` in `StatUnit.DAMAGE_PER_HIT`, set through a
  `TowerModifiers` factory that takes points (as `HEAVY_DAMAGE`); never a field added to `stats.damage()`, which is in
  damage units.
- Ask a tower (`buffFor`, `prismMark()`, `aimsSingleShots()`), never test its type: `BeaconTower.lights`' one check stays the only one. A
  kind finds a tower of its own kind only through `TowerVisitor.beaconOf`/`mortarOf`, never a visitor of its own (it
  would name every kind).

## Targeting

- Compose a `TargetQuery` with a `TargetSelector`; don't hand-roll a scan over `EnemyRegistry.getEnemies()`.
- Invisibility is tested only through `InRangeTargetQuery.visible` (what a tower may aim at or be triggered by),
  `everyone` (what an area touches) or `around`, chosen per action, never per tower kind. A point the caller holds
  goes in as a `Vec2`, never cut with `(int)`.
- A tower that picks one target wraps its selector in `PreferringSelector.priority`; the preference is enemy state,
  never a player choice.

## Stats, buffs and abilities

- Every attack starts with `arming.beginShot()` and uses the stats it returns, not the published ones; a hit that lands
  ticks after its shot carries them to where it lands. A spell that fires no shot of the tower's attack (a cloud, a
  ring, a loose captive) is no shot: it uses the published stats, counts for no shot-counting proc and spends no
  next-shot status.
- A tower that gives other towers anything says so in `emitsBuffs()`: what a tower receives is derived from
  `buffFor`, never stored.
- Author bonuses with `TowerModifiers`. How long a tower's timed buffs last is `BUFF_DURATION`: every effect goes
  through `hits.apply`, and nothing else on the tower scales how long it lasts.
- A temporary or next-shot self-buff is a `TowerStatus` granted with `statuses.grant` (another tower's with
  `receiveStatus`); a cast that primes the next shot grants `TowerStatus.primedShot`. A named buff, debuff or mechanic
  is a `TowerTerm`.
- An ability's bar fills only through `abilityBars.earn` and is spent only through `abilityBars.castReady`, or for a
  player's spell (`Ability.castByPlayer`) through `abilityBars.payForPlayerCast` once the cast took (an aimed spell as
  it fires), but for a bar its mechanic
  replaces as the tower changes (the Scorcher's Strain, renewed with each captive): that mechanic
  earns into it itself, on the game loop, from what the tower reports. A cast
  never takes the place of the normal attack, but a spell that takes aim holds it silent while it aims. A bar is
  fight state unless its ability keeps it (ADR 0051): then the save holds it as the tower's charge, never a save line
  of the kind's own.
- A player's spell is cast only when the player asks (ADR 0053), never in the kind's turn. Where the tower would cast
  it on its own is `SpellCaster.ownAim`, which only the house caster (`td.spell.AutoCaster`) uses; a caster's
  `preview` and `cast` run one check, so what it shows as valid is what it casts.
- XP comes only from `ExperienceAwarder`, once per finished walk, and from a Beacon's nodes (`beacon/`): never per
  hit, per kill or per tick. Whether a walk reached a tower is decided at walk end, never tracked per tick.

## Upgrade tree

- `UpgradeTree.xpMet`/`isOpen` are the one check for a tier: never compare XP to a tier's number elsewhere.
- One-of choices are an `UpgradeCluster`, never a condition in `requires`. A tower whose identity is a fork has one
  fork cluster (`UpgradeTree.forked`). A tower's range upgrades are its own nodes under the shared `RangeNodes` ids.
- A node is data (`withModifiers`, `withEmission`, `withProc`, `withHitBonus`, `withTargeting`, `withCapability`),
  never a field it mutates: a number a node changes is a `TowerStat` when the tower has it from the start, else it is
  in the spec of the mechanic the node adds.
- A node that adds a mechanic brings a `*Mechanic` class in the kind's package, listed in its `MechanicCatalogue`.
  Mechanics are pure: no tower, no world.
- Never hand-write a node's bonus into a tower's description (`UpgradeNode.bonuses()` derives it); a node carries no
  note. A number a mechanic's words quote lives in the mechanic, or in the rule it describes, never in the tower class.
- The mechanic of a tier's own node leads its words with the term it is about, and lists in `applies()` every effect
  it puts on enemies or towers: the shop's "Free" row names that first term, then what the mechanic applies.
- Every attacking tower applies `arming.adjustment(...)` to each hit it computes and reports each landed attack with
  `arming.report(...)` after its mechanics settled it; a dodge is never reported. A hit aimed at one enemy is
  `asAimed()` and lands through `hits.land`.
- A dead zone goes on the `Reach` (`withDeadZone`), never `and`ed onto the query.
- Nodes change only through `buyUpgrade`, `buyPath` and `downgrade`, the UI's included; each is check-and-act, so don't
  pre-check affordability.
- Saves store the ids a tower owns: keep a surviving node's id, and raise `GameSaveText.FORMAT` when a change moves,
  removes or re-gates nodes (ADR 0023).

## Adding a tower

1. A package `td.tower.<name>`: a `final` `TowerKind` with a `BASE` (`TowerBaseStats`), a package-private constructor
   that keeps the parts it is handed by name; a public `<Name>Factory` whose static `of(parts, mechanics, ...)` builds
   those parts and calls it; its `*Upgrades` content class with one `UpgradeTree.of(...)` (`forked(...)` with a fork) and its `MechanicCatalogue`; its `*Sheet`
   (`TowerSheetContent`). `TowerFactory` builds its `TowerBlueprint` from the tree and hands the kind's factory
   an `OwnedMechanics` on the catalogue and the world's collaborators, never a part of the kind: the kind reads its mechanics only from what it is handed, never from `*Upgrades.MECHANICS`, so a
   test hands it fixture nodes and mechanics.
   Its signature is its Tier 0's own node, held from the start: a tier like the others, listed under
   `UpgradeTree.tierNodeId(0)`. Where the signature is the basic attack itself, that node's mechanic names and describes
   it, and the sheet says what the tower applies only through its nodes. Anything else the tower does is a node, never
   built into the bare tower.
2. A `TowerFactory.Type` constant, its typed method (as `sniper`) and `createTower` case; its factory in `TowerFixtures`; the
   package in the tower lists of `checkstyle.xml` and `checkstyle-imports.xml`.
3. A `TowerVisitor` method; the compiler leads to every visitor.
4. In `td.ui.tower` a `*Works` family with its designs, listed in `TowerWorks`, and a `*EffectFrameBuilder` that
   `TowerEffectFrameBuilder` hands it to; a `td.ui.render.TowerLook` constant and its row in
   `td.ui.paint.TowerLooks`; a `Palette` tone read by `RoleColors.colorFor`; a `td.ui.paint.TowerTermPictograms` row
   per new `TowerTerm`; a `td.ui.paint.PerkPictograms` row `<name>.tier.0`, the glyph of its Tier 0 node; its
   `td.ui.upgrade.UpgradeTreePlans` row. The switches with no `default` name the rest.
5. `docs/CONTENT.md`'s tower table, and a `CLAUDE.md` in its package.
