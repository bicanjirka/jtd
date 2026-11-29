Package 29 is done. All five towers are renamed in five commits on `main`, on top of 3a6aa691. Each commit passed `mvn verify`, and all nine pictures stayed byte-identical after every commit. I made no separate docs commit because each tower's docs went into its own commit. The hand-over file is deleted and the working tree is clean apart from `?? .claude/worktrees/`.

**1. `git log --oneline 3a6aa691..HEAD`**
```
6a65c7ee Rename the Aura tower to Beacon
831a6746 Rename the Cinder tower to Scorcher
30bd1747 Rename the Seeker tower to Aerie
8d0fcfaa Rename the Pulse tower to Obelisk
24c8f553 Rename the Splash tower to Burst
```
One slip: the IDE's Burst rename also edited a shipped record, `docs/features/shipped/FEATURE-next-gen-splash-tower.md` (`TowerLook.SPLASH` → `BURST`), and 24c8f553 carries that edit. 8d0fcfaa restores the file to its base version and says so in its body. Across the whole range, `git diff --stat 3a6aa691 -- docs/features docs/plans docs/quality docs/adr docs/releases` is empty.

**2. Per tower** (nothing skipped; counts include nested and test types)
- **Burst:** 17 types: `BurstTower`, `BurstSpec`, `BurstMechanic`, `BurstHexes`, `BurstCasts`, `BurstUpgrades`, `BurstFlight`, `BurstLightning`, `BurstPassive`, `BurstBlasts`, `BurstSheet`, `BurstFight` (nested), `BurstFoundation`, `BurstEffectFrameBuilder`, `BurstImpactEffectFrameBuilder`, `BurstBlastLook` (nested), `BurstTowerTest`. 2 packages, `td.tower.burst` in main and test.
- **Obelisk:** 9 types: `ObeliskTower`, `ObeliskSpec`, `ObeliskMechanic`, `ObeliskSheet`, `ObeliskUpgrades`, `ObeliskFight`, `ObeliskFoundation`, `ObeliskEffectFrameBuilder`, `ObeliskTowerTest`. 2 packages.
- **Aerie:** 13 types: `AerieTower`, `AerieSpec`, `AerieNest`, `AerieMechanic`, `AerieUpgrades`, `AerieBrood`, `AerieIce`, `AerieSheet`, `AerieImpact`, `AerieFoundation`, `AerieEffectFrameBuilder`, `AerieTowerTest`, `AerieNestTest`. 2 packages.
- **Scorcher:** 9 types: `ScorcherTower`, `ScorcherSpec`, `ScorcherMechanic`, `ScorcherUpgrades`, `ScorcherSheet`, `ScorcherFight`, `ScorcherFoundation`, `ScorcherEffectFrameBuilder`, `ScorcherTowerTest`. 2 packages.
- **Beacon:** 7 types: `BeaconTower`, `BeaconMechanic`, `BeaconUpgrades`, `BeaconFight`, `BeaconFoundation`, `BeaconEffectFrameBuilder`, `BeaconTowerTest`. 1 package (there was no test package).
- **Members and constants renamed in place, enum order unchanged:**
  - `TowerFactory.Type` → `BURST`, `OBELISK`, `AERIE`, `SCORCHER`, `BEACON`.
  - `TowerFactory` and `TowerFixtures` factories → `burst()`, `obelisk()`, `aerie()`, `scorcher()`, `beacon()`.
  - `TowerVisitor` → `visitBurstTower`, `visitObeliskTower`, `visitAerieTower`, `visitScorcherTower`, `visitBeaconTower`.
  - `TowerLook` → `BURST`, `OBELISK`, `AERIE`, `SCORCHER`, `BEACON`.
  - `Palette` → `TOWER_<NAME>_BODY`, plus `TERM_AURA` → `TERM_BEACON`. It tones only Beacon terms (Lit, light, Kinship…); its comment now reads "Lit's and Kinship's tone."
  - `EffectLook` → `BURST_FLASH`, `BURST_DETONATION`, `BURST_DETONATION_DARK`.
  - `ObeliskFoundation.Rune.PULSE` → `OBELISK`.
  - `UpgradeTreePlans` fields → `BURST`, `OBELISK`, `AERIE`, `SCORCHER`, `BEACON`.
  - Parameters, locals and fields named after the old class in the visitors and builders, `TowerLooks`' row locals, and the test helpers `obeliskWith`, `obeliskHits`, `burstShots`, `beaconWith`.

