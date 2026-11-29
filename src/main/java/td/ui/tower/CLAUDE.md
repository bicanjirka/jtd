# `td.ui.tower`

- A tower's look: its `*Foundation` (named in its `TowerFoundations` row) and `*EffectFrameBuilder` here, its rows
  in `td.ui.render.TowerLook`, `TowerIcons`, `td.ui.paint.TowerLooks`, `td.ui.paint.TowerTermPictograms` and
  `td.ui.upgrade.UpgradeTreePlans`.
- `TowerSprites` alone paints a tower. What it holds or is doing reaches its picture only through its `TowerPose`,
  built in its visit method in `TowerSpriteFrameBuilder`: a new cue is a `TowerCue` constant, an identity a
  `TowerLook` row; never a new draw record, a field on `TowerSpriteDraw` or a painter branch for one tower.
- Of a tower's own picture only its idle lights (`TowerLightArt`), a tier's rise and a placed tower settling are
  painted live; what moves round it (the nest, birds, a flame, a casing, steam) is a `TowerEffectDraw`.
- A zone is a patch (`ZoneFrameBuilder`), not an enemy overlay or a tower effect; what stands on it is a scene draw
  of its own at its foot.
- How high a lobbed shot is drawn comes from the one arc in `ProjectileFrameBuilder`, never from the shot or its
  tower.
