## Work package 13 report: foundations.md phase 3 and phase 4 step 1

**1. Branch and commits**

Branch: `worktree-agent-a9ef646dd9010290e`. The base is 5c210d58, after `git reset --hard 5c210d58`.

```
2cdbdcc5 Reject a default arm in a switch over an enum
3a1787b6 Test that the ledger tells its listeners of a start and a charge
b97f58c5 Record what the damage formula's mutants showed
82afc9e8 Test what the stat formula's mutants showed untested
```

**2. Phases**

Phase 3 is done, one commit per package. Every run used `-Dpit.targetTests='td.*'`. Each run took about 4 minutes, so nothing needed narrowing. Each commit body gives the counts and a reason for every survivor left. Each package also got a bullet under "Found while doing" at the top of `docs/quality/foundations.md`.

| Package | Mutants | Killed before | Survived before | Survived after |
|---|---|---|---|---|
| `td.stat` | 246 | 201 (3 of them by time-out) | 36, plus 9 with no coverage | 26, plus 8 with no coverage (212 killed) |
| `td.damage` | 75 | 72 | 3 | 3 (no test added) |
| `td.economy` | 70 | 66 | 4 | 2 |

- **`td.stat`, survivors left:**
  - Wording: `EnemyStat.inline` and the agility/resilience glosses (16), the sign on `LOSS_PER_HIT`, `StatUnit.word`, `StatReading.text`, `StatWording`.
  - Looks: `StatBreakdown.changed`.
  - `BaseStats.equals`/`hashCode`: definitions compared in play differ by id first.
  - `toString`: decides nothing.
  - Field edge boundaries in `DaylightField` and `DisruptionField`: a point exactly on the radius, which play never measures.
  - `StatModifiers.from` returning null on an empty map: unreachable.
  - `StatModifiers.scaledBy` on none: nothing in `src/main` calls `scaledBy`.
- **`td.damage`, survivors left:**
  - `AttackProfile.penetrate` returning 0 at mitigation ≤ 0: equivalent, because armor and magic resist are clamped at 0.
  - `DamageTally` boundary on a zero hit: equivalent.
  - `DamageMix.dominant` tie: nothing in `src/main` calls `dominant`.
- **`td.economy`, survivors left:**
  - `freeBuild()` returning true: only the header's free-build tag reads it, so it is looks.
  - `StatusTerm.title`: wording.
- **Kills move between runs.** Timed-out mutants count as killed and differ from run to run. One reset in `StatSheet.resolve` was "timed out" in the first run and survived in the second. It was real harm, and a test now kills it outright.

Phase 4.1 is done: the rule is added and its violators are listed as debts. Phase 4 steps 2 and 3 were not touched.

- The rule `enumSwitchDefault` matches a `default` in a switch whose every case label is a bare name.
- **True violators:** 10 arms in 8 files, all of them enum switches.
- **False positives:** 0 of the other 15 `default` arms in `src/main`: text, int, char, `KeyEvent.VK_*` and patterns are not matched.
- A throwaway probe file (deleted) showed:
  - a colon-style enum case is matched;
  - `case E.A` and `case null, default` are missed;
  - a bare int-constant label would be taken for an enum, though none exists today.
- All 8 files are in packages others are editing (`td.tower`, `td.ui`, `td`), so I fixed none and listed them as debts.

**3. `checkstyle-debts.xml` and `checkstyle.xml`**

- Deleted from `checkstyle-debts.xml`: nothing.
- Added to `checkstyle-debts.xml`: 8 lines with id `enumSwitchDefault`, under the comment `<!-- A default arm in a switch over an enum: a new constant compiles without being decided. -->`:
  - `td/tower/MortarTower.java`
  - `td/tower/SeekerTower.java`
  - `td/TowerDefense.java`
  - `td/ui/EnemyFrameBuilder.java`
  - `td/ui/GroundArt.java`
  - `td/ui/Java2DFrameRenderer.java` (2 arms)
  - `td/ui/TowerFoundations.java` (2 arms)
  - `td/ui/render/AsciiBoardRenderer.java`
- `checkstyle.xml`: one new `MatchXpath` module, id `enumSwitchDefault`, placed after `sealedSwitchDefault`, with a two-line comment and a message that points to `docs/DESIGN.md` §6. It does not apply to tests, which have no violator. No limit was changed. No prose rule was added anywhere, since §6 and §14 already state it.

**4. Classes**

No production class was created or deleted. Two test classes were created:
- `src/test/java/td/stat/DaylightFieldTest.java` (20 lines): daylight covers a point by its distance from the circle's centre on both axes.
- `src/test/java/td/stat/StatRecorderTest.java` (22 lines): a recorder keeps every kind of contribution to its own stat and ignores other stats.

**5. Tests added, with the harm each guards**

- `StatSheetTest.aContributionThatEndsLeavesNothingBehindOnTheNextResolve`: a dropped reset would let an ended effect's flat, percent, multiplier, set value or cap keep changing an enemy's stats.
- `DaylightFieldTest.aPointIsInDaylightOnlyWithinTheRadiusOfACircleWhereverItStands`: which enemies lose their aura and jam under a Beacon.
- `ResolvedStatsTest.twoResolutionsHaveTheSameValuesOnlyWhenEveryStatResolvedAlike`: this is the tower inspection cache key. A wrong answer shows the player stale figures.
- `StatModifiersTest.timesAddsAPercentOnceForEveryRepeat`: stacked percent bundles.
- `StatModifiersTest.timesOnceLeavesTheBundleAsItIs`: a null result here would make a tick throw.
- `StatRecorderTest.everyKindOfContributionToItsStatIsRecordedAsOneModifierAndOtherStatsAreIgnored`: the enemy stat breakdown, which is what the player may know.
- `StatUnitTest.aStoredTickCountReadsInSeconds`, `healthATickReadsInPointsASecond`, `pixelsATickReadInCellsASecond`: figures the player decides on.
- `EconomyLedgerTest.startingALevelTellsTheListenersItsCreditsAndLives` and `aChargedPaymentTellsTheListenersTheCreditsLeft`: the cash and lives shown to the player.

**6. Hand-offs**

- **`tower.md` / `ui.md` / `engine.md`:** pay the new `enumSwitchDefault` lines by listing the constants or splitting the enum.
  - `MortarTower:838`, `SeekerTower:461`
  - `EnemyFrameBuilder:635`, `GroundArt:202`, `Java2DFrameRenderer:652/663`, `TowerFoundations:1995/2057`, `AsciiBoardRenderer:42`
  - `TowerDefense:845`
- **Unused methods:** `td.damage.DamageMix.dominant()` and `td.stat.StatModifiers.scaledBy(float)` have no caller in `src/main`. They could be deleted, along with the test assertions that use them.
- **No real defect found.** No surviving mutant showed code that is wrong, only code that was untested.

**7. Surprises**

- **Shared scratchpad:** another agent rewrote `scratchpad/survivors.py` in the middle of my run, so I moved my files to `scratchpad/wp13/`.
- **Stale report entries:** pitest reports are not timestamped and not cleaned between runs. The `td.damage` report directory still held the earlier `td.stat` pages, so I deleted `target/pit-reports` before each later run.
- **Committing part of the doc:** without `git add -p`, I committed the damage bullet alone by taking the economy bullet out of `foundations.md` and putting it back after the commit.
- **One doc sentence updated:** in the "What is wrong" section of `foundations.md`, the sentence "The check written for sealed types does not see enum switches; see phase 4." now ends "phase 4.1 adds one that does."

**8. Last `mvn verify`**

Run before the last commit (2cdbdcc5): exit 0, no failures or errors. The working tree is clean.