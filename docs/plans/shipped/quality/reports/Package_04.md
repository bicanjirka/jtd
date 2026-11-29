WORK PACKAGE 04 (foundations.md, phases 1 and 2): finished and committed. The last `mvn verify` passed (exit 0) on HEAD 4b3cd8ee. The tree is clean. Nothing was pushed.

## 1. Branch and log
Branch `worktree-agent-a25cf3a2e78eb6e75`. `git log --oneline 3ea9df48..HEAD`:
```
4b3cd8ee Record what phases 1 and 2 of the foundations work found
0edc85ec Give the shell and the missile a flight part instead of a base class
0f68c1bc Hand corner smoothing its curve instead of subclassing it
ac0d5bf3 Narrow Projectile to what the roster and the renderer call
d014e988 Name unread lambda parameters _ and return path coverage in scan order
6c15d717 Type StatModifiers' shared empty bundle and say why its cast is safe
01fbed57 Give a zone's pools and slows a type of their own
a05dd537 Keep a cell's state as one value with its tower as an Optional
524f4189 Take the wedge's angle math from td.path, not from TurretAim
```

## 2. Per phase
- **1.1 (524f4189): done, but the finding was stale.** `InWedgeTargetQuery` already took the heading as a `double`. The real tie to `td.tower` was its calls to the static helpers `TurretAim.angleTo` and `TurretAim.normalizeRadians`.
  - Those helpers moved to the new `td.path.Bearing` (`between`, `normalized`).
  - `TurretAim`'s two static helpers now delegate to `Bearing` instead of keeping a copy. This was a two-body edit in td.tower.
  - The `td/tower/CLAUDE.md` sentence is still true (Cinder passes `turretAim.currentRadians()`), so it is unchanged.
  - ADR 0030 still names the TurretAim allow. I left it, since it is a dated record.
- **1.2 (a05dd537): done.** `Cell` now keeps one `volatile Occupancy` (a private record: `buildable`, `Optional<Tower>`), replaced whole on each write. `Occupancy.OPEN` is a shared constant.
  - `tower()` returns the stored Optional, so reads allocate nothing. Only the EDT's `setTower`/`setBuildable` writes allocate.
  - `getTower()` was removed. `hasTower()` stays.
  - `CellFrameBuilder` never read a cell's tower, so it needed no change.
- **1.3 (01fbed57): done inside td.zone, with no change to td.effect.**
  - Two new package-private enums: `FedPool` (BURN, POISON) and `HeldSlow` (TARRED, CHILL). Each holds its `EffectKind` and builds its effect through a method reference on `Effect`.
  - `ZoneKind` constants now take them as constructor arguments. Its public `fuels()`/`slows()` still return `Optional<EffectKind>`, so the outside callers (ShellKind, MortarTower, TowerSheetText) are untouched. They now return a stored Optional instead of building one on every call.
  - Both `default -> throw` switches are gone.
- **1.4 (6c15d717): done, with one suppression left.** The raw `NONE` became `StatModifiers<?>` (built as `<EnemyStat>`), so the rawtypes suppression went.
  - One `@SuppressWarnings("unchecked")` stays on `none()`, with a comment saying why the cast is safe: the bundle holds no stat.
  - Removing it entirely would need either a class token at the 29 `none()` callers, or a new empty bundle per call, which would allocate on per-tick paths.
