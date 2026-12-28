# 0052. After the outcome the game plays on and the ledger is closed

- Status: Accepted
- Date: 2026-12-19
- Amends: [0045](0045-a-bosss-turn-holds-the-loop.md) (when the end of a level is told)

## Context
The tick that decided a level used to be its last, so a boss's fall, shots in the air and enemies on the lane froze under
the end screen. For them to come to their end, ticks must run on after the outcome. Nothing in those ticks may change
the result, and that must hold for mechanics not written yet. `td.economy` may import only `td.term` and `td.util`
(ADR 0030), so the ledger cannot read an outcome held elsewhere.

## Decision
- **The ledger closes.** `GameEngine` calls `EconomyLedger.close()` in the one method through which a round becomes over,
  once the deciding tick has paid all it owes. Closed, the ledger takes no event, refuses every payment and tells no
  listener. `startEconomy` reopens it, so a load, a retry and a restore do before they rebuild anything.
- **What else counts asks `isClosed()`**: a tower's damage, kills and XP, and a sale, a downgrade or a switch, which are
  refused.
- **Towers stand down**, after a win or a loss: `GameEngine.doTick` calls `Tower.standDown` in place of `Tower.doTick`.
  What a tower has in flight lands, and it starts nothing. A frozen tower (ADR 0043) runs the same method of its kind,
  which was named `standFrozen` until now.
- **Figures shown for the finished level are read on the deciding tick**, before the ledger closes; a statistic that
  only such a reading uses is not stopped itself.
- **The end is told in two steps.** `LoopDriver` tells the EDT at once that the level is decided, and holds the loop until
  the EDT, the one writer of the speed, has set what the rest runs at. That the results are due it tells later: once no
  boss holds the game still (0045), and in a won level once the last death has read and the board is at rest: its light
  settled, and the scene in which its place turns over (`PlaceScene`), if the win brings one, told.
- **What is told of an end is for that game only.** The loop is stopped for a rebuild (0022), and what is still on its way
  to the EDT by then does nothing.

## Consequences
- One fact with one owner: a new source of money, score or lives is covered by going through the ledger.
- A tower's XP asks an economy object whether it counts; the ledger is the books of the level.
- A headless caller that runs to a level's end asks the outcome: `doTick` no longer stands still for it.
- Enemies go on in full, so bosses fight against towers that never answer.

## Rejected
- *An early return in `doTick`*, as it was: everything drawn by ticks freezes at its first moment.
- *A `BooleanSupplier` given to every counter*: a hidden dependency in each constructor, and a new counter forgets it.
- *A new type for the fact in `td.world`*: the ledger cannot import it, so the fact would be held twice.
- *Stopping the sources*, such as the roster's word that an enemy ended: a new source would slip past.
- *Skipping the towers' loop*: a Sniper's bullet and a Burst's cloud land on the tower's own turn.
- *The loop setting the speed itself*: two writers, and the speed the player sees would lag.
- *Pausing a lost game without holding the loop*: at high speed several ticks run before the EDT has paused it.
- *Freezing every tower through `TowerFreezes`*: it shows ice, and it is the enemies' state.
