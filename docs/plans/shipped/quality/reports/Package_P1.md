**P1 is done.** The `beacons` tick p99 is back under budget, and below the before figure from the same session (0.871 and 0.885 ms, against 0.932 and 0.948 at 594fb5d5). It took one bend, which keeps the composed design. The balance sheets are byte-identical and the last `mvn verify` passed.

**1. Branch and log**
Branch `worktree-agent-ae0dd7cfd851cc0ff`, base 61cb0c7a (reset done; `tower.md` and the commit subject checked).
```
aacc4630 Record the beacons tail after composition
7f17f64c Hold a tower's emitter instead of asking its kind on every fold
```

**2. What the tail was made of**
- **Recompute counts:** the needless recomputes did not come back. I put a scratch counter on every publication path in both trees; it was never committed.
  - Stat publications per measured tick were 15.681 at 594fb5d5 and 15.681 at the base: `recalculateStats` 15.156, statuses 0.497, focus 0, jam 0.
  - The tick-phase fan-out (`emissionChanged`) fired 0 times in both.
  - So the rule held and I did not add the recompute test the brief made conditional on it.
- **Which ticks are slow:** the ticks over 1 ms (about 1%) carry 700 to 850 publications each (before 836 on average, base 738). These are tier rises (`earnXp` opening a tier), each republishing all 181 towers, several times in one tick. Every publication folds `emitsBuffs`/`buffFor` over all 181 towers, so each slow tick holds a few squares of the roster.
- **What got dearer:** the cost of one fold, not the number of folds. JFR samples under the publication:
  - 594fb5d5: 736 (self time mostly `AbstractTower.publishStats`, 356, with `emitsBuffs` inlined).
  - Base: 844. `ComposedTower.emitsBuffs` alone took 347 and `BeaconLight.given` took 166.
  - Cause: `ComposedTower.emitsBuffs`/`buffFor` called `made.kind().emitter()`. That call has a different receiver class for each kind, so the compiler stopped inlining the fold.
- **Not GC:** the longest pause was 0.03–0.04 ms in both trees, and tick allocation was not higher at the base (sampled 23.3 GB at the base against 24.2 GB before).

**3. The bend** (7f17f64c)
- **Path:** `ComposedTower` keeps `private final BuffEmitter emitter`, read once in the constructor from `made.kind().emitter()`. `buffFor`, `emitsBuffs` and `xpBonusFor` now call that field. The `TowerKind.emitter()` Javadoc now says it is asked once, as the tower is built; every kind returns `this` or `BuffEmitter.none()`. A comment at the field gives the reason, without numbers.
- **Why it may deviate:** it keeps a reference the kind already hands out, so the one fold the harness shows over budget is one call per tower.
- **Numbers:**

| | Tick p50 (ms) | Tick p99 (ms) | JFR samples under the publication |
|---|---|---|---|
| Before the bend | 0.158 / 0.159 | 1.065 / 1.049 | 844 |
| After the bend (first measurement) | 0.159 / 0.160 | 0.923 / 0.907 | 608 |

Frame build and allocation did not change.

**4. Final harness numbers, same session** (tick p99 / build p99 / alloc p99 / paint p99)

| Loadout | HEAD | 594fb5d5 |
|---|---|---|
| beacons | 0.871 / 0.414 / 425 KB / 6.386 ms (p50 0.154) | 0.932 / 0.428 / 426 KB / 6.579 ms (p50 0.164) |
| beacons | 0.885 / 0.424 / 425 KB / 6.484 ms (p50 0.156) | 0.948 / 0.438 / 424 KB / 6.882 ms (p50 0.164) |
| default | 0.678 / 0.524 / 480 KB / 7.164 ms | 0.702 / 0.522 / 487 KB / 7.035 ms |
| default | 0.651 / 0.522 / 482 KB / 7.198 ms | 0.713 / 0.527 / 491 KB / 7.166 ms |
| zones | 0.255 / 0.517 / 350 KB / 10.431 ms | 0.259 / 0.510 / 352 KB / 10.642 ms |
| zones | 0.251 / 0.516 / 349 KB / 10.605 ms | 0.262 / 0.510 / 353 KB / 10.329 ms |

- No loadout is worse than at the base, and frame allocation is not higher anywhere.
- Zones paint is over its 10 ms budget in both trees, as it was before this package; I did not touch it.

**5. Tests and balance**
- No test was added or changed: the recompute rule was not the cause.
- `balance.sh` ran twice on HEAD's code (7f17f64c plus the doc note). `diff -rq <baseline>/balance <scratch>/bal/balance` printed nothing (exit 0).

**6. What I did not do, and surprises**
- **Second bend dropped:** I tried `BeaconLight.given` without its `Optional` lambda chain. It measured 0.903 / 0.885 against 0.923 / 0.907, which is within noise, and JFR only moved the samples to `KeptAnswer.isFor`. I reverted it rather than bend an unproven path. It is recorded in the `tower.md` note.
- **Not done:** I did not touch the step at phase 4 (`AtomicReference` compare-and-set, accounting objects). With the target met there was nothing to bend, and the counts showed no extra recomputes. The harness and `checkstyle-*` files are untouched, and `TowerPriceWriter` was not run.
- **Noise trap:** the first harness run after a source edit was several times disturbed (paint p99 11–12 ms, tick 1.4–1.5 ms, with pass spread 0.88–1.67). I believe the IDE indexing the edited files caused it, but I did not confirm that. I discarded those runs, using paint as the control, and the reported numbers are from undisturbed runs. Single readings after an edit should be repeated.
- **Docs:** the note "The beacons tail after composition" is at the top of `docs/quality/tower.md`. The handover file was kept current and deleted in aacc4630. The scratch counters and the A/B worktree are removed, and the worktree is clean.
- **Last `mvn verify`** (before aacc4630, after Spotless): exit 0.

Files changed: `src/main/java/td/tower/ComposedTower.java`, `src/main/java/td/tower/TowerKind.java`, `docs/quality/tower.md` (all under ``).