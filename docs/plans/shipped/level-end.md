# Plan: the level's end

> **Built** on 2026-12-19, every phase.

Implements [`docs/features/shipped/FEATURE-level-end.md`](../../features/shipped/FEATURE-level-end.md). Written against `59e8c80b2`.
Mockups, 1:1 at 850 × 613: [`level-end/sheet-win.png`](level-end/sheet-win.png),
[`level-end/sheet-loss.png`](level-end/sheet-loss.png), [`level-end/sheet-lifted.png`](level-end/sheet-lifted.png).

## 1. The design in short

1. **Ticks run on after the outcome, and the ledger is closed.** On the deciding tick the engine builds the level's
   result and closes `EconomyLedger`. A closed ledger takes no entry and pays nothing, so every credit, score and life
   path, today's and a later mechanic's, stops in one place. Three more places ask the ledger: a tower's account, a
   tower's XP, and the player's sell and upgrade commands.
2. **The sheet shows a snapshot.** Every figure on the sheet is read once, on the deciding tick, into one immutable
   `LevelResult`. A statistic added later is covered by being read there; nothing after the deciding tick can move it.
3. **Towers stand down after the outcome.** The engine calls `Tower.standDown` in place of `Tower.doTick`: what a tower
   has sent or laid still lands and runs out (`TowerKind.settle`), and it starts nothing. That is the path a frozen
   tower already takes, without the ice.
4. **The loop driver owns the ending.** `LoopDriver` holds the ticks on the deciding tick until the EDT has set the
   ending's speed (pause after a loss, normal speed after a win), tells the EDT at once that the level is decided, and
   tells it later that the results are due: at once after a loss, and after a win once the last death has read and the
   light is at rest. Space asks for the results now.
5. **The presentation says how long a death reads.** Like `TurnLengths` for a standstill (ADR 0045), a new
   `EndingLengths` in `td.ui.enemy` gives the number of ticks, from each Boss's own `BossBody.collapseTicks()`. The
   simulation holds no length and no case per boss.
6. **Statistics live with their owners and travel in the save.** A tower's biggest hit and biggest blast join its
   `TowerAccount`; `TowerRoster` keeps what sold towers did, per type; a new `BossLog` keeps one row per Boss fight;
   `DamageTally` counts true damage beside the mix. All of it is in `GameSave`, so the checkpoint rolls it back.
   `GameSaveText.FORMAT` goes to 23.
7. **The sheet replaces `BoardOverlays`.** A veil and a card painted in `td.ui.hud`, over a board that still goes
   through the frame pipeline. Esc lifts it and brings it back; a "Results" button stays at the top while it is lifted.

```mermaid
flowchart LR
    engine[GameEngine] -->|deciding tick: build| result[LevelResult]
    engine -->|deciding tick: close| ledger[EconomyLedger]
    hits[TowerHits.land] -.asks.-> ledger
    growth[TowerGrowth.earn] -.asks.-> ledger
    commands[sell, upgrade, place] -.asks.-> ledger
    driver[LoopDriver] -->|decided, results due| edt[TowerDefense on the EDT]
    lengths[EndingLengths] -->|ticks to read| driver
    edt -->|reads| result
    edt --> sheet[ResultsOverlay]
```

## 2. Where the request is wrong about the code

| The request says | The code says |
|---|---|
| "Placing, selling and upgrading stay refused." | Only placing and the round commands are refused by the engine (`GameEngine.startPlacing`, `requestNextWave`, `requestSkipWave`, `requestJumpToWave`). Selling and upgrading are refused by the UI alone (`PanelTowerInfo`, `PanelUpgradeTree` through `setLevelEnded`), and only once `TowerDefense.showOutcome` has run, which waits for a standstill. Phase 1 moves the refusal into the domain. |
| "damage mix: the share of physical, magic and true damage" | `DamageTally` and `DamageMix` hold two kinds. True damage is a `Damage.Measure`, not a `DamageType`: it is counted under its type. The mix is also an enemy's input (`DefinedEnemyMob` reads it for its adaptive traits) and a line of the save, so it stays as it is and true damage is counted beside it. Two things deal true damage today, both of the Burst, both magic. |
| A won level: "what moves on: ... shots in flight, zones" | On a win the deciding tick already ends the wave: `GameEngine.settleWave` calls `zones().endWave()` and `towers().endWave()`, which fade the zones and end the towers' fights. Only what `ProjectileRoster` holds may still fly. Nothing to change: shots and zones never lengthen the wait. |
| "a boss's fall to its end (its collapse ...)" | No boss states a collapse length. Each boss frame builder that draws its own fall holds private tick constants (`FALL_TICKS`, `COLLAPSE_TICKS`, `BURST_TICKS`, ...), and `BossFrameBuilder` draws the shared light wave. Phase 0 gives `BossBody` one length. |
| The deciding event of a win is a death. | A win is `RoundState.settled` finding no enemy alive in the last wave. The last enemy may have leaked with lives to spare, the dev panel's skip of the last wave wins with no death (`round.won()` in `applyRequests`), and a Boss that breaks apart is over with its last body. All three get the ordinary beat. |
| "Z: the checkpoint of the last wave sent" from the end screen | `TowerDefense.requestRestartWave` asks for a confirmation even from the end screen; `requestReturnToMenu` does not once the level is over. See decision D9. |
| "statistics ... have to survive the checkpoint, and so the save" | The checkpoint is a `GameSave` in memory (`GameEngine.checkpoint`), so they must be in `GameSave`. The text format matters only to the dev panel's save and load: no save file is tracked, and only `DevSession` and tests use `GameSaveText`. |
| Headless callers "lean on" `doTick` doing nothing once over. | None does. `BenchLane`, `LevelPlay`, `PowerBench`, `RunRecorder`, `HarnessLoadout`, `HarnessPlay` and `PerformanceHarness` all stop on `engine.outcome().isOver()`. One test leans on it: `GameEngineTest.anEndedLevelIgnoresTicksWavesPlacementAndUpgrades`. |

Everything else the request says about today's code holds.

## 3. Nothing counts after the outcome

Every path that pays, scores, costs a life, gives XP, moves a wave, saves or counts, and what stops it.

