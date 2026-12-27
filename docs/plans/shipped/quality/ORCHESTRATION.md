# Running the quality work: one orchestrator, many delegates

> **Finished on 2026-11-29 (tag `quality-done`); a record of that work, not today's state.** The rules that bind are in the root `CLAUDE.md`,
> `docs/DESIGN.md` and `checkstyle.xml`; what is still open is in `TODO.md`. `checkstyle-debts.xml`, cited here with lines, is empty since.

For the agent that runs the whole cleanup, start to end. The review and its reasons are in
[`README.md`](README.md); the work is in the nine module documents. This file says who does which part, in what
order, and how the results come back onto `main`.

## Roles

- **The orchestrator** (you) plans, delegates, integrates and verifies. You write no production code yourself
  except to resolve a conflict while integrating, and you make the two design decisions this file leaves to you.
- **A delegate** is a spawned agent that carries out one work package from the table below, in its own git
  worktree, and reports back. It never touches `main`, never pushes, never spawns agents.

## Rules for the orchestrator

1. **Before anything:** read `README.md` (all of it), this file, root `CLAUDE.md` and `docs/DESIGN.md`. Run
   `mvn verify` on `main`. Take the baselines below. Create `docs/quality/PROGRESS.md` and commit it.
2. **Baselines, taken once on `main`, alone, with no delegate running:**
   - `td.PerformanceHarness` in its three loadouts (default, `zones`, `beacons`): keep the four p99 lines of each.
   - The balance pipeline (`jtd-balance-tools` skill, every stage in order): copy `target/balance/` outside the
     repository; it is the reference for packages marked **B**.
   - The art sheets and one `PreviewBoard` scene (`jtd-run` skill): copy the PNGs outside the repository; they
     are the reference for packages marked **P**.
3. **Spawn** each delegate with the Agent tool: the model in the table, `effort: medium`, worktree isolation,
   and the prompt template below filled in. At most **three** delegates run at once: each runs `mvn verify`
   several times, and the suite has timing tests.
4. **Dependencies are the "After" column.** A package starts only when every package it names is integrated on
   `main`. Packages with no unmet dependency and no "exclusive" mark may run in parallel.
5. **Integrate one delegate at a time**, in the order they finish:
   - read its report; if it says a phase was skipped or a document was wrong, read why before going on;
   - bring its commits onto `main` as a straight line: `git cherry-pick <base>..<its branch>` from the main
     checkout (a branch that is checked out in a worktree cannot be rebased from elsewhere; cherry-picking the
     range gives the same history). Never a merge commit;
   - resolve conflicts yourself. The shared files (`checkstyle-debts.xml`, `checkstyle-imports.xml`,
     `checkstyle.xml`, `TODO.md`, the `CLAUDE.md` files, `docs/DESIGN.md`) conflict by adjacent deletions: keep
     both sides' deletions. Anything harder in production code goes back to the delegate (SendMessage) with
     the conflict;
   - run `mvn verify` on `main`. Two green branches can be red together. A timing test that fails while other
     delegates are running is re-run alone before it is believed;
   - do the checks the package is marked with (**H**, **B**, **P** below), alone, with no delegate running if
     the check measures time;
   - only then is the package integrated: record it in `PROGRESS.md` and commit that.
6. **Do not trust a report; check it.** For every package confirm from the repository: the debts lines it
   claims are gone (`grep -c "<suppress " checkstyle-debts.xml`), the `TODO.md` entries it claims are deleted,
   no line was added to the debts file, no limit was raised, no import rule was widened without a reason in a
   commit body, and no test's expected value changed (`git diff <base>..HEAD -- src/test` read for changed
   literals in assertions).
7. **When a delegate fails or stops short:** send it one follow-up with what is missing. If it still cannot
   finish, integrate the phases that are complete and green, record the rest in `PROGRESS.md` with the reason,
   and re-plan: a later package that depended on the missing part waits or is re-scoped. Never force a phase
   whose document turned out wrong (`README.md` §6, step 7).
8. **Checkpoints.** After the last package of each stage is integrated: `git tag quality-stage-<n>`. Never
   push, never rewrite a commit that is on `main`.
