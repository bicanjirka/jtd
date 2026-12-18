# Tier IV: Burst

Read `../tier-four.md` § Rules for every builder first. Values: `values.md` § Burst. `B` = `src/main/java/td/tower/burst`.
Line numbers were read at `59b606a9c`: verify them.

**Card.** Cheap stone thrower until storm or curse moves in. Cheapest tower; strong against groups.
**Weakness kept: plating, alone on one target.** Called for by swarms.

## Tree

| Tier | Node | Id | Shape | Price | Link, cluster |
|---|---|---|---|---|---|
| 0 | Splash | `tier.0` | free | - | built in T3 |
| 0 | Long Throw | range id, as today | round | 5 | |
| 0 | Flint Stones | `burst.flint_stones` | round | 5 | no cluster any more |
| I | Spell Mark: spells leave Vulnerable | `tier.1` | free | - | was Tier II |
| I | Stormcaller / Hexer | as today | square | 10 | the fork |
| I | Arc | `burst.arc` | square | 5 | after Stormcaller |
| I | Hex of Doom / Hex of Blight | as today | square | 5 | cluster Hex, after Hexer |
| II | Wider blast | `tier.2` | free | - | was Tier I |
| II | Long Throw II | second range id | round | 15 | |
| II | Chain Lightning / Wild Arc | as today | square | 15 | cluster Arc's path |
| II | Conductor | `burst.conductor` | square | 5 | |
| II | Reckoning / Blight Cloud | as today | square | 15 | **new follow-up cluster** of Hex |
| II | Contagion | `burst.contagion` | square | 5 | |
| III | Attack speed | `tier.3` | free | - | as today |
| III | Hard Stones | `burst.hard_stones` | round | 25 | weaker |
| III | Shockwave / Thunderstrike | as today | square | 40 | cluster Storm |
| III | High Voltage, Feedback | as today | square | 5, 20 | |
| III | Twin Hex, Soul Harvest | as today | square | 15, 25 | |
| III | Choking Hexes / Hex of Backlash | as today | square | 25 | **new cluster** |
| IV | Full Bars (working name) | `tier.4` | free | - | BU2 |
| IV | Charged Stones | `burst.charged_stones` | square | 15 | both sides; BU2 |
| IV | Storm Cloud | `burst.storm_cloud` | square | 50 | after Stormcaller; BU2 |
| IV | Effigy | `burst.effigy` | square | 50 | after Hexer; BU2 |

Gone: Sharp Stones and its look. Whole: 230 on either side (the Hexer's price today).

## BU1: charging, Static, Doom, Backlash (Phase 2)

| Part | Rule |
|---|---|
| Charging | the spell bars get the damage the passive dealt, when its spark or soul lands at the tower: `V-BU-UNIT` damage a unit. The table of four enemy sizes (`PassivePayout`) goes |
| Static | stones **and the Arc** leave a stack. Stacks go off when the enemy falls under `V-BU-STATIC-LINE` of its health; below the line every hit discharges at once. Each stack deals `V-BU-STATIC` |
| Sparks | one spark per blast or bolt, carrying the sum, however many enemies it tagged: the Arc now tags about five times as often |
| Free nodes | Spell Mark moves to Tier I, the wider blast to Tier II; nothing else changes in them |
| Hard Stones | `V-BU-HARD` damage |
| Doom | a Hexer holds one Doom at a time, two with Twin Hex. At its end it deals **exactly** `V-BU-DOOM` of the damage it recorded (`V-BU-RECKONING` with Reckoning): resist, Toll and Vulnerable do not change the payout again (`HexKeeper.payDoom` goes through `TowerHits.land` today, which applies them a second time). Doom's own jump goes |
| Doom's bar | the enemy's health bar shows the part Doom will take, in the hex's colour; all of it, with a skull, when it will kill |
| Contagion | the only way a hex jumps: when its carrier dies, the hex moves whole (a Doom with its record) to the nearest enemy within `V-BU-CONTAGION` that has no hex |
| Backlash | whatever would restore the enemy (a heal, a shield, regeneration) strikes it instead, for what it would have given, when it would have given it. The pool of `V-BU-BACKLASH` stays. This closes both Backlash entries in `TODO.md` and should remove about half of `RestoreGate` |

`B/CLAUDE.md` says a cast or an Arc jump tags nothing for the passive: the Arc now does, other casts still do not.
Fix that line. `BurstTowerTest` (about line 309) checks today's rule.

**Owns:** `B/`, `td/effect/RestoreGate` and the enemy's recovery path it serves, the health bar's Doom part
(`td/ui/enemy/EnemyBarsFrameBuilder`, `EnemyBarArt`, `EnemyBarsDraw`). **Base:** Phase 1. **Size:** L.

**Tests (harm)**
- A bar's charge is the passive's damage over the unit, earned when the spark or soul lands, not when it is dealt.
- Static goes off once the enemy is under the line, and every later hit discharges at once; an Arc jump leaves a stack.
- Doom pays its exact share of its record whatever the enemy's resist or debuffs are at the end (expected points from
  the damage the test dealt); a Hexer cannot hold more than its number of Dooms.
