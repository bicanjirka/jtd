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

## Done with the body

On branch `polish-burst`, worktree `C:/Users/juras/AppData/Local/Temp/claude/burst/work`; beside it `before`, the commit
`1e8b52700`, and `new/` with the sheets, `journal.md`, the two review briefs. The three works are `OnagerDesign`,
`StormcallerDesign` and `HexerDesign`; the ball cut in bands that all three use is `BurstCut`.

- **The onager** keeps today's silhouette in eight-sided logs: red rails and crossbeams, posts with a padded bar, a skein
  of rope in two browns, an arm of ash that keeps its tone as it swings, a dark cup with the stone in the tan it flies in.
  Tier II a bigger cup and stone, Tier III a thicker skein in more turns, Tier IV the gold step and thicker masses.
- **The Stormcaller** is a coil: windings of its blue, darkened toward iron, round a copper core on an iron foot, a small
  copper plate and neck, and a round ball of light. Tier II a bigger ball, Tier III thicker windings, Tier IV two jars
  of its light to the copper rim. Shockwave: a wide pale ring round the coil. Thunderstrike: an iron spike over the ball
  ringed with copper; the small cloud is gone.
- **The Hexer** is a round violet glass on a dark stem in a brass cup, held by brass claws to the front at each side;
  none straight ahead, where it read as a nose. Tier II a bigger glass, Tier III claws twice as thick, Tier IV two dark
  urns full of souls' light to the brass lip. Backlash reddens the claws. The cues made the glass see-through and took
  the claw behind it away (below).
- **Gone with the body:** the gold balls (B6); the arm's length and the dark stones (B1); the prongs and the glass turning
  (A1); collars lit by the Sparks and motes for the Souls (B3); posts and candles at Tier IV (B6). A flash on a shot or a
  cast lights round the ball or the glass only, not over the claws or the coil.
- **Light:** a gold lamp at each foot calls for a tier that waits; nothing else on the three glows at rest.
- **Weakest:** the Shockwave ring reads as a wider plate more than as a ring; the jars' and urns' tops are the lightest
  points at rest after the ball; the onager's reload snaps from thrown
  to cocked with its stone whole, as today's does. Two strict Opus reviews were met; the third look was the drawer's own.
- **Not checked:** a fork above Tier I at rest without a ready spell (every such sheet tile is charged), and the call
  lamp's beat (the sheet catches it dark, as today's).
- Speed is measured for the whole tower, at its wrap-up; the bodies are kept pictures and add nothing that moves.

## Done with the cues

- **A spell full and waiting** lights the ball or the glass in that spell's colour, the colour of its pip: the ball
  turns whitish in it and the glass takes a little of it, each with a small steady light round it no wider than ball or
  glass. Only in a wave, never for the Arc, and of two full spells the one bought last. It replaces the white swollen
  ball and the pale core, and the frame build hands it on as the pose's `ready` spell.
- **The Hexer's glass is a round see-through ball,** as the requester asked: the first hex curls in it as three wisps,
  Blight's teal and Doom's colour darkened, a demon's shadow, since Doom's own violet is lost in violet glass. The glass
  keeps the Hexer's violet; nothing tints it but a cast and a full spell. Seen through it, the claw behind stood over
  the crown, so two claws hold it.
- **Choking Hexes closes the claws** over the crown, as Backlash reddens them; a shot still throws them open.
- **Between waves:** the onager's arm creaks, as before but no longer in a fight; the Stormcaller's ball floats up off
  its neck and settles, once in a few seconds; in the Hexer's glass one mote circles, in its hex's colour, pale violet
  without one. The requester chose these from drafts: a spark up the coil and claws that flex were turned down, and a
  mote rising in a flat glass led to the see-through glass.
- **Gone:** the lone arc that jumped from the ball in a fight (A1). The crawling arcs of a primed Arc stay for the shots
  (B2), and so does `TowerStrokePainter.paintBeam`.
