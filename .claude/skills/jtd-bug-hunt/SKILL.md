---
name: jtd-bug-hunt
description: Hunt for defects in jTD's rules by playing thousands of rough random games headless, checking the money, lives, saves, stats and bodies after every tick, and replaying each failure as a short list of commands. Use after a change to a tower mechanic's fight state, saving and loading, the wave's start or end, the shop or the enemy roster, or when asked to hunt bugs, playtest at random or replay a hunt's failure file.
---

A test proves one rule in one state. The hunt plays the real `GameEngine` as a player who does everything a player can,
in any order and inside a tick too, and asks after every tick whether what must always hold still does. It is the only
check that a wave loaded from its save plays tick for tick as the one played on (ADR 0021), over all content.

It judges no balance and no looks, and never fails a build: run it by hand.

## Run it

It plays a copy of the classes, so the sources may change meanwhile. From the root of the worktree under work:

```bash
mvn -q compile dependency:build-classpath -Dmdep.outputFile=target/runtime-classpath.txt
rm -rf target/hunt && mkdir -p target/hunt/tool && cp -r target/classes target/hunt/classes
CP="target/hunt/tool;target/hunt/classes;$(cat target/runtime-classpath.txt)"
javac -nowarn -proc:none -cp "$CP" -d target/hunt/tool .claude/skills/jtd-bug-hunt/td/*.java
java -Djava.awt.headless=true -XX:-OmitStackTraceInFastThrow -Xmx4g -cp "$CP" td.BugHunt PLAYER 1 40 4 target/hunt/found
```

The arguments are the profile, the first seed, how many games, how many threads and the folder for failures. Take seeds
nobody played: the same seed plays the same game as long as neither the tool nor the content changes.

| Profile | What it plays |
|---|---|
| `PLAYER` | what a player can do: build, buy, switch, sell, cast, send, pause, restart, load |
| `BOSS` | the same against made-up rounds with type bosses |
| `DEV` | the same with the dev panel's cheats; a third of the games without money cheats, a third without spawns too |

A few minutes of `PLAYER` and `BOSS` after a change; hours, on all three, before a release or after a large one. It takes
every thread it is given, so run no test suite, balance tool or `PerformanceHarness` beside it.

## Read it

A line a minute counts games, waves and kinds of failure; `DONE` ends the run with each kind and how often it came. The
first failure of a kind is replayed and shortened, then written to the folder as one file: the commands with their steps,
the made-up level and the stack trace. Play it again after a fix, with the classes copied anew:

```bash
java -Djava.awt.headless=true -XX:-OmitStackTraceInFastThrow -Xmx4g -cp "$CP" td.BugHunt replay target/hunt/found/<file>.txt
```

`NOTHING FAILS` means the fix holds for this game. A failure is one of:

- **threw**: the game threw, or logged an error.
- **a loaded wave plays otherwise**, **a game put back saves otherwise**, **a save moves by itself**: something the save
  leaves out, or a tower not ready at the wave's start. The report names the first enemy or tower that differs.
- **frames change the game**: a frame build wrote into the simulation.
- the name of a rule of `HuntPlay` or `HuntBodies` that broke: money, lives, score, kills, stale stats, a body off the
  roster still reached.

Then decide whether the game or the check is wrong: often it is the check. A new check must first be seen to fail, on a
build with the defect it is for.

## What it cannot see

A rule that is wrong the same way in both games it compares (a damage figure, a duration), anything on the EDT or in the
window, what two threads do to each other, and looks.
