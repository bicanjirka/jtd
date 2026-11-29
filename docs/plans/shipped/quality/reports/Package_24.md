## WP24 report: docs/quality/ui.md, phases 1 and 2

Both phases are committed. Three steps were skipped or done differently from the document, each for a reason given below.

**Last verify:** a plain `mvn -q verify` on the final tree (after `rm -rf target/test-classes`) exited 0.

### 1. Branch and commits
Branch `worktree-agent-a88dd9972a4857e37`, base fa9088eb. `git log --oneline fa9088eb..HEAD`:
```
efd39282 Delete package 24's handover notes
e83bea5b Keep plain Optional branches in what the frame build runs
736596c9 Hold the sheet texts and the layout math to the AWT-free file rule
779c7f4e Name a kind's own look kindLookOf, apart from a tower's bodyLookOf
8aa3d2ec Pay TowerEffectFrameBuilder's AWT import debt
bcb60ed3 Place a tower's shots, spells and nest by TowerAnchors, not by the painter
21d61688 Read the window's key events in KeyEventRouter, over the game's keys in td.key
8befee33 Name where the stream's tongues are drawn and drop the constants left from them
d376acde Read Optionals through map, ifPresent and stream in the UI
30876415 Hand the board and the shop setters instead of the window
3d954492 List the sealed sheet lines and hold the hover as an Optional in InfoSheetDocument
```

### 2. Steps
**Phase 1**
- **1.1 done (3d954492).** The sealed switch in `twoColumnRunAt` now lists every `SheetLine` case, with no `default`. `hover` is an `Optional<HoverRun>`.
- **1.2 done (30876415).**
  - `GameBoard(GameWorld)` with `onPaint(Consumer<Graphics2D>)`.
  - `PanelTowerSelector.doInit(GameWorld)` with `onStartPlacing(BiConsumer<TowerFactory.Type, Float>)` and `onShowSheet(Consumer<InfoSheet>)`. All three setters have no-op defaults.
  - `TowerDefense.startPlacing` is gone; `paintBoard` and `showInfoSheet` are now private.
  - `GameBoard` got `@ThreadConfined(EDT)`, which Checkstyle requires for its new mutable field.
- **1.3 done for the EDT code, partly for frame code (d376acde, then e83bea5b).**
  - Rewritten to `map`/`or`/`ifPresent`/`stream`: InfoSheetDocument, TooltipLayer, PanelUpgradeTree, ChoiceButton, FieldCompleter, GroundPainter, Hud, JustifiedLineBreaker, PanelHeader, PanelWaveInfo, SheetPane, SuggestionList, UpgradeHover, UpgradeSheetText, UpgradeTreeLayout, StatusIcon, TermIconPainter, EnemySprites, and `Java2DFrameRenderer` (`paintEnemyGlyph` and the shell painting).
  - **Left as plain `isPresent`/`get` branches, on purpose:**
    - EnemyFrameBuilder, TowerEffectFrameBuilder and TowerSpriteFrameBuilder, where a capturing lambda would be built for every draw.
    - EnemyStatText, TowerSheetText, StatRowText and PathMarkerFrameBuilder. The live tower and enemy sheets are built with every frame. My stream rewrites there raised the beacons loadout from 426 to 436 KB, so e83bea5b reverted them.
- **1.4 done (8befee33).**
  - `TODO.md` now names `td.ui.FlameArt.tongue`; `streamTongues` is gone.
  - The five unused `STREAM_*` constants are deleted.
  - The `requestRender` line in ui/CLAUDE.md was already fixed. Every other `Class.member` it names exists.
- **1.5 (keys) done (21d61688), but the `fanOut` line stays.**
  - New leaf package `td.key` (`Key`, `Shortcut`, `Phase`, `Modifiers`), moved out of `KeyInterpreter`.
  - `td.ui.KeyEventRouter` takes the AWT side: the frame key listener, the focus-manager dispatcher, `DEV_PANEL_KEY`, `phaseOf`, `modifiersOf`, and the offer to the dev panel.
  - `GameKey.key()` is the exhaustive mapping that used to be `TowerDefense.keyOf`.
  - `TowerDefense` only wires the router. It went from 48 types to 39 (limit 30), so the line could not be deleted.

