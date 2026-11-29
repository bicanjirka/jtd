## Package 25 report: `ui.md` phase 3 (split the painter; the zones loadout)

### 1. Branch and commits
Branch `worktree-agent-aea5eaa4f70bf8e95` (base `c8b6ad82`, reset first and checked). Nothing is pushed or rebased.
```
7038f218 Record what the zones paint profile found
3ece2a1d Move glyph shapes and panel glyphs out of the frame renderer
f01fbfc5 Move projectile painting out of the frame renderer
334763c1 Move tower effect painting out of the frame renderer
6445bf17 Move enemy painting out of the frame renderer
845517b7 Move cell and path marks out of the frame renderer
34d6b72f Move zone painting out of the frame renderer
```
Every commit passed a plain `mvn -q verify` (exit 0, after `rm -rf target/test-classes`). No timeouts happened, so the timeout-disabled run was never needed. The last verify was the plain one, on `7038f218`.

### 2. Each painter and step
- **Zones: done.** The two `default` switches over `Palette` (`zoneFillAlpha`, `paintZoneDetail`) became `==` checks, the same idiom `GroundArt.draws` and `ZoneFrameBuilder.stands` already use. That was needed because a new painter may not have a `default`.
- **Cells and paths: done.**
- **Enemies: done.** It is split in two (`EnemyPainter` and `EnemyMarkPainter`) to stay under thirty types.
- **Tower effects: done, with one step the document did not foresee.** The switch over the 33 `TowerEffectDraw` records knows 35 types by itself; pattern types count toward fan-out, static-call qualifiers do not. So `td.ui.render` gained two sealed sub-families inside `TowerEffectDraw`:
  - `TowerMomentDraw`: Casing, Steam, ShellCarry, MuzzleBlast, FootDust, PumpSteam, Embers.
  - `SpellDraw`: SpellOrb, Curse, Shock, Thunderbolt, SpellBlast.
  - Those 12 records changed only their `implements` clause, and the `TowerEffectDraw` permits list changed. Every other switch still lists the leaf records, and no builder changed.
  - I did not write this up at the top of `ui.md` as the §6 contract asks; it is reported here.
- **Projectiles: done.** The order of the table forced two temporary package-private statics on the renderer in the tower-effects commit (`paintShell`, `paintFilledCircle`); this commit removed them.
- **Glyph shapes: done, and wider than the table.** Besides the shape factories (`GlyphShapes`), the panel glyph methods (`paintRowGlyph`, `paintEnemyGlyph`, `paintTowerGlyph`, `paintPathGlyph`, `renderTowerIcon`) moved to `GlyphPainter`. Without that the renderer would not be down to `paint`, the dispatch, the light and `colorFor`.
  - The same commit changed construction: painters now create the stateless parts only they use, and are handed what is shared (`ProjectilePainter`) or what keeps pictures (`KeptPatches`). That took the renderer from 34 types to 30.
- **Zones budget: profiled. Nothing could be kept without changing pixels, so `TODO.md` was rewritten, not deleted** (details in section 7).

### 3. Debts, `TODO.md`, and `Java2DFrameRenderer`'s size
- **Deleted from `checkstyle-debts.xml`:** the renderer's three lines.
  - `enumSwitchDefault`, in `34d6b72f`.
  - `fileLength` and `fanOut`, in `3ece2a1d`.
  - Each was checked by removing the line and running checkstyle. No line could not be deleted. `colorFor` stays, and the renderer is at exactly 30 types with it.
- **`TODO.md`:** "The zones loadout is over budget in the paint" has its **Approach** rewritten with the finding.
- **`Java2DFrameRenderer`, before → after:**

| | Base | Now |
|---|---|---|
| Lines | 1,540 | 265 |
| Method declarations (grep count) | 87 | 5 (`colorFor`, `paint`, `paintDraw`, `lightOf`, `keepLight`) |
| Types known (checkstyle fan-out) | 111 | 30 |

