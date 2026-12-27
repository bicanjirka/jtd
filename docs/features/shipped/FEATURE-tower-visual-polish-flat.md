# Feature Request: Tower visual polish

> **Status: implemented.** All seven towers are done by the `jtd-visual-polish-of-tower` skill, the Obelisk last
> (2026-12-21); what their reviews left is in `TODO.md`.

## Summary

Each tower is polished as a whole: its body at every tier, the looks its picks give it, what its nodes show on it, its
shots, grounds and spells. The effects redrawn since 2026-12-17 are liked and are the fixed point: the rest of a tower
is brought up to them, in the style of `docs/UI.md`, "The flat style".

## Towers

A part is done when it is committed; a tower's inventory is `tower-visual-polish/<tower>.md`.

| Tower | Inventory | Body | Cues | Shots | Grounds | Abilities | Wrap-up |
|---|---|---|---|---|---|---|---|
| Mortar | ✅ | ✅ | ✅ | ✅ | ✅ | none | ✅ |
| Sniper | ✅ | ✅ | ✅ | ✅ | none | none | ✅ |
| Burst, Stormcaller, Hexer | ✅ | ✅ | ✅ | ✅ | none | ✅ | ✅ |
| Scorcher | ✅ | ✅ | ✅ | ✅ | none | ✅ | ✅ |
| Aerie | ✅ | ✅ | ✅ | ✅ | ✅ | ✅ | ✅ |
| Obelisk | ✅ | ✅ | ✅ | none | ✅ | ✅ | ✅ |
| Beacon | ✅ | ✅ | ✅ | none | ✅ | ✅ | ✅ |

**Shipped before this request,** and built round, not redone:

| Tower | Look |
|---|---|
| Mortar | The Nuke, the seven blasts, the burning, tar, frost and flare ground, the shells in flight and their trails, the fire and smoke at the muzzle, the dust at the feet, the steam off the pump, the aftershock |
| Aerie | The missiles in flight and their trails, the tails made see-through in its shots part |
| Scorcher | The four fires, how their colours merge, the burn rim |
| Burst | The Stormcaller's and the Hexer's shots and hits, the curses' tails, the bare Burst's hit |

## Current state (what exists today)

- The bodies of the towers done are flat; the Obelisk's is the painted set of the tower revamp, on the new footing.
- Every tower shows its tier by the shared ladder in its footing. What a tier gave shows only on the towers done.
- A node shows on a tower as a cue on one of its parts, or, where a fork or a pick remakes the tower, as a look of its
  own. No list says which node shows what, or why one shows and its sibling does not.
- A tower's lore was one line in a shipped request; it is in `docs/CONTENT.md`, "Tower lore", since this request.

## What this feature adds

- A flat body for every tower and every pick's look, drawn from its lore.
- Tiers that show what they gave: one shared ladder in the footing, and above it one part of the body changed toward
  the tier's free node.
- Every node checked: whether it should show on the board, and whether alike nodes are treated alike.
- The tower's remaining shots, hits, grounds, spells and creatures to the bar of the Mortar's blasts.
- Calm towers: nothing glows that no player acts on, and in a fight nothing moves that means nothing. Between waves each
  tower has one small movement of its own.

Out of scope: any number of the game; the panels' layout and the upgrade tree; enemies.

## Interconnections

- `FEATURE-board-clarity.md` left the look of towers to this request. Its families 4 and 6 are towers' effects (the
  Burst's lightning and clouds, the Aerie's nest and birds, the Sniper's trail, the reload steam): whichever request
  reaches one first redraws it, and it is a shipped look for the other.
- `docs/UI.md`, section 8, rule 8, decides how a dark body such as the Shade's is seen.

## Constraints and open risks

- Paint at 2x is near its limit of 8 ms a typical frame. On 2026-12-20, `--full`, two of every tower: 6.4 in play, 5.4 while
  a boss's turn holds the game, 16.5 of 24 in the slowest frames. A guide, not a decision: with a tenth kept in reserve, each of
  the six families left may add 0.13 ms to the typical frame in play, 0.3 to the held one and 0.85 to the slowest. A family
  that needs more wins it back first; `TODO.md`, "What takes most of the 2x paint", says where. A body is a kept
  picture, and its cost is measured.
- The buy tile and the Info pane paint the tower's flat mark (`TowerMarks`), not its body, so they do not change with
  it. Whether the mark still fits the new body is looked at in each tower's wrap-up.
- A tower that moves between waves cannot be one kept picture then: its cost is measured with the cues. In a fight, where
  the frames are dearest, it stands still.
- A body approved on a sheet may fail on a board: each is accepted in play, beside its own effects.

## Decisions made

By the requester on 2026-12-20.

- ✅ **The body is redrawn,** not only what lies round it. Board clarity's cut of the faceted towers moved this work
  here; it did not drop it.
- ✅ **Board clarity's earlier picks for towers are direction only:** straight edges stay straight, one shared tier
  ladder, no idle glow. The octagon plinth, its inlays, the gem lamps and how faceted a body is are found in the first
  tower's drafts. Turned down: all three as decided; only the glow rule.
- ✅ **A shared tier ladder in the footing, and one part per tier toward its free node.** A mechanic gets a part of its
  own, a stat reshapes a part that is there. Turned down: tiers that are wholly each tower's own; an accent for mechanics
  only.
- ✅ **A node shows on the board if the player acts on it, it tells two towers of a type apart, or it explains something
  seen.** Today's patterns are mostly followed: what nodes show is validated, and a node missing where its sibling shows
  is found. Turned down: acts or tells apart only; anything paid for.
- ✅ **The requester approves every visual added to or removed from a node** before it is drawn; keep and redraw go
  ahead.
