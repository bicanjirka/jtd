# `td.stat`

- No stat scales another on the sheet: spirit acts where regeneration is restored and a shield is hit
  (`StatCurves.restoreFactor`).
- Stacking rules (caps, refresh) stay with the source; the stat sees only the result.
- A per-tick-varying contribution uses the `StatAccumulator` primitives, not a new `StatModifier`. A constant
  contribution is a constant `StatModifiers` bundle.
- A new stat that a hit reads goes into `td.enemy.HitResolution`, the only place the hit formula lives.
