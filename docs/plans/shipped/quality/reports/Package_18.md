## WP18 report: docs/quality/engine.md phases 5 and 6

Phase 5's named extractions and phase 6 are done, in five commits. `GameEngine`'s `fanOut` line and `TowerDefense`'s `enumSwitchDefault` line are gone. `TowerDefense` still owes `fileLength` (881 lines) and `fanOut` (76 types), so both lines stay. The last `mvn verify` failed only on the known `RandomPlayInvariantTest[1]` timeout; Spotless and Checkstyle pass (section 8).

### 1. Branch and commits
Branch `worktree-agent-ad0172e86e1869833`, base 8d739bcc. `git log --oneline 8d739bcc..HEAD`:
```
d1b5fa41 Read Optionals through map and ifPresent in the engine's package and the dev controls
3b2fce77 Build a level's live state in LevelBuilder, out of the engine
2ff1e410 Move the dev panel's window fit to the dev panel's side
24d4d1e3 Move the transport out of the window into TransportControl
a4fa2995 Move the level lifecycle out of the window into LevelLifecycle
```

### 2. Phases and steps
- **5, level lifecycle: done (a4fa2995).** `LevelLifecycle` owns `stopLoopThen`, `start` and `rebuildThen`. The window keeps what each change shows. Root `CLAUDE.md` Threading (two lines) and `TODO.md` now name `LevelLifecycle.rebuildThen` and `LevelLifecycle.stopLoopThen`.
- **5, transport: done (24d4d1e3).** `TransportControl` takes speed, pause, play, step and nudge. That includes the calls from `KeyCommand.Act.PAUSE` and `Play(speed)`, the header's buttons and the dev panel's step and nudge.
- **5, dev panel placement: done (2ff1e410).** `td.ui.DevPanelPlacement` takes the window fit and keep-on-screen. `toggleDevPanel` stays in `TowerDefense`, because it owns the focus and the cell grid.
- **5, `GameEngine` fan-out: done, but not the way the document says (3b2fce77, reason in the commit body).**
  - The document says the dev requests should leave next. Skip and jump write the engine's own round, wave flag and checkpoint on the tick, so the engine must keep them (ADR 0019).
  - Moving their queue out would only swap one type for another. `debugGrantCredits` is one economy call, used by `td.balance`.
  - So I took level building out instead: `LevelBuilder`. Those types leave with it, and the engine now passes at 30 or fewer.
- **6, small ones: done (d1b5fa41).**
  - The unbuildable path cells are gathered in a `LinkedHashSet` / `SequencedSet`, in scan order.
  - The unused `origin` is removed from `DevEffects.Inputs` and `DevEffects.enemyEffects`, and from its callers in `DevControls` and `DevEffectsTest`.
  - The `isPresent`/`get` pairs in `DevControls` (3), `DevSession` (3), `TowerPlacement` (1, by splitting out a private `build`) and `TowerDefense` (`OptionalInt` in `requestRestartWave`) are now Optional reads.
  - The null checks on `latestFrame` (now an `Optional<RenderFrame>`) and `currentLevel` (now an `Optional<LevelDefinition>`) are gone.
  - **`RoundState`: left unchanged on purpose.** Each hash collection is a temporary copied into an immutable set or map that only answers `contains` / `getOrDefault`. `GameSaveText` sorts both when writing a save.
  - **The `debug*` methods:** decided as above.
- **6, Threading read: done.** Every type and method root `CLAUDE.md` Threading names exists and owns what its line says. No change was needed beyond the two renamed lines.

### 3. Debts
- **Deleted from `checkstyle-debts.xml`:**
  - `fanOut` for `td/GameEngine.java`.
  - `enumSwitchDefault` for `td/TowerDefense.java`. It was already met: the one remaining `default` is in `phaseOf`, which switches over qualified `KeyEvent` int constants, and the rule doesn't count those.
- **Not deleted:**
  - `checkstyle-imports.xml`: nothing.
  - `TODO.md`: no entry deleted (one line renamed).
  - `checkstyle.xml`: no limit lowered.
