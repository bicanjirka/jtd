# 0034. A tower is a painted work, kept in layers; its life is derived in the frame build

- Status: Retired 2026-12-08: one feature's design; `td/ui/tower/CLAUDE.md` and `docs/ARCHITECTURE.md` §5 hold it,
  and a tower's life staying out of the domain applies [0027](0027-the-presentation-times-its-moments.md)
- Date: 2026-12-02
- Amends: [0003](0003-frames-are-described-then-painted.md)

## Context
The tower visual revamp paints towers with the beings' hand (ADR 0033): a footing per tier, a work on it, a head that
aims, lamps, and a life (asleep between waves, waking as one starts, jammed, a node's glint). Its lab bakes aim,
recoil, wake, seconds and rise into one being per frame, 0.7 to 3.0 ms a picture: far over the paint budget for a
board of towers. Gameplay does not branch on whether a tower sleeps, and the tick must not time visuals (ADR 0027).
Seven families and some 1 900 lab lines do not port in one change.

## Decision
- A tower is a `Work` (body, head, front, lamps, anchors), built by a pure `WorkDesign` from a `WorkPose`: only what
  its pictures show (look, tier, stance, the cues bought once, a motion step, stock, panes, tally), nothing that moves
  every frame. Pictures are kept per pose in one `BeingPictures` for every tower.
- It is painted in fixed layers: a shadow stamp; the body, squashed as it lands or rises and sunk as it is sold; the
  head, placed per heading step and slid back and swollen by recoil, sagging when drained; the front; lamps as stamps
  in strength steps; marks of the cues that come and go, as kept beings placed over the head. A toggling cue is a mark
  or a lamp's colour, never a new set of head pictures.
- `TowerWorks` lists one family file per tower (`SniperWorks.designs()`, ...), each a map from its looks to designs.
  A look no family draws yet is painted by its foundation, clamped to Tier III: a bridge that goes once every family is
  ported. A look in two families throws at start-up.
- Every tower shows a `TowerLife` on `TowerSpriteDraw` (wake, drained, blinded, glint and the part it runs over, a
  pick's change of look, whether the next tier is near, wind), which `TowerSpriteFrameBuilder` derives from facts the
  domain stamps with a tick: the wave clock wakes the board as a ripple, a node bought glints. Rise, wake and glint
  run on the tick clock; breath and wind on the wall clock. A sold tower is a `TowerDepartDraw` from
  `TowerRoster.departed`, which the render pulse stamps on the wall clock: a sale is a player's act and reads at once,
  paused or not.
- Amends 0003: a tower is no longer a foundation of lit parts plus a head built per pose; the frame still names only
  the look, tier, pose and life. A toolbar icon of a ported look is its board picture fitted to the tile, not a flat
  mark.
- A board paint opens and closes the towers' pictures with the enemies' in one bracket (`BoardPaint`), so pictures
  first seen in a paint share one allowance.

## Consequences
- A tower seen at a new heading or pose costs one kept picture once; a frame places pictures and stamps only.
- Between the first and the last family's port the board mixes hands; no release is cut in between.
- A cue that toggles often must be listed as toggling, or it multiplies the head's pictures.

## Rejected
- *One picture per lab pose*: recoil and wake steps times headings times cues does not fit the pixel budget at 2x.
- *Painting heads live*: about a millisecond each.
- *A `TowerState` in the domain*: gameplay does not branch on it.
- *New `TowerCue`s for wake and drained*: a cue is held or not; life has progress.
- *Porting every tower in one change*: it does not fit one change's review or one agent's context.
