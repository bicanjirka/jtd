# Feature Request: Enemy look polish

> **Status: implemented** (2026-12-23). Requested 2026-12-21, prepared with the owner and worked in one session by
> `docs/plans/shipped/visual-polish-session.md` and the `jtd-visual-polish-of-enemy` skill.

## Summary

The enemies are the last thing on the board still drawn in the painted style that came before the flat one. They are
liked: small, cute beings with faces that walk the way they look. This request brings them to the flat style and the bar
of the Mortar's blasts and the polished towers, keeps their feeling, makes them move smoothly at every zoom, lets a
higher rank look stronger, and lets a few affixes show on the body. A deeper redraw (more lore, more identity) is
allowed where the audit argues for it, but is not the aim.

## Current state (what exists today)

- About forty non-boss looks in eight families (`td.ui.enemy`, `HostSoldierBeings` to `BronzeBeings`), each a design
  that lays out `BeingSketch` masses; `BeingPainter` fills them as gouache: soft shaded balls (ADR 0033). The same
  painter draws the towers' works and the boss bodies.
- 22 boss looks; five are flat since 2026-12-21 (Talos, the Thunder, the Lightning, the Minotaur, the Warden). Some
  bosses are drawn inside a family's file: the Keeper in `SandsBeings`, the Colossus and the Molten Core in
  `ForgeBeings`, the Storm Twins in `StormBeings`.
- `FEATURE-board-clarity.md` cut the redraw of enemies on 2026-12-20 ("no faceted bodies") and changed only their size
  (0.85x); this request reopens it, on the owner's ask.
- A body is kept as pictures (`BeingSprites`, ADR 0038): one stride is six poses chosen by the distance walked, a turn
  32 facings, a cast three steps, a death four; each pose is a picture per facing and zoom step, in a pixel budget.
  `td/ui/enemy/CLAUDE.md` forbids painting a part live. The game is mostly played maximized, at about 2.16x, where the
  six poses read as steps.
- One stride length (`BeingSprites.STRIDE_RADII`) serves every look while each design sweeps its feet its own way, so
  feet slide on the ground: the Bronze Bull's feet sweep 0.72 radii a half stride against 1.2 walked.
- A rank changes little on the body: the Walker's Champion has two small shoulder pieces and gold trim more than its
  Grunt; the Golem's ranks are alike but for size. The rank badge (one chevron, two, a star, a crown, a horned skull)
  says the rank. At 1x a Grunt is about 10 to 14 pixels across.
- 43 affixes in five families (Stat 11, Kind 7, Proof 8, Aura 5, Trick 12) show as pips on the belt; Huge also changes
  the size. The body's draw record carries no affix.
- Fliers hover (`BeingSketch.hover`) at heights that differ by family, each with a ground shadow.
- Nothing measures foot-slip, pose changes a second or kept pixels, and the harness has no enemy crowd.
- `TODO.md`, "The enemies' bodies predate the flat style", was this request's entry.

## What this feature adds

- **The flat style on every enemy:** few masses in flat tones with a crisp edge, by `docs/UI.md`, section 8. Each keeps
  its identity colour, silhouette, size, face and lore.
- **The same feeling:** cute, small, with faces; a being faces the way it walks; it steps and may wiggle a little; no
  more detail than its size carries.
- **Steps that fit the ground:** a walker's feet move with the ground it covers, walk or run, never a moonwalk.
- **Smooth motion** at every zoom and speed: no visible step in a stride, a turn or a cast at 2x and normal speed.
- **Fliers read as flying:** a little above the ground, never high, with a shadow under them.
- **A rank looks stronger:** every enemy that has ranks looks more able and dangerous toward Champion, not only larger.
- **Some affixes show on the body:** a piece of armour, a helm, a patch of colour, so four Golems in a file where one
  is Armored and one Exalted look different. The pip stays.
- **Bosses:** a light review of their bodies and a short review of their fight effects, with only weak spots touched.

Out of scope: any number of the game; the radius the game reads; panels; a boss's mechanics.

## Interconnections

- `FEATURE-board-clarity.md`: the crowd's sizes, bars, belts, badges and signs shipped there and are built round; its
  "Out of scope" line on enemies is overruled by this request.
- `FEATURE-tower-visual-polish-flat.md`: the towers share the painter; nothing here changes how a tower looks.
- `FEATURE-player-spells.md`: merged before the session.

## Constraints and open risks

- **Paint at 2x is near its limit:** 7.0 ms of 8 in a typical frame (2026-12-20). A body is one placed picture a frame
  whatever its material or pose count; more poses, facings or affix variants cost kept pixels and first-sight time, a
  part painted live costs every frame for every enemy.
- **First sight:** a boss's body already costs 4 to 10 ms in the frame it first shows a heading (`TODO.md`).
- **The game reads a body's radius** (the click that selects an enemy, room for a boss's guards).
- **Symbols are the player's** (`docs/UI.md`, rule 11): the badge and the pips are the source of truth; what the body
  shows only agrees with them.
- **Saturation and readability** (rules 5 and 6) hold for every body under every level's light.
- **Hidden information:** an invisible enemy's ghost and a cloaked body show no more than today.

## Decisions made

Owner, 2026-12-21:

