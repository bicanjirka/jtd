# The Mortar's visual inventory

One row per node and per thing the tower shows. Made for `docs/features/FEATURE-tower-visual-polish.md`, which holds
the rules the Test column names:

- **acts**: the player acts on it, or it is a state they watch.
- **apart**: it tells apart two Mortars that play differently.
- **explains**: something seen on the board would have no cause without it.
- **tier**: the body's part for what the tier gave.

A verdict of keep with nothing shown means it stays without a visual. Adds and removes are approved (2026-12-20).

## Nodes

| Tier | Node | Kind | Shows today | Test | Verdict | Part |
|---|---|---|---|---|---|---|
| 0 | Heavy Shell | free | The Heavy's top in the bore, its capsule in the magazine; a Heavy on the rack | acts | keep the first two, remove the rack's shell | cues |
| 0 | Splash | free | The blast | explains | shipped | |
| 0 | Big Bore | stat | Nothing; more Heavies come | none | keep | |
| 0 | Predictive Fire | ability | Nothing; a sight was drawn once and dropped as too small to see | none | keep | |
| 0 | Wide Crater | stat | Nothing; the blast is drawn as wide as it reaches | none | keep | |
| 0 | Packed Charge | stat | Nothing | none | keep | |
| I | Crack | free | Nothing on the tower | tier | **add** a ring of hard steel teeth at the muzzle | body |
| I | Concussion | ability | Nothing on the tower; the Heavy's blast | explains | shipped | |
| I | Shrapnel | ability | Nothing on the tower; the Heavy's blast | explains | shipped | |
| I | Napalm | ability | A shell on the rack, its top in the bore, its capsule; blast and burning ground | apart | redraw the rack's shell larger; blast and ground shipped | cues |
| I | Tar Shell | ability | As Napalm, with tar | apart | as Napalm | cues |
| I | Cryo | ability | As Napalm, with frost | apart | as Napalm | cues |
| I | Flare | ability | A shell on the rack in a halo, its top in the bore, its capsule; its ground | apart | redraw the rack's shell larger; **remove** the halo | cues |
| II | Range | free | A longer barrel, and a brass band | tier | keep the length, **remove** the band | body |
| II | Overcharge | stat | Nothing | none | keep | |
| II | Heavy Rack | stat | Nothing; more Heavies come | none | keep | |
| II | Aftershock | ability | The second burst on the ground | explains | shipped | |
| II | Coated Shells | ability | The shell in flight, dipped in the payload, and its trail | explains | shipped | |
| II | Deep Crack | stat | Nothing | none | keep | |
| III | Attack speed | free | Nothing | tier | **add** a second cylinder to the pump, which moves to where the barrel never hides it | body |
| III | Barrage | pick | A yellow bar in the bore | apart | **add** three barrels bound together, **remove** the bar | body |
| III | Carpet Bombing | pick | The same yellow bar | apart | **add** three barrels in a row across, **remove** the bar | body |
| III | Quick Load | pick | A hopper in the rack's place; its shells read as teeth | apart | redraw the hopper; **add** the payload's colour on one of its shells | body, cues |
| III | Lasting Mix | stat | Nothing; the ground stays longer | none | keep | |
| IV | Crack doubled | free | A second, gold band, and an extra gold shell on the rack | tier | **add** a second ring of teeth; **remove** the band and the shell | body, cues |
| IV | Fusion | pick | The Nuke: on the rack in a halo, its glow in the bore, the brace, its capsule | acts | keep; **remove** the rack's halo; the Nuke itself shipped | cues |
| IV | Rich Mix | pick | Nothing on the tower; the magazine's kinds alternate | none | keep | |
| IV | Fire for Effect | ability | Nothing on the tower; a landed Flare calls three shells | none | keep | |

## Not a node