| What | Path | What stops it after the outcome |
|---|---|---|
| Kill credits and score | `WalkSettlement` → `EconomyLedger.apply(EconomyDelta.kill)` | The closed ledger |
| Leak: lives and score | `WalkSettlement` → `apply(EconomyDelta.leak)` | The closed ledger |
| Bounty bonus | `TowerHits.land` → `apply(EconomyDelta.credits)` | The closed ledger |
| Clear bonus | `GameEngine.settleWave` → `apply(EconomyDelta.clearBonus)` | Paid on the deciding tick, before the ledger closes; `RoundState.settled` returns `this` once over |
| Purchases | `TowerPlacement.build`, `TowerUpgrades.buy`, `buyPath` → `doPay` | `doPay` refuses on a closed ledger, free build or not |
| Sell refund | `TowerRoster.sell` | The sale is refused: it asks the ledger first |
| Downgrade and switch refunds | `TowerUpgrades.downgrade`, `switchTo` | The change is refused: `UpgradeTree.changesAllowed` asks the ledger |
| Dev panel credits and lives | `DevControls` → the ledger | The closed ledger |
| XP | `ExperienceAwarder`, `BeaconTower` (`liftToFloor`, `teachBreakthroughs`), the dev panel, all → `TowerGrowth.earn` | `TowerGrowth.earn` asks the ledger |
| A tower's damage and kills | `TowerHits.land` → `TowerAccounting.credit` | `TowerHits.land` asks the ledger |
| A tower's biggest hit and blast (new) | `TowerHits.land` | The same check |
| Sold towers' totals (new) | `TowerRoster.sell` | The sale is refused |
| A wave starting or moving | `nextWave` needs a ready wave; the three round requests refuse once over | As today |
| Leaked rounds, bonuses paid | `RoundState.settled` returns `this` once over | As today |
| The save and the checkpoint | `save()` is empty unless a wave is ready; the checkpoint is written only in `nextWave` | As today |
| Boss rows (new), the damage mix | `BossLog`, `DamageTally.record` | Not stopped: only the sheet reads them, and the sheet reads the snapshot. The mix stays the enemies' input. A retry restores both from the checkpoint. |
| `EnemyRoster.leaks`, the hit feed | count and show on | Read only by `RoundState.settled`, which is inert; damage numbers are a look |

A mechanic added later is covered when it follows two rules that go into `CLAUDE.md`: money, score and lives go
through `EconomyLedger` (already the rule of `td.economy`), and a figure for the sheet is read into `LevelResult` on the
deciding tick.

## 4. The states of an ending

```mermaid
stateDiagram-v2
    [*] --> Playing
    Playing --> DecidedHeld: deciding tick
    DecidedHeld --> LostPaused: EDT sets pause (loss)
    DecidedHeld --> WonEnding: EDT sets normal speed (win)
    WonEnding --> SheetShown: death has read and light at rest, or Space
    LostPaused --> SheetShown: at once
    SheetShown --> SheetLifted: Esc
    SheetLifted --> SheetShown: Esc or Results
    SheetShown --> Playing: retry, restart, dev load
    SheetLifted --> Playing: retry, restart, dev load
    WonEnding --> Playing: retry, restart, dev load
```

A standstill is not a state of its own: while one is on, the loop is held as in play and no results are told.

| Fact | Owner | How it crosses |
|---|---|---|
| The outcome | game loop (`GameEngine.round`) | `engine.outcome()`, as today |
| The ledger is closed | game loop closes; a load or restore reopens it with the loop stopped | one `volatile boolean` in `EconomyLedger` (an independent scalar) |
| The result | game loop, written once on the deciding tick | one immutable `LevelResult` behind one `volatile`, read through `GameEngine.result()` |
| The ending's progress (the tick the results are due, whether they were told) | game loop (`LoopDriver`) | does not cross; `LoopDriver.forgetEnd()`, also part of `reset()`, clears it on the EDT while the loop is stopped |
| "The EDT has not taken the end yet" | the loop sets it on the deciding tick; the EDT clears it | one `volatile boolean`, cleared by `LoopDriver` itself once the EDT's `decided` reaction has returned or thrown |
| "Results now" | the EDT asks; the next render pulse takes it | one `volatile boolean`, the request shape of ADR 0019; `LoopDriver.skipToResults()` |
| The speed | EDT (`TransportControl`), the one writer as today | `GameLoop.setSpeed` |
| The sheet shown, lifted, its fade | EDT (`ResultsOverlay`) | does not cross |

Each case:

| Case | What happens |
|---|---|
| Win, no standstill | Deciding tick: the loop is held, the EDT is told `decided`, sets normal speed without touching the speed play resumes at, dims the speed buttons. Ticks run at 1x. The results are due at `decidedTick + EndingLengths.readTicks(...)`, and no sooner than the first frame whose light is at rest. |
| Win, the last death stands the game still | The standstill plays as today, the loop held. The death has read when it is over: no beat is added. The results come with the first frame after it whose light is at rest. |
| Win, Space or P before the sheet | `KeyCommand.Act.SKIP_ENDING` → `LoopDriver.skipToResults()`: the standstill is skipped (`PhaseTurn.skip()`) and the next render pulse tells the results. One press. |
| Win, after the sheet | The board plays on at 1x under it. Pause and the speed keys do nothing; the buttons stay dim. |
| Loss | Deciding tick: the loop is held, the EDT is told `decided`, pauses through `TransportControl.setSpeed(PAUSED)`. The results are told with the next frame, unless a standstill is on, then when it is over; Space skips that one though the game is paused (`TransportControl.pausePressed` asks `skipToResults` first). Every speed button and key works. |
| Loss, unpaused | Enemies tick in full. Towers stand down. A Boss killed by a shot in flight plays its fall, and its standstill holds the loop and is skipped with Space as in play. |
| Click on the board | Selects, in every state. The veil has no mouse listener, so a click outside the card reaches the board. |
| Retry (Z), restart level (X), menu (M) | Each goes through `LevelLifecycle.rebuildThen` or `stopLoopThen` as today. The loop is stopped, `LoopDriver.forgetEnd()` clears the ending, `startEconomy` reopens the ledger, `unloadCurrentLevel` clears the result and the counters, the overlay is reset. |
| Dev panel save during the ending or the sheet | Unchanged: `DevSession.save` writes `engine.save().or(engine::checkpoint)`, so it writes the checkpoint, the game as the last wave was sent. Nothing of the epilogue is in it. |
| Dev panel load during the ending or the sheet | `TowerDefense.restoreGame` rebuilds the level: the same teardown as a retry. It plays on at the player's speed, not the one the end set. A load that is refused leaves the ended level, its ending included, as it was. |
| A `decided` or `resultsDue` report that arrives after a rebuild | `LoopDriver` numbers the games: a report carries the number of its game, `forgetEnd()` moves to the next, and a report of another game does nothing. (The order of the event queue already runs every report before the rebuild, which then undoes what it set.) |
| A question open as the level ends | `showDecided` cancels it (`LevelQuestions.cancel`) before it sets the speed: a later Cancel would put the old speed back. A placing begun before the end is cancelled too. |
| Teardown in the ending (window closed, menu) | `LevelLifecycle.stopLoopThen`; a held loop still stops, since a hold only skips ticks. |
| Headless | `doTick` runs past the outcome when called; every headless caller stops at the outcome, and none stands still (ADR 0045). `engine.result()` is there on the deciding tick. |

