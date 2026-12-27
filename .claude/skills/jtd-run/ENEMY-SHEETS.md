# EnemyRosterSheets and the beings' printed checks

Build first, and set `CP`: `SKILL.md`, "Build".

`java -Djava.awt.headless=true -cp "$CP" EnemyRosterSheets <outDir> <LOOK,LOOK,...|all> [gif] [floor=<level index>]`
(`EnemyLook` names). Painted through the game's own painter, at each look's real body radius on its level's floor
(`floor=` picks another; `line-up=<width>` writes only `line-up-1x.png` and `line-up-2x.png`, wrapped at that width): one `<look>.png` each with eight facings at 1x and 3x, the same at 2x as Grunt and as Champion (the turn sheet), the five ranks, every kept pose of its stride, a
cast winding up, a death and the cloaked ghost; `line-up.png`, every given look as Grunt and Champion at 1x and 2x side by
side; with `gif`, `walk.gif`, the first eight walking a ring.

`java -Djava.awt.headless=true -cp "$CP" td.ui.enemy.EnemyStrides` prints how each look that is no boss's moves, one line
a look, worst first, read from each look's own gait row and design (the roster sheets take theirs from it too):

- `stride`: the ground one stride covers, in body radii.

- `poses/s` at its lowest and highest rank: how often a second its picture changes as it walks at normal speed, its
  speed over its stride length (body radius times the stride's body radii) times the poses of a stride that differ.
  `(n of m poses differ)`: a design that draws two neighbouring poses alike shows one picture for both.
- `slip`: how far the foot bearing the body (the lowest; of feet as low, the one moving back fastest) moves back
  against the body over a stride, over the distance walked. 1.00 is planted; below 1 the foot slides forward with the
  body, above 1 it slides back. `shown` is the same at the poses the game shows. `n/a (flies)` hovers all stride long;
  `n/a (no feet)` has no ball or limb end near the ground that moves along the stride. The class's Javadoc holds the
  whole rule.

`java -cp "$CP" td.ui.enemy.PoseJumps [LOOK,LOOK,...] [zoom=2.16] [most=3]` prints how far the farthest part of each look,
bosses included, moves on the screen from one kept pose to the next, at 12 poses a stride and at 24, at its lowest and
highest rank, and whether its gait row has the count it needs: 24 where the move at 12 is over `most` pixels. Parts are
matched to the nearest of their kind, never by index, since a design may add them in another order in another pose. What
falls off a body is printed apart (`shed`), and so are `pops`: moves more poses do not shorten, such as a part that ends
where the stride wraps, whose cure is the design. Run it after every change of a stride, and read `<- differs`.

`java -cp "$CP" td.ui.enemy.TurnPrint [LOOK,LOOK,...] [zoom=2.16] [least=3] [lines=8] [gait=0]` prints what jumps in each
look as it turns: between neighbouring facings, the parts that overlap and swap order and the flat planes that change
tone, the largest first, in square pixels of the screen. It names the facings a turn sheet must show; it judges nothing.

`java -Djava.awt.headless=true -cp "$CP" td.ui.enemy.PictureCost [zoom=2.16] [rounds=4]` times what one kept picture of a
body costs: its first sight, by the picture, the megapixel and the mass, placed again, and the first sights of its
outline, a rim, a halo and a heat. Several rounds; read the last. It is timed, so only on a quiet machine.

`java -Djava.awt.headless=true -cp "$CP" td.PictureDemand [<loadout words of the harness>] [zoom=2.19] [perTick=3] [plays=1]`
counts, untimed, the pictures of bodies a played loadout asks for (none named: the judged board, about two minutes): kept
plain and coated in pictures and megapixels against their shelves, dropped ones, poses and outlines, and how many are
first seen in a second of the game. Run it when a look gets more poses, a larger body or a new coat: a shelf that drops
pictures repaints them.
