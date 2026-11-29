## Report for work package 19 (enemy.md phases 5 and 6)

Both phases are committed, `mvn verify` passed on each commit, the enemy sheets are byte for byte the same, and the radius printout matches to the bit. One tooltip text in the wave preview now shows a different figure (section 7).

**1. Branch and log**
Branch `worktree-agent-a01008788ab68e7cc`, based on a7e63967.
```
040f2c3e Measure ability radii in cells
b22cb2b3 Hold each affix's numbers in its own row
```

**2. Phases**
- **Phase 5, done (b22cb2b3).**
  - The six per-rank switches (Elusive's agility, Command's stacks, Ward's points, Mend's heal per tick, Jamming's aura, Vengeance's seconds) are now `RankValues` lookups.
  - Every static constant moved out of the shared block into the constant of the affix that uses it, as `private final` fields of that constant's body. They are fields rather than constructor arguments because the affixes share no common set of numbers: one constructor would have to take every affix's numbers. The reason is in the commit body.
  - Commanding, Warding, Mending and Vengeful build their ability through one shared method, `castOnAllies`.
  - Exalted keeps its own maths as a method (`exaltedBase`, with the one switch left, over `stat.direction()`, no `default`).
  - Declaration order, words, titles and keys are unchanged.
- **Phase 6, done (040f2c3e).**
  - `RadiusTarget(float radiusCells)` and `SupportAura(EffectKind kind, float radiusCells)` now hold cells.
  - `MobAbilityContext` converts once, in a new `pixels(RadiusTarget)` (cells × board scale). It uses that to measure who a cast or a rewind reaches. The cast moment is still recorded in pixels (cells × scale), and `MobEvent.Cast` now gets the cells directly.
  - `AbilityText` prints `radiusCells()` as it is, so `AbilityText.Words` lost its `cellSize` component.
  - The TODO entry is deleted.
- **Phase 7:** not done, as instructed.

**3. Debts**
- `checkstyle-debts.xml`: no lines deleted. Neither phase touched a listed file's debt, and `DefinedEnemyMob`'s `fileLength`/`fanOut` lines are still needed (its line count is unchanged).
- `checkstyle-imports.xml`: nothing deleted. No limits lowered in `checkstyle.xml`.
- `TODO.md`: deleted "Ability radii are in pixels, the rest of the engine in cells". The "Affix numbers are unbalanced placeholders" entry stays (that is the game work). Its **Where** line was rewritten because it was no longer true: it now reads "each affix's row: its numbers, a value for each rank where they grow with rank".

**4. Classes**
- **Created:** `td/enemy/RankValues.java`, 25 lines. Its job: "One value for each rank, in ladder order, so tuning one rank edits one value." It is a package-private generic record over a `List<T>`, with `of(grunt, soldier, veteran, elite, boss)` and `at(Rank)` (reads by `rank.ordinal()`; `Rank` documents that its declaration order is ladder order).
- **Deleted:** none.
- **`Affix`:**

| | Before | After |
|---|---|---|
| Lines | 540 | 514 |
| Methods | 75 | 71 |
| Switches | 7 | 1 |

- **Tuning one affix at one rank** is now an edit of one value in that affix's `RankValues.of(...)` field, inside its own constant. Its other numbers (reach, interval, hold, shares) are fields beside it in the same constant.

**5. Tests**
None added or deleted, and no expected value changed. These had argument edits only:
- `AbilityTextTest`, `TermWordingTest`: `Words` lost its cell-size argument, so the unused `CELL` and `CELL_SIZE` constants went. `AbilityTextTest`'s `RadiusTarget(2 * CELL)` became `RadiusTarget(2f)`, and it still expects "2 cells".
- `BacklashTest`, `RewindTest`, `SilenceTest`: 80 px became 2.5 cells.
- `DefinedEnemyMobAbilityTest`: added `RADIUS_CELLS = 2.5f`, with `RADIUS = RADIUS_CELLS * BoardFixtures.SCALE` kept as the pixel figure its distances and expected cast radius use.
- `ObservedEnemyTest`: `RadiusTarget(radiusCells)`, and its unused `BoardFixtures` import is gone.
- `EnemyDefinitionTest` is untouched: its radii (75, 50, 120) don't depend on the unit, and its input and expected value stay equal.

