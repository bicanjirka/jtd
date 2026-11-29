## Package 32 (ui, Phase 7): the UI rule file is triaged

All three commits are in. The last plain `mvn verify` (after removing `target/test-classes`) exited 0 with nothing printed at ERROR or FAIL, and it ran on exactly the tree that was then committed.

### 1. Branch and log
Branch `worktree-agent-a02d328387359334d`, base d4dac5a9. `git log --oneline d4dac5a9..HEAD`:
```
45b495fe Triage the UI rule file into constraints per package
313307c8 Move how the UI's looks work out of its rule file
5d2822da Check the UI's Swing and drawing rules in Checkstyle
```

### 2. Rule files
**Decision:** the one file is split. `td/ui/CLAUDE.md` keeps what holds across the whole UI. Constraints that belong to one package go into a short rule file in that package, so an agent sees them when it edits there. `sheet`, `paint`, `render`, `control` and `board` got no file: nothing of their own was left after the triage.

| File | Before | After |
|---|---|---|
| `td/ui/CLAUDE.md` | 199 | 41 (about 30 lines of content, the rest headings and blanks) |
| `td/ui/enemy/CLAUDE.md` | – | 11 |
| `td/ui/tower/CLAUDE.md` | – | 14 |
| `td/ui/hud/CLAUDE.md` | – | 10 |
| `td/ui/upgrade/CLAUDE.md` | – | 4 |

The root file is still above `td/stat`'s 25 lines.

What happened to each line:

