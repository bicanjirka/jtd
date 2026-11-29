Package 15 report (docs/quality/enemy.md phases 3 and 4). Phases 3 and 4 are committed. DefinedEnemyMob's `fileLength` and `fanOut` debts stay: after phase 4 it is still 995 lines and knows 52 types. One edit in td.balance went past an import line (item 7).

**1. Branch and commits**

Branch `worktree-agent-a0abf7764e2be2824`, base 278bfdba. `git log --oneline 278bfdba..HEAD`:
```
a96559b5 Move a mob's trace events to its observer and its recovery sums to its health
1a9e22a9 Split EnemyTarget, EnemyMob and AbilityContext along their consumers
1a5e1865 Split what an effect does and reads out of HitReceiver
2ca3cf8e Split what a hit does out of HitReceiver
2e39e830 Hand out the mob's moments instead of forwarding each
```

**2. Phases and steps**
- **3.1, done.** It has no code. The method-by-consumer table for `HitReceiver`, `EnemyTarget`, `EnemyMob` and `AbilityContext` is in the body of 2e39e830.
- **3.2, done (2e39e830).** `MobMoments` is now public and the mob hands it out as it is: `moments()`.
  - Public queries: `ticksSince(Moment, gameTime)`, `ticksSinceEffectGained(kind, t)`, `effectLostWithin(kind, t, window)` and `lastAbilityCast()`. One keyed `ticksSince` replaces the eight `ticksSince*` methods; `Moment` is a public nested enum.
  - Its writes stay package-private: `markPending`, `capturePending`, `record`, `recordAbilityCast`, `observeEffects`, `inGainedOrder`.
  - It now owns the mob's `EffectTransitions` and its last cast.
  - The thirteen forwarders are gone from the mob. Call expressions changed in `EnemyFrameBuilder`, `MobAbilityContext`, `AbilitySpawnFactory`, `RunRecorder` (see 7) and three td.enemy tests.
- **3.3, done (2ca3cf8e, 1a5e1865).** `HitReceiver` is split into `HitTaker`, `EffectTaker`, `EffectStatus` and `HeldEffects`. The limit went 24, then 15, then deleted.
  - Four methods had no consumer outside the mob and its fake, so I deleted them: `reductionAgainst`, `rollsCrit`, `spirit`, `dispelBuffs`.
  - The fake's setters that only fed them went too (`reportSpirit`, `reportPhysicalReduction`, `buffDispels`); no test called them.
  - `ZoneTrigger.triggered` and `Zone.detonate` now take an `EffectTaker`.
- **3.4, done (1a9e22a9).**
  - `EnemyTarget` now only extends `EnemyPosition`, `PathProgress` and `TargetEligibility`. `getBodyScale` and `getSpeed` moved into those parts, so `EnemyTarget` gained these two methods. Both implementers already had them.
  - `EnemyMob` keeps five methods of its own: `doTick`, `accept`, `isInactive`, `inspect`, `wasKilled`. It now also extends `SelfSupport`.
  - Health went to `HealthReadout`. `HitReceiver` now declares nothing. `getBounty` stays only on `EnemyWalk`, which `HitReceiver` had duplicated.
  - `AbilityContext` now only extends `CasterMoments` and `CasterStanding`. `AbilityEvaluator.execute` takes `AbilityActions`, and each trigger rule takes the part it reads.
  - `EnemyRoster.liveNear` takes an `EnemyPosition`.
- **3.5, skipped.** Shrinking `FakeEnemyMob` is tests.md's work, as the brief says. The fake changed only where it had to compile.
- **Phase 4, done (a96559b5).**
  - **Observation:** the mob builds no `MobEvent` now. It hands `MobObserver` values it already holds, and the observer builds the event, diffs the effects and names the cause only when it is on. It names causes through `EnemyObservation::nameOf`, passed in by `reportingTo`. A trace's snapshot is built by `MobSnapshot.of`. Two `isOn()` guards stay in the mob, where an argument costs something to build: `reportSnapshot` and `restoreHealth`'s cause.
  - **Recovery:** `MobHealth` gained `crumble`, `restoredShare` and `rewindGain`. `decay` and `ticksAgo` became private. Backlash, the observer and the kill stay in the mob, because they reach its effects and its world.
  - **Why it is still over the limits:** I stopped after the document's two extractions, as the brief says. I did not compress. Blocks that still fail the one-sentence test, in the order I would take them:
    1. The movement pose (`getFacingRadians`, `getDrawScale`, `turn`, the `facingRadians` field). It would go into a part keyed on `MovementBehavior`. That removes six known types.
    2. The body-size table (`bodyRadiusFor`, `radiusAtRank`). It would become a method on `BodyArchetype`, and the "Adding a BodyArchetype" step in td/enemy/CLAUDE.md changes with it.
    3. `breakdown()`, which only the inspector uses; it would go to `EnemyInspection`.
    4. Backlash turning heals and shields into strikes.

    I did not take these because the document's phase 4 names only observation and recovery. Even all four would leave the class over 30 known types.

