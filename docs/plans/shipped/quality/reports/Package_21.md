PACKAGE 21 REPORT (docs/quality/tests.md, phases 4 and 5)

## 1. Branch and commits
Branch `worktree-agent-ae31ac0e6874168fa`, base d1bf389e. `git log --oneline d1bf389e..HEAD`:
```
35709af1 Close the visitor entry in TODO.md
cae605d6 Seal Projectile and switch the frame builder over it
98a866ee Test the upgrade rules mutation testing found unguarded
51dddb8e Test the targeting rules mutation testing found unguarded
f0ad90de Rewrite the dead-code entry as its recipe
ad023aa8 Delete balance members nothing calls and one only a test calls
d76f5f0d Delete the dead XP-sharing channel and the parameter offeredUpgrades ignores
a24c24f8 Delete the wave-start listener hub, which nothing listens to
83330539 Delete three ui members nothing calls
d010406c Delete HitResolution.reductionAgainst, which nothing calls
fcd21be5 Delete effect queries nothing in the game asks
f64fd824 Delete StatModifiers.scaledBy, which only its test called
```
Not pushed. `docs/quality/PACKAGE-21-HANDOVER.md` was kept up to date through the run and deleted in 35709af1.

## 2. Phases and steps
- **4.1, candidates**:
  - `StatModifiers.scaledBy`: deleted.
  - `Effect.damagePerTick`: deleted.
  - `topKinds`: deleted.
  - `GameKey.singlesTierOf`: deleted.
  - `xpSharedWith`: deleted.
  - `offeredUpgrades` parameter: dropped.
  - `DamageMix.dominant`: **alive**. `AdaptiveResist` uses it as `DamageMix::dominant`. The compiler caught this; the earlier reports missed it. Not deleted.
  - `TowerKind.isPassive`: **alive**, because `ComposedTower.reached` reads it.
- **4.1, sweep**: done with a script that indexes every word, because the IDE cannot see this worktree. **The whole-project IntelliJ "Unused declaration" inspection is still for the user to run.** The script only finds members whose name occurs once in `src/main` and `.claude/skills`.
- **4.1, `TODO.md` entry**: rewritten as the recipe (f0ad90de). The kept seams are listed in that commit's body.
- **4.1, `GameWorldTest.sellingATowerRemovesItAndClearsItsCell`**: **not deleted, it is not a subset.** `TowerRosterTest` builds its own roster with its own host. This test is the only one that proves the world hands its host to its roster. If that wiring broke, a sold tower's cell would stay blocked, which is harm.
- **4.2**: PIT run on all three packages with the wide form (`targetTests='td.*'`). Each run took 1 to 3 minutes. Two commits (targeting, upgrade). `td.save` killed all of its mutants, so it got no commit of its own; the result is in the cae605d6 body.
- **Phase 5**: `Projectile` sealed (cae605d6), and the `TODO.md` entry closed (35709af1).

## 3. TODO.md and checkstyle-debts.xml
- Rewritten: "Nothing finds production code that only tests call". It is now the recipe: the IDE inspection, a grep of `.claude/skills`, and where the list of kept seams is.
- Deleted: "`EnemyMob`/`Tower`/`Projectile` use Visitor, not a sealed type + switch".
- `checkstyle-debts.xml`: no lines deleted, none added.

## 4. Production members and classes deleted
The proof for each is the same: grep over `src/main`, `src/test` and `.claude/skills`, method references (`::name`) included, and the compiler.

**No caller anywhere:**
- `EffectKind.isDecaying`
- `HitResolution.reductionAgainst`
- `Java2DFrameRenderer.headArrowShape`
- `UpgradeNodeState.Look.showsPrice`
- `GameKey.singlesTierOf`
- `LevelPlay.Pacing.stoppingAtLoss` and `withPauseTicks`, and with them:
  - the `stopAtLoss` component, which is always false without them;
  - its check in the play loop;
  - `Pacing.playingOut`, which only set it to false.
