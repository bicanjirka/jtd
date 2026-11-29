# Quality work: the leaves, the values and the small actors

**Shipped 2026-11-29** (tag `quality-done`). What each package did and left is in [`PROGRESS.md`](../../../quality/PROGRESS.md).

For one agent. Read [`README.md`](../../../quality/README.md) §6 (the contract) first; it applies to every phase here.

**Found while doing phases 1 and 2:**

- 1.1: `InWedgeTargetQuery` already took the heading as a number. What tied it to `td.tower` was the two static
  angle helpers on `TurretAim`; they moved to `td.path.Bearing`, and `TurretAim`'s helpers now delegate to it.
- 1.2: `CellFrameBuilder` never read a cell's tower, so it needed no change.
- 1.5: `AttackProfile`'s booleans are facts (`guaranteedCrit`, `aimed`, a hit's `critical`), each set by its own
  copy; none picks what a method does, so it was left as it is.
- 2.1: no consumer read `Projectile`'s four position getters through the interface; they left it (three methods),
  and it was not split further, since the roster and the renderer call theirs on the same list.
- 2.4 was done in 2.2 and 2.3: each commit deleted its base's debt lines and the rule it made false.
- 3, `td.stat` (246 mutants): 45 not killed before, 34 after. What is left decides nothing: `EnemyStat.inline`'s
  glosses and the other wording, `equals`/`hashCode`/`toString`, `StatBreakdown.changed` (whether a row shows its
  sources), a point exactly on a field's edge, and `StatModifiers.scaledBy`, which nothing in `src/main` calls.
- 3, `td.damage` (75 mutants): 3 survive, none harm, so no test was added: penetration of a mitigation at or below
  zero returns it (armor and magic resist are clamped at zero, so 0 either way), recording a zero hit adds nothing
  either way, and `DamageMix.dominant`'s tie, which nothing in `src/main` calls.
- 3, `td.economy` (70 mutants): 4 survived before, 2 after. Left: `freeBuild()` always on, read only by the header's
  free-build tag (looks; what free build decides is tested through `canPay`, `doPay` and `refundOf`), and a status
  term's title (wording).
- 4.1: the rule (`enumSwitchDefault`) matches a `default` in a switch whose every label is a bare name. Over
  `src/main` it finds 10 arms in 8 files, all enum switches, and none of the 15 other `default` arms (text, number,
  char, a qualified int constant, patterns): no false positive. It misses `case E.A` and `case null, default`, and
  would take a bare int constant for an enum; none exists. The 8 files are in `checkstyle-debts.xml`.

**Scope:** ten small packages, 89 files, 4,400 lines:

| Layer | Package | Files | Lines | Tests |
|---|---|---|---|---|
| leaf | `td.util` | 5 | 225 | 7 |
| leaf | `td.term` | 4 | 306 | 15 |
| leaf | `td.damage` | 9 | 422 | 18 |
| leaf | `td.board` | 4 | 133 | 4 |
| leaf | `td.path` (+ `smoothing`) | 13 | 559 | 41 |
| value | `td.stat` | 25 | 1,199 | 18 |
| value | `td.economy` | 7 | 321 | 27 |
| actor | `td.cell` | 3 | 183 | 13 |
| actor | `td.projectile` | 12 | 469 | 16 |
| actor | `td.zone` | 7 | 576 | 18 |

**Starts:** at once.
**Read first:** `docs/DESIGN.md` §2 and §7, ADR 0008, ADR 0030, and the rule file of each package that has one
(`damage`, `economy`, `stat`, `term`, `path`, `zone`).
**Harness:** phases that touch `td.stat`, `td.projectile` or `td.zone` (all per-tick).

These packages are the part of the codebase that is already what the design guide describes: small, immutable,
with an algebra, no file over 200 lines. They are also what everything else stands on, so the aim here
is different from the other documents: **lock what is good so it stays good, and remove the few exceptions.**
Expect a few days of small commits, not a restructuring.

## What is wrong

### The layer map has four single-class lines; two are debts

