I've finished phases 1, 2 and 3 on branch `worktree-agent-a6d747cb933f56180`, six commits on top of 0403064b. The last `mvn verify` passed: 1991 tests, BUILD SUCCESS. One finding up front: the document's phase 1 step 2 can't be done as written, because Checkstyle's `wideInterface` rule caps an interface at 5 methods. I changed the shape to fit, and explain it below. `Effect.java` is still over the length limit (620 lines), so its `fileLength` debt stays.

The worktree started at b003eadc. I fast-forwarded it to 0403064b before editing anything. That is the same result as the reset you asked for: clean tree, HEAD at "Start the quality run's progress record", and `docs/quality/effect.md` present.

**1. Branch and log**

`git log --oneline 0403064b..HEAD`:
```
f4d2e6b8 Split SourceShare along its two consumers and settle absence in effects
7f9585e4 Split the stacking rules and the pool burn out of ActiveEffects
93b4dccb Write the stacking rules in ActiveEffects without null checks
5a3fa370 Name every family a partial effect transition throws for
86c2ef7e Make every effect family answer its key, slow and clock
67c55c06 Let effect dynamics answer the questions whose fallback is an identity
```

**2. Per phase**

- **Phase 1 (67c55c06, 86c2ef7e, 5a3fa370): done, with a changed shape.** Step 2 says to put the "nothing" answers on `EffectDynamics` as default methods. That needs about 15 methods, and `wideInterface` allows 5 per interface. Writing every variant into each switch instead was tried: it was unreadable and made `Effect` longer. What I did:
  - `EffectDynamics` is split into two sealed families by how they keep time: `Shares` (`HealOverTime`, `ShieldPool`, `StackShares`, a clock per source) and `OneClock` (the other eight).
  - Each interface holds at most 5 methods:
    - `EffectDynamics`: default answers `ice()`, `grownSlow(int)`, `stacks(int cap)`, and abstract `from(AttackOrigin)`, `slowStrength(float)`. All eleven variants implement the two abstract ones.
    - `Shares`: abstract `remainingTicks()` and `retimed(time)`, default answers `heals()`, `shields()`, `stackShares()`. These return a new empty `none()` value, the identity of joining shares.
    - `OneClock`: default answers `fuel()`, `fadeTicks()`, `held()`, `perCell()`, `encasedAlsoBy(IceKind)`.
  - `Effect` asks through two-case switches over the families.
  - The transitions that throw (dose, stack count, pool, shield, "on one clock") list every other variant as the throwing arm, which the document allows as a fallback.
  - `joinedBy` takes the existing effect's shares of the incoming family, empty if it has none, so the existing side no longer throws.
  - Step 6: `Effect` is 620 lines; its job ("one timed effect of a kind, from a source, made by its factories") still fits one sentence with the factories kept, as the document says. I didn't compress it.
- **Phase 2 (93b4dccb, 7f9585e4): done.**
  - Joins go through `Map.merge(kind, incoming, rule)`: with nothing there, the incoming effect holds. Queries check `has(kind)` before reading. No `== null`, `!= null` or `default ->` is left in `td.effect`.
  - Step 2.4 found three jobs in `ActiveEffects`: how a re-applied effect joins, how a pool burns, and the store. The first two moved to `StackingRules` and `PoolBurner`, leaving `ActiveEffects` at 553 lines.
- **Phase 3 (f4d2e6b8): done.**
  - `SourceShare` is split along its two groups of callers in `SourceShares`: who a share comes from (`SourceShare`) and its clock (`TimedShare`).
  - The two `isPresent`/`get` pairs are gone: a broken shield is now an empty `ShieldPool` instead of an empty `Optional`, and the tick uses `next.orElse(effect)` plus `isEmpty()`.
  - The null check in `EffectTransitions` became `containsKey`.
  - The three booleans stay as facts, not modes; the reasons are in the commit body.
- **Phases 4 and 5:** not done, as instructed.