9. **`PROGRESS.md` is your memory.** Your context will be summarized more than once. Keep in it: the baselines,
   one row per package (state, delegate's branch, commits on `main`, what was skipped and why), open hand-offs,
   decisions you made. Reread it and this file after every summary before doing anything else.
10. **Finish it all.** Do not stop to ask whether to continue between stages. Stop only for what cannot move
    without the user: something that would change gameplay, a save format change beyond the one in package
    29, or a check only a person can make (see "What stays for the user").

### Checks by mark

| Mark | Check after integrating, on `main` | Fails when |
|---|---|---|
| **H** | `td.PerformanceHarness`, the loadouts the package's document names | any p99 is over budget, or more than a fifth worse than the baseline with no reason in the commit |
| **B** | rerun the balance stages the document names, diff against the baseline copy | any byte differs, except where the document says sheets change (package 30) |
| **P** | render the art sheets and the `PreviewBoard` scene again, compare to the baseline copy | any PNG differs |

After a **B** or **P** check that legitimately changes its reference (package 30; package 29 renames ids in
sheet keys), replace the baseline copy and say so in `PROGRESS.md`.

## Work packages

Model: **O** is Opus, **F** is Fable; both at medium effort. "After" lists packages that must be integrated
first. "Excl." means nothing else may run in the named scope while it does.

### Stage 1: independent starts

| # | Document and phases | Model | After | Marks | Notes |
|---|---|---|---|---|---|
| 01 | `tests.md` phase 1 (towers through `TowerFixtures`) | O | - | | test tree only |
| 02 | `effect.md` phases 1-3 (dynamics answer for themselves, absence, small ones) | O | - | H | |
| 03 | `content.md` phases 1-2 (grammar optionals, save refusals) | O | - | | |
| 04 | `foundations.md` phases 1-2 (exceptions, `Projectile`, the two small base classes) | O | - | H | edits a few call sites in `td.tower`, `td`, `td.ui` |
| 05 | `engine.md` phases 1-2 (`td.dev`, `TickSpeed`, `BoardSurvey`) | O | - | | |
| 06 | `balance.md` phases 1-2 (stale names, rule file, `TowerReport`) | O | - | B | |

### Stage 2: first module phases

| # | Document and phases | Model | After | Marks | Notes |
|---|---|---|---|---|---|
| 07 | `effect.md` phase 4 (delete the kinds nothing applies; D2 is decided) | O | 02 | H | deletes in `td.tower`, `td.ui`, `td.dev` too |
| 08 | `tower.md` phases 1-2 (cheap locks, fight state holders) | O | 01, 02, 07 | H | |
| 09 | `enemy.md` phases 1-2 (cheap locks, effect admission) | O | 02, 07 | H | |
| 10 | `engine.md` phases 3-4 (restoring a game, keys as input semantics) | O | 05 | H | |
| 11 | `balance.md` phases 3-4 (`TowerBench`, the three smaller tools) | O | 06 | B | |
| 12 | `content.md` phases 3-4 (`Wave` and the world, wide constructors) | O | 03 | | |
| 13 | `foundations.md` phases 3 and 4.1 (mutation testing, the enum-switch rule) | O | 04 | | |

### Stage 3: the centres

| # | Document and phases | Model | After | Marks | Notes |
|---|---|---|---|---|---|
| 14 | `tower.md` phase 3 (the info pane out of `AbstractTower`) | O | 08 | H | |
| 15 | `enemy.md` phases 3-4 (views, the interfaces, the rest of `DefinedEnemyMob`) | O | 09 | H | may run beside 14; must be integrated before 16 |
| 16 | `tower.md` phase 4 (every remaining part out of the base, steps 1-8) | **F** | 14, 15 | H | Excl. `td.tower`. The first of the two large ones |
| 17 | `tower.md` phases 5 and 5b (narrow `Tower`; the base class goes, ADR 0031) | **F** | 16 | H | Excl. `td.tower`. The second large one |
| 18 | `engine.md` phases 5-6 (the rest of `TowerDefense`, small ones) | O | 10 | H | |
| 19 | `enemy.md` phases 5-6 (affixes as rows, radii in cells) | O | 15 | B | edits `td.level` call sites |
| 20 | `tests.md` phases 2-3 (narrow fakes, `GameEngineTest` proves wiring) | O | 15, 17 | | |
| 21 | `tests.md` phases 4-5 (what the suite does not see; visitor or sealed type) | O | 20 | | you decide phase 5 first: see "Your two decisions" |

### Stage 4: the tower module's shape and names

| # | Document and phases | Model | After | Marks | Notes |
|---|---|---|---|---|---|
| 22 | `tower.md` phase 7 (`UpgradeTree`, the paid unlock goes) | O | 17 | B | changes `TowerBench`'s input shape; rerun the bench |
| 23 | `tower.md` phase 6, steps 1-2 (each leaf into its package) | O | 22 | | Excl. `td.tower` |
| 29 | `tower.md` phase 6, step 3 (rename the five towers; D1 is decided) | O | 23, 28 | B, P | **Excl. the whole repository**: nothing else runs. See below |
| 30 | `balance.md` phases 5-6 (the visitor as a cast, the round tables) | O | 21, 22 | B | phase 6 changes sheets on purpose |

### Stage 5: the UI

| # | Document and phases | Model | After | Marks | Notes |
|---|---|---|---|---|---|
| 24 | `ui.md` phases 1-2 (cheap locks, frame building AWT-free in fact) | O | 15, 17, 18, 23 | H, P | |
| 25 | `ui.md` phase 3 (split the painter; the zones loadout) | O | 24 | H, P | may run beside 26 |
| 26 | `ui.md` phase 4 (one file per tower) | O | 24 | H, P | may run beside 25 |
| 27 | `ui.md` phase 5 (looks as tables, ADR 0018) | O | 25 | H, P | |
| 28 | `ui.md` phase 6 (packages by subject) | O | 26, 27 | H, P | Excl. `td.ui` |

Package 29 (the rename) runs after 28, so the UI moves and the rename do not cross.

### Stage 6: rule files

| # | Document and phases | Model | After | Notes |
|---|---|---|---|---|
| 31 | `tower.md` phase 8, `effect.md` phase 5, `enemy.md` phase 7 | O | 29 | one delegate per document, in parallel |
| 32 | `ui.md` phase 7, `content.md` phase 5, `foundations.md` phases 4.2-4.3, `engine.md` rule lines | O | 29 | one delegate per document, in parallel |

### Stage 7: close-out (yourself)

33. On `main`, alone: `mvn verify`; the harness in three loadouts; the whole balance pipeline; the art sheets.
    Fill in the "Now" column of the scoreboard in `README.md` §8 with what the repository says. Move every
    finished module document to `docs/plans/shipped/quality/`; leave here any that has open phases, with the
    open phases at its top. Delete `PROGRESS.md`'s content into the final report and keep the file as that
    report. Tag `quality-done`.

### About package 29, the rename

- It touches hundreds of files, so it runs with no other delegate alive and from a `main` that has everything
  else integrated.
- The IDE's rename refactoring works only on the checkout the IDE has open. If the `idea` tools answer and the
  IDE has the main checkout open, the delegate works **on `main` directly, without a worktree**, one tower per
  commit. If not, it works in a worktree by moving files and letting the compiler find the rest, as commit
  `dfc68758` did for `td.world`.
- `GameSaveText.FORMAT` is raised once, in the first tower's commit. Saves made before it stop loading
  (ADR 0023): say so in the final report.
- The `jtd-tower-retune` skill's baseline files and every doc that keys on an old id are regenerated or edited in
  the same package.

## Your two decisions

1. **Visitor or sealed type** (`tests.md` phase 5). After package 20, count the fakes that still implement
   `EnemyMob`, `Tower` or `Projectile`. Decide per hierarchy as the document says, write the decision record
   yourself (`docs/adr/0032-...`), and hand package 21 the decision, not the question.
2. **Whether a package's result is good enough to build on.** A delegate can pass `mvn verify` and still have
   split a class along the wrong line. Before starting 16, read what 14 and 15 produced against the four
   values in `README.md` §9; before starting 17, read what 16 produced. If a part does not pass the
   one-sentence test or kept a forwarding method on the base, send it back before the next package builds on
   it. These two reads are the most valuable minutes of the whole run.

## Prompt template for a delegate

Fill in the braces. Keep everything else.

```text
You are carrying out one work package of a code-quality cleanup of jTD, a Java 25 Swing tower-defense game.
You work alone in your own git worktree, on your own branch. Finish the whole package, then report.

WORK PACKAGE {number}: {document}, {phases}
{one or two sentences: what this package achieves and what already happened that it builds on}

READ FIRST, in this order:
1. CLAUDE.md (repository root): the rules every edit follows.
2. docs/quality/README.md section 6: the contract you work under, and section 9: the four values every
   change moves toward (small classes, delegation over inheritance, low coupling, high cohesion).
3. docs/quality/{document}: your instructions. Do exactly the phases named above, in order, no others.
4. What that document lists under "Read first".

HOW TO WORK
- One phase (or one numbered step, where the document says so) per commit. Run `mvn verify` before every
  commit; never commit red. Commit subjects: imperative, capitalized, no trailing period, no footer.
- Refactor only. No test's expected value changes. No gameplay, balance number or wording changes unless the
  document names it.
- Pay debts by deleting lines: your files' lines in checkstyle-debts.xml, an entry in TODO.md, a
  single-class allow in checkstyle-imports.xml. Never add a line to checkstyle-debts.xml, never raise a limit
  in checkstyle.xml, never widen checkstyle-imports.xml to get a change through.
- Stay in your module. Import lines elsewhere may change. Anything more is a hand-off: write it in your
  report and do not do it.
- You are in a worktree: the IDE does not see it. Rename and move by editing and let the compiler find the
  rest. Do not push, do not rebase, do not touch the main checkout, do not spawn agents.
- Do not run td.PerformanceHarness or the balance pipeline for timing or sheet comparison: other agents are
  running and the numbers would mean nothing. The orchestrator runs them after integrating your work.
  {If the document asks for mutation testing or a preview render, say so here: those you do run.}
- If the document is wrong (a class moved, a finding is no longer true, a phase would make the next change
  dearer): do not force it. Skip that step, say why in the report, go on.

{Anything specific: decisions already made, results of earlier packages this one builds on, known traps.}

REPORT, when everything is committed. Be exact; the orchestrator verifies each claim.
1. Branch name and `git log --oneline {base}..HEAD`.
2. Per phase: done, or skipped with the reason.
3. Lines deleted from checkstyle-debts.xml and checkstyle-imports.xml, entries deleted from TODO.md, limits
   lowered in checkstyle.xml. And, if any: every line you could not delete, with what still blocks it.
4. Classes created, each with its one-sentence job and its line count; classes deleted.
5. Tests added, deleted or rewritten, each with why (ADR 0025).
6. Hand-offs: what another module must change, precisely enough to act on.
7. Anything that surprised you: a rule that fought the code, a design question you answered and how.
8. The last `mvn verify` result.
```

## What stays for the user

Collect these in `PROGRESS.md` as they come up and put them at the top of the final report:

- One live pass of the game (`jtd-run`): keys, the dev panel and its shortcuts, level start, restart and
  return to menu, the Upgrades panel. Launching waits for a confirmation click in the IDE.
- IntelliJ's *Unused declaration* inspection (`tests.md` phase 4.1), if the IDE was not reachable.
- Saves made before package 29 no longer load.
- Every phase a delegate skipped, with its reason.

## The final report

In `docs/quality/PROGRESS.md`, and repeated as your last message:

1. The scoreboard of `README.md` §8: before, after.
2. Harness numbers: baseline and final, three loadouts.
3. Per package: commits, what it deleted from the debts file, what it skipped.
4. What is left in `checkstyle-debts.xml` and why each line is still there.
5. Design decisions made on the way (yours and the delegates'), each in two lines.
6. What stays for the user.
