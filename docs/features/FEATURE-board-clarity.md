# Feature Request: Board clarity

> **Status: brainstorm, not ready for planning and not done.** This records seven rounds of review held on
> 2026-12-08. The direction is settled, but many details are still proposals, and the request will be iterated further
> before anyone plans or builds it as a whole. Its effects are being redrawn one family at a time; "Redrawn one family at
> a time" says what is done.

> **Since 2026-12-17** the Nuke, the Mortar's blasts and their payload grounds are redrawn and shipped, and are the
> benchmark for every other look (`docs/UI.md`, "The flat style"). Where this request differs, they win: round puffs in
> flat tones and a warm glow are in, so "no puffs" and "Mortar blasts" below no longer hold as written.

## Redrawn one family at a time

The effects of this feature ship family by family, each to the bar of the Mortar's blasts, by the `jtd-visual-polish`
skill. Each family's row moves up as it ships.

| Family | State |
|---|---|
| The Nuke, the Mortar's seven blasts, the burning, tar and frost ground | Shipped 2026-12-17 |
| The Mortar's shells and the Aerie's missiles in flight, with their trails | Shipped 2026-12-17 |
| The Mortar's aftershock: the rift that glows where a shell landed, and its burst | Shipped 2026-12-20 |
| The Scorcher's four fires, how their colours merge, the burn rim and a boon's rim | Shipped 2026-12-20 |
| The Stormcaller's and the Hexer's shots and hits, the curses' tails, the bare Burst's hit, the mark of a dodge | Shipped 2026-12-20 |
| The weak spots below | Not started; which, and in what order, is the owner's call |

**Shells in flight, the requester's main objection (2026-12-17):** the puffs after a Mortar fires look so like the shell
that it seems to have shot three shells, two of them puffs. One shot must read as one shell in every frame. So no
trail, and no smoke at the muzzle, has a separate lump of the shell's size, shape or tone.

**The Scorcher's fire, as the requester settled it (2026-12-20).** It replaces "Scorcher stream" and "The burn rim"
below wherever they differ:

- The stream keeps the look it had and shows its true area. The Core is its palest band, the middle burns gold with
  Golden Flame (once Blue Flame) and blue inside the gold with Blue Flame (once Blue Flame II).
- Each fire has its own outline: oil licks, the Dragon's rolls in billows, the Daemon's hooks like talons, the Yeti's is
  needles of ice with mist at each pulse. Where different fires meet, their colours flow into each other.
- The rim has seven rungs at one width on every body, counts what the enemy's resistances let through (shields aside)
  and adds up every Scorcher on it.
- ❌ Dropped: the bones at the hottest rung (a white line instead), the rim smeared along the flame, the Dragon's
  ribbons.

**Weak spots seen on the way (2026-12-17):**

1. **An empty place in the Aerie's nest** looks like a lump of coal. "Towers" below already drops the eggs for a gauge
   at its foot, which would end this too.
2. **The Ruby tower's birds** look like stray sparks, not birds.
3. **An Arc's jumps, a Shockwave's and a Storm Cloud's bolts** are thin zigzags of one width, weak beside the lightning of
   the Stormcaller's hit (seen 2026-12-20).
4. **The Thunderstrike's and the Storm Cloud's clouds** are still shaded puffs of the older set, and the Burst's thrown stone
   is a chip of it (seen 2026-12-20).

## Where we are

- ✅ Settled: everything under "Decisions made", each with what was picked and what was turned down.
- ❔ Open: everything under "Open questions", plus the per-look designs, which have only been sketched.
- Round six was decided in words, from sketches. Its picks are settled as direction, and each still needs a render
  before its details are fixed.
- Next, in this order:
  1. Renders of what round six decided, on the dark floor at 1x and 2.16x:
     - the flame in every variant of `flame-flat-main-concept.png`, the Dragon's ribbons included;
     - the smeared burn rim on all seven rungs, with a chill rim and a boon rim over it;
     - a Mortar blast of each shell kind;
     - the Doom's rim growing into its head and biting;
     - a crowd with fitted beads;
     - the Aerie with its gauge and no eggs.
  2. Renders of the first faceted pilots: three enemies (Walker, Knight, Golem) and one tower beside today's art, at 1x
     and 2.16x, before any look is decided per enemy or tower.
  3. A review round on those renders and on the open questions.
  4. Only then planning.
- **Round seven was an outside review, and it puts that order in doubt.** Its verdict is that the request is not yet
  plannable and may not fix the crowd; its findings and the order it proposes instead are under "External review,
  round seven". Nothing there is decided: each point waits for the requester.
- **The Scorcher changed after these rounds.** Since 2026-12-10 it runs on oil (`shipped/FEATURE-scorcher-oil.md`). Its
  stream and reload timers are gone and its numbers were retuned, so the "no hold" decision, the rungs' fuel thresholds
  and every measured fuel figure here need another look. `burn-rim-reload.png` shows the old cycle.

Status marks: ✅ settled, ❌ dropped or replaced, ❔ needs the requester's answer. Where a ❔ offers two ways, ⭐ marks
the proposed one.

## Summary

The painterly revamps made enemies, towers and effects pleasant one by one, but on a board in play they crowd into
one unreadable mass. Enemies are too big and overlap, effects can't be told apart, and the board is no longer black.
This request cleans the board up while keeping the revamps' gains:
- a dark floor again;
- smaller, faceted (low-poly) enemies that still face where they walk and keep their eyes;
- faceted towers;
- effects with one clear shape each: tails instead of puffs, crisp flashes and rings instead of soft glows;
- readable bars and status signs;
- a Scorcher flame that shows where it really burns, and a burn rim that shows how hard an enemy burns.

Motion stays continuous and colours stay vibrant. The style is the minimalism of The Witness: few clean masses in flat
tones, detail spent on silhouette and value, not on surface. The look stays spatial, seen from above as today.

The paint budget is part of the goal: the board must pass the harness gates with room to spare at 2x, the zoom a
maximized 1080p window draws at (2.16x).

## Current state (what exists today)