**"Done" check.** I added a scratch `record Scratch() implements EffectDynamics`. It failed to compile until it answered `from` and `slowStrength`; its only inherited answers were `ice`, `grownSlow` and `stacks`. Compiling `td.effect` with javac (`-XDshould-stop.ifError=FLOW`, so it kept going past `Effect`) then listed:
- `Effect`:
  - every two-case switch: the compact constructor, `fuel`, `encasedAlsoBy`, `fadeTicks`, `isHolder`, `damagePerTick`, `shareOfStacks`, `heals`, `shields`, `retimed`
  - the transitions: `joinedBy`, `shieldPool`, `withDurationScaledBy`, `withRemainingTicks`, `doseFamily`, `stacksFamily`, `poolFamily`
- `ActiveEffects`: `slowNow`, `fullness`, `tick`
- `StackingRules.magnitude`

Every question of steps 3 and 4 fails. This is stricter than the document asks: the answers that live on `Shares`/`OneClock` also fail, rather than being inherited. A new variant placed inside a family inherits that family's answers. I reverted the scratch edit.

**3. Debts and limits**
- Deleted from `checkstyle-debts.xml`:
  - `sealedSwitchDefault` for `Effect.java`
  - `sealedSwitchDefault` for `ActiveEffects.java`
  - `fileLength` for `ActiveEffects.java`
  - `wideInterface` for `SourceShare.java`
- Still there: `fileLength` for `Effect.java`, at 620 lines against 600. Phase 4's deletions (`brittle`, `marked`, `charged` and the charge constant, about 17 lines) bring it to roughly 603.
- `checkstyle-imports.xml` and `checkstyle.xml`: nothing changed.
- `TODO.md`: no entry deleted. One **Where** line now also names `td.effect.PoolBurner`, since the burn constants moved there.
- `td/effect/CLAUDE.md`: two lines that had become false now name `StackingRules`, including `StackingRules.magnitude` in "Adding a kind" step 4.

**4. Classes**
- Created:
  - `StackingRules` (95 lines, package-private): given the effect already there and the one coming in, returns the effect to hold.
  - `PoolBurner` (134 lines, public because a `td.enemy` test uses `burnTicksOf`): how a fuel pool burns each tick and pays its pulses.
  - `TimedShare` (18 lines): a share on its own clock.
  - Nested sealed interfaces `EffectDynamics.Shares` and `EffectDynamics.OneClock`.
- Deleted: none. Methods removed from `Effect`: `stackClock`, `poolType`, `decayed`, `withShield`, `withStackClock`, `healFamily`, `stackSharesFamily`.

**5. Tests**
- None added, deleted or changed in expected value.
- Three call expressions changed from `ActiveEffects.burnTicksOf` to `PoolBurner.burnTicksOf`: two in `ActiveEffectsTest`, one in `src/test/java/td/enemy/DefinedEnemyMobEffectTest.java` (plus its import).
- The document asks for `StackingRules` to be tested on values. I didn't add tests: `ActiveEffectsTest` already proves every rule through the public API, and a second test of the same rule proves nothing new (ADR 0025).

**6. Hand-offs**
- **Enemy module:** `DefinedEnemyMob` still picks `effect.kind().isFuelPool() ? effect.withFuelScaledBy(factor) : effect.withDurationScaledBy(factor)`. `withFuelScaledBy` throws for anything but a pool. The admission work can make this one call, now that `withDurationScaledBy` switches on the family.
- **Phase 5 rule file:** "Adding a kind" should say a new dynamics family joins `Shares` or `OneClock`.
- **`docs/quality/effect.md`:** the conflict with `wideInterface` should be recorded at the top. I didn't edit the document.
- **Optional, to get `Effect` under 600:** `damagePerTick()` has no caller outside tests, and `ice()` is a plain forward.

**Per-tick and per-frame changes for the harness**
- **Allocations:**
  - No new allocation on the tick path.
  - The pool's tick makes 3 objects instead of 4.
  - A shield hit no longer creates an `Optional`; it creates an empty `ShieldPool` only when every share broke. This is per hit.
  - Joins use non-capturing method references and allocate nothing.
