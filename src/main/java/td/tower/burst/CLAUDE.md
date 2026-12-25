# `td.tower.burst`

- A stone, an Arc jump and a Storm Cloud's bolt tag for the passive; what any other cast deals tags nothing.
- Damage earns currency only as the spark or soul carrying it lands (`BurstPassive.sendHome`): the stones' credited
  damage, what the passive dealt and, with Feedback, an Arc's crit. A Soulbrand soul also carries the dead enemy's share,
  never dealt, so it charges and is credited nowhere. With Full Bars a wave's end gives a whole bar. Each that lands
  shortens the player's spell's cooldown by the same, whatever it carries (`WispYield.WISP_SECONDS_OFF`).
- A cast goes through `CastActions`, never a tower method a mechanic calls itself.
- Every ability of a Burst, its own casts and the player's alike, is a spell and marks as one. A stone is never a spell.
- A spell's damage (an Arc's jump, a cast's bolt, a hex's poison) is a flat number of points its mechanic holds, never
  a share of the tower's damage.
- A hex is an effect of `EffectCategory.HEX`, and those kinds are exactly the ones `HexRoster`'s hexes put on: every
  hex rule asks one of the two, never a list of kinds. The Effigy is a spell of its own, on neither side.
- A spell that picks by a crowd counts only enemies a tower may see (`InRangeTargetQuery.visible`).
- A Burst has one Storm Cloud at a time: a cast while one stands is refused.
- A hex's enemy effect is its only timer: what it pays out and where it jumps is settled by its `HexKeeper` at the start
  of the caster's tick, never by the enemy. Each hex picks its targets in one pass per cast, never per tick.
- A spell already cast (an Arc on its way, a Storm Cloud, an Effigy) runs in the tower's `settle`, so it goes on while
  the tower is frozen.
- What an Effigy passes on is tallied on the enemy it reaches (`EffectKind.EFFIGY`'s tally), and every Effigy leaves
  that tally out of what it watches, so no Effigy passes it on again, whichever Hexer bound it.
