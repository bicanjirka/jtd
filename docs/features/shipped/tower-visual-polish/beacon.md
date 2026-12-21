# The Beacon's visual inventory

One row per node and per thing the tower shows whose verdict changed something; what is not listed was kept. Made for
`docs/features/shipped/FEATURE-tower-visual-polish-flat.md`, which holds the rules; the Test column's words are in `mortar.md`. "Shows
today" is what it showed before, on main at `bb9bef094`. An ID such as N3 is settled under "Decided".

## Nodes

| Tier | Node | Kind | Shows today | Test | Verdict | Part |
|---|---|---|---|---|---|---|
| 0 | Lantern | free | A warm lantern that breathes (`BeaconWorks:111`); a ray to a hidden enemy as it enters (`BeaconEffectFrameBuilder:77`); a pool, a beam and motes on every enemy in the light (`BeaconLightArt:185`) | explains | keep the ray; redraw the pool; **remove** the beam and the motes, N5 | grounds |
| 0, IV | Afterglow, Longer Afterglow | stat, free | Nothing | tier at IV | **add** a bigger lantern room at Tier IV, N6 | body |
| I | Kinship | free | A small pane a kind of tower in its light (`BeaconWorks:272`), until Prism | tier, acts | keep as Tier I's part, for good, N1 | body, cues |
| I | Searchlight | pick | A lit side that turns, a white beam to the enemy it holds (`BeaconWorks:285`, `BeaconEffectFrameBuilder:85`) | apart | redraw; **add** a lamp shape of its own, N2 | cues, abilities |
| I | Last Light | pick | The same in ember | apart | as Searchlight, N2 | cues, abilities |
| I | Ringleader | pick | The same in gold, and a gold ball on the roof (`BeaconWorks:217`) | apart | as Searchlight, N2; **remove** the ball | cues, abilities |
| I | Mentor | pick | A gold star over the tower that learns, twinkling (`WorkLifeArt:131`) | acts | keep, still; redraw | cues |
| II | Steady Light | free | Nothing | tier | **add** shutters to the gallery, N6 | body |
| II | Daylight | pick | A white lantern with twice the glow (`BeaconWorks:114`) | apart | keep the white, **remove** the glow, N3 | cues |
| II | Glare | pick | Nothing (its enemies wear Exposed) | apart | **add** a lantern of its own, N3 | cues |
| III | Head Start | free | A pulse from the lantern that each tower in the light answers (`BeaconPoses:83`, `WorkLifeArt:197`) | tier | keep the pulse; **add** the part it comes from, N6 | body |
| III | Sanctuary | ability | A ring on the ground round every tower in the light (`WorkLifeArt:154`) | acts | redraw on the footing, A3: done | |
| IV | Prism | ability | A crystal on the roof with motes round it, six beads on the footing, lit for each kind in the light (`BeaconWorks:140`, `254`); coloured fringes on enemies | acts | keep the crystal; **remove** motes and beads: the panes say it, N1; **remove** the fringes, N5 | cues |
| IV | Watchman | ability | A wide band to the tower it helps while it does (`BeaconEffectFrameBuilder:94`) | explains | redraw | abilities |

## Not a node

| Thing | Shows today | Test | Verdict | Part |
|---|---|---|---|---|
| Body | A lighthouse: a pale bottle with a soft patch and a bronze ring. The lantern's bars look like teeth | | redraw flat: straight walls, a red band, a lantern room | body |
| Four lamp posts at Tier IV | Lit, with halos (`BeaconWorks:226`) | none | **remove**, N4 | body |
| Moths | Two or three circle the lantern (`BeaconWorks:150`) | none | **remove**, N4 | cues |
| The Spotlight with nothing to hold | Sweeps round once in 9 s, asleep too, with a bright pool on the ground (`BeaconPoses:111`, `BeaconWorks:291`) | none | keep a slow look round between waves, without light or pool; **remove** it in a fight, where it rests where it last pointed, N4 | cues |
| Lantern's breath | Always | none | **remove**, A1: a flat bright tone | cues |
| Lit tower | A gold ring over its first lamp or its muzzle, always (`WorkLifeArt:181`) | acts | **remove** from the body, **add** to the footing, A3: done | |