- **New interface dispatch:**
  - `Effect.stacks()`, `slowStrength()`, `grownSlow()` and `ice()` now call through `EffectDynamics`; the slow paths run once per effect per tick in `contributeTo` and `slowNow`.
  - `fuel()`, `fadeTicks()`, `isHolder()`, `healPerTick()`, `stackShares()`, `nextShareEnd()` and the shield readings now do a two-case switch, then an interface call. Hot spots: `holdByPools` per tick, the pool's fuel level per tick, heal regeneration in `contribute`.
  - `apply` now dispatches through `Map.merge`'s function once per application, which includes field refreshes every tick.
- **Extra lookups:** each query does two `EnumMap` lookups (`has` then `get`) instead of one.

**7. Surprises**
- `wideInterface` makes step 2 impossible as written. That is what forced the two-family split.
- Importing nested types from within `td.effect` is rejected by the import rules, and it would also have pushed `Effect` over the fan-out limit (33 of 30). Qualified names like `EffectDynamics.Flag` don't count toward fan-out.
- Plain `mvn compile` stops at the first failing file, so the Done check needed javac directly.
- One full `mvn verify` run failed on a timing error in `td.balance.LevelPlayTest` (14 s), code I didn't change. It passed on re-run (5 s), and so did the full suite after.

**8. Last `mvn verify`:** 1991 tests, 0 failures, 0 errors, BUILD SUCCESS.

=====NEXT REPORT=====

WORK PACKAGE 02 (docs/quality/effect.md phases 1-3): finished. Last `mvn verify`: 1991 tests, 0 failures, 0 errors, BUILD SUCCESS. Main finding: phase 1 step 2 cannot be done as written, because Checkstyle `wideInterface` caps an interface at 5 methods; I changed the shape to fit (below). `Effect.java` is still 620 lines, so its fileLength debt stays.

Base: the worktree started at b003eadc (origin/main). I fast-forwarded it to 0403064b before any edit, which equals the reset you asked for: clean tree, HEAD 0403064b "Start the quality run's progress record", docs/quality/effect.md present.

1. BRANCH: worktree-agent-a6d747cb933f56180. `git log --oneline 0403064b..HEAD`:
f4d2e6b8 Split SourceShare along its two consumers and settle absence in effects
7f9585e4 Split the stacking rules and the pool burn out of ActiveEffects
93b4dccb Write the stacking rules in ActiveEffects without null checks
5a3fa370 Name every family a partial effect transition throws for
86c2ef7e Make every effect family answer its key, slow and clock
67c55c06 Let effect dynamics answer the questions whose fallback is an identity

2. PER PHASE
- Phase 1, one commit per group (67c55c06 step 2, 86c2ef7e step 3, 5a3fa370 step 4): DONE, with a changed shape.
  - Why: step 2 puts the "nothing" answers on EffectDynamics as default methods, about 15 methods; wideInterface allows 5. Writing every variant into each switch was tried and reverted: unreadable, and Effect grew.
  - Shape: EffectDynamics is split into two sealed families by time model, `EffectDynamics.Shares` (HealOverTime, ShieldPool, StackShares: a clock per source) and `EffectDynamics.OneClock` (the other eight). Each interface has at most 5 methods.
  - EffectDynamics: defaults ice(), grownSlow(int), stacks(int cap); abstract from(AttackOrigin), slowStrength(float slowPerStack). All 11 records implement the two abstract ones, plain ones in one line.
  - Shares: abstract remainingTicks(), retimed(IntUnaryOperator); defaults heals(), shields(), stackShares(), returning new static none() empty values (the identity of joining shares).
  - OneClock: defaults fuel(), fadeTicks(), held(), perCell(), encasedAlsoBy(IceKind).
  - Effect asks through two-case switches (`case Shares` / `case OneClock`).
  - The throwing transitions (doseFamily, stacksFamily, poolFamily, shieldPool, withRemainingTicks, joinedBy's incoming) list every other variant as the throwing arm (the doc's step-4 fallback).
  - joinedBy takes the existing effect's shares of the incoming family, none when it has none, so the existing side no longer throws.
  - withDurationScaledBy switches on the dynamics instead of re-deciding by EffectStacking.DOSE.
  - The tick passes the FuelPool/Dose it already matched, so Effect.stackClock, poolType, decayed and withStackClock are gone; Effect.withDynamics is package-private.
  - Step 6: Effect is 620 lines; its job ("one timed effect of a kind, from a source, made by its factories") still fits one sentence with the factories kept, as the doc says. Not compressed.
