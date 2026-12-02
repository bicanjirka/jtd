# Implementation plan: the tower and effects visual revamps

Plan for `docs/features/shipped/FEATURE-tower-visual-revamp.md` (below **T**) and
`docs/features/shipped/FEATURE-effects-visual-revamp.md` (below **E**). A reference such as `T§3` or `E R31` points at a
section or a regression row of the request; looks are not restated here. The lab in
`.claude/skills/run-jtd/td/ui/enemy/` (+ `td/ui/tower/TowerArtGame.java`) is the reference for every shape, colour and
proportion. It is not production code: port what it draws, never how it draws it (section 5.5 lists why).

Written at `f0010211`. Orchestration: up to five implementors at once, each in its own worktree; the orchestrator
merges linearly and measures.

## Contents

1. Architecture decisions (D1 to D16)
2. Shared seams: exact names and signatures
3. Work packages
4. Schedule
5. Performance strategy
6. Verification at the end
7. Brief template for an implementor
8. Open questions for the owner

---

## 1. Architecture decisions

### The shape after the revamp

```mermaid
flowchart BT
    render["td.ui.render<br/>draw records, PaintFamily"]
    paint["td.ui.paint<br/>role tables, Stamps, Glows, GroundMarks, Wind"]
    being["td.ui.being (new)<br/>Being, BeingSketch, BeingPainter,<br/>BeingPictures, BeingStamps"]
    enemy["td.ui.enemy<br/>beings by look, signs, rims, casts"]
    tower["td.ui.tower<br/>works by look, life, shots, zones"]
    board["td.ui.board<br/>BoardRenderer, Java2DFrameRenderer, PaintClock, BoardLightClock"]
    hud["td.ui.hud"]
    paint --> render
    being --> paint
    enemy --> being
    tower --> being
    tower -.->|three named classes, as today| enemy
    board --> enemy
    board --> tower
    hud --> board
```

```mermaid
flowchart LR
    subgraph loop[game-loop thread]
        tick["doTick<br/>stamps facts: placed, tier rose,<br/>node bought, departed, cast, shoved"]
        build["buildFrame<br/>facts + MomentLength -> progress<br/>TowerLife, SignBelt, BoardLightClock"]
    end
    subgraph edt[EDT]
        sell["sell / buy (input)"]
        paintf["Java2DFrameRenderer.paint<br/>BeingPictures, Stamps, first-sight allowance"]
    end
    frame[("RenderFrame<br/>one volatile")]
    departed[("TowerRoster.departed<br/>one AtomicReference, CAS")]
    tick --> build -->|publishes| frame -->|reads| paintf
    sell -->|appends, unstamped| departed
    tick -->|stamps the tick, forgets old| departed
    departed -->|reads| build
```

Nothing in the tick touches Swing and nothing new crosses threads except `TowerRoster.departed`. Every other fact is
written and read on the game-loop thread.

### D1. The beings' painter moves to a new package, `td.ui.being`

- **Context.** `BeingPainter` and its masses are package-private in `td.ui.enemy`; `td.ui.tower` may import only
  three named enemy classes (`checkstyle-imports.xml`). Towers and effects must be painted by the same painter (T§1.1).
- **Decision.** New package `td.ui.being`, between `paint` and `enemy`. It hides one decision: *how a set of masses
  is painted and kept*. Moved there and made public: `Being`, `BeingPart`, `BeingPoint`, `BeingSketch`,
  `BeingPainter`, `Face`, `BodyExtent`. Moved and kept package-private: `BeingOutlines`. New there: `BeingPictures`
  (D7), `Coat`, `BeingStamps` (D9). Staying in `td.ui.enemy`: `BeingDesign`, `BeingPose`, `BeingSprites` (now only the
  pose-to-art mapping and gait), `BeingSkeleton`, `EnemySprites`, every `*Beings` family. Type names keep `Being*`.
- **Import map block** (inside `<subpackage name="ui">`, after `paint`):

```xml
<!-- How a set of painted masses is drawn and kept: the one hand of enemies, towers and effects. No actor, no Swing. -->
<subpackage name="being">
    <disallow pkg="javax.swing"/>
    <allow pkg="td.ui.being"/>
    <allow pkg="td.ui.paint"/>
    <allow pkg="td.ui.render"/>
    <allow pkg="td.board"/>
    <allow pkg="td.util"/>
    <disallow pkg="td"/>
</subpackage>
```

  `enemy` and `tower` each gain `<allow pkg="td.ui.being"/>`; the comment above the `ui` block lists the order
  `render, paint, being, enemy, tower, …`. `sheet`, `upgrade`, `board` gain it only if a file there needs it (none
  should: they reach beings through `EnemySprites` and `TowerSprites`).
- **Rejected.** *Into `td.ui.paint`*: no new block, but 30 files there would see the painter's internals, and "role
  colours and kept pictures" and "how a mass is painted" change for different reasons. *Widening `tower` to
  `td.ui.enemy`*: a tower would see how an enemy looks. *Renaming `Being` to `Figure`/`Work`*: nine family files and
  10 000 lines of lab change for a name; the request itself calls it "the beings' painter".
- **Consequences.** `docs/DESIGN.md` §2 and `docs/ARCHITECTURE.md` §5 gain the row; ADR 0033. The lab stays in
  package `td.ui.enemy` and gains `import td.ui.being.*;` so the `run-jtd` `javac` line still compiles (the lab is the
  reference until WP-41).

### D2. A tower is a painted work, kept in layers

- **Context.** The lab bakes aim, recoil, wake, seconds and rise into one `Being` per frame (0.7 to 3.0 ms a picture,
  T§4.1). T§4 allows only: a kept picture placed differently, one of a few kept poses, a kept stamp moved.
- **Decision.** A tower is a `Work`, built by a pure `WorkDesign` from a `WorkPose` (what its *pictures* depend on,
  nothing continuous), and painted by `TowerSprites` from `BeingPictures` in fixed layers:

| Layer | Kept per | Moves by |
|---|---|---|
| Shadow | tier, light (`Stamps`, as today) | scale while settling |
| Body (footing + work) | `WorkPose` | squash (rise, placed, pump), sink (sold) |
| Head (what aims) | `WorkPose`, heading step | slide back and swell (recoil: T R6), sag (drained) |
| Front (what stands south of the head) | `WorkPose` | with the body |
| Lamp | colour, radius step (a `Stamps` picture at device size, never a scaled `Glows`) | alpha only, 8 steps |
| Life stamps (mote, moth, floating stone, arc, wisp, ribbon pose, pane light) | look, step | position on the wall clock |

  A cue that toggles often (next round, focus stack, lens colour, charged) is a **life stamp or a lamp colour on an
  anchor**, never a new head picture set. A cue bought once (a pick, a longer barrel, the magazine) is part of the
  `WorkPose`. The lab's continuous parameters map as section 2.3 lists.
- **Rejected.** *One picture per lab pose*: recoil and wake steps times 64 headings times cues does not fit 16 M
  pixels at 2x. *Painting heads live*: 1 ms each.
- **Consequences.** `TowerFoundations`, `TowerLightArt` and every `*Foundation` go; a legacy bridge keeps unported
  looks painting during the tower waves (D3). ADR 0034 amends ADR 0003. `td/ui/tower/CLAUDE.md` is rewritten in WP-10.

### D3. Tower looks are ported family by family behind a bridge

- **Decision.** `TowerWorks.designOf(TowerLook)` returns `Optional<WorkDesign>`. WP-10 lands the table with one line
  per family file (`SniperWorks.designs()`, `BurstWorks.designs()`, …, as `EnemyBeings` lists its families); each
  family file starts as an empty map. `TowerSprites` paints a look with a design the new way and any other through
  the old `TowerFoundations` path, clamped to Tier III. WP-41 deletes the bridge once every map is full; a look drawn
  by none or by two throws at start-up from then on.
- **Rejected.** *One big-bang tower WP*: 1 900 lab lines and seven domain packages do not fit one agent's context.
- **Consequences.** Between WP-10 and the last tower WP the board mixes hands. No release is cut in between.

### D4. Tower life is derived in the frame build from stamped facts

- **Context.** T§3 states; "Sleep needs a fact the frame build does not have"; the tick must not time visuals (ADR
  0027).
- **Decision.** One new component on `TowerSpriteDraw`: `TowerLife life` (section 2.2), shared by every tower.
  `TowerSpriteFrameBuilder` fills it from facts the domain stamps with a tick (table in section 2.4) and
  `MomentLength` steps. The state diagram of T§3 is not a stored state: `Rising` is `riseProgress < 1` or
  `buildProgress < 1`, `Asleep/Awake` is `life.wake`, `Gathering/Acting` is `pose.reload`/`pose.recoil`, `Drained` is
  `life.drained > 0`. Wake: the wave wakes the board (T "Decisions"), each tower `MomentLength.LONG` after a delay of
  `seedOf(tower) % 8 × MomentLength.FLICKER / 2`, so the board wakes as a ripple, not a snap.
- **Clocks.** Wake, sleep, gather, act, settle, rise, glint, departure: tick clock. Lamp breath, scan, motes, moths,
  floating stones, wind: wall clock (`lifeSeconds`).
- **Rejected.** *A `TowerState` enum in the domain*: gameplay does not branch on it. *New `TowerCue`s for wake and
  drained*: cues are held or not; life has progress.
- **Consequences.** `td/ui/tower/CLAUDE.md`'s "never a field on `TowerSpriteDraw`" becomes "never a field for one
  tower: what every tower shows is `TowerLife`".

### D5. The domain reports facts with ticks; nothing visual is timed there

- **Decision.** Every new event follows the existing idiom (`MobMoments`, `TierRise`, `ticksSincePlaced`): the owner
  stamps the tick on its own turn, answers `OptionalInt ticksSince…(gameTime, window)` or a small record with
  `atTick`, and keeps it for `MomentMemory.TICKS`. Windows passed in come from `MomentLength` in `td.ui`. The full
  list is section 2.4; anything a tower package owns alone is added by that tower's WP.
- **A fact that decides a look by a threshold reports the measure, not the verdict**: `lastShieldHitShare()` and the
  UI's 0.25 (E R66), `disruptionStrength()` and the UI's glow width (E R14).
- **Rejected.** *Listeners from the tick to the UI*: the frame is built on the same thread right after the tick.

### D6. Tier IV is an empty tier in the tree; the save format stays 17

- **Context.** Tier is an index into `UpgradeTree.tiers()`, derived from XP, never stored (`TowerTally.xp`). A tier
  that gives nothing has no node (`UpgradeTier.gives()`, ADR 0028 rejected empty tier nodes).
- **Decision.**
  - `UpgradeTier.STANDARD` and the six explicit lists (`Aerie`, `Beacon`, `Burst`, `Mortar`, `Scorcher`,
    `SniperUpgrades`) gain `gated(500)`. New query `UpgradeTree.lastGivingTier()`: the highest tier that `gives()` or
    holds a node.
  - **Save format stays `17`.** ADR 0023 raises it when a node moves, goes or is re-gated; none does. An old save's
    tower with 500 XP comes back the same tower, wearing Tier IV.
  - **Opening an empty tier changes no shot.** `TowerGrowth.earn` and `ShotArming` react to `tiersEarned` changing;
    for a tier with `!gives()` they must neither re-arm nor recalculate. The tier's rise (`TierRise`) is still
    stamped.
  - **Breakthrough** (`BeaconTower:333`) fires only for a tier that `gives()`.
  - **Balance pipeline:** `BenchBuilds` raises builds to `lastGivingTier()`, so no `@4` rows are benched (they would
    equal `@3`). `TowerRounds` replaces `TIERS = 3` by the count of gated tiers that give; the 500 gate is carried
    through `withGates` unchanged and never proposed. `WavePage`'s "opens" column and `BookPage`'s gates list show
    500: true, kept.
  - **UI:** every `UpgradeTreePlans` row gains a fifth empty `tier(row())`; `TowerFoundations.TIERS` stays 4 for the
    bridge (clamp), `WorkFooting` draws 0 to 4; `MortarEffectFrameBuilder:99,144` clamps as the others do.
- **Rejected.** *Raising the format*: costs every player their saves for no difference. *A placeholder Tier IV
  node*: ADR 0028. *Benching `@4`*: doubles the full-build rows for equal numbers.
- **Consequences.** ADR 0035. `docs/GAMEPLAY.md` lines 16, 30, 75-104, `docs/BALANCE.md` line 374, `tower/CLAUDE.md`
  if it states the count.

### D7. One kept-picture mechanism for beings, two budgets

- **Decision.** `BeingPictures` (in `td.ui.being`) is today's `BeingSprites` cache made an instance: pictures keyed
  by `(art, size, facing, coat, light)`, least-recently-used eviction one picture at a time, outlines kept as
  polygons. `td.ui.enemy` holds one with **16 M pixels**, `td.ui.tower` one with **16 M pixels** (today 12 M each;
  the tower cache today drops everything at once when full, which is a hitch by design). Pictures are cropped to their
  painted bounds.