| Original line(s) | Outcome |
|---|---|
| L3 "No gameplay logic" | kept, in `ui` |
| L3-4 "engine reaches the UI only via GameHost" | deleted: root `CLAUDE.md` says it |
| Packages paragraph (L8-11) | deleted: the table in ARCHITECTURE §5 and the import map hold it. "`td.ui` holds no class" became a Checkstyle rule |
| Builder and painter meet only in records (L13) | kept and corrected (see surprise 1) |
| A new tower's look (L14) | became the "tower's look" list in `ui/tower` |
| Public is only what crosses a package (L15) | kept |
| Swing is `control`'s and `hud`'s (L16-17) | deleted: the import map holds it. Kept a new line: a frame or sheet-text class is named to match its package's AWT-free file pattern |
| `tower` reads three enemy classes; `enemy` reads nothing of a tower (L18-19) | deleted: the import map holds it, and `HexRunePainter` Javadoc already says it |
| Render pipeline paragraph (L23-27) | "don't build frames on the EDT" kept in `ui`. `LoopDriver`/`paintBoard`/`AsciiBoardRenderer` moved to ARCHITECTURE §5 |
| One builder per domain type (L29-31) | kept. "Builders return null" deleted: root says it |
| Height then depth (L32-35) | "added at its foot" kept, merged into the sealed-record line. The `DrawHeight.of` case is enforced by the compiler. The rest is in `DrawHeight` / `RenderFrame` Javadoc |
| Zones (L36-40) | became `ZoneFrameBuilder` Javadoc. "A zone is a patch" kept in `ui/tower` |
| Colours by role (L41-49) | kept in short form in `ui`. The table names went to ARCHITECTURE §5. The text-tone sentence became `RoleColors` Javadoc. "No image assets" deleted: UI.md §8 rule 9 and ARCHITECTURE say it |
| `EnemyOverlayDraw` / `TowerEffectDraw` (L50-57) | the sealed-record rule kept in `ui` (the member inventory dropped). Bars and `EnemyEffects` kept in `ui/enemy`. The particles' pure function and the burn reveal were already in `EnemyEffects` Javadoc and a code comment, `cloakProgress` in `EnemyBodyDraw` Javadoc. The emission and burst clocks folded into "Two clocks" |
| Timed-visual idiom (L58-64) | the constraints (progress not state, `MomentLength`, a windowed query) kept in `ui`. The mechanism moved to ARCHITECTURE §5 |
| `Panel*` previews reuse painters (L65-66) | kept, in `ui/hud` |
| Exhaustive switches (L67-69) | deleted: the `sealedSwitchDefault`/`enumSwitchDefault` rules and the `instanceof` ban already check it |
| Rank badges (L70-71) | moved to UI.md §8 "Fixed looks" |
| `dotFor` (L72-73) | became the "effect kind's look" line in `ui/enemy` |
| Lit from the top left, flat ground (L74-77) | the look facts moved to UI.md "Fixed looks". "`SceneLight` is part of every kept picture's key" kept in `ui`. The mine `paintStanding` sentence deleted: it restated private code |
| Look report (L78-79) | deleted: UI.md §8's last paragraph says it |
| `EnemySprites` (L80-84) | kept, in `ui/enemy` (the mechanism is already in `EnemySprites` Javadoc) |
| `TowerSprites` (L85-88) | "`TowerSprites` alone" kept in `ui/tower`. The rest is in `TowerSprites` / `DrawHeight` Javadoc |
| Foundation never turns (L89) | already in `TowerFoundations` Javadoc; also added to UI.md "Fixed looks" |
| `TowerPose` channel (L90-93) | kept, in `ui/tower` |
| `Row.aiming` / `Row.posed` (L94) | deleted: the Javadoc of the `Builder` the rows take already says it |
| Kept pictures, harness gate (L95-98) | kept, in `ui` |
| What of a tower is painted live (L99-101) | kept in `ui/tower`. `TowerEffectDraw` got a class Javadoc. "Share of `scale`" kept in `ui` |
| Idle life vs moment clocks (L103-104) | merged into "Two clocks" |
| Nest in the high air; Mortar has no head (L105-106) | moved to UI.md "Fixed looks" |
| `TowerIcons` is the toolbar icon and the Info glyph (L107) | became `TowerIcons` Javadoc |
| Art sheets: render again and explain (L108-109) | kept, in `ui` |
| Lobbed arc and spells (L110-114) | became `ProjectileFrameBuilder` and `BurstEffectFrameBuilder` Javadoc. "The one arc" kept in `ui/tower` |
| Two clocks (L118-123) | kept, rewritten as tick clock vs wall clock. "Dead enemies are not interpolated" deleted: `EnemyFrameBuilder` Javadoc says it |
| One look on every OS, icons, controls, fonts, strokes, arcs, chips (L127-143) | moved to a new "Controls" paragraph in UI.md §4. "Every control is a `Hud*`" became a Checkstyle rule. Painting without `super` is already in `HudControls` Javadoc |
| Level's voice (L144-145) | deleted: UI.md §5 and `GameScreen.showVoiceOf` Javadoc say it |
| `@ThreadConfined`, EDT render pulse (L146-147) | deleted: root Threading says it |
| Built once (L148-150), `Runnable` setter (L151-152) | kept, in `ui/hud` |
| `GameBoard.paint` skips `super` (L153-154) | deleted: `GameBoard` Javadoc says it |
| Zoom, `boardPixelAt` (L155-157) | kept in `ui/hud` |
| Overlay cell and `repaintBoard` (L158-161) | already in `GameScreen` / `BoardOverlays` Javadoc. The alpha-on-opaque trap kept in `ui/hud` |
| Tooltips (L162-164) | "Never `setToolTipText`" became a Checkstyle rule. The rest is `TooltipLayer` Javadoc |
| Speed radio, `StatusIcon`, baseline (L165-167) | deleted: `PanelHeader`, `TooltipLayer.watchBelow` and `StatusFlash` Javadoc say it |
| Upgrades panel (L168-174) | "nothing special to one tower" and "fits the minimum height" kept in `ui/upgrade`. "Places every node once" and slot sharing are enforced: `UpgradeTreeLayout` throws. "A tier's own node first in the bottom row" became `UpgradeTreePlans` Javadoc. "Only once its tower is retuned" deleted as history. Node state and hover are in `UpgradeNodeState` / `UpgradeHover` Javadoc |
| `ConfirmPopup` (L175) | became a Checkstyle rule (`JOptionPane` / `JDialog`) |
| Key chip shows the binding (L176-178) | deleted: `GameKey` Javadoc says it. The dev-chip-while-Alt fact went to UI.md Controls |
| Info-pane content (L179-186) | became `InfoSheet` Javadoc, which wrongly said "an enemy's" sheet. `RenderFrame` Javadoc and ARCHITECTURE cover the live sheet |
| Hover never changes the pane (L187-189) | deleted: `PanelTowerInfo` Javadoc says it |
| Stat rows (L190-192) | deleted: `StatRowText` / `StatLooks` Javadoc and `StatUniformityTest` hold it |
| Term icons (L193-195) | deleted: `TermIconPainter`, `IconFace` (monogram) and the exhaustive switch in `TermLooks` hold it |
| Verify and test policy (L196-199) | deleted as root's ladder and ADR 0025. "Drawing never takes from the game's random" became a Checkstyle rule: no test of it existed |
| New line | the `isPresent()`/`get()` exception for frame builders and per-frame sheet texts, in `ui` |

