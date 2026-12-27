# Quality work: `td` (engine, loop, frame, dev controls) and `td.world`

> **Finished on 2026-11-29 (tag `quality-done`); a record of that work, not today's state.** The rules that bind are in the root `CLAUDE.md`,
> `docs/DESIGN.md` and `checkstyle.xml`; what is still open is in `TODO.md`. `checkstyle-debts.xml`, cited here with lines, is empty since.

## Open (2026-11-29, after the run)

Every phase was carried out. One line its "Done" asks for is still in `checkstyle-debts.xml`: `TowerDefense` `fanOut` (39 types of 30); what is left is wiring. The live pass its "Done" asks for was not made: it is the user's (`PROGRESS.md`, "For the user").

For one agent. Read [`README.md`](README.md) §6 (the contract) first; it applies to every phase here.

**Scope:** the 17 files directly in `td` (3,800 lines) and `td.world` (6 files, 450 lines); 210 tests in 3,800
lines, 121 of them in `GameEngineTest`.
**Starts:** at once. [`ui.md`](ui.md) waits for phases 1 and 2.
**Read first:** root `CLAUDE.md` ("Boundaries", "Threading"), ADRs 0002, 0005, 0007, 0019, 0021, 0022, 0023, 0030,
`TODO.md` "A command queue would make the simulation a true single writer" (a decision not to act, with its
trigger: leave it).
**Harness:** phases 3 and 4 touch the tick and the frame hand-off.
**Live check:** phases 1, 2 and 5 move Swing wiring. One `jtd-run` pass after the last of them: keys, the dev
panel's shortcuts, level start, restart and return to menu.

## What is wrong

### The outside layer is a cycle

`td` imports `td.ui` (the frame builds the panels), `td.ui` imports `td` (five files), `td` imports `td.balance`
(`PerformanceHarness` uses `BoardSurvey`) and `td.balance` imports `td` (the engine). `checkstyle-imports.xml`
has to allow `td.ui` and `td.balance` to import `td`. `TODO.md`, "The outside layer is one cycle".

The edges that close it, all from this module:

| Edge | From | Why it exists |
|---|---|---|
| `td.ui -> td.DevControls`, `DevEffects`, `DevSelection`, `DevField` | `PanelDev`, `DevFieldSlots` | the dev controls sit beside the engine |
| `td.ui -> td.TickSpeed` | `PanelHeader` | a value of the loop sits beside the loop |
| `td.ui -> td.TowerDefense` | `GameBoard`, `PanelTowerSelector` | two panels hold the frame (`ui.md` phase 1) |
| `td -> td.balance.BoardSurvey` | `PerformanceHarness` | the harness borrows a balance tool to find the fullest board |

### Seven dev classes share the engine's package

`DevControls`, `DevEffects`, `DevField`, `DevHexCaster`, `DevJammer`, `DevSelection`, `DevSession`: 980 lines
beside `GameEngine`, with package-private access to it. `DevEffects` and `DevHexCaster` import the Burst's
internals (`td.tower.splash.BlightHex`, `HexCaster`, `HexJump`, `HexKeeper`, `HexSpec`), so the engine's package
depends on one tower's parts.

### `TowerDefense` is "wiring, never rules", in 990 lines

60 methods, 13 mutable fields, 67 collaborating types. Besides building the frame it holds:

| Job | Lines | Methods |
|---|---|---|
| Level lifecycle | 322-481, 504-509, 587-600 | `startSelectedLevel`, `stopLoopThen`, `installLevel`, `returnToMenu`, `restartWave`, `rebuildThen`, `restoreGame`, `restartLevel` |
| Key routing | 566-586, 781-847, 974-990 | `dispatchShortcut`, `keyTyped`, `gameKeyPressed`, `playKeyPressed`, `onFrameKey*` |
| Board pointer routing | 715-780 | `onBoardClicked`, `onBoardMouseMoved`, `showEnemyInspection` |
| Transport | 671-688, 954-973 | `setSpeed`, `syncTransportButtons`, `playAt`, `pausePressed` |
| Dev panel placement | 510-565 | `toggleDevPanel`, `fitDevPanel`, `keepOnScreen` |
| Frame hand-off | 264-321, 689-698 | `doGameTick`, `buildAndPublishFrame`, `repaintPublishedFrame`, `paintBoard` |
| Building components | 848-953 | `initComponents`, 105 lines |

