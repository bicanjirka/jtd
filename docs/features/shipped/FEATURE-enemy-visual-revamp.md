# Feature Request: Enemy visual revamp

Status: **implemented** (2026-12-01: `a48f7577`..`0386982d`; the pipeline and six pilots first, then one commit per
family, then the old outline art and the movement behaviours removed). What it shipped:
[`enemy-visual-revamp-art/`](enemy-visual-revamp-art/) (`shipped-roster.png`, `shipped-walk.gif`), with the two
concepts it grew from. The living sheet is `docs/art/theme.png`.

## Summary

Enemies are raised to the standard the towers and the board reached: every enemy is a being that stands, walks and
dies as what it is, small, soft and painted, in a minimalist style like The Witness has. Rules and numbers stay; what
a player recognised (an enemy's colour and its one strong feature) stays.

## What existed before

- A body was one outline: `EnemyLooks.Form` extruded one shape with a cap and one detail in a second colour.
- Three art languages mixed across the 44 looks: tokens (a puck, a tile, a wedge, a cross), symbols (a clock, an
  hourglass, a bolt) and creatures.
- Nothing on a body moved; a whole picture hopped, spun, swung or pulsed. A death was the outline growing as it faded.
- Rank was a size and a badge.

## What this feature added

1. **One language: every enemy is a being.** The enemies of every level are an invading host: soldiers, who share one
   face (two warm eyes glowing in the dark of a hood or a visor), and the beasts that walk beside them. Each level's
   own enemies are that place's natives: the hive, the sands, the storm, the forge, the bronze, the rift.
2. **Small, soft, cute beings, painted.** A being is a few round masses with a face, painted as gouache: flat planes
   of light and shade and a few brush dabs. An enemy that was a symbol is now a creature that is or carries that
   thing: the Timekeeper is a little clockwork figure with a dial for a head, the Keeper of Hours a walking hourglass.
3. **Gait.** Feet, wings, fists, tails and wisps move through a stride chosen by the distance walked; a standing
   enemy holds still and the game's pause holds it. A being walks facing along its path.
4. **Rank in the body.** A trim from Veteran, a crest or heavier armour from Elite, gold for a Boss. The badge stays.
5. **Moments.** A pose while a cast winds up (the Mender's lantern flares, the Eclipse's moon goes dark, the Keeper's
   sand runs back up), and a death by material (stone falls apart, glass breaks, a ghost disperses, a flame goes out,
   a soft body sinks).
6. **Family palettes.** A level's natives share an accent and a motif.
7. **Bigger bodies.** A body's radius grew to what its being fills (about 1.3 to 1.45 times for a standing figure).

## How it is built

- A being is drawn by its family's file in `td.ui.enemy` (`HostSoldierBeings`, `HostBeastBeings`, `HiveBeings`,
  `SandsBeings`, `StormBeings`, `ForgeBeings`, `BronzeBeings`, `RiftBeings`) with `BeingSketch`: balls, limbs, plates,
  wings, see-through parts, crescents, flat marks and halos. A design is a pure function of its `BeingPose` (rank,
  stride, cast wind-up, death). The rules an author keeps are in `src/main/java/td/ui/enemy/CLAUDE.md`.
- `BeingPainter` paints a being; `BeingSprites` keeps its pictures (32 facings, six stride poses, three cast steps,
  four death steps) and drops the least lately shown first.
- `EnemyRosterSheets` in `.claude/skills/run-jtd` renders any look's sheet through the game's own painter.

## What changed outside the art

- **Click reach.** Selecting an enemy is the one rule that reads a body's radius, and the radius grew. Hits,
  targeting, ranges and auras do not read it.
- **Movement behaviours are gone.** `MovementBehavior` and its records only turned, swung or pulsed the old outline;
  what they did is now a part moving within a being's stride.
- **Paint.** Main loadout paint p99 is about 8.3 to 8.5 ms against 10 ms. The ground-zone loadout was over budget
  before this feature and still is; its cost is tower and zone painting (`TODO.md`).

## Decisions made

- **The host of beings**, all six points (2026-11-30).
- **Minimalist like The Witness**: few clean masses, calm motion. A material is a colour and a way of dying, not a
  surface.
- **Cuter, less like mathematical shapes, more painterly** (2026-11-30): the first concept, figures built from
  flat-toned solids (`figures-*`), was replaced by the painted beings (`painted-*`).
- **Bodies may be bigger** (2026-11-30): a body's radius is what its art fills.
- **The towers' perspective**: ground true to plan, a height rising 0.42 of itself up the screen, light from the top
  left.
- **Vector only stays** (ADR 0003): no image files; a being is shapes painted in code and kept as pictures.
- **Taken without being asked, open to change:** the host's soldiers share one face; the Walker's tan pack, the
  Golem's moss and the Warden's small wings, which no description mentioned, stay.

## Still open

- **Towers beside painted enemies.** Towers are flat-toned prisms with rimmed tops; beings are round and brushed.
  Whether the towers are repainted in the same hand is a feature of its own (`TODO.md`, "Feature ideas").
