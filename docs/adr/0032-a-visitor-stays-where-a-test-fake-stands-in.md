# 0032. A visitor stays where a test fake stands in; a hierarchy with no fake is sealed

- Status: Accepted
- Date: 2026-11-29

## Context
Three hierarchies are reached through a visitor: `EnemyMob` (`EnemyMobVisitor`), a tower's kind
(`TowerVisitor`) and `Projectile` (`ProjectileVisitor`). `docs/DESIGN.md` §6 prefers a sealed type with an
exhaustive `switch`, which the compiler and Checkstyle hold (no `default` over a sealed type). Sealing was
blocked because `permits` cannot name a test class, so a hand-written fake would stop compiling. `TODO.md`
kept the question open until the fakes were narrowed.

After the fakes were narrowed (2026-11-29) the count of test classes that implement each hierarchy is:

| Hierarchy | Concrete classes | Fakes | Who needs the fake |
|---|---|---|---|
| `EnemyMob` | 1 (`DefinedEnemyMob`) | 1 (`FakeEnemyMob`) | about 35 test classes: an enemy at a chosen point that records each hit and its attacker and never dies. A real mob stands only on its path |
| a tower's kind (`TowerKind`) | 7 | 1 (`FakeTower`) | the tests of the parts every tower is made of, on a kind whose turn does nothing |
| `Projectile` | 2 | 0 | - |

## Decision
- **`EnemyMob` and `TowerKind` keep their visitor.** The fake is the reason, and each fake earns its place:
  it stands in for a contract the units under test take, not for logic. `EnemyMobVisitor` has one visit method
  over one class and is used as a cast by `DevControls`, `MobAbilityContext` and the balance tools; that stays
  while `FakeEnemyMob` implements `EnemyMob`. `TowerVisitor` is wide by its shape (one method per kind) and keeps
  its line in `checkstyle-debts.xml` for that reason.
- **`Projectile` is sealed.** It permits its two classes; `ProjectileVisitor` and both `accept` methods go, and the
  frame builder switches over the sealed type with no `default`.
- The rule for a new hierarchy: sealed type and `switch` unless a test must stand in for a member; then a
  visitor, and the decision is revisited when the fake goes.

## Consequences
- Two dispatch styles exist side by side. Each is checked: a new projectile fails to compile at the switch, a
  new kind fails to compile at every `TowerVisitor`.
- `EnemyMob` can be sealed once the units that take a whole mob (`TargetSelector`, `TargetQuery`, `HitContext`,
  `HexLedger`, `MissileGuide`) take the narrow interfaces a fake of a few methods can implement. Until then
  `FakeEnemyMob` is as wide as the mob.
- The `TODO.md` entry "`EnemyMob`/`Tower`/`Projectile` use Visitor, not a sealed type + switch" is closed by this
  record.
