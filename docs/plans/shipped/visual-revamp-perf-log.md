# Visual revamp: performance log

The orchestrator's authoritative measurements for `visual-revamp-implementation.md` (section 5.4): `td.PerformanceHarness`
on merged `main`, no agent running. Figures are the harness's median of its passes' p99. A family figure is the p99 of
that family alone, so families do not add up to the 2x total. Budgets: tick 1 ms, build 2 ms, 1 MB, paint 12 ms at 1x
and 16 ms at 2x; shares of the 2x paint: ground and fields 2, on zones 1.5 (2 before plan A3), towers 4, enemies 4, shots/impacts/fire 3.5,
signals 1 (0.5 before plan A3).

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

## B1, after waves 2 and 3 in part (main `92356df8`, 2026-12-02, calm)

Taken with no agent running, one run per loadout, on the shortened harness (`92356df8`: the family pass only with
`--shares`, a paint sample every 20th frame). The whole suite took 6 minutes (default 81 s, zones 36, hexes 42,
beacons 76, nukes 114); with `--shares` a run is about 30% longer. A second run of default and zones, with shares,
read 11.8 against 13.9 ms and 17.3 against 16.9 ms at 2x.

| Loadout | Tick | Build | Alloc | Paint 1x | Paint 2x | 2x max |
|---|---|---|---|---|---|---|
| Every tower (186 towers, 101 enemies) | 0.74 | 0.50 | 467 KB | 6.2 | 13.9 | 36 |
| Ground zones (50 towers, 106 zones) | 0.28 | 0.66 | 389 KB | 6.3 | **16.9** | 19 |
| Hexes (106 towers, 61 hexed) | 0.45 | 0.33 | 370 KB | 6.7 | 11.8 | 21 |
| Beacons (181 towers) | 0.89 | 0.38 | 399 KB | 4.2 | 9.4 | 36 |
| Nukes (50 Mortars) | 0.25 | 0.33 | 325 KB | **26.4** | **81.7** | 104 |

Paint 2x by family (the `--shares` runs):

| Loadout | Ground and fields | On zones | Towers | Enemies | Shots, impacts, fire | Signals |
|---|---|---|---|---|---|---|
| Every tower | 2.66 | 0 | 4.99 | 2.90 | 1.97 | 0.63 |
| Ground zones | **13.89** | 0.40 | 1.74 | 1.33 | 3.00 | 0.45 |

Read: every tower is inside the 16 ms gate (B0 17.7, now that the board read under load is gone and WP-20/23/24 are in).
Zones are over by 0.9 ms, all of it the zone fill in ground and fields; WP-24b (union of discs, kept per cluster)
owns it. The Nuke flash still makes `nukes` five times the budget (WP-12/27). The zones and nukes loadouts allocate
11 MB in their worst frame build, at p99 well inside: a patch buffer made fresh, to look at with WP-24b.

## B2, after wave 4 (main `8c42a616`, 2026-12-02, calm)

Every tower family is a work now (WP-10 to WP-16), with the belt, the abilities, the signals and the zones' paint work
(WP-21, 22, 28, 24b) in. No agent ran. Every run with `--shares` (the 1x and 2x gates still judge the untimed paints);
the suite took 14 minutes for eleven loadouts. Shares as amended (plan A3: signals 1.0, on zones 1.5).

| Loadout | Tick | Build | Alloc | Paint 1x | Paint 2x | 2x max |
|---|---|---|---|---|---|---|
| Every tower (186 towers, 101 enemies) | 0.70 | 0.56 | 578 KB | 6.9 | 13.4 | 33 |
| Ground zones (50 towers, 106 zones) | 0.28 | 0.39 | 426 KB | 5.1 | 9.4 | 19 |
| Hexes (106 towers, 61 hexed) | 0.43 | 0.40 | 467 KB | 6.5 | 11.8 | 20 |
| Beacons (181 towers) | 0.89 | 0.53 | 591 KB | 6.1 | 13.5 | 76 |
| Nukes (50 Mortars) | 0.25 | 0.35 | 413 KB | **27.0** | **81.7** | 151 |
| Only Sniper (51) | 0.18 | 0.28 | 347 KB | 3.6 | 5.8 | 14 |
| Only Burst (53) | 0.21 | 0.29 | 384 KB | 10.3 | **21.2** | 35 |
| Only Mortar (50) | 0.37 | 0.39 | 529 KB | 7.3 | **21.5** | 25 |
| Only Scorcher (52) | 0.55 | 0.31 | 463 KB | 5.0 | 8.6 | 17 |
| Only Aerie (52) | 0.76 | 0.41 | 577 KB | 5.7 | 9.3 | 13 |
| Only Obelisk (53) | 0.39 | 0.58 | 482 KB | 10.7 | **24.9** | 36 |

