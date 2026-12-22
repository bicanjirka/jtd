# `td.ui.tower`

- A tower is a painted work: a pure `WorkDesign` builds a `Work` (body, head, front, lamps, anchors) from a
  `WorkPose`, and `WorkSprites` paints it from kept pictures in fixed layers. A look's family is one `*Works` file
  (`SniperWorks`, `BurstWorks`, ...) whose `designs()` maps its `TowerLook`s to designs; `TowerWorks` lists the
  families, one line each, and a look drawn by none or by two throws at start-up.
- A look also has its `*EffectFrameBuilder` here, its rows in `td.ui.render.TowerLook`, `td.ui.paint.TowerLooks`, `td.ui.paint.TowerMarks` (what its buy tile and Info pane show),
  `td.ui.paint.TowerTermPictograms` and `td.ui.upgrade.UpgradeTreePlans`.
- A `WorkPose` holds only what a picture shows: look, tier, stance, the cues bought once, a family's motion step,
  stock, panes, tally. What moves every frame (recoil, flash, wake between stances, a shake, a cue that comes and goes
  with the fight) never enters it: it is a placement, a mark from `dressed`, or a lamp's strength. A cue that toggles
  goes in `WorkPose`'s toggling set.
- What a tower holds or is doing reaches its picture only through its `TowerPose`, built in its family's `*Poses`
  (`SniperPoses`, `BurstPoses`, ...) from `TowerPose.holding` and the `with` copies (its look in its own `kindLookOf` in
  `TowerBodyLooks`, both sent on by `TowerSpriteFrameBuilder`'s visit method): a new cue is a `TowerCue` constant, an
  identity a `TowerLook` row. What every tower shows (awake, jammed, a glint, a pick's change) is
  `TowerLife`; never a field for one tower on `TowerSpriteDraw`, a new draw record, or a painter branch for one tower.
- Life is derived in the frame build from facts the domain stamps with a tick, never a state the domain keeps
  (gameplay never branches on it): wake, rise and glint run on the tick clock over `MomentLength` windows; lamp
  breath, wind, a frenzied shake and a sold tower's sinking on the wall clock.
- Every kept picture of a work comes from the `BeingPictures` `WorkSprites` keeps in the painter's `KeptPictures`; a
  board paint draws first sights from one allowance with the enemies'. A lamp is a `LampArt` stamp, in strength
  steps, never a gradient per frame.
- What moves round a tower (birds, a flame, a casing, a beam) is a `TowerEffectDraw`, placed by
  `TowerAnchors`, which reads a work's anchors.
- A zone is a patch (`ZoneFrameBuilder`), not an enemy overlay or a tower effect; what stands on it is a scene draw
  of its own at its foot.
- How high a lobbed shot is drawn comes from the one arc in `ProjectileFrameBuilder`, never from the shot or its
  tower.

## Drawing a look

1. Fill its family's `*Works.designs()` with one `WorkDesign` per look. `built(pose)` lays `WorkFooting.lay` first, then the
   work; it returns `Work.of(body, anchors, WorkFooting.footprint(tier))`, `withHead` for what aims (its facings),
   `withFront`, `withLamps`. Grow Tiers I-III taller and Tier IV thicker (`pose.tall()`, `pose.great()`); only a body
   that is one plain stone, with nothing else to tell its tier by, grows taller at Tier IV too. A flat body is
   cut with `WorkCut`; a head's bars are `steadyBar` and a face that points down the aim is a `cap`: both keep their tones, or
   they flicker as the head turns. What lies on a long part of a head is laid in lengths as short as its own.
2. Override `stepOf` for a motion drawn in a few kept steps, and `dressed` for the marks and lamps of its toggling
   cues; keep each mark one stable instance per kind and variant in a `WorkMarks`. A body with no light of its own takes
   `Lamp.call`, dark until a tier waits to be bought. Wood and iron are `WorkMaterials`.
3. In its family's `*Poses`, `poseOf` sets the cues, beat, stacks, tally; its `*EffectFrameBuilder` places by
   `TowerAnchors`.
