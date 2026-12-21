# The Burst's visual inventory, with the Stormcaller and the Hexer

One row per node and per thing the tower shows whose verdict changed something; what is not listed was kept or had
shipped. Made for `docs/features/shipped/FEATURE-tower-visual-polish-flat.md`, which holds the rules; the Test column's words are in
`mortar.md`. "Shows today" is what it showed before (main at `bb9bef094`); files are in `td.ui.tower`. An ID such as B3
is settled under "Decided".

## Nodes

| Tier | Node | Kind | Shows today | Test | Verdict | Part |
|---|---|---|---|---|---|---|
| 0, II | Long Throw, II | stat | A longer arm on the onager; nothing on a fork | none | **remove**, B1 | body |
| 0, III | Flint Stones, Hard Stones | stat | A dark or bigger stone, in the cup and in flight; nothing on a fork | none | **remove**, B1 | body, shots |
| I | Stormcaller | pick | A copper coil under a ball of light | apart | redraw | body |
| I | Hexer | pick | A violet glass in brass claws, read as a face | apart | redraw | body |
| I | Arc | ability | Arcs crawl round the ball while the next orb is primed; thin bolts from enemy to enemy | explains | **add** the Arc to the primed orb, **remove** the crawling arcs, B2; redraw the bolts | shots |
| I | Hex of Doom | pick | Glass, wisps and glow in Doom's colour; a painted head that dives in and bites | apart | redraw the glass and the head | cues, abilities |
| II | Wider blast | free | The blast is wider | tier | **add** a bigger cup, ball and glass, B6 | body |
| III | Attack speed | free | Nothing | tier | **add** a thicker winding: skein, coil, claws, B6 | body |
| III | Shockwave | pick | Thin rings down the coil; a beam to every enemy in range | apart | redraw both; **add** a ring to its reach, B12 | body, abilities |
| III | Thunderstrike | pick | A gold rod and a small cloud over the ball; a bolt from the sky | apart | redraw both | body, abilities |
| III | Hex of Backlash | pick | Rose lamps on the claws, rose wisps | apart | keep the claws' colour; **remove** the wisps, B3 | cues |
| III | Choking Hexes | pick | Nothing | apart | **add** claws of its own, B4 | cues |
| IV | Full Bars | free | Two posts with lamps, five candles | tier | **add** two full vessels on both forks, B6 | body |
| IV | Storm Cloud | ability | Shaded puffs over a pale ring; no cast | explains | redraw; **add** the cast, B5 | abilities |
| IV | Effigy | ability | A gold rim and a violet ring; no cast, no doll | explains | redraw; **add** the cast and the doll, B5, B13 | abilities |

## Not a node

| Thing | Shows today | Test | Verdict | Part |
|---|---|---|---|---|
| Gold balls on prongs, posts and horns | From Tier II | none | **remove**, B6 | body |
| Idle motion: arcs, motes, the glass and prongs turning | Awake | none | **remove**, A1; one movement a fork between waves, B8 | cues |
| Collars lit with the Sparks, a mote a Soul | A second count beside the pips | none | **remove**, B3 | cues |
| A spell ready | The ball or glass swells white | acts | redraw in its own hue, not for the Arc, B3 | cues |
| Stone in flight; a spark or soul flying home | The older set; a line and a dot | explains | redraw | shots |

## Findings

- **What the bare Burst shows of its stats, a fork forgets:** three nodes, one drawn only until Tier I.
- **At the fullest set the Stormcaller was a white ball and the Hexer's colour was gone.**
- **The Hexer's orb read as an eyeball,** and its glass as a face.
- **A dead drawing:** the Effigy's doll was drawn nowhere.

## Done with the body

The three works are `OnagerDesign`, `StormcallerDesign` and `HexerDesign`, cut flat; the ball cut in bands they share is
`BurstCut`. The onager keeps its silhouette in eight-sided logs, its stone in the tan it flies in. The Stormcaller is a
coil of its blue round a copper core under a round ball of light; the Hexer a round see-through violet glass on a dark
seat and stem, held by two brass claws. Tier II a bigger cup, ball and glass; Tier III a thicker skein, winding and claws;
Tier IV the gold step and two full vessels by coil and glass. Shockwave adds a pale ring round the coil, Thunderstrike a
pale copper rod beside the ball. A gold lamp at each foot calls for a tier that waits; nothing else glows at rest.

## Done with the cues

