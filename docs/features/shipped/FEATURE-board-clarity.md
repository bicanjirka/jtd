# Feature Request: Board clarity

> **Status: implemented** (2026-12-23). The scope was cut on 2026-12-20: the faceted redraw of enemies and
> towers is dropped, what has shipped is only listed, and the long record of the review rounds is in git
> (`git show 55e7b3fbe:docs/features/FEATURE-board-clarity.md`).

## Summary

On a board in play, enemies, their signs and the effects crowd into one mass. This request makes the board readable: a
dark, calm ground, a crowd whose members can be told apart, and effects of one clear shape each. The style is
`docs/UI.md`, "The flat style", and its bar is the Mortar's blasts.

## Redrawn one family at a time

Each family shipped by the `jtd-visual-polish` skill or a skill built on it.

| Family | State |
|---|---|
| The Nuke, the Mortar's seven blasts, the burning, tar and frost ground | Shipped 2026-12-17 |
| The Mortar's shells and the Aerie's missiles in flight, with their trails | Shipped 2026-12-17 |
| The Mortar's aftershock: the rift that glows where a shell landed, and its burst | Shipped 2026-12-20 |
| The Scorcher's four fires, how their colours merge, the burn rim and a boon's rim | Shipped 2026-12-20 |
| The Stormcaller's and the Hexer's shots and hits, the curses' tails, the bare Burst's hit, the mark of a dodge | Shipped 2026-12-20 |
| The crowd: body size, bars, belts, badges, the outline on a hidden enemy | Shipped 2026-12-20 |
| The board: the floor, its motif and haze, the path marks, a boss's light, dark things on dark ground | Shipped 2026-12-20 |
| The signs on enemies, and fallout ground | Shipped 2026-12-20 |
| What enemies do: the grounds they leave, their casts, shields and arrivals, the wind behind one shoved, sprinting or hastened | Shipped 2026-12-20 |
| The Sniper's shots, hits and muzzle fire | Shipped 2026-12-20; the Long Shot's rings and ground redrawn as a shock wake 2026-12-24 |
| Each boss's light and the moments of its fight, cut from its own matter: entrance, turn, shield break, fall | Shipped 2026-12-20 |
| The Beacon's light on the enemies in it, its Spotlight's beams and the spot it holds an enemy in, its Watchman's band | Shipped 2026-12-21 |
| The Scorcher's shots: Possession's leap, the Shatter's shards (the Aerie's too), the steam off a nozzle, a calmer glow at it | Shipped 2026-12-21 |
| The Scorcher's loose captives: the empty stand, Soul Hunt's head, the Whiteout's Yeti, the Dragon over the fire it leaves | Shipped 2026-12-21 |
| The loose Dragon's fire: breathed to its true reach all round, with or without Scorched Earth, in place of the dim swath behind it | Built 2026-12-30 |
| The Scorcher's touch-up: a new Daemon, tiers told apart, its captives' break-out and return, the flame leaving the nozzle | Shipped 2026-12-21 |
| The bodies of four bosses: Talos, the Storm Twins, the Minotaur, the Warden | Shipped 2026-12-21 |
| The Burst's shots: the stone in flight, the Arc's forked tail and its jumps (the Shockwave's and the Storm Cloud's bolts with them), the Hexer's orb, sparks and souls flying home | Shipped 2026-12-21 |
| The Burst's spells: the Thunderstrike's and the Storm Cloud's storm, the Shockwave's ring, the Effigy's doll, the Doom's bite | Shipped 2026-12-21 |
| The ice on a frozen enemy, in all three ices, and its breaking: the colour pass | Shipped 2026-12-21 |
| The player's spells in hand: every aim, its marks and the casting tower, the spells' tiles, a spell's pip on every tower that casts one | Shipped 2026-12-22, aims redrawn 2026-12-24 |
| The towers' new spells: the Air Strike's plane and the shells it drops, Lightfall's thrown light, the Menhir's stone | Shipped 2026-12-22; the Menhir's fall, crater and thump 2026-12-24 |
| The Rift's spells: Morale's discs, up a tower and down an enemy (redrawn 2026-12-23 from the Tether's cord and loop), the Breach's shattered floor and regrowing crust, the holes it gives back through | Built 2026-12-22, reviewed and fixed; the Breach redrawn the same day |
| The Bloodstone Aerie's Ice Shockwave: a swell of ruby ice that swallows what it passes | Shipped 2026-12-22 |
| The Aerie's nest and birds, and what is left over | Shipped: the nest's gauge, its hollow places and the missile from the spire's tip 2026-12-21, with the Aerie's polish; the Ruby's ember birds 2026-12-22 |
| A tower's own moments (jam, leaving the cell, placement, range, selection) and a crit's star | Shipped 2026-12-22 |
| An enemy caster's strike at the towers | Shipped 2026-12-22 |
| The Stormcaller's coil under its dish, and the Hexer's picks, told by their claws | Shipped 2026-12-22 |
| The Obelisk: its rune lit in steps, its stone against dark floors | Shipped 2026-12-22 |
| The Scorcher's loose captives, as the creatures they are on its stand | Shipped 2026-12-22; how each goes from it and forms on it again 2026-12-24 |
| A spell's pip under its tower, as the spell's own picture: its tile's or its node's | Shipped 2026-12-22 |
| The Keeper's wind-up: the mark on its health bar, the dunes turned and the lanes' chevrons run backward | Shipped 2026-12-22 |
| The bosses' fight effects: the Keeper, the Haunting, the Monolith, the Colossus, the Molten Core, Talos's shell, the Storm Twins, the Warden, the Untouchable, the Grandmaster, the Vigil, the Citadel, the Last Lap, the Long Winter, the Regrowth, the Pilgrimage, the Blackout, the Caldera, the Landslide | Shipped 2026-12-22 |
| The Haunting to its end: seen whole before the veil closes, drawn out into a streak as it leaves, its lamp and its fall; its Shades as small soft hoods with a face, who come home as a rag or a flame | Shipped 2026-12-27 |
| Scorched earth, under a breath and behind a loose dragon: crust plates that glow in their cracks and cool each from when the flame left it, in place of discs | Built 2026-12-24 |
| The enemies: every look round and smooth, ranks as growth, affixes on the body | Shipped 2026-12-23, by `FEATURE-enemy-look-polish.md` |

Weak neighbours seen while the towers' new spells were polished: a Mortar blast's ground covers a Menhir standing in
it whole; a sold Obelisk's stones, and every stone at a wave's end, go at once.

Status marks: ✅ settled by the requester, ❔ needs the requester's answer, ⭐ the proposed answer.

### 1. The crowd

Shipped; what the requester settled, all on 2026-12-20:

- ✅ **Smaller bodies:** 0.85x the old radius, not 0.75x. A boss keeps its size.
- ✅ **One health bar per enemy, never merged,** narrower than its body, on a dark plate (`bars-options.png`, A).
  One that would touch its neighbour steps down a row, and a chevron that would lie on a neighbour's body goes (2026-12-20).
- ✅ **Belts that fit:** symbols where they clear the neighbours' belts, else beads, at every zoom. Beads differ by shape
  as well as by colour.
- ✅ **Badges always show.** Chevrons shrink with their body; a star, a crown and a skull keep their size.
- ✅ **An outline on a hidden enemy:** a dashed pale line, full behind a boss or a tower, weaker behind ordinary
  neighbours, never on an invisible enemy. A Nuke's blast and other brief effects cover enemies as before.
- ✅ The upgrade arrow lost its halo.

### 2. Board

Shipped; what the requester settled, all on 2026-12-20:

- ✅ **The floor at about 0.23** in OKLCH lightness, each level in its own hue, no darker: a boss's phase still has to
  stay as dramatic as before. The dark is a boss's phase and nothing else.
- ✅ **The boss's own light carries its phase:** wider and stronger the darker the phase.
- ✅ **A calmer ground:** a faint haze and motif, no rivets.
- ✅ **Quieter path marks:** a chevron every 3 cells at 80% of the old size, no pulse, no wake, fainter dashes. They still
  travel along the lane.
- ✅ **Dark things:** a thin pale rim in the thing's own hue, where it sinks. On these floors only the Shade tower's spire
  did. An invisible enemy's ghost is a little dimmer, so it stands out no more than before.

### 3. Signs on enemies, and fallout

Shipped; what the requester settled, all on 2026-12-20:

- ✅ **Every status shows as one crisp mark in a fixed place,** with no halo: a flame crown, bubbles, a plus, two
  splinters, three stars, drops; a chill is a blue tint and a rim of ice. Two fires burn side by side.
- ✅ **Strength is the mark's size,** one of three, never a number of marks.
- ✅ **Tarred, anchored and dragged** keep their signs, the last two drawn closer to the body.
- ✅ **Fallout is ringed with hazard tape** along its edge, its middle free, so a rising mote means an irradiated enemy.
  Turned down: a warning triangle, puddles, glowing cracks.

### 4. The Burst's lightning and clouds

Shipped by the tower polish (`tower-visual-polish/burst.md`, shots and abilities):

- ✅ The jumps of an Arc and the bolts of a Shockwave and a Storm Cloud are one flat jagged band with a white heart.
- ✅ The Thunderstrike's and the Storm Cloud's clouds are one flat storm cut, lit beneath as it strikes; the stone in
  flight is flat.

### 5. Hex of Doom

Shipped 2026-12-21 by the tower polish (`tower-visual-polish/burst.md`, abilities).

- ✅ **The head grows out of the rim** in the last moment before the Doom pays out: horns rise from the aura, jaws form
  round the enemy, snap shut and fade. No bones and no daze. A Doom ended early snaps at once.
- ✅ Flat masses with eyes, in three dark tones, the jaw's upper edge lit in the hex's violet (2026-12-21). An outline of
  two crescents was turned down before as "neither a mouth nor a creature"; lighter tones were lost in the Hexer's violet.
- ✅ A stronger Doom shows in a bigger flash at the snap, hardly its size.
- ✅ The other hexes' sectors stay.

### 6. The Aerie's nest and birds, and what is left over

- **An empty place in the nest** looks like a lump of coal.
  - ✅ The eggs go, and the missiles show as a gauge at the tower's foot: a pip per place in its missile's colour,
    hollow when empty, filling while it hatches.
  - ✅ The bowl goes too. A missile leaves from the spire's tip, which lights while a Release waits.
  - ✅ The count hides with the readouts Off, as every gauge does (2026-12-22).
- **The Ruby tower's birds** look like stray sparks, not birds.
  - ✅ Redrawn as ember birds with wings that beat (2026-12-22).
- ✅ **The reload steam** is thin flat blades off the nozzle, the way the Mortar's pump hisses (2026-12-21).

### 7. A boss's light and the moments of its fight

Shipped; what the requester settled, all on 2026-12-20:

- ✅ **Each boss its own matter**, after the draft of Talos, the Storm Twins, the Pilgrimage and the Long Winter: what lies
  in its light, more of it each phase and changed in its last; what it draws in and bursts out with as it turns; a
  footfall's worth as it enters; a burst as its shield breaks; and the largest over the whole board as it falls.
- ✅ **No shared moment where the boss's own effects tell it:** the Long Winter's, the Grandmaster's and the Monolith's
  fall, the Grandmaster's and the Caldera's burst, Talos's and the Untouchable's shield break. The Vigil's last phase
  bursts in its own cross of light.
- ✅ **The Monolith, finished 2026-12-27:** its stones and the chunks of ground in its light float, each over its own shadow
  and in its own time; the game stands still for both its later phases, for as long as their melody, and it tears stones
  out of the ground on the melody's beats; at its fall the floor at the end of its way shatters as under the Breach, which
  its round unlocks, and swallows its last three stones.
- ✅ **A fall waits** for the standstill the boss's own fall holds the game for.

### 8. The bodies of four bosses

Shipped 2026-12-21, on the requester's ask after section 7, which found these four plainer than the rest. Each keeps its
body radius, every state and mark, its light and its colours; the masses are flat cut planes.

- **Talos:** a broad bronze giant, gleaming in his shell, a T visor in a crested helm. A nail closes the ichor vein at
  his heel; bare, the bronze dulls and the ichor runs out of the heel onto the ground.
- **The Storm Twins:** the Thunder a dark thunderhead under a pale level anvil, rain in its stride and a bolt striking
  down from one flank; the Lightning a flat bolt that reads the same from every facing and no longer flickers. The pair
  shares the Lightning's yellow.
- **The Minotaur:** an upright bull-man charging, horns swept forward so both read from the side; the stumble, the
  broken horns and the snort each read on their own.
- **The Warden:** dark amber wax wings no drone wears and an amber-banded abdomen, so she is found among her brood; her
  seal, cracks, broken shell, reborn and frenzy forms are the same body.
- ✅ **The Thunder's anvil** stays a pale level shelf, though from the board's camera a level top shows whole as a
  round cap: it parts the Thunder from its own light (2026-12-21).

### 9. The player's spells in hand

Shipped 2026-12-22, redrawn 2026-12-24. Every aim wears its spell's own colour inside a white exact edge, red and broken where
it fails, and the mouse pointer is its crosshair (`docs/UI.md` §4, "Aiming a spell"); each spell's tile is a mark of its own; every tower that casts a player's spell
counts it on its gauge. The locks and every X stand over the bodies; the reaches and the marks at a landing's heart lie on the
ground, so no enemy or health bar is lost under them.

- **An aim on a unit with nobody near** shows only the crosshair and the casting tower's arcs.
- **A Menhir pressed where no free ground is near** shows only the pointer's X: no stone stands anywhere to be marked.
- **The Charge gauge** holds the spell's pip after the other gauges, so a Mortar's row grows by one beside its shells.

### 10. The Rift's spells

Built 2026-12-22 by the player spells' polish (`plans/shipped/player-spells/looks.md`, phase 12), and fixed after its strict
review the same day.

- **Morale**, the Tether until 2026-12-23, is discs of light with rays that rise round a tower it lifts and come down on
  an enemy it breaks, over a ring at the foot that runs out with its time. Renamed and redrawn on the owner's ask; it
  lost its own effect on the enemy for Reveal, and gives a tower Haste, no longer the Sniper's Frenzy.
- **The Breach** shatters the floor over its whole true radius at once, whoever stands on it (redrawn 2026-12-22 on the
  requester's ask, after a hole in cracked ground and broken glass): shards drop from the middle out, the taken are swung
  down the middle, turning and shrinking, and the rift's crust grows back from the rim inward ahead of whoever walks up
  next, then sinks into the floor. Each comes back out of a hole at the start of its own lane; none where a lane starts
  off the board.
- ✅ **The shatter takes about five frames**, and the hole stays at the spell's reach (2026-12-22).
- Weak: a tower inside the circle stands over the open pit on nothing until the crust is back.
- Weak neighbours seen: an enemy
  Morale breaks wears the daze's stars, Priority's red glow and flag and Reveal's eye besides the discs, crowded at 1x;
  a round's end or the enemy's death puts its discs out at once.

## Out of scope

- **The look of enemies and towers** (2026-12-20): no faceted bodies, no new plinths, no gem lamps. Only a body's size,
  the Aerie's nest and the four bosses of section 8 change. A tower's look is `FEATURE-tower-visual-polish-flat.md`'s.
  `FEATURE-enemy-look-polish.md` reopened the enemies' look and shipped it.
- Any number of the game: damage, ranges, prices.
- Panels, the toolbar and the art of the level select.

## Constraints and open risks

- **Paint at 2x is near its limit:** a typical frame took 7.0 ms of 8 on 2026-12-20.
- **The game reads a body's radius** for the click that selects an enemy and for whether a boss has room to call its guards.
- A family is accepted on a board in play, never on a sheet alone.

## Art

In `docs/features/shipped/board-clarity-art/`; mocks for discussion, not the final look.

| File | What it shows |
|---|---|
| `crowd-v15-flat-main.png` | the same 30 spawns and 16 towers at `v1.5`, `look-flat` and `main` of 2026-12-08 |
| `floor-today-dark-black.png` | the floor of 2026-12-08, the floor at 0.19, the old black; no boss's phase |
| `bars-options.png` | bars: `look-flat`, 2026-12-08, A (chosen), B, at 1x and 2.16x on both floors |
| `crowd-belts-today-vs-c.png` | a single-file crowd's belts as symbols and as beads, and one belt per clump (turned down) |
