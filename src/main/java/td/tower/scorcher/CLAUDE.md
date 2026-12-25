# `td.tower.scorcher`

- `ScorcherTower.pour` and the `FlameTouch` it calls are the one place that decides how much Flame a stream
  gives. The stream is no hit: it rolls nothing and reports no hit. A cold fuel's pulse deals its damage at once, but
  as a frost ground's pulse through `ZoneEffects.touch`: periodic damage, so no hit either.
- What a stream puts on an enemy is its `ScorcherFuel` and its captive's `CaptiveFollowUp`, rows of data, never a flag
  per fuel or per node.
- What a stream leaves on an enemy lives in its pools, its share of Singe and its tally toward a Freeze; the tower
  remembers nothing about whom a stream has touched. A cold stream keeps only what it poured since its last pulse.
  A breath that holds its prey keeps only the enemy it streams at and how long it has stretched after it.
  A pool that passes on carries its heir in its own contribution (`FuelHeir`); the tower keeps no list of carriers.
- What outlasts a stream (its own burning ground, the ice it made, the captives broken loose) is fight state, kept by
  the class that owns it and replaced whole at `endFight`, but for what the board still shows ending (the ice's bursts, the
  captives whose time is over); it runs in `settle`, so a frozen tower's goes on.
- A captive does nothing before `LeavingCaptive` lets it arrive; what it does is begun only then.
- A loose captive pours through the same `FlameTouch` with the spec and stats it broke loose with; only the tower's own
  streaming ticks are the seconds of flame that shorten the cooldown.
- A tower's Flame and flow for a stream are taken once, as it starts; its tank and refill are read every tick.
- Its cadence is its `Tank`, never a `FireClock`: the attack rate works on the refill alone.
