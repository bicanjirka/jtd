Phase 5 (looks as tables) is finished in six commits. `Palette` now holds only interface tones, and every board look is a row in a role table. The last `mvn verify` passed and the tree is clean.

**1. Branch and log.** Branch `worktree-agent-abd9e2504f2a2611e`, worktree ``. `git log --oneline 93a8a034..HEAD`:
```
a69278e1 Close the board looks as tables follow-up
4c3ab55c Draw what towers send and do from a table of effect looks
365bf321 Delete the flame stream draw nothing builds
fb112799 Draw zones and fields from a table of zone looks
2a87a455 Draw the marks on and round enemies from a table of marker looks
b4da326b Call the shell trail and the nuke flash where they are drawn
```

**2. Roles and Palette.**
- `b4da326b` is the BlastArt hand-on. `BlastArt.trail` and `whiteOut` are gone; `ProjectilePainter` calls `ShellTrailArt.trail` and `Java2DFrameRenderer` calls `NukeBlastArt.whiteOut`.
- **Markers: done** in `2a87a455`. 45 constants left Palette.
- **Zones: done** in `fb112799`. 13 constants left. A zone row holds its colour, fill opacity, payload ground, disc detail, whether it stands, and its ground pieces. `ZoneLook` keeps the old Palette order, because `ZoneFrameBuilder` paints patches in enum order.
- **Tower effects and projectiles: done**, as one role (`EffectLook`) over two commits:
  - `365bf321` deletes the dead `StreamDraw`, which nothing built, and four dead tones: `TOWER_STREAM_OUTER`, `TOWER_SOULFIRE_OUTER`, `TOWER_SOULFIRE_MIDDLE`, `TOWER_SNIPER_TRACER`.
  - `4c3ab55c` moves 31 constants into `EffectLook`.
- Palette went from 158 constants to 65 (all text, icon or HUD tones).
- At the end, `RoleColors.colorFor(ColorRole)` is a switch over the sealed `ColorRole`:
  - `Palette` goes to `toneColor`, the one switch left (it holds only interface tones; the tower body tones read `TowerLooks`).
  - `MarkerLook` goes to `MarkerLooks.color`.
  - `ZoneLook` goes to `ZoneLooks.color`.
  - `EffectLook` goes to `EffectLooks.color`.
- `colorFor` moved from `Java2DFrameRenderer` into the new `RoleColors`, because `Java2DFrameRenderer` had gone over the fan-out limit of 30.

**3. Debts and TODO.**
- **Deleted:** the `enumSwitchDefault` line for GroundArt in `checkstyle-debts.xml`.
- **Not deleted:** the lines for EnemyFrameBuilder and AsciiBoardRenderer. I deleted each one and ran checkstyle, and both still fail:
  - EnemyFrameBuilder's `default` is in `runeFor(EffectKind)`.
  - AsciiBoardRenderer's `default` is in `enemyChar(EnemyLook)`.
  - Neither switch is over Palette, so no role table removes it.
- **TODO.md:** the ADR 0018 entry is deleted, together with its section "Design follow-ups", which held nothing else.

**4. What was created and changed.**
- New role enums in `td.ui.render`:

  | File | Constants | Lines |
  |---|---|---|
  | `ColorRole` (sealed interface; permits Palette, MarkerLook, ZoneLook, EffectLook) | — | 8 |
  | `MarkerLook` | 45 | 62 |
  | `ZoneLook` | 13 | 22 |
  | `EffectLook` | 31 | 56 |

- New tables in `td.ui`, each checked complete when it loads and throwing an `IllegalStateException` that names any role without a row:

  | File | Lines | Note |
  |---|---|---|
  | `MarkerLooks` | 82 | |
  | `ZoneLooks` | 142 | rows of colour and shapes, with `PayloadGround`, `DiscDetail`, `GroundPieces` |
  | `EffectLooks` | 70 | |
  | `RoleColors` | 96 | the colour lookup, not a table |

- Draw records whose field changed type (none gained a field):
  - To `MarkerLook`: EnemyRingDraw, EffectPulseDraw, CritSparkDraw, TowerStatusDraw, LightArc, and LitEnemyDraw's fringe list.
  - To `ZoneLook`: ZonePatchDraw, ZoneDetailDraw, ZoneGroundPieceDraw.
  - To `EffectLook`: BeamDraw, SplashDraw, TracerDraw, CannonballDraw, SmokeDraw.
  - To `ColorRole`: RingDraw, since an Obelisk's breath is its field's zone look.
