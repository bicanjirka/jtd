# Quality work: `td.tower`

> **Finished on 2026-11-29 (tag `quality-done`); a record of that work, not today's state.** The rules that bind are in the root `CLAUDE.md`,
> `docs/DESIGN.md` and `checkstyle.xml`; what is still open is in `TODO.md`. `checkstyle-debts.xml`, cited here with lines, is empty since.

## Open (2026-11-29, after the run)

Every phase was carried out. Two lines its "Done" asks for are still in `checkstyle-debts.xml`: `fanOut` of `BurstTower` (37 types of 30) and `MortarTower` (43). What is left in each is the kind's fixed surface (the records the UI reads, the statics the save and the bench call, the `TowerKind` contract, the collaborators its blueprint hands over, its parts); a further cut would be a forwarder. They fall when the UI and the save read a part's records from the part. Also open: `MortarImpact` scans `getEnemies()` where `AllTargetQuery` exists; `TowerRecord.paid` is not read by `restore`.

For one agent. Read [`README.md`](README.md) §6 (the contract) first; it applies to every phase here.

**Scope:** `td.tower` and `targeting`, `upgrade`, `proc`, `ability`, `aura`, `cinder`, `mortar`, `pulse`, `seeker`,
`sniper`, `splash`: 263 files, 17,600 lines, 576 tests in 9,200 lines.
**Starts after:** [`tests.md`](tests.md) phase 1 (towers in tests are built through `TowerFixtures`).
**Read first:** `td/tower/CLAUDE.md`, the seven sub-package `CLAUDE.md` files, ADRs 0004, 0015, 0021, 0023, 0024,
0028, 0031 (the decision this document carries out), and `docs/features/shipped/FEATURE-next-gen-final-code-review.md` (what was already tidied, and what it
decided to keep: do not re-open "Kept" rows).
**Harness:** every phase from 2 on touches per-tick code. Run `td.PerformanceHarness` and its `beacons` loadout
before phase 1 and after each phase.

## The beacons tail after composition

- The `beacons` loadout's tick p99 rose over its 1.0 ms budget as the parts left the base class; p50 held. No needless
  recompute came back: a scratch counter counts 15.681 stat publications per tick before (594fb5d5) and after alike,
  and no tick-phase fan-out fires. The slow ticks are tier rises that republish the board several times, each
  publication folding what all 181 towers give (700 to 850 publications in each tick over 1 ms). GC is not the tail.
- What grew was the cost of one fold: `ComposedTower.emitsBuffs` and `buffFor` called `kind().emitter()`, whose
  receiver class varies by kind, so the compiler stopped inlining the fold (JFR, samples under the publication: 736
  before, 844 after, of them 347 in `emitsBuffs` alone).
- Bent: `ComposedTower` holds the `BuffEmitter` its kind hands out once, as it is built (`TowerKind.emitter()` is asked
  only then). Samples under the publication 608. Beacons tick p99 1.065/1.049 -> 0.871/0.885 ms (594fb5d5 in the same
  session: 0.932/0.948), p50 0.155; default 0.678/0.651 (before 0.702/0.713); zones 0.255/0.251 (0.259/0.262). Frame
  build and allocation unchanged.
- Tried and dropped: `BeaconLight.given` without its `Optional` chain moved the number within noise, so it is not bent.

## Kinds under their limits, as carried out

- Each kind gave up the jobs it already did apart, as package-private parts in its package: the Aerie its sheet,
  brood (the nest and the counts toward a Release), ice and impact; the Beacon its light (the spec fold and the light
  it gives), Prism and sheet; the Sniper its focus (`SteadyAim`), flights, rifle, sights and sheet; the Burst its
  lightning, hexes, passive, blasts, casts, flight and sheet; the Mortar its rules (the spec fold), shells (flight,
  blast and ground sizes), magazine (loading and odds), aim, impact, profiles and sheet.
- A part that keeps fight state holds it in a holder of its own that its `endFight()` replaces whole; the kind's
  `endFight()` calls each in turn. What outlasts a wave stays outside the holders: the Sniper's last shot and
  `firedAt`, the Aerie's quiet and fighting clocks, the Beacon's `stirredAt`, the Mortar's blast marks, magazine and
  `firedAt`.
- The kinds keep the queries `td.ui`, the save and the bench read, each a one-line delegate where a part holds the
  answer; no call in `td.ui` changed.
