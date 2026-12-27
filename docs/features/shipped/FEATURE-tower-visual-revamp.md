# Feature Request: Tower visual revamp

Status: **implemented** (2026-12-03; fourth review 2026-12-01: every visual regression and proposed look in section 5
approved, the Aerie family redrawn with its nest of eggs, the blend of Ruby and Shade named Bloodstone; a final art
review raised it to 8/10, see "Decisions made"). Concept art, drawn by lab code through the game's
own being painter: [`tower-visual-revamp-art/`](tower-visual-revamp-art/). The text below is as it was written before the build.

## Summary

The enemies became small painted beings; the towers are still flat-toned prisms seen from above, so the two halves of
the board are drawn by two hands. This proposal repaints every tower as a **painted work**: a small built thing of a
few round masses, in the beings' gouache, standing on stepped stone, with one **lamp** that says how it is. It then
gives the towers a life: they sleep between waves and wake when the host comes, gather and throw when they act, answer
an upgrade on the part it changed, and grow through five tiers, the fifth no taller but thicker and dominant. The
fifth tier comes into the game with this feature, as a gate with nothing to buy yet. Identities, colours and every
other rule and number stay.

![Today and proposed beside the game's enemies](tower-visual-revamp-art/lineup.png)

A full board as a player sees it, many towers of every look and tier among the levels' enemies, at 1x and in a 2x crop:

![A full board on Iron Crossing and The Amber Hive](tower-visual-revamp-art/board.png)

## Current state (what exists today)

**How the two are drawn.**

| | Towers (`td.ui.tower`) | Enemies (`td.ui.enemy`) |
|---|---|---|
| Built from | Flat plan shapes with a height (`TowerFoundations.Part`: solid, flat, glow, line) | Round masses in space (`BeingSketch`: ball, limb, stone, lamp, sheer, plate, mark, halo) |
| Surface | Three flat tones, a lit rim along the top-left edge | Gouache: flat planes of light and shade, a few dabs, a lit and a shaded edge |
| Detail | Struts, spokes, slits, bands as thin lines; 4 to 110 parts a tower | None: a handful of masses a being |
| Shadow | A dark hard-edged disc | A soft pool in the level's shadow colour |
| Reads as | A token seen from above | A figure standing on the ground |
| Life | Lights only (`Life`: breath, flicker, glint, sweep, sparks, swirl, rune); a head that turns | Gait, a cast's wind-up, a death by material, rank in the body |

Both use one projection (ground true to plan, a height rising 0.42 of itself), one light per level (`SceneLight`) and
kept pictures (`TowerSprites`: a body per look, tier, pose and zoom, a head per 64 headings; `BeingSprites` for
beings).

**What towers already do.** Recoil and reload in four pose steps, cues held on a part (`TowerCue`), a casing, steam,
muzzle smoke, foot dust, pump steam, frenzy embers, a carried shell, the Sundial's shadow, the Knell's shake, the nest
and its birds, a rise when a tier is bought and a settle when a tower is placed. A drained tower is painted dimmer.

**Tiers.** Four: 0 to III, opened by XP alone (60, 120, 200). `TowerFoundations.TIERS` is 4. There is no Tier IV.

**Aerie looks.** Ruby and Shade are one cluster, a pick of one. `TowerLook.WHITE` exists and no tower wears it
(`TODO.md`, "The White tower").

**Paint cost, measured for this proposal** (`PerformanceHarness --jfr`, The Amber Hive, 186 towers, up to 101 enemies,
while another session used the machine): paint p99 10.2 ms against a budget of 10 (passes 9.0 to 16.0); the enemy
revamp measured 8.3 to 8.5 ms on a quiet machine. Where the paint goes:

| Share of paint | What |
|---|---|
| 33% | The Scorcher's flame (`FlameArt`); the silhouettes of enemies in the cone alone are 30% |
| 15% | Everything painted on enemies over their bodies (`EnemyPainter.paintOverlay`) |
| 15% | Towers' kept pictures with their idle lights (`TowerSprites.paint`); the lights alone are 10% |
| 9.5% | The Aerie's birds, filled live |
| 7% | Rings (`TowerStrokePainter.paintRing`) |

The kept pictures are cheap. What costs is what is filled fresh every frame, and the budget has no room left.

## What this feature adds

### 1. One hand: towers are painted works

1. **The beings' masses, the beings' painter.** A tower is built from balls, limbs, stones, lamps, glass and marks and
   painted as gouache with a soft shadow under the level's light. The concept sheets are painted by `BeingPainter`
   itself.
2. **A work, not a being.** No face, no feet, nothing that walks. A face on this board means an enemy: no dark lens
   under a brow, no dots or holes that pair up as eyes. A tower stands on stone and is made of wood, stone, iron, brass
   and glass; a material is a colour, never a texture.
3. **Few big masses.** 6 to 20 masses up to Tier III (today 4 to 110 parts). Line detail goes: no struts, spokes,
   rivets or slits. The one flat mark kept is a rune.
4. **The lamp.** Every tower has exactly one light in its own colour, on the part that does its work. It is the
   tower's counterpart of a being's eyes and the one place its state shows: low asleep, breathing awake, bright as it
   gathers, white as it acts, guttering when jammed or blinded. **An idle lamp's glow reaches no wider than about 0.6
   of a cell**, so a board of towers never out-shines its enemies: only an act's single beat (a discharge, a cast, a
   Knell) and a charged or ready cue glow wider. The Scorcher's pilot is a small flame standing off its nozzle, not a
   round ball of glow.
5. **Identity kept.** Each tower's colour (`docs/UI.md` section 5) is the colour of its biggest mass, and what a
   player knows it by stays:

