# Tier IV: starting values

Every number the balance iteration will move, in one place. **These are starting values, not balanced ones.** A
builder puts each into the code exactly as written, as a named constant or a number in the tower's `*Upgrades`, and
writes the class and name into **Where** in the same commit. Nobody changes a value to balance anything.

**Source:** **T** today's value in the code. **D** the design's figure, a guess the owner has seen. **M** measured in
the design sessions' stored runs (2026-12-17 and 18, on `7b4f470ad`); the figure in brackets is what the run showed.
**P** the planner's guess where the design left the value open, with its reason.

A number of a node this plan does not change stays as it is in the code and is not listed. Prices stand in each
tower's tree table. Their rule: each tower bought whole costs what it costs today (the Scorcher 15 more, the Beacon 5
more); a cluster's members share one price; the later price run (`TowerPriceWriter`) reprices by worth.

## Common

| Name | What | Start | Source | Where |
|---|---|---|---|---|
| V-GATE | XP that opens Tier IV | 350 | D; M: blocks none of the 18 dearest purchases of the 2026-12-16 plays | `td.tower.upgrade.UpgradeTier.TIER_FOUR_XP` |
| V-STACK-CAP | most stacks of Crack, Singe, Sunder, Unravel | 20 | D | `td.effect.EffectKind.MOST_DEFENCE_STACKS` |
| - | the house ability bar | 5 units, 1 at a wave's start | T | `td.tower.ability.AbilityBar.CAPACITY`, `UNITS_AT_WAVE_START` |

## Sniper

| Name | What | Start | Source | Where |
|---|---|---|---|---|
| V-SN-HOP-REACH | how far a ricochet hops | 3 cells | T | `td.tower.sniper.SniperUpgrades.HOP_REACH_CELLS` |
| V-SN-HOP-SHARE | a hop's damage, of the hit before | 75% | D; M (Always holds 1.4 / 3.8 / 6.4 of a column at Tiers 0 / II / III) | `td.tower.sniper.SniperUpgrades.HOP_SHARE` |
| V-SN-HOP-MOST | most hops of a crit chain | 3 | D; M (uncapped held twice what Always did) | `td.tower.sniper.SniperUpgrades.MOST_CRIT_HOPS` |
| V-SN-BLEED | Hollow Point's Bleed, of the damage dealt, per cell walked | 10% | T; M (evens it with Silver Round, 24.8 against 24.6) | `td.tower.sniper.SniperUpgrades.BLEED_SHARE_PER_CELL` |
| V-SN-GRUDGE-STEP | Grudge added by a hit that does not crit | +20% damage | D; M (lone Sniper on an Elite Knight 0 to 12) | `td.tower.sniper.SniperUpgrades.GRUDGE_STEP` |
| V-SN-GRUDGE-MOST | most Grudge | +100% | D | `td.tower.sniper.SniperUpgrades.GRUDGE_MOST` |
| V-SN-EXECUTE | health line of an execution, ranks up to Elite | 10% | D (15% and below Elite today) | `td.tower.targeting.ExecuteThreshold.EXECUTIONER` |
| V-SN-HIT-UNITS | bar units a landed hit earns | 0.2 | P: makes the design's 10 and 25 hits on the 5-unit bar | `td.tower.sniper.SniperFlights.HIT_UNITS` |
| V-SN-SNAP-COST | Snap Shot's cost | 2 units (10 hits) | D | `td.tower.sniper.SniperUpgrades.SNAP_SHOT_COST` |
| V-SN-LONG-COST | Long Shot's cost | 5 units (25 hits) | D | `td.tower.sniper.SniperUpgrades.LONG_SHOT_COST` |
| V-SN-LONG-AIM | Long Shot's time of aim | 2 s | D | `td.tower.sniper.SniperUpgrades.LONG_SHOT_AIM_SECONDS` |
| V-SN-LONG-DAMAGE | Long Shot's damage, in shots | 6 | P: Unbroken Aim, which it replaces, adds about a quarter more shots; over the 25 hits of a charge that is about 6 | `td.tower.sniper.SniperUpgrades.LONG_SHOT_DAMAGE` |
| V-SN-LONG-LINE | share for the others on the line | 50% | P | `td.tower.sniper.SniperUpgrades.LONG_SHOT_LINE_SHARE` |
| V-SN-LONG-WIDTH | how near the line an enemy must be | 0.3 cells | P: one enemy wide | `td.tower.sniper.SniperUpgrades.LONG_SHOT_WIDTH_CELLS` |
| V-SN-PURSUIT | shots after a target that left | 2 | D; M (a third adds nothing) | `td.tower.sniper.SniperUpgrades.PURSUIT_SHOTS` |