### Performance
- **Budgets** (`td.PerformanceHarness`, on two of every tower with every node against a level's last rounds): tick ≤ 1 ms,
  frame build ≤ 2 ms and ≤ 1 MB, paint ≤ 12 ms at 1x (p99); paint at 2x ≤ 8 ms for a typical frame and ≤ 24 ms at p99.
  On 2026-12-19 the 2x paint read 6.1 and 14.5 ms, and a live window about the same for a typical frame.
- **Unchanged `main` on 2026-12-08, nothing else running, on a board with a tower on every cell, against 16 ms at 2x:** tick 0.73-0.82, build 0.77-0.87, paint 7.3-7.8 at 1x and
  13.6-14.8 at 2x. Every gate passes, but the 2x margin is thin: it was 11.8 ms on Dec 3, and the tower gauges and
  larger badges added some of the difference.
- **Slow days are the machine.** On 2026-12-07 the same code read about 5x slow in every phase, the tick included.
  The laptop is a hybrid i7-1370P: pinned to its E-cores the harness reads about 2x slow, and three agents working
  alongside make it 1.2-1.4x slow. Since that
  evening the harness gives no verdict when the machine reads slow.
- **Drawing live costs more than kept pictures.** The `look-flat` tag (2026-11-30) painted slower at 1x than `main`
  (p50 5.4 vs 3.3 ms), because it drew everything live. The kept-picture machinery is what makes the painting
  affordable.

### Enemies
- **Radii grew about 1.45x in the enemy revamp** (`BodyArchetype`, board pixels at 32 px a cell):

  | Enemy | `look-flat` | Today |
  |---|---|---|
  | Walker | 6.5 | 9.4 |
  | Knight family, ranks up to Boss | 6 / 6.6 / 7.4 / 8.6 / 11 | 8.7 / 9.6 / 10.7 / 12.5 / 16 |
  | Warden | 22 | 23 |

  A Knight Elite is now 25 px wide against the 22.4 px between spawns, and a Boss fills a cell. On late Iron Crossing
  waves, overlapping neighbour pairs went from about 12% to 29-38%.
- **Every body is round.** All 44 enemy looks are built from balls and swept-ball limbs. Their outlines are smoothed
  and wobbled (`BeingOutlines`) and painted as gouache: patches, brush arcs and lit and shaded edges (`BeingPainter`).
- **An earlier faceted concept exists.** The enemy revamp's first concept was faceted, flat-toned figures
  (`docs/features/shipped/enemy-visual-revamp-art/figures-*.png`). It was replaced on 2026-11-30 by "cuter, less like
  mathematical shapes, more painterly" (`FEATURE-enemy-visual-revamp.md`).
- **The readouts stack up.** One enemy with its badge, belt and bars is 44 px tall (a Boss 59 px), against 36 px at
  `look-flat`.

### Effects
- **A soft glow is every effect's shape,** so only colour tells effects apart, and the colours cluster:
  - grey or beige puffs: the miss, reload steam and dust. Those of shells, missiles, the muzzle, the foot dust and the
    pump steam are gone since (2026-12-17);
  - warm pale dots: lamps, the shot flash, the flare and the crit flash;
  - one white ring recipe with about ten meanings;
  - fallout and irradiated in the same yellow-green;
  - the Sniper's wake in cream, close to the stone colour.
- **The tails broke.** They became strings of stamps that slide along with the shot; those of shells and missiles have
  been one drawn shape each since 2026-12-17. Rings grow in 8 visible steps.
- **Rising signs draw all at once, each with halos** (`EnemyRisingArt`):

  | Status | Drawn as |
  |---|---|
  | Burn | up to 3 flames |
  | Poison | up to 4 bubbles |
  | Healing | up to 3 plus signs |
  | Dazed | 3 beads |
  | Irradiated | 2 motes |

  Where each status shows is `SignPlace`: body, rising, held, belt, rim, over the head, aura.
- **Fallout and irradiated look alike.**
  - The Nuke's shell leaves fallout ground (Sickened and Dead Zone). It is drawn as an olive field with rising
    yellow-green motes (`ZonePieces`).
  - The Nuke's flash irradiates every enemy, and irradiated enemies show yellow-green rising motes too.
  - After a Nuke, standing in fallout and being irradiated can't be told apart.

### Scorcher flame and burning enemies (`flame-flat-main-concept.png`)
- **The engine's stream.**
  - It is a true wedge from the tower's centre to its reach: 60° and 2.2 cells. It streams on oil
    from a tank: bare, 1.5 s of flame and 1.5 s of refill, both changed by its nodes, and Dragon's Breath hardly
    stops. Wide Nozzle widens it by 60° and Long Nozzle adds a cell of reach; a tower may own both.
  - Core pours +40% in the middle 25% of its width; Blue Flame pours +50% more in the middle 60%. Both bands run
    the full length.
  - Every enemy in the wedge burns: nothing shadows anything.
- **Today's drawing.**
  - The tongues start as a point and end in rounded petals that don't follow the wedge. Wide Nozzle draws a petal
    about 3.4 cells across.
  - Inner bands are painted even on a bare Scorcher.
  - A ground glow, a nozzle glow, embers and smoke are added. The ground glow alone costs more than the stream.
  - A burning enemy is charred over its own colour, with a soft and a crisp rim, a heat pool and licks. Its coat is
    the still pose laid over the walking body, so it stops striding while it burns (R75).
- **`look-flat`'s drawing** (`FlameArt` at that tag).
  - The cone was the true wedge with straight sides and a hard start at the nozzle's distance. Its front was nine
    jagged tips that licked up to 25% past the reach and were rolled anew at every flicker step: the dance.
  - Inside burned a middle tongue and a core tongue, each a flame shape with a pointed tip.
    - A bare Scorcher had them too, small: 42% of the width to 55% of the reach, and 13% to 32%.
    - Core and Blue Flame grew them to the bands' true widths, but they ended at 70-82% of the reach.
  - Dragon's Breath rolled in deep-red round billows and Soulfire rippled, each inside a see-through halo 7% longer
    and 10% wider than the cone. Sparks, smoke and wisps flew off the streams.
  - Every stream of one fire was filled as one shape per layer, so crossing cones merged instead of stacking.
  - A burning enemy was a near-black silhouette with one crisp rim.
  - It cost about 30% of all painting, because everything was drawn live per enemy.
- **Burn fuel.**
  - Burn and Soulfire are separate pools of magic damage. Fuel adds up from every source with no cap.
  - Meltdown multiplies a Scorcher's fuel by (1 + 0.006 × armour and plating); Thermal Shock by 1.5 on a chilled
    enemy. Napalm ground feeds 70 fuel/s.
  - Measured fuel per second into one enemy, before the oil retune: a fully upgraded Scorcher about 106; with
    Thermal Shock about 160; with Meltdown on an Armored boss Knight about 432, and on Iron + Plated + Armored about 630.
- **Today's burn rim ignores the enemy's defences** (`ScorcherEffectFrameBuilder`).
  - Its colour comes from the hottest single Scorcher's fuel, plus a tenth of the scale per extra Scorcher, plus a
    bonus inside the Core band.
  - Four colours: red, gold, white, ice blue. Ice blue needs the Core upgrade.
  - Magic resist, Magic and Damage over time taken %, Tenacity, Vulnerable, Priority, Toll, Resolve and Unravel all
    change the damage the burn deals, and none of them reaches the rim.

### Board, signals and towers
- **Floors.**
  - Floors are OKLCH lightness 0.23-0.37 today, against 0.12-0.15 at `v1.5`. Path markings carry about 2.5x
    `v1.5`'s ink, with pulsing chevrons of about 8.5 × 10.8 px.
  - `docs/UI.md` §3 rule 1 says the board is quiet "not dark", and §8 calls the board "a lit place, not icons on a
    black slab" with "a mid-dark ground" (rule 3).
  - `floor-today-dark-black.png` shows the same board on today's floor, the proposed dark floor and the old black.
    The dark floor makes colours pop but doesn't fix the crowd.
- **Readouts.**
  - The Board readouts switch (`b`, header) covers the belt before each enemy's feet and the towers' gauges: On,
    Selected only, Off. Health bars, rank badges and affix pips are not part of it.
  - Below 1.5x every belt is drawn as coloured beads; from 1.5x as symbols.
  - In a single-file crowd, both forms merge into one band (`crowd-belts-today-vs-c.png`).
  - Symbols are max(10 screen px, 0.2 cell) (`SymbolSize`): about 14 px at 2.16x. The 10 px floor binds only below
    about 1.56x.
- **Health and cast bars** (`EnemyBarArt`) are a pale capsule on a soft shadow.
  - The lost part is a faint red groove, and the shield is a pale sheath over the bar; the two blur together at 1x.
  - `look-flat` drew one dark track behind the whole stack, so the lost part read at once (`bars-options.png`).
- **Towers** (`towers-flat-vs-now.png`).
  - Every tower shape passes through the same smoothing and gouache painting, so even plates, blocks and crystals
    get rounded corners.
  - Every footing is a round drum, its Tier 0 a flat disc on the ground. Many heads and hubs are balls: the Mortar's
    hip, the Scorcher's tank and turret, the Hexer's glass.
  - Lamps glow up to 0.3 cell when idle and 0.6 cell on an act. Shadows are soft gradients; landing dust is puffs.
  - Already faceted, and kept: crystal shards, blocks, the Obelisk's cut shaft, flat plates.
  - At `look-flat` each tower stood on its own polygon plinth.
- **The art sheets may be wrong.** `docs/art/board.png` and `catalogue.png` may paint some towers in the wrong
  colours (a red Mortar hip, a lilac Obelisk) compared with the live game. This is unverified, and the cause is
  unknown; render the "before" pictures fresh.

## What this feature adds

### Board
- A dark floor in each level's hue, at OKLCH lightness about 0.19 (Iron Crossing `#121417`), with a faint haze and
  motif. Iron Crossing's rivet dots go, and cast shadows mix toward black.
- Path marks closer to `v1.5`:
  - a chevron every 3 cells instead of every 1.5, at about 80% of today's size;
  - no pulse and no wake;
  - the dashes back at `v1.5`'s faint ink.

### Enemies (`crowd-v15-flat-main.png`)
- Faceted, low-poly beings: prisms, pyramids, slabs, wedges and gem heads in flat tones, each face toned by which way
  it faces the light. No brush dabs, no wobble.
- Each body's plan echoes its old shape. The starting proposal:

  | Old shape | New body |
  |---|---|
  | Walker circle | octagonal hooded cone |
  | Knight square | slab with a shield |
  | Runner triangle | wedge pointing along its path |
  | Skirmisher diamond | bipyramid |
  | Golem and Warden stars | star prisms |
  | Keeper hourglass | two pyramids tip to tip |

- They face where they walk, and keep the two warm eyes on the front face.
- Radius about 0.75x today: Walker 7 px, Knight ranks 6.5 / 6.9 / 7.4 / 8.2 / 10, Warden 20. Squat, with the top no
  higher than about 0.9 of the radius. Simulated on Iron Crossing's late waves, overlap falls from 38% to about 11%.
- Kept from the revamp: the gait by distance walked, rank shown in the body, cast poses, deaths by material (facets
  falling apart), family palettes.

### Towers (`towers-flat-vs-now.png`, `plinths-p-m-s.png`)
- **Faceted like the enemies:**
  - bodies of flat-faced prisms and frustums in three tones;
  - heads as low-poly forms that still aim;
  - straight edges stay straight;
  - fewer gradients.
- **Plinths.** One shared octagon for every tower, in steps per tier (M). From Tier III the inlay is cut in each
  tower's own `look-flat` shape: Sniper hexagon, Burst diamond, Mortar and Beacon octagon, Scorcher pentagon, Aerie
  hexagon, Obelisk square. Tier IV keeps gold studs, as small pyramids, and loses its halo.
- **Lamps** become small crisp gems in their strength steps, showing state by tone instead of glow radius.
- **Glow stays only where the player acts:** a jammed or blinded tower, an ability ready or charged (as a crisp ring),
  the Nuke's hazard colour, the Beacon's light (as flat bands), the Lit rim (as a crisp ring). Idle glows, baked
  halos and the Tier IV halo go.
- **Shadows and dust:** hard-edged shadows; landing and rising dust becomes stone chips.
- **The Aerie's eggs leave the footing.** Its missiles show as a gauge at its foot instead, like the Mortar's shell
  queue.
  - One pip per missile place: coloured by the missile's kind, hollow when empty, filling while it hatches.
  - It follows the Board readouts switch, as every gauge does.
  - ❔ Where a missile leaves from with no egg to climb out of: ⭐ the spire's tip, or the gauge's pip.
  - ❔ Whether the release-ready cue moves to the gauge or to the spire's lamp: ⭐ the lamp, since a cue to act belongs
    on the tower.
- **Kept exactly:** identity colours, tier trims, every other cue, aiming heads, Tier IV, the towers' life (asleep,
  waking, jammed, glint).