Paint 2x by family (over its share in bold):

| Loadout | Ground and fields (2.0) | On zones (1.5) | Towers (4.0) | Enemies (4.0) | Shots (3.5) | Signals (1.0) |
|---|---|---|---|---|---|---|
| Every tower | **2.69** | 0 | **6.33** | 3.65 | 1.82 | **1.04** |
| Ground zones | **2.50** | 0.38 | 2.52 | 2.87 | 3.02 | 0.69 |
| Hexes | 0.47 | 0 | **4.07** | **4.88** | 2.65 | 0.79 |
| Beacons | **2.36** | 0 | **7.80** | 1.03 | 2.10 | 0.92 |
| Only Sniper | 0.43 | 0 | 3.32 | 2.02 | 0.51 | 0.60 |
| Only Burst | 0.55 | 0 | 2.31 | 0.61 | **18.26** | 0.55 |
| Only Mortar | **2.41** | 0.32 | 2.33 | 2.06 | **14.16** | 0.58 |
| Only Scorcher | 0.45 | 0 | 1.94 | **4.62** | 2.24 | 0.63 |
| Only Aerie | 1.34 | 0 | 3.01 | **4.77** | 0.50 | 0.68 |
| Only Obelisk | **22.82** | 0.01 | 1.97 | 0.78 | 0.70 | 0.61 |

Read:
- The 16 ms gate holds on the full board, zones, hexes, beacons and five single-tower boards. Zones fell from 16.9
  (B1) to 9.4 (WP-24b). Four loadouts are over, each from one family: the Nuke flash (nukes), the Burst's shots
  (18.3), the Mortar's shots (14.2) and the Obelisk's Sundial shadow (ground and fields 22.8; a `--jfr` of WP-24b puts
  88% of that paint in `ObeliskGroundArt.sundial`, live gradient wedges).
- The busy-machine doubts of wave 4 are settled: towers is within 4.0 on every single-tower board, so WP-10, 12, 14
  and 15 stand. The Beacon is the one real tower over (beacons 7.8, and it lifts the full board to 6.3).
- Enemies sit at 4.6 to 4.9 on hexes, Scorcher and Aerie boards (hex auras, heat coats, many enemies alive).

## B3, the revamp complete (main `9899720e`, 2026-12-03, calm)

