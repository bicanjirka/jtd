# `td.tower.aerie`

- A missile's kind comes from its place in the `BroodSpec` order, never from the shared random.
- A release that falls due fires on the tower's next tick, never from inside the hit.
- What rides the ice (`IceRider`) acts only around the freezes this tower's `FrozenLedger` holds, or as one ends,
  never on a freeze another tower made.
- How strong the ice is lives on the effect (`IceKind`, `Effect.isKeptOffBy`), never in a check in the tower.
