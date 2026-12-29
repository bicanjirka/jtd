# jTD: a Swing tower defense game

A desktop tower-defense game written in plain Java and Swing. Enemies walk fixed paths across a grid board; you spend
credits on towers beside them and try to kill everything before it gets through and costs you a life.

All of the art is vector: every enemy, tower, beam and path marker is a `java.awt.Shape` built and painted in code,
with no image assets in the game. The sheet below is rendered by the game's own painters.

![Every enemy look, the ground zones and the towers, as the game paints them](docs/art/theme.png)

## Features

- **7 towers**, each with its own upgrade tree of five tiers: XP opens a tier, every tier gives a free node, credits
  buy the rest, clusters and forks let one tower grow into different builds, and every tower learns a
  spell the player casts, on a cooldown its own work shortens
- **6 levels**, most with several lanes that run their rounds together
- **Over 40 enemies** at six ranks, from Grunt to Champion and Boss, with stats, traits and abilities; 43 affixes in
  five families, the stat affixes in three tiers, and 6 spawn shapes vary them inside a wave
- **Boss fights** in phases, each with a trait, a look and sounds of its own
- **Status effects and ground zones**: burns, chills, freezes, shields and heals, and ground that keeps working
  after the shot that made it
- **Headless balance tools** that play every level with simulated players over many seeds
- **Floating damage numbers** over each hit and a counter for damage over time, Off, Auto or All, with Auto
  thinning them as the board fills
- **Sound and music**: every tower, spell and boss is heard; the menu has a theme that leads into the music of a level, and five
  boss fights have music that follows the fight
- **An in-game dev panel** for playtesting: turn Dev on in the settings, then `Ctrl`+`Shift`+`D`

## Quick start

Needs JDK 25 and Maven 3.9+.

```bash
mvn package               # build target/jTD.jar (shaded, no extra classpath)
java -jar target/jTD.jar  # run the game
mvn verify                # formatting, Checkstyle and the whole test suite
```

| Key                         | Action                                            |
|-----------------------------|---------------------------------------------------|
| `q` `w` `e` `r` `t` `y` `u` | Pick a tower, then click a cell to place it       |
| `1` to `9`                  | Cast a spell; on the menu, start that level       |
| `Space`                     | Pause, or send the next round                     |
| `h` `j` `k`                 | Normal, fast, super fast                          |
| `a` `s` `d` `f` `g`         | Buy the selected tower's affordable tier upgrades |
| `Delete`                    | Sell the selected tower                           |
| `v`                         | Sound off, or on again                            |
| `Esc`                       | Cancel; with nothing to cancel, the settings      |

The full controls are in [`docs/GAMEPLAY.md`](docs/GAMEPLAY.md#controls).

## Design notes

- **The engine is headless.** `GameEngine` and the domain packages own all game state and input
  semantics and never touch Swing. The game, the tests and the balance tools drive the same engine;
  `GameHost` is its only channel to the UI ([ADR 0002](docs/adr/0002-headless-engine.md)).
- **Two threads, and only immutable snapshots cross between them.** The `game-loop` thread runs the
  simulation and builds each frame. The Swing thread only paints the finished frame. A click that changes
  game state is a request the next tick picks up, never a write into engine state
  ([0007](docs/adr/0007-owner-publishes-snapshots.md), [0019](docs/adr/0019-edt-commands-are-requests.md)).
- **Frames are described, then painted.** `BoardRenderer` turns a tick into AWT-free draw records,
  and `Java2DFrameRenderer` alone turns them into pixels
  ([0003](docs/adr/0003-frames-are-described-then-painted.md)).
- **Runs reproduce.** A tick always runs in the same order, randomness comes from an injected seeded
  source, and whatever the simulation iterates keeps a fixed order. The state kept between waves
  replays the next wave tick for tick ([0021](docs/adr/0021-a-wave-starts-from-its-save.md)).
- **Balance is measured, not guessed.** Enemies, towers and waves are measured headless on one scale, prices are
  computed from what towers hold, and a player that tries before it buys checks that a level can be cleared with no
  leak while bare towers alone lose ([0039](docs/adr/0039-balance-is-measured-in-stages-on-one-scale.md)).
- **A performance budget with a harness that checks it.** `td.PerformanceHarness` plays a level's last
  rounds against the board a strong player ends it with, says whether tick, frame build and paint keep their limits, and
  compares a change with the code before it.

## Tech stack

Java 25, Swing and Java2D with no game framework · Maven, shaded into one jar · JUnit 5 and AssertJ with
hand-written fakes, no mocking library · SLF4J and Logback · Spotless and Checkstyle (style and package
boundaries) in `mvn verify` · PIT mutation testing on demand.

## How it is built

jTD began as a hobby project in my first year at university, when I was learning Java. Today it is how
I learn agentic coding: [Claude Code](https://claude.com/claude-code) writes the code and commits every
change. I steer it and review its design decisions,
aiming for clean code and a clean architecture. The `CLAUDE.md` files hold the constraints it works under.

Claude wrote the sound files too, as [recipes in code and scores](docs/features/sound/recipes/README.md), and I judged each by
ear. Three sources come from outside. The music is played by the sampled instruments of the soundfont MuseScore_General; the Warden's drums
are those of the recorded kit Big Rusty Drums. A local
model, Stable Audio 3 Small SFX, made a good part of the effects, wholly or in part, most of them the bosses';
[`NOTICES.txt`](src/main/resources/sound/NOTICES.txt) names each.

## Documentation

| Doc | What it holds |
|---|---|
| [`docs/GAMEPLAY.md`](docs/GAMEPLAY.md) | How the game plays: controls, upgrades, enemies, effects, zones |
| [`docs/CONTENT.md`](docs/CONTENT.md) | The towers, enemies and levels that ship |
| [`docs/WAVE-SCRIPTS.md`](docs/WAVE-SCRIPTS.md) | Spawn shapes, affixes and enemy ids a wave script can use |
| [`docs/TOOLING.md`](docs/TOOLING.md) | Dev panel, balance and performance harnesses, logging, releases |
| [`docs/BALANCE.md`](docs/BALANCE.md) | The balance pipeline for enemies, towers and waves |
| [`docs/TUNING.md`](docs/TUNING.md) | Why the towers' numbers are what they are, and which values were refused |
| [`docs/ARCHITECTURE.md`](docs/ARCHITECTURE.md) | An overview of the system as it is now |
| [`docs/DESIGN.md`](docs/DESIGN.md) | How to choose a design in this codebase |
| [`docs/adr/`](docs/adr/README.md) | One record per structural decision: what, why, what was rejected |
| [`docs/art/`](docs/art/README.md) | Living art sheets of every tower, enemy and ground |
| [`docs/features/`](docs/features/) | Feature design docs, the shipped ones kept as a record |
| [`docs/releases/`](docs/releases/) | A frozen snapshot of each released version |
| [`TODO.md`](TODO.md) | Known gaps and feature ideas |

## Licence

[PolyForm Noncommercial License 1.0.0](LICENSE): play it, study it, change it and share it for any noncommercial purpose. Selling it or
using it in anything commercial needs the author's permission; ask in an issue. The source is public, but this is not an open source
licence.

Part of the audio has terms of its own: the sounds a local model made and the music's sampled instruments, listed in
[`NOTICES.txt`](src/main/resources/sound/NOTICES.txt) beside the files.

Every commit whose `LICENSE` file is the Apache License 2.0 stays available under it.