### Effects: one shape per category, no puffs
- **Shots:** a head and one tapered tail in the tower's own colour, so the old tails come back. Smooth between ticks,
  with no head glow except on crits. ✅ Shipped for the Mortar and the Aerie, each kind in its own colours; with them
  the muzzle's smoke, the foot dust and the pump steam became thin wisps.
- **Impacts:** one crisp polygon flash (at most about 0.15 s) and the marks of its reach in the payload's colour,
  growing smoothly. The fireball lumps, dust walls, smoke and vapour, the miss puff and the cast bloom go. The
  Mortar's blasts are spelled out below.
- **Statuses:** one crisp mark per status in a fixed place on the body, with no halos or clouds. Every status still
  shows.

  | Status | Proposed mark |
  |---|---|
  | Burning | one crisp flame crown on top |
  | Poison | one or two crisp bubbles |
  | Healing | one rising plus per heal |
  | Irradiated | two crisp motes |
  | Dazed | three crisp stars, as at `look-flat` |
  | Chilled | a blue tint and a crisp ice rim |

- **Grounds:** a flat field with a hairline edge, and no glow on ground fire. Fallout becomes a flat field, a hairline
  and one still hazard mark (`look-flat` had a trefoil), so rising motes mean only "this enemy is irradiated".
- **Colour fixes:**
  - the Sniper's wake in Sniper green;
  - a ring takes the colour of what made it, and white means range only.
- **Kept:** the hex aura, the ice hexagon, the softened Nuke light, the lightning.

### Mortar blasts
The blasts have shipped since, in another shape than this rule: what is said here of the reach, the thrown pieces, the
scorch and the Nuke is a record. "In flight" still holds.
- **In flight:** the shell and one tapered tail, in place of the trail of puffs.
  - ✅ The tail's colour is the shell kind's, so what is coming reads before it lands. Turned down: the Mortar's own,
    as the rule for shots says.
- **The reach: a filled core and a hairline edge.**
  - The full-damage core flashes for a moment as a flat see-through disc in the payload's colour, on the ground under
    whatever stands.
  - The edge is one thin ring.
  - Area against line can't be mistaken for each other, and overlapping blasts stay readable.
- **The kind: its colour and one thrown shape each,** a few crisp flat pieces, capped, with no smoke:

  | Shell | Thrown |
  |---|---|
  | Normal, Heavy | stone chips; the Heavy's larger and further |
  | Shrapnel | slivers flying out to the edge |
  | Concussion | one thick band running out |
  | Napalm | flame tongues |
  | Tar | drops |
  | Cryo | shards |

