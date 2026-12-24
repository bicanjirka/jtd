# Sound plan: the decisions

Part of [`../sound.md`](../sound.md). Each record: context, decision, rejected, consequences. Figures are cited from `../sound.md`, "Counts and sizes".

**Two records pass the test of `docs/adr/README.md`:** D5 becomes ADR 0054, D1 with D2 and D4 becomes ADR 0055. The rest stay here, in Javadoc, or in
`td/sound/CLAUDE.md`: each is a reason one package or one feature carries.
The numbers follow the order in which the records are written; the last on `main` is 0053. A number `main` takes in the meantime is given up: ours takes the next free one, in every document that cites it.

| ADR | It outlives the change, since | An agent would undo it: the simpler way it names | No cheaper place, since | What it must say |
|---|---|---|---|---|
| **0054** Sound ships as finished files; written in preparation A, status Accepted | it binds what lies in the repository for good, and the build | rendering the effects in the game or in the build, as the art is drawn; and re-encoding or re-making a file from its recipe | ADR 0003 says the opposite for pictures, so the exception needs a record beside it | D5: files beside recipes, only through `ship.py`, the committed file is the original for a model's sound and for every Ogg, the notices, the 40 and 100 MiB marks. It amends nothing: 0003 still bans image files |
| **0055** The sound scene is described, then played; written in phase 3, status Accepted | it binds every tower, enemy, boss and level to come, and is a hand-off between threads | a call to sound at the place where something happens, or a listener; and playing nothing where a built-in file is missing | it speaks to `td.tower`, `td.enemy`, `td` and `td.sound` at once | D1 and D2: whatever is to be heard leaves a stamp or a count, and one-shots follow change, loops presence. D4: the null output, the retry, and that a missing built-in take stops the start while one that fails to decode later is silent. It amends 0009 in that last point |

**The ADRs this design leans on or touches:**

| ADR | How |
|---|---|
| 0002 engine without a window | sound adds nothing to `GameEngine` or `GameHost` |
| 0003 frames described, then painted | the shape copied; its ban on image files stands |
| 0004 the narrowest collaborator | a reader takes its tower or the registry it walks, not the world where it needs one part |
| 0007 the owner publishes snapshots | `SoundScene`, `SoundLevels`, `SoundBank` |
| 0009 one fatal boundary | a missing built-in take ends in `Main`; amended by 0055 for a late decode |
| 0018 looks are tables by role | `GroundAmbience`, `EnemyVoices`, `SpellCues`, `CueRules`, `MusicSets` |
| 0019, 0053 the EDT asks, the tick acts; a cast is a request | a player's spell is heard as it lands, not as it is asked for |
| 0021 a wave starts from its save | why no first scene holds a running wave; kept marks are no fight state |
| 0022 a rebuild stops the loop | why the EDT may publish the silent scene in `reset()` |
| 0025 tests guard harm | the list of tests, and what has none |
| 0027 presentation times its moments | `MomentMemory` for the new marks |
| 0030 the layer map | four blocks |
| 0031 actors are composed | the new marks sit in the parts (`BurstBlasts`, `AerieImpact`), not in the towers |
| 0032 the visitor stays | `TowerSoundings` |
| 0040 `HitFeed` has one consumer | why armour hits have no cue yet |
| 0042 the board's dark on the wall clock | the mood is read from the frame |
| 0045, 0049 a turn holds the loop | pulses go on in a standstill |
| 0051 a charge outlives the wave | why ready spells stand in a first scene |
| 0052 ticks run on after the outcome | the leak after the deciding tick |

**D1. A sound scene is described each pulse, then played; there are no sound events.** (ADR 0055)
- Context: most of what happens in the game is stamped state that the frame build finds again each frame (ADR 0027).
  Nothing says "this just happened": the few notifications leave out the place or the cause.
- Decision: the game loop describes what can be heard as one immutable value after each frame, and a sound thread
  compares it with the last one it heard. The domain only keeps its stamps.
- Rejected: *an event feed in the world, like `HitFeed`*: an emit site for each of 102 sounds and more later, a cost in every
  headless play, and pause, restart and a skipped pulse to handle one by one. *New listeners or `GameHost` methods*: the
  engine needs nothing from sound. *The `HitFeed` itself*: it has one consumer, and is off while the numbers are.
  *Comparing in the builder*: a third thing kept from frame to frame, on the wrong thread. *Building the scene on the EDT*:
  it would read live state, and a slow window skips frames.
- Consequences: 48 of the first 56 sounds need no change to the game, and of the 41 kept of the 46 that follow, the ten casts are read from one mark of a player's cast, one needs a new kept tick, and five get their
  mark kept past a wave's end (Q21). Sound and picture read the same
  stamps. The price: a second walk over the board each pulse; happenings closer than a pulse merge; the player's acts are heard up to
  17 ms later than an event would be; whatever is to be heard must leave a stamp, which costs a little in every headless play too.

