# 0051. A kept ability bar is build state a save keeps

- Status: Retired 2026-12-25: no ability's bar outlives a wave; `td.tower.ability.SpellCooldown` says why a round
  starts afresh
- Date: 2026-12-18
- Amends: [0021](0021-a-wave-starts-from-its-save.md)

## Context
An ability's bar lives with the mechanic that brought it, and every wave renews the mechanics, so every bar starts the
wave at one unit (0021: every wave starts with every tower ready). The Aerie's Tier IV spells charge by freezes and
cost a whole bar: started over each wave, the bar would rarely fill in the waves where a spell matters, and the player
watches it fill over several waves and plans around it. A charge that outlives a wave but not a save would make a
loaded game differ from the played one (0021), as an unsaved magazine would have (0024).

## Decision
- **An ability may keep its bar** (`Ability.keptBetweenWaves`). A kept bar starts empty when its node is bought, gets
  no unit at a wave's start, and a renewed mechanic takes it over as it stands (`OwnedMechanics.renew`).
- **The save keeps it with the tower** (`TowerTally.charges`, the `charge=` word of a tower line, in units written out
  exactly), one figure for each kept bar in the order bought. A load puts each back after the tower's nodes are
  bought. The save knows no tower kind: it holds what the bars hold.
- A bar whose ability is not kept is fight state as before.
- Amends 0021: what builds up during a wave ends at the wave's end, is a player choice the save keeps, or is a kept
  bar, which the save keeps as the tower's charge.
- **A switch to another kept ability empties the bar** (the owner's decision, 2026-12-18): the charge belongs to the
  ability that earned it, and the node or cluster that switches it promises no charge carried over.

## Consequences
- A save still replays tick for tick: the charge a wave starts with is in it.
- Selling the node that brought a kept bar loses the charge, and so does a cluster switch to another kept ability.
- A later ability whose bar the player plans around across waves is kept by one word in its content.

## Rejected
- *Start the bar over each wave, as every other ability*: a spell costing a whole bar would hardly ever cast.
- *Keep it between waves but not in the save*: a loaded game would start the wave with less than the saved one had.
- *A save line for the Aerie* (as the Mortar's `magazine` line): the save would learn a tower kind for one number the
  bars already hold.
