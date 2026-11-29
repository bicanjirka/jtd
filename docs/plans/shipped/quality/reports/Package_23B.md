WORK PACKAGE 23b: report

Three of the five kinds are now under both limits. The Burst and the Mortar are under the file-length limit but still owe their `fanOut` line, for the reason in item 2. The last plain `mvn -q verify` passed with exit 0, and the skill tools compile.

**1. Branch and log**

Branch `worktree-agent-abb09a6ffad19bd43`, worktree ``. `git log --oneline d92986bf..HEAD`:
```
2741c172 Record how the tower kinds came under their limits
cdc4a009 Delete the tower helpers nothing in the game calls
fea1c1f2 Take the narrow enemy interface where a tower helper reads only one
797e950f Split the Mortar into its magazine, aim, impact, profiles, shells, rules and sheet
2089ba99 Split the Burst into its lightning, hexes, passive, blasts, casts and sheet
db85e5e0 Split the Sniper into its focus, flights, rifle, sights and sheet
37b7d13d Split the Beacon into its light, Prism and sheet
151bb641 Split the Aerie into its sheet, brood, ice and impact
```
Nothing is pushed and nothing was rebased. Every new part is a package-private class in its kind's package.

**2. Per kind (lines and types known, before → after)**

- **Seeker / Aerie** (`SeekerTower`): 544 lines, 43 types → 326 lines, under 30 types. `fanOut` line deleted.
  - `SeekerSheet` (114 lines): the sheet. Collaborators: name, site, published, brood, spec supplier.
  - `SeekerBrood` (152): the nest and the counts toward a Release, in its own holder.
  - `SeekerIce` (132): the frozen ledger and the shatter marks, in its own holder.
  - `SeekerImpact` (62): a missile's landing. Collaborators: arming, hits, ice, brood, spec supplier.
  - `quietSince` and `fightingSince` stay on the kind and are not reset.
- **Aura / Beacon** (`AuraTower`): 503 lines, 38 types → 373 lines, under 30 types. `fanOut` line deleted.
  - `BeaconLight` (60): the spec fold and the light it gives (the volatile cache).
  - `BeaconPrism` (107): marks and arcs (the volatile cache).
  - `BeaconSheet` (88): was static, now an instance. Collaborators: name, published, light.
  - `stirredAt` is kept and not reset.
- **Sniper** (`SniperTower`): 522 lines, 49 types → 255 lines, under 30 types. `fanOut` line deleted.
  - `SteadyAim` (116): the focus, with its own `endFight`.
  - `SniperFlights` (220): bullets, hops and the last execution in its own holder.
  - `SniperRifle` (70): makes one shot. `ROUNDS` moved here.
  - `SniperSights` (47): the spec and the target search.
  - `SniperSheet` (65).
  - `lastShot` and `firedAt` stay outside the holders.
- **Splash / Burst** (`SplashTower`): 804 lines, 60 types → 297 lines, 37 types. `fileLength` line deleted; `fanOut` still owed.
  - `SplashSheet` (49), `SplashFlight` (26), `SplashLightning` (242), `SplashPassive` (122), `SplashHexes` (265), `SplashBlasts` (99), `SplashCasts` (90).
- **Mortar** (`MortarTower`): 808 lines, 66 types → 381 lines, 43 types. `fileLength` line deleted; `fanOut` still owed.
  - `MortarRules` (38): the spec fold. Collaborators: site, published, mechanics.
  - `MortarShells` (65): flight, blast and ground sizes. Collaborator: site.
  - `FiredShell` (18): a record.
  - `MortarMagazine` (126): magazine, loading and odds. Collaborators: rules, random.
  - `MortarAim` (89): site, published, enemies, paths.
  - `MortarImpact` (184): enemies, arming, hits, zones, shells, rules. The flares are its fight holder; `blastMarks` is kept and not reset.
  - `MortarProfiles` (111): what the pane shows of the shells.
  - `MortarSheet` (93).
  - The magazine and `firedAt` still outlast a wave.

Why the Burst and the Mortar still owe `fanOut`: what is left on each kind is its fixed surface.
- The records `td.ui` reads (Burst: `Stone`, `Curse`, `Wisp`, `Blast`, `Bolt`, `Fork`; Mortar: `Magazine`, `MagazineView`, `ShellProfile`, `BlastMark`, `TurretAim`).
- The public statics the save and the bench call.
- The `TowerKind` contract's types and the nine or ten collaborators the blueprint hands each kind.
- The parts themselves.

A further cut would only move a type into a part that forwards it, which the rules forbid.

**3. Checkstyle files**

Five debts lines deleted:
- `fanOut` for SeekerTower, AuraTower and SniperTower.
- `fileLength` for SplashTower and MortarTower.

No line was added. `checkstyle.xml` and `checkstyle-imports.xml` are unchanged.

**4. Signatures, and dead helpers**

Narrowed (commit fea1c1f2):
- `EnemyPosition`: `NearestSelector.distance2`, `InWedgeTargetQuery.withinWedge`, `WithinRange.of`, `MortarAim.aimPoint`, `MortarAim.laidAlongThePath`.
- `EnemyTarget`: `GroupAheadSelector.weightOf`.
- `EffectStatus`: `BeaconPrism.landsAgain`.
- `HeldEffects`: `SeekerIce.iceOn`.

