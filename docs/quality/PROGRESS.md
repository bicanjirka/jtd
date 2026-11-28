# Quality run: progress

The orchestrator's memory (`ORCHESTRATION.md`, rule 9). Reread this and `ORCHESTRATION.md` after every context
summary before doing anything else.

## Standing instructions from the user (2026-11-28)

- Models: Opus for every package except **16, 17 and 28, which go to Fable** (28 was agreed as Opus; the user
  changed it). All at medium effort, each in its own worktree (`isolation: worktree`).
- At most three delegates at once. Integrate by `git cherry-pick <base>..<branch>`, one delegate at a time.
- No push, no merge commits, no rewriting commits on `main`, no commit footer. Stage own files by name.
- The user allowed up to **nine** delegates at once from 18:33 until 19:03 (2026-11-28); after that, three again.
  Dependencies and "Excl." marks still hold; timing tests are re-run alone before a failure is believed.
- Carry on through all seven stages; stop only for what `ORCHESTRATION.md` says needs the user.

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

Tags: `quality-stage-1` at `e9b0799f`, `quality-stage-2` at `ad7fe561` (2026-11-28 20:47; verify green, balance sheets
identical, art sheets identical at 07; harness allocation unchanged, timings still owed a quiet run).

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
| 16 | tower 4 | F | running (base `a7e63967`) | worktree-agent-a24156e4eeb63e871 | | told: replace `Inspected` views with the real parts; alloc may be measured; no sheet may move |
| 17 | tower 5, 5b | F | - | | | |
| 18 | engine 5-6 | O | integrated (partial: one line left) | worktree-agent-ad0172e86e1869833 | 13 commits, last `c04ff896` | Debts −3 (`TowerDefense` length and enum default, `GameEngine` fanOut). **Left: `TowerDefense` fanOut, 48 types of 30** after the one follow-up: ~17 are the AWT key translation, which only this file may hold under the import map (needs an AWT-free key type both `td` and `td.ui` see; handed to package 24). New: `LevelLifecycle`, `TransportControl`, `LevelBuilder`, `LoopDriver<F>` (frame behind one nullable volatile, deliberate, no per-frame wrapper), `BoardPointer`, `KeyCommandRunner`, `AppVersion`, `td.dev.CellReadout`, `td.ui.GameScreen`, `LevelQuestions`, `DevPanelPlacement`. +9 tests. `TowerDefense` 991→538 lines, `GameEngine` 588→526. Dev requests stay on the engine (ADR 0019) |
| 19 | enemy 5-6 | O | integrated, B ok and P ok (all sheets and pictures identical at `6ba4fd1f`) | worktree-agent-a01008788ab68e7cc | `b22cb2b3`→ main 2 commits, last `6ba4fd1f` | TODO −1 (radii in pixels). `Affix` 7 switches → 1, numbers per affix in its own constant, `RankValues` (25 lines). `RadiusTarget`/`SupportAura` hold cells; every built-in radius divides exactly at 32 px. No test value changed. **One shown figure changed:** the wave-preview strip's tooltip showed an ability's reach divided by the strip's own cell size (a wrong figure); it now shows the true cells, as the inspector does. Level call sites done here (strike `content.md`'s hand-off) |
| 20 | tests 2-3 | O | - | | | |
| 21 | tests 4-5 | O | - | | | |
| 22 | tower 7 | O | - | | | |
| 23 | tower 6.1-6.2 | O | - | | | |
| 24 | ui 1-2 | O | - | | | |
| 25 | ui 3 | O | - | | | |
| 26 | ui 4 | O | - | | | |
| 27 | ui 5 | O | - | | | |
| 28 | ui 6 | F | - | | | |
| 29 | tower 6.3 (rename) | O | - | | | |
| 30 | balance 5-6 | O | - | | | |
| 31 | rule files: tower, effect, enemy | O | - | | | |
| 32 | rule files: ui, content, foundations, engine | O | - | | | |
| 33 | close-out | me | - | | | |

## How I integrate (recipe, after a context summary)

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

## Open hand-offs

- From 19: `DisruptionAura.radius` (td.stat; Jamming's ring, `AbilityText.jam`) is still pixels divided by the cell
  size (foundations, package 32 or nobody). Several radii are not round cells (3.125, 4.6875: authored for 40 px
  cells): content work, not ours.

- **Not given to 16 (too large already): narrowing td.tower's parameter types to the enemy's narrow interfaces**
  (15's list above). Give it to 17 only if 17 passes through those files anyway; otherwise an extra small package
  after 17 and before 23 (td.tower must be free), or record it as left.

- From 15, to the tower packages (16/17, give them the list in its report, kept in the transcript; in short): `HitTaker`
  for `ProbeRig`, Cinder's meltdown, `AbstractTower.critFactorFor` reads; `EffectTaker` for `PulseTower.holdStacks`,
  `ProcPayload` dispel/shield-break, `ZoneOwner.applyEffect`; `EffectStatus` for `HitCondition`, `ProcCondition`,
  `HitScaling`, `WithEffectTargetQuery`, `PreferringSelector`, `FrozenLedger`, the hexes; `HeldEffects` for `HexKeeper`
  and the `activeEffect` reads; `HealthReadout` for `ExecuteThreshold`, health selectors, `Spotlight`, `HexLedger`,
  `TagLedger`; `EnemyPosition` for `NearestSelector`, `WithinRange`, `InWedgeTargetQuery`, `Bolt`, `PathLine`;
  `PathProgress` for the path selectors; `TargetEligibility` for the range queries; `SelfSupport` for `BacklashHex`.
  `TargetSelector.selectFrom(List<EnemyMob>)` pins selectors to `EnemyMob`.
- From 15, to tests phase 2 (package 20): `FakeEnemyMob` overrides by interface (in its report); `EnemyWalk` splits into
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
- From 18: `td/ui/CLAUDE.md` names `TowerDefense.requestRender` (ui phase 1.4, package 24); `Driver.java:804` comment
  names `TowerDefense.stopLoopThen` (now `LevelLifecycle`); `engine.debugGrantCredits` is used by `td.balance`.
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