## 5. Decisions

**D1. The ledger closes; the rule is asked of it.**
Context: the rule must hold for mechanics not written yet, and `td.economy` may import only `td.term` and `td.util`,
so the ledger cannot read a fact held in `td.world` or `td.level`.
Decision: `EconomyLedger.close()` and `isClosed()`. Closed, `apply` changes nothing and fires no listener, and `doPay`
returns `false`. `startEconomy` reopens it, which both a level load and `GameRestorer.restore` call. `TowerHits.land`,
`TowerGrowth.earn`, `TowerRoster.sell` and `UpgradeTree.changesAllowed` ask `isClosed()`; a downgrade, a switch and the
upgrade panel all go by the last one, so the panel offers no change the tower would refuse.
Rejected: a `BooleanSupplier` injected into every counter (a hidden dependency in five constructors); a new type in
`td.world` (the ledger cannot import it, so the fact would be held twice); stopping the sources
(`EnemyRoster.reportEnded` not telling its listeners), which a new source would slip past.
Consequences: one fact, one owner, no new type. A tower's XP asks an economy object whether it counts; the ledger is
"the books" of the level, and its javadoc says so.

**D2. The sheet's figures are a snapshot of the deciding tick.**
Decision: `GameEngine` builds `LevelResult` in the one method through which the round becomes over, before it closes
the ledger. `BossLog` and `DamageTally` are not gated.
Rejected: gating every counter. It is more code, and the request's "figures of the deciding tick" needs the snapshot
anyway.
Consequences: a statistic added later is right by being read in `LevelResults.of`.

**D3. Towers stand down after the outcome, won or lost.**
Decision: `Tower.standDown(int gameTime)`; `ComposedTower` runs `kind.settle(gameTime)` then the method a frozen
tower runs. `TowerKind.standFrozen` is renamed `standDown`, since it now has two callers and one is no
freeze. The engine's three calls on a tower (`beginTick`, `doTick`, `standDown`) become `TowerTurn`, split from
`TowerLifecycle`, which keeps what the roster calls: a sixth method there would break the five-method limit.
`GameEngine.doTick` calls `standDown` in place of `doTick` once the outcome is over.
Rejected: skipping the towers' loop (a Sniper's bullet and a Mortar's shell land in `settle`); marking every tower
frozen through `TowerFreezes` (shows ice, and is the enemies' state).
Consequences: on a win no enemy is alive, so nothing changes there; one rule for both ends.

**D4. The presentation states how long the last death reads.**
Decision: `BossBody.collapseTicks()`, a default method returning the shared light wave's length; a builder whose own
fall moves for longer overrides it from its own constants. `EndingLengths.readTicks(enemies, gameTime)` returns the
longest time any dead, listed Boss body still needs (a body that fell still needs none), and never less than the
ordinary beat, `MomentLength.SLOW`. `LoopDriver` asks once, on the deciding tick, and asks each frame only whether
the light is at rest (`RenderFrame.dark().isSettled()`).
Rejected: a flag in every `RenderFrame` (plumbing through the frame build for a question asked once a level); a
length in the enemy's definition (ADR 0045: how long a showing takes is the presentation's).
Consequences: a boss added later waits the shared wave unless its builder says more. A wrong length is a look: no
test, one live check.

**D5. The EDT stays the one writer of the speed; the loop holds itself until the EDT has taken the end.**
Decision: on the deciding tick `LoopDriver` sets `endUntaken` and holds the loop
(`loop.setHeld(standstill.isOn() || endUntaken)`). The EDT's `decided` handler sets the speed; `LoopDriver` runs it and
clears `endUntaken` after it, even if it throws, so no handler has to remember to.
Rejected: the loop thread calling `GameLoop.setSpeed` (two writers; `TransportControl` and the header would lag);
doing nothing (at super fast speed several ticks run before the EDT pauses a lost game).
Consequences: "pauses on the deciding tick" is exact.

**D6. Statistics live with what they describe, and in the save.**
Decision: `TowerAccount` gains `TowerBests` (biggest hit; biggest blast and how many it caught). `TowerRoster` keeps
its towers as one snapshot, `BuiltTowers`: those standing, those sold, and what those sold before the save it was
restored from did. A sold tower is kept and its account read when the totals (`TowerTotals`, per type: how many, damage,
kills and bests) are asked for. The EDT sells while the loop may be landing that tower's hit, so a total added up in
`sell` could miss it; read late it cannot, and a tower is in one of the two lists, so it counts once. `BossLog` in `td.enemy`,
handed out by `EnemyRoster` (`GameWorld` knows as many types as it may), keeps one `BossRow` per Boss fight. `GameSave` carries all of it; `GameSaveText.FORMAT`
becomes 23, because a format 22 save restored and played to its end would show a part of the level as the whole.
Rejected: one "level statistics" object written from everywhere (a second home for a tower's totals, which the tower
panel would then have to match by care, not by construction); totals frozen in `sell` behind a lock the hit path
would have to take.
Consequences: the sheet's tower figures are sums of the `TowerAccount`s the tower panel shows.

**D7. True damage is counted beside the mix.**
Decision: `DamageTally` holds one `DamageCount`: the damage by type and the true part of each, one snapshot and one
allocation a hit, as before.
`HitLanding` tells `record` whether the landed damage was true. The sheet takes true damage out of its type, so the
three shares sum to the whole. The adaptive traits read the first mix, unchanged.
Rejected: a third `DamageType` (true damage keeps its type by design, see `Damage`); taking true damage out of the
mix the enemies read (a balance change).