`checkstyle-imports.xml` allows `td.cell` one class of `td.tower` (`Tower`: a cell holds its tower) and
`td.tower.targeting` one (`TurretAim`, for `InWedgeTargetQuery`). The first is the model. The second is a query
asking a turret for its heading: it could take the heading (a `DoubleSupplier`, or the angle at the call).
Targeting is shared by `td.projectile` and `td.zone`, which the map bans from `td.tower`, so this is the one
thread by which they still hang on it.

### `Cell` keeps its tower as a nullable `volatile`

`Cell.tower` is `null` for an empty cell (`this.tower != null` twice). Root `CLAUDE.md`: absence is a value or an
`Optional`, never `null`. `Cell` is read across threads (the EDT owns it, the frame build reads it), so the fix
is one `volatile Optional<Tower>`, or better one published value for the cell's state.

### `td.stat` has two `@SuppressWarnings` and thin tests

`StatModifiers` suppresses an unchecked cast twice (lines 16, 27): the generic `none()` identity, probably. Say
in a comment why the cast is safe, or remove the need (a typed empty per key enum).

`td.stat` is 1,200 lines with 18 tests. It is "the one stat formula" for both sides (`ARCHITECTURE.md` §7), so a
defect in it is harm on every enemy and every tower. Most of its coverage is indirect, through
`DefinedEnemyMobTest` and the tower tests. Measure it rather than guess: phase 3.

### `Projectile` has seven methods, and two small base classes share code

`Projectile` is in `checkstyle-debts.xml`. Check which consumers use which (the roster ticks, the frame builder
visits).

ADR 0031: code is shared by a part the owner holds, never by a base class. Two small bases remain here:

- `AbstractProjectile` (68 lines, two `protected` fields; `CannonballProjectile` and `MissileProjectile` extend
  it). What they share is a flight: a position, a speed, whether it is over.
- `AbstractCornerSmoothing` (98 lines; `ArcCornerSmoothing` and `QuadraticBezierSmoothing` extend it and supply
  "only one corner's curve", as `td/path/CLAUDE.md` says). The variation is one function.

### Smaller

- `td.zone.ZoneEffects`: two switches handle the few `EffectKind`s a zone feeds or holds and end in
  `default -> throw`. That is the quick guide's row "switch over part of a wide enum: split the enum into one
  type per role" (`DESIGN.md` §14): the zone's pools and slows are a small closed set of their own, or a query
  the kind's rule answers. The check written for sealed types does not see enum switches; phase 4.1 adds one that does.
- `td.zone.ZoneRoster.pulse`: a lambda parameter the body does not read is `_` (root `CLAUDE.md`). Search the
  ten packages for the same.
- `td.damage.AttackProfile`: 198 lines, three boolean parameters. Facts (`critical`) are fine; a boolean that
  picks what the callee does becomes two factories.
- `td.path.PathCoverage` returns a `HashSet<Point>` that `GameEngine` iterates. Marking cells is
  order-independent, but return it in a fixed order (`LinkedHashSet` or a sorted list) so no later caller has
  to think about it.
- `EconomyLedger` and `DamageTally` each keep a `volatile` beside other state: read them against the threading
  rules (`EconomyLedger` computes under its lock and fires outside it; that is the documented exception).

## Phases

### Phase 1. The exceptions

1. `InWedgeTargetQuery` takes the heading, not the `TurretAim`. Delete `<allow class="td.tower.TurretAim"/>`
   from `checkstyle-imports.xml`; `td.tower.targeting` then imports nothing of `td.tower`. Update the sentence
   about `InWedgeTargetQuery` in `td/tower/CLAUDE.md` if it becomes false (coordinate with `tower.md` if that
   agent is active: it is one line).
2. `Cell`: absence as a value. `CellTest`, the placement tests in `GameEngineTest` and `EngineThreadingTest`
   are the proof.
3. `ZoneEffects`: no `default` that throws; a type or a query that makes the wrong kind impossible to pass.
4. `StatModifiers`: the two suppressions.
5. Unused lambda parameters, `PathCoverage`'s order, `AttackProfile`'s booleans.