**3. Debts, limits and TODO entries**
- **Deleted from `checkstyle-debts.xml`:** `wideInterface` for `HitReceiver`, `AbilityContext`, `EnemyMob` and `EnemyTarget`.
- **Deleted from `checkstyle.xml`:** `HitReceiver`'s limit (24, then 15, then gone). The comment above the remaining `Tower` limit now reads "The widest interface". The tower agent edits the same block, so expect a small merge conflict there.
- **Deleted from `TODO.md`:** "`HitReceiver` is a wide interface too".
- **`checkstyle-imports.xml`:** nothing deleted; no single-class allow is mine.
- **Still there, and why:**
  - `fileLength` and `fanOut` for DefinedEnemyMob: 995 lines, 52 types (next blocks in item 2).
  - `wideInterface` for `EnemyWalk`: not in my steps. It splits into settlement (`getBounty`, `getRank`, `fate`, `livesOnLeak`) and reach (`entryOrdinal`, `walkedWithin`).

**4. Types created and DefinedEnemyMob**

All created types are public interfaces in td.enemy unless noted.

| Type | Job | Methods | Consumers |
|---|---|---|---|
| `HitTaker` | the enemy as a hit lands on it | 5: `takeHit`, `doDamage` ×2, `critFactorFor`, `armorAndPlating` | AbstractTower, CinderTower, ProbeRig, DevControls, DevHexCaster |
| `EffectTaker` | puts effects on and strips its defences | 5: `applyEffect` ×2, `holdStacks`, `breakShield`, `dispelRestoratives` | towers, procs, zones, abilities, dev; ZoneTrigger and Zone.detonate take it |
| `EffectStatus` | whether it is under a kind and how heavily | 4: `hasEffect`, `effectStacks`, `isStopped`, `isSilenced` | | 
| `HeldEffects` | the effects themselves | 3: `activeEffects`, `activeEffect`, `activeEffectKinds` | |
| `HealthReadout` | health now, at full, as a share, lost, and dead or not | 5 | |
| `EnemyPosition` | where it stands, where it will stand, how big it is | 5: `getX`, `getY`, `position`, `positionAfter`, `getBodyScale` | `EnemyRoster.liveNear` |
| `PathProgress` | how far along its path and how fast | 4: `getProgression`, `pathShare`, `distanceToExit`, `getSpeed` | |
| `TargetEligibility` | whether it may be touched or aimed at | 5: `validTarget`, `isHidden`, `taunts`, `leadsAllies`, `canBeTargeted` | |
| `SelfSupport` | whether it helps itself | 2: `appliesEffects`, `regenerates` | BacklashHex |
| `CasterMoments` | what just happened to a caster | 4 `just*` methods | `AbilityEvaluator` death and first-damage rules |
| `CasterStanding` | how a caster stands this tick | 3: `healthFraction`, `ticksSinceLastHit`, `kinAlive` | periodic, threshold, idle and kin rules |
| `AbilityActions` | what a fired ability does | 5 | `AbilityEvaluator.execute`; implemented by `MobAbilityContext` and `FakeAbilityContext` |

Where consumers are blank, the parts are still reached through `EnemyMob`; item 6 lists who can take them.

- **Now names only, declaring nothing:** `HitReceiver`, `EnemyTarget`, `AbilityContext`. `EnemyMob` has 5 methods of its own.
- **Classes changed:** `MobMoments` became public (105 lines). `MobObserver` grew 103 → 201 lines. `MobHealth` grew 96 → 128. `MobSnapshot` 38. No class deleted.
- **DefinedEnemyMob:** 1157 → 995 lines, about 127 → 108 methods, Checkstyle fan-out 70 → 52.
- **Forwarders still on DefinedEnemyMob, with why:**
  - Required by an interface:
    - to `MobHealth`: `getHealth`, `getMaxHealthPoints`, `getHealthFraction`, `damageTaken`
    - to `PathMotion`: `getX`, `getY`, `getProgression`, `pathShare`, `distanceToExit`, `walkedWithin`, `positionAfter`
    - to `ActiveEffects`: `hasEffect`, `effectStacks`, `activeEffects`, `activeEffectKinds`
    - `critFactorFor`, which goes to `HitResolution`
  - Not on an interface:
    - `getPrevX` and `getPrevY` (frame builders): they read them next to `getX`/`getY`, and a `motion()` view would be a second route to the same position.
    - `jumpToDistance`, `shoveAlong`, `spawnAtSamePositionAs` (package-private; abilities and the spawn factory).
    - `shieldGauge` and `effectFullness` (frame build): `ActiveEffects` is mutable td.effect API, so it can't be handed to the UI.
    - `archetype` and `supportAura`, which read the definition.

