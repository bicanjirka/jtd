# Quality run: progress

The orchestrator's memory (`ORCHESTRATION.md`, rule 9). Reread this and `ORCHESTRATION.md` after every context
summary before doing anything else.

## Resume here (written 2026-11-29 08:40, before a context compaction)

**State:** `main` is clean and green at the commit that adds this section; tags `quality-stage-1..3`. Integrated: 01-26, 30,
and the extras 23b and P1. Debts file: 25 lines of 69. **27 is integrated (2026-11-29 09:20, `36fbaf05`, debts 24); 28 is integrated too (2026-11-29 10:50, `ca4493f5`, debts 21, tag `quality-stage-5`); 29, 31, 32 and the five-method step are all integrated (2026-11-29 12:40); nothing is running. Only 33, the close-out, is left: H ×3, B twice from empty against `balance/`, P, scoreboard, move the module docs, final report, remove worktrees and scratch, tag `quality-done`.** (27 was agent `abd9e2504f2a2611e`, branch
`worktree-agent-abd9e2504f2a2611e`, base `93a8a034`). Its report arrives as a message; nothing else may start before it
is integrated (28 needs it).

**What is left, in order:**
1. **27** arrives: `integrate.sh 93a8a034 abd9e2504f2a2611e 27`, verify, `check.sh`, P (pictures), H (three loadouts,
   quiet, two runs), tools compile. No B needed (UI only) but it is cheap; run it at the stage end.
