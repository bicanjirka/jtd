**Package 20 report (tests.md phases 2 and 3)**

The main result: phase 2 could not get `FakeEnemyMob` under the 100 lines the "Done" line asks for. It went from 495 to 462 lines and it is still the one fake implementing `EnemyMob`. Phase 3 deleted 7 of 120 `GameEngineTest` tests. The last `mvn verify` passed with 2072 tests, down from 2079 at the 07de9c98 baseline because of those 7 deletions.

**1. Branch and commits**

Branch `worktree-agent-ae5df8e836ab15c63`, base 07de9c98. `git log --oneline 07de9c98..HEAD`:
```
df5ce99a Keep only wiring in GameEngineTest
b72402a1 Hand FakeTower's tests the parts they drive
81d5a529 Share one fake of a finished walk between td.enemy and td.tower
654b5508 Give tests whose enemy only has to be real a live mob
7724cce5 Drop what no test reads from FakeEnemyMob
```
Every commit passed `rm -rf target/test-classes && mvn -q verify` before it was made, with no timeouts. Nothing was pushed or rebased. `docs/quality/PACKAGE-20-HANDOVER.md` was kept true at each commit and deleted in df5ce99a.

**2. Phases and steps**
- **2.1, done (7724cce5).**
  - The table of who uses the fake is in the commit body, in four groups: A position and liveness (targeting), B a hit that lands, C effects and stats real, D a recording enemy at a chosen point.
  - Deleted fake API no test read: `thatAppliesEffects` (`appliesEffects()` now returns false), `leak()` with its `leaked` field, and `shieldBreaks()` with its list.
  - `reportFrozen` faked a freeze with a flag. Its two tests (CinderTowerTest.thermalShockPoursMoreIntoAHeldEnemy and PreferringSelectorTest.stoppedFirst…) now apply a real `Effect.freeze`.
  - `hasEffect` and `activeEffectKinds` now answer only from the fake's real `ActiveEffects`. `breakShield` calls the real `weakenShield`.
- **2.2, done (654b5508).** These now build `EnemyFixtures.plainMob`:
  - `EnemyRosterTest`, all five tests; the killed mob now dies from a real hit.
  - The two Sundered-stack tests in `ComposedTowerTest` and its two hit-adjustment tests, which need any target.
  - Left on the fake: HexLedgerTest's expected damage would change on a real mob (health cap, Doom settling when it runs out), and ZoneRosterTest reads applied effects, which a real mob does not record.
- **2.3, partly done (81d5a529).**
  - New `td.fixtures.FakeEnemyWalk` replaces the private walk fake in `WalkSettlementTest` (td.enemy) and the anonymous one in `ExperienceAwarderTest` (td.tower).
  - No other group can take a narrow fake, because every unit they drive takes `EnemyMob` (see 6).
- **2.4, done (b72402a1).**
  - My judgement: `FakeTower` already is what the step asks for. It is a `TowerKind` (it does not implement `Tower`) built into a real `ComposedTower`, so it stays.
  - It shrank 196 → 163 lines: the forwarders `focusOn`, `hitOn`, `reportHit` and `castReady` are gone, and the td.tower tests call `tower.parts()` directly.
  - `earn` stays, because the td.ui `TowerSheetTextTest` uses it and `parts()` is package-private.
  - `setKillCount` acted on any `Tower`, so it moved to `TowerFixtures`.
- **3, done (df5ce99a).** The table is in the commit body. 7 tests deleted; hand-offs written there and in 6 below. Step 4: the file is still 2,126 lines, which is engine.md's finding, not this package's.

**3. Debts and signatures**
- `checkstyle-debts.xml`: no line deleted. I did not pass through the two td.ui `orElseNull` test files.
- `TODO.md`: no entry deleted.
- Production signatures narrowed: none. No narrowing was possible with a parameter type alone (see 6).

**4. Fakes**
- **Created:** `td.fixtures.FakeEnemyWalk`, 82 lines. Role: a finished walk. Interface: `EnemyWalk`.
- **Deleted:** the private `Walk` record in WalkSettlementTest and the anonymous `EnemyWalk` in ExperienceAwarderTest.
- **Shrunk:** `FakeEnemyMob` 495 → 462 lines; `FakeTower` 196 → 163 lines.
- **Count still implementing the three hierarchies:**
  - **`EnemyMob`: 1, `td.fixtures.FakeEnemyMob`.** About 35 test classes need it, mainly the seven *TowerTest classes, FireRateTest, ComposedTowerTest, ZoneRosterTest, HexLedgerTest, the targeting tests, the proc and bonus tests, AimFocusTest, ShotChainTest and MissileProjectileTest.
    - Why `liveMob` will not do: these tests need an enemy at a chosen point (a real mob stands only on its path), a record of each hit and its attacker (`hits`, `attackers`, `onlyHitAmount`, `appliedEffects`), and a health that never drops.
    - Why a narrow fake will not do: the units take `EnemyMob` (`EnemyRegistry`, `TargetSelector`, `HitContext`, …).
  - **`Tower`: 0.** `FakeTower` is a `TowerKind`.
  - **`Projectile`: 0.**

**5. Tests**

