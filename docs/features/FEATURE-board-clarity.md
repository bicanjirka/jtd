# Feature Request: Board clarity

> **Status: brainstorm, not ready for planning and not done.** This records five rounds of review held on
> 2026-12-08. The direction is settled, but many details are still proposals, and the request will be iterated further
> before anyone plans or builds it. Nothing here is built.

## Where we are

- ✅ Settled: everything under "Decisions made", each with what was picked and what was turned down.
- ❔ Open: everything under "Open questions", plus the per-look designs, which have only been sketched.
- Next, in this order:
  1. Another review round with the requester on the open questions, including the Hex of Doom animation (see
     "Later iterations").
  2. Renders of the first faceted pilots: three enemies (Walker, Knight, Golem) and one tower beside today's art, at 1x
     and 2.16x, before any look is decided per enemy or tower.
  3. Only then planning.

Status marks: ✅ settled, ❌ dropped, ❔ needs the requester's answer.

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
- **Budgets** (`td.PerformanceHarness`, p99): tick ≤ 1 ms, frame build ≤ 2 ms and ≤ 1 MB, paint ≤ 12 ms at 1x and
  ≤ 16 ms at 2x. `--shares` times the 2x paint by family against its share:

  | Family | Share (ms) | Measured, Dec 3 (B3) |
  |---|---|---|
  | Ground and fields | 2.0 | 2.66 |
  | On zones | 1.5 | |
  | Towers | 4.0 | 3.41 |
  | Enemies | 4.0 | 3.85 |
  | Shots, impacts, fire | 3.5 | 1.74 |
  | Signals | 1.0 | 1.02 |

  B3 is from `docs/plans/shipped/visual-revamp-perf-log.md`.
- **Unchanged `main` on 2026-12-08, nothing else running:** tick 0.73-0.82, build 0.77-0.87, paint 7.3-7.8 at 1x and
  13.6-14.8 at 2x. Every gate passes, but the 2x margin is thin: it was 11.8 ms on Dec 3, and the tower gauges and
  larger badges added some of the difference.
- **Slow days are the machine.** On 2026-12-07 the same code read about 5x slow in every phase, the tick included.
  The laptop is a hybrid i7-1370P: pinned to its E-cores the harness reads about 2x slow, and three agents working
  alongside make it 1.2-1.4x slow. The harness has no check of how fast the machine is running.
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
  - eight grey or beige puffs: shell, missile and muzzle smoke, steam, and four kinds of dust;
  - warm pale dots: lamps, the shot flash, the flare and the crit flash;
  - one white ring recipe with about ten meanings;
  - fallout and irradiated in the same yellow-green;
  - the Sniper's wake in cream, close to the stone colour.
- **The tails broke.** They became strings of stamps that slide along with the shot. Missile puffs step at 20 Hz
  while the missile moves smoothly, and rings grow in 8 visible steps.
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
  - It is a true wedge from the tower's centre to its reach: 60° and 2.2 cells. It streams for 1 s, then reloads
    for 2 s. Wide Nozzle makes it 120° and 1.95 cells; Long Nozzle 40° and 3.2 cells.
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
- **`look-flat`'s drawing.**
  - The stream was the true wedge: straight sides, a hard start at the nozzle, a toothed front at the reach, and the
    inner bands at their true widths.
  - A burning enemy was a near-black silhouette with one crisp rim.
  - It cost about 30% of all painting, because everything was drawn live per enemy.
- **Burn fuel.**
  - Burn and Soulfire are separate pools of magic damage. Fuel adds up from every source with no cap.
  - Meltdown multiplies a Scorcher's fuel by (1 + 0.006 × armour and plating); Thermal Shock by 1.5 on a chilled
    enemy. Napalm ground feeds 70 fuel/s.
  - Measured fuel per second into one enemy: a fully upgraded Scorcher about 106; with Thermal Shock about 160; with
    Meltdown on an Armored boss Knight about 432, and on Iron + Plated + Armored about 630.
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
- **Kept exactly:** identity colours, tier trims, every cue, aiming heads, Tier IV, the nest clutch, the towers' life
  (asleep, waking, jammed, glint).

### Effects: one shape per category, no puffs
- **Shots:** a head and one tapered tail in the tower's own colour, so the old tails come back. Smooth between ticks,
  with no head glow except on crits.
- **Impacts:** one crisp polygon flash (at most about 0.15 s) and a ring in the payload's colour that grows smoothly.
  The fireball lumps, dust walls, smoke and vapour, the miss puff and the cast bloom go.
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
- **Kept:** the hex aura, the Doom head, the ice hexagon, the softened Nuke light, the lightning.

### Scorcher stream: F1b (`flame-variants.png`, `flame-f1b-late-game.png`)
- **The true wedge, as flat polygons.**
  - A saturated see-through cone, a pale root with a chevron front at the nozzle so the start reads, and a toothed
    front within ±5% of the true reach so the end reads.
  - Core (25% of the width; yellow, blue under Blue Flame) and Blue Flame (60%; white) at their true widths, and only
    when bought.
  - Dragon's Breath keeps its red, Soulfire its blue and violet.
