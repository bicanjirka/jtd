## Work package 10 report (engine.md phases 3 and 4)

Both phases are committed. The last `mvn verify` on HEAD passed (exit 0).

**1. Branch and log.** Branch `worktree-agent-a0061cdc30ca2a457`, base d1b3c985.
```
cb7fafe8 Take what a key means out of TowerDefense into KeyInterpreter
ea510f34 Take restoring a game out of GameEngine into GameRestorer
1b6f3f7f Make the wave restart test buy a tower it then checks is gone
```

**2. Phases**
- **Test repair first (1b6f3f7f): done.** The test now plays on `LevelFixtures.levelWith(CHECKPOINT_WAVES, 100_000).withStartingLives(1_000)`, through a new overload `engineAfterAWave(seed, level)`. It buys the tower with `placeTower`, which throws if nothing was built, and asserts plainly that the tower is gone after the restart. The invariant is unchanged: the restart equals the save before sending, the same luck replays and the checkpoint is kept. With the purchase really happening, the test passes, so restart has no defect here.
- **Phase 3 (ea510f34): done.** Restoring moved out of `GameEngine` into a new `GameRestorer` in `td`, which returns what it could not rebuild as `RestoreProblem` values.
  - **What stays in `GameEngine`:** the level and wave checks with their messages, the teardown, the round, the seed, the checkpoint and `clearBoard`. The "Loaded before wave N, but K not rebuilt: ..." line is still built and logged under the `td.GameEngine` logger, so it reads exactly as before.
  - **Where the wording is:** each problem record words its own item with the old text. The engine joins them with "; ".
  - **Public API:** `restore`, `restartWave` and `save` still return what they did, so `LevelPlay` and `TowerDefense` are untouched.
  - **Imports:** `Magazine` and `MortarTower` left `GameEngine`, as did `MagazineLoad`, `RoundHistory`, `TowerSave`, `TowerRecord`, `UpgradeNode` and `PlaytestRules`.
  - **Rule fixes in moved code:** two `isEmpty()`-then-`get()` reads were rewritten, one in `restartWave` and one in the upgrade rebuild.
- **Phase 4 (cb7fafe8): done.** A new `KeyInterpreter` in `td` takes a key, its modifiers and a `KeyContext`, and returns a `KeyCommand` value.
  - **What stays in `TowerDefense`:** the `KeyAdapter`, the `KeyEventDispatcher`, reading each `KeyEvent` into those values, and running the command.
  - **Where `GameKey` went (your either/or):** it stays in `td.ui`, and the mapping takes its own `KeyInterpreter.Key`. `TowerDefense` translates with an exhaustive switch, so a new `GameKey` fails to compile until it is mapped.
  - **Why:** moving `GameKey` below would either take AWT key codes into a headless package or split the codes from the chips. It would also mean editing `td.ui` call sites (`ConfirmPopup.answersTo`). The layer map stays unchanged this way: `KeyInterpreter` sits under the root bans on AWT, Swing and `td.ui`.
  - **The key × state → command table** is in the commit body. Behaviour is the same for every key in every state.

**3. Debt lines**
- Deleted from `checkstyle-debts.xml`: `<suppress id="fileLength" files="[\\/]td[\\/]GameEngine\.java$"/>`.
- Not deleted: `fanOut` for `GameEngine.java`. Checkstyle still says "This class knows 32 other types (limit 30)". Per the doc, the dev requests leave in phase 5.
- No change to `checkstyle-imports.xml`, `TODO.md` or the limits in `checkstyle.xml`.

**4. Classes**

| Class (all in `td`) | Lines | Job |
|---|---|---|
| `GameRestorer` | 139 | Turns the board into a `GameSave` and puts one back (towers, magazines, economy, damage tally), returning what it could not rebuild. |
| `RestoreProblem` | 63 | A sealed set of records (`OffTheBoard`, `CellTaken`, `CellUnbuildable`, `NoSuchUpgrade`, `UpgradeNotOnOffer`, `MagazineNotLoaded`), each one part of a save that could not be put back. |
| `KeyInterpreter` | 124 | Says what a key means in the current state of play, with nested `Key`, `Shortcut`, `Phase` and `Modifiers`. |
| `KeyCommand` | 43 | The command a key asks for: an `Act` enum plus `StartLevel`, `BuySingles`, `PlaceTower` and `Play`. |
| `KeyContext` | 19 | The state of play a key's meaning depends on: menu showing, level none/playing/over, question open, placing. |

