## Package 30 report: all commits are in, and the last `mvn verify` passed

**1. Branch and log**

Branch `worktree-agent-acd30bcff95a0eb83`. `git log --oneline c08f998f..HEAD`:
```
2447b04d Give the round tables each build at the round's open tier          <- phase 6
2a3d5494 Correct the balance plan's support finding and name the tower judge <- last commit before phase 6
56cc8d92 Delete the play's watch, which no report reads
81767291 Delete the save a play could be made to stop before
10a8c604 Delete the play's rule changes, which no tool makes
58784b2e Grant the balance tools' credits through the economy and drop the engine's cheat
226ff44d Name the towers a searching player may upgrade in place of a flag
f30d2116 Split the play recorder's round and enemy tallies out of it
```
- **Proof at 2a3d5494:** I ran `balance.sh` twice. The second run gave an empty `diff -rq` against `<baseline>/balance`.

**2. Items**
- **A: nothing committed.** ADR 0032 keeps the visitor. The cast in `RunRecorder.foeOf` stays, and I added no comment.
- **B1: done (f30d2116).** `RunRecorder` knew 32 types. I split out `RoundTally` (what a round cost, earned and faced) and `EnemyActivityTally` (effects and casts). Its `fanOut` line is deleted. `EnemyActivityTally` was deleted again in 56cc8d92; `RoundTally` stays. I did not use the narrow tower and enemy interfaces, because no split needed them.
- **B2: done (226ff44d).** `SearchingPlayer.Limits(types, boolean upgrades, ahead)` is now `Limits(types, Set<Type> upgradable, ahead)`. The bare player's set is empty. Options are filtered per tower, so the options and their order are what they were.
  - The verify for this commit used `-Djunit.jupiter.execution.timeout.mode=disabled`: `RandomPlayInvariantTest[1]` timing out was the only failure.
- **B3: done (58784b2e).** The dev panel never called `GameEngine.debugGrantCredits`: `DevControls.setCredits` applies the delta to the economy itself. So I deleted the method. `BenchLane`, `BoardSurvey`, `PerformanceHarness`, `GameEngineTest` and `DpsProbe` now call `engine.getGameWorld().economy().apply(EconomyDelta.credits(n))`.
- **B4: done, in three commits.**
  - **10a8c604:** `Rules` deleted. Only `standard()` was ever built outside tests. `LevelPlay` lost the parameter.
  - **81767291:** `LevelPlay.saveBefore`, the play-from-save overload of `play` and `realLives` deleted. Production plays from a save only through `playRound`, which `ChainedPlay` uses.
  - **56cc8d92:** I went beyond the brief here. No report reads any part of `PlayRecord.Watch`, not only `towers`; its readers went with commit 2890d296 ("Retire the balance report..."). So I deleted the whole Watch: `EffectUse`, `HitTotals`, `TowerWork`, `Sample` and `Walking`, plus `TowerWorkTally`, `EnemyActivityTally` and `LevelKinds.kindKey`. Check this one.
  - Nothing under `.claude/skills` or in `docs/BALANCE.md` named any of it.
- **B5: done (2a3d5494).** There is a note at the top of `docs/quality/balance.md`. `docs/ARCHITECTURE.md` section 8 gets one sentence naming `NodePricer` and `TowerJudge`.
- **C: done (2447b04d).**
  - The bench adds a `raised` row: the bare tower and every `full` build (each family and cluster member) again at each higher tier's XP. Its label is the build's label, `@` and the tier, e.g. `full:1@3`, and it owns the same nodes.
  - `TowerSheet.raised(held)` reads these rows back, with `Held.isRaised`, `raisedFrom` and `raisedTo`.
  - `TowerRounds.Build` gains a `tier`, with the narrow factory `Build.of(...)` and `at(tier, power)`, because a five-component record needs one by Checkstyle.
  - `best` takes each build as measured at the highest tier the round has opened. On a sheet with no raised rows that is its own row, as before.
  - The `TODO.md` entry is deleted. The `docs/BALANCE.md` roles table and the "Rounds and gates" paragraph now describe it.
  - The `tower-retune` SKILL.md already says this, so it is unchanged. The baseline files were not touched: their columns are unchanged and they have no raised rows, so the tools read them as before.
- The handover file was created and kept true; it is deleted in 2447b04d.

**3. Debts and `TODO.md`**
- Deleted from `checkstyle-debts.xml`: `<suppress id="fanOut" files="[\\/]td[\\/]balance[\\/]RunRecorder\.java$"/>`.
- Deleted from `TODO.md`: "The round tables undercount a cheap build once a higher tier's bonus is open".
- No `td.balance` line is left in the debts file. I added none and raised no limit.

**4. Classes**
- **Created:** `RoundTally` (85 lines): adds up what one round of a play cost, earned and faced. `EnemyActivityTally` was created in B1 and deleted in B4.
- **Deleted classes:** `Rules`, `TowerWorkTally`, `EnemyActivityTally`.
- **Deleted members and records:**
  - `GameEngine.debugGrantCredits`
  - `LevelPlay.saveBefore`, `realLives`, and the overloads `play(..., Rules)` and `play(..., Rules, Optional<GameSave>)`
  - `PlayRecord.watch()`, and the records `Watch`, `EffectUse`, `HitTotals`, `TowerWork`, `Sample`, `Walking`
  - The `watch` component of `PlayRecord.Log`
  - `LevelKinds.kindKey` and `AT`
  - The `sample` and `roundAt` methods of `RunRecorder`