Key routing is the one with rules in it: which key does what in which state is input semantics, and root
`CLAUDE.md` puts input semantics in the engine. It also cannot be tested where it is (`DESIGN.md` §12).

### `GameEngine` rebuilds a game from a save itself

681 lines, 49 methods. Lines 475-624 (150 lines) are `save`, `saveOf`, `checkpoint`, `restartWave`, `restore`,
`reload`, `towerOn`, `rebuild`: taking a `GameSave` apart, building towers, re-buying nodes, reloading a magazine
(it imports `td.tower.mortar.Magazine` for that), and wording what could not be rebuilt. `DESIGN.md` §3, fan-out:
"a coordinator ... should decide and delegate, not compute".

### Smaller

- `GameEngine.markUnbuildableCells` iterates a `HashSet<Point>` (line 243). The result does not depend on the
  order (it marks cells), but the rule in root `CLAUDE.md` is about what the simulation iterates: use the union
  in a fixed order or say in one line why order cannot matter.
- 8 `isPresent`/`get` pairs (`DevControls` 5, `TowerDefense` 2, `TowerPlacement` 1); 6 null checks in
  `TowerDefense` on its own fields.
- `RoundState` uses three hash collections: check which are iterated.
- `debugGrantCredits` and the other `debug*`/`request*` cheats on `GameEngine`: once the dev controls have a
  package, check which of them the engine must own (a request the tick consumes, ADR 0019) and which are the
  dev controls' own work.
- `GameEngineTest` is 2,219 lines. Root `CLAUDE.md`: a rule "gets a test there only for wiring its unit test
  cannot see". `tests.md` phase 4 audits it; do not reorganise it here.

`td.world` is in good shape: `GameWorld` is 200 lines and hands out, `LoadedLevel` is one snapshot,
`PlaytestRules`' six `volatile` fields are independent settings, which the threading rules allow.

## Target shape

```mermaid
flowchart TB
    ui[td.ui] --> dev[td.dev<br/>DevControls, DevEffects, DevSelection, ...]
    ui --> engine
    frame[td.TowerDefense<br/>builds and wires] --> ui
    frame --> engine[td: GameEngine, GameLoop, TowerPlacement]
    frame --> dev
    dev --> engine
    engine --> world[td.world]
    balance[td.balance] --> engine
```

- `td.ui` imports no class of `td`'s own package; the map says so.
- The engine's package holds the engine, the loop, placement and the frame. Nothing in it knows a tower's parts.
- `TowerDefense` and `GameEngine` each lose jobs to small collaborators they hold and delegate to, until
  neither is over the length limit or knows more than thirty types (67 and 38 today). Not by compressing.

## Phases

### Phase 1. `td.dev`

1. Move `DevControls`, `DevEffects`, `DevField`, `DevHexCaster`, `DevJammer`, `DevSelection` to `td.dev`. What
   they reached in `GameEngine` package-privately becomes a named public method, or better, a request the tick
   consumes (ADR 0019); list each in the commit body.
2. `DevSession` builds a `PanelDev`: it is wiring, so it stays with the frame or moves to `td.ui`, whichever
   leaves no import from `td.dev` to `td.ui`.
3. `checkstyle-imports.xml`: a `dev` block (it may import `td` exactly, and the domain; never `td.ui`); under
   `ui`, replace `<allow pkg="td" exact-match="true"/>` with `<allow pkg="td.dev"/>` plus single-class allows
   for what `ui.md` phase 1 has not yet removed (`td.TowerDefense`, `td.TickSpeed`).
