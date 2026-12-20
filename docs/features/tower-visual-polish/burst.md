# The Burst's visual inventory, with the Stormcaller and the Hexer

Made for `docs/features/FEATURE-tower-visual-polish.md`, which holds the rules. The Test column's words are in
`mortar.md`. "Shows today" is main at `bb9bef094`; files without a path are in `td.ui.tower`. An ID such as B3 is settled
under "Decided".

## Nodes

| Tier | Node | Kind | Shows today | Test | Verdict | Part |
|---|---|---|---|---|---|---|
| 0 | Splash | free | Dust and shards, lightning, or smoke at the true radii (`BurstImpactEffectFrameBuilder:49`) | explains | shipped | |
| 0, II | Long Throw, II | stat | A longer arm on the onager, the same for both; nothing on a fork (`OnagerDesign:67`) | none | **remove**, B1 | body |
| 0 | Flint Stones | stat | A dark shard in the cup and in flight; nothing on a fork (`OnagerDesign:125`, `StoneArt:49`) | none | **remove**, B1 | body, shots |
| I | Spells leave Vulnerable | free | Nothing | none | keep: the fork itself is this tier's part | |
| I | Stormcaller | pick | A copper coil under a ball of light (`StormcallerDesign:96`) | apart | redraw | body |
| I | Hexer | pick | A violet glass in brass claws (`HexerDesign:83`) | apart | redraw | body |
| I | Arc | ability | Three arcs crawl round the ball while the next orb is primed (`StormcallerDesign:218`); the orb flies as any other (`BurstEffectFrameBuilder:173`); a pip; thin bolts from enemy to enemy | explains | **add** the Arc to the primed orb, **remove** the crawling arcs, B2; redraw the bolts | shots |
| I | Hex of Doom | pick | Glass, wisps and glow in Doom's colour (`HexerDesign:117`); the curse's flight, the rim on its enemy, the head that bites (`HexArt:84-165`) | apart | redraw the glass; the head as `FEATURE-board-clarity.md`, section 5; the curse shipped | cues, abilities |
| I | Hex of Blight | pick | As Doom, in Blight's colour | apart | as Doom | cues |
| II | Wider blast | free | The blast is wider | tier | **add** a bigger cup, ball and glass, B6 | body |
| II | Reckoning, Blight Cloud | pick | Nothing on the tower; a Blight that forks in flight | none | keep: alike | |
| II | Contagion | ability | A curse flies from a dead enemy (`BurstEffectFrameBuilder:221`) | explains | keep | |
| II | Chain Lightning, Wild Arc | pick | Nothing of their own | none | keep: alike | |
| II | Conductor | ability | A crit's shock shows bones (`BurstImpactEffectFrameBuilder:106`) | explains | shipped | |
| III | Attack speed | free | Nothing | tier | **add** a thicker winding: skein, coil, claws, B6 | body |
| III | Hard Stones | stat | A bigger, darker stone, in the cup and in flight; nothing on a fork (`OnagerDesign:127`) | none | **remove**, B1 | body, shots |
| III | High Voltage, Feedback | ability | Nothing | none | keep | |
| III | Shockwave | pick | Thin rings down the coil (`StormcallerDesign:150`); a beam to every enemy in range | apart | redraw both | body, abilities |
| III | Thunderstrike | pick | A gold rod and a small cloud over the ball (`StormcallerDesign:172`); a bolt from the sky | apart | redraw both | body, abilities |
| III | Soul Harvest, Twin Hex | ability | Nothing on the tower; two curses a cast | none | keep | |
| III | Hex of Backlash | pick | Rose lamps on the claws, rose wisps (`HexerDesign:97`, `146`); a rim on its enemy | apart | keep the claws' colour, redraw; **remove** the wisps, B3 | cues |
| III | Choking Hexes | pick | Nothing (its enemy wears Silenced) | apart | **add** claws of its own, as its sibling has, B4 | cues |
| IV | Full Bars | free | The pips are full; two posts with lamps by the coil, five candles round the glass (`StormcallerDesign:116`, `HexerDesign:102`) | tier | **add** two full vessels beside coil and glass alike, in place of posts and candles, B6 | body |
| IV | Charged Stones | ability | Nothing | none | keep | |
| IV | Storm Cloud | ability | Five shaded puffs over a blue ring, its bolts (`SpellShotArt:219`); the tower does not move as it casts | explains | redraw; **add** the cast on the tower, B5 | abilities |
| IV | Effigy | ability | A gold rim on the bound enemy, a violet ring round it (`HexEffectFrameBuilder:101`); no cast, and its doll is drawn nowhere (`SpellArt.doll`) | explains | redraw; **add** the cast and the doll, B5 | abilities |