## Findings

- **Every other tower wears the Beacon's ring over its most telling part:** the barrel, the glass, the rune.
- **Sanctuary's ring shows left and right of a wide footing only:** two handles of a cup.
- **The beam on a lit enemy falls from the sky at the upper left,** not from the lantern.
- **Which kinds stand in the light is said twice,** by panes and by beads, and never by both.
- The idle sweep is the largest idle motion on the board, and its pool reads as an area that acts.
- Three picks of the Spotlight differ by colour alone, against `docs/UI.md`, rule 3.
- `TowerStrokePainter.paintBeam` is the Burst's too: never both towers at once.

## Done with the body

On branch `polish-beacon`, worktree `C:/Users/juras/AppData/Local/Temp/claude/beacon/work`; beside it `before`, the commit
`c9ed005d9`, and `old/` and `new/` with the sheets. The lighthouse is `LighthouseCut`, the Spotlight's lit side
`BeaconWorks`.

- The body and N6: a stone tower with a red band, a dark gallery, gold glass under a low red dome. The tiers: pale panes in
  a wider gallery floor, cream shutters round a wider one still, a brass bell hung at the side, a lantern room a third
  larger. The lamp posts, moths, beads, motes, the breathing glow, Daylight's glow and the gold ball are gone (N1, N3, N4).
  A horn for Tier III read as a gun, and was turned down.
- **N2, as the owner chose on the draft:** the lamp is inside the lantern, not on the roof. A Spotlight turns a lit side in
  the glass: a broad white window, a narrow ember slit, a tall gold slit between two short ones. The rest of the glass is
  dim. Turned away, the side hides under the roof and shows through the near glass. The cone and the pool are gone.
- N3: Daylight is white glass, Glare dark glass with two hard slits (a new cue, `GLARE`). With Prism the dome is crystal.
- **Weakest:** a lit side aimed straight left or right is a sliver; the bell reads as a brass dot at 1x; Tier II's
  shutters are close in tone to the pale panes.
