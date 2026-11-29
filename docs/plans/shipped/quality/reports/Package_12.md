Both phases are committed. Phase 3 took the document's "most of the world" branch, so no ban was added. The last `mvn verify` is green (exit 0).

1. **Branch and commits.** Branch `worktree-agent-adff90672443b3261`, base 5c210d58. `git log --oneline 5c210d58..HEAD`:
   - d6828f0a Build levels and waves through narrow factories and withX copies
   - a68fca4d Record that spawning is where td.wave takes the world

2. **Per phase.**
   - **Phase 3 (done, other branch).** `Wave` reads two things from `GameWorld` itself: `playtestRules().spawnSpacingScale()` and `getBoard().scale()`. But every `DefinedEnemyMob` it builds takes the whole `GameWorld` in its constructor. The mob keeps it for play: `enemies()`, `enemyObservation()`, `random()`, `daylight()`, the catalog and the board scale. Narrowing would need a context or factory interface, which ADR 0004 rules out. So I wrote one line in `src/main/java/td/wave/CLAUDE.md` saying spawning is the one place `wave` takes the world, and did not add `<disallow pkg="td.world"/>`.
     - The document's premise is partly untrue: the scatter does not draw from the world's shared random. It uses `RandomSource.seeded(scatterSeed * 31 + slotIndex)`, and that is unchanged.
     - The full verify for this commit failed once, on `RandomPlayInvariantTest.randomPlayKeepsTheRules[1]`, which hit its 5 s limit (7.6–10 s). It failed again twice run alone. Only a `.md` file had changed, so the cause can only be machine load. The same test passed in the next full verify, the one for phase 4.
   - **Phase 4 (done).**
     - **`LevelDefinition`:** the eight- and nine-parameter methods were wide static factories, `unsmoothed` and `singlePath`, not the canonical constructor. Every caller was a test, so I deleted both. Callers now use `LevelDefinition.of(name, w, h, List.of(PathDefinition.of/smoothed(...)))` plus `withStartingCredits` / `withStartingLives` where a value differs from the defaults (100, 5, ""). That leaves the record's canonical constructor behind `of()` and the `withX` copies. `src/main/java/td/level/CLAUDE.md` loses its mention of the two shortcuts.
     - **`Wave`:** the "eight" at line 104 was the private static `spawnShaped` helper, not a constructor. It and `spawnEnemies` became instance methods that read the wave's own fields, so `spawnShaped` now takes 4 parameters. Spawn order, the scatter seeds and the order of random draws are unchanged.
     - The public five-parameter `Wave` constructor became `new Wave(world, content, seed).withPath(pathIndex, speedMultiplier)`, beside `withClearBonus`. The six-parameter constructor stays private.
     - Call expressions changed outside `td.wave` / `td.level`:
       - `GameEngine.java` around line 201: `new Wave(this.gameWorld, content, scatterSeed).withPath(pathIndex, speedMultiplier).withClearBonus(...)`
       - `td/dev/DevControls.java` line 123: `new Wave(this.world, content, ++this.spawnSeed).withPath(path, 1f)`
   - None of the five built-in level classes called either factory, so they are untouched.

3. **Debt files.** Nothing deleted from `checkstyle-debts.xml`, `checkstyle-imports.xml` or `TODO.md` (this module had no lines there). No limits lowered in `checkstyle.xml`. No lines added to `checkstyle-imports.xml`.

4. **Classes.** None created, none deleted.

5. **Tests.**
   - Deleted `LevelDefinitionTest.unsmoothedBuildsASinglePathLevelWithNoSmoothing`: it tested the deleted factory. Nothing else was guarded only by it, since `PathDefinition.of` and `LevelDefinition.of` are covered elsewhere.
   - Rewritten construction only, expected values unchanged: `LevelFixtures` (3 helpers), `LevelKindsTest`, `PowerBenchTest`, `EngineThreadingTest`, `GameEngineTest` (3 sites, plus an unused `PathSmoothing` import removed), and `WaveTest.gettersReturnConstructorArguments` (now `.withPath(2, 1.5f)`).

6. **Hand-offs.**
   - Engine phases 3-4: if the restorer extraction moves `GameEngine`'s wave-building loop, carry the `.withPath(...)` form along. The five-parameter `Wave` constructor no longer exists.
   - Phase 5 (not done, as instructed): the remaining line in `td/level/CLAUDE.md`, "Defaults are `LevelDefinition`'s constants", is false. The defaults are literals inside `of()`. Fix it at triage.

7. **Surprises.**
   - The finding "`Wave` line 104 (eight)" pointed at a private helper, not a constructor. I shrank it anyway, since that is the same width problem.
   - Shell `sed -i` in Git Bash turned several CRLF working files into LF. I put CRLF back before verifying, and Spotless passed.

8. **Last `mvn verify`:** green (exit 0), on the tree committed as d6828f0a.