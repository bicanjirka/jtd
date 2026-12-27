# Quality work: the test tree and `td.fixtures`

> **Finished on 2026-11-29 (tag `quality-done`); a record of that work, not today's state.** The rules that bind are in the root `CLAUDE.md`,
> `docs/DESIGN.md` and `checkstyle.xml`; what is still open is in `TODO.md`. `checkstyle-debts.xml`, cited here with lines, is empty since.

## Open (2026-11-29, after the run)

Every phase was carried out. One item of its "Done" is not met: `FakeEnemyMob` is 462 lines, not under a hundred. About 35 test classes need an enemy at a chosen point that records hits, and every unit they drive takes `EnemyMob`; it narrows when `TargetSelector.selectFrom` and `HitContext.target` take narrower types (ADR 0032 keeps the visitor for this reason). IntelliJ's whole-project *Unused declaration* inspection (phase 4.1) was swept by script instead: it is the user's.

For one agent. Read [`README.md`](README.md) §6 (the contract) first; it applies to every phase here.

**Scope:** `src/test/java`: 256 test classes, 2,018 tests, 31,800 lines; `td.fixtures` (12 files, 1,200 lines).
**Starts:** phase 1 at once and **before [`tower.md`](tower.md)**. Phases 2 to 5 run beside or after the module
documents, as each says.
**Read first:** root `CLAUDE.md` "Tests", `src/test/java/td/CLAUDE.md`, ADR 0014 (narrow factories and shared fixtures), ADR 0025 (tests guard
harm, not looks), `DESIGN.md` §12.

The test tree follows its rules closely. No test names a built-in node, enemy or level (0 of 2,018); none uses
reflection; none has a `test` or `should` prefix or an underscore; the suite runs in 13 seconds. This document
is about the four places where the tests make production changes dearer than they need to be.

## What is wrong

### 102 tests build a tower with `new`

`new SniperTower(world, x, y)` and its six siblings appear 102 times in the tests. `TODO.md`, "A tower's price
is recorded by a constructor duty", cannot be paid while they do: a constructor parameter would be 102 edits.
ADR 0014 names this exact cost: "A test that needs editing for a change it isn't about is a design leak."
`TowerFixtures` exists (47 lines) and is not the way in.

### `FakeEnemyMob` is as wide as the mob

540 lines, 81 public methods, implementing `EnemyMob` with everything `HitReceiver` (24 methods) and
`EnemyTarget` (12) ask. `DESIGN.md` §12: "A fake stands in for a contract, not for logic." A fake of 81 methods
has logic: each default it returns is a decision a test silently relies on, and it drifts from
`DefinedEnemyMob` with every method added to either.

`EnemyFixtures.liveMob` builds a real mob from a definition written in the test. Root `CLAUDE.md` already says
to test a mechanic "on a definition built in the test (`EnemyFixtures.liveMob`, `FakeTower`)".

### `GameEngineTest` is 2,219 lines

121 tests. Root `CLAUDE.md`: "a gameplay rule must be reachable there, and gets a test there only for wiring its
unit test cannot see." At 121 tests some rules are proved twice, once in their unit and once here, and the
second proof is the expensive one (a whole engine per test, and the file every engine change must read).

### The visitor question (`TODO.md`)

"`EnemyMob`/`Tower`/`Projectile` use Visitor, not a sealed type + switch": sealing is blocked because `permits`
cannot name the test fakes. So the fakes decide a production design. With `DefinedEnemyMob` the only concrete
mob, `EnemyMobVisitor` has one implementation to visit, which `DESIGN.md` §6 lists under "A visitor with a single
visit method over a single class: nothing, call the class".

### Nothing finds code only tests call (`TODO.md`)

And nothing reads mutation results, though `pom.xml` has PIT configured.

## Phases

### Phase 1. Towers in tests come from `TowerFixtures` (before `tower.md`)

1. Give `TowerFixtures` one factory per need the 102 sites show: a tower of a type at a cell in a world
   (`TowerFixtures.sniper(world, x, y)` or `tower(Type, world, x, y)` returning the leaf type where the test
   needs it). Count the distinct shapes first; expect two or three.
2. Move the sites, one test package per commit. No assertion changes.
3. Checkstyle, tests only: a `RegexpSinglelineJava` with the `testOnly` id rejecting
   `new (Sniper|Splash|Pulse|Mortar|Seeker|Cinder|Aura)Tower\(` outside `td.fixtures` (a second
   `SuppressionSingleFilter` exempts the fixtures package). The rule is what keeps site 103 from appearing.
   When `tower.md` renames the towers (decision D1), the pattern is renamed with them.

### Phase 2. Narrow fakes (with `enemy.md` phase 3)

1. Tabulate which tests use `FakeEnemyMob` and which of its methods each relies on. Three groups are likely:
   tests that need a position and a liveness (targeting), tests that need a hit to land (hit bonuses, procs),
   tests that need effects and stats to be real.
