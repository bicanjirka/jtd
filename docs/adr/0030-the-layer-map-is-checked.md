# 0030. The layer map is checked: the world and path geometry have packages of their own

- Status: Accepted
- Date: 2026-11-28
- Supersedes: [0017](0017-package-cycle-accepted.md)

## Context
Record 0017 accepted one dependency cycle of nine packages, kept `GameWorld` in `td.util` and path
geometry in `td.wave`, and declined a full layer map because "it buys guards, not cheaper changes".

A month later the cycle was measured again, from the import statements:

- It held 21 packages, not nine. Every package added since (`tower.ability`, `tower.proc`,
  `tower.upgrade`, the seven tower packages, `wave.smoothing`) had joined it, and so had `stat` and
  `effect`, which the design guide calls values.
- The cause was one edge. `td.util` held `TickRate` and `ThreadConfined`, which every value package
  imports, beside `GameWorld`, which imports every roster. So `stat -> util -> everything`.
- The check had a hole of the same shape: `damage`, `stat` and `tower.ability` were allowed to import
  `td.util`, so any of them could have imported `GameWorld` and passed.
- `enemy` and `wave` imported each other only because `Vec2`, `Path` and `ArcLengthPath` lived
  beside the wave scripts.

The code is written by agents, about a thousand commits in two months. An agent follows a rule a
tool states at once and a rule in prose only when it has read the right file. A boundary nothing
checks therefore erodes at the speed the code grows, which is what the count shows.

## Decision
- `GameWorld`, `GameHost`, `LoadedLevel`, `PathRuntime`, `PlaytestHooks` and `PlaytestRules` live in
  `td.world`. `td.util` holds only `Threads`, `ThreadConfined`, `TickRate`, `RandomSource` and
  `GameStartupException`, and imports nothing of `td`.
- `Vec2`, `Point`, `Path`, `PathBuilder`, `PathCoverage`, `PathPose`, `PathColor`, `ArcLengthPath`,
  `FinishLine` and the smoothing strategies live in `td.path` (+ `smoothing`), which imports nothing
  of `td` but `util`. `PathDefinition` stays in `td.wave`: it is a path with its waves.
- `checkstyle-imports.xml` is the layer map of `docs/DESIGN.md` §2, for `src/main`. Leaves and value
  packages list what they may import and ban the rest of `td`. Packages inside the accepted cycle
  ban the edges that do not exist today: an enemy imports no tower, targeting imports no world, a
  tower's own package imports neither the world nor another tower's package, a level imports no
  tower. Only the outside layer (`td`, `td.ui`, `td.balance`) may import the UI, the balance tools
  or the engine.
- The actors-and-world cycle stays accepted, for the reason in 0004.
- Tests are outside the map: a test may build its subject from fixtures of any package.

## Consequences
- Five leaves (`util`, `term`, `damage`, `board`, `path`) and four value packages (`stat`, `economy`,
  `effect`, `tower.ability`) are acyclic and stay so. The cycle is the 17 actor packages, ten of
  them one tower family.
- An import the map rejects stops `mvn verify` with the file and the line. The fix is a design
  step (a value handed down, a query, a fact reported up), not an edit to the map; widening the
  map says why in the commit body.
- A rule that names one class (`td.tower.Tower` in `cell`, `td.tower.TurretAim` in `targeting`,
  `td.cell.CellHighlight` in `ui.render`, `td.tower.mortar.ShrapnelMechanic` in `sniper`) marks an
  edge that exists and must not widen. The last one is a debt with a `TODO.md` entry.
- A new package is banned from AWT, the UI, the balance tools and the engine without an edit, and
  gets its own block in the commit that adds it.
- Still open, in `TODO.md`: `td.ui` imports `td` (the frame and the dev controls), so the outside
  layer is one cycle of three packages.

## Rejected
- *Leaving the map as intent (0017).* The count above is what that produced.
- *ArchUnit or a hand-written dependency test.* Checkstyle's `ImportControl` already runs in
  `mvn verify`, names the offending line, and needs no new dependency.
- *Checking tests too.* A unit test's imports follow its fixtures, not the design; the three rules
  that covered tests before bought nothing a compile would not.
- *Breaking the actor cycle with context interfaces.* Rejected in 0004; nothing measured since
  changes that.
- *Moving `td.tower.targeting` out of `td.tower`.* The map now states what the move was for:
  targeting may import `enemy`, `effect`, `path` and `util`, and one turret class.