- **After it:** a payload's ground as every ground is drawn here, a flat field with a hairline edge.
  - ❔ The scorch a Normal or Heavy leaves: ⭐ one flat dark mark that fades; or none.
- **The Nuke** keeps its mushroom, re-cut in the flame's flat layers, and its softened light.
- **Why it should cost less.** Today a Concussion places 14 dust lumps and a Napalm 8 fires and 3 smokes, each a kept
  picture, and the Mortar's shells and blasts paint 5.5 ms against a share of 3.5 (`TODO.md`, "Paint families over
  their share at 2x"). A disc, a ring, a flash and a handful of chips are fewer pieces, all flat. This is an
  expectation, to be measured on the `zones` loadout.

### Hex of Doom
- **No head flies in.** A doomed enemy wears the plain Doom aura while the hex runs, as today.
- **The rim grows into the head.** In the last 0.75 s before the Doom pays out, horns rise from the aura and jaws form
  round the enemy, so the enemy stands inside a demon's head drawn as an outline. This is the time today's dive takes.
- **The bite.** The jaws snap shut over the body with one crisp flash in Doom's violet, then fade. No bones and no
  daze.
- A Doom ended early snaps at once, with no growth, as today's quick bite does.
- The head is an outline only, so the enemy stays visible inside it until the snap.
- ❔ How a stronger Doom shows in the head: ⭐ a brighter flash at the snap and hardly its size, as today's head does;
  or a larger head.
- ❔ What the other hexes' sectors of the aura do while the Doom's grows: ⭐ they stay, and only the Doom's part
  grows; or they fade for the bite.

### Scorcher stream: the old flat flame, refined (`flame-flat-main-concept.png`, left column)
`look-flat`'s flame is the model: how it danced, how its inner flames looked like fire, and how its front was shaped.
It replaces F1b. `flame-variants.png` and `flame-f1b-late-game.png` no longer show the direction.
- **The cone.**
  - It leaves the nozzle's mouth narrow, so the flame comes from the turret. Its sides are slightly curved: they bow
    out and meet the true wedge within about the first third of the reach.
  - From there to the front it is the true wedge.
  - The front stays sharp: teeth, as in `look-flat`.
- **The dance.** Odd and even teeth swap: while the odd ones reach forward the even ones pull back, then the other
  way round. They swing about 8% either side of the true reach, so the middle of the toothed front is where the fire
  really ends. The motion is continuous on the interpolated tick clock.
- **Inner flames.**
  - Every flame has a small heart in a lighter orange, so a bare Scorcher's stream reads as fire.
  - Yellow, blue and white appear only when bought: Core (25% of the width; yellow, blue under Blue Flame) and Blue
    Flame (60%; white), as flame-shaped tongues at the bands' true widths, their tips ending just short of the front.
- **The fires.**
  - Dragon's Breath takes the plain fire's colours and is told by shape alone: the whole stream is two or three
    S-curved ribbons twining along the wedge, with the floor showing through the gaps. It is the long stream with a
    short breath between, and the ribbons read as a breath that keeps coming.
  - Soulfire keeps its blue and violet.
  - ❔ Soulfire's front: ⭐ `look-flat`'s ripple, without its halo; or the plain fire's teeth.
- **Cheap on purpose.**
  - Flat fills only: no glows, smoke or halos.
  - ❔ Sparks: ⭐ none, as F1b had it; or `look-flat`'s few sparks off the stream.
  - Every stream of one fire is filled as one shape per layer, as in `look-flat`.
  - The teeth's swap is one number per frame, not a roll per tip.
  - The curves and the ribbons are new work for the painter, so F1b's estimate (about 1.06 ms for nine streams at 2x,
    against 2.35 ms today) no longer holds. The flame is measured again before it is approved.
- **Accepted consequences.**
  - Right beside the tower the drawn flame is narrower than the wedge that burns. Enemies rarely stand there.
  - The Dragon's ribbons cover less ground than the stream burns, so its wedge reads the least exactly of the fires.
  - The deep red is no longer a fire's colour. The Dragon's Scorcher keeps its own look as a tower.

### Burning enemies and the burn rim (`burn-rim-ladder.png`)
- **The silhouette.** A burning enemy keeps its own walking picture and keeps striding. Over it go a near-black char
  silhouette and the smeared rim below. The burn's own flame crown stays, without a halo. The heat pool, the gradient
  licks and the soft rim go.
- **The rim is smeared along the flame.**
  - Its upstream half trails into the body, and its downstream half trails out into space, as if the stream blew it
    through the enemy. So the rim also shows where the fire comes from.
  - It is built from the one kept rim picture, drawn two or three times, each copy a step further downstream and
    fainter. No picture is kept per direction.
  - With several streams on one enemy, it follows the hottest.
  - Fire is then the only soft, directional rim. Chill's ice rim, a boon's rim and the shock's rim stay crisp lines
    on the outline, drawn over it, so all of them show at once.
  - ❔ To judge on the render: whether the seven rung colours still read on a smeared rim, where the dark keyline
    goes, and whether the flame tongue on the downstream shoulder is still needed beside the smear (⭐ dropped).
- **The rim's rung** shows how hard the enemy is really burning: the fuel poured into it, counted as the enemy keeps
  it.
  - What counts: its magic resist, Magic and Damage over time taken %, Vulnerable, Priority, Toll, Resolve, Unravel
    and Tenacity.
  - Shields and Insulation stay out: a shield absorbs only until it breaks, and Insulation takes a flat amount off
    each burn tick.
  - Upgrades matter only through the fuel they add.
- **Recalculated every frame** from the streams touching the enemy now: a reloading Scorcher counts nothing. All
  Scorchers on the enemy add up, with no cap per Scorcher.
- **Seven rungs.** The thresholds are starting values in fuel kept per second:

  | Rung | From | Fire | Soulfire | Example |
  |---|---|---|---|---|
  | R1 | any | ember red | indigo | a bare Scorcher |
  | R2 | 28 | orange | violet | Hot Flame, or Core on the axis |
  | R3 | 45 | amber | lilac | more upgrades, Napalm ground, Dragon's Breath |
  | R4 | 72 | yellow | pale lilac | one fully upgraded Scorcher |
  | R5 | 115 | white-hot | white | one Scorcher at its peak, Thermal Shock |
  | R6 | 184 | teal | teal | two or more Scorchers |
  | R7 | 294 | teal, and the bones show | same | three Scorchers, or Meltdown on a heavily armoured boss |

  Dragon's Breath feeds ordinary burn, so it climbs the fire ladder. With both pools fed, the rim takes the family
  of the pool fed more.
- **Bones at R7, from any source.** Warm white-hot bones show inside the charred body, after the Stormcaller shock's
  skeleton. Bones then mean "hurt to the bone": overwhelming damage, by a lightning crit or by fire. Because the rim is
  recalculated every frame, the bones show only while the streams touch, like an X-ray flash.

### Bars and signals
- **Bars: plate A** (`bars-options.png`).
  - `look-flat`'s dark track behind the whole stack, as a plate with cut corners, and flat fills.
  - The shield and the cast each on their own row, and the diamond past the cast's end kept.
  - Heights snapped to whole screen pixels.
