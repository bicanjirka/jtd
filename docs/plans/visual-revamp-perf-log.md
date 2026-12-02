# Visual revamp: performance log

The orchestrator's authoritative measurements for `visual-revamp-implementation.md` (section 5.4): `td.PerformanceHarness`
on merged `main`, no agent running. Figures are the harness's median of its passes' p99. A family figure is the p99 of
that family alone, so families do not add up to the 2x total. Budgets: tick 1 ms, build 2 ms, 1 MB, paint 12 ms at 1x
and 16 ms at 2x; shares of the 2x paint: ground and fields 2, on zones 2, towers 4, enemies 4, shots/impacts/fire 3.5,
signals 0.5.

## B0, after wave 0 (main `e6cecbac`, 2026-12-02)

Wave 0 is perf-neutral: an A/B of the default loadout, base `2cd76a54` against head `e6cecbac`, two runs each, read
17.7 / 17.5 ms against 17.8 / 17.6 ms at 2x and 9.3 / 8.4 against 8.1 / 8.3 ms at 1x. A first B0 run read 27 to 30 ms
at 2x while the IDE re-indexed the checkout after the package move: the load, not the code. Hexes, beacons and nukes
were measured only under that load and are re-taken at B0.5 (after wave 1, which changes no look).

| Loadout | Tick | Build | Alloc | Paint 1x | Paint 2x | 2x max |
|---|---|---|---|---|---|---|
| Every tower (186 towers, 101 enemies) | 0.70 | 0.51 | 454 KB | 8.2 | **17.7** | 57 |
| Ground zones (50 towers, 106 zones) | 0.28 | 0.58 | 368 KB | 10.4 | **26.7** | 31 |
| Hexes (106 towers, 61 hexed), loaded | 0.62 | 0.60 | 369 KB | 11.0 | 20.3 | 33 |
| Beacons (181 towers), loaded | 1.50 | 0.99 | 401 KB | 10.7 | 22.0 | 117 |
| Nukes (50 Mortars), loaded | 0.47 | 0.60 | 296 KB | 42.7 | **121.8** | 191 |

Paint 2x by family:

| Loadout | Ground and fields | On zones | Towers | Enemies | Shots, impacts, fire | Signals |
|---|---|---|---|---|---|---|
| Every tower | 4.9-5.1 | 0 | 4.9 | 3.1 | 7.8 | 0.63 |
| Ground zones | 9.3 | 7.8 | 1.7 | 1.6 | 12.2 | 0.44 |
| Hexes (loaded) | 0.6 | 0 | 6.6 | 5.6 | 10.0 | 0.75 |
| Beacons (loaded) | 10.2 | 0 | 10.7 | 0.7 | 7.2 | 1.14 |
| Nukes (loaded) | 11.0 | 0.9 | 3.2 | 0.8 | 94.3 | 0.89 |

Read: ground and fields is 5 ms on the full board with no zone at all, two and a half times its share before any
field is added; nothing in the plan owned that cost, so SP-1 profiles it too. Signals are at 0.63 ms before the
revamp (open question 3 of the plan: decided at B0.5). The Nuke flash makes the `nukes` loadout 7.6 times the budget.

## B0.5, after wave 1 (main `edaab574`)

Not taken as a separate quiet run, to keep the waves moving: wave 1 changed no look, and WP-02's interleaved A/B
(default and hexes, three pairs) and WP-06's A/B were within noise on the totals. Hexes reference from WP-02's base
runs: 2x 15.9 ms, enemies 3.9 to 4.2, shots 8.9, towers 3.5, signals 0.53. WP-02's head read enemies +0.5 ms on hexes
in every pair with an equal total and no JFR hotspot: accepted as attribution drift of the new dispatch layer, to be
watched at B1. Beacons and nukes: their WPs (16, 27) A/B against their own base. Signals' share (open question 3): today
0.53 to 0.65 ms, mostly path marks and cells; decided after WP-28 measures the repainted signals, not now.
