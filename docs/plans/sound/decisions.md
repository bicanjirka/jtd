# Sound plan: the decisions

Part of [`../sound.md`](../sound.md).

Short records. D1 and D5 pass the test of `docs/adr/README.md` and become ADRs 0054 and 0055. The rest stay here, in
Javadoc, or in `td/sound/CLAUDE.md`.

**D1. A sound scene is described each pulse, then played; there are no sound events.** (ADR 0054)
- Context: most of what happens in the game is stamped state that the frame build finds again each frame (ADR 0027).
  Nothing says "this just happened": the few notifications leave out the place or the cause.
- Decision: the game loop describes what can be heard as one immutable value after each frame, and a sound thread
  compares it with the last one it heard. The domain only keeps its stamps.
- Rejected: *an event feed in the world, like `HitFeed`*: an emit site for each of 89 sounds and more later, a cost in every
  headless play, and pause, restart and a skipped pulse to handle one by one. *New listeners or `GameHost` methods*: the
  engine needs nothing from sound. *The HitFeed itself*: it has one consumer, and is off while the numbers are.
  *Comparing in the builder*: a third thing kept from frame to frame, on the wrong thread. *Building the scene on the EDT*:
  it would read live state, and a slow window skips frames.
- Consequences: 35 of the first 41 sounds need no change to the game, and 46 of the 48 that follow; pause, a standstill, a missed scene and a wave
  started again need no code of their own; sound and picture read the same stamps. The price: a second walk over the board
  each pulse; happenings closer than a pulse merge; the player's acts are heard up to 17 ms later than an event would be;
  whatever is to be heard must leave a stamp.

**D2. The player's acts are read from the state too.**
- Context: placing, buying and selling change the roster on the EDT at once, in pause too.
- Decision: a tower in the roster, a sale in `departed()` and the count of bought nodes are entries. The queue carries
  only what leaves no state: a refused payment.
- Rejected: *a request at each call site*: three panels and the pointer, each needing a way to the sound, and a build told
  from a selection only by guesswork (`BoardPointer.click`).
- Consequences: a downgrade is silent until it has a sound of its own; so is a switch.

**D3. One line and our own mixer; a block of 10 ms and a buffer of 40 ms.**
- Context: the trial's mixer took 0.3 % of a core for a busy wave, allocated nothing and matched a reference to one unit.
  The line granted every buffer from 10 to 100 ms without gaps; 5 ms did not play.
- Decision: as titled, filled before `start()`: started empty, the line ran about 140 ms late. All stems share the
  mixer's sample count.
- Rejected: *a `Clip` for each sound*: no common clock, no limits, a second of default buffer. *A native library*: a binary for
  each system; to be looked at again if the measured delay to the ear is judged too long.
- Consequences: a block that is late by more than about 20 ms is heard. The trial saw one of 51 ms under heavy load at normal
  priority (T1).

**D4. A fault in sound is silence, never a stop.**
- Context: unloadable content throws `GameStartupException`; an unreadable setting is only logged (`PlayerSettings`).
- Decision: sound is a setting's case. The completeness of the files is a test's business, before anything ships.
- Rejected: *failing at start*: a player without a sound card could not play.

**D5. Sound ships as finished files, committed beside the recipe they were made with; the build renders none.** (ADR 0055)
- Context: the owner asked whether sound can be "rendered from vectors", as the art is (ADR 0003 allows no image files). The
  trial's facts, on the three ways:

  | | A: files, the owner's choice (Q3) | B: effects computed in the game | C: rendered by the build |
  |---|---|---|---|
  | A player's build needs | JDK and Maven, as today | the same | Python, FluidSynth and 38 MB of instruments too |
  | Code to keep | a cut of 12 lines round a decoder | 900 to 1,200 lines *(estimate)*. The ported sound took 437, of which the shared kernel is about 380 and **the recipe itself 19**: the kernel is paid once, each further recipe is short. It must keep in step with a Python kernel that changes with every round of listening | none in Java |
  | At the first start | reads files | about 9 minutes of one core for 156 sounds, possibly several times off; so a cache on disk | reads files |
  | What the owner approved is what plays | yes, the same bytes | no: other random numbers give another take | only with identical tools |
  | Music | files | files and a decoder anyway | rendered |
  | The local model's sounds | files | files anyway | the model too, a gated download; only a part is shown to come out the same |
  | The repository | grows with each kept version | grows with the music only | does not grow |

- Decision: A. **Short sounds lossless** (WAV, which the JDK reads); Vorbis put a step at their start. **Music, ambience and
  loops as Ogg Vorbis** at quality 5, a tenth of the size, decoded by J-Ogg and cut at the file's stated length: the
  library returns 162 to 993 frames too many. Only finals the owner kept are committed, with their recipe.
- **What a recipe is worth depends on the way of making.** An effect from code and a score render again byte for byte, where that was tried. Of the local
  model's 33 files 12 were rendered again and came out sample for sample; the rest were not tried. For its sounds the committed file is the
  original, and the recipe (the words, the seed, the cut) says how it came to be.
- **Size:** about 23 MiB for the first version *(reckoned from the pilot: short sounds 10 MiB, the level's
  one stem at two to three minutes 2 to 3, the twins' 5, ambience and loops 5)*. Each further stem of the level's music would add 2 to 3. A budget of **40 MiB**. **Think again**
  when the committed sound passes 100 MiB, replaced versions counted, or when one level needs more than 25 MiB of its own.

  | The pilot, one way of making each, Dec 23 | Files | Size |
  |---|---|---|
  | 13 short effects and signals, with variants | 46 | 1.8 MiB, the short ones uncompressed |
  | Rain, wind and far thunder, at sketch length | 6 | 1.8 MiB compressed |
  | The level's music, three stems of 85 s | 3 | 4.1 MiB (B) or 4.4 (C) compressed, 43 uncompressed |
  | The twins' fight, seven stems | 7 | 2.7 MiB compressed |

- Rejected: B and C, above. *FLAC for the short ones*: a fifth to two fifths smaller than WAV, for a decoder of 185 lines of our own.
  *Everything as WAV*: ten times the size for the music. *MP3*: gaps in loops. *Git LFS*: another tool for every clone.
- **What would change the pick:** to B, for the effects from code, if the kernel stood still over a whole level's rounds, the full port rendered in a
  few seconds, and the owner approved Java's takes by ear. To C, if the renderer became a Maven dependency. Neither holds today.
- Consequences: the first binary files in the game. ADR 0003 still bans image files. J-Ogg asks for a notice; the
  sampled instruments' MIT notice goes with the sound, and so does the term on the local model's sounds (Q12): not all audio in the
  repository is plain Apache-2.0.

**D6. Whole decoded sounds are kept in memory, a level at a time.**
- Context: a stem opened as a stream costs 2 to 2.5 % of a core and 3.3 MB of garbage a second; five of them 17 MB a second.
- Decision: the loader decodes the shared sounds at start and a level's own as it loads: bed, ambience, the other
  layers, then the twins', which are not needed before the last round. A cue not there yet is silent, and a stem joins on
  the running clock. The set is dropped when another level loads.
- Rejected: *streaming*: see T2.
- Consequences: up to about 140 MB while a level is played, and about 18 s of one core after it starts *(reckoned from the trial's
  rate and the planned lengths, with one stem of the level's music at three minutes)*. Each further stem adds about 32 MB and 4 s.
