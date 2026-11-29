# Quality work: `td.balance`

**Shipped 2026-11-29** (tag `quality-done`). What each package did and left is in [`PROGRESS.md`](../../../quality/PROGRESS.md).

**Found wrong (package 06):** phase 1's finding that `TowerSheet.SUPPORT` does not exist is wrong: the list of
support towers is that private constant in `TowerSheet`, and the `tower-retune` skill names it rightly.

For one agent. Read [`README.md`](../../../quality/README.md) §6 (the contract) first; it applies to every phase here.

**Scope:** `td.balance`: 26 files, 6,700 lines, 86 tests in 1,500 lines.
**Starts:** at once.
**Read first:** `docs/BALANCE.md`, the `jtd-balance-tools` and `tower-retune` skills, ADR 0010, ADR 0021.
**Proof:** the pipeline's stored output. Before the first edit run the whole pipeline in a `git worktree` of
the starting commit and keep `target/balance/`; after each phase run the stage you touched and diff. A refactor
changes no byte of any sheet. (Another session may be retuning in the shared checkout: the worktree keeps the
comparison on known code.)
**Not in scope:** any number, verdict threshold or price. `TODO.md`'s balance entries ("Only Iron Crossing is
tuned", "The rank retune has not reached the tower sheets", the placeholder-number entries) are game work for
the retune skill, not this document.

## What is wrong

### Two reports are each four programs

| File | Lines | Methods | Inside |
|---|---|---|---|
| `TowerReport` | 965 | 73 | argument handling (`main`, `towerNamed`), reading the bench's sheets, pricing (`priced`, `towerPrice`, `sharedPrice`), judging (`judged`, `pickVerdicts`, `tierVerdict`, `clusterPicks`, `findings`), wording and layout (`print`, `number`, `readable`, `times`, `stageName`), seven nested records |
| `TowerBench` | 903 | 64 | argument handling (`main`, `option`), scenario authoring (`scenarios`, `lone`, `ranked`, `partners`, `lane`), build enumeration, running plays (`engine`, `resolve`), thresholds, wording (`header`, `described`), six nested records |

Both are in `checkstyle-debts.xml`. The judging rules are the part a defect would do harm in: a wrong verdict
moves a price, and prices are what the player decides on (ADR 0025). They are private methods of a class whose
`main` prints, so they are tested through text or not at all, and mutation testing skips them by pattern
(`pom.xml` excludes `td.balance.*Report`).

`EnemyPowerReport` (480), `WavePowerReport` (463) and `PlayCheck` (446) have the same shape at half the size.

### The module has no rule file

6,700 lines and no `td/balance/CLAUDE.md`. The usage lives in `docs/BALANCE.md` (391 lines) and two skills, which
is the right place for usage. What is missing are the constraints an edit can break, which today are known only
by reading the code:

- each stage reads only what the stage before it stored, never recomputes it;
- a play is reproducible from its seed and its action log;
- nothing in the game imports `td.balance` (now checked) and a balance tool drives the engine only through its
  public API with `GameHost.noOp()`;
- a tool prints through one page writer, so every sheet has one format.

### Stale names in the docs agents steer by

- `docs/BALANCE.md` lines 316 and 373 name `TowerSheet.NOT_JUDGED`; the constant is `TowerReport.NOT_JUDGED`.
- `.claude/skills/tower-retune/SKILL.md` line 85 names `TowerSheet.isJudged`, which does not exist, and line 263
  `TowerSheet.SUPPORT`, which is not in `TowerSheet`.

A retune session that follows them greps for nothing.

### Debts from `TODO.md`

- **The round tables undercount a cheap build once a higher tier's bonus is open** (`TowerRounds.best`,
  `TowerBench.buildsOf`). It changes sheets, so it is the one phase here that is not a refactor.
- **The visitor as a cast**: `RunRecorder` and `TowerWorkTally` visit an `EnemyMob` only to reach
  `DefinedEnemyMob`.

### Smaller

- 49 direct `System.out` calls across six tools, beside a `ReportPage` that exists to lay a page out.
- `RunRecorder` knows 32 other types (debts file, `fanOut`): it records enemies, towers, casts and the economy
  in one class. One recorder per subject, composed.
