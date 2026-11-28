# Tooling

The tools around the game: the in-game dev panel, the headless performance harness, logging and releases. The balance pipeline that settles enemies, towers and waves is in [`BALANCE.md`](BALANCE.md).

## Dev panel

The dev panel ships in the jar, hidden behind `Ctrl`+`Shift`+`D` rather than a build flag, to
make manual playtesting cheap. It sets credits and lives, keeps them topped up, spawns any wave
script on any path with a live preview (enemies spawned between waves hold the next wave back until
they are gone), skips, jumps to or restarts waves, steps one tick, shows
the live speed in ticks per second and nudges it by 1 or 5 (0 pauses), kills
or clears the board, saves the game between waves and loads it back (one save per level, in `saves/`), grants XP to or resets the selected tower, lets upgrades ignore their gates,
and draws the cell grid with the path's cells shaded and the pointed-at cell's coordinates. Every
control has an `Alt` shortcut.

## Performance harness

`td.PerformanceHarness` fills the level that has the most buildable cells with towers and exits with an error when
the 99th-percentile tick or frame build goes over budget, a frame build allocates too much, or headless painting is
too slow; the budget is in `CLAUDE.md`.

```bash
mvn -q compile exec:java -Dexec.mainClass=td.PerformanceHarness                    # the budget check
mvn -q compile exec:java -Dexec.mainClass=td.PerformanceHarness -Dexec.args=--jfr  # profile it to target/perf.jfr
```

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
