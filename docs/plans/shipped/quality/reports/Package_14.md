## Package 14 report: tower.md phase 3 (take the info pane out of `AbstractTower`)

Phase 3 is done in two green commits on branch `worktree-agent-a511fc9647166bbaa`. No test's expected value changed, and nothing in `td.ui` changed. The harness was not run, as you asked. The one cost to watch there: `conditions()` and `progress()` now each run the leaf's whole readout, so a selected Seeker, Sniper or Mortar works out its own conditions twice per frame (item 7).

### 1. Branch and log
Branch `worktree-agent-a511fc9647166bbaa`, base `e73605f7` (reset confirmed, `docs/quality/tower.md` present).
```
5432552a Pay the enum switch debts of the Mortar and the Seeker
4d5c49cf Take the info pane out of AbstractTower
```

### 2. Steps
- **Phase 3: done, as one commit (4d5c49cf).** It moves the leaf hooks into one interface, adds the view, the inspector and its parts, moves the cache, and has `inspect()`, `conditions()`, `progress()` and `applies()` delegate. I did not split it further: the hook interface cannot compile without the parts that call it, so a smaller commit would not stand alone green.
- **Small extra (enumSwitchDefault): done, its own commit (5432552a).** The two default arms were the `listsRow` switches. They went away when `listsRow` became `unlistedRows()`, which returns a `Set` constant (`MortarTower.SHELL_ROWS`, `SeekerTower.MISSILE_ROWS`). The commit only deletes the two debts lines. Neither file grew (item 4).
- Nothing was skipped.

### 3. Debts
- **Deleted from `checkstyle-debts.xml`:** the `enumSwitchDefault` lines for `td/tower/MortarTower.java` and `td/tower/SeekerTower.java`.
- **`checkstyle-imports.xml`, `checkstyle.xml`, `TODO.md` entries:** nothing deleted or lowered.
- **`TODO.md`:** one entry edited, not deleted. The "cache written six ways" entry now points at `TowerInspector.cachedForUpgrades` and `TowerInspector`'s `null`.
- **Lines that remain, and what blocks them:**
  - `AbstractTower`'s `fileLength` (now 1255 lines), `fanOut`, `baseClass` and `protectedField`: phases 4 and 5b.
  - The leaves' `fanOut`: phase 4.8 (trees and catalogues).
  - `MortarTower` and `SplashTower` `fileLength`: phase 4.8 plus the fight state work.

### 4. Classes and interfaces
All new types are in `td.tower` unless noted. Method counts are approximate.

| Type | Job | Size | Handed |
|---|---|---|---|
| `TowerSheetContent` (public interface) | The leaf hooks, one answer per sheet section | 5 methods, 33 lines | implemented by `AbstractTower`, so by every leaf |
| `SheetHeading` (public record) | What the sheet says besides its rows: description, targeting, gives | 22 lines | — |
| `FightReadout` (public record) | The fight's own conditions and progress, with `none()` | 31 lines | — |
| `AttackRows` (public, pure) | The kit a leaf builds its attack rows with: `byHit`, `byField`, `derived`, `dpsLine`, `authored` | 107 lines, 9 methods | base stats, authored stats, the board scale as an `IntSupplier` |
| `SheetRows` (package-private, pure) | Which stat rows a sheet shows at given stats; the node previews use it too | 54 lines, 3 methods | base stats, `AttackRows`, the content |
| `TowerStatParts` (package-private) | What changes each stat now (`of`), givers count, jam (static `jamOf`) | 86 lines | both views, `TowerRoster` |
| `LiveSheet` (package-private) | `conditions(held, procs, shotsBegun)` and `progress(shotsBegun)`; owns the `live` breakdown function the readout gets | 99 lines | both views, content, `SheetRows`, `TowerStatParts` |
| `TowerInspector` (package-private) | `inspect(name, price, kills, damageDealt, waveDamage)`, `applies()`, and the `InspectionCache`/`InspectionBasis` moved unchanged (same key, same reuse, same `null`) | 152 lines, 8 methods | type, both views, content, `SheetRows`, `TowerStatParts`, `TowerExperience`, `WaveAnnouncer` |
| `InspectedStats` (package-private interface) | `stats`, `heldStatuses`, `focusPart`, `givenBy` | 4 methods | — |
| `InspectedUpgrades` (package-private interface) | `upgrades`, `upgradeTree`, `heldNodes`, `mechanics`, `wordsOf` | 5 methods | — |
| `td.tower.aura.BeaconSheet` | The Beacon's heading constant and its applies, as a static function of values | 46 lines | — |