### 3. Checkstyle files and TODO.md
`checkstyle.xml` (5d2822da) gets five rules. Each passes on the code as it is, and each fired on a scratch probe class that I then deleted:
- `RegexpOnFilename`: no `.java` file directly in `td/ui`.
- `\.setToolTipText\s*\(` is banned.
- `\bJ(OptionPane|Dialog)\b` is banned.
- `new J(Button|ToggleButton|TextField|CheckBox|RadioButton|ComboBox)\b` is banned.
- `\bRandomSource\b|\.random\(\)` is banned in `td/ui` main code only, through a new `SuppressionSingleFilter` with id `uiOnly`.

No change to `checkstyle-imports.xml`, `checkstyle-debts.xml` or `TODO.md`.

### 4. Tests touched
None.

### 5. Hand-offs
- **Root `CLAUDE.md`, false about the UI:**
  - The Packages line says "`ui` (+ `render`)"; it is now nine packages: `render`, `paint`, `enemy`, `tower`, `control`, `sheet`, `upgrade`, `board`, `hud`.
  - "An `Optional` is read through `map`… never `isPresent()` then `get()`" needs the frame-code exception. The exception is now stated in `td/ui/CLAUDE.md`.
- **`td/tower/CLAUDE.md` "Adding a tower":** `ui/tower/CLAUDE.md` lists the steps you gave me plus two real ones: the `TowerFoundations` row that names the `*Foundation`, and a `td.ui.tower.TowerIcons` row (keyed by `TowerLook`, checked complete when the class loads). The other delegate's list should include them.
- **`GameScreen` constructor:** it calls `UIManager.setLookAndFeel(getSystemLookAndFeelClassName())`, while the rule said "nothing inherits the platform look-and-feel". Controls paint themselves, so the kept wording says only that. Either drop the call, which may change pixels on some OS, or keep it knowingly.
- **A `Hud.font`-only Checkstyle rule** is blocked: `TermIconPainter.java:114` builds `new Font(...)` for a monogram. Once it uses `Hud.font`, a `new Font\(` ban outside `Hud` can be added.

### 6. Surprises
1. "Neither calls the other" was broadly false, not only in `ZoneFrameBuilder.placeStanding`. Builders read the painting side's geometry and constants in several places:
   - `MortarEffectFrameBuilder` reads `MortarFoundation.mortarMouth` and `TowerMomentArt.*`.
   - `ScorcherEffectFrameBuilder` reads `FlameArt.*`.
   - `EnemyFrameBuilder` reads `EnemyEffects.ice*`.
   - `AerieEffectFrameBuilder` reads `MissileArt.lookOf` and `TowerLifeArt.birdCount`.
   - `TowerSpriteFrameBuilder` reads `MortarFoundation.*` and `SniperFoundation.*`.

   No painter calls a builder. The kept line now says "a builder may read the painting side's geometry and counts, never paint; a painter never calls a builder."
2. `ControlFace` Javadoc called a button "square", but every control gets the `Hud.ARC` corner; I fixed that Javadoc.
3. ARCHITECTURE §5 still said the role tables were "planned" for everything but enemies and towers; fixed.
4. The old rule file claimed a frame-builder test guards the game's random. No such test exists, and no UI file references the random; it is now a Checkstyle rule.
5. I did not mark Phase 7 done in `docs/quality/ui.md`; that is left to you.

### 7. Last verify
Plain `mvn verify` after `rm -rf target/test-classes`: exit 0, on the tree committed in 313307c8 and 45b495fe. Spotless was applied before it ran.