| Tower | Today | Proposed work | Its lamp |
|---|---|---|---|
| Sniper | Flat triangle, a line for a barrel | A long rifle under a green hood on a tripod, a ribbon streaming behind | The scope's lens: a lit sliver set flush into the hood's flank along the barrel, never a dark lens on top of the hood (which read as a bird's eye) |
| Burst | Onager on a disc | The onager: a sled of two rails and two crossbeams painted in its red, a coral skein between the rails, two posts with a padded bar, the arm in pale ash with its light stone, a step lighter than the sled | None of its own: the stone in the cup is its sign |
| Stormcaller | Coil with rings | A copper coil with blue collars under a ball of pale light | The ball |
| Hexer | Ball on a spoked plate | A violet glass ball in brass claws, a mote turning inside | The mote |
| Mortar | Strider with struts and a rack | A steep barrel of dark iron, brass only in its bands, on a body in its tan and three braced legs, turned to where it aims (a tan barrel dissolved into warm floors); today's rack of the shell kinds it loads at its feet, today's pump rod and gauge on its hip | The glow in its bore |
| Scorcher | Disc with a nozzle | A pot-bellied tank under an iron turret and a brass-mouthed nozzle; aimed up the screen the nozzle is drawn turned aside and shorter, never upright (a candle or a bomb's fuse), while its flame keeps the true aim | The pilot flame |
| Dragon's Breath | Dragon head | The same tank under a dragon's head: horns, lit eyes, a jaw that opens | The fire in its mouth |
| Soulfire | Dark metal, violet | The tank in dark iron, darker than the Scorcher's by a wide step, its pilot and flame violet-white: value, not hue, sets it apart | The violet-white flame |
| Aerie | Crystal spire | A faceted spire of pale blue crystal out of a dark socket, the tallest thing on the board; small shards ring its foot from Tier II | The tip |
| Ruby | A geode broken open | The same: dark rock split round an ember glowing in its crack, ruby crystals leaning out round one great shard; the cluster is the silhouette | The great shard's tip |
| Shade | A dark tower | The same: four fins at its foot, a square shaft stepping in with spikes on its ledges, two horns with nothing between them, pale green slits down its face; the ledges' tops lit a step above its walls, so the dark tower still holds on a dark floor at 1x | The horns' tips and the slits |
| Obelisk | Stone on a square slab | A cut stone: a square shaft of dark slate standing straight, its top cut flat with a bevel, a lit violet rune on its broad face, small slate chips afloat round it. Violet only in the rune, its glow and the footing's inlay, so it stays apart from the Monolith enemy's round lilac stone and from the Hexer | The rune |
| Burden, Gravity, Umbra | The stone's rune | The same stone, each with its own rune: a bar over a chevron, a spiral, an eclipsed disc | The rune |
| Beacon | Lantern on an octagon | A small lighthouse: a tapering stone tower, a gallery, a warm light in glass under a cap | The light |

![Forks](tower-visual-revamp-art/forks.png)

**The nest is a clutch of eggs** (fourth review, 2026-12-01; the ring reopened by the owner, 2026-12-01). Today the
missiles an Aerie holds circle its top on a ring, among its birds, and the two read as one crowd. Instead they lie
still at its foot as crystal eggs heaped in one nest, one egg per place: on the plain Aerie a bowl of crystal twigs
at the spire's foot. Each egg is its missile's kind (frost, ruby, shade); an empty place is a dark hollow until it
loads; while a Release waits every egg is haloed. Sending one, its egg splits and the missile leaves upward; Hatching's
missiles hatch from eggs where they lie and leave first. The nest holds **3, 5 or 7** places as the tree widens it,
the **White tower 4 more: 7, 9 or 11**. Chosen from three concepts drawn in the effects lab (eggs at the foot, the
missiles as buds on the spire, lit gems in the footing). The birds circle wide and high over the tower, always there,
clear of the eggs; they are the effects request's (`FEATURE-effects-visual-revamp.md`).

**The Aerie family, redrawn** (fourth review). The third review's Ruby read as a burst of fire (its crystals fanned
out like flames, the ember's glow flooded the cluster, the rock a heap of round lumps), and the blend (Bloodstone) as two pictures
stood in one place (the Shade's tower on the Ruby's rocks, two great shards out to its sides like wings). Now:

- **The Ruby is a geode broken open, seen from above:** a bowl of dark rock whose back is broken into jagged pieces of
  shell, a dark cup inside lined with small ruby points that lean in, the ember low in the cup with its light kept
  there; one great shard rises out of the cup, a second at Tier II and a third at Tier III lean out beside it.
- **Bloodstone, the blend, is one work:** the Shade's stepped shaft grows out of the geode's cup, the ember's light at its root;
  between its horns the Ruby's heart, a small shard glowing rose. No fins, no ledge spikes, no great shards round it:
  the geode is its foot, and it is lighter to paint than before.
- **The nest on every look** (`nests.png`; reopened by the owner, 2026-12-01: more eggs together and no
  symmetry). The eggs lie heaped together in one clutch, in one bowl at the front right of the foot, where nothing of
  the tower stands before them: they touch and overlap a little, lean each its own way and differ in size, the few
  at the heap's front the largest so that two or three egg shapes still read at 1x; the heap grows unevenly as places
  are added, the eggs a little smaller, and reads as one mass, a clutch, apart from the Tier IV studs at the footing's
  corners. Each egg's underside, turned from the light, is a darker plane, and a thin dark seam parts eggs that touch,
  so they separate by value. On a low footing (Tiers 0 and I) the clutch shrinks to stay on it. The layout is fixed for
  a look and a count. Each design lays its own bowl: crystal twigs crossing round a dark hollow on the plain Aerie,
  broken dark rock with a ruby point standing out of it here and there round the geode (the Ruby and the blend), dark
  iron lit pale green along its lip on the Shade, a band of darker marble on the White tower's footing, in front of its
  base and clear of its turrets, so its eggs never melt into the white tower. Eggs are Frost, pale blue a step bluer
  than the bowl's lights; the second kind's (every third place, every second with Rich Brood) are ruby or pale green,
  and the blend's nest holds both in turn. Spent places are dark hollows at the clutch's front; the sending egg, at its
  back, splits and its missile, a crystal as tall as the tower's first step, climbs out over the clutch on a short wake
  of light. The plain Aerie's socket stays small, and the Release count's notches stay round it; at Tier IV its four
  buttresses turn off the diagonals so none stands in the clutch.

![The Aerie family with its nest of eggs](tower-visual-revamp-art/aeries.png)

![The nest on every Aerie look](tower-visual-revamp-art/nests.png)

`nests.png` shows each look at Tier III (the White tower and the blend at IV) with three, five and seven places,
sending one, two spent, Rich Brood, a Release ready and Hatching, and at 1x.

**What a pick shows.** A pick that changes what a tower does also changes how it looks, on the body, from the tier it
is bought in:

| Tower | Pick | What shows |
|---|---|---|
| Stormcaller | Shockwave | The coil itself changes: its collars become more and thinner rings of light, widening toward its foot, so from above they lie round the ball as rings running out from it: it lets go all round. Nothing is added round the ball or on the ground (rings round the ball read as a mushroom's cap from above) |
| Stormcaller | Thunderstrike | A gold rod above the ball, forked at its tip, under a small pale storm cloud, its underside lit blue: it calls the bolt down out of it (a dark storm was a grey smudge at 1x) |
| Hexer | Doom, Blight | Each hex it owns flows in the glass as wisps of its colour (Doom violet, Blight teal), tinting the glass |
| Hexer | Backlash | Rose wisps thread the other way through the others, and the claws' tips glow rose |
| Mortar | Barrage, Carpet Bombing | Nothing: the plain barrel and the rack (a drum and a flared mouth were drawn and dropped) |
| Mortar | Quick Load | A hopper on a post beside the barrel: an open dark brass box wider than the barrel, a pale brass lip, three pale brass shells standing nose up in a row with their tops over the lip, a short chute angled into the breech; no round dark opening or round dots, so it never reads as a pair of eyes (reopened by the owner, 2026-12-01) |
| Scorcher | Heatstroke | A sun's crown of gold rays round the tank's cap; a pale yellow flame |
| Scorcher | Meltdown | A band of the tank glowing red, slag run down to a pool at its foot; an orange flame |
| Scorcher | Thermal Shock | A canister of cold strapped to the tank, frost on its cap; a pale blue flame |
| Beacon | Prism | A clear crystal on the glass with a mote turning in it for each tower type its light carries, and a bead on the footing per type, lit in that type's colour |
| Obelisk | Burden, Gravity, Umbra | The stone's rune (above), and from Tier III its footing's inlay in the colour of the field it lays (the effects request's zones): Burden ochre, Gravity blue, Umbra a dark violet shadow, so the three part at 1x |

A Burning pick combines with Dragon's Breath and Soulfire: the head and its flame are the fork's, the crown, band or
canister the pick's.

![What a pick shows](tower-visual-revamp-art/picks.png)

### 2. Tiers in the body, and a fifth tier

A tier shows the way an enemy's rank does: in the body, not on a badge. Every footing is stone whose top step is tinted
toward its tower's colour from Tier 0, the step under it less, so a tower is known by its foot at 1x as well as by its
work.

| Tier | The footing | The work |
|---|---|---|
| 0 | Bare paving | The work alone |
| I | One stone step | A little larger: the Sniper, the Burst, the Scorcher and the Beacon, whose tiers add no height of their own, grow about 8% a tier to Tier III |
| II | Two steps | Brass trim on one part (a muzzle, a band, a finial) |
| III | Two wider steps with an inlay in the tower's colour | Its tallest; the trim turns gold |
| **IV** (new, 500 XP) | The widest foot, a lit ring and four gold studs | **No taller.** Every mass about a quarter thicker, pieces added, a brighter lamp |

What Tier IV adds to each: the Sniper shoulder plates, a braced tripod and a banded barrel; the Burst an iron sled on
four blocks and a bigger stone; the Mortar a second gold band, wider legs and a fourth, gold shell; the Scorcher two
side tanks; the Aerie four buttress spikes round a thicker spire; the Obelisk a ring of four standing stones, a third
rune and five floating stones; the Beacon four small lamps at its corners; the Stormcaller two small coils at its feet;
the Hexer a ring of five candles and a fourth claw. Tier IV pictures hold 21 to 31 masses.

**Tier IV in the rules.** Every tower gains a fifth tier that its XP opens at 500, after Tier III. It has no upgrade
nodes yet and gives nothing as it opens; opening it puts the Tier IV look on the board, with the tier's rising moment.
Its nodes are a later feature.

**Aerie at Tier IV.** The plain Aerie, the Ruby and the Shade each carry on into a Tier IV look of their own. Two more
Tier IV looks are drawn for nodes still to come, and nothing wears them until those nodes exist: the **White tower**,
a slender tower of ivory marble (never the pure white of the Ghost enemy) over a ring of pointed turrets, a balcony banded in gold, a lit lantern room under a tall
silver-blue roof with a gold needle and a pennant, and **Bloodstone, the blend of Ruby and Shade**, named for the dark
stone flecked with blood red, as its two lights are. The Shade's dark horned tower grows out of the Ruby's broken geode
and, between its horns where the Shade holds nothing, a ruby shard glows rose: green slits below, rose light above.
Its lore: a geode the dark took root in, its heart still burning red.

![Tiers 0 to IV](tower-visual-revamp-art/tiers.png)

### 3. Life: what a tower does while it stands

A tower is always in one of a few states, and each has a look.

```mermaid
stateDiagram-v2
    [*] --> Rising: placed
    Rising --> Asleep: no wave runs
    Rising --> Awake: a wave runs
    Asleep --> Awake: the wave starts
    Awake --> Gathering: a target, the reload nearly done
    Gathering --> Acting: it fires
    Acting --> Awake: it settles
    Awake --> Drained: jammed or blinded
    Drained --> Awake: it passes
    Awake --> Asleep: the wave is over
    Awake --> Rising: a tier bought
    Asleep --> Rising: a tier bought
```

**Ambient life** (idle; it runs while the game is paused).

| Tower | Asleep, between waves | Awake, nothing to shoot |
|---|---|---|
| Sniper | Barrel hangs, lens dark, ribbon limp | Scans its lane slowly, the lens glints, the ribbon streams |
| Burst | Arm cocked, still: cocked, it leans back high over the sled with its stone, pale against the red, so the rising arm, not the sled's box, is the silhouette at 1x | The arm creaks a hair against its rope |
| Stormcaller | Ball dim, no arcs | Arcs jump (today's), the prongs turn |
| Hexer | The mote lies at the bottom of the glass | The mote turns (today's swirl) |
| Mortar | Bore dark | The bore glows, a breath of steam now and then |
| Scorcher | Pilot flame a small blue bead | The flame flickers |
| Aerie | Birds perched on the spire | Birds circle; the eggs lie still in the nest |
| Obelisk | Stones resting on the footing, rune dark | Stones afloat and turning, a wave of light up the rune |
| Beacon | Light low | The light breathes; two or three moths circle the lantern |

- **Sleep and wake** is new and shared: a board between waves is calm and dim, and the first enemy on the lane wakes
  it. It also tells the player at a glance that a wave runs.
- **One wind.** A slow gust crosses the board every several seconds; what streams leans with it as it passes: the
  ribbon, the flames, smoke and steam, the birds' ring. One function of place and time, so the towers move as one
  place rather than each to its own clock.
- **Lamps answer.** A tower a Beacon lights takes a warm rim on its lamp; a pulse the Beacon sends (Breakthrough,
  Head Start) runs out and each Lit tower's lamp blinks in answer.

**Actions and abilities** (on the tick clock; pause holds them). One grammar for all: **gather** (the lamp brightens,
the work leans in or squats over the last part of its reload), **act** (one snap on the tick it fires), **settle**
(back with one small overshoot).

| Tower | Its shot | Its abilities |
|---|---|---|
| Sniper | Hood swells, barrel slides back, a casing (today's) | Fourth Shot: the lens winds up to white over the three shots before it, and the fourth throws the head back twice as far. Killing Spree and frenzy: today's shake, the ribbon whipping red |
| Burst | The arm stands up against the bar, the stone gone, then winds down as it reloads | Hard Stones: a darker, larger stone in the cup |
| Stormcaller | The ball shrinks white as it gathers, then lets go in a flash | Sparks held light the coil's collars from the bottom, so the coil is its own meter. Thunderstrike and Shockwave: the ball shrinks bright, the prongs stop, then it lets go |
| Hexer | The claws open and the glass flares | Souls held are motes in the glass, one each. A hex cast: the glass turns the hex's colour for a beat and the claws open |
| Mortar | It pumps: squats on spread legs while the barrel slides down its own length, a flash at the mouth, then stands and the barrel runs out | Barrage: three squats. A Nuke loaded: the bore glows the hazard colour and the machine braces low before it fires. The rack shows what is loaded (today's) |
| Scorcher | The tank swells while a tongue of flame pours from the nozzle, the tip white-hot (today's), steam after (today's) | Dragon's Breath: the jaw opens and the eyes flare. Blue Flame: the pilot flame is blue |
| Aerie | The tip flashes and the spire sways back off the launch (Ruby and Shade alike) | Release: the tip waits white (today's), then the spire dips and springs as every egg splits and its missile leaves; the birds circle on |
| Obelisk | (a field: no shot) | Knell: the stone shakes, the rune flares, the floating stones drop and rise. Sundial: the stones line up along the shadow as it turns. Gravity: the stones snap inward on the beat |
| Beacon | (never attacks) | A pulse it sends (Breakthrough, Head Start): a light runs out of the lantern. Spotlight: the lantern's bright side turns to the enemy it holds. Daylight: a whiter light (today's cue) |

**Building and upgrades.**

| Moment | What shows |
|---|---|
| Placed | The work lands squat and wide, rises past its height and settles; painted dust puffs |
| A node bought | The part it changes swells once and a glint in the node's slot colour (Core, Base, Head, Special: `docs/UI.md` section 4) runs over it: Base on the footing, Head on the head, Core on the body, Special on the lamp |
| A tier open, not bought | The lamp beats twice, slowly, every few seconds (the arrow badge stays) |
| A tier bought | The work drops squat, rises past its height and settles a step taller, a ring of dust, the lamp flares. At Tier IV the ring in the footing lights once round |
| A fork or a pick | The old head sinks into the body as the new one rises out of it |
| Jammed or blinded | The lamp gutters and the head sags |
| Sold | It sinks into its footing, as a soft being dies, and leaves a puff |

![Moments](tower-visual-revamp-art/motion.png)

`motion.png` shows every tower's act in six frames, and a tier rising. `life.gif` in the art folder shows the seven
towers waking, aiming and firing as enemies pass, the Aerie's birds leaving as it wakes (today's; the birds now stay,
the effects request).

**Effects in the same hand.** Smoke, steam and dust become painted puffs (a few kept pictures in the Raincloud's flat
planes) instead of blurred discs; a flash is a lamp-toned shape with a halo. Tracers, bolts, shells, blasts and the
flame keep their look in this feature.

### 4. Drawing complexity and performance

The revamp must not raise paint p99 in any harness loadout, and should lower it.

1. **A tower's picture is always kept.** Painting one once costs 0.7 to 1.7 ms at 1x and 1.3 to 3.0 ms at 2.5x (the
   third review's blend of Ruby and Shade 2.3 and 3.6 ms; Bloodstone has fewer parts)
   (measured on the Tier IV concepts), so nothing of a body is ever painted live. Placing a kept picture is what a
   still tower costs, as today.
2. **A paint budget.** What turns with the aim (the Sniper's, Mortar's and Scorcher's heads) is painted once per
   heading, so it stays near 1 ms at 1x; a body painted once per tier and pose (the Aerie family, the Obelisk, the
   Beacon) may cost more. A small crystal is one facet, a middling one two, only a great one three.
3. **Motion is one of three cheap kinds**, and nothing else:
   - a kept picture placed differently: moved, squashed, tilted (recoil, the squat, the rise, the swell, a shake);
   - one of a few kept poses (asleep or awake, the arm up or down, a jaw open);
   - a kept stamp or halo moved (the lamp, a glint, a puff, a moth, a bird).
   Ambient life never fills a fresh curve every frame.
4. **Recoil stops being a pose.** Sliding and swelling a head's kept picture replaces the four recoil steps, so heads
   need fewer pictures than today although each costs more to paint.
5. **It pays for itself.** Today's live idle lights (10% of paint) and birds (9.5%) become stamps under rule 3.
6. **First sight.** A new look's pictures are painted as they are first needed (a head has many headings); that must
   not show as a hitch when a tower is placed or a tier bought in a full wave.
7. **Checked by** `PerformanceHarness` in every loadout, and `LookChecks` for readability and sibling distance.

### 5. What towers show today, what the revamp keeps, and what it adds

The third review took stock of everything a tower shows today, node by node, and of every node, ability and state that
shows nothing. **A visual regression is anything a tower shows today that the revamp drops or shows less: each is
listed below, and each was approved by the owner before implementation.** A regression the implementation finds
beyond these is listed here and approved before it ships.

**The questions the review asked.** Headhunter keeps its look: the reticle on the lens and the red laser to the elite
it hunts (`cues.png`). The Sniper's execute is Executioner (a Finisher pick beside Headhunter): today an execution
draws a ring and shards on the enemy and the tower shows nothing; this proposes a look on the tower (below). Frenzy
from Killing Spree keeps the head's shake, the red sparks and the embers, and the ribbon now whips red.

**Kept as they are.** Everything drawn round a tower is a `TowerEffectDraw` the revamp does not touch, so these stay
as today: the Sniper's casing, bullets, ricochets, execution, laser and frenzy embers; the Mortar's muzzle blast, foot
dust, pump steam, its hiss while cocked, the carried shell, the lobbed shells, their trails and blasts; the Scorcher's
flame, its caught enemies and its steam; the Burst's stones, orbs, curses, arcs, bolts, shocks, hex auras and the
Doom's bite; the Aerie's missiles, Ice Wake and Shatter (its nest becomes eggs, section 2; its birds are the effects request's); the Obelisk's field, Knell ring, Sundial shadow
and Ward; the Beacon's reveal ray, spotlight beam, light edge and lit enemies; the corner marks (jammed, refundable,
Lit while the Beacon is selected) and the upgrade arrow. Only puffs, dust and flashes are repainted (section 3).

**Every cue a tower's picture shows today** (`TowerCue`, the Sniper's focus stacks, its frenzy beat) is drawn on the
proposed tower:

![Cues today and proposed](tower-visual-revamp-art/cues.png)

| Cue | Today | Proposed |
|---|---|---|
| Steady Aim stacks | The lens brightens a step per stack, a star from three, green at full focus with sight marks | The same steps on the lamp of the scope; at full focus a green glow and a bigger lens |
| Keen Eye at full focus | A golden eye, rays, a gold line down the barrel | A gold lens with a dark pupil, the gold line |
| Headhunter | A ring and a line on the lens, the laser | A red-orange reticle round the lens, the laser |
| Fourth Shot loaded | The muzzle burns white in red | The muzzle burns white-hot, its glow white, not red: on the Sniper red already says Headhunter, Executioner and frenzy |
| Silver Round / Hollow Point next | A silver front third / an orange band | The same, bolder |
| Frenzy | The head shakes a step a beat, red sparks, embers | The same, and the ribbon red |
| Reach past its base | A longer barrel (Sniper), a sixth ring (Mortar), a longer pipe (Scorcher) | A longer barrel or nozzle on each, a longer arm on the Burst |
| Volley loaded | The bore fills a shell per quarter of the reload | The three rounds' noses packed in the bore as one bright band across it (three dots read as a face) |
| Streaming | A white-hot tip, no pilot, vents glowing at Tier III | A white-hot tip, the stream, vents glowing at every tier |
| Charged (Stormcaller, Hexer, Obelisk) | The ball pale and steady; the runes bright | The ball or glass white and ringed; the rune bold and white |
| Release ready | The tip white and glowing, the nest's missiles haloed | The tip the same, every egg in the nest haloed |
| Daylight | A whiter lantern | A white lantern, its glow wider than the idle lamp's but held to its cell |

**Visual regressions, approved.** What today's towers show that the proposal drops or changes.

| # | Tower | Today | Proposed | Approval |
|---|---|---|---|---|
| R1 | Mortar | The Strider: a stack of rings on struts, a plank deck from Tier I, an iron rim at II, posts and a rail at III | A steep barrel on braced legs; the tier shows as height, trim and the footing | approved |
| R2 | Mortar | Its stride on a shot: it stretches, slams onto its knees and bounces | The pump: a squat on spread legs while the barrel slides back, then it stands | approved |
| R3 | Mortar | A powder keg beside it at Tier 0 | No keg | approved |
| R4 | Mortar | The loaded shell's top shows in the mouth, in its kind's drawing (Napalm, Tar, Cryo, Flare, Heavy, Nuke) | Kept: the loaded kind's top in the mouth; the lab draws only the Nuke's glow and a volley's band of noses | approved |
| R5 | Mortar | Never turns: Predictive Fire and every aim are invisible | Turns to its aim (approved in the second review) | approved |
| R6 | Sniper | Recoil in four pose steps | The kept head slides and swells (section 4, rule 4) | approved |
| R7 | Burst | A basket of stones by the onager | No basket: the stone in the cup is its sign | approved |
| R8 | Scorcher | Tiers as parts: a reserve tank, a firebox, an armoured furnace | One tank that grows; trim and footing by tier | approved |
| R9 | Scorcher | The tip cools from white to iron over the reload | Kept: the lab does not draw it, the implementation does | approved |
| R10 | Aerie | A star crystal on its body at Tier III | Shards round its foot at Tiers II and III, no star | approved |
| R11 | Obelisk | A square plinth with studs, a stone per tier; eight floating stones at Tier III | A cut slate stone on round steps (a leaning menhir until the final art review found it the Monolith enemy's double); up to four floating stones at Tier III, five at IV | approved |
| R12 | Obelisk | The idle rune climb stops while it holds a full Toll | Kept: the rune turns white and bold instead | approved |
| R13 | Beacon | Eight panes from Tier I, a collar and a white core at Tier III | A slim lighthouse; Kinship's panes on its lantern room in the lit types' colours | approved |
| R14 | Every tower | A tier's rise: a flash, a ring in the tier's colour, sparks | The work drops squat, rises past its height and settles, a ring of dust, the lamp flares | approved |
| R15 | Every tower | Smoke, steam and dust as blurred discs | Painted puffs | approved |

Fourth review (2026-12-01): the Aerie family redrawn with its nest of eggs (`aeries.png`, `nests.png`, `nodes.png`).

| # | Tower | Today | Proposed | Owner |
|---|---|---|---|---|
| R16 | Aerie family | The held missiles circle the top on a ring, among the birds; up to five shown | Still eggs heaped in one clutch in a bowl at the front right of the foot, touching, leaning and uneven in size, one per place (3, 5 or 7; the White tower 7, 9 or 11), the bowl in its design's material; an empty place a dark hollow; a sending egg splits as its missile climbs out (reopened by the owner, 2026-12-01) | approved 2026-12-01; redrawn as one clutch in the final art review the owner reopened (2026-12-01) |
| R17 | Ruby | A ruby crystal cluster; the third review's geode read as fire | A geode broken open from above: a dark rock bowl, its back jagged shell, a cup of small ruby points round a held ember, one great shard (two at II, three at III) | approved 2026-12-01 |
| R18 | Bloodstone | (the third review) the Shade's tower on the Ruby's rocks, great shards out like wings | The dark shaft growing out of the geode's cup, the rose heart between its horns; no fins, spikes or great shards | approved 2026-12-01 |
| R19 | Aerie | High Perch: the nest's ring circles higher | Nothing: the nest no longer circles, and a crossbar on the spire was drawn and dropped | approved 2026-12-01 |
| R20 | Aerie family | Release ready: the circling missiles haloed; Hatching: an egg on the ring cracks | Every egg in the nest haloed; Hatching: a crack of light across each egg | approved 2026-12-01 |
| R21 | Aerie family | The spire sways back off a launch; on Release it dips and springs (T§3) | Nothing moves: the works carry no head to turn | decided 2026-12-02 by the orchestrator under the owner's delegation |
| R22 | Mortar | Quick Load: a hopper beside the barrel, today's rack kept | The hopper takes the rack's place | decided 2026-12-02 by the orchestrator under the owner's delegation |
| R23 | Sniper | Deep Breath and Unbroken Aim: rings stacked round the lens, one per five stacks | One green glow that widens, in at most two steps | decided 2026-12-02 by the orchestrator under the owner's delegation |
| R24 | Sniper | Executioner: a red notch for each execution | At most five notches | decided 2026-12-02 by the orchestrator under the owner's delegation |
| R25 | Sniper | The lens glints while awake; its lamp breathes and gutters | The lens is part of the kept head picture: no glint, and no lamp on a Sniper at rest, so a jammed one at rest shows its jam by the glow alone | decided 2026-12-02 by the orchestrator under the owner's delegation |
| R26 | Every tower | A lamp's glow as large as its moment calls for | Every lamp glow at most 0.6 cell | decided 2026-12-02 by the orchestrator under the owner's delegation |
| R27 | Every tower | A fork: the old head sinks as the new one rises | The whole old work sinks, footing too, while the new one rises from a squash | decided 2026-12-02 by the orchestrator under the owner's delegation |
| R28 | Every tower | A jammed tower's head sags | Only works with a head sag: the Burst, the Aerie family, a Beacon without a Spotlight and a Stormcaller below Tier III or with a storm pick show the jam by its glow alone | decided 2026-12-02 by the orchestrator under the owner's delegation |
| R29 | Stormcaller | The prongs turn while it is awake | They turn asleep too, on the wall clock | decided 2026-12-02 by the orchestrator under the owner's delegation |
| R30 | Stormcaller | The prongs stop before an ability, and a cast gathers before its flash (T§3) | No gather: a cast fires on the tick its ability fills, so the board has nothing to foretell; storm picks draw no prongs | decided 2026-12-02 by the orchestrator under the owner's delegation |
| R31 | Obelisk | Gravity's chips snap on the Daze's beat | They snap on a steady wall-clock beat: the game keeps no Daze moment the board could read | decided 2026-12-02 by the orchestrator under the owner's delegation |
| R32 | Scorcher | The Burning picks colour the flames, and the stream and its pilot lean with the one gust | The pick's colour shows on the pilot flame alone; the stream keeps the fire's tones, and neither the stream nor the pilot (baked into the head picture) leans | decided 2026-12-02 by the orchestrator under the owner's delegation |
| R33 | Beacon | Sanctuary rings a sheltered tower's footing; the lantern's wide glow and Prism's crown light are lit live | The ring lies flat on the ground round the footing, in the tower's kept shadow picture, and reads more clearly; the wide glow and the crown light are baked into the Beacon's picture per stance, while a lamp half as wide still breathes, gathers and gutters | decided 2026-12-02 by the orchestrator under the owner's delegation |
| R34 | Every tower | A tower's shadow falls over the ground's zone fields, path marks and the cell highlight | A settled tower's shadow lies in the ground's kept picture, under them; a tower landing, rising or selected still casts its shadow live over them | decided 2026-12-02 by the orchestrator under the owner's delegation |

**New looks for what shows nothing today, approved.** The inventory found these nodes and states with no visual of
their own. Each is drawn in `nodes.png` (without on the left, with on the right), and new moments are in
`motion.png`.

![Proposed looks for nodes and states](tower-visual-revamp-art/nodes.png)

| Tower | Node or state | Look |
|---|---|---|
| Sniper | Executioner | A dark red sash for the ribbon, and a tally of red notches on the hood, one for each execution |
| Sniper | Executioner's target can be executed | The lens turns red while it aims at it |
| Sniper | Deep Breath, Unbroken Aim | Rings stacked round the lens, one for each five stacks past the first five |
| Sniper | Rifling | Nothing: a spiral groove down the barrel (line detail) was drawn and dropped as invisible at play size (final art review) |
| Sniper | Hard Rounds, Heavy Rounds | Nothing: a muzzle brake at the barrel's end was drawn and dropped as invisible at play size (final art review) |
| Sniper | Fourth Shot owned | A box magazine of four under the barrel: after the fourth shot it drops out and a fresh one slides in (`motion.png`) |
| Burst | Long Throw, Long Throw II | A longer arm |
| Burst | Flint Stones, Sharp Stones, Hard Stones | The stone in the cup: a dark knapped shard, a stone set with spikes, a larger darker stone |
| Stormcaller | Arc primed for the next shot | Jagged arcs crawl round the ball |
| Stormcaller, Hexer | Sparks, Souls partly held | The coil's collars light from the bottom; a mote in the glass per soul (section 3) |
| Mortar | Every kind it can load | Today's rack, kept: a shell in each kind's colour on a bar at its feet |
| Mortar | Pumped | Today's pump rod and gauge, kept: the needle swings red as it cocks |
| Mortar | Reloading | An arm on the hip lifts the shell off the rack and drops it into the mouth (`motion.png`); in the game it stays the carried shell drawn round the tower |
| Mortar | A Nuke loaded | The bore glows the hazard colour |
| Mortar | Predictive Fire | Nothing beyond the barrel turning to its aim: a sight with a green lens on the barrel was drawn and dropped as invisible at play size (final art review) |
| Mortar | Coated Shells | Nothing: bands of the payload's colour on the rack's shells were proposed and dropped as invisible at play size (final art review) |
| Scorcher | Wide Nozzle | A flat fan mouth |
| Aerie | The freezes toward a Release | Notches round the socket, lit one per freeze |
| Aerie | Hatching | Its eggs glow as they hatch where they lie, and their missiles leave first |
| Beacon | Kinship | Today's panes, on the lantern room |
| Beacon | Searchlight, Last Light, Ringleader | The lantern's own light swings to the enemy held and falls on it as a soft cone widening to a pool, the pane it shines through burning in its colour: white (the strongest), ember (about to leak) or gold under a gold finial on the roof (the leader), where today all three look alike. Nothing else is added to the tower |
| Beacon | Mentor | A gold glint over the tower it teaches |
| Beacon | Sanctuary | A faint ring of light on each Lit tower's footing |
| Every tower | Lit by a Beacon | A warm rim on its lamp at all times (section 3), not only while the Beacon is selected |
| Every tower | Jammed, blinded | Today's corner mark, and the lamp gutters and the head sags; blinded, the lens goes dark |

**No look of their own:** nodes that only change a number (damage, speed, reach of a stream, how long an effect
lasts: Deadeye, Long Stream, Hot Flame, Overcharge, Packed Charge, Hard Casings, Heavy
Rack, Sharp Sting, Feeding, Deep Freeze, Hum, Afterglow, the tier bonuses to attack speed and reach). They show the
moment they are bought (section 3) and in the panel. Giving each a permanent mark would crowd the tower past reading.

**Out of this feature: what enemies show.** The inventory found these on the enemy side; they belong to the enemy
look, so they are listed here for a feature of their own: eight debuffs (Vulnerable, Sundered, Cracked, Singed,
Tarred, Unraveled, Irradiated, Withered) all draw the same dot; Dragged and Revealed draw nothing; the Toll mark stops
at five segments where Deep Toll holds ten; the Stormcaller's Static and the Hexer's Soulbrand draw nothing on the
enemy they tag.

## Interconnections

- **Enemy visual revamp** (shipped): this closes its "Still open" item and `TODO.md`'s "Towers in the beings' hand".
- **The White tower** (`TODO.md`): this draws it as the look of a Tier IV node; the node and its rules come later.
- **Hex auras** (`FEATURE-hex-auras.md`): the Hexer's cast and the hex colours named above must agree with them.
- **Balance after the next-gen towers**: Tier IV opens with nothing, so it moves no tower's numbers now; its nodes
  will move every tower's top state.
- **Toolbar, Info pane and upgrade tree**: a tower tile, a pane's picture and a tier thumbnail show the tower's board
  picture, so they change with it.

## Constraints and open risks

- **A tier with nothing in it.** Every tier today has a node of its own that gives the tower something as the tier
  opens (a stat, a perk or a mechanic), and nodes to buy. Tier IV has neither yet: the upgrade tree, the tier badges,
  the XP bar and the arrow that says a tier is open all meet an empty tier for the first time.
- **Tiers reach saves and the balance pipeline.** A save holds a tower's XP and what it bought; the bench and the
  reports walk every tier.
- **Sleep needs a fact the frame build does not have for every tower**: whether a wave runs, or whether anything is in
  reach. The Aerie's birds already read how long a tower has been quiet.
- **The beings' painter belongs to `td.ui.enemy`** and is not visible to `td.ui.tower`. Sharing it is a structural
  choice (`docs/DESIGN.md`, the import map).
- **A level flat face is not a being's mass.** The lab draws a drum's top as a lamp-toned ball, which only makes round
  tops; the Sniper's hexagon became round in the concept. The Obelisk's cut stone is built of flat plates, as the
  Shade's shaft is.

- **Standing rules:** vector only (ADR 0003), looks in role tables (ADR 0018), the presentation times its moments (ADR
  0027), the board paints by height then depth (ADR 0029), the two clocks and kept pictures (`td/ui/CLAUDE.md`), the
  readability and sibling floors (`docs/UI.md` sections 7 and 8).
- **A Tier IV foot fills its cell**: neighbours touch, and the upgrade arrow, the cash mark and the selection sit
  where the foot now is.
- **Paint has no headroom**, and the ground-zone loadout is over budget already (`TODO.md`).
- **Weak spots of the concept,** for the implementation to settle in the game: Bloodstone is still the busiest picture
  and the dearest to paint; the wake in `life.gif` is timed roughly. Redrawn in the second review: the Mortar (its
  barrel turns to its aim), the Burst (a sled that reads as an onager), the Beacon (a slim lighthouse), the Aerie (a
  faceted crystal spire), the Ruby and the Shade (today's geode and dark tower, painted), the White tower, the blend,
  the Thunderstrike storm. Redrawn in the fourth: the Aerie family with its nest of eggs, the Ruby as a geode seen
  from above, Bloodstone as one work, the Shockwave (its coil turned to rings of light, no longer a cap), the
  Spotlight beams (from the lantern itself). Redrawn after the final art review (judged on a full board, `board.png`):
  the Obelisk as a cut slate stone, the Sniper's lens and the volley cue (no faces), the idle glows, the footings'
  tint, the Burst's red sled and the growth of the works whose tiers add no height, the Thunderstrike's storm made
  pale, the Fourth Shot white-hot; the node looks too small to see at play size dropped (Rifling, Hard and Heavy
  Rounds, Predictive Fire, Coated Shells).

## Decisions made

All 2026-12-01.

- **A fifth tier for every tower: no taller, but more powerful, complex, dominant and thick.**
- **Tier IV is a real tier, and this feature adds it:** opened at 500 XP, no upgrade nodes yet; opening it shows the
  Tier IV look on the board.
- **Every Aerie carries on at Tier IV:** the plain Aerie, the Ruby and the Shade each have a Tier IV look. **The White
  tower and Bloodstone (the blend of Ruby and Shade) are looks of Tier IV nodes only,** drawn now, worn once those nodes exist.
- **The Mortar's barrel turns to its aim**, half as far over as the second review drew it, and the Mortar pumps as it
  fires.
- **Every visual regression is listed and approved by the owner** before it ships: R1 to R20 approved (section 5).
- **Every new look for a node or state in section 5 approved**, among them Executioner's sash, tally and red lens, the
  Sniper's magazine, the Mortar's reload arm, rack, pump and gauge, the Spotlight picks' beams, and the Release
  count.
- **Nodes and abilities give visual feedback:** every node, ability and state is inventoried in section 5; what
  shows nothing today gets a look unless it only changes a number.
- **Ruby and Shade keep their lore and feel:** the Ruby a geode broken open, the Shade a dark horned tower.
- **The Aerie keeps its nest and its birds; the nest becomes a clutch of eggs** at its foot, 3, 5 or 7 places and the
  White tower's 7, 9 or 11, never circling among the birds (fourth review). The birds are the effects request's.
- **The Aerie family is redrawn,** the Ruby and the blend most, with the eggs on every look (fourth review).
- **The blend of Ruby and Shade is Bloodstone:** one tower, whichever pick came first, not two named by the order.
- **Barrage, Carpet Bombing and High Perch show nothing on the tower;** Quick Load keeps its hopper.
- **The Spotlight picks' light is the lantern's own,** in the pick's colour, not a hood added to the lantern.
- **Every tower acts visibly** (`motion.png`), each its own way.
- **Picks show on the body:** the Stormcaller's Shockwave and Thunderstrike, the Hexer's hexes in its glass, the
  Mortar's Quick Load, each of the Scorcher's Burning picks differently, and something to
  see for the Beacon's Prism.
- **The wave wakes the board:** every tower wakes when a wave starts and sleeps when it is over, not each tower by
  what enters its reach, which flickers on a busy lane.
- **All looks in one pass,** no pilots reviewed in the game first: the concept sheets of every tower are the
  preparation.
- **Painted works with a lamp and no face**, not a keeper being on each tower, which competes with the enemies for the
  eye; **round steps for every footing**, not each tower's own plan, which needs a flat-faced mass; **puffs, dust and
  flashes repainted now**, the shots, blasts and flame later; **one wind** across the board. Proposed in the first
  round and not objected to in the review.
- **Minimalist like The Witness**, vector only, the towers' identities and colours kept: carried over from the enemy
  revamp.
- **Final art review** (an independent critic, scored against an 8/10 bar for beauty, one hand with the enemies, clarity
  at 1x, meaning and calm; from 7 to 8): a full-board sheet added (`board.png`); the Obelisk cut as a slate stone, apart
  from the Monolith enemy; no accidental faces (the Sniper's lens, the Mortar's volley); idle glows held to about 0.6
  of a cell; footings tinted toward their tower's colour; the Sniper, Burst, Scorcher and Beacon growing by tier; the
  Mortar's barrel in dark iron; the Shade lifted on dark floors; the Scorcher's nozzle never upright; the Obelisk's
  inlay tinted by rune; the Burst's arm raised and pale against its sled; the Soulfire set apart by value; Rifling, the
  muzzle brake, Predictive Fire's sight and Coated Shells dropped as invisible at play size; the Fourth Shot white-hot;
  the nest's eggs gathered into one clutch and the Quick Load hopper an open box of upright shells, no longer read as
  goggles (both reopened by the owner, 2026-12-01). Left as the owner chose them: the Ruby.

## Open questions

None: every look and regression is approved.