**6. Files outside td.enemy, and hand-offs**
- `td/level/AmberHiveLevel.java`: 80f became 2.5f.
- `td/level/LastHourLevel.java`: 90f became 2.8125f.
- `td/level/RiftLevel.java`: `eclipse` default 110f became 3.4375f, `eclipse(80, 150f)` became `eclipse(80, 4.6875f)`, and the parameter is renamed `radiusCells`.
- `td/level/WardenEnemy.java`: 150f became 4.6875f.
- `td/ui/EnemyFrameBuilder.java`: one expression. The support aura ring radius `aura.radius()` became `aura.radiusCells() * mob.cellSize()`, wrapped onto two lines. To allow this, `DefinedEnemyMob.cellSize()` went from package-private to public (a visibility change only, no line added).
- `TODO.md` as in section 3.
- **Hand-offs:**
  - `docs/quality/content.md` line 103 still says the level call sites change in phase 6. They are done here, so that line can be struck.
  - `DisruptionAura.radius` (td.stat, Jamming's ring and `AbilityText.jam`) is still in pixels and still divided by the cell size. That belongs to the owner of td.stat.

**7. Surprises and decisions**
- **Every radius divided exactly.** The game board is always 32 px (`BoardGeometry.empty()`, which `LevelBuilder` carries forward; nothing else sets the game's board). The built-in radii were 80, 90, 100, 110, 120 and 150 px, which are 2.5, 2.8125, 3.125, 3.4375, 3.75 and 4.6875 cells, all exact in float, so nothing needed rounding.
  - Several are not round numbers of cells (3.125, 4.6875 and so on), which suggests they were authored for 40-px cells. Rounding them is content work for later, not done here.
- **The one text change.** `PanelEnemy`, the wave preview strip, builds its preview mobs on a board sized to the strip. Its tooltip (`EnemyInfoText`) used to divide the pixel radius by the strip's cell size, so it showed a different reach than the game. It now shows the true cells, the same figure the inspector and `CandidateLooks` show; I took this as fixing a wrong figure. The same tooltip's jam radius is still divided by the strip's cell (the td.stat hand-off above). Nothing in play changes.
- **Pictures should be unaffected.** The preview never draws the support ring (no selection) or a cast pulse (a periodic trigger doesn't fire on its single tick 0). In play the ring is cells × 32, the same pixels as before.
- **Checking the affix dump.** The scratch dump prints identity hashes of anonymous trait ids, which change with class loading, so they were masked before comparing.

**8. Results**
- **Last `mvn verify`:** exit 0, a full run with no timeouts, on both b22cb2b3 and 040f2c3e.
- **Enemy sheets:** `EnemyPowerReport` was run before the first edit and after each commit's change. `enemies.html`, `enemy-baseline.tsv` and `enemy-power.tsv` are byte-identical both times. The console is identical apart from a blank line and the timing my `time` wrapper added to the baseline. The enemy report measures no affix, so I also compared a scratch dump: every affix applied alone, and in one combination, to every built-in and level-custom definition, at every rank and three health factors, covering the definition, title, texts and flags.
  - After phase 5 the dump was identical.
  - After phase 6 it was identical once `RadiusTarget[radiusCells=c]` is read as c × 32 px.
- **Radius printout:** the pixel radius every built-in ability (and its support aura) measures with, on every definition, rank and affix, 20,223 lines printed as float bits in hex. It is identical before and after phase 6. It first caught a missed `eclipse(80, 150f)` call site, which was fixed before the commit.
- The scratch files are outside the repository, in `<scratchpad>` (`dump\Dump.java`, `report.sh`), and none were committed.