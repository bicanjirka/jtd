# Player spells: every number the balance will move

"Request" is `docs/features/shipped/FEATURE-player-spells.md`. "Today" is a value the code already has, unchanged. "Plan" is a
starting value this plan picks because the request gives none; it is a guess to build with, not a tuned number.

## Input

| Name | Start | Source | Lives in |
|---|---|---|---|
| `V-TAP` the longest press that is a tap | 200 ms | plan | `td.SpellAimMachine.TAP_MILLIS` |

## The handed-over spells

| Name | Start | Source | Lives in |
|---|---|---|---|
| Costs of Long Shot, Storm Cloud (5), Effigy (5), Unchained (by captive), the stones (5) | as today | today | each spell's mechanic |
| Units a bar starts a wave with | 1; full with Full Bars; the Aerie's kept | today | `AbilityBar`, `BurstSpec`, ADR 0051 |
| `V-STORM-SNAP` how near the cast point an enemy must be for the cloud to take it | 1.5 cells | plan | `StormCloudMechanic.SNAP_CELLS` |
| `V-EAGLE-NEAR` how far from its exit, along its lane, an enemy may be for the Eagles | 6 cells | plan | `MoonstoneMechanic.NEAR_EXIT_CELLS` |
| Long Shot's aim time, the Dragon's width and speed, Whiteout's reach, the Eagles' carry | as today | today | where they are |

## Air Strike

| Name | Start | Source | Lives in |
|---|---|---|---|
| Cost | 5 units | plan | `AirStrikeMechanic.COST` |
| `V-AIR-HIT` what a shell that hurt an enemy earns | 1/3 unit (15 such shells a strike) | plan | `AirStrikeMechanic.SHELLS_PER_UNIT` |
| Shells, plain | 3 | request | `AirStrikeMechanic.SHELLS` |
| `V-AIR-GAP` between landings | 2 cells | request | `AirStrikeMechanic.GAP_CELLS` |
| `V-AIR-SPEED` the plane's | 8 cells a second | plan | `AirStrike.CELLS_PER_SECOND` |
| A shell's fall from the plane | 0.6 s | plan | `AirStrike.FALL_TICKS` |
| Node price | 40 | plan (Fusion's) | `MortarUpgrades.AIR_STRIKE` |

## Menhir

| Name | Start | Source | Lives in |
|---|---|---|---|
| Cost | 5 units | plan | `MenhirMechanic.COST` |
| `V-MENHIR-TOLLS` Toll stacks a unit | 10 (50 a stone) | plan | `MenhirMechanic.TOLLS_PER_UNIT` |
| `V-MENHIR-SECONDS` how long it stands | 8 s | plan | `MenhirMechanic.SECONDS` |
| `V-MENHIR-WEAR` its strength, and what one waiting enemy wears a second | 100; below Champion 1, Champion 16, Boss 100 | plan (request: barely, hard, a short time) | `MenhirMechanic.STRENGTH`, `wearOf(Rank)` |
| `V-MENHIR-DAZE` on those it falls on | 1 s | plan (the Rune of Stillness's) | `MenhirMechanic.DAZE_TICKS` |
| `V-MENHIR-SPREAD` the crowd's length behind it, and the burst's reach | 2 cells | request | `MenhirMechanic.SPREAD_CELLS` |
| `V-MENHIR-BURST` Toll stacks as it ends | 5 | request | `MenhirMechanic.BURST_STACKS` |
| `V-MENHIR-RADIUS` what it blocks round its cell's centre | 0.5 cell | plan | `LaneBlock.RADIUS_CELLS` |
| Node price | 35 | plan (Knell's) | `ObeliskUpgrades.MENHIR` |

## Lightfall

| Name | Start | Source | Lives in |
|---|---|---|---|
| Cost | 5 units | plan | `LightfallMechanic.COST` |
| Landed hits of Lit towers a unit | 20 (100 a cast) | plan | `LightfallMechanic.HITS_PER_UNIT` |
| How long it stands | 5 s | plan (request: a few seconds) | `LightfallMechanic.SECONDS` |
| Radius | the Beacon's, 2.5 cells | today | `BeaconTower.RANGE` |
| Node price | 30 | plan | `BeaconUpgrades.LIGHTFALL` |

## The Rift's spells

| Name | Start | Source | Lives in |
|---|---|---|---|
| Tether: stock at the start, per wave won, at most | 1, 1, 2 | request | `TetherSpell` |
| `V-TETHER-HOLD` on an enemy | 3 s | plan | `TetherSpell.HOLD_TICKS` |
| `V-TETHER-FRENZY` on a tower | 9 s | request (about three times the hold) | `TetherSpell.FRENZY_TICKS` |
| `V-FRENZY` attack speed | +30% | today (Frenzy) | `SniperUpgrades`, moved to where both read it |
| Breach: unlocked after | wave 8 is won | request | `RiftLevel`'s `LevelSpellSet` |
| Breach: casts a wave | 1 | request | `BreachSpell` |
| Breach: radius | 2 cells | plan | `BreachSpell.RADIUS_CELLS` |
| `V-BREACH-AWAY` from leaving to walking in again | 2 s | plan | `BreachSpell.AWAY_TICKS` |

## The house caster's rules for the new spells (Q7)

Fixed and simple, so a bench measures a node at all. Not tuned.

| Spell | Casts when | At |
|---|---|---|
| Air Strike | an enemy is in the Mortar's range | from the visible enemy furthest along in range, heading back along its lane |
| Menhir | an enemy is in the Obelisk's field | the path cell one cell ahead of the enemy furthest along in the field |
| Lightfall | a tower that attacks stands outside every Beacon's light | the tower outside every light that has dealt the most damage |
| Tether | the stock is full and a Champion or a Boss is on the board | the one of those furthest along |
| Breach | an enemy is past the finish line's share of its lane | the enemy furthest along |
