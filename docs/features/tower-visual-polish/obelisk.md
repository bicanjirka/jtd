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
| I | Toll | free | The rune turns white while an enemy holds 5 stacks (`ObeliskWorks:158`); the enemy wears the bell | tier, acts | **add** a bell to the stone, O4; the lit rune, O2 | body, cues |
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
| IV | Knell | pick | At noon a ring to the field's edge, the stone shakes and flares (`ObeliskEffectFrameBuilder:65`, `ObeliskWorks:167`) | explains | redraw; the bell of O4 swings | abilities |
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
- **O4** Tiers: a bell in the stone, a heavier shaft, a broader foot, the four standing stones.

## Lore

All lines fit. Added to `docs/CONTENT.md`, since O4 gives it a bell: Knell.

❔ Its movement between waves (A1): chips and shadow are gone then. The cues' session proposes one.
