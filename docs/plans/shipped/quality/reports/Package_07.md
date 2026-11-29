## Package 07 report (effect.md phase 4): all three dead kinds deleted

**1. Branch and commits**
Branch `worktree-agent-ada92dadc1196299e`, base d1b3c985. `git log --oneline d1b3c985..HEAD`:
```
e81ac4fc Record in the effect plan how phase 1 step 2 was done instead
98eb6a49 Delete the Charge effect kind
1e479146 Delete the Mark effect kind
9a502198 Delete the Brittle effect kind
```
33 files changed, +47 / −301 lines.

**2. Per kind (all deleted)**
Deadness was checked by searching for the factories `Effect.brittle`, `Effect.marked`, `Effect.charged` and the payload `ProcPayload.Charge` / `new ProcPayload.Charge` across `src` and run-jtd. The only callers were `DevEffects`, `AbstractTower.charge` (reachable only through `ProcPayload.Charge`, which only `ProcRunnerTest` built) and tests. No node, proc or enemy ability applied any of them. Saves: `td.save` names no effect kind. Effects are not saved, so the save format is unchanged. `UNRAVELED` was not touched.

- **BRITTLE** (9a502198):
  - `EffectKind`, `Effect` (`brittle`), `EffectSentences`
  - `EffectPictograms`, `EnemyFrameBuilder` (marker case and dot case), `Palette` (`STATUS_MARKER_BRITTLE`), `Java2DFrameRenderer` (its colour case)
  - `DevEffects`, `ActiveEffectsTest`, `docs/GAMEPLAY.md`
