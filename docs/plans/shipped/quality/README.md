# Code and design quality review, 2026-11-28

> **Finished on 2026-11-29 (tag `quality-done`); a record of that work, not today's state.** The rules that bind are in the root `CLAUDE.md`,
> `docs/DESIGN.md` and `checkstyle.xml`; what is still open is in `TODO.md`. `checkstyle-debts.xml`, cited here with lines, is empty since.

A review of the rules, the guardrails and the architecture of jTD, what it fixed on the spot, and the plan for
the rest: one work document per module. The plan and every decision in §7 were agreed on 2026-11-28.
[`ORCHESTRATION.md`](ORCHESTRATION.md) says how the work is run: one orchestrator, 33 work packages, their
order and the prompt each delegate gets.

Measured at `fe3009ea` (before) and `7c120504` (after this review's two commits). 75,600 lines of main code in
817 files, 31,800 lines of tests, 1,185 commits since 2026-09-04.

| Document | Module | Size (main) |
|---|---|---|
| [`tower.md`](tower.md) | `td.tower` and its eleven sub-packages | 263 files, 17,600 lines |
| [`ui.md`](ui.md) | `td.ui`, `td.ui.render` | 232 files, 29,000 lines |
| [`enemy.md`](enemy.md) | `td.enemy` | 113 files, 7,800 lines |
| [`effect.md`](effect.md) | `td.effect` | 32 files, 3,100 lines |
| [`engine.md`](engine.md) | `td` (engine, loop, frame, dev controls), `td.world` | 23 files, 4,200 lines |
| [`balance.md`](balance.md) | `td.balance` | 26 files, 6,700 lines |
| [`content.md`](content.md) | `td.wave`, `td.level`, `td.save` | 39 files, 3,700 lines |
| [`foundations.md`](foundations.md) | `td.util`, `term`, `damage`, `board`, `path`, `stat`, `economy`, `cell`, `projectile`, `zone` | 89 files, 4,400 lines |
| [`tests.md`](tests.md) | `td.fixtures` and the test tree's shape | 12 fixture files, 256 test classes |

## 1. The answers in short

**Do the constraints, rules and guardrails keep the code cheap to change?** The foundations do, and they are
better than most hand-written codebases have: a headless engine, one channel to the UI, snapshots across threads,
a 27-second `mvn verify` with 2,018 tests, a performance budget that fails a build, 29 decision records. What
did not hold is the split between rules a tool checks and rules a document states. In two months the package
`CLAUDE.md` files grew from 490 to 1,087 lines while the Checkstyle rules went from 9 to 12, and the audit shows
which kind works:

| Rule | Where it was stated | Violations found |
|---|---|---|
| No `instanceof`, no `Math.random`, no inline TODO, AssertJ only | Checkstyle | 0 |
| A comment holds no number the code holds | root `CLAUDE.md` | 4 in 75,600 lines |
| `this.` on every field access | root `CLAUDE.md` | 31 in main (two files), 182 in tests |
| An `Optional` is never read by `isPresent()` then `get()` | root `CLAUDE.md` | 88 pairs in main |
| A switch over a closed set has no `default` | `DESIGN.md` §6 | 36 in switches over sealed types |
| Interfaces of one to five methods, exceptions in `TODO.md` | root `CLAUDE.md` | 11, two of them listed |
| The layers of `DESIGN.md` §2 | `DESIGN.md`, ADR 0017 | one cycle of 21 packages |

A rule that reads as one line of local style is followed almost perfectly. A rule that needs the reader to know
the whole codebase is not, because no agent session holds the whole codebase.

**Is the architecture clean, documented and maintained?** Documented: yes, unusually well. Of about 1,100
backticked type and member names in the rule files, the design guide, the overview and the skills, ten no longer
exist. Clean: the seams are right (engine and UI, described frames, values with an algebra, content as data),
and the centre of every module is overweight. Maintained: the layering was eroding. ADR 0017 accepted a cycle of
nine packages in October; it was 21 by now, with `stat` and `effect` inside it.

**Do agents contribute to clean, maintainable code?** Line by line, yes: naming, comments, value types, tests
that never name built-in content (0 of 2,018 do) are all consistent. Structurally they are additive. Each change
puts its code where the neighbouring code already is, so the class that every feature touches grows by every
feature: `AbstractTower` has 158 methods in 1,583 lines, `Tower` went from "over forty" methods to 54 while its
`TODO.md` entry waited for "a consumer that is hurt", `TowerFoundations` holds every tower's art in 2,115 lines.

**Are refactors and tidy-ups continuous?** Small ones are: about one commit in eleven is a move, a rename, a
split or a deletion, and `TODO.md` closed 151 of the 185 entries it ever held. Structural ones are not. Every
entry with a trigger of the form "with the next change that touches it" is still open after its trigger
passed: the fight-state holder waited for the next-gen bundle, which edited every tower and left it.

## 2. What the next-gen final code review found and left

`docs/features/shipped/FEATURE-next-gen-final-code-review.md`, two passes (2026-11-18 and 11-19).

- **Scope:** the seven towers and their packages, read against a table of 21 smells first found in the Sniper.
- **Fixed:** about forty findings. The ones that repeated became shared code: `Arrivals.takeDue`,
  `EnemyTarget.position()`, `AbstractTower.cellPixels()`/`viewpoint()`/`bearingTo`/`turnTurret`,
  `InRangeTargetQuery.around`, `TagLedger.settle*`, `ShotFlight.lasting`, `DrawnShares.of`, `tickNow()`; nested
  records moved to their packages; `null` and sentinels became `Optional`; dead accessors were deleted.
- **Rules it wrote:** six, all in prose (`td/tower/CLAUDE.md` and root): catalogues by one factory call, the tick
  through `tickNow()`, arrivals by `takeDue`, drawn records in the tower's package, measures from `AbstractTower`,
  `Optional` read by `map`/`or`, `_` for an unused lambda parameter.
- **Left in `TODO.md`:** one cache holder for six caches, fight-state holders, the sites that round a coordinate,
  the Sundial's shadow heading.

What this review adds to its result:

- It worked. The tower leaves are the cleanest large classes in the repository: no `isPresent`/`get` pair
  survives in any leaf, against 88 elsewhere.
- Its scope was the leaves, so it made `AbstractTower` larger: every shared helper it extracted landed there.
- Its rules were prose, so they hold only where it read. The same smells it removed from seven towers are still
  in `WaveScriptGrammar` (13 pairs), `UpgradeTree` (5), `DevControls` (5), `td.ui` (37).
- It never asked whether a smell could be made impossible. This review's first step was to turn four of its
  rule kinds into checks.

## 3. What this review changed (two commits)

| Commit | Change | Effect |
|---|---|---|
| `dfc68758` | `GameWorld`, `GameHost`, `LoadedLevel` and the playtest types moved from `td.util` to `td.world` | `td.util` is a leaf; the cycle lost `stat`, `effect`, `tower.ability`, `util` |
| `dfc68758` | `Vec2`, `Point`, `Path`, `ArcLengthPath` and the smoothing moved from `td.wave` to `td.path` | geometry is a leaf; `enemy` no longer needs `wave` to walk |
| `dfc68758` | `checkstyle-imports.xml` rewritten as the layer map, for `src/main` (ADR 0030) | 9 packages provably acyclic; inside the actor cycle, the edges that do not exist are banned |
| `7c120504` | `RequireThis`, with 213 references qualified | the rule is a check |
| `7c120504` | No `default` in a sealed switch; no interface over five methods; no `orElse(null)`; no file over 800 lines; no console output outside command-line tools; test names | each a check, with today's violators listed |
| `7c120504` | `Tower` (54) and `HitReceiver` (24) capped | they shrink or stay, never grow |
| `7c120504` | `checkstyle-debts.xml` | 33 lines, one per file that owes a rule; paying deletes the line |
| both | root `CLAUDE.md`, `DESIGN.md` §2, `ARCHITECTURE.md` §4 and §6, `td/path/CLAUDE.md`, `TODO.md` | say what is now true; root lost the lines a tool states |
| second pass (§9) | A class may know at most thirty other types; no new `abstract class`; no `protected` field; the length tripwire at 600; frame builders import no AWT | coupling and inheritance are checks, with today's violators listed |
| second pass (§9) | ADR 0031, `DESIGN.md` §6 | actors are composed; a base class is not how code is shared |

No behaviour changed: 2,018 tests pass, and the harness reads tick p99 0.69 ms of 1.0, frame build 0.51 ms of
1.0, frame allocation 489 KB of 512, paint 7.0 ms of 10.

```mermaid
flowchart BT
    leaves["leaves: util, term, damage, board, path"]
    values["values: stat, economy, effect, tower.ability"]
    actors["actors and world (one cycle, ADR 0004):<br/>enemy, tower + 9 sub-packages, projectile, zone, cell, wave, world"]
    content["content and saves: level, save"]
    outside["outside (one cycle, TODO): td, ui, balance"]
    values --> leaves
    actors --> values
    content --> actors
    outside --> content
```

## 4. Findings

Ordered by what they cost the next change.

### F1. The centre of each module only grows

| Class | Lines | Methods | What is inside |
|---|---|---|---|
| `tower.AbstractTower` | 1,583 | 158 | stats, hits, statuses, abilities, procs, tick, XP, upgrades, save record, the info pane's rows, selection |
| `ui.TowerFoundations` | 2,115 | 125 | every tower's foundation and head art |
| `ui.Java2DFrameRenderer` | 1,552 | 96 | every draw record's painter, every colour, every glyph shape |
| `enemy.DefinedEnemyMob` | 1,229 | 130 | a mob composed of four parts, and a forwarding method for each of their queries |
| `ui.TowerEffectFrameBuilder` | 1,107 | 65 | every tower's transient visuals |
| `td.TowerDefense` | 990 | 60 | wiring, level lifecycle, key routing, click routing, transport, dev panel fit |
| `ui.PanelDev` | 912 | 90 | every dev control |
| `effect.Effect` | 672 | 89 | one record and 29 switches over its sealed dynamics |

Every new tower, effect, draw kind or control edits one of these. That is the opposite of the measure in
`DESIGN.md` §1 (count what the next change touches), and it is where two sessions collide.

### F2. Rules were stated where no tool reads them

§1's table. Fixed for the rules a tool can state; the rest are scheduled per module.

### F3. The package rule files are turning into feature narrative

`td/tower/CLAUDE.md` (208 lines), `td/enemy/CLAUDE.md` (197) and `td/ui/CLAUDE.md` (181) cost about 17,000
tokens together, on every change that crosses the three. Root `CLAUDE.md` says they hold "constraints only - no
history, no feature narrative"; they hold a mix:

- constraints an edit can break (`dealDamage`, never `enemy.doDamage`): keep;
- descriptions of how a mechanism works ("XP comes only from `ExperienceAwarder` ... once per finished walk"):
  that is `ARCHITECTURE.md`, or a Javadoc on the type;
- content ("The Mortar has no head", "no enemy weighs less than the Walker of its rank but the Courier and the
  Mite"): that is `docs/CONTENT.md` or `docs/BALANCE.md`;
- duties a caller must remember ("A new field a fight changes resets there"): by `DESIGN.md` §5 each is a missing
  method or type.

Every module document ends with the same triage of its rule file (§6, step 5).

### F4. `td.ui` is one package for three technologies and two threads

128 files, 26,800 lines, flat: 54 are AWT-free (frame builders that run on the game loop, sheet text, layout
math), 42 paint with Java2D, 32 are Swing. 101 of the 128 types are package-private, so everything can reach
everything, and the AWT-free rule is checked only in `td.ui.render`: `TowerEffectFrameBuilder` already imports
`java.awt.geom`.

### F5. The wide interfaces

`Tower` 54 methods, `HitReceiver` 24, `EnemyTarget` 12, `EnemyMob` 12, `AbilityContext` 12. Every consumer
depends on all of it, and every fake implements all of it (`FakeEnemyMob` is 540 lines, 81 public methods).

### F6. Debts that were waiting for a trigger

Fight-state holders, the price a tower records by a constructor duty, the six caches, the stats a field reads
after its shot spent them, ability radii in pixels, a board look that is still a switch (ADR 0018), three effect
kinds nothing applies. All are in `TODO.md` with an approach, and all are now scheduled in a module document.

### F7. Two vocabularies for five towers

The game, the docs and the comments say Burst, Obelisk, Aerie, Scorcher, Beacon. The classes, packages, enum
constants and node ids say `Splash`, `Pulse`, `Seeker`, `Cinder`, `Aura`. `td/tower/CLAUDE.md` records it as
deliberate. It is a translation every reader makes on every search. Decision D1 below.

### F8. Small things

- `docs/BALANCE.md` and the `jtd-tower-retune` skill name `TowerSheet.NOT_JUDGED` and `TowerSheet.isJudged`; the
  constant is in `TowerReport` and the method is gone. `TODO.md` names `MortarTower.carriedPayload`,
  `TowerEffectFrameBuilder.streamTongues`, `CauterizeMechanic` and `EmpPayload`, none of which exist;
  `td/ui/CLAUDE.md` names `TowerDefense.requestRender`. Each is in its module's document.
- `td.save` has six tests: one reads back every fact of a game, three cover a refusal. The reader refuses
  more ways than three (`content.md`).
- Frame allocation runs at 95% of its budget. Any change to a frame builder has to run the harness.
- Nothing finds code only tests call (`TODO.md`); mutation testing exists and is never run (`tests.md`).

## 5. Strategy

1. **A rule goes where it is enforced.** Checkstyle first, a type or a method second (`DESIGN.md` §5), a
   `CLAUDE.md` line last. Each module's work ends with fewer lines in its rule file than it began with.
2. **Ratchets, not campaigns.** `checkstyle-debts.xml`, the two interface limits and the single-class lines in
   `checkstyle-imports.xml` are lists that only shrink. No agent may add to them; the build shows the count.
3. **Pay the centre first.** In each module the overweight class is phase 2 or 3, not last: everything else in
   the module gets cheaper once it is split.
4. **One module, one agent, one document.** The cross-module moves are done (§3), so the documents touch
   different files. Where one needs another module to change, it says so under "Hand-offs" and does not do it.
5. **No behaviour change.** Every phase is a refactor: the tests' expected values, the balance sheets and the
   save format stay as they are, except where a document says otherwise by name.
6. **Stop treating "when touched" as a schedule.** A debt gets a phase in a document or it gets deleted from
   `TODO.md`.

7. **Compose small parts.** The four things that work in this codebase are small classes, delegation to parts
   an owner holds, few collaborators per class, and values computed before they are applied. Every phase in
   every document moves toward them, and §9 says where the first draft of this plan did not.

### Order

```mermaid
flowchart LR
    tests[tests.md<br/>phase 1: tower fixtures] --> tower[tower.md]
    effect[effect.md] --> enemy[enemy.md]
    tower --> ui[ui.md]
    enemy --> ui
    engine[engine.md] --> ui
    foundations[foundations.md]
    content[content.md]
    balance[balance.md]
```

- `foundations.md`, `content.md`, `balance.md`, `effect.md` and `engine.md` can start at once and in parallel.
- `tests.md` phase 1 goes before `tower.md`: it puts the 102 `new XTower(...)` calls behind one factory.
- `enemy.md` after `effect.md`: both edit how a mob admits an effect.
- `ui.md` last: the tower and enemy work changes what the frame builders visit, and the engine work removes the
  `td.ui -> td` imports the UI split would otherwise carry along.

`ORCHESTRATION.md` turns this order into work packages. No other session should commit to `main` while the
orchestrator runs: it integrates one delegate at a time and verifies `main` after each.

## 6. The contract every module agent works under

Hand an agent its document and this section.

1. **Before the first edit:** read root `CLAUDE.md`, `docs/DESIGN.md`, the module's `CLAUDE.md` files and the
   decision records the document names. Run `mvn verify`, and `td.PerformanceHarness` if the document's phases
   touch per-tick, per-frame or painting code; keep the numbers for the last commit's body.
2. **One phase, one commit** (several if the phase lists steps), each passing `mvn verify`. Subject lines as
   root `CLAUDE.md` asks. A deviation from a design rule states its reason in the body.
3. **Refactor only.** A test's expected value does not change. A test that breaks because it reached into
   structure is rewritten on the public behaviour or deleted (ADR 0025); a refactor adds a test only where the
   document asks for one. Do not run the balance pipeline unless the document says so.
4. **Pay debts by deleting lines:** the file's line in `checkstyle-debts.xml`, a single-class allow in
   `checkstyle-imports.xml`, a limit lowered in `checkstyle.xml`, the entry in `TODO.md`. Never add one.
5. **Triage the module's `CLAUDE.md` as the last phase.** For every line decide, in this order: a tool can check
   it (write the Checkstyle rule, delete the line); the code can hold it (the phase that did so deleted it); it
   describes how something works (move it to a Javadoc on the type, or to `ARCHITECTURE.md` if it spans types);
   it is content (move it to `docs/CONTENT.md`, `docs/BALANCE.md` or `docs/UI.md`); it is a constraint an edit
   can break and nothing else can hold (keep it, in one or two lines). The file ends shorter than it began.
6. **Stay in the module.** Import lines in other modules may change. Anything more is a hand-off: write it
   under "Hand-offs" in the document and stop.
7. **When the document is wrong** (a class moved, a finding no longer true, a phase that would make the next
   change dearer by `DESIGN.md` §1): do not force it. Write what you found at the top of the document and go on
   with the next phase.
8. **Done** is: every phase committed or struck through with a reason, the module's lines gone from the debts
   file, `TODO.md` and the rule files true, the harness within budget, and the document moved to
   `docs/plans/shipped/quality/`.

## 7. Decisions

| # | Decision | Status |
|---|---|---|
| D1 | Rename the five towers' classes, packages and constants to the names the game uses | decided: yes (option A) |
| D2 | Delete the effect kinds nothing applies (`BRITTLE`, `MARKED`, and `CHARGED` if no node reaches it) | decided: yes (option A) |
| D3 | Split `td.ui` into sub-packages by what they show (tower, enemy, upgrade, sheet, hud, board) | decided: yes, in `ui.md`; revised in §9 |
| D4 | Move each leaf tower into its own package | decided: yes, in `tower.md` |
| D5 | Two tripwires: a file of 600 lines, a class that knows thirty other types | decided: yes; revised in §9 |
| D6 | Run the performance harness in CI | decided: no |
| D7 | Towers are composed from parts, as enemies are; `AbstractTower` goes (ADR 0031) | decided: yes, in `tower.md` phase 5b |

**D1. Tower names.**
- Option A, preferred: rename to `BurstTower`/`td.tower.burst`, `ObeliskTower`, `AerieTower`, `ScorcherTower`,
  `BeaconTower`, the `TowerFactory.Type` constants and the node id prefixes, in one commit per tower with the IDE's
  rename, raising `GameSaveText.FORMAT` once (ADR 0023: old saves stop loading). It removes a translation from
  every search, comment and conversation, for good.
- Option B: keep the split and the rule that records it. Costs nothing now; every reader keeps paying.
- Decided for A. Saves made before it stop loading, and the naming rule in `td/tower/CLAUDE.md` is rewritten
  the other way round. It runs last and alone (`ORCHESTRATION.md`, package 29).

**D2. Dead effect kinds.**
- Option A, preferred: delete every kind no built-in node, proc or ability applies, with its rule, sentence,
  pictogram, tests and dev-panel entry. At this review `Effect.brittle` and `Effect.marked` have no caller
  outside the dev panel and no node carries a `ProcPayload.Charge`; `UNRAVELED` has gained sources since the
  `TODO.md` entry was written (the Aerie's Rime, the Beacon's Prism) and stays. Nothing a player can reach
  changes. `DESIGN.md` §9: delete a channel nobody listens to.
- Option B: keep them for towers to come. Then each stays a row every "adding a kind" step has to carry.
- Decided for A: `effect.md` phase 4.

**D5.** `DESIGN.md` §4 says a large class with one job is fine, and that stays true. Neither limit is the goal;
each is the moment the one-sentence test gets asked. Without one, the test was never asked of a class that grew
by forty lines a week. The numbers sit far outside what the code normally is: the median class is 35 lines and
95 in 100 are under 362; 19 files are over 600 and 23 classes know more than thirty types, and every one of
them is named in a module document for a reason other than its size.

**D7.** The largest change in the plan, and the one that follows most directly from what works here. It is
staged so that every step stands alone: each part taken out of the base class is useful while the base still
exists, and the base is deleted only when it holds nothing but the order of a tick.

**D6.** Timing on a shared runner would fail for reasons the code does not have. The harness stays a local gate
that the contract (§6, step 1) makes part of every phase that could move it.

## 8. Scoreboard

Read from the repository, no script needed.

| Measure | Before the review | At the start of the run | Now (2026-11-29, `quality-done`) | Target |
|---|---|---|---|---|
| Packages in the actor cycle | 21 | 17 | 17 by the same measure (not recounted; the seven kind packages sit inside it under `td.tower`, as the classes did) | 17 (accepted, ADR 0004) |
| Packages checked acyclic | 0 | 9 | 9, plus `td.key`, and the nine `td.ui` packages each importing only those below it | 9, plus every new leaf |
| Lines in `checkstyle-debts.xml` (`grep -c "<suppress " checkstyle-debts.xml`) | - | 69 | **13** (8 more were added on the way for the new enum-switch rule, all paid; `TODO.md` says what pays each line left) | 0 |
| Classes that know more than thirty types (`fanOut` lines) | 23 | 23 | **10** | 0 |
| Base classes that share code (`baseClass` lines) | 3 | 3 | **0** | 0 |
| `Tower` methods (the limit in `checkstyle.xml`) | 54 | 54 | **0 of its own**: fifteen interfaces of at most five; the limit module is deleted | 5 per interface |
| `HitReceiver` methods | 24 | 24 | **0 of its own**: five interfaces of at most five | 5 per interface |
| Single-class allows in `checkstyle-imports.xml` | - | 4 | 12 lines: the two of the model (`Tower` in `cell`, `CellHighlight` in `render`), `WaveScript` in `enemy` (a ban with one exception, written down), two regex lines letting `TowerFactory` and `TowerVisitor` name the kinds, and seven named edges between the new `td.ui` packages (three enemy classes in `tower`, one tower class in `upgrade`, three sheet classes in `board`). The target counted exceptions to a flat `td.ui`; the new lines are narrower than the package allows they stand in for | 2 |
| Lines in package `CLAUDE.md` files (`wc -l`) | 1,087 | 1,089 | **347** in 23 files (root `CLAUDE.md` 203 → 183) | under 600 |
| Files over 600 lines (`fileLength` lines) | 19 | 19 | **3** (`DefinedEnemyMob` 683, `EnemyFrameBuilder` 684, `InfoSheetDocument` 640) | 0 |
| Structural entries in `TODO.md` that no document schedules | 14 | 0 | 0 | 0 |

## 9. Second pass: the plan against small classes, delegation, low coupling, high cohesion

The first draft of this plan was reviewed against the four things that work in this codebase: small classes,
delegation over inheritance, low coupling and high cohesion, in the structured and functional style of
`DESIGN.md`. Where it fell short, it was changed.

| Proposal in the first draft | Verdict | Now |
|---|---|---|
| Shrink `AbstractTower` under a line limit by extracting collaborators | Too weak. It removes lines, not the coupling: the base keeps 81 `protected` members that seven leaves can all reach, and an override contract the code cannot show. | Towers are composed, as enemies are; the base class goes (ADR 0031, `tower.md` phase 5b). The same for the two small bases (`foundations.md` phase 2). |
| Split `td.ui` into `frame`, `paint`, `sheet`, `hud` | Wrong axis. Building and painting are two steps of one decision; `DESIGN.md` §2 says to split along decisions, not steps. A new tower would have touched three packages. | Packages by what they show; the builder and the painter of one subject sit together and are coupled only by draw records. The AWT-free rule is kept by file name in the import map, and is checked today. |
| Move the 29 switches in `Effect` onto `EffectDynamics` as default methods returning "nothing" | Half wrong. A default method hides a new variant's decision exactly as the `default` arm does. | A default only where the answer is the identity of an algebra; an abstract method or a narrower sealed family where a variant decides (`effect.md` phase 1). |
| An 800-line file limit as the only size and shape check | Measures the wrong thing first. Coupling is what makes a change dear; length is its late symptom. | A fan-out limit (a class knows at most thirty types) beside a length tripwire of 600; no new base class; no `protected` field. |
| Leaf towers keep their upgrade tree and mechanic catalogue | Low cohesion: content and behaviour in one class, which is why every leaf knows 35 to 76 types. | The tree and catalogue are a class of their own in the tower's package (`tower.md` phase 4.8). |
| Extracted parts stay behind forwarding methods on the owner | A middle man (`DESIGN.md` §3). | The user of a part is handed the part (`tower.md` phase 4, `enemy.md` phase 3). |

What held up unchanged: the layer map; interfaces split along their consumers; effect admission, verdict
rules, key mapping and save restoring as pure units that compute a value the owner applies; one holder for a
tower's fight state; leaves in their own packages; the triage of the rule files.

What the four values look like when a document is done, in one line each:

- **Small classes:** a part of one to three hundred lines that passes the one-sentence test; no file near a
  limit.
- **Delegation:** an owner that holds parts and calls them; no `extends` outside Swing and exceptions.
- **Low coupling:** a constructor that names a handful of collaborators; data, not objects, between two steps;
  an import map with no single-class exception.
- **High cohesion:** what changes together is one package; content is apart from the code that reads it; a
  package's one sentence in `DESIGN.md` §2 is still true.
- **Functional core:** a rule is a function from values to a value, tested with no world and no fake.