- **Still blocked:**
  - **`TowerDefense` `fileLength`:** 881 lines against a limit of 600.
  - **`TowerDefense` `fanOut`:** 76 types against a limit of 30.
  - **What is left in the class besides building:**
    - key translation and running commands: `dispatchShortcut`, `phaseOf`, `keyContext`, both `run` methods, `onFrameKey*`, `modifiersOf`, `keyOf`;
    - board pointer routing: `onBoardClicked`, `onBoardMouseMoved`, `showEnemyInspection`;
    - the frame hand-off: `doGameTick`, `buildAndPublishFrame`, `repaintPublishedFrame`, `reportRoundChange`, `paintBoard`;
    - the confirm questions: `ask`, `askToAbandonLevel`, `requestRestartWave`;
    - what each level change shows: `installLevel`, `showMenu`, `clearBoardUi`;
    - `initComponents`, about 105 lines.
  - Phase 5 names none of these. They are the next extractions, and the AWT ones need a home in `td.ui` or a map decision. I did not compress anything to make the numbers.

### 4. Classes
New:
- **`td.LevelLifecycle` (84 lines):** starts and stops the game loop around every level change, so a level is installed or rebuilt only while no tick runs. It takes the loop and an EDT `Executor`, and has no AWT imports.
- **`td.TransportControl` (88 lines):** the game's pace, meaning what speed, pause, a step and a nudge do, and the speed pause resumes at. It is handed callbacks (`Consumer<TickSpeed>`, `Runnable`, `BooleanSupplier`).
- **`td.ui.DevPanelPlacement` (76 lines):** makes room in the window for the open dev panel, gives it back on close, and keeps the window on screen. The saved size is an `Optional`, not a null.
- **`td.LevelBuilder` (89 lines):** builds the `LoadedLevel` a definition describes: the catalogue, the paths and waves, and the grid with path cells unbuildable.

Deleted: none.

| | Before | After |
|---|---|---|
| `TowerDefense.java` lines | 991 | 881 |
| `TowerDefense` fan-out | 79 | 76 |
| `GameEngine.java` lines | 588 | 526 |
| `GameEngine` fan-out | 32 | ≤30 (passes without its line; exact count not printed) |

### 5. Tests
- **Added `td.TransportControlTest` (6 tests, plain values).** Pause during a wave pauses and sends nothing. Pause between waves plays on at the last speed and sends the wave. Pause while paused resumes the last speed. Play sends a wave only when one waits. Resuming at a paused speed uses the last played speed. A step pauses and runs one tick. These are harm under ADR 0025: what pause means decides what the game does.
- **Rewritten:** `DevEffectsTest` only lost the origin argument; no expected value changed.
- **Not added:** a test for `LevelLifecycle`. That is thread wiring, and testing it would mean moving the EDT test extension out of `td.ui`.

### 6. Hand-offs and the live pass
Hand-offs:
- **`td/ui/CLAUDE.md`** (ui module) names `TowerDefense.requestRender`, which doesn't exist; the container repaint is in `repaintPublishedFrame`. The other names it uses (`showVoiceOf`, `paintBoard`, `repaintPublishedFrame`) still exist in `TowerDefense`.
- **`.claude/skills/run-jtd/Driver.java:804`**: a comment names `TowerDefense.stopLoopThen`; it should say `LevelLifecycle.stopLoopThen`.
- **ADRs 0005 and 0022** name `TowerDefense.stopLoopThen` / `TowerDefense.rebuildThen`. They are decision records, so I left them.
- **`td.balance`** (`BoardSurvey`, `TowerBench`) calls `engine.debugGrantCredits`. To delete that method, balance would call `engine.getGameWorld().economy().apply(EconomyDelta.credits(n))`, and so would `PerformanceHarness` and `GameEngineTest`.
- **Merge risk in `DevControls`:** I changed the lines around `applyEffectToEnemy` (split into `applyToSelectedEnemy`), and the `this.hexCaster.record` lines now sit inside the new method. The agent replacing `DevHexCaster` may get a conflict at that hunk.
- **`GameBoard` and `PanelTowerSelector`** still hold `TowerDefense` (ui.md phase 1.2); untouched.

The live pass should try:
- Starting a level, a fast double-click on two level cards (the later one must install), and starting a level again from the dev panel.
- Back to menu: through the confirm while playing, Cancel restoring the speed, and straight back once the level is won or lost.
- Restart wave from the header button, the key and the overlay's play-again. After confirming from paused, the game must play on at the last speed played.
- Every speed button and key, pause during a wave (pauses), and pause between waves (sends the wave at the last speed). The dev panel's step pauses and runs one tick, and its nudge changes speed with the ticks-per-second readout in step.
- Save and load from the dev panel.
- Opening and closing the dev panel with ctrl+shift+d: the window grows and shrinks back, stays on screen when moved near the bottom edge or resized while open, and the size resets on level start and on the menu.
- The tower and enemy inspection, and the board painting after a level start (the last frame is now an `Optional`).