**5. Tests**
- No expected value changed.
- Call expressions moved to `moments().ticksSince(Moment.X, t)` or `moments().lastAbilityCast()` in `AgilityTest`, `DefinedEnemyMobTest` and `DefinedEnemyMobAbilityTest`.
- `ZoneRosterTest`'s two `List<EnemyMob> by` became `List<EffectTaker>`, following the narrowed trigger.
- `FakeAbilityContext` now also implements `AbilityActions`.
- `FakeEnemyMob` lost the four dead overrides and their setters.
- No test added or deleted.

**6. Hand-offs**

Consumers in td.tower and td.balance that can take each part:
- **`HitTaker`:** `balance.ProbeRig` (`takeHit`); `CinderTower`'s meltdown (`armorAndPlating`); `AbstractTower` where it reads `critFactorFor`.
- **`EffectTaker`:** `PulseTower` (`holdStacks`); `proc.ProcPayload`'s dispel and shield-break payloads (with `HealthReadout.isDead`); `ZoneOwner.applyEffect`, whose implementers are `MortarTower` and `ZoneOwner.nobody()`. `dealPeriodicDamage` could take `HitTaker`.
- **`EffectStatus`:** `proc.HitCondition`, `proc.ProcCondition`, `proc.HitScaling`; `targeting.WithEffectTargetQuery`, `targeting.PreferringSelector` (`isStopped`, `hasEffect`); `seeker.FrozenLedger`; `splash.BlightHex`, `DoomHex`, `BacklashHex`, `HexLedger`, `HexKeeper`.
- **`HeldEffects`:** `splash.HexKeeper`; the `activeEffect` reads in Cinder, Seeker and SplashTower; `balance.RunRecorder` (`activeEffectKinds`).
- **`HealthReadout`:** `targeting.ExecuteThreshold` (with `getRank`), `HighestHealthSelector`, `LowestHealthSelector`; `aura.Spotlight`; `splash.HexLedger` (`damageTaken`); `splash.TagLedger`.
- **`EnemyPosition`:** `targeting.NearestSelector.distance2`, `WithinRange.of` and `InWedgeTargetQuery` (they take `EnemyTarget` today); `splash.Bolt`, `mortar.PathLine`.
- **`PathProgress`:** `SoonestOutSelector`, `FurthestAlongPathSelector`, `GroupAheadSelector`.
- **`TargetEligibility`:** `InRangeTargetQuery`, `BeyondRadiusTargetQuery`, `WithEffectTargetQuery`.
- **`SelfSupport`:** `splash.BacklashHex.target`.

`TargetSelector.selectFrom(List<EnemyMob>)` pins the selectors to `EnemyMob` until it changes. td/tower/pulse/CLAUDE.md says `HitReceiver.holdStacks`; that is still true through inheritance, but the narrow name is `EffectTaker`.

`FakeEnemyMob` overrides, by interface:
- **`HitTaker`:** `takeHit`, `critFactorFor`, `armorAndPlating`
- **`EffectTaker`:** `applyEffect`, `holdStacks`, `breakShield`, `dispelRestoratives`
- **`EffectStatus`:** `hasEffect`, `effectStacks`
- **`HeldEffects`:** `activeEffects`, `activeEffectKinds`
- **`HealthReadout`:** `getHealth`, `getMaxHealthPoints`, `getHealthFraction`, `damageTaken`, `isDead`
- **`EnemyPosition`:** `getX`, `getY`, `positionAfter`, `getBodyScale`
- **`PathProgress`:** `getProgression`, `pathShare`, `distanceToExit`, `getSpeed`
- **`TargetEligibility`:** `validTarget`, `isHidden`, `taunts`, `leadsAllies`
- **`SelfSupport`:** `appliesEffects`, `regenerates`
- **`EnemyWalk`:** `getRank`, `fate`, `livesOnLeak`, `getBounty`, `entryOrdinal`, `walkedWithin`
- **`EnemyMob`:** `doTick`, `accept`, `isInactive`, `inspect`