- **Weakest:** a Storm Cloud's grey-blue makes a dull light round the ball; a Doom Hexer and a plain one differ only by
  the dark wisps at 1x; the mote is a few pixels at 1x; a full spell between a cast and its next target tints the glass
  as a cast does, only less.
- **Not checked:** the live game; a full spell's light in play beside the pips. Speed is measured at the wrap-up: what
  the cues add is kept steps of the bodies and one small steady light, but the frame build now asks a Hexer whether it
  chokes and a Burst which of its spells is full in every frame.

## Done with the shots

- **The stone in flight** is a flat lump in the tans of the onager's cup and the blast's chips, tumbling as it flies,
  its shadow on the ground under it. Flint and Hard Stones show nothing in flight (B1): every stone is one stone, and
  the stone kinds behind them are gone from the code.
- **An Arc** shows on the orb in flight, not round the ball (B2): its tail forks once right behind the ball. Its
  jumps from enemy to enemy are the ball's own tail cut short: a flat jagged band with a white heart, wandering wide
  with fine jags along it, from body to body and stopping at their outlines; between two bodies that stand on one
  another it is not drawn, and the shock tells the hit. It strikes, flickers onto new jags once, and goes while still
  broad, in less time than the old bolt.
- **The Shockwave's and the Storm Cloud's bolts** take the same jump, from the crown or the cloud. They were thin
  stamped bolts before; they change through the shared jump, and the abilities part looks at them again.
- **The Hexer's orb** is a violet ball in three tones lit from the upper left, its shaded side a crescent, with a tail
  narrower than it (B7). A ring made it an eye; a glint, a bead; a curl inside it, a sweet; two tones, a tube's end.
- **A spark or soul flying home** is a small point of light with a short smooth tail, blue for a spark and pale violet
  for a soul, so it is never the jagged ball leaving the crown as it lands.
- **Speed:** the Arc was the cost. Its jump is a live band, not six kept pictures a jump: about a third of the old cost
  per jump, and in the Burst crowd half of what the Arc took before. The orbs and the stone cost what they did.
- **Gone:** the crawling arcs round a primed ball (B2), the charged stone, the tracer line of a spark or soul.
- **Weakest:** at 1x among stacked enemies the Arc is hard to tell: the fork is a few pixels and the jumps are short
  between bodies. A soul was seen close up but not picked out in play.
- **Not checked:** the live game; the harness with `--full`, which the default run asked for (paint p50 near its limit,
  no slower than the base); the held frames of a boss's turn beyond the default board's.

## Done with the abilities

The grounds part had no row and was skipped.

- **One storm cut** (`StormCloudArt`): rounded heads over a level base, lit along their upper left and dark beneath,
  where the lightning leaves. A strike lights the base blue. Both clouds use it; the old shaded puffs are gone.
- **Thunderstrike:** the storm hangs 3 cells over its enemy, wider than a Storm Cloud since it is rarer. The bolt is a
  flat jagged band with a white heart and one branch, the jump's language but heavier. It strikes, strikes again on new
  jags, narrows and goes as one picture. Where it lands a flat white flash shrinks away and a ring of its light runs out.
  The storm's light falls with the bolt, and the storm thins after.
- **Storm Cloud:** the same cut hanging over its enemy, a little see-through between strikes so that the enemies under
  it are seen, lit beneath and whole for each strike. Its bolts leave from its base. The ring at its true radius stays.
  The ball lets go as it casts (B5).
- **Shockwave:** as the bolts strike, one pale ring runs over the ground from the coil out to the tower's reach (B12).
- **Effigy:** the glass flares in the Effigy's gold at the cast (B5). The ring at its true radius is in that gold
  (B13). By the bound enemy's shoulder, clear of the crowd's row, hovers a lilac cloth doll sewn up its front in gold,
  with two gold-headed pins in its head. It is still.