- **Coats** (`sealed interface Coat`): `Skin.SOLID`, `Skin.GHOST`, `Halo(rgb, reachSteps)` (today's), and new
  `Rimmed(rgb)` (the solid picture with a boon's crisp rim baked on the outline's inner edge, E§3), `Heat(step, soul)`
  (darkening and the heat rim of a burning body, E R18), `Lit(bearingStep)` (a rim toward a light, for the Nuke, E§6).
  A coat is painted **once into the picture**; the clip and the wide stroke the lab uses per frame happen there only.
- **First sight** (T§4.6). One paint may spend **2 ms** painting missing pictures (`BeingPictures.beginPaint()` resets
  the allowance; measured with `System.nanoTime`). Past it a miss is answered by: the nearest kept facing of the same
  art, size, coat and light; else for a coat other than `Skin`, nothing this frame; else it is painted anyway. After
  the scene is painted, if the paint took under 8 ms, up to 2 ms more go to a queue of wanted pictures: the other
  headings of every head on the board (nearest first), and the next tier of a tower within 80% of its gate
  (`TowerLife.nextTierNear`).
- **Other caches.** `Stamps`: 4096 pictures, least-recently-used eviction instead of clearing (the zones profile
  spends 15% of its paint in `Stamps.draw`, section 5.2). `Glows`: 256, unchanged. `KeptPatches`: per-frame, as
  today.
- **Rejected.** *A background warmer thread*: a second writer to the caches and a new thread rule, for what an
  allowance on the EDT does. Kept as fallback F0 (section 5.6). *One shared budget*: a wave of new enemies would
  evict heads.
- **Consequences.** Worst case 128 MB of pictures at 4 bytes a pixel; `README.md`'s run line states `-Xmx` only if
  the default heap (a quarter of RAM) is under 1 GB on the owner's machine (it is not).

### D8. Signs: the belt is decided in the frame build, its detail by the painter

- **Decision.**
  - `td.ui.enemy.SignBelt` (AWT-free, pure): from an enemy's active kinds, stacks and caps, the focused kinds and
    whether it is selected, the ordered belt (order of E§3: focused first, then Toll, Exposed, Vulnerable, Priority,
    Sundered, Cracked, Unraveled, Singed, Scorched, Sickened, Withered, Dead Zone, Revealed), each with its strength
    step 1 to 4 (quarter steps of `stacks / maxStacks`, 4 only at the cap), `forward`, `dimmed`, and the pile count
    past three. A selected enemy is uncapped.
  - **Focus** is the selected tower's own terms: `tower.applies()` (`SheetSource`) mapped to effect kinds. No UI
    table of "which tower owns which status".
  - `EnemyBeltDraw` (replaces `EnemyDotsDraw`) carries the belt; `EnemySignFrameBuilder` builds it and the pop
    (`ticksSinceEffectGained` within `MomentLength.QUICK`) and the fade (last quarter of `timeLeftShare`).
  - **Beads or symbols** is the painter's: `BeltDetail.at(deviceZoom, uncapped)` is `SYMBOLS` when `uncapped` or
    zoom ≥ 1.5, else `BEADS` with focused signs still as symbols. The frame does not know the zoom.
  - Symbols are `Stamps` pictures keyed `(MarkerLook, strength, dimmed)`; the stack fill is painted into the stamp.
  - Where each status goes is one exhaustive switch, `SignPlace.of(EffectKind)` (`BODY, RISING, HOLD, BELT, RIM,
    OVER_HEAD, AURA, NONE`), which replaces `dotFor`. A new `EffectKind` fails to compile there.
- **Rejected.** *Beads decided in the frame build*: the game-loop thread would need the view's zoom. *A dot fallback*:
  E§3 "no status is left as a shared dot or as nothing".
- **Consequences.** `td/ui/enemy/CLAUDE.md`'s last rule is rewritten in WP-21.

### D9. One vocabulary for effects: `BeingStamps` and `GroundMarks`

- **Decision.** The lab's `EffectConcepts` becomes two production units:
  - `td.ui.being.BeingStamps`: what **stands** (puff, tongue, fire, flash, bead, chip, sliver, shard), each a small
    `Being` kept through `Stamps` per `(motif, colour step, size step, light)`; alpha is the composite's, never part
    of the key. Colours come from a ramp of at most 8 steps per motif (`EffectLooks`), so a cooling puff walks 8
    pictures, not hundreds.
  - `td.ui.paint.GroundMarks`: what **lies** (ring, field, scorch, glow). A ring that marks a reach is a kept picture
    per `(colour, radius in quarter-cells, strength step)`; a growing ring walks at most 16 radius steps.
  "Painted puff" (T§3, E "Interconnections") is `BeingStamps.puff` and nothing else.
- **Rejected.** *Each family its own puff*: T and E must match by construction.

### D10. Zones: stepped discs, kept still layers, capped pieces (E R69 to R71)

- **Decision.**
  - `ZoneFrameBuilder.discOf` shrinks an ending disc in **4 steps** over the last quarter (`ENDING_STEPS = 4`).
  - The soft band along a patch's edge is stroked **without a clip**: each edge arc at radius `r − w/2`, width `w`,
    butt caps, so the band stays inside its own disc and therefore inside the union (today: `g2.clip(ground)` and a
    10 px stroke, the dearest call in `paintZoneGround`).
  - Patches are kept **per cluster of touching discs**, not per kind (`ZonePatchDraw` per cluster, built by
    `ZoneOutlineTracer`), so a change redraws one cluster. Payload grounds go through the same `KeptPatches` path
    with their still layer (field, edge, rime, sheen, lying pieces); `GroundArt.paint` stops painting live.
  - What stands is `ZoneStandingDraw` (replaces `ZoneDetailDraw` and `ZoneGroundPieceDraw`): a `BeingStamps` motif at
    a place. `ZonePieces.on(cluster, scale)` (AWT-free, pure) places them: a cap of `clamp(area / (0.9 cell²), 2, 7)`
    per disc, a piece dropped when an earlier disc of the cluster covers its place.
- **Rejected.** *A scratch layer per kind blitted with alpha*: a board-sized translucent blit per kind costs more than
  the fill it replaces. *Per-disc kept fields*: overlaps would darken (E§2 "one patch with one edge").

### D11. The Nuke's light is rate-limited on the wall clock by the board renderer

- **Context.** E§6: at most one board-wide brightening a second, rising and falling over several frames whatever the
  speed. `MomentMemory.TICKS` is 60 ticks, 0.18 s at super-fast, so tick moments cannot back a 0.6 s wall-clock fade.
- **Decision.** `td.ui.board.BoardLightClock`, owned by `BoardRenderer` (game-loop thread, as `TowerSheetCache` is),
  holds one immutable `Brightening(double startedSeconds, float x, float y)`. Each frame the Mortar's effect builder
  hands it the Nuke blasts first seen this frame; `next(blasts, nowSeconds)` starts a brightening only if the last
  began ≥ 1.0 s ago, else the blast shares the running one. `strength(nowSeconds)`: `Easing.out` up over 0.12 s,
  `Easing.inOut` down to 0 at 0.6 s; peak far-board brightening 0.25. `RenderFrame.boardFlash` becomes
  `Optional<BoardLightDraw>` (section 2.2). Silhouettes, `Lit` rims and thrown shadows only for bodies within 4.5 cells
  of the blast, at most 24.
- **Deviation from ADR 0027**, which rejected the frame builder remembering moments: this is one value in the
  long-lived renderer, for a rule defined on the wall clock that no tick stamp can carry. ADR 0036 records it.
- **Test** (harm: a photosensitivity limit, not a look): on plain values, section 3 WP-27.
- **Rejected.** *Limiting in the Mortar*: gameplay code timing a visual. *In the painter*: the EDT skips frames.

### D12. Paint is timed by family in the harness

- **Decision.** `td.ui.render.PaintFamily { GROUND_AND_FIELDS, ON_ZONES, TOWERS, ENEMIES, SHOTS_IMPACTS_FIRE,
  SIGNALS }` with `static PaintFamily of(BoardDraw)`, one exhaustive switch beside `DrawHeight.of`. The mapping is
  section 5.1. `Java2DFrameRenderer` takes a `PaintClock` (`PaintClock.none()` in the game); the harness paints each
  sampled frame a third time at 2x with a counting clock and reports each family's p99 against its share. The gated
  1x and 2x paints stay untimed inside. ADR 0037.

### D13. Cast releases say what was given; every caster gathers by an overlay

- **Decision.** `AbilityCast` gains `Optional<EffectKind> gives` (from the action, as `CastFamily.of(action)` is). The
  release's colour is the given effect's `MarkerLook` colour, else its family's (E R67); self or allies is
  `radius > 0`. `CastLook` stays the seven ring shapes (E R5, R6).
  The wind-up of a caster without a pose is **an overlay** (`CastGatherDraw`: a gathering under a cell wide in the
  cast's colour, E§4), not 27 new being poses: no new picture sets. Beings that have a pose keep it and gain the
  overlay too.
  A cast on death is drawn at the corpse (its `MobMoments` outlive it for the fade). A caster that is replaced hands
  its `AbilityCast` to its replacement (`MobMoments.inherit`).
- **Rejected.** *A `CastLook` per ability (50 rows)*: content in a UI table; the given effect already has a colour.

### D14. Symbols ignore the camera and the level's light

- **Decision.** Bars, cast thread, rank badge, pips, belt symbols, Silenced's bubble, plus signs, the upgrade arrow
  and the refund coin are painted by `td.ui.paint.Symbols` (the port of `SymbolConcepts`): flat, one fixed light, own
  gradient, `Stamps` keyed without `SceneLight`. The ice hexagon and the shield's egg are screen-space too (E R56,
  R61). Reach rings are true circles; the selection ring and release flourishes stay tilted (E "Decisions").

### D15. Jam and blind share one sign: the disruption glow

- **Decision.** `TowerStatusDraw` and `MarkerLook.LIT`/corner markers go (E R14). A jammed tower gets
  `TowerGlowDraw(sprite, strength)`: a `Halo` coat of the tower's body picture in `MarkerLooks` DISRUPTION
  (235, 90, 200), reach `0.2 + 0.18·strength` cells, masked to 1.3 footings, kept per `(WorkPose, reach step)`. Its
  lamp gutters through `TowerLife.drained`. A tower in a Blinding field: the same with `blinded`. Lit shows on the
  lamp (`TowerLife.lit`).

### D16. Wind is one pure function

- **Decision.** `td.ui.paint.Wind.at(float x, float y, double seconds)` returns the lean −1..1: a gust band crossing
  the board west to east every 7 s, 3 cells wide. Builders call it with `animationSeconds` (never the per-tower
  `lifeSeconds`) and put the result in their record (`TowerLife.wind`, `FlameDraw.Stream.wind`, `FlockDraw.wind`,
  puffs' drift). Painters quantize it to 5 steps where it picks a kept pose (the ribbon).

---

## 2. Shared seams: exact names and signatures

Landed by WP-01 to WP-04 so that later WPs edit only files of their own. A later WP that needs a seam changed says so
in its hand-back; it does not edit the seam.

### 2.1 `td.ui.being`

```java
public final class BeingPictures {
    public BeingPictures(long pixelBudget);
    /** The one id of {@code being}, shared by equal beings. Any thread. */
    public int art(Being being);
    /** EDT. Resets the first-sight allowance. */
    public void beginPaint();
    /** EDT. Places the kept picture; paints it first when the allowance has room. */
    public void paint(Graphics2D g2, int art, Placement at, Coat coat, SceneLight light, float alpha);
    /** The art's outline as a kept polygon in board pixels round its ground centre. */
    public Shape outline(int art, int scaleSteps, int facing, int facings);
    /** EDT, after the scene: spends what is left of the frame on wanted pictures. */
    public void warm(long nanosLeft);
    public void want(int art, Placement at, Coat coat, SceneLight light);
}
/** Where and how a kept picture is placed. {@code scaleX/scaleY} squash it round its ground centre. */
public record Placement(float x, float y, float scale, int facing, int facings, long seed,
                        float scaleX, float scaleY, float slideX, float slideY) {
    public static Placement at(float x, float y, float scale, int facing, int facings, long seed);
    public Placement squashed(float wide, float high);
    public Placement slid(float dx, float dy);
}
public sealed interface Coat permits Skin, Halo, Rimmed, Heat, Lit { float reach(); }
public enum Skin implements Coat { SOLID, GHOST }
public record Halo(int rgb, int reachSteps) implements Coat { }
public record Rimmed(int rgb) implements Coat { }
public record Heat(int step, boolean soul) implements Coat { }      // step 0..3: orange, yellow, white, blue
public record Lit(int bearingStep) implements Coat { }               // 8 bearings

public final class BeingStamps {
    public enum Motif { PUFF, TONGUE, FIRE, FLASH, BEAD, CHIP, SLIVER, SHARD }
    /** {@code sizeCells} is snapped to eighths of a cell, {@code tone} is a row of EffectLooks' ramps. */
    public static void paint(Graphics2D g2, Motif motif, EffectLook tone, int toneStep, float x, float y,
                             float sizeCells, int scale, SceneLight light, float alpha);
}
```

`BeingSketch` gains the lab `Works` masses towers need, ported in WP-10: `stoneLimb`, `flow`, `glass`, `shard`
(1 to 3 facets by size: T§4.2), `block`, `drum`, `turned(double radians, Consumer<BeingSketch>)`, `upright`,
`grow`, `squashed`.

### 2.2 `td.ui.render`

```java
/** What every tower shows of its life. Progress values rest at 1 when nothing runs. */
public record TowerLife(float wake, float drained, boolean blinded, boolean lit, float answer,
                        float glint, GlintPart glintPart, float change, TowerLook changedFrom,
                        boolean nextTierNear, float wind) {
    public static TowerLife awake();                     // wake 1, the rest at rest
    public enum GlintPart { FOOTING, BODY, HEAD, LAMP }
}
// TowerSpriteDraw: + TowerLife life (last component); still(...) passes TowerLife.awake().
// TowerPose: + int tally, withTally(int).
public record TowerDepartDraw(TowerLook look, int tier, float x, float y, float progress) implements TowerEffectDraw { }
public record TowerGlowDraw(TowerSpriteDraw sprite, float strength, boolean blinded) implements TowerEffectDraw { }
public record NestDraw(TowerLook look, int tier, float centerX, float centerY, List<NestEgg> places,
                       boolean releaseReady, float hatching) implements TowerEffectDraw { }
public record NestEgg(LoadedMissile kind, State state, float progress) { enum State { HELD, EMPTY, SENDING } }
public record BoardLightDraw(float x, float y, float strength) { }   // replaces BoardFlashDraw

public record EnemyBeltDraw(float x, float y, float alpha, List<BeltSign> signs, int piled, boolean uncapped)
        implements EnemyOverlayDraw { }                               // replaces EnemyDotsDraw
public record BeltSign(MarkerLook look, int strength, boolean forward, boolean dimmed, float pop, float fade) { }
public record EnemyRimDraw(EnemyBodyDraw body, MarkerLook boon, float alpha) implements EnemyOverlayDraw { }
public record EnemyHoldDraw(MarkerLook look, EnemyBodyDraw body, float level, float seed, float seconds, float alpha)
        implements EnemyOverlayDraw { }                               // tar pool, ball and chain, tendrils
public record EnemyHeatDraw(EnemyBodyDraw body, float heat, float fromX, float fromY, boolean soul, boolean licks)
        implements EnemyOverlayDraw { }                               // replaces FlameDraw.Caught
public record CastGatherDraw(MarkerLook color, float centerX, float centerY, float scale, float progress)
        implements EnemyOverlayDraw { }
public record AuraBreathDraw(MarkerLook color, float centerX, float centerY, float radius, float progress)
        implements EnemyOverlayDraw { }
// CastReleaseDraw: + MarkerLook color, boolean onAllies.
public record ZoneStandingDraw(ZoneLook look, BeingStamps.Motif motif, float x, float y, float sizeCells, int variant,
                               float fade, float phase) implements BoardDraw { }
// ZoneStandingDraw's Motif is mirrored as td.ui.render.StandingMotif (render may not import being).
```

`TowerCue`, appended in this order (final list, from the lab's `Pick`; Barrage, Carpet Bombing and High Perch show
nothing, T "Decisions"): `SHOCKWAVE, THUNDERSTRIKE, HEX_DOOM, HEX_BLIGHT, HEX_BACKLASH, QUICK_LOAD, HEATSTROKE,
MELTDOWN, THERMAL_SHOCK, BLUE_FLAME, PRISM, MAGAZINE, EXECUTIONER, EXECUTABLE, FLINT_STONES, SHARP_STONES,
HARD_STONES, ARC_PRIMED, NUKE_LOADED, WIDE_NOZZLE, HATCHING, SEARCHLIGHT, LAST_LIGHT, RINGLEADER, DEEP_TOLL`.
`TowerLook` gains `BLOODSTONE` after `WHITE` (both worn by no tower yet; `TowerLooks`, `TowerIcons` rows with it).
`MarkerLook` gains `HASTENED, RESOLVE` (today under the boon dot) and loses `LIT` and `MISS` when WP-28 lands.
`DrawHeight.of`: `TowerDepartDraw`, `TowerGlowDraw`, `NestDraw` (moves from `HIGH_AIR`), `ZoneStandingDraw`,
`EnemyHoldDraw`, `EnemyHeatDraw`, `EnemyRimDraw`, `CastGatherDraw` → `STANDING`; `AuraBreathDraw` → `GROUND`;
`EnemyBeltDraw` → `SIGNAL`.

### 2.3 `td.ui.tower`: works

```java
/** What a tower's kept pictures depend on: nothing continuous. */
record WorkPose(TowerLook look, int tier, Stance stance, Set<TowerCue> cues, int step,
                List<LoadedShell> stock, List<TowerLook> panes) {
    static WorkPose of(TowerSpriteDraw tower);            // drops what stamps and placement show
    enum Stance { ASLEEP, AWAKE }
}
record Work(Being body, Optional<Being> head, Optional<Being> front, List<Lamp> lamps, WorkAnchors anchors,
            int headFacings, double footprint) { }
record Lamp(double x, double y, double z, double radius, Color color, boolean onHead, Flame flame) {
    enum Flame { GLOW, PILOT, RUNE }                      // the Scorcher's pilot is a flame, the Obelisk's a rune
}
/** In cells round the tower's ground centre, the head's along +X. */
record WorkAnchors(double top, double muzzle, double muzzleHeight, double recoilSlide, double pivotHeight) { }
@FunctionalInterface interface WorkDesign { Work built(WorkPose pose); }
final class TowerWorks { static Optional<WorkDesign> designOf(TowerLook look); static Work of(WorkPose pose); }
final class WorkFooting { static double lay(BeingSketch sketch, int tier, Color tower, Color inlay); }
```

How the lab's `Pose` maps (the port rule for every tower WP):

| Lab `Pose` | Production |
|---|---|
| `tier` 0..4 | `WorkPose.tier`; `great()`, `thick()` 1.26, `trim()` as the lab |
| `aim` | head picture at heading step; `headFacings` 64 (Sniper, Scorcher), 32 (Mortar, Beacon's lit side) |
| `recoil` | `Placement.slid` back along the heading by `recoil × anchors.recoilSlide`, swell `1 + 0.08·recoil`; the flash is a `BeingStamps.FLASH` on the muzzle while `pose.flash()` |
| `wake` | `Stance` pictures cross-faded while `0 < life.wake < 1`; lamp level |
| `seconds` | lamp alpha `0.02 + 0.38·wake + 0.06·wake·sin(2.1·s) + (tier IV ? 0.15 : 0)` in 8 steps; life stamps |
| `risen` | `Placement.squashed`: drop to (1.12, 0.72), rise to (0.96, 1.08), settle (1, 1), eased over `MomentLength.BEAT`; dust is `BeingStamps.PUFF` ×5 on a ring |
| `picks` | `WorkPose.cues` (bought) or a stamp/lamp colour (toggling: `SILVER_ROUND`, `HOLLOW_POINT`, `FOURTH_SHOT`, `EXECUTABLE`, `CHARGED`, `ARC_PRIMED`, `KEEN_FOCUS`, `HEADHUNTER`, `RELEASE_READY`, `STREAMING`, `NUKE_LOADED`, `VOLLEY`) |
| `reload` | discrete `WorkPose.step` where a pose changes (Burst arm 3 steps, Sniper magazine 3, Hexer claws 2, jaw 2) |
| idle halo | lamp `Stamps` picture, radius ≤ 0.3 cell (`IDLE_HALO`); an act's beat may reach 0.6 |

### 2.4 Domain facts (D5)

| Fact | Where | Signature | WP |
|---|---|---|---|
| Wave ended | `td.wave.WaveClock` | component `int endTick`; `end(int gameTime)`; `WaveAnnouncer.ticksSinceWaveEnded(int)` | 04 |
| Node bought | `td.tower.TowerAppearance`, stamped in `TowerGrowth.beginTurn` from the owned-node count (not on restore) | `Optional<NodeBought> nodeBought()`; `record NodeBought(UpgradeNode node, Kind kind, int atTick)`, `Kind { TIER, PICK, NODE, MECHANIC }` | 04 |
| Tower sold | `td.tower.TowerRoster` | `List<Departure> departed()`; `record Departure(Tower tower, OptionalInt atTick)`; one `AtomicReference`, CAS from `sell` (EDT) and from the towers phase, which stamps and forgets | 04 |
| Jam strength | `TowerAppearance` | `float disruptionStrength()` 0..1; `boolean isBlinded()` | 04 |
| Lit by which Beacon | derived in `TowerSpriteFrameBuilder` once a frame from every `BeaconTower.litTowers()` and `stirredAt()` | no domain change | 16 |
| Status about to end | `td.enemy.MobAppearance` | `float timeLeftShare(EffectKind)` | 04 |
| Stack gained | `td.enemy.MobMoments` | `OptionalInt ticksSinceStackGained(EffectKind, int gameTime)` | 04 |
| Shoved by a Gust | `MobMoments.Moment` | `SHOVED` | 04 |
| Shield hit size | `MobAppearance` | `float lastShieldHitShare()` | 04 |
| What a cast gave | `td.enemy.AbilityCast` | `+ Optional<EffectKind> gives`; `MobMoments.inherit(AbilityCast)` | 04 |
| Sniper executions, magazine | `SniperTower` | `int executions()`, `boolean targetIsExecutable()`, `boolean ownsFourthShot()`, `int fourthShotCount()` | 10 |
| Burst stone kind, sparks, souls, arc primed | `BurstTower` | `StoneKind stoneKind()`, `int sparksHeld()`, `int soulsHeld()`, `boolean arcPrimed()`, `OptionalInt ticksSinceCast(int, int)` | 11 |
| Mortar Nuke loaded, Quick Load | `MortarTower` | `boolean nukeLoaded()`, `boolean quickLoads()` | 12 |
| Scorcher picks | `ScorcherTower` | `BurningPick burningPick()`, `boolean wideNozzle()`, `boolean blueFlame()` | 13 |
| Aerie nest | `AerieTower` | `int nestPlaces()`, `OptionalInt ticksSinceLaunch(int, int)`, `boolean hatching()`, `int freezesTowardRelease()`, `int releaseNeeds()` | 14 |
| Obelisk cues (TODO entry) | `ObeliskTower` | `boolean holdsPastPlainToll()`, `List<ShadowHit> recentShadowHits()` | 15 |
| Beacon picks | `BeaconTower` | `SpotlightPick spotlightPick()`, `Optional<Tower> apprentice()` (public), `boolean givesSanctuary()`, `OptionalInt ticksSincePulse(int, int)` | 16 |

---

## 3. Work packages

Effort is the suggested reasoning effort for the Opus implementor. Every WP ends with `mvn verify` green. "Tests"
lists what the repo's test policy asks for; **no WP adds a test of a look**. "Visual check" names the render the
implementor makes and attaches. The lab sheet is rendered with the README commands of the art folders.

Common rules for conflicts: a WP edits only the files it is given plus new files of its own; the shared enums,
sealed `permits` lists, `DrawHeight.of`, `PaintFamily.of`, `Java2DFrameRenderer.paintDraw`, `EnemyPainter`,
`TowerEffectPainter`, `TowerWorks`, role tables' *shape* and `checkstyle-imports.xml` are **seam files**: only WP-00
to WP-05 and WP-41 edit them. A role-table *row value* (a colour) belongs to the WP that owns the look.

### Foundations

#### WP-00 Paint by family in the harness — medium
- **Goal.** D12, plus two harness loadouts the gates need.
- **Files.** New `td.ui.render.PaintFamily`; `td.ui.board.PaintClock` (interface `enter(PaintFamily)`, `leave()`,
  `none()`), `Java2DFrameRenderer` (constructor takes a clock; ground, zones, path marks and cells timed as blocks);
  `td.ui.hud.FramePaintTimer` (a second constructor with a counting clock, `long[] lastFamilyNanos()`);
  `td.PerformanceHarness` (third paint pass at 2x, a report line per family with its share, `--gate-shares` exits
  non-zero on a family over its share; default report only; loadout `only=<TYPE>` fills the board with one tower
  type and buys every node; loadout `nukes`: Mortars with Barrage, Nuke and Fusion); `ProfileRecording` unchanged.
- **Depends on.** Nothing. **Conflicts.** `Java2DFrameRenderer` with WP-02: merge WP-00 first.
- **Tests.** None (a dev tool; ADR 0025).
- **Perf.** The 1x and 2x gate figures must not move (same frames, clock is `none()` there).
- **Docs.** Root `CLAUDE.md` command line (`only=`, `nukes`, `--gate-shares`), `docs/ARCHITECTURE.md` §8, ADR 0037.

#### WP-01 The shared painter: `td.ui.being` and `BeingPictures` — high
- **Goal.** D1, D7 without any change of a pixel.
- **Files.** Move as D1 lists (IDE move refactoring when open); `BeingPictures`, `Placement`, `Coat` and its five
  records (`Rimmed`, `Heat`, `Lit` painted by stub methods that paint the solid picture: their looks come in WP-20,
  WP-23, WP-27); `BeingSprites` reduced to pose-to-art and gait over one `BeingPictures(16_000_000L)`;
  `EnemySprites`; `checkstyle-imports.xml`; lab files gain the import. `Stamps`: least-recently-used eviction.
- **Depends on.** Nothing. **Conflicts.** Every file of `td.ui.enemy` that imports a moved type: nobody else is in
  that package in wave 0.
- **Tests.** `BeingPictures`' eviction and first-sight fallback on plain values (a thread and memory matter, not a
  look): `aMissPastTheAllowanceIsAnsweredByTheNearestKeptFacing`, `theLeastRecentlyShownPictureIsDroppedFirst`,
  `aPictureJustDrawnIsNeverDropped`.
- **Visual check.** `EnemyRosterSheets <dir> all` before and after: byte-identical PNGs. `javac` line of `run-jtd`
  compiles.
- **Perf.** Default loadout, A/B under the lock (section 5.4): every figure within noise; max paint (first sight)
  must fall.
- **Docs.** `docs/DESIGN.md` §2 row, `docs/ARCHITECTURE.md` §5 table, ADR 0033, `td/ui/enemy/CLAUDE.md`,
  `td/ui/CLAUDE.md` ("Painting": names `BeingPictures`).

#### WP-05 Tier IV in the rules — medium
- **Goal.** D6: T§2 "Tier IV in the rules".
- **Files.** `UpgradeTier`, `UpgradeTree` (`lastGivingTier`), the six `*Upgrades`, `TowerGrowth`, `ShotArming`,
  `BeaconTower:333`, `BenchBuilds`, `TowerRounds`, `UpgradeTreePlans` (fifth row each), `MortarEffectFrameBuilder`
  (clamp), tests in section 7 of the inventory (`UpgradeTreeCatalogueTest`, `BenchBuildsTest`, `TowerRoundsTest`).
- **Depends on.** Nothing. **Conflicts.** None with wave 0; `*Upgrades` are not touched again.
- **Tests.**
  - `aTierThatGivesNothingHasNoNodeOfItsOwn`, `xpPastTheLastGateOpensTheLastTier` (`UpgradeTreeTest`, fixture tree).
  - `openingATierThatGivesNothingChangesNoShot` (`ComposedTowerTest`: the same fixture tower with and without an empty
    top tier fires on the same ticks while its XP crosses the gate) and `…RaisesItsTierRise`.
  - `aSaveOfATowerPastTheLastGateLoadsWithThatTierOpen` (`GameEngineTest`, round trip; format unchanged).
  - `anEmptyTierSetsOffNoBreakthrough` (Beacon, fixture).
  - `buildsAreRaisedOnlyToTheLastTierThatGives` (`BenchBuildsTest`); `theGateProposalKeepsAGateItDoesNotJudge`
    (`TowerRoundsTest`).
  - `UpgradeTreeCatalogueTest`'s rule becomes: every tier but an empty last one has a node.
- **Visual check.** `td.ui.upgrade.PreviewUpgrades`: each panel with the fifth band, locked and open, fits 400 px.
- **Perf.** None. **Balance.** `TowerBench` then `TowerReport`: no row differs from main (state this in the hand-back).
- **Docs.** `docs/GAMEPLAY.md`, `docs/BALANCE.md`, `docs/CONTENT.md` (tier table), ADR 0035, `PreviewUpgrades`' reflection
  shim for Tier IV removed from the skill.

#### WP-02 UI seams and registries — high
- **Goal.** Section 2.2 landed whole with **today's looks unchanged**: every new record exists, is placed, has a
  family and a painter entry point that paints nothing or delegates to today's art.
- **Files.** `td.ui.render` (records, enums, `DrawHeight`, `PaintFamily`); `Java2DFrameRenderer`, `EnemyPainter`,
  `TowerEffectPainter` dispatch; **file splits with no look change** so later WPs do not collide:
  - `EnemyFrameBuilder.liveBody` into `EnemyStateFrameBuilder` (ice, egg, tints, daze), `EnemyRisingFrameBuilder`
    (emissions), `EnemyHoldFrameBuilder`, `EnemyRimFrameBuilder`, `EnemySignFrameBuilder` (today: the dots), with
    `EnemyFrameBuilder` only ordering them; painters `EnemyStateArt`, `EnemyRisingArt`, `EnemyHoldArt`, `EnemySignArt`
    out of `EnemyEffects`.
  - `SpellArt` into `SpellShotArt` (orb, curse, arc, bolt) and `SpellBlastArt` (blast, shock); `SniperShotArt` into
    `SniperShotArt` (bullet, tracer, laser, ricochet) and `SniperHitArt` (execution); `TowerMomentArt` keeps moments,
    `ObeliskGroundArt` takes the Sundial shadow and Ward outline; `TowerLifeArt` into `FlockArt` and `NestArt`.
  - `SignPlace.of(EffectKind)` beside `markerLookFor`, returning today's placement.
- **Depends on.** WP-00, WP-01. **Conflicts.** It *is* the conflict sink: nothing else touches `td.ui.render`,
  `td.ui.enemy` or the painters' dispatch in wave 1.
- **Tests.** Existing tests keep passing; `EnemyFrameBuilderTest` cases move with their builders, none rewritten.
- **Visual check.** `PreviewBoard` of a busy scene before and after: identical.
- **Perf.** Default and hexes, A/B: within noise; build alloc +≤ 15 KB (`TowerLife` per tower).
- **Docs.** `td/ui/CLAUDE.md` if a rule names a moved class.

#### WP-03 The effect vocabulary — medium
- **Goal.** D9, D14, D16: `BeingStamps` (eight motifs ported from `EffectConcepts:65-117`), `GroundMarks` (ring,
  field, scorch from `EffectConcepts:159-195`; kept rings), `td.ui.paint.Symbols` (port of `SymbolConcepts`: `solid`,
  `rank`, `pip`, `bead`, `silenced`, `plus`, `arrow`, `coin`, `sign(look, strength)`), `td.ui.paint.Wind`, the tone
  ramps in `EffectLooks`.
- **Files.** New files only, plus `EffectLooks` rows. Nothing calls them yet.
- **Depends on.** WP-01. **Conflicts.** None.
- **Tests.** `Wind.at` on values only if a rule hangs on it (none does): none. `Symbols`' stack-fill level
  (`strengthOf(stacks, max)`: 1 to 3 in proportion, 4 only at the cap) is `SignBelt`'s, tested in WP-21.
- **Visual check.** A scratch sheet of every motif and symbol at 1x, 2x, 3.5x beside `shots.png`/`statuses.png`'s
  close-ups (scratch, not committed).
- **Perf.** Micro: 1 000 placements of each motif at 2x after warm-up ≤ 5 µs each (report the figure).
- **Docs.** `docs/UI.md` §8: a line naming the vocabulary.

#### WP-04 Domain facts — medium
- **Goal.** D5: the rows of section 2.4 marked 04.
- **Files.** `td.wave.WaveClock`, `WaveAnnouncer`, the engine's call of `end`; `td.tower.TowerAppearance`,
  `TowerGrowth`, `TowerRoster`, `ComposedTower`; `td.enemy.MobMoments`, `MobAppearance`, `AbilityCast`,
  `MobAbilityContext`, `ShoveAlliesAction`.
- **Depends on.** WP-05 (both edit `TowerGrowth`). **Conflicts.** `*Tower.java` of each kind are **not** touched.
- **Tests** (mechanics and a thread hand-off):
  - `aBoughtNodeIsStampedOnTheTowersNextTurn`, `aRestoredTowerReportsNoBoughtNode`, `aPickIsToldFromAPlainNode`.
  - `aSoldTowerIsKeptAsADepartureUntilItsMomentIsForgotten`, `aDepartureSoldWhileNoTickRunsIsStampedByTheNextTick`,
    and a two-thread test that a sale during the towers phase is never lost (CAS).
  - `theWaveClockKeepsTheTickItsWaveEndedOn`; `aShovedAllyRemembersTheShove`; `aCastRemembersWhatItGave`;
    `aReplacedCasterHandsItsCastToItsReplacement`; `aStatusReportsTheShareOfItsTimeLeft`.
  - `GameEngineTest`: selling and the wave's end reach the roster and the clock (wiring only).
- **Perf.** Default: tick p99 within noise.
- **Docs.** `td/tower/CLAUDE.md`, `td/enemy/CLAUDE.md` if they list the moment idiom's members.

### Towers

#### WP-10 Tower works core, and the Sniper — high (critical path)
- **Goal.** D2, D3, D4; T§1 rules 1 to 4, T§2 (footing 0 to IV), T§3 shared life (sleep and wake, gather/act/settle,
  placed, tier bought, node bought, fork/pick, jammed/blinded lamp, sold, tier open), T§4, T R6, R14, and the Sniper
  whole (T§1 table, cues table, Executioner, Deep Breath rings, magazine, ribbon and wind).
- **Files.** New: `TowerWorks`, `Work`, `WorkPose`, `WorkAnchors`, `Lamp`, `WorkDesign`, `WorkFooting` (lab
  `footing` 404-455: radii 0.27 / 0.31 / 0.36+0.29 / 0.40+0.32 / 0.47+0.38, top tint `mix(STONE, tower, 0.42)`,
  tops 0.005 / 0.075 / 0.145 / 0.18), `LampArt`, `WorkLifeArt` (stamps), `SniperWorks` (lab `sniper` 460-599), empty
  `BurstWorks`, `MortarWorks`, `ScorcherWorks`, `AerieWorks`, `ObeliskWorks`, `BeaconWorks`. Rewritten:
  `TowerSprites` (layers, bridge), `TowerAnchors` (reads `Work.anchors` or the bridge), `TowerSpriteFrameBuilder`
  (`TowerLife`, `poseOf(SniperTower)`, departures → `TowerDepartDraw`), `TowerIcons`/`paintStill` for panels,
  `TowerGroundPainter` (shadow from `Work.footprint`). `BeingSketch` masses. `SniperTower` facts. Deleted:
  `SniperFoundation`.
- **Depends on.** WP-02, WP-03, WP-04. **Conflicts.** `TowerSpriteFrameBuilder`: later tower WPs edit only their own
  `poseOf`/`kindLookOf` methods and their `visit…` body; WP-10 leaves each as a separate method with a blank line
  between.
- **Tests.**
  - `TowerLife` on values (a figure the player decides on: is a wave out, is it jammed): `aTowerSleepsBetweenWaves
    AndWakesWhenOneStarts`, `aJammedTowerIsDrainedByHowHardItIsJammed`, `aTowerPlacedMidWaveIsAwake`
    (`TowerSpriteFrameBuilderTest`, `FakeTower`).
  - `WorkPose.of` drops what must not make a picture: `twoPosesThatDifferOnlyInRecoilShareTheirPictures` (memory:
    the cache key; this is the rule the perf budget stands on).
  - `aLookDrawnByNoFamilyOrByTwoFailsAtStartUp` is added by WP-41 when the bridge goes.
  - Sniper facts: `executionsAreCountedForItsTally` and `theTargetIsExecutableOnlyUnderItsThreshold` on a fixture.
- **Visual check.** `PreviewBoard`: the Sniper at Tiers 0 to IV, asleep/awake/firing, every cue, beside
  `tiers.png`, `cues.png`, `nodes.png`, `motion.png` rows of the Sniper at 1x and 2.5x; placed, tier bought and sold
  as a six-frame strip (`Film`).
- **Perf.** `only=SNIPER` at 2x: TOWERS p99 ≤ 4.0 ms with every Sniper firing; default loadout: TOWERS must not rise;
  paint max (first sight) reported. Build +≤ 0.1 ms, alloc +≤ 40 KB.
- **Docs.** `td/ui/tower/CLAUDE.md` rewritten, ADR 0034, `docs/ARCHITECTURE.md` §5 (looks table).

#### WP-11 Burst, Stormcaller, Hexer — high
- **Delivers.** T§1 table rows, T picks (Shockwave, Thunderstrike, Doom/Blight/Backlash), T§3 rows, T R7, stones by
  node, sparks as collars, souls as motes, arc primed, charged.
- **Files.** `BurstWorks` (lab `burst` 614-678, `stormcaller` 686-783, `hexer` 786-846, `wisps` 849), own methods in
  `TowerSpriteFrameBuilder`, `BurstTower` facts, delete `BurstFoundation`.
- **Depends on.** WP-10. **Conflicts.** None beyond the common rule.
- **Tests.** The new facts on fixtures (`sparksHeldFollowItsAbilityBar`, `theStoneKindIsTheLastStoneNodeBought`).
- **Visual check.** `PreviewBoard` vs `tiers.png`, `forks.png`, `picks.png`, `motion.png` (onager, discharge, cast).
- **Perf.** `only=BURST` TOWERS ≤ 4.0 ms at 2x; hexes loadout TOWERS reported.

#### WP-12 Mortar — high
- **Delivers.** T R1 to R5, the pump, the barrel turning (a head, 32 headings), rack, pump rod and gauge, the loaded
  kind in the mouth (R4), volley band, Nuke bore, Quick Load hopper.
- **Files.** `MortarWorks` (lab `mortar` 863-998), own builder methods, `MortarTower` facts, delete
  `MortarFoundation` (its `strideShot/stridePump/mortarMouth/mortarPump/mortarFloor` become `WorkAnchors` and a
  `MortarPump` value with the squat curve).
- **Depends on.** WP-10. **Conflicts.** `MortarEffectFrameBuilder` reads anchors only through `TowerAnchors`; if a
  call there must change, list it in the hand-back for WP-29 to apply.
- **Tests.** `aNukeAtTheFrontOfTheMagazineIsReportedLoaded`; the pump's squat as a pure function of ticks since fired
  is not tested (a look).
- **Visual check.** vs `tiers.png`, `nodes.png` (rack, pump, hopper), `motion.png` (pump, Barrage three squats).
- **Perf.** `only=MORTAR` TOWERS ≤ 4.0 ms; zones loadout TOWERS reported.

#### WP-13 Scorcher, Soulfire, Dragon's Breath — medium
- **Delivers.** T§1 rows, Burning picks, Wide Nozzle, T R8, R9 (tip cools over the reload: 4 lamp colour steps),
  streaming vents, the nozzle never upright (lab 1060-1062), pilot as a flame stamp.
- **Files.** `ScorcherWorks` (lab `scorcher` 1003-1112), own builder methods, `ScorcherTower` facts, delete
  `ScorcherFoundation`.
- **Depends on.** WP-10. **Tests.** Facts on fixtures. **Visual.** vs `tiers.png`, `forks.png`, `picks.png`,
  `motion.png`. **Perf.** `only=SCORCHER` TOWERS ≤ 4.0 ms.

#### WP-14 The Aerie family and its nest — high
- **Delivers.** T§1 "The nest is a clutch of eggs", "The Aerie family, redrawn", T R10, R16 to R20, Tier IV looks,
  White and Bloodstone as looks nothing wears, Release count notches, Hatching.
- **Files.** `AerieWorks` (lab `aerie` 1366-1411, `ruby` 1444-1503, `shade` 1533-1601, `white` 1620-1658,
  `bloodstone` 1671-1684), `NestArt` (lab `nest` 1186-1279, `bowl`, cradles; the `CLUTCH` table of 11 offsets,
  `FRONT_EGGS`, `EGG_SIZE`, `EGG_LEAN`, bearing 62°: the bowl is one kept picture per look, tier and count, each egg
  a stamp per kind and size step), `AerieEffectFrameBuilder` (builds the new `NestDraw` at the foot; missiles leave
  from the sending egg: `ProjectileFrameBuilder`'s `nestLifts` becomes the egg's place), `AerieTower` facts, delete
  `AerieFoundation`.
- **Depends on.** WP-10. **Conflicts.** `ProjectileFrameBuilder` with WP-25: WP-14 changes only the launch point
  (`nestLifts`); WP-25 is told not to touch it.
- **Tests.** `theNestHasAPlaceForEveryMissileItCanHold`, `aSpentPlaceIsEmptyUntilItLoads` (`AerieEffectFrameBuilder
  Test`, fixture: a figure the player decides on, how many missiles are held).
- **Visual check.** vs `aeries.png`, `nests.png` (3/5/7, 7/9/11, sending, spent, Rich Brood, Release, Hatching, 1x).
- **Perf.** `only=AERIE` TOWERS ≤ 4.0 ms with nests and (today's) birds.

#### WP-15 Obelisk and its runes — medium
- **Delivers.** T§1 rows, T R11, R12, inlay by rune, floating stones (stamps, 1+tier, 5 at IV), Knell, Sundial stones,
  Gravity snap; closes `TODO.md` "The Obelisk's smallest cues are not drawn" on the tower side (`DEEP_TOLL` cue; the
  ripple and the shadow-hit flash are WP-20's and WP-24's, which read WP-04's and this WP's facts).
- **Files.** `ObeliskWorks` (lab `obelisk` 1701-1783, `prism` 1789-1815), own builder methods, `ObeliskTower` facts,
  delete `ObeliskFoundation`.
- **Depends on.** WP-10. **Tests.** `aShadowHitIsRememberedWithItsPlace`, `itHoldsPastThePlainTollOnlyWithDeepToll`.
- **Visual.** vs `tiers.png`, `picks.png` (runes at 1x), `motion.png` (Knell). **Perf.** `only=OBELISK` ≤ 4.0 ms.

#### WP-16 Beacon, and what a Beacon does to other towers — medium
- **Delivers.** T§1 row, T R13, Prism, Kinship panes, Searchlight/Last Light/Ringleader (the lantern's own cone, a
  head of 32 headings), Daylight, moths, the pulse; on every tower: Lit rim and the answering blink (`TowerLife.lit`,
  `answer`), Mentor's glint, Sanctuary's ring.
- **Files.** `BeaconWorks` (lab `beacon` 1825-1930), own builder methods and the once-a-frame lit map in
  `TowerSpriteFrameBuilder`, `BeaconTower` facts, delete `BeaconFoundation`.
- **Depends on.** WP-10. **Conflicts.** `BeaconLightArt`/`BeaconEffectFrameBuilder` are WP-24's (the light on the
  ground): not touched here.
- **Tests.** `aLitTowerIsMarkedLitWhetherOrNotTheBeaconIsSelected`, `theSpotlightPickIsTheOneBought`.
- **Visual.** vs `tiers.png`, `picks.png` (Prism), `nodes.png` (the three beams, Mentor, Sanctuary), `motion.png`.
- **Perf.** beacons loadout TOWERS ≤ 4.0 ms at 2x.

### Effects

#### WP-20 Statuses on the body: states, rims, holds, emissions — high
- **Delivers.** E§3 places "body", "rising", "hold", "rim"; E R19 to R22, R24, R25, R28, R29, R42 to R45 (colours),
  R49, R56, R57, R61 to R63, R66; the layer order of "Layers round an enemy" (boon rim inside, chill without breath,
  ice over the aura); the Toll ripple (`ticksSinceStackGained`).
- **Files.** `EnemyStateFrameBuilder`/`EnemyStateArt` (ice hexagon and thaw: lab `SignConcepts.ice` 458-553; egg:
  `shield` 555), `EnemyRisingFrameBuilder`/`EnemyRisingArt` (lab `rising` 600-651 as `BeingStamps`),
  `EnemyHoldFrameBuilder`/`EnemyHoldArt` (lab `hold` 662-710), `EnemyRimFrameBuilder` + `Rimmed`'s painting in
  `BeingPictures` (lab `crest` 372-391 painted once into the coat), `MarkerLooks` rows.
- **Depends on.** WP-02, WP-03, WP-04. **Conflicts.** `MarkerLooks` values with WP-21: WP-20 owns body/rising/hold/
  rim rows, WP-21 the belt rows.
- **Tests.** Hidden information and what the player decides on: `aHiddenEnemysSignsAreFaint` (every builder),
  `aBurnShowsInFullOnAHiddenEnemy`, `onlyTheStrongestBoonWearsTheRim`, `bleedingDripsOnlyWhileItWalks`,
  `theShieldFlaresOnlyOnALargeHit` (threshold from the test's own shield), `everyEffectKindHasAPlace` is the
  compiler's.
- **Visual check.** `PreviewBoard` with the dev panel's effect commands vs `statuses.png` (each status, "All at
  once", "How strong", "A hex beside every other border") at 3.5x and 1x.
- **Perf.** Default and hexes at 2x: ENEMIES ≤ 4.0 ms; a stress of 101 enemies each with a boon and a chill
  (`PreviewBoard` scene timed 200 frames) reported.

#### WP-21 The belt: signs, stacks, focus, beads — high
- **Delivers.** E§3 "Many signs on one enemy", "Stacks", focus, quiet unless new, zoom; E R8, R9, R23, R26, R46,
  R58 to R60; Silenced over the head as a symbol (R44).
- **Files.** `SignBelt`, `BeltDetail`, `EnemySignFrameBuilder`, `EnemySignArt` (symbols through `Symbols.sign`; size
  `max(10 px, 0.18 cell)`, bead `max(2.2 px, 0.035 cell)`, step 1.3 h), `SignPlace` (final), `BoardRenderer` (passes
  the selected tower's applied kinds), `MarkerLooks` belt rows (R42 Priority red, R43 Revealed white).
- **Depends on.** WP-02, WP-03, WP-04. **Conflicts.** `BoardRenderer`: one constructor argument of
  `EnemyFrameBuilder`; WP-27 edits a different statement.
- **Tests** (`SignBeltTest`, plain values, statuses built in the test):
  `theBeltKeepsItsFixedOrder`, `pastThreeSignsTheRestArePiled`, `aSelectedEnemyIsUncapped`,
  `theSelectedTowersOwnSignsComeForwardAndNeverPile`, `onlyTheBeltDimsUnderFocus`,
  `aStackedSignIsFullOnlyAtItsCap`, `aSignLandingPopsAndASignEndingFades`,
  `belowOneAndAHalfZoomTheBeltIsBeadsButFocusedSignsStaySymbols` (`BeltDetail`).
- **Visual check.** vs `signs.png` (every panel) at 1x, 1.5x, 2.5x; `statuses.png` belt close-up.
- **Perf.** Default 2x ENEMIES ≤ 4.0 ms; stress: 101 enemies with four belt signs each ≤ 0.8 ms for the belts.

#### WP-22 Enemy abilities — medium
- **Delivers.** E§4 whole; E R5 to R7, R30 (rings to reach, daylight), R50, R67.
- **Files.** `EnemyMomentFrameBuilder` (release with colour and `onAllies`, `CastGatherDraw`, `AuraBreathDraw`,
  shoved streaks, death and replaced casts), `EnemyPulsePainter` (lab `familyRing` 125-203 as hairline over halo via
  `GroundMarks`; `windUp` 434, `breath` 466), `EnemyLooks.castColor`.
- **Depends on.** WP-02, WP-03, WP-04. **Conflicts.** None.
- **Tests.** Hidden information: `noReleaseIsDrawnBeforeItsCastTakesEffect`, `aCastersAuraInDaylightNeverBreathes`,
  `aHiddenCastersGatheringIsFaint`; mechanics: `aCastOnDeathIsDrawnWhereTheCasterWas`,
  `aReleaseTakesTheColourOfWhatItGave`, `theRingGrowsToTheAbilitysOwnReach`.
- **Visual.** vs `abilities.png` (14 casts in five beats, the families at 1x, the breath). **Perf.** Default 2x
  ENEMIES reported; a lane of 20 casters ≤ 0.5 ms.

#### WP-23 Fire — high (perf-critical)
- **Delivers.** E§2 "Fire"; E R18 kept at a fraction of its cost; Napalm burns alike; an enemy in burning ground
  burns (closes `TODO.md` "An enemy in the fire as a silhouette").
- **Files.** `FlameArt` (streams: lab `streams` 117-168, three merged fills per tone, bands by node),
  `ScorcherEffectFrameBuilder`/`MortarEffectFrameBuilder`/`ZoneFrameBuilder` hand caught bodies to
  `EnemyHeatDraw` (through a small `HeatSources` value the board renderer passes to `EnemyFrameBuilder`: an enemy
  in a stream, a Napalm blast or burning ground), `EnemyHeatArt` (the `Heat` coat's painting in `BeingPictures`:
  darkening + two rim strokes of lab `burning` 193-235 baked; two lick stamps, one pooled glow stamp, embers as
  beads), `FlameDraw.Caught` removed.
- **Depends on.** WP-02, WP-03. **Conflicts.** `ZoneFrameBuilder` with WP-24: WP-23 adds one static query
  `burningAt(x, y)`; WP-24 is merged first if both are ready.
- **Tests.** `anEnemyInAStreamBurnsAsHotAsItIsFed`, `anEnemyOnBurningGroundBurns`, `anEnemyANapalmBlastCatchesBurns`
  (builder, fixtures: which enemy is burning is what the player reads).
- **Visual.** vs `fire.png` every panel; `PreviewBoard` on The Amber Hive (bright floor).
- **Perf.** Default at 2x: the flame and burning enemies together ≤ 2.5 ms of the paint (JFR: `FlameArt` +
  `EnemyHeatArt` ≤ 15% of paint samples; today 33%); SHOTS_IMPACTS_FIRE ≤ 3.5, ENEMIES ≤ 4.0.

#### WP-24 Ground zones and fields — high (perf-critical)
- **Delivers.** E§2 "Ground zones", E§5 "The zones simplified"; E R1 to R3, R33, R34, R38, R41, R54, R55, R69 to
  R71; Sundial shadow-hit flash; Ward ring, Ice Wake, Beacon's light and Prism edge.
- **Files.** `ZoneFrameBuilder`, `ZoneOutlineTracer` (clusters), `ZonePieces`, `ZonePainter`, `GroundArt` (still
  layer only), `ZoneDetails`, `KeptPatches` (payload path), `ObeliskGroundArt`, `BeaconLightArt`, `ZoneLooks` rows.
- **Depends on.** WP-02, WP-03. **Conflicts.** See WP-23.
- **Tests** (`ZonePiecesTest`, `ZoneFrameBuilderTest`, values): `anEndingZoneShrinksInSteps` (the radius a player
  reads as the area that acts must never be drawn larger than the zone's own: `aDrawnDiscNeverExceedsItsZone`),
  `piecesAreCappedByADiscsArea`, `noPieceStandsWhereAnEarlierDiscCoversIt`, `touchingDiscsAreOneCluster`.
- **Visual.** vs `zones.png` every panel; R69 to R71 each on a `PreviewBoard` render for the owner (E says so).
- **Perf.** zones loadout at 2x: GROUND_AND_FIELDS ≤ 2.0 ms, ON_ZONES ≤ 2.0 ms; `KeptPatches.draw` ≤ 3% of paint
  samples.

#### WP-25 Shots in flight — medium
- **Delivers.** E§2 "Shots"; E R36, R39, R51.
- **Files.** `SniperShotArt`, `ProjectilePainter`, `ShellTrailArt`, `MissileArt`, `SpellShotArt`,
  `TowerStrokePainter` (beam, tracer, laser), `ProjectileFrameBuilder` (not `nestLifts`), `EffectLooks` rows.
  Lab: `ShotConcepts` (`bullet` 101, `stone` 145, `orb` 171, `curse` 212, `lightning` 328, `shell` 399, `trail`
  418, `missile` 468); a trail is at most 5 puffs a shell.
- **Depends on.** WP-02, WP-03. **Conflicts.** None (WP-26 owns the blast files).
- **Tests.** None new (looks); the arc height rule's tests stay.
- **Visual.** vs `shots.png`. **Perf.** zones loadout 2x: `ShellTrailArt` ≤ 5% of paint samples (today 15.7%);
  default: SHOTS_IMPACTS_FIRE ≤ 3.5 ms.

#### WP-26 Impacts — high (perf-critical)
- **Delivers.** E§2 "Impacts"; E R15, R16, R31, R37, R52, R53; crit and miss as moments.
- **Files.** `BlastArt`, `SpellBlastArt`, `SniperHitArt`, `ParticleArt` (puffs through `BeingStamps`),
  `TowerStrokePainter.paintRing` (through `GroundMarks.ring`), `EnemyMomentFrameBuilder.critSpark/missMark` only
  those two methods, `BurstImpactEffectFrameBuilder`. Lab: `ImpactConcepts` kinds 83-347, `reachRings` 355.
- **Depends on.** WP-02, WP-03. **Conflicts.** `EnemyMomentFrameBuilder` with WP-22 (two methods here, the rest
  there): merge order free, hunks apart.
- **Tests.** None new.
- **Visual.** vs `impacts.png` (16 kinds × six frames).
- **Perf.** zones loadout 2x: `SoftLine` + `paintRing` ≤ 4% of paint samples (today 21%), `Stamps.draw` ≤ 1.5%
  (today 14.9%); SHOTS_IMPACTS_FIRE ≤ 3.5 ms.

#### WP-27 The Nuke — medium
- **Delivers.** E§2 "the Nuke", E§6, E R4.
- **Files.** `NukeBlastArt` (lab `mushroom` 49-290: flat layers; the puffs' `Area` work is done once into
  `Stamps` per growth step, 12 steps), `BoardLightClock`, `BoardRenderer`, `MortarEffectFrameBuilder.whiteOut`,
  `Java2DFrameRenderer` (the light), `Lit` coat painting, ADR 0036.
- **Depends on.** WP-02, WP-26 (blast seams). **Conflicts.** `BoardRenderer` (see WP-21).
- **Tests** (`BoardLightClockTest`, values): `aSecondNukeWithinTheSecondSharesTheFirstBrightening`,
  `brightnessNeverJumpsBetweenTwoFramesWhateverTheSpeed` (strength sampled at 60 fps, largest step ≤ 0.2),
  `theBoardNeverBrightensByMoreThanAQuarterFarFromTheBlast`.
- **Visual.** vs `nuke.png`. **Perf.** `nukes` loadout at 2x: paint p99 ≤ 16 ms; the light alone ≤ 1.5 ms.

#### WP-28 Signals — medium
- **Delivers.** E§2 "Signals"; E R10 to R17, R27, R30 (shield floor, faint badges), R32, R35, R47, R48.
- **Files.** `EnemyBarsFrameBuilder`, `EnemyBadgeFrameBuilder`, `EnemyMarkPainter`, `RankBadgeArt`,
  `GroundMarkPainter`, `PathMarkerFrameBuilder`, `CellFrameBuilder`, `TowerGroundPainter` (range, arrow, selection),
  `SharedEffectFrameBuilder` (`TowerGlowDraw` instead of `TowerStatusDraw`, refund coin), `TowerSprites`' glow coat
  call. Lab: `SignalConcepts` 33-254. Bars are `Stamps` keyed `(look, width step, fill in sixteenths)`.
- **Depends on.** WP-02, WP-03, WP-10 (the glow hugs a work's outline). **Conflicts.** None.
- **Tests.** `aSliverOfShieldStillFillsALittleOfItsBar` (R30), `theHoverIsAmberWhereCreditsFallShort` (R32; exists
  or is added on values), `aJammedTowersGlowGrowsWithItsJam`.
- **Visual.** vs `signals.png`; bars on The Amber Hive (R11).
- **Perf.** Default 2x: SIGNALS ≤ 0.5 ms (see open question 3).

#### WP-29 Tower moments and the birds — medium
- **Delivers.** E§2 "Tower moments"; T R15; E R40, R64, R65.
- **Files.** `TowerMomentArt`, `TowerMomentPainter` (casing, carried shell in the loader's arm, embers, muzzle
  smoke, steam, foot dust: `BeingStamps`), `FlockArt` (lab `AerieConcepts.bird` 72-165: one `Stamps` picture per
  flock, wing pose of four and heading step of 16; counts `count(tier)` 53; a ground shadow stamp), `FlockPresence`
  (always there: arrives once when placed), `AerieEffectFrameBuilder` (flock only), per-tower effect builders'
  anchor calls handed over by WP-12.
- **Depends on.** WP-12, WP-14, WP-03. **Conflicts.** `AerieEffectFrameBuilder` after WP-14.
- **Tests.** `aFlockArrivesOnceAndStaysWhileItsTowerFights` (replaces the scatter test, which a legitimate change
  rewrites: delete it).
- **Visual.** vs `moments.png`, `birds.png`. **Perf.** `only=AERIE` 2x: `FlockArt` ≤ 2% of paint samples (today
  9.5% on the full board).

#### WP-30 The Doom's bite in the painted hand — medium
- **Delivers.** E R51 (the curse carries the head: with WP-25's curse, shape shared from one `DoomHeadShapes`), R68;
  the egg fading under the bite.
- **Files.** `HexArt` (lab `doomHead` 910-1057, `painted*` 1059-1201; the head is a `Stamps` picture per `(size
  step, jaw step of 4, eyes step of 3)`; the lab's offscreen image and clips happen once per stamp).
- **Depends on.** WP-20 (egg), WP-25. **Tests.** None new (the bite's timing tests stay).
- **Visual.** vs `statuses.png` "A Doom's bite beside the revamp", `wave.png`. **Perf.** hexes 2x: ENEMIES ≤ 4.0 ms.

### Closing

#### WP-40 Budget closing — high (orchestrator-led, one agent)
- Runs after every look is in. Authoritative table of all loadouts (section 5.4); for each family over its share:
  profile, fix, or put the cut to the owner from section 5.6. Flips `--gate-shares` to the default; closes
  `TODO.md` "The board paints over budget at 2x"; root `CLAUDE.md`'s budget line names the shares.

#### WP-41 Clean-up and documents — medium
- Bridge and `TowerFoundations`, `TowerLightArt`, `Kind/Life/Part` removed; `aLookDrawnByNoFamilyOrByTwoFailsAt
  StartUp`; dead-code sweep (`.claude/skills/dead-code-sweep/sweep.py`); `docs/art` sheets rendered again with each
  changed sheet explained (`td/ui/CLAUDE.md`); `TowerArtSheets docs/art looks` (`LookChecks`: rules 5 to 7) read and
  reported; `docs/CONTENT.md` (tiers, Aerie nest 3/5/7), `docs/GAMEPLAY.md` (sleep and wake as "a wave runs" cue,
  signs, focus by selection), `docs/UI.md` §4 to §8 (disruption colour, cast colours, symbols), `docs/ARCHITECTURE.md`;
  `TODO.md`: delete "Towers in the beings' hand", "Effects in the painted hand", "An enemy in the fire…", "The
  Obelisk's smallest cues…", reword "The White tower" (looks exist, `TowerLook.WHITE`/`BLOODSTONE`); both requests
  and their art folders move to `docs/features/shipped/`, this plan to `docs/plans/shipped/`; the lab (open
  question 2).

---

## 4. Schedule

```mermaid
flowchart LR
    subgraph w0[Wave 0]
        WP00[WP-00 families]
        WP01[WP-01 being]
        WP05[WP-05 Tier IV]
    end
    subgraph w1[Wave 1]
        WP02[WP-02 seams]
        WP03[WP-03 vocabulary]
        WP04[WP-04 facts]
        SP1[SP-1 zones spike]
        SP2[SP-2 coats spike]
    end
    subgraph w2[Wave 2]
        WP10[WP-10 works + Sniper]
        WP23[WP-23 fire]
        WP24[WP-24 zones]
        WP26[WP-26 impacts]
        WP25[WP-25 shots]
    end
    subgraph w3[Wave 3]
        WP11[WP-11 Burst]
        WP12[WP-12 Mortar]
        WP13[WP-13 Scorcher]
        WP20[WP-20 statuses]
        WP21[WP-21 belt]
    end
    subgraph w4[Wave 4]
        WP14[WP-14 Aerie]
        WP15[WP-15 Obelisk]
        WP16[WP-16 Beacon]
        WP22[WP-22 abilities]
        WP28[WP-28 signals]
    end
    subgraph w5[Wave 5]
        WP27[WP-27 Nuke]
        WP29[WP-29 moments, birds]
        WP30[WP-30 Doom]
    end
    subgraph w6[Closing]
        WP40[WP-40 budget]
        WP41[WP-41 clean-up]
        LIVE[live pass]
    end
    WP00 --> WP02
    WP01 --> WP02
    WP01 --> WP03
    WP05 --> WP04
    WP02 --> WP10
    WP03 --> WP10
    WP04 --> WP10
    WP02 --> WP23
    WP02 --> WP24
    WP02 --> WP26
    WP02 --> WP25
    WP10 --> WP11
    WP10 --> WP12
    WP10 --> WP13
    WP04 --> WP20
    WP04 --> WP21
    WP10 --> WP14
    WP10 --> WP15
    WP10 --> WP16
    WP10 --> WP28
    WP26 --> WP27
    WP12 --> WP29
    WP14 --> WP29
    WP20 --> WP30
    WP25 --> WP30
    WP27 --> WP40
    WP29 --> WP40
    WP30 --> WP40
    WP40 --> WP41 --> LIVE
```

| Wave | Parallel | Serial inside it | Orchestrator between waves |
|---|---|---|---|
| 0 | WP-00, WP-01, WP-05 | none | merge 01, 00, 05; **baseline B0** with family shares on a quiet machine |
| 1 | WP-02, WP-03, WP-04, SP-1, SP-2 | WP-02 starts when 00 and 01 are merged | merge 03, 04, 02; read the spikes, amend the briefs of 23/24/20 |
| 2 | WP-10, WP-23, WP-24, WP-25, WP-26 | merge 24 before 23 | **B1**: zones loadout must be ≤ 18 ms at 2x here or F-cuts are prepared |
| 3 | WP-11, WP-12, WP-13, WP-20, WP-21 | none | **B2**: default, hexes |
| 4 | WP-14, WP-15, WP-16, WP-22, WP-28 | none | **B3**: all four loadouts + `nukes` |
| 5 | WP-27, WP-29, WP-30 | none | merge |
| 6 | WP-40, then WP-41, then the live pass | serial | final table, acceptance |

- **Critical path:** WP-01 → WP-02 → WP-10 → WP-12/WP-14 → WP-29 → WP-40 → WP-41 → live pass (seven serial steps).
- **Serial because they share a seam:** 00 → 02 (`Java2DFrameRenderer`), 05 → 04 (`TowerGrowth`), 24 → 23
  (`ZoneFrameBuilder`), 14 → 29 (`AerieEffectFrameBuilder`), 12 → 29 (Mortar anchors), 21 and 27 (`BoardRenderer`,
  different statements: either order).
- **Front-loaded risk:** the shared painter and kept pictures (wave 0), family timing (wave 0), the three dearest
  paint items of both over-budget loadouts (wave 2: fire, zones, impacts and trails).
- **Spikes** (wave 1, low effort, throwaway branches, a number and a paragraph each):
  - **SP-1 zones.** In `ZonePainter.paintZoneGround` replace the clipped band by the inset unclipped band and step the
    shrink; `zones --jfr`: report `ZonePainter.paintPatch` and `KeptPatches.paint` shares before and after, and the
    2x p50. Decides whether cluster keeping is needed at all.
  - **SP-2 coats.** A micro-harness: 101 enemies of 10 looks walking, each with (a) a `Rimmed` picture, (b) a `Heat`
    coat blit + two lick stamps, (c) four belt stamps; report µs per enemy at 1x and 2x, pictures and pixels kept
    after one lap, and the first-lap paint max with the 2 ms allowance. Decides the coat step counts.

---

## 5. Performance strategy

### 5.1 Per-family timing (WP-00)

| Family | Share of the 2x paint | Draws |
|---|---|---|
| `GROUND_AND_FIELDS` | 2.0 ms | the ground, cell grid, `ZonePatchDraw`s, `ShadowDraw`, `WardOutlineDraw`, `IceWakeDraw`, `LightEdgeDraw`, `LitEnemyDraw`, `AuraBreathDraw` |
| `ON_ZONES` | 2.0 ms | `ZoneStandingDraw` (today `ZoneDetailDraw`, `ZoneGroundPieceDraw`) |
| `TOWERS` | 4.0 ms | `TowerGroundDraw`, `TowerSpriteDraw`, `TowerDepartDraw`, `TowerGlowDraw`, every `TowerMomentDraw`, `NestDraw`, `FlockDraw` |
| `ENEMIES` | 4.0 ms | `EnemyBodyDraw`, `EnemyFadeDraw`, `EnemyEmissionDraw`, `EnemyTintDraw`, `EnemyIceDraw`, `EnemyEggDraw`, `EnemyBurstDraw`, `EnemyHoldDraw`, `EnemyRimDraw`, `EnemyHeatDraw`, `EnemyBeltDraw`, `EffectPulseDraw`, `CastReleaseDraw`, `CastGatherDraw`, `HexAuraDraw`, `DoomHeadDraw` |
| `SHOTS_IMPACTS_FIRE` | 3.5 ms | every `ProjectileDraw`, `BulletDraw`, `TracerDraw`, `LaserDraw`, `BeamDraw`, `SpellDraw`s, `BlastDraw`, `BlastGroundDraw`, `SplashDraw`, `RingDraw`, `ExecutionDraw`, `CritSparkDraw`, `MissMarkDraw`, `FlameDraw`, the board light |
| `SIGNALS` | 0.5 ms | `EnemyBarsDraw`, `RankBadgeDraw`, `AffixPipsDraw`, `SilenceMarkDraw`, `EnemyRingDraw` (selection), `UpgradeArrowDraw`, `RefundMarkDraw`, path marks, the cell highlight |

Report, per loadout, after the two gate lines (median of the passes' p99, spread, as the others):

```
Paint 2x by family  ground+fields 1.84/2.0 OK | on zones 0.00/2.0 OK | towers 3.10/4.0 OK | enemies 5.92/4.0 OVER | shots 6.80/3.5 OVER | signals 0.61/0.5 OVER
```

The family pass costs `2 × System.nanoTime` a draw, so its sum reads a few percent over the untimed 2x paint; shares
are judged on the family pass, the 16 ms gate on the untimed one.

### 5.2 Baseline

Measured for this plan at `f0010211` in a scratch worktree (a 20-thread machine; the first pair while two read-only
agents ran, the "quiet" row alone):

| Loadout | Tick p99 | Build p99 | Alloc p99 | Paint 1x p99 | Paint 2x p99 (passes) | 2x max |
|---|---|---|---|---|---|---|
| Every tower (186 towers, 101 enemies) | 0.78 ms | 0.62 ms | 459 KB | 9.4 ms | **19.3 ms** (19.1 to 20.8) | 63 ms |
| Every tower, quiet | 0.76 ms | 0.55 ms | 454 KB | 9.6 ms | **19.0 ms** (17.5 to 20.0) | 63 ms |
| Ground zones (50 Mortars, 106 zones) | 0.29 ms | 0.59 ms | 368 KB | 11.0 ms | **28.2 ms** (27.7 to 28.8) | 37 ms |
| Ground zones, under `--jfr` | | | | 10.7 ms | **27.5 ms** (27.4 to 29.1) | 40 ms |

The full board reads 2 ms over the request's 17.0 ms: the enemy repaint of `9dcb40e2` landed since. The 2x **max**
of 63 ms is first sight (D7 addresses it).

Where the zones loadout's paint goes (`zones --jfr`, 1x and 2x samples together, inclusive):

| Share of paint | What | Technique that removes it |
|---|---|---|
| 25.3% | `ZonePainter.paintPatch` (`KeptPatches.paint` 14.7%, payload grounds live about 10.6%) | D10 |
| 21.0% | `TowerStrokePainter.paintRing` through `SoftLine` | kept rings (D9) |
| 16.9% | `BlastArt.paint` | `BeingStamps` puffs, kept scorch |
| 15.7% | `ShellTrailArt.trail` | at most 5 puffs a shell, stamps |
| 14.9% | `Stamps.draw`: stamps painted anew, their keys changing (a puff's colour is part of its key) and the cache cleared whole at 4096 | ramps of 8 tones, alpha out of the key, LRU (D7, D9) |

**B0** (after wave 0) repeats this table with family shares, for all four loadouts plus `nukes`, three runs each on a
quiet machine; it is the reference every later gate is read against. Stored in
`docs/plans/shipped/visual-revamp-perf-log.md`, one table per baseline, appended by the orchestrator only.

### 5.3 Gates per work package

Budgets: tick ≤ 1 ms, build ≤ 2 ms, ≤ 1 MB a build, paint ≤ 12 ms at 1x and ≤ 16 ms at 2x, shares as 5.1. The build
and allocation room (0.62 → 2.0 ms, 459 → 1024 KB) is split so no WP eats another's:

| WP | Loadouts (1x and 2x) | Paint gate at 2x | Build p99 may add | Alloc p99 may add |
|---|---|---|---|---|
| 00, 01, 02, 04, 05 | default | no figure moves beyond the passes' spread | 0 (02: 0.05 ms) | 0 (02: 15 KB) |
| 03 | micro | ≤ 5 µs a placed motif | - | - |
| 10 | `only=SNIPER`, default | TOWERS ≤ 4.0 | 0.10 ms | 40 KB |
| 11 to 16 | `only=<its type>`, default; 11 hexes; 12 zones; 16 beacons | TOWERS ≤ 4.0 on its own board | 0.03 ms each | 10 KB each |
| 20 | default, hexes | ENEMIES ≤ 4.0 | 0.15 ms | 60 KB |
| 21 | default, hexes | ENEMIES ≤ 4.0; belts ≤ 0.8 ms in the stress | 0.15 ms | 80 KB |
| 22 | default | ENEMIES ≤ 4.0 | 0.05 ms | 30 KB |
| 23 | default | flame + burning ≤ 2.5 ms; SHOTS ≤ 3.5; ENEMIES ≤ 4.0 | 0.05 ms | 20 KB |
| 24 | zones, beacons | GROUND_AND_FIELDS ≤ 2.0; ON_ZONES ≤ 2.0 | 0.15 ms | 60 KB |
| 25, 26 | zones, default | SHOTS ≤ 3.5 | 0.05 ms each | 40 KB each |
| 27 | `nukes` | total ≤ 16; the light ≤ 1.5 ms | 0.02 ms | 5 KB |
| 28 | default | SIGNALS ≤ 0.5 | 0.05 ms | 20 KB |
| 29 | `only=AERIE`, default | TOWERS ≤ 4.0 | 0.03 ms | 10 KB |
| 30 | hexes | ENEMIES ≤ 4.0 | 0 | 0 |
| Reserve | | | 0.2 ms | 100 KB |

A WP's own gate is judged on the family it owns; a family another WP has not reached yet is expected to be over until
that WP lands. Total 2x p99 targets after each wave (default / zones): B1 ≤ 17 / ≤ 18; B2 ≤ 16.5 / ≤ 17; B3 ≤ 16 /
≤ 16.5; final ≤ 16 / ≤ 16.

### 5.4 Measurement protocol with parallel agents

p99 on a machine where four other agents compile is noise. So:

1. **Authoritative numbers are the orchestrator's**, on merged `main`, between waves, with no agent running: three
   runs of each loadout, the median of the three reported p99s. Only these go into the perf log and decide gates.
2. **An implementor measures only what its brief names, once, at the end**, and reports it as indicative:
   - under the machine-wide lock: `mkdir C:/Users/juras/AppData/Local/Temp/claude/jtd-perf.lock` (retry every 30 s
     until it succeeds; `rmdir` in the same command line after the run, also on failure);
   - **A/B back to back** in its own worktree: the WP's base commit, then its head, same loadout; it reports both and
     the ratio. A ratio survives noise that an absolute p99 does not;
   - and the **`--jfr` shares** of the methods its brief names, which do not depend on the machine's load.
3. No implementor runs the harness "to see". WPs without a perf line in section 5.3 do not run it at all.
4. A WP whose A/B ratio breaks its gate is not merged until the orchestrator has measured it alone.
5. Harness passes play the same seeded game; if a WP changes what the harness plays (WP-05 does: Tier IV opens), the
   baseline is re-taken after it merges (B0 is taken after wave 0 for this reason).

### 5.5 The riskiest items

| # | Item | Why it is a risk | Technique | De-risked by |
|---|---|---|---|---|
| 1 | Burning silhouettes (E R18, kept) | 30% of the full board's paint today; the lab rebuilds an `Area` contour and strokes it twice per enemy per frame | `Heat` coat: darkening and both rim strokes baked into one kept picture per pose, 4 heat steps; 2 lick stamps and 1 pooled glow stamp an enemy; streams stay 3 merged fills a tone | SP-2; WP-23's 2.5 ms gate |
| 2 | Mortar blasts, puffs, trails | 31 to 54% of the zones paint; `Stamps.draw` alone 15% | tone ramps of 8, alpha out of the key, LRU; kept rings in 16 radius steps; ≤ 5 trail puffs a shell; ≤ 7 puffs a blast | the profile above; WP-26 and WP-25 gates in wave 2; B1 |
| 3 | Zone patches | 25% of the zones paint; a kind's whole patch is redrawn when any disc changes, and in the harness every painted frame is a new tick | unclipped inset band, 4-step shrink, patches per cluster, payload still layers kept (D10) | SP-1; WP-24's gates |
| 4 | Signs on 101 enemies | up to 6 signs each; the lab clips and builds `Area`s per sign per frame | belt symbols and beads are stamps per `(look, strength, dimmed)`; the boon rim is baked (`Rimmed`), so it costs no extra blit; ice and egg are stamps per size step | SP-2; WP-21's stress of 0.8 ms |
| 5 | Tier IV pictures and first sight | pictures 1.3 to 3.6 ms each at 2.5x; a head has 64 headings; today's tower cache drops everything when full; 2x max is 63 ms | 2 ms first-sight allowance with nearest-facing fallback, idle warming of headings and of the next tier (D7), LRU, cropped pictures, toggling cues as stamps (D2) | WP-01's fallback tests; WP-10 reports paint max; `only=<TYPE>` boards |
| 6 | Tower blits at 2x | 186 bodies of about 130 × 130 px are near 3 ms of the 4 ms share before heads and lamps | cropped pictures; the lamp is an unscaled stamp in 8 alpha steps, never a scaled glow; shadow stays a stamp; at most 5 placements a still tower | WP-10's `only=SNIPER` gate; B2 |
| 7 | Birds | 9.5% of paint, filled live; the lab does two `Area.subtract` a bird a frame | one stamp per flock, wing pose (4) and heading step (16) | WP-29's 2% gate |
| 8 | Hex aura, jam glow, Doom head | the lab uses a scratch image, `DstOut`/`DstIn` and clips per frame | `Halo` coat (shipped) for aura and jam; the head a stamp per size, jaw and eyes step | hexes loadout at B2, B3 |
| 9 | The Nuke's light | a full-board translucent fill at 2x is 1.5 to 2.5 ms; rims on 101 bodies would be 101 first sights in one frame | one flat fill + one kept glow; `Lit` rims and thrown shadows for ≤ 24 bodies within 4.5 cells; rims fall under the first-sight allowance | WP-27's `nukes` loadout |
| 10 | Signals in 0.5 ms | bars, badge and pips for 101 enemies are about 300 small draws | bars as stamps in sixteenths of fill; badge and pips stamps | B0 shows today's figure; open question 3 |

What the lab does that production must not copy: `BeingPainter.contour` per frame (use `BeingPictures.outline`),
`RadialGradientPaint` per halo (lamp stamps), `clip` to a shape per frame (bake into a coat or stamp), scratch
`BufferedImage`s per frame, `Area` operations per frame, wide soft strokes per frame (`GroundMarks`).

### 5.6 Fallback ladder

Offered to the owner by the orchestrator, in this order, only for a family measured over its share at WP-40. Savings
are estimates at 2x on the loadout named.

| # | Cut | Seen as | Saves about |
|---|---|---|---|
| F0 | Warm pictures on a background thread instead of the EDT's spare time | nothing | paint max only, not p99 |
| F1 | Head headings 64 → 48 (Sniper, Scorcher) | a slightly coarser scan | memory; fewer first sights |
| F2 | Trail puffs 5 → 3 a shell; blast puffs 7 → 5 | thinner trails in a Barrage | 0.8 ms (zones) |
| F3 | A blast's faint edge ring only for the newest 12 blasts | none in a calm wave | 0.6 ms (zones) |
| F4 | Zone pieces cap 7 → 4 a disc | sparser flames on ground | 0.5 ms (zones) |
| F5 | No soft band inside a zone's edge (flat fill + hairline) | a flatter field | 0.7 ms (zones) |
| F6 | Licks on a burning enemy only for the 24 nearest the nozzle | far enemies burn by rim alone | 0.4 ms (default) |
| F7 | Belt as beads below 2x instead of 1.5x | fewer symbols on mid-size windows | 0.3 ms (default) |
| F8 | Lamp breath in 4 alpha steps, moths and motes only on awake towers within a wave | calmer idle | 0.3 ms (default) |
| F9 | Zone shrink 4 → 2 steps | a visibly stepped ending | 0.3 ms (zones) |
| F10 | Flame streams as 2 layers instead of 3 | a flatter flame | 0.5 ms (default) |
| F11 | No `Lit` rims under a Nuke, light and shadows only | the blast lights less | 0.5 ms (`nukes`) |
| F12 | Burning without licks at all (E R18 partly given up) | rim and darkening only | 1.0 ms (default) |

### 5.7 Verdict

- **Full board, hexes, beacons: reachable without cuts.** Of 19.0 ms, the flame and its enemies (about 6 ms),
  idle lights (1.9 ms), birds (1.8 ms) and rings (1.3 ms) are replaced by stamps and coats: about 8 ms saved; the new
  signs, rims, larger tower pictures and life stamps cost about 2 to 3 ms. Expected 13 to 14.5 ms.
- **Zones: reachable, without margin.** Of 27.5 ms, the five rows of 5.2 are 11.5 to 14 ms of removable cost;
  expected 14.5 to 16.5 ms. If B1 reads over 18 ms, F2 and F3 are put to the owner then, not at the end.
- **The shares are tighter than the total.** `ENEMIES` (4.0 ms for 101 bodies with signs) and `SIGNALS` (0.5 ms) are
  the two most likely to be over while the total is under; see open question 3.

---

## 6. Verification at the end

### One live pass per feature (run-jtd Driver, after WP-41, same session)

Each check names what no test and no `PreviewBoard` render can assert.

**Towers (T)**
1. Place a tower in a running wave at super-fast on a full board, then buy Tier I: no visible hitch (first sight on
   the real EDT with Swing beside it); JFR of the board's paint: max under 25 ms.
2. Between two waves the board is dim; send the wave: the towers wake as a ripple; pause mid-wave: lamps keep
   breathing, a recoil holds (the two clocks through `GameLoop`).
3. Sell a tower while paused, then resume: it sinks once (the EDT-to-tick hand-off live).
4. The toolbar tiles, the Info pane's picture and the Upgrades panel show the new towers; the Upgrades panel at 500
   XP shows Tier IV open with no node and the arrow/XP bar correct (Swing layout).
5. A maximized window (2.16x) and a 1.0x window: towers sharp, no blurred pictures (the view's zoom).

**Effects (E)**
6. Live paint at 1.99x, super-fast, the `default` and `zones` loadouts as E§5 measured them: p99 within 1.4 times the
   harness figure and under 16 ms × 1.4; 60 frames a second.
7. Select a tower: the belt's other signs dim on every enemy; select an enemy: its belt is uncapped and the Info
   pane lists the same stacks (input routing and panel text).
8. Resize across 1.5x: the belt switches between beads and symbols.
9. Three Nukes inside a second at super-fast: one brightening, no strobe (wall clock on the real loop).
10. Hover to place: green, amber, red, reach and guides (pointer routing).

### Final acceptance list

- `mvn verify` green; `checkstyle-debts.xml` no longer than at `f0010211`.
- `PerformanceHarness` exits 0 with `--gate-shares` in `default`, `zones`, `beacons`, `hexes`, `nukes`.
- The balance pipeline's tower sheets equal `main`'s before the revamp (Tier IV moves no number).
- A save written at `f0010211` loads.
- Every lab sheet has a production render beside it, accepted by the owner: 10 tower sheets, 12 effect sheets.
- `LookChecks` report read: rules 5, 6, 7 hold for the new towers on every level.
- Every regression row is either shipped as approved or listed as a cut the owner took (5.6); any regression found
  beyond T R1 to R20 and E R1 to R71 was listed in its request and approved before its WP merged.
- `TODO.md` entries closed, requests in `shipped/`, `docs/art` current.
- Dead-code sweep clean past `kept.txt`.

---

## 7. Brief template for an implementor

```text
You implement work package <WP-id> "<title>" of docs/plans/shipped/visual-revamp-implementation.md in jTD.
Worktree: <path>, branch <wp-branch>, based on main at <commit>. Effort: <low|medium|high>.

READ FIRST, in this order
- CLAUDE.md (root); docs/plans/shipped/visual-revamp-implementation.md sections 1, 2 and your WP in section 3.
- The request sections and R-rows your WP names: <list>. Look at the sheets: <png list>.
- The package CLAUDE.md of every package you edit: <list>. docs/DESIGN.md before any structure the plan does not
  already fix. docs/UI.md before any colour.
- The lab reference: <lab class:lines>. It is the look to match, never the code to copy (plan 5.5).
- The production files you own: <list>.

YOUR FILES
- You may edit: <list>, and new files in <packages>.
- Seam files (plan section 3, "Common rules") are not yours. If a seam must change, stop and say what and why in
  your hand-back; do not edit it.

RULES
- The plan has taken the structural decisions. If one cannot work, stop and report; do not redesign.
- No test of a look. Tests only as your WP lists them, written per CLAUDE.md "Tests" (behaviour-sentence names,
  fixtures, no built-in content, expected values from the test's own input).
- mvn verify green before every commit. Never edit checkstyle-debts.xml, raise a limit or widen
  checkstyle-imports.xml.
- Commit on your branch only; stage your own files by name (git add <file>, never -A or .); subject lines
  imperative, capitalized, no trailing period; no attribution footer; a deviation from a design rule states its
  reason in the commit body. One commit per coherent step.
- Comments only for a non-obvious why; no numbers the code holds; no content or class names in comments.
- Rename and move with the IDE's refactoring (idea MCP) when the IDE is open.
- Colours, shapes and strokes go in their role table; a live stroke or size is a share of scale.
- Performance: run the harness only as your WP's "Perf" line says, once, at the end, under the lock and A/B
  (plan 5.4). Otherwise do not run it.
- Do not run the live game. Visual checks are PreviewBoard / PreviewEnemy / Film renders into
  <worktree>/target/wp-<id>/.
- Do not touch docs other than the ones your WP lists.

DONE WHEN
- <acceptance criteria copied from the WP>.

HAND BACK (your final message)
1. Commits: hash and subject, oldest first.
2. Tests added, deleted or rewritten, each with one line of why.
3. Measured: for each loadout the A and B figures, the ratio, the family line, the --jfr shares named; build and
   alloc p99. "Not measured" where the WP has no perf line.
4. Renders: absolute paths, each beside the lab sheet it answers, and what still differs from the sheet.
5. Deviations from the plan or a design rule, each with its reason.
6. Seam changes you need, visual regressions you found beyond the listed R-rows, and anything the next WP must know.
```

---

## 8. Open questions for the owner

1. **A hidden enemy's signs.** E "Constraints" says a sign must never show an invisible enemy's statuses; E R49
   (approved later) says every sign on a hidden enemy stays faint. **Recommended: R49 governs**: faint signs, as its
   badge row is today; nothing new is revealed, since its ghost already shows where it is. WP-20 and WP-21 test
   "faint, never full".
2. **The lab after shipping.** The lab's sheets are the requests' art, but 10 000 lines of it draw looks that will
   then exist in the game, and it must be kept compiling against every later change of the painter.
   **Recommended: delete the lab classes in WP-41** (`*Concepts`, `*ConceptSheets`, `BoardSheets`, `WaveConcepts`,
   `TowerArtGame`), keep the PNGs with the shipped requests, and let `docs/art` (rendered from the game) be the
   living sheets.
3. **The 0.5 ms share for signals.** Bars, badge and pips for 101 enemies are about 300 placements at 2x; as stamps
   they are likely 0.6 to 0.9 ms. B0 will show today's figure. **Recommended: decide at B0; if today's signals are
   already over 0.5 ms, move 0.5 ms from the towers' share** (towers 3.5, signals 1.0), rather than simplify bars
   the reviews just approved.
4. **The node-bought glint's part and colour.** T§3 names a node's slot (Core, Base, Head, Special), but nodes have
   had no slot since tiers replaced slots. **Recommended rule, from data that exists:** a tier's own node glints on
   the footing in Base; a pick or fork on the head in Head; a node that brings a mechanic or an ability on the lamp
   in Special; any other on the body in Core (`NodeBought.Kind`). WP-04 and WP-10 build this unless told otherwise.
5. **A pick that does not change the look.** T§3: "the old head sinks as the new one rises". The frame keeps no
   memory of the tower before the purchase. **Recommended:** when the look changed, the type's base look sinks;
   when only a cue changed, the same head dips and rises once. Exact "before" pictures would need the domain to keep
   a pre-purchase snapshot for a half-second moment.

**Resolved 2026-12-02.** 2: the owner chose to delete the lab in WP-41. 1, 3, 4 and 5 and the planner's own calls (save
format 17, no Breakthrough on an empty tier, 16 M-pixel picture caches, an overlay gathering for casters without a
pose) were taken by the orchestrator under the owner's delegation, as recommended; 3 is settled at B0.

## 9. Amendments during the run (orchestrator)

### A1. SP-2, coats (2026-12-02)

Measured in a scratch harness (101 enemies, 10 looks, every layer on every enemy): at 2x a `Rimmed` blit costs what a
`Skin` blit costs (about 6 µs), the heat blit about 6 µs, two licks about 12 µs, four belt stamps about 3.5 µs an
enemy. The steady state fits the `ENEMIES` share; p99 and first sight do not, for cache reasons. Decided:

- **Heat: 4 steps, keyed on the still pose** (gait 0), never on every gait pose (p99 of the heat blit 34 → 9 µs).
- **Licks: 2 tone steps × 2 wobble phases**, each stamp cropped to the lick, not a square round it.
- **WP-06 (new, foundations, wave 1): kept-picture hardening**, before WP-20 and WP-23 use coats:
  - `Stamps` gets a pixel budget besides its count (licks alone reach 18 M px at 2x keyed by heat step);
  - a stamp painted for the first time counts against the first-sight allowance of D7;
  - the allowance never overshoots: a picture whose estimated cost (its pixel area at that zoom, from the last cost
    per pixel measured) would pass the remaining allowance waits;
  - a missed coated body picture (`Rimmed`, `Heat` and `Lit` are body coats) past the allowance falls back to the
    same pose's `Skin.SOLID` picture, else the nearest kept facing of it; an enemy never vanishes for a frame;
  - coats get their own shelf (`BeingPictures` holds a second `PictureShelf` for coated pictures, 8 M px), so a
    crowd of boon holders never evicts bodies and heads.

### A2. SP-1, zones and the ground (2026-12-02)

- **The zone patch is redrawn nearly every frame** (`KeptPatches.draw` is 97% of `KeptPatches.paint`): a patch holds
  every disc of its kind, so any disc that starts, steps or ends changes its key. The unclipped inset band and a
  4-step shrink save only 10 to 20% (patch for WP-24 to start from: `C:/Users/juras/AppData/Local/Temp/claude/jtd-wt/sp1-partA.patch`).
  Decided for WP-24: **D10 in full is needed**: keep per cluster (a change redraws only its own cluster), the band
  and the stepped shrink, payload still layers kept (`GroundArt.paint` is 10 to 12% live), the piece caps
  (`ON_ZONES` is about 10 ms of pieces). A miss must not allocate a fresh ARGB picture of the patch's size each
  frame: reuse the patch's buffer when its size is unchanged. The fill is the dearest line of a redraw.
- **GROUND_AND_FIELDS on the full board** (5 ms against 2): the ground is already one kept picture per zoom; its
  full-board blit is a floor of about 1.2 to 1.4 ms at 2x (native, never drawn scaled), the Beacon light edges are
  0.3 to 0.5 ms (`RadialGradientPaint` per edge), and the rest is tail that the first-timed family absorbs at the
  frame's start. Decided: the share stays 2 ms and includes the ground's blit; WPs touching this family are judged by
  their A/B delta, not its absolute figure; **WP-16 keeps the light edges as stamps** (one picture per radius step and
  colour). The 16 ms total gate is what binds.

### A3. The signals share (2026-12-02, open question 3)

- WP-28 repainted the signals as kept stamps and measured them at 1.04 ms at 2x on the full board (`--jfr`: about 2% of
  the paint's samples; the figure is some 800 placements a frame, each timed by the family pass). **Decided: signals
  1.0 ms, what stands on zones 1.5 ms**, not the towers' 3.5 the question recommended: towers read about 4 ms in every
  port so far, while what stands on zones read 0.4 ms on the zones loadout at B1. The total stays 16 ms.
- The family pass times every draw, so a family of many cheap draws reads higher than its untimed cost. A share is a
  check on the family pass, never on the untimed 2x paint.

### A4. A zone's ground stays whole to its end (2026-12-02, the owner's request)

- The engine never shrinks a zone, so the stepped shrink showed less ground than pulsed. The board now draws every zone
  at its whole reach until it ends, and what stands on it dies down over its last share (effects request R74).
  `ENDING_STEPS` and `anEndingZoneShrinksInSteps` named above are gone; `aZoneIsDrawnAtItsWholeReachForAsLongAsItWorks`
  holds the drawn disc to the engine's.