- **Board readouts stay On by default.** Both the game and the harness are tuned for all-on; a player may still
  switch them off for a clean board.
- **Crowds: fitted beads per enemy.**
  - A belt takes the form its room allows. With no neighbour's belt in the way it is symbols, as today. Otherwise it
    is beads no wider than its own body: three, then a dot for the rest.
  - The two forms cross-fade, so nothing blinks as a crowd bunches and spreads.
  - Every enemy keeps its own belt, so every mark stays on the enemy that carries it, and nothing merges into a band.
  - In a crowd only colour tells the marks apart. Hovering or selecting an enemy shows its symbols, and selecting a
    tower still brings that tower's marks forward on every enemy.
  - ❔ Whether the zoom rule (beads below 1.5x) folds into this one rule: ⭐ yes, since at low zoom nothing fits; or
    both rules stay.
- Readout rows sized to the smaller bodies.
- The upgrade arrow loses its halo. It already shows only while the tower can pay for an upgrade
  (`TowerSpriteFrameBuilder.upgradeReady`), so "only when affordable" changes nothing.
- Rank badges and affix pips always show: the Board readouts switch does not cover them.
- Symbols keep their size.

### Out of scope
- Any change to a number of the game: damage, fuel, ranges, prices.
- Panels, the toolbar and the art of the level select.

## Interconnections

- **Floating damage numbers** (`FEATURE-floating-damage-numbers.md`): built and awaiting the live review. Its digits
  sit on this same board; how dense they are in a crowd is an open question below.
- **Tower gauges** (shipped): the readouts switch covers them. Their place at the towers' foot meets the new plinths.
  The Aerie gains a gauge, which that request had ruled out because the nest showed its missiles.
- **The Stormcaller's shock** already draws a silhouette, a rim and, on a crit, bones. The burn overlay shares that
  grammar, and bones gain a second meaning, overwhelming fire. The Doom brings no third.
- **Hex auras** (shipped): the Doom's head now grows out of the aura that request drew, instead of diving onto it.
- **The harness self-check** was built apart from this feature: a run on a slow machine gives no verdict.

## Constraints and open risks

- **It reverses recorded choices,** and each needs its record updated with it:
  - `docs/UI.md` §3 rule 1 ("not dark");
  - §8's introduction and rule 3 (a lit, mid-dark floor);
  - §8 rule 9 (fields get gradients), against flat fields;
  - §8's "One vocabulary for effects" (puffs);
  - the enemy revamp's "cuter, less mathematical" decision;
  - the effects revamp's R75 (the burning body stands still) and R82 (the tongues fanned to the cone);
  - the effects revamp's R31 and R52 (two rings for a blast's core and edge), against a disc and a hairline;
  - the Doom's bite as approved on 2026-12-02 (a painted head diving from above);
  - the tower revamp's round steps for every footing, chosen only because no flat-faced mass existed then;
  - the tower revamp's nest of eggs, and the tower gauges' "No gauge for the Aerie".
- **The smeared burn rim is the one soft edge this request adds,** against its own rule of crisp shapes, and beside
  the effects revamp's rule that a soft glow round an outline is a hex's aura alone. It differs by being directional
  and stepped, not a glow all round; the render must show that it does not read as a hex.
- **The enemy's radius is read by one rule only: the click that selects an enemy** (`EnemySelection`, with a least
  reach). Hits, targeting, ranges and auras do not read it (`shipped/FEATURE-enemy-visual-revamp.md`, "Click reach").
  Smaller bodies are therefore harder to click, down to that least reach, and change nothing else.
- **Fitted beads carry the crowd.** Symbols keep their size while bodies shrink, so neighbours' belts would overlap in
  nearly every wave: beads are the common form in play, and symbols the form of a lone or inspected enemy.
- **The dark floor has a price.** The board no longer reads as a lit slab against the panels. Level floors move
  closer together, so a level's identity rides on its lanes and light.
- **Readability and contrast are measured, not tested:** rule 6 (3:1 for what stands) and rule 7 (siblings apart)
  through the `LookChecks` report.
- **The burn rim is a figure the player decides on**: it tells whether fire works on an enemy. It reads the engine's
  damage rules; the UI may not compute them itself.
- **Faceted art at small sizes:**
  - at 1x, a face under about 3 px blurs, so designs need a few big faces;
  - a head kept at 32 facings may jump visibly between tones as it turns;
  - bones on a 0.75x body read as a pale core at 1x.
- **More rim pictures:** 12 colours against today's 8, about 220 KB of pictures per enemy look in play.
- **The art sheets in `docs/art`** are re-rendered after any look change.
- **Every change is judged by the harness against a baseline of the unchanged tree,** taken in the same session, on
  both loadouts, with nothing else running.

## Decisions made

Each was picked by the requester on 2026-12-08 in the review rounds.

- ✅ **Floor lightness about 0.19.** Turned down: 0.16, nearest the old black; 0.22.
- ✅ **Enemies keep their two eyes** on the front facet. Turned down: pure facets, stricter to The Witness.
- ✅ **Enemies at about 0.75x today's radius.** Turned down: `look-flat`'s sizes (about 0.69x).
- ✅ **Board readouts On by default, with the game and harness tuned for it.** Turned down: "Selected only" by
  default.
- ✅ **Rising signs: every status still shows**, each as one crisp mark instead of a cloud.
- ✅ **Fallout:** a still hazard mark instead of rising motes.
- ✅ **Path chevrons:** partly reverted (sparser, no pulse or wake) and a little smaller.
- ✅ **Symbols keep their size.** Turned down: 10 to 7 px, since the detail is liked and the floor rarely binds at play
  zoom.
- ✅ **Towers join the faceted style.** Turned down: towers kept as they are.
- ✅ **Plinths: a shared octagon with each tower's own shape in the Tier III-IV inlay (M).** Turned down:
  - P, a polygon per tower: a patchwork in dense blocks, and only about five shapes stay distinct at 1x;
  - S, a plain shared octagon: loses the signature;
  - `look-flat`'s exact set: its round and near-round plinths read as area marks.
- ✅ **Bars: plate A.** Turned down: B, A with quarter notches.
- ✅ **Upgrade arrow only when affordable.**
- ❌ **Scorcher stream F1b,** replaced in round six by the old flat flame, refined (below). It had been picked over:
  - F1, the cone muddy on the dark floor;
  - F2, opaque: hides the ground, and its orange competes with the Core band;
  - F3, faceted tongues: costs about 50% more, and Blue Flame's white hides the tongues;
  - F4, length steps: crosses the bands into a checked pattern.
- ✅ **Burn rims never depend on an upgrade, only on fuel; seven rungs; teal for the top two.** Turned down:
  - ice blue, which reads as Chill exactly where Thermal Shock burns;
  - violet, which clashes with Soulfire and Doom.
- ✅ **The rim measures the fuel the enemy keeps, after its defences.** Turned down:
  - fuel poured, which glows brightest on enemies that resist it;
  - poured plus a broken rim when resisted: two messages on a 2 px line.
