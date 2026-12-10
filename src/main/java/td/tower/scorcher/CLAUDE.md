# `td.tower.scorcher`

- `ScorcherTower.pour` and the `FlameTouch` it calls are the one place that decides how much Flame a stream
  gives. The stream is no hit: it rolls nothing and reports no hit.
- What a stream leaves on an enemy lives in its pools and its share of Singe; the tower remembers nothing about whom a
  stream has touched.
- A tower's Flame and oil use for a stream are taken once, as it starts; its tank and refill are read every tick.
- Its cadence is its `OilTank`, never a `FireClock`: the attack rate works on the refill alone.