- **Both views** are implemented by one private inner class, `AbstractTower.Inspected`, built once. Each view stands in for a part phase 4 extracts: `InspectedStats` for stat publication, `InspectedUpgrades` for upgrades. The accounting is passed to `inspect` as values per call (phase 4.3 turns those into one snapshot). The tick-confined counters are passed to `LiveSheet` as values.
- **`NodeProgress`** gained a static `ifOwned(upgrades, id, count, of)`. It replaces the base's `countingNode`.
- **No classes deleted.**
- **Hooks gone from the base:** `ownStats` (it had no user), `cadence`, `dealsByField`, `damageType`, `attackRows`, `dpsRow`, `dpsLine`, `derivedRow`, `averageCrit`, `authoredStats`, `liveBreakdown`, `countingNode`, `listsRow`, `description`, `targetingLabel`, `gives`, `ownConditions`, `ownProgress`, `baseApplies`.

**Line counts, before → after:**

| File | Lines | Methods (approx) |
|---|---|---|
| `AbstractTower` | 1564 → 1255 | 157 → 134 |
| `AuraTower` | 600 → 600 | 72 → 74 |
| `CinderTower` | 339 → 343 | 36 → 36 |
| `MortarTower` | 880 → 878 | 92 → 91 |
| `PulseTower` | 378 → 383 | 34 → 34 |
| `SeekerTower` | 574 → 570 | 52 → 50 |
| `SniperTower` | 553 → 568 | 53 → 55 |
| `SplashTower` | 885 → 906 | 92 → 95 (suppressed for length) |

**What remains on `AbstractTower` only to serve the sheet:**
- The `Inspected` inner class (about 48 lines, 9 one-line methods). It stays until phase 4 hands the inspector the real parts.
- `focusPart(stat)`, now private. It sits on the stat-publication job's `focusModifiers` and `baseHitBonuses`, so it moves with phase 4's stat-publication part.
- `StatusLayer` gained a `held` component (see item 7).
- `isPassive()` is no longer read in main code. It stays because `TowerStatCatalogueTest.aPassiveTowersNodesCarryNoProcsOrHitBonuses` reads it, and `AuraTower` still overrides it.

### 5. Tests
None added, deleted or rewritten. `td.fixtures.FakeTower`, which extends `AbstractTower`, now gives the five answers explicitly as a plain physical hit tower with nothing else. This is a fixture change forced by the compiler; no assertion changed.

### 6. Hand-offs
- **Phase 4.1 (one cache holder):** the inspection cache now lives in `TowerInspector.cachedForUpgrades` behind its `volatile InspectionCache cache`, which still uses `null` for "none yet".
- **Phase 4.2 / 4.3:** replace `InspectedUpgrades` and `InspectedStats` with the extracted parts. Replace `TowerInspector.inspect`'s per-call `price, kills, damageDealt, waveDamage` with the accounting snapshot. Then `AbstractTower.Inspected` and `focusPart` go.
- **Phase 4.7 / 5b:** `LiveSheet.conditions(held, procs, shotsBegun)` and `progress(shotsBegun)` take the shot counters as values. A statuses-and-shots part can hand them over instead.
- **Phase 6:** the hook types (`TowerSheetContent`, `AttackRows`, `SheetHeading`, `FightReadout`) are already public, so a leaf can implement them from its own package. `InspectedStats` and `InspectedUpgrades` stay package-private.
- **`isPassive()`:** only a test reads it now. The test could ask for empty `attackRows` instead, or the method could become the content's job. That needs a test edit, which is why I left it.
- **No `td.ui` call expression changed.**

### 7. Surprises, decisions and allocation
- **EDT race fixed.** `inspect()` runs on the EDT (`PanelTowerInfo`) and read the tick thread's live `ActiveTowerStatuses.held()` ArrayList inside `partsOf`. The held statuses are now published inside the existing `StatusLayer` snapshot (one volatile), and the inspector reads them there. This adds one `statuses.held()` list per status change on the tick path (grant, expire, spend, revoke, wave end); the per-tick path is otherwise unchanged.
- **Five hooks instead of eleven.** One interface holds at most five methods, so the eleven hooks are grouped by sheet section, and each leaf states its "none" explicitly rather than inheriting a default. That cost lines in the leaves, which is why the Beacon's words moved to `td.tower.aura.BeaconSheet`; `AuraTower` is exactly 600 again. Leaves with only constant headings hold a static `SheetHeading`.
- **Allocation on `inspect()`:**
  - On a cache hit, before: the stat rows (lists, lines, breakdowns, parts), the jam modifiers, the wave-DPS optional, the givers stream, and 13 `TowerInspection` copies.
  - On a cache hit, after: the same, plus one `SheetHeading` (three refs) per call for Aura (`withGives`), Mortar and Sniper (dynamic targeting). Cinder, Pulse, Seeker and Splash add nothing (constant heading).
  - On a cache miss: unchanged (the basis, `said`, lines, applies, words), plus Aura's `applies` list built in `BeaconSheet`, same as before.
