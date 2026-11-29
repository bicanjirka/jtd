WORK PACKAGE 11 (docs/quality/balance.md phases 3 and 4) — done. All committed, worktree clean.

1. Branch and log
Branch: worktree-agent-ac8e6c4ad2b00816b (base 8d739bcc). `git log --oneline 8d739bcc..HEAD`:
f8ad0f22 Print every balance tool's text through ReportPage
a74b5dd9 Split the play check into options, contestants, play, judge and page
72c435bd Split the wave stage into options, meter, pricer, judge and page
14c04fc6 Split the enemy stage into options, meter, judge and page
1e911b1a Leave TowerBench as main: options, measure, page
7ed36d2c Make the bench's measuring a step and its search a pure rule
7dcdb5a4 Move the tower bench's scenario table into BenchScenarios

2. Phases and steps
- 3.1 scenario table into its own class: done (7dcdb5a4).
- 3.2 build enumeration and play running become the measuring step, thresholds a pure step: done (7ed36d2c). "Thresholds" is read as the capacity search: CapacitySearch is a pure bisection over a `DoublePredicate`, averaged over seeds.
- 3.3 page and main, delete fileLength: done (1e911b1a).
- 4 EnemyPowerReport (14c04fc6), WavePowerReport (72c435bd), PlayCheck (a74b5dd9): each is now options → measure → pure judge → page.
- 4 one way to the console: done (f8ad0f22). `ReportPage.say(String)` and `ReportPage.say(Table)` are the only `System.out` in td.balance. TowerPriceWriter's 2 calls were moved too; it was not run.
- Boolean flags from the command line: none travel inward any more in the restructured files. `quick` becomes a `CapacitySearch` inside `TowerBench.Options`; `verbose` and `stores` are read only in main. SearchingPlayer.Limits' boolean was not in my files and is unchanged.
- RunRecorder fanOut: left alone. Phase 4 did not touch the recorder, so splitting it would not have come naturally.

3. Debts and limits
- checkstyle-debts.xml: deleted `<suppress id="fileLength" files="[\\/]td[\\/]balance[\\/]TowerBench\.java$"/>`.
- checkstyle.xml: the consoleOutput exemption is narrowed from all of `[\\/]td[\\/]balance[\\/]` to `[\\/]td[\\/]balance[\\/]ReportPage\.java$`, and its comment was updated. No limits were raised and no lines were added.
- checkstyle-imports.xml: unchanged.
- TODO.md: no entries deleted. Two "Where" references were corrected (`TowerBench.buildsOf` → `BenchBuilds.of`, `PlayCheck.slackVerdict` → `PlayJudge.slackVerdict`).
- Still blocked: `fanOut` RunRecorder (see above).

4. Classes
Created (lines):
- BenchScenarios 210: the bench's scenario table (content) plus the Scenario record.
- BenchBuilds 228: reads a tower's builds off its tree (Build, Resolved, roles, STRATEGY_ONLY).
- BenchLane 90: the test lane in the engine (Stand, holds, treeOf, classOf, idleEngine, SUBJECT/SECOND).
- CapacitySearch 83: pure search for the most health a defence holds.
- WalkerWeights 62: what a point of health is worth in Walkers, from enemy-power.tsv.
- CapacityMeter 225: measures build, pair and scenario capacities as values in Walkers.
- BenchPage 152: the bench's columns, rows and table notes.
- EnemyMeter 316: weighs an enemy against the Walker (Subject, Baseline, EnemyPower, rank tables, NO_CONTENT).
- EnemyJudge 52: pure floor verdict and fair bounty; the kinds allowed under the floor are its input.
- EnemyPage 129: enemy rows and tables.
- RoundMeter 141: weighs a round (Bench, LanePower, RoundPower).
- DefencePricer 153: Yardstick and Ground, the cheapest defence.
- RoundJudge 107: pure bank, lane XP, Trend and verdict (RoundStanding).
- WavePage 97: wave rows, asksFor, opened, notes.
- Contestant 43: the play check's field of players and Expect.
- ChainedPlay 109: plays a level round by round and chains the better ways.
- PlayJudge 118: pure play verdicts (verdict, rowVerdict, idleShare, slack, upgrades).
- PlayPage 167: play rows and tables.