- ✅ **No cap per Scorcher.** A boss melted by one Meltdown Scorcher shows it. This relaxes the earlier wish that
  some colours stay out of one tower's reach: one plain Scorcher alone tops out at R5. Turned down:
  - a cap at one tower's peak;
  - teal only from two Scorchers.
- ✅ **No hold through the reload:** the rim follows the streams touching now, and a reloading Scorcher counts
  nothing. Accepted consequence: two Scorchers out of step add up only while their streams overlap
  (`burn-rim-reload.png`). Turned down: each Scorcher counting until its next stream.
- ✅ **Bones at R7, from any source.** Turned down: Meltdown only, which would hide combined fire's payoff.
- ❌ **Crowded readouts: one belt per clump (C),** replaced in round six by fitted beads (below). It had been picked
  over F, every belt with the rest faded, which keeps the band, only dimmer, and paints the most.

Round six, decided in words and from sketches; each is still to be seen on a render:

- ✅ **The flame is `look-flat`'s, refined.** The requester liked how it danced, how its inner flames looked like
  fire and how its front was shaped. Turned down: F1b's straight bands, the most exact and the least like fire.
- ✅ **Slightly curved sides, a sharp toothed front.**
- ✅ **Odd and even teeth swap, about 8% either side of the true reach.** Turned down:
  - only short of the reach: nothing drawn where nothing burns, but an enemy at the very end burns inside a gap;
  - free, up to 25% past it as in `look-flat`: flame drawn over enemies it does not burn.
- ✅ **The flame leaves the nozzle and bows out to the true wedge.** Turned down:
  - the true wedge from under the turret: exact, but the flame seems to come from under the tower;
  - the true wedge cut at the nozzle, F1b's pale root: it does not look poured from the nozzle.
- ✅ **An orange heart on every flame; Core and Blue Flame as tongues only when bought, at their true widths.** Turned
  down:
  - exactly `look-flat`: a pale-yellow heart on a bare Scorcher, so bare and Core differ by size only, and tongues
    that end well short of the reach;
  - F1b's straight bands.
- ✅ **Dragon's Breath in the plain fire's colours, as twisting ribbons.** Turned down:
  - its own deep red;
  - rolling lobes at the front;
  - a forked jet of three tongues;
  - a lance with barbs.
- ✅ **The Doom's head grows from its rim in the last moment before the bite.** Turned down:
  - the head flying in, as today;
  - horns that grow as the Doom stores damage: every doomed enemy carries horns;
  - a head forming over the whole Doom, as a countdown: the most shapes on a crowded board.
- ✅ **The Doom's bite is the jaws only.** Turned down:
  - violet bones at the snap: a third meaning for bones;
  - bones and the Dazed status: a rule change.
- ✅ **The Aerie's eggs go; its missiles show as a gauge at its foot.** Turned down: showing them only on a selected
  or hovered tower; the Info pane only.
- ✅ **A blast's reach is a filled core and a hairline edge.** Turned down:
  - two crisp rings: many blasts make many circles;
  - the edge ring only: where full damage ends is lost.
- ✅ **A shell kind is told by its colour and one thrown shape.** Turned down: colour and ground only, since Normal,
  Heavy, Shrapnel and Concussion leave no ground and share a colour.
- ✅ **The fire rim is smeared along the flame, and the crisp rims lie over it.** The requester's idea. Turned down:
  - all rims layered as lines: about 6 px on a body 14 px wide at 1x;
  - one winner on the outline, the others as marks: chill on a burning enemy shrinks to a mark.
- ✅ **Crowded readouts: fitted beads per enemy.** One belt per clump shows one enemy's marks as if they were the
  clump's: a single-target mark on the second enemy vanishes, one on the front enemy seems to cover all, and the
  belt's content jumps when the front enemy dies or is overtaken. Turned down:
  - a clump belt of what most of the clump carries: needs clump detection and a "most of" rule, and still jumps;
  - C as it was.
- ✅ **The Board readouts switch stays as it is:** rank badges and affix pips always show, since they say what an
  enemy is. Turned down: Off hiding them too.
- ✅ **The harness self-check was wanted on its own,** not as part of this feature. Shipped on 2026-12-08.

## Open questions

- ❔ **Per-look designs.** Each enemy's and tower's faceted design: the body plans above and the tower silhouettes
  are starting proposals, to be judged on rendered pilots.
- ❔ **The details marked ❔ above,** each with its proposed pick: the Aerie's launch point and release cue, the
  scorch, the Doom's strength and the other hexes' sectors, Soulfire's front, sparks, the smeared rim's keyline and
  tongue, and the zoom rule for beads.
- ❔ **Flame cone colour.** F1b's cone read rust-red on the dark floor. The new flame starts from `look-flat`'s
  colours: ⭐ those, lifted until the cone reads as fire at floor lightness 0.19; or F2's orange, kept see-through.
- ❔ **A burning enemy that no stream touches** (its Scorcher reloads, or it has walked out) still burns from its
  pool. The rim is off then, by the "no hold" decision. What of the rest: ⭐ the flame crown alone, with the body in
  its own colours, so char and rim together mean "fed now"; or the char silhouette stays for as long as it burns.
- ❔ **Statuses the mark table leaves out:** bleeding, Soulfire's burn, tarred, anchored, dragged. ⭐ Each keeps today's
  sign, redrawn crisp with no halo; or a new mark for each, designed with the pilots.
- ❔ **Damage numbers in a crowd.** They were to follow the clump rule, which is gone. ⭐ Leave it to the density rule
  of `FEATURE-floating-damage-numbers.md`, decided at its live review; or a crowd rule here.
- ❔ **Thresholds.** The rungs' fuel values are starting points from measured builds. They are to be judged in play,
  with the bones at R7.

## External review, round seven

Held on 2026-12-08 as an outside review that treats nothing above as settled. Three readers each checked this request
against one earlier record: the effects revamp and its R table, the tower revamp and its R table, and the
implementation plan with its performance log and journal. A fourth read the enemy revamp, the UI guide and the art.
Every point here is a finding or a proposal for the requester, not a decision. The lists of what is not stated are to
be confirmed row by row when the coverage table (step 4 below) is written.

### Will it fix what the painterly revamp broke?

| Complaint | What the request does | Verdict |
|---|---|---|
| The board is no longer black | Floor at 0.19 | Fixed, cheaply. Its own mock shows it does not fix the crowd |
| Enemies are too big and overlap | Radius 0.75x | Fixed by arithmetic, and it needs no new art: today's beings can be drawn smaller |
| The crowd is one unreadable mass | Smaller bodies, beads in crowds | In doubt. Bodies shrink while every sign round them keeps its size, and signs are added |
| Effects can't be told apart | No puffs, no glows, one crisp shape | Partly. The puffs go, but most effects have no stated new shape, so one crisp recipe may replace one soft one |

- **The signs, not the bodies, may be the crowd.** One enemy with its readouts is 44 px tall today, and that is
  named as a problem above. The request then shrinks the body, keeps symbols at their size, gives the bars more rows,
  and adds a smeared rim under crisp rims and an outline head for the Doom. No target height or count is set.