- ✅ **Shipped looks stay.** Only where one meets the new body may change without asking; a change to its shape, colours
  or timing needs the requester's yes. Turned down: never touched; the skill decides. Since the Mortar, whose three late
  changes were all wanted, a tower's inventory judges its shipped looks once and may propose changes.
- ✅ **All inventories first, then the Sniper's body alone, then two towers at a time,** a session for each part, with an
  Opus review for each part and one by Fable for each tower (since 2026-12-27 by Opus too, the picture judge). Turned down: three towers at once; a cheaper model for the drawing.
- ✅ **The Mortar is first** and sets the bar for a body, beside the blasts. It has no aiming head, so a head's bar waits
  for the second tower. Turned down: the Sniper; the Scorcher.
- ✅ **Lore lives in `docs/CONTENT.md`.** Turned down: a job's journal; asked each time.
- ✅ **The Mortar's adds and removes** (`tower-visual-polish/mortar.md`): hard steel teeth at the muzzle for Crack,
  doubled at Tier IV, in place of the brass and gold bands; a bigger pump for attack speed; a muzzle of its own for
  Barrage and for Carpet Bombing, and Quick Load's hopper redrawn and showing the payload; the bore's idle glow, the
  waiting steam, the pump's dial and the rack's common shells gone. Turned down: a feed beside the gun for each
  Loading pick; no Loading pick shown.
- ✅ **The Mortar's lamp burns only for what the player acts on:** a loaded Nuke, a tier waiting. Awake, asleep and
  jammed no longer show in it; the glow round the whole tower says jammed.
- ✅ **A body is cut eight-sided,** in two or three flat tones a mass. Turned down: the same tones on round masses.
- ✅ **The shared ladder:** a bare slab, one step, two steps, a step in the tower's colour, a gold step; under all seven
  towers at once, the old bodies standing on it until their turn. Turned down: each tower as its turn comes.
- ✅ **The Mortar's barrel takes after the flat set of before the revamp:** stout, with a copper hoop and a wide copper
  mouth. Turned down: a slim barrel with a steel mouth.
- ✅ **Plain shells have a place of their own in the Mortar's crate:** a Normal and a Heavy rise out of an empty one beside
  the bought kinds. Turned down: out of the middle, through the bought shell there.
- ✅ **The Flare is near white** wherever its shell shows, so it is no second yellow beside the Heavy.
- ✅ **A ground moves only for the enemies on it:** the Flare burns up while one stands there and lies still for nobody, as
  a Beacon's edge shows only when its light changes. Turned down: a slow pulse all wave; smoke, which would hang over the
  lane.
- ✅ **Off the board the tower follows and is not redesigned.** A pictogram changes only with its node's board visual;
  whatever else is seen off the board goes to `TODO.md` for the requester.
- ✅ **Alive between waves, calm in a fight** (A1 in the inventories). Between waves each tower has one small, slow movement from its
  lore, without any glow: the Sniper scans, the onager creaks, birds circle the Aerie, the captive breathes, the Beacon looks
  round. In a fight only what means something moves. Idle glows and their breathing go everywhere; a lamp still calls when a
  tier waits. Replaces "nothing moves idle". Turned down: moving always without glow; still always; as today.
- ✅ **A pip for every spell** (A2), as the Burst has: the Sniper's Snap Shot and Long Shot, the Scorcher's Unchained, the Aerie's
  Eagles and Ice Shockwave. Each in its spell's colour with a small mark of its own.
- ✅ **A Beacon's light shows on a tower's footing** (A3), a warm edge in place of the gold ring over barrel, glass or rune;
  Sanctuary closes it all the way round.
- ✅ **A2 and A3 are every tower's:** each is a commit of its own on main, made with the Sniper's cues. Done: `SpellLooks`
  holds each spell's colour and mark, `FootingLightArt` paints the light.
- ✅ **Every proposal of the six inventories,** as each one's "Decided" has it, the changes to shipped looks (B2, B7, C7) and the
  lore lines included.
- ✅ **The Scorcher's body is its fuel:** one gun on an oil drum, or on the captive that takes its place
  (`tower-visual-polish/scorcher.md`). Turned down: a tank or a creature beside the gun; creatures without faces.
- ✅ **The order after the Sniper:** the Scorcher with the Beacon, then the Burst with the Obelisk, and the Aerie as soon as a place
  is free. The Burst and the Beacon share `TowerStrokePainter.paintBeam`, the Aerie and the Scorcher Shatter's slivers: neither
  pair runs together. Turned down: the Burst and the Obelisk first.
- ✅ **Between waves the Mortar stands its barrel straight up,** facing the viewer, and the ring of teeth at its mouth turns
  a few teeth now and then, at random. Without teeth, at Tier 0, it only stands up. Straight up it is one picture whichever
  way it aimed, so the ring's steps are kept once. Turned down: a slow stroke of its pump; a barrel that looks round, as the
  Sniper's.
- ✅ **A spell's pip fills as a rim round its mark,** the Burst's too. Turned down: a pie, which cuts through the mark.
- ✅ **Between waves the Stormcaller's ball floats, and a mote circles in the Hexer's glass,** which is a round
  see-through ball with the hex inside it (2026-12-21, `tower-visual-polish/burst.md`, B8 and B9). Turned down: a spark
  up the coil, claws that flex.
- ✅ **Between waves the Obelisk's shadow tells the hour,** one sun for every stone, laid down the steps of its footing
  (2026-12-21, `tower-visual-polish/obelisk.md`, A1), **and a Scorcher on oil stands still,** since oil does not
  breathe (`tower-visual-polish/scorcher.md`). Turned down for the Obelisk: a gleam down the rune, grit from the grooves.

## Open questions

None.
