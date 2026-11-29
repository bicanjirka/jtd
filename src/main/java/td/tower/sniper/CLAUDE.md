# `td.tower.sniper`

- `AimFocus` is the only memory of Steady Aim's rhythm: a shot is fired under the stacks the shots before it built
  (what `AimFocus.lock` returns), never its own. Its cap and gain per shot are tower stats.
- A counted shot (every n-th) is a proc that grants a next-shot status; a new kind of round is also a term in
  `SniperRifle.ROUNDS`, which is how its bullet and the rifle show it.
- A mechanic reaches the tower only through `ShotActions`. A bullet whose target died in flight is lost, never
  re-aimed; a ricochet's hop is a shot of its own (`ShotChain`) that never flies back to an enemy its shot already
  struck.