### 4. Classes created
All are package-private in `td.ui` unless noted. Painters marked "stateless" take no constructor argument.

| Class | Lines | Its one sentence | Handed |
|---|---|---|---|
| `ZonePainter` | 240 | Paints the ground zones and fields: each patch's ground, kept while it lies still, and what lies or stands on it. | `KeptPatches`; `SceneLight` per call |
| `ColorAlpha` | 20 | A board colour made see-through (`withAlpha`, `scaleAlpha`). | static |
| `GroundMarkPainter` | 140 | Paints the flat floor marks under the zones: the dev grid, the cell under the pointer, the path markers. | stateless |
| `SoftLine` | 29 | A ground line: a hairline over a faint halo. | static |
| `EnemyPainter` | 140 | Paints the enemies: bodies and fades, what lies on or over them, where a hit sparked or missed. | owns `EnemyMarkPainter`; `SceneLight` per call |
| `EnemyMarkPainter` | 146 | Paints the signals over an enemy: rank badge, affix pips, bars, dots, Toll ring, Silence mark. | stateless |
| `RankBadgeArt` | 66 | Paints a rank badge centred on the origin (board, Info pane, script suggestions). | static |
| `TowerEffectPainter` | 71 | Paints what a tower does beyond its own picture. | `ProjectilePainter`; owns the next three |
| `TowerStrokePainter` | 175 | Beams, tracers, flame streams, Ward outline, Ice Wake ring, rings, status marks. | stateless |
| `TowerMomentPainter` | 28 | Dispatches `TowerMomentDraw` to `TowerMomentArt`. | stateless |
| `SpellPainter` | 24 | Dispatches `SpellDraw` to `SpellArt`. | stateless |
| `TowerGroundPainter` | 83 | A tower's range rings, shadow and upgrade arrow. | `SceneLight` per call |
| `ProjectilePainter` | 93 | Shells and stones with their shadows and streaks, missiles, smoke, the splash disc. | stateless; shared with `TowerEffectPainter` |
| `GlyphShapes` | 173 | Every static shape factory. | static |
| `GlyphPainter` | 139 | The panels' glyphs and the toolbar icon. | stateless |
| `td.ui.render.TowerMomentDraw` (public, sealed) | 6 | The tower-moment family. | — |
| `td.ui.render.SpellDraw` (public, sealed) | 6 | The spell family. | — |
| `.claude/skills/run-jtd/td/ui/EnemyArtGame.java` (tool, public) | 22 | The previews' way into the package-private `EnemyPainter`, beside `TowerArtGame`. | — |

No class was deleted. Every painter is constructed once, in a field of the renderer or of its owner. No lambda, record, `Optional` or collection is allocated per draw that was not there before.

### 5. Tests
None added, deleted or rewritten in their assertions. Three tests changed only the argument type they pass: `InfoSheetDocumentTest`, `SheetPaneTest` and `TooltipLayerTest` now pass `new GlyphPainter()` where they passed `new Java2DFrameRenderer()`, because `InfoSheetDocument.of` and `SheetPane.show` now take a `GlyphPainter`. No expected value changed.

### 6. Hand-offs and files touched outside `td.ui`
- **Files outside `td.ui`:**
  - `TODO.md`, `checkstyle-debts.xml` (deletions only).
  - `src/main/java/td/ui/CLAUDE.md`: the "`Panel*` previews reuse…" line and the "the rest in `Java2DFrameRenderer`" colour line.
  - The `td.ui.render` records listed in section 2.
  - Tools: `PreviewEnemy.java`, `TowerArtSheets.java` and `TowerArtSheets5.java` now call `td.ui.EnemyArtGame.paintEnemies`. `td/ui/TowerArtGame.java` changed one line, `Java2DFrameRenderer.paintUpgradeArrow` → `TowerGroundPainter.paintUpgradeArrow`. That file is a possible small conflict point with package 26.
