# `td.tower.seeker`

Constraints for `SeekerTower` and its mechanics in this package. The
rules shared by every tower are in `td/tower/CLAUDE.md`.

- The nest loads from the `FireClock` whether or not an enemy is in reach, so it is full at every wave start; what it
  holds is a list of `MissileKind`s fixed as each missile is made (`BroodSpec.kindOf`), so a missile is drawn in its
  colour in the nest and in flight. Every missile the tower makes (a load, a hatch, a Volley's) takes the next place in
  one order, which starts over each wave; it never rolls the shared random.
- A Release's missiles are as many as the nest holds. A Volley's go one at each enemy in reach, soonest out first, and
  round the same enemies again while missiles are left. A Hatching's sit on top of the nest's own (`SeekerNest`): they
  leave first and take none of its room, so the nest keeps loading.
- Stored missiles launch a gap apart, one target pick per missile, from the tower's centre along the ring's tangent.
  The ring turns only while an enemy is in reach and starts each fight at rest.
- A missile in flight asks the tower through its `MissileGuide`: it keeps its pick unless that enemy was frozen since,
  turns to the soonest-out unfrozen enemy within its hunt radius (`TowerStat.HUNT_RADIUS`), stays on its pick when there is none, and flies home to reload
  only when no enemy is left. It lands with the stats its shot began with.
- Rime's Unravel comes with a freeze that took hold, never with every hit: its condition reads the freeze the hit has
  just put on, so the hit freezes before it is reported. A dodge, a hit a shield took whole, a kill of an unfrozen enemy
  and a hit on an enemy no freeze holds add none.
- A hit freezes unless a shield took all of it. A stronger ice landing on a held freeze turns it to its own
  (`IceKind.strongerOf`, in `ActiveEffects`) and it ends when it would have; the ledger then holds it as the new
  kind's (`FrozenLedger.retake`), which is no new freeze. Each new freeze is counted for the release and for Feeding; a release
  that falls due fires on the tower's next tick, never from inside the hit.
- The `FrozenLedger` (in `SeekerIce`) only watches the enemies the tower froze, for the tick their freeze ends, death included: what
  rides the ice (`IceRider`) acts around the freezes the ledger holds or as one ends, never on a freeze another tower
  made.
- How strong the ice is lives on the effect (`IceKind`), so a Ruby freeze holds an enemy immune to freezing through
  `Effect.isKeptOffBy`, not through a check in the tower.
- How a missile flies (its speed, size and hunt radius) is on each kind's popup in the nest's Buffs row
  (`TowerBuffState.stats`), so `SeekerSheet.unlistedRows` leaves those stats off the tower's sheet.
- A Shatter deals the `SHATTER_DAMAGE` stat of the freeze's stats, flat: what the missile dealt never reaches it, so a
  damage node or a second missile doesn't lift it. It hits as the kind that froze (Shadow past a Shield for a Shade).
