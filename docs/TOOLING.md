# Tooling

The tools around the game: the in-game dev panel, the headless performance harness, logging and releases. The balance pipeline that settles enemies, towers and waves is in [`BALANCE.md`](BALANCE.md).

## Dev panel

The dev panel ships in the jar, behind the settings' Developer tools switch and `Ctrl`+`Shift`+`D` rather than a build flag, to
make manual playtesting cheap. It stands in the column left of the board, where the wave panel edits and replays the rounds. It sets credits and lives, makes building free or lives endless, spawns any wave
script on any path with a live preview (enemies spawned between waves hold the next wave back until
they are gone), restarts the level, steps one tick, shows
the live speed in ticks per second and nudges it by 1 or 5 (0 pauses), kills
or clears the board, sets the health of new enemies in percent, grants XP to, fills the ability bars of or resets the selected
tower, puts a buff or debuff on it or an effect on the selected enemy, heals, kills or removes that enemy, writes to the log all
that happens to an enemy it observes (Observe), lets upgrades ignore their gates, has
every tower cast its player's spell itself at its own aim or leaves the spells to the player ("Spells cast themselves"),
has the player's spells ready again at once ("No cooldown"): the towers' without their cooldowns, and a level's own
without end, before the round that opens it too, its tile showing ∞ while the stock underneath stays as it was,
and draws the cell grid with the path's cells shaded and the pointed-at cell's coordinates. Its Sound section, hidden until
"Sound…" at the foot or one of its own keys shows it, plays any
sound by its name, under the rules the game's own sounds obey; lists the last sounds, the newest first, each with whether it
played or why not; counts the blocks that came too late, each a gap one could hear; and with `Reload` reads the files of every
sound loaded so far again, so a take changed in the folder of `jtd.sound.folder` (below) is heard without a build. Every
control has an `Alt` shortcut.

## Performance harness

`td.PerformanceHarness` builds the board a strong player ends a level with, two towers of every type with every node
the two can have between them, plays the last rounds of The Coil ([`BALANCE.md`](BALANCE.md), "The bench level") against it several times
with the same seed, and judges ticks, frame builds and headless paints by the budget in `CLAUDE.md`. A play is measured
from when its towers have landed: they are placed all at once, which no player can do. The figure beside a limit is the
p50 of every sample or the median of the measured passes' p99, printed with their spread. "Frame build" and "Frame alloc"
are of a whole render pulse (`RenderPulse`): the frame, the sound scene, and what the world notes before them. "Sound scene"
and "Scene alloc" are the time and the bytes of the sound scene alone, of the frames in play: it is built once more right
after the pulse, outside the pulse's own figures. It then runs on warm caches, so both runs of a comparison read its time a
little low. The two have no limit and are compared with the base like the others; beside a base stored before a row
existed, the row says that the base has no such figure, and is not judged. The frames a
boss's turn holds still have rows of their own (Held), against the same budget. "Panel pulse" is what one render pulse has the EDT do for the
side panels (the Upgrades panel's states, the Info pane's sheet and its layout), "Panel paint" the paint of both whole, which
the game does only where something changed; a tower of each type and then an enemy is selected in turn. The click that
selects is not timed. A pulse comes every six ticks, as often as at super-fast speed, and a pass holds too few of the
slowest for a p99 of its own: the panels' p99 is that of every pulse of the run. No player casts there: each tower
casts its player's spell itself, as in the balance tools (`GameEngine.housePlayed`).

### Which run when

Every run is `mvn -q compile exec:java -Dexec.mainClass=td.PerformanceHarness -Dexec.args="..."` with:

| Arguments | What it plays | Time | When |
|---|---|---|---|
| `--store` | the short run, kept as the base of this checkout | 35 s | once, on unchanged code, before the first change |
| none | the short run: 2x paint only, three passes; printed beside the base | 35 s | after every change to per-tick, per-frame, side-panel or painting code |
| `pick=<node id>` | the same, the first tower of that type taking the node | 35 s | when the run names what you changed as "Not on this board"; store a base with the same `pick=` |
| `boss=<id>` | that boss's fight, at the same length | 30 s to 2 min | when you changed that boss, its spells or what its fight paints |
| `only=<TYPE>`, `zones`, `hexes`, `nukes`, `beacons` | a tower on every cell, most of one kind; never judged | 1 to 2 min | to learn what a look costs in a crowd: report it, don't tune to it |
| `enemies` | every enemy body but a boss's at every rank it has, far more on the board at once than a round sends, against two of every tower at tier 0; never judged | 2 to 4 min (estimate) | to learn what enemy bodies cost in a crowd (more stride poses, more body variants): read its `Enemy bodies kept` line beside the times |
| `--full` | the same board and rounds at 1x and 2x, five long passes | 2.5 min | once a feature, in the background, before its last commit; and when a short run says `CLOSE` |
| `rounds=all` | the whole level, judged on p99 only | 35 s | when you changed an enemy the last rounds do not send |
| `--draws`, `--shares`, `--pulses`, `--jfr` | any of them, and where the time went | adds to it | only after a run said `SLOWER`, `CLOSE` or `OVER` |

The last lines of a run say what it comes to:

- `WITHIN`: every figure is well inside its limit. Go on.
- `CLOSE`: run it again with `--full`; that run decides. If it is within, judge later short runs by the base.
- `OVER`: fix it, or report it if the cause is not yours.
- `SLOWER THAN THE BASE`: it gets a fix, or the owner accepts it as the price of a look (a boss fight, a player
  spell's big effect, smooth enemy motion), within the budget; it is never merged unsaid.
- `NO VERDICT`: the machine reads slow. Run it again; twice in a row, stop and say so.
- `Not on this board`: the run says nothing about how those nodes look.

To compare with another commit, store the base in a worktree of it and copy its `perf/` sheet into this checkout: a base
belongs to the checkout that stored it.

A short run shows a change of 15 % or more, and does not paint at 1x. Builders run short runs; whoever leads the work runs
`--full`. It exits with 1 when over or slower than the base, and with 2 when there is no verdict.

**Check the hardware before a run you judge.** Many PCs have fast and slow cores, and the system may put a run in the
background on the slow ones, where every figure reads far too high. So first find out:

- which logical processors are the fast ones (Windows: `EfficiencyClass` from `GetSystemCpuSetInformation`, higher is
  faster; Linux: `lscpu -e`, the MAXMHZ column), and pin the run to them before it starts (PowerShell:
  `[Diagnostics.Process]::GetCurrentProcess().ProcessorAffinity`; Linux: `taskset`), which what it starts inherits;
- that the PC is on mains power and nothing else heavy runs. A build that can't wait goes on the slow cores.

Every tool that measures, this one and the balance tools, first takes Windows' power throttling ("efficiency mode") off its
own process, waits while another measuring tool runs on this PC (it says which, and how long it waited), and times a
fixed piece of work against the best this PC has read (`.jtd/machine-speed.txt` in the user's home): `td.MeasuringRun`.
On a slow machine the harness waits up to a minute for it to settle, then gives no verdict and stores no base, and a balance tool only takes longer: its figures do not depend on speed. That finds a
slow run; it doesn't say why, and a PC's first run has nothing to compare with.

The report ends with a `Game:` line, a short figure of how every play ended: ticks, economy, leaks, and each tower's
XP, damage and kills. The same loadout on the same sources prints the same line in every run, so a change that claims
to leave the game alone (a faster tick) proves it by leaving the line as it was. It says nothing of what no play met.

**What the p99 in play leans on.** The harness paints every twentieth tick, about one frame for each sixty a player sees at
normal speed, so work done once (a picture first seen, a ground laid again) falls on many times as large a share of its
frames. For that kind of cost the figure is stricter than play.

The crowds (with `pick=<node id>` every tower of that type takes the node):

| Argument | Towers |
|---|---|
| `zones` | only the towers that leave ground zones, each with the upgrades that make the most of them |
| `beacons` | Beacons among the towers they light, each Beacon with every node |
| `hexes` | Hexers casting Doom and Backlash among towers that burn and shoot |
| `nukes` | Mortars that fire Barrages and fuse Heavies into Nukes |
| `only=<TYPE>` | one tower type (a `TowerFactory.Type` name), each with every node |

`enemies` sends, between rounds and on every lane, one enemy of every body an enemy that is no boss is drawn as, at
every rank its ladder has short of Boss, a share of them with one of the affixes a body is to show (each Kind,
Armored, Plated, Exalted, in turn), against two towers of every type with their tier-0 nodes, so many live long enough
to crowd the board and some die. It takes the enemies of every built-in level, so whatever they spawn or turn into is
there too. Its line `Enemy bodies kept` says what the painter keeps of enemy bodies by the end of the run, plain and
coated: pictures, pixels against each budget, how many it dropped, and how many times a picture not kept yet was
answered by a stand-in (another facing, or the plain body under a coat). Every run prints the line.

`boss=<id>` plays a boss's whole fight in the first round that sends it, or the boss alone where no level does, against the
default board bought up to the lowest tier that lets nothing by.

Further flags, with any loadout:

| Flag | What it adds |
|---|---|
| `--shares` | paints each painted frame once more at 2x, timed family by family (`td.ui.render.PaintFamily`: ground and fields, what stands on zones, towers, enemies, shots with impacts and fire, signals), and reports each family's p50 and p99; the judged paints stay untimed inside |
| `--draws` | paints each painted frame once more at 2x, timed by the kind of draw (a draw record's class, or one of `td.ui.board.BoardStage`), and prints a table for the frames in play and one for the held: each kind's mean over all frames, over the middle fifth and over the slowest 2 %, its own p99, and what filled the twelve slowest frames. `(first sights)` is what pictures painted for the first time took, counted in their kinds too; `(outside the kinds)` is mostly pictures painted ahead in the time a cheap frame leaves |
| `--pulses` | prints the panel pulses' time by how each showed the Info pane's sheet (the same sheet, written over the one shown, or a fresh document), and the twelve slowest pulses split into the Upgrades panel's refresh, the sheet, the layout and the paint |
| `--jfr` | records the measured passes with Flight Recorder to `target/perf.jfr` and prints the top CPU and allocation per phase; for the EDT's stacks, `jfr print --stack-depth 300` |
| `numbers=auto`, `numbers=all` | loads the board with damage numbers in that mode (they are Off otherwise); the report gives the most on screen at once |
| `observe=one`, `observe=all` | keeps one enemy, or every enemy, observed as the dev panel's Observe does, each writing its trace to the log: what a trace costs, not what the budget is for |

## Sound preview

`td.SoundPreview`, in the skill `jtd-sound` (its `PREVIEW.md` has the commands), renders what the game would play to
`target/sound/<name>.wav` and lists every sound with its time, its source and what came of it in `<name>.cues.tsv`,
a loop as it begins and as it ends, and its start and its end sound each on a line of its own. The scenes come from a script,
or from a real play of a round. Nothing is heard, and two runs give the same bytes. It prints what a block takes in time and
memory: figures to report, no limits.

With `line` the same scenes run in their own time through the game's sound thread to the machine's audio line, at master
gain zero: the tool stops before a block that is not all zeros. It writes the list alone, and prints which blocks came too late,
how far the line lags behind the mixer, and the garbage collector's longest pause. A late block is a fault: what is heard then
has a gap. Where the sound ends early or stands still, for whatever reason, or a sound cannot be loaded, the tool says so, writes no list and exits
with a code that is not zero.

**`-Djtd.sound=off`** keeps the machine silent, whatever the player has set: no audio line is opened, and all else runs as
it does with one. Every tool that opens the game's window sets it; the `jtd-run` Driver does.

`-Djtd.sound.folder=<folder>` has takes tried without a build: where the folder holds `<sound>.1.wav` or `.ogg`, its takes
of that sound are heard in place of all the game's own. One that cannot be read is logged, and the game's own are heard.

`-Djtd.numbers="enemy=2 region=5"` sets the damage numbers' density and look for the run, without a build: `word=value` for each knob
of `DamageNumberKnob`. A text it cannot read changes nothing and logs every knob with its range, so `-Djtd.numbers=help` lists them.
`PreviewBoard`'s `numbers` command takes the same words, and what each was chosen for is in
`docs/features/shipped/FEATURE-floating-damage-numbers.md`.

## Logging

Each run writes its own log file under `logs/jTD-<timestamp>.log`, alongside console output.
The default level is `INFO`; per-tick and per-render detail is at `DEBUG` and is off by
default — raise the root level in `src/main/resources/logback.xml` for a deep-dive session.
Old run logs are pruned on startup. Tests use `src/test/resources/logback-test.xml` and stay
quiet.

## Mutation testing

On demand, never in `verify`. Narrow both patterns to the package you changed; the report is
`target/pit-reports/index.html`.

```bash
mvn test-compile pitest:mutationCoverage -Dpit.targetClasses='td.tower.*' -Dpit.targetTests='td.tower.*'
```

## Version and releases

`pom.xml`'s `<version>` is the single source of truth. It is filtered into
`src/main/resources/version.properties` at build time and read back at startup.

Cutting a release: write `docs/releases/v<version>.md`, commit it, tag that commit
`v<version>`, then raise the pom version in the next commit, so everything after the tag builds
as the next version.
