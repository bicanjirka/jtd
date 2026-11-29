Phases 1 and 2 of docs/quality/enemy.md are done in five commits. The last full `mvn verify` was fully green. One earlier run timed out in `RandomPlayInvariantTest[1]`; the cause was machine load, details under item 8.

**1. Branch and commits**

Branch: `worktree-agent-a1f8ff49a5403dd69`, based on cc659fa4. `git log --oneline cc659fa4..HEAD`:
```
a8e6ee75 Extract the rules by which a mob admits an effect into EffectAdmission
42ebe527 Keep td.enemy out of td.wave but for the reserved-word check
f5c7b7ee Read optionals and own state in td.enemy without isPresent, get or null checks
1e77bb3c Reach the defined mob in MobAbilityContext without returning null
71dcd4ac List the sealed cases in AbilityState and MobTotals
```

**2. Per phase and step**

- **1.1 (done, 71dcd4ac):** the `default` arms are gone. `AbilityState.drawMoment` now lists the eight other `AbilityTrigger` cases (`_` patterns, returning 0). `MobTotals.plus` lists the twelve other `MobEvent` cases (returning `this`).
- **1.2 (done, 1e77bb3c):** `MobAbilityContext` no longer returns `null`. It uses a constant `EnemyMobVisitor<DefinedEnemyMob> AS_DEFINED = mob -> mob`, then calls `other.accept(AS_DEFINED).shoveAlong(distance)` and `.rewind(windowTicks)`.
- **1.3 (done, f5c7b7ee):**
  - **`PathMotion`:** `Optional<ArcLengthPath>` plus `stationaryPosition` became a private sealed `Course`, either `Along(ArcLengthPath)` or `Standing(Vec2)`. Every query switches on it with record patterns. Checkstyle bans `instanceof`, so `advance` and `shove` use switches too.
  - **`DefinedEnemyMob` regenerate/rewind:** the two isPresent/get pairs became one helper, `backlashTakes(units)`. It checks `has(BACKLASH)` first and only then calls `find(...).ifPresent`.
  - **`EffectDiff`:** `containsKey` replaces the three null checks. `longer`/`higher` became `stream().anyMatch` pairs; this code runs only for an observed mob.
  - **`EnemyCatalog`:** `containsKey` replaces both null checks.
  - **`EnemySelection`:** `selected` is now an `Optional<EnemyMob>` read through `filter`/`map`, and `nearest` returns an `Optional`.
  - The two admission pairs went with phase 2.
- **1.4 (edge kept, 42ebe527):** the import map now bans `td.wave` from `td.enemy`, except for one class allow, `td.wave.WaveScript`, with a comment saying why. I checked the ban works: a temporary `import td.wave.Wave` in `td.enemy` was rejected, then reverted.
  - Why I kept the edge: a query from the wave side (`catalog.ids()` checked at parse) would need no new import. But it would move the refusal from registration to every parse, and an id that no script names would no longer be refused. It would also have to rewrite the two `EnemyCatalogTest` registration tests.
- **2 (done, a8e6ee75):** this is one commit holding the extraction and the CLAUDE.md sentence.
  - The `DefinedEnemyMob.applyEffect` switch: `STRUCK_SHIELD` → `strikeInsteadOfShielding`, `STRUCK_HEAL` → `strikeInsteadOfHealing(keyed(...))`, `NOTHING` → nothing, `IMMUNE` → report "immune", `TIMED` → `applyTimed` (retime, plus the Backlash-landing heal strike).
  - The order, the trace reports and their `observer.isOn()` guards are unchanged. `holdStacks` uses `admission.keepsOut` and `EffectAdmission.tenacityFactor`.
  - **The `withFuelScaledBy` hand-off is left as it was.** `Effect.withDurationScaledBy` on a FuelPool scales its ticks and leaves its fuel, so a single call would change what tenacity does to a pool. `EffectAdmission.retimed` keeps the pick.

**3. Debts**

