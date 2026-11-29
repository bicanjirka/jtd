PACKAGE 16 REPORT (tower.md phase 4, steps 1 to 8): all eight steps done and committed; the hand-over file the coordinator asked for was committed (d98cdd0d) and deleted again in the last commit because the package finished.

## 1. Branch and log
Branch `worktree-agent-a24156e4eeb63e871`, base `a7e63967`. `git log --oneline a7e63967..HEAD`:
```
94c76d44 Say what a tower's base class holds after its parts left
d98cdd0d Record where package 16 stands for a hand-over
017a0418 Give a tower's experience and tiers a part of their own
62aaad0c Move the Burst's tree and catalogue into a content class
3f630289 Move the Mortar's tree and catalogue into a content class
60027f0f Move the Beacon's tree and catalogue into a content class
0f581cd8 Move the Aerie's tree and catalogue into a content class
d3524f59 Move the Sniper's tree and catalogue into a content class
fdd3942d Move the Obelisk's tree and catalogue into a content class
0013fb94 Move the Scorcher's tree and catalogue into a content class
b9548d73 Arm a tower's shots and hits through a part of their own
f8a6c8df Fill and cast a tower's abilities through a part of their own
7c414e43 Hold a tower's statuses in a part of their own
e13924b7 Land a tower's hits and effects through a part of its own
a164f448 Fix the Obelisk's field dealing a spent charge on every shot of its tick
a68b7c75 Build a tower with the price paid for it
4e0c66b6 Read the selected tower from the cell highlight
378cced4 Publish a tower's damage and kills as one account
a2a786fc Give a tower's stats and its upgrades parts of their own
42b0d66c Keep each tower cache in one holder
```
Every commit passed `mvn verify` (a2a786fc via the documented fallback: only `RandomPlayInvariantTest[1]` timed out in the full run, style checks passed, the class passed alone three times).

