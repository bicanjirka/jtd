Package 31 (enemy.md Phase 7) is done: `src/main/java/td/enemy/CLAUDE.md` went from 197 lines to 36, in four commits. The last plain `mvn verify` passed.

## 1. Branch and commits
Branch `worktree-agent-a9ae263349833aa1c`, base decf8e08 ("Record package 29 as integrated"). `git log --oneline decf8e08..HEAD`:
```
31675b78 Trim the enemy rule file to its constraints
f2b5aaba Move the enemy rule file's balance sentences into BALANCE.md
3430b5c6 Forbid a cast to the concrete mob type in Checkstyle
890b0eea Move the enemy rule file's mechanisms into Javadoc
```
None of the commits has a footer, and no code behaviour changed.

## 2. The rule file: 197 lines before, 36 after
It now has these sections: Model (2 bullets), Traits and abilities (4 bullets), Observation (1 bullet), and "Adding a `BodyArchetype`" (unchanged). All other sections are gone.

**Model**
| Bullet | Outcome |
|---|---|
| `DefinedEnemyMob` only concrete, definition not override, `of` + `withX` | Merged into kept bullet 1 ("never from a Java override: a new enemy is a definition, not a mob class"). The `of` + `withX` part is deleted because root CLAUDE.md covers it. |
| `XxxEnemy` / `registerIn` / `customEnemies` / values inline / `MenderEnemy.heal` | **Kept**, verified. "In id order" deleted as false: `builtIn()` is not in id order. "A spawned enemy is its own definition (spawn cycle)" deleted because `EnemyCatalog.register` rejects cycles at startup. |
| Ladder contiguous, `GameStartupException`, unique, `spawnRank`, `atRank` | Javadoc on `RankedEnemy`: added "a gap or a backward step failing at startup". The rest was already in the Javadoc of `RankedEnemy`, `unique`, `spawnRank` and `atRank`, so it was deleted. |
| `RankGrowth` mechanics | Deleted: the `RankGrowth` Javadoc already says it. |
| Walker as the yardstick, Courier/Mite floor, curve only for the Walker | Already in `docs/BALANCE.md` ("The rule", "Health and bounty"), so deleted. |
| `unpaid()` reinforcements, the Warden's Drones as the exception | Already in BALANCE.md. I added `` (`AbilitySpawnShape.unpaid()`) `` to that sentence. |
| A unique enemy that leaks ends the level (`ALL_LIVES`) | Deleted: the Javadoc of `RankedEnemy.unique` and `EnemyDefinition.ALL_LIVES` says it. |
| "Every enemy gains something of its identity from Elite on" | **Moved to BALANCE.md**, as a line under the "What each rank is for" table. |
| Stat / trait / ability / effect taxonomy, `withStats` never followed by a named method | **Kept**, shortened to one bullet. The facts about `withStats` itself are in its Javadoc. |
| `register` / `cloneAndAdjust` | Deleted: the `EnemyCatalog` Javadoc covers it. |
| "Every mob spawns through `EnemyCatalog`"; `ids()` order | Deleted. The first is false (`AbilitySpawnFactory` builds `new DefinedEnemyMob`); the `ids()` Javadoc holds the second. |
| Narrowest part of the mob | Deleted: the `EnemyMob` Javadoc and root CLAUDE.md "Depend on the narrowest thing" cover it. |
| Never branch on the concrete type; prefer a query method over a switch | `instanceof` was already banned (`mainOnly`). **New Checkstyle rule** bans a cast to `DefinedEnemyMob` (§3). The switch advice is in `docs/DESIGN.md` §6 and the table near line 254. |
| One constructor, final fields, parts list, no base class | Deleted: root CLAUDE.md, the `baseClass` Checkstyle rule and the fields themselves cover it. |

**Traits and abilities**
| Bullet | Outcome |
|---|---|
| Trait instance shared, no per-mob state | Javadoc on `Trait`: added "so it holds no per-mob state". |
| Trait acts only via `modifiers`, no new hit/speed hook | **Kept**, corrected to "only through its `Trait` methods". `Trait` also has `keepsOut`, `durationShare` and `readsAllies`, so "only `modifiers`" was false. |
| `readsAllies` | Deleted: the `Trait.readsAllies` and `TraitContext` Javadoc and the code comment in `countAlliesNearby` cover it. |
| `TraitTemplate` resolved once; spawn-time variation is a new template | Resolution is already in the `TraitTemplate` Javadoc. "New template, never a new component" is **kept**, folded into the trait bullet. |
| `withAdditional*` replace by id; name only when replaced; no `anonymous()` wrapping | The mechanism is already in the `withAdditionalTraits` Javadoc. The authoring rule is **kept**. |
| `FreezeMeter` on every enemy | Deleted: the `MobEffects` constructor and Javadoc hold it. |
| `EffectAdmission` verdict | **Kept** as "a new immunity or effect scaling is a rule in `EffectAdmission`". I did not touch `EffectAdmission.java`. |
| Regeneration, crumble, rewind | Deleted: the `MobRecovery`, `MobHealth` and `RewindAction` Javadoc already say it. |
| Per-source effects | Javadoc on the `AbilityState.source` field. |
| `LeaveZoneAction` | **Kept**. |
| `AbilityEvaluator` / `MobAbilityContext` / `AbilityState` wiring; `KinFallenTrigger`; `ticksSinceLastHit`; silenced; `AbilitySpawnFactory` | Deleted: the existing Javadoc and comments (`MobAbilities`, `AbilitySpawnFactory`, `SpawnEnemiesAction`, `EffectStatus.isSilenced`, the `doTick` code, the `DefinedEnemyMob` field comment) cover it. The spawn cycle is caught at startup. |
| Death moment pending / fires once | Javadoc on `MobMoments`, as the phase asked. |
| Invisibility / `isHidden` | Deleted: the `DefinedEnemyMob.isHidden` Javadoc says it. |
| Daylight | Deleted: the `inDaylight` Javadoc and `MobAbilityContext` hold it. |
| `supportAura`, "the UI must not walk abilities" | Javadoc on `EnemyDefinition.supportAura`. |

