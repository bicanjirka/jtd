# The Mortar's visual inventory

One row per node and per thing the tower shows whose verdict changed something; what is not listed was kept or had
shipped. Made for `docs/features/shipped/FEATURE-tower-visual-polish-flat.md`, which holds the rules the Test
column names:

- **acts**: the player acts on it, or it is a state they watch.
- **apart**: it tells apart two Mortars that play differently.
- **explains**: something seen on the board would have no cause without it.
- **tier**: the body's part for what the tier gave.

"Shows today" is what it showed before. Adds and removes are approved (2026-12-20).

## Nodes

| Tier | Node | Kind | Shows today | Test | Verdict | Part |
|---|---|---|---|---|---|---|
| 0 | Heavy Shell | free | The Heavy's top in the bore, its capsule in the magazine; a Heavy on the rack | acts | keep the first two, remove the rack's shell | cues |
| I | Crack | free | Nothing on the tower | tier | **add** a ring of hard steel teeth at the muzzle | body |
| I | Napalm | ability | A shell on the rack, its top in the bore, its capsule; blast and burning ground | apart | redraw the rack's shell larger; blast and ground shipped | cues |
| I | Tar Shell | ability | As Napalm, with tar | apart | as Napalm | cues |
| I | Cryo | ability | As Napalm, with frost | apart | as Napalm | cues |
| I | Flare | ability | A shell on the rack in a halo, its top in the bore, its capsule; its ground | apart | redraw the rack's shell larger; **remove** the halo | cues |
| II | Range | free | A longer barrel, and a brass band | tier | keep the length, **remove** the band | body |
| III | Attack speed | free | Nothing | tier | **add** a second cylinder to the pump, which moves to where the barrel never hides it | body |
| III | Barrage | pick | A yellow bar in the bore | apart | **add** three barrels bound together, **remove** the bar | body |
| III | Carpet Bombing | pick | The same yellow bar | apart | **add** three barrels in a row across, **remove** the bar | body |
| III | Quick Load | pick | A hopper in the rack's place; its shells read as teeth | apart | redraw the hopper; **add** the payload's colour on one of its shells | body, cues |
| IV | Crack doubled | free | A second, gold band, and an extra gold shell on the rack | tier | **add** a second ring of teeth; **remove** the band and the shell | body, cues |
| IV | Fusion | pick | The Nuke: on the rack in a halo, its glow in the bore, the brace, its capsule | acts | keep; **remove** the rack's halo; the Nuke itself shipped | cues |

## Not a node

| Thing | Shows today | Test | Verdict | Part |
|---|---|---|---|---|
| Footing, Tier 0 to IV | Paving, one step, two steps, wider with an inlay, widest with a lit ring and four gold studs | tier | redraw: the shared ladder | body |
| Barrel, legs, hip | Dark iron, turning to its target in 32 steps | | redraw flat | body |
| The bore's glow, awake and asleep | Orange, breathing all wave; low between waves; brighter as a reload ends and as a tier rises | none | **remove** | cues |
| The bore's glow, jammed or blinded | Flickers low | none | **remove**: the violet glow round the whole tower says it | cues |
| Pump | A rod in three steps | | redraw with Tier III's part | body |
| Pump dial | A needle that turns red when loaded | none | **remove**: two pixels wide in play | cues |
| Steam while it waits | A puff every 1.5 s with no target | none | **remove** | cues |
| Rack | A shell per kind it can load, the Normal and the Heavy always | apart | redraw larger; **remove** the Normal and the Heavy | cues |
| Shell carried to the bore | An arm lifts it from the rack or the hopper | explains | redraw: it needs a place to come from | cues |
| Flare's ground | A soft grey disc with glowing motes | explains | redraw flat, without motes | grounds |
| Node bought, tier risen, look changed | A glint, dust, the old look sinks, a light round Tier IV's ring | acts | keep; the ring's light follows the new ladder | body |

## Findings

- **The Loading picks were unequal:** one remade the tower, two shared a mark that did not tell them apart.
- **Three tiers of five said nothing of what they gave.** The bands only counted tiers, which the footing does.
- **Quick Load hid the rack,** and with it the payload, the Flare and the Nuke. The approved colour in the hopper covers
  the payload only. The body part should try the bought kinds' rack beside the hopper: that treats all five alike.

## Done with the body

Every row marked body, and these marked cues, which the new body could not stand without: the crate at its feet with the
bought kinds only, Quick Load's case with their colours on top, the bore's glow, the dial and the waiting steam gone, the
carried shell. The lamp that calls for a waiting tier moved from the bore to the hip, where it cannot tint the shell
in the bore, and on the side away from the crate, so it tints no shell there either.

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

## Done with the grounds

The Flare's ground is flat like the other three, with a flare lying on it, under what walks there. It is still for nobody,
and flickers and spits sparks while a seen enemy stands on it.

## Wrap-up

The tile, the Info pane and the pictograms still fit: the mark is a stout barrel with a hoop and a wide mouth, and Barrage
and Carpet Bombing are drawn as their barrels stand. What stays weak is in `TODO.md`, "Weak spots of the polished Mortar".

## Lore

In `docs/CONTENT.md`, "Tower lore". The base line and the Nuke's still fit. Added: Barrage, Carpet Bombing and Quick
Load. No other node has a look or a creature, so none needs a line.
