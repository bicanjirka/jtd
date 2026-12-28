# 0044. A lane changes in play by handing out courses

- Status: Accepted; amended by [0048](0048-a-lane-turned-over-is-a-fights-and-never-saved.md), [0061](0061-a-level-is-played-in-acts-and-its-lanes-follow-the-round.md)
- Date: 2026-12-11
- Amends: 0006

## Context
A boss brings down a wall of the maze, and from then on the lane skips a loop. Until now a lane was fixed as its level
was built: each enemy measured its course off it once, the cells it marks were marked once, and only a rebuild of the
level on the EDT, with the loop stopped (0022), ever wrote it. A wave's enemies are all built as it starts, so one
still to enter walks a course it was handed before the wall fell.

## Decision
- **An enemy's course is its own; the level's lane is what the next arrival takes.** A change of a lane publishes the
  new lane and hands a new course to each enemy it concerns. Nobody jumps.
- **A `Lane` (`td.path`) is the path authored, the walls that may come down along it, and the path as it runs now.** An
  enemy keeps the lane it walks, so a second wall asks each enemy's own lane, whichever loop it is still on.
- **The game loop republishes the lane** (`GameWorld.changeLane`), as one immutable `LoadedLevel` behind the same
  `volatile`. The EDT writes it only while the loop is stopped, so there is one writer at any time.
- **No cell changes.** Cells are marked unbuildable, as the level is built, for every shape a lane can take.

## Consequences
- An enemy ranks by what it has left to walk, on the length of the level's lane now, so those of one lane compare
  whichever way along it they took.
- What measures a lane once and keeps it must mean the lane as authored (`TowerSite`), or a loaded game differs from
  the one saved.
- A course of several pieces keeps the lane as it was when the enemy was built.

## Rejected
- *The enemies read the level's lane each tick*: one on a skipped loop would be put through the wall, and a tower's
  experience would forget the loop it walked.
- *Mapping every enemy's distance onto the new lane*: exact only before the wall, where it changes nothing.
- *The shortcut as a lane of its own*: waves, pace and colour are per lane, and arrivals would need a switch.
- *Rebuilding the level* (0022): it stops the game in mid-fight and tears the round down.
