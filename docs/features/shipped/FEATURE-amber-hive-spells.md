# Feature Request: The Amber Hive's own spells

Status: implemented, its sounds kept by the owner.

## Summary

The Amber Hive gives the player spells of its own, as The Rift does with Morale and the Breach, and different ones in its two acts: the player
is the village's beekeeper, who guards the hive with its own amber and honey while the city lies siege to it, and turns the village's bowmen and
its pond against the brood once it swarms.

## Current state (before this)

- A level had one set of spells for all its rounds; only The Rift had any.
- The Amber Hive was played in two acts, each with its own lanes and rounds, and with no spell of the level's.
- An enemy could be taken off the board and brought back by the Breach alone.

## What this feature adds

| Act | Key | Spell | What it does |
|---|---|---|---|
| Siege | 1 | **Amber** | A lump on a lane that sticks to whoever touches it, for life: a little slower, every slow on it stronger, less Agility and Resilience. It falls where its carrier dies, or steps off the board as the Grandmaster does, and sticks to the next, without end; it lies until the round is won. |
| Siege | 2 | **Honey Wall** | A wall of honey comes down the whole comb and drags every enemy in it straight down to the lowest road below, past whole turns of the spiral. Bosses stay. |
| Swarming | 1 | **Archers** | Bowmen take their post on a building of the village for a while and shoot at two enemies at a time, their arrows flying in an arc. |
| Swarming | 2 | **Pond Splash** | The pond leaps over its banks: everyone round it is Wet, so that a freeze lasts twice as long, a flier is reached by every ground, and neither a Heal nor a Hivemind helps it; all are dazed, and as the water runs back it drags them into the pond, from where they walk back to where they stood. |

The rules and the numbers are in `docs/GAMEPLAY.md`, "The Amber Hive gives Amber"; why each number is what it is, in `docs/TUNING.md`, "The Amber Hive's spells".

## Decisions made

- The Honey Wall may help the enemy on: it skips path, and that is its price. The player chooses the moment.
- The Honey Wall takes the whole comb and is not aimed.
- The Archers stay for a set time, not for the round.
- Key 1 has a stock that a won round fills, one stock through both acts; key 2 is cast once a round and opens as the second spells of The Rift do.
- Wet does three things: the freeze, the fliers and the scent. Of the ideas offered these were chosen; none makes a wet enemy take more damage.
- The Amber Hive's Hornets fly, so that the splash has whom to bring down. Hornets elsewhere do not.
- After the first weighing the amber's slow became a small one that strengthens every other, so it works with the towers that slow, and the splash got its slow (2026-12-29).
- The amber stays through a cleanse, and through the death of any number of carriers. It lies until the round is won, no longer 5 s, and the Grandmaster drops it as he steps off (2026-12-29).

## Open questions

- Whether the numbers hold in play: `PlayCheck` has not played The Amber Hive (`TODO.md`, "The Amber Hive's rounds wait for the long play").