- Aerie, Beacon and Sniper are under both limits; Burst and Mortar are under the file length and still owe `fanOut`
  (37 and 43 types). What they still name is their fixed surface: the records `td.ui` reads of them, the `TowerKind`
  contract's types, the collaborators their blueprint hands them and their parts. A further cut would only move a
  type from the kind to a part that forwards it.
- Helpers only the narrow enemy interface reads take it (`EnemyPosition`, `EnemyTarget`, `EffectStatus`,
  `HeldEffects`). Signatures that hand an `EnemyMob` on to `TargetSelector`, `TowerHits` or a ledger keep it.

## Phase 6 steps 1-2 as carried out

- Every kind sits in its package (`td.tower.sniper.SniperTower`, ... `td.tower.aura.AuraTower`,
  `td.tower.mortar.MortarTower`). Each has a public static `blueprint(...)` that `TowerFactory` calls, so its
  constructor stays package-private; its `BASE` is public because the `td.tower` tests read it.
- Before the Beacon and the Mortar could move, their role visitors left them: the mark a lit tower leaves is
  `KindMark.prismMark()`, stated by every kind and asked through `TowerIdentity`, with `PrismMark` in `td.tower`;
  finding a Beacon or a Mortar is `TowerVisitor.beaconOf`/`mortarOf`. The Cracked length is
  `EffectKind.CRACKED_TICKS` (`Effect.java` is at the length limit). The Mortar is handed the enemies, the random,
  the projectile and zone rosters and a supplier of the level's paths instead of `GameWorld`: ten collaborators, the
  sign its magazine and shell profiles want a class of their own.
- The import map bans the kind classes, not their packages: `TowerTerm` and `TowerInspection` read a part of one
  tower's package (`AimFocus`, `MagazineView`). Only `TowerFactory` and `TowerVisitor` may import a kind.
- `FireClock`, `Arrivals.takeDue` and `MomentMemory.forgets` became public; what of each kind's package nothing
  outside it names became package-private. The kinds' tests stay in `td.tower`: they read `ComposedTower.parts()`;
  the Mortar's `chanceChange` tests moved to `td.tower.mortar.ShellChanceWordsTest`.
- Step 2: the pointer in `td/tower/CLAUDE.md` no longer asks to read a package's rules before editing a kind elsewhere.

## Phase 7 as carried out

The paid unlock is deleted, `UpgradeTree` answers with `Optional` where a node or tier may be absent, and each tower's
tree is one `UpgradeTree.of(...)` or `forked(...)` call.

## Phase 4 as carried out

Steps 1 to 8 are done. What the code holds now, where it differs from the text below:

- The parts are `KeptAnswer`, `TowerStatPublisher`, `TowerPurchases`, `TowerUpgrades`, `NodeWording`, `AppliedEffects`,
  `TowerAccount` in `TowerAccounting`, `TowerHits`, `TowerStatuses`, `AbilityBars`, `ShotArming`, `TowerGrowth`, and one
  `*Upgrades` content class per tower package. A leaf takes a part from the base's accessor into a field.
- The owned nodes and the stats are one value in `TowerStatPublisher` (compare-and-set), so no order of publication
  is left to keep.
- `beginShot` is `ShotArming`'s, not the statuses': a shot fires procs that grant statuses and then spends them.
- The Obelisk's field did deal a spent charge on every shot of a tick that held two; it is fixed, with its test.
- `TowerPlacement.startRebuilding` builds a tower a saved game held at the saved price.
- Left in `AbstractTower` for phase 5b: position and geometry (`context`, `centerX`, `centerY`, `coolDownMax`,
  `cellPixels`, `viewpoint`, `bearingTo`, `turnTurret`, `restHeading`, `pixelsPerTick`), the turn (`doTick`,
  `beginTick`, `endWave`, `readyForWave`, `tickNow`), the hooks (`act`, `endFight`, `takeRestPose`, `onKill`,
  `ownedMechanics`, `isPassive`) and what `Tower` still demands. Its `fanOut` (48), `baseClass` and `protectedField`
  lines stay until it goes.
- Still over a limit after their content left: `MortarTower` (769 lines, 63 types), `SplashTower` (756, 53),
  `SniperTower` (42 types), `AuraTower` (39), `SeekerTower` (36).

