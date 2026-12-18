# `td.tower.scorcher`

- `ScorcherTower.pour` and the `FlameTouch` it calls are the one place that decides how much Flame a stream
  gives. The stream is no hit: it rolls nothing and reports no hit. A cold fuel's pulse deals its damage at once, but
  as a frost ground's pulse through `ZoneEffects.touch`: periodic damage, so no hit either.
- What a stream puts on an enemy is its `ScorcherFuel` and its captive's `CaptiveFollowUp`, rows of data, never a flag
  per fuel or per node.
- What a stream leaves on an enemy lives in its pools, its share of Singe and its tally toward a Freeze; the tower
  remembers nothing about whom a stream has touched. A cold stream keeps only what it poured since its last pulse.
  A breath that holds its prey keeps only the enemy it streams at and how long it has stretched after it.
- A tower's Flame and flow for a stream are taken once, as it starts; its tank and refill are read every tick.
- Its cadence is its `Tank`, never a `FireClock`: the attack rate works on the refill alone.