- Text records widened to `ColorRole`: `IconFace.tone`, `SheetLine`, `TermLook.tone`, `StatLook`.
- Deleted: `StreamDraw` with `paintStream`, `ZonePainter.zoneFillAlpha`, `GroundArt.draws`, `ZoneFrameBuilder.stands` (it moved to `ZoneLooks.stands`).
- Renamed: `EnemyFrameBuilder.markerLookFor`, `ZoneFrameBuilder.fieldLookFor`, `ProjectileFrameBuilder.lookFor`, `MissileArt.lookOf`, `RankBadgeArt.color`.

**5. Tests.** None added and none deleted. Six were changed by renames only, with no expected value changed: `EnemyFrameBuilderTest`, `TowerEffectFrameBuilderTest`, `TermLooksTest`, `ZoneFrameBuilderTest`, `TermIconPainterTest` and `render/InfoSheetTest`. Each switched a `Palette` constant or accessor for its new role. The tables need no tests: a missing row fails when the class loads, which every render test triggers, and ADR 0025 says looks decide nothing.

**6. Files changed outside `td.ui`:**
- `checkstyle-debts.xml`: one line deleted.
- `TODO.md`.
- `docs/ARCHITECTURE.md`.
- `docs/UI.md`: line 7, and the red hue row in section 6.
- `docs/adr/0018-board-looks-are-role-tables.md`: status set to "Accepted, implemented".
- `src/main/java/td/effect/CLAUDE.md`: step 4 of "Adding a kind".
- `src/main/java/td/tower/CLAUDE.md`: now names `RoleColors.colorFor`.
- `.claude/skills/run-jtd/td/ui/LookChecks.java` and `TowerArtGame.java`.
- `src/main/java/td/ui/CLAUDE.md`: the colour rule and the exhaustive-switch list.
- `docs/quality/PACKAGE-27-HANDOVER.md` was created and then deleted in the last commit.

Hand-off: `docs/quality/ui.md` (around line 49, and in Phase 5) still points at the deleted TODO entry "A board look is a switch in the painter". That is the orchestrator's plan document, so I did not edit it.

**7. Surprises.**
- **I deviated from TODO step 4** (the reason is in the bodies of `2a87a455` and `a69278e1`). A colour that text also uses is not kept as a second Palette tone. Instead, text takes any `ColorRole`, so a mark's or a shell's tone in text is its board look. That way a new effect kind touches 4 places instead of 7 (DESIGN.md §1). TermLooksTest, PictogramCatalogueTest and TermWordingTest still pass.
- **The red hue row in docs/UI.md** was right to lose "marked", since the Mark kind was deleted in `67021fbe`. But it was missing reds the code draws, which I checked by OKLCH hue. I added "bleeding, backlash, the Ruby missile, the Sniper's aim". `STATUS_MARKER_CHARGED` stays, because TermLooks uses it.
- **Dead and stale code:** StreamDraw was never built, and Palette carried an orphan doc comment ("white flash … nuke") with no constant; I removed it.
- **Two new rows:** the Flare shell now has its own `EffectLook.FLARE`, which reads `ZoneLooks.color(FLARE)`. The Heavy shell's band, `EffectLook.HEAVY`, replaces `TERM_HEAVY_SHELL`.
- **The beacons allocation figure is not deterministic between builds.** I re-measured each commit once: the base gave 429 KB (it gave 425 KB at the start), then b4da 431, markers 425, zones 425, the StreamDraw deletion 428, and effects 426. The StreamDraw commit only deletes code nothing runs, yet the figure moved by 3 KB. So the +3 KB beacons figure below is within that spread, not a real rise.

**8. Checks.**
- After every commit:
  - My LookDump (every old Palette name's ARGB, plus marker, zone, effect and projectile images): identical. It is 160 lines after the four dead names were dropped.
  - GameDump (15,256 hashed frames of seeded games for every tower): identical.
  - `art.sh` against the baseline art and scene: same=9, bad=0.
- The skill tools (`run-jtd` and `tower-retune`) compile with javac exit 0, and the last `mvn verify` passed.
- Harness p99, base → after, two runs each:

  | Loadout | Tick (ms) | Frame build (ms) | Alloc (KB) | Paint (ms) |
  |---|---|---|---|---|
  | default | 0.667/0.678 → 0.657/0.702 | 0.528/0.514 → 0.521/0.540 | 481/482 → 483/483 | 7.253/7.229 → 7.067/7.472 |
  | zones | 0.268/0.283 → 0.275/0.269 | 0.508/0.516 → 0.525/0.534 | 350/350 → 349/350 | 10.581/10.533 → 10.743/10.831 |
  | beacons | 0.887/0.885 → 0.921/0.922 | 0.435/0.422 → 0.459/0.461 | 425/425 → 428/428 | 6.820/6.580 → 6.902/6.875 |

  Every figure is within a tenth of the base. The zones paint is over its 10 ms budget both before and after; TODO.md already has an entry for it. These numbers are in the body of `a69278e1`.