- **Faceted bodies are the largest bet and have the least evidence.**
  - Every crowd picture here compares flat tokens with painted beings. No faceted being has been drawn in a crowd.
  - The earlier faceted concept (`shipped/enemy-visual-revamp-art/figures-pilots.png`) reads darker and less distinct
    at 1x than the tokens beside it, and was turned down on 2026-11-30.
  - That concept's journal found from renders that squat faceted bodies "looked worse than today's tokens: gem-like
    blobs", and that standing figures about two radii tall read as beings. This request asks for squat bodies, the top
    no higher than 0.9 of the radius.
  - Faceting answers a wish for polygons, which is a fair wish. It is not shown to reduce crowding.
- **Faceted towers are not asked for by the complaint.** It names enemies, effects and the floor, and the requester
  likes the towers one by one. What the request measures against towers lies round them: lamp glows, halos, soft
  shadows, dust. Towers paint within their share. The one comparison sheet uses art this request itself calls
  possibly wrong. Redrawing 17 tower looks would be the third tower art pass in three weeks.
- **It adds new unrest.**
  - The burn rim, and the bones at R7, switch on and off with the stream on every burning enemy, on the busiest
    lanes. (Reviewed when that was 1 s on and 2 s off; on oil it is about even, and steadier under Dragon's Breath.)
  - The burn an enemy carries after the fire shows no strength anywhere, which the effects revamp's R18 protected.
  - The flame is drawn narrower than it burns beside the tower, and the Dragon's ribbons cover less than they burn.
- **The paint is likelier to grow than to shrink.** Several asks go back to drawing live what the last build had to
  keep as pictures to fit the budget: the flame's merged curved fills, rings that grow smoothly (R76 and R77 stepped
  them for cost), a striding burning body (R75 stopped it for cost), and two or three more blits for each burning
  enemy on a board where enemies already take 4.06 of their 4.0 ms. Smaller bodies, fewer status emissions and no
  idle glows should save some. The 2x paint has also drifted from 11.8 ms to 13.6-14.8 ms since 2026-12-03, and only
  part of that is explained.
- **The way it is being decided repeats the way the revamp failed.** The painterly looks were approved one by one on
  sheets and failed together in play. Every mock here is again a still or a single piece, and round six was decided
  from words and text sketches. Nothing in the request is accepted on a board in play.

### Is it clear enough to plan from?

No. The same things were missing from the revamp requests, and the plan and the build then filled them without the
requester: 34 looks were cut or changed "by the orchestrator under the owner's delegation" (the effects R72-R91 and
the towers R21-R34).