### 7. Surprises and thread changes
- **Thread changes: none.**
  - `stopLoopThen` keeps its `assertEventDispatchThread` entry assert, `GameLoop.stop()` still runs on the `game-lifecycle` thread, and `rebuildThen` is still the one stop-then-rebuild path.
  - The EDT hop is now an injected `Executor` (`SwingUtilities::invokeLater`), so `td` imports no Swing.
  - **One reorder:** `installLevel` now sets the speed before `lifecycle.start()` marks the level loaded. The header gets the same values either way, because right after `loadLevel` the outcome is PLAYING and there is no checkpoint.
- **`DevPanelPlacement` is a new file in `td.ui`.** The document says "to the dev panel's side", and a Swing class in `td` would have needed a new file allowance in the import map.
- The `enumSwitchDefault` debt for `TowerDefense` was already paid before I started.

### 8. Last `mvn verify`
At d1b5fa41 (all changes):
- 2063 tests, 0 failures, 1 error: `RandomPlayInvariantTest.randomPlayKeepsTheRules[1]` timed out at 6.6 s against its 5 s limit.
- Re-run alone, it still only timed out (15.8 s for the class).
- `mvn -q spotless:check checkstyle:check` exited 0.
- Per the instructions I treat this as green. Earlier in the package that test timed out the same way on the first commit. Once `BuiltInLevelCatalogEngineTest` also timed out, during the full verify for 2ff1e410, and passed when re-run alone.
- 24d4d1e3's verify was fully green.


=====NEXT REPORT=====

## WP18 follow-up report: the rest of `TowerDefense`

`TowerDefense.java`'s `fileLength` line is gone; its `fanOut` line stays. The window now knows 48 types (limit 30); about 17 of them are the AWT key-event translation, which the layer map leaves no other place for (section 3). This covers only what changed since my last report.

### 1. Branch and commits
Branch `worktree-agent-ad0172e86e1869833`. `git log --oneline 8d739bcc..HEAD`:
```
1186e988 Pay TowerDefense's fileLength debt
370c52c5 Give GameScreen the tooltip layer, the window's deactivation and the level's end
d2ed3267 Read the game's version in AppVersion
b7549ce0 Hand the key runner the screen's calls as records of callbacks
283120e5 Build the window's panels and cards in GameScreen
45260a01 Run key commands in KeyCommandRunner and ask the level's questions from LevelQuestions
d601c122 Move what a board click and a pointer move mean into BoardPointer
a9624d63 Move the loop's tick and render pulses out of the window into LoopDriver
d1b5fa41 Read Optionals through map and ifPresent in the engine's package and the dev controls
3b2fce77 Build a level's live state in LevelBuilder, out of the engine
2ff1e410 Move the dev panel's window fit to the dev panel's side
24d4d1e3 Move the transport out of the window into TransportControl
a4fa2995 Move the level lifecycle out of the window into LevelLifecycle
```
New since the last report: a9624d63 through 1186e988.

### 2. Steps
**Step 1, frame hand-off (a9624d63): done.**
- `td.LoopDriver<F>` builds the `GameLoop` on its two pulses: the tick (`doGameTick` plus the tick's round report) and the render pulse (`buildAndPublishFrame` plus the requests' round report).
- It owns the published frame behind one `volatile`, read through one accessor, `frame()`, and the volatile tick time.
- It reports to the EDT through a `Reactions` record of callbacks the window hands it.
- The frame type is a type parameter because `td` may not import `td.ui`; the window holds a `LoopDriver<RenderFrame>`.
- **Per-frame allocation is lower than before:**
  - The frame is stored as a nullable volatile and read as an `Optional`. This removes the `Optional.of` wrapper per frame build that I had added in d1b5fa41. It is a deliberate exception to "absence is never null", with the reason in the commit body.
  - The round report no longer allocates a capturing lambda per tick or per frame.
  - The frame-published callback is a stored `Runnable`, not a fresh method reference each frame.
- The window keeps `paintBoard` and `repaintPublishedFrame`, which reads `driver.frame()`.

