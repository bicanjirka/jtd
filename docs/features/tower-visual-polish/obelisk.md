# The Obelisk's visual inventory

Made for `docs/features/FEATURE-tower-visual-polish.md`, which holds the rules. The Test column's words are in
`mortar.md`. "Shows today" is main at `bb9bef094`; files without a path are in `td.ui.tower`. An ID such as O3 is settled
under "Decided".

## Nodes

| Tier | Node | Kind | Shows today | Test | Verdict | Part |
|---|---|---|---|---|---|---|
| 0 | The field | free | A faint patch with a thin rim, at its true radius (`ZoneFrameBuilder:92`) | explains | redraw with its siblings | grounds |
| 0, III | Wide Field, II | stat | A wider field | explains | keep | |
| 0 | Hum | stat | Nothing | none | keep | |
| I | Toll | free | The rune turns white while an enemy holds 5 stacks (`ObeliskWorks:158`); the enemy wears the bell | tier, acts | **add** grooves round the crown, O7; the lit rune and grooves, O2 | body, cues |
| I | Sundial | ability | The shadow in its band of light (`ObeliskGroundArt:57`); the chips line up with it (`ObeliskWorks:186`); a ring on whom it hits | acts | redraw the shadow and the hit; **remove** the chips' line, O1 | grounds, cues |
| I | Hush | ability | A bright violet line with runes inside the field's edge (`WardLineArt:191`) | apart | redraw quieter: the loudest lasting line on the board | grounds |
| I | Quick Toll, Deep Pull | stat | Nothing | none | keep | |
| II | +5 damage a second | free | Nothing | tier | **add** a heavier shaft, O4 | body |
| II | Rune of Stillness | pick | Its glyph; a strong blue field; motes drifting in; the chips snap inward (`ObeliskWorks:183`, `ZonePieces:287`) | apart | keep glyph and colour; **remove** motes and snap, O1 | cues, grounds |
| II | Rune of Ages | pick | Its glyph; a tan field twice as strong; three pale lumps in it (`ZonePieces:285`) | apart | keep glyph and colour; **remove** the lumps, O1 | cues, grounds |
| II | Rune of Shadow | pick | Its glyph, dark on dark; a violet field near the plain one's | apart | redraw both so that they tell | cues, grounds |
| III | +10% drag | free | Nothing | tier | **add** a broader foot sunk into the slab, O4 | body |
| III | Moon Shadow | ability | A second, cold blue shadow opposite (`ObeliskEffectFrameBuilder:76`) | acts | redraw with the first | grounds |
| IV | Slow Fade | free | Four standing stones at the corners (`ObeliskWorks:250`) | tier | keep as its part; redraw | body |
| IV | Knell | pick | At noon a ring to the field's edge, the stone shakes and flares (`ObeliskEffectFrameBuilder:65`, `ObeliskWorks:167`) | explains | redraw; the grooves of O7 ring with it | abilities |
| IV | Deep Toll | pick | A rosier glow while an enemy holds more than 5 (`ObeliskWorks:157`) | apart | the lit rune, O2 | cues |
| IV | Yesterday | ability | Seven notches at the foot (`TowerGaugeArt:130`); on the seventh turn the shadow only turns the other way | acts | keep the notches; **add** a colour to the shadow while it runs back, O3 | grounds |

## Not a node

| Thing | Shows today | Test | Verdict | Part |
|---|---|---|---|---|
| Footing | The shared ladder | tier | keep | |
| Body | A leaning grey slab on a grey slab, the weakest of the seven at true size | | redraw flat in the Obelisk's violet-grey | body |
| Loose chips | One to five; they circle and bob while a wave is out (`ObeliskWorks:196`) | none | **remove**, O1 | body |
| The rune's light | A light climbs it every 2.4 s, the glow breathes (`ObeliskWorks:161`) | none | **remove**, A1 | cues |
| The shadow between waves | Turns on though no enemy is out | none | **remove**: it fades until the next wave, O3 | grounds |
| The field between waves | Still | explains | keep | |
| Several fields | Those of one rune join into one outline | | keep | |
| Shots | None | | no part but the shadow's hit | |

## Findings

- **Each rune is a glyph and a field's colour; around that, one has two motions, one has lumps, one nothing.**
- **Stillness's field is several times stronger than the others',** and the lumps of Ages look like bread.
- **The stone is lit white for "full Toll" and rosy for "past it":** two lights for one thing, the second never for a
  Knell's stone.
- The shadow's band is made of visible stripes; its dark middle is the darkest lasting thing on the board.
- In a block of seven the shadows hide more of the board than the stones.

## Decided

By the requester on 2026-12-20. A1 to A3 are every tower's, in the feature doc's "Decisions made".

- **O1** Nothing floats or drifts: the chips, the motes, the lumps and the snap go. The three runes differ by glyph and
  field alone, all fields equally strong.
- **O2** The rune on the stone is dark, and lights while an enemy near it holds all the Toll the stone can give: 5, with Deep
  Toll 10.
- **O3** The shadow fades between waves, and wears a colour of its own while Yesterday turns it back.
- **O4** Tiers: a bell in the stone (grooves since O7), a heavier shaft, a broader foot, the four standing stones.

By the requester on 2026-12-21, in the body's drafts:

- **O5** The stone is a round menhir: old, mystic, its rune the thing the eye goes to; the lore stays. Broad to the front,
  rounded over the top, a little worn and leaning. Turned down: rounder and rougher; slimmer and taller.
- **O6** The rune is cut dark, a groove with a lit lip, and lights only while full Toll is held (O2 stands). Turned down:
  light ink always; a faint glow always.