- Keep the current feeling (cute, faces, facing their way, steps, a little wiggle) and about the current size.
- Repaint before redraw; a deeper redraw only where the audit argues for it, within the direction the owner picked.
- Every enemy with ranks shows its rank on the body: three bands readable at 1x, all five steps at 2x; the badge exact.
- Affix looks: Iron, then Armored, then Exalted, at most one body look per enemy, the others
  stay pips, and only if the measured cost fits.
- Bosses: a light review of bodies, a short review and validation of their fight effects.
- Feasibility is measured first, by day: measuring tools, a speed study and a direction draft on the Walker, the Golem
  and the Drone, which the owner judges in motion before any family is redrawn.
- One session builds the foundation and every family on a branch `enemy-look`, which the owner merges. It finishes
  everything: what is still short of the bar after its review rounds ships with its weak spots in `TODO.md`, as the
  towers' did.
- A defect the owner leaves out of scope stays in `TODO.md` as it is.

Owner, 2026-12-22, after the speed study and the drafts:

- **Material: round and smooth in two or three clear tones**, stone too, as a smooth boulder with a lit top and a shaded
  underside; planes only for horns, metal, plates and glass. The enemy family may differ from the towers' faceted design by
  cuteness and round forms.
- **A rank is growth of the body:** each rank grows the creature's own dangerous part, one part a rank; gold only at
  Champion. What a body wears is an affix's.
- **Motion:** 12 stride poses with a stride fitted to each design, 24 where the stride is long on screen; 32 facings;
  the room for coated pictures raised to fit them.
- **The Minotaur's walk** gets the planted stride too; the rest of it stays as shipped.
- **The pick** is written as numbers in `enemy-look-polish/pick.md`, with the must-fix faults and
  what is no fault; the session does everything, the owner steering while awake.

Measured on 2026-12-21 (`td.PerformanceHarness`, the `enemies` crowd and the speed study's spikes): the flat material
costs nothing in a frame and its first sight is about 40 % cheaper; 12 or 24 poses and 64 facings cost nothing
measurable on a board a game has; 24 poses cost about 14 % of the slowest frames in a crowd of 235; the room for coated
pictures, not time, is what more poses use up. The Sandling's grains and the Raincloud's rain pop where the stride wraps,
at any pose count; the Sand Reaver's half as much.

## Families

| Family | Looks | Audit | Drawn | Reviewed | Merged |
|---|---|---|---|---|---|
| Soldiers (`HostSoldierBeings`) | Walker, Knight, Mender, Runner, Juggernaut, Courier, Skirmisher, Templar, Relay | 2026-12-22 (`enemy-look-polish/audit.md`) | 2026-12-22 | two blind rounds, each mended | 2026-12-23 |
| Beasts (`HostBeastBeings`) | Golem, Ghost, Mite, Salamander, Yeti, Magma | 2026-12-22 (`enemy-look-polish/audit.md`) | 2026-12-22 | two blind rounds, each mended | 2026-12-23 |
| Hive (`HiveBeings`) | Drone, Hive Guard, Brood Nurse, Larva, Cocoon, Hornet | 2026-12-22 (`enemy-look-polish/audit.md`) | 2026-12-22 | two blind rounds, each mended | 2026-12-23 |
| Sands (`SandsBeings`) | Sandling, Timekeeper, Glass Sentinel, Sand Reaver; the Keeper (a boss) | 2026-12-22 (`enemy-look-polish/audit.md`) | 2026-12-22 | two blind rounds, each mended | 2026-12-23 |
| Storm (`StormBeings`) | Raincloud, Raindrop, Gale; the flat Thunder and Lightning are not touched | 2026-12-22 (`enemy-look-polish/audit.md`) | 2026-12-22 | two blind rounds, each mended | 2026-12-23 |
| Rift (`RiftBeings`) | Eclipse, Mirage, Mirror Image, Herald | 2026-12-22 (`enemy-look-polish/audit.md`) | 2026-12-22 | two blind rounds, each mended | 2026-12-23 |
| Forge and Bronze (`ForgeBeings`, `BronzeBeings`) | Ember, Bronze Bull; the Colossus and the Molten Core (bosses) | 2026-12-22 (`enemy-look-polish/audit.md`) | 2026-12-22 | two blind rounds, each mended | 2026-12-23 |
| Bosses not yet flat | own `*Being` files and the family files above; triaged in `enemy-look-polish/bosses.md` (keep, touch, redraw): the Keeper, the Colossus and the Molten Core redrawn with their families, the Minotaur's walk planted, the others' fight effects touched boss by boss | 2026-12-22 (`enemy-look-polish/bosses.md`) | 2026-12-22 | two blind rounds, each mended | 2026-12-23 |

The Walker, the Golem and the Drone were the pilots.

## What shipped beside the request

- An affix pass: Exalted's jade in a pale edge of its own, the Iron crest ending at the nape, helms seated clear of
  the eyes.
- The weak spots left are entries in `TODO.md`, "The board's look".
- On the smallest bodies an affix is told by its pip alone.

## Open questions

None: the owner's pick answers the ranks, the affixes and their priority, the flier and the poses. The three pilots are
judged in the session, before any family starts.