A spell full and waiting lights a small steady glow round the ball or the glass in its pip's colour; the ball turns white
and the glass a brighter violet, never mixed with the spell's hue. The first hex curls in the glass as wisps. Choking
Hexes closes the claws, Backlash reddens them. Between waves the onager's arm creaks, the ball floats, a mote circles in
the glass. A cast's hex rises in the glass and drains out over steps; the claws spring open with a shot and settle.

## Done with the shots

The stone is a flat lump that tumbles. The onager throws at once and winds its arm back over the reload, the stone laid
in as it comes down, so it waits cocked and loaded. The Stormcaller's ball draws in over the end of its reload, lets go
in a white flash larger than rest and settles. An Arc forks the orb's tail; its jumps are flat jagged bands with a white
heart, stopping at the bodies' outlines, which the Shockwave's and the Storm Cloud's bolts share. The Hexer's orb is a
violet ball in three tones. A spark or soul flies home small, in its fork's mid tone, a spark's tail zigzag and a soul's
curling.

## Done with the abilities

Both clouds are one flat storm cut (`StormCloudArt`): heads over a level base, a different set of heads for each seed,
lit beneath as it strikes, breaking up as it goes. The Thunderstrike's storm hangs 3 cells up, wider than a Storm Cloud;
its bolt strikes twice, narrows and goes as one picture, and a flash shrinks and a ring runs out where it lands; the
rod's tip lights as it casts. The Storm Cloud builds up over its blue ring, under the bars and pips, a little
see-through between strikes. A Shockwave runs one ring out to its reach. The Effigy's glass flares gold, its ring is
gold, and a gold poppet with two pins is pinned to the front of the bound enemy. The Doom's head is cut flat, rises out
of the rim, opens round its enemy and snaps shut, its jaw's edge lit violet; a stronger Doom flashes bigger.

## Wrap-up

A Fable review of the whole tower gave twelve findings; the owner took ten, now in the sections above, and left two in
`TODO.md`: "The Hexer's picks are told apart by colour alone" and "The Stormcaller reads as a light bulb". An enemy
caster's strike at blinded towers is still the old stamped bolt, also in `TODO.md`. The harness with `--full` passed
before the review's fixes (paint p50 at 2x at 85 % of its limit) and after them (95 %, on a machine that read up to 1.17
times slow while another session rendered); the short runs were no slower than the base.

## Decided

By the requester on 2026-12-20. A1 to A3 are every tower's, in the feature doc's "Decisions made".

- **B1** Long Throw, Flint Stones and Hard Stones show nothing.
- **B2** A primed Arc shows on the orb in flight, not round the ball. Changes a shipped look.
- **B3** The pips alone count Sparks and Souls; a ready spell lights the ball or the glass in its own hue.
- **B4** Choking Hexes closes the claws over the glass, as Backlash colours them.
- **B5** The tower casts a Storm Cloud and an Effigy as it casts the rest.
- **B6** Tiers: bigger cup, ball and glass; a thicker winding; two full vessels on both forks. The gold balls go.
- **B7** The Hexer's orb loses its ring. Changes a shipped look.

On 2026-12-21:

- **B8** Between waves the Stormcaller's ball floats; a mote circles in the Hexer's glass.
- **B9** The Hexer's glass is a round see-through ball with the magic inside it.
- **B10** The Hexer's orb is a smaller ball in three tones with a narrower tail. Changes a shipped look.
- **B11** The Shockwave's and the Storm Cloud's bolts take the Arc's jump.
- **B12** A Shockwave also runs one ring over the ground out to the tower's reach.
- **B13** The Effigy's ring is in its gold, and a pinned doll shows the binding.
- **B14** The Doom's head is cut flat. Changes a look board clarity had not yet redrawn.
- **B15** From the wrap-up's review: the ball and the glass keep their own colour when ready, the hue in the glow; a cast
  rises and drains; the ball draws in and flashes; the onager winds back loaded; the Effigy's doll is a poppet pinned to
  its enemy; the Storm Cloud sits over its blue ring under the signals and builds up; the storm cut varies and breaks
  up; the rod stands beside the ball; the glass sits in a dark seat; sparks and souls fly home small in their forks'
  languages.

## Lore

The three lines fit. Added to `docs/CONTENT.md`, for looks that had none: Shockwave, Thunderstrike, Storm Cloud, the three
hexes, Choking Hexes and Effigy.