## Phases 5 and 5b as carried out

- `Tower` declares nothing: it extends fifteen interfaces of two to five methods (`TowerPosition`, `TowerIdentity`,
  `TowerReach`, `UpgradeHolder`, `UpgradeOffers`, `UpgradeBuyer`, `TowerRefunds`, `SheetSource`, `TowerAppearance`,
  `TowerLifecycle`, `BuffEmitter`, `BuffReceiver`, `XpEarner`, `TowerRecordKeeper`, `DamageReadout`). `td.tower.upgrade`
  takes `UpgradeHolder`. `td.ui`, `td.balance`, `td.dev` and the engine still take `Tower`: narrowing them is theirs.
- `AbstractTower` is gone. `ComposedTower<K>` holds a `TowerAssembly` (the parts, wired) and answers `Tower` by asking
  a part or its kind `K`; the type parameter is what lets a test read a kind's own queries without a cast. A kind
  (`SniperTower`, ...) implements `TowerKind` (with `TowerTurn` and `KindWording`) and is built by `TowerFactory`
  from the parts it names.
- `ComposedTower` reaches its parts through the assembly (`made.parts().published()`) instead of one field per part:
  a class that implements all of `Tower` names two dozen types in its signatures alone, so one field per part would
  put it over the fan-out limit.
- `TowerVisitor` hands each method the tower and the kind. The frame builders were edited where they stood; they
  still take `Tower`.
- The five larger kinds still owe their `fanOut` lines, and `MortarTower` and `SplashTower` their `fileLength`
  lines: naming its parts raised each kind's fan-out by about five. The Scorcher's and the Obelisk's sheets moved to
  `CinderSheet` and `PulseSheet`; the same cut (a `*Sheet` per kind) is the first one for the other five, and a
  second is needed after it (the Mortar's magazine and shell profiles, the Burst's spell casting, the Sniper's shot
  chain, the Beacon's lit towers and Prism, the Aerie's nest and wakes).
- `TowerRecord.paid` is still not read by `restore`: splitting the record changes `td.save.TowerSave`.

## What is wrong

### `AbstractTower` is eleven jobs in one class

1,583 lines, 158 methods, 16 `volatile` fields and 12 more mutable ones, 74 collaborating types. By line range
at `7c120504`:

| Job | Where | Notes |
|---|---|---|
| Geometry every leaf measures from | 183-300 | `cellPixels`, `viewpoint`, `bearingTo`, `turnTurret`, `restHeading` |
| Publishing stats and their layers | 280-445 | `publishStats`, `focusModifiers`, `lastingModifiers`, `recalculateEveryTower` |
| Landing hits, the kill hook, effects | 448-575 | `dealDamage`, `landHit`, `dealPeriodicDamage`, `applyEffect`, `onKill` |
| Statuses and shot charges | 576-632 | `grantStatus`, `beginShot`, `refreshStatusLayer` |
| Abilities | 633-660 | `earnAbilities`, `castReadyAbilities` |
| Arming hit bonuses and procs | 662-752 | `hitAdjustment`, `report`, `arm`, `heldNodes` |
| The tick and the wave reset | 196-232, 754-845 | `doTick`, `beginTick`, `endWave`, `readyForWave`, `noteTier` |
| XP and tiers | 857-883 | `earnXp`, `reached` |
| Save record | 889-909 | `record`, `restore` |
| Buying, downgrading, switching, refunds | 332-355, 910-1098 | `buyUpgrade`, `buyPath`, `downgrade`, `switchTo`, `refundFor`, `offeredUpgrades` |
| The info pane's content | 1137-1547 | 400 lines: stat rows, conditions, progress, applies, the inspection cache |

The last one is presentation data assembled inside the domain's base class. It is the largest single block and
the one that changes for a different reason (how a sheet reads) than everything above it (how a tower fights).

Also in it:

- **Protected state no leaf uses.** `boardX`, `boardY`, `rangeBase`, `damageBase`, `critChanceBase`, `selected`,
  `damageDealt`, `killCount` are `protected`; no leaf reads them. `DESIGN.md` §6: private base state.
- **`selected` is UI state.** `Tower.isSelected`/`setSelected` put the player's selection into the domain object,
  as its own `volatile`, while `TowerPlacement` already publishes the selection as one `CellHighlight`.