- **Per-frame cost on `conditions()`/`progress()`:** each now calls the leaf's `readout(live)`, which builds both conditions and progress. A selected Seeker builds its nest conditions (including `missileRows`) twice per frame; Sniper and Mortar build their conditions once more in `progress()`. That plus the copies `FightReadout` makes is the extra frame allocation. If the harness shows it, split `readout` back into two methods (that makes six, over the limit).
- **Dispatch added per frame:** a few interface calls through `Inspected` (`stats`, `upgrades`, `heldNodes`, `focusPart` per row, `givenBy` per tower) and `content.heading()`, `attackRows()`, `unlistedRows()`.

### 8. Last `mvn verify`
`mvn -q verify` on 5432552a: exit 0, all tests and Checkstyle passed. The same was true on 4d5c49cf (exit 0) and on the base before any edit. No load fallbacks were needed.


=====NEXT REPORT=====

## Package 14 follow-up: frame allocation back under budget

The frame allocation is back below the 489 KB baseline: `Frame alloc` p99 is now 486 KB on the default loadout. The fix is one new commit, 133dae4b, on top of 5432552a, and `mvn verify` passes on it.

### Commits
`git log --oneline e73605f7..HEAD`:
```
133dae4b Read a tower's live conditions and progress in one pass
5432552a Pay the enum switch debts of the Mortar and the Seeker
4d5c49cf Take the info pane out of AbstractTower
```

### What changed
- **One query for both halves.** `Tower.conditions()` and `Tower.progress()` are gone. `Tower` now has one `FightReadout liveReadout()` (default `FightReadout.none()`), so it drops from 54 to 53 methods.
- **The leaf's readout runs once.** `AbstractTower.liveReadout()` calls `LiveSheet.readout(held, procs, shotsBegun)`. That calls `content.readout(live)` once and builds the whole conditions list and the whole progress list from it; the two builders are now private in `LiveSheet`. The leaves and `TowerSheetContent` are unchanged: still 5 methods, and no hook returned to the base.
- **`FightReadout` no longer copies.** It holds the lists it is handed, and its Javadoc now covers both the leaf's own readout and the tower's whole one.
- **Debts paid alongside:**
  - `checkstyle.xml`: the `Tower` interface limit is lowered from 54 to 53.
  - `TODO.md`: the line saying "`Tower` has 54" now says 53.
- **Not changed:** the `SheetHeading` built per `inspect()` for Aura, Mortar and Sniper is still built per call, since asking once was already enough. No cache was added. The EDT/tick split is unchanged: the inspector still reads only the published snapshots, and `liveReadout()` stays game loop only, as `conditions()` and `progress()` were.

### `td.ui` call expression changed
In `BoardRenderer.liveInspection` (plus its `FightReadout` import):
- Before: `tower.inspect().withConditions(tower.conditions()).withProgress(tower.progress())`
- After: `FightReadout live = tower.liveReadout(); tower.inspect().withConditions(live.conditions()).withProgress(live.progress())`

### Test call expressions changed
Fifteen call sites now read `x.liveReadout().conditions()` or `.progress()`; no assertion or expected value changed. The files are `GameEngineTest` (4), `DevControlsTest` (2), `AuraTowerTest` (1), `MortarTowerTest` (2), `SeekerTowerTest` (2), `SniperTowerTest` (1) and `td.ui.TowerSheetTextTest` (3).

### `Frame alloc` lines

| Loadout | Commit | `Frame alloc` |
|---|---|---|
| default | e73605f7 (base, your figure) | p50 354 KB, p99 489 KB |
| default | 5432552a (your figure) | p50 363 KB, p99 499 KB |
| default | 133dae4b | p50 351 KB, p99 486 KB (passes 486-486), max 914 KB |
| beacons | before (your figure) | 427 KB |
| beacons | 133dae4b, run 1 | p50 316 KB, p99 429 KB (passes 429-429) |
| beacons | 133dae4b, run 2 | p50 315 KB, p99 425 KB (passes 425-425) |

The two beacons runs bracket 427 KB, so I read them as noise around the baseline. All of these lines are in the commit body.

### Last verify
`mvn -q verify` on 133dae4b exited 0, with all tests, Spotless and Checkstyle passing. No load fallbacks were needed.