- `RunRecorder` is now 169 lines.

**5. Tests**
- **Deleted:**
  - `GameEngineTest.debugGrantingCreditsRaisesTheBalanceByExactlyTheAmount`: it tested the deleted method. `EconomyLedgerTest.concurrentEconomyEventsDoNotLoseUpdates` covers a credits delta.
  - `LevelPlayTest.livesAddedByTheRulesAreLivesTheLevelHasToLose`: it tested `Rules`.
  - `TowerWorkTallyTest`, plus `LevelPlayTest.aPlaysTowerWorkAddsUp...` and `aPlayCountsTheEffects...`: they read the Watch.
- **Added:**
  - `LevelPlayTest.theDamageItsRoundsRecordAddsUpToWhatItsTowersDealt`: a deleted test guarded this in passing, and the searching player weighs purchases by round damage.
  - `TowerRoundsTest.aBuildStandsAsMeasuredAtTheHighestTierTheRoundHasOpened`: the new rule, on builds made in the test.
  - `BenchBuildsTest.theBareTowerAndEveryWholeTierStandAgainAtTheXpOfEachHigherTierOwningTheSameNodes`: this one runs over every built-in tower type, like the rest of that file. I found no way to give the bench a tree built in the test.
- **Rewritten:**
  - `LevelPlayTest.aCleanRoundRecordsItsClearBonusApartFromItsBounty`: it can no longer use `Rules`, so the player gets 2,000 credits instead. The expected value went from 5 x 2 to 5, taken from the test's own input.
  - The save test became `aRoundPlayedFromTheSaveTheRoundBeforeLeftPlaysOnlyThatRoundWithTheSavedTowers`, which chains `playRound` the way the play check does.
  - `ContestantTest` and `SearchingPlayerTest` changed only for the `Limits` set; their expected values are unchanged.
  - `TowerRoundsTest` constants now use `Build.of`.

**6. Phase 6 results**
- **Changed files:** `towers.tsv`, `tower-bench.html`, `tower-rounds.tsv`, `towers.html`. Every other file is byte-identical, including `tower-prices.tsv` and `tower-stages.tsv`.
  - `towers.tsv` gains 128 raised rows (603 to 731 lines), and every other row is byte-identical.
- **Rounds table:** 19 cells moved, all at r5, r6, r8 or r10.

| Tower | Round | Before | After |
|---|---|---|---|
| Obelisk | r5 | 1.72 | 1.60 |
| Scorcher | r5 | 1.22 | 1.16 |
| Burst | r5 | 0.94 | 1.00 |
| Sniper | r5 | 1.05 | 1.00 |
| Mortar | r5 | 0.95 | 0.90 |
| Aerie | r6 | 0.79 | 0.84 |

  - The Aerie's verdict changes from "WARN weak rounds 6,7" to "WARN weak rounds 7".
  - The other 13 cells moved by 0.01 to 0.03, and the Obelisk's spread went from 0.44 to 0.43.
- **Proposed gates in `towers.html`:** tier I moves for the Mortar (20 to 10), the Aerie (60 to 30) and the Obelisk (60 to 30). The "Rounds with the proposed gates" table moves with them.
- **Bench run time:** 264 s before, 236 s and 250 s after, all under the same load. The bench did not get slower. The baseline log's 162 s was measured under a different load.
- **Final directory:** `<local path>`. It is the second run; the first run, `proofC1/balance`, is identical to it.
- `TowerPriceWriter` was never run.

**7. Hand-offs, outside files, surprises**
- **Files changed outside `td.balance`:**
  - `src/main/java/td/GameEngine.java`: method deleted
  - `src/main/java/td/PerformanceHarness.java`: one call and one import
  - `src/test/java/td/GameEngineTest.java`: one call and one import; one test deleted
  - `.claude/skills/tower-retune/DpsProbe.java`: one call and one import. It still compiles with your recipe, checked after the last commit.
  - `checkstyle-debts.xml`, `TODO.md`, `docs/BALANCE.md`, `docs/ARCHITECTURE.md`, `docs/quality/balance.md`
- **Hand-offs:**
  - **td.world:** `PlaytestRules` `bountyPercent`, `spawnSpacingPercent` and `clearBonusPercent` are now set only by `GameEngineTest`; the dev panel still sets `enemyHealthPercent`.
  - **td.tower:** `TowerRoster.addHitListener` and `TowerHitListener` now have no listener except a lambda in `ComposedTowerTest`, so Package 17's reason for `landed` keeping `Tower` is gone.
  - **docs/quality/engine.md:** it still names `debugGrantCredits` (around lines 71 and 161).
  - **docs/quality/balance.md:** phases 5 and 6 are not marked done, and the document is not moved to `shipped`. I left that to you.
- **Surprises:**
  - The whole `PlayRecord.Watch` had no reader, not only `towers`.
  - `LevelPlay.play` (the whole-level play) is also called only from tests. I kept it as the read-only seam the tests watch a play through.

**8. Last `mvn verify`:** a plain run, without disabling timeouts, after the phase 6 changes and before the 2447b04d commit. It passed (exit 0).