Deleted (rule, and the tests that still prove it):
- `anEnemyAtMinusAHundredAgilityIsCritTwiceAsOften` → HitResolutionTest.negativeAgilityRaisesTheCritChanceAndNotTheCritBonus. The mob's crit roll is still proven by GameEngineTest.aCritImmuneEnemyThatLosesResilienceAndAgilityIsCritAtTheChanceTheyLeave.
- `aHalfPhysicalResistEnemyTakesHalfOfAPhysicalHitAndAllOfAMagicOne` → ArmorTest.armorLeavesMagicUntouchedAndMagicResistLeavesPhysical and HitResolutionTest.armorOnlyMitigatesPhysicalAndMagicResistOnlyMagic. A real mob's armor is still proven by GameEngineTest.aShieldHoldsAHitBeforeArmorAndArmorCutsOnlyWhatGetsPast.
- `anImmunityKeepsAFreezeOut` → EffectTest.anImmunityToFreezingKeepsAFrostFreezeOffButNotARubyOne and ObservedEnemyTest.anEffectAnImmunityKeepsOutIsReportedBlocked (a real immune mob).
- `aRubyFreezeHoldsAnEnemyImmuneToFreezing` → EffectTest.anImmunityToFreezingKeepsAFrostFreezeOffButNotARubyOne. The mob admits effects only through `Effect.isKeptOffBy` (EffectAdmission line 68), the same call ObservedEnemyTest drives.
- `clickingAnOccupiedCellSelectsItsTower` → TowerPlacementTest.clickingAnOccupiedCellSelectsItsTowerAndHighlightsTheCell. The engine's click routing is still proven by theClickThatBuildsATowerSelectsIt.
- `sellingATowerRefundsSeventyFivePercentAndClearsTheCell` → TowerRosterTest.sellingATowerRefundsCreditsAndClearsItsCell and ComposedTowerTest.sellPriceIsSeventyFivePercentOfPriceRoundedHalfUp. The sold cell being freed in the engine is still proven by sellingTheCheapCopyAndRebuyingItCostsTheRisenPrice, which rebuilds on it.
- `anEnemyWhoseWalkNeverCameWithinRangePaysNoXp` → ExperienceAwarderTest.aTowerThatReachedTheWalkEarnsItsBountyAndOneThatDidNotEarnsNothing and ArcLengthPathTest.onlyTheWalkedStretchCountsAsPassingNearAPoint. The walk-end listener is still proven by everyTowerAnEnemyReachedEarnsItsBountyAsXp…

Rewritten, no expected value changed:
- CinderTowerTest and PreferringSelectorTest: a real freeze instead of a flag.
- EnemyRosterTest and four ComposedTowerTest tests: real mobs.
- WalkSettlementTest and ExperienceAwarderTest: `FakeEnemyWalk`.
- ComposedTowerTest and TowerAbilitiesTest: call the part instead of the `FakeTower` forwarder.
- TowerSheetTextTest: `TowerFixtures.setKillCount`.

Phase 3 table: one row per test (rule, unit test or "none", what the engine test adds), all 120 tests, in the body of df5ce99a. `GameEngineTest`: 120 tests and 2,202 lines before, 113 tests and 2,126 lines after.

**6. Hand-offs**

What production must change before a fake can narrow further:
- **td.tower.targeting:** `TargetSelector.selectFrom(List<EnemyMob>)` needs a generic bound (for example `<E extends PathProgress & HealthReadout …>`), and `TargetQuery.matching(EnemyRegistry)` returns `List<EnemyMob>`. Both pin every selector and query test to a whole mob.
- **td.tower.proc:** `HitContext.target` and `AttackOutcome.target` are `EnemyMob` record components. `HitCondition` reads three parts from them (`getRank` from EnemyWalk, `getHealthFraction` from HealthReadout, `hasEffect` from EffectStatus), so no single narrow interface fits. `ProcPayload.run(Optional<EnemyMob>)` is an interface method.
- **td.tower.sniper:** `SniperMechanic.shape` reads two parts. `ShotResult` and `ShotChain` hold `EnemyMob`. `AimFocus.lock` only compares identity.
- **td.tower.splash:** `HexLedger` stores `EnemyMob` and hands it out in `HexEvent`.
- **td.projectile:** `MissileGuide`'s `keeps`, `retarget` and `land` all take `EnemyMob`.
- **Rules with no unit test that could be tested on values** (each engine test stays until its module has one):
  - td.enemy: the freeze meter, daze and Exposed rules; shield before armor; hurt speed past a shield.
  - td.effect: soulfire past a burn immunity.
  - td.wave: the round summary's highest rank, unique and pay.
  - td.tower: the copy surcharge (`TowerRoster.priceOf`); entry order before a build and a passive tower reaching no walk (TowerGrowth / ComposedTower.reached on a `FakeEnemyWalk`).

**7. Surprises and decisions**
- FakeTower's 196 lines are mostly the `TowerSheetContent` answers a kind must give, not logic, so I shrank it rather than delete it.
- HexLedgerTest looked like a group-C move to `liveMob`, but a real mob would change its expected numbers, so it stays on the fake.
- Two existing tests overlap and are outside my scope: `world.GameWorldTest.sellingATowerRemovesItAndClearsItsCell` is a subset of `TowerRosterTest.sellingATowerRefundsCreditsAndClearsItsCell`.
- I did not touch TierTrees, the td.tower.upgrade tests or the td.balance tests.

**8. Last verify**

`mvn -q verify` on df5ce99a's tree (the commit only added the deletion of the handover file on top) passed: 2072 tests, 0 failures, 0 errors, 0 skipped.

New file: src\test\java\td\fixtures\FakeEnemyWalk.java