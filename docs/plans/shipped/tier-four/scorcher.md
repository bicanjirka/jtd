# Tier IV: Scorcher

Read `../tier-four.md` § Rules for every builder first. Values: `values.md` § Scorcher.
`SC` = `src/main/java/td/tower/scorcher`.

**Card.** Furnace that burns all it reaches, then refills. Strong against plating and against hidden enemies in its
cone. **Weakness kept: very short range, pauses to refill.** Called for by Golems and plated Knights.

**Lore.** The Scorcher pours what its tank holds. It starts on Oil; at Tier II it takes a Captive and burns what it
drains from it; at Tier IV the captive breaks loose. **The tower owns the tank, its nozzles and how much it holds.
The fuel owns damage, flow and refill (the tower's nodes add to them) and what its fire does.** The tank's stats are
called Tank, Flow and Refill, and the bar shows the fuel's name. "Fuel" stays the word for what an enemy's pool holds.

## Tree

| Tier | Node | Id | Shape | Price | Link, cluster |
|---|---|---|---|---|---|
| 0 | Oil | `tier.0` | free | - | built in T3 |
| 0 | Hot Flame, Long Stream | as today | round | 10, 5 | |
| I | Singe | `tier.1` | free | - | as today |
| I | Wide Nozzle, Long Nozzle, Core | as today | as today | 5, 5, 10 | |
| II | Refill | `tier.2` | free | - | as today |
| II | Daemon's Blood | `scorcher.daemons_blood` | square | 15 | cluster Captive (was Soulfire) |
| II | Dragon's Breath | `scorcher.dragons_breath` | square | 15 | cluster Captive |
| II | Yeti's Breath | `scorcher.yetis_breath` | square | 15 | cluster Captive |
| II | Hot Flame II | as today | round | 20 | |
| III | Tank, refill, Flame | `tier.3` | free | - | as today |
| III | Blue Flame | `scorcher.blue_flame` | round | 20 | half of today's |
| III | Torment | `scorcher.torment` | square | 15 | follow-up cluster, after Daemon's Blood |
| III | Terror | `scorcher.terror` | square | 15 | follow-up cluster, after Dragon's Breath |
| III | Cold Snap | `scorcher.cold_snap` | square | 15 | follow-up cluster, after Yeti's Breath |
| IV | Deep Singe | `tier.4` | free | - | |
| IV | Blue Flame II | `scorcher.blue_flame_2` | round | 20 | after Blue Flame |
| IV | Possession | `scorcher.possession` | square | 15 | second follow-up cluster, after Torment; SC2 |
| IV | Scorched Earth | `scorcher.scorched_earth` | square | 15 | second follow-up cluster, after Terror; SC2 |
| IV | Shatter | `scorcher.shatter` | square | 15 | second follow-up cluster, after Cold Snap; SC2 |
| IV | Unchained | `scorcher.unchained` | square | 15 | needs any Captive; SC2 |

Gone: Heatstroke, Meltdown, Thermal Shock and their cluster. A captive's follow-ups stay hidden until that captive is
owned. Switching the captive switches its owned follow-ups along the chain, free (T1). Whole: 175 (160 today; five
paid nodes replace two).

## SC1: fuels, captives, Tier III (Phase 2)

| Part | Rule |
|---|---|
| Fuel | `ScorcherSpec` holds one value for what the stream puts on an enemy, in place of a boolean per fuel (`singe`, `dragonsBreath`, `heatstroke` today). The Soulfire node's tank bonus goes: the tank is the tower's |
| Oil | today's stats: `V-SC-OIL-*` |
| Daemon's Blood | Soulfire; hot and slow to refill: `V-SC-DAEMON-*` |
| Dragon's Breath | Burn; weak and almost never stops: `V-SC-DRAGON-*` (R14) |
| Dragon holds its prey | the breath turns as normal. When the enemy it holds walks out of reach, the breath stretches after it: over `V-SC-HOLD-TIME` its reach grows to `V-SC-HOLD-REACH` and its width shrinks to `V-SC-HOLD-WIDTH`. It snaps back when that enemy dies, hides or gets past the longest stretch, or when the breath ends. Texts say "holds its prey", never "escaping" |
| Yeti's Breath | no pool. Every `V-SC-YETI-PULSE` each enemy in the stream takes, at once and as magic damage, what the stream would have poured in that time, and Chill of `V-SC-YETI-CHILL` for `V-SC-YETI-CHILL-TIME`. It is a frost ground's pulse without a ground (`ZoneEffects.touch`, as `td/zone/CLAUDE.md` allows). It reveals no Ghost: accepted |
| Singe | every fuel's stream Singes, the Yeti's too |
| Torment | each second, an enemy whose Soulfire holds at least `V-SC-HOT-POOL` is Dazed for `V-SC-HOT-DAZE` (today's Heatstroke, on Soulfire) |
| Terror | the same rule on the Dragon's Burn, and today's Meltdown in the same node: armor and plating feed the Burn (`V-SC-MELT-*`), so plated enemies are dazed more. One "a pool that holds enough Dazes" rule serves both nodes |
| Cold Snap | the Yeti's pulses can freeze: every `V-SC-SNAP-EVERY`th counted pulse freezes for `V-SC-SNAP-FREEZE`. The count is the enemy's (Z1, R15), shared with the Mortar's Cryo ground |
| Blue Flame, Blue Flame II | each adds `V-SC-BLUE` in the middle band of the stream |
| Deep Singe | a stream leaves `V-SC-DEEP-SINGE` stacks of Singe instead of one |

`SC/CLAUDE.md` says the stream is no hit and the tower remembers nothing about whom a stream touched. Both stay true
for fire. Amend the first for the Yeti's pulse. Rename the stats `OIL_TANK`, `OIL_USE`, `OIL_REFILL` to Tank, Flow
and Refill in code and in the texts.

**Owns:** `SC/`, the Scorcher's rows in shared tables, its frame builder and stream art, `UpgradeTreePlans` rows for
the hidden nodes. **Base:** Phase 1 (Z1). **Size:** L.

**Tests (harm)**
- Each fuel pours into its own pool, or into none (the Yeti), with the node's flow and refill (on a spec built in
  the test).
- The held enemy is still fed while the stretch lasts and no longer once it is past the longest stretch; the breath
  snaps back on death and on hiding.
- A Yeti pulse deals what the stream would have poured in its time (points from the test's own Flame), builds no pool
  and reveals nobody.
- A pool at the threshold Dazes once a second and one below it does not, for Soulfire and for Burn.
- Cold Snap freezes on the counted pulse and shares the count with a frost ground's pulses.

**Verify:** `td.PerformanceHarness only=SCORCHER`; one `PreviewBoard` render of each fuel's stream and of the stretch.
**Stop and ask** if the stretch needs the tower to remember more than the one enemy it holds.

## SC2: the captive's Tier IV node and Unchained (Phase 3)

| Node | Rule |
|---|---|
| Possession | when an enemy that carries this tower's Soulfire dies, the Soulfire it still holds is **taken once and passed whole** to the nearest enemy within `V-SC-POSSESS-REACH`. Nothing is added (R6). The mark that says "passes on" lives on the enemy's effect, not in the tower |
| Scorched Earth | when a Dragon's breath ends, the line it lay on burns on: burning ground of `V-SC-EARTH-RADIUS` every `V-SC-EARTH-STEP` along its heading out to its reach at that moment, for `V-SC-EARTH-TIME`, `V-SC-EARTH` a pulse. **None is laid where this tower's ground still lies** (R6) |
| Shatter | the Aerie's rule and term (R13): ice this tower made that ends bursts for `V-SC-SHATTER` on enemies within `V-SC-SHATTER-REACH`. Use the shared ice ledger AE1 made; do not copy it and do not change it |
| Unchained | on the house bar. Fuel the stream burns charges it: `V-SC-UNIT` a unit. It costs `V-SC-COST-DAEMON`, `V-SC-COST-DRAGON` or `V-SC-COST-YETI`. Ready, with an enemy on the board, the captive breaks loose and **pours the tower's own fire over its own shape, where the tower cannot reach** (R9): the same touch as the stream, with every node the tower owns, at no cost to the tank. It goes on while the tower is frozen and charges nothing (R7) |

| Captive | Shape |
|---|---|
| Daemon's head | appears over the enemy with the most others within `V-SC-LOOSE-RADIUS`, anywhere on the board, and stays there `V-SC-LOOSE-TIME`. Everyone inside is touched each tick as by the stream at `V-SC-LOOSE-HEAT` times the Flame. On arrival it Dazes everyone inside for `V-SC-LOOSE-STOP` |
| Dragon | flies a straight line through the tower and that crowd, across the whole map, at `V-SC-DRAGON-SPEED`. Each enemy within `V-SC-DRAGON-WIDTH` of its path takes `V-SC-DRAGON-POUR` of the tower's Flame into its Burn at once and is Dazed for `V-SC-LOOSE-STOP`. With Scorched Earth the whole path burns on |
| Yeti | over the same kind of crowd, same radius and time: cold pulses as its stream gives, at `V-SC-LOOSE-HEAT` times the Flame. On arrival it freezes everyone inside for `V-SC-LOOSE-STOP`; immunity and the limit on freezing a Boss apply |

Unchained must stop enemies: damage alone did nothing in a team when it was measured. The three shapes share one
piece of code that differs only in shape and stop, not three spells.

**Owns:** `SC/`, the Scorcher's frame builders and draw records. **May not touch:** `td/tower/aerie`.
**Base:** SC1, AE1 (the shared ice ledger), S1. **Size:** L.

**Tests (harm)**
- Possession passes exactly what the dead enemy still held, once, with two Scorchers too, only within reach.
- A second breath over ground that still burns lays none; an enemy on the line takes one pulse a pulse.
- Shatter bursts only ice this tower's stream made.
- Unchained earns by fuel burned, casts only when charged, pays its captive's cost, applies only owned nodes, and
  goes on while the tower is frozen.

**Verify:** `td.PerformanceHarness only=SCORCHER` and the `zones` loadout (a Dragon's path lays many patches); one
render per creature.
**Moment of play** (for W3): each captive with a full bar and a crowd outside the tower's reach.
**Stop and ask** if the paint budget cannot hold the Dragon's burning path: a shorter path is a design question.
