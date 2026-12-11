# 0046. A boss's draw answers its own height

- Status: Accepted
- Date: 2026-12-11
- Amends: 0029

## Context
0029 names every draw's height in `DrawHeight.of`, and lets only a shell's blast stand at two. Fourteen bosses brought
some sixty draws, each with a case there, a score of them at a height that follows what the draw is doing: what breaks
off flies over the board and then lies on it, a ring of stones stands half before its boss and half behind it. A draw
of the spell that hit a boss took its height from which boss it was.

## Decision
- A `BossDraw` answers its own `drawHeight`; `DrawHeight.of` has one case for all of them.
- It may answer by its own components: which piece it is, whether it stands before or behind its boss, whether it has
  landed. Each draw still sits whole at one height in one frame.
- Every other kind keeps 0029. One whose height depends on the body it is drawn on is told so by the builder, in a
  component of its own; `DrawHeight` never reads a look.

## Consequences
- A boss's art adds no line to a file every boss shares; the compiler still asks each new draw for its height.
- The heights of the bosses are no longer read in one place.

## Rejected
- *A record for each piece*: some thirty more records and a painter's case each, to say what one line by the piece says.
- *Two draws for what flies and then lies*: the builder would send the same thing as two kinds, told apart by the same
  share.