| Thing | Shows today | Test | Verdict | Part |
|---|---|---|---|---|
| Footing, Tier 0 to IV | Paving, one step, two steps, wider with an inlay, widest with a lit ring and four gold studs | tier | redraw: the shared ladder | body |
| Barrel, legs, hip | Dark iron, turning to its target in 32 steps | | redraw flat | body |
| Loaded shell's top in the bore | Each kind in its own drawing | acts | keep | cues |
| A Nuke loaded | The bore glows in the hazard colour, the body braces | acts | keep | cues |
| The bore's glow, awake and asleep | Orange, breathing all wave; low between waves; brighter as a reload ends and as a tier rises | none | **remove** | cues |
| The bore's glow, jammed or blinded | Flickers low | none | **remove**: the violet glow round the whole tower says it | cues |
| The bore's glow, a tier waiting | Beats twice every few seconds | acts | keep | cues |
| Pump | A rod in three steps | | redraw with Tier III's part | body |
| Pump dial | A needle that turns red when loaded | none | **remove**: two pixels wide in play | cues |
| Steam as a reload ends | One flat puff | explains | shipped with the shells in flight | |
| Steam while it waits | A puff every 1.5 s with no target | none | **remove** | cues |
| Rack | A shell per kind it can load, the Normal and the Heavy always | apart | redraw larger; **remove** the Normal and the Heavy | cues |
| Shell carried to the bore | An arm lifts it from the rack or the hopper | explains | redraw: it needs a place to come from | cues |
| Shot | Fire and smoke at the muzzle, dust at the feet, squat and recoil | explains | shipped with the shells in flight; its size follows the barrel | shots |
| Magazine at the foot | Every shell ready, front first; hidden while all are Normal | acts | keep | |
| Blasts, shells in flight, trails | | explains | shipped | |
| Burning, tar and frost ground | | explains | shipped | |
| Flare's ground | A pale field, a flare lying in its middle: still while nobody stands there, flickering and sparking while somebody does | explains | redrawn flat, without motes | grounds |
| Fallout | A green disc with motes | explains | keep: `FEATURE-board-clarity.md` redraws it | |
| Lit by a Beacon, taught, in a sanctuary | Rim, star, ring, the same on every tower | acts | keep | |
| Jammed or blinded | A violet glow round the tower, the body sags | acts | keep | |
| Node bought, tier risen, look changed | A glint, dust, the old look sinks, a light round Tier IV's ring | acts | keep; the ring's light follows the new ladder | body |
| Sold | Sinks into the footing | acts | keep | |

## Findings

- **The Loading picks were unequal:** one remade the tower, two shared a mark that did not tell them apart.
- **Three tiers of five said nothing of what they gave.** The bands only counted tiers, which the footing does.
- **Quick Load hid the rack,** and with it the payload, the Flare and the Nuke. The approved colour in the hopper covers
  the payload only. The body part should try the bought kinds' rack beside the hopper: that treats all five alike.

## Done with the body

Every row marked body, and these marked cues, which the new body could not stand without: the crate at its feet with the
bought kinds only, Quick Load's case with their colours on top, the bore's glow, the dial and the waiting steam gone, the
carried shell. The lamp that calls for a waiting tier moved from the bore to the hip, where it cannot tint the shell in the bore; its light does fall on the crate.

Each shell of a volley now leaves its own barrel, which empties as it goes: the shells' start, fire and smoke moved, their
drawing did not.

## Done with the cues

The carried shell is the cut shell that stands in the crate: a bought kind lifts off its own place there, a Normal and a
Heavy rise out of the empty place beside them, and every kind out of Quick Load's case. It grows on its way to the size of its barrel and sinks in:
down to the nose the bore then shows, or wholly for a Heavy, a Cryo and a Flare, whose tops there are flat. A Heavy wears
its gold band on the way. Every state was looked at alone and with all a tree allows at once.

## Done with the shots

The fire and smoke at the muzzle shipped with the shells and keep their drawing; their size follows the barrel they leave,
and the glow round the fire is smaller and weaker (2026-12-20).

## Left for later parts

- **Beacon:** its rim lies over the bore of the barrel that fires, and pales a Nuke loaded in a Barrage.
- **Wrap-up:** the panels' mark (`TowerMarks`) against the new body.

## Lore

In `docs/CONTENT.md`, "Tower lore". The base line and the Nuke's still fit. Added: Barrage, Carpet Bombing and Quick
Load. No other node has a look or a creature, so none needs a line.
