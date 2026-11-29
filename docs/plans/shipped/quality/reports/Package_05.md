## Report: work package 05 (engine.md phases 1 and 2)

**1. Branch and commits**
Branch `worktree-agent-ac1e9cfb64b9bb703`, based on e5553fc4. `git log --oneline e5553fc4..HEAD`:
```
c3187354 Move TickSpeed to td.util and let the harness count buildable cells
2072b70d Move the dev controls into their own package
```

**2. Phases**
- **Phase 1 (`td.dev`): done**, in one commit. The steps can't be split: the move and the map change have to land together, and DESIGN.md wants a new package's row in the same commit.
  - **1.1:** six classes moved with `git mv`. None of them used anything package-private in `GameEngine`; they only call `GameWorld`'s public API. So no engine method changed, and the commit body says so.
  - **1.2:** `DevSession` stays in `td`. It drives `GameEngine` and builds on `PanelDev`, so in `td.ui` it would need `td`, and in `td.dev` it would need `td.ui`. Its `<file name="DevSession">` block is unchanged.
  - **1.3:** the map gains a new `dev` block that contains only `<allow pkg="td.dev"/>`. On purpose, it does not get the allow of `td` (exact) that the document offers: nothing in `td.dev` imports `td`, so the bans it inherits (`td.ui`, `td.balance`, `td` exact) stay in force. That makes it narrower than the document asked; reopen it only if a later dev request needs the engine. Under `ui`, `<allow pkg="td" exact-match="true"/>` became `<allow pkg="td.dev"/>` plus `<allow class="td.TowerDefense"/>`, and for that one commit `<allow class="td.TickSpeed"/>`.
  - **1.4:** half done. `DevEffects` uses `BlightHex.SLOW_PER_TICK`, which is already a public constant, so I kept it. `DevHexCaster` implements `HexCaster` and uses `HexKeeper`, `HexSpec` and `HexJump`. That needs a new entry point in `td.tower.splash`, so I did not write it (hand-off below).
  - **1.5:** the `dev` row is in DESIGN.md §2's table and the "outside" node of its layer diagram. Root CLAUDE.md "Packages" has `dev` (the Packages paragraph was also re-wrapped). ARCHITECTURE.md §8 now names `td.dev`, and `DevSession` for the wave and save commands.
- **Phase 2: done.**
  - **TickSpeed:** moved to `td.util` (it depends only on `TickRate`), and its single-class allow is deleted. `TickAccumulator` stays in `td` because only `GameLoop` uses it.
  - **BoardSurvey:** the harness only asked it how many buildable cells a level has. That is now a 14-line private `PerformanceHarness.buildableCells(LevelDefinition)`: a throwaway engine, `loadLevel`, then the same `grid.at(x,y).buildable()` loop. `BoardSurvey` stays in `td.balance`, unchanged: its reach and coverage are how the headless players size up a board.
  - The harness's `<allow pkg="td.balance"/>` is deleted.
  - Harness run once per loadout to check the header only (timings ignored): "The Amber Hive", Towers 186 (default), 50 (`zones`), 181 (`beacons`). Same as before.

**3. Debt lines**
- `checkstyle-imports.xml`, lines deleted:
  - under `ui`, `<allow pkg="td" exact-match="true"/>` (replaced by `td.dev` plus one single-class allow)
  - `<allow class="td.TickSpeed"/>`
  - `<allow pkg="td.balance"/>` in the `PerformanceHarness|ProfileRecording` block
- Still blocked: `<allow class="td.TowerDefense"/>` under `ui`, which waits on ui.md phase 1.2 (`GameBoard`, `PanelTowerSelector`).
- `checkstyle-debts.xml`: no lines deleted. This module's lines are `TowerDefense` and `GameEngine` fileLength and fanOut, which phases 3 to 5 pay.
- `checkstyle.xml`: no limits changed.
- `TODO.md`: "The outside layer is one cycle" is shrunk, not deleted. Its Where is now only `GameBoard`/`PanelTowerSelector` → `td.TowerDefense`, and its Approach points to ui.md phase 1.

**4. Classes**
- No new production classes.
- Moved to `td.dev`, contents unchanged except the package line:

| Class | Lines |
|---|---|
| `DevControls` | 380 |
| `DevEffects` | 286 |
| `DevField` | 48 |
| `DevHexCaster` | 61 |
| `DevJammer` | 45 |
| `DevSelection` | 29 |

- `td.TickSpeed` → `td.util.TickSpeed` (37 lines).
- Test classes moved:
  - `td.DevControlsTest` and `td.DevEffectsTest` → `td.dev`
  - `td.TickSpeedTest` → `td.util`
  - `td.FakeGameHost` → `td.fixtures.FakeGameHost`, made public with public `newBoundEngine` (needed by a second package now)
  - `td.CapturedLog` → `td.fixtures.CapturedLog`, with a public constructor and `atLevel`
- Other files edited for imports only: `BuiltInLevelCatalogEngineTest`, `EngineThreadingTest`, `GameEngineTest`, `GameLoopTest`, `TickAccumulatorTest`, `PanelHeaderTest`, `DevFieldSlotsTest`.

**5. Tests:** none added, deleted or rewritten. Only moves and import changes; no expected value changed.

**6. Hand-offs**
- **tower.md (td.tower.splash):**
  - Needed: one public entry point for keeping hexes with no tower, so `td.dev.DevHexCaster` stops implementing `HexCaster` and using `HexKeeper`, `HexSpec` and `HexJump`.
  - Suggested shape: a public class in `td.tower.splash`, built as `new X(EnemyRegistry enemies, FloatUnaryOperator cellsToPixels /* or int scale */, AttackProfile shadowAttack)`. Its methods would be:
    - `void record(EnemyMob enemy, EffectKind kind)`: what `DevHexCaster.record` does now, i.e. `enemy.activeEffect(kind)` → `keeper.record(enemy, kind, effect.authoredDurationTicks())`
    - `void doTick()`: `keeper.doTick(HexSpec.bare())`, with no jump and shadow hits dealt as `attack.asShadow()`
  - Caller: `td.dev.DevControls`, which today builds `new DevHexCaster(world, attack)` and calls `record` in `applyEffectToEnemy` and `doTick` in `doTick`.
  - `DevEffects`' `BlightHex.SLOW_PER_TICK` can stay; it is a public constant.
- **Live `run-jtd` pass (orchestrator).** Swing wiring that moved:
  - `PanelDev` now takes `td.dev.DevControls` in `setGameWorld`. Check the dev panel's whole selection row, effect and buff grant fields (`DevFieldSlots`), spawn box preview and spawn, and report line.
  - `PanelHeader.showSpeed` takes `td.util.TickSpeed`. Check pause, play, fast and super-fast buttons and speed nudging.
  - Nothing in `TowerDefense` or `DevSession` changed except imports.
  - The run-jtd tools (`EffectCommand.java` imports were updated) compile with javac, built into the scratchpad, not the skill folder.

**7. Surprises and decisions**
- `sed -i` in Git Bash turned CRLF files into LF, and Spotless rejected them. I fixed that with a Python edit that keeps CRLF. A `grep -c $'\r$'` check had falsely reported LF.
- Moving `DevControlsTest` needed `FakeGameHost` and `CapturedLog` from another package. Following CLAUDE.md ("in `td.fixtures` once a second package needs it"), I moved both rather than leave the test in `td`.
- My first commit attempt committed only the renames, because a `git add` pathspec failed. I amended my own unpushed commit to include the content. The amended tree is exactly what passed `mvn verify`.

**8. Last `mvn verify`:** passed (no ERROR or FAIL) on the tree of c3187354, run just before that commit.