**Movement and damage:** all deleted. The existing Javadoc already covers it: the `PathMotion` class, `Course`, `advance`, the offset fields and `updatePosition`; the comments in `DefinedEnemyMob.doTick` and its constructor; `HitResolution`, `HitLanding`, `HitResult.credited` and the `takeHit` Javadoc. The one new piece is the facing rule with its why (`atan2` collapses at sub-pixel speeds), now Javadoc on `PathMotion.facingRadians`. I added nothing to `HitResolution`, because its Javadoc already holds what the bullets said. "A mob never settles its own walk" became Javadoc on `WalkSettlement`.

**Affixes:** the parse-time application and ordering were already in the `withAffixes` and `Affix` Javadoc. `AffixContext`, the listing under the affix on the sheet, and "spawns don't inherit affixes" were added to the `Affix` class Javadoc. I checked that `AbilitySpawnFactory` uses `ranked.definitionFor`, so the last one is true.

**Roster:** "Depend on `EnemyRegistry`" deleted (root rule plus its Javadoc). The facts of `reportEnded` and `replace()` became Javadoc on `EnemyRoster.reportEnded` and `replace`. `entryOrdinal`, fade/`aliveCount` and the snapshot were already in the `EnemyWalk` and `EnemyRoster` Javadoc, so they were deleted.

**Observation:** "Only the dev panel; never a wave, a level or a save" became Javadoc on `EnemyObservation`. "An unobserved mob costs nothing" is **kept**. `effectsNow`/`EffectDiff`, `nameOf` and `HitResolution.steps` were deleted because their Javadoc covers them.

**Adding a `BodyArchetype`:** kept unchanged, as the phase expects. I checked it against the code: the private `BodyArchetype.radiusAt`, `td.ui.enemy.EnemyFrameBuilder.lookFor`, `td.ui.render.EnemyLook`, `td.ui.enemy.EnemyLooks` with `EnemyLooksTest`, and the "Enemy ids" table in WAVE-SCRIPTS.md.

**The trait `entry()` / `AbilityTerm` line:** the compiler forces both, since `TraitTemplate.entry()` is abstract and `AbilityTerm` is a component of `Ability`. "An adaptive template describes the most it can reach" became Javadoc on `TraitTemplate.entry`.

**Display:** "The panes read an enemy only through `EnemyInspection`, never live stats" and "a new field adds no public query" became Javadoc on `EnemyInspection` and `EnemyInspection.of`. `EnemySelection`, `HATCHED` and `StatRows.shows` were already in their Javadoc.

`docs/CONTENT.md`: no change. Its enemy rows already hold the content the bullets carried.

## 3. Checkstyle and TODO.md
- `checkstyle.xml`: one new `MatchXpath` with id `mainOnly`, query `//TYPECAST[./TYPE/IDENT[@text='DefinedEnemyMob']]`, message "No cast to the concrete mob type: reach it through EnemyMobVisitor."
  - It passes on main as it is.
  - I proved it fires by adding a cast to `EnemySelection` temporarily and running `checkstyle:check` (reverted).
  - Tests are exempt, because the `mainOnly` filter skips `src/test`, which has several casts.
- `checkstyle-debts.xml`, `checkstyle-imports.xml` and `TODO.md`: unchanged.

## 4. Tests touched
None.

## 5. Hand-offs
- `docs/quality/enemy.md` Phase 7 is not marked done in that document: I stayed out of it, per the scope. The orchestrator should record it.

## 6. Surprises
- Most of the rule file had already become Javadoc in phases 1-6, so most bullets were duplicates and were deleted rather than moved.
- Four lines were false and are fixed or deleted:
  - "Every mob spawns through `EnemyCatalog`": ability spawns call the constructor directly.
  - `builtIn()` "in id order": it is not.
  - "A trait changes a mob only through `modifiers`": `keepsOut` and `durationShare` exist too.
  - "The UI shows an enemy only through `EnemyInspection`": the board render reads the live mob, so the Javadoc now says "the panes".
- BALANCE.md's "Where the table stands" lists the Sandling and the Raindrop under the Walker floor as well as the Courier and the Mite. That is a content matter; I left it alone.
- A `sed -i` turned `checkstyle.xml` to LF in the working copy. Git normalises it (`text=auto`) and the diff is only the 7 added lines.

## 7. Last `mvn verify`
Plain `mvn verify`, after `rm -rf target/test-classes`, passed with no errors; it ran before the last commit (31675b78).
- The three earlier commits were verified with `-Djunit.jupiter.execution.timeout.mode=disabled`.
- That was because the first plain run on the Javadoc commit failed only on `RandomPlayInvariantTest.randomPlayKeepsTheRules[1]` (the 5 s timeout, 2056 tests, 0 failures).