**7. Surprises and costs**
- **The td.balance edit:** removing the forwarders forced two call-expression edits in `balance.RunRecorder` (`ticksSinceAbilitySpawn` at line 145, `DefinedEnemyMob::lastAbilityCast` at line 197) plus one import. I made them rather than keep two forwarders; check this when integrating.
- **One keyed query instead of named methods:** I went with `ticksSince(Moment, t)` because a view with a method per moment would break the five-method rule. Each moment's Javadoc moved onto its enum constant.
- **The 7-reading problem:** the seven trigger readings could not fit one five-method interface, so I split them into what just happened (`CasterMoments`) and how the caster stands (`CasterStanding`). I did not merge them into a keyed query because `justDied` excludes a leak and `Moment.DEATH` doesn't, which would invite a mistake.
- **Docs changed because my change made them false:** td/enemy/CLAUDE.md (death-moment line, spawn and cast recording, "narrowest part", the Observation bullet), td/ui/CLAUDE.md (the timed-visuals idiom), docs/DESIGN.md §3 (`HitReceiver` → `HitTaker` as the example of a narrow type).
- **Added per frame:** one field read (`moments()`) per moment query. No allocation; the same map lookups as before.
- **Added per tick:** report sites that were an inline `isOn()` check are now a call into the observer, which returns at once when off (`effectsNow` on effect ticks, `hit` and `killed` per hit, `healthChanged` per regen or crumble, `effectRequested` per applied effect). No allocation: every argument is a value the mob already holds, and nothing is named or built while off.
- **Not measured:** I did not run `PerformanceHarness`, as instructed.

**8. Last verify**
- `mvn -q verify` passed on a96559b5 (HEAD) and on 2e39e830, 2ca3cf8e and 1a5e1865.
- On 1a9e22a9 the full run failed only on `RandomPlayInvariantTest` timing out at 5 s under load. I then ran `mvn -q spotless:check checkstyle:check`, `mvn -q verify "-Dtest=!RandomPlayInvariantTest" -Dsurefire.failIfNoSpecifiedTests=false` and `mvn -q surefire:test -Dtest=RandomPlayInvariantTest`; all three passed.

=====NEXT REPORT=====

WP15 follow-up report (only what is new since a96559b5). Branch worktree-agent-a0abf7764e2be2824. The tree is clean and every commit passed `mvn -q verify`. Nothing was pushed or rebased.

**1. Done**
All four requested blocks plus five more, one commit each:
- 81bd9755: **BodyPose** (package-private part keyed on `MovementBehavior`) holds the movement pose: rotor angle, `turn()`, `facingRadians(ticksLived, pathFacing)`, `drawScale(bodyScale, ticksLived)`. The `facingRadians` field and `turn()` left the mob.
- 733eb42d: the body-size table moved onto **BodyArchetype** (`radiusOn(scale, rank)`, private `radiusAt`/`radiusAtRank`, the board-scale constant). The "Adding a BodyArchetype" step in td/enemy/CLAUDE.md now names `BodyArchetype.radiusAt`.
- d26119a0: `breakdown()` moved into `EnemyInspection` as a private static. The mob offers `traitContext()` and `restoreFactor()` package-private. DefinedEnemyMobEffectTest's regeneration-breakdown test now reads `enemy.inspect().breakdowns().get(REGENERATION)`; its expected values are unchanged.
- 411abd62: the Backlash strike amounts are pure functions in EffectAdmission (`healStrike(turnedUnits, worth)`, `shieldStrike(shield)`). The mob applies them, through one `dealBacklash`.
- 9a2804b3: **MobEffects** (new) owns the active effects, FreezeMeter, TurnedHeals, last ice and EffectAdmission. It does apply/verdict, clear, dispel, breakShield, holdStacks, backlashTakes and the meter ticks. It reports to the observer it is handed and marks the sheet stale on each change.
- 1030f94d: **HitLanding** (new) is the hit formula on the mob's parts: the dodge draw, crit, shields, armor, the cap at health, the hit moments and the damage tally. Whether a hit counts at all (dead, untargetable) and whether it killed stay with the mob.
- 3712ef70: **MobAbilities** (new) holds the ability list and the state each keeps, and evaluates them (named `#id` while anything is observed).
- 1076f3d5: **MobRecovery** (new) does regeneration, crumble, rewind and `healingPerSecond`. Crumble kills through `this::kill`, which is built once in the constructor. The parts list in td/enemy/CLAUDE.md now names every part.
- 87603948: the effects tick moved to `MobEffects.tick`, and `critFactorFor` forwards to `HitLanding.critFactor`.