- **MARKED** (1e479146):
  - `EffectKind`, `Effect` (`marked`), `EffectSentences`, `td/effect/CLAUDE.md` (the MARKED bullet)
  - `DefinedEnemyMob` (`spendMark` deleted; `takeHit`, `land` and `reportHit` lose the `markSpent` plumbing), `MobEvent` (`HitCause` loses `markSpent`), `MobEventText` (the `mark=spent` part of the trace)
  - `EffectPictograms`, `EnemyFrameBuilder` (marker case and dot case), `Palette` (`STATUS_MARKER_MARKED`), `Java2DFrameRenderer`
  - `DevEffects`
  - Tests: `ActiveEffectsTest`, `AgilityTest`, `DefinedEnemyMobEffectTest`, `MobEventTextTest`, `HitConditionTest`, `WithEffectTargetQueryTest`
  - Docs: `docs/GAMEPLAY.md`, `docs/UI.md` (I dropped "marked" from the red hue row of §6, reading it as the Mark marker's red; please check that reading), `.claude/skills/run-jtd/SKILL.md` (`marked` out of the `effect <kind>` list)
  - `AttackProfile.withGuaranteedCrit` stays: `TowerStats` still uses it.
- **CHARGED** (98eb6a49):
  - `EffectKind`, `Effect` (`charged` and `CHARGE_DISCHARGE_SHARE`), `EffectSentences`, `td/effect/CLAUDE.md` (the CHARGED bullet)
  - `DefinedEnemyMob.discharge`
  - `ProcPayload.Charge` (and its now-unused `TickRate` import), `ProcActions.charge`
  - `AbstractTower`: `charge`, the `TowerProcActions.charge` override, the `appliedBy` case, and the `EffectKind` import
  - `td/tower/CLAUDE.md`: dropped "(`charge`)" from the dealDamage/AttackOrigin line, which had become false
  - `EffectPictograms`, `EnemyFrameBuilder` (marker case and dot case), `TowerTermPictograms`
  - `DevEffects`
  - Tests: `DevControlsTest`, `DefinedEnemyMobEffectTest`, `ProcRunnerTest`, `RecordingProcActions`, `TowerSheetTextTest`
  - Docs: `docs/GAMEPLAY.md`, `SKILL.md` (`charged` out of the list), `TODO.md`, `checkstyle-debts.xml`
  - `Palette.STATUS_MARKER_CHARGED` and its colour stay: `TermLooks` uses them for BULWARK and ARCANE_WARD. `TowerCue.CHARGED` (a tower pose) and the Stormcaller's `stone.charged()` are unrelated and stay.
- **Docs with nothing to change:** `docs/CONTENT.md` and `docs/ARCHITECTURE.md` name none of the three. `.claude/skills/run-jtd/EffectCommand.java` doesn't name them either, so it was left as is.

**3. Debts**
- `checkstyle-debts.xml`: deleted `<suppress id="fileLength" files="[\\/]td[\\/]effect[\\/]Effect\.java$"/>`. `Effect.java` is now exactly 600 lines, which is the limit, and Checkstyle passes. Because of that, `damagePerTick()` and `ice()` were left alone.
- `TODO.md`: deleted the entry "Brittle, Mark, Charge and Unravel are dead content".
- No change to `checkstyle-imports.xml` or `checkstyle.xml`. Nothing is left that I could not delete.

**4. Classes:** none created, none deleted. The deleted types are the nested record `ProcPayload.Charge` and the constants `Palette.STATUS_MARKER_BRITTLE` and `STATUS_MARKER_MARKED`.

**5. Tests (ADR 0025)**
- Deleted, because they existed only for a deleted kind:
  - `ActiveEffectsTest.brittleCountsWithoutAFreeze`
  - `AgilityTest.aMarkedEnemyCannotDodgeTheHitThatSpendsTheMark`. A guaranteed crit not being dodged is still proven by `HitResolutionTest`.
  - `DefinedEnemyMobEffectTest`: `aHitOnAMarkedEnemyIsAGuaranteedCritAndSpendsTheMark`, `periodicDamageNeitherCritsNorSpendsAMark`, `aMarkWaitsOnACritImmuneEnemyUntilItsResilienceDrops`, `anotherAttackersHitDischargesAChargeForThirtyPercentThroughTheChargersSink`, `aCritDischargesAChargeAtDoubleAndPeriodicDamageNeverDischargesOne`. Periodic damage never critting is still covered by `HitResolutionTest`.
  - `DevControlsTest.aChargeFromThePanelDischargesIntoTheEnemyWhenAnotherAttackerHitsIt`
- Rewritten on a surviving kind, because they used the deleted kind only as "some kind"; expected values unchanged:
  - `ActiveEffectsTest.consumingAnEffectEndsItOnceAndTellsWhetherThereWasOne`, now on PRIORITY
  - `HitConditionTest.anEffectConditionHoldsWhenTheTargetCarriesAnyOfItsKinds`, now on PRIORITY
  - `WithEffectTargetQueryTest`, both tests on PRIORITY; helper renamed to `prioritised`
  - `TowerSheetTextTest.eachAbilityShowsItsBar...`, with EXPOSED as the fake ability's currency term
- Rewritten with a changed expected value, because the deleted kind was part of what they checked:
  - `ProcRunnerTest.anOnKillProcRunsOnlyOnTheKill` now uses the file's `SUNDER` payload, so the expected call is `"stacks SUNDERED 1"` instead of `"charge 60"`. It still proves the on-kill trigger.
  - `MobEventTextTest.aHitShowsEveryStep...` loses the `mark=spent` fragment because that trace output is gone. Both `HitCause` constructions lose their third argument.
- `RecordingProcActions` lost its `charge` override.

**6. Hand-offs**
- `td.dev` (I stayed inside the deleted entries, as asked): `DevEffects.Inputs.origin` and the `origin` parameter of `DevEffects.enemyEffects(kind, values, sink, origin)` are no longer read by any entry; only Charge's used them. Removing them would also change the call in `DevControls`, line 230 (`DevEffects.enemyEffects(kind, values, sink, this.origin)`) and in `DevEffectsTest`, line 19.
- run-jtd tools: compiling them with javac into a scratch directory fails on two errors that this package did not cause: `PreviewBoard.java:252` and `td/ui/PreviewUpgrades.java:169` call a `Cell.getTower()` that no longer exists. Nothing else fails.
- Phase 5 (the rule file) is untouched. The CLAUDE.md "Adding a kind" checklist names no deleted kind.

**7. Surprises**
- `TowerTermPictograms` used the Charge art by key: `"tower.spark" -> "=effect.charged"`. Deleting the Charge pictogram broke `PictogramCatalogue` initialisation. I wrote Charge's spec literally into the Spark row (the identical path `F M14 2L5 13.6H11.2L9.6 22L19 9.8H12.8Z`), so the Spark icon draws exactly as before.
- Nothing else that still exists can change on screen: the deleted marker colours, dot cases and pictograms belonged only to the deleted kinds. `STATUS_MARKER_CHARGED` was kept because live terms use it.
- `takeHit` went from a reassigned local to a single `if (validTarget() && dodges(...))`. Its behaviour is unchanged.
- `RandomPlayInvariantTest.randomPlayKeepsTheRules[1]` times out (5 s limit, about 6 s) under the current machine load. It fails the same way on base d1b3c985 when run alone, so it is environmental.

**8. Last `mvn verify`:** EXIT 0, a full run on 98eb6a49, the last code commit. For the Mark commit 1e479146, the full test run failed only on that flaky timing test, and `mvn verify -DskipTests` on it was clean (Spotless and Checkstyle). The last commit, e81ac4fc, touches only `docs/quality/effect.md`; `mvn verify -DskipTests` on it is clean.

The note at the top of `docs/quality/effect.md` (commit e81ac4fc) records that phase 1 step 2 could not be done as written, because Checkstyle allows five methods on an interface. It was done instead as the two sealed families `EffectDynamics.Shares` and `EffectDynamics.OneClock`, with the identities as defaults on the family that has them, and every partial transition as a switch that names its throwing variants.