- Phase 2 (93b4dccb, 7f9585e4): DONE.
  - Stacking joins go through `this.active.merge(kind, incoming, rule)`: none there means the incoming holds. Queries check `has(kind)` before `get`.
  - No `== null`, `!= null` or `default ->` is left in td.effect. The three sealed defaults now list every family.
  - Step 2.4 found three jobs. StackingRules (timed, fed, countedStacks, magnitude) and PoolBurner (burn curve, pulse pay, burnTicksOf, fullnessOf, ticksToBurnOut, the REFERENCE_* constants) moved out; ActiveEffects is the store, 553 lines.
- Phase 3 (f4d2e6b8): DONE.
  - SourceShare narrowed: its 6 methods were two jobs used by separate halves of SourceShares. SourceShare keeps source/withSource/refreshedBy (keyedTo, joined); new TimedShare has remainingTicks/withRemainingTicks/isGone (retimed, standing, lastEnd). The three share records implement both.
  - isPresent pairs: ShieldHit.left and ShieldPool.weakened return a possibly empty ShieldPool, not an Optional; the tick does `entry.setValue(next.orElse(effect)); if (next.isEmpty()) expired.add(kind);`.
  - EffectTransitions.within uses containsKey instead of an Integer null check.
  - Booleans kept as facts, not modes (reasons in the commit body): Stacks.held, FreezeMeter.tick(frozen, walking), IceKind holdsTheImmune.
- Phases 4 and 5: not done, as instructed.

DONE CHECK: scratch `record Scratch() implements EffectDynamics`. Bare, it failed for not implementing abstract slowStrength. With from/slowStrength given, javac on td.effect with -XDshould-stop.ifError=FLOW (plain mvn compile stops at Effect) listed "switch expression does not cover all possible input values" at:
- Effect: compact constructor, joinedBy, fuel, encasedAlsoBy, fadeTicks, isHolder, damagePerTick, shareOfStacks, heals, shields, shieldPool, withDurationScaledBy, withRemainingTicks, retimed, doseFamily, stacksFamily, poolFamily.
- ActiveEffects: slowNow(Effect), fullness, tick.
- StackingRules.magnitude.
Inherited only the identities ice, grownSlow, stacks. Stricter than the doc: the family-level identity answers also fail for a direct variant, rather than being inherited. Reverted.

3. DEBTS
- Deleted from checkstyle-debts.xml: sealedSwitchDefault Effect.java; sealedSwitchDefault ActiveEffects.java; fileLength ActiveEffects.java (now 553); wideInterface SourceShare.java.
- Not deleted: fileLength Effect.java, 620 vs the 600 limit. Phase 4's deletions (brittle, marked, charged, CHARGE_DISCHARGE_SHARE, about 17 lines) bring it to roughly 603.
- checkstyle-imports.xml, checkstyle.xml: unchanged. TODO.md: no entry deleted; one **Where** line now also names `td.effect.PoolBurner`, since the burn constants moved.
- td/effect/CLAUDE.md: two lines made false were fixed: "Adding a kind" step 4 names `StackingRules.magnitude`, and the mode sentence names `StackingRules`.

