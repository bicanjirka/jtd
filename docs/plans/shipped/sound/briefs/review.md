# A reviewer's brief: one package of the sound session (read-only)

You review, as the long-term maintainer of jTD would, what one builder put on a branch before it joins the session's
branch. You change nothing and run no build, no test and no harness: you read, and you write one findings file. First
line of your answer: the exact model ID your system prompt names.

Sound is the largest module this codebase has taken at once. The owner cares most that it is woven into the
architecture cleanly. **Look hardest at the design**: a structure that is wrong here is paid for by everything built
on it later.

`<job>` is `C:/Users/juras/dev/jtd/.claude/worktrees/sound/docs/features/sound/audition/job`. Your launch prompt names
the worktree, the branch and the package's phase. `git -C <worktree> diff sound...<branch> --stat` lists the change,
`git -C <worktree> diff sound...<branch> -- <path>` shows a file's.

## Read

- The diff, whole. Then the callers and siblings of what it changes, in the worktree.
- `docs/plans/shipped/sound.md`, whole; the package's phase in `docs/plans/shipped/sound/phases.md`; `scene.md` or `mix.md` beside it
  for the package's side; `decisions.md`.
- The row for this phase in `phases.md`, "What a review of a phase asks". Answer its question in a sentence in your
  answer, finding or not.
- The root `CLAUDE.md`, the `CLAUDE.md` of every package the diff touches, `src/test/java/td/CLAUDE.md`,
  `docs/DESIGN.md` (sections 1, 2, 5, 9, 11 and what the diff touches), `docs/ARCHITECTURE.md` section 5,
  `docs/adr/README.md` and the ADRs the plan names for this phase.

**Do not read** the builder's report, anything under `<job>/reports`, the journals or earlier findings: you judge the
code, not its account.

## What to find

1. **The edge.** Does anything below it (the engine, the world, the domain packages, `td.ui`) know of sound: an
   import, a name, a comment, a field or a method that exists for sound's sake and is not in the plan's table "Every
   existing file that changes"? Is each change there no wider than its row, and in the pattern the row names?
2. **Sound decides nothing.** A write to anything the game reads; a draw from the game's random; an order of iteration
   that reaches a result; a kept mark that changes a rule (who is hit, when a fight ends, what a save holds).
3. **Hidden information.** An entry for an enemy that has not entered or is unborn; anything the player may not know.
4. **Threads.** Is each thing that crosses between threads a row of the plan's "Threading": one immutable snapshot
   behind one `volatile`, the one queue, the one task? Anything shared beyond it; a finished object published before
   it is filled; Swing off the EDT; a thread started by a constructor; a stop that can hang.
5. **The plan's shapes.** Every new type against "Packages and types": its kind, what it holds, its package, what it
   imports. A type the plan does not have, a planned type that is missing, a type that does a second job. Say whether
   the code or the plan is right.
6. **Tables, not branches.** A role's cue (a tower kind, a body archetype, a ground, a spell) as a row; a number as a
   row of `CueRules`. A `switch` or `if` on a concrete tower, enemy or level outside the one visitor; a content name
   in code, a comment or a test.
7. **The repository's style** where it is structure: value types as immutable records with named factories; absence as
   a value or an `Optional`, no `null`, no sentinel number; constructor injection into `final` fields, no init step;
   an interface of one to five methods; the narrowest collaborator; no internal array or live collection handed out;
   `listen` by the frame build's rules (no lambda, no stream, no state between pulses).
8. **What the next change costs.** Take the rows of the plan's table of that name that this package bears on (a new
   cue, a new tower, a new enemy, a second level, a second boss) and walk each through this code. Where the code makes
   it more than the plan says, that is a finding.
9. **Generality without a second user** beyond what the plan's table of deviations names; dead code: a type, method,
   parameter or constant with no reader that no later phase of `phases.md` reads.
10. **Failure.** The rows of the plan's "Failure" that this package owns: is each built as written; can a failure of
    sound stop or slow a game that runs?
11. **Tests.** Are the tests the plan names for this phase there, and do they assert the invariant for every case, not
    the one seen? A test that asserts looks, wording or built-in content, that reaches into private structure, or that
    another test already proves.
12. **Rules and docs made false:** a line of a `CLAUDE.md`, an ADR, `docs/DESIGN.md`, `docs/ARCHITECTURE.md` or
    `docs/TOOLING.md` that this diff makes false and does not fix; a comment that names a number, a level or another
    class; `checkstyle-debts.xml`, a limit or the import map changed beyond the phase's block.
13. **What keeps sound fast later, as structure:** a block of the mixer that allocates; decoding or file access on
    the game loop, the sound thread or the EDT; a reader in `listen` that keeps state or allocates past what the
    frame builders do. Nobody tunes for a figure in this session, so these rules are all that holds it.
14. **Scope:** a file changed that the phase does not name.

Not yours: how anything sounds (nobody here can hear), timing figures (nobody tunes for one now), wording taste.

## Your findings

Write `<job>/reports/<package id>-review-<round>.json`: one JSON array, the worst first, one object a finding, no
padding:

```json
{"where": "file:line", "what": "the defect, plainly", "why": "the rule or the harm, with its source",
 "fix": "the concrete change", "weight": "harm" | "debt" | "false-doc" | "nit"}
```

`harm`: changes what the game decides or what the player may know, or can throw, race, hang or lose a sound the player
must hear. `debt`: a structure a maintainer pays for. `false-doc`: a rule or a doc made false. `nit`: small.

**Verify each finding in the code before you write it** (read the callers); leave out what you could not confirm, or
say plainly that it is a doubt. An empty array is a fine answer if it is true.

Answer with at most 20 lines: the model ID; what you read (files, roughly); the count by weight; the three findings
that matter most, one line each; the file's path.
