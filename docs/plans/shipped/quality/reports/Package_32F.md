Work package 32 (Phase 4, steps 2 and 3) is done in 5 commits. The last plain `mvn verify` (after `rm -rf target/test-classes`) passed with exit 0.

**1. Branch and commits**
Branch: `worktree-agent-af7ea235562995a30`, base 9b9aeea6 (after the reset `git log --oneline -1` read "Record the rule files of tower, ui and content as integrated").
```
71a9a2cf Triage the zone rule file
44f8b5af Triage the path rule file
0c0ce7b6 Triage the stat rule file
9f6188c4 Triage the damage, term and economy rule files
b9651357 Drop the unused util edge from damage and path and the repeated level bans
```

**2. Step 2: each package's block against its promise**
The map comment for leaves says "Leaves: nothing of td but themselves". The actual `td` imports in `src/main` were counted per package.

| Package | Promise | Block | What I did |
|---|---|---|---|
| `util` | thread, tick and chance primitives | `disallow td` | Matches; no `td` imports. Unchanged. |
| `term` | the game's vocabulary; "depends on nothing in td" | `disallow td` | Matches. Unchanged. |
| `board` | scale, cell↔pixel math, the ground | `disallow td` | Matches; no AWT. Unchanged. |
| `damage` | a leaf: how damage is stored and combines | allowed `td.util`, `disallow td` | It imports nothing from `td`, so the allow contradicted the leaf comment. Deleted `<allow pkg="td.util"/>`. |
| `path` | a leaf: a path's pixel geometry | allowed `td.path` and `td.util` | It imports only `td.path`/`td.path.smoothing`. Deleted `<allow pkg="td.util"/>`. |
| `stat` | the stat formula; damage, term, util | allows those three | Imports exactly those three. Unchanged. |
| `economy` | money and lives | allows `td.term`, `td.util` | Imports only `td.term`. I kept `td.util`: its layer may import leaves, and removing it would only make a plausible future use (for example `Threads`) need a widening. |
| `cell` | squares, buildability | `allow td.tower.Tower`, `disallow td` | Matches; the one `td.tower` import is `Tower`, which is the model edge. Unchanged. |
| `projectile` | what lives on after a shot | targeting allowed; tower, world, wave, zone, cell, save banned | Imports `enemy`, `util` only. Deleted the redundant `td.level` line. |
| `zone` | what lives on after a shot | targeting allowed; tower, world, projectile, wave, cell, save banned | Imports damage, effect, enemy, stat, tower.targeting, util. Deleted the redundant `td.level` line. |

The root `<disallow pkg="td.level"/>` makes the per-package line redundant, so I also deleted it from `enemy`, `wave`, `world`, `tower` and `save` (7 lines in all). Proof: temporary imports were each rejected by ImportControl, then restored with `git checkout`:
- `import td.level.BuiltInLevelCatalog;` in `Zone`, `GameWorld`, `Tower`, `GameSave`, `EnemyMob`, `Projectile` and `WaveScript`.
- `import td.util.Threads;` in `Damage` and `Vec2`.

**3. Step 3: the six rule files**
- **`damage`** (9 lines → 6)
  - Units and `PER_POINT`, "UI shows points": deleted, the `DamageUnits` Javadoc already holds it.
  - Content authored in points, converted at the boundary, float/int naming: kept. All three named boundaries still call `ofPoints`.
  - `inPoints`, never `/ 100`: kept.
  - "Nothing outside DamageUnits knows the factor": deleted as false. `DefinedEnemyMob:165` and `EnemyInspection:107` divide by `PER_POINT`.
  - No Checkstyle rule is possible for `/ 100`: about 20 legitimate percent conversions use it.
- **`term`** (9 → 6)
  - "Depends on nothing in td": deleted, the map holds it.
  - Term owned by a domain enum: kept, with the examples cut to two. The five-name list was incomplete (`Affix`, `StatTerm`, `ShapeKeyword` were missing).
  - The `family.constant` key format: deleted, `Term.key` Javadoc holds it.
  - `TermText`, never a `String`: kept.
  - The wording rule: deleted, `TermWordingTest` checks it.
  - Lower-case first and `asSentence`: deleted, the `TermText` and `Term.describe` Javadoc hold it.
  - Numbers via `TermNumbers`: kept.
