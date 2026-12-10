# Feature Request: The Scorcher's oil

**Status: implemented** (2026-12-10), its numbers tuned on the tower bench.
Tier II's fork went from 15 to 20 and Hot Flame II to 30.

## Summary

The Scorcher burns **Oil** from a tank instead of running on two timers. The tank's size, how fast the flame uses it
and how fast it refills are tower stats, and the upgrade nodes change those instead of a stream time and a reload. The
player watches the tank as a bar, in the Info pane and at the tower's foot, and every node that makes the flame bigger
or hotter costs something.

## Current state (what exists today)

- The Scorcher streams for 1 s and reloads for 2. Both are stats ("Stream", "Reload"); nodes and free tiers add to
  them. Attack speed shortens the reload alone. In play, only an enemy's jam changes it, downwards.
- A stream started runs its whole time out, into the air when nothing is left in range.
- The Nozzle cluster makes the player pick a wider cone (and a shorter range) or a longer range (and a narrower cone).
- "Fuel" already means what an enemy's Burn still holds ("80 fuel" in Heatstroke's text, the Per stream row).
- The tower gauges (`FEATURE-tower-gauges.md`) reserve a Fill shape for this.

## What this feature adds

**The tank**
- Three stats: **Oil tank** (what it holds), **Oil use** (a second, while it burns) and **Oil refill** (a second, while
  it doesn't). Stream and Reload go.
- It lights only on a full tank with a visible enemy in its cone, which turns at 2 radians a second, burns until the tank is empty, and refills only while it isn't burning.
- It stops as soon as no enemy it may aim at is in range, and keeps the oil it has left.
- Attack speed works on the refill alone, so jam slows it.
- Every wave starts on a full tank.
- The flame stays at full strength to the last drop.

**What the player sees**
- The Info pane shows the tank as a bar with its figures, with the abilities' bars and the magazine, as long as
  the tank is large: the pane's width is the largest tank its tree gives. What the next second drains or refills is
  shaded apart. Its hover says what Oil is.
- The board shows a bar at the tower's foot, one size whatever the tank, under the Board readouts setting. It is hidden while the tank is full
  and no enemy is in range.

**The numbers**

Bare: tank 60, use 40/s, refill 40/s (1.5 s of flame, 1.5 s to refill), Flame 14/s (was 21).

| Tier | Node | Flame | Oil |
|---|---|---|---|
| 0 | Hot Flame | +7 | use +4 |
| 0 | Long Stream | | tank +20, refill +10 |
| I | Singe (free), Core | as before | |
| I | Wide Nozzle: +60° | | use +3 |
| I | Long Nozzle: +1 range | | use +3 |
| II | Free stat | | refill +20 |
| II | Hot Flame II | +16 (was +15) | use +8 |
| II | Soulfire | +13 (was +12) | tank +20, use +12 |
| II | Dragon's Breath | x0.8 (as before) | use -28, refill +140 |
| III | Free stat | +8 | tank +60, refill +20 |
| III | Heatstroke: its Daze is 0.35 s (was 0.5 s) | as before | |
| III | Meltdown | at most +200% | |
| III | Blue Flame, Thermal Shock | as before | |

The Nozzle cluster is gone: a tower may own both, and neither costs range or width.

Out of scope: gauges for other towers.

## Constraints and open risks

- **A bigger tank adds no sustained damage.** It burns longer and refills longer by the same factor; it helps the first
  stream at a pack. So Long Stream and Tier III's free stat add refill too.
- **Use that rose as fast as Flame would make a Flame node nearly worthless**, so it rises much less.
- **Dragon's Breath burns nearly always**, so more use hardly costs it and jam hardly hurts it. Its fixed numbers
  lengthen a bare tower's stream most.

## Decisions made

- ✅ The tank holds **Oil**; "fuel" stays with the enemy's Burn.
- ✅ It **lights on a full tank only** and never refills while it burns.
- ✅ It **stops with no visible enemy in range**.
- ✅ Tier III's free stat is **tank, refill and Flame**: a refill alone helps Soulfire and hardly Dragon's Breath,
  which never waits for one.
- ✅ **Soulfire burns hotter and refills longer, Dragon's Breath burns weaker and hardly stops**: two ways to about the
  same power.
- ✅ The **Nozzle cluster goes**; oil use is each nozzle's price.
- ✅ Meltdown is capped at **+200%**.
- ✅ Dragon's Breath burns **almost always**.
