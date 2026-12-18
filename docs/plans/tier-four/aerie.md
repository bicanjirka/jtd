# Tier IV: Aerie

Read `../tier-four.md` § Rules for every builder first. Values: `values.md` § Aerie. `A` = `src/main/java/td/tower/aerie`.
Line numbers were read at `59b606a9c`: verify them.

**Card.** Nest whose birds catch whoever would escape: the player's safety net. Stops single runners.
**Weakness kept: groups, enemies immune to Freeze, modest damage.** Called for by runners.

**Lore.** A dark gem takes root in the nest (Ruby or Shade). At Tier IV it takes over (Bloodstone) or the tower is
cleansed (Moonstone). A tower wears its last look only: Aerie, then Ruby or Shade, then Moonstone or Bloodstone.

## Tree

| Tier | Node | Id | Shape | Price | Link, cluster |
|---|---|---|---|---|---|
| 0 | Freeze | `tier.0` | free | - | built in T3 |
| 0 | Deep Freeze, Wide Comb | as today | round | 5, 5 | |
| I | Hunt radius, missile speed | `tier.1` | free | - | as today |
| I | Release | `aerie.release` | square | 10 | |
| I | Sharp Sting, Wide Comb II | as today | round | 10, 5 | |
| II | Unravel on every hit | `tier.2` | free | - | loses "when frozen" |
| II | Ruby / Shade | as today | square | 15 | cluster Second missile |
| II | Feeding | `aerie.feeding` | square | 10 | |
| II | High Perch, Deep Freeze II | as today | round | 5, 5 | |
| III | Accuracy | `tier.3` | free | - | as today |
| III | Ice Wake / Shatter | as today | square | 25 | cluster Around the ice |
| III | Rich Brood | `aerie.rich_brood` | square | 15 | needs Ruby or Shade |
| III | Quick Brood / Sharp Sting II | as today | round | 30 | cluster Apex, each at about half |
| IV | Alarm | `tier.4` | free | - | |
| IV | Moonstone | `aerie.moonstone` | square | 35 | cluster Gem, needs Ruby or Shade |
| IV | Bloodstone | `aerie.bloodstone` | square | 35 | cluster Gem, needs Ruby or Shade |

Whole: 195, as today.

## AE1: tree, Alarm, the two stones (Phase 2)

| Part | Rule |
|---|---|
| Unravel | every hit of a missile leaves a stack, frozen or not |
| Quick Brood / Sharp Sting II | `V-AE-QUICK` faster loads / `V-AE-STING` damage |
| Alarm | while any enemy, hidden ones too, is past the finish line or within `V-AE-ALARM-REACH` of an exit along its lane (R25), the nest loads `V-AE-ALARM` faster. (It also charges the spells: AE2) |
| Moonstone | every special place of the nest holds a Moonstone missile: the second missile's damage and no special power. The nest has `V-AE-MOON-PLACES` more places, so a Release is bigger |
| Bloodstone | Ruby and Shade each have a place: the nest loads Frost, Ruby, Shade in turn; with Rich Brood Ruby and Shade and no Frost. A freeze takes the stronger ice, so Ruby's stays |

`BroodSpec` holds one second kind today (`kindOf`, 38-40): it needs the pattern of the nest's places instead, as data,
not a check for one stone. The two looks and the white missile are drawn and unreachable today
(`TowerLook.WHITE`, `TowerLook.BLOODSTONE`, `LoadedMissile.WHITE`; `TowerBodyLooks.kindLookOf` knows only three):
rename White to Moonstone and make both reachable. This closes the `TODO.md` entry on the White tower and Bloodstone.

**The ice ledger becomes a shared part.** `FrozenLedger` is package-private and Shatter is the Aerie's alone. The
Scorcher's Shatter (SC2, Phase 3) is the same rule and term (R13): move the ledger and the burst to where another
tower can use them, without changing how the Aerie plays. Its second user is planned, so this is not speculative.

**Owns:** `A/`, the Aerie's rows in the look and missile tables, its frame builder. **Base:** Phase 1. **Size:** M.

**Tests (harm)**
- The nest's places follow the pattern for each stone, with and without Rich Brood (on a spec built in the test).
- A Moonstone missile has no special power; a hit leaves Unravel on an enemy that is not frozen.
- The Alarm speeds loading only while an enemy is within its reach of an exit.
- Shatter bursts only ice its own tower made, with two towers sharing the ledger's code.

**Verify:** `td.PerformanceHarness only=AERIE`; one `PreviewBoard` render of each stone's tower with a full nest.

## AE2: the two spells and the kept charge (Phase 3)

Both spells use the house bar and cost a full bar, so one is held at most. A freeze this tower lands earns
`V-AE-MOON-UNIT` (Moonstone) or `V-AE-BLOOD-UNIT` (Bloodstone); each second the Alarm sounds earns as one freeze.

**The charge is kept from wave to wave and saved with the tower** (R4): this bar does not start over when the
mechanics are renewed, gets no unit at a wave's start, and its charge is written into the tower's line of the save.
Write the record in `docs/adr/` (new, or widen 0024). A loaded game must hold the charge the saved one held.

| Spell | Rule |
|---|---|
| Moonstone: the eagles | cast when the bar is full and a visible enemy that is no Boss is within the Alarm's reach of an exit. Eagles fly from the nest at `V-AE-EAGLE-SPEED` to the enemy nearest its exit, take it and carry it back along its lane by `V-AE-EAGLE-BACK` at `V-AE-EAGLE-CARRY`; a freeze on it does not slow them. Carried, it is Airborne and can be hit. Set down, it walks on. It is never carried past the start of its course. **Two towers never send eagles for one enemy.** If it dies on the way, the eagles go home |
| Bloodstone: the shockwave | cast when the bar is full and an enemy is in the tower's range. A ring grows from the tower over the whole map at `V-AE-WAVE-SPEED`. Each enemy it passes is frozen for the tower's freeze time, enemies immune to Freeze too, through shields; cannot heal for as long (Wither); takes one Unravel and `V-AE-WAVE-DAMAGE`. Its freezes count for Release and Feeding, not for its own charge (R7). The limit on how long a Boss can be held frozen applies |

Both go on while the tower is frozen (R7). `PathMotion.flyTo` (246-256) only moves an enemy forward and a freeze
slows it: carrying back is a new move, and it never moves an enemy forward. Read ADR 0044, 0048 and 0050 before
touching lanes.

**Owns:** `A/`, the carry-back in `td/enemy/PathMotion`, the tower's line in `td/save/GameSaveText` (the charge
only), the Aerie's frame builder and draw records. **Base:** AE1, S1. **Size:** L.

**Tests (harm)**
- The charge survives the end of a wave and a save and load; a tower without the stone saves and loads as before.
- The eagles pick the enemy nearest its exit, never a Boss, never one another tower's eagles already fly for; the
  carried enemy ends no further back than the stated distance and never ahead of where it was taken.
- The ring freezes an immune enemy and one behind a shield, counts for Release and Feeding and earns no charge; a
  Boss's time frozen stays within its limit.
- Each spell casts only with a full bar and a target, and pays only when it cast.

**Verify:** `td.PerformanceHarness only=AERIE` and a `boss=` run; one render each of the eagles and the ring.
**Moment of play** (for W3): a Moonstone tower with a full bar and a runner about to leave; a Bloodstone tower with a
full bar and enemies on two lanes.
**Stop and ask** if the kept charge cannot be saved without the save knowing about one tower kind.