- **Rules stand in for lists.** The request has no inventory of what the board shows. This is how features were
  swallowed last time, and the kinds of things lost then are the kinds missing now:
  - amounts shown by count or size (flames by fuel left, plus signs by heal rate, stacks filling to a cap);
  - a second channel beside colour (a cast's ring shape, a curse's glyph);
  - rare states (hidden enemies, a cast bar's states, things that must read while paused);
  - identities beyond the base towers (Ruby, Shade, White, Bloodstone, the runes, Soulfire);
  - whatever no sheet happened to draw.
- **"Kept exactly: every other cue" is not coverage.** Most tower cues are drawn with what the same section removes:
  the lamp carries eight states by its strength, Deep Breath is a glow that widens, several picks are baked halos.
- **✅ means two things:** settled, and settled as a direction that has not been seen. Replaced decisions and replaced
  art stay inline beside live ones.
- **There is no definition of done:** no acceptance line for any look, no measure of crowd readability, no paint
  target ("room to spare" has no number), and no word on who approves a look during the build or what may be cut for
  cost.
- **Round six prescribes implementation,** which a request here should not: the rim "drawn two or three times", the
  teeth as "one number per frame".
- **About eight features share one request,** with no order between them, though they depend on each other: the floor
  before the flame's colours and the rim ladder, the body size before the readout rows and beads, the plinths before
  the gauges.
- **Nothing says what becomes of the painterly look:** deleted, kept behind a switch, or left at its tag
  (`look-painterly` exists). Panels are out of scope, yet tiles and the Info pane paint the same tower pictures.

### What the request contradicts without saying so

Each is a recorded item the request's rules would undo. None is in "It reverses recorded choices" above. An R number
is the effects revamp's (`shipped/FEATURE-effects-visual-revamp.md`) unless the row says otherwise.

| Request | Undoes | ❔ |
|---|---|---|
| "White means range only" | R12: a tower's range is a hairline in its own colour | ⭐ keep R12, and make white no rule at all; or range goes white |
| "The miss puff goes" | R15: the puff replaced the word "miss", so a dodge would show nothing | ⭐ a crisp mark of its own; or nothing |
| Fallout's still hazard mark | R2: the trefoil was removed on purpose | ⭐ a mark that is not the trefoil; or R2 is reversed knowingly |
| Bars as plate A, the cast on its own row | R10, R11, and R27's cast states | each state of the cast bar restated on plate A |
| Rings and marks "growing smoothly" | R76, R77: the build drew them in 8 and 16 kept steps to fit the paint budget, though the request had asked for smooth | ⭐ more steps, still kept; or live, if measured within budget |
| "No pulse and no wake" on the path | R17, R35: chevrons that travel along a trail | whether chevrons still travel is not said |
| The Doom's head as an outline grown from the rim | The hex auras request mocked a maw of "two crescents of teeth" and turned it down as "neither a mouth nor a creature"; the shipped head has a brow, horns, a jaw and two eyes to read at 1x | ⭐ the grown head keeps flat masses and its eyes; or outline only, if a render at 1x reads |
| The same, for the curse in flight | R51: the curse that flies is the head that bites | what the curse in flight shows now |
| Beads as the common form in a crowd | `docs/UI.md` §3 rule 3, "colour is never the only signal", and R58: a sign fills by its stacks to a cap | ⭐ beads differ by shape as well; or beads only below a zoom, as today |
| One fixed mark per status | R22, R24, R45: strength shown by how many and how large | ⭐ one mark in two or three sizes; or strength dropped from the board |
| Flat fields with a hairline | R1, R3, R34, R71, R74: what stands on a zone tells its kind, and its dying down is the cue that the zone ends | ⭐ one crisp standing mark per kind; or fields told by colour alone |
| Lamps as gems, state by tone | The tower revamp's R23 (Deep Breath is one glow that widens), and the lamp's strength, which carries asleep, awake, gathering, acting, rising, a tier waiting and guttering | each lamp state restated as a tone |
| The Beacon's light as flat bands | R33, R55: the Prism's edge leaning to each lit tower's colour, the beam on a lit enemy | restated per pick |
| The Aerie's gauge follows the readouts switch | The nest was always on; the gauges request's Q6 keeps art beside every gauge | ⭐ the count stays readable with readouts Off, by the spire's lamp; or it is hidden then |
| Bones at R7 | R37: bones mean a lightning crit | a shocked, burning boss reads as either |

### What the request does not state

- **Enemy abilities, the whole family:** the wind-up, the seven ring shapes and their colours, death and replace
  casts, aura breath, Gust streaks, the spawn burst, the disruption ring, the hex bolt at a tower. "A ring takes the
  colour of what made it" does not say whether that is the caster, the family or the status given.
- **Statuses beyond the mark table:** the shield's egg, its flare and pop; the ghost of a hidden enemy and its faint
  signs; Ruby and Shade ice and their thaws; Silenced's bubble; the boons' rim colours and motion streaks; Toll's
  ripple; the pop when a status lands and its fade.
- **Hidden enemies at all.** A pale ghost on a floor at 0.19 stands out more than today, and what a hidden enemy may
  show is a rule about what the player may know.
- **Shots other than the Mortar's:** the Sniper's rounds and laser, ricochet and shrapnel fragments, spell orbs,
  curses with their glyph, sparks and souls flying home, the reveal ray and Spotlight beam, the Thunderstrike, the
  missile kinds. "A tail in the tower's own colour" would erase the colours that tell them apart.
- **Impacts other than the Mortar's:** the execution, the crit burst, the storm's crackle, spell blasts' core and
  edge, the shadow strike. The Flare shell is missing from the Mortar's table.
- **Zones other than fallout:** healing, haste, the ward mine, blinding, the Flare's light, the Obelisk's fields, the
  Sundial's shadow, Ice Wake, and overlapping fields of different kinds.
- **Tower moments:** the casing, the carried shell, frenzy embers, the muzzle blast, reload steam, the sold tower's
  puff. The Aerie's birds are not mentioned, though their eggs go.
- **Tower cues, per tower.** Every `TowerCue`, every field of `TowerLife` and every pick's look needs a row. The
  plinth inlays name seven towers for 17 looks, and give the Sniper and the Aerie the same hexagon and the Mortar and
  the Beacon an octagon inside an octagon.
- **Signals:** the refund coin, the selected footing's light, the placement hover, corner marks.
- **The 44 enemy looks:** six body plans and three radii are given.

### Where it meets the frame pipeline

- **The frame build does not know the zoom.** Beads or symbols is the painter's choice today for that reason. A belt
  that fits "its room" in screen pixels is therefore decided where it is painted.
- **A cross-fade is state between frames,** which the frame build may not keep without a decision record. ⭐ The blend
  is a function of the room a belt has, not of time, so nothing is stored; or a decision record.
- **The frame knows no enemy under the pointer** (the effects revamp's R88 was cut for it). "Hovering shows its
  symbols" has no source. ⭐ Selection only; or the painter reads the pointer.
- **The burn rim has no engine contract.** Today the UI computes heat from the fuel poured. "Fuel kept" needs an
  answer from the engine for each enemy and pool, with tests, since the request calls it a figure the player decides
  on. Open inside it:
  - whether burning ground and a Napalm blast count as "streams touching now" (the ladder's own R3 example says so,
    the rule does not), and which way the smear points with no stream;
  - Insulation is left out, so the rim glows brightest on an enemy it barely burns, the case "fuel kept" was chosen
    to avoid;
  - the thresholds are in fuel kept, their examples in fuel poured.
- **"The one kept rim picture" is not one picture** once the burning body strides: it is one for each stride pose,
  facing and rung colour, on a store sized for the still pose.
- **A tone jump between facings** would show on every faceted body as it turns, not only on a head: bodies are kept
  in 32 facings.

### Proposed order from here

1. **Read the baseline first.** Run the harness with `--shares` on unchanged `main` and account for the drift since
   2026-12-03. The harness self-check it needed has shipped: a run on a slow machine gives no
   verdict.
2. **A ladder of one scene in play,** before any more single-piece renders. The same late Iron Crossing wave, as a
   short clip at 1x and 2.16x, with one change added per step:
   1. today;
   2. the dark floor;
   3. today's painted beings at 0.75x;
   4. the readouts thinned: plate A bars, belts fitted, no arrow halo;
   5. effects without puffs and idle glows.

   The floor and the radius are parameters, so the first three steps cost little. The step where the mass breaks
   apart says what the fix is. Faceted pilots then go into this same crowd, not onto a sheet.
3. **Say what done means.** ❔ Proposed measures, each needing the requester's number:
   - overlapping neighbour pairs on that wave (simulated at about 11% for 0.75x);
   - the height of one enemy with every readout, against its body;
   - a list of the pairs that are confused today (the eight puffs, the white rings, fallout and irradiated), each told
     apart in a grey render at 1x;
   - a 2x paint target on every loadout;
   - acceptance on a board in play, not on a sheet.
4. **Write the coverage table:** one row for everything the board shows, taken from the code's own lists (`TowerLook`,
   `TowerCue`, `TowerLife`, `SignPlace`, `EffectLook`, `BlastLook`, the enemy looks, the sealed draw records), saying
   redrawn, kept or removed, and how it is accepted. The lists above seed it.
5. **Split the request** into ones that ship alone, in this order, each with its own gate:
   1. the board: floor, path marks, body size, bars, belts, arrow;
   2. effects: the vocabulary, the Mortar's blasts, the Doom;
   3. fire: the flame, the burn rim and its engine contract;
   4. faceted enemies, after their pilots stand in the crowd;
   5. towers. ⭐ First only what lies round them (lamps, halos, shadows, dust, plinths, the Aerie's gauge), with the
      bodies decided once faceted enemies stand beside today's towers; or all 17 looks redrawn now.
6. **Answer the ❔ above,** the contradictions first.
7. **Give the build its rules:** who approves a look, what an implementer may cut for cost, that every cut is
   recorded before it merges, and a fallback for each costly piece (the smear, the striding burn, the ribbons, smooth
   rings).
8. **Tidy the request:** one meaning for ✅, replaced decisions and art moved to a history section, the implementation
   notes of round six removed, and what happens to the painterly look said.

## Art

All files are in `docs/features/board-clarity-art/`. They are mocks and lab renders for discussion, not the final
look.

| File | What it shows |
|---|---|
| `crowd-v15-flat-main.png` | the same 30 spawns and 16 towers at the same tick: `v1.5`, `look-flat`, `main` |
| `floor-today-dark-black.png` | `main` with only the floor changed: today's, the dark floor at 0.19, the old black |
| `towers-flat-vs-now.png` | towers at Tier II-III, `look-flat` (top) against today |
| `plinths-p-m-s.png` | plinth options P, M (chosen), S in a dense block. The bodies are one placeholder gem |
| `bars-options.png` | bars: `look-flat`, today, A (chosen), B, at 1x and 2.16x on both floors |
| `flame-flat-main-concept.png` | the Scorcher in every variant: `look-flat` (the model for the new flame), today, the approved concept |
| `flame-variants.png` | today and F1, F1b, F2, F3, F4, painted by the game's pipeline on the dark floor. Burning enemies are today's bodies. F1b was chosen, then replaced in round six |
| `flame-f1b-late-game.png` | three upgraded Scorchers in F1b (replaced), with a teal R6 rim on the enemy two of them feed |
| `burn-rim-ladder.png` | rungs R1-R7 for fire and Soulfire, with and without the keyline, against the cone's colours. R7 shows a white inner line here; the decision since is bones |
| `burn-rim-reload.png` | the reload question: the rim with and without a hold (no hold chosen) |
| `crowd-belts-today-vs-c.png` | real renders: a single-file crowd's belts today, one belt per clump (C, replaced by fitted beads), and the 1x beads, which merge because a row is wider than its body |
