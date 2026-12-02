# `td.ui.tower`

- A tower is a painted work (ADR 0034): a pure `WorkDesign` builds a `Work` (body, head, front, lamps, anchors) from a
  `WorkPose`, and `WorkSprites` paints it from kept pictures in fixed layers. A look's family is one `*Works` file
  (`SniperWorks`, `BurstWorks`, ...) whose `designs()` maps its `TowerLook`s to designs; `TowerWorks` lists the
  families, one line each, and a look in two throws at start-up.
- A look no family draws yet is painted by its `*Foundation` through `TowerFoundations`, clamped to Tier III: the
  bridge, which goes once every family is ported. `TowerSprites`, `TowerAnchors` and `TowerIcons` dispatch on
  `TowerWorks.designOf`; nothing else asks which hand draws a look.
- A look also has its `*EffectFrameBuilder` here, its rows in `td.ui.render.TowerLook`, `td.ui.paint.TowerLooks`,
  `td.ui.paint.TowerTermPictograms` and `td.ui.upgrade.UpgradeTreePlans`.
- A `WorkPose` holds only what a picture shows: look, tier, stance, the cues bought once, a family's motion step,
  stock, panes, tally. What moves every frame (recoil, flash, wake between stances, a shake, a cue that comes and goes
  with the fight) never enters it: it is a placement, a mark from `dressed`, or a lamp's strength. A cue that toggles
  goes in `WorkPose`'s toggling set.
- What a tower holds or is doing reaches its picture only through its `TowerPose`, built in its own `poseOf` in
  `TowerSpriteFrameBuilder` (its look in its own `kindLookOf`, sent on by its visit method): a new cue is a `TowerCue`
  constant, an identity a `TowerLook` row. What every tower shows (awake, jammed, a glint, a pick's change) is
  `TowerLife`; never a field for one tower on `TowerSpriteDraw`, a new draw record, or a painter branch for one tower.
- Life is derived in the frame build from facts the domain stamps with a tick: wake, rise, glint and departure run on
  the tick clock over `MomentLength` windows; lamp breath, wind and a frenzied shake on the wall clock.
- Every kept picture of a work comes from `WorkSprites`' one `BeingPictures`; a board paint opens and closes it with
  the enemies' through `td.ui.board.BoardPaint`. A lamp is a `LampArt` stamp, in strength steps, never a gradient
  per frame.
- What moves round a tower (a nest, birds, a flame, a casing, a beam) is a `TowerEffectDraw`, placed by
  `TowerAnchors`, which reads a work's anchors.
- A zone is a patch (`ZoneFrameBuilder`), not an enemy overlay or a tower effect; what stands on it is a scene draw
  of its own at its foot.
- How high a lobbed shot is drawn comes from the one arc in `ProjectileFrameBuilder`, never from the shot or its
  tower.

## Porting a family

1. Fill its `*Works.designs()` with one `WorkDesign` per look. `built(pose)` lays `WorkFooting.lay` first, then the
   work; it returns `Work.of(body, anchors, WorkFooting.footprint(tier))`, `withHead` for what aims (its facings),
   `withFront`, `withLamps`. Grow Tiers I-III taller and Tier IV thicker (`pose.tall()`, `pose.great()`).
2. Override `stepOf` for a motion drawn in a few kept steps, and `dressed` for the marks and lamps of its toggling
   cues; keep each mark one stable instance per kind and variant.
3. In `TowerSpriteFrameBuilder`, its `poseOf` sets the cues, beat, stacks, tally; its `*EffectFrameBuilder` places by
   `TowerAnchors`.
4. Delete its `*Foundation`, its `TowerFoundations` row and what only they used, in the same commit.
