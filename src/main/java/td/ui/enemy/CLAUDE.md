# `td.ui.enemy`

- Every look is a painted being, and `EnemySprites` alone paints one, through the `td.ui.being.BeingPictures`
  `BeingSprites` keeps in the painter's `KeptPictures`; `BeingSprites` only maps a pose to its art and gait. A new part goes into the kept picture,
  never painted live; a new kind of mass goes into `td.ui.being.BeingSketch`. What changes with every step is a function of the distance
  walked (`EnemyBodyDraw.walked`), never of a clock. What lies over a body takes its outline from
  `EnemySprites.silhouette`, what shows through it from `EnemySprites.skeleton`, what is centred on it or stacked above
  it from `EnemyExtents.of`. A look whose ranks grow out of one body (`EnemyBodyLooks.growsOnOneBody`)
  has its Grunt's extent at every rank: what a rank grows moves no bar, sign or aim.
- A being is drawn by its family's file (`HostSoldierBeings`, `HiveBeings`, ...): one entry in its `designs()` map
  and one design method. `EnemyBeings` lists the families once; a look drawn by none or by two throws at start-up.
- A design is a pure function of its `BeingPose` (rank, the affix it shows, stride, cast wind-up, death): no clock, no random, no state.
  It is drawn in body radii round its ground centre facing `+x`, sized so the body radius (`BodyArchetype`) is what
  is seen. Every pose it draws differently is another set of kept pictures (32 facings each): what a rank, affix, stride or
  cast changes must be visible, and a pose it draws alike must build an equal `Being`. What spins, swings or pulses is
  a part moving within the stride, never a turn or size of the whole body; what repeats within a stride reads
  `BeingPose.phase`, so its poses come out equal. An affix lies on a body only through `AffixLooks`.
- A being dies by its material (stones apart, a soft body sinking, wings fading), within its own pose: no live
  drawing. A boss may fall in its frame builder's `fallen` draws instead, its being drawing nothing once it dies.
- What an effect draws on an enemy is built by the frame builder of its place (`SignPlace.of`) and painted by that
  place's art, one draw record per effect.
- A bar is a row in `EnemyBarsFrameBuilder.bars` and a colour in `EnemyLooks.barColor`; what may be drawn on it is its
  `BarMark`, its notches, its seal, its Doom, where a turn of time brings it back to and the phase dots beside a boss's
  health bar, each a component of `EnemyBarsDraw`.
- An effect kind's look: its place in `SignPlace.of`, its case in `EffectMarkerLooks.of`, its row in
  `td.ui.paint.MarkerLooks` and its icon a row in `td.ui.paint.EffectPictograms`. A kind on the belt also takes its
  place in `SignBelt`'s order and its silhouette in `td.ui.paint.SignShapes`; which signs show, in what order, dimmed or
  piled, is `SignBelt`'s, decided in the frame build; the room its neighbours leave
  it is measured there too (`EnemyBeltDraw.clears`), and symbols or beads is the painter's, which knows the zoom.

## Adding a boss's drawing

1. Its look: a constant in `EnemyLook`, its body's row in `EnemyBodyLooks` and its place in its `bosses()`, its
   lights, its dark and what breaks off it in `td.ui.paint.BossLooks` (a boss's without a row throws at start-up). A
   tone its art alone paints stays in that art; one its being wears too is the being's, read from there.
2. Its being: `<Name>Being`, entered in `EnemyBeings`. The body it wears is a number: `BossPoses` where phase and
   wear say it, else a `<Name>Poses` packed by `PoseNumber`, which `<Name>FrameBuilder.wears` sends and the being
   reads back. A limb's bones are placed by the method that draws it, from the same numbers.
3. What is round it: draw records under a sealed `<Name>BossDraw` in `td.ui.render`, each saying its `drawHeight`;
   `<Name>FrameBuilder`, a `BossBody` entered in `BossFrameBuilder.BODIES`; `<Name>Art.paintOf`, a case in `BossArt` (a type's boss) or `FinaleArt` (a level's own, whose draw extends `FinaleBossDraw`).
   A helper both read is AWT-free and named in the lists of `checkstyle.xml` and `checkstyle-imports.xml`.
4. Its light and the moments of its fight: a `<Name>Aura`, entered in `BossAura.OF`, cut from its own matter. What lies
   still in its light is drawn once and kept (`lying`); only small things stir in it every frame. A moment its own
   effects already tell draws nothing.
5. Before drawing anew: `PaneRing`, `BossShapes`, `td.ui.paint.FlatShapes`, `Noise`, `Glows`, and `MarkerLooks.light`
   or `dye` for what an effect colours.
6. It sizes everything by `cell` or `scale`, takes its light from `BossLooks`, and keeps as a `KeptPictures.Part` or
   `Stamps` whatever covers much of the board and does not change each frame.
7. Fire, a shield's egg and status signs cover a boss's body, so a phase shows round it too: in the ground, its light
   and its bar, not on the body alone.
8. In a phase of its own a boss may lay a flat fill over the board, if its fight alone keeps the budget
   (`td.PerformanceHarness boss=<id>`). Never a kept picture as large as the board, and never a dark of its
   own: the board's mood is the only one (ADR 0042). A board-wide light brightens at most once a second, so it never
   flashes.