**D8. A blast is one event where it is one loop.**
Decision: the two loops that land hits as `HitKind.BLAST` (`MortarImpact.burst`, `BurstBlasts.land`) add up what their
own hits were credited and how many enemies those hurt, and tell `TowerHits.noteBlast(credited, caught)` once they are
through. So the sheet ships with the biggest area hit.
Rejected: `TowerHits.asOneBlast(Runnable)`, a counter open while the blast runs. It would count the procs and discharges a
hit sets off as part of the blast, needs a stack for a blast inside a blast, and stays open when one throws.

**D9. Keys once the level is over.**
Decision: `KeyContext.Level` becomes `NONE, PLAYING, ENDING, WON, LOST` (`ENDING`: won, results not yet told).

| Key | `ENDING` | `WON` | `LOST` |
|---|---|---|---|
| Space, P | results now | nothing | pause and play, as in play |
| D, F, G | nothing | nothing | as in play |
| Esc | nothing | lift or bring back the sheet | lift or bring back the sheet |
| Z | retry the wave, at once | the same | the same |
| M | the menu, at once, as today | the same | the same |
| X (new, `Key.RESTART_LEVEL`) | restart the level | restart the level | restart the level |
| Del, tower keys, digits | nothing | nothing | nothing |
| N, B | as today | as today | as today |

Once the level is over, Z, X and M act at once: nothing is left to lose, and M already does. X is free: the bare
letters in use are Q W E R T Y U (towers), D F G, P, M, Z, N, B; the dev panel's chords need Alt. X sits beside Z.
Both points are the owner's (section 12).