- **Correlated accounting in separate volatiles.** `damageDealt`, `waveDamage`, `killCount` change together on a
  hit and are read together by the info pane: by root `CLAUDE.md` they cross as one snapshot.
- **An order of publication held by a rule.** `td/tower/CLAUDE.md`: "It publishes `TowerStats` before
  `UpgradeState`". A reader that needs both needs one value.
- One `default` in a switch over a sealed type (line 1251, `appliedBy`), listed in `checkstyle-debts.xml`.

### The leaves reach all of it by inheritance (ADR 0031)

`AbstractTower` has 81 `protected` members, 13 of them fields and 26 of them `final` services the leaves call
(`dealDamage`, `landHit`, `applyEffect`, `grantStatus`, `beginShot`, `hitAdjustment`, `report`, `earnAbilities`,
`viewpoint`, ...). A leaf overrides between 9 (`PulseTower`) and 26 (`AuraTower`) of its methods. So the
interface between the base and a leaf is 81 members wide, nothing narrows it for any one leaf, and the order in
which the base calls the overrides is a contract only `td/tower/CLAUDE.md` states. Inheritance is the strongest
coupling the language has, and this is the one place the codebase uses it for behaviour. `td.enemy` solved the
same problem by composition: one concrete mob that holds its parts.

### A leaf is its content table and its behaviour

Every leaf knows more than thirty other types (`PulseTower` 35 ... `SplashTower` 70, `MortarTower` 76; all seven
are in `checkstyle-debts.xml`). Most of that is not the tower fighting: each leaf declares its `UpgradeNode`
constants, its `upgradeTree()` and its `MechanicCatalogue` beside its turn, so it imports every mechanic class it
lists. The tree is content (`DESIGN.md` §9); the turn is a mechanic. Two reasons to change, one class.

### `Tower` has 54 methods

One interface for the renderer (position, type, visitor), the panels (inspection, upgrades, refunds), the
roster (lifecycle, cleanup), the awarder (XP), auras (`buffFor`) and saves (`record`). It is imported by
`td.ui` (11 files), `td.balance` (6), `td.tower.upgrade` (7), `td.cell` and the engine. `FakeTower` and every
consumer carry all of it. Checkstyle holds it at 54.

### The leaves live outside their own packages

`SniperTower` is in `td.tower`; its parts and its rules are in `td.tower.sniper`. A package `CLAUDE.md` loads
when its package is touched, so editing a leaf loads the shared 208-line file and not the tower's own rules;
`td/tower/CLAUDE.md` patches that with "read it before editing that tower's leaf class here". A duty the reader
must remember (`DESIGN.md` §5).

### Leaf debts already in `TODO.md`

- **Fight state is written twice and reset by hand** (each leaf's field initialisers and `endFight()`).
- **A tower's price is recorded by a constructor duty** (`TowerRoster.priceOf` read in the constructor).
- **Six caches written six ways** (`offeredUpgrades`, `cachedForUpgrades`, `AuraTower.spec`,
  `MortarTower.loadableKinds`, `shellChances`).
- **The Obelisk's field reads live stats after `beginShot` spent them.**
- **A tier's paid unlock is still in the upgrade tree** though no tree uses one.
- **Hemorrhage reads the Mortar's bleed length** (`td.tower.sniper` imports `td.tower.mortar`).

### Smaller

- `SplashTower` 879 lines and `MortarTower` 875 are over the file limit. `AuraTower` has 9 `volatile` fields.
- `SniperTower.getCurrentTarget()` returns `this.target.orElse(null)` (debts file).
- `UpgradeTree`: 649 lines, 60 methods, 11 null checks, 5 `isPresent`/`get` pairs, 5 hash maps.
- `OwnedMechanics` (4) and `TowerRoster` (2) use `synchronized`; check each against the threading rules in root
  `CLAUDE.md` and say in a comment what the lock protects, or replace it with the published-snapshot idiom.
- Three sites still cut a coordinate with a cast to ask a query (`AuraTower`, `MortarTower`, `SniperTower`).
- `TODO.md` names `MortarTower.carriedPayload`, `CauterizeMechanic` and `EmpPayload`, which no longer exist:
  re-point the two entries to the current names or delete what they describe.

## Target shape

```mermaid
flowchart TB
    subgraph kind["td.tower.sniper ... one package per tower"]
        beh["the tower's behaviour:<br/>what it does on its turn"]
        fight[its fight state, one holder]
        tree["its tree and catalogue: content"]
        mech[its mechanics, spec, drawn records]
    end
    subgraph parts["td.tower: the parts every tower is made of"]
        stats[stat publication]
        hits[the hit path]
        status[statuses and shot charges]
        upg[upgrades]
        acct[accounting]
        sheet[sheet content]
    end
    tower["one concrete tower:<br/>holds the parts and one behaviour"] --> parts
    tower --> beh
    beh -->|is handed the parts it uses| parts
    beh --> fight
    beh --> mech
```

- **Delegation, not inheritance.** No class in the module extends another. A tower is one concrete class that
  holds its parts, as `DefinedEnemyMob` does; what a kind brings is a behaviour object.
- **Small classes.** Each part hides one decision, passes the one-sentence test and is tested on values. Expect
  parts of one to three hundred lines; a part that needs more is two parts.
- **Low coupling.** A behaviour names what it uses in its constructor, and no class knows more than thirty
  types. `Tower` is replaced by interfaces of at most five methods, each named for what one consumer does.
- **High cohesion.** A tower's content (its tree and catalogue) is apart from its behaviour; each leaf lives in
  its own package beside its rules; fight state is one value that a wave's end replaces whole.
- **Functional core.** A part computes a value and the tower applies it (`DESIGN.md` §7): what a hit will do,
  which stats to publish, what a purchase changes, what a sheet says.

## Phases

### Phase 1. Close what is one edit away

1. Make the eight unused `protected` fields `private`; give a leaf an accessor only where the compiler asks.
2. Move the bleed length to the bleed: one constant beside `Effect.bleeding` (ask in `effect.md`'s hand-offs if
   that file is being edited; otherwise add the constant and nothing else). `HemorrhageMechanic`,
   `ShrapnelMechanic` and `MortarTower` read it. Delete the `ShrapnelMechanic` line in `checkstyle-imports.xml`
   and the `TODO.md` entry.
3. `SniperTower.getCurrentTarget()` returns the `Optional`; its callers (`TowerVisitor` users in `td.ui`) map
   it. Delete its `orElseNull` line in `checkstyle-debts.xml`.
4. `AbstractTower.appliedBy`: list the `ProcPayload` cases, or make it a query the payload answers. Delete its
   `sealedSwitchDefault` line.
5. The three coordinate casts: `InRangeTargetQuery` takes the `Vec2`.
6. Document or replace each `synchronized` in `OwnedMechanics` and `TowerRoster`.

### Phase 2. Fight state in one holder per leaf

The `TODO.md` entry "A tower's fight state is written twice and reset by hand" is the specification. One leaf
per commit, the smallest first (`CinderTower`, `PulseTower`, `SniperTower`, `SeekerTower`, `AuraTower`,
`MortarTower`, `SplashTower`):

- a private `*Fight` class or record holding every field a fight changes, built by one `new`;
- the field initialisers and `endFight()` both assign `new *Fight(...)`;
- no behaviour change: each leaf's existing tests on wave reset are the proof. If a leaf has none, write one on
  the model of the others before the change (a harm test: state carried into the next wave changes what the
  game decides).

When the last leaf is done, delete the "A new field a fight changes resets there" sentence in
`td/tower/CLAUDE.md` and the `TODO.md` entry.

### Phase 3. Take the info pane out of `AbstractTower`

Lines 1137-1547. Extract a package-private `TowerInspector` (or the name the one-sentence test gives it) that
builds `TowerInspection` from a tower:

- it takes what it reads (the published `TowerStats`, `UpgradeState`, the statuses, the accounting snapshot,
  the held nodes) through a narrow read-only view of the tower, not `AbstractTower` itself;
- the leaf hooks it calls today (`ownStats`, `ownConditions`, `ownProgress`, `baseApplies`, `targetingLabel`,
  `description`, `cadence`, `listsRow`, `dealsByField`, `damageType`, `gives`) become one small interface the leaf
  implements, so a leaf's sheet content is in one place;
- `InspectionCache`/`InspectionBasis` move with it. Fold the cache into the shared holder of step 4 below.
- `inspect()` stays on the tower and delegates.

Keep the tests that read `inspect()` unchanged: they are the proof. Run the harness: `inspect()` is called per
frame for the selected tower (commit `288215de` is the last change to that path; read it first).

### Phase 4. The remaining extractions, one per commit

In this order, each a collaborator `AbstractTower` constructs and delegates to, holding its own state:

1. **One cache holder** (`TODO.md`: "A cache kept until what it was worked out for changes is written six
   ways"): key, value, one `volatile`, `get(key, compute)`. Move all five sites onto it; `null` goes.
2. **Upgrades**: buying, downgrading, switching, refunds, offers (`buyUpgrade` .. `forgetRemovedUpgrades`,
   `sellRefund`, `shareOf`). The check-and-act contract and the publication order go with it; publish
   `TowerStats` and `UpgradeState` as one value if a reader needs both, and delete the ordering sentence from
   `td/tower/CLAUDE.md`.
3. **Accounting**: `damageDealt`, `waveDamage`, `killCount` become one immutable snapshot behind one `volatile`.
4. **Selection leaves the domain**: `Tower.isSelected`/`setSelected` and the `selected` field go. The frame
   builders read the selection from the `CellHighlight` the frame is built with. (`PerformanceHarness` sets it
   to exercise the inspection path: give it the same route the UI uses. Hand-off to `ui.md` if a frame builder's
   signature must change.)
5. **The price** (`TODO.md`: "A tower's price is recorded by a constructor duty"): `createTower` takes the price
   paid; `AbstractTower.price` is `final`; `restore` stops setting it. `tests.md` phase 1 made this a
   one-place change in the tests.
6. **The Obelisk's shot stats** (`TODO.md`: "An attack can read the stats its shot already spent"), test first
   as the entry says.

7. **The hit path** (`dealDamage`, `landHit`, `dealPeriodicDamage`, `applyEffect`, the kill hook and its guard),
   then **statuses and shot charges** (`grantStatus`, `beginShot`), then **abilities**, then **arming** hit
   bonuses and procs: one part each. These run per hit; harness after each.
8. **The tree and the catalogue leave the leaf.** Each tower's `UpgradeNode` constants, `upgradeTree()` and
   mechanic catalogue move to a class of their own in the tower's package: content, listed in one factory call
   as root `CLAUDE.md` asks. The leaf reads the few nodes it needs by name. Delete each leaf's `fanOut` line as
   it falls under thirty.

In every step the leaf that used the job through a `protected` method now calls the part it is handed
(`this.hits.land(...)`); do not leave a forwarding method on the base. A part gets its own small interface
where a leaf or a test needs to stand in for it, and its own tests on values. That is what makes phase 5b a
small step instead of a rewrite.

After each step delete the debts lines the base no longer owes. The numbers are not the goal: stop extracting
when what is left in `AbstractTower` is the order of a tick and the wiring of its parts.

### Phase 5. Narrow `Tower`

1. With the IDE's call analysis, tabulate method by consumer package for all 54 methods. Put the table in the
   first commit's body.
2. Split along the table, one consumer group per commit. Expect about these, and correct them from the table:
   where a tower stands and what it is (the renderer, auras, targeting); what a panel reads (`inspect`,
   `upgrades`, `offeredUpgrades`, `wordsOf`, refunds); what a panel does (`buyUpgrade`, `buyPath`, `downgrade`,
   `switchTo`, `buyEach`); what the roster and the engine drive (`doTick`, `beginTick`, `endWave`,
   `readyForWave`, `recalculateStats`, `doCleanup`); what the awarder asks (`reached`, `earnXp`, `xpBonusFor`,
   `xpSharedWith`); what a save needs (`record`, `restore`).
3. Each consumer takes the narrowest of them. `Tower` remains as the roster's element type only if something
   needs the whole; if it does, it extends the small ones and declares nothing itself.
4. With each commit lower the `Tower` limit in `checkstyle.xml` to the new count. At five or fewer, delete the
   limit, the `wideInterface` line for `Tower.java` and the `TODO.md` entry.
5. `TowerVisitor` (7 methods, one per tower) and `UpgradeCondition` (a sealed family) are wide by their shape,
   not by accretion. Leave their debts lines and say so in the commit body; `tests.md` owns the question of
   visitor against sealed type.

### Phase 5b. The base class goes (ADR 0031)

After phases 3 to 5 the base holds identity, position, the tick's order, the wave reset and the wiring.

1. List what is still `protected`. Each remaining member is either a part not yet extracted (go back to phase
   4) or a hook the base calls (`act`, `endFight`, `takeRestPose`, `onKill`, the sheet hooks of phase 3).
2. The hooks become one or two small interfaces: what a tower kind does on its turn and at a wave's end. Name
   them by the one-sentence test.
3. Introduce the one concrete tower: a `final` class that holds the parts and one behaviour, runs the tick in
   the fixed order and answers the narrow interfaces of phase 5 by delegating. `TowerFactory` builds it with the
   behaviour for its `Type`.
4. One leaf per commit, smallest first: it stops extending the base and becomes a behaviour whose constructor
   takes the parts it uses, and nothing else. Its tests keep their assertions; they build the tower through
   `TowerFixtures`, which is why `tests.md` phase 1 comes first.
5. `TowerVisitor` visits the behaviours, since the frame builders need each kind's own state.
6. Delete `AbstractTower` with its four debts lines (`baseClass`, `protectedField`, `fileLength`, `fanOut`), set
   ADR 0031's status to Accepted, and rewrite "Towers" and "Adding a tower" in `td/tower/CLAUDE.md`: most of
   their sentences describe duties toward the base that no longer exist.
7. Harness before and after, all three loadouts. If one delegation shows in the tick's p99, bend that one path
   back and state the number beside it (`DESIGN.md` §13).

### Phase 6. Leaves into their packages, and their names (decision D1)

1. Move each leaf into its package (`td.tower.sniper.SniperTower`), one tower per commit. `TowerFactory` and
   `TowerVisitor` import them; nothing else in `td.tower` may. Add to `checkstyle-imports.xml`: `td.tower`'s own
   files import a tower package only from `TowerFactory` and `TowerVisitor` (two `<file>` blocks).
2. Delete "read it before editing that tower's leaf class here" from `td/tower/CLAUDE.md`.
3. Rename (D1, decided), one tower per commit, with the IDE's rename refactoring where the IDE has this
   checkout open, otherwise by moving the files and letting the compiler find the rest:
   class, package, `TowerFactory.Type` constant, node id prefix, the look and pictogram keys that carry the old
   word. Raise `GameSaveText.FORMAT` in the first of them (ADR 0023) and regenerate the `jtd-tower-retune`
   baseline files that key on the old ids. Update `docs/CONTENT.md`, the skills and `td/tower/CLAUDE.md`'s naming
   rule, which then reads the other way round.

### Phase 7. `UpgradeTree`

- Replace `map.get(...) == null` with `Optional`/`getOrDefault` answers at the tree's own boundary; no caller
  should see `null`.
- Check each hash map: one that is iterated becomes a `LinkedHashMap` (root `CLAUDE.md`, "What the simulation
  iterates keeps a fixed order").
- Delete the paid unlock (`TODO.md`: "A tier's paid unlock is still in the upgrade tree"): `UpgradeTier.unlockPrice`,
  `unlockOf`, `isPaidOpen`, `isUnlock`, `unlocksHeld`, and move `TierTrees.PAID_TIERS` tests to standard tiers.
  This one changes `TowerBench`'s input shape: hand-off to `balance.md`.

### Phase 8. Rule files

Triage `td/tower/CLAUDE.md` and the seven sub-package files (contract step 5). Expect most of "Stats and buffs",
"Experience" and "Upgrade tree" to be descriptions of how the mechanism works: they become Javadoc on
`TowerStats`, `ExperienceAwarder` and `UpgradeTree`. "Adding a tower" stays, shortened by every step the earlier
phases removed.

## Hand-offs

- `ui.md`: frame builders and panels take the narrowed tower interfaces (phase 5) and read the selection from
  the highlight (phase 4.4).
- `balance.md`: `TowerBench` loses the paid unlock (phase 7).
- `content.md`: the save format bump of phase 6 (D1).

## Done

No class in the module extends another; every tower line gone from `checkstyle-debts.xml` (`AbstractTower`'s
four, the leaves' `fanOut` and `fileLength`, `UpgradeTree`'s; a leaf still over a limit after its tree and
fight state moved is split along its fork's two identities); `Tower`'s limit and line gone; six `TODO.md` entries deleted; harness within budget, with the
before and after numbers in the last commit.