**2. Behaviour, order, allocation**
- No expected value changed, and the random draws come in the same order (dodge, then raw; ability moments in list order).
- No per-tick or per-frame allocation was added. The parts and the one `this::kill` callback are built at construction.
- What was added per call is one delegation each: facing, draw scale, effect apply, hit, regenerate, ability evaluation.
- Every report is still behind the observer's `isOn()`.
- One reordering: `rewind` now checks `isDead()` before reading `rewindGain`. `rewindGain` is a pure read, so this changes nothing.

**3. Size now: still over both limits, both debts left in checkstyle-debts.xml**
- `fileLength`: 683 lines (was 995, limit 600).
- `fanOut`: 41 types (was 52, limit 30). Measured by deleting the line and running checkstyle; the line was restored.

**4. Why fanOut stays (exact types)**
These are needed and cannot move without touching td.tower or td.balance:
- **Interface signatures the mob must answer (14):** EnemyMob, EnemyMobVisitor (left alone as instructed), Rank, AttackProfile, AttackOrigin, Damage, Effect, EffectKind, HitResult, EnemyInspection, EnemyInspection.Fate, Vec2, StatView, SupportAura (EnemyPowerReport in td.balance calls `supportAura()`).
- **Parts the one concrete mob composes (13):** MobEffects, ActiveEffects (the live set the sheet and queries read), PathMotion, BodyPose, MobMoments, MobMoments.Moment, MobHealth, HitLanding, MobRecovery, MobAbilities, StatSheet, BaseStats, MobObserver.
- **Birth inputs (6):** EnemyDefinition, GameWorld, SpawnParameters, Trait, TraitContext, EnemyStat.
- **Thread annotation (2):** ThreadConfined, ThreadConfined.Owner.

That is about 35 before any optional type, so 30 is not reachable while one mob composes these parts.

These remain and could still move:
- LifeStage (own enum)
- DamageUnits (`getMaxHealthPoints`, `armorAndPlating`)
- MobSnapshot, MobLabel (the trace start and snapshot block)
- StatAccumulator (the sheet's contributor)
- ShieldGauge, IceKind, BodyArchetype (td.ui forwarders)
- EnemyCatalog (an inspection input)

Removing all of them still leaves the class over 30.

**5. Why the length stays**
Most of the 683 lines are now:
- `doTick` and the order of its parts.
- 26 `@Override` interface methods, with javadoc.
- Public read-only forwarders whose only callers are in td.ui: getPrevX/Y, getDrawScale, getFacingRadians, lastIce, effectFullness, healingPerSecond, shieldGauge, archetype, inDaylight.
- The trace start/end/snapshot block.

Handing out a read-only motion view would save about 12 lines (getPrevX/Y, with test call sites in DefinedEnemyMobTest, CannonballProjectileTest and EnemyFrameBuilderTest). The pose and effect reads depend on more than one part, or would expose the live mutable ActiveEffects, so I left them as forwarders. That is not enough to reach 600.

**6. Docs touched:** td/enemy/CLAUDE.md (the BodyArchetype step, the parts list, the `MobEffects.apply` wording). No TODO.md or debts edits; both DefinedEnemyMob debt lines are still there.

**7. Files added:**
- src\main\java\td\enemy\BodyPose.java
- src\main\java\td\enemy\MobEffects.java
- src\main\java\td\enemy\HitLanding.java
- src\main\java\td\enemy\MobAbilities.java
- src\main\java\td\enemy\MobRecovery.java

**8. Not run:** PerformanceHarness, the balance pipeline and TowerPriceWriter, as instructed. The new parts change per-tick code paths by one delegation each, so a harness run on main after merging is worth doing.

`git log --oneline 278bfdba..HEAD`:
```
87603948 Tick a mob's effects and read its crit factor through their parts
1076f3d5 Give what a mob gets back on its own a part of its own
3712ef70 Give a mob's abilities a part of their own
1030f94d Land a hit on a mob through a part of its own
9a2804b3 Give a mob's effects and their meters a part of their own
411abd62 Let EffectAdmission say what a Backlash strike is worth
d26119a0 Break a mob's stats down on the inspector's side
733eb42d Let each body archetype answer its own size
81bd9755 Move a mob's movement pose into a part of its own
a96559b5 Move a mob's trace events to its observer and its recovery sums to its health
1a9e22a9 Split EnemyTarget, EnemyMob and AbilityContext along their consumers
1a5e1865 Split what an effect does and reads out of HitReceiver
2ca3cf8e Split what a hit does out of HitReceiver
2e39e830 Hand out the mob's moments instead of forwarding each
```