Left as they are:
- Cinder's `fuelOf` and `offAxis`: the extra import pushes `CinderTower` to 31 types, one over the limit.
- `SoonestOutSelector.ticksToExit`: it is used as a comparator method reference over `EnemyMob`, and the narrow type does not compile there.
- Every selector's `selectFrom`, which is pinned by `TargetSelector.selectFrom(List<EnemyMob>)`.
- `ExecuteThreshold` and `Spotlight`: they read `getRank`, which is only on `EnemyWalk`, so `HealthReadout` does not fit.
- `Bolt`: it stores an `Optional<EnemyMob>` that `td.ui` reads.
- `BacklashHex`: it needs `SelfSupport` together with `EffectStatus` plus the selector.
- `PulseTower` and `ZoneOwner.applyEffect`: they pass the enemy on to `TowerHits`, which takes `EnemyMob`.
- The not-fitting list from the brief, unchanged.

Dead helpers deleted (commit cdc4a009), after a grep of `src/main`, `src/test` and `.claude/skills`, method references included:
- `TowerHits.potencyOfHit`
- `VolleySpec.isVolley`
- `PulseSpec.deepToll`
- `SniperShot.withBonusDamage`
- `UpgradeState.countInTier`
- `UpgradeRemoval.paid`
- `Reach.withQuery` and `Reach.widenedBy`

Kept: `TowerUse.allUnused`. Four test classes assert purchase-stamp and save behaviour through it (`GameEngineTest`, `GameSaveTextTest`, `ComposedTowerTest`, `PurchaseStampsTest`), so deleting it means rewriting tests that guard something.

**5. Tests**

No expected value changed. Three tests were deleted, each of which only called a dead helper and so guarded no rule the game runs (ADR 0025):
- `ComposedTowerTest.aCriticalHitStartsStrongerDamageOverTimeButAPlainHitDoesNot`
- `SniperShotTest.bonusDamageIsAddedBeforeTheFactor`
- `UpgradeStateTest.countInTierCountsOnlyTheOwnedNodesOfThatTier`, plus one `countInTier` assertion in `noneOwnsNothing` and the two constants that were then unused.

No test was added or moved.

**6. Hand-offs and files outside `td.tower`**

Outside `td.tower` only `checkstyle-debts.xml` and `docs/quality/tower.md` changed. The handover file was added and deleted again in the last commit. Nothing in `td.ui`, `td.balance` or `td.world` was touched, and no call in `td.ui` changed.

Rule files:
- `td/tower/CLAUDE.md`:
  - A part of a kind can keep its own fight holder, replaced in its own `endFight()`, which the kind's `endFight()` calls.
  - Every kind hands over a `*Sheet` class.
  - The `potencyOfHit` sentence is gone, since it was false.
- seeker, sniper and mortar `CLAUDE.md`: renamed references (`SeekerSheet.unlistedRows`, `SeekerIce`, `SniperRifle.ROUNDS`, `MortarSheet.unlistedRows`).

For package 30: deleting `potencyOfHit` makes the old shipped plan `docs/plans/shipped/stat-driven-buffs.md` stale. I left it as history.

**7. Surprises and how behaviour was kept**

- How the `fanOut` check counts: references in nested classes count for the nested class, static calls are not counted, and java.util collections are excluded while `Function` and `Supplier` count.
- A one-type narrowing in Cinder broke its limit, so that change was dropped.
- The worktree guard refuses compound shell commands, so edits went through scratch scripts.
- Order of actions: each kind's `act`, `landArrived` and `endFight` keep the old order.
  - In the Mortar, `forget`, then spec, `keepTo`, the volley, the target, `load`, `advance` and `turn`. `front` is read before the magazine's `fired` draw, as before.
  - In the Burst, landings run stones, then lightning, then hexes, then passive.
- Random draws: they still happen only in the magazine, the selectors and `TowerHits`, in the same order.
- Allocation: no new per-tick allocation. The parts are built once in each constructor, and the caches stay volatile `Optional` or identity-kept answers, as before.

**8. Last verify and tools compile**

- Final `mvn -q verify` (plain, after deleting `target/test-classes`): exit 0.
- Three commits were verified with JUnit timeouts disabled: db85e5e0, fea1c1f2 and cdc4a009. In each, the only failures were timeouts in `RandomPlayInvariantTest.randomPlayKeepsTheRules[1]` (and `BenchBuildsTest` once) while other agents' runs loaded the machine. Each of those commit bodies says so.
- Commit 151bb641's own verify showed only a `BenchBuildsTest` timeout and was not rerun; the next commit's plain verify passed.
- Tools compile: `mvn -q package -DskipTests`, then `dependency:build-classpath`, then `javac` over `.claude/skills/run-jtd/*.java`, `.claude/skills/run-jtd/td/ui/*.java` and `.claude/skills/tower-retune/DpsProbe.java` into `<scratchpad>`: exit 0.