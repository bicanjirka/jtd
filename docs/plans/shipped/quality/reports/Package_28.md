# Package 28 report: ui.md Phase 6 and the `PanelDev` split

Phase 6 is done, but as nine packages, not six, and Swing is not confined to `hud`. Every commit passed `mvn verify`; the last is a plain `mvn verify`, exit 0. Pictures are byte-identical after every commit. No live `run-jtd` pass was made.

## 1. Branch and log

Branch `worktree-agent-ae0f2b6eefc842435`, base 3b91cad2, working tree clean.

```
e482ca06 Name the UI's packages in the rule files and the docs
80603c72 Split the dev panel into a component per section
7826b447 Move how the game is operated into td.ui.hud
403577b0 Move how a frame is put together into td.ui.board
be33b601 Move how a tower's tree is shown into td.ui.upgrade
975f4d40 Move how an info sheet reads and is shown into td.ui.sheet
891a5ac0 Move the controls every panel is made of into td.ui.control
1df4f23d Move how a tower looks into td.ui.tower
2e83b7ee Move how an enemy looks into td.ui.enemy
f945d288 Move what every painter shares into td.ui.paint
```

Order differs from the document (`enemy, tower, upgrade, sheet, hud, board`): `upgrade` imports `sheet` and `hud` imports `board`, so each lower package went first.

## 2. Packages

`td.ui` now holds only `CLAUDE.md`. Low to high; each imports only those above it in this table.

| Package | Types | Public | Status |
|---|---|---|---|
| `td.ui.render` | 111 | 110 | existing; gained `DrawHeight`, `PlacedDraw` |
| `td.ui.paint` | 29 | 23 | **new, not in ui.md** |
| `td.ui.enemy` | 10 | 6 | done |
| `td.ui.tower` | 48 | 15 | done, with projectiles and zones |
| `td.ui.control` | 9 | 9 | **new, not in ui.md** |
| `td.ui.sheet` | 25 | 14 | done, with its Swing pane, tooltips and `ConfirmPopup` |
| `td.ui.upgrade` | 9 | 2 | done, with `PanelUpgradeTree` |
| `td.ui.board` | 6 | 4 | done, Swing-free |
| `td.ui.hud` | 47 | 17 | done; the 17 were all public at base |

What I redrew, and why:

- **`paint` added.** Enemy, tower, sheet and panel painters all read the role colour tables, `Hud` tones, `SceneLight`, `Stamps`/`Glows`/`KeptPatches`, pictograms and `TermIconPainter`. ui.md puts the kept pictures in `board`, which sits above the painters that use them; that would be a cycle.
- **`control` added, and Swing allowed outside `hud`.** With Swing only in `hud`, `sheet` published 16 of 18 types and `upgrade` 8 of 9, each to one consumer in `hud`. So `InfoSheetDocument`, `SheetPane`, `Tooltip*`, `ConfirmPopup` sit in `sheet` and `PanelUpgradeTree` in `upgrade`. The controls they need (`HudControls`, `HudButton`, `HudToggleButton`, `HudTextField`, `ControlFace`, `GameKey`, `PaintedIcon`, `SharpImageIcon`, `BuyTileLook`) became `control` below them. The import map names the Swing files in `sheet` (five) and `upgrade` (one).
- **`tower` imports three `enemy` classes** (`EnemyFrameBuilder`, `EnemyLooks`, `EnemySprites`), named in the map. A flame, hex or blast on an enemy needs its look and body place. `enemy` imports nothing of `tower`: `EnemyPainter` is handed a `HexRunePainter`.
- **`BoardZoom` is in `hud`**, with `GameBoard` and `BoardFitLayout`, its only users.

Still publishing most of their types: `paint` (23/29) and `control` (9/9) are kits; `enemy` (6/10) is read by board, tower and sheet; `board` (4/6) is the frame's two entry points plus two painters the previews reuse; `sheet` is 14/25. I did not redraw these further.

