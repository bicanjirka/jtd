# `td.ui.enemy`

- `EnemySprites` alone paints a body, from its `EnemyLooks.Form`: a new part goes into the kept picture, never
  painted live. What changes with every step is a function of the body's place, never of a clock; whatever sits on a
  body's top follows `EnemySprites.lift`.
- `EnemyEffects` alone paints what an effect draws on an enemy, one draw record per effect.
- A bar under an enemy is a row in `EnemyBarsFrameBuilder.bars` and a colour in `EnemyLooks.barColor`, with no
  drawing of its own beyond the `BarMark` past its end.
- An effect kind's look: a `MarkerLook` (its case in `EnemyFrameBuilder.markerLookFor`, its row in
  `td.ui.paint.MarkerLooks`) if it has a picture of its own, else at most one dot by `EnemyFrameBuilder.dotFor`, which
  says only its group (the Info pane says which effect); its icon a row in `td.ui.paint.EffectPictograms`.
