Work package 32 (engine close-out) is finished. There are 4 commits on base 9b9aeea6, and the last plain `mvn verify` passed: BUILD SUCCESS, 2052 tests, 0 failures. That is 3 fewer than at base (2055), because three tests were deleted on purpose (section 4).

## 1. Branch and log
Branch: `worktree-agent-afabf0d91b108c346`
```
6475f0d9 Triage root CLAUDE.md against the code as it is
b65bf6dc Check randomness, @Serial, Mockito and package-private tests in Checkstyle
b11493d3 Delete the playtest rules' bounty, clear bonus and spawn spacing knobs
f7187325 Give the selected tower one rule in CellHighlight
```

## 2. Root `CLAUDE.md`: 203 lines before, 183 after
Every name the file mentions exists and owns what its line says. I checked:
- **Types and methods:** GameHost/noOp, RenderFrame, LoadedLevel, TowerStats (published through an AtomicReference in TowerStatPublisher, which acts as one volatile), GameWorld.level(), GameEngine.waveProgress(), EconomyLedger.state() (computes under synchronized, fires outside), canPay/doPay, TowerRoster.all (volatile List), LevelLifecycle.rebuildThen/stopLoopThen, GameLoop.stop (asserts it is not on the EDT and joins without bound), requestNextWave, the doTick order, TickRate, Threads.assert*, `Main` invokeAndWait, GameStartupException.
- **Tests and fixtures:** TowerFixtures.buffed, FakeTower, FakeEnemyMob, FakeGameHost, EnemyFixtures.liveMob, BuiltInEnemiesTest, TowerStatCatalogueTest, TermWordingTest (in td.enemy), EventDispatchThreadExtension (td.fixtures), GameEngineTest.
- **Tools and docs:** PreviewBoard/PreviewEnemy/Driver (.claude/skills/run-jtd), the Observe traces and attach recipe in that skill, the perf-harness args zones/beacons/--jfr and target/perf.jfr, the pitest plugin, and every docs/ path.

LoopDriver and TransportControl exist, but the root file does not name them.

Changes, by section:
- **Intro:**
  - Line 7 gains "; `docs/DESIGN.md` §2 maps the packages." This replaces the deleted Packages section.
- **Packages (`td.*`):**
  - The whole section is deleted (14 lines). It describes the system rather than constraining an edit, so it moved to DESIGN.md §2's table. That table gained the packages it lacked (section 3).
- **Boundaries:**
  - "The engine is headless": dropped "and never touch Swing/AWT". The import map's top-level javax.swing/java.awt disallow already holds it.
  - "`td.ui.render` is AWT-free" is replaced by "**Board content always goes through the frame pipeline** (`docs/ARCHITECTURE.md` §5): a panel's AWT is for its layout and its own previews."
    - The import map holds AWT-free render and the per-file Swing/AWT permissions.
    - The buildFrame → Java2DFrameRenderer mechanism is ARCHITECTURE §5 and Java2DFrameRenderer's Javadoc ("the only way board content is painted").
    - The uncheckable constraint stays.
- **Threading:**
  - Deleted "A class with a non-final, non-volatile field carries `@ThreadConfined(owner)`". The mutable-field MatchXpath in checkstyle.xml holds it.
  - Deleted "Falling behind runs one tick and resyncs, never a burst". GameLoop.advance's Javadoc states it, GameLoopTest.aTurnThatFellBehindRunsOneTickRatherThanABurst tests it, and ARCHITECTURE §2 describes it.
  - All other lines are true and kept. The GameLoop.stop line is now partly held by code (the EDT assert), but I kept it whole: it is true, and it names the teardown path.
- **Code style:**
  - The Optional line gains ", except where `td/ui/CLAUDE.md` keeps the pair in a frame build."
  - "`td.ui` frame builders return `null`" is still true: CellFrameBuilder, EnemyFrameBuilder, TowerEffectFrameBuilder, TowerSpriteFrameBuilder.
  - Deleted the Randomness line. The new Checkstyle rule holds it.
  - Deleted "`@Serial` on `serialVersionUID`". New rule.
  - Dropped "Catch `Exception`, never `Throwable`/`Error`, and" from the catch line. IllegalCatch holds it. The line now opens "Never an unchecked exception as control flow…".
  - "Interfaces of 1-5 methods" is untouched, as asked.
- **Tests:**
  - Deleted "Package-private classes and methods." New rule.
  - "Hand-written fakes, no Mockito. Name them by role…" becomes "Name fakes by role…". The new Mockito rule holds the rest.
- **Working here:** unchanged. Everything in it checks out.

## 3. Other files
- **docs/DESIGN.md §2 table:**
  - New rows: `cell`, `board`, `td`, and one row for the seven kind packages `tower.aerie, beacon, burst, mortar, obelisk, scorcher, sniper`.
  - Extended rows: `tower` (+ `tower.upgrade`, `tower.proc`), `path` (+ `path.smoothing`), and `util` (+ "the startup failure", since GameStartupException lives there).