## Not a node

| Thing | Shows today | Test | Verdict | Part |
|---|---|---|---|---|
| Footing | The shared ladder | tier | keep | |
| Onager | Logs round a paving, its arm in the middle: the best silhouette of the old set | | redraw flat, close to today's | body |
| Coil | A stack of soft drums, orange at the foot | | redraw flat | body |
| Glass | Two horns, a brow and a snout: a cat's or a demon's face | | redraw: no face unless Doom means one | body |
| Gold balls on prongs, posts and horns | From Tier II (`OnagerDesign:93`, `StormcallerDesign:129`) | none | **remove**, B6 | body |
| The arm's creak, the lone arc every 1.3 s, motes circling the glass, the glass and the prongs turning | Idle, awake (`BurstPoses:82`, `StormcallerDesign:221`, `HexerDesign:193`) | none | keep the creak between waves; **remove** the rest, A1; a movement for each fork is proposed with the cues | cues |
| Collars lit from the foot with the Sparks, a mote a Soul | A second count beside the pips (`StormcallerDesign:138`, `HexerDesign:194`) | none | **remove**, B3 | cues |
| A spell ready | Ball or glass swells white and washes out which hex it holds (`StormcallerDesign:206`, `HexerDesign:189`) | acts | redraw in its own hue; not for the Arc, which is nearly always ready, B3 | cues |
| Pips | One a spell, all of one colour: a Hexer's all Doom's (`TowerGaugeFrameBuilder:85`) | acts | redraw: each in its spell's colour, with a mark, A2: done | |
| Stone in flight | The older, shaded set | | redraw | shots |
| Orbs, their tails and hits, curses in flight | Flat | | shipped; the Hexer's orb, B7 | shots |
| Spark or Soul flying home | A thin line and a dot | explains | redraw | shots |
| Grounds | None of their own | | no part | |

## Findings

- **What the bare Burst shows of its stats, a fork forgets:** three nodes, one drawn only until Tier I.
- **At the fullest set the Stormcaller is a white ball and the Hexer's colour is gone.**
- **The Hexer's orb reads as an eyeball:** a dark ring round a light middle with a glint.
- **Dead drawings:** a charged stone (`StoneArt:58`) and the Effigy's doll. The first goes with the shots.
- `TowerStrokePainter.paintBeam` is the Arc's and the Beacon's: never both towers at once.

## Decided

By the requester on 2026-12-20. A1 to A3 are every tower's, in the feature doc's "Decisions made".

- **B1** Long Throw, Flint Stones and Hard Stones show nothing.
- **B2** A primed Arc shows on the orb in flight, not round the ball. Changes a shipped look.
- **B3** The pips alone count Sparks and Souls; a ready spell lights the ball or the glass in its own hue.
- **B4** Choking Hexes closes the claws over the glass, as Backlash colours them.
- **B5** The tower casts a Storm Cloud and an Effigy as it casts the rest; the Effigy's doll stands by the bound enemy.
- **B6** Tiers: bigger cup, ball and glass; a thicker winding; two full vessels on both forks. The gold balls go.
- **B7** The Hexer's orb loses its ring. Changes a shipped look.

## Lore

The three lines fit. Added to `docs/CONTENT.md`, for looks that had none: Shockwave, Thunderstrike, Storm Cloud, the three
hexes, Choking Hexes and Effigy.
