# `td.ui`

- No gameplay logic here: the UI shows what the engine decided and turns input into requests.
- Public is what another package uses, nothing more. A class with one consumer goes beside it.
- A class that builds a frame or a sheet's text is named to match its package's AWT-free file pattern in the import
  map (`*FrameBuilder`, `*Text`, ...).

## Frames

- Frames are built on the `game-loop` thread (`BoardRenderer.buildFrame`); the EDT only paints a published one. Don't
  move frame building onto the EDT.
- One frame builder per domain type, dispatching through that type's visitor, or the sealed `Projectile`'s switch.
- A builder and the painter of what it describes meet in `td.ui.render` records. What both read (a shape's reach, an
  anchor, a count) lives in an AWT-free table both read: a `td.ui.render` record's constant, a family's `*Poses`,
  `TowerAnchors`, `ZonePieces`, `IceShape`. A builder never names a painting class (Checkstyle), and a painter never
  calls a builder.
- A new visual joins its family's sealed record (`EnemyOverlayDraw`, `TowerEffectDraw`), never a new `RenderFrame`
  list. What belongs to a tower is added at its foot, right after it; what belongs to an enemy at its body's
  `row()`, so the larger of two on one row is the nearer whole; what has a place of its own, there.
- Draw records carry progress, never stored animation state. The frame build keeps five things from frame to frame,
  `BoardLightClock` (its Javadoc says why), `DamageNumbers` (ADR 0040), `BoardDarkClock` (ADR 0042), `AimLockClock` (ADR 0056) and `WindClock` (ADR 0063); nothing else
  joins them without an ADR. What only the installed level decides (its lanes' courses, its walls, its ground's sign round by round) is no such thing: it is
  made once per `LoadedLevel` in `LaneSketch`, never again per frame. How long a moment is drawn is a `MomentLength` step here, never a constant in the domain (ADR 0027). A query the frame build
  makes for every kind of every enemy takes its window, so it builds no answer outside it.
- Frame builders and per-frame sheet texts read an `Optional` with `isPresent()`/`get()` on purpose: a lambda there
  allocates every frame, against the harness's allocation budget. A time since something, in a frame build, is a
  negative number when that moment never came.

## Two clocks

- The tick clock (`gameTime`, and `interpolationAlpha` between the last two ticks) for what per-tick state backs (a
  position, a heading) and for a moment, which reports an event (a shot, a reload, a rise, a burst); it respects
  pause and fast-forward. No tick runs through a boss's turn into a phase, which is drawn by its own share
  (`MobPhase.turnShare`) and lasts as `TurnLengths` says.
- A rare moment on the tick clock that must not be missed in a fast game (a boss's fall) joins `ShowLengths.SlowMoments`,
  which slows the loop to normal speed for it (ADR 0064).
- The wall clock (`animationSeconds`) only for idle life (a light, a scan, path chevrons, emissions), for the
  answer to a player's act that must read while paused (a sale), and for damage numbers, which live in screen time at
  every speed (ADR 0040); it keeps running while paused.

## Painting

- A look that is drawn or redrawn follows `docs/UI.md`, "The flat style", and is made and reviewed as the
  `jtd-visual-polish` skill says, a whole tower as `jtd-visual-polish-of-tower` says, the enemies family by family as
  `jtd-visual-polish-of-enemy` says.
- Every colour, shape and stroke of board content is keyed by a role, never by a domain type: its row in its role's
  table (`EnemyBeings`, `TowerLooks`, `MarkerLooks`, `ZoneLooks`, `EffectLooks`). `Palette` holds only interface tones.
  Before choosing a colour, read `docs/UI.md`.
- The ways a look is made fast are listed in the `jtd-visual-polish` skill, "How a look is made fast"; a figure
  slower than the base is fixed, or accepted by the owner as the price of a look.
- Painting is gated in the performance harness: what many things draw alike every frame is a kept picture (`Stamps`,
  `Glows`, `KeptPatches`, a `BeingPictures`), keyed by everything its drawing reads, the level's `SceneLight`
  included. Only what moves is filled live.
- A shot, blast or flame on the tick clock stands still in every frame of a boss's turn and of a pause. One that costs
  more than a placed picture paints through `StillPictures`, within a box that holds its widest glow too.
- What a painter keeps from paint to paint is a `KeptPictures.Part` of the store its owner paints through (ADR 0038),
  never a static: reach it with `KeptPictures.current()` inside the paint. A static holds only what never changes, or
  a concurrent memo of a pure function the frame build reads too (`TowerWorks`), allowed by name in Checkstyle's `staticState`. A new way into the board's art from
  a panel paints through a `GlyphPainter`, which holds a store: one per component built once, and a tooltip
  or a popup the tooltip layer's (`TooltipLayer.glyphs()`), never one of its own, whose pictures would start cold at
  every open.
- A loop that paints the board frame after frame paints through `Java2DFrameRenderer.paintBoard`, so pictures seen for
  the first time, enemies', towers' and stamps, share one allowance (`FirstSightAllowance`); a still render
  (`paint`) opens none.
- A live stroke or size is a share of `scale`, never a pixel constant: the art sheets paint at a scale of 1.
- After a change to a look, render the art sheets in `docs/art` again and explain every sheet that changed.