- **docs/ARCHITECTURE.md, outside §5:**
  - §4 "td.util holds only thread, tick and chance primitives" now adds "and the startup failure".
  - §8 the harness "times ticks, frame builds and paints".
  - Every other name outside §5 exists.
- **Engine-side rule files:** only `td/balance/CLAUDE.md` exists. world, save, dev, util and key have none. Its names (ReportPage, GameHost.noOp, target/balance/) all exist, so it is unchanged.

## 4. Checkstyle, TODO.md, deletions
**checkstyle.xml** (b65bf6dc). Each new rule passes on the code as it is, and I checked that each fires on a planted violation:
- The `Math.random` rule now has id `randomSource` and bans `Math.random(`, `new (java.util.)Random(`, ThreadLocalRandom, SplittableRandom and SecureRandom. It is suppressed only for `td/util/RandomSource.java`.
- A MatchXpath requires `@Serial` on serialVersionUID.
- A `testOnly` rule bans `org.mockito`.
- A `testOnly` MatchXpath rejects `public` on a test class or a @Test/@ParameterizedTest method.

checkstyle-imports.xml and checkstyle-debts.xml are untouched.

**TODO.md** (b11493d3): in "A round always pays its full bounty", dropped the "(the playtest rules' bounty percent already scales it for a whole play)" clause, which became false.

**Deleted (b11493d3):**
- From PlaytestRules: `bountyPercent`, `clearBonusPercent`, `spawnSpacingPercent` with their setters and scale getters. Nothing in src/main, the dev panel or .claude/skills set them, and DESIGN §9 says a seam with no second user goes.
- Their three readers no longer multiply: DefinedEnemyMob's price, GameEngine.clearBonusEarned, Wave.spawnEnemies. Each multiplied by an exact 1, so nothing plays differently.
- The tests aBountyPercentScalesWhatEveryEnemyTheNextRoundBringsPays, aClearBonusPercentScalesWhatARoundPays and aSpawnSpacingPercentStretchesTheGapsBetweenAWavesEnemies, with their now-unused helper ticksUntilBothWalk and the unused `java.util.Arrays` import. They only proved the deleted knobs (ADR 0025).
- enemyHealthPercent (the dev panel uses it), upgradeGatesIgnored and livesUnlimited stay.

**Selection rule (f7187325), one home in `td.cell.CellHighlight`:**
- It gains `selects(Tower, int scale)` and `selectedAmong(List<Tower>, int scale)`, which is an allocation-free loop.
- `td.ui.tower.TowerSelection` is now `record(CellHighlight highlight, int scale)` and delegates `isOn`/`among` to it.
- `DevControls.selectedTower` calls `highlight.get().selectedAmong(...)` and lost its BoardGeometry import.
- The import map needed no change: td.cell already allows td.tower.Tower.
- The two old checks differed: corner pixels against cellX·scale, and centre→cellX. They agree for every tower placed on a cell.

## 5. Hand-offs
- **Lambda `_` rule:** "A lambda parameter the body doesn't read is `_`" could be Checkstyle's `UnusedLambdaParameterShouldBeUnnamed`, available in 14.1.0. On the code as it is, it reports 132 violations across main and test, for example balance/EnemyPowerReport:91, effect/DamageSink:17, tower/AppliedEffects:32/37/42 and ui/enemy/EnemyLooks:82. I did not add it. Renaming those parameters to `_` and then adding the module would let the root line go. That touches every module, including the other delegate's files.
- **"no `// given` comments":** a `RegexpSingleline` (not the Java variant, which skips comments) with id testOnly could hold that half of the arrange/act/assert line. I left it because it holds only half the line.
- **`TowerRecord.paid`** is not read by `restore`. Left as asked, not investigated.
- **Plan documents left stale:** docs/quality/engine.md still names `debugGrantCredits`, and its line 78 says "`PlaytestRules`' six `volatile` fields" (now three). docs/quality/PROGRESS.md lines 18, 318, 368 and 375 still list the duplicate selection rule and the PlaytestRules knobs as open.

## 6. Surprises
- `TowerStats` crosses through an `AtomicReference` with compare-and-set, not a bare `volatile` as the Threading line and ARCHITECTURE §3 say. It works the same way, so I left the line.
- The root package list had already been updated by earlier packages (ui's nine packages, the seven kinds, key, dev), so none of it was stale.
- `GameStartupException` is also caught in LevelBuilder, but only to rethrow it with level, path and wave context. That fits "rethrow", so the "only Main catches" line stays true in spirit.

## 7. Last `mvn verify`
Run after `rm -rf target/test-classes`, plain, with no timeout override: BUILD SUCCESS, 2052 tests, 0 failures, 0 errors. The working tree is clean.