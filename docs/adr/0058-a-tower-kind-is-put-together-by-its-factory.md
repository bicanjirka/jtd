# 0058. A tower kind is put together by its factory

- Status: Accepted
- Date: 2026-12-24

## Context
Every kind of tower put itself together in a static `of` until four of them met the limit of known types. The Aerie
and the Obelisk then got a factory, the Burst and the Mortar a record of their parts, each for the count. Where a kind
was assembled depended on which had run out of room first (record 0057 names it among the distortions).

The older shape had costs of its own. The Burst's and the Scorcher's constructors built parts that asked the half-built
tower for its spec, so nothing outside could build them. Three constructors and three inner parts took `TowerParts`
whole, against the rule in prose. `TowerFactory` and the test fixtures each built an inner part of the Scorcher.

## Decision
- **Each kind has a `<Kind>Factory`** whose `of(parts, mechanics, ...)` builds every part the kind holds and
  every part two of them share, and hands them by name. A part builds what it alone holds, from what it is handed.
- **The kind's constructor only receives.** It builds nothing but its own state, from values.
- **What a kind's nodes make of it now is a part** the other parts read, never a lambda into the tower.
- **Only the factory names `TowerParts`** in a kind's package; Checkstyle (`kindParts`) holds it.

What a kind is made of is a decision apart from what it does in its turn, as `TowerAssembly` is apart from
`ComposedTower`. That is the reason, not the count: a small kind has a factory too.

## Consequences
- A kind costs one class more, and a new part the tower holds is named in the factory and in the constructor.
- A part that gains a collaborator changes itself and the factory; the tower's file only if its turn uses it.
- The count of types a tower knows asks about its turn, no longer about its wiring.

## Rejected
- *Every kind back in its own `of`*: the Aerie and the Obelisk would know 32 types of 30, and the seam a debt had to
  name would be this factory.
- *A record of parts per kind*: a holder that is unpacked at once, while the tower still names what the world gives.
- *Leaving three shapes*: the next kind copies whichever neighbour it reads.