2. The third group moves to `EnemyFixtures.liveMob`: the real value types cannot drift.
3. As `enemy.md` splits `HitReceiver` and `EnemyTarget`, each of the first two groups gets a fake of the narrow
   interface it takes, beside its tests (root `CLAUDE.md`: one per role, in `td.fixtures` once a second package
   needs it).
4. `FakeEnemyMob` shrinks to what is left, or goes. `FakeTower` (177 lines) extends the base class; once
   `tower.md` phase 5b composes a tower from parts (ADR 0031), a test builds a real tower with a fake of the
   one part or behaviour it is about, and `FakeTower` goes.

### Phase 3. `GameEngineTest` proves wiring

1. For each of the 121 tests, name the rule and find its unit test. Table in the commit body: rule, unit test
   or "none", what the engine test adds (the phase order, a listener firing, a request consumed on the next
   tick, a save round trip).
2. Where the unit test proves the rule and the engine test adds no wiring, delete the engine test (root
   `CLAUDE.md`: "Each test proves one behaviour no other test proves").
3. Where there is no unit test and the rule could be tested on values, that is a design note for the owning
   module, not a reason to keep growing this file: write it under "Hand-offs".
4. Do not split the file by theme for size. If it is still over a thousand lines after step 2, it is because
   the engine has that much wiring, and that is `engine.md`'s finding, not this one's.

### Phase 4. What the suite does not see

1. **Code only tests call.** Run IntelliJ's whole-project *Unused declaration* inspection with "When entry
   points are in test sources, mark callees as used" unchecked (`TODO.md` has the recipe; the `idea` MCP server
   can run inspections when the IDE is open). Delete what is dead; keep the read-only seams a test watches a
   tower through, and list them in the commit so the next run can skip them. Then rewrite the `TODO.md` entry as
   the recipe alone, or delete it.
2. **Mutation testing, once per module.** Each module document's agent runs PIT on its package as part of its
   baseline; `foundations.md` phase 3 has the commands and the rule for reading the result (ADR 0025 decides
   which survivors matter). Here: run it for `td.tower.targeting`, `td.tower.upgrade` and `td.save`, the three
   places a silent defect changes who is hit, what can be bought, and what a save restores.

### Phase 5. Visitor or sealed type: decide, and record it

After phase 2, count the fakes that still implement `EnemyMob`, `Tower` or `Projectile`.

- **If none are left for a hierarchy:** seal it. The `accept` methods and the visitor interface go, the frame
  builders switch over the sealed type with no `default`, and the three visitor-as-cast sites (`DevControls`,
  `RunRecorder`, `TowerWorkTally`) call the class. One hierarchy per commit, `EnemyMob` first (one concrete
  class). New decision record: it reverses a recorded choice.
- **If fakes remain and earn their keep:** keep the visitor, and replace the `TODO.md` entry with one line in
  the decision record saying the fakes are the reason. Either way the entry leaves `TODO.md`.

This is the one phase with a real design choice. Write the record first, with the count that decided it.

## Hand-offs

- `tower.md`: starts after phase 1; its phase 4.5 (the price parameter) then touches `TowerFixtures` only.
- `enemy.md` phase 3 and `tower.md` phase 5 drive phase 2's pace.
- `engine.md`, `balance.md`: the visitor-as-cast sites, after phase 5.
- Phase 4 (package 21, without the IDE): the whole-project *Unused declaration* inspection is still owed; the word
  sweep finds only members whose name is unique. Found and left to their module:
  - `tower.md`: no caller in `src/main` for `LowestHealthSelector`, `Reach.withQuery` and `widenedBy`,
    `UpgradeRemoval.paid`, `TowerHits.potencyOfHit`, `TowerUse.allUnused`, `VolleySpec.isVolley`,
    `PulseSpec.deepToll`, `SniperShot.withBonusDamage`, `UpgradeState.countInTier`, `Proc.onCrit`, the
    `HitCondition` records `FreshTarget`, `FocusAtLeast`, `TargetRankAtLeast`, `TargetHealthBelow` and
    `BeyondRangeShare`, `HitScaling.PerRangeShare` and `PerStackOf`, the `TowerModifiers` factories
    `rangePercent`, `buffDuration`, `minimumRange`, `projectileSize`, `chainLoad`, `payloadLoad`, `heavyLoad` and
    `nukeLoad`, and `UpgradeTree.withCluster`, `withFork` and `withTiers` (only tests build trees with them).
    `PathPlanner.isOnBranch`'s walk through a branch behind a branch is untested (three nested clusters).
  - `balance.md`: no production play builds any `Rules` but `standard()`; `LevelPlay.saveBefore` and the play from
    a save are reached only from `LevelPlayTest`; no report reads `PlayRecord.Watch.towers`.
  - `enemy.md`/`tower.md`: `AttackProfile.withGlancingPenetration` and `withCritsPierceShields` are mechanics no
    content uses.

## Done

No `new XTower(` outside `td.fixtures`, held by Checkstyle; `FakeEnemyMob` under a hundred lines or gone;
`GameEngineTest` holding only tests whose table row says what wiring they prove; the dead-code and visitor
entries gone from `TODO.md`; a decision record for phase 5.