- Contagion moves a Doom with its record, only to an enemy without a hex, only within reach.
- Backlash: each kind of restoring strikes for what it would have given and restores nothing; the pool ends it.
- The figure the health bar shows is what Doom then takes (built the way the bar builds it).

**Verify:** `td.PerformanceHarness only=BURST` and the `hexes` loadout; one `PreviewBoard` render of a doomed enemy's bar.
**Stop and ask** if no path deals an exact amount to an enemy without a second reduction.

## BU2: Tier IV (Phase 3)

| Node | Rule |
|---|---|
| Full Bars | every spell bar of this tower starts a wave full instead of with one unit |
| Charged Stones | each hit adds a stack, for Static and for Soulbrand, up to `V-BU-STACKS`. Without the node an enemy carries one |
| Storm Cloud | costs `V-BU-CLOUD-COST` Sparks. It forms over the enemy in range with the most others within `V-BU-CLOUD-RADIUS` and moves with that enemy, also out of range. When that enemy dies it moves to the nearest enemy under it, or stays. For `V-BU-CLOUD-TIME` a bolt strikes every `V-BU-CLOUD-PACE`: the healthiest enemy under the cloud takes `V-BU-CLOUD-BOLT`, gets a Static stack, and the tower's Arc starts from it. It goes on while the tower is frozen (R7) |
| Effigy | costs `V-BU-EFFIGY-COST` Souls. It binds the enemy of the highest rank in range (the healthiest among equals) for `V-BU-EFFIGY-TIME`. While bound, it also loses `V-BU-EFFIGY-SHARE` of the health every other enemy within `V-BU-EFFIGY-RADIUS` of it loses, whoever dealt it, exactly that amount. The area moves with it. It casts only when another enemy is in the area. **An enemy carries one Effigy; what an Effigy passes on is never passed on again** (R6) |

Spell damage is flat points, as for the other spells. What a spell deals earns no charge and tags nothing (R7); the
Storm Cloud's bolt is the stated exception that leaves Static. Damage an Effigy passes on is damage its enemy takes,
so a Doom on that enemy records it: no extra rule.

**Owns:** `B/`, the Burst's frame builders and draw records. **Base:** BU1, S1. **Size:** L.

**Tests (harm)**
- Stacks stop at their most; without the node an enemy holds one.
- The cloud follows its enemy out of range, re-anchors or stays when it dies, strikes the healthiest under it, and
  goes on while its tower is frozen.
- An Effigy passes the stated share of what others lose and nothing of what it loses itself; two Hexers cannot bind
  one enemy; two bound enemies next to each other pass each damage once (the chain stops).
- With Full Bars a wave starts with full bars; without, with one unit.

**Verify:** `td.PerformanceHarness only=BURST`; one render each of the cloud and of a bound enemy's area.
**Moment of play** (for W3): a Stormcaller with a charged cloud over a swarm; a Hexer binding a Champion among Grunts.