Published only for a test or a tool: `TooltipPanel` and its `sheet()` (two hud tests read a popup's sheet), `ControlFace.hasChip()` (`PanelDevTest`), `TooltipPanel()` / `show(InfoSheet)` / `TermLooks.monogram` (`PreviewUpgrades`).

**`PanelDev` split: done.** 925 lines and 49 collaborators down to 224 lines. I compared the panel's component tree, three pictures (plain, chips shown, after readouts change) and help text built from the old and new classes headless: all identical.

**"Eleven files that import both AWT and a domain actor": not done as a step.** After phases 1-5 only three remain outside `control`/`hud`, and I left them:
- `sheet/StatLooks`: a table keyed by domain terms.
- `upgrade/PanelUpgradeTree`: a Swing panel.
- `upgrade/UpgradeTreePainter`: reads `UpgradeTree`/`UpgradeNode` types; `UpgradeNodeState` is already its record.

## 3. Debts, import map, TODO, limits

**`checkstyle-debts.xml`, deleted (3):**
- `fanOut` `BoardRenderer` (paid by moving zone-piece placement to `ZoneFrameBuilder.placeStanding`)
- `fileLength` `PanelDev`
- `fanOut` `PanelDev`

**Re-pointed (12, same rule, new path):**
- `DrawHeight` fanOut → `ui/render/`
- `EnemyFrameBuilder` fileLength, fanOut, enumSwitchDefault → `ui/enemy/`
- `InfoSheetDocument` fileLength, fanOut → `ui/sheet/`
- `TowerSheetText` fanOut → `ui/sheet/`
- `PanelUpgradeTree` fanOut, `UpgradeTreePainter` fanOut, `UpgradeTreeLayoutTest` orElseNull → `ui/upgrade/`
- `ChoiceButtonTest` orElseNull → `ui/hud/`
- (`PanelDev`'s two were re-pointed to `ui/hud/` in 7826b447, then deleted in 80603c72.)

No line added.

**Left, with what blocks each:**
- `EnemyFrameBuilder` fileLength (684) and fanOut (37): needs the builder split by overlay family; not a move.
- `EnemyFrameBuilder` enumSwitchDefault (`runeFor`): needs 33 `EffectKind` constants listed, or a hex-to-glyph answer from `td.effect`.
- `AsciiBoardRenderer` enumSwitchDefault: needs 39 `EnemyLook` constants listed.
- `InfoSheetDocument` fileLength (640), fanOut (53); `TowerSheetText` fanOut (45); `PanelUpgradeTree` fanOut (38); `UpgradeTreePainter` fanOut (36): each needs a split by row family.
- `DrawHeight` fanOut (58): one switch over every draw record.
- Two test `orElseNull` lines: untouched.
- `TowerDefense` fanOut: untouched; it imports only five hud types, so a hud entry point would not obviously take nine off.

**`checkstyle-imports.xml`:** no single-class allow deleted (none existed under `ui`). The `ui`-level AWT-free file rule is gone; `DrawHeight` left it because `render` already bans AWT. New blocks:
- `paint`: no Swing; only `render`, `paint`, `td.board`/`path`/`term`/`util`.
- `enemy`: no Swing, no `td.tower`; only `render`, `paint`; `*FrameBuilder` AWT-free.
- `tower`: no Swing; `render`, `paint`, the three enemy classes; `*FrameBuilder|TowerAnchors` AWT-free.
- `control`: Swing; `render`, `paint`, `td.key`/`term`/`util`.
- `sheet`: `control`, `enemy`, `tower`, `paint`, `render`; Swing only in `InfoSheetDocument|SheetPane|TooltipLayer|TooltipPanel|ConfirmPopup`; `*Text|TermLooks|TermSheets|SlotRowLayout|TooltipChain` AWT-free.
- `upgrade`: `sheet`, `control`, `paint`, `render`, class `tower.TowerSpriteFrameBuilder`; Swing only in `PanelUpgradeTree`; texts, layout, plans, hover, node state, offer AWT-free.
- `board`: no Swing; `enemy`, `tower`, `paint`, `render`, classes `sheet.EnemyStatText|TowerSheetText|TowerSheetCache`; `*FrameBuilder|BoardRenderer` AWT-free.
- `hud`: everything; `*Text`, `Round*`, `Status(Readout|Flash|Cheats)`, `WavesReadout`, `Choices`, `Hyphenator`, `JustifiedLineBreaker` AWT-free.

The file rule is repeated per package because import-control takes the first matching child: a rule at `ui` level would either be skipped or bypass the package's own bans.

**`TODO.md`:** no entry deleted; class paths re-pointed. **`checkstyle.xml`:** no limit changed; one message now reads "Panel borders come from td.ui.control.HudControls."

## 4. Classes created and deleted

None deleted. Created:

| Class | Lines | Job |
|---|---|---|
| `control.HudControls` | 333 | How a control paints itself and the borders panels wear (the Swing half of `Hud`). |
| `tower.ZoneDetails` | 134 | What is painted on a zone beyond its fill, one row per `ZoneLook`. |
| `enemy.HexRunePainter` | 11 | Paints a hex's rune over its enemy, handed in by whoever owns the art. |
| `hud.DevShortcuts` | 197 | The dev panel's Alt strokes, their chips, and Enter/Esc on its fields. |
| `hud.DevParts` | 81 | The small parts every dev row is laid out from. |
| `hud.DevEconomySection` | 80 | The Economy row. |
| `hud.DevLevelSection` | 112 | The Level row. |
| `hud.DevSpeedSection` | 68 | The Speed row. |
| `hud.DevSpawnSection` | 226 | The Spawn row with its preview. |
| `hud.DevSelectedSection` | 207 | The Selected row: the tower or enemy card. |
| `hud.DevBoardSection` | 115 | The Board row: cell grid, cell readouts, status line, help. |
| `hud.DevHelpText` | 77 | The dev panel's help text. |
| `td.fixtures.TooltipFixtures` (test) | 13 | Holds `NEVER`. |
| `hud.DevShortcutsTest` (test) | 22 | Chip label test. |

Shrunk: `paint.Hud` to 141 lines (tones, type scale, key chip), `paint.ZoneLooks` to 62 (colour and fill alpha only), `hud.PanelDev` to 224.

Members that moved:
- `EnemyPainter.paintMissMark` → `EnemyMarkPainter`. This keeps `EnemyPainter` at 30 collaborators: fanOut counts typed mentions, not static calls, so the handed-in painter added one.
- `ConfirmPopup.IRREVERSIBLE` now owns the colour; `PanelTowerInfo.SELL_TEXT_COLOR` is deleted.
- `BoardRenderer`'s zone loop → `ZoneFrameBuilder.placeStanding`.

Also moved: `src/main/resources/td/ui/hyph-en-us.{pat,hyp}.txt` → `resources/td/ui/hud/`, because `Hyphenator` loads them relative to its class.

## 5. Tests

No expected value changed. Tests moved with their class.
- `EventDispatchThreadExtension` → `td.fixtures`, public: five packages' tests use it.
- `TooltipLayerTest.aSourceInTheTopStripOpensItsTooltipUnderItWithLeftEdgesAligned`: its source is a plain `JPanel` with the test's own sheet instead of a `StatusIcon` with a status sheet, so the sheet test does not reach into `hud`. Same expectations (x 300, y 4+28+GAP).
- `TooltipLayerTest.NEVER` → `TooltipFixtures.NEVER`: `ChoiceButtonTest` and `FieldCompleterTest` in another package used it.
- `PanelDevTest.aStrokesChipReadsShiftFirstThenItsKey` → `DevShortcutsTest`, same body, calling `DevShortcuts.chipLabel`.

## 6. Hand-offs

- **`art.sh`** still works unchanged: the skill directory is on its classpath, so javac compiles the moved tools implicitly. The explicit line is `javac -cp "$CP" -d .claude/skills/run-jtd .claude/skills/run-jtd/*.java .claude/skills/run-jtd/td/ui/*.java .claude/skills/run-jtd/td/ui/*/*.java`. `SKILL.md` has the third glob added; it is required there because that line's classpath is `target/classes` only.
- **Stale tool classes:** delete `*.class` under `.claude/skills/run-jtd` in the main checkout after integrating (old `td/ui/TowerArtGame.class`, `td/ui/PreviewUpgrades.class`). While a tool fails to compile, `art.sh` silently runs the old classes; I deleted them before every comparison.
- **Tool directories:** `td/ui/tower/TowerArtGame.java` (package `td.ui.tower`), `td/ui/upgrade/PreviewUpgrades.java` (package `td.ui.upgrade`, run as `td.ui.upgrade.PreviewUpgrades`). `td/ui/EnemyArtGame.java` and `td/ui/LookChecks.java` stay in package `td.ui`: they need no private access now, and `art.sh`'s `td/ui/*.java` glob must match something. `DpsProbe.java` compiles.
- **Driver reflection:** no reflective member name changed. Four class names changed: `td.ui.hud.GameBoard`, `td.ui.hud.BoardZoom`, `td.ui.hud.GameScreen`, `td.ui.upgrade.PanelUpgradeTree`. Names it still reads, untouched: `TowerDefense` fields `engine`, `driver`, `gameBoard`, `screen`, `gameWorld`; methods `startSelectedLevel`, `returnToMenu`; `driver.gameTime`; `PanelUpgradeTree` field `tower` and method `boundsOf`; `GameScreen.dev()`; `GameBoard.zoom()`. `devlabels` and click-by-text walk the dev panel's tree, which is identical.
- **Live pass owed:** the dev panel's six rows (shortcuts, Enter/Esc on a field, Observe toggle) and the Driver's four class names.
- **Builder reads a painter's table:** `ZoneFrameBuilder.placeStanding` (game loop) calls `GroundArt.pieces`/`pieceAt` and `ZoneDetails.stands`. It did so from `BoardRenderer` since package 27; it is now inside one package but still a builder calling the painter's side. The fix is an AWT-free piece-geometry table both read.
- **`PanelDev`'s controls are still null until a level installs them;** the rows read them through a `Supplier` and keep the null checks that existed.
- **`docs/quality/ui.md`** is stale: target shape, the Swing rule, the "eleven files", the phase order. I did not edit it.
- **`DESIGN.md` §2** asks for a package's table row in the commit that adds it; the rows for all eight are in the last commit, the import-map blocks in each package's commit.
- **Package 29 (rename):** each tower's UI classes are in `td.ui.tower`. Rows keyed by look live elsewhere: `render.TowerLook`, `paint.TowerLooks`, `paint.TowerTermPictograms`, `upgrade.UpgradeTreePlans`.
- Not touched: the `TowerSelection` / `DevControls.selectedTower` duplicate.

## 7. Surprises and questions I answered

- **`ZoneLooks` named its painters**, and the colour resolver must sit below `enemy`. I split the table: colour rows in `paint`, painter rows in `tower.ZoneDetails`, both checked complete at class load.
- **`Hud` was Swing** but painters only read its constants; I split it instead of letting `paint` import Swing.
- **Javadoc `{@link}`s pointing up the layers** (three) became `{@code}`, so no file imports a higher package for a comment.
- **Git Bash `sed -i` writes LF;** `spotless:apply` before each commit fixed it.
- **Zones allocation reads two values on one build** (see section 8).

## 8. Last verify, pictures, harness

- **Verify:** plain `mvn -q verify` exit 0 with the last commit's tree. The last non-quiet surefire summary I saw was 2056 tests, at the hud step; since then one test method changed class.
- **Pictures:** after every commit, the eight art sheets and `scene.png` `cmp` identical to `<baseline>` (9 of 9), last run on the final tree.
- **Harness**, p99, two runs each (tick ms / frame build ms / alloc KB / paint ms):

| Loadout | Base run 1 | Base run 2 | End run 1 | End run 2 |
|---|---|---|---|---|
| default | 0.721 / 0.543 / 484 / 7.32 | 0.707 / 0.517 / 485 / 7.26 | 0.708 / 0.552 / 486 / 7.44 | 0.697 / 0.570 / 483 / 7.50 |
| zones | 0.268 / 0.521 / 349 / 11.10 | 0.265 / 0.505 / 349 / 10.74 | 0.266 / 0.542 / 352 / 10.96 | 0.271 / 0.535 / 351 / 10.97 |
| beacons | 0.879 / 0.422 / 428 / 6.86 | 0.930 / 0.440 / 425 / 6.70 | 0.919 / 0.459 / 424 / 6.82 | 0.922 / 0.455 / 427 / 6.75 |

All times are within a tenth. Zones paint is over its 10 ms budget at base and end, as known.

**Zones allocation breaches the 2 KB limit in one of the two end runs** (352 against 349). I measured it per commit from exported sources:

| Commit | Zones alloc p99, KB |
|---|---|
| base 3b91cad2 | 349, 349, 350, 349, 349 |
| paint f945d288 | 349, 349, 350 |
| enemy 2e83b7ee | 352, 349, 350 |
| tower 1df4f23d | 352, 349 |
| board 403577b0 | 352, 352 |
| end | 352, 351 |

The same build gives 349 or 352, so the reading has two modes, and the higher one first appears at the enemy commit. That commit changed the frame-building files only in package line, imports and `public` on seven `EnemyFrameBuilder` members. My reading is that it is a JIT outcome that the class renames made more likely, not a cost a line adds, but I did not identify the allocation. It is not the `placeStanding` move: with that loop put back into `BoardRenderer` the readings were 352 and 350.