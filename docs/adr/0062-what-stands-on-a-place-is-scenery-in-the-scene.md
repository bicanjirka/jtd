# 0062. What stands on a place is scenery in the scene

- Status: Accepted
- Date: 2026-12-28
- Amends: 0029

## Context
A finished level's place lay in the ground's kept picture and stirred over it between waves: all of it flat, under
every tower and enemy, clipped to the board. A place with a city, a bridge, houses and peaks needs things that stand: a
tower north of a house is behind it and one south of it before it, and what stands in the top row rises into the strip
over the board's top edge, where no ground reaches.

Record 0029 orders the scene by height and then by foot. A foot tells before from behind and nothing else. A bridge
carries one road and stands over another on the same cells, and a gate or a mouth swallows a file whose feet never leave
the piece's own rows: who is under and who is on cannot be read from where a body stands.

An enemy's course is its own (0044): it walks beside its lane's middle, flies a cut of it, is carried back along it, and
keeps its lane through a wall's fall, a turn of the lanes and a change of act. So "how far along the level's lane" is not
a figure the frame has for every body.

## Decision
- **What stands on a place is a draw of the scene.** A `SceneryDraw` is one `SceneryPiece` of the place, at
  `DrawHeight.STANDING`, sorted by its row with the towers and enemies. A piece is a landmark of the level's ground as
  the scene holds it: its cells, the row it sorts at (its foot, as a tower on its nearest row of cells; a piece others
  walk on, its far edge; one they come out of, the row its mouth begins in, so that a boss just out of it stands before all of it) and the ground of a road it covers, if any. What lies stays relief in the ground's picture.
- **A piece that covers a road is two draws:** its back, the dark inside of an arch or a mouth, half a pixel of row
  behind its front, the piece itself. Whoever is under the piece is painted between the two.
- **Who is under comes from the road walked, and where from the body.** `Underpasses` holds, for each road as authored,
  the covered grounds it runs over the cover's way (`Cover.Way`: every road for a mouth; only the road that runs down the
  screen, or only the one across, for a bridge). An enemy on such a road is under the piece while it stands on that
  ground. A road is told by its authored path, the object an enemy's own lane keeps (`MobAppearance.lane`).
- **A boss is never under,** nor is a body in the air, flying a cut of its lane or carried: on covered ground it sorts
  just before the piece's front. Bars, badges and pips are `SIGNAL` and stay over all that stands.
- **The stage owns what stands.** `PlaceStages` holds one `Scenery` for each count of rounds past: the piece draws and
  the underpasses, built with the lane sketch and handed to every frame of that stage as they are. Which pieces stand is
  an AWT-free function of the `PlaceStage`; how each looks in that stage is its `Place`'s (`SceneryPlace.paintStanding`), which
  the painter asks once per piece, with the frame's `PlaceDraw` and how far the ground of the stage has spread
  (`PlacePainter.Seen`). One thing a stage cannot tell is that the boss of the last round has left the piece it waited in,
  since the stage stays the same from before that round until it is over: the frame says how far it is out
  (`PlaceDraw.left`, from the boss's own walk), in that stage and with that round out only, and the piece is emptied by it.
  Nothing of this is stored, and no other piece may change within a stage but by how it moves between waves (0063).
- **Skyline is a piece beyond the edge.** A landmark with no cell on the board sorts before everything
  (`SceneryPiece.SKYLINE`) and covers nothing. The scene is not clipped to the board once it leaves the ground, so a
  piece of the top rows is simply as tall as it is drawn.
- **A level without scenery pays nothing:** its stages hold the one empty `Scenery`, whose `Underpasses` hold no
  road and so answer each body with its own row, and the strip stays bare.

## Consequences
- The paint order has a third key for some bodies: an enemy's row may be given by what stands over its road. That row
  is a `BodyRow`, and whatever is laid on a body, wraps it or strikes it is placed through it, by the enemy's builders and the
  towers' alike: under a piece it is sunk between the back and the front with the body, whatever its height in the open.
  `EnemyFrameBuilder.rowOf` is the only way to such a row, so a new effect on a body cannot miss what it is under.
- A road that runs both under a piece and over it on the same ground cannot be told apart there; a level needs another
  cover for it.
- What flies free of a body (shells, bolts, birds, a blast) keeps its height and is painted over what stands, also over the
  piece the enemy it is meant for is under.
- An enemy's ground marks (a ring, a boss's cracks) lie under what stands, as all ground does.
- The sort handles as many more draws as pieces stand, on that level only.

## Rejected
- *Stretches of a lane by distance walked, cut once a level*: right only for a body on the middle of the level's lane as
  it runs now. A formation offset, a flight, a carry, a lane a wall changed behind the walker, a turned lane and a body
  of the act before all leave it wrong, each silently.
- *Position and heading each frame, no road*: wrong where two roads cross under a bridge, and for a body that stands or
  is turned.
- *One kept picture of all scenery over the path marks*: before or behind everything at once.
- *Scenery as towers or enemies of a special kind*: the engine would hold looks, and the layer map would widen.
- *A painter of the strip in `Headroom`*: a second place that knows a level's look, and nothing in it could be before
  or behind a body that comes over the edge.
- *The piece's state kept in the piece*: a stage's draws could not be shared between frames, and a load or a jump would
  have to rebuild a history.
