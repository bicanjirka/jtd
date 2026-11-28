# Quality work: `td.ui`

For one agent. Read [`README.md`](README.md) §6 (the contract) first; it applies to every phase here.

**Scope:** `td.ui` (128 files, 26,800 lines) and `td.ui.render` (104 files, 2,000 lines); 317 tests in 5,400
lines.
**Starts after:** [`tower.md`](tower.md), [`enemy.md`](enemy.md) and [`engine.md`](engine.md). They change what
the frame builders visit and remove the UI's imports of `td`; starting earlier means doing the moves twice.
**Read first:** `td/ui/CLAUDE.md`, `docs/UI.md`, ADRs 0003, 0018, 0025, 0026, 0027, 0029, and the `run-jtd`
skill (`PreviewBoard`, `TowerArtSheets`, the look report).
**Harness:** every phase. Frame allocation is at 489 KB of a 512 KB budget, and paint at 7.0 ms of 10; a
refactor that adds one record per draw goes over. Measure before phase 1 and after each phase, with the `zones`
and `beacons` loadouts too (`zones` is already over in paint: `TODO.md`, and phase 3 below).
**Proof for looks:** no test (ADR 0025). Before a phase that moves painting code, render the art sheets and a
`PreviewBoard` scene; after it, render again and compare the PNGs byte for byte. A refactor changes no pixel.

## What is wrong

### One flat package for three technologies and two threads

| Group | Files | Runs on | Examples |
|---|---|---|---|
| AWT-free: frame building, sheet text, layout math | 54 | game loop (frame builders), any | `BoardRenderer`, `*FrameBuilder`, `DrawHeight`, `*SheetText`, `StatRowText`, `UpgradeTreeLayout`, `TooltipChain` |
| Java2D painting and art | 42 | EDT | `Java2DFrameRenderer`, `*Art`, `TowerFoundations`, `TowerSprites`, `EnemySprites`, `Stamps`, `Glows`, `KeptPatches` |
| Swing | 32 | EDT | `Panel*`, `Hud*`, `Tooltip*`, `GameBoard`, `ConfirmPopup` |

101 of the 128 types are package-private, so nothing stops a frame builder from reaching a painter or a panel
from reaching a builder. The rule "`td.ui.render` is AWT-free" is checked; the rule that frame building is
AWT-free is not, and `TowerEffectFrameBuilder` imports `java.awt.geom.Point2D` (it gets one from
`TowerSprites.muzzle`, a painter's helper, on the game-loop thread).

### Four files hold most of what changes

| File | Lines | Methods | One-sentence test |
|---|---|---|---|
| `TowerFoundations` | 2,115 | 125 | fails: "the art of the Sniper and the Burst and the Mortar and ..." (`sniper` at 628, `thrower` 782, `stormcaller` 902, `hexer` 979, the Mortar 1047-1503, `scorcher` 1504, `soulHead`, `ruby`, `white`, `obelisk` 1933, `beacon` 2067) |
| `Java2DFrameRenderer` | 1,552 | 96 | fails: paints zones and enemies and tower effects and projectiles, owns every colour (`colorFor`, lines 369-533) and every glyph shape (241-360, 1043-1089); 112 collaborating types |
| `TowerEffectFrameBuilder` | 1,107 | 65 | fails: one visit method per tower, each with that tower's helpers; 88 collaborating types |
| `BlastArt` | 1,018 | 54 | check it: one job (blasts) or one per blast |

A new tower edits the first three. Two sessions working on two towers collide in all three.

`PanelDev` (912 lines, 90 methods, 16 mutable fields) is every dev control in one component; `InfoSheetDocument`
(638) has one `default` in a sealed switch and an `orElse(null)` (both in `checkstyle-debts.xml`).

### A board look is still a switch (ADR 0018)

`Palette` is one flat enum of about 160 constants; `Java2DFrameRenderer.colorFor` maps each in one switch.
`TODO.md`, "A board look is a switch in the painter, not a table row", has the decision and the five steps.
Enemy bodies and towers already follow it (`EnemyLooks`, `TowerLooks`).

### Signatures that say the same thing six ways

30 art methods take seven to eleven parameters (`TowerFoundations` 1729 takes 11, `TowerSprites` 315 takes 11,
`BeaconLightArt` 84 takes 10, `PictogramPath` 98 takes 10). The repeats are a missing value: the place and
scale to paint at, the tones, the light.

32 sites cast a coordinate to ask or to place (`TowerEffectFrameBuilder` 19, `TowerSprites` 6,
`EnemyFrameBuilder` 4), the smell the tower review fixed in `td.tower` with `EnemyTarget.position()`.

### The UI reaches for the frame

`ui/CLAUDE.md`: "A panel talks upward through a `Runnable` setter ..., never by reaching for the frame."
`GameBoard` holds a `TowerDefense` (constructor) and `PanelTowerSelector` takes one in `doInit`. `engine.md`
removes the other `td` imports (`DevControls`, `TickSpeed`); these two are this document's.

### Smaller

- 37 `isPresent`/`get` pairs (`EnemyStatText` 5, `EnemyFrameBuilder` 4, `InfoSheetDocument` 3,
  `PanelUpgradeTree` 3, `TooltipLayer` 3).
- 79 null checks. Many are Swing's (`getParent()`, a hit test that found nothing); the ones on the UI's own
  fields are absence that should be `Optional` (`PanelUpgradeTree` 12, `PanelTowerInfo` 9, `PanelDev` 7).
- 21 hash collections: check each that is iterated (`TooltipLayer.paneDepths`, `RoundCracks.startedAt`,
  `Hyphenator.parsed`); iteration order must not reach what is drawn first.
- `td/ui/CLAUDE.md` names `TowerDefense.requestRender`, which does not exist; `TODO.md` names
  `TowerEffectFrameBuilder.streamTongues` (the method is gone; the constants at lines 194-196 remain).

## Target shape

```mermaid
flowchart TB
    hud["td.ui.hud<br/>Swing: panels, controls, tooltips"]
    paint["td.ui.paint<br/>Java2D: the frame renderer, sprites, art, kept pictures"]
    sheet["td.ui.sheet<br/>AWT-free: info sheets and their text"]
    frame["td.ui.frame<br/>AWT-free: BoardRenderer, frame builders, draw order"]
    render["td.ui.render<br/>AWT-free: draw records, roles"]
    hud --> paint
    hud --> sheet
    hud --> frame
    paint --> render
    frame --> render
    sheet --> render
```

- `td.ui.frame` and `td.ui.sheet` import no `java.awt` and no `javax.swing`; `checkstyle-imports.xml` says so.
- `td.ui.paint` imports no `javax.swing` and no domain actor (`td.tower`, `td.enemy`, `td.projectile`,
  `td.zone`): it paints draw records. Today eleven files import both AWT and a domain package; each is either a
  painter that should take a record or a builder that should not touch AWT.
- One file per tower for its art and one for its transient visuals, so a new tower adds files.

## Phases

### Phase 1. Close what is one edit away

1. `InfoSheetDocument`: the sealed switch lists its cases; `hover` becomes an `Optional`. Delete its two lines
   in `checkstyle-debts.xml`.
2. `GameBoard` and `PanelTowerSelector` take what they call (`Runnable`/`Consumer` setters with no-op
   defaults, as `BoardOverlays.onBackToMenu`), not `TowerDefense`. With `engine.md` done, delete
   `<allow pkg="td" exact-match="true"/>` under `ui` in `checkstyle-imports.xml` and the `TODO.md` entry "The
   outside layer is one cycle".
3. The `isPresent`/`get` pairs, file by file, to `map`/`or`/`ifPresent`/`OptionalInt.stream()`.
4. Fix or delete the two stale names.

### Phase 2. `td.ui.frame`: make frame building checkable

1. List what the frame builders import from `td.ui`. Expect: `DrawHeight`, `MomentLength`, `PlacedDraw`,
   `FlockPresence`, `ZoneOutlineTracer`, `Easing`, `LastBuiltMemo`, the looks they choose from
   (`lookFor`, `bodyPaletteFor`), and painter helpers they should not need (`TowerSprites.muzzle`,
   `TowerSprites.crown`).
2. For each painter helper a builder calls: it is geometry of a look (where the muzzle is at a tier). Move the
   geometry into an AWT-free table both sides read (`Vec2`, not `Point2D`), keyed by `TowerLook`.
3. Move the builders and their AWT-free helpers to `td.ui.frame`, making public only what `td.ui` and
   `TowerDefense` call. Add the block to `checkstyle-imports.xml`: no `java.awt`, no `javax.swing`.
4. Replace the 32 coordinate casts with the `Vec2` the towers and enemies already answer.
5. Update ADR 0003's consequence in `ARCHITECTURE.md` §5 (the table of builders names the package).

### Phase 3. Split the painter

`Java2DFrameRenderer` keeps `paint(g2, frame)`, the scene loop and the dispatch over the sealed draw records.
Each family moves to a painter of its own in `td.ui.paint`, constructed once and handed what it shares (the
light, the kept-picture stores):

| Painter | From lines | Paints |
|---|---|---|
| zones | 606-741 | `paintZoneGround`, `paintZoneDetail*`, `paintGravityWell`, `paintZoneMine` |
| cells and paths | 742-847 | grid, highlights, range circles, path markers |
| enemies | 848-1252 | bodies, badges, affix pips, overlays, bars, dots |
| tower effects | 1264-1493 | ground, dead zones, upgrade arrows, streams, beams, tracers |
| projectiles | 1494-1552 | shells, missiles, smoke |
| glyph shapes | 241-360, 1043-1089 | the static shape factories, a table |

`colorFor` stays one place until phase 5 replaces it. `Panel*` previews that reuse paint methods
(`PanelEnemy -> paintEnemies`) call the enemy painter.

While the zone painter is open, close `TODO.md`'s "The zones loadout is over budget in the paint": profile with
`--jfr`, keep what is painted alike every frame (`KeptPatches`, `Stamps`), and state the before and after p99.
This is the one place the phase may change how something is painted, never what.

### Phase 4. One file per tower

1. `TowerFoundations`: the `Row` table, `Kind`, `Life`, `Part`, `Light`, `Foundation`, `Builder` and the shared
   strokes (`flat`, `mix`, `stone`, `ell`, `star`, `ring`, `glow`, `aim`, `aroundColumn`, lines 157-627) stay.
   Each look's builder moves to its own class (`SniperFoundation`, ...), referenced from its row. The table's
   completeness check (`checkedComplete`) keeps failing at class load for a look without a row.
2. `TowerEffectFrameBuilder`: each `visit*Tower` and its private helpers move to a builder per tower that the
   visitor delegates to. The shared pieces (lerp, arcs, the flight of a shot) stay or move to a small shared
   helper.
3. `BlastArt`: apply the one-sentence test. Split only if it fails.
4. The 30 long signatures: introduce the one value they repeat (where, how big, which tones, which light) and
   pass it. `td.ui.render` draw records are exempt from the record rule; painters' private methods are not
   exempt from readability.

Delete each file's `fileLength` line as it falls under the limit. Update "Adding a tower" in `td/tower/CLAUDE.md`
(step 4) in the same commit: it names where a tower's art goes.

### Phase 5. Looks as tables (ADR 0018)

`TODO.md`'s entry is the plan: one role per commit, markers first, then zones, then tower effects and
projectiles. After the last, `Palette` holds only interface tones, `colorFor` is a table lookup, and the
`TODO.md` entry, the `ui/CLAUDE.md` colour rule and `effect/CLAUDE.md` "Adding a kind" step 4 are updated.

### Phase 6. `td.ui.paint`, `td.ui.sheet`, `td.ui.hud`

Now that the big files are split, move the remaining files into their packages, one package per commit, in
the order paint, sheet, hud. Make public only what crosses. Add each block to `checkstyle-imports.xml` as in
"Target shape". The eleven files that import both AWT and a domain actor are the work: for each, either the
painter takes a draw record or a look row, or the domain read moves to a builder.

`PanelDev` splits here along its sections (speed, board, spawn, effects, towers), each a component the panel
lays out; its `fileLength` line goes.

### Phase 7. Rule file

Triage `td/ui/CLAUDE.md` (contract step 5). Expect: the render-pipeline bullets that describe how painting
works become `ARCHITECTURE.md` §5 or Javadoc; the content lines ("The Mortar has no head", "The nest, its birds
and missiles are in the high air") move to `docs/UI.md`; the Swing look rules that `docs/UI.md` already states
are deleted here. What stays are constraints an edit can break: no gameplay logic, no frame building on the
EDT, one frame builder per domain type, exhaustive switches, the two clocks.

## Hand-offs

- `engine.md`: `TowerDefense` passes the setters phase 1.2 introduces.
- `tower.md`, `enemy.md`: if a builder needs a query a narrowed interface no longer has, ask for it there.
- The `run-jtd` skill's Java files (`PreviewBoard`, `TowerArt*`, `td/ui/*`) import `td.ui` types: update their
  imports with each move and run one preview to prove they still compile.

## Done

All of `td.ui`'s lines gone from `checkstyle-debts.xml`; four sub-packages with their blocks in the import
map; `Palette` only interface tones; the art sheets and one `PreviewBoard` scene byte-identical to before; the
harness within budget in all three loadouts, numbers in the last commit; one live `run-jtd` pass at the end
for the Swing wiring (the panels' setters, the dev panel's sections).