**3. Ids**
- `FORMAT` was 16 and is now 17, raised once in 24c8f553, with the reason in that commit's body.
- Node id prefixes: `burst.hex_of_doom`, `obelisk.knell`, `aerie.deep_freeze`, `scorcher.core`, `beacon.lantern`.
- Pictogram keys follow the node ids (`PerkPictograms`: `"obelisk.burden" → "=obelisk.deep_pull"`).
- Saved type names come from `Type.name()`, so a save now reads `tower OBELISK …`.
- Sheet and judge keys: `TowerJudge` uses `"BURST"`, `"OBELISK"`, `"AERIE"`, `"SCORCHER"`; `TowerSheet.SUPPORT` is `Set.of("BEACON")`.
- The new `PreviewBoard` words (it parses `Type.valueOf(upper)`): `place burst`, `place obelisk`, `place aerie`, `place scorcher`, `place beacon`. Sniper and Mortar are unchanged.
- The IDE did not touch any string the Driver reads by reflection, and I changed none.

**4. Checkstyle**
- `checkstyle-debts.xml`: two lines re-pointed, same id: `wideInterface` `…tower[\\/]burst[\\/]Hex\.java$` and `fanOut` `…tower[\\/]burst[\\/]BurstTower\.java$`. The `MortarTower` line is untouched.
- `checkstyle-imports.xml`: the kind-class regex appears three times; the package-list regexes on lines 139, 142 and 144 changed.
- `checkstyle.xml`: the `testOnly` pattern names the new classes and factories.
- Totals are 9 insertions and 9 deletions: no line added, no limit raised.

**5. Old words kept on purpose**
- **"splash" as area damage or visual:**
  - `SplashDraw`, a disc where an area blast lands.
  - Prose: `TowerStatRow` ("leaves out splash"), `BeamDraw` ("splash centre"), `ProjectilePainter`, `TowerEffectPainter`.
  - Tests: `FakeEnemyMob` ("not from splash"), `UpgradeNodeTest` ("+30% splash radius").
  - `BlastArt`'s tar splashes and the test `aMortarShellTravelsThenSplashes…`.
- **"pulse" as a zone, burn or render tick:** `ZonePulse`, `PulseMovement`, `EffectPulseDraw`, `PULSE_*` constants, the render pulse, and every zone or effect test name.
- **"aura" as an enemy's or a generic buff emission:**
  - Enemy: `SupportAura`, `DisruptionAura`, `supportAura`.
  - Generic emission: `TowerInspection.auras`/`withAuras` (count of buffing towers), the `NodeEffects`/`UpgradeNode`/`ExperienceAwarder`/`TowerStat` comments, `TowerStatsTest`'s `anAuraBuff…` and `disruptionTakenMultipliesAcrossAuras`, and `TowerFixtures.buffed`'s javadoc.
  - Player-facing text: "no aura" in Daylight, Ringleader and Spotlight.
  - Docs and skills: BALANCE.md, ARCHITECTURE.md, tower-retune SKILL.md line 70.
  - `FakeTower`'s "as an Aura would" became lowercase "as an aura would".