- `LevelPlay.playThrough`
- `RunRecorder.healthInSoFar` (the field stays; the round's pressure reads it)
- `Turn.wavesOf` and `Turn.discard`

**Only tests called them:**
- `StatModifiers.scaledBy`
- `Effect.damagePerTick`, and the `OneClock.perCell` default that only it read (`Distance` keeps `perCell` as its record component)
- `PlayRecord.TowerWork.topKinds`

**Dead channels:**
- `BuffEmitter.xpSharedWith`: it only ever had its default, nothing implements it. Deleted with `ComposedTower`'s forward and the call in `ExperienceAwarder`.
- The wave-start listener hub: `WaveAnnouncer.addListener`/`removeListener`, its listener list and the loop that fired it had no production caller.

**Parameter dropped:** `UpgradeOffers.offeredUpgrades(GameWorld)` never read its world. The edit touched:
- `ComposedTower`;
- the callers in `PerformanceHarness` (whose private `buyEverything` also lost the world it only passed on), `BenchBuilds`, `Turn`, `TowerSpriteFrameBuilder` and `.claude/skills/tower-retune/DpsProbe.java`;
- the tests.

**Classes deleted:** `td.wave.WaveStartListener`, `td.projectile.ProjectileVisitor`.

**Seams kept** (only tests read them):
- `PlayRecord.EffectUse.uptime`
- `PlayRecord.HitTotals.shieldShare` and `overkillShare`
- `PlayRecord.TowerWork.pointsPerSecondInReach`
- `BaseStats.isSet`
- `EnemyFrameBuilder.buildOverlays`
- `PanelTowerInfo.shownSheet`
- `LoadedLevel.withCatalog`

Swing callbacks and `Affix` enum constants also showed up in the sweep; they are alive.

Docs made true along the way:
- `docs/ARCHITECTURE.md` no longer calls `WaveAnnouncer` "the wave-start hub" (the Pulse no longer listens).
- `td/wave/CLAUDE.md` likewise.
- `td/tower/CLAUDE.md` no longer names `xpSharedWith`.

## 5. Tests
**Added** (each kills a mutant that changes who is hit, what can be bought, what a click buys, or what a tower does):
- **targeting:**
  - `NearestSelectorTest.theClosestCandidateToAPointAwayFromTheOriginIsSelectedAlongEitherAxis`: kills the three distance mutants. Every existing test measured from the origin, where a difference and a sum are the same.
  - `ExecuteThresholdTest.aHitThatLeavesAnEnemyExactlyOnTheLineDoesNotLeaveItUnder`: kills the `<` to `<=` boundary. With it, the Executioner's pick would chase a kill its crit does not make.
- **upgrade:**
  - `UpgradeConditionTest.bothSidesOfAnAndMustBeMet`: `AndCondition` was never evaluated by any test.
  - `UpgradeConditionTest.anOrRequiresAndMissesOnlyItsSideWithFewerNodesWhicheverSideThatIs`: what a path buys, and what the balance tools price a node with.
  - `UpgradeConditionTest.anOrIsLockedOutOnlyWhenBothSidesAreAndAnAndWhenEitherIs`
  - `UpgradeTreeTest.noTierAboveTheTopIsOpenWhateverTheXp`: kills the `xpMet` loop bound and return mutants.
  - `UpgradeTreeTest.aBoughtNodeIsHeldOnlyOnceItIsOwned`
  - `UpgradeTreeTest.everyTierHasANodeIdOfItsOwn`: the catalogue keys tier mechanics by this id.
  - `OwnedMechanicsTest.aTierNodeGrantedAgainKeepsItsMechanicAndANewOneBringsItsOwn`
  - `PathPlannerTest.aPathToANodeTheTowerOwnsIsBlockedAsOwned`
  - `PathPlannerTest.aPathBehindAPickMakesNoPickOfAnotherClusterOnTheWay`

**Deleted:**
- `StatModifiersTest.scaledByMultipliesAmountsButNotFactorsOrSetValues` (its member went)
- `TowerWorkTallyTest.itNamesTheKindsItWasCreditedMostOnWithTheirShares` (`topKinds` went)
- `WaveAnnouncerTest` (2 tests) and `GameWorldTest.startingAWaveNotifiesWaveStartListeners` (the hub went)
- The four `damagePerTick` assertions in `EffectTest`; those tests keep their other checks.

**PIT results:**

| Package | Mutants | Killed (before → after) | Survived (before → after) | Not covered (before → after) |
|---|---|---|---|---|
| `td.tower.targeting` | 125 | 113 → 117 | 9 → 5 | 3 → 3 |
| `td.tower.upgrade` | 368 | 316 → 336 | 39 → 24 | 13 → 8 |
| `td.save` | 77 | 77 | 0 | 0 |

Survivors left, by reason (each commit body lists them one by one):
- **targeting**: edge conventions `<=` vs `<` (wedge edge, range circle); equivalent mutants (dead zone of 0, a speed of 0, health ≤ 0 on a candidate). Not covered: `LowestHealthSelector`, `Reach.withQuery`/`widenedBy`, all of which are dead code.
- **upgrade**:
  - wording and looks: `describe`, `sentences`, `nameOf`/`numeralOf`, `decisions`, `artNodeOf`, `isForkSide`, `previousInLine`'s tie;
  - equivalent mutants: ties between equal `or` sides, `tierNodeOf`/`highestOpenTier`/`offered` bounds, the redundant locked-out and unreachable checks in `PathPlanner.judge`;
  - a PIT artefact: `UpgradeTree.of`/`forked` returning null survive because every tree a test reaches is built in a static initializer, before the mutant is in;
  - not covered: `isOnBranch`'s nested recursion, and `UpgradeRemoval.paid` (dead).

## 6. Hand-offs
Also written under "Hand-offs" in `docs/quality/tests.md`.
- **tower.md** (I did not touch these, since package 23 is moving the tower kinds):
  - no caller in `src/main` for `LowestHealthSelector`, `Reach.withQuery`/`widenedBy`, `UpgradeRemoval.paid`, `TowerHits.potencyOfHit`, `TowerUse.allUnused`, `VolleySpec.isVolley`, `PulseSpec.deepToll`, `SniperShot.withBonusDamage`, `UpgradeState.countInTier`, `Proc.onCrit`;
  - the same for the `HitCondition` records `FreshTarget`, `FocusAtLeast`, `TargetRankAtLeast`, `TargetHealthBelow`, `BeyondRangeShare`, and `HitScaling.PerRangeShare`/`PerStackOf`;
  - the same for eight `TowerModifiers` factories (`rangePercent`, `buffDuration`, `minimumRange`, `projectileSize`, `chainLoad`, `payloadLoad`, `heavyLoad`, `nukeLoad`);
  - `UpgradeTree.withCluster`/`withFork`/`withTiers` are now used only by tests;
  - `PathPlanner.isOnBranch` walking through a branch behind a branch is untested, and it needs three nested clusters.
- **balance.md**:
  - no production play builds any `Rules` but `Rules.standard()`, so its withers and the playtest-rule knobs they feed are reached only from tests;
  - `LevelPlay.saveBefore` and the play from a save are reached only from `LevelPlayTest`;
  - no report reads `PlayRecord.Watch.towers`.
- **enemy.md / tower.md**: `AttackProfile.withGlancingPenetration` and `withCritsPierceShields` are mechanics no content uses.

## 7. Surprises
- `DamageMix.dominant` is alive, so the earlier "no caller" claim was wrong.
- The wave-start listener hub fed no one, even though `ARCHITECTURE.md` said the Pulse's Event Horizon listened to it.
- `ProjectileFrameBuilderTest` called `shell.accept(builder)` without naming `ProjectileVisitor`, so a grep for the visitor missed it; the compiler caught it.
- PIT here writes no XML. I read the HTML reports with a script.
- My first commit of the enemy step accidentally included the wave deletions, so that commit did not compile on its own. I reset softly and re-made the three commits before going on; history is linear and every commit stands alone.
- The machine was fully loaded by another delegate (CPU at 99%). `RandomPlayInvariantTest.randomPlayKeepsTheRules[1]` timed out even when run alone, and passed with `-Djunit.jupiter.execution.timeout.mode=disabled`. Intermediate verifies ran with timeouts disabled; Spotless and Checkstyle ran as usual.

## 8. Last `mvn verify`
Run on HEAD 35709af1 with timeouts on: `Tests run: 2067, Failures: 0, Errors: 0, Skipped: 0`, BUILD SUCCESS. The base had 2061 tests.

Files worth opening:
- docs\quality\tests.md (the hand-offs)
- TODO.md
- src\main\java\td\ui\ProjectileFrameBuilder.java
- src\main\java\td\projectile\Projectile.java