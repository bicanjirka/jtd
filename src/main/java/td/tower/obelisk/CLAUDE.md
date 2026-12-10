# `td.tower.obelisk`

- The field touches `Reach.everyone`; the shadow hits only what can be seen. Toll, which the free Tier I node builds, is held through
  `EffectTaker.holdStacks` every tick an enemy is inside, never counted by the tower, and adds no damage of its own:
  what it scales reads the enemy's stacks.
- A rule the field holds inside it (drag, Silence, Daze) is an effect refreshed every tick the enemy is inside, never a
  flag on the enemy. What a visit remembers lives in the tower, keyed by the enemy in a fixed-order map, and is dropped
  when the enemy leaves or the wave ends.
- A beam is pure geometry (bearings, never enemies), and the head is drawn from the angle that decides hits.
