# `td.zone`

- Zones combine only through the effects they leave on an enemy, never zone against zone.
- What a pulse does is numbers on the zone (`ZonePulse`: strength, slow, freeze, what a frozen enemy takes); which
  effects carry them is its kind's row (`ZoneKind.fuels`, `hitsDirectly`, `slows`, `marks`), never a number in
  `ZoneEffects`. The one exception is stacks a kind adds the same on every zone of it (fallout's Sicken, hardening
  ground's Spellproof): a constant there.
- A zone adds to `ZoneEffects.touch` only what depends on standing on it (its kind's held mark). Anything else that
  carries a zone's effect without a zone calls it, with a share of the pulse (`ZonePulse.shareOf`), or with a pulse of
  its own that stands for a ground's (a Scorcher's cold pulse), whose freeze counts as a ground's.
- Ground that burns only in places is one zone with a `HeatGrid`, which says how strongly each spot works; never many
  small zones side by side.
- The count toward a freeze is the enemy's (its tally toward `FREEZE`), never a zone's: pulses from every ground add
  up, and leaving one starts nothing over.
