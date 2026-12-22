# `td.spell`

- A cast crosses from the EDT only as a `CastRequest` of board points (ADR 0053); the tick resolves the caster and the
  target, and `sight` runs that same resolution for the frame. Never hand an enemy or a tower to the book from the EDT.
- A cast lands only on a tick with enemies out, a wave's or ones no wave sent; one met at any other time is refused
  and dropped, and a refused one spends nothing.
- The book reaches a tower only through its `SpellCaster`, never a kind of tower or the world.
- The bar's slots stand in the order each source first had a spell, and are build state the save keeps; everything
  else of a spell is fight state.