4. CLASSES
- Created:
  - StackingRules (95 lines, package-private): given the effect there and the one coming in, the effect to hold.
  - PoolBurner (134 lines, public because td.enemy's DefinedEnemyMobEffectTest calls burnTicksOf): how a fuel pool burns each tick and pays its pulses.
  - TimedShare (18 lines): a share on its own clock.
  - Nested sealed interfaces EffectDynamics.Shares and EffectDynamics.OneClock.
- Deleted classes: none. Methods removed from Effect: stackClock, poolType, decayed, withShield, withStackClock, healFamily, stackSharesFamily.
- Line counts: Effect 620, EffectDynamics 525, ActiveEffects 553, SourceShare 19, SourceShares 87.

5. TESTS
- None added, deleted or changed in expected value.
- Call expressions `ActiveEffects.burnTicksOf` → `PoolBurner.burnTicksOf`: 2 in src/test/java/td/effect/ActiveEffectsTest.java, 1 in src/test/java/td/enemy/DefinedEnemyMobEffectTest.java (plus its import).
- The doc asks for StackingRules to be tested on values; none added: ActiveEffectsTest already proves every rule through the public API, so a second test would prove nothing new (ADR 0025). Said in the 7f9585e4 body.

6. HAND-OFFS
- enemy.md (admission): DefinedEnemyMob still picks `effect.kind().isFuelPool() ? effect.withFuelScaledBy(factor) : effect.withDurationScaledBy(factor)`. withFuelScaledBy throws for non-pools (poolFamily). With withDurationScaledBy now switching on the family, admission can make this one call.
- Phase 5 rule file: "Adding a kind" should say a new dynamics family joins Shares or OneClock.
- docs/quality/effect.md: step 2's default-methods target conflicts with wideInterface; record it at the top (README §6.7). I did not edit the doc.
- Optional, to get Effect under 600: Effect.damagePerTick() has no main caller (only EffectTest), and ice() is a plain forward.

PER-TICK / PER-FRAME PATHS (harness)
- Allocations:
  - Tick path adds none.
  - The pool tick (PoolBurner.burned) makes 3 objects instead of 4.
  - Dose decay: same count (Dose + Effect).
  - `next.orElse(effect)`: none.
  - Shield hit/weaken (per hit, not per tick): no Optional now; an empty ShieldPool when every share broke.
  - Map.merge with non-capturing method refs: none.
  - Effect.encasedAlsoBy on a non-Encasing OneClock now builds an equal Effect instead of returning this. It runs only for NOT_RENEWED kinds, and the only one is FREEZE (Encasing), so no change in play.
- New interface dispatch:
  - Effect.stacks(), slowStrength(), grownSlow(), ice() now call through EffectDynamics. The slow chain (slowNow → fadingSlowNow → slowStrength) runs once per effect per tick in contributeTo.
  - fuel(), fadeTicks(), isHolder(), healPerTick(), stackShares(), nextShareEnd() and the shield readings do a two-case switch, then a family-interface call. Hot spots: holdByPools fadeTicks per tick, fuelLevel per pool tick, healPerTick in contribute per tick.
  - apply dispatches the merge BiFunction once per application, which includes field refreshes every tick.
- Extra lookups: queries and countAt do two EnumMap lookups (has + get) instead of one; EffectTransitions.within does containsKey + get, per kind per enemy per frame, no allocation.

7. SURPRISES
- wideInterface (5 methods per interface) makes step 2 impossible as written; that forced the two-family split.
- Nested-type imports inside td.effect are rejected by ImportControl (`disallow pkg="td"`), and they also pushed Effect's fanOut to 33/30. Qualified `EffectDynamics.X` names don't count toward fan-out.
- Plain `mvn compile` stops at the first failing file, so the Done check needed javac directly.
- One full verify failed on td.balance.LevelPlayTest timing (14 s), code I didn't touch; it passed alone (5 s) and in the next full verify.

8. LAST `mvn verify`: BUILD SUCCESS, Tests run: 1991, Failures: 0, Errors: 0, Skipped: 0.

Other files touched outside td.effect: checkstyle-debts.xml, TODO.md (one Where line), src/test/java/td/enemy/DefinedEnemyMobEffectTest.java (import + one call). No EnemyFrameBuilder or Java2DFrameRenderer edits were needed.