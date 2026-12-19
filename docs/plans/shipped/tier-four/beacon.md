# Tier IV: Beacon

Read `../tier-four.md` § Rules for every builder first. Values: `values.md` § Beacon.
`BE` = `src/main/java/td/tower/beacon`.

**Card.** Lighthouse: fights nothing, shows everything. Answers hidden enemies and jams, teaches young towers.
**Weakness kept: no damage; idle when nothing hides or jams.** Called for by Ghosts, Eclipses, jamming Rainclouds.

## Tree

| Tier | Node | Id | Shape | Price | Link, cluster |
|---|---|---|---|---|---|
| 0 | Lantern | `tier.0` | free | - | built in T3 |
| 0 | Afterglow | `beacon.afterglow` | round | 5 | |
| I | Kinship | `tier.1` | free | - | leaves the Lessons cluster |
| I | Searchlight / Last Light / Ringleader | as today | square | 5 | cluster Spotlight |
| I | Mentor / Breakthrough | as today | square | 5 | cluster Lessons |
| II | Steady Light | `tier.2` | free | - | was Tier I |
| II | Daylight / Glare | as today | square | 10 | cluster Edge of light |
| III | Head Start | `tier.3` | free | - | as today |
| III | Sanctuary | `beacon.sanctuary` | square | 15 | |
| IV | Longer Afterglow | `tier.4` | free | - | |
| IV | Prism | `beacon.prism` | square | 20 | was Tier III |
| IV | Watchman | `beacon.watchman` | square | 15 | |

Gone: the paid Kinship; Self Light as a node. Whole: 105 (100 today).

## BE1: the whole Beacon (Phase 2)

| Part | Rule |
|---|---|
| Self Light | no node: the Beacon always stands in its own light. `LightSpec.litsSelf` and the Tier II mechanic go |
| Kinship | the free node of Tier I. The `Lesson` enum loses it: a Beacon has Kinship and may also have one bought lesson |
| Steady Light | moves from Tier I to Tier II, unchanged |
| Longer Afterglow | Revealed lasts `V-BE-AFTERGLOW` longer after an enemy leaves the light, on top of Afterglow |
| Prism | all six marks stay (Sunder, Crack, Unravel, Singe, Vulnerable, Toll): `V-BE-PRISM` stacks a mark, Vulnerable `V-BE-PRISM-VULNERABLE`. Its Toll lands as today, on entry or once it has worn off; every stack counts toward a rune (R8), which needs no code here |
| Watchman | the light also rests on one Lit tower that aims single shots: among those with an enemy that hides in their range, the one with the longest range. Every enemy within that tower's range is Revealed, for as long as the Lantern's Reveal lasts. **It holds that tower while an enemy that hides stands in its range** (R10), hidden or Revealed. With none, it rests on nothing. A beam shows which tower |

"A tower that aims single shots" is a question the tower answers; today those are the towers whose shots can be
dodged. `BeaconTower.lights` keeps the only type check in the package (`BE/CLAUDE.md`). "An enemy that hides" needs a
narrow question on the enemy: it is true for an enemy that would be hidden if nobody Revealed it.

Why only aiming towers: hiding keeps every tower from aiming, while area damage still reaches the hidden, and the
Mortar's range would light half the map. The Watchman answers the Sniper's kept weakness only through a Beacon.

**Owns:** `BE/`, the question on the tower and on the enemy, the Beacon's rows in shared tables, its frame builder
and the beam. **Base:** Phase 1 (T3 made the Lantern free). **Size:** M.

**Tests (harm)**
- The Watchman's enemies stay Revealed tick after tick while they stand in the tower's range (it does not switch
  off once it has worked); it lets go when no enemy that hides is left.
- It picks the longest range among Lit aiming towers with a hiding enemy, and never an unlit tower or one that does
  not aim.
- A Beacon with no node bought is Lit by its own light.
- Revealed outlasts the light by the Lantern's time plus both Afterglows.

**Verify:** `td.PerformanceHarness` with the `beacons` loadout; one `PreviewBoard` render of the beam.
**Moment of play** (for W3): a Beacon with Watchman lighting a Sniper as Ghosts walk through the Sniper's range.