- **Left to the cues:** Prism's panes in their marks' colours (N1; for now they take the kinds' colours); whether the
  Beacon's own kind takes a pane; the look round between waves and the rest in a fight (N4); `Lamp.call`; the pulse
  ringing from the bell.

## Done with the cues

- **N1:** a pane for each other kind in the light, the Beacon's own left out, so the lit panes count what Kinship counts.
  With Prism each burns in the colour of the mark it carries from that kind (`LanternPane`). Empty panes are dark, so a
  grey or tan mark still reads as lit, and Tier II's shutters no longer match them.
- **N4:** the lit side turns to what the Spotlight holds through an aim of its own (`BeaconTower.lanternRadiansAt`), and
  in a fight with nothing held it stays where it last faced. Between waves, dim, it looks slowly to one side and the other,
  wider than the Sniper (`TowerSpriteFrameBuilder.visitBeaconTower`), in finer facings asleep.
- **The pulse** swells the lantern's glow as before and swings Head Start's bell out and back, in a few kept steps of the
  body. Before Tier III, without a bell, only the lantern pulses.
- **`Lamp.call`** low on the stone, toward the viewer: on the dome it tinted the roof, whose colour tells Prism.
- **Mentor's star** is flat gold with a dark edge, still, low over its apprentice's top, so that it never stands over
  the tower behind it. A Beacon alone is its own apprentice, and wears it.
- **Weakest:** the bell's swing is a few pixels at 1x; asleep, Glare's dark glass is close to the plain dull glass, and a
  narrow Last Light slit at rest can hide behind the dome; the star covers the top of a short apprentice.
- **Left to the abilities:** the Spotlight's beam to its enemy and the Watchman's band. Not measured: what the cues add
  is kept pictures and one small fill; the tower's speed run after its last drawing part.

## Done with the grounds

- **N5:** an enemy in the light stands in a pool of lamplight round its feet, sized to its body, leaning toward the
  Beacon and brightest on that side (`BeaconLightArt.litEnemy`). It fades in over the light's last stretch at its edge and
  is still: no breathing, no beam from the sky, no motes, no rim on the body. Kept as a picture for each of many
  directions, so it turns with no step as an enemy walks round.
- **Prism** leaves the pool as it is (the owner's call, under N5).
- **Shots:** the Beacon has none but the reveal ray, which stays; that part was skipped. The Opus review of the cues was
  held with this one. From it: the light seen through the glass from a lit side turned away is much darker now, so it no
  longer reads as facing the viewer.
- **Weakest:** the lean toward the Beacon is gentle, so which Beacon lights an enemy reads from its bright side more
  than from its shape. From the cues' review, left as they are: Mentor's star stands over the footing of the tower
  behind it in a dense block, and a beam starts just behind it; at 1x the three Spotlights of a Prism Beacon look alike.
- **Left to the abilities:** the Spotlight's beam and the Watchman's band. Not measured: the pool is one kept picture
  where three were filled before; the tower's speed run comes after its last drawing part.

## Done with the abilities

- **Spotlight:** a flat see-through cone from the lit side to the enemy it holds, in the pick's colour, over a brighter
  core, with no thread and no glow over the body (`BeaconBeamArt`). The enemy stands in a soft spot of that colour round
  its feet, drawn with its pool under the body. Each cone takes its lamp's shape: the Searchlight's broad, Last Light's
  narrow, the Ringleader's narrow between two short rays. A crisp spot read as a saucer, and a ring round the
  Ringleader's as the selection ring: both turned down.
- **Watchman:** the band fades from the lantern to the tower it watches, so the tower stays clear; it no longer washes
  it yellow.
- **Weakest:** the Watchman's band is faint at 1x, and the watched tower is told by its footing's light more than by
  the band.
- The beams moved out of the stroke painter the Burst shares, unchanged, in a commit of their own.

## Wrap-up

- **The Fable review** of the whole tower found a pick at rest that showed nothing, Glare asleep like a plain Tier II,
  Daylight's glass gone grey with a Spotlight, a faint Watchman, a cone fogging the body it holds, a pool lost on warm
  floors with too slight a lean, side rays ending in mid-air and a beam that jumped on a new target: all fixed. What it
  found in the approved body, and the weak spots left, the owner dismissed: the Beacon stands as it is.
- **Speed:** within every limit with `--full`; the short run no slower than the base stored before the body.
- **Live:** the pools, the Spotlight's beam and the Info pane's mark as on the sheets; the buy tile and the pictograms
  still fit.

## Decided

- **Accepted as it is** (the requester, 2026-12-21): the tiers' likeness below Tier III, Prism's crystal dome, the red dome
  and the bell, which the whole tower's review questioned, stay.

By the requester on 2026-12-20. A1 to A3 are every tower's, in the feature doc's "Decisions made".

- **N1** One ring of panes from Tier I on says which kinds stand in the light; with Prism the same panes burn in their
  marks' colours. The beads and motes go.
- **N2** Each Spotlight pick has a lamp of its own shape beside its colour. The gold ball goes.
- **N3** Daylight and Glare each give the lantern a glass of its own: clear white, and hard slits. No larger glow.
- **N4** The moths and the lamp posts go. The Spotlight looks round between waves only, unlit and without a pool.
- **N5** An enemy in the light stands in a flat pool that points to the lantern and is bright on that side. The beam from
  the sky and the motes go. Rough sketch: `beacon-sketch.png`. Turned down: a beam from the lantern to each enemy, which
  makes many lines. In the grounds part the owner also turned down Prism's colours on the pool, at its far end or along
  its sides: grey and tan marks lay there as a hoop or as planks, and the marks' signs over each enemy already say it.
- **N6** Tiers: the panes, shutters, a horn the pulse comes from, a bigger lantern room.

## Lore

The base line fits. Added to `docs/CONTENT.md`, for picks that have a look and no line: the three Spotlights, Daylight,
Glare, Prism and Watchman.
