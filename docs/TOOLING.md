# Tooling

The tools around the game: the in-game dev panel, the headless performance harness, logging and releases. The balance pipeline that settles enemies, towers and waves is in [`BALANCE.md`](BALANCE.md).

## Dev panel

The dev panel ships in the jar, hidden behind `Ctrl`+`Shift`+`D` rather than a build flag, to
make manual playtesting cheap. It sets credits and lives, keeps them topped up, spawns any wave
script on any path with a live preview (enemies spawned between waves hold the next wave back until
they are gone), skips, jumps to or restarts waves, steps one tick, shows
the live speed in ticks per second and nudges it by 1 or 5 (0 pauses), kills
or clears the board, saves the game between waves and loads it back (one save per level, in `saves/`), grants XP to, fills the ability bars of or resets the selected tower, lets upgrades ignore their gates,
draws the cell grid with the path's cells shaded and the pointed-at cell's coordinates, and sets the damage
numbers' density and look as typed knobs for the run (`enemy=2 region=5`; `Show` lists them all). Every
control has an `Alt` shortcut.

## Performance harness

`td.PerformanceHarness` fills a level with towers (the one that has the most buildable cells, or a level boss's own),
plays it several times with the same seed, and exits with an error when the 99th-percentile tick or frame build goes
over budget, a frame build allocates too much, or headless painting is too slow at 1x or 2x; the budget is in
`CLAUDE.md`. A play is measured from when its towers have landed: they are placed all at once, which no player can do.
Each figure is the median of the measured passes' p99, printed with their spread. The frames a boss's turn
holds still have rows of their own (Held build, alloc, 1x, 2x), against the same budget.

```bash
mvn -q compile exec:java -Dexec.mainClass=td.PerformanceHarness                           # the budget check
mvn -q compile exec:java -Dexec.mainClass=td.PerformanceHarness -Dexec.args="zones --shares"  # a loadout, with flags
```

**Check the hardware before a run you judge.** Many PCs have fast and slow cores, and the system may put a run in the
background on the slow ones, where every figure reads far too high. So first find out:

- which logical processors are the fast ones (Windows: `EfficiencyClass` from `GetSystemCpuSetInformation`, higher is
  faster; Linux: `lscpu -e`, the MAXMHZ column), and pin the run to them before it starts (PowerShell:
  `[Diagnostics.Process]::GetCurrentProcess().ProcessorAffinity`; Linux: `taskset`), which what it starts inherits;
- that the PC is on mains power and nothing else heavy runs. A build that can't wait goes on the slow cores.
- that the system does not hold the run back to save power. Windows can run one program and all it starts under power
  throttling (the task manager's "efficiency mode") while the rest of the PC is at full speed: every run from that
  shell then reads three to four times slow, pinned or not, on mains power, with nothing else running. To tell, time a
  fixed loop in the shell, call `SetProcessInformation` with `ProcessPowerThrottling` (control mask 1, state mask 0) on
  the shell's own process, and time it again. The setting is not inherited: to time a run from such a shell, start the
  JVM as a process of its own and make that call on its handle as it starts.

The harness times a fixed piece of work against the best this checkout has read (`perf/machine-speed.txt`) and gives no
verdict on a slow machine. That finds a slow run; it doesn't say why, and a first run has nothing to compare with.

The report ends with a `Game:` line, a short figure of how every play ended: ticks, economy, leaks, and each tower's
XP, damage and kills. The same loadout on the same sources prints the same line in every run, so a change that claims
to leave the game alone (a faster tick) proves it by leaving the line as it was. It says nothing of what no play met.

**What the p99 in play leans on.** The harness paints every twentieth tick, about one frame for each sixty a player sees at
normal speed, so work done once (a picture first seen, a ground laid again) falls on many times as large a share of its
frames. For that kind of cost the figure is stricter than play.

What fills the board (one loadout a run; none is every tower type):

| Argument | Loadout |
|---|---|
| `zones` | only the towers that leave ground zones, each with the upgrades that make the most of them |
| `beacons` | Beacons among the towers they light, each Beacon with every node |
| `hexes` | Hexers casting Doom and Backlash among towers that burn and shoot |
| `nukes` | Mortars that fire Barrages and fuse Heavies into Nukes |
| `few-mortars` | the five Mortars a player builds at most, each with every node, among every other tower type: what the Mortar's shots are judged by |
| `only=<TYPE>` | one tower type (a `TowerFactory.Type` name), each with every node |
| `board=<tier>` | every tower type, each with every node up to that tier (1 to 4), against the whole level: what an upgraded board costs apart from one boss's fight |
| `boss=<id>` | a boss's whole fight in the first round that sends it, or the boss alone where no level does, against every tower bought whole up to the lowest tier that lets nothing by; played again while another fits in the pass (the Loadout line's `plays`) |

Flags, with any loadout:

| Flag | What it adds |
|---|---|
| `--shares` | paints each painted frame a third time at 2x, timed family by family (`td.ui.render.PaintFamily`: ground and fields, what stands on zones, towers, enemies, shots with impacts and fire, signals), and reports each family's p99 against its share of the 2x budget (`PerformanceHarness.shareMillis`); the gated paints stay untimed inside |
| `--gate-shares` | as `--shares`, and fails the run on a family over its share |
| `--draws` | paints each painted frame once more at 2x, timed by the kind of draw (a draw record's class, or one of `td.ui.board.BoardStage`), and prints a table for the frames in play and one for the held: each kind's mean over all frames, over the middle fifth and over the slowest 2 %, its own p99, and what filled the twelve slowest frames. `(first sights)` is what pictures painted for the first time took, counted in their kinds too; `(outside the kinds)` is mostly pictures painted ahead in the time a cheap frame leaves |
| `--jfr` | records the measured passes with Flight Recorder to `target/perf.jfr` and prints the top CPU and allocation per phase; for the EDT's stacks, `jfr print --stack-depth 300` |
| `numbers=auto`, `numbers=all` | loads the board with damage numbers in that mode (they are Off otherwise); the report's Loadout line gives the most on screen at once |
| `observe=one`, `observe=all` | keeps one enemy, or every enemy, observed as the dev panel's Observe does, each writing its trace to the log: what a trace costs, never held to the budget |

## Logging

Each run writes its own log file under `logs/jTD-<timestamp>.log`, alongside console output.
The default level is `INFO`; per-tick and per-render detail is at `DEBUG` and is off by
default — raise the root level in `src/main/resources/logback.xml` for a deep-dive session.
Old run logs are pruned on startup. Tests use `src/test/resources/logback-test.xml` and stay
quiet.

## Version and releases

`pom.xml`'s `<version>` is the single source of truth. It is filtered into
`src/main/resources/version.properties` at build time and read back at startup.

Cutting a release: write `docs/releases/v<version>.md`, commit it, tag that commit
`v<version>`, then raise the pom version in the next commit, so everything after the tag builds
as the next version.
