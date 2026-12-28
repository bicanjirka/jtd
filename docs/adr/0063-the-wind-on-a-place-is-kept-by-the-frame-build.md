# 0063. The wind on a place is kept by the frame build

- Status: Accepted
- Date: 2026-12-28
- Amends: [0062](0062-what-stands-on-a-place-is-scenery-in-the-scene.md) (one look is stored)

## Context
What lives on a finished level's place is a function of the wall clock (`*Times`), scaled by how much of the place lives:
nothing of it is stored, so a load or a jump shows it right. A mill's sails are the first thing that must stop with the send of a
round and go on after it from where they stopped. A heading that is a function of the clock runs on under the wave, and one scaled
by how much lives turns back as that fades.

## Decision
- **The frame build adds the wind up.** `WindClock`, owned by `LaneFrameBuilder` on the game loop, sums the seconds of
  `animationSeconds`, each as strong as the place lives, while people live there. `PlaceDraw.blown` carries the sum, and what the
  wind turns takes its heading from that alone.
- **Only what must rest where it is reads it.** All other life stays a function of the clock.

## Consequences
- The sails slow down as the rest of the life thins and never jump, at any speed and in a pause.
- Where they stand after a load or a jump is arbitrary: it tells the player nothing.
- What the sails hide, a window or a tower's foot, must bear being hidden at every heading.

## Rejected
- *Slowing down onto a heading that looks like the one at rest*: up to a quarter of a turn to go takes seconds, and life is gone
  within one.
- *The lengths of all calms, from the wave clock*: the engine would keep a history for a look, on ticks, where idle life runs on the
  wall clock.
- *Summing in the painter*: it skips frames, and holds no state of the game.
