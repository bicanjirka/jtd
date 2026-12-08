# 0035. Tier IV is an empty tier; the save format stays

- Status: Retired 2026-12-08: a temporary state; `UpgradeTree.lastGivingTier` holds the rule,
  and the save format followed [0023](0023-saves-load-only-in-their-own-format.md)
- Date: 2026-12-02

## Context
The tower visual revamp gives every tower a fifth look, Tier IV, worn from 500 XP. Its upgrade nodes are a later
feature. A tower's tier is an index into its tree's tiers, derived from its XP and never saved (`TowerTally.xp`). A
tier that gives nothing has no node of its own (ADR 0028). Everything that reacts to a tier opening (stats
recalculated, procs re-armed, mechanics granted, Breakthrough's lesson, the balance bench's raised builds and gate
proposals) was written for trees whose every tier gives or sells something.

## Decision
- Every tree gains a fifth tier gated at 500 XP that gives nothing and holds no node. `UpgradeTree.lastGivingTier()`
  is the highest tier that gives or holds a node; a tier above it changes nothing the tower holds or may buy.
- The save format stays. ADR 0023 raises it when a node moves, goes or is re-gated; none does, so an old save's tower
  with 500 XP comes back the same tower, wearing Tier IV.
- Opening a tier above the last giving one recalculates no stats and re-arms no shot (`UpgradeTree.tiersHeld`), but
  its rise is still stamped, so the board shows it.
- Breakthrough teaches only for a tier up to the last giving one. A tier that holds nodes counts though it gives
  nothing itself, so a tree whose tiers are all bought (the Obelisk's) teaches as before.
- The balance bench raises builds only to the last giving tier, and the gate proposal judges only the gates up to
  it; a higher gate is carried through unchanged and shown.

## Consequences
- Giving Tier IV its nodes later needs no change to the rules above: `lastGivingTier` moves up with them, and the
  bench and the proposal follow. Re-gating Tier IV then raises the save format, as any re-gate does.
- The panel shows a fifth band, locked until 500 XP, with an empty row.

## Rejected
- *Raising the save format*: costs every player their saves for no difference in what loads.
- *A placeholder Tier IV node*: a node that says nothing on the panel (ADR 0028).
- *Benching builds at Tier IV*: doubles the full-build rows for numbers equal to Tier III's.
- *Breakthrough only for a tier that gives*: a tier whose upgrades are all bought gives nothing of its own, so the
  Obelisk would stop teaching.