- **`economy`** (18 → 7)
  - The two-thread intro: deleted, `EconomyLedger` Javadoc holds it.
  - Assign in the lock, fire outside it: deleted. Root `CLAUDE.md` and the class Javadoc hold it. The "touch Swing" reason was not moved: listeners only call `invokeLater`.
  - CopyOnWriteArrayList and `volatile`: deleted, root `CLAUDE.md` and the code hold them.
  - `state()` once: deleted, its Javadoc holds it.
  - `canPay` advisory / `doPay` atomic: deleted, root `CLAUDE.md` holds it.
  - `EconomyDelta` per event: the factory inventory was deleted (the factories' Javadoc holds it). "A new event is a factory, never a ledger method" and the free-build-is-a-method reason were kept.
  - Ask `canPay`/`shortOf`/`refundOf`, never compare to `credits()`, balance players never turn free build on: kept. I verified that no balance code calls `setFreeBuild`.
- **`stat`** (25 → 9)
  - Neutral ground: deleted, the map holds it.
  - The generic core, `StatSheet`/`StatView` enemy-only, `ResolvedStats`: deleted, the type parameters and Javadoc hold them.
  - The formula: became Javadoc on `StatSheet`. Its Javadoc had dropped the cap, and the new text follows `resolveOne` (a set value replaces the capped value, then the clamp).
  - "No stat scales another": kept.
  - The `plus`/`none` algebra: deleted, `StatModifier` Javadoc holds it. "Stacking rules stay with the source" was kept.
  - The `StatAccumulator` primitives line: kept.
  - Cache and allocation: deleted, `StatSheet` Javadoc holds it. "Whoever changes an input invalidates" became Javadoc on `StatSheet.invalidate`.
  - `DisruptionField`/`DaylightField`: deleted, their Javadoc holds it.
  - A new stat's constructor fields and `StatLooks` case: deleted, the exhaustive switch and the constructor force them. The `HitResolution` sentence was kept.
  - No line speaks of radius units, so nothing to fix for `DisruptionAura`.
- **`path`** (19 → 4)
  - Intro: deleted, the map holds it.
  - `Point`/`Vec2`: deleted, their Javadoc holds it. "Convert only in PathBuilder/PathCoverage" was deleted as false: `BoardSurvey.java:149` converts a cell itself.
  - The pipeline: deleted, `PathBuilder` Javadoc holds it. "Corners any distance/angle apart" became Javadoc on `PathBuilder`.
  - `ArcLengthPath` the single answer: kept. `of` empty: `of` Javadoc holds it. `poseAt` clamps: the code shows it.
  - Buildability: deleted, `PathCoverage` Javadoc and code hold it. The union is in `LevelBuilder:83`.
  - Smoothing: deleted, `PathSmoothing.none`, `CornerSmoothing` and `CornerCurve` Javadoc hold it.
  - `PathColor`: "level content, not a UI colour role" became Javadoc on `PathColor`.
  - `FinishLine`: kept.
- **`zone`** (30 → 7)
  - The disc / credit / no crit description: deleted, `Zone` Javadoc holds it. "Hidden ones included" became Javadoc on `Zone`: `everyone` uses `validTarget`.
  - "Once sold the credit is simply dropped": deleted as false, see section 6.
  - Shared pulse ticks, no stacking: deleted, `ZoneRoster` and `startWave` Javadoc hold it. "Zones combine only through effects" was kept.
  - The tick order: deleted, root `CLAUDE.md` holds it. "GameEngine clears it": deleted, it describes `GameEngine`.
  - The mine: deleted, `stepOn`, `detonate` and `ZoneTrigger` Javadoc hold it.
  - Enemy zones, nobody owner, blinding strongest, `UNTIL_WAVE_END`, `endWave`/`startWave`, ward arming: deleted, Javadoc on `ZoneOwner.nobody`, `disruptionAt`, `Zone` and `ZoneRoster` holds all of it.
  - `ZonePulse` numbers / kind's effects: kept.
  - `touch` adds only time-dependent parts; others call it with `shareOf`: kept and merged (`shareOf` exists).
  - Fallout "poisons when it has strength": deleted as false. `FALLOUT` has no pool and `hitsDirectly` is false. The rest is in `ZoneKind.FALLOUT` Javadoc and `ZoneEffects`.
  - `putOut`: "Besides a wave's clear, nothing ends a zone before its time" became Javadoc on `Zone.putOut`.
  - Per-enemy memory: deleted, `keepOnly` Javadoc and the field hold it.

**4. Checkstyle, TODO and tests**
`checkstyle-imports.xml` only lost lines:
- `<allow pkg="td.util"/>` in `damage` and in `path`.
- `<disallow pkg="td.level"/>` in `enemy`, `projectile`, `zone`, `wave`, `world`, `tower` and `save`.

`checkstyle.xml`, `checkstyle-debts.xml` and `TODO.md` are unchanged, and no test was touched. The only Java changes are Javadoc, in `StatSheet`, `PathBuilder`, `PathColor` and `Zone`.

**5. Hand-offs**
- **`DESIGN.md` §2 table** (the other delegate owns it): it has no `board` or `cell` row. Proposed rows:
  - `| \`board\` | the board's scale, cell↔pixel math and the ground it is painted on |`
  - `| \`cell\` | a square's occupancy and buildability |`
  - Optional, the `path` row: `| \`path\` | a path's pixel geometry: where distance *d* along it is, and which cells it covers |`
- **Root `CLAUDE.md` "Packages"**: nothing I found is false.
- **`DisruptionAura.radius`**: still pixels, while other radii are in cells. Converting it is not a few lines: content in `Affix:287-289`, `KeeperEnemy:38`, `LabyrinthLevel:89`, `StormTwinsEnemy:52,79`; `DevEffects:160`; readers `AbilityText:39`, `EnemyFrameBuilder:542`, `DisruptionField:31`; and 9 test literals (`GameEngineTest`, `BeaconTowerTest`, `EnemyFrameBuilderTest`, `TowerSheetTextTest`, `TowerEffectFrameBuilderTest`, `PowerBenchTest`). This goes to the enemy/stat owner.
- **`td/balance/BoardSurvey.java:149`**: works out a cell's pixel centre by hand, the same sum as `PathBuilder.build`. A method on `Point` (or in `td.board`) would hold "one conversion" in code.
- **The tower owner**: a sold tower's zones live on and keep their slows and reveals, but deal no damage. `ComposedTower.doCleanup` calls `TowerHits.retire()`, and `land` then returns `HitResult.none()`. Is that intended?
- **`td/balance/CLAUDE.md`** may be the better home for "the balance tools' players never turn free build on", which stays in economy for now.

**6. Surprises**
- Three rule lines were false: the "credit dropped" zone line, "fallout poisons", and the `DamageUnits` factor claim. A fourth, "convert only in PathBuilder/PathCoverage", was broken by `BoardSurvey`.
- `StatSheet`'s own Javadoc had lost the cap that only the rule file stated.
- The `StatLooks` checklist line was already enforced by the compiler.

**7. Last `mvn verify`**
Plain run, `rm -rf target/test-classes` first, exit 0, no failures. It ran on the exact tree of the four triage commits. The import-map commit had its own green verify before it was committed.