- Nothing was deleted or moved.
- `GameEngine.java`: 678 → 588 lines.
- `TowerDefense.java`: 991 → 991 lines. The routing logic left, but the `KeyEvent`-to-value translation and the command runner took its place.
- `TowerDefense`'s fan-out (still suppressed) went up by about ten types (the key types). Phase 5 should know this.

**5. Tests**
- **Rewritten:** `GameEngineTest.restartingAWavePutsBackTheGameAsItWasSentAndReplaysTheSameLuck`. It was vacuous; it now proves restart (harm: money and towers).
- **Added:** `KeyInterpreterTest`, 11 tests on plain values (ADR 0025: the mapping decides what the game does). They cover:
  - every key with a question open;
  - once the level is over: menu, restart and Esc still work, the rest do nothing, and typed keys buy and place nothing;
  - Esc with and without a placement;
  - transport keys while placing;
  - digits and every tower's key;
  - a typed key on the menu;
  - Alt, Ctrl and Meta chords;
  - the dev panel's Alt show, hide and swallow;
  - the Ctrl+Shift+D toggle (press only, focused window only);
  - other keys offered to the dev panel.
- **Not covered:** "between waves" has no row of its own. The mapping does not know about waves; pause-or-play-and-send is decided in `pausePressed`, which is transport and phase 5.
- The `GameEngineTest` save and restore tests are unchanged and pass.

**6. Hand-offs**
- **ui:** `td.ui.GameKey.singlesTierOf(char)` has no caller now; the digit rule lives in `KeyInterpreter.typed`. Delete it and its `OptionalInt` import.
- **engine phase 5:** `GameEngine` fan-out is still 32. Also, `KeyCommand.Act.PAUSE` and `Play(speed)` still call `TowerDefense.pausePressed()` and `playAt()`, which the header buttons share; the transport extraction takes those.
- **Live pass** (not run, per instructions). Try:
  - On the menu: a digit starts a level, and an Alt or Ctrl letter does not.
  - In play: a digit buys singles for the selected tower; each tower's letter starts placing; Esc cancels a placement; Space and P pause, or play on and send the wave between waves; D, F and G play at each speed; Del sells.
  - With a question open (after M or Z): every game key does nothing, and Enter or Esc answer the popup.
  - Once the level is won or lost: M, Z and Esc still work; Space, D, F, G, Del and typed keys do nothing.
  - With the dev panel open and a text field focused: holding Alt shows the chips and releasing hides them, Ctrl+Shift+D closes the panel, and the dev panel's own shortcuts still run.
  - With the window unfocused: no shortcut fires.

**7. Surprises and decisions**
- `RandomPlayInvariantTest.randomPlayKeepsTheRules[1]` times out at 5 s under the machine's load. It does so on base 1b6f3f7f as well, and passes when re-run alone. My changes do not reach it.
- **Problem wording:** the doc's "wording kept where it is shown" was read as: the summary line stays in `GameEngine`, and each problem record words its own item. A switch in the engine would have added six types to its fan-out.
- **Command shape:** `KeyCommand` mixes an enum and records in one sealed type, matched with qualified enum labels. This was chosen to keep `TowerDefense`'s fan-out down.
- **`KeyContext`:** it has 4 components, with level as a none/playing/over enum, so it needs no factory under the 5+ rule.
- **`doPlace(type.ordinal())`:** this is the same index the old loop over `Type.values()` passed.
- **Tick and frame path:** nothing was added on it. The restorer runs only under `rebuildThen`, and the key code runs on the EDT per key event.

**8. Last `mvn verify`:** passed (exit 0) on cb7fafe8.