- `checkstyle-debts.xml`: two lines deleted, the `sealedSwitchDefault` lines for `AbilityState` and `MobTotals`.
- `checkstyle-imports.xml`: added `<allow class="td.wave.WaveScript"/>` and `<disallow pkg="td.wave"/>` to `enemy`, with a comment. Before this, `td.wave` was not restricted at all, so this narrows the map.
- `TODO.md`: no entry closed. `checkstyle.xml`: no limit changed.
- Still open in `td.enemy`, all for phases 3 and 4: `DefinedEnemyMob` `fileLength` and `fanOut`, and the five `wideInterface` lines.

**4. Classes**

- Created `td.enemy.EffectAdmission` (120 lines): "decides, from values, what a mob makes of an effect that arrives: kept out, struck under Backlash, or timed, and at what factor." It contains:
  - the immunities and trait shortenings, built once from the traits;
  - an enum `Verdict` and `verdict(effect, underBacklash)`;
  - `factor(kind, StatView, FreezeMeter)`, which reads tenacity only for a debuff and the meter only for a freeze;
  - `tenacityFactor`, `keyed`, `lands`, `retimed` and `reportsRetiming`.
- Deleted: no class. `DefinedEnemyMob` lost `durationSharesOf` and the immunity set.
- `DefinedEnemyMob` went from 1191 to 1157 lines.

**5. Tests**

None added, deleted or rewritten. The existing mob tests are the proof: `DefinedEnemyMobEffectTest`, `BacklashTest`, `TenacityTest`, `ShortenedEffectTraitTest`, `ObservedEnemyTest`, `MobEventTextTest`, `RewindTest` and `GameEngineTest` (freeze under a tick). The one verdict no mob test reaches, a heal-immune mob under Backlash getting `NOTHING`, decides almost nothing, so per ADR 0025 I added no test.

**6. Hand-offs**

- `td.effect`: to let admission make one call, `Effect` would need one retime method that scales a pool's fuel and any other kind's time. `Effect.java` is at its 600-line limit, so this needs a split there first.
- Phase 3 can take `EffectAdmission` as it is.

**7. Surprises and hot-path cost**

- A type witness (`.<Course>map(Along::new)`) was needed for `Course.of`. I replaced it with a static factory, `Course::along`.
- Allocation per `applyEffect` call, by case:
  - **TIMED:** nothing new. The verdict is an enum constant and the factor a float. `keyed` allocates only when it did before (per-source kind, sender given, no origin). `retimed` returns the same effect at factor 1 and allocates a scaled copy otherwise, as before.
  - **IMMUNE and NOTHING:** nothing.
  - **STRUCK_SHIELD and STRUCK_HEAL:** one capturing lambda for `find(BACKLASH).ifPresent`, plus the `Optional` that `find` already allocated. This path is rare.
  - The common-path check went from `find(BACKLASH)`, which returns the shared empty `Optional`, to `has(BACKLASH)`, an EnumMap lookup.
- Other per-tick paths:
  - `PathMotion` advance and position: a switch over the sealed `Course`, with no allocation and no added dispatch beyond the old Optional check.
  - Regenerate/rewind: `has()` on the common path. Under Backlash, one lambda plus the `Optional`.
- Per-frame path: `EnemySelection.resolve` allocates one capturing lambda per frame build, for the filter that captures the roster. The `selectedAlive` filter does not capture, so it allocates nothing.
- An unobserved mob builds no event. Every report is still behind `isOn()`.

**8. Last `mvn verify`**

Green (exit 0) on a8e6ee75, the full suite. One earlier run of the phase-2 code timed out only in `RandomPlayInvariantTest.randomPlayKeepsTheRules[1]` (5 s limit; it took 6–9 s). It still timed out run alone, so I checked it against the phase-1 version of `DefinedEnemyMob`: that timed out the same way (9.1 s). That points to machine load, not this change. The final verify then passed with no failures.

I did not run the performance harness or the balance pipeline, as instructed.