### Phase 2. `Projectile` and the two base classes

1. Tabulate `Projectile`'s seven methods by consumer. Split if two consumers use disjoint halves; if every
   consumer uses all seven, keep it and say so in the commit. Delete or keep its `wideInterface` line.
2. `AbstractCornerSmoothing` becomes one `final` smoothing that is handed the corner's curve as a function (a
   one-method interface, the two curves its two implementations, or two lambdas). The functional form of a
   template method. `PathSmoothingTest` and its siblings are the proof.
3. `AbstractProjectile` becomes a small flight part both projectiles hold; each is `final` and implements
   `Projectile` by delegating.
4. Delete the two `baseClass` lines and the `protectedField` line; fix the sentence in `td/path/CLAUDE.md`.

### Phase 3. Find out what the stat formula's tests miss

Mutation testing exists and has never been part of a review. Run it for the three packages where a silent
defect costs most:

```bash
mvn test-compile pitest:mutationCoverage -Dpit.targetClasses='td.stat.*' -Dpit.targetTests='td.*'
mvn test-compile pitest:mutationCoverage -Dpit.targetClasses='td.damage.*' -Dpit.targetTests='td.*'
mvn test-compile pitest:mutationCoverage -Dpit.targetClasses='td.economy.*' -Dpit.targetTests='td.*'
```

(`targetTests` is wide on purpose: these packages are tested mostly from above.) Read
`target/pit-reports/index.html`. For each surviving mutant decide by ADR 0025: would the defect change what the
game decides or what the player may know? If yes, write the test on values, in the package (a formula boundary,
a rounding direction, a clamp). If no (wording, a cosmetic branch), leave it. Put the surviving-mutant count
before and after in the commit body. Do not chase a percentage.

### Phase 4. Lock the shape

1. **Enum switches.** Try a Checkstyle rule for a `default` in a switch whose cases are all bare enum constants
   (`MatchXpath` over `LITERAL_SWITCH` with no pattern and no literal case). Run it over `src/main`; there are 21
   plain `default` arms in 17 files, some over text or numbers, which are right. If the rule separates the two
   cleanly, add it with the violators in `checkstyle-debts.xml` as the existing rules are; if it cannot, drop
   the idea and say why in the commit.
2. **Leaves stay small.** Nothing to add: the length and fan-out limits and the import map already hold them. Confirm each
   of the ten packages has its block in `checkstyle-imports.xml` and that the block says what the package's
   one-line description in root `CLAUDE.md` promises.
3. **Rule files.** `damage` (9 lines), `term` (9), `economy` (18), `stat` (25), `path` (19), `zone` (30) are the
   size a package rule file should be. Triage each (contract step 5) and keep them that size; they are the
   model for the large ones.

## Hand-offs

- `tower.md`: the `InWedgeTargetQuery` call sites pass a heading (phase 1.1).
- `engine.md`: `TowerPlacement` and `GameEngine` read a cell's tower as a value (phase 1.2).
- `ui.md`: `CellFrameBuilder` likewise (it never read the tower: nothing to do).
- `tower.md`: `TurretAim.angleTo` and `normalizeRadians` only delegate to `td.path.Bearing.between` and
  `normalized`; inline them at their callers (`AbstractTower`, `SonarSweep`) and delete them.
- `engine.md`: `GameEngine.markUnbuildableCells` unions the paths' coverage into a `HashSet` and iterates it;
  make it a `LinkedHashSet` like `PathCoverage`'s result.
- `tests.md`: `GameEngineTest.restartingAWavePutsBackTheGameAsItWasSentAndReplaysTheSameLuck` buys a Sniper after
  the wave has taken every life, so the click is refused and its "the bought tower is gone" assertion holds
  vacuously; give the level enough lives (or a weaker wave) that the tower is bought.

## Done

No base class left in these packages; two single-class lines left in the import map (`Tower` in `cell`, `CellHighlight` in `ui.render`), both the
model and not debts; no `null` for an empty cell; the mutation reports read once and the harm-class survivors
tested; six rule files no longer than they are now.
