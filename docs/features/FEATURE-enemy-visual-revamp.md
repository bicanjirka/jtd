# Feature Request: Enemy visual revamp

> **Status: being implemented (2026-11-30).** The painted beings were chosen; the roster lands in batches.
> Concept art: [`enemy-visual-revamp-art/`](enemy-visual-revamp-art/): the painted beings (`painted-*`, the chosen
> concept) and the built figures before them (`figures-*`).

## Summary

Enemies are raised to the standard the towers and the board reached: every enemy becomes a being that stands, walks
and dies as what it is, in a minimalist style like The Witness has. Rules, numbers and what a player already recognises
(an enemy's colour and rough shape) stay.

## Current state (what exists today)

- **A body is one outline.** `EnemyLooks.Form` extrudes one shape, may carry a shrunk copy of it as a cap and one
  detail in a second colour. `EnemySprites` keeps a picture per look, size, light and one of 64 facings.
- **Three art languages mix** across the 44 looks: tokens (Walker puck, Knight tile, Runner wedge, Mender cross),
  symbols (clock, hourglass, lightning bolt) and creatures (Salamander, Hornet, Minotaur). The 15 enemies that walk
  every level are mostly tokens.
- **Nothing on a body moves.** A walker's whole picture hops once a stride, a flyer sways, both as a function of its
  place (`EnemySprites.lift`). A cast shows as a bar under the body; a death is the outline growing as it fades
  (`EnemyFadeDraw`).
- **Rank is a size and a badge.** `BodyArchetype.radiusAt` grows some bodies with rank; `RankBadge` is 3.6 px on every
  enemy. The body itself is the same at every rank.
- **Sizes are small.** A plain body's radius is 6 to 8 px at the board's own scale, so a body is 12 to 16 px across;
  the view zooms from 0.5x to 2.5x.
- **The look's rules** are `docs/UI.md` section 8: one light from the top left, a top face in the exact identity
  colour, flat tones on what stands, enemies told apart by shape first, 3:1 against the floor, a chroma cap.
- **Sides are one shade.** Every side of a body or a tower part takes `Tones.shade`; only tops carry the identity
  colour and a lit rim.

## What this feature adds

1. **One language: every enemy is a being.** The enemies of every level are an invading host: soldiers and their
   beasts. Each level's own enemies are that place's natives. A being keeps its enemy's hue and rough shape.
2. **Small, soft, cute beings, painted.** A being is a few round masses with a face: a head larger than its body,
   two eyes, small feet. It is painted as gouache is: flat planes of light and shade and a few brush dabs, no outline
   and no mathematical shape. It stands taller than it is wide, as a tower does.
3. **Gait.** Feet, wings, fists and tails move through a stride chosen by the distance walked; a standing enemy holds
   still and the game's pause holds it.
4. **Rank in the body.** Additive layers on a ladder's being: a trim from Veteran, a crest or heavier armour from
   Elite, more for a Boss. The badge stays.
5. **Moments.** A pose while a cast winds up, and a death by material (stone comes apart, glass breaks, a ghost
   disperses, a swarm scatters).
6. **Family palettes.** A level's natives share an accent and a motif; the host has one that reads on all six floors.

Out of scope: any rule, number or balance change beyond what a larger body brings; effects drawn on an enemy, bars,
badges and dots; the HUD and panels beyond showing the new art where an enemy is shown today.

## Interconnections

- `docs/features/shipped/FEATURE-enemy-and-effect-visuals.md` shipped the effects drawn on an enemy, the bars and the
  looks table. Its ice, egg and flames are sized by a body's reach; a figure that stands taller changes what they wrap.
- `docs/features/shipped/FEATURE-board-look-revamp.md` set the board's light and look rules this must keep.
- `docs/features/shipped/FEATURE-tower-visual-polish.md` is the model for the process: art in the lab, a review, then
  the game.

## Constraints and open risks

- **A being has 12 to 16 px at 1x.** At that size it is a silhouette and two or three values; the concept sheet
  shows every pilot at 1x beside today's body.
- **A standing being is narrower than a lying token.** At the same body radius it looks smaller, so bodies grow: the
  concept drew the art 1.05 to 1.45 times today's radius. A larger body is also a larger thing to click and to hit.
- **A being is mostly side, not top.** With every side in one shade (today's lighting) a standing figure loses its
  identity colour: `figures-turning.png` shows both lightings.
- **Towers and enemies would be two looks.** Towers are flat-toned prisms with rimmed tops; painted beings are round
  and brushed. How far apart that reads is only seen on a real board.
- **`docs/UI.md` section 8 and ADR 0003 say what stands stays in flat tones.** The painted planes are flat, but a
  being's ground shadow and its lights (a lantern, a gem, glowing eyes) are soft.
- **A face is a dark patch with two bright eyes**, a few pixels at 1x. It must not eat the identity colour: the
  concept keeps the patch to about a third of the head.
- **A thin upright plate is edge-on at some facings** in this projection: the Knight's shield shows as a line from
  behind.
- **Kept pictures multiply.** A stride of several poses times 64 facings times sizes and lights, against
  `EnemySprites`' pixel budget and the paint gate (p99 at most 10 ms).
- **Swarms.** A dozen small beings overlapping must stay readable; taller figures cover those behind them more.
- **Standing rules:** vector art only, no image files (ADR 0003); `td.ui.render` stays AWT-free; what changes with
  every step is a function of the body's place, never of a clock (`td/ui/enemy/CLAUDE.md`); looks are measured by
  `LookChecks`, not tested (ADR 0025).
- **Lines this makes false when it lands:** `docs/UI.md` section 8 (fixed looks, rule 4), `td/ui/enemy/CLAUDE.md`,
  `docs/CONTENT.md` ("Looks like"), `docs/art/README.md` and the `theme.png` sheet.

## Decisions made

- **The host of beings**, all six points above (2026-11-30).
- **Minimalist like The Witness**: few clean masses, calm motion. A material is a colour and a way of dying, not a
  surface.
- **Cuter, less like mathematical shapes, and more painterly** (2026-11-30, after the built figures): the concept was
  redone from scratch as painted beings. An enemy's identity and lore stay: its hue, what it is and what it carries.
- **The painted beings, in the game** (2026-11-30): the user started the implementation on the painted concept.
- **Bodies may be bigger** (2026-11-30): "New enemy bodies can be bigger as the default. No need to keep current
  sizes." A body's radius grows to what its art fills, instead of art drawn past the body.
- **A being walks facing along its path.** A body that today holds one facing, swings or spins turns with its path;
  what spun or pulsed becomes a part of the being that does.
- **Defaults taken, the user may overturn them:** the host's soldiers share one face (a dark hood or visor with two
  glowing eyes) and beasts and natives have eyes of their own; the Walker's tan pack, the Golem's moss and the
  Warden's small wings stay.
- **The towers' perspective**: ground true to plan, a height rising 0.42 of itself up the screen, light from the top
  left.
- **Rotation as today**: a being's parts turn in plan and it is kept in 64 facings.
- **Vector only stays.** Flat-toned faces are what the style asks for, and vectors keep every level's light and every
  zoom.
- **Delivery order**: concept sheet with no game code, then the pipeline with no visible change, then the roster in
  batches (the host first, then one level's natives at a time) with a sheet reviewed per batch, then moments, docs and
  the art sheets.

## Open questions

1. **Towers beside painted enemies.** Towers are flat-toned prisms; painted beings are round and brushed. Decided
   once the roster is on a real board: leave the towers, or repaint them in the same hand as a feature of its own.

---

*After planning and implementation, update this document rather than deleting it: mark it implemented, prune resolved
open questions, and move it to `docs/features/shipped/`.*
