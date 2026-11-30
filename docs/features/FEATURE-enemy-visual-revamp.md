# Feature Request: Enemy visual revamp

> **Status: direction accepted (2026-11-30), concept sheet awaiting review.** Nothing in the game has changed yet.
> Concept art: [`enemy-visual-revamp-art/`](enemy-visual-revamp-art/) (`pilots.png`, `turning.png`, `motion.png`,
> `walk.gif`).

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
2. **Standing figures built from a few solids.** Three to six clean masses per being, flat tones, no stripes, rivets,
   texture or line detail. A being stands taller than it is wide, as a tower does.
3. **Gait.** Feet, wings, fists and tails move through a stride chosen by the distance walked; a standing enemy holds
   still and the game's pause holds it.
4. **Rank in the body.** Additive layers on a ladder's being: a trim from Veteran, a crest or heavier armour from
   Elite, more for a Boss. The badge stays.
5. **Moments.** A pose while a cast winds up, and a death by material (stone comes apart, glass breaks, a ghost
   disperses, a swarm scatters).
6. **Family palettes.** A level's natives share an accent and a motif; the host has one that reads on all six floors.

Out of scope: any rule, number or balance change; body sizes and click reach; effects drawn on an enemy, bars, badges
and dots; the HUD and panels beyond showing the new art where an enemy is shown today.

## Interconnections

- `docs/features/shipped/FEATURE-enemy-and-effect-visuals.md` shipped the effects drawn on an enemy, the bars and the
  looks table. Its ice, egg and flames are sized by a body's reach; a figure that stands taller changes what they wrap.
- `docs/features/shipped/FEATURE-board-look-revamp.md` set the board's light and look rules this must keep.
- `docs/features/shipped/FEATURE-tower-visual-polish.md` is the model for the process: art in the lab, a review, then
  the game.

## Constraints and open risks

- **A being has 12 to 16 px at 1x.** At that size it is a silhouette and two or three values; the concept sheet
  shows every pilot at 1x beside today's body.
- **A standing figure is narrower than a lying token.** At the same body radius it looks smaller, so the concept
  draws the art 1.15 to 1.3 times the body radius. Hits, selection and spacing still read the body radius.
- **A figure is mostly side, not top.** With every side in one shade (today's lighting) a standing figure loses its
  identity colour: `turning.png` shows both lightings.
- **Towers and enemies would be lit by two rules** if enemies tone faces by the way they face and towers keep one
  shade for every side.
- **Vertical faces turned east or west are edge-on** in this projection: a thin upright plate (a shield, a banner)
  vanishes at some facings unless it leans.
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
- **Minimalist like The Witness**: few clean masses, flat tones, calm motion. A material is a colour and a way of
  dying, not a surface.
- **The towers' perspective**: ground true to plan, a height rising 0.42 of itself up the screen, light from the top
  left.
- **Rotation as today**: a being's parts turn in plan and it is kept in 64 facings.
- **Vector only stays.** Flat-toned faces are what the style asks for, and vectors keep every level's light and every
  zoom.
- **Delivery order**: concept sheet with no game code, then the pipeline with no visible change, then the roster in
  batches (the host first, then one level's natives at a time) with a sheet reviewed per batch, then moments, docs and
  the art sheets.

## Open questions

Each is shown on the concept sheets; the first option is the one the concept takes.

1. **Standing figures or lying tokens.** A: beings stand as pawns do (`pilots.png`). B: beings stay as flat as
   today's bodies and gain only a head, feet and motion.
2. **How a face takes the light.** A: each face toned by the way it faces, in flat bands (`turning.png`, lower rows).
   B: every side one shade, as towers and bodies are lit today (upper rows).
3. **Art larger than the body radius.** A: 1.15 to 1.3 times, so a figure holds a token's presence. B: art inside the
   radius, and figures look smaller than today's bodies.
4. **Towers under the same light rule.** A: decide after the first batch is seen on a real board. B: towers move to
   toned faces as part of this feature.

---

*After planning and implementation, update this document rather than deleting it: mark it implemented, prune resolved
open questions, and move it to `docs/features/shipped/`.*