Deleted: none. Nested types moved out of TowerBench into the classes above.

The five tools, before → after: TowerBench 902 → 138, EnemyPowerReport 479 → 123, WavePowerReport 462 → 99, PlayCheck 448 → 145, TowerReport 144 → 134 (only its printing moved to ReportPage.say). ReportPage 185 → 201.

5. Tests (ADR 0025)
- Moved and renamed, no expected value changed:
  - TowerBenchTest → BenchBuildsTest (the 4 build tests) and CapacityMeterTest (the 3 engine-search tests and the wave-share test).
  - WavePowerReportTest → DefencePricerTest (yardstick and 5 ground-cost tests) and RoundJudgeTest (trend, verdict).
  - PlayCheckTest → PlayJudgeTest (5 tests) and ContestantTest (1 test).
- Added, each a rule with no test whose defect would move a verdict or price, on values written in the test:
  - CapacitySearchTest: an unbounded hold is infinite; the edge is the average over seeds.
  - EnemyJudgeTest: the floor breach and the exempt kind (using its own "frail" kind, not built-in content); Boss and unique enemies are estimates; the fair bounty takes off spawn pay and never goes below zero.
  - RoundJudgeTest: a round's bank is the starting credits plus what earlier rounds paid, and its lane XP is what each lane earned before it.

6. Hand-offs
None needed. I also corrected names outside src/main that the moves made false:
- docs/BALANCE.md: `BenchBuilds.STRATEGY_ONLY`.
- .claude/skills/tower-retune/DpsProbe.java: BenchLane.treeOf, BenchBuilds.STRATEGY_ONLY, BenchScenarios.Scenario.

The doc's hand-off is now stale: `tower.md` phase 7, "TowerBench loses the paid unlock", now applies to `BenchBuilds.candidates`.

7. Surprises and design answers
- The bench's roles (BARE, LINE, ...) were referenced everywhere as `TowerBench.X`. They now live in BenchBuilds, and NodePricer, TowerJudge, TowerPage, TowerSheet and their tests were re-pointed by import-level edits only.
- EnemyPowerReport had a private copy of `ReportPage.number`. It was the same code, so EnemyPage uses ReportPage.number.
- Pair synergy is carried as NaN when the apart sum is nothing, and `ReportPage.number(NaN)` prints "-". That is byte-identical to the old `sum > 0 ? ... : "-"`.
- `WavePowerReport` previously took `level.paths().size()` for the number of lanes; `RoundJudge.standings` takes it as an explicit parameter.
- Baseline TowerReport was re-run after WavePowerReport. The first run had no wave sheet, so it printed "No ... rounds" and stored no tower-rounds.tsv. The stored baseline is the pipeline's fixpoint.
- Under the machine load of my own background stage runs, verify timed out RandomPlayInvariantTest and sometimes BenchBuildsTest and LevelPlayTest (5 s limits). Each commit's final verify was rerun with nothing else running.

8. Results
- Last `mvn verify` (at f8ad0f22, run without load): green, no failures. Spotless and Checkstyle passed.
- Sheet diffs: each step's stages ran on a copy of that commit's classes, in a directory seeded with the baseline sheets. The whole target/balance/ was diffed with `diff -r` against the 8d739bcc baseline, and each stage's console output against the baseline's, ignoring only the "Measured in N s" and "(N s)" timing lines. The enemy and report consoles were also checked raw with cmp: identical.
  - 3.1, 3.2, 3.3: TowerBench, TowerReport, WavePowerReport: console identical, sheets identical.
  - Enemy step: EnemyPowerReport, TowerBench, TowerReport, WavePowerReport: identical.
  - Wave step: WavePowerReport: identical.
  - Play step: PlayCheck: identical. This also covers 3.2's one-line method-reference rename in SearchingPlayer.
  - Writer step: the full pipeline (EnemyPowerReport, TowerBench, TowerReport, WavePowerReport, PlayCheck): every console identical, all sheets identical.

Baseline and run directories are in <scratchpad> (base\, playbase\, run-s31 … run-s44\).