- **Art classes and frame builders:** none of package 26's were touched. `TowerFoundations`, `TowerEffectFrameBuilder`, `BlastArt`, `TowerSprites`, `BeaconLightArt` and `PictogramPath` are unchanged.
- **Other `td.ui` art files changed only in a call qualifier** (`Java2DFrameRenderer.xShape` → `GlyphShapes.xShape`):
  - `EnemyLooks.java`: 12 lines (181, 189, 193, 197, 212, 215, 229, 243, 253, 256, 265, 266).
  - `EnemyShapes.java`: 10 lines (74, 75, 141, 148, 198, 205, 211, 347, 392, 393).
  - `EnemyEffects.java`: 2 lines (408, 497).
- **Callers switched to the new classes:** `CandidateLooks`, `InfoSheetDocument`, `PanelEnemy`, `PanelDev`, `PanelTowerInfo`, `PanelTowerSelector`, `PathWaveRow`, `SheetPane`, `TooltipPanel`. Their field and parameter names (`renderer`, `glyphRenderer`) were left as they were; renaming should go through the IDE.

### 7. Surprises, and what the zones profile showed
- **Fan-out counts case-pattern types**, so an exhaustive 33-way sealed switch cannot fit in a class under the limit; hence the two render families.
- **Measurements from the worktree read about 1.4× slower than from a scratch copy in every phase**, the untouched tick included. So I compared two copies run from the same scratch folder, not the worktree.
- **Zones profile:** paint CPU is about 55% tower effects (blasts, puffs, shell trails, blast rings — all moving) and about 22% the zone patches.
  - Of the patch share, about two thirds is `KeptPatches.draw` drawing a Flare patch anew: the key includes each disc's radius and fade, and a disc in its last share shrinks every tick.
  - About one third is `GroundArt` painting the payload grounds live.
  - Flames and puffs are already `Stamps`.
- **Why nothing can be kept without new pixels:** a scratch test composited a translucent fill and edge through a kept `ARGB_PRE` picture versus painting it in place. 497 of 10,000 pixels differed, by up to 36 levels in a channel.
- **What could close the entry is a look decision for you,** now written in the `TODO.md` entry: shrink an ending disc in steps so a kept patch lasts several ticks, or keep a payload ground's still layer and accept the new pixels.

### 8. Measurements
- **Pictures:** after every commit, `art.sh` output (8 art sheets and the scene) was compared with `cmp` against `<baseline>`. Result each time: same=9, differ=0.
- **A 12-frame fighting `PreviewBoard` scene** (grid, placement highlight, fallout, flare and burning zones, missiles and smoke) was rendered at base and after every commit: 12/12 identical, and the scene is deterministic across three runs.
- **A mortar, Burst and Seeker scene**, rendered every two ticks with the base's classes and the branch's from one script (after the projectile and glyph commits; it has a Burst stone in flight and a selected tower's range ring): frames 1–16 identical. Frames 17–20 differ between two runs of the same build because of a random draw.
- **A glyph sheet** (every row glyph with and without a tone, every rank badge, every enemy glyph, every tower glyph and toolbar icon, the path glyph), painted through base classes and branch classes: byte-identical.
- **Frame allocation p99, base → branch, alternated runs from scratch copies:**

| Loadout | Base | Branch |
|---|---|---|
| default | 485 KB | 483 KB |
| zones | 350 KB | 350 KB |
| beacons | 425 KB | 429 KB (the base read 429 on an earlier run) |

- **Zones paint p50 / p99, alternated runs:**

| Run | Base | Branch |
|---|---|---|
| 1 | 3.79 / 12.63 ms | 4.60 / 17.59 ms |
| 2 | 4.84 / 18.00 ms | 4.03 / 14.53 ms |

  The spread within one build is as wide as between builds, so this shows no measurable change. The machine stays over the 10 ms budget because another delegate was running.
- **Tools compile** (`javac` of every `run-jtd` source in `art.sh`): clean after every commit, and `git status` was clean at each commit.
- **Last `mvn verify`:** plain run on `7038f218`, exit 0.