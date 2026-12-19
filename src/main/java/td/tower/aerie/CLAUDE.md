# `td.tower.aerie`

- A missile's kind comes from its place in the `BroodSpec` order, never from the shared random.
- A release that falls due fires on the tower's next tick, never from inside the hit.
- What rides the ice (`IceRider`) acts only around the freezes this tower's own `IceLedger` holds, or as one ends,
  never on a freeze another tower made.
- How the nest fills its places is data in `BroodSpec`, the same whichever owned node shaped it first; the look a
  stone gives is `AerieLook`, the later stone's. Never a check for one stone.
- How strong the ice is lives on the effect (`IceKind`, `Effect.isKeptOffBy`), never in a check in the tower.
- What a stone's spell sent out (eagles, a ring) moves on in `settle`, so it goes on while the tower is frozen; only a
  missile's freeze and the Alarm charge the bar, never a spell's own freeze.
