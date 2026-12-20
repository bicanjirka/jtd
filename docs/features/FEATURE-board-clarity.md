# Feature Request: Board clarity

> **Status: in progress, one family at a time.** The scope was cut on 2026-12-20: the faceted redraw of enemies and
> towers is dropped, what has shipped is only listed, and the long record of the review rounds is in git
> (`git show 55e7b3fbe:docs/features/FEATURE-board-clarity.md`).

## Summary

On a board in play, enemies, their signs and the effects crowd into one mass. This request makes the board readable: a
dark, calm ground, a crowd whose members can be told apart, and effects of one clear shape each. The style is
`docs/UI.md`, "The flat style", and its bar is the Mortar's blasts.

## Redrawn one family at a time

Each family ships by the `jtd-visual-polish` skill. Its row moves up as it ships.

| Family | State |
|---|---|
| The Nuke, the Mortar's seven blasts, the burning, tar and frost ground | Shipped 2026-12-17 |
| The Mortar's shells and the Aerie's missiles in flight, with their trails | Shipped 2026-12-17 |
| The Mortar's aftershock: the rift that glows where a shell landed, and its burst | Shipped 2026-12-20 |
| The Scorcher's four fires, how their colours merge, the burn rim and a boon's rim | Shipped 2026-12-20 |
| The Stormcaller's and the Hexer's shots and hits, the curses' tails, the bare Burst's hit, the mark of a dodge | Shipped 2026-12-20 |
| The crowd: body size, bars, belts, badges, the outline on a hidden enemy | Shipped 2026-12-20 |
| The five families below it | Not started, in their order |

Status marks: ✅ settled by the requester, ❔ needs the requester's answer, ⭐ the proposed answer.

### 1. The crowd

Shipped; what the requester settled, all on 2026-12-20:

- ✅ **Smaller bodies:** 0.85x the old radius, not 0.75x. A boss keeps its size.
- ✅ **One health bar per enemy, never merged,** narrower than its body, on a dark plate (`bars-options.png`, A).
- ✅ **Belts that fit:** symbols where they clear the neighbours' belts, else beads, at every zoom. Beads differ by shape
  as well as by colour.
- ✅ **Badges always show.** Chevrons shrink with their body; a star, a crown and a skull keep their size.
- ✅ **An outline on a hidden enemy:** a dashed pale line, full behind a boss or a tower, weaker behind ordinary
  neighbours, never on an invisible enemy. A Nuke's blast and other brief effects cover enemies as before.
- ✅ The upgrade arrow lost its halo.

### 2. Board

**Today:** floors have an OKLCH lightness of 0.23 to 0.29. A chevron comes every 1.5 cells, pulses and drags a wake.

- ✅ **The floor goes to about 0.23** (2026-12-20), where the Rift is already. On Iron Crossing a boss's phase takes the
  painted floor from 0.29 to 0.17 today; from 0.25 to 0.15 on a floor of 0.23, and from 0.21 to 0.14 on one of 0.19.
  - ✅ **The condition:** a boss's phase stays as dramatic as today. The dark stays a boss's phase and nothing else
    (`docs/UI.md`, section 8 rule 12).
  - ✅ What carries the fight where the floor has less far to sink: the boss's own light, stronger.
- ✅ **A calmer ground** in each level's hue, with a faint haze and motif. Iron Crossing's rivet dots go.
- ✅ **Quieter path marks:** a chevron every 3 cells at about 80% of today's size, no pulse and no wake, fainter dashes.
  - ✅ Chevrons still travel along the lane (2026-12-20): they say which way it runs.
- **First:** how dark things stay visible on dark ground (`TODO.md`, "Dark things get lost on dark ground"). It covers
  invisible enemies too, whose pale ghost would stand out more than it may.
  - ✅ The rule (2026-12-20): a thin pale rim in the thing's own hue. Dark enemies and the Shade tower get it too, where
    they sink into the floor; their design stays.

### 3. Signs on enemies, and fallout

**Today:** flames, bubbles, motes and daze beads are soft painted masses with halos. Fallout ground and an irradiated
enemy both show rising yellow-green motes, so after a Nuke the two can't be told apart.

