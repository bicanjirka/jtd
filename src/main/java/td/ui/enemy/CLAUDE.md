# `td.ui.enemy`

- Every look is a painted being, and `EnemySprites` alone paints one, through the `td.ui.being.BeingPictures`
  `BeingSprites` keeps in the painter's `KeptPictures`; `BeingSprites` only maps a pose to its art and gait. A new part goes into the kept picture,
  never painted live; a new kind of mass goes into `td.ui.being.BeingSketch`. What changes with every step is a function of the distance
  walked (`EnemyBodyDraw.walked`), never of a clock. What lies over a body takes its outline from
  `EnemySprites.silhouette`, what shows through it from `EnemySprites.skeleton`, what is centred on it or stacked above
  it from `EnemyLooks.extent`.
- A being is drawn by its family's file (`HostSoldierBeings`, `HiveBeings`, ...): one entry in its `designs()` map
  and one design method. `EnemyBeings` lists the families once; a look drawn by none or by two throws at start-up.
- A design is a pure function of its `BeingPose` (rank, stride, cast wind-up, death): no clock, no random, no state.
  It is drawn in body radii round its ground centre facing `+x`, sized so the body radius (`BodyArchetype`) is what
  is seen. Every pose it draws differently is another set of kept pictures (32 facings each): what a rank, stride or
  cast changes must be visible, and a pose it draws alike must build an equal `Being`. What spins, swings or pulses is
  a part moving within the stride, never a turn or size of the whole body.
- A being dies by its material (stones apart, a soft body sinking, wings fading), within its own pose: no live
  drawing.
- What an effect draws on an enemy is built by the frame builder of its place (`SignPlace.of`) and painted by that
  place's art, one draw record per effect.
- A bar under an enemy is a row in `EnemyBarsFrameBuilder.bars` and a colour in `EnemyLooks.barColor`, with no
  drawing of its own beyond the `BarMark` past its end.
- An effect kind's look: its place in `SignPlace.of`, its case in `EnemyFrameBuilder.markerLookFor`, its row in
  `td.ui.paint.MarkerLooks` and its icon a row in `td.ui.paint.EffectPictograms`. A kind on the belt also takes its
  place in `SignBelt`'s order and its silhouette in `td.ui.paint.SignShapes`; which signs show, in what order, dimmed or
  piled, is `SignBelt`'s, decided in the frame build; symbols or beads at a zoom is `BeltDetail`'s, decided by the painter.
