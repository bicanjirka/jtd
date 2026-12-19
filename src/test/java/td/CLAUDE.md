# How a test is written

Whether something gets a test at all: root `CLAUDE.md`, "Tests".

- Method names are behaviour sentences (`placingOnAPathCellIsRejectedAndCostsNothing`).
- Name fakes by role (`FakeGameHost`, `FakeEnemyMob`), one per role: beside its tests, or in `td.fixtures` once a second package needs it. The same for
  helpers. Reuse, never copy.
- Headless and clock-free: drive the public API and call `doTick(t)` with explicit ticks.
- A test that builds a Swing component runs on the EDT (`@ExtendWith(EventDispatchThreadExtension.class)`):
  Swing's own work on the EDT races a test that builds or drives components on its thread.
- Arrange / act / assert separated by blank lines, no `// given` comments.
- Build wide records through their factory or `td.fixtures`, not a full positional literal
  (except in that record's own test).
- `GameEngineTest` is the integration surface: a gameplay rule must be reachable there, and gets
  a test there only for wiring its unit test cannot see.
- **Test mechanics, never content.** Content is data: an enemy's rank ladder, a tower's base
  stats, an upgrade node made only of `NodeEffects`, an `EffectKind`'s rule, a level's waves. A
  mechanic is code: a trigger, action or trait, a node's `Mechanic`, a `HitBonus` or `Proc`
  piece, targeting, how a tower fires. Test a mechanic on a definition built in the test
  (`EnemyFixtures.liveMob`, `FakeTower`); never assert a built-in entry's stats, abilities,
  numbers or wording. A new test never names a built-in node, enemy or level.
- Built-in content is tested only by rules every entry keeps (`BuiltInEnemiesTest`,
  `TowerStatCatalogueTest`, `TermWordingTest`); the balance pipeline judges its numbers. A content
  change adds no test. When one breaks a test, rewrite that test on a fixture or delete it; never
  edit its expected value. Before deleting a test, make sure the harm it guarded in passing (a
  stat a tower reads, a capability, a proc payload) has a test of its own: a stat a tower reads
  is tested by changing it with `TowerFixtures.buffed`. What decides nothing needs no replacement.
- Expected numbers come from the test's own input or a game rule's formula, never from content
  or from cosmetic constants.
- A damage figure is expected in points, from a bonus or base the test set itself (`TowerFixtures.buffed`), never by
  repeating the code's sum, conversion included: a test that copies the code passes with its bug.
- Each test proves one behaviour no other test proves.
- A test of a figure a panel shows builds its input the way the panel does, not through a
  convenient factory.