## 2. Per step
- 4.1 done (42b0d66c). `KeptAnswer` covers the five sites TODO.md names. NOT moved: `MortarTower.profiles`, `AuraTower.given`, `AuraTower.lit` (each kept for two keys at once; a one-key holder does not fit).
- 4.2 done (a2a786fc), one commit for stat publication + purchases + upgrades + node wording.
- 4.3 done (378cced4).
- 4.4 done (4e0c66b6).
- 4.5 done (a68b7c75).
- 4.6 done (a164f448): test first; it failed on the base code (a one-shot charge was dealt by both shots of a two-shot tick: hits 50,150,150 instead of 50,150,50). Fixed. **For a player: nothing reachable changes** — only the dev panel can grant an Obelisk a status, and its nodes carry no proc. The fix keeps hit order enemy-by-enemy and folds hit bonuses once before the first hit when the shots began with the same stats, so no balance sheet should move; that is by reasoning, the pipeline was not run.
- 4.7a hit path done (e13924b7); 4.7b statuses done (7c414e43); 4.7c abilities done (f8a6c8df); 4.7d arming done (b9548d73). Deviation: `beginShot` went with arming (7d), not with statuses (7b) — beginning a shot fires procs that grant statuses and then spends them, so statuses holding the procs would be a cycle.
- 4.8 done, one commit per tower: Scorcher 0013fb94, Obelisk fdd3942d, Sniper d3524f59, Aerie 0f581cd8, Beacon 60027f0f, Mortar 3f630289, Burst 62aaad0c. The tree is still built as `UpgradeTree.of(tier0).with(...).withCluster(...).withTiers(...)` (unchanged shape; a single factory call would be a change to `td.tower.upgrade`, phase 7). Catalogues are one `MechanicCatalogue.of(entry(...))` call as before. Node ids, names, prices, tiers and order were moved textually by a script.
- Extra, not a numbered step (017a0418): `TowerGrowth` (XP, earned tiers' mechanics, tier rise, placed tick).

## 3. Debts
Deleted from `checkstyle-debts.xml`: `fileLength` AbstractTower; `fanOut` CinderTower; `fanOut` PulseTower.
Deleted from `TODO.md`: "A cache kept until…", "A tower's price is recorded by a constructor duty", "An attack can read the stats its shot already spent".
Lowered in `checkstyle.xml`: `Tower` limit 53 → 51. `checkstyle-imports.xml`: untouched, nothing added.
Still owed:
- AbstractTower `fanOut`: 48 of 30 (the `Tower` forwards name the types), `baseClass`, `protectedField` (`context`, `centerX`, `centerY`, `coolDownMax`) — go with the base in 5b.
- MortarTower `fileLength` 769, `fanOut` 63. SplashTower `fileLength` 756, `fanOut` 53. SniperTower `fanOut` 42. AuraTower `fanOut` 39 (532 lines). SeekerTower `fanOut` 36. Not split: no split was plainly the next decision without phase 5b's behaviour shape. Note each leaf now names three to five part types it did not before.
- `Tower` `wideInterface`, `TowerVisitor`, `Hex`, `UpgradeCondition`, `UpgradeTree` lines: not in these steps.

## 4. Parts created (all `td.tower` unless said; line counts)
- `KeptAnswer<K,V>` (78, public): last answer kept with its key behind one volatile. Built by `byIdentity()/byEquality()/by(predicate)`.
- `TowerStatPublisher` (195, public, implements `InspectedStats`): owned nodes + stats as one value in one `AtomicReference`, compare-and-set. Built with (Tower owner, TowerBaseStats, TowerExperience, TowerRoster, cellPixels). Handed to leaves, inspector, upgrades, hits, statuses, arming, growth.
- `StatusLayer` (12, record, moved out of the base).
- `TowerPurchases` (96): what was paid and in which break; `shareOf(paid, owned, use)` is the pure refund rule. Built with (paid, EconomyLedger, WaveAnnouncer).
- `TowerUpgrades` (189, implements `InspectedUpgrades`): buy/buyPath/downgrade/switchTo as check-and-act, offers, removed-since-tick. Built with (Tower, GameWorld, publisher, purchases, experience, Supplier of OwnedMechanics).
- `NodeWording` (76): what a node says on this tower with previews.
- `AppliedEffects` (56): every effect the tower applies (split from `TowerInspector` to stay under fan-out 30).
- `TowerAccount` (67, record) + `TowerAccounting` (41): damage, kills, wave span as one value behind one volatile. `WaveDamageTally` DELETED (folded in to keep one allocation per hit).
- `TowerHits` (167, public): the hit path, kill hook with guard, effects. Built with (Tower, publisher, accounting, TowerRoster, EconomyLedger, RandomSource, Consumer<EnemyMob> killHook). `potencyOfHit` takes `HitTaker`.
- `TowerStatuses` (87, public): statuses held, each change published as a `StatusLayer` (still one volatile, in the publisher).
- `AbilityBars` (55, public): fill together, only a cast that found a target pays.
- `ShotArming` (158, public): `beginShot`, `primes`, `adjustment`, `report`, `bornWith`. Built with (TowerUpgrades, publisher, statuses, hits).
- `TowerGrowth` (114).
- Content: `CinderUpgrades` 75, `PulseUpgrades` 85, `SeekerUpgrades` 98, `AuraUpgrades` 66, `MortarUpgrades` 109, `SniperUpgrades` 130, `SplashUpgrades` 148 (holds the three hex instances and `HEXES`).
- `td.ui.TowerSelection` (record).
Deleted: `WaveDamageTally`, `AbstractTower.Inspected`, `focusPart`, `TowerProcActions`, base's nested `StatusLayer`, hooks `baseHitBonuses`, `forgetRemovedUpgrades`, `baseProcs` (now `ShotArming.bornWith`, only `FakeTower` calls it), `shotNumber`.

Sizes before → after: AbstractTower 1255 → 496; Cinder 343 → 275; Pulse 383 → 322; Sniper 568 → 453; Seeker 570 → 484; Aura 600 → 532; Mortar 878 → 769; Splash 906 → 756. Fan-out measured: AbstractTower 48; Cinder 30; Pulse ≤30; Sniper 42; Seeker 36; Aura 39; Mortar 63; Splash 53. Every new part passes the limit of 30 (exact numbers not measured).

Left in `AbstractTower`:
- Tick order: `doTick`, `beginTick`, `endWave`, `readyForWave`, `tickNow` (protected final).
- Wiring: constructor; accessors `published()`, `hits()`, `statuses()`, `arming()`, `abilityBars()` (protected final).
- Position/geometry (NOT extracted, not a numbered step): `restHeadingOf`, `restHeading`, `pixelsPerTick`, `cellPixels`, `viewpoint` ×2, `bearingTo`, `turnTurret` (protected final), `betweenWaves` (private), `reachesPastItsBase`, `baseStats()`.
- Still demanded by `Tower` (each forwards): `sellRefund`, `use`, `recalculateStats`, `receiveStatus`, `abilities`, `ticksSincePlaced`, `tierRise`, `isDisrupted`, `getDamageDealt`, `getKillCount`, `experience`, `earnXp` ×2, `reached`, `record`, `restore`, `upgradeTree` (final), `upgrades`, `offeredUpgrades`, `wordsOf`, `buyUpgrade`, `buyPath`, `downgrade`, `switchTo`, `refundFor` ×2, `liveReadout`, `applies`, `inspect`, `buffFor`, `doCleanup`, `baseRange`, `getRangeReal`, `getMinimumRangeReal`, `getX/Y`, `getBoardX/Y`, `origin`, `getType`.
- Hooks leaves override: `act` (abstract), `endFight`, `takeRestPose`, `ownedMechanics`, `isPassive` (only `TowerStatCatalogueTest` reads it), `onKill` (no overrider anywhere; kept with its guard), plus `wordsOf`, `buffFor`, the `TowerSheetContent` five.
- Other protected: fields `context`, `centerX`, `centerY`, `coolDownMax`; constant `TICKS_PER_SECOND`; `mechanicCatalogue()` (test use).

## 5. Tests
- Added `KeptAnswerTest` (3 tests, values): a stale cache is a thread hand-off/figure harm.
- Added `PulseTowerTest.aChargeIsDealtByTheOneShotThatSpendsItThoughTwoShotsFallInOneTick` (step 6, asked for).
- Renamed `WaveDamageTallyTest` → `TowerAccountTest`; `plus(x, w, t)` became `hit(x, false, w, t)`; expected values unchanged.
- Call expressions rewritten in tests (assertions unchanged): `tower.stats()/damageCurrent()/attackRate()/critChance()` → `tower.published().stats()…`; `dealDamage/landHit/dealPeriodicDamage/potencyOfHit` → `tower.hits()…`; `grantStatus` → `tower.statuses().grant`; `beginShot/hitAdjustment/report` → `tower.arming()…`. Files: AbstractTowerTest, Aura/Cinder/Mortar/Pulse/Seeker/Sniper/SplashTowerTest, BlindedTowerTest, FireRateTest, ShareOfHitWordsTest, UpgradeOwnershipTest.
- `DevControlsTest`: `placeSniper` now ends with `engine.unSelectTower()` and selection is a click (`select(tower)`), since building by click selects. `BoardRendererTest` selects through `CellHighlight.select(1, 2)`. `GameEngineTest` lost a dead `setSelected(true)` line.
- 13 test files that called `TowerFactory.createTower` now call `TowerFixtures.tower`.

## 6. Hand-offs and call expressions changed outside td.tower
- `td/TowerPlacement.java`: new `startRebuilding(type, OptionalInt paid)`; `Placing` gained `paid`; `createTower(…, placed.paid().orElse(price))`. This is more than a call expression; step 5 needs it.
- `td/GameRestorer.java`: `placement.startRebuilding(saved.type(), saved.paid())`.
- `td/TowerDefense.java`: `new DevControls(gameWorld, engine::cellHighlight)`.
- `td/dev/DevControls.java`: constructor takes `Supplier<CellHighlight>`; `selectedTower()` finds the tower by the highlighted cell.
- `td/PerformanceHarness.java`: `engine.mouseClicked(inspected.getX(), inspected.getY())` instead of `setSelected(true)` (its frames now also carry the selection cell draw).
- `td/ui`: `TowerSpriteFrameBuilder` and `TowerEffectFrameBuilder` constructors take `TowerSelection` after the world; `BoardRenderer` builds it once a frame from the highlight; `PanelTowerInfo` lost three `setSelected` calls; `PanelTowerSelector` passes `type.price`; new `TowerSelection`.
- `td/balance/TowerPriceWriter.java`: writes the tower's own price into the tower class and node prices into `contentOf(type)` (an exhaustive switch to the seven `*Upgrades` classes). Not run.
- `.claude/skills/run-jtd/PreviewIcons.java`: `createTower(…, type.price)`; all skill sources compiled with the recipe after step 4 (not re-run after step 5's one-line change, which is in the same file).
- `.claude/skills/tower-retune/SKILL.md`: one name updated.
For phase 5/5b: `TowerRecord.paid` is no longer read by `restore` (split the record); `TowerUpgrades.upgrades()` asks `owner.upgrades()` only because `FakeTower.owning` overrides it; the selection rule exists twice (td.ui `TowerSelection`, `DevControls`) — one home would be `CellHighlight`; `ownedMechanics()` is read through a `Supplier`; geometry and the four protected fields are still on the base; `AuraFight`'s four volatiles (`held`, `reveals`, `inLight`, `arcs`) were left as they are, no step made one snapshot natural.

## 7. Design answers, hot path, allocation
- Stats and nodes are one value (CAS), so the ordering rule is gone; a republish allocates one extra small pair.
- Hot path: a hit is one call deeper (`hits.land`) and reads stats through one more reference; accounting allocates one object per credited hit as `WaveDamageTally` did (none when nothing is credited and nothing dies). Statuses, abilities, arming: one delegation each, no new allocation. Per frame: one `TowerSelection` record when a tower is selected.
- Frame alloc p99 (default / beacons): base given 486/426; step 2 481/426; step 3 488 vs 487 back to back; step 4 491 vs 486 and 424 vs 426; 7a 495 vs 484 and 426 vs 429; 7b 492/426; 7c 488/428; 7d 490/429; final code 493/427.
- **The 2 KB criterion could not be met as a measurement**: the same commit read 481, 487 and 493 KB on different runs, and two equivalent shapes of step 4 moved default and beacons in opposite directions. 7a touches no frame-build code and both games played tick for tick alike, yet read +11 KB. I found no added per-frame allocation, but did not find the cause of the drift either; margin to the 512 KB budget is now about 19 KB on the default loadout.
- Rule that fought the code: leaves gained fan-out from the parts they are handed, so only two leaf `fanOut` lines fell.

## 8. Last verify
`mvn verify` (offline, after deleting `target/test-classes`) passed on the tree of 94c76d44. Note: Maven's incremental test compile missed main changes once, so every verify was run after `rm -rf target/test-classes`.