**D2. One-shots follow change, loops follow presence; the player's acts are read from the state too.** (ADR 0055)
- Context: a sample may arrive seconds after its loop is listed; a restart, a loaded save and a muted hour must neither replay nor burst.
  Placing, buying and selling change the roster on the EDT at once, in a pause too.
- Decision: a one-shot starts as it appears or its number rises, never in the first scene of a game. A loop that is listed and has no voice gets one as soon as its
  sample is there, asked at every block. The follower always runs. A tower in the roster, a sale in `departed()` and the count of bought nodes are entries;
  only a refused payment, which leaves no state, comes through the queue.
- Rejected: *one rule for both*, "what appears starts": a loop whose sample is late would stay silent for the whole level. *Holding the first scene back until
  every sample is there*: seconds of silence. *A request at each call site for the player's acts*: three panels and the pointer, each needing a way to the sound.
- Consequences: one exception, `sig.wave.start`, which no save and no restart can hold and which so sounds in a first scene too. A
  downgrade is silent until it has a sound of its own.

**D3. One line and our own mixer; a block of 10 ms, a buffer of 40 ms, a soft clip.**
- Context: the trial's mixer took 0.3 % of a core for a busy wave, allocated nothing and matched a reference to one unit.
  The line granted every buffer from 10 to 100 ms; 5 ms did not play. Those runs were short, wrote zeros and mixed nothing.
- Decision: as titled, filled before `start()`: started empty, the line ran about 140 ms late. All stems share the
  mixer's count of frames. Fixed gains, then a curve without memory on the master.
- Rejected: *a `Clip` for each sound*: no common clock, no limits, a second of default buffer. *A limiter*: a look-ahead delays every sound,
  a release pumps, and neither was tried; the curve is one line and its use is counted. *A native library now*: a binary for each system. It is the owner's choice if
  the delay is judged too long after a buffer of 20 ms and Java's other mixers were tried.
- Consequences: a block that is late by more than about 20 ms is heard. The trial saw one of 51 ms under heavy load at normal
  priority, so the thread runs at the highest, and the preview counts late blocks.

**D4. One output seam with a null output. What fails in play is silent and tried again; missing built-in audio stops the start.** (ADR 0055)
- Context: a player without a sound card must be able to play. Built-in content that cannot load throws `GameStartupException` (`docs/DESIGN.md` section 11).
- Decision: two outputs behind one interface. With `jtd.sound=off`, with no device or between two tries the null output takes the blocks and keeps the pace; everything else runs the same.
  A cue or stem without its first take stops the start. A file that fails to decode later is logged once and silent: the one exception, added to `docs/DESIGN.md`.
- Rejected: *ending the thread when there is no line*: the dev row, the live pass and a test run would see other decisions than a player. *Silence until the next start*:
  headphones are pulled out in play. *Decoding all files before the window opens*: 8 to 11 s. *Letting a missing file pass with a warning*: a silent jar would ship.
- Consequences: three states to test (`RetryingOutputTest`); what a real driver does as a device goes is still untried.

**D5. Sound ships as finished files, committed beside the recipe they were made with; the build renders none.** (ADR 0054)
- Context: the owner asked whether sound can be "rendered from vectors", as the art is (ADR 0003 allows no image files). The
  trial's facts, on the three ways:

  | | A: files, the owner's choice (Q3) | B: effects computed in the game | C: rendered by the build |
  |---|---|---|---|
  | A player's build needs | JDK and Maven, as today | the same | Python, FluidSynth and 38 MB of instruments too |
  | Code to keep | a cut of 12 lines round a decoder | 900 to 1,200 lines *(estimated)*. The ported sound took 437, of which the shared kernel is about 380 and **the recipe itself 19**. It must keep in step with a Python kernel that changes with every round of listening | none in Java |
  | At the first start | reads files | about 9 minutes of one core for 156 sounds *(estimated from one sound)*, possibly several times off; so a cache on disk | reads files |
  | What the owner approved is what plays | yes, the same bytes | no: other random numbers give another take | only with identical tools |
  | Music | files | files and a decoder anyway | rendered |
  | The local model's sounds | files | files anyway | the model too, a gated download; only a part is shown to come out the same |
  | The repository | grows with each kept version | grows with the music only | does not grow |

- Decision: A. **What sounds once is lossless** (WAV, which some 70 lines of our own read); Vorbis put a step at its start. **Music, ambience and
  loops are Ogg Vorbis** at quality 5, decoded by J-Ogg and cut at the file's stated length. The far thunder sounds once but is 13 to 15 s of stereo, so it goes with the ambience.
  Only what the owner kept is committed, all of it in preparation A, through one tool, `ship.py`; takes are found by name.
