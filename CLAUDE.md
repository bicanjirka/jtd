# jTD — Tower Defense

Swing tower-defense game. This codebase is yours: what it's for and how it's built are your call,
and you'll keep building on it.
Before a structural choice (a new type, package, interface, listener, switch, parameter, state
field or text format), read `docs/DESIGN.md`. Before reversing a structure, check `docs/adr/` for
the decision behind it, and supersede or retire that record in the same commit; a new record passes the test in
`docs/adr/README.md`. `docs/ARCHITECTURE.md` is an overview of the system as it is now; `docs/DESIGN.md` §2
maps the packages.

```bash
mvn verify                # Spotless + Checkstyle + tests + the skills' Java tools compile - run before every commit
mvn -q compile exec:java -Dexec.mainClass=td.PerformanceHarness   # performance check, half a minute; its last lines say what to do next
```

Mechanical rules live in `checkstyle.xml` / `checkstyle-imports.xml`; `mvn verify` names any
violation. They are not restated here. Never raise a limit, widen the import map or add a line to
`checkstyle-debts.xml` to get a change through: fix the code, or stop and say why the rule is wrong. The three
count rules (a file's statements, the types a class knows, an interface's methods) ask a question instead: answer
by `docs/DESIGN.md` §6, "When a count stops the build". Code moved only to pass a count is never the answer. A new
rule a tool can check goes into Checkstyle, not into a `CLAUDE.md` (`docs/DESIGN.md` §15).

## Working here

- Multi-phase plan: commit after each phase. Its verification section lists live checks only for
  the end of the feature, each naming what no test can assert.
- Verify with the cheapest thing that can prove it: a test (`GameEngineTest` for rules) →
  `PreviewBoard`/`PreviewEnemy` render for how the board looks → the balance pipeline (`docs/BALANCE.md`)
  for numbers, by the narrowest run its "Which run a change needs" names → the live game (`jtd-run` Driver)
  only for Swing wiring: input routing, panel text and layout. Never re-check live what a test already asserts. A check that proves a change is
  not a test to keep: keep it only if "Tests" below asks for it.
- One live `jtd-run` pass per feature, after its last phase, in the same session.
- To find out why something happens at runtime: the Observe traces and the debugger (`jtd-run` has both), not debug code
  added and reverted.
- Performance budget of `td.PerformanceHarness`: tick ≤ 1 ms, frame build, the sound scene with it, ≤ 2 ms and ≤ 1 MB
  allocated (p99); paint at 2x ≤ 8 ms for a typical frame and ≤ 24 ms at p99, at 1x ≤ 12 ms at p99; a pulse of the side
  panels ≤ 2 ms and their paint ≤ 6 ms (p99). Run it with `--store` before changing per-tick, per-frame, side-panel or
  painting code and with no flag after; a tick or frame build slower than the base gets a fix. The rest:
  `docs/TOOLING.md`, "Which run when".
- Feature requests live in `docs/features/`, one doc per feature. Content tables (towers,
  enemies, levels) live in `docs/CONTENT.md`, the rules and controls in `docs/GAMEPLAY.md`, the
  wave-script tables in `docs/WAVE-SCRIPTS.md`; `README.md` is the landing page. Why a tower's number is what it is,
  and which values were refused, is in `docs/TUNING.md`: read it before changing one, write it in the same commit.
- Known gaps go in `TODO.md` (with **Where** and **Approach**), never an inline TODO. Closing a
  gap deletes its entry in the same commit. Feature ideas not yet shipped are one line each under
  its "Feature ideas".
- Comments only for a non-obvious *why*. Don't name levels, content or other classes in them,
  and don't restate the code: no number, count or threshold the code beside it already holds
  ("once badly hurt", not "at 65% health"), so a tuning edit can't make the comment false.
- The design rules are heuristics: a deviation states its reason in the commit body.
- `CLAUDE.md` files hold constraints only - no history, no feature narrative. A change that
  makes a line in one false fixes it in the same commit.