2. **28** (ui 6, packages by subject; `PanelDev` split): **Fable, medium** (the user's instruction, repeated today),
   alone ("Excl. `td.ui`"). Tell it: `TowerDefense` fanOut is 39 of 30 (wiring; pay if the move makes it natural);
   `PanelDev` fileLength/fanOut; the selection rule exists twice (`td.ui.TowerSelection`, `DevControls.selectedTower`);
   the run-jtd tools sit in package `td.ui` under `.claude/skills/run-jtd/td/ui/` to reach package-private classes
   (`TowerArtGame`, `EnemyArtGame`, `PreviewUpgrades`) and must follow the moves; the live `Driver` reaches the window by
   reflection; the AWT-free file rule must hold in every new sub-package; marks H, P. Then tag `quality-stage-5`.
3. **29** (rename the five towers; D1): alone, nothing else alive. If the `idea` MCP tools answer and the IDE has the
   main checkout open, the delegate works on `main` directly with the IDE's rename, one tower per commit; otherwise in
   a worktree by moving files. Splash→Burst, Pulse→Obelisk, Seeker→Aerie, Cinder→Scorcher, Aura→Beacon: classes,
   packages, `TowerFactory.Type` constants, node id prefixes, look and pictogram keys. `GameSaveText.FORMAT` raised once
   in the first tower's commit. Also to rename: the kinds' parts (`SplashLightning`, `SeekerBrood`, `PulseSheet`, ...;
   the Beacon's are already `Beacon*`), `td.ui`'s `*Foundation` and `*EffectFrameBuilder` per tower, the seven typed
   `TowerFixtures`/`TowerFactory` factories, the Checkstyle `testOnly` pattern and the import map's kind-class regex,
   `TowerVisitor.beaconOf`, the `tower-retune` skill's baseline files and every doc keyed on an old id, `DpsProbe`, the
   run-jtd tools. Marks B and P: sheet keys change, so replace the B reference afterwards and say so. Tag
   `quality-stage-4`.
4. **31** and **32** (rule files; one delegate per document, in parallel, Opus): the notes under "What each coming
   package must be told" and "Open hand-offs" below. 31 tower also deletes the dead `TowerHitListener` channel.
5. **The five-method step** (the user's decision, section below): after 31, before the close-out.
6. **33** close-out, myself: `ORCHESTRATION.md` "Stage 7" and "The final report".

**Tools** in `C:/Users/juras/dev/jtd-quality-baseline/`: `integrate.sh <base> <agent id> <nn>` (cherry-picks one by one,
leaves `PACKAGE-<nn>-HANDOVER.md` out, saves the report); on a conflict resolve, `git add`, then
`continue.sh <that commit> <agent id> <nn>`; resolvers `resolve_deletions.py` (adjacent deletions in the debts file),
`resolve_both_gone.py` (`TODO.md`: each side deleted the other's entry), `resolve_ours.py`;
`save_report.py <agent id> <nn> "<text the report starts with>"` when `integrate.sh` did not find it; `check.sh <from>
<to>`; `art.sh <outdir> [repo]`; `balance.sh <outdir>` (`REPO=` for another checkout). References: `art/`, `scene.png`,
`balance/` (replaced after 30; the old one is `balance-before-30/`). `wt-prev` is a scratch worktree at `594fb5d5`
(before 16) for back-to-back harness readings; `wt-base` at `62e19d5b`. Never run a check from the main checkout
while cherry-picking into it: the balance run compiles from it.

**A delegate prompt** is `ORCHESTRATION.md`'s template plus what every prompt since 17 carried: first line
`git reset --hard <main HEAD>` and a check of the subject line; `rm -rf target/test-classes` before each verify; the
timeout fallback (`-Djunit.jupiter.execution.timeout.mode=disabled` for a commit when only timed tests fail under
load, the last verify plain); Spotless wants CRLF (`mvn -q spotless:apply`); keep the skill tools compiling; a
hand-over file `docs/quality/PACKAGE-<nn>-HANDOVER.md` kept true and deleted last; what the other running delegates
touch; the eight-point report. Reports are in `reports/Package_<nn>.md`.

**The delegates' reports are whole on disk** (checked 2026-11-29 08:45, first and last line of each):
`reports/Package_16, 17, 20, 21, 22, 23_part1, 23 (the follow-up), 23B, 24, 25, 26, 30, P1.md`; the transcripts are under
`C:/Users/juras/.claude/projects/C--Users-juras-dev-jtd/<session>/subagents/agent-<id>.jsonl`. **Before writing a prompt
or the final report, reread the hand-off and surprise sections (6 and 7) of the reports it builds on**; this file
holds a short form only. Small things that are in the reports and nowhere else in this file:
- 25: the fields and parameters still named `renderer`/`glyphRenderer` now hold a `GlyphPainter` (rename with the IDE,
  29 or the close-out); fan-out counts pattern types in a `switch`, not static-call qualifiers; a worktree under
  `.claude/worktrees` measured about 1.4 times slower than a scratch copy elsewhere.
- 26: `NUKE_SURGE` is an unused constant moved as it was; the long signatures left and why (`BeaconLightArt.warmRim`/
  `prismRim`/`fringe`, `SeekerFoundation.crystalShard`); effect builders are built once per frame (zones +1-2 KB).
- 23b: which `td.tower` signatures still take `EnemyMob` and what each needs (its section 4).
- 21: the seams kept though only tests read them (its section 4), and PIT's surviving mutants by reason (section 5).
- 20: the rules with no unit test that could be tested on values (its section 6): for the final report.
- 17: the method-by-consumer table of `Tower` (its section 4).
- P1: the phase-4 cost (compare-and-set publication, one accounting object per credited hit) was left unbent.

**Quiet harness reference now (at `e1041ee3`, 2026-11-29 08:15):** default 0.691 / 0.569 / 482 KB / 7.6; beacons 0.911,
0.918 / 0.458 / 428 KB / 6.9; zones 0.28 / 0.55 / 350 KB / 11.0 (paint over, known). The first run after a source
edit reads disturbed (IDE indexing): repeat it. The machine was about 1.5 times slower from 00:00 to about 06:30.

## Standing instructions from the user (2026-11-28)

- Models: Opus for every package except **16, 17 and 28, which go to Fable** (28 was agreed as Opus; the user
  changed it). All at medium effort, each in its own worktree (`isolation: worktree`).
- At most three delegates at once. Integrate by `git cherry-pick <base>..<branch>`, one delegate at a time.
- No push, no merge commits, no rewriting commits on `main`, no commit footer. Stage own files by name.
- The user allowed up to **nine** delegates at once from 18:33 until 19:03 (2026-11-28); after that, three again.
  Dependencies and "Excl." marks still hold; timing tests are re-run alone before a failure is believed.
- Carry on through all seven stages; stop only for what `ORCHESTRATION.md` says needs the user.

## Standing instruction from the user (2026-11-29): the five-method rule

- Keep five methods for interfaces a consumer depends on; **stop applying it to implementer contracts**. Do it at the
  end of the cleanup (after 29, with or after 31, before the close-out), as its own small step of mine or a delegate's:
  fold `KindWording` and `KindMark` back into `TowerKind`; exempt `TowerKind`, `TowerVisitor`, `UpgradeCondition` and `Hex`
  (their names after the rename) by name in the Checkstyle rule with a one-line reason each, and delete their
  `wideInterface` debts lines; look for other super-interfaces that exist only for the count; reconsider where
  `prismMark()` sits (it went to `TowerIdentity` because that had room); say the distinction in `docs/DESIGN.md` where
  the rule is stated. `EnemyWalk`'s line is a consumer interface: it stays a debt or is split.

## Baselines (taken on `main` at `62e19d5b`, alone)

`mvn verify`: green.

Harness p99 (budget: tick 1.0 ms, frame build 1.0 ms, frame alloc 512 KB, paint 10 ms). The machine is noisy:
the passes of one run spread widely (default paint passes 8.5-19.1 ms), and `README.md` §3 read tick 0.69,
build 0.51, alloc 489, paint 7.0 on the same code. Allocation is the stable figure; treat a time as worse only
when a rerun alone confirms it.

| Loadout | Tick | Frame build | Frame alloc | Paint | Exit |
|---|---|---|---|---|---|
| default | 0.963 ms | 0.852 ms | 489 KB | 10.123 ms (over) | 1 |
| zones | 0.381 ms | 0.610 ms | 353 KB | 11.587 ms (over, known: `TODO.md`) | 1 |
| beacons | 0.906 ms | 0.424 ms | 429 KB | 6.837 ms | 0 |

Reference copies, outside the repository: `C:\Users\juras\dev\jtd-quality-baseline\`

- `balance\` : `target/balance/` after every stage in order (reference for **B**).
- `art\*.png`, `scene.png` : the art sheets and one `PreviewBoard` scene (reference for **P**).
- Scripts that produce them again, in the session scratchpad `tools\` (`balance.sh <outdir> [stages]`,
  `art.sh <outdir>`); if the scratchpad is gone, they are a loop over the `jtd-balance-tools` stages and
  `docs/art/README.md`'s render commands plus a fixed `PreviewBoard` script (kept beside the baseline as
  `scene.log`'s input).

**B reference settled 2026-11-28:** `TowerReport` reads the rounds sheet a previous `WavePowerReport` stored, so a first
run on an empty `target/balance/` differs from every later one (`tower-rounds.tsv`, `towers.html`). The reference
is now the second of two full runs at `62e19d5b` (in `wt-base`); `main`'s `target/balance/` is settled too, and at
`8d739bcc` every sheet was identical. `REPO=<dir> balance.sh <outdir> [stages]` runs it elsewhere.
**Never run a pipeline, a harness or PIT of my own while verifying `main`:** with three delegates the machine
then times out every 5 s test. Surefire stops at the first failing fork, so a verify that fails on a timeout has
not run the later tests: rerun it whole when calm.

The **B** check never runs `TowerPriceWriter`: at the baseline it rewrote prices in all seven tower sources (the
committed prices differ from the report's, a retune is mid-flight), which a refactor must not do. The stages are
`EnemyPowerReport`, `TowerBench`, `TowerReport`, `WavePowerReport`, `PlayCheck`. The scripts are also copied into
the baseline directory.

Delegates' base for stage 1: `0403064b`.

**Trap: the Agent tool's worktree starts from `origin/main` (`b003eadc`), not local `main`.** Every delegate prompt
must begin with: `git reset --hard <current main HEAD>` and a check that `docs/quality/` exists. The first three
were told by message.

Debts at start: `grep -c "<suppress " checkstyle-debts.xml` = 69. After 13: 66 (58 of the original 69, plus 8 for the new
enum-switch rule).

The **P** scene was replaced on 2026-11-28: the first one let towers fire, and `PreviewBoard`'s game uses an
unseeded random, so it differed per run. The new one is static (towers idle, enemies just spawned, three zones,
two effects), rendered from `62e19d5b` in `wt-base`, identical across runs. `art.sh <outdir> [repo dir]`.
The preview tools under `.claude/skills/run-jtd` are not compiled by `mvn verify`: after a package changes an API
they call, compile them (`art.sh` does) and fix the call sites myself (`cc659fa4`).

**Quiet harness at `9a74a61b` (2026-11-28, nothing else running), p99:** default tick 0.710 ms, build 0.541 ms, alloc
486 KB, paint 7.553 ms; zones 0.275 / 0.527 / 353 KB / 11.014 ms (paint over, known); beacons 0.933 / 0.442 / 426 KB /
6.980 ms. All at or better than the baseline (which was taken on a noisier machine). Art sheets and scene identical.

Tags: `quality-stage-1` at `e9b0799f`, `quality-stage-2` at `ad7fe561` (2026-11-28 20:47; verify green, balance sheets `quality-stage-3` at the commit that records P1 (2026-11-29 08:20; packages 14-21 and the extras 23b, P1; verify green, every budget met on default and beacons on a quiet machine, zones paint over as before).
identical, art sheets identical at 07; harness allocation unchanged, timings still owed a quiet run).

**After 16 (2026-11-29, `9eab1dd4`), nothing else running.** The machine reads about 1.5 times slower than at the quiet
run above, on untouched code too: the commit before 16 (`594fb5d5`, in a scratch worktree) read default tick 0.955 and
1.162 ms, build 0.930 and 1.069, alloc 489-490 KB, paint 12.4 and 14.1; beacons 1.425 / 0.838 / 428 KB / 11.6. With 16:
default 1.160 and 1.116 / 1.021 and 1.049 / 490 and 486 KB / 14.3 and 13.9; zones 0.398 / 0.919 / 354 KB / 16.3; beacons
1.663 and 1.480 / 0.872 and 0.844 / 430 and 428 KB / 12.0. So 16 cost nothing measurable and allocation did not drift.
**Until the machine is quiet again, a time is judged against a reading of the previous commit taken back to back**
(scratch worktree `C:/Users/juras/dev/jtd-quality-baseline/wt-prev`, `git checkout --detach <commit>` there; remove at
close-out), not against the budget.

**P reference changed by 16:** `art/theme.png` and `scene.png` were replaced. Selection is now read from the cell
highlight (tower step 4.4), so the headless previews draw the selected tower's range ring and the Beacon's link marks,
which the live game always drew (there `PanelTowerInfo` set the flag); before, a headless tower was never selected.
The other seven sheets are identical. The balance pipeline takes about 9 minutes.

**FINDING, 2026-11-29 07:10, quiet machine (it reads fast again: default at `8b955005` 0.782 / 0.590 / 483 KB / 7.8,
zones 0.277 / 0.549 / 350 KB / 11.0, beacons 1.091 / 0.487 / 424 KB / 6.9).** Default is level with the commit before 16
(0.769 / 0.580). **The beacons loadout's tick p99 is about 13% up and over its 1.0 ms budget**, p50 unchanged (0.165):
before 16 (`594fb5d5`) 0.954, 0.973; after 16 (`9eab1dd4`) 1.036, 1.010; after 17 (`30862c67`) 1.118, 1.105; after 23
(`d92986bf`) 1.034, 1.062; `main` 1.091, 1.100 (two runs each, back to back, in `wt-prev`). So 16 cost about 5% and 17
about 8% of the beacons tail; the slow machine hid it at the time. `tower.md` 5b step 7 says to bend the one path back.
Extra package **P1** (mine) does that, alone, before 27 starts, because it needs quiet timings.

## Packages

State: `-` not started, `running`, `integrated`, `partial` (see notes).

| # | What | Model | State | Branch | Commits on `main` | Skipped / notes |
|---|---|---|---|---|---|---|
| 01 | tests 1 | O | integrated | worktree-agent-ae428218d980c773e | `a5bc0677`→`e5553fc4` (4) | none skipped. `TowerFixtures.tower(Type, world, x, y)` (50 sites) and seven typed factories (52 sites); Checkstyle `testOnly` rule rejects `new XTower(` outside `td.fixtures`. Package 29 renames the pattern and the factory names |
| 02 | effect 1-3 | O | integrated | worktree-agent-a6d747cb933f56180 | `032cad33`→`d1b3c985` (6) | Debts −4 (`Effect` and `ActiveEffects` sealed defaults, `ActiveEffects` length, `SourceShare` width). `Effect.java` still 620 lines: its `fileLength` line stays (07 may bring it under). Doc deviation: phase 1.2 as written breaks the 5-method limit; instead `EffectDynamics.Shares` / `OneClock` sealed families. New: `StackingRules`, `PoolBurner`, `TimedShare`. H ok |
| 03 | content 1-2 | O | integrated | worktree-agent-ab295829123a2355b | `c8d39f6d`→`3ea9df48` (3) | none skipped; no debts lines owed. Defect fixed (doc phase 2.4): a fact stated twice, words past a line's fields, `xp+=NaN` loaded as another game; now refused. `FORMAT` unchanged. +9 save tests |
| 04 | foundations 1-2 | O | integrated | worktree-agent-a25cf3a2e78eb6e75 | `189738ea`→`2b9d9ce2` (9) | Debts −4 (`Projectile` width, two `baseClass`, one `protectedField`); import map −1 (`TurretAim`). Skipped: `AttackProfile` booleans (facts). One `unchecked` suppression stays in `StatModifiers.none()` with its reason. New: `td.path.Bearing`, `Cell.Occupancy`, `FedPool`, `HeldSlow`, `CornerSmoothing`+`CornerCurve`, `Flight`. H ok (alloc 489 KB) |
| 05 | engine 1-2 | O | integrated | worktree-agent-ac1e9cfb64b9bb703 | `fdb2752f`, `e99720dd` | Phase 1.4 half: `DevHexCaster` still implements `HexCaster` (hand-off below). `DevSession` stays in `td`; `TickSpeed` to `td.util`; `BoardSurvey` stays in `td.balance` (harness counts buildable cells itself). Import map: `ui` allows `td.dev` + class `td.TowerDefense` only; harness lost `td.balance`. `FakeGameHost`, `CapturedLog` moved to `td.fixtures`. TODO "outside layer" shrunk, waits on ui phase 1.2 |
| 06 | balance 1-2 | O | integrated, B ok (all sheets identical at `8d739bcc`) | worktree-agent-aac9daf2c348f909c | 9 commits, last `e9b0799f` | Debts −1 (`TowerReport` length; 964→144 lines). New: `NodePricer`, `TowerJudge`, `TowerPage`, `td/balance/CLAUDE.md`. No pom change needed for PIT. Doc wrong twice in 1.1 (the list is `TowerSheet.SUPPORT`). Untested still: `TowerJudge.roles/closest/profile/tier/stage/clusters` across towers |
| 07 | effect 4 | O | integrated | worktree-agent-ada92dadc1196299e | 4 commits, last `6d7bda9b` | All three kinds deleted (BRITTLE, MARKED, CHARGED). Debts −1 (`Effect` length, exactly 600 now); TODO entry deleted. 8 tests deleted with the kinds, 6 moved to a surviving kind. P ok (sheets and scene identical) |
| 08 | tower 1-2 | O | integrated | worktree-agent-a52dfa0c9db400a1c | 15 commits, last `f4f807b1` | Debts −2 (`SniperTower` orElseNull, `AbstractTower` sealed default); import map −1 (`ShrapnelMechanic`), `sniper` joined the shared block; TODO −2. Step 1.5 stale (already true). Seven nested `*Fight` holders; `TowerlessHexCaster` replaces `td.dev.DevHexCaster`; `Effect.BLEED_TICKS`. +4 wave-reset tests. `AuraTower` exactly 600 lines; `AuraFight`'s volatiles still separate. H: alloc 488/427 KB; timings to be retaken quiet |
| 09 | enemy 1-2 | O | integrated | worktree-agent-a1f8ff49a5403dd69 | 5 commits, last `119d9ec3` | Debts −2 (`AbilityState`, `MobTotals` sealed defaults). New: `EffectAdmission` (120 lines; verdict enum, no allocation per application). `EnemyCatalog -> WaveScript` edge kept: import map now bans `td.wave` for `enemy` with one class allow (a new single-class line, with its reason). One-call scaling left: `withDurationScaledBy` does not scale a pool's fuel. No test touched. H: alloc 489/430 KB; timings unreadable under load, to be retaken quiet |
| 10 | engine 3-4 | O | integrated | worktree-agent-a0061cdc30ca2a457 | 3 commits, last `b81edf4a` | Debts −1 (`GameEngine` length, 678→588); its `fanOut` stays (32 of 30) for 18. New: `GameRestorer`, `RestoreProblem`, `KeyInterpreter`, `KeyCommand`, `KeyContext` (+11 key tests). Restart test repaired, no defect. `TowerDefense` still 991 lines |
| 11 | balance 3-4 | O | integrated, B ok (all sheets identical at `ad7fe561`) | worktree-agent-ac8e6c4ad2b00816b | 7 commits, last `4fe63994` | Debts −1 (`TowerBench` length, 902→138). Console exemption narrowed to `ReportPage.java`. 18 new classes (`BenchScenarios`, `BenchBuilds`, `BenchLane`, `CapacitySearch`, `CapacityMeter`, `BenchPage`, `EnemyMeter/Judge/Page`, `RoundMeter`, `DefencePricer`, `RoundJudge`, `WavePage`, `Contestant`, `ChainedPlay`, `PlayJudge`, `PlayPage`, `WalkerWeights`). 22 tests moved unchanged, +6. `RunRecorder` fanOut left (package 30 or nobody). tower phase 7's paid unlock is now in `BenchBuilds.candidates` |
| 12 | content 3-4 | O | integrated | worktree-agent-adff90672443b3261 | `d6cb449a`, `8eba1dd9` | Phase 3 took the other branch: every mob takes the whole `GameWorld`, so no ban; one line in `td/wave/CLAUDE.md`. Phase 4: `LevelDefinition.unsmoothed`/`singlePath` deleted (test-only callers), `Wave` grows by `withPath`. One test deleted with its factory. Verify: only the load-flaky test below failed |
| 13 | foundations 3, 4.1 | O | integrated | worktree-agent-a9ef646dd9010290e | 4 commits, last `8d739bcc` | New rule `enumSwitchDefault` with **+8 debts lines** (sanctioned by the doc; 10 arms in `MortarTower`, `SeekerTower`, `TowerDefense`, `EnemyFrameBuilder`, `GroundArt`, `Java2DFrameRenderer`, `TowerFoundations`, `AsciiBoardRenderer`). PIT: stat 36→26 survivors, damage 3→3, economy 4→2; +11 value tests; no defect found |
| 14 | tower 3 | O | integrated | worktree-agent-a511fc9647166bbaa | `4a7cf96a`, `b41a378b`, `4abce892` | Debts −2 (`MortarTower`, `SeekerTower` enum defaults). `AbstractTower` 1564→1255 lines. New: `TowerInspector` (+ the cache, unchanged), `LiveSheet`, `SheetRows`, `TowerStatParts`, `AttackRows`, `TowerSheetContent` (5 hooks: `attackRows`, `unlistedRows`, `heading`, `baseApplies`, `readout`), `SheetHeading`, `FightReadout`, `InspectedStats`/`InspectedUpgrades` views, `aura.BeaconSheet`. Fixed an EDT read of the tick thread's held-status list (now in the `StatusLayer` snapshot). Follow-up `4abce892`: `Tower.conditions()`/`progress()` became one `liveReadout()` (`Tower` limit 54→53); frame alloc back to 486 KB. H ok quiet, P ok |
| 15 | enemy 3-4 | O | integrated (partial: two lines left) | worktree-agent-a0abf7764e2be2824 | 14 commits, last `9a74a61b` | Debts −4 (`HitReceiver`, `AbilityContext`, `EnemyMob`, `EnemyTarget` width); `HitReceiver` limit deleted; TODO −1. Narrow interfaces: `HitTaker`, `EffectTaker`, `EffectStatus`, `HeldEffects`, `HealthReadout`, `EnemyPosition`, `PathProgress`, `TargetEligibility`, `SelfSupport`, `CasterMoments`, `CasterStanding`, `AbilityActions`; old wide names only extend. `moments()` handed out (`ticksSince(Moment, t)`). Follow-up added parts `BodyPose`, `MobEffects`, `HitLanding`, `MobAbilities`, `MobRecovery`, body size on `BodyArchetype`, breakdown in `EnemyInspection`. **Left: `DefinedEnemyMob` `fileLength` (683 of 600) and `fanOut` (41 of 30)**: one concrete mob that composes 13 parts and answers its interfaces names about 35 types before anything optional; the rest is `doTick`, 26 interface methods and UI-only read forwarders. No second follow-up (rule 7). `EnemyWalk` width not in its steps. P ok, alloc 488/426 KB |
| 16 | tower 4 | F | integrated, H ok, B ok (all sheets identical at `9eab1dd4`), P: two pictures changed for a reason (below) | worktree-agent-a24156e4eeb63e871 | 19 commits, `0fc623c1`→`9eab1dd4` (the branch's hand-over commit `d98cdd0d` was left out; three `TODO.md` conflicts were both sides' deletions) | All eight steps done. Debts −3 (`AbstractTower` length, `CinderTower` and `PulseTower` fanOut), now 49; TODO −3; `Tower` limit 53→51. `AbstractTower` 1255→495 lines. Parts: `KeptAnswer`, `TowerStatPublisher`, `TowerPurchases`, `TowerUpgrades`, `NodeWording`, `AppliedEffects`, `TowerAccount`/`TowerAccounting`, `TowerHits`, `TowerStatuses`, `AbilityBars`, `ShotArming`, `TowerGrowth`, seven `*Upgrades` content classes, `td.ui.TowerSelection`. Not moved onto `KeptAnswer`: `MortarTower.profiles`, `AuraTower.given`, `AuraTower.lit` (two keys each). Defect fixed (`7e9c029f`): the Obelisk dealt a one-shot charge with both shots of a two-shot tick; only the dev panel reaches it. Still owed: `AbstractTower` fanOut/baseClass/protectedField (go in 5b); `MortarTower` (769 lines, 63 types), `SplashTower` (756, 53), `SniperTower` (42), `AuraTower` (39), `SeekerTower` (36). Rule 6: every claim held; the test diff is call expressions only (`tower.published().stats()`, `tower.hits().deal`, `statuses().grant`, `arming()`), no expected value changed. run-jtd tools and `DpsProbe` compile |
| 17 | tower 5, 5b | F | integrated, H ok, B ok (all sheets identical at `30862c67`), P ok (nine pictures identical) | worktree-agent-adc6fc6d69212f3d9 | 15 commits, `ef7081a0`→`30862c67` (cherry-picked one by one without `PACKAGE-17-HANDOVER.md`; the branch's last commit only deleted that file) | Both phases done; report in `reports/Package_17.md`. Debts −4 (`Tower` wideInterface; `AbstractTower` fanOut, baseClass, protectedField), now 45; the `Tower` limit module deleted from `checkstyle.xml`; TODO −1. `AbstractTower` deleted, ADR 0031 accepted. `Tower` extends fifteen narrow interfaces and declares nothing (`TowerPosition`, `TowerIdentity`, `TowerReach`, `UpgradeHolder`, `UpgradeOffers`, `UpgradeBuyer`, `TowerRefunds`, `SheetSource`, `TowerAppearance`, `TowerLifecycle`, `BuffEmitter`, `BuffReceiver`, `XpEarner`, `TowerRecordKeeper`, `DamageReadout`). One concrete `ComposedTower<K extends TowerKind>` (320 lines) holds a `TowerAssembly` (the wiring) and a kind; the seven `*Tower` classes are kinds built from the parts they name (`TowerParts` is the kit only `TowerFactory` and `FakeTower` see whole); `TowerSite`, `TurnClock`, `TowerSheets`, `TowerRecords`, `TowerBlueprint`, `CinderSheet`, `PulseSheet`; `TowerVisitor` methods take `(Tower, XTower kind)`. `onKill` hook deleted. **Three commits on `main` are green in verify but recurse without end in the frame build** (`d911ffc1` Obelisk, `6c084c4d` Aerie, `7a061207` Burst; fixed in `30862c67`): never bisect to them. One test deleted: `GameEngineTest.aDisruptedNonAuraTowerRecomputesOnlyItself` (counted recomputes through a subclass override; a needless recompute publishes equal stats and decides nothing; accepted, the beacons loadout measures the cost). No expected value changed (checked by normalising `.kind()`/`.parts()`). **Left: five kinds' `fanOut` (Aura 43, Mortar 67, Seeker 42, Sniper 48, Splash 59) and two `fileLength` (Mortar 806, Splash 787)**: package 23b below. `TowerRecord.paid` split not done (hand-off). Harness after: default 1.152 / 1.079 / 492 KB / 14.0; zones 0.416 / 0.953 / 352 KB / 16.3; beacons 1.637 / 0.861 / 425 KB / 11.4 (same band as before it, machine still slow). run-jtd tools and `DpsProbe` compile |
| 18 | engine 5-6 | O | integrated (partial: one line left) | worktree-agent-ad0172e86e1869833 | 13 commits, last `c04ff896` | Debts −3 (`TowerDefense` length and enum default, `GameEngine` fanOut). **Left: `TowerDefense` fanOut, 48 types of 30** after the one follow-up: ~17 are the AWT key translation, which only this file may hold under the import map (needs an AWT-free key type both `td` and `td.ui` see; handed to package 24). New: `LevelLifecycle`, `TransportControl`, `LevelBuilder`, `LoopDriver<F>` (frame behind one nullable volatile, deliberate, no per-frame wrapper), `BoardPointer`, `KeyCommandRunner`, `AppVersion`, `td.dev.CellReadout`, `td.ui.GameScreen`, `LevelQuestions`, `DevPanelPlacement`. +9 tests. `TowerDefense` 991→538 lines, `GameEngine` 588→526. Dev requests stay on the engine (ADR 0019) |
| 19 | enemy 5-6 | O | integrated, B ok and P ok (all sheets and pictures identical at `6ba4fd1f`) | worktree-agent-a01008788ab68e7cc | `b22cb2b3`→ main 2 commits, last `6ba4fd1f` | TODO −1 (radii in pixels). `Affix` 7 switches → 1, numbers per affix in its own constant, `RankValues` (25 lines). `RadiusTarget`/`SupportAura` hold cells; every built-in radius divides exactly at 32 px. No test value changed. **One shown figure changed:** the wave-preview strip's tooltip showed an ability's reach divided by the strip's own cell size (a wrong figure); it now shows the true cells, as the inspector does. Level call sites done here (strike `content.md`'s hand-off) |
| 20 | tests 2-3 | O | integrated (partial: `FakeEnemyMob` could not narrow) | worktree-agent-ae5df8e836ab15c63 | 5 commits, `6c61e68f`→`6b39a510` | Tests only, no production line changed, no debts line owed. `FakeEnemyMob` 495→462 lines and still the one fake of `EnemyMob` (about 35 test classes need an enemy at a chosen point that records hits; every unit they drive takes `EnemyMob`). `FakeTower` 196→163, a `TowerKind` in a real tower, kept. New `td.fixtures.FakeEnemyWalk` (82). `GameEngineTest` 120→113 tests (2,202→2,126 lines); each of the seven deleted has the replacement the report names (all fifteen named tests exist). Suite 2072 tests. Fakes left: `EnemyMob` 1, `Tower` 0, `Projectile` 0 → ADR 0032. Verify: only the load-flaky `RandomPlayInvariantTest[1]` timed out while 22 ran; passed alone, style checks green; a quiet whole verify is owed with 22's integration. Report in `reports/Package_20.md` |
| 21 | tests 4-5 | O | integrated; verify green (2067 tests); B ok (sheets identical at `c08f998f`), pictures identical, alloc 487 / 424 / 352 KB, tools compile | worktree-agent-ae31ac0e6874168fa | 12 commits, `57864ae5`→`c47949af` (no conflict with 23's moves) | 4.1 without the IDE: deleted `StatModifiers.scaledBy`, `Effect.damagePerTick`, `EffectKind.isDecaying`, `HitResolution.reductionAgainst`, three ui members (`singlesTierOf` among them), the wave-start listener hub (`WaveStartListener`, nothing listened), `BuffEmitter.xpSharedWith`, the `GameWorld` parameter of `offeredUpgrades`, and in balance `Pacing.stoppingAtLoss`/`withPauseTicks`/`playingOut`, `LevelPlay.playThrough`, `RunRecorder.healthInSoFar`, `Turn.wavesOf`/`discard`, `TowerWork.topKinds`. **`DamageMix.dominant` is alive** (`AdaptiveResist`), `isPassive` too. Kept seams listed in `45b4e015`'s body. `GameWorldTest.sellingATower...` kept (not a subset: it proves the world hands its host to its roster). 4.2 PIT: targeting 9→5 survivors (+2 tests), upgrade 39→24 (+9 tests), save 0 of 77. Phase 5: `Projectile` sealed, `ProjectileVisitor` deleted, visitor TODO entry closed; the dead-code entry is now the recipe. Tests deleted only with their member. **The whole-project IDE inspection stays for the user.** Report in `reports/Package_21.md`; its section 6 lists about 30 members with no caller in `td.tower` (given to 23b) and in balance (given to 30) |
| 22 | tower 7 | O | integrated; verify green quiet (2061 tests expected: 2072 − 11); H ok (default 1.126 / 1.052 / 484 KB / 13.8; beacons 1.560 / 0.840 / 424 KB / 11.4); B ok (all sheets identical at `d1bf389e`), pictures identical, run-jtd tools and `DpsProbe` compile | worktree-agent-aa52cc3ebe3f435ee | 3 commits, `b1c24095`→`d1bf389e` | All bullets done (hash maps needed no change: none is iterated). Debts −1 (`UpgradeTree` fileLength; 648→580 lines), now 44; TODO −1 (paid unlock). `UpgradeTier` lost `unlockPrice` (`gated(xp)`), `UpgradeTree` lost `unlockOf`/`isPaidOpen`/`isUnlock`/`unlocksHeld`/`with(nodes)`; new `UpgradeTree.of(tiers, nodes, clusters)` and `forked(...)`: each `*Upgrades` is one call (trees proved byte-identical by a dump). `TierTrees.PAID_TIERS`/`TIER_ONE` gone. 11 tests of the unlock itself deleted, the rest moved to standard tiers (the unlock node drops out of inputs and expected lists; read, nothing else changed). UI lost the unlock gate text (unreachable). `FORMAT` unchanged. `isOffered` now allocates an `Optional` per cluster lookup (harness shows nothing). Report in `reports/Package_22.md` |
| 23 | tower 6.1-6.2 | O | integrated, both parts; verify green (2061+6 tests); first part: B ok, pictures identical, alloc unchanged (checked at `c08f998f`); follow-up: B ok (sheets identical at `d92986bf`), pictures identical, alloc 485 / 424 / 349 KB, tools compile; times owed a quiet run (three delegates were running) | worktree-agent-a7a6d18d0974c7777 | 7 commits `cc7fb01d`→`fa9088eb`, follow-up 6 commits `869dde3b`→`d92986bf` | All seven kinds in their packages (package-private constructor, public static `blueprint(...)`, public `BASE` for three tests); about 100 types narrowed to package-private; debts lines re-pointed, count unchanged (44); import map: `td.tower` may not import a kind class except `TowerFactory`, `TowerVisitor` (a class ban: `TowerTerm` and `TowerInspection` import other kind-package types); the temporary block is gone. `FireClock`, `Arrivals.takeDue`, `MomentMemory.forgets` public. Follow-up: `KindMark.prismMark()` answered by every kind (`Tower.prismMark()` on `TowerIdentity`), `PrismMark` moved to `td.tower`; `TowerVisitor.beaconOf`/`mortarOf` (nested `KindOf`) replace the kinds' own cast visitors; `EffectKind.CRACKED_TICKS` (`Effect.java` sits at 600 lines); the Mortar takes five collaborators and a paths supplier instead of `GameWorld` (ten constructor arguments: 23b). Three `chanceChange` tests moved verbatim to `td.tower.mortar.ShellChanceWordsTest`; other kind tests stay in `td.tower` (`ComposedTower.parts()` is package-private). Reports: `Package_23_part1.md`, `Package_23.md` (follow-up) |
| 23b | extra (mine): split the five over-limit tower kinds; narrow enemy types; dead helpers | O | integrated (partial: two fanOut lines left); verify green; B ok (sheets identical at `30fc0afd`), pictures identical, alloc 482 / 425 / 350 KB, tools compile | worktree-agent-abb09a6ffad19bd43 | 8 commits, `57c674de`→`30fc0afd` | Debts −5 (fanOut Seeker, Aura, Sniper; fileLength Splash, Mortar), now 39. Seeker 544→326 lines (`SeekerSheet`, `SeekerBrood`, `SeekerIce`, `SeekerImpact`); Aura 503→373 (`BeaconLight`, `BeaconPrism`, `BeaconSheet`); Sniper 522→255 (`SteadyAim`, `SniperFlights`, `SniperRifle`, `SniperSights`, `SniperSheet`); Splash 804→297 (`SplashSheet`, `SplashFlight`, `SplashLightning`, `SplashPassive`, `SplashHexes`, `SplashBlasts`, `SplashCasts`); Mortar 808→381 (`MortarRules`, `MortarShells`, `FiredShell`, `MortarMagazine`, `MortarAim`, `MortarImpact`, `MortarProfiles`, `MortarSheet`). All parts package-private, 18-265 lines. **Left: `SplashTower` fanOut (37 of 30) and `MortarTower` fanOut (43)**: what remains is the kind's fixed surface (the records `td.ui` reads, the statics the save and bench call, the `TowerKind` contract, the collaborators the blueprint hands over, the parts); a further cut would be a forwarder. They can fall when the UI packages (26: one file per tower) read a part's records from the part. Narrowed 8 signatures to `EnemyPosition`/`EffectStatus`/`HeldEffects`; the rest listed in the report with what each needs. Deleted `TowerHits.potencyOfHit`, `VolleySpec.isVolley`, `PulseSpec.deepToll`, `SniperShot.withBonusDamage`, `UpgradeState.countInTier`, `UpgradeRemoval.paid`, `Reach.withQuery`/`widenedBy` with the three tests that only tested them; `TowerUse.allUnused` kept (four tests guard stamps and saves through it). Report in `reports/Package_23B.md` |
| 24 | ui 1-2 | O | integrated (partial: three steps differ, below); verify green quiet; H ok quiet; pictures identical, B ok (sheets identical to the new reference at `c8b6ad82`), tools compile | worktree-agent-a88dd9972a4857e37 | 10 commits, `7e863b0f`→`c8b6ad82` (one `TODO.md` conflict, both sides' deletions) | Debts −3 (`InfoSheetDocument` sealed default and orElseNull; `TowerEffectFrameBuilder` ImportControl), now 35; import map: `<allow class="td.TowerDefense"/>` under `ui` deleted, new leaf package `td.key` (`Key`, `Shortcut`, `Phase`, `Modifiers`), AWT-free file rule widened to `TowerAnchors`, `*SheetText`, `*StatText`, `StatRowText`, `UpgradeTreeLayout`, `SlotRowLayout` (not `*Layout`: two are Swing/AWT). TODO −1 (outside layer cycle). New `td.ui.KeyEventRouter` (104), `td.ui.TowerAnchors` (43; `TowerSprites.muzzle`/`crown`/`nestCentre` deleted). `GameBoard`, `PanelTowerSelector` take setters, not the window. `kindLookOf` rename removes the recursion trap. **Differs from the document:** `TowerDefense` fanOut still owed (48→39 of 30); step 2.4 (coordinate casts) skipped: draw records are float, positions int, `EnemyPosition.position()` allocates; `isPresent`/`get` kept on purpose in the frame builders and the per-frame sheet texts (streams cost +10 KB a frame on beacons, reverted in `c8b6ad82`). No test changed beyond imports and call expressions. Quiet harness at `c8b6ad82` (nothing running): default 1.149 / 1.033 / 482 KB / 13.7; zones 0.430 / 0.931 / 349 KB / 16.0; beacons 1.473 / 0.821 / 425 KB / 11.2: the same band as the commit before 16 read tonight (1.16 / 1.07 / 490 / 14.1; beacons 1.43 / 0.84 / 428 / 11.6), allocation lower. Report in `reports/Package_24.md` |
| 25 | ui 3 | O | integrated (the zones budget entry rewritten, not closed); verify green; pictures identical; H ok | worktree-agent-aea5eaa4f70bf8e95 | 7 commits, `c1af2c8c`→`49bb9a1e` | Debts −3 (`Java2DFrameRenderer` fileLength, fanOut, enumSwitchDefault), now 32. Renderer 1,540→265 lines, 111→30 types (`paint`, the dispatch, the light, `colorFor`). Painters, all package-private, built once: `ZonePainter` (240), `GroundMarkPainter`, `EnemyPainter` + `EnemyMarkPainter`, `TowerEffectPainter` + `TowerStrokePainter`, `TowerMomentPainter`, `SpellPainter`, `TowerGroundPainter`, `ProjectilePainter`, `GlyphShapes`, `GlyphPainter`, helpers `ColorAlpha`, `SoftLine`, `RankBadgeArt`. Not foreseen: two sealed sub-families in `td.ui.render` (`TowerMomentDraw`, `SpellDraw`) because a 33-way pattern switch alone knows 35 types; 12 records changed only their `implements`. Panels and sheets take `GlyphPainter` instead of the renderer; tool `EnemyArtGame` added beside `TowerArtGame`. **Zones paint:** profile found nothing alike every frame that could be kept without changing pixels (a kept translucent patch composites differently: about 5% of pixels move); the `TODO.md` entry now holds the finding and the two look decisions that would close it (for the user). Harness at `49bb9a1e` (26 still running, yet the machine read fast): default 0.842 / 0.674 / 488 KB / 8.63; zones 0.293 / 0.567 / 351 KB / 11.0 (over, known); beacons 1.086 / 0.499 / 428 KB / 7.1. Allocation reads 482-490 across runs of code that does not touch the frame build (16's drift again; not a cost of 25). Report in `reports/Package_25.md` |
| 26 | ui 4 | O | integrated; verify green quiet; pictures identical; H: allocation ok, **beacons tick over budget, not 26's (see the finding above the table)** | worktree-agent-a0db9b9f888a92ce4 | 18 commits, last `8b955005` (four conflicts with 25: `td/ui/CLAUDE.md` twice, kept the merged wording; `checkstyle-debts.xml` twice, adjacent deletions) | Debts −7 (`TowerFoundations` fileLength, enumSwitchDefault; `TowerEffectFrameBuilder` fileLength, fanOut; `BlastArt` fileLength; `TowerSprites` fileLength, fanOut), now 25. `TowerFoundations` 2112→523 (seven `*Foundation` classes, 81-550 lines); `TowerEffectFrameBuilder` 1103→125 (`SharedEffectFrameBuilder` and one `*EffectFrameBuilder` per tower, two for the Burst; built once per frame); `BlastArt` 1017→467 (`ParticleArt`, `ShellTrailArt`, `NukeBlastArt`); `TowerLightArt` out of `TowerSprites`. Step 4 partly: `TowerSprites.Posture`, `SplashFoundation.MachinePoint`; the rest would allocate per paint call or are record constructors. Left for 27/28: `BlastArt.trail`/`whiteOut` only hand on to `ShellTrailArt`/`NukeBlastArt` (the painters of 25 can call those directly). Burst and Mortar fanOut (37, 43) cannot fall from the UI side. No test changed beyond call expressions. Report in `reports/Package_26.md` |
| P1 | extra (mine): the beacons loadout's tick p99 back under budget | O | integrated; verify green; H ok on my own quiet runs; B ok (sheets identical at `e1041ee3`, which also covers 25 and 26) | worktree-agent-ae0dd7cfd851cc0ff | `9cdc69e3`, `e1041ee3` | Cause: not recomputes (15.681 publications a tick before and after; the fan-out never fired). The slow 1% of ticks are tier rises that republish all 181 towers, each folding `emitsBuffs`/`buffFor` over the roster; `ComposedTower` asked `made.kind().emitter()` on every fold, a call with a different receiver per kind that the JIT stopped inlining. One bend: `ComposedTower` holds the `BuffEmitter` its kind hands out, read once at construction. My runs at `e1041ee3`: beacons 0.911, 0.918 / 0.458 / 428 KB / 6.9; default 0.691 / 0.569 / 482 KB / 7.6: every budget met on both; before 16 read 0.954, 0.973 on beacons. A second bend (`BeaconLight.given` without its `Optional` chain) measured within noise and was reverted. The phase-4 step (CAS, accounting objects) was left: nothing to bend once the target was met. Trap noted: the first harness run after a source edit reads disturbed (the IDE indexing): repeat it. Report in `reports/Package_P1.md` |
| 27 | ui 5 | O | integrated; verify green quiet; H ok quiet; pictures identical; tools compile | worktree-agent-abd9e2504f2a2611e | 6 commits, `5caa1abf`→`36fbaf05` (no conflict) | Debts −1 (`GroundArt` enumSwitchDefault), now 24; TODO −1 (ADR 0018 entry and its empty section; ADR set to implemented). `Palette` 158→65 constants (interface tones only). Sealed `ColorRole` in `td.ui.render` permits `Palette`, `MarkerLook` (45), `ZoneLook` (13), `EffectLook` (31); tables in `td.ui` checked complete at load: `MarkerLooks`, `ZoneLooks` (colour, fill, payload ground, disc detail, stands, ground pieces), `EffectLooks`; `RoleColors.colorFor` (moved out of `Java2DFrameRenderer`, which had passed 30 types). Deleted the never-built `StreamDraw` and four dead tones; `BlastArt.trail`/`whiteOut` gone. **Deviation, accepted:** text records take any `ColorRole` instead of a second `Palette` tone per board colour (a new effect kind touches 4 places, not 7). **Left: `EnemyFrameBuilder` and `AsciiBoardRenderer` enumSwitchDefault** (their `default`s are in `runeFor(EffectKind)` and `enemyChar(EnemyLook)`, not over `Palette`; no role table removes them: 28 or left). `docs/UI.md` red row: "marked" rightly gone; bleeding, backlash, the Ruby missile, the Sniper's aim added. Six tests changed by renames only (five assertion lines read). Its own colour dump and 15,256 hashed frames identical per commit. Quiet harness at `36fbaf05`: default 0.698, 0.699 / 0.550 / 481-486 KB / 7.5; zones 0.272 / 0.532 / 349 KB / 10.8 (over, known); beacons 0.904, 0.928 / 0.465 / 425 KB / 6.7-6.9. `docs/quality/ui.md` still points at the deleted TODO entry (close-out). Report in `reports/Package_27.md` (saved by `save_report.py`: `integrate.sh` picked a wrong text) |
| 28 | ui 6 | F | integrated; verify green quiet; pictures identical; H ok (zones allocation +2-3 KB, below); tools compile | worktree-agent-ae0f2b6eefc842435 | 10 commits, `f945d288`(branch)→ main last `ca4493f5` (no conflict) | Debts −3 (`BoardRenderer` fanOut; `PanelDev` fileLength, fanOut), now 21; 12 lines re-pointed to new paths. `td.ui` is empty but its `CLAUDE.md`. **Nine packages, not `ui.md`'s six** (accepted: the document's own count test forced it): `render` (111 types), `paint` (29, 23 public; new: what every painter shares, below `enemy`/`tower`, else a cycle with `board`), `enemy` (10/6), `tower` (48/15, with projectiles and zones; may import three named enemy classes), `control` (9/9; new: the widget kit), `sheet` (25/14, Swing in five named files), `upgrade` (9/2, Swing in `PanelUpgradeTree`), `board` (6/4, Swing-free), `hud` (47/17). So Swing is not confined to `hud`: with that rule `sheet` published 16 of 18 and `upgrade` 8 of 9. Import map: one block per package, the AWT-free file rule repeated per package (import-control takes the first matching child). `PanelDev` 925→224 lines (`DevShortcuts`, `DevParts`, six `Dev*Section`, `DevHelpText`; component tree, three pictures and help text compared identical headless). `Hud` split (`control.HudControls` is the Swing half), `ZoneLooks` split (`tower.ZoneDetails` holds the painters), `enemy.HexRunePainter`. Hyphenation resources moved to `td/ui/hud/`. "Eleven files with AWT and a domain actor": three left outside `control`/`hud` (`StatLooks`, `PanelUpgradeTree`, `UpgradeTreePainter`), not split. **Left:** `EnemyFrameBuilder` fileLength 684, fanOut 37, enumSwitchDefault; `AsciiBoardRenderer` enumSwitchDefault; `InfoSheetDocument` fileLength 640, fanOut 53; fanOut of `TowerSheetText` 45, `PanelUpgradeTree` 38, `UpgradeTreePainter` 36, `DrawHeight` 58 (one switch over every draw record); two test `orElseNull`; `TowerDefense` fanOut 39 (it imports five hud types only). Tests: no expected value changed (read); `EventDispatchThreadExtension` and `TooltipFixtures.NEVER` to `td.fixtures`; one tooltip test's source is a plain `JPanel` now; chip-label test moved to `DevShortcutsTest`. Tools: `td/ui/tower/TowerArtGame`, `td/ui/upgrade/PreviewUpgrades` (run as `td.ui.upgrade.PreviewUpgrades`); `art.sh` got the third glob; stale tool classes deleted. `Driver` reflection: four class names changed (`td.ui.hud.GameBoard`, `BoardZoom`, `GameScreen`, `td.ui.upgrade.PanelUpgradeTree`), no member name: **live pass owed**. Hand-offs: `ZoneFrameBuilder.placeStanding` (game loop) reads `GroundArt.pieces`/`pieceAt` and `ZoneDetails.stands` (painter side; fix is an AWT-free piece table); `docs/quality/ui.md` is stale (shape, Swing rule, order): note at close-out. For 29: rows keyed by look also live in `render.TowerLook`, `paint.TowerLooks`, `paint.TowerTermPictograms`, `upgrade.UpgradeTreePlans`. Harness at `ca4493f5` quiet: default 0.719 / 0.571 / 480 KB / 7.5; zones 0.295, 0.274 / 0.55 / **352, 351 KB (was 349; two modes on one build since the enemy move, a package-line and visibility change only; 3 KB of a 512 budget, accepted)** / 11.0 (over, known); beacons 0.906 / 0.453 / 428 KB / 6.9. Report in `reports/Package_28.md` |
| 29 | tower 6.3 (rename) | O | integrated (worked on `main` with the IDE's rename); verify green (2056 tests); pictures identical; H ok; tools compile; B ok (run twice from empty: 10 of 17 sheets differ raw, none after mapping the old keys to the new); **the B reference is replaced** (`balance/`; the old one is `balance-before-29/`); tag `quality-stage-4` at `6a65c7ee` | none | 5 commits, `24c8f553`→`6a65c7ee` | No debts change (21; two lines re-pointed to `burst`). `FORMAT` 16→17 in `24c8f553`. 55 types, five packages (`td.tower.burst`, `obelisk`, `aerie`, `scorcher`, `beacon`), `TowerFactory.Type`, factories, `TowerVisitor.visit*Tower`, `TowerLook`, `Palette.TOWER_*_BODY`, `TERM_AURA`→`TERM_BEACON`, `EffectLook.BURST_*`, node id prefixes, pictogram keys, sheet and judge keys, `PreviewBoard` words (`place burst` ...; `art.sh` updated). Enum order unchanged; no sorted table keyed on a tower name (`BenchBuilds.key()` and `SearchingPlayer` kind strings sort node ids inside an identity key only). Kept on purpose: splash as area damage (`SplashDraw`), pulse as a zone/render tick (`ZonePulse`, `EffectPulseDraw`), aura as an enemy's or a generic buff emission (`SupportAura`, `DisruptionAura`, `TowerInspection.auras`), `ChoicesTest`'s arbitrary word. Tests: names and ids only, plus the saved type line in `GameSaveTextTest` and two arbitrary origin labels in `MobEventTextTest`. Retune baseline files edited by text (digits unchanged by hash). The IDE's text-occurrence rename mangled prose and touched one shipped record (`24c8f553`), restored in `8d0fcfaa`; dated docs are unchanged over the range. Harness at `6a65c7ee`: default 0.689 / 0.560 / 484 KB / 7.7; zones 0.282 / 0.536 / 351 KB / 10.7 (over, known); beacons 0.918 / 0.483 / 424 KB / 7.0. Report in `reports/Package_29.md` |
| 30 | balance 5-6 | O | integrated in two steps; verify green at both; B: identical after the seven refactoring commits (`ed42bfc0`), then four sheets changed on purpose | worktree-agent-acd30bcff95a0eb83 | 8 commits, `7ba8700e`→`3e3a2220` | Debts −1 (`RunRecorder` fanOut; `RoundTally` split out), now 38; no `td.balance` line left. TODO −1 (round tables). `SearchingPlayer.Limits` holds the set of upgradable types instead of a flag. `GameEngine.debugGrantCredits` deleted (the dev panel never called it). Deleted as unread: `Rules`, `LevelPlay.saveBefore` and the play-from-save overload, **the whole `PlayRecord.Watch`** (`EffectUse`, `HitTotals`, `TowerWork`, `Sample`, `Walking`, `TowerWorkTally`: no report read any of it since `2890d296`), with their tests; one test added for the damage-by-round sum they guarded in passing; `aCleanRound...` rewritten on its own input (5, was 5×2 under a `Rules` multiplier). **Phase 6:** the bench adds 128 `raised` rows (`full:1@3`: a build measured at a higher tier's XP), `TowerRounds.best` takes the row at the round's open tier. Changed: `towers.tsv`, `tower-bench.html`, `tower-rounds.tsv`, `towers.html`; 19 round cells moved (r5: Obelisk 1.72→1.60, Scorcher 1.22→1.16, Burst 0.94→1.00, Sniper 1.05→1.00, Mortar 0.95→0.90; r6: Aerie 0.79→0.84, its verdict now "weak rounds 7"); proposed tier I gates moved for Mortar, Aerie, Obelisk. My run matched the delegate's byte for byte. **The B reference is replaced** (`balance/`; the old one kept as `balance-before-30/`). Retune baseline files untouched. Report in `reports/Package_30.md` |
| 31 | rule files: tower, effect, enemy | O | all three integrated; verify green at `d44bfcf2` | worktree-agent-afbfe762359eb3d69 (effect), -a9ae263349833aa1c (enemy), -a15b24ae9050cc90c (tower) | effect `911f844c`→`bfabdae1` (3), enemy `2a838b16`→`9a0f8900` (4) | **Effect:** `td/effect/CLAUDE.md` 102→22 lines; most lines were already Javadoc; two false lines corrected (what changes a length; what keeps a kind out); one class-load check in `PoolBurner` (stack interval a multiple of the pulse interval) replaces a rule line; "Adding a kind" is 4 steps, a new kind touches 6 places always (row, sentence case, `markerLookFor`, `dotFor`, `DevEffects.offer`, pictogram row) and up to 5 more. Not done: the one retime method on `Effect` (hand-off written into `effect.md`; `Effect.java` is 592 lines). **Enemy:** `td/enemy/CLAUDE.md` 197→36 lines; new Checkstyle rule (no cast to `DefinedEnemyMob` in main; passes as is, no debts line); four false lines fixed (every mob through `EnemyCatalog`; `builtIn()` in id order; a trait acts only through `modifiers`; the UI reads only `EnemyInspection`); one sentence to `docs/BALANCE.md`. No test touched by either. Reports `Package_31F.md`, `Package_31E.md`. **Tower** (4 commits, last `d44bfcf2`): `td/tower/CLAUDE.md` 217→90 lines, kind files aerie 33→7, beacon 27→6, burst 31→11, mortar 53→14, obelisk 14→9, scorcher 12→7, sniper 21→9. Three new Checkstyle rules, all passing as is: no `new Viewpoint` in tower code outside `TowerSite`, no `Math.sqrt` in `td.tower`, no cast to a `*Tower`. `TowerHitListener` channel deleted with its feed in `TowerHits` and the one test of it (2055 tests). "Adding a tower" is 5 steps. False lines found: the Attune mechanic, `FrozenLedger` inside `AerieIce`, "an aura never receives an emission". Hand-offs (left): `MortarImpact` scans `getEnemies()` where `AllTargetQuery` exists; `TowerStats` Javadoc says "recomputed on the EDT" (also the game loop); `PreferringSelector.priority` Javadoc and the kept rule disagree on player priority. Report `Package_31T.md` |
| 32 | rule files: ui, content, foundations, engine | O | ui and content integrated (verify green at `27911206`); **foundations integrated (5 commits, last `21d2e5e0`, verify green, report `Package_32F.md`: damage 9→6, term 9→6, economy 18→7, stat 25→9, path 19→4, zone 30→7 lines; import map only lost lines: the unused `td.util` allow in `damage` and `path`, seven redundant `td.level` bans; four false rule lines deleted; hand-offs: `DESIGN.md` §2 lacks `board` and `cell` rows (give to the five-method step if engine did not add them: `board` = the board's scale, cell↔pixel math and the ground it is painted on; `cell` = a square's occupancy and buildability); `DisruptionAura.radius` still pixels (about 20 sites, left); `BoardSurvey:149` converts a cell by hand (left)); engine integrated (4 commits, last `38319c1c`, verify green, 2052 tests, report `Package_32N.md`): root `CLAUDE.md` 203→183 lines, its "Packages" section moved into `DESIGN.md` §2's table (rows for `cell`, `board`, `td`, the kind packages added); four new Checkstyle rules passing as is (any random source but `RandomSource`; `@Serial`; no Mockito; no `public` test class or method) replace root lines; the three `PlaytestRules` knobs only a test set are deleted with their three tests (each multiplied by an exact 1); the selection rule has one home, `CellHighlight.selects`/`selectedAmong` (`TowerSelection` and `DevControls` delegate). Hand-offs left: 132 unread lambda parameters block Checkstyle's unnamed-lambda rule; `TowerRecord.paid`; `TowerStats` crosses by an `AtomicReference`, the Threading line says volatile.** **The five-method step is done (mine): `8800a07f` folds `TowerTurn`, `KindWording`, `KindMark` into `TowerKind` (11 methods), exempts `TowerKind`, `TowerVisitor`, `UpgradeCondition`, `Hex` by name in the `wideInterface` rule with reasons, debts −3 (now 18); the wording is in `DESIGN.md` "Interface segregation" and root `CLAUDE.md`. `prismMark()` stays on `TowerIdentity` (a kind's mark is part of which tower it is; `BuffReceiver` is about what reaches a tower's stats). `EnemyWalk` keeps its debts line.** Next: 33, the close-out | worktree-agent-a02d328387359334d (ui), -ad0d183755291ec33 (content) | ui 3 commits, last `1c84ab6c`; content 3 commits, last `27911206` | **UI:** `td/ui/CLAUDE.md` 199→41 lines plus short files in `ui/enemy` (11), `ui/tower` (14), `ui/hud` (10), `ui/upgrade` (4). Five new Checkstyle rules, passing as is: no class directly in `td/ui`, no `setToolTipText`, no `JOptionPane`/`JDialog`, no raw `new JButton` and kin, no random in `td/ui`. Look facts to `docs/UI.md` ("Fixed looks", "Controls"), mechanisms to ARCHITECTURE §5 and Javadoc. Corrected: "builder and painter never call each other" was false in five builders (they read the painting side's geometry and counts); now "a builder may read, never paint; a painter never calls a builder". Hand-offs: root `CLAUDE.md` says `ui (+ render)` and lacks the frame-code `Optional` exception (engine delegate); `GameScreen` sets the system look-and-feel though controls paint themselves (**for the user**: dropping it may move pixels on some OS); a `new Font` ban waits on `TermIconPainter:114`. **Content:** `td/level/CLAUDE.md` deleted (14 lines, all held by Javadoc), `td/wave/CLAUDE.md` 81→12; the grammar now lives in `docs/WAVE-SCRIPTS.md` alone (it lacked ranks, counts, errors, reserved ids). New root ban `<disallow pkg="td.level"/>` with allows in `balance`, `ui.hud` and six files of `td`. Two stale Javadocs fixed. Hand-offs: `PathProgress.getProgression()` should say it is a fraction of the mob's own path (written nowhere now: do at the five-method step or close-out); redundant per-package `td.level` bans can go; optional `td.world` ban for `wave` with a `Wave` allow. I fixed the stale pointer in the run-jtd `PreviewEnemy`. No test touched. Reports `Package_32U.md`, `Package_32C.md` |
| 33 | close-out | me | - | | | |

## How I integrate (recipe, after a context summary)

**Since 17: `integrate.sh <base> <agent id> <nn>`** (baseline directory) cherry-picks a branch commit by commit without its
`PACKAGE-<nn>-HANDOVER.md` and saves the delegate's report from the session's subagent log into `reports/`. Then verify,
`check.sh`, the marks, the tools compile (`art.sh` compiles run-jtd; `DpsProbe` by `javac` into the scratchpad).

Tools are in the session scratchpad `tools\` with copies in `C:/Users/juras/dev/jtd-quality-baseline/` (`check.sh`,
`balance.sh`, `art.sh`, `resolve_deletions.py`). A delegate's branch is `worktree-agent-<agent id>`; its report arrives
as a message, and a follow-up goes by SendMessage to that agent id (one follow-up per package, rule 7).

1. `git status` clean, then cherry-pick each commit of `<base>..<branch>` in order. A conflict in
   `checkstyle-debts.xml` is adjacent deletions: `python resolve_deletions.py checkstyle-debts.xml`, `git add`,
   `git -c core.editor=true cherry-pick --continue`. Never run verify in a half-finished cherry-pick.
2. `mvn -q verify`, then `mvn -q spotless:check checkstyle:check` if the tests failed on a timeout.
3. `check.sh <before> HEAD` and read the removed assertion lines; compare moved tests by name and assert block.
4. By mark: H = harness (three loadouts; allocation always, timings only when nothing else runs); B =
   `balance.sh <baseline>/checkb` then `diff -rq <baseline>/balance <baseline>/checkb/balance`; P =
   `art.sh <baseline>/check` then `cmp` every `art/*.png` and `scene.png` with the baseline's. `art.sh` also compiles
   the run-jtd tools: fix their call sites myself when an API they call moved.
5. Record the row here, commit. Every delegate prompt starts with `git reset --hard <main HEAD>`, carries the load
   procedure for verify, and names what the other running delegates touch.

## Rule 6 checks (do them for every package, before recording it as integrated)

`check.sh <from> <to>` (scratchpad `tools\`, copy in the baseline directory): changes to the debts file, the import
map, `checkstyle.xml`, `pom.xml`; `TODO.md` entries; the test diff's removed and changed assertion lines, read. A
report's claim that a deleted test's rule is covered elsewhere is checked by finding that other test.

Done for 01-07, 10, 12, 13 (07, 10, 06, 13 after the fact, on 2026-11-28, prompted by a review note): every claim
held. 07's two changed expected values are the deleted kinds' own (`charge 60` → the file's sunder payload;
`mark=spent` gone from the trace line); its eight deleted tests were the kinds' own, and `HitResolutionTest` does
hold `aGuaranteedCritIsNeverDodged` and `periodicDamageNeverCrits...`. 06's eighteen moved tests keep their names
and expectations (asserted on values instead of text columns; two gained an assert). 13 only added tests.

## What each coming package must be told (from the delegates' reports, reviewed 2026-11-28)

Every delegate's full report is kept as `C:/Users/juras/dev/jtd-quality-baseline/reports/Package_<nn>.md` (taken from the
session's subagent logs). Paste the relevant report section into a prompt rather than this short form. Package 16's
report is not there yet: copy it when it arrives.

**17 (tower 5, 5b)**
- Tests (from 01): 52 sites use a typed `TowerFixtures` factory, mostly `AbstractTowerTest` and the leaf tests reading
  the leaf's own queries, `dealDamage` and `stats()`; they are the ones the base class's removal moves. The 50
  `tower(Type, ...)` sites follow `TowerFactory.createTower`. A constructor change edits only the seven typed
  factories. `td.fixtures.FakeTower` extends `AbstractTower` and states the five `TowerSheetContent` answers itself.
- Fight state (from 08): fields `endFight` never reset were left outside the `*Fight` holders on purpose, so play is
  unchanged: Cinder `streamStats`, `streamEndedAt`; Pulse `shadow`; Sniper `lastShot`, `firedAt`; Seeker `quietSince`,
  `fightingSince`; Aura `stirredAt`; Mortar `blastMarks`, `firedAt`. Seeker's `endFight` fills the nest after
  `ready()`. The locks in `OwnedMechanics` and `TowerRoster` are documented and kept (a compare-and-set would build a
  renewal's mechanics twice).
- Sheet (from 14): `LiveSheet` takes the shot counters as values, a statuses-and-shots part can hand them over;
  `isPassive()` is read only by `TowerStatCatalogueTest.aPassiveTowersNodesCarryNoProcsOrHitBonuses` and overridden by
  `AuraTower`; a `SheetHeading` is built per `inspect()` for Aura, Mortar and Sniper.
- Narrow enemy types, if its files pass by: the full list is section 6 of `Package_15.md`. Beyond the short form
  below: `dealPeriodicDamage` can take `HitTaker`; `ProcPayload`'s dispel and shield-break also need
  `HealthReadout.isDead`; `EffectStatus` also for `BlightHex`, `DoomHex`, `HexLedger`, `HexKeeper`; `HealthReadout` for
  `HighestHealthSelector`, `LowestHealthSelector`; `PathProgress` for `SoonestOutSelector`,
  `FurthestAlongPathSelector`, `GroupAheadSelector`; `TargetEligibility` for `InRangeTargetQuery`,
  `BeyondRadiusTargetQuery`, `WithEffectTargetQuery`.

**20 (tests 2-3)**
- `FakeEnemyMob`'s overrides by interface (from 15): `HitTaker`: `takeHit`, `critFactorFor`, `armorAndPlating`.
  `EffectTaker`: `applyEffect`, `holdStacks`, `breakShield`, `dispelRestoratives`. `EffectStatus`: `hasEffect`,
  `effectStacks`. `HeldEffects`: `activeEffects`, `activeEffectKinds`. `HealthReadout`: `getHealth`,
  `getMaxHealthPoints`, `getHealthFraction`, `damageTaken`, `isDead`. `EnemyPosition`: `getX`, `getY`, `positionAfter`,
  `getBodyScale`. `PathProgress`: `getProgression`, `pathShare`, `distanceToExit`, `getSpeed`. `TargetEligibility`:
  `validTarget`, `isHidden`, `taunts`, `leadsAllies`. `SelfSupport`: `appliesEffects`, `regenerates`. `EnemyWalk`:
  `getRank`, `fate`, `livesOnLeak`, `getBounty`, `entryOrdinal`, `walkedWithin`. `EnemyMob`: `doTick`, `accept`,
  `isInactive`, `inspect`. `FakeAbilityContext` also implements `AbilityActions`.
- `TargetSelector.selectFrom(List<EnemyMob>)` pins every selector test to a whole mob until it changes.
- `FakeGameHost` and `CapturedLog` are in `td.fixtures` (05). No fake implements `Projectile` (04).

**21 (tests 4-5)**
- Phase 5 is decided (ADR 0032, written): seal `Projectile`, delete `ProjectileVisitor` and the two `accept`s, switch in
  `ProjectileFrameBuilder`; keep the other two visitors; delete the `TODO.md` entry. From 20: `GameWorldTest.sellingATowerRemovesItAndClearsItsCell`
  is a subset of `TowerRosterTest.sellingATowerRefundsCreditsAndClearsItsCell`.
- From 20, rules with no unit test that could be tested on values (design notes, not 21's work; for the final report):
  td.enemy freeze meter, daze, Exposed, shield before armor, hurt speed past a shield; td.effect soulfire past a burn
  immunity; td.wave the round summary; td.tower the copy surcharge, entry order before a build, a passive tower reaching no walk.
- No caller in `src/main` (checked on `main` at `f6381e0b`): `DamageMix.dominant()`, `StatModifiers.scaledBy(float)`,
  `Effect.damagePerTick()` (only `EffectTest`), `PlayRecord`'s `topKinds` (only `TowerWorkTallyTest`),
  `GameKey.singlesTierOf` (no caller at all; ui), `isPassive()` (see 17).
- Known untested, each with the delegate's reason: `TowerJudge.roles/closest/profile/tier/stage/clusters` across
  towers (06); `LevelLifecycle` (18: thread wiring, and the EDT test extension lives in `td.ui`); the Beacon's wave
  reset (08: what decides something needs a built-in node); a heal-immune mob under Backlash (09: decides nothing).
  PIT survivors left in `td.stat`, `td.damage`, `td.economy` have their reasons in 13's commit bodies.

**22 (tower 7)**: the paid unlock is in `BenchBuilds.candidates`. `.claude/skills/tower-retune/DpsProbe.java` names
`BenchLane.treeOf`, `BenchBuilds.STRATEGY_ONLY`, `BenchScenarios.Scenario` and is not compiled by `mvn verify`: the
delegate keeps it compiling, and I compile it after integrating (also after 29 and 30).

**23 (leaves into their packages)**: `TowerSheetContent`, `AttackRows`, `SheetHeading`, `FightReadout` are public
already; `InspectedStats`/`InspectedUpgrades` were package-private (16 replaces them). `HexCaster`, `HexKeeper`,
`HexSpec`, `HexJump` are public only because `SplashTower` sits in `td.tower`. In the import map `sniper` shares the
leaves' regex block. The Checkstyle `testOnly` rule names the seven tower classes.

**24 (ui 1-2)**, besides the hand-offs below
- From 17: frame builders and panels still take `Tower`; they can take `TowerPosition`/`TowerReach`/`TowerAppearance`
  (frame builders), `SheetSource`/`TowerRefunds` (info panel), `UpgradeHolder`/`UpgradeOffers`/`UpgradeBuyer` (upgrade panel,
  `UpgradeNodeState`, `UpgradeOffer`, `UpgradeHover`). **Trap:** `TowerSpriteFrameBuilder.bodyLookOf` is overloaded on `Tower`
  and on three kinds; a call with the wrong variable compiles and recurses inside the visitor: rename the kind overloads.
  The selection rule exists twice (`td.ui.TowerSelection`, `DevControls.selectedTower`); one home would be `CellHighlight`.
  `UpgradeOffers.offeredUpgrades(GameWorld)` ignores its parameter (7 main call sites in td, td.balance, td.ui).
- Paying ui 1.2 (`GameBoard`, `PanelTowerSelector` off `TowerDefense`) also deletes `<allow class="td.TowerDefense"/>`
  under `ui` in the import map and closes `TODO.md`'s "The outside layer is one cycle".
- What is left in `TowerDefense` for the key work: `dispatchShortcut`, `phaseOf`, `modifiersOf`, `keyOf`,
  `onFrameKey*` (AWT to `KeyInterpreter` values). 10 kept `GameKey` in `td.ui` with its own `KeyInterpreter.Key` and
  an exhaustive switch, because `GameKey` holds AWT key codes and the chips.
- Per-frame lambdas the frame build makes today: one per hunting Sniper in `TowerEffectFrameBuilder.laser` (08), one
  in `EnemySelection.resolve` (09).
- `DefinedEnemyMob` keeps read-only forwarders only `td.ui` calls (`getPrevX/Y`, `getDrawScale`, `getFacingRadians`,
  `lastIce`, `effectFullness`, `healingPerSecond`, `shieldGauge`, `archetype`, `inDaylight`); `cellSize()` is public
  since 19. `PanelDev implements td.dev.CellReadout` (18).
- `td/ui/CLAUDE.md`'s `requestRender` line is already fixed (18's follow-up); it names `LoopDriver`,
  `GameScreen.showVoiceOf`, `GameScreen.repaintBoard`, `TowerDefense.paintBoard`, `TowerDefense.repaintPublishedFrame`.

**25-27 (ui 3-5)**: `TowerTermPictograms`' Spark row holds its path literally since the Charge pictogram went (07);
`Palette.STATUS_MARKER_CHARGED` stays because `TermLooks` uses it for two live terms. 07 dropped "marked" from the
red hue row of `docs/UI.md` section 6, reading it as the Mark marker: 27 confirms that reading.

**29 (rename)**: rename the Checkstyle `testOnly` pattern and the seven typed `TowerFixtures` factories with the
classes (01). The save tests read `GameSaveText.FORMAT`, so the bump edits only the constant (03). The tower-retune
skill names `TowerSheet.isRival`; its `DpsProbe.java` and the run-jtd tools must compile afterwards.

**30 (balance 5-6)**: from 17: `RunRecorder`, `SearchingPlayer`, `Turn`, `TowerWorkTally` and the bench can take `DamageReadout`, `UpgradeHolder`, `UpgradeBuyer`, `TowerIdentity`/`TowerPosition`; `TowerHitListener.landed` keeps `Tower`. Also: `RunRecorder` `fanOut` debt; 15 edited two call expressions in it (`moments()`); it can take
- From 21 (section 6 of `Package_21.md`): only `Rules.standard()` is built in production (its withers and the playtest
  knobs are test-only); `LevelPlay.saveBefore` and play from a save are reached only from `LevelPlayTest`; no report reads
  `PlayRecord.Watch.towers`. Decide by ADR 0025: delete, or keep as a seam and say why.

`HeldEffects` (`activeEffectKinds`), and `ProbeRig` can take `HitTaker`. `SearchingPlayer.Limits` still carries a
boolean (11 did not have the file). To delete `engine.debugGrantCredits`, `BoardSurvey`, the bench,
`PerformanceHarness` and `GameEngineTest` would call `engine.getGameWorld().economy().apply(EconomyDelta.credits(n))`.

**31 (rule files: tower, effect, enemy)**: `td/tower/pulse/CLAUDE.md` line 7 says `HitReceiver.holdStacks` (the narrow
name is `EffectTaker`). Effect: "Adding a kind" names the two families; `Effect.ice()` is a plain forward. Enemy:
15 already rewrote the parts list and the `BodyArchetype` step in `td/enemy/CLAUDE.md`.

**32 (rule files: ui, content, foundations, engine)**: the `dev` block in the import map is narrower than
`engine.md` asked (no allow of `td` exact; nothing in `td.dev` imports it). `RoundState`'s hash collections were left
on purpose (temporaries copied into immutable sets that only answer membership; `GameSaveText` sorts). ADRs 0005,
0022 and 0030 name moved things (`TowerDefense.stopLoopThen`, the `TurretAim` allow): dated records, left as they are.
One `@SuppressWarnings("unchecked")` stays on `StatModifiers.none()` with its reason.

**Nobody's yet**: `EnemyWalk`'s `wideInterface` debt line (splits into settlement and reach; production code in
`td.enemy`, in no package's steps). Decide when 20 is planned: a small extra package, or left with its reason.

**Close-out (33)**: remove the `wt-prev` worktree; delete the scratch directory `C:/Users/juras/AppData/Local/Temp/claude/wp11` (11's stage runs) and
the `wt-base` worktree. Delegates' design answers for the final report are in section 7 of each report.

## Open hand-offs

- From 24: the selection rule still exists twice (`td.ui.TowerSelection`, `DevControls.selectedTower`; home `CellHighlight`:
  touches `td.dev`, `td.cell`: 32 or left). `td.enemy.EnemySelection.resolve` makes a lambda per frame (enemy; left).
  The frame builders reach `DefinedEnemyMob` through a non-capturing `accept` for `getPrevX/Y`, `getFacingRadians`,
  `archetype`: a part answering the interpolated position would remove it. `TowerFoundations.mortarMouth`/`mortarPump`
  return `double[]` (26). `TowerDefense` fanOut 39 of 30: what is left is wiring; 28 (`PanelDev` split, packages) or left.

- From 30: `TowerRoster.addHitListener`/`TowerHitListener` have no listener left but a test lambda (a dead channel in
  `td.tower`; delete in the last tower pass, 31). `PlaytestRules` `bountyPercent`, `spawnSpacingPercent`, `clearBonusPercent` are
  set only by `GameEngineTest` (td.world; 32 or left). `docs/quality/engine.md` still names `debugGrantCredits`.

- From 21, to 23b (no caller in `src/main`; delete with their tests unless a seam): `LowestHealthSelector`, `Reach.withQuery`/
  `widenedBy`, `UpgradeRemoval.paid`, `TowerHits.potencyOfHit`, `TowerUse.allUnused`, `VolleySpec.isVolley`, `PulseSpec.deepToll`,
  `SniperShot.withBonusDamage`, `UpgradeState.countInTier`, `Proc.onCrit`; `HitCondition` records `FreshTarget`, `FocusAtLeast`,
  `TargetRankAtLeast`, `TargetHealthBelow`, `BeyondRangeShare`; `HitScaling.PerRangeShare`/`PerStackOf`; eight `TowerModifiers`
  factories (`rangePercent`, `buffDuration`, `minimumRange`, `projectileSize`, `chainLoad`, `payloadLoad`, `heavyLoad`, `nukeLoad`);
  `AttackProfile.withGlancingPenetration`/`withCritsPierceShields` (mechanics no content uses: these are content-ready
  mechanics, **ask before deleting: for the user's list**). `UpgradeTree.withCluster`/`withFork`/`withTiers` are test-only now.

- From 20, to 23b (what pins `FakeEnemyMob` to the whole mob): `TargetSelector.selectFrom(List<EnemyMob>)` and
  `TargetQuery.matching` returning `List<EnemyMob>` (need a generic bound); `HitContext.target`/`AttackOutcome.target` record
  components (`HitCondition` reads three parts); `ProcPayload.run(Optional<EnemyMob>)`; `SniperMechanic.shape`, `ShotResult`,
  `ShotChain`, `AimFocus.lock`; `HexLedger`/`HexEvent`; `td.projectile.MissileGuide` (`keeps`, `retarget`, `land`).

- From 17, nobody's yet: `BuffEmitter.xpSharedWith` has only its default (a dead channel `ExperienceAwarder` still calls):
  give to 23b. `TowerRecord.paid` is not read by `restore`; splitting it needs `GameRestorer` changed (engine; 32 or left).

- From 19: `DisruptionAura.radius` (td.stat; Jamming's ring, `AbilityText.jam`) is still pixels divided by the cell
  size (foundations, package 32 or nobody). Several radii are not round cells (3.125, 4.6875: authored for 40 px
  cells): content work, not ours.

- **Not given to 16 (too large already): narrowing td.tower's parameter types to the enemy's narrow interfaces**
  (15's list above). Give it to 17 only if 17 passes through those files anyway; otherwise an extra small package
  after 17 and before 23 (td.tower must be free), or record it as left.

- From 15, to the tower packages (16/17; the whole list is section 6 of `reports/Package_15.md`; in short): `HitTaker`
  for `ProbeRig`, Cinder's meltdown, `AbstractTower.critFactorFor` reads; `EffectTaker` for `PulseTower.holdStacks`,
  `ProcPayload` dispel/shield-break, `ZoneOwner.applyEffect`; `EffectStatus` for `HitCondition`, `ProcCondition`,
  `HitScaling`, `WithEffectTargetQuery`, `PreferringSelector`, `FrozenLedger`, the hexes; `HeldEffects` for `HexKeeper`
  and the `activeEffect` reads; `HealthReadout` for `ExecuteThreshold`, health selectors, `Spotlight`, `HexLedger`,
  `TagLedger`; `EnemyPosition` for `NearestSelector`, `WithinRange`, `InWedgeTargetQuery`, `Bolt`, `PathLine`;
  `PathProgress` for the path selectors; `TargetEligibility` for the range queries; `SelfSupport` for `BacklashHex`.
  `TargetSelector.selectFrom(List<EnemyMob>)` pins selectors to `EnemyMob`.
- From 15, to tests phase 2 (package 20): `FakeEnemyMob` overrides by interface (listed above); `EnemyWalk` splits into
  settlement (`getBounty`, `getRank`, `fate`, `livesOnLeak`) and reach (`entryOrdinal`, `walkedWithin`).

- From 18, to ui (package 24): to pay `TowerDefense`'s `fanOut`, give `KeyInterpreter` a key type visible to both `td`
  and `td.ui` (`GameKey` without AWT key codes, below both, with `Modifiers` and `Shortcut`), then a `td.ui` keyboard
  router takes the AWT side. `GameBoard`, `PanelTowerSelector` still hold `TowerDefense` (ui 1.2).
- Live pass (user), from 18's second part: board clicks (select, build, build short of cash, empty ground inspects an
  enemy, no stale enemy text after deselecting); dev panel Clicked/Pointer readout; tooltips on header, console, dev
  panel, shop; dev chips hide when the window loses focus with Alt held; window sizes on menu and game, title with
  version; won/lost overlays; level voice colour on panel titles. **The live `Driver` reaches the window by
  reflection and was repaired blind (`7bb03140`: `driver.gameTime`, `screen.dev()`, the level list): its first run
  is its test.**

- From 08, to 14/16: `AuraTower` is exactly at 600 lines; `MortarTower`, `SplashTower` still over. `AuraFight`'s
  `held`, `reveals`, `inLight`, `arcs` are separate volatiles: whether the frame builder needs one snapshot is open.
  `tower.md` step 1.5 can be struck.

- From 09, to effect (package 31 or nobody): one retime method on `Effect` that scales a pool's fuel and any other
  kind's time would let admission make one call; `Effect.java` is at its 600-line limit.
- From 18: `engine.debugGrantCredits` is used by `td.balance` (see 30 above). The two stale names it reported
  (`td/ui/CLAUDE.md`'s `requestRender`, the `Driver.java` comment) are already fixed on `main`.
- Live pass (user), from 18: level start, fast double-click on two level cards, back to menu through the confirm and
  Cancel restoring speed, restart wave from button/key/overlay, every speed button and key, pause during and between
  waves, dev panel step and nudge, save and load from the dev panel, dev panel open/close growing the window and
  staying on screen, inspection and board painting right after a level start.

- `enumSwitchDefault` debts to pay: `MortarTower`, `SeekerTower` (tower packages 14/16); `EnemyFrameBuilder`, `GroundArt`,
  `Java2DFrameRenderer`, `TowerFoundations`, `AsciiBoardRenderer` (ui packages 24-27); `TowerDefense` (18).
- From 10, to ui (package 24): `td.ui.GameKey.singlesTierOf(char)` has no caller; delete it and its import.
- From 13: `DamageMix.dominant()` and `StatModifiers.scaledBy(float)` have no caller in `src/main` (tests phase 4.1, package 21).
- From 06: `docs/quality/balance.md` phase 1 finding about `TowerSheet.SUPPORT` is wrong (note at close-out);
  `ARCHITECTURE.md` could name the judge.
- Live pass (user), keys from 10: menu digit starts a level; in play digits buy singles, tower letters place, Esc
  cancels, Space/P pause or send, D/F/G speeds, Del sells; with a question open every game key does nothing; level
  over: M, Z, Esc only; dev panel with a field focused: Alt chips, Ctrl+Shift+D, its shortcuts; unfocused window: none.

- From 12, to content phase 5 (package 32): `td/level/CLAUDE.md` "Defaults are `LevelDefinition`'s constants" is false
  (literals inside `of()`).

- From 04, to the tower module (package 08): callers of `TurretAim.angleTo`/`normalizeRadians` (`AbstractTower`,
  `SonarSweep`) use `td.path.Bearing.between`/`normalized`; delete the two delegating statics.
- From 04, to engine phase 6 (package 18): `GameEngine.markUnbuildableCells` local `HashSet<Point>` → `LinkedHashSet`.
- From 04: vacuous assertion in `GameEngineTest.restartingAWave...SameLuck` (given to package 10).
- From 02, to enemy phase 2 (package 09): `DefinedEnemyMob` picks `isFuelPool() ? withFuelScaledBy : withDurationScaledBy`;
  `withDurationScaledBy` now switches on the family, so admission can make one call.
- From 02, to effect phase 5 (package 31): "Adding a kind" says a new dynamics family joins `Shares` or `OneClock`.

- From 05, to the tower module (give to package 08 or 16): a public entry point in `td.tower.splash` for keeping
  hexes with no tower, so `td.dev.DevHexCaster` stops implementing `HexCaster` and using `HexKeeper`, `HexSpec`,
  `HexJump`. Suggested: a class built from `(EnemyRegistry, scale, AttackProfile shadowAttack)` with
  `record(EnemyMob, EffectKind)` and `doTick()`; caller `td.dev.DevControls`.
- Live pass (user): dev panel selection row, effect/buff grant fields, spawn box, report line; header speed
  buttons (`PanelDev` takes `td.dev.DevControls`, `PanelHeader.showSpeed` takes `td.util.TickSpeed`).

- From 03, to the engine side (not scheduled; a design note): a save with two tower lines on one cell reads, and
  `GameEngine.restore` reports the second as not rebuilt. Refusing it in the text would be the engine's decision.
- From 03: a leaked or bonus round at or past `wave` is not refused by `GameSaveText.read` (does not load as
  another game). Left as is.

## Decisions
- **Visitor or sealed type (my decision 1), 2026-11-29, ADR 0032.** `EnemyMob` keeps its visitor (`FakeEnemyMob` earns its
  place), a tower's kind keeps `TowerVisitor` (`FakeTower` is a kind; its debts line stays, wide by shape), `Projectile` is
  sealed (no fake, two classes, one frame builder). Package 21 carries out the Projectile part and closes the `TODO.md` entry.

- **Read of 17 before anything builds on it (my decision 2), 2026-11-29.** No class in `td.tower` extends another. A kind's
  constructor names five to nine collaborators and never the tower. Every new interface has at most five methods and is
  named for a consumer. One reservation, accepted: `ComposedTower` reaches its parts through `TowerAssembly`
  (`made.parts().published()`), which is how it stays under thirty types while answering all of `Tower`; the chains go
  when the UI and balance consumers take a part or a narrow interface instead of `Tower` (24, 30). Extra package 23b
  pays the kinds' own limits after they sit in their packages.


- **Read of 14 and 15 before 16 (my decision 2), 2026-11-28.** 14: the inspector's parts are 50-150 lines, each one
  sentence; nothing forwards on the base except `inspect()` and the queries the UI already called. The private inner
  `AbstractTower.Inspected` (two views, nine one-liners) and `focusPart` are stand-ins for the parts phase 4 extracts:
  16 must replace the views with the real parts and delete it. Good enough to build on once the allocation is back.
  15: the narrow interfaces are along consumers and the wide names only extend; `moments()` is handed out. The mob
  still forwards motion and health queries because its interfaces ask them: its follow-up is working on that and it
  does not block 16, which touches no enemy file.

- **`RandomPlayInvariantTest.randomPlayKeepsTheRules[1]` is load-flaky, not broken.** It has a 5 s limit and took
  4.9 s at the starting commit under delegate load (3.8-9.5 s across runs, same spread on `main`). Measured side by
  side in a worktree of `62e19d5b` kept at `C:/Users/juras/dev/jtd-quality-baseline/wt-base` (remove it at
  close-out: `git worktree remove`). A verify that fails only there while delegates run counts as green and is
  confirmed at the next quiet moment. For the final report: the test sits at its limit.

- **H checks while delegates run.** A delegate is always running, so the harness is run right after each
  integration and judged on allocation (stable) and budget; a time over budget or a fifth worse is rerun, and the
  full three-loadout timing is taken again at each stage end with nothing running.
- **Accepted 02's deviation** (two sealed dynamics families instead of fifteen default methods): the interface
  limit forced it, and a new variant still fails to compile at every question.

## For the user (goes to the top of the final report)

- A sold tower's zones stay on the ground and keep their slows and reveals but deal no damage (a removed tower lands no hit). It was so before the cleanup too (`AbstractTower.landHit` at `62e19d5b`); the zone rule file said "the credit is simply dropped", which was false and is deleted. Whether a sold tower's fire should keep burning is a gameplay decision.
- `GameScreen` sets the system look-and-feel although every control paints itself; dropping the call may move pixels on some OS (package 32 ui left it).

- The zones loadout's paint stays over its budget (about 11 ms of 10 on a quiet machine). Package 25 profiled it: nothing
  more can be kept between frames without changing pixels. Closing it is a look decision, written in the `TODO.md` entry:
  shrink an ending Flare disc in steps, or keep a payload ground's still layer and accept slightly different pixels.

- Package 30 changed balance sheets on purpose (the round tables now count a cheap build with the free bonus of a
  tier the round has opened): 19 cells of the rounds table moved, the Aerie's verdict lost round 6, and the proposed
  tier I gates moved for the Mortar (20→10), the Aerie and the Obelisk (60→30). No price or game number changed. The
  paused Scorcher retune reads these sheets: its next step should start from a fresh pipeline run.
- Package 30 deleted the play recorder's per-tower and per-effect watch (`PlayRecord.Watch`): no report had read it
  since the old balance report was retired. If a tool of yours outside the repository read it, it is in history before `4e8cf94d`.

- IntelliJ's whole-project *Unused declaration* inspection was not run (delegates work in worktrees the IDE does not
  see); package 21 swept by script instead. `TODO.md` holds the recipe.
- Mechanics that exist with no content using them (hit conditions, hit scalings, `TowerModifiers` factories, two
  `AttackProfile` options, `LowestHealthSelector`): listed in `reports/Package_21.md` section 6. Deleting them is a
  content decision; they were left.

- Package 19 changed one figure a player sees: an enemy ability's reach in the wave-preview tooltip (it was divided
  by the preview strip's cell size, so it disagreed with the inspector; now both show the same cells). Nothing in
  play changes.
- Package 03 fixed a save defect: a save text stating a fact twice, or with words past a line's fields, or
  `xp+=NaN`, used to load silently as another game; it is now refused.
- `RandomPlayInvariantTest.randomPlayKeepsTheRules[1]` sits at its 5 s limit (4.9 s on the starting commit under
  load): it fails whenever the machine is busy.

- One live `run-jtd` pass at the end: keys, the dev panel and its shortcuts, level start, restart and return
  to menu, the Upgrades panel.
- Saves made before package 29 will no longer load.