## Obelisk

| Name | What | Start | Source | Where |
|---|---|---|---|---|
| V-OB-DAY | one turn of the shadow | 5 s | D | `td.tower.obelisk.SunClock.DAY_TICKS` |
| V-OB-TOLL-PACE | the field builds a stack every | 2 s (1 s today) | D | `td.tower.obelisk.ObeliskTower.TOLL_PACE_TICKS` |
| V-OB-QUICK-TOLL | Quick Toll takes off | 0.5 s | D | `td.tower.obelisk.ObeliskUpgrades.QUICK_TOLL` |
| V-OB-SHADOW-REACH | the shadow's length | 4 cells | T | `td.tower.obelisk.SundialMechanic.REACH_CELLS` |
| V-OB-SHADOW-DAMAGE | the shadow's Shadow damage | 33 | D (20 today; Deep Shadow is folded in) | `td.tower.obelisk.SundialMechanic.DAMAGE_POINTS` |
| V-OB-RUNE-EVERY | Tolls taken per strike | 5 | D | `td.tower.obelisk.StoneSky.TOLLS_PER_STRIKE` |
| V-OB-STILL-DAZE | Stillness's Daze | 1 s | D | `td.tower.obelisk.RuneMechanic.STILL_DAZE_TICKS` |
| V-OB-AGES | Ages: longer and stronger by | 15% | D; M (25% held 2109 at Tier III, too strong) | `td.effect.EffectKind.AGES` (Tenacity -15) |
| V-OB-AGES-TIME | Ages lasts | 5 s | D | `td.tower.obelisk.RuneMechanic.AGES_TICKS` |
| V-OB-AGES-LINGER | Drag stays after leaving, with Ages | 2 s | D | `td.tower.obelisk.RuneMechanic.AGES_LINGER_TICKS` |
| V-OB-RUNE-SHADOW | Rune of Shadow's damage | 40 | D | `td.tower.obelisk.RuneMechanic.SHADOW_POINTS` |
| V-OB-RUNE-STACKS | its Crack and its Singe | 3 each | D; M (2 did nothing) | `td.tower.obelisk.RuneMechanic.SHADOW_STACKS` |
| V-OB-RUNE-STACK-TIME | they last | 5 s | D | `td.tower.obelisk.RuneMechanic.SHADOW_STACK_TICKS` |
| V-OB-DRAG-CAP | the Drag limit of every build | 50% | T | `td.tower.obelisk.ObeliskSpec.DRAG_CAP` |
| V-OB-DEEP-TOLL | Toll's limit with Deep Toll | 10 (5 without) | T | `td.effect.EffectKind.TOLL` (`countingUpTo`, read by `ObeliskSpec.deepestToll`) |
| V-OB-FADE | Slow Fade: a stack fades every | 3 s (1 s without) | D; M (+3%) | `td.tower.obelisk.SlowFadeMechanic.FADE_TICKS` |
| V-OB-MOON-TOLL | the moon's Toll on a Revealed enemy | 5 | D; M (1, 3, 5 hold 1981, 2017, 2026) | `td.tower.obelisk.MoonShadowMechanic.REVEALED_TOLL` |
| V-OB-YESTERDAY-EVERY | a backward day every | 7 days | D | `td.tower.obelisk.YesterdayMechanic.EVERY_DAYS` |
| V-OB-YESTERDAY-STEP | put back per Toll carried | 1 s | D | `td.tower.obelisk.YesterdayMechanic.STEP_TICKS` |
| V-OB-YESTERDAY-MOST | put back at most | 5 s | D; M (without a limit four stones held 5015) | `td.tower.obelisk.YesterdayMechanic.MOST_TICKS` |
| V-OB-YESTERDAY-START | notches full when a wave starts | 3 | D | `td.tower.obelisk.YesterdayMechanic.FULL_AT_START` |

