# Tier IV: Mortar

Read `../tier-four.md` § Rules for every builder first. Values: `values.md` § Mortar. `MO` = `src/main/java/td/tower/mortar`.

**Card.** Old siege gun; the next shell decides the shot. Long range, packs, lasting ground.
**Weakness kept: fast, hidden and close enemies.** Called for by slow columns.

## Tree

| Tier | Node | Id | Shape | Price | Link, cluster |
|---|---|---|---|---|---|
| 0 | Heavy shells | `tier.0` | free | - | built in T3 |
| 0 | Big Bore, Predictive Fire | as today | as today | 5, 5 | |
| 0 | Wide Crater / Packed Charge | as today | as today | 5 | cluster; the member that serves Heavy shells stands on the left |
| I | Crack | `tier.1` | free | - | as today |
| I | Concussion / Shrapnel | as today | square | 5 | cluster |
| I | Napalm / Tar / Cryo | as today | square | 10 | cluster; rules and values built in Z1 |
| I | Flare | as today | square | 5 | |
| II | Range | `tier.2` | free | - | as today |
| II | Overcharge | as today | as today | 20 | |
| II | Heavy Rack / Aftershock | `mortar.aftershock` is new | square | 15 | cluster; Hard Casings goes |
| II | Coated Shells, Deep Crack | as today | as today | 10, 5 | |
| III | Attack speed | `tier.3` | free | - | as today |
| III | Barrage / Carpet Bombing / Quick Load | as today | square | 50 | cluster |
| III | Lasting Mix | as today | round | 15 | as today |
| IV | Double Crack (working name) | `tier.4` | free | - | |
| IV | Fusion / Rich Mix | as today | square | 40 | cluster Order, moved from Tier III |
| IV | Fire for Effect | `mortar.fire_for_effect` | square | 20 | after Flare |

Whole: as today (the Order cluster and Fire for Effect together cost what the cluster did).

## MO1: tree, Aftershock, Fire for Effect, the Nuke (Phase 2)

| Part | Rule |
|---|---|
| Aftershock | where a Normal or a Flare shell landed, the ground bursts again `V-MO-AFTER-DELAY` later for `V-MO-AFTER` of the shell's damage. Damage only: no Crack, no rider, no ground, no call. A burst already due lands while the tower is frozen |
| Fire for Effect | a landing Flare calls the next `V-MO-FFE` shells of the magazine onto it, at no reload; the node's text says so. The Mortar makes the call on its next turn, never from inside the landing, so a frozen Mortar calls when it thaws. **A called shell calls nothing** (R6). A landing Nuke calls nothing |
| Nuke | its weight stays (`V-MO-NUKE`); its Radiation deals `V-MO-RADIATION` to every enemy on the board, as it does today with a smaller number. It must not kill in one shot |
| Splash | the Mortar's blast is the Burst's Splash (R19): the term's text speaks of a shot; the shell texts name Splash where they describe the blast; the Mortar lists Splash among what it applies from the start, beside Heavy. No rule of the blast changes: each shell keeps its own edge share |
| Double Crack | a shell's Crack is doubled: 2 shares, 4 with Deep Crack. The result does not depend on which was owned first (`DeepCrackMechanic` sets an absolute number today) |
| Fusion, Rich Mix | no new rule; they move to Tier IV |
| Lasting Mix | as today |

The magazine still changes only at a firing (`MO/CLAUDE.md`): a called shell is fired from it. `MortarTower` is on
the fan-out debt list: the new rules must not grow it.

**Owns:** `MO/` (after Z1), the Mortar's frame builders. **Base:** Phase 1 (Z1). **Size:** M.

**Tests (harm)**
- A called shell that is a Flare calls nothing; a Flare that lands while the tower is frozen calls only after the
  thaw; the called shells leave the magazine and cost no reload.
- An aftershock deals its share of the shell's damage (points from the test's own shell) and leaves no Crack and no
  ground; Heavy and payload shells have none.
- Crack shares are the same whichever of the two nodes was owned first.

**Verify:** `td.PerformanceHarness` with `only=MORTAR`, `nukes` and `few-mortars`; one `PreviewBoard` render of an
aftershock (draw it small).
**Moment of play** (for W3): a Mortar with Flare and Fire for Effect over a slow column.