**D10. The sheet is text built from the result, painted on one card.**
Decision: `ResultsSheetText` (no Swing, no AWT, by the import map's `.*Text` rule) turns a `LevelResult` into rows
of strings. `ResultsOverlay` replaces `BoardOverlays`: a layer over the board's whole room that paints the veil around
the card, the card (`ResultsCard`, one `paintComponent`, `HudButton` children for the three buttons) and the "Results"
button. The fade runs on the wall clock from the moment it is shown, read at each repaint; the board's frames already repaint
it. The veil is painted as the four rectangles around the opaque card, about half the board.
Rejected: a `ConfirmPopup`-style popup (it pauses the game and takes the keys); the veil in the frame pipeline (the
request keeps the board's frame free of UI).

**D11. `LevelResult` is values in a new package, built in the engine's package.**
Decision: `td.result` holds the records, with no import of `td.world`, `td.enemy` or `td.save` (it names a tower's
type and reads its bests from `td.tower`), so `td.enemy.BossLog`,
`td.save.GameSave` and `td.ui.hud` may all use them. `td.LevelResults` builds one from `GameWorld` and `RoundState`.
Rejected: `td.world` (`td.save` may not import it); `td.save` (a result is not a save).

One of these passes the test in `docs/adr/README.md`: **ADR 0052, "After the outcome the game plays on and the ledger
is closed"** (D1 to D3: an agent would put the early return back into `doTick`, or stop a source instead of asking
the ledger). The rest stay here.

## 6. Phases

```mermaid
flowchart LR
    P0[0 Collapse lengths] --> P2[2 The ending in the loop]
    P1[1 The engine's rule] --> P2
    P1 --> P3[3 Count and save]
    P3 --> P4[4 The result]
    P2 --> P5[5 The sheet]
    P4 --> P5
    P5 --> P6[6 Wrap-up]
```

| Phase | Size | After | May run beside |
|---|---|---|---|
| 0 Collapse lengths | S | none | 1 |
| 1 The engine's rule | M | none | 0 |
| 2 The ending in the loop | M | 0, 1 | 3, 4 |
| 3 Count and save | L | 1 | 2 |
| 4 The result | M | 3 | 2 |
| 5 The sheet | L | 2, 4 | none |
| 6 Wrap-up | S | 5 | none |

Each phase ends in one commit with `mvn verify` green and the game playable.

### Phase 0: every Boss states how long its collapse reads

- **Scope:** `BossBody.collapseTicks()` and `EndingLengths`. Nothing calls them yet.
- **Files:** `td/ui/enemy/BossBody.java`, `BossFrameBuilder.java`, the boss frame builders that override, new
  `td/ui/enemy/EndingLengths.java`; `checkstyle.xml` and `checkstyle-imports.xml`, which hold `EndingLengths` to the
  rules of a frame builder as they do `TurnLengths`, and exempt `BossBody` from the five methods of a consumer's
  interface as a contract one family fills in whole (`docs/DESIGN.md` §6).
- **Types:**
  - `default int collapseTicks()` on `BossBody`: the length of `BossFrameBuilder`'s shared wave
    (`WAVE_TICKS + SECOND_WAVE_TICKS`), which every Boss gets.
  - A builder overrides it when its own fall still moves or breaks after that: the part before only remains lie and
    fade. It names its own constants, or one of the draw record where the art knows the share. The end of a fall is
    often more than the body breaking: the Citadel's flag goes up after its `COLLAPSE_TICKS`, the Long Winter's frost
    leaves the board in the first half of its thaw. What a Boss leaves for the rounds after it (the Monolith's stones)
    is remains, however it still moves. A Boss the game stands still for states none: it is never asked.
  - `public static int readTicks(Collection<? extends EnemyMob> listed, int gameTime)` in `EndingLengths`: over the
    dead mobs still listed that are a Boss's body, the longest `collapseTicks()` less the ticks since its death; a body
    that fell still (`MobPhase.fellStill`) or whose fight goes on counts nothing; a death not stamped yet died now. The
    result is never under `MomentLength.SLOW.ticks()`, the ordinary beat.
- **Tests:** none. A length is a look.
- **Verification:** `mvn verify`.

### Phase 1: the engine's rule

- **Scope:** the ledger closes, the engine ticks past the outcome, towers stand down, selling and upgrading are
  refused in the domain. `LoopDriver.tick` keeps its early return, so the live game is unchanged.
- **Files:** `td/economy/EconomyLedger.java`, `td/GameEngine.java`, `td/tower/Tower.java`, `ComposedTower.java`,
  `TowerKind.java` and the seven kinds (rename), `TowerHits.java`, `TowerGrowth.java`, `TowerRoster.java`,
  `upgrade/UpgradeTree.java`, `TowerLifecycle.java`, new `TowerTurn.java`,
  `HarnessPlay.java`, `FakeTower` (`src/test/java/td/fixtures`), `td/economy/CLAUDE.md`, root `CLAUDE.md`, new
  `docs/adr/0052-...md`.
- **Types and changes:**
  - `EconomyLedger`: `public void close()`, `public boolean isClosed()`; `apply` and `doPay` as in D1;
    `startEconomy` reopens.
  - `GameEngine.doTick`: no early return. `nextWave` runs only while the level is not over. The towers' loop calls
    `tower.standDown(time)` once the outcome was over at the start of the tick. The javadoc says what the tick does
    after the outcome.
  - `GameEngine`: one private method replaces `logIfOver(before)` and is called wherever the round can become over
    (`settleWave`, and `applyRequests` for the dev skip): when the round has just become over it closes the ledger.
    Phase 4 builds the result in the same method, before the close.
  - `TowerTurn.standDown(int gameTime)`, which `Tower` extends; `TowerKind.standFrozen` → `standDown`.
  - `TowerHits.land`: the block that credits the account and pays the bounty bonus runs only on an open ledger.
  - `TowerGrowth.earn`, `TowerRoster.sell`: return early on a closed ledger. `UpgradeTree.changesAllowed`: false on one,
    which refuses `TowerUpgrades.downgrade` and `switchTo`.
  - `HarnessPlay.alone` ends at the outcome: it was the one headless play that did not ask.
- **Tests:**
  - `EconomyLedgerTest`: a closed ledger takes no entry and refuses a payment, free build or not; `startEconomy`
    reopens it.
  - `GameEngineTest`, replacing `anEndedLevelIgnoresTicksWavesPlacementAndUpgrades`: a lost level with an enemy
    still walking, a tower in reach and a shot in flight is ticked on until that enemy has ended; credits, score,
    lives, the tower's XP, damage and kills, the round, the checkpoint and `save()` are as on the deciding tick; a
    wave request and a placement still do nothing.
  - `GameEngineTest`: a tower starts no shot after the outcome (an enemy in reach keeps its health once what was in
    flight has landed).
  - `TowerRosterTest`: a sale on a closed ledger leaves the tower and pays nothing. The upgrade tests' file: a
    downgrade and a switch on a closed ledger change nothing.
  - `reloadingAnEndedLevelPlaysAgain` gains the assertion that a payment works again; a new test says the same of a
    retried wave, and that its towers are back.
- **Verification:** the tests; then `td.PerformanceHarness` against the base commit, since `TowerHits.land` is on
  the tick's hot path.

### Phase 2: the ending in the loop

- **Scope:** ticks run on in the live game; the win waits and runs at 1x, the loss pauses; Space skips; the keys of
  D9 except X and Esc's toggle. The old plate of `BoardOverlays` still shows, now when the results are due. This phase
  closes the TODO entry "The game freezes in the moment it ends".
- **Files:** `td/LoopDriver.java`, new `td/ShowLengths.java`, `td/TowerDefense.java`,
  `td/TransportControl.java`, `td/KeyContext.java`, `KeyInterpreter.java`, `KeyCommand.java`,
  `KeyCommandRunner.java`, `td/ui/hud/GameScreen.java`, `BoardOverlays.java`, `LevelQuestions.java`, `TODO.md`,
  `docs/adr/0045` and `0052`, which say when the end is told.
- **Types and changes:**
  - `record ShowLengths<F>` in `td`, replacing the `ToDoubleFunction<PhaseTurn.Occasion>` parameter of
    `LoopDriver` (the parameter count stays): `ToDoubleFunction<PhaseTurn.Occasion> standstillSeconds`,
    `IntUnaryOperator endingTicks`, `Predicate<F> lightAtRest`. `TowerDefense` builds it from `TurnLengths.seconds`,
    `EndingLengths.readTicks` and `frame.dark().isSettled()`: in `td` only the window may import `td.ui`, so a class of
    its own for that would need the import map widened.
  - `LoopDriver.Reactions`: `Consumer<LevelOutcome> levelEnded` becomes one nested record,
    `EndReactions(Consumer<LevelOutcome> decided, Runnable resultsDue)`, so the record stays at four components.
  - `LoopDriver.tick`: no early return. `reportRoundChange`, on the round becoming over: sets `endUntaken`, notes
    the tick the results are due (now after a loss or when a standstill is on; `gameTime + endingTicks(gameTime)`
    after a win), and posts `decided`. The hold is set before the tick returns, so no tick follows the deciding one
    until the EDT has answered. An end decided in the render pulse (the dev panel's skip of the last wave, through
    `applyRequests`) holds the loop before that pulse returns too: `render` sets the hold once, after the requests.
  - `LoopDriver.reportResults` replaces `reportEnd`, after the frame is built, so the light it asks about is that of the
    tick it counts: while results are owed, and no standstill is on, and (lost, or the due tick is
    reached and the last frame's light is at rest, or a skip was asked): post `resultsDue`, once.
  - `boolean skipToResults()` (it also calls `PhaseTurn.skip()` and says whether results were owed). `forgetEnd()` clears
    all of it; `reset()` calls it, and a rebuild that put a game in play.
  - `TowerDefense.showOutcome` splits into `showDecided(outcome)` (sets the speed, `syncTransportButtons`, the wave
    preview, `console.setLevelEnded(true)`) and `showResults()` (the old plate for now).
    `syncTransportButtons` enables the speed buttons on a lost level.
  - `TransportControl.runEnding()`: normal speed, shown, without becoming the speed play resumes at;
    `playSpeed()`: that speed, which a retry and a dev panel load of a level that is over play on at.
  - `requestRestartWave` acts at once when the level is over: a question would pause the ending, and its Cancel would put
    a speed back.
  - `KeyContext.Level`, `KeyInterpreter.pressed`, `KeyCommand.Act.SKIP_ENDING`, and in `KeyCommandRunner` a nested
    `EndKeys` record beside `SwitchKeys` (phase 5 adds to it). `KeyCommandRunner` tells `ENDING` from `WON` by a
    `BooleanSupplier` in `EndKeys`: whether the results have come, which is whether the overlay is up
    (`BoardOverlays.areShown`; phase 5 asks `ResultsOverlay`, shown or lifted).
- **Tests:**
  - `LoopDriverTest`, replacing `aLevelThatEndsInABossStandstillIsReportedOnceItIsOverAndOnlyOnce`: the level is
    told decided on the deciding tick and the results once the standstill is over, each once.
  - `LoopDriverTest`: no tick runs between the deciding tick, or a win in the render pulse, and the EDT's answer, nor a
    step asked for, and ticks run on after it, also when the answer fails; an end on its way to the EDT does nothing to a
    game put in play since; a won level's results wait for the
    ticks `ShowLengths` gives and for a frame at rest; asking for the results ends a
    standstill and brings them in the next pulse.
  - `KeyInterpreterTest`, replacing its two "once the level is over" tests: the table of D9 for this phase.
  - `TransportControlTest`: the ending's speed is not the speed a retry plays on at; Space in a lost game whose
    results wait for a standstill skips it and does not unpause.
- **Verification:** the tests. No live pass here.

### Phase 3: count what is not counted, and save it

- **Scope:** the counters of D6, D7 and D8, their place in `GameSave` and the text format. Nothing reads them yet.
- **Files:** `td/tower/TowerAccount.java`, `TowerAccounting.java`, `TowerTally.java`, `TowerHits.java`,
  `TowerRoster.java`, new `td/tower/TowerBests.java`, `TowerTotals.java` and `BuiltTowers.java`, `td/tower/mortar/MortarImpact.java`,
  `td/tower/burst/BurstBlasts.java`, `td/damage/DamageTally.java`, new `td/damage/DamageCount.java`, `td/enemy/HitLanding.java`, new
  `td/enemy/BossLog.java`, `td/enemy/EnemyRoster.java`, `td/enemy/MobFight.java` and `MobTick.java`,
  new `td/result/BossRow.java`, `checkstyle-imports.xml` (the `result` block), `td/save/GameSave.java`,
  `GameSaveText.java`, `td/GameRestorer.java`, `GameEngine.unloadCurrentLevel`, `docs/DESIGN.md` §2.
- **Types:**
  - `record TowerBests(long hit, long blast, int blastCaught)` with `none()`, in damage units. `TowerAccount` and
    `TowerTally` carry one (`TowerTally.withBests`).
  - `TowerHits.land`: a landed `Delivery.HIT` raises the account's biggest hit by `result.credited()`; periodic
    damage never does. `public void noteBlast(long credited, int caught)` as in D8.
  - `record TowerTotals(Map<TowerFactory.Type, Total> byType)`, an `EnumMap` copy, with `none()`, `of(Type)` and
    `plus(Type, TowerTally)`; `Total(int count, long damage, int kills, TowerBests bests)`.
  - `record BuiltTowers(List<Tower> standing, List<Tower> gone, TowerTotals before)` with `TowerTotals sold()` and
    `TowerTotals all()`. `TowerRoster.built()`, `restoreSold(TowerTotals)`; `clear()` empties it. It is replaced whole
    behind one `volatile`: the EDT sells, the game loop reads.
  - `record BossRow(String enemy, End end, int ticks, int score)` in `td.result`, `End { KILLED, GOT_THROUGH,
    STANDING }`. `enemy` is the id the fight began with. `BossLog`: `void note(BossRow row)`,
    `List<BossRow> rows()`, `restore(List<BossRow>)`, `clear()`. `EnemyRoster.bossLog()`, and
    `bossRows(int gameTime)`: the log's rows, then a `STANDING` row for each Boss fight alive on the board.
  - A Boss fight tells the log once (`MobFight` remembers that it has): when the first of its bodies leaks, or when
    the kill that ends it is settled. `ticks` runs from the first body going live to that moment, in game ticks, time
    away from the board included. A hit has no game time, so the kill's row is written where the death is stamped
    with its tick; `GameEngine.settleDeaths(time)` runs before `settleWave`, so the deciding kill's row is in the log
    before the result is built. `score` is what the kill scored (`EnemyWalk.score()`).
  - A Boss another Boss calls with a score of its own is a fight of its own, with its own row.
  - `DamageTally.record(Damage landed, boolean pure)` and `DamageCount count()`, with `mix()` and `pure()`.
  - `GameSave`: `withSold`, `withBosses`; its damage is a `DamageCount`. Text, each line optional:
    `sold <TYPE> <count> <damage> <kills>` with the suffixes below, `boss <enemy> <ticks> <KILLED|GOT_THROUGH> <score>`,
    `truedamage <physical> <magic>`; a `tower` or `sold` line takes the optional words `best=<n>` and
    `blast=<amount>x<caught>`, as `xp+=` is taken today. `FORMAT = 23`.
- **Tests:**
  - The towers' hit tests: the biggest hit is the largest single landed hit and no periodic tick; the hits of
    one blast count as one area hit with its catch, without what they set off; an aftershock is a blast of its own.
  - `TowerRosterTest`: a sold tower's damage, kills and bests are kept under its type, a hit landing as it is sold
    included.
  - `TrueDamageTest`: true damage is in its type's total and in the true count.
  - A `BossLogTest` on mobs built in the test: a Boss killed is one row with its time and score, written as its
    last body dies; one that leaks is one "got through" row though a later body is killed; an ordinary enemy leaves
    none.
  - `GameSaveTextTest`: a save with sold towers, boss rows, bests and true damage reads back equal.
  - `GameEngineTest`: a wave in which a tower is sold and a Boss dies, then `restartWave()`: the whole save is that of
    the checkpoint; a loaded level counts none.
- **Verification:** the tests; `td.PerformanceHarness` against the base commit (`land` again, and `HitLanding`).

### Phase 4: the result

- **Scope:** `LevelResult` and its building on the deciding tick.
- **Files:** new `td/result/*.java`, new `td/LevelResults.java`, `td/GameEngine.java`,
  `td/world/LoadedLevel.java` and `td/LevelBuilder.java` (the starting lives, which nothing kept past the load),
  `checkstyle-imports.xml` (what `result` may import: `td.damage`, `td.economy`, `td.tower`).
- **Types** (wide records get a narrow factory and `withX`, per the code style):
  - `LevelResult`: `won`, `Headline headline`, `List<TypeTotals> towers`, `Optional<BestTower> mvp`,
    `List<BossRow> bosses`, `DamageShares damage`, `HitRecords records`.
  - `Headline(EconomyState left, int startingLives, int wavesHeld, int waves, int cleanRounds)`. Waves held are the
    waves cleared: every wave on a win, the waves before the one in play on a loss. Clean rounds are the held rounds
    not in `RoundState.leaked()`.
  - `TypeTotals(TowerFactory.Type type, int built, int sold, long damage, int kills)`: `built` counts standing and
    sold towers, the totals are theirs together. Types with none built are left out; the order is by damage, most
    first.
  - `BestTower(TowerFactory.Type type, int cellX, int cellY, int tier, long damage, int kills)` (no `Point`: AWT is the
    UI's alone): the standing tower with the most damage, the first built on a tie; none when no standing tower dealt any. The tier is its highest open
    one, which its sprite shows; the tower panel names none.
  - `bosses`: `EnemyRoster.bossRows`, the log's rows, then a `STANDING` row for each Boss fight alive on the board.
  - `HitRecords` names its parts `BestHit(long damage, Type by)` and `BestBlast(long damage, int caught, Type by)`.
  - Every damage figure is in hundredths, as the tower accounts hold it; the sheet shows points.
  - `DamageShares(long physical, long magic, long pure)`, true damage taken out of its type.
  - `HitRecords(Optional<BestHit> hit, Optional<BestBlast> blast)`, each with its amount and tower type, the best
    over standing and sold towers.
  - `static LevelResult of(GameWorld world, RoundState round, int gameTime)` in `td.LevelResults`; a standing Boss's
    time runs to `gameTime`.
  - `GameEngine.result()`: `Optional<LevelResult>` behind one `volatile`, set in phase 1's method before the ledger
    closes, emptied in `unloadCurrentLevel`.
- **Tests:**
  - `LevelResultsTest`: a type's totals are its standing towers' plus its sold ones; the MVP is the standing tower
    with the most damage, never a sold one, none when nothing dealt damage, the first built on a tie; a Boss alive at
    the end is a standing row; waves held and clean rounds on a win and on a loss.
  - `GameEngineTest`: the result is there on the deciding tick and a tower's damage and kills in it are the ones its
    `TowerInspection` shows, built as the tower panel builds it; after ticks past the end both are unchanged.
- **Verification:** the tests.

### Phase 5: the sheet

- **Scope:** the sheet, the veil, Esc, the "Results" button, Restart level and its key.
- **Files:** new `td/ui/hud/ResultsSheetText.java`, `ResultsOverlay.java`, `ResultsCard.java`; `BoardOverlays.java`
  deleted; `GameScreen.java`; `td/key/Key.java`, `td/ui/control/GameKey.java`; `KeyInterpreter.java`,
  `KeyCommand.java`, `KeyCommandRunner.java`; `TowerDefense.java`; `checkstyle-imports.xml` only if a rule rejects an
  import, which is then a design question; `.claude/skills/jtd-run` where it names the overlay.
- **Types and changes:**
  - `ResultsSheetText.of(LevelResult result, String name, LoadedLevel level, OptionalInt lastWaveSent)`: the title, five
    headline pairs, tower rows (name, "×3 (1 sold)", damage in points, kills, share of all towers' damage), the MVP line
    and its place on the board (its cell and the level's lanes, in cells, which the card draws as a small map), boss
    rows (the time and the score of a kill under captions of their own, else "got through" or "still standing" across
    both; a Boss the catalogue does not know goes by its id), the three damage shares (a share of zero is left out), the
    record lines. Kill time is `ticks / TickRate`, as m:ss. Numbers are written as the header (score, credits) and the
    Info pane (damage, kills: `412.9k`) write them, not as the mock does. A Boss list longer than the room folds its
    last line into "+N more"; the room is a parameter.
  - `ResultsOverlay`: `show(ResultsSheetText)`, `toggle()`, `reset()`, `haveCome()`, `onPlayAgain`, `onRestartLevel`,
    `onBackToMenu`. Built once, toggled, per `td/ui/hud/CLAUDE.md`. It covers the board's whole room (`BoardFitLayout`
    lays whatever else the room holds over all of it), not the board's cell: the Labyrinth's and the Last Hour's boards
    are narrower than the card. The board's pulse repaints the board's part of the room, and the card too while it fades
    in.
  - Layout at 1x, from the mock: card 660 × 420 centred, square, `Hud.RAISED` with a `Hud.BORDER_IDLE` line, inset 22.
    Title `Hud.HEADING` bold; headline values `Hud.TITLE` bold over `Hud.CAPTION` labels in five equal cells; section
    captions `Hud.MICRO` bold in `Hud.TEXT_GLOSS`; rows `Hud.BODY` at a pitch of 19; towers in a left column of 332, so
    that the longest Boss name fits beside its time and score, with the MVP under them, a rule, then bosses, damage and
    records in the right column; the buttons centred in a bottom band of 62, with the hint "Esc see the board" at its
    right. A tower's bar is drawn against the largest share, its percentage is of the whole. Tower swatches and bars
    take the towers' identity colours; physical and magic take theirs from `docs/UI.md`; true damage takes the text
    colour.
  - The veil: `Hud.BACKGROUND` at half strength, one constant, flat. Veil and card fade in over `MomentLength.SHORT`.
  - Lifted: no veil, no card, a "Results" `HudButton` with the Esc chip at the top centre of the board's room.
  - `Key.RESTART_LEVEL` (X), `GameKey.RESTART_LEVEL`; `KeyCommand.Act.RESTART_LEVEL` and `TOGGLE_RESULTS`;
    `TowerDefense.restartLevel()` does the restart, and no longer gives the window its opening size and place: the
    player may have made it larger.
  - `TowerDefense.showResults()` hands the result to `GameScreen.showResults`, which builds the text and shows it.
    `installLevel`, `showMenu` and `clearBoardUi`, which every rebuild runs, reset the overlay.
- **Tests:**
  - `KeyInterpreterTest`: Esc and X in each state of D9; X does nothing in play.
  - `ResultsSheetTextTest`: the Boss list folds to its room. Nothing on wording.
- **Verification:** the tests. The previews do not show Swing panels, so the sheet's look waits for the live pass of
  phase 6, in the same session.

### Phase 6: wrap-up

- The docs of section 9, the live pass of section 7, and the moves: the request to `docs/features/shipped/`, this
  plan and its pictures to `docs/plans/shipped/`.

## 7. Live checks, once, after phase 5

One `jtd-run` Driver pass; `text` and `state` before screenshots.

| Check | What no test can assert |
|---|---|
| Win a level at fast speed on a Boss that falls without a standstill, and on one that stands the game still. | That the fall plays to its collapse on screen at 1x, the light returns, the speed buttons dim, and the sheet fades in after; that the chosen `collapseTicks` read right. |
| Space during the fall. | That one press brings the sheet through the real key routing. |
| Win on an ordinary last kill. | That the beat feels like one. |
| Lose with a Boss on the board, then unpause. | That the pause button shows selected, the sheet comes at once, enemies walk off, towers are quiet, the header's figures stand still. |
| Esc, click a tower, read its panel against its row; Esc and "Results". | The Swing wiring of the lift, the click through the veil, and the panel text beside the sheet. |
| Z, X and M from the sheet; a dev panel load with the sheet up. | That each rebuild takes the sheet away and the board is live. |
| One `ssboard` shot of the sheet on the level with the most Bosses, at 1x and at 2x. | Layout, wrapping, the veil's strength on that floor. |
| Paint time at 2x with the sheet up and the board moving. | The harness does not paint Swing overlays; expected about 3 ms for the veil by ADR 0042's measure. |

## 8. Threading and the performance budget

- The game loop gains one `volatile` read per landed hit (`isClosed()`, beside the `retired` read already there) and
  one comparison for the biggest hit. `TowerAccount` is already replaced per hit; it only grows by one reference.
- The frame build is untouched: `EndingLengths` runs once a level, on the deciding tick, on the game-loop thread,
  which also builds the frames, so it may read the roster.
- The result is built once, on the game-loop thread, and published finished.
- Painting: the veil is a flat translucent fill of about half the board, the card is opaque. If the live check finds
  it over the budget at 2x, the veil's fade is the first thing to drop, then the veil under a moving board.
- Selling and buying still run on the EDT. A click that lands inside the deciding tick can pass the ledger's check
  as it closes. It changes no outcome; the existing TODO entry "A command queue would make the simulation a true
  single writer" covers the cure.

## 9. Docs, ADRs and `TODO.md`

| File | Change | Phase |
|---|---|---|
| `docs/adr/0052-...md` | New: after the outcome the game plays on and the ledger is closed | 1 |
| `docs/adr/0052`, `0045` | 0052 amends 0045: the end is told in two steps, and the loop is held between them | 2 |
| `CLAUDE.md` | Under Threading, beside the tick order: after the outcome towers stand down and nothing counts; a figure for the sheet is read into `LevelResult` on the deciding tick | 1, 4 |
| `td/economy/CLAUDE.md` | The closed ledger | 1 |
| `docs/ARCHITECTURE.md` | The tick after the outcome; the ending in the loop; the result's hand-off in the threading table | 2, 4 |
| `docs/DESIGN.md` §2, `checkstyle-imports.xml` | The package `td.result` | 3 |
| `docs/GAMEPLAY.md` | "A level": how it ends and the sheet. Controls: Space, Esc, `x`, `z`, `m` | 2, 5 |
| `docs/UI.md` | The results sheet: veil, card, the "Results" button | 5 |
| `TowerDefense.welcomeText()` | Nothing: it names only the keys no button shows, and X is on the sheet's button | none |
| `TODO.md` | Delete "The game freezes in the moment it ends" | 2 |
| `.claude/skills/jtd-run` | Where the Driver or its notes name the end plate | 5 |

No new `TODO.md` entry is expected: the biggest area hit ships.

## 10. Tests the change makes false

| Test | What becomes of it |
|---|---|
| `GameEngineTest.anEndedLevelIgnoresTicksWavesPlacementAndUpgrades` | Rewritten in phase 1 as the rule's test |
| `LoopDriverTest.aLevelThatEndsInABossStandstillIsReportedOnceItIsOverAndOnlyOnce` | Rewritten in phase 2 for the two reports |
| `KeyInterpreterTest.onceTheLevelIsOverOnlyTheMenuRestartEscapeNumbersAndReadoutsKeysStillWork`, `onceTheLevelIsOverNoTypedKeyBuysOrPlacesAnything` | Rewritten in phase 2 on the states of D9 |
| Tests that build `TowerAccount` or `TowerTally` positionally | Follow the new component in phase 3 |
| Every other `LoopDriverTest` | Its `LoopDriver` takes a `ShowLengths` fake in place of the lambda |

Tests that read `GameSaveText.FORMAT` follow the constant. `FakeTower` gains `standDown`.

## 11. Risks, least sure first

1. **The lost game's epilogue is new ground for the enemies.** Bosses change phase, call, cast and stand the game
   still against towers that never answer, for as long as the player lets it run. Phase 1's test covers the counting,
   not every fight; the live check covers one Boss.
2. **`standDown` for hundreds of ticks.** A freeze lasts seconds; an epilogue may last minutes. Each kind's method
   was read and holds no counter that grows, but the Aerie's brood and the Scorcher's stream are the ones to watch.
3. **A judgment per Boss of where its collapse ends.** Wrong ones show as a sheet that comes over a body still
   breaking, or late. Cheap to fix, one constant each.
4. **A death not yet stamped on the deciding tick** (`Moment.DEATH` is captured on the mob's next tick unless
   `settleDeaths` ran it): `EndingLengths` must treat it as "now", and the Boss row must be written with the right
   tick.
5. **The veil's cost at 2x**, measured only live.

## 12. Answered by the owner, 2026-12-19

1. **Restart level is X, and only once the level is over.** In play the level is restarted through the menu, as today.
2. **Nothing asks once the level is over:** Z, X and M act at once, in `ENDING` too.
3. **The MVP's place is a small map:** the outline of the board with the level's lanes drawn in it and a dot in the
   tower's colour. The mock shows the dot alone; the lanes are to be added. No click on the MVP line.
4. **The finished work stays on its branch**, rebased onto `main`, one commit per phase, until the owner has played it.

Decided in this plan, to overturn if the owner sees it otherwise: the veil at half strength (one constant, judged
live); a tower sold right after it was placed counts as built; kill time is game time, so fast speed does not shorten
it; on a loss "waves held" counts the waves cleared, not the one that was lost; a Boss alive at the end reads "still
standing"; after a win the towers stand down too.
