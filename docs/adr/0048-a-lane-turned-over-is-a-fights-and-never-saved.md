# 0048. A lane turned over belongs to a fight and is never saved

- Status: Accepted; amended by 0050
- Date: 2026-12-12
- Amends: [0044](0044-a-lane-changes-by-handing-out-courses.md)

## Context
0044 lets a lane change in play for a wall that comes down: one lane, for good, and saved, since a breach outlives
the round. A boss may now turn every lane over, to run from its exit to its entrance, for as long as its fight lasts.
That is a change of every lane at once, and it ends.

## Decision
- **Every lane turns in one publish** (`GameWorld.changeEveryLane`, beside `changeLane`), so no frame and no arrival
  sees some lanes turned and some not. Each enemy but a boss is handed a course of its own, as 0044 hands out courses;
  one still to enter is handed the lane as it now runs.
- **The lanes run forward again three ways:** as the boss that turned them falls, as the next wave is sent, and as a
  game is loaded. A turn that ended other than by its boss's fall, a round cleared by hand, never outlives its round.
- **No save holds a lane turned over.** A game is saved only between rounds, and a turn never outlives its round;
  restoring puts every lane forward before it brings walls down.
- Republishing a level whose lanes do not change keeps the snapshot as it is.

## Consequences
- What reads a lane's direction reads it from the lane (`Lane.runsBackwards`), never from a fight.
- A save format needs nothing for a turned lane, and gains nothing if a boss turns them again.

## Rejected
- *Saving the turned lanes*: the simpler-looking completeness. A save is taken between rounds, where no fight runs, so
  the field would only ever hold "forward", and a restored turn without its boss would never end.
- *A lane per direction*: waves, pace and colour are per lane, and arrivals would need a switch.
- *Turning the lanes one at a time with `changeLane`*: a frame between two writes would show half the board turned.
