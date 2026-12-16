# 0042. The board's dark sweeps in on the wall clock, kept by the frame build

- Status: Accepted
- Date: 2026-12-10
- Amends: [0027](0027-the-presentation-times-its-moments.md)

## Context
A boss's phase puts the whole board in a mood (`BoardMood`): how dark its ground is, and whether the ground's motif
opens. The ground is one kept picture. Under ADR 0027 the fade between two moods would be a tick stamp its owner keeps,
but nobody owns it: it starts when a boss enters, reaches a phase, dies or leaves, when a second, darker boss comes or
goes, and it goes on from wherever the last fade had got to. Ticks also stop when the game is lost, which is when the
light has to come back.

## Decision
- **The mood is game state, and the only source of dark.** Each `EnemyDefinition` has its `Phases`, each phase its
  `BoardMood`; `MobPhase` follows how one mob's fight stands (its health, its ticks, what it called, where it is) and
  never goes back. The frame build folds the moods of the live
  mobs to the darkest, of two as dark the one that opens the ground; a fallen boss, while it lies listed, adds the mood
  its fight leaves (`Fight.left`, the level's own unless set). A fight may hold the mood its boss fell in for some ticks
  first (`Fight.moodHeld`), which its fall reads too, so the light comes with a moment of the fall; once the ticks have
  stopped it lifts after as long on the wall clock.
- **The change is kept by the frame build.** `BoardDarkClock`, owned by `BoardRenderer` on the game loop, sweeps a new
  mood out over the old one from where the boss stands, on `animationSeconds`. A sweep begun runs to its end before the
  next begins; a phase that comes quietly (the Landslide's later splits) has no sweep and is dark at once. It remembers the ground it is over
  and the last tick: another level's starts in its mood at once, and so does a game begun again.
- **The dark is laid into the ground's kept picture**, whose key the mood joins, so a board at rest in any darkness costs
  what a lit one does. A sweep lays the new mood's picture once and shows it inside a widening circle: only the circle's
  soft edge is blended. The picture is laid over some paints, the old one shown until it is whole; the circle then starts from
  nothing and runs out in the time the sweep has left. What lies on the ground as long as its tower stands, its shadow and its field, is laid over the dark
  in both pictures, since blending the fields of a full board costs a frame as much as the dark would. `SceneLight` stays the level's: it keys every kept picture of a tower and an enemy.

## Consequences
- A change of mood lays the ground once, and holds a picture of each of the last few moods from then on, so one that comes
  back costs nothing. A mood new to the ground shows a few paints late, one without a sweep too. How a mood tears the ground is worked
  out the first time it comes, and kept while the ground keeps its layout.
- The game at any speed sweeps alike, and a paused one finishes its sweep.

## Rejected
- *A fade in steps, each laid anew*: built first; it stuttered, and its steps showed.
- *A tick stamp of the last change*: no owner, no start value, and frozen by the loss it has to answer.
- *Easing on the EDT*: the painter would keep state, and skip frames of it.
- *A translucent dark over the painted ground*: a blended full-board picture costs about 7 ms a frame at 2x, half the
  paint budget, for as long as the fight lasts.