- 8 hash collections, 5 of them in `RunRecorder`: a recorder's output order must not follow a hash. Check each
  that is iterated when the record is written.
- 5 `isPresent`/`get` pairs; 8 boolean parameters, one per tool: each is probably a flag from the command line
  travelling inward as a mode (`DESIGN.md` §3, control coupling).
- `LevelPlay` line 137 takes seven parameters.

## Target shape

Every tool is the same four steps, each its own unit:

```mermaid
flowchart LR
    args[arguments<br/>a record of options] --> measure[measure or read<br/>the stage's input]
    measure --> judge[judge<br/>pure: values in, verdicts out]
    judge --> page[page<br/>ReportPage: text out]
```

- `main` parses into an options record and calls the steps; it is the only place that prints or exits.
- The judging step is a pure function of the measured values: tested on values built in the test, and open to
  mutation testing.
- One writer puts text on the console and in `target/balance/`.

## Phases

### Phase 1. Fix what misleads

1. Correct the three stale names in `docs/BALANCE.md` and the `tower-retune` skill; read both documents once
   against the code and fix any command or file name that no longer exists.
2. Write `td/balance/CLAUDE.md`: the four constraints above, ten lines at most. No usage, no history.
3. The `isPresent` pairs; the hash collections that are iterated.

### Phase 2. `TowerReport`

1. Extract the verdict rules into a class that takes the bench's parsed rows and returns verdict values
   (`Price`, `Pick`, `NodeWorth`, the tier and cluster verdicts already exist as nested records: they move out
   with it). No printing, no file access.
2. Move the existing `TowerReportTest` cases that assert verdicts onto the new class, built from rows written
   in the test. Add cases only for a rule that had none; the expected values come from the rule's formula and
   the test's own rows, never from a stored sheet.
3. Extract the page (wording, columns) onto `ReportPage`.
4. `main` is what is left. Delete the `fileLength` line.
5. Narrow the pitest exclusion in `pom.xml` so the verdict class is a mutation target, run
   `mvn test-compile pitest:mutationCoverage -Dpit.targetClasses='td.balance.<the class>' -Dpit.targetTests='td.balance.*'`
   once, and put the surviving mutants that matter in the commit body (a boundary nobody tests is the usual one).

### Phase 3. `TowerBench`

1. Scenario authoring (which enemies a tower is measured against) is content of the bench: a table in a class
   of its own.
2. Build enumeration and play running become the measuring step; thresholds a pure step.
3. As phase 2 for the page and `main`. Delete the `fileLength` line.

### Phase 4. The three smaller tools

`EnemyPowerReport`, `WavePowerReport`, `PlayCheck`: the same four steps where the file does not already have
them. Then one way to the console: `System.out` only in `main` methods and the writer.

### Phase 5. The visitor as a cast

Wait for `tests.md` phase 5 (visitor against sealed type). If it decides for a direct query, `RunRecorder` and
`TowerWorkTally` ask the mob (`definition()`, the abilities cast) through `EnemyMob`; if it keeps the visitor,
close this item with a line in `TODO.md` saying why the cast stays.

### Phase 6. The round tables (changes sheets)

`TODO.md`'s entry is the plan: the bench measures each stage's build at every higher tier's XP too, and
`TowerRounds.best` takes the row at the round's open tier. Run `TowerBench`, `TowerReport`, `WavePowerReport`
after it and state in the commit which round rows moved and by how much. Skip this phase if a retune session is
in flight on the same sheets; say so at the top of this document.

## Hand-offs

- `engine.md` phase 2: `BoardSurvey` may move out of this package, if the harness is its second user.
- `tower.md` phase 7: `TowerBench` loses the paid unlock when the tree does.

## Done

`TowerBench.java`, `TowerReport.java` and `RunRecorder.java` gone from `checkstyle-debts.xml`; `target/balance/` identical to the
starting worktree's for every stage except phase 6's; a rule file of at most ten lines; the docs and the skill
name only what exists.