- Commit subject lines are imperative mood, capitalized, no trailing period (`Add X`, not
  `added X` or `X added`).
- Rename types, methods and fields with the IDE's `rename_refactoring` (`idea` MCP server) when the
  IDE is open, not by find-and-replace.

## Boundaries

- **The engine is headless.** `GameEngine`, `GameWorld` and the domain packages own all game
  state and input semantics. New gameplay logic goes there, never in `TowerDefense`.
- **`GameHost` is the engine's only channel to the UI.** If the engine needs something from the
  UI, add a `GameHost` method rather than reaching for a Swing type; never widen it
  speculatively. Use `GameHost.noOp()`, never `null`.
- **Board content always goes through the frame pipeline** (`docs/ARCHITECTURE.md` §5): a panel's AWT is for its
  layout and its own previews.
- **Depend on the narrowest thing.** `GameWorld` hands out collaborators
  (`world.economy().doPay(n)`, `world.towers().all()`); a consumer needing one takes that type,
  one using most of the world takes `GameWorld`.
- **The layer map is `checkstyle-imports.xml`** (ADR 0030): what each package may import from `td`. An import it
  rejects is a design question (`docs/DESIGN.md` §2), never a line to add to the map in passing. A new package gets
  its block there in the commit that adds it.

## Threading

The `game-loop` thread (`GameLoop`) runs the simulation *and* builds each frame; the EDT only
paints a built frame and runs Swing. Tick code never touches Swing: it goes through a listener
the UI observes, or the UI polls from the EDT render pulse. Swing is built and mutated on the
EDT (`Main` uses `invokeAndWait`). Cells go the other way: the EDT owns them and the
frame build reads them.

- The owning thread publishes; the other reads only what was published.
- Correlated fields cross as **one immutable snapshot behind one `volatile`** (`RenderFrame`,
  `LoadedLevel`), or one `AtomicReference` replaced by compare-and-set where both threads republish
  (`TowerStats`), and are read through **one accessor** (`GameWorld.level()`,
  `GameEngine.waveProgress()`, `EconomyLedger.state()`). Only an independent scalar may be a
  bare `volatile`.
- Publish finished objects: fill a local, then assign. The one exception is a long sound, heard from its first seconds on
  while `SampleLoader` still fills it. A concurrent collection doesn't make
  `clear()` + `addAll()` atomic.
- A boss's turn holds the loop: no tick runs, frames still do, until its time on the wall clock is over (ADR 0045).
- In play only the game loop changes a lane (`GameWorld.changeLane`, every lane at once `GameWorld.changeEveryLane`;
  ADR 0044, 0048), and only the engine's round changes which lanes are in play (`GameWorld.changeRound`; ADR 0061).
- An EDT command that changes game state is a request the next tick consumes
  (`requestNextWave`), never a write into engine state. A rebuild of the level (load, restart) or
  of its rounds is the exception: it stops the loop through `LevelLifecycle.rebuildThen` (ADR 0022, 0059).
- `Threads.assertEventDispatchThread()` / `assertNotEventDispatchThread()` at thread-sensitive
  entry points.
- `GameLoop.stop()` joins without bound: never call it on the EDT. Level teardown goes through
  `LevelLifecycle.stopLoopThen`.