**Step 2, board pointer routing (d601c122): done.**
- `td.BoardPointer` takes board pixels.
  - A click builds the tower being placed or selects the tower on the cell. On an empty cell while not placing, it asks for the enemy there.
  - A move moves the placing ghost and updates the dev panel's cell readout.
  - It holds the "a click asked for an enemy" flag (`isInspectingEnemy` / `forgetEnemy`).
- The window's listeners keep the level-loaded check, the focus and the deselection, and pass x and y.
- The dev panel's readout is a new `td.dev.CellReadout` interface (3 methods). `PanelDev` implements it, so the pointer is handed the panel as that narrow type.

**Step 3, key commands and questions (45260a01, then b7549ce0): done.**
- `td.KeyCommandRunner` takes a `KeyCommand` and runs it. Transport commands go to `TransportControl`, cancelling placing goes to the engine, and the rest go through three records of screen calls (`LevelKeys`, `DevKeys`, `ShopKeys`; b7549ce0 replaced the two anonymous-class interfaces with them). It also builds the `KeyContext` (`context(levelSelectShowing, questionOpen)`).
- `td.ui.LevelQuestions` asks the abandon-level and restart-wave questions over the board. It pauses while one is open and restores the speed on Cancel.
- The window keeps the rule of when each question may be asked (`requestReturnToMenu`, `requestRestartWave`).
- **`phaseOf` stayed in the window**, together with `modifiersOf`, `keyOf`, `onFrameKey*` and `dispatchShortcut`. `phaseOf` reads `KeyEvent` ids, and its result is a `KeyInterpreter` value, so it is part of the AWT-to-`td` translation that only the window can see both sides of.

**Step 4, building (283120e5, then 370c52c5): done, because the count needed it.**
- `td.ui.GameScreen` does what `initComponents` did:
  - sets the look-and-feel;
  - builds both cards, the board panel and its mouse listeners, with the same constraints and the same order of adding;
  - shows a card and sizes the window for each (the size constants moved with it);
  - hands out the panels and has `showVoiceOf`.
- 370c52c5 gave it the `TooltipLayer` (set on the console, header and dev panel as before), the window-deactivation listener that hides the dev chips, and the won/lost display (`showLevelEnded`).
- Counts at 283120e5: 776 → 619 lines, 70 → 53 types.

**Not in the brief, added to get the length under 600: `td.AppVersion` (d2ed3267).**
- It reads the version from `version.properties`. `Main` and the window title use it.
- A side effect: `Main` no longer initialises the window's class (which creates a `KeyStroke`) just to log the version.

### 3. Debts
- **Deleted from `checkstyle-debts.xml`:** `fileLength` for `td/TowerDefense.java` (1186e988).
- **Not deleted:** `fanOut` for `td/TowerDefense.java`. The window knows 48 types against a limit of 30.
- **Why I stopped there:**
  - About 17 of the 48 are the key-event translation: `KeyStroke`, `KeyboardFocusManager`, `InputEvent`, `KeyAdapter`, `KeyEvent`, `GameKey`, `KeyInterpreter` with its `Key`, `Modifiers`, `Phase` and `Shortcut`, `KeyContext`, `BooleanSupplier`, and `KeyCommandRunner` with its three records.
  - That code has to name AWT and `td.ui.GameKey` on one side and `td.KeyInterpreter`'s inputs on the other.
  - Under the import map, only `TowerDefense.java` may import both: `td` may not import `td.ui` or AWT, and `td.ui` may not import `td` except `TowerDefense`.
  - `GameKey` cannot move below both, because it uses `java.awt.event.KeyEvent` codes.
  - Splitting it out within the rules would mean a nested class in this file. That only dodges the metric, so I didn't.
  - Without that group the window would be at about 31.
- **What would unblock it (a hand-off, see 6):** give `KeyInterpreter` an AWT-free key type that `td.ui` can also see. Then the AWT translation can move to a `td.ui` class that hands plain values to callbacks.
- **What is left in the window:** the constructor's wiring, the key translation, `installLevel`, `showMenu`, `clearBoardUi`, `toggleDevPanel`, `repaintPublishedFrame`, `syncTransportButtons`, `updateInfo`, the questions' gating, and `GameHost` / `EconomyListener`.
- Nothing changed in `checkstyle-imports.xml`, `TODO.md` or `checkstyle.xml`.