- **`ChoicesTest`'s "Cinder":** an arbitrary word in an alphabetical-sort test; renaming it would change the sort.
- **TODO.md lines 255 and 262:** they name shipped doc files (`FEATURE-…-cinder…md`).
- **`.claude/skills/run-jtd/upgrade-board.html`:** an old mock-up with its own embedded data (it still lists 'sonar'); nothing reads it.
- Dated records (adr, plans/shipped, quality, features/shipped, releases) are untouched.
- **Order that depends on a renamed key:** none that reaches results. `BenchBuilds.key()` and `SearchingPlayer`'s `kind` strings sort node ids alphabetically, so their text order moves (`aerie.*` now sorts before `base.*`). They are only identity keys in `LinkedHashMap`s and `putIfAbsent`, so iteration order is still insertion order. No `TreeMap` or sheet is sorted by a tower name or id: `StatModifiers`' `TreeMap` keys on the stat enum, `TowerBench` sorts rows by an order list, and sheet rows follow `Type` ordinal.

**6. Tests changed beyond names and ids**
- `GameSaveTextTest`: the literal save lines `tower PULSE …` became `tower OBELISK …`, since they are the saved type id.
- `MobEventTextTest`: the arbitrary origin labels `"Pulse@1,1"` and `"Cinder@3,4"` became `"Obelisk@1,1"` and `"Scorcher@3,4"`, in the input and the expected line alike. The game builds these labels from `displayName`.
- No other expected value changed.

**7. Docs, rules and skills edited**
- Root `CLAUDE.md` (package list).
- `td/tower/CLAUDE.md`:
  - Package list and sub-package pointers.
  - The 10% faster Pulse example now says Obelisk.
  - `BeaconTower.lights`.
  - The naming rule, rewritten the other way round in the Beacon commit: class, package, `Type` constant and node id prefix carry the shown name, and renaming a tower renames all four and raises `FORMAT`.
- The five per-kind `CLAUDE.md` files moved with their packages and their class names were updated.
- The `TowerFactory.Type.displayName` javadoc.
- `TODO.md`: paths and class names, plus `--towers scorcher`.
- `docs/CONTENT.md`: "Scorcher-only".
- `docs/UI.md`: three tower names in the hue table.
- Skills:
  - run-jtd: `TowerArt.java`, `td/ui/LookChecks.java` (`TowerLook` constants), `GOTCHAS.md` ("Aeries").
  - tower-retune: `DpsProbe.java` usage comment, `SKILL.md` (`aerie.deep_freeze`).
  - `jtd-balance-tools/SKILL.md` needed nothing.
- **Retune baselines, edited by text and not regenerated:** `tower-prices.tsv` (96 lines), `tower-stages.tsv` (25) and `towers.tsv` (377). `tower-scenarios.tsv` had no hits. For each file I compared base 3a6aa691 and HEAD with letters and underscores stripped (`tr -d 'A-Za-z_' | md5sum`); all four match, so no digit or punctuation changed.

**8. IDE and surprises**
- `rename_refactoring` worked throughout, with `applied:true` on every call; classes that also have a constructor needed `targetIndex: 1`.
- The package rename moved the directories, including the per-kind `CLAUDE.md` files.
- With text occurrences on, the IDE also rewrites prose, and badly: it turned `td.tower.splash`-style paths into a bare `burst` in docs and rule files, and dropped `.add`/`.obelisk` from the TODO paths. After every rename I reverted the history docs it touched and hand-fixed the living ones.
- Hand-offs: none.

**9. Last checks**
- Last `mvn verify` (after `rm -rf target/test-classes`, on 6a65c7ee): BUILD SUCCESS, 2056 tests, 0 failures or errors. The 5 s test never failed.
- Pictures: after each commit I ran my copy of art.sh (only the `place` words changed) and compared with `cmp`. All 8 `art/*.png` and `scene.png` were the same after every commit, so no sheet needed inspecting.
- `DpsProbe.java` compiled each time. Stale `.class` files under run-jtd were deleted before every run and at the end.

Files are in ``:
- `src/main/java/td/tower/{burst,obelisk,aerie,scorcher,beacon}/`
- `src/main/java/td/tower/CLAUDE.md`
- `checkstyle-debts.xml`, `checkstyle-imports.xml`, `checkstyle.xml`
- `.claude/skills/tower-retune/baseline/*.tsv`

The art script with the new words is `<scratchpad>`.