**Phase 2**
- **2.1 (the list).** The painter helpers `TowerEffectFrameBuilder` called:
  - `TowerSprites.muzzle` (×4) and `TowerSprites.crown`, both expected, plus `TowerSprites.nestCentre`.
  - `TowerFoundations.of(...).top()` (×3, Sniper).
  - `TowerFoundations.LIFT`.
  - `TowerFoundations.mortarMouth` and `mortarPump` (return `double[]`), and the `STRIDE_*` constants.
  - Constants from `TowerMomentArt`, `FlameArt`, `TowerLifeArt.birdCount` and `MissileArt.paletteOf`.
  - Separately, `TowerSpriteFrameBuilder` reads `TowerFoundations` constants and `strideShot`/`stridePump`, and `BoardRenderer` reads `GroundArt.pieces`/`pieceAt`.
- **2.2 done (bcb60ed3).**
  - New record `TowerAnchors(top, nest, muzzle, muzzleHeight)`, AWT-free, looked up by look, tier and pose.
  - It answers `muzzleAt`/`crownAt`/`nestAt` as a `Vec2`, built from float-cast values so every pixel stays the same. `LIFT` and `CROWN_DROP` moved into it.
  - `Foundation` now holds one `TowerAnchors` instead of four doubles. `TowerSprites.muzzle`, `crown` and `nestCentre` are deleted.
  - The builder no longer calls the painter, and the Sniper reads `TowerAnchors.of(...)`. The laser's capturing lambda and its `Point2D` are gone too.
  - Caveat: `TowerAnchors.of` still goes through `TowerFoundations.of`, because a muzzle is measured from the head's shape bounds. The numbers become AWT-free at their source only when phase 4 separates each look's numbers from its shapes.
  - Mortar's `mortarMouth`/`mortarPump` were left alone on purpose, since the delegate moving the Mortar is working there.
- **2.3 done (8aa3d2ec).**
- **Trap rename done (779c7f4e).** The kind overloads of `bodyLookOf` are now `kindLookOf`. `poseOf` has no `Tower` overload, so it carries no recursion risk and I left it.
- **2.4 skipped.** The draw records are float by design, which is why the casts exist. `TowerPosition` answers ints, and `EnemyPosition.position()` allocates a new `Vec2` on every call. Replacing the casts would either cost frame allocation or move each cast one line over.
- **2.5 done (736596c9),** with a narrower list than the document's:
  - The rule now covers `TowerAnchors`, `*SheetText`, `*StatText`, `StatRowText`, `UpgradeTreeLayout` and `SlotRowLayout`. I confirmed it by adding temporary AWT imports, which Checkstyle rejected.
  - **The document is wrong about `*Layout`:** `BoardFitLayout` is a Swing `LayoutManager`, and `IconRowLayout` returns a `java.awt.Point`.

### 3. Debts
- **Deleted from checkstyle-debts.xml:**
  - `sealedSwitchDefault` and `orElseNull` for `InfoSheetDocument`.
  - `ImportControl` for `TowerEffectFrameBuilder`.
- **Deleted from checkstyle-imports.xml:** `<allow class="td.TowerDefense"/>` under `ui`.
- **Added to checkstyle-imports.xml:** a `key` leaf block (`<disallow pkg="td"/>`), and the wider AWT-free file regex.
- **TODO.md:** the entry "The outside layer is one cycle" is deleted, and the Dragon's Breath entry's name is fixed.
- **Lines I could not delete:**
  - `fanOut` for `TowerDefense`: 39 types of 30.
  - `fanOut` for `TowerEffectFrameBuilder`: 89. Phase 4 splits it per tower.
  - `fileLength` for `TowerEffectFrameBuilder` and `InfoSheetDocument`, and `fanOut` for `InfoSheetDocument`: not part of phases 1 and 2.

### 4. Classes
**Created:**

| Class | Job | Lines |
|---|---|---|
| `td.ui.KeyEventRouter` | reads the window's AWT key events as the game's keys and hands them on | 104 |
| `td.ui.TowerAnchors` | where a look has its top, nest and muzzle, in cells, answered in board pixels | 43 |
| `td.key.Key` | the game's own keys | 14 |
| `td.key.Modifiers` | the modifiers held down | 5 |
| `td.key.Phase` | which key event arrived | 8 |
| `td.key.Shortcut` | a key seen before any component | 9 |

- **Deleted:** no classes. Methods deleted: `TowerSprites.muzzle`/`crown`/`nestCentre`, and the key methods in `TowerDefense`.
- **Signatures:** `GameBoard` and `PanelTowerSelector.doInit` no longer take `TowerDefense`. `TowerEffectFrameBuilder.flock` and `Cone` take a `Vec2`. I narrowed nothing to the new tower interfaces, because I edited no frame-builder signature that takes `Tower`.

### 5. Tests
- No tests were added or deleted, and no expected value changed.
- `KeyInterpreterTest`: imports only, now from `td.key`.
- `TowerFoundationsTest`: call expressions only (`built.anchors().muzzle()` and so on).

### 6. Hand-offs and outside edits
**Files outside td.ui:**
- `td/TowerDefense.java`: wiring.
- `td/KeyInterpreter.java`: the nested types removed; imports from `td.key`.
- `td/key/*`: new.
- `checkstyle-imports.xml`, `checkstyle-debts.xml`, `TODO.md`.
- `CLAUDE.md`: `key` added to the package list.
- `docs/DESIGN.md` §2: a `key` row, and `key` in the leaves of the diagram.
- `td/ui/CLAUDE.md`: names `TowerAnchors.crownAt`.
- `.claude/skills/run-jtd/td/ui/TowerArtGame.java`: reads `.anchors()`.

**Hand-offs:**
- **Selection rule (`TowerSelection` vs `DevControls.selectedTower` → `CellHighlight`):** not done. It means editing `td.dev` and `td.cell`, which is outside my scope.
- **`td.enemy.EnemySelection.resolve`'s per-frame lambda:** it lives in `td.enemy`, so I left it.
- **`DefinedEnemyMob` forwarders:**
  - The laser now gets the `DefinedEnemyMob` through a non-capturing `accept(defined -> defined)` to read `getPrevX`/`getPrevY`.
  - `caught()` and `Body.of` still go through `accept` for `getPrevX`/`getPrevY`, `getFacingRadians` and `archetype`.
  - They could read the part the mob hands out if one answered the interpolated position.
- **Mortar:** `mortarMouth`/`mortarPump` (`double[]`) and `poseOf(MortarTower)` are still for after the Mortar move.

### 7. Surprises
- **Optional style vs the budget:** the "read Optionals through `map`/`ifPresent`" rule fights the frame budget in the sheet texts, because they are built every frame. Plain branches stay there; the reason is in e83bea5b's body.
- **Default-loadout allocation drift:** the default loadout reads 487 against a base of 483–484 (+3 to +4 KB, so at or just over the 3 KB line).
  - Measured at 30876415 (after step 1.2) it already reads 487.
  - Steps 1.1 and 1.2 change no class on the harness's frame path, which uses `BoardRenderer` and `FramePaintTimer`.
  - With phase 2's frame files reverted it reads 488.
  - I read this as measurement drift, not a cost of the code, but I have no further fix for it.
- **Fixed in place: `TowerDefense` listener order.** The window's key listener is now added at the end of the constructor, together with the dispatcher, instead of right after the screen is built. It is the frame's only key listener.
- **Fixed in place: `UpgradeHover`.** I avoided a `<T>` type witness by giving the `map` result a typed local first.

### 8. Numbers
- **Frame alloc p99, before → after:**

| Loadout | Before | After |
|---|---|---|
| default | 483 KB | 487 KB |
| beacons | 426 KB | 424 KB |
| zones | 350 KB | 350 KB |

- **Pictures:** every PNG was byte-identical to the baseline (8 art sheets plus `scene.png`):
  - after phase 1;
  - after 2.2 (bcb60ed3);
  - after the `kindLookOf` rename (779c7f4e).
  - 2.3 and 2.5 change no code.
- **Tools:** art.sh compiled every run-jtd tool with no javac output. The `.class` files it leaves are ignored by git, and `git status` is clean.
- **Verify:**
  - The last plain `mvn -q verify` on efd39282 exited 0.
  - Earlier commits hit load timeouts in `RandomPlayInvariantTest[1]`, `BenchBuildsTest` and `BuiltInLevelCatalogEngineTest`.
  - With the JUnit timeouts disabled, the whole run then hit the 60 s fork limit. So for d376acde, bcb60ed3, 779c7f4e and e83bea5b I ran the suite without the slow tests, then ran those tests apart with timeouts disabled. Both runs passed, and each commit body says so.