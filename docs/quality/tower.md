# Quality work: `td.tower`

For one agent. Read [`README.md`](README.md) §6 (the contract) first; it applies to every phase here.

**Scope:** `td.tower` and `targeting`, `upgrade`, `proc`, `ability`, `aura`, `cinder`, `mortar`, `pulse`, `seeker`,
`sniper`, `splash`: 263 files, 17,600 lines, 576 tests in 9,200 lines.
**Starts after:** [`tests.md`](tests.md) phase 1 (towers in tests are built through `TowerFixtures`).
**Read first:** `td/tower/CLAUDE.md`, the seven sub-package `CLAUDE.md` files, ADRs 0004, 0015, 0021, 0023, 0024,
0028, and `docs/features/shipped/FEATURE-next-gen-final-code-review.md` (what was already tidied, and what it
decided to keep: do not re-open "Kept" rows).
**Harness:** every phase from 2 on touches per-tick code. Run `td.PerformanceHarness` and its `beacons` loadout
before phase 1 and after each phase.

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
    subgraph tower[td.tower]
        abstract[AbstractTower<br/>the tick, the hit path, the leaves' API]
        stats[stat publication]
        upg[TowerUpgrades<br/>buy, downgrade, switch, refund]
        insp[TowerInspector<br/>the info pane's content]
        acct[one accounting snapshot]
    end
    subgraph leaf[td.tower.sniper ... one package per tower]
        cls[the leaf class]
        fight[its fight state, one holder]
        parts[its mechanics, spec, drawn records]
    end
    abstract --> stats
    abstract --> upg
    abstract --> insp
    abstract --> acct
    cls --> abstract
    cls --> fight
    cls --> parts
```

- `AbstractTower` under 800 lines: what a leaf needs to fight, and nothing a panel needs to read.
- `Tower` replaced by interfaces of at most five methods, each named for what one consumer group does with it.
- Each leaf class in its own package, beside its rules.
- Every leaf's fight state in one holder that `endFight()` replaces whole.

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

After each, check the file length. When `AbstractTower` is under 800 lines, delete its `fileLength` line. Do
not split further for the number's sake: stop when each remaining block passes the one-sentence test.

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

### Phase 6. Leaves into their packages, and their names (decision D1)

1. Move each leaf into its package (`td.tower.sniper.SniperTower`), one tower per commit. `TowerFactory` and
   `TowerVisitor` import them; nothing else in `td.tower` may. Add to `checkstyle-imports.xml`: `td.tower`'s own
   files import a tower package only from `TowerFactory` and `TowerVisitor` (two `<file>` blocks).
2. Delete "read it before editing that tower's leaf class here" from `td/tower/CLAUDE.md`.
3. **Only if D1 is decided for option A:** rename with the IDE's rename refactoring, one tower per commit:
   class, package, `TowerFactory.Type` constant, node id prefix, the look and pictogram keys that carry the old
   word. Raise `GameSaveText.FORMAT` in the first of them (ADR 0023) and regenerate the `tower-retune`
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
- `content.md`: the save format bump, if D1 is A.

## Done

`AbstractTower`, `SplashTower` and `MortarTower` gone from `checkstyle-debts.xml` (the two leaves usually fall
under the limit once their fight state and sheet hooks move; if one does not, split it along its fork's two
identities); `Tower`'s limit and line gone; six `TODO.md` entries deleted; harness within budget, with the
before and after numbers in the last commit.