4. `DevHexCaster` and `DevEffects` import five types of `td.tower.splash`. Ask what the dev panel needs (cast a
   hex on a target): one entry point on the Burst's side that takes the request. Hand-off to `tower.md` if it
   needs more than a public factory.
5. Root `CLAUDE.md` "Packages" and `DESIGN.md` §2's table gain the `dev` row; `ARCHITECTURE.md` §8 names the
   package.

### Phase 2. The values the UI needs from the loop

`TickSpeed` (and `TickAccumulator` if it travels with it) is a value of the game's pace. Move it to where both
sides may import it: `td.util` if it is as plain as `TickRate`, else `td.world`. Then `PanelHeader` no longer
imports `td`; delete that single-class allow.

`PerformanceHarness -> BoardSurvey`: the harness needs "the level with the most buildable cells, every one a
tower". If that question is a few lines over `LoadedLevel` and `CellGrid`, ask them directly; if it really is
the survey, the survey is not a balance tool and moves below (`td.level` or `td.world`). Then delete
`td.balance` from the harness's `<file>` block in the map.

### Phase 3. Restoring a game is its own unit

Extract lines 475-624 of `GameEngine` into a class in `td` (`GameRestorer`, or the one-sentence name): given a
`GameSave` and the world, rebuild what can be rebuilt and return what could not, as values (a small record per
problem), with the wording kept where it is shown. `GameEngine.restore`/`restartWave`/`checkpoint` call it and
keep the round state and the loop's contract (ADR 0021, 0022). The Mortar's `Magazine` import leaves
`GameEngine` with it.

`GameEngineTest`'s seven save and restore tests are the proof and stay where they are.

### Phase 4. Keys are input semantics

1. Extract the mapping "this key, in this state, means this command" from `keyTyped`, `gameKeyPressed`,
   `playKeyPressed` and `dispatchShortcut` into an AWT-free unit: a `GameKey` (it exists, in `td.ui`) and the
   state it needs in, a command value out. It lives with the engine side (headless), so it can be tested on
   values.
2. `TowerDefense` keeps the Swing listeners, translates a `KeyEvent` to a `GameKey`, and runs the command.
3. Tests: the mapping decides what the game does, so it is harm (ADR 0025). Cover the fiddly rows on plain
   values: a key while a question is open, while placing, between waves, with the dev panel focused.

### Phase 5. The rest of `TowerDefense`

One commit each, stopping when what remains is building and wiring:

- level lifecycle (start, stop the loop, install, restart, back to menu) into a session object that owns the
  loop and the stop-then-rebuild order (`stopLoopThen`, `rebuildThen`): the two threading rules in root
  `CLAUDE.md` that name `TowerDefense.rebuildThen` and `TowerDefense.stopLoopThen` then name it instead. Update
  them in the same commit;
- transport (speed, pause, the header's buttons);
- dev panel placement, to the dev panel's side.

Delete the `fileLength` and `fanOut` lines for `TowerDefense.java`, and `GameEngine.java`'s two once phase 3
has taken the restorer out (if it still knows more than thirty types, the next job to leave is the dev
requests: `requestSkipWave`, `requestJumpToWave`, `debugGrantCredits`).

### Phase 6. Small ones and rule lines

The `isPresent` pairs, the null checks, the hash collections, the `debug*` methods. Then read root `CLAUDE.md`
"Threading" against the code as it now is: every type or method it names must exist and own what the line says.

## Hand-offs

- `ui.md` phase 1.2: `GameBoard` and `PanelTowerSelector` stop holding `TowerDefense`; then the last
  single-class allow under `ui` goes and the `TODO.md` entry closes.
- `tower.md`: an entry point for the dev panel's hex cast (phase 1.4).
- `balance.md`: `BoardSurvey`, if it moves (phase 2).

## Done

`TowerDefense.java` gone from `checkstyle-debts.xml`; `td.dev` in the map; `td.ui` allowed no class of `td`
except what `ui.md` still owes; `GameEngine` imports no tower's package; harness within budget; one live pass
recorded in the last commit's body.
