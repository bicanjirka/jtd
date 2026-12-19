# `td.effect`

- A timer counts down one tick per tick; nothing about the enemy paces it. Only admission (`td.enemy.EffectAdmission`)
  changes how long an effect lasts, as it lands: it scales the authored time (the amount it holds in its place), never a curve.
- What an active effect takes of a restore before it lands is `RestoreGate`'s, a shield as it goes on and health as it
  comes back; `td.enemy` passes every restore through it once.
- Effects change a mob's stats only through `ActiveEffects.contributeTo`.
- A pool's fuel passes to a contribution's `FuelHeir` only through `FuelHeir.passOn`, which `td.enemy` calls once,
  as a killed mob's death is taken. What passes on was let in once: admission scales none of its fuel again.
- Before an effect deals through its sink, `ActiveEffects` tells its `PeriodicDamageListener` which kind deals; a new
  sink call does too, so a trace can name the effect behind every periodic hit.

## Adding a kind

1. An `EffectKind` row with its title and `EffectRule` (its mode as `EffectStacking` says; a kind that helps its
   carrier is `.helpsCarrier()`), and its case in `EffectSentences.of`, built from the rule and constants, never typed
   numbers.
2. A named `Effect` factory if towers or abilities apply it, on an existing `EffectDynamics` family; a new family joins
   `EffectDynamics.Shares` or `OneClock`, and the compiler asks it what its family decides. A `StackingDebuff` row if it
   is a count a proc adds to; an `EffectTemplate` if abilities author it.
3. Outside the package, the cases the compiler forces: `td.ui.enemy.EnemyFrameBuilder.markerLookFor` and `SignPlace.of`, and
   `td.dev.DevEffects.offer`; `td.ui.tower.HexRunes` for a hex. Its mark is a `td.ui.render.MarkerLook`, an
   existing one or a new constant with its row in `td.ui.paint.MarkerLooks`, which fails at load without one.
4. A `td.ui.paint.EffectPictograms` row (`PictogramCatalogueTest` fails without one).

A rule between kinds is a row in `EffectInteractions`, never a condition in `ActiveEffects`.
