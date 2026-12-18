# `td.tower.burst`

- A stone and an Arc jump tag for the passive; what a cast deals tags nothing.
- The currency is earned only through `abilityBars.earn`, from the stones' credited damage and what the passive dealt,
  as the spark or soul that carries it lands. A cast goes through `CastActions`, never a tower method a mechanic calls itself.
- A spell is an ability whose currency is Sparks or Souls (`ArcSpec.isSpell`), never a list of names. A stone is never
  a spell.
- A spell's damage (an Arc's jump, a cast's bolt, a hex's poison) is a flat number of points its mechanic holds, never
  a share of the tower's damage.
- A hex's enemy effect is its only timer: what it pays out and where it jumps is settled by its `HexKeeper` at the start
  of the caster's tick, never by the enemy. Each hex picks its targets in one pass per cast, never per tick.