## Burst

| Name | What | Start | Source | Where |
|---|---|---|---|---|
| V-BU-UNIT | passive damage per bar unit | 100 | T | `td.tower.burst.ChargeRate.DAMAGE_PER_UNIT` |
| V-BU-STATIC-LINE | health line where Static goes off | 10% | T; the owner chose it over 50% | `td.tower.burst.StaticMechanic.DISCHARGE_AT` |
| V-BU-STATIC | damage of a Static stack | 15 | T; the owner chose it over 45 | `td.tower.burst.StaticMechanic.DISCHARGE_POINTS` |
| V-BU-HARD | Hard Stones' damage | +3 (+7 today) | D | `td.tower.burst.BurstUpgrades.HARD_STONES` |
| V-BU-DOOM | Doom's share of its record | 50% (30% today) | D, not measured | `td.tower.burst.HexSpec.DOOM_SHARE` |
| V-BU-RECKONING | the share with Reckoning | 100% | T | `td.tower.burst.ReckoningMechanic.SHARE` |
| V-BU-CONTAGION | how far a hex jumps | 1.5 cells | D | `td.tower.burst.HexSpec.SPREAD_CELLS` |
| V-BU-BACKLASH | Backlash's pool | 400 | T | `td.tower.burst.BacklashHex.POOL_POINTS` |
| V-BU-STACKS | most stacks with Charged Stones | 10 (1 without) | D; M (worth 3% in a team, 6% alone) | `td.tower.burst.BurstUpgrades.MOST_CHARGED_STACKS` (1 without: `BurstSpec.from`) |
| V-BU-CLOUD-COST | Storm Cloud's cost | 5 Sparks | D | `td.tower.burst.StormCloudMechanic.COST` |
| V-BU-CLOUD-TIME | it lasts | 6 s | D | `td.tower.burst.BurstUpgrades.CLOUD_SECONDS` |
| V-BU-CLOUD-PACE | a bolt every | 1 s | D | `td.tower.burst.BurstUpgrades.CLOUD_PACE_SECONDS` |
| V-BU-CLOUD-BOLT | a bolt's damage | 20 | D | `td.tower.burst.BurstUpgrades.CLOUD_BOLT_POINTS` |
| V-BU-CLOUD-RADIUS | the cloud's radius | 1.25 cells | D | `td.tower.burst.BurstUpgrades.CLOUD_RADIUS_CELLS` |
| V-BU-EFFIGY-COST | Effigy's cost | 5 Souls | D | `td.tower.burst.EffigyMechanic.COST` |
| V-BU-EFFIGY-TIME | it lasts | 6 s | D | `td.tower.burst.BurstUpgrades.EFFIGY_SECONDS` |
| V-BU-EFFIGY-SHARE | share of what the others lose | 25% | D; M (15% held 2044) | `td.tower.burst.BurstUpgrades.EFFIGY_SHARE` |
| V-BU-EFFIGY-RADIUS | the area round the bound enemy | 2 cells | D; M (the whole board held the same) | `td.tower.burst.BurstUpgrades.EFFIGY_RADIUS_CELLS` |

## Aerie

| Name | What | Start | Source | Where |
|---|---|---|---|---|
| V-AE-QUICK | Quick Brood's faster loads | +25% (+55% today) | D; M (alone 15 at Tier III, budget 17) | `td.tower.aerie.AerieUpgrades.QUICK_BROOD` |
| V-AE-STING | Sharp Sting II's damage | +12 (+30 today) | D; M (alone 19) | `td.tower.aerie.AerieUpgrades.SHARP_STING_2` |
| V-AE-ALARM-REACH | how near an exit an enemy sounds the Alarm | past the finish line, or 4 cells, whichever is further from the exit | the owner, 2026-12-18 (R25): a fixed 8 cells makes no sense on some levels | `td.path.FinishLine.SHARE`, `td.path.FinishLine.REACH_CELLS` |
| V-AE-ALARM | the Alarm's faster loads | +50% | D; M (alone +18 to 20%, team +4%) | `td.tower.aerie.AlarmMechanic.FASTER` |
| V-AE-MOON-PLACES | Moonstone's extra places | 4 | D | `td.tower.aerie.AerieUpgrades.MOONSTONE` |
| V-AE-MOON-UNIT | freezes per bar unit, Moonstone | 16 (80 a cast) | D; M (60 a cast held 2411, 100 held 2229) | `td.tower.aerie.MoonstoneMechanic.FREEZES_PER_UNIT` |
| V-AE-BLOOD-UNIT | freezes per bar unit, Bloodstone | 8 (40 a cast) | D | `td.tower.aerie.BloodstoneMechanic.FREEZES_PER_UNIT` |
| V-AE-ALARM-CHARGE | a second of Alarm charges as | 1 freeze | P: the design says the Alarm charges the spells and gives no figure | `td.tower.aerie.AlarmMechanic.CHARGE_FREEZES` |
| V-AE-EAGLE-SPEED | the eagles' flight to their enemy | 12 cells a second | P: "fast"; four times the carry | `td.tower.aerie.MoonstoneMechanic.EAGLE_CELLS_PER_SECOND` |
| V-AE-EAGLE-BACK | how far back they carry | 8 cells | D | `td.tower.aerie.MoonstoneMechanic.EAGLE_BACK_CELLS` |
| V-AE-EAGLE-CARRY | the carry's speed | 3 cells a second | D | `td.tower.aerie.MoonstoneMechanic.EAGLE_CARRY_CELLS_PER_SECOND` |
| V-AE-WAVE-SPEED | the ring's speed | 2.5 cells a second | D (2 to 3) | `td.tower.aerie.BloodstoneMechanic.RING_CELLS_PER_SECOND` |
| V-AE-WAVE-DAMAGE | the ring's damage | 50 | D | `td.tower.aerie.BloodstoneMechanic.RING_POINTS` |

## Mortar

| Name | What | Start | Source | Where |
|---|---|---|---|---|
| V-MO-NAPALM | burning ground, a pulse | 26 (35 today) | M (30 led every stage) | `td.tower.mortar.ShellKind.NAPALM`, its ground's pulse points |
| V-MO-TAR | poison ground, a pulse; holds Wither | 22 (18 today) | M | `td.tower.mortar.ShellKind.TAR`, its ground's pulse points; Wither: `td.zone.ZoneKind.TAR` (`HeldMark.WITHER`) |
| V-MO-CRYO | frost, a pulse | 6 (2.5 today) | M (leads early: 6.5 alone at Tier I) | `td.tower.mortar.ShellKind.CRYO`, its ground's pulse points |
| V-MO-CRYO-FROZEN | frost on a frozen enemy | 3 times (18) | M | `td.tower.mortar.ShellKind.CRYO`, `withFrozenTimes(3f)` (`ZonePulse.frozenTimes`) |
| V-MO-CRYO-EVERY | counted pulses per freeze | 4 | T | `td.tower.mortar.ShellKind.CRYO`, `withFreeze(4, ...)`; the count is the enemy's tally toward `FREEZE` (`td.effect.Tallies`) |
| V-MO-CRYO-FREEZE | the freeze lasts | 1.5 s | D | `td.tower.mortar.ShellKind.CRYO`, `withFreeze(..., 1.5f)` |
| V-MO-AFTER | an aftershock's share of the shell's damage | 75% | M (payload road 2349 in a team, 31 alone) | `td.tower.mortar.AftershockMechanic.SHARE` |
| V-MO-AFTER-DELAY | it comes after | 1 s | M | `td.tower.mortar.AftershockMechanic.DELAY_TICKS` |
| V-MO-FFE | shells a Flare calls | 3 | M (3 held 2602, 5 held 2808) | `td.tower.mortar.FireForEffectMechanic.CALLED_SHELLS` |
| V-MO-NUKE | a Nuke's weight, in Heavies | 1.7 | T | `td.tower.mortar.ShellKind.NUKE_HEAVIES` |
| V-MO-RADIATION | Radiation, a second, on every enemy | 50 (8 today) | the owner, 2026-12-18; M (holds what 2.5 Heavies with 24 does) | `td.tower.mortar.ShellKind.RADIATION_POINTS_PER_SECOND` |
| V-MO-CRACK | Double Crack's factor | 2 | D; M (payload road +12% alone) | `td.tower.mortar.DoubleCrackMechanic.FACTOR` |