- **O7** No bell: the Beacon has one, and the Aerie dropped its own. Tier I cuts two grooves round the crown, as if the
  stone had rung; the cues light them with the rune at full Toll. Turned down: a bell on a peg, in a notch or in a hole
  (it read as an eye over the rune); tally notches under the rune.

## Lore

All lines fit. Added to `docs/CONTENT.md`: Knell, whose stone rings; without a bell (O7) the grooves round the crown are what rings.

- **A1** (the requester, 2026-12-21, in the cues): between waves the stone's own shadow tells the hour, turning round it
  once in a while as a sundial's would, one sun for every stone, laid down the steps of its footing; it grows in as the
  wave's end settles and is gone in a fight. Turned down: a gleam down the rune; grit falling from the grooves; nothing.

## Done with the body

On branch `polish-obelisk`, worktree `C:/Users/juras/AppData/Local/Temp/claude/obelisk/work`; beside it `before`, the commit
`746da0f0a`, and `old/` and `new/` with the sheets. The stone is `MenhirCut`, its rune a kept mark from `ObeliskWorks`.

- O5: a menhir of eight worn faces, broad to the front, leaning left, its top sloping down to the right over a blunt
  crown; a dark rim on the slab parts it from the footing. The chips, the climbing light and the idle glow are gone (O1,
  A1).
- O6: the rune is a dark groove with a lit lip, filling the broad face: the plain arrow; Stillness four strokes round a
  still point; Ages three off-centre rings, as a tree's; Shadow an eclipse's crescent (a full disc, redrawn in the
  wrap-up, read as an eye under Tier IV's grooves). It lies over the stone as a
  kept mark, since a short low stroke in the stone's own picture sorted behind the face it is cut into.
- O4, O7: Tier I two grooves round the crown, Tier II a heavier stone, Tier III its foot flared into the slab, Tier IV
  four small stones in a loose circle, two at the sides and two behind.
- **Shared:** `BeingPainter.bounds` holds a picture's marks, so a picture of marks alone is no longer cut to nothing.
- **Reviewed** by Opus in three rounds: a bullet, a throne with arms and ears, an eye, a grave's cross and a face were
  found and redrawn.
- **Weakest:** the stone is still a straight-sided prism under a sloped cap, which can read as a hood at Tier IV; Tier
  IV is no taller than III, its boulders and gold step carry it; at 1x Tier I's grooves barely show; Stillness reads
  somewhat as an "X".
- **Left to the cues:** the rune and the grooves lit at full Toll, 5 or with Deep Toll 10 (O2, O7), in one light, so
  `TowerCue.DEEP_TOLL` goes; the movement between waves (A1); the Sundial's chips' line is gone with the chips.

## Done with the cues

- **The Toll light:** one light, while an enemy in the field holds all the Toll the stone can give (5, or 10 with Deep
  Toll): the rune and the grooves turn a pale violet over the stone. `TowerCue.DEEP_TOLL` and the rosier glow are gone;
  the lit grooves are narrower than the cut ones, so the two stay two.
- **Between waves (A1):** `ObeliskWorks.hourShadow`, a kept mark a step of its turn and a length, shared by every stone
  of a tier; `WorkFooting.treads` says what a line out from the middle crosses of the steps.
- **Weakest:** the hour shadow is faint at 1x on the lightest slabs and hides behind the stone a third of its turn; at
  Tiers III and IV the flare leaves it only the lower steps.

## Done with the grounds

- **The fields:** one family, each a flat patch at its true radius with its rim, all equally strong (O1): the plain
  stone's grey violet, Stillness blue, Ages tan, Shadow a dusk violet of its own. The Stillness well and motes and the
  Ages chips are gone, and with them the fields' pool and the pieces' inward motion, which nothing else used.
- **Hush:** a hairline at half strength with small flat runes, no halo and no glow.
- **The Sundial and the Moon:** each band one flat lit wedge with the stone's shadow down its middle, fading only along
  its length; no stripes, its shadowed middle half as dark as the floor it lies on, so that several stones' bands don't
  wall off a lane. It fades as the wave's end
  settles the stone (O3) and comes back with the next; while Yesterday turns the sun back, sun and moon both take
  Yesterday's dawn pink, crossing over at the day's ends, and the days' notches turn pink with them.
- **Left as it was:** the ring where the shadow strikes; filmed in the wrap-up on walkers in the field, where it reads.
- **Weakest:** the plain field is the faintest of the four on the darkest floors.

## Done with the abilities

- **Knell:** as it rings, the grooves round the crown light and die down in steps over the knell while the stone shakes
  and its rune flares; a pale band of three close lines in the lit rune's light runs out to the field's edge, with two
  fainter ripples behind it (O7, O4).
- **Reviewed** with the cues and grounds by Opus: the ring too thin, Yesterday's colour swapping in a frame and the
  hour shadow too faint blocked, and were redrawn; the Sundial's middle darkened, Yesterday's rose turned pink, apart
  from the path's salmon, and the lit rune more violet.
- **Weakest:** the days' notches still turn pink at once; the hour shadow is small at 1x.

## Done with the wrap-up

- **Reviewed** as a whole tower by Fable. Blocking, and redrawn:
  - the Knell's ripples, navy on a navy floor, became the pale band above, and its grooves fade out in steps;
  - the Sundial's middle was again the darkest lasting thing on the board, and is now half as dark;
  - the hour shadow beaded where its tread pieces overlapped and was lost at Tier IV: its pieces now meet edge to edge,
    each the step it lies on darkened, from the stone's foot out over the flare, at twice as many steps a turn;
  - the strike was never filmed: filmed, kept;
  - the Shadow rune read as a hooded head with one eye: now a crescent.
- **To `TODO.md`:** what the review found that blocks nothing (the Obelisk's entry there).