- **Doom's bite** (board clarity, section 5): the head rises out of the rim on its enemy, with no dive. Its jaw opens
  round the enemy, snaps shut as the Doom pays out, and the head fades. It is cut flat in three dark tones, and its
  jaw's upper edge is lit in the hex's violet so that the shut jaw is not lost on the body (B14). A stronger Doom shows
  only in a bigger flash at the snap. The soft glows round the jaw and the eyes are gone.
- **Gone:** the shaded puffs and the soft glow-stroke bolt, the Effigy's violet ring, the dive, the painted head.
- **Speed** (machine 1.1 to 1.3x slow, so only same-sitting pairs count): the Thunderstrike costs 0.04 ms a frame,
  the Storm Cloud 0.02, the Doom head 0.09. With a Storm Cloud on the board, paint p50 was 7.8 ms against today's 8.2.
- **Weakest:** the shut head still reads partly as a horned hood at 1x. A Storm Cloud on a lane running up the screen
  lies over the enemies ahead. The doll is a few pixels at 1x. The Shockwave's ring crosses the orb's blast when a
  cast and a throw fall together.
- **Not checked:** the live game; the Effigy's pictogram (spread arms) beside the new doll, for the wrap-up; `--full`.
- **Neighbour:** an enemy caster's strike at blinded towers is still the old stamped lightning
  (`HexReleaseFrameBuilder`); it is in `TODO.md`.

## Findings

- **What the bare Burst shows of its stats, a fork forgets:** three nodes, one drawn only until Tier I.
- **At the fullest set the Stormcaller is a white ball and the Hexer's colour is gone.**
- **The Hexer's orb reads as an eyeball:** a dark ring round a light middle with a glint.
- **A dead drawing:** the Effigy's doll.
- `TowerStrokePainter.paintBeam` draws a Hexer's hex release as lightning, the last bolt in the old stamped style.

## Decided

By the requester on 2026-12-20. A1 to A3 are every tower's, in the feature doc's "Decisions made".

- **B1** Long Throw, Flint Stones and Hard Stones show nothing.
- **B2** A primed Arc shows on the orb in flight, not round the ball. Changes a shipped look.
- **B3** The pips alone count Sparks and Souls; a ready spell lights the ball or the glass in its own hue.
- **B4** Choking Hexes closes the claws over the glass, as Backlash colours them.
- **B5** The tower casts a Storm Cloud and an Effigy as it casts the rest; the Effigy's doll stands by the bound enemy.
- **B6** Tiers: bigger cup, ball and glass; a thicker winding; two full vessels on both forks. The gold balls go.
- **B7** The Hexer's orb loses its ring. Changes a shipped look.

By the requester on 2026-12-21, with the cues:

- **B8** Between waves the Stormcaller's ball floats; a mote circles in the Hexer's glass. Turned down: a spark up the
  coil, claws that flex.
- **B9** The Hexer's glass is a round see-through ball with the magic inside it, fitted to the flat body.

By the requester on 2026-12-21, with the shots:

- **B10** The Hexer's orb keeps the shots' redraw past B7: a smaller ball in three tones and a narrower tail. Changes a
  shipped look.
- **B11** The Shockwave's and the Storm Cloud's bolts keep the Arc's new jump, and its shorter moment.

By the requester on 2026-12-21, with the abilities:

- **B12** A Shockwave also runs one ring over the ground out to the tower's reach.
- **B13** The Effigy's ring is in its gold, and a pinned cloth doll hovers by the bound enemy.
- **B14** The Doom's head is cut flat (chosen over today's painted head, both rising out of the rim). Changes a look
  board clarity had not yet redrawn.
- Both clouds from one flat storm cut, lit beneath as it strikes; the Thunderstrike's storm 3 cells up.

## Lore

The three lines fit. Added to `docs/CONTENT.md`, for looks that had none: Shockwave, Thunderstrike, Storm Cloud, the three
hexes, Choking Hexes and Effigy.