## Scorcher

| Name | What | Start | Source | Where |
|---|---|---|---|---|
| V-SC-OIL-* | Oil: Flame, tank, flow, refill | 14, 60, 40, 40 | T | `td.tower.scorcher.ScorcherTower.FLAME_POINTS`, `TANK`, `FLOW_PER_SECOND`, `REFILL_PER_SECOND` |
| V-SC-DAEMON-* | Daemon's Blood: Flame, flow, refill | +13, +3, -11 (27, 43, 29) | D: computed to keep today's stream and refill times once the tank bonus is gone | `td.tower.scorcher.ScorcherUpgrades.DAEMONS_BLOOD` |
| V-SC-DRAGON-* | Dragon's Breath: Flame, flow, refill | x0.8, -28, +140 (12 and 180) | T (R14) | `td.tower.scorcher.ScorcherUpgrades.DRAGONS_BREATH` |
| V-SC-HOLD-REACH | the stretched reach | 2 times | D; M (+9% on one enemy) | `td.tower.scorcher.PreyHold.REACH_TIMES` |
| V-SC-HOLD-TIME | time to the full stretch | 2 s | D | `td.tower.scorcher.PreyHold.SECONDS` |
| V-SC-HOLD-WIDTH | the stretched width | a third | D; M (width did not matter) | `td.tower.scorcher.PreyHold.WIDTH_TIMES` |
| V-SC-YETI-* | Yeti's Breath: Flame, flow, refill | +0, +0, +0 (14, 40, 40: Oil's) | the owner, 2026-12-18 (R23): starts on Oil's numbers, tuned on its own | `td.tower.scorcher.ScorcherUpgrades.YETIS_BREATH` |
| V-SC-YETI-PULSE | a cold pulse every | 0.5 s | D | `td.tower.scorcher.ScorcherFuel.PULSE_SECONDS` |
| V-SC-YETI-CHILL | its Chill | 40% for 2 s | D | `td.tower.scorcher.ScorcherFuel.CHILL`, `CHILL_SECONDS` |
| V-SC-HOT-POOL | fuel a pool must hold to Daze | 80 | T (Heatstroke) | `td.tower.scorcher.CaptiveFollowUp.HOT_POOL_POINTS` |
| V-SC-HOT-DAZE | that Daze, once a second | 0.35 s | T | `td.tower.scorcher.CaptiveFollowUp.HOT_DAZE_SECONDS` |
| V-SC-MELT-* | Terror's feed from armor and plating | 0.006 a point, at most 2 times | T (Meltdown) | `td.tower.scorcher.CaptiveFollowUp.MELT_PER_POINT`, `MELT_MOST` |
| V-SC-SNAP-EVERY | counted pulses per freeze | 4 | D | `td.tower.scorcher.CaptiveFollowUp.SNAP_EVERY` |
| V-SC-SNAP-FREEZE | Cold Snap's freeze | 1 s | D; M (764 in a team, 34 alone at Tier III) | `td.tower.scorcher.CaptiveFollowUp.SNAP_FREEZE_SECONDS` |
| V-SC-BLUE | Blue Flame, and Blue Flame II, in the middle band | +25% each | T, split in two | `td.tower.scorcher.BlueFlameMechanic.MORE` |
| V-SC-DEEP-SINGE | Singe stacks a stream leaves | 2 (1 without) | D; M (4 held the same as 2) | `td.tower.scorcher.ScorcherUpgrades.MECHANICS`, the `SingeMechanic` of `tier.4` (of `tier.1` for the 1) |
| V-SC-POSSESS-REACH | how far Soulfire passes on | 2 cells | D | `td.tower.scorcher.Aftermath.POSSESS_REACH_CELLS` |
| V-SC-EARTH | the burning line, a pulse | 10 | D; M (921 in a team, 21 alone at Tier III) | `td.tower.scorcher.BurningLine.EARTH_POINTS` |
| V-SC-EARTH-TIME | it burns | 3 s | D | `td.tower.scorcher.BurningLine.EARTH_SECONDS` |
| V-SC-EARTH-RADIUS | a patch's radius | 0.5 cells | M (the run's value) | `td.tower.scorcher.BurningLine.EARTH_RADIUS_CELLS` |
| V-SC-EARTH-STEP | patches are laid every | 1 cell | P: twice the radius, so patches touch and never overlap (the run used 0.75) | `td.tower.scorcher.BurningLine.EARTH_STEP_CELLS` |
| V-SC-SHATTER | Shatter's burst | 8 within 1 cell | T (the Aerie's) | `td.tower.scorcher.ScorcherUpgrades.SHATTER` (damage), `td.tower.scorcher.Aftermath.SHATTER_REACH_CELLS` |
| V-SC-UNIT | fuel burned per bar unit | 160 (800 for 5 units) | D; M (emptied tanks were no fair charge) | `td.tower.scorcher.UnchainedMechanic.FUEL_PER_UNIT`, passed by `ScorcherUpgrades.MECHANICS` |
| V-SC-COST-DAEMON | Unchained's cost with the Daemon | 5 units | D | `td.tower.scorcher.Breakout.DAEMON_COST` |
| V-SC-COST-DRAGON | with the Dragon | 3 units | P: by fuel burned the Dragon charged about a third slower | `td.tower.scorcher.Breakout.DRAGON_COST` |
| V-SC-COST-YETI | with the Yeti | 5 units | D | `td.tower.scorcher.Breakout.YETI_COST` |
| V-SC-LOOSE-RADIUS | the Daemon's and the Yeti's area | 1.5 cells | P | `td.tower.scorcher.LooseCaptives.RADIUS_CELLS` |
| V-SC-LOOSE-TIME | they stay | 3 s | P | `td.tower.scorcher.LooseCaptives.HOVER_SECONDS` |
| V-SC-LOOSE-HEAT | a loose captive pours, in Flames | 2 | P | `td.tower.scorcher.LooseCaptives.HEAT` |
| V-SC-LOOSE-STOP | the Daze or freeze on arrival | 2 s | M (the stop was what helped a team: 2131 to 2334) | `td.tower.scorcher.LooseCaptives.STOP_SECONDS` |
| V-SC-DRAGON-SPEED | the Dragon's flight | 6 cells a second | P | `td.tower.scorcher.LooseCaptives.FLIGHT_CELLS_PER_SECOND` |
| V-SC-DRAGON-WIDTH | how near its path it burns | 0.75 cells | P | `td.tower.scorcher.LooseCaptives.FLIGHT_WIDTH_CELLS` |
| V-SC-DRAGON-POUR | Flame it pours on each enemy at once | 5 s worth | P: the runs used 100 to 200 points a pass | `td.tower.scorcher.LooseCaptives.FLIGHT_POUR_SECONDS` |

## Beacon

| Name | What | Start | Source | Where |
|---|---|---|---|---|
| V-BE-AFTERGLOW | Longer Afterglow adds | 3 s | D | `td.tower.beacon.BeaconUpgrades.LONGER_AFTERGLOW_TICKS` (Tier IV's bonus to `REVEAL_TIME`) |
| V-BE-PRISM | Prism's stacks a mark | 2 | D | `td.tower.PrismMark`, the stacks of `SUNDER`, `CRACK`, `UNRAVEL`, `SINGE`, `TOLL` |
| V-BE-PRISM-VULNERABLE | Prism's Vulnerable | 1 | D (its 15% a source is large) | `td.tower.PrismMark.VULNERABLE`, its stacks |
