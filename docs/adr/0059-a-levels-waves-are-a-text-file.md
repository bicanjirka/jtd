# 0059. A level's waves are a text file, read from the sources wherever there are any

- Status: Accepted
- Date: 2026-12-26

## Context
A level's rounds were lists in its Java class, with the owner's design notes as comments between them. Balancing by hand
means changing a script, playing the round and changing it again; each change was an edit of Java, a build and a restart,
or a copy by hand between the source and the dev panel. The wave panel (`docs/features/shipped/FEATURE-wave-panel.md`) edits the
rounds in the running game and has to put them where the source is.

A program that rewrites Java it did not write is fragile, and the notes are worth as much as the scripts. The game, the
tests and the balance tools must play the same rounds: a build leaves a copy of every resource in `target/classes`, and
several worktrees of the repository are at work at once.

## Decision
- **One text file per level** holds the starting credits and the rounds, `src/main/resources/td/level/<id>.waves`: a head
  line per round, one line per lane, comments anywhere (`docs/WAVE-SCRIPTS.md`, "Wave files"). `WaveFileText` alone knows
  the format. The rest of a level stays in its class, which makes the level from what the file holds.
- **A round's one number is what it pays in all,** in place of a bonus for no leak on top of kills whose sum nobody saw.
- **The files are found from the class path.** Where the class path's copy lies under a checkout's `target/classes`, that
  checkout's sources are read and written. Anywhere else, as in a jar, the copy is read and nothing can be written.
- **The files are read at every use,** and no static field holds what they said. A faulty one is a value with its problem;
  the catalog throws it as `GameStartupException`.
- **A write replaces the lines of its edit and no other character,** only if the file still says there what the edit began
  from, and puts the whole file in place at one stroke.
- **The running game takes the rounds only while its loop is stopped,** and takes them anew from the file at a level's start
  and restart; with Dev on at every stop, so at going back and at an edit too. A player's game keeps the rounds it started with. `GameEngine.changeRounds` builds the waves of the level as written and
  installs them in the level that stands, whole or not at all. This is a rebuild as in ADR 0022, not a request as in
  ADR 0019.

## Consequences
- Editing a round by hand needs no build, and a diff of a level's balance shows scripts and notes alone.
- The copy in `target/classes` is read by nobody in a checkout, so an old one does no harm; a source file that is missing is
  a fault, though its copy may still be there.
- A tool that runs for minutes reads the files again when it asks for the levels again: don't edit a level while it is
  being measured. Classes copied elsewhere, as for the bug hunt, play the copy made with them.
- The catalog finds a fault of the file at the start. A script's words are checked by the level build, which knows the
  enemies, when the level is loaded or its rounds change. `LevelBuilder.faultOf` asks it without changing the game, and a
  fault found once the game runs is a text naming the round and the lane.
- An edit stops the game for a few milliseconds. The board, the towers, the money and the wave's checkpoint stay; another
  number of rounds or lanes needs the level restarted.

## Rejected
- *A path from the working folder* (`src/main/resources/...`), as `TowerPriceWriter` has: started from another folder, a
  run would play the copy in `target/classes` without a word, and a jar started in the repository could edit it.
- *A `static final` level filled from its file*: a faulty file would fail the class's initialisation, with the reason
  buried, and an edit would need a restart.
- *JSON*: no comments, a parser to add, and scripts in quotes; the owner reads and writes these files by hand.
- *Writing the whole file from what was read*: it loses the notes, the spacing and the line breaks, or needs a model of
  them all.
- *An edit as a request the next tick applies* (ADR 0019): a restore clears the requests and keeps the waves installed, so
  an edit queued before it would be lost, and the stopped path is needed anyway.
- *Saving, loading the level and restoring the save for an edit*: it builds every tower again and loses the wave's
  checkpoint.
- *Every level in one file*: two levels tuned in two worktrees would meet in it.