- The `sound` thread (`SoundThread`) owns every voice and the audio line, and the game never waits for it; `sound-loader`
  only decodes, and `sound-watch` only watches the line, since a driver that hangs may hold it for good. From the game
  only this crosses: the scene (`LoopDriver.scene()`, or the menu's by `GameSound.hearMenu`), the player's `SoundLevels`, and a `SoundRequest` in its queue (ADR 0055).
- `ground-cut` cuts a level's first ground during the menu's way out and hands it over finished (`GroundCut`); the
  `level-rehearsal` thread plays levels of its own and hands over nothing. Both paint beside the EDT with kept pictures of
  their own, which holds only while nothing is kept in a static (ADR 0038): Checkstyle's `staticState` rejects what syntax shows
  of one, not a container a method hands back or a type of your own that changes.
- `doPay` is the atomic check-and-charge; never `if (canPay(n)) doPay(n)`.
- Listener and live-entity lists are `CopyOnWriteArrayList`, or one immutable list behind one `volatile`, replaced whole,
  where readers take the whole list every tick (`TowerRoster.all`).
- `GameEngine.doTick` order is fixed: enemies, projectiles, zones, playtest hooks, towers (every tower begins its tick,
  the player's casts land, every tower takes its turn). The tick rate exists only in `TickRate`.
- Ticks run on after the outcome, where towers stand down and nothing counts (ADR 0052): money, score and lives go
  through `EconomyLedger`, which is closed then; any other figure a tower or the player gains asks its `isClosed()`.
  A figure for the results sheet is read into `LevelResult` on the deciding tick, in `LevelResults.of`.

## Code style

- **Value types** are immutable records with named factories (`Damage.physical(400)`,
  `EconomyDelta.kill(bounty)`). Absence is a value (`none()`, `empty()`) or `Optional`, never
  `null` or a sentinel number. The one exception: `td.ui` frame builders return `null` for "no draw command".
  An `Optional` is read through `map`, `or`, `filter` and `ifPresent`, never `isPresent()` then `get()`, except
  in a frame build (`td/ui/CLAUDE.md`).
- A record with 5+ components has a narrow factory and grows by fluent `withX` copies, never a
  wider constructor (`PathDefinition`, `EnemyDefinition`). `td.ui.render` draw records are
  exempt.
- What the simulation iterates keeps a fixed order (`List`, `LinkedHashMap`, `EnumMap`). A `HashSet`, `HashMap` or
  `IdentityHashMap` of objects or enums only answers membership: its order moves with changes that play no part in
  the game, and order reaches who is hit and so the shared random.
- A table or catalogue built once (a tower's mechanics per node, a list of entries) is one factory call that
  lists its entries (`of(entry(...), entry(...))`), never `empty()` followed by a chain of copying `with`
  calls. `withX` adjusts a value that exists; it doesn't assemble one. A call site that needs a type witness
  (`Foo.<T>empty()`) to compile has the wrong shape.
- Services: constructor injection into `final` fields; one constructor, no init step.
  An interface a consumer depends on has 1-5 methods.
- Streams to transform, `reduce` to combine.
- Names put the role noun last and say what a thing does: `SniperTower`,
  `FurthestAlongPathSelector`.
- New accessors take the record style (`x()`, `radius()`); never rename an existing `getX()` in
  passing.
- Field order: constants, collaborators, mutable state.
- Never expose an internal array or live collection; offer the queries callers need, or return a
  fresh copy.
- Never an unchecked exception as control flow (a `NumberFormatException` around a parse is
  fine). Log or rethrow; never swallow.
  Unloadable content throws `GameStartupException`, which only `Main` catches (exceptions: `docs/DESIGN.md` §11).

## Tests

What gets a test (ADR 0025):

- **Test what does harm:** a defect that changes what the game decides (rules, money, lives,
  saves, balance numbers, thread hand-offs, a tick that throws) or what the player may know
  (hidden information, a figure the player decides on). Test it however visible it is.
- **Don't test what decides nothing:** looks, wording, draw order, a paint or frame-build crash.
  Check it once (`PreviewBoard`, a `jtd-run` shot) and keep no test.
- UI behaviour that decides nothing (hover, tooltips, keys) gets a test only when it is rare or
  fiddly enough that normal play would miss it. Layout, hit-test and wrapping math is tested on
  plain values.
- A bug fix gets a test only when the defect is harm; the test states the broken invariant for
  every case, not the one seen.
- A test written to find or prove a change is scratch: delete it before commit unless it meets
  the above. No casts into private structure.
- Delete a test when a legitimate change would rewrite its expected value, when a content
  rename breaks it, or when another test proves the same.

How a test is written is in `src/test/java/td/CLAUDE.md`: read it before writing or changing one. Above all:
test mechanics on a definition built in the test, never content; no test names a built-in node, enemy or level.
