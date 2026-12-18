# Tier IV: Sniper

Read `../tier-four.md` § Rules for every builder first. Values: `values.md` § Sniper. `S` = `src/main/java/td/tower/sniper`.
Line numbers were read at `59b606a9c`: verify them.

**Card.** Patient marksman, deadlier the longer they fire. Strong against one strong enemy; magic resist does not
matter. **Weakness kept: groups, hidden enemies.** Called for by Elites and Bosses.

## Tree

| Tier | Node | Id | Shape | Price | Link, cluster |
|---|---|---|---|---|---|
| 0 | Steady Aim | `tier.0` | free | - | built in T3 |
| 0 | Rifling | `sniper.rifling` | round | 5 | |
| 0 | Ricochet: Always | `sniper.ricochet_always` | square | 10 | cluster Ricochet |
| 0 | Ricochet: On Crit | `sniper.ricochet_on_crit` | square | 10 | cluster Ricochet |
| I | +1 range | `tier.1` | free | - | as today |
| I | Fourth Shot | `sniper.fourth_shot` | square | 10 | |
| I | Deadeye | `sniper.deadeye` | round | 10 | |
| I | Deep Breath / Keen Eye | as today | round | 10 | cluster Aim |
| II | Sunder | `tier.2` | free | - | as today |
| II | Exposing Crits | `sniper.exposing_crits` | square | 5 | |
| II | Hard Rounds | `sniper.hard_rounds` | round | 20 | |
| II | Silver Round / Hollow Point | as today | square | 25 | cluster Ammo, after Fourth Shot |
| III | Attack speed | `tier.3` | free | - | as today |
| III | Heavy Rounds / Killing Spree | as today | round / square | 40 | new cluster Rounds |
| III | Snap Shot | `sniper.snap_shot` | square | 15 | SN2 |
| IV | Pursuit | `tier.4` | free | - | SN2 |
| IV | Headhunter | `sniper.headhunter` | square | 20 | cluster Finisher, after Heavy Rounds |
| IV | Executioner | `sniper.executioner` | square | 20 | cluster Finisher, after Killing Spree |
| IV | Long Shot | `sniper.long_shot` | square | 25 | SN2 |

Gone: `sniper.hemorrhage`, `sniper.ricochet`, `sniper.unbroken_aim` (and `sniper.steady_aim` in T3). Whole: 220, as today.
Finisher is the follow-up cluster of Rounds: switching Heavy Rounds to Killing Spree switches an owned Headhunter to
Executioner, free (T1).

## SN1: tree and reworked rules (Phase 2)

| Node | Rule |
|---|---|
| Ricochet: Always | every shot hops once to another enemy within `V-SN-HOP-REACH`; the hop deals `V-SN-HOP-SHARE` of the shot, carries its stats and can crit |
| Ricochet: On Crit | a crit hops; a hop that crits hops on; each hop deals `V-SN-HOP-SHARE` of the one before; never back to an enemy this shot already hit; at most `V-SN-HOP-MOST` hops |
| Hollow Point | as today, and its hit Bleeds: `V-SN-BLEED` of the damage dealt for each cell the enemy walks. A hop of the round Bleeds its enemy too, for the hop's own damage (R26). Hemorrhage's rule moves here |
| Headhunter: Grudge | aims at Elites, Champions and **Bosses** first. Each hit of this Sniper on one of them that does not crit adds `V-SN-GRUDGE-STEP` damage to its shots at any enemy, up to `V-SN-GRUDGE-MOST`; the first crit of a shot it aimed, at any enemy, uses it all up (R26). Kept when the target changes, ends with the wave. A hop counts for adding (R17) and never spends. A dodged shot does not hop. The +50% crit chance goes |
| Executioner | a crit that leaves an enemy of rank up to Elite under `V-SN-EXECUTE` of its health kills it outright. Champions and Bosses are spared. No damage "past armor" any more (`SniperFlights.execute`, 174-182) |

**Owns:** `S/`, the Sniper's rows in the shared tables, `HuntedFirstSelector`, `ExecuteThreshold` and their tests.
**Base:** Phase 1. **Size:** M.

**Tests (harm)**, on fixture nodes and `EnemyFixtures`:
- A crit chain never returns to an enemy already hit and ends after its most hops; each hop's damage is the share of
  the one before (points from the test's own shot).
- Grudge grows per non-crit hit, stops at its most, is spent by a crit, survives a target change, is gone next wave.
- An execution kills at the line for ranks up to Elite and spares Champion and Boss; an enemy that can take no damage
  at that moment is not executed.
- The Bleed is the stated share of the damage dealt.

**Stop and ask** if "kills outright" has no path that still credits the kill and its bounty to the tower.

## SN2: Pursuit, Snap Shot, Long Shot (Phase 3)

Both spells use the house bar (`td.tower.ability`): they fill together, each hit that lands earns `V-SN-HIT-UNITS`.
A spell's own hit earns nothing (R7).

| Node | Rule |
|---|---|
| Pursuit | when the tower's target walks out of range alive and visible, the tower shoots it `V-SN-PURSUIT` more times, at its normal reload, before any other target. It ends when the enemy dies or hides or the tower is stopped. The aim line stays on it |
| Snap Shot | costs `V-SN-SNAP-COST`. Ready, the first visible enemy in range that starts a cast a hit can break is shot at once, outside the reload: a separate shot, always a crit, interrupting (`AttackProfile.interrupting`, which no tower uses yet). It counts for Steady Aim and the Fourth Shot. **Two Snipers never spend it on the same cast.** Its line is not Pursuit's colour |
| Long Shot | costs `V-SN-LONG-COST`. Ready, with a visible enemy anywhere on the board: the rifle falls silent and draws a line to the healthiest visible enemy for `V-SN-LONG-AIM`, following it; then one shot deals `V-SN-LONG-DAMAGE` times the shot's damage to it and `V-SN-LONG-LINE` of that to every other visible enemy within `V-SN-LONG-WIDTH` of the line from the tower to the target. It crits and can be dodged as any shot. **The charge is spent when the shot fires:** a freeze, a jam that stops the tower, or a target that dies or hides breaks the aim and keeps the charge |

Notes from the code: there is no event for a target leaving range, and the tower cannot see an enemy's cast today
(`MobCasting.windUp` is not on `EnemyMob`): add the narrowest query. The claim that keeps two Snipers off one cast
lives on the enemy or in the world, not in a tower.

**Owns:** `S/`, the narrow cast query on the enemy, the Sniper's effect frame builder and draw records.
**Base:** SN1 and S1 (the dev control that fills bars). **Size:** L.

**Tests (harm)**
- Pursuit fires its extra shots only at the leaver and stops on death, hiding and a frozen tower.
- Snap Shot fires only when charged, pays only when it fired, breaks the cast, and two towers charged at once spend
  one charge on one cast.
- Long Shot spends its charge only when the shot fires; a broken aim keeps it; the line share reaches only visible
  enemies within the width (expected points from the test's own damage).
- A spell's hit earns no charge.

**Verify:** `td.PerformanceHarness only=SNIPER`; one `PreviewBoard` render of the aim line.
**Moment of play** (for W3): a Sniper with Long Shot charged and a column led by an Elite; a Sniper with Snap Shot
beside an enemy that casts.