- **The committed file is the original** for every sound of the local model and for every Ogg. Of the model's 33 files of round 1, 12 were rendered again and came out sample for sample;
  the rest, and rounds 2 and 3, were not tried. An Ogg encode differs in bytes each time. An effect from code and a score render again byte for byte, where that was tried.
- **Size:** the first set and its music are 15.2 MiB (measured), all 102 about 25 to 27 MiB (estimated). A budget of **40 MiB**. **Think again**
  when the committed sound passes 100 MiB, replaced versions counted, or when one level needs more than 25 MiB of its own.
- Rejected: B and C, above. *FLAC*: tried on the six stems of the level's music only, 26.0 MB against 90.3 as WAV and 8.9 as Ogg; its gain on short sounds was not measured, and it needs a
  decoder of 185 lines of our own. *Everything as WAV*: ten times the size for the music. *MP3*: gaps in loops. *Git LFS*: another tool for every clone. *A count of takes in Java*: it goes
  stale with every kept take.
- **What would change the pick:** to B, for the effects from code, if the kernel stood still over a whole level's rounds, the full port rendered in a
  few seconds, and the owner approved Java's takes by ear. To C, if the renderer became a Maven dependency. Neither holds today.
- Consequences: the first binary files in the game. Not all audio in the repository is plain Apache-2.0: `NOTICE`, the `README` and `NOTICES.txt` say so.

**D6. Decoded sound is kept for the application's life, by file, as 16-bit samples.**
- Context: a stem opened as a stream costs 2 to 2.5 % of a core and 3.3 MB of garbage for each second of sound (trial); the trial measured one stem, and reckoned five at 17 MB a second.
  Seven, as the twins need, would be about 15 % of a core and 23 MB a second: both extrapolated, not measured.
- Decision: the loader decodes what sounds once and the towers' loops at the start, a level's ambience and music as they are first wanted, and drops nothing. Past 200 MB the question is asked again. `float`
  samples would take twice as much, so the mixer converts as it sums. The desk asks for a
  name through one interface in `mix`, `SampleSource`, which the loader implements, so the sound thread and the preview load alike.
- Rejected: *streaming*, above: garbage for as long as the game plays, beside a reserve of 20 ms. *Dropping a level's sound as it is left*: the same level started again would decode for seconds. It is
  the way back if a second level passes that mark (`../sound.md`, O1). *`next` handing out the names it missed*: the thread and the preview would each write the loop that fetches them.
- Consequences: 80 MB for the first set with its music. 8 to 11 s of one core at low priority from the first level's start on, with 1.4 GB of garbage, spread over those seconds; the preview names the
  longest pause of the collector.

**D7. One method does one pulse, for the game, the preview and the harness.**
- Context: the order of a pulse (stamp the sales, publish the bar, build the frame, read its mood, describe the scene) is one duty. The harness makes only the third step today.
- Decision: `RenderPulse.run` takes the frame source and the function from frame to mood when it is made, and hands out frame and scene. The speed is asked from `GameLoop`.
- Rejected: *`settle` and `scene` as two methods*: every caller must remember the order (`docs/DESIGN.md` section 5). *A second copy of the speed in `GameSound`*: two values that must agree.
- Consequences: the harness's frame build rows cover the scene too, which has no budget of its own (`../sound.md`, "Performance"). `LoopDriver`'s constructor and three test sites change.
  `PreviewBoard` draws pictures only and keeps its own two steps (the departures, the frame): whoever adds a step to `run` looks there too.

**D8. Roles map to cues in `listen`, numbers to cues in `mix`.**
- Context: an enemy's body, a ground's motif and a spell's term are the world's words; `mix` may not know the world.
- Decision: tables in `listen`, each one factory call (three for the first set, a fourth for the ground in phase 11); `CueRules` and `MusicSets` in `mix`. `GroundMotif` lies in `td.board`, a leaf, so `MusicSets` may name it. The moment of silence before the
  Nuke is a figure in its row: one user, on purpose, since the other way names the Nuke in the mixer's code.
- Rejected: *one table for both*: the mixer would import enemies and spells. *A branch for each in the readers*: a second level's ambience would be code (ADR 0018).
- Consequences: a new enemy's voice or a level's ambience is a row in one place and its cue's row in the other.

**D9. The slider is a fourth kind of control.**
- Context: every control is one of three kinds, held by Checkstyle. The owner chose a slider for the two volumes, and with it the change of that rule.
- Decision: `HudSlider` in `td.ui.control`, painted by our own hand, reachable by keyboard; the rule's pattern gains `JSlider` and its message names four kinds.
- Rejected by the owner's choice: *a `ChoiceButton` that steps through volumes*, which needs no new kind.
- Consequences: a control that can take the keyboard's focus, which the buttons never do, so it must give it back.