- **Motion:** continuous on the interpolated tick clock; the teeth breathe in a wave across the front. No glows,
  embers or smoke.
- **Cost:** estimated about 1.06 ms a frame for nine streams at 2x, against 2.35 ms today.

### Burning enemies and the burn rim (`burn-rim-ladder.png`)
- **The silhouette.** A burning enemy keeps its own walking picture and keeps striding. Over it go a near-black char
  silhouette, one crisp rim (about 2 px at 1x) with a dark keyline outside it, and one crisp flame tongue on its
  downstream shoulder. The burn's own flame crown stays, without a halo. The heat pool, the gradient licks and the
  soft rim go.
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
- **Crowds: one belt per clump** (`crowd-belts-today-vs-c.png`).
  - Where belts would overlap, only the front enemy's belt shows: highest rank first, then furthest along the path.
  - The ones behind fade out by their distance from it, so nothing blinks. They show nothing until hovered or
    selected.
  - Selecting a tower still brings its own marks forward, on the clump's one belt.
- Readout rows sized to the smaller bodies.
- The upgrade arrow shows only when something is affordable, and without its halo.
- Damage numbers follow the same crowd rule.
- Symbols keep their size.

### Out of scope
- Any change to a number of the game: damage, fuel, ranges, prices.
- Panels, the toolbar and the art of the level select.

## Interconnections

- **Floating damage numbers** (`FEATURE-floating-damage-numbers.md`): built and awaiting the live review. Its digits
  sit on this same board, and the crowd rule here touches its density.
- **Tower gauges** (shipped): the readouts switch covers them. Their place at the towers' foot meets the new plinths.
- **The Stormcaller's shock** already draws a silhouette, a rim and, on a crit, bones. The burn overlay shares that
  grammar, and bones gain a second meaning, overwhelming fire.
- **Hex of Doom**, a later iteration (below), may bring bones a third time.

## Constraints and open risks

- **It reverses recorded choices,** and each needs its record updated with it:
  - `docs/UI.md` §3 rule 1 ("not dark");
  - §8's introduction and rule 3 (a lit, mid-dark floor);
  - §8 rule 9 (fields get gradients), against flat fields;
  - §8's "One vocabulary for effects" (puffs);
  - the enemy revamp's "cuter, less mathematical" decision;
  - the effects revamp's R75 (the burning body stands still) and R82 (the tongues fanned to the cone);
  - the tower revamp's round steps for every footing, chosen only because no flat-faced mass existed then.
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
- ✅ **Scorcher stream F1b.** Turned down:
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
- ✅ **Crowded readouts: one belt per clump (C), if it performs.** Turned down: F, every belt with the rest faded,
  which keeps the band, only dimmer, and paints the most.

## Open questions

- ❔ **Per-look designs.** Each enemy's and tower's faceted design: the body plans above and the tower silhouettes
  are starting proposals, to be judged on rendered pilots.
- ❔ **Blast rings.** R31 and R52 ring a blast's full-damage core and, fainter, its edge. The impact rule above ("a
  ring") must not lose where full damage ends: two crisp rings in the payload's colour, or another way?
- ❔ **Rims on one outline.** Several things already draw on an enemy's outline:
  - the strongest boon (sprinting, hastened, spellproof, unyielding, resolve);
  - chill's ice rim;
  - the shock's rim.

  Which wins, or how they share, when an enemy burns too? Thermal Shock burns chilled enemies, so burn and chill
  meet often.
- ❔ **Flame cone brightness.** F1b's cone reads rust-red on the dark floor. Lift it toward F2's orange while keeping
  it see-through?
- ❔ **One belt per clump, refinement.** Does an enemy behind the front one show a mark the front one lacks, as one
  bead?
- ❔ **Readouts switch scope.** Should it also cover rank badges and affix pips?
- ❔ **Harness self-check.** Should the harness time a fixed CPU loop first and refuse a verdict when the machine
  reads slow? It is tooling, so possibly a separate entry in `TODO.md`.
- ❔ **Thresholds.** The rungs' fuel values are starting points from measured builds. They are to be judged in play,
  with the bones at R7.

## Later iterations

- **The Hex of Doom's animation.** The requester wants to review it, and is considering adding a daze and showing a
  skeleton themed to demon possession during its final damage. This will be discussed in another iteration, with
  bones' meaning across the shock, the fire and Doom. A daze that is the Dazed status would be a rule change, not
  only a look.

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
| `flame-flat-main-concept.png` | the Scorcher in every variant: `look-flat`, today, the approved concept |
| `flame-variants.png` | today and F1, F1b (chosen), F2, F3, F4, painted by the game's pipeline on the dark floor. Burning enemies are today's bodies |
| `flame-f1b-late-game.png` | three upgraded Scorchers in F1b, with a teal R6 rim on the enemy two of them feed |
| `burn-rim-ladder.png` | rungs R1-R7 for fire and Soulfire, with and without the keyline, against the cone's colours. R7 shows a white inner line here; the decision since is bones |
| `burn-rim-reload.png` | the reload question: the rim with and without a hold (no hold chosen) |
| `crowd-belts-today-vs-c.png` | real renders: a single-file crowd's belts today, one belt per clump (C), and the 1x beads |
