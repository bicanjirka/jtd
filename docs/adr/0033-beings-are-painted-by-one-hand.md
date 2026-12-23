# 0033. Beings are painted by one hand: `td.ui.being`, between `paint` and the looks

- Status: Accepted; amended by [0038](0038-kept-pictures-belong-to-their-painter.md) (one store per painter)
- Date: 2026-12-02

## Context
Enemies are painted beings: masses (balls, limbs, plates, wings, marks, lights) a design lays out in its own space, a
painter that fills them as gouache in the board's projection, and kept pictures of each pose so a crowd costs one
placed picture a body. All of it lived package-private in `td.ui.enemy`.

The tower and effects revamps paint towers, their heads, puffs, flames and shards with the same hand, so a tower and
an enemy side by side read as one world. `td.ui.tower` may import only three named enemy classes (record 0030), and
seeing how an enemy looks is not a tower's business. The kept pictures were static and shared one budget, so a wave
of new enemies would have evicted tower heads, and a crowd seen for the first time painted every picture it needed in
one frame.

## Decision
- A package `td.ui.being`, between `td.ui.paint` and the looks (`enemy`, `tower`). It hides one decision: how a set of
  masses is painted and kept. `Being`, `BeingPart`, `BeingPoint`, `BeingSketch`, `BeingPainter`, `Face` and
  `BodyExtent` are public there; `BeingOutlines` stays package-private. What a look draws (`BeingDesign`,
  `BeingPose`, the `*Beings` families) and how an enemy's pose maps to its art and gait (`BeingSprites`) stay in
  `td.ui.enemy`.
- `BeingPictures` is the kept pictures as an instance: each owner holds one with its own pixel budget. Pictures are
  keyed by everything their drawing reads (art, size, zoom, facing, coat, light), cropped to what was painted, and
  dropped one at a time, least recently shown first. Outlines are kept as polygons.
- A `Coat` says what a picture shows of its being, painted once into the picture, never clipped or stroked per frame:
  the being itself (`Skin`), the being changed (`Heat`), or one thing laid over or round its own picture (`Halo`,
  `Rimmed`, `Edged`, `Lit`, `Flat`).
- A paint the board's loop opens (`beginPaint`) may spend a short allowance on pictures not kept yet. Past it a miss
  is answered by the likest picture that is kept, a neighbouring pose or facing of it; a coat over a being waits a
  frame; a being nothing
  answers for is painted anyway. A still render opens no paint and so paints every picture.
- The layer map gains the package's block; `enemy` and `tower` may import it.

## Consequences
- Towers and effects get the beings' masses and painter through a public seam, with no edge from `tower` to `enemy`.
- Two budgets: a wave of new enemies cannot evict tower pictures.
- The first frame of a crowd shows a few bodies one facing or pose step off for a frame or two instead of a hitch.
- Lab code in package `td.ui.enemy` imports `td.ui.being` to keep compiling.
- Amended with the coats spike: every kept picture first seen in a paint draws from one allowance
  (`td.ui.paint.FirstSightAllowance`), stamps included. A picture expected to pass what is left (its area times what
  the last one took per pixel) waits; a stamp, which nothing can stand in for, is painted anyway but counted, so the
  pictures after it wait. A body in a coat that waits shows its plain picture, so it never vanishes; only what lies
  over a being waits a frame. Coated pictures are kept on a shelf of their own, so a crowd in coats never evicts
  bodies, and `Stamps` is bounded by pixels as well as by count: more memory at worst, no hitch from either.
- Amended with the enemies' picked look: there are two hands. A being names its own (`Being.Style`): gouache for
  towers, effects, the bosses and the few enemies kept painted, smooth for the round enemies of the pick. `BeingPainter` only picks
  the hand; `GouachePainter` and `SmoothPainter` do not know each other and share `FlatMasses`. Both paint into the
  same kept pictures under the same keys, so nothing above the painter tells them apart. The one decision the package
  hides is unchanged: how a set of masses is painted and kept.

## Rejected
- *Into `td.ui.paint`*: no new block, but some thirty files there would see the painter's internals, and the shared
  role tables and how a mass is painted change for different reasons.
- *Widening `tower` to all of `td.ui.enemy`*: a tower would see how an enemy looks.
- *Renaming `Being` to a neutral word*: nine family files and the lab change for a name.
- *Warming pictures on a background thread*: a second writer to the caches and a new thread rule, for what an
  allowance on the EDT does.