Every work package is in: waves 5 (the Nuke, the moments and birds, the Doom's bite), the shots and ground perf work
(WP-26b), the Beacon trim and the kept tower-shadow layer (WP-16b, WP-16c), the closing polish (WP-40e, WP-40t) and the
clean-up (WP-41). No agent ran. Every run with `--shares`; eleven loadouts in 11 minutes.

| Loadout | Tick | Build | Alloc | Paint 1x | Paint 2x | 2x at B2 | 2x max |
|---|---|---|---|---|---|---|---|
| Every tower | 0.69 | 0.56 | 565 KB | 5.7 | 11.4 | 13.4 | 36 |
| Ground zones | 0.28 | 0.41 | 427 KB | 4.3 | 8.5 | 9.4 | 19 |
| Hexes | 0.45 | 0.41 | 471 KB | 5.3 | 9.2 | 11.8 | 26 |
| Beacons | 0.87 | 0.50 | 590 KB | 4.1 | 9.2 | 13.5 | 31 |
| Nukes | 0.24 | 0.35 | 412 KB | 4.4 | 13.7 | 81.7 | 16 |
| Only Sniper | 0.19 | 0.29 | 354 KB | 3.7 | 5.1 | 5.8 | 16 |
| Only Burst | 0.19 | 0.28 | 355 KB | 4.0 | 10.2 | 21.2 | 20 |
| Only Mortar | 0.36 | 0.39 | 530 KB | 3.8 | 8.6 | 21.5 | 18 |
| Only Scorcher | 0.54 | 0.31 | 468 KB | 4.7 | 7.7 | 8.6 | 20 |
| Only Aerie | 0.78 | 0.44 | 571 KB | 5.8 | 9.0 | 9.3 | 15 |
| Only Obelisk | 0.37 | 0.30 | 408 KB | 3.2 | 7.1 | 24.9 | 22 |

Every gate holds on every loadout: tick ≤ 1, build ≤ 2, alloc ≤ 1 MB, paint ≤ 12 at 1x and ≤ 16 at 2x.

Paint 2x by family, the ones over their share in bold:

| Loadout | Ground and fields (2.0) | On zones (1.5) | Towers (4.0) | Enemies (4.0) | Shots (3.5) | Signals (1.0) |
|---|---|---|---|---|---|---|
| Every tower | **2.66** | 0 | 3.41 | 3.85 | 1.74 | **1.02** |
| Ground zones | **2.49** | 0.36 | 1.19 | 2.12 | 3.09 | 0.67 |
| Hexes | 0.46 | 0 | 2.26 | 3.43 | 2.88 | 0.81 |
| Beacons | **2.35** | 0 | 3.51 | 1.07 | 2.05 | 0.90 |
| Nukes | 1.89 | 0.06 | 1.24 | 0.95 | **9.67** | 0.68 |
| Only Sniper | 0.41 | 0 | 2.10 | 2.01 | 0.52 | 0.57 |
| Only Burst | 0.48 | 0 | 1.31 | 0.58 | **6.76** | 0.52 |
| Only Mortar | **2.18** | 0.29 | 1.16 | 1.61 | **4.81** | 0.55 |
| Only Scorcher | 0.42 | 0 | 0.91 | **4.06** | 2.27 | 0.61 |
| Only Aerie | 1.42 | 0 | 1.73 | **4.86** | 0.50 | 0.70 |
| Only Obelisk | **4.82** | 0.01 | 1.01 | 0.74 | 0.62 | 0.56 |

Read:
- The revamp closes inside the budget: the largest 2x paint is the Nukes board's 13.7 ms. Towers are within their
  share on every board now (the Beacon's 7.8 at B2 is 3.5: the shadow box, the baked glows, the kept shadow layer).
- Shares over, none of them a gate: the Nuke's own fire on its board; the shock's crawling arcs on the Burst's
  (three live strokes a shocked enemy); the Mortar's shells and blasts; heat coats and many enemies on the Scorcher's
  and Aerie's boards; and ground and fields about half a millisecond over wherever zones or a crowded floor lie, the
  Obelisk's board most (the board's own ground and path marks, its zone patches). Kept as the TODO entry's work.
- `--gate-shares` stays opt-in: with these overs it would fail the harness on looks the owner approved, while every
  real gate holds.
- The 2x max of 16-36 ms is a first sight on most loadouts (the first frame of a pass draws its pictures); the
  first-sight allowance spreads that work, and no p99 shows it.

## B4, after the code review's fixes (main `4eef1d0b`, 2026-12-03, calm)

The review's fixes moved kept pictures from shared statics into one store per painter (ADR 0038). No agent ran. Every
run with `--shares`.

| Loadout | Tick | Build | Alloc | Paint 1x | Paint 2x | 2x at B3 |
|---|---|---|---|---|---|---|
| Every tower | 0.69 | 0.57 | 589 KB | 5.8 | 11.8 | 11.4 |
| Ground zones | 0.27 | 0.38 | 445 KB | 4.6 | 8.0 | 8.5 |
| Hexes | 0.45 | 0.40 | 481 KB | 5.1 | 9.4 | 9.2 |
| Beacons | 0.92 | 0.54 | 619 KB | 4.9 | 10.1 | 9.2 |
| Nukes | 0.24 | 0.36 | 433 KB | 4.4 | 13.3 | 13.7 |
| Only Sniper | 0.20 | 0.29 | 352 KB | 3.4 | 5.8 | 5.1 |
| Only Burst | 0.19 | 0.27 | 310 KB | 3.9 | 9.7 | 10.2 |
| Only Mortar | 0.37 | 0.39 | 544 KB | 4.0 | 8.9 | 8.6 |
| Only Scorcher | 0.55 | 0.33 | 470 KB | 4.8 | 8.8 | 7.7 |
| Only Aerie | 0.76 | 0.41 | 570 KB | 5.6 | 9.3 | 9.0 |
| Only Obelisk | 0.37 | 0.30 | 410 KB | 3.1 | 7.0 | 7.1 |

Every gate holds on every loadout. Frame allocation rose 8-29 KB, the pose and life copies.

Read:
- The whole paint is unchanged: an A/B against `10ea80d0` back to back gave Beacons 2x 10.2 vs 9.6 and Aerie 9.2 vs
  9.6, the 2x max lower on both.
- The family figures rose where first sight matters (Beacons towers 3.96 to 5.08, Aerie enemies 4.83 to 6.15 in the
  same A/B): the family-timed painter now keeps its own pictures and pays its own first sight, where before it found
  the whole painter's. They read stricter, not slower; the TODO entry's figures are these.
