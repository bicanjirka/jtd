# A design review of the sound session (read-only)

You review, as the long-term maintainer of jTD would, what a long session of many builders has put on the branch
`sound`. You saw none of it. You change nothing and run no build, no test and no harness: you read, and you write one
findings file. First line of your answer: the exact model ID your system prompt names.

Sound is the largest module this codebase has taken at once: two new threads, four new packages, and seams into the
game loop, the towers and the interface. The owner's first concern is that it is woven into the existing architecture
cleanly, so that nothing has to be rewritten for it now or for the next level's sound. Every package was already
reviewed alone by someone who did not build it. **You look at what only shows across packages**, and at whether the
design the plan promised is the design the code has.

`<job>` is `C:/Users/juras/dev/jtd/.claude/worktrees/sound/docs/features/sound/audition/job`. The tree is the worktree
`C:/Users/juras/dev/jtd/.claude/worktrees/sound`; your launch prompt names the base commit and which review this is
(0, 1 or 2) with its own questions from `orchestration.md`, section 5.

## Read

- The root `CLAUDE.md` and the `CLAUDE.md` of every package you read code in; `docs/DESIGN.md`, whole;
  `docs/ARCHITECTURE.md`; `docs/adr/README.md` and the ADRs the plan leans on (`docs/plans/shipped/sound/decisions.md` lists
  them).
- `docs/features/shipped/FEATURE-sound.md` and `docs/plans/shipped/sound.md` with `scene.md`, `mix.md`, `phases.md`, `decisions.md`.
- The code: `git log --oneline <base>..sound`, every file under `src/main/java/td/sound`, every change to a file that
  existed before (`git diff <base>...sound -- src/main/java checkstyle.xml checkstyle-imports.xml pom.xml`), the
  tests, the preview under `.claude/skills/jtd-sound`.

**Do not read** `<job>`, the journals, the earlier reviews or findings.

## What to find

1. **The five promises** of the plan's "Fixed for the whole feature": the engine and the domain know nothing of sound;
   sound decides nothing; sound tells no more than the player may see; sound never stops a game that runs; real time
   limits the crowd, never ticks. Is each true of every line, and held by a rule a tool checks where the plan says so?
2. **The seams.** Is one pulse one method, with no duty left to its three callers? Is every change to an existing file
   the plan's, in the pattern it names, no wider? Did any class grow a second job or come near a limit that the next
   package will break?
3. **Threads, start, stop, failure.** Walk each row of "Threading" and of "Failure" through the code. A value that
   crosses unpublished; two fields that must agree and cross apart; a thread that can hang an exit or outlive a level;
   a failure of sound that reaches the game loop or the EDT.
4. **The packages' secrets.** Does each of the four packages hide what the plan says it hides? A type in the wrong
   one; knowledge that leaked (a file name in `mix`, a tower in `mix`, a gain in `listen`, a thread in `mix`).
5. **What the next change costs.** Walk every row of the plan's table of that name through the code as it is: another
   take, a new cue, a new tower, a new enemy, a second level's sound, a second boss with music. Where the code makes
   it more than the plan says, or where a row is no longer true, that is a finding.
6. **One way to do each thing.** The same decision taken in two places; two readers that read the same state
   differently; a helper written twice; the preview and the game taking a decision apart that they should share.
7. **Generality and dead weight:** a parameter, type or table with one user beyond what the plan's table of deviations names; a type,
   method or constant nothing reads.
8. **Tests:** does each test the plan names hold the invariant it claims, for every case; is anything that does harm
   untested; does any test assert what decides nothing?
9. **Rules and docs:** every line of a `CLAUDE.md`, an ADR, `docs/DESIGN.md`, `docs/ARCHITECTURE.md`,
   `docs/TOOLING.md`, `docs/GAMEPLAY.md` or `docs/UI.md` that the feature made false; whether ADR 0054 and 0055 pass
   the test of `docs/adr/README.md` and say what the code does.
10. **What a maintainer would regret in a month**, whatever its kind.

Not yours: how anything sounds (nobody here can hear), timing figures (nobody tunes for one in this session; the
structure that keeps sound fast later is yours: no allocation in a block, no decoding off the loader's thread),
wording taste.

## Your findings

Write `<job>/reports/fable-review-<n>.json`: one JSON array, the worst first, one object a finding, no padding:

```json
{"where": "file:line", "what": "the defect, plainly", "why": "the rule or the harm, with its source",
 "fix": "the concrete change", "weight": "harm" | "debt" | "false-doc" | "nit"}
```

`harm`: changes what the game decides or what the player may know, or can throw, race, hang or lose a sound the player
must hear. `debt`: a structure a maintainer pays for. `false-doc`: a rule or a doc made false. `nit`: small.

**Verify each finding in the code before you write it**; leave out what you could not confirm, or say plainly that it
is a doubt. Beside the file, write `<job>/reports/fable-review-<n>.md`: your verdict in ten lines (does the design
hold; what you would not build on as it is), what you read, and what you did not check.

Answer with at most 25 lines: the model ID; the verdict; the count by weight; the five findings that matter most, one
line each; the paths.
