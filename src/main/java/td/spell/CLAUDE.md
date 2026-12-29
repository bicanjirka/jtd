# `td.spell`

- A cast crosses from the EDT only as a `CastRequest` of board points (ADR 0053); the tick resolves the caster and the
  target, and `sight` runs that same resolution for the frame. Never hand an enemy or a tower to the book from the EDT.
- A cast lands only on a tick with enemies out, a wave's or ones no wave sent; one met at any other time is refused
  and dropped, and a refused one spends nothing.
- The book reaches a tower only through its `SpellCaster`, never a kind of tower or the world.
- The bar's slots stand in the order of their keys, all of them from the first spell on, so none ever moves. What a save
  keeps of the spells is the level's stock; everything else of a spell is fight state.
- A level's spell puts a shot in flight only through `ArrowFlights`, and moves or hurts an enemy only through what `td.enemy`
  offers for it (`FloorErrands`, `WallErrands`, `ArrowWounds`).
- What a level's spell holds stops acting as the round is won (`LevelSpellCaster.roundOver`); only what is still seen may outlast it.
- The level's spells belong to the act in play; every act's basic spell is cast from the one `CastStock`, every advanced
  one from the one `RoundCast`.
