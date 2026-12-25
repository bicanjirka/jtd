# `td.tower.mortar`

- The magazine is build state (ADR 0024): no wave clear resets it and the save keeps it shell by shell. It changes only
  on the game loop, at a firing, and through `keptTo` each tick and as a fight ends; never draw at purchase, on the EDT.
- Everything a shell kind does differently is a field of its `ShellKind` row, never a switch over kinds: a payload is
  that row and its ground's `ZoneKind` row. The tower never compares kinds but for a Heavy's pick, a Nuke's flash and
  the Flares it keeps. A pick a node makes between kinds is a value in the spec (`HeavyRider`), not a branch per
  mechanic.
- What a landing sets off past its hit is fight state of `MortarImpact`: an aftershock lands in `settle`, frozen or
  not, and deals damage only; a Flare's call is made on the tower's next `act`, never inside the landing, and the
  Normals it calls (`FiredShell.called`) are past the magazine's.
- What the pane says of a kind is a `ShellProfile` the tower works out from what it would fire now, and its chances
  come from `MagazineSpec.chances()`: never the kind's constants or the weights read in the UI.
- A shell's ground's pulse is flat points, never a share of the damage; a payload's blast is the Mortar's damage as
  magic, never a Normal's bonus.
- A coated Normal puts a share of a pulse of its payload's ground on what its blast reaches, through the ground's own
  `ZoneEffects.touch`: never a zone of its own, never a second hit.
- The reload art reads the reload under way (`getCoolDownFraction`, `reloadTicks`), never one period.
- An Air Strike's shells are fixed by the nodes owned, never drawn, and it never touches the magazine. Neither its shells nor
  the ones its Flare calls charge a strike: who sent a shell is its `FiredShell.Source`, never a flag beside it.
