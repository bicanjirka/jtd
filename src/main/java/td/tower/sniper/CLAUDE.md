# `td.tower.sniper`

- `AimFocus` is the only memory of Steady Aim's rhythm: a shot is fired under the stacks the shots before it built
  (what `AimFocus.lock` returns), never its own. Its cap and gain per shot are tower stats.
- A counted shot (every n-th) is a proc that grants a next-shot status; a new kind of round is also a term in
  `SniperRifle.ROUNDS`, which is how its bullet and the rifle show it.
- A mechanic reaches the tower only through `ShotActions`. A bullet whose target died in flight is lost, never
  re-aimed; a ricochet's hop is a shot of its own (`ShotChain`) that never flies back to an enemy its shot already
  struck.
- A spell's shot is the rifle's shot as its cast changes it (`SniperRifle.cast`), fired as the spell's term: it counts
  toward Steady Aim and the counted shots, earns no bar and never hops. Every other leg that lands earns the bars, and
  every leg, a spell's too, shortens the cooldown, in `SniperFlights`.
- Two Snipers keep off one cast by the claim on the enemy's cast (`claimCast`), found through the world's `CastWatch`:
  a tower keeps no list of casts. The shot holds the claim until it arrives, then lets go, so a cast it did not break
  is free for another.
