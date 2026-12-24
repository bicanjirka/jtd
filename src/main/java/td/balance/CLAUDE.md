# `td.balance`

- A stage reads what the stage before it stored in `target/balance/`; it never measures that again.
- A play is reproducible from its seed and its action log: randomness only from a seeded `RandomSource`,
  and no order that follows a hash or the clock.
- A tool drives the engine through its public API with a headless `GameHost` (`GameHost.noOp()` unless the
  play must answer one), never Swing. A tool that plays a level or a boss builds the engine with
  `GameEngine.housePlayed`, so with no player at it every tower casts its player's spell itself; the tower bench's lane
  (`BenchLane`) casts none. Nothing in the game imports `td.balance`; the import map holds that.
- Every stored sheet and page is written and read through `ReportPage`, so every sheet has one format.