- ✅ **Every status still shows,** each as one crisp mark in a fixed place, with no halo.

  | Status | Proposed mark |
  |---|---|
  | Burning | one flame crown on top |
  | Poison | one or two bubbles |
  | Healing | one rising plus per heal |
  | Irradiated | two motes |
  | Dazed | three stars |
  | Chilled | a blue tint and an ice rim |

  - ❔ Strength, shown today by how many marks there are: ⭐ one mark in two or three sizes.
  - ❔ Bleeding, Soulfire's burn, tarred, anchored, dragged: ⭐ today's sign, redrawn crisp.
- ✅ **Fallout:** a still hazard mark in place of its motes, so rising motes mean only an irradiated enemy.
  - ❔ Which mark: ⭐ not the trefoil, which was removed on purpose.

### 4. The Burst's lightning and clouds

- The jumps of an Arc and the bolts of a Shockwave and a Storm Cloud are thin zigzags of one width, weak beside the
  lightning of the Stormcaller's hit.
- The Thunderstrike's and the Storm Cloud's clouds are shaded puffs of the older set, and so is the Burst's stone in flight.

### 5. Hex of Doom

**Today:** a demon's head dives in from above and bites.

- ✅ **The head grows out of the rim** in the last moment before the Doom pays out: horns rise from the aura, jaws form
  round the enemy, snap shut and fade. No bones and no daze. A Doom ended early snaps at once.
- ❔ Outline only, or flat masses with eyes: ⭐ whichever still reads as a head at 1x on a render. An outline of two
  crescents was turned down before as "neither a mouth nor a creature".
- ❔ How a stronger Doom shows: ⭐ a brighter flash at the snap, hardly its size.
- ❔ The other hexes' sectors meanwhile: ⭐ they stay.

### 6. The Aerie's nest and birds, and what is left over

- **An empty place in the nest** looks like a lump of coal.
  - ✅ The eggs go, and the missiles show as a gauge at the tower's foot: a pip per place in its missile's colour,
    hollow when empty, filling while it hatches.
  - ❔ Where a missile leaves from: ⭐ the spire's tip. Where the cue that a Release waits shows: ⭐ the spire's lamp.
  - ❔ Whether the count still shows with the readouts Off, as the nest does today.
- **The Ruby tower's birds** look like stray sparks, not birds.
- **The Sniper's trail** is cream, near the colour of stone: ✅ Sniper green for its plain round. The special rounds keep
  the colours that tell them apart.
- **The reload steam** is still puffs of the older set.

## Out of scope

- **The look of enemies and towers** (2026-12-20): no faceted bodies, no new plinths, no gem lamps. Only a body's size
  and the Aerie's nest change. A tower's look is `FEATURE-tower-visual-polish.md`'s.
- Any number of the game: damage, ranges, prices.
- Panels, the toolbar and the art of the level select.

## Constraints and open risks

- **Paint at 2x is near its limit:** a typical frame took 7.0 ms of 8 on 2026-12-20.
- **A darker floor reverses rules** of `docs/UI.md` (section 3 rule 1, section 8 rule 3), changed with it. Level floors
  move closer together, so a level's identity rides on its lanes and light.
- **The game reads a body's radius** for the click that selects an enemy and for whether a boss has room to call its guards.
- A family is accepted on a board in play, never on a sheet alone.

## Art

In `docs/features/board-clarity-art/`; mocks for discussion, not the final look.

| File | What it shows |
|---|---|
| `crowd-v15-flat-main.png` | the same 30 spawns and 16 towers at `v1.5`, `look-flat` and `main` of 2026-12-08 |
| `floor-today-dark-black.png` | the floor of 2026-12-08, the floor at 0.19, the old black; no boss's phase |
| `bars-options.png` | bars: `look-flat`, 2026-12-08, A (chosen), B, at 1x and 2.16x on both floors |
| `crowd-belts-today-vs-c.png` | a single-file crowd's belts as symbols and as beads, and one belt per clump (turned down) |
