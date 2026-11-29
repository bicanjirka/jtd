# `td.zone`

- Zones combine only through the effects they leave on an enemy, never zone against zone.
- What a pulse does is numbers on the zone (`ZonePulse`: strength, slow, freeze); which effects carry them is its
  kind's (`ZoneKind.fuels`, `hitsDirectly`, `slows`), never a number in `ZoneEffects`.
- A zone adds to `ZoneEffects.touch` only what depends on how long an enemy stays (a freeze). Anything else that
  carries a zone's effect without a zone calls it, with a share of the pulse (`ZonePulse.shareOf`).