### 4. Classes created (since the last report)
| Class | Job | Lines |
|---|---|---|
| `td.LoopDriver` | runs the loop's tick and render pulses and publishes the frame | 131 |
| `td.BoardPointer` | what a click or move at a board pixel means | 92 |
| `td.dev.CellReadout` | the dev panel's cell readout | 12 |
| `td.KeyCommandRunner` | runs a key command and builds the key context | 115 |
| `td.ui.LevelQuestions` | asks the abandon and restart questions | 88 |
| `td.ui.GameScreen` | builds and lays out the window's panels and cards | 273 |
| `td.AppVersion` | reads the version | 30 |

No classes deleted.

`TowerDefense`, line count and fan-out at each step:

| After | Lines | Types |
|---|---|---|
| my last report | 881 | 76 |
| steps 1–3 | 776 | 70 |
| `GameScreen` | 619 | 53 |
| records and `AppVersion` | 566 | 51 |
| now | 538 | 48 |

### 5. Tests
- **Added `td.BoardPointerTest` (3 tests).** A click on nothing while not placing asks for the enemy there. A click that builds ends placing and selects the tower without asking for an enemy. A click short of cash keeps placing and asks for no enemy. This rule decides what the player sees selected and had no test (ADR 0025).
- **No other tests.** The runner, `LoopDriver`, `LevelQuestions` and `GameScreen` are wiring; `KeyInterpreterTest` already covers what a key means.

### 6. Hand-offs and the live pass
Hand-offs:
- **td.ui edits beyond call expressions.** `PanelDev` now `implements td.dev.CellReadout` (one line plus three `@Override`s). `td/ui/CLAUDE.md` now names `LoopDriver` (as the publisher), `GameScreen.showVoiceOf` and `GameScreen.repaintBoard`. The old `TowerDefense.requestRender` line was already false. It still names `TowerDefense.paintBoard` and `TowerDefense.repaintPublishedFrame`, which both still exist.
- **ui.md / foundations, to pay the `fanOut` debt:** give `KeyInterpreter` a key type visible to both `td` and `td.ui`, for example `GameKey` without AWT key codes moved below both, with `Modifiers` and `Shortcut` beside it. Then a `td.ui` keyboard router can take the AWT side.
- **ui.md 1.2 (unchanged):** `GameBoard` and `PanelTowerSelector` still hold `TowerDefense`.

Additions to the live-pass list:
- **Board clicks:**
  - selecting a tower;
  - building, including short of cash (the shop sheet and ghost stay);
  - clicking empty ground to inspect an enemy, and that stale enemy text never comes back after deselecting.
- **Readout and pointer:** the dev panel's Clicked/Pointer readout, including clearing it when the pointer leaves the board.
- **Tooltips:** on the header, console, dev panel and shop.
- **Window and keys:**
  - the dev chips hide when the window loses focus while Alt is held;
  - every key command (place tower, singles, sell, Esc cancel, menu, restart, pause and speeds, ctrl+shift+d, dev shortcuts with a dev field focused);
  - the window's sizes on menu and game, and the window title with the version.
- **Questions:** abandon and restart, including Cancel restoring the speed.
- **Board look:**
  - the won and lost overlays stacked over the board;
  - the board repaint while overlays show;
  - the level's voice colour on the panel titles.

### 7. Surprises and thread changes
- **Thread ownership is unchanged.** `LoopDriver` runs on the game loop as the window's methods did. Every EDT hop still goes through `SwingUtilities::invokeLater`, now as an injected `Executor`.
- **Small order changes, none observable as far as I can see:**
  - `driver.reset()` zeroes the tick time where the frame was cleared, earlier in `installLevel`, with the loop stopped.
  - The header, console and overlays are now built after the `GameBoard`, still before the look-and-feel is set.
  - The frame's key listener is added after the panels exist.
  - The tooltip layer and the window listener are created inside `GameScreen`, before the dev session is built.
  - The board pixel is computed before the level-loaded check; `boardPixelAt` is pure.
  - Listener sets, the components they are on, and the order components are added to containers are unchanged.

### 8. Verify
On the tree of the final commit:
- `mvn -q verify "-Dtest=!RandomPlayInvariantTest" -Dsurefire.failIfNoSpecifiedTests=false` exited 0: Spotless, Checkstyle and every other test class passed.
- `RandomPlayInvariantTest` run alone timed out once at 5.76 s against its 5 s limit, then passed on the next run (6 tests, 0 errors).