- **1.5 (d014e988): partly done.**
  - Unused lambda parameters: six in td.zone now use `_` (four `(_, _) -> {}` in `Zone`, the fallout's Sickened lambda in `ZoneEffects`, and `computeIfAbsent` in `ZoneRoster`). I scanned all ten packages and found no others.
  - `PathCoverage.unbuildableCells` now returns a `SequencedSet` backed by a `LinkedHashSet`.
  - **`AttackProfile`: skipped.** Its booleans are facts (`guaranteedCrit` and `aimed`, each set by its own copy method, plus the hit's `critical`). No boolean picks what a method does.
- **2.1 (ac0d5bf3): done, by narrowing rather than splitting.** By consumer: `ProjectileRoster` calls `doTick` and `isFinished`, `BoardRenderer` calls `accept`, and nothing reads the four position getters through the interface (the frame builder reads them on the concrete types).
  - The getters left the interface, which now has three methods. They stay on both projectiles.
  - I did not split it further, because the roster and the renderer call their methods on the same list.
  - The `wideInterface` debt line is deleted.
  - No test fake implements `Projectile`, so no fake needed changes.
- **2.2 (0f68c1bc): done.** `CornerSmoothing` is one final `PathSmoothing` that is handed a `CornerCurve` (a package-private one-method interface). `ArcCurve.sample` and `QuadraticBezierCurve.sample` are the two curves, as static functions.
  - Two factories build the smoothings: `CornerSmoothing.arc(pull, samples)` and `CornerSmoothing.quadraticBezier(pull, samples)`.
  - The `td/path/CLAUDE.md` sentence about adding a strategy is fixed.
- **2.3 (0edc85ec): done.** `Flight` is a package-private final class (renamed from `AbstractProjectile` via `git mv`). It holds x, y, the previous x and y, and the finished flag, and offers `startTick`, `moveTo`, `moveBy` and `finish`.
  - `CannonballProjectile` and `MissileProjectile` are final, implement `Projectile`, and delegate `doTick`'s start, `isFinished` and `getX`/`getY`/`getPrevX`/`getPrevY` to their flight.
- **2.4: done inside 2.2 and 2.3.** Each commit deleted its own base's debt lines and the rule line it made false, because a commit that makes a line false fixes it in that same commit.
- 4b3cd8ee adds the findings above at the top of foundations.md and the hand-offs under "Hand-offs".

## 3. Debts
- **checkstyle-debts.xml, 4 lines deleted:**
  - `wideInterface` … `projectile/Projectile.java`
  - `baseClass` … `path/smoothing/AbstractCornerSmoothing.java`
  - `baseClass` … `projectile/AbstractProjectile.java`
  - `protectedField` … `projectile/AbstractProjectile.java`
- **checkstyle-imports.xml, 1 line deleted:** `<allow class="td.tower.TurretAim"/>` in the targeting block.
- TODO.md: no entries were deleted (none applied). checkstyle.xml: no limits were lowered.
- What is still blocked: the one `unchecked` suppression in `StatModifiers.none()`, for the reason under 1.4.

## 4. Classes
**Created** (job, lines):

| Class | Job | Lines |
|---|---|---|
| `td.path.Bearing` | angles between board points, and wrapping one to [-π, π) | 29 |
| `td.zone.FedPool` | the pools a zone pulse feeds, each building its effect | 30 |
| `td.zone.HeldSlow` | the slows a zone pulse holds, each building its effect | 32 |
| `td.path.smoothing.CornerCurve` | one corner's curve, the part a corner smoothing varies by | 16 |
| `td.path.smoothing.CornerSmoothing` | rounds corners using the curve it is handed | 102, replaces AbstractCornerSmoothing |
| `td.path.smoothing.ArcCurve` | circular-arc corner curve | 64, was ArcCornerSmoothing |
| `td.path.smoothing.QuadraticBezierCurve` | Bezier corner curve | 33, was QuadraticBezierSmoothing |
| `td.projectile.Flight` | a projectile's position, previous position and finished flag | 68 |

**Deleted:** `AbstractCornerSmoothing`, `ArcCornerSmoothing`, `QuadraticBezierSmoothing`, `AbstractProjectile`, and `Cell.getTower()`.

**Files touched outside the ten packages, each limited to the expressions that had to change:**
- `td/tower/targeting/InWedgeTargetQuery.java` (in scope for 1.1)
- `td/tower/TurretAim.java` (its two static helpers delegate to `Bearing`)
- `td/GameEngine.java` (`towerOn`, `rebuild`)
- `td/TowerPlacement.java` (one line)
- `td/balance/Turn.java` (two lines, now `at.tower()`)
- `td/level/{AmberHive,IronCrossing,LastHour,Rift,StormRidge}Level.java` (the smoothing import, the constant's type and the factory call)
- Tests: `GameEngineTest`, `DevControlsTest`, `balance/LevelPlayTest`, `balance/SearchingPlayerTest`, `cell/CellTest`.

## 5. Tests
No test was added or deleted, and no expected value changed.
- `CellTest`, `DevControlsTest`, `GameEngineTest`: switched to `tower()` (`.isEmpty()`, `.containsSame(...)`, `.orElseThrow()`).
- `GameEngineTest.restartingAWavePutsBackTheGameAsItWasSentAndReplaysTheSameLuck`: its "bought" tower was null all along, because the placement is refused at 0 lives, so `doesNotContain(null)` passed without testing anything. It now reads the click's `Optional` and keeps the same assertion with `ifPresent`. This is a hand-off.
- `GameEngineTest.aProjectileAdvancesOnATickBetweenEnemiesAndTowersMoving`: holds its shell in a local, because `getX` left the interface.
- `AbstractCornerSmoothingTest`, `ArcCornerSmoothingTest` and `QuadraticBezierSmoothingTest` were renamed to `CornerSmoothingTest`, `ArcCurveTest` and `QuadraticBezierCurveTest` (via `git mv`). Their `sampleCorner` calls now call the curve's `sample`.

## 6. Hand-offs
- **tower:** `TurretAim.angleTo` and `normalizeRadians` now only delegate to `td.path.Bearing.between` and `normalized`. Change their callers to use `Bearing` (`AbstractTower:191,262`, `SonarSweep:57`) and delete them.
- **engine:** `GameEngine.markUnbuildableCells` builds a local `HashSet<Point>` and iterates it. Make it a `LinkedHashSet` to match `PathCoverage`.
- **tests:** fix the vacuous assertion in `GameEngineTest.restartingAWave…SameLuck`. The checkpoint wave takes all 5 lives, so the Sniper at (0,3) is never bought. Give the test a level with enough lives, or a wave that leaves some, so the purchase actually happens.
- **content/level:** none needed. The five level files only had to name `CornerSmoothing.arc` / `CornerSmoothing.quadraticBezier`.

## 7. Surprises and decisions
- Two findings were stale: 1.1 (the query already took a heading) and 1.2's `CellFrameBuilder` (it never read the tower).
- The cell state is one `Occupancy` record rather than a bare `volatile Optional<Tower>`, because the buildable flag and the tower change together.
- **Allocation and dispatch, for the harness:**
  - Per frame: none added. `Cell.tower()` and `hasTower()` return or read the stored value.
  - Per tick: one delegation per position or finished read on the projectiles' `Flight`, and one interface call per smoothed corner (load time only). `FedPool.fedWith` and `HeldSlow.heldAt` add one method-reference call per zone touch.
  - Allocation went down: `ZoneKind.fuels()`/`slows()` no longer build an Optional per call.
- Tooling: the worktree sandbox refuses compound shell commands that combine git with other commands, so I ran them as separate calls.

## 8. Last `mvn verify`
Passed (exit 0) on 4b3cd8ee: Spotless, Checkstyle and all tests. There were no flaky failures along the way.