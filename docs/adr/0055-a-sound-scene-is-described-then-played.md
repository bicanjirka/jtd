# 0055. A sound scene is described, then played; there are no sound events

- Status: Accepted; amended by 0060
- Date: 2026-12-23
- Amends: [0009](0009-logging-and-one-fatal-boundary.md)

## Context
Most of what can be heard is state the frame build finds again at each frame: a shot, a death or a wave leaves the tick it
happened on ([0027](0027-the-presentation-times-its-moments.md)). Nothing in the game says "this just happened": the few
notifications there are leave out the place or the cause. Sound needs the same facts for a hundred cues, and its own
thread, since a line must be fed every few milliseconds whatever the game does.

A sample may come seconds after its loop is listed. A level started again, a loaded save, a muted hour or a lost device must
neither replay what was heard nor let it burst out at once. A player without a sound card must be able to play.

## Decision
- **At each render pulse the game loop describes what can be heard** as one immutable `SoundScene`, right after the frame
  (`td.RenderPulse`). It crosses to the sound thread behind one `volatile`, read through `LoopDriver.scene()`
  ([0007](0007-owner-publishes-snapshots.md)). The sound thread compares it with the last one it heard; it owns everything
  audible and hands nothing back to the game.
- **Whatever is to be heard leaves a stamp or a count in the world.** No tower, enemy, boss or level calls sound, and the
  engine and the domain know nothing of it. The player's acts are read from the state too. Beside the scene there are only
  requests: a refused payment, which leaves nothing in the game to read, and what a dev tool asks for.
- **What sounds once follows change, what loops follows presence.** The first starts as it appears or its number rises,
  and never for what a game already held in its first scene, but for a cue marked as never put back by a save or a restart, such
  as a wave's start: that one is new there too. The second has a voice for as long as it is listed, asked at every block. This runs on while sound is muted, switched off or without a device.
- **One output seam with a null output.** With no device, between two tries and for a tool (`jtd.sound=off`), the null output takes
  the blocks at the same pace, and everything before it decides the same.
- **What fails in play is silent, and a line is tried for again** every few seconds, never only at the next start. A failure of the sound
  thread ends sound for the run and nothing else.
- **A built-in sound without a file stops the start** with `GameStartupException`, as any content that cannot load (0009). One whose
  file is there but cannot be decoded is found later, on the loader's thread: it is logged once and is silent. This is the one
  exception to 0009.

## Consequences
- A new tower, enemy or boss is heard by one read of a mark in `td.sound.listen` and a cue. Where it leaves no mark yet, it
  gets one, which costs a little in every headless play too.
- Sound and picture read the same stamps, so they agree.
- Each pulse walks the board a second time. Two happenings of one source closer than a pulse are one sound, and what is
  heard is up to a pulse later than an event would be.
- Tests, the sound preview's renders and the checks of a live window run without a device and see the same decisions; with
  `line` the preview opens one. The balance tools make no scene, so nothing of sound runs there.
- A failure of the audio driver is told in the log alone: the player sees no message.

## Rejected
- *A call to sound at the place where something happens, or a feed of events in the world*: a site for each cue, a cost in every
  headless play, and pause, restart and a skipped pulse to handle at each of them.
- *New listeners or `GameHost` methods*: the engine needs nothing from sound.
- *The `HitFeed`* ([0040](0040-damage-numbers-are-kept-by-the-frame-build.md)): it has one consumer, and is off while the damage numbers
  are.
- *Comparing two scenes while building one*: state kept from pulse to pulse, on the wrong thread.
- *Building the scene on the EDT*: it would read live state, and a slow window skips frames.
- *"What appears starts" for loops too*: one whose sample comes late would be silent for the whole level.
- *Ending the sound thread where there is no line*: tools and tests would see other decisions than a player.
- *Playing nothing where a built-in file is missing*: a silent jar would ship.
- *Decoding every file before the window opens*: estimated at 8 to 11 s of one core.
