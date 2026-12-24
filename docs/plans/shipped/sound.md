# Plan: Sound

> **Status: built, 2026-12-24.** Implements [`docs/features/shipped/FEATURE-sound.md`](../../features/shipped/FEATURE-sound.md) (the
> request). The research's journal, reviews, study notes and research notes, cited here under `docs/features/sound/`, lie in the memory archive
> `archive/sound-session-2026-12/research/`, and the session's journal and report beside them in `job/`. Written from reading the code on 2026-12-23, cured after an independent review of the same day, and brought in step with
> the code as each phase was built: where a figure or a name was planned and came out otherwise, both stand. No agent can hear, so nothing here says that any sound is good.

**Progress:** phases 1 to 12 are built. The owner kept all 56 sounds of the first set and the 46 that follow, and picked
placement A for the sliders ("The header's seam"). Five of the 46 were kept and built in after phase 12 (`sound/scene.md`, "The rest").
Still the owner's: the last listening, checks 2 to 6 of "Final verification".

Marks: ✅ settled, ❔ open, ⭐ the recommended option. "Q3" is a question of the request. **Every type name here is new
unless a path of today's code stands beside it.** A number marked *start* is a first value to tune by ear. Every figure is
**counted** (from the code or the files), **measured** (a run gave it) or **estimated**; the word stands beside it.

## How to read this plan

| You are | Read |
|---|---|
| The owner | "The design in short", "The seams", "What the next change costs", "Phases", "What the owner decided" |
| A builder | this file whole; `sound/scene.md` for work in `listen`, `sound/mix.md` for work in `mix` and `play`; your phase in `sound/phases.md` |
| A reviewer | "Fixed for the whole feature", "Packages and types", "The seams", `sound/decisions.md`, and the phase's "Proved by" |
| The orchestrator | this file, then `sound/orchestration.md`, which binds how the session runs |

| File | Holds |
|---|---|
| [`sound/scene.md`](sound/scene.md) | the package `listen`: what each sound reads in the game, by which reader, its number, its tier |
| [`sound/mix.md`](sound/mix.md) | the packages `mix` and `play`: what starts, the numbers of the tables, the music, the output, the files |
| [`sound/phases.md`](sound/phases.md) | the preparation and every phase: files, what it needs, what proves it |
| [`sound/decisions.md`](sound/decisions.md) | the decision records and the ADRs they touch |
| [`sound/orchestration.md`](sound/orchestration.md) | how it is built: packages, waves, reviews, what the owner decides; the agents' briefs in `sound/briefs/` |

## Goal

The Storm Ridge gets music, ambience and effects, and the sounds every level shares are heard on every level. What is
heard follows the game and never changes it.

**Not in it:**
- the other five levels' own music, ambience and bosses (Q1); sound running backwards, and music that grows as a boss's
  health falls (Q18: both come with The Last Hour); music in the menu (Q9);
- making the sounds themselves, which goes on in rounds beside this plan;
- an order for `sig.victory` and `boss.end`, which can start together: both sound as their tiers say, and the owner listens for a clash after
  phase 10. If there is one, it takes one figure more in `CueRule` ("waits for the end of"), about 10 lines in `CueAdmission` that read it, and a row in the
  table of deviations, as `hush` has;
- tuning sound's performance, and metrics of its own ("Performance");
- left out on purpose, each a line in `TODO.md`:
  - a click for every button (`ui.click`), since keys bypass the buttons;
  - a crowd sound growing louder instead of being dropped, and a loop growing with the number of its sources;
  - a sound for a refused building place, since by Q13 it would need a sign first;
  - what should differ from tower to tower in shots and hits: the first pilot treats all towers alike (the owner's rule);
  - **a cue for a hit that armour absorbs** (the owner's idea, who said of round 2's Sniper shot: "good sound of non-crit hit on armored
    or plated enemy"). No state holds such a hit
    today: only `HitFeed` carries it, which has one consumer and is off while the damage numbers are (ADR 0040). It would take
    one kept mark in `td.enemy.MobMoments`, written where the hit's reduction is known, about 10 lines, and one read in
    `EnemySoundings`.

## The design in short

1. **A sound scene is described, then played**, as a frame is described, then painted. At each render pulse the game
   loop looks at the world and writes one immutable `SoundScene`: what is happening, and the situation the music follows.
2. **One-shots follow change, loops follow presence.** Each entry names its cue, whose it is and, if it happened at a moment,
   a number that rises with each new one. A higher number is a new sound. A loop that is listed sounds as soon as its sample is
   there, and stops when it is no longer listed.
3. **One method does one pulse.** The game, the preview and the performance harness call the same `RenderPulse.run`.
4. **The sound thread owns everything audible**: which voices play, the music's clock, the mixer and the output. It always
   runs, with sound muted, switched off or without a device.
5. **Tables hold what varies**: in `listen` which role has which cue, in `mix` how each cue may be heard.
6. **Audio is files**, committed beside the recipe they were made with (Q3).

**Threads and what crosses between them:**

```mermaid
flowchart LR
    subgraph loop[game-loop thread]
        driver[LoopDriver.render] --> pulse[RenderPulse.run]
    end
    subgraph edt[EDT]
        controls[key, switches, window]
        dev[dev panel's Sound row]
        ledger[a refused payment, on either thread]
    end
    subgraph sound[sound thread]
        desk[SoundDesk: follow, admit, mix] --> out[RetryingOutput]
    end
    subgraph loader[sound-loader thread]
        load[SampleLoader]
    end
    pulse -->|SoundScene, one volatile| desk
    controls -->|SoundLevels, one volatile| desk
    dev -->|SoundRequest, one queue| desk
    ledger -->|SoundRequest, the same queue| desk
    desk -->|SampleSource: a name wanted or a reload, one task each| load
    watch[sound-watch] -.->|what is asked of the driver and since when, one volatile| out
    load -->|SoundBank, one volatile| desk
    desk -->|SoundLog: its list and the late blocks, a volatile each| dev
    dev -->|SoundLog: whether anyone watches, one volatile| desk
    out --> line[(audio line)]
    out --> null[(null output)]
```

**The order of one pulse**, all of it on the game loop:

```mermaid
sequenceDiagram
    participant D as LoopDriver
    participant P as RenderPulse
    participant W as GameWorld
    participant F as BoardRenderer
    participant B as SoundSceneBuilder
    D->>P: run(game, time, alpha, seconds, speed)
    P->>W: note departures, publish the spell bar
    P->>F: build the frame
    P->>P: read the mood from the frame
    P->>B: build the scene
    P-->>D: frame and scene
    D->>D: publish each behind its volatile
```

## Fixed for the whole feature

- **The engine and the domain know nothing of sound.** Checkstyle's import map holds it.
- **Sound decides nothing.** It draws nothing from `RandomSource` and writes nothing the game reads. A take or a random
  thunder is picked from a hash of what sounds. The Checkstyle rule that bans the game's random in `td.ui` is widened to
  `td.sound`.
- **Sound tells no more than the player may see.** An enemy that never entered (`WalkReach.hasEntered()` is false: one that still waits, and one killed while it waited, as a caller's fall kills all it called) or is unborn
  (`MobPhase.isUnborn()`) gives no entry at all. An invisible enemy is drawn as a pale body and can be clicked
  (`docs/UI.md`, `docs/GAMEPLAY.md`), so hearing it tells nothing new.
- **Sound never stops a game that runs.** Missing built-in audio stops the start instead ("Failure").
- **Real time limits the crowd, never ticks.** Gaps and fades are counted in samples.
- **`td.sound.listen` obeys the frame build's rules**: no lambda, stream or `Optional.map`, an `Optional` read with
  `isPresent()` and `get()` in place, no state kept from pulse to pulse, the same accessors the frame builders use. The filter
  of the Checkstyle rule `frameBuildLambda` is widened to that package.
- **Only sounds the owner kept by ear are committed.**
- **Off until it can be controlled.** Until phase 8 sound is off unless the player turned it on with the mute key.

**Deviations from the repository's rules, each on purpose:**

| Rule | What the plan does | Why |
|---|---|---|
| `CLAUDE.md`: live checks only at the end of the feature | the owner listens between phases ("The owner's acceptance"). No agent runs the live game inside a phase; one `jtd-run` pass comes at the very end | how it sounds is what no test can assert, and unheard code must not pile up |
| `docs/DESIGN.md` §11: bad built-in content fails at start and never in play | a file that is there but fails to decode later, on the loader's thread, is logged once and its cue is silent | decoding every file before the window opens would take about 8 to 11 s of one core (estimated, below) |
| `docs/DESIGN.md` §9: no parameter without a second user | the figure `hush` in a cue's rule row has one user, the Nuke | the other way names the Nuke in the mixer's code |
| the same | three more figures of a cue's rule have one user each: `ownGap` and `takeByNumber` (the bond's count) and `neverRestored` (a wave's start) | the same reason: the other way names a cue in the mixer's code |
| the same | `Fight` and its parts come from one boss | they are a first shape, and the plan says so ("What the next change costs") |
| `GameLoop.stop()` joins without bound | the sound thread's stop, at the program's exit, waits 200 ms at most | nothing reads its state afterwards, and an exit must not hang on an audio driver |
| `CLAUDE.md`: "a tick or frame build slower than the base gets a fix" | for this feature a slower tick or frame build is reported as a figure; only a broken absolute limit gets a fix. The rule's text stays | the owner's word, quoted under "Performance" |

## Packages and types

The split is the frame's own: records, builders, painter.

```mermaid
flowchart TD
    td["td: RenderPulse, GameSound"] --> listen[td.sound.listen]
    td --> play[td.sound.play]
    td --> mix[td.sound.mix]
    td --> scene[td.sound.scene]
    listen --> scene
    listen --> world["td.world, td.tower, td.enemy, td.spell, ..."]
    play --> mix
    mix --> scene
    scene --> board["td.board, td.util"]
    mix --> board
    hud[td.ui.hud] -.->|plain values and callbacks, no import| td
```

| Package | Its secret | May import from `td` |
|---|---|---|
| `td.sound.scene` | what a moment's sound consists of, as values | `board`, `util` |
| `td.sound.listen` | where in the world each sound is read | `sound.scene`, the actors and the world; not `level`, `dev`, `save`, `ui` |
| `td.sound.mix` | what is heard of a scene: policy, music, arithmetic | `sound.scene`, `board`, `util` |
| `td.sound.play` | the machine: thread, outputs, files, decoder | `sound.mix`, `sound.scene`, `util` |

**85 types as built**, measured in files at the feature's end: `td.sound.scene` 11 (354 lines), `listen` 23 (1,527), `mix` 29 (3,053), `play` 9
(1,048), in today's packages 13 with `util/SeedScrambler` and `tower/CastMark` (1,239): 7,221 lines, with 15 new test files of 2,578 lines; 81 files of the game outside `td.sound` changed, the 13 among them (+1,862 -358). At wave 5's join it was 84 types and 7,166 lines. At wave 4's join it was 82 types and 6,766 lines, with 13 new test files of 2,452 lines. The tables below keep the
figure each type was planned by, corrected where a review changed the type. "Lines" are estimated one type at a time, with the trial's sizes as the measure (its mixer took 278 lines) and
today's frame builders beside them (29 to 576 lines). "Ph." is the phase that makes the type.

### `td.sound.scene`: 11 types, 415 lines

All immutable, made on the game loop, read by the sound thread.

| Type | Kind | Holds | Lines | Ph. |
|---|---|---|---|---|
| `SoundScene` | record | `int game`, `Situation situation`, `List<Sounding> soundings`, `boolean silent`. Factories `of(game, situation, soundings)`, what a game was found to be like, and `silent(int game)`: nothing sounds, the menu's scene too, and only what it makes says `silent`: a game's scene is never taken for it by what it holds (Fable review 1) | 35 | 1 |
| `Sounding` | record | `Cue cue`, `SoundSource source`, `OptionalLong number`, `OptionalDouble across`. Factories `happened(cue, source, number)` and `stands(cue, source)`; `at(double across)` places it | 60 | 1 |
| `SoundSource` | sealed interface | whose sound it is: `Enemy(long id)`, `TowerCell(int x, int y)`, `Slot(String key)`, and `game()` for what has no owner | 40 | 1 |
| `Cue` | enum | each sound's id and its `CueKind`: the first set's 56 values at once, 41 more in phase 11 as their sounds were kept (97 as built, 144 lines; 102 since round 6) | 110 | 1 |
| `CueKind` | enum | `ONCE`, `LOOP`, `SCATTERED` | 15 | 1 |
| `Situation` | record | `GroundMotif place`, `WaveStage wave`, `Optional<Fight> fight`, `boolean standstill`, `double speed`, `Ending ending`. Factory `at(place)` and `withX` copies; `menu()` is the place `GroundMotif.NONE`. **`isPaused()`** is true at the speed 0, as `TickSpeed` has it: the menu and a lost game are paused too, and an ending wins over it | 75 | 1 |
| `WaveStage` | enum | `BUILDING`, `RUNNING` | 10 | 1 |
| `Ending` | enum | `NONE`, `WON`, `LOST` | 10 | 1 |
| `Fight` | record | `FightStage stage`, `int force`, `Set<FightVoice> voices` | 35 | 1 |
| `FightStage` | enum | `STANDS`, `HELD`, `COUNTS`, `OVER` | 15 | 1 |
| `FightVoice` | enum | `FIRST`, `SECOND` | 10 | 1 |

- **No sentinel:** what only stands has an empty `number`, what has no place an empty `across`, and an owner is a value.
- **Cost, estimated:** an entry is at most four small objects, about 100 bytes. A full board gives about 110 entries, so about 11 KB
  a pulse, inside the 1 MB of a frame build.
- **`Fight` names no set of music**: the place picks the set. A second boss on a ground that has a fight's set already adds that field.

### `td.sound.listen`: 21 types, 1,440 lines

All on the game loop. `SoundSceneBuilder` is made once by `RenderPulse`; the readers are made anew for each pulse, as the frame
builders are, so they keep nothing between pulses. The tables are built once by one factory call that lists its entries.

| Type | Kind | Does | Lines | Ph. |
|---|---|---|---|---|
| `SoundSceneBuilder` | class | `build(PulseSight, BoardMood)`: asks each reader in a fixed order and returns the finished scene | 90 | 1 |
| `PulseSight` | record | `int game`, `int time`, `double speed`, `RoundSight round` | 20 | 1 |
| `RoundSight` | record | what only the engine knows: `Ending ending`, `OptionalInt decidedAt`, `int bonusesPaid` | 20 | 1 |
| `SoundingList` | class | what this pulse has heard so far, **one entry for a cue and source, the newest**: a reader adds every mark it finds. Turns "ticks since" into the tick itself, a pixel into `across`; from phase 6 it holds the crowd's window and the pulse's tick for every reader; from phase 11 `addKept` and `addStanding` are the one way a reader adds an entry with a place. Since the performance pass an entry is found by its cue and source in one ordered map, so a pulse no longer costs the square of its entries (110 lines as built) | 80 | 1, 6, 11 |
| `RoundSoundings` | class | waves, bonus, last life, outcome; refused casts (phase 7) | 110 | 1 |
| `PlaceSoundings` | class | what the place sounds like: the rows of `GroundAmbience` for the level's ground, with the board's mood and who is in the wave | 50 | 6 |
| `SituationReader` | class | the `Situation` | 60 | 1 |
| `TowerSoundings` | class, `TowerVisitor<Void>` | **only hands each tower to the reader of its kind**, as `td/ui/tower/TowerEffectFrameBuilder.java` does; makes the one `ShatterSoundings` that both readers of an ice tower ask | 90 | 6 |
| `SniperSoundings`, `BurstSoundings`, `MortarSoundings`, `ScorcherSoundings`, `AerieSoundings`, `ObeliskSoundings` | 6 classes | one tower kind's shots, hits, loops and what its spells do after their cast. The Beacon has none since phase 11: all it sounds is its spell's cast, which is read as every cast is (as built: 61, 111, 37, 64, 37, 64 lines) | 70, 85, 60, 40, 50, 40 | 6 |
| `ShatterSoundings` | class | `tw.shatter` from a tower's shatter marks, for both towers that shatter ice (24 lines) | - | 11 |
| `ZoneSoundings` | class | the ground: one entry a kind while a zone of it burns, at the mean of their places | - | 11 |
| `ZoneLoops` | table | a zone's `ZoneKind` → its loop | - | 11 |
| `EnemySoundings` | class | deaths, leaks, casts, dodges; one look at each enemy | 110 | 6 |
| `EnemyVoices` | table | `BodyArchetype` → its death cue and how it casts (`CastVoice`: in life, in death, at the wind-up); without a row, its death by rank and its casts as most cast (104 lines as built) | 70 | 6 |
| `GroundAmbience` | table | `GroundMotif` → its loops and its scattered cue | 50 | 6 |
| `TowerActSoundings` | class | what every kind shares: built, bought, tier, sold, spell ready; from phase 11 a spell cast by the player (`Tower.lastPlayerCast`) and a tower stopped | 110 | 7, 11 |
| `SpellCues` | table | a spell's `Term` → its ready cue and, from phase 11, its cast cue. `SpellCuesTest` asks every spell a tower offers for its row | 55 | 7, 11 |
| `TwinsFightReader` | class | the twins' cues and their `Fight`; takes the enemies and the standstill, not the world | 215 | 10 |

### `td.sound.mix`: 29 types, 2,730 lines

All on the sound thread (`@ThreadConfined(SOUND)`, a new owner) but for the values and tables, which are immutable, and the three
fields of `SoundLog` that the EDT shares ("Threading"). None knows a thread, a file or a device.

| Type | Kind | Does | Lines | Ph. |
|---|---|---|---|---|
| `SoundDesk` | class | made with a `SampleSource` and a `SoundLog`. `next(SoundScene, SoundLevels, byte[] block)`: one block of 10 ms, everything below in order. **The sound thread and the preview both call it** | 170 | 2 |
| `CueRule` | record | one cue's row: tier, bus, gain, how many voices it may have, and only where it has them `hush`, its own gap, `takeByNumber`, `neverRestored` | 90 | 2 |
| `CueRules` | table | `Cue` → `CueRule`, checked complete when it loads | 130 | 2 |
| `CueTier` | enum | the six tiers and their numbers, and from which speed on the crowd is thinned: the mixer's policy, no fact of the game | 70 | 2 |
| `SoundBus` | enum | `MUSIC`, `AMBIENCE`, `EFFECTS`, `OWN` | 20 | 2 |
| `SceneFollower` | class | compares two scenes: what starts, what goes on, what stops | 150 | 2 |
| `SoundMixer`, `Voice` | classes | sums the voices of each bus in `float`. The mixer gives a voice or says that none is free: `playOnce(...)` for what nobody holds, `loop(hold, ...)` for what is held | 260, 130 | 2 |
| `VoiceHold` | class | what whoever keeps a voice over blocks has of it: made once, over by itself once its sound is, so no holder lets go in time. A voice counts its uses and the hold remembers its own | 50 | 2 |
| `LoopPlayer` | class | has each loop sound for as long as the scenes list it, with its start and its end (`Cue.startId()`, `endId()`); the one user of the follower's loop queries | 130 | 2 |
| `TakePicker` | class | which take a cue plays: any at first, then any but the one it played last; told only once a voice was given | 35 | 2 |
| `GainRamp` | class | a gain on its way to another, by the sample | 50 | 2 |
| `SoftClip` | class | the master's curve; counts the samples it bent | 40 | 2 |
| `Sample` | record | `short[] frames`, `int channels` | 50 | 2 |
| `SoundBank` | class | every loaded sample by name, one immutable map | 60 | 2 |
| `SoundOutput` | interface | `boolean write(byte[] block)`, `OptionalLong framesPlayed()`, `void close()` | 15 | 2 |
| `SampleSource` | interface | where the desk's samples come from: `SoundBank bank()`, `void want(String name)`, `void reload()` | 15 | 2 |
| `SoundLevels` | record | `boolean silent`, `int music`, `int effects` | 40 | 2 |
| `SoundRequest` | sealed interface | `Refused`, `Play(Cue)`, `Reload` | 30 | 2 |
| `SoundLog` | class | the last 128 cues, played or not, with the reason: "played", "not loaded", "no voice free" and a loop's "ended" in phase 2, those of `CueAdmission` from phase 4 on. Also whether anyone watches, and how many blocks came late | 90 | 2 |
| `CueAdmission` | class | which of the starts is heard, which waits, why one is not; each cue's places and the crowd's count; the clock of the hush | 340 | 4 |
| `ScatterClock` | class | when what is scattered falls, by a hash and no chance; lets go of what plays of it as its cue leaves the scene | 85 | 4 |
| `BusLevels` | class | ducking, pause, standstill and the hush, bus by bus. It asks `Situation.isPaused()`, never the speed | 130 | 4 |
| `LowPass` | class | the pause's filter | 75 | 4 |
| `MusicSet` | record | tempo, bar, and per `MusicState` the gain of each stem; since phase 10 also its clock (the place's, or its own), how many bars its intro lasts, and for each stem how it plays (on and on, once, once to its end) and whose part of a fight it is | 205 | 9, 10 |
| `MusicSets` | table | `GroundMotif` → the level's set and its boss's set. A motif belongs to one level today; a second level on the same ground would share its music | 90 | 9 |
| `MusicState` | enum | `CALM`, `BACK`, `INTRO`, `STANDS`, `HELD`, `COUNTS`, `REBORN`, `FIGHT_OVER`, `SILENT` | 20 | 9 |
| `MusicDirector` | class | from the last state, the `Situation` and the frames passed: the next state and when it comes, by one table of rows a place, made once. No audio in it | 120 | 9, 10 |
| `MusicPlayer` | class | each set's clock, the stems' voices and fades; a stem that plays once starts as its state begins and is cut through its hold | 245 | 9, 10 |

### `td.sound.play`: 9 types, 1,105 lines

| Type | Kind | Does, on which thread | Lines | Ph. |
|---|---|---|---|---|
| `SoundFiles` | class | finds a name's takes, in the folder or in the jar; at the start checks that each cue and stem has one | 110 | 2 |
| `WavFile`, `VorbisFile` | classes | a file into a `Sample`; the second cuts at the length the file states | 80, 120 | 2 |
| `SampleLoader` | class, a `SampleSource` | decodes what is wanted and publishes the bank, on the executor it is given; `onItsOwnThread(files)` makes it with the game's: one daemon thread, `sound-loader`, begun with the first sound asked for | 160 | 2 |
| `SoundThread` | class | the thread `sound`: scene, requests, desk, output; tells `SoundLog` of each late block. `start()` and `stop()` | 150 | 3 |
| `RetryingOutput` | class | the line while there is one, the null output else; tries again; what the driver throws or refuses gives the line up and never ends sound. Sound thread, but for `watch()`, which a thread of its own calls twice a second: it tells of a call to the driver that hangs, once, before it closes the line, and judges nothing in a look that comes after a standstill of the whole program. `onThisMachine()` begins that watch itself as the first line is tried for: a caller has nothing to remember | 290 | 3 |
| `SoundWorker` | class, package-private | one daemon thread of its own for one part of the machine (the loader, the watch), which logs a task that fails, an `Error` too | 40 | 3 |
| `LineOutput` | class | the only file that names `javax.sound` for playing. Sound thread | 110 | 3 |
| `NullOutput` | class | takes a block and waits for the 10 ms it lasts, since the line's own wait is the thread's only pace | 45 | 3 |

### In today's packages: 11 types, 1,195 lines

| Type | Kind | Does | Lines | Ph. |
|---|---|---|---|---|
| `td.RenderPulse<F>` | class, package-private | one pulse; made by `TowerDefense`, by the harness and by the preview, each for its own thread | 90 | 1 |
| `td.GameSound` | class, package-private | what `TowerDefense` holds: the sound thread, the queue, and what the player chose (muted, away, the two volumes), kept as one `SoundChoice`, from which one method makes the levels. The machine's parts make their own threads in `td.sound.play` (Fable review 1): it makes no executor. EDT, but for the refused payment | 170 | 3 |
| `td.SoundChoice` | record | what the player chose: muted, away, the two volumes, each held in its range; the one place that reads it from `PlayerSettings` and keeps it there, writing only what differs | 70 | 8 |
| `td.ui.hud.DevSoundSection` | class | the dev panel's Sound row, on plain values and callbacks | 190 | 5 |
| `td.ui.hud.HeardSound` | record | a sound asked for and what came of it in words, as the row lists it. Its nested `Source` is who knows what was heard and tells it in values of the asker's making: `TowerDefense` passes `GameSound::heard` for it and names neither type, so its fan-out stays at 46 | 20 | 5 |
| `td.ui.control.HudSlider` | class, a `JSlider` | the fourth kind of control; it brings its own pointer and keys, and takes no look-and-feel | 230 | 8 |
| `td.ui.control.SliderTrack` | record | a slider's value from a pixel and a pixel from a value | 35 | 8 |
| `td.ui.control.KeyBinder` | class, static | makes a key of a component run something: the one copy of what stood in `ChoiceButton` and `DevShortcuts` and would have stood in the slider a third time; binds every code of a `GameKey`, so a key and the chip that shows it cannot part | 50 | 8 |
| `td.ui.hud.SoundSwitches` | class | the "Sound" button, the mute and the two sliders, on plain values and callbacks | 160 | 8 |
| `td.ui.hud.SoundPanel` | class, a `JPanel` | the opened panel: hangs under its anchor on the popup layer and takes itself down ("The header's seam") | 165 | 8 |
| `td.tower.aerie.MissileHit` | record | `Vec2 at`, `int tick`: a hit kept for a moment | 15 | 6 |

## The seams

### One pulse: `RenderPulse`

```java
final class RenderPulse<F> {
    RenderPulse(GameEngine engine, FrameSource<F> frames, Function<F, BoardMood> mood)
    Described<F> run(int game, int time, double alpha, double animationSeconds, double speed)
    record Described<F>(F frame, SoundScene scene) { }
    interface FrameSource<F> { ... }   // moves here from LoopDriver
}
```

`run` does, in this order: `towers().noteDepartures(animationSeconds)`, `spells().publishBar(engine.cellHighlight())`, the frame,
the mood of that frame, the scene. The first two are the calls `LoopDriver.render` makes today.

| Caller | Frame source | Mood | `game`, `speed` |
|---|---|---|---|
| `TowerDefense`, for `LoopDriver` | `boardRenderer::buildFrame` | `RenderFrame::askedMood`, the one place that says which mood of a frame is heard | the driver's `game`; `GameLoop.speedMultiplier()` |
| `PerformanceHarness` | its `BoardRenderer` | the same | 0; 1 |
| `SoundPreview` | its `BoardRenderer` | the same | the play's own count, raised where the game raises it ("Tools"); the script's speed |
| `LoopDriverTest`, three places | the constants it has today | `_ -> BoardMood.calm()` | the driver's |

- The outcome is read by a switch on `engine.outcome()` without importing `LevelOutcome`, as `KeyCommandRunner.level()` does:
  the import map lets only six files of `td` import `td.level`, and this one needs no more than the switch.
- **If the scene's build throws**, `run` logs it once with its stack and hands out `SoundScene.silent(game)` for the rest of that game; another game is another board and is tried again. Without
  this the loop would lose the frame too and log it 60 times a second (`GameLoop.runRender`).

### Every existing file that changes

**42 files, about 440 lines** for the first set, counted file by file with estimated lines (counted again on the branch after wave 3): 36 files and about 375 lines of the game's Java, one `CLAUDE.md`,
5 of the build and the tools. The table counts `src/main`, the build's files and one tool. Beside it one test changes, `LoopDriverTest`, in three places (phase 1).

| File, under `src/main/java/td/` unless it says otherwise | Change | Pattern it follows | Lines | Ph. |
|---|---|---|---|---|
| `LoopDriver` (245 lines) | takes a `RenderPulse<F>` in place of the `FrameSource<F>`; `render` calls `run` and publishes both; `scene()` beside `frame()`; `reset()` publishes the silent scene | `frame()` | ±14 | 1 |
| `GameLoop` | `double speedMultiplier()`, any thread. Sound keeps no copy of the speed | `animationSeconds()` | +5 | 1 |
| `result/LevelResult` | a component `decidedAt`, and `withDecidedAt` | its other `withX` | ±12 | 1 |
| `LevelResults` | passes the tick it is already given | | +1 | 1 |
| `PerformanceHarness` (513) | `build` calls `RenderPulse.run(...).frame()` where it called `buildFrame` | | ±14 | 1 |
| `ui/render/RenderFrame` | `askedMood()`: the mood the board is asked for, so that every maker of a pulse passes the same one | its other queries | +4 | 1 |
| `HarnessLoadout` | `funded(LevelDefinition)` becomes package-private, for the preview's real play ("Tools") | `newGame()` | ±1 | 2 |
| `TowerDefense` (577 of 600) | makes the pulse and `GameSound`; starts it in `installLevel`; `showMenu` calls `driver.reset()`; passes on a refused payment, the window left and entered, the key, the switches and the dev row | its other wiring | +41 | 1, 3, 5, 8 |
| `util/ThreadConfined`, `util/Threads` | the owner `SOUND`; the two threads' names | `GAME_LOOP` | +2, +2 | 2, 3 |
| `PlayerSettings` | the keys `sound`, `musicVolume`, `effectsVolume` | `DAMAGE_NUMBERS` | +6 | 3, 8 |
| `key/Key`, `ui/control/GameKey`, `KeyCommand`, `KeyInterpreter`, `KeyCommandRunner` | the mute key `V`; `SwitchKeys` gets a third `Runnable`; in phase 8 `GameKey` says its key codes to `KeyBinder` | the key `N` | +1, +10, +1, +2, +3 | 3, 8 |
| `ui/hud/PanelDev` (234), `ui/hud/DevHelpText` | the Sound row and its keys | the Numbers row | +41, +13 | 5 |
| `tower/burst/BurstBlasts` | `endFight` drops the stones in flight and keeps the blasts that landed; Javadoc | `mortar/MortarImpact` | ±4 | 6 |
| `tower/burst/BurstLightning` | the bolts leave the holder `Strikes`, so `endFight` drops only the jumps on their way; Javadoc | the same | ±8 | 6 |
| `tower/aerie/AerieImpact` | `land` is told the tick and keeps a `MissileHit`; `forgetOld`, `recentHits` | `BurstBlasts.recent` | +22 | 6 |
| `tower/aerie/AerieTower` | passes the tick on from `Guide.land`, which has it; keeps the tick a missile last left, at both places that launch; `settle` forgets old hits; two accessors | `stirredAt` | +14 | 6 |
| `tower/obelisk/ObeliskTower` | `boolean holdsAnyone()` over `fight.inside` | `addRuneReached`, which reads `fight.inside` for the frame build; in shape `silences()` | +4 | 6 |
| `ui/hud/GameScreen` | `onWindowEntered`, and `windowActivated` in the listener that is there | `onWindowLeft` | +14 | 8 |
| `ui/hud/ViewSwitches` | holds `SoundSwitches`; `buttons()` hands out its button as the third; passes the voice on ("The header's seam") | its two switches | +20 | 8 |
| `ui/hud/PanelHeader` (356), `ui/hud/PanelGameConsole` | the right part grows by the new button; `setVoice` passes the voice on to the switches; the console's comment on the speed buttons' width | `setVoice` | +15, ±1 | 8 |
| `ui/control/HudControls` | the sentence that names the kinds of control | | ±3 | 8 |
| `checkstyle-imports.xml` | the map ([`sound/phases.md`](sound/phases.md)) | | +50 | 1 to 3 |
| `checkstyle.xml` | `uiOnly` and `frameBuildLambda` widened (the second once more for `RenderPulse`, after Fable review 1); the control rule bans `new JSlider` and names four kinds (the owner's yes); from phase 11 the rule `castPayment`: a charge's payment is called by `AbilityBars` alone | | ±8, +11 | 1, 8, 11 |
| `pom.xml` | the Vorbis decoder | | +6 | 2 |
| `.gitattributes` | `*.wav binary`, `*.ogg binary` | | +3 | prep. |
| `.claude/skills/jtd-run/Driver.java` | sets `jtd.sound=off` | `jtd.logTimestamp` | +1 | 3 |
| `enemy/WalkReach` | `hasEntered()`: whether the mob ever went live, which the readers ask | its other queries | +5 | 6 |
| `tower/MomentMemory`, `tower/CLAUDE.md` | words only: a kept moment is for the presentation to tell of, the picture and the sound; a mark of what landed is no fight state | | ±8 | 6 |
| `tower/aerie/AerieSpellCaster`, `tower/burst/BurstSpellCaster` | **a cure, not a seam** (commit `07b6faf85`, phase 7's review): an Aerie's caster is bound to one stone, its aim and its charge, so that two questions cannot disagree when the EDT takes the stone between them; both keep the caster they made with `KeptAnswer` | `ScorcherSpellCaster`'s `Held` | ±125 | 7 |
| `tower/spell/SpellOffer` | a Javadoc: what `readySince` says | | ±3 | 7 |
| `util/RandomSource` | its scramble moves to the new `util/SeedScrambler`, which the mix uses too; bit for bit the same | | ±10 | 4 |
| `ui/hud/ChoiceButton`, `ui/hud/DevShortcuts` | lose their copies of the key binding to the new `ui/control/KeyBinder` | | ±32 | 8 |

- **No `GameHost` method, no new listener, no change to `GameEngine`, `Main` or `LevelPlay`.** (`AerieFactory` gets one argument in phase 11: it hands the bars to the Aerie's caster.) `EconomyListener.paymentRefused`,
  which `TowerDefense` already hears, passes the refusal on.
- **The deciding tick** goes into `LevelResult`, whose figures are "as of the tick that decided it": `LevelResults.of` is given that
  tick today. `RoundState` was the other place; it is copied on every change of a round, so it would carry the tick through
  six copies for one reader.
- **`GameScreen.onWindowLeft` holds one `Runnable`**, which the spells use. `TowerDefense` hands it one that calls both.
- **The Burst's change is seen as well:** the last blast and bolt of a wave are drawn, as the Mortar's already are. The owner wants it
  (Q21). No rule of ADR 0021 is touched, since nothing in the game reads a kept moment (ADR 0027). The line on fight state in
  `td/tower/CLAUDE.md` gets the exception.
- **The rest of the level (phase 11)** changed 36 files of the game's Java (+213, -122, measured at wave 5's join), added one type to it,
  `tower/CastMark`, and one sentence to `docs/ARCHITECTURE.md`. The plan had six files and about 24 lines; the rest came of three things the code asked for:
  - **The five marks of Q21:** `tower/ShatterBurst`, `aerie/AerieIce`, `scorcher/ScorcherIce` (shatters); `burst/BurstHexes` (bites and
    strikes; Javadoc in `BurstScene`, `BurstBlasts`, `BurstLightning`); `obelisk/ShadowCaster`; `obelisk/ObeliskTower` (the knell, whose
    `ticksSinceKnell` answers an `OptionalInt`: `ui/tower/ObeliskEffectFrameBuilder` and `ObeliskPoses` read it so). `scorcher/LingeringFire`: words.
  - **One kept tick:** `aerie/AerieTower` (the release). `RuneStriker` followed after phase 12, with `tw.obelisk.rune`.
  - **One place for a figure two readers worked out:** `obelisk/SunClock.ticksIntoDay` (the day's start; `ShadowCaster` uses it too) and
    `wave/WaveClock.tickOfWave` (`WaveAnnouncer` passes it on).
  - **A player's cast kept once** (`sound/scene.md`, "The rest"): `tower/AbilityBars.payForPlayerCast`, which spends the charge and keeps a
    `CastMark` (it reads the spell from the charge; the Scorcher, whose one charge serves every captive, names it); `SpellHolder.lastPlayerCast` and `ComposedTower` hand it out; `ability/AbilityCharge` (its payment is `payCast`, which the Checkstyle rule `castPayment` keeps to `AbilityBars`); `burst/BurstCasts` keeps the tower's last cast past a wave's end, as a mark. Every payer calls it
    where it called `spend()`: `aerie/AerieSpellCaster` (made in `AerieFactory`), `beacon/BeaconLightfall`, `burst/BurstSpellCaster`
    (made in `BurstTower`; `BurstClouds.formAt` answers where the cloud hangs), `mortar/MortarSpellCaster` (made in `MortarParts`;
    `AirStrike.fly` answers where the plane comes in), `obelisk/Menhir`, `scorcher/ScorcherSpellCaster` (`ScorcherTower`'s constructor
    takes the parts, to hand the bars on), `sniper/SniperSpells` (made in `SniperTower`). `scorcher/LooseMark`: one Javadoc line.
    The charge is spent at the same point of the same cast as before; four tests hold that a cast is not free.

**How many other types a class may know (at most 30):**

| Class | Knows today | What the plan does |
|---|---|---|
| `PerformanceHarness` | 29 | learns `RenderPulse`: 30, full. It names no type of `td.sound`, since it calls `.frame()` on what `run` returns |
| `PanelHeader` | 30, full | stays at 30: the new button comes in the list of `HudButton`s it already loops over ("The header's seam") |
| `AerieTower` | 28 | learns `MissileHit`: 29 |
| `TowerSoundings` | new | about 20: the visitor's types, six readers and `ShatterSoundings` |
| `BurstSoundings`, the widest reader | new | about 16 |
| `TowerDefense` | 44, a listed debt; 46 as built, in 577 of 600 lines | learns `RenderPulse` and `GameSound`. The debt list does not grow |

### The header's seam

✅ **The owner picked placement A** (2026-12-23): a "Sound" button beside the two view switches, which opens a small panel with the mute and the
two sliders. The facts are C's, read from the code (`controls-a.png` beside this plan shows it).

| What | How |
|---|---|
| The button | a `HudButton` that `SoundSwitches` makes; `ViewSwitches.buttons()`, still a `List<HudButton>`, hands it out as its third. `PanelHeader` loops over that list as today and learns no type: it knows 30 and stays at 30 |
| Its words | "Sound", and "Sound Off" while muted, as the two view switches show their state; held at the wider text's width, as `ModeSwitch` holds its button |
| The header's width | the right part is as wide as the console today and already over-full. It grows by the new button and its gap: `PanelHeader.speedButtons()` takes the width its buttons want, which is wider than `PanelGameConsole.WIDTH`, so no chip covers a glyph. The comment in `PanelGameConsole` that says the speed buttons are as wide as the console is corrected |
| The opened panel | a new type, `td.ui.hud.SoundPanel`: the mute and the two labelled sliders in the HUD's look. It hangs on the popup layer of its anchor's root pane (`SwingUtilities.getRootPane(anchor).getLayeredPane()`, as `td/ui/hud/SuggestionList.java` does), under the button, their right edges in line, placed by a line of its own (`TooltipPlacement` places beside a point, not under an anchor); a press outside it, Enter, Escape, the button again or the focus going elsewhere in the window takes it down, as `td/ui/sheet/ConfirmPopup.java` closes. A press on its own ground is its own: it has a mouse listener, or the press would go to what lies under it. Built once, shown and hidden |
| Who owns it | `SoundSwitches` makes the button and the panel and holds the values and callbacks; `ViewSwitches` holds `SoundSwitches`. Neither `PanelHeader` nor `GameScreen` learns `SoundPanel` |
| The keyboard | the sliders are reached with Tab while the panel is open; Enter or Escape takes the panel down and gives the focus back to the window: the panel binds both once, for whichever of its controls has the focus (`WHEN_ANCESTOR_OF_FOCUSED_COMPONENT`); the slider binds neither. Tab and Shift+Tab go round the panel's own controls (the panel is its focus cycle's root, and says so to the focus manager as it gains the focus). The mute's key works in the panel too, bound from the same `GameKey` its chip shows; the other game keys rest while the panel has the focus. The button itself shows no chip |
| The accent | `Hud` has no accent colour: the knob, the filled part and the lit mute take the level's voice, as the selected speed button does. `PanelHeader.setVoice` passes it on to `ViewSwitches`, which it already knows |

- **What it covers:** the panel is about 203 by 92 pixels and lies over the top right of the Info pane, never over the board.
- **How it looks is cheap to change** (the owner, 2026-12-23): the placement, the words and the sizes are decided here and listed in the build's report for the owner to look at together at the end.

### Start and stop

The same steps as `GameLoop` and `LevelLifecycle`: the constructor stores, `start()` makes a daemon thread, a flag ends it.

| Step | Where |
|---|---|
| Built, nothing runs. Every cue and stem is checked for its first take; a missing one throws `GameStartupException`, which reaches `Main` | `TowerDefense`'s constructor makes `GameSound` |
| Started | `installLevel`, beside `lifecycle.start()`: `GameSound.start()`. The first call starts the sound thread, which starts the watch where there is a line, and registers the exit hook; the loader's thread begins with its first task; a later call does nothing. The menu before the first level has no sound (Q9), so it needs no thread |
| Runs on | through every level and the menu |
| Stopped | the exit hook (`Runtime.addShutdownHook`) calls `SoundThread.stop()`: a fade of 20 ms, the line closed, at most 200 ms waited. The window is `EXIT_ON_CLOSE`, so there is no other place |

## Following the scene

The rules in full, with their diagrams, are in [`sound/mix.md`](sound/mix.md), "Following". What a first scene can hold is read from
`GameEngine.loadLevel`, `restore`, `restartWave`, `unloadCurrentLevel` and `clearBoard`, `LoopDriver.reset` and `forgetEnd`, and
`GameLoop.start` and `advance`:

| After | `game` rises in | The first scene can hold | One-shots taken as heard |
|---|---|---|---|
| a level loaded or restarted | `installLevel` → `driver.reset()` | nothing but the place: `unloadCurrentLevel` clears towers, enemies, waves, requests; the wave clock starts over with `endTick` 0; the speed is normal, so no tick falls before the first pulse (50 ms against 16.7) | none is there |
| a wave started again, a save loaded | `clearBoardUi` → `driver.forgetEnd()` | the towers put back, their bought nodes and tiers (no ready spell: a wave's start and its end renew every bar); bonuses paid; one life left; no enemy, no wave, no sale | these, rightly: the player did none of it now |
| the same, at fast or super fast | the same | also what up to 5 ticks brought, since the loop starts at the speed played | `sig.wave.start` could be one, below |
| a restore that fails early | the same | the game that ran on, unchanged | what stands in it. Nothing is lost: it was heard before |

- **One signal could be swallowed:** a wave the player sends in the first 16.7 ms after the loop starts again at fast or super fast. It is
  kept: the row of `sig.wave.start` is marked `neverRestored`, since no save and no restart holds a wave that runs (ADR 0021), so it sounds
  even in a first scene. The one case that does hold one: a load from the dev panel that fails early leaves the game as it was and still
  raises `game`, so a wave that is out sounds as started once more. Accepted, as the dev panel's skip is. No other signal can happen within 5 ticks of a cleared board.
- **Rain does not dip** as a wave is started again: the loop is listed in both scenes and goes on.
- **`reset()` publishes a silent scene** until the first pulse. For a level started again that is a few tens of milliseconds, in which the
  rain's fade of 3 s moves by about 2 %. That silent scene already carries the new `game`, but the follower counts a game's silent scene as no scene: the first scene that is not
  silent is that game's first, whether or not the sound thread happened to read the silent one, and nothing it holds sounds but what is `neverRestored`.

## The table of cues

Numbers and sources: [`sound/mix.md`](sound/mix.md), "The tiers". In short:

| Tier | At once | Too close to its last | Super fast (16.7×) | In a pause | Ducks music and ambience |
|---|---|---|---|---|---|
| Always heard | 1 to 2 | **waits, never dropped** | the same | plays out, dulled | yes |
| Own act | 2 | answered by the one just begun (40 ms) | the same | **starts, undulled** | no |
| Announcement | 1 | dropped | the same | plays out, dulled | yes |
| Crowd, every few seconds | 2 a cue | dropped | wider gap | rings out, dulled | no |
| Crowd, many a second | 3 a cue | dropped | **silent** (Q5) | rings out, dulled | no |
| Loop | 1 a cue | - | the same | the fight's fade out, the place's go on dulled | no |

- **A pause dulls everything but the player's own acts** (Q6), what rings into it included.
- **Before the Nuke's blast everything is silent for 0.2 s**, the owner's word: rain, wind, music, own acts and every other effect.
- **After a win** the board's last sounds play on under `sig.victory`. **After a loss** the enemies walk on in silence, and only leaks up to
  the deciding tick are listed. An ending lifts the pause's filter, so the pause a lost level sets does not dull `sig.defeat`.

## Threading

| What | Written by | How it crosses | Why it is safe |
|---|---|---|---|
| `SoundScene`, the speed in it | the game loop; the EDT in `LoopDriver.reset`, while the loop is stopped | one `volatile` in `LoopDriver`, read through `scene()` | immutable, one writer at a time, as `latestFrame` |
| `SoundLevels` | the EDT | one `volatile` in `GameSound` | values that agree in one snapshot |
| `SoundRequest` | the EDT; a refused payment on either thread | one `ConcurrentLinkedQueue`, drained at each block | no state shared. The EDT never touches a voice |
| A name wanted, a reload | the sound thread, through `SampleSource` | a task each, given to the loader's executor | no state shared: which names were asked for already is the sound thread's |
| What is asked of the audio driver (nothing, an opening, a line that plays, a close), with which output and since when | the sound thread; read by the watch on its own thread, `sound-watch` | one `volatile` reference in `RetryingOutput` to an object made for each line and each try, never for a block; its time is a `volatile` inside it | what must agree is one object. The watch closes a line whose write hangs, which any thread may do |
| That the sound thread is to stop | the exit hook | one independent `volatile` flag in `SoundThread` | the same |
| `SoundBank` | the loader fills a local map, then publishes | one `volatile` in `SampleLoader`, read through `SampleSource.bank()` once a block | a finished object |
| `SoundLog`'s list | the sound thread, only while someone watches | one `volatile` list | snapshot |
| Whether anyone watches the log | the EDT, as the dev row shows or hides | one independent `volatile` flag in `SoundLog` | it decides only whether the list is published |
| How many blocks came late | the sound thread: `SoundThread` tells the log | one independent `volatile` scalar in `SoundLog` | one writer, and nothing must agree with it |
| Voices, music clock, last scene, what waits | the sound thread | never leave it | `@ThreadConfined(SOUND)` |

- **The dev row gets plain values:** `GameSound` hands it the list as values of the row's own (`HeardSound`, which the row makes through `HeardSound.Source`) and the count, and passes on whether it shows. It knows no type of `mix`, and `GameSound` none of `td.ui`.
- **Pace:** the line's `write` waits for room; the null output waits by the clock. The thread needs no timer. Its priority is `MAX_PRIORITY`, the loader's `MIN_PRIORITY`; the watch's is the default, since it has to run while the sound thread is stuck.
- **A pause still pulses**, so no new scene for 2 s means that the loop is gone (`GameLoop` gives up after ten failed ticks): the loops fade
  out. The menu's scene is silent already.

## Failure

| What fails | What happens |
|---|---|
| A cue or a stem without its first take, at the start | `GameStartupException` naming all of them; `Main` ends the program. `SoundFilesTest` asserts the same before anything ships |
| A file that does not decode, on the loader's thread | one log line, the cue is silent. The exception `docs/DESIGN.md` §11 gets in phase 2 |
| A file in `jtd.sound.folder` that is missing or does not decode | one log line; the jar's takes play. The folder is a tool |
| No device, `LineUnavailableException` or `IllegalArgumentException` (the trial saw the second on a Java without sound) | one WARN, the null output, a try every 5 s |
| A device lost, a driver that hangs, sleep and resume | the line is closed and the null output takes over; a try every 5 s, and at once after a sleep. A device that only changed is not looked for ("Not known") ([`sound/mix.md`](sound/mix.md), "The output"). Never silent until a restart |
| The scene's build throws | silent scenes for the rest of that game, logged once a game; the next game's scene is built again, since another game is another board ("One pulse") |
| The sound thread throws | caught at its top, logged once, the line closed. Nothing waits for that thread |
| A block comes late | a gap is heard; `SoundLog` counts it, and the log tells of the first, and of how many as sound ends |

## What the next change costs

Simulated on the design, as `docs/DESIGN.md` §1 asks.

| You want | You touch |
|---|---|
| **Another take**, tried | its file in the folder of `jtd.sound.folder`, then "Reload" in the dev panel. No build |
| **Another take**, kept | `ship.py` writes it under the next number. No line of Java: a cue's takes are found by name |
| **A number tuned by ear** | the cue's row in `CueRules`, or its tier's |
| **A new cue** for something that already leaves a stamp | a value in `Cue`, a row in `CueRules`, one read in its reader, the files |
| **A new cue** for something that leaves none | the same, and one mark kept by `MomentMemory` in the class that makes it happen |
| **A new tower** | its method in `TowerSoundings` (the compiler asks for it) and its reader; its cues. Building, selling, upgrades and tiers sound without a change. A spell of its own: a row in `SpellCues`, with its ready cue and its cast cue, and a caster that pays through `AbilityBars.payForPlayerCast` |
| **A new enemy** | nothing: its death sounds by its rank. For a voice of its own, a row in `EnemyVoices` |
| **A second level's own sound** | a row in `GroundAmbience`, a row in `MusicSets`, its cues, the files. If it shares another level's ground, it shares that music too: `MusicSets` is keyed by the ground's motif. The memory is looked at again ("Settled after the cure") |
| **A second boss with music** | a reader beside `TwinsFightReader` and one line each in `SoundSceneBuilder` and `SituationReader`; a `MusicSet` in the row of its ground in `MusicSets`, with `withIntro` and a clock of its own. On a ground of its own `Fight` needs no field, since the place picks the set; `MusicDirector` needs no row for a fight of the same stages. More than two fighters with a voice each need new `FightVoice` values (phase 10's review). **More where the boss needs more:** The Last Hour's reversal and its steps by health change the player and the mixer, about 60 lines for the reversal (estimated) |
| **Another rule for a pause, a standstill or fast speed** | `BusLevels` or the tiers; every cue follows |

`Fight`, its stages, its force and its voices are a first shape, drawn from one boss. A second one may change them.

## Counts and sizes

One place for each figure; other documents cite this table.

| What | The first set, 56 sounds | All that is built for The Storm Ridge, 102 | How known |
|---|---|---|---|
| New types | 78 | 85 as built (82 at wave 4's join): phase 11 made `ZoneSoundings`, `ZoneLoops`, `ShatterSoundings` and the game's `CastMark`, and `BeaconSoundings` went | counted in files |
| New Java | 5,835 lines | about 6,225 estimated; 6,766 measured at wave 4's join, 7,166 at wave 5's, 7,221 at the end | estimated, a type at a time: scene 415, listen 1,440, mix 2,290, play 905, in today's packages 785. Phase 11 added 41 values, 41 rows and about 300 lines of reads |
| Existing files changed | 42, about 440 lines | 48, about 465 lines; as built 68 files of `src/main/java` outside `td.sound` and the 13 new ones, +1,862 -358 together | files counted, lines estimated; as built measured |
| of them the game's rules code | 9 files in `td.tower`, about 185 lines (an Aerie's caster rewritten to cure a race the scene build met), `enemy/WalkReach`, 5, and `LevelResult`, 12 | 15 files in `td.tower`, about 210, and the same 17 | the same |
| New tests | 11 classes, about 1,400 lines | the same; as built 15 classes, 2,578 lines | estimated, below; as built measured |
| Tools | `ship.py` 220 lines; the preview about 1,090: 580 in phase 2, then the mode `line` 40 (phase 3), a play's acts 30 (phase 7) and eleven more scene scripts of about 40 each (five in phase 4, two in 9, four in 10) | the same, and 411 lines in phase 11: eight scripts and three files of towers they play | estimated. The 580: `SoundPreview` 170, `SceneScripts` 40, `PlayScripts` 170, `WavOutput` 80, three scripts 120 |
| Audio in the repository | **15.2 MiB in 152 files** | 25 to 27 MiB; budget 40 | first measured, second estimated, below |
| Decoded in memory | **80 MB** | 126 to 149 MB; looked at again past 200 | first counted from the files' lengths, second estimated |
| Decoding, one core at low priority | 8 to 11 s | 17 to 22 s | estimated from the trial's 40 to 51 times real time |
| Garbage of that decoding | 1.4 GB | 2.9 GB | estimated from the trial's 3.3 MB a second of sound |
| Threads | 3 more: `sound`, `sound-loader`, `sound-watch`; and the exit hook's `sound-stop` while the program ends | the same | |
| New dependency | one, `j-ogg-vorbis`, 74 kB | the same | counted |

**How the sounds are counted.** The Storm Ridge can play 90 (the map's 94 hold four that the level cannot show). Less the button's click:
89. The one sound of a ready spell becomes eleven: 99. The Stormcaller and the Hexer get a throw of their own: 101. The Sniper gets a hit:
**102**. The first set is **56** of them, all kept. **46 remain**: 32 that sound once and 14 loops.

**The audio, kept takes only.** Measured on 2026-12-23: the kept masters under `audition/set1`, the short ones at their WAV size, the others encoded once
by ffmpeg 9.1 at Vorbis quality 5.

| Group | Sounds | Files | Seconds | In the repository | Decoded, 16-bit |
|---|---|---|---|---|---|
| Sound once, WAV mono, the flame's start and end with them | 50 | 132 | 103.7 | 8,934 KiB | 9.1 MB |
| Loops of towers and of the Thunder, Ogg mono | 3 | 7 | 42.0 | 374 KiB | 3.7 MB |
| Ambience, Ogg stereo | 3 | 5 | 92.1 | 1,472 KiB | 16.3 MB |
| `mus.ridge`, one stem, Ogg stereo | - | 1 | 128.0 | 2,033 KiB | 22.6 MB |
| `mus.twins`, seven stems, Ogg stereo | - | 7 | 160.0 | 2,730 KiB | 28.2 MB |
| **Together** | **56** | **152** | **525.8** | **15.2 MiB** | **79.9 MB** |

- Decoded: 44,100 frames × 2 bytes a second, times two for stereo: 88.2 KB and 176.4 KB.
- **All 102 at full length, estimated:** 32 more short sounds at the mean of the 50 (179 KiB, 0.18 MB) are 5.6 MiB and 5.9 MB; 14 loops at the mean of
  the three (125 KiB, 1.2 MB) 1.7 MiB and 17 MB; rain and wind at 90 s each 2.1 MiB and 23 MB more. That is 24.6 MiB and 126 MB. If the four long
  stems of the twins double to 64 s: 26.7 MiB and 149 MB.

## Tools

| Tool | Where | What it does |
|---|---|---|
| **`ship.py`** | `docs/features/sound/tools/` | the only way from a kept take into the game ([`sound/phases.md`](sound/phases.md), preparation A) |
| **A folder instead of the jar** | system property `jtd.sound.folder` | for trying new takes only. The takes lying there replace the jar's for their cue |
| **`jtd.sound=off`** | system property | the null output and nothing else changed: the thread, the follower and the log run the same |
| **The Sound row** | `DevSoundSection` | plays any cue; lists the last 12 cues, played or not and why; shows how many blocks came late; "Reload" |
| **The preview** | `.claude/skills/jtd-sound/td/`: `SoundPreview` (the entry and its modes), `SceneScripts` (finds a scene script by its name), `PlayScripts` (a real play of waves), `PlayedActs` (a real play of the player's acts, of a save loaded and of a wave started again), `WavOutput`, and the folder `scripts/` with one class a scene script; compiled by `mvn verify` with the other skills' tools | writes `target/sound/<name>.wav` and `<name>.cues.tsv`: time, cue, source, played or why not. The same bytes each time |

The preview lies in the package `td` of the skill's folder, as `.claude/skills/jtd-run/td/ui` does for `td.ui`, so it reaches package-private types.
It drives the same desk, the same `SampleLoader` and the same log as the game, and watches the log from the start. Its loader gets an executor that runs a task at once,
so a sample is there in the same block each time; a script that wants one late puts a `SampleSource` of its own round the loader's. With `line` it runs the game's `SoundThread` instead, and the loader has its own
thread as in the game, so that late blocks mean the same there. It has two kinds of script:

- **Scene scripts** are a timeline of scenes built by hand as plain data, for a boss fight's rare moments: both fall in time, the count runs
  out, the count is held. They need no game, so the mixer's side can be built and proved before a reader exists.
  Each is a class of its own in `scripts/`, the package `td.scripts`, and says by frame which scene and which requests come, and which sample comes late if one does. A phase that
  needs a script adds a file; `SceneScripts`, made in phase 2, is never edited again.
- **A real play** of ordinary waves, for the crowd, through a seam that exists: the harness's own parts. It takes the round, how many rounds, the speed, and the towers' tier and
  picks as arguments, and runs `RenderPulse.run` 60 times a made-up second, carrying a boss's turn with a `Standstill`, as the harness does. **`LevelPlay` gets no
  overload and no cheats.**

**How a real play is loaded and funded**, from the code of `HarnessLoadout`, `PairedTowers` and `HarnessPlay`:

| Step | By | Today |
|---|---|---|
| The level: The Storm Ridge | `PlayScripts` finds it by its name in `new BuiltInLevelCatalog().levels()`. The harness's own loadouts do not serve: but for a boss's they play the level with the most cells to build on | public |
| Two of every tower | `PairedTowers.of(HarnessLoadout.funded(level), tier, picks)`: it measures on a trial engine that has the money and is thrown away. The two of a kind take opposite sides of a fork; `picks` go to the first | `of` package-private; **`funded` private: the one word that changes** |
| Funded, built, landed | a `HarnessLoadout` made from the level, those towers and `engine -> HarnessPlay.from(engine, round)`, then its `begin(HarnessLoadout.newGame())`. `newGame()` is seeded and casts its own spells; `begin` grants the credits, ignores the gates, makes lives unlimited, builds, and lets 60 ticks pass before the first pulse | package-private |
| The waves | `HarnessPlay.send()` before each tick: it sends the next wave as soon as one is cleared. `PlayScripts` stops once the rounds it was asked for are cleared | package-private |

- **Lives are unlimited in it**, so a real play never lists `sig.life.last` or `sig.defeat`.
- **A clear and the next wave's start are one tick apart in it.** At normal speed a pulse falls between them; at fast and super fast it may not, and then no `sig.wave.clear` is listed. In the game the
  player sends the wave, so there it is no fault.
- **Its `game` is the play's own count, raised where the game raises it:** a level loaded, a wave started again, a save loaded. The game does it in `LoopDriver.reset` and `forgetEnd`, while the loop is
  stopped, so no pulse sees the new board under the old number. `PlayedActs` holds that one rule: `PlayScripts` plays one game.

**What its report says:** peak and loudness by `sounds.py`; the samples the soft clip bent; each block's time and bytes; with `line`, which writes to the machine's line at
master gain zero, also the buffer's delay, the late blocks and the longest pause of the garbage collector.

## Performance

**Sound is built whole first and tuned afterwards.** Asked on 2026-12-23 whether the harness's row "Frame build" may rise by 0.2 ms and 64 KB for sound, the owner answered (in Czech; translated):

> "I do not bother with thorough optimisation and frequent measuring of strict limits for now. Premature optimisation is the root of all evil. So do only healthy checks along
> the way and implement with the best intent, but do not spend time on optimisation yet; finish the whole feature end to end. Since you will not be changing the graphics and rendering of
> things already finished and optimised, performance and all metrics of sound can be tuned separately afterwards. We will make tools for that and attend to it later."

**What is read, and what it decides:**

| What | Read from | A gate? |
|---|---|---|
| The tick, and the whole pulse: frame and scene | `PerformanceHarness`, the rows "Tick", "Frame build" and "Frame alloc". The last two cover `RenderPulse.run` from phase 1 on. **Two sanity runs**, after phase 6 and in phase 12, besides the base stored before the first code | only the absolute limits of `CLAUDE.md`: tick ≤ 1 ms; frame build ≤ 2 ms and ≤ 1 MB at p99. A broken limit gets a fix |
| A late block | the preview with `line`, from phase 3 on | **yes**: none later than the reserve, about 20 ms, since that is a gap one hears |
| One block of 10 ms: its time and its bytes | the preview | no. The trial, for a block of 512 frames: 28 µs median and 104 µs p99 in its second run, at `MAX_PRIORITY`; in its first, at normal priority and under a heavier load, p99 up to 4.8 ms and one block of 51 ms |
| Our buffer's delay: frames written less frames played | the preview with `line` | no. 40 ms of buffer by design; 69 to 70 ms measured on the owner's machine, of which about 30 may be the lag of the position the driver reports |
| The longest pause of the garbage collector | the same | no |
| Memory | the loader's log line | no. Past 200 MB the question of O1 is asked again |

- **The performance pass at the feature's end** (the owner's word of 2026-12-23, late: a thorough review and profiling of the whole of sound, and optimisation where a regression shows). Measured
  against the commit before sound, base and new in turn: the game's checksum the same; the tick the same; "Frame build" +12 % at the median, of which about half is the scene and the rest the two calls the
  game always made before a frame and the harness now times with it. Cured: the list of a pulse found an entry by walking all it held (the square of its entries; the scene's p99 0.028 ms, now 0.015 ms, its
  median 0.010 ms, now 0.007 ms, at 3.6 KB more a pulse), and the follower on the sound thread looked for each entry of a scene from the start of the last one. The pulse's own median hardly moved by it
  (+12 % to +11 %): the cure is for a board that grows. Built, measured and not kept, since `docs/DESIGN.md` section 13 bends structure only for a path over its budget and the frame build stands at 15 % of
  its own: an index chained through an array in place of the map (the pulse's median 3 % lower, 5 KB fewer a pulse) and a spell's charge kept in three casters (the tick's median 3 % lower). Both are in the
  history, in the commit "Find a sounding by its source, build only what is listed, and keep a spell's charge until the mechanics change". New tools: the harness's rows "Sound scene" and "Scene alloc", and a log line for a late block. What a read-only
  review found sound and what it left open is in `TODO.md` (the open line, the kept samples, limits and a base for the sound thread's figures).
- **The scene has no budget of its own.** What a run shows beside the limits is reported as a figure, a rise over the base too. The harness's verdict may say `SLOWER THAN THE BASE`,
  since the pulse does more than it did and the towers keep a few marks more; for this feature that is a figure and no fault (the table of deviations).
- **The harness changes in phase 1.** Today it calls `buildFrame` only and makes neither of the two calls before it. So the base is stored on unchanged code first.

**What holds all the same, because it is structure and not tuning:**
- a block of the mixer allocates nothing. The exceptions are a block that asks for a name for the first time, and one in which a cue is listed while someone watches the log;
- decoding runs on the loader's thread at low priority;
- `listen` is built by the frame build's rules ("Fixed for the whole feature").

**Afterwards:** phase 12 writes one `TODO.md` entry, "Sound's performance and its own metrics". **Where:** `RenderPulse.run` and `td.sound.listen`, `SoundDesk.next`, `SampleLoader`, `PerformanceHarness`, the
preview. **Approach:** first the tools: the scene timed apart from the frame, and a stored base for the preview's figures. Then measure what a scene costs in time and bytes on a full board, a block's
time under load, the delay of the buffer, the decoding and the memory; set limits from what is measured, and tune only what breaks one.

## Tests

By ADR 0025: how a sound is chosen, mixed or timed is a look. Kept are the tests whose defect does harm, or that are too rare or fiddly to meet in play.

| Test | Proves | Lines | Ph. |
|---|---|---|---|
| `td.RenderPulseTest` | a seeded play with a whole pulse after every tick ends as one without; an enemy that never entered has no entry, one killed while it waited included (an unborn body's silence is `TwinsFightReaderTest`'s, where a standing cue can break it); a leak and an ending stand however many ticks pass between two pulses; a leak after the deciding tick is not listed, the deciding one is; each of the six signals of the round is listed as its moment comes; a scene that cannot be built costs no frame and is silent for the rest of its game (the row "The scene's build throws" of "Failure": it guards the game loop, not a look) | 240 | 1, 6 |
| `sound.listen.SoundingListTest` | one entry for a cue and source: a higher number takes the held one's place, anything else is dropped; another cue or source is another entry. The one contract between the readers and the follower | 70 | 1, 6 |
| `sound.mix.SceneFollowerTest` | every row of "Following", on plain values: change and presence, a sample that comes late, another game, `neverRestored`, a scene gone stale | 140 | 2 |
| `sound.mix.SoundMixerTest` | a loop's join and a stem's step across blocks are exact to the sample | 130 | 2 |
| `sound.play.SoundFilesTest` | each cue and stem has take 1; no number is skipped, since a gap would hide the takes behind it; every file reads; every file belongs to a cue or a stem | 70 | 2, 9 |
| `sound.play.SoundThreadTest` | an output that fails, a desk that throws: the thread ends and the caller goes on; `stop` ends it. Fakes, no sleeping | 130 | 3 |
| `sound.play.RetryingOutputTest` | the output's states, with a made-up clock | 80 | 3 |
| `sound.mix.CueAdmissionTest` | an always-heard cue starts within a gap of its last whatever their number; at every cap it and an own act still start | 130 | 4 |
| `ui.control.SliderTrackTest` | value from pixel, pixel from value, the ends | 50 | 8 |
| `td.SoundChoiceTest` | what the player chose survives the settings file; only what differs is written; muted and away never undo each other; a volume stays in its range | 75 | 8 |
| `sound.mix.MusicDirectorTest` | the tables of the level's music and of the fight's, a row a case | 130 | 9, 10 |
| `sound.mix.MusicPlayerTest` | when the music forgets the last wave: silent, it does; in a wave's course it does not; a stem that plays to its end outlasts its own level's ending and is let go as its place is left | 150 | 9, 10 |
| `sound.listen.TwinsFightReaderTest` | on fixtures: nothing is heard of a body until it has broken out of the one before; both fall in one tick, a kill during the intro, a skipped standstill, a frozen count, a rebirth | 295 | 10 |

**No test for "the same scenes give the same takes":** the harm would be a draw from the game's random, which the widened Checkstyle rule bans, and that a script renders to the same bytes twice is proved in phase 2.

No test opens a line: only `RetryingOutput` makes a `LineOutput`, through a factory the test replaces. `mvn verify` needs no sound device.

## Phases

Details in [`sound/phases.md`](sound/phases.md). Arrows are what a phase needs to be built; the real plays of 6 and 7 are run once 2 stands. **Who builds which phase, in which wave, and when it counts as done:**
[`sound/orchestration.md`](sound/orchestration.md).

```mermaid
flowchart LR
    A[A Kept audio] --> P2
    B[B Skill]
    C[C Two placements] --> P8
    P1[1 Scene] --> P2[2 Mixer, preview]
    P2 --> P3[3 First sound]
    P2 --> P4[4 Who is heard]
    P2 --> P9[9 Level's music]
    P3 --> P5[5 Dev row]
    P4 --> P5
    P1 --> P6[6 Towers, enemies]
    P6 --> P7[7 Own acts]
    P6 --> P10[10 The twins]
    P9 --> P10
    P3 --> P8[8 Controls]
    P7 --> P11[11 Rest of the level]
    P5 --> P11
    P8 --> P11
    P10 --> P11
    P11 --> P12[12 Wrap-up]
```

| # | What there is after it | New types | New lines | Tests | Waits for |
|---|---|---|---|---|---|
| A | the kept audio in the repository, with its notices | - | `ship.py` 220 | - | nothing |
| B | the skill `jtd-sound` | - | - | - | nothing |
| C | two pictures of the sliders | - | - | - | nothing |
| 1 | the game describes what can be heard; nothing plays | 18 | 885 | 140 | nothing |
| 2 | scene scripts and a real play become a WAV and a list | 24 | 2,095, and the tool's 580 | 340 | A |
| 3 | **the first sound in the game**: six signals of the round, and a refused payment. Off until `V` turns it on | 6 | 795 | 210 | nothing |
| 4 | gaps, caps, waiting, ducking, the pause, the hush | 4 | 605 | 190 | nothing |
| 5 | sounds are tried without a build | 2 | 210 | - | nothing |
| 6 | every tower's shot and hit, enemies, ambience | 13 | 770 | 80 | nothing |
| 7 | building, buying, selling, refusals; which spell is ready | 2 | 165 | - | nothing |
| 8 | the mute and two sliders. **From here sound is on at the first start** | 6 | 720 | 125 | nothing: the owner picked placement A, and the header's seam is written down |
| 9 | the level's music | 5 | 500 | 90 | nothing |
| 10 | the twins' fight | 1 | 215, and about 290 more in the music's types | 380 | nothing |
| 11 | every upgrade, spell and enemy of the level | - | about 390 | - | **the owner's keep**: a cue enters the table only with its files |
| 12 | the docs, the live pass | - | - | - | the owner's last listening |
| | **Together** | **82** | **6,766 measured at wave 4's join, then 390** | **2,452 measured** | |

**Side by side, once phase 1 stands:** 2 → 3, 4, 9 in `mix` and `play`, and 6 → 7 in `listen`, share no file but `TowerDefense`, the import map and the docs `DESIGN` and `TOOLING`. Within
the first, 4 and 9 both add their own steps to `SoundDesk`, each at its numbered place ([`sound/mix.md`](sound/mix.md), "One block"). The
slider of phase 8 needs nothing but C.

### The owner's acceptance

Between phases the owner plays the game with sound on. No agent does.

| After | The owner listens for |
|---|---|
| 3 | **does the click that sends a wave sound late?** The next tick takes the click, up to 50 ms at normal speed, so it is asked again after 7, where a build needs no tick. The device's own delay cannot be measured without an ear or hardware. If yes, in this order: a buffer of 20 ms; the other mixers Java lists; then a native audio library, which is the owner's choice, since a new dependency is |
| 4 and 6 | a full wave: too full, too thin, something missing; the pause; the Nuke |
| 8 | the sliders' range |
| 9 and 10 | how the music gives way and returns; the twins' fight; whether the victory and the boss's end clash |
| 11 | a whole level: does it tire |

The Nuke's 0.2 s is by design and is no delay.

## Decisions

The records: [`sound/decisions.md`](sound/decisions.md).

| D | Decided | ADR |
|---|---|---|
| D1 | A sound scene is described each pulse, then played; there are no sound events | 0055 |
| D2 | One-shots follow change, loops follow presence; the player's acts are read from the state too | 0055 |
| D3 | One line and our own mixer; a block of 10 ms, a buffer of 40 ms; a soft clip, no limiter | - |
| D4 | One output seam with a null output; what fails is silent and tried again; missing built-in audio stops the start | 0055 |
| D5 | Sound ships as finished files, found by name; the build renders none | 0054 |
| D6 | Decoded sound is kept for the application's life, by file | - |
| D7 | One method does one pulse, for the game, the preview and the harness | - |
| D8 | Roles map to cues in `listen`, numbers to cues in `mix` | - |
| D9 | The slider is a fourth kind of control | - |

## Docs, ADRs and `TODO.md`

The two ADR numbers are the next free ones today, in the order the records are written. A number `main` takes in the meantime is given up: ours takes the next free one, in every document that cites it.

| File | Change | Phase |
|---|---|---|
| `docs/adr/0054-sound-ships-as-finished-files.md`, its row in `docs/adr/README.md` | new, D5 | A |
| `docs/adr/0055-a-sound-scene-is-described-then-played.md`, its row; the status line of 0009 | new, D1, D2, D4 | 3, where it becomes true |
| `NOTICE` (new, at the root), `README.md` ("How it is built", "Licence"), `src/main/resources/sound/NOTICES.txt` | who made the sound (Q20); that some audio is not plain Apache-2.0 | A; J-Ogg's sentence in 2 |
| `.claude/skills/jtd-sound/SKILL.md` | new | B |
| `docs/DESIGN.md` §2, §11 | the packages' rows, "outside" gains `sound`; the loader's exception | 1 to 3; 2 |
| `CLAUDE.md`, "Working here" and "Threading" | in the budget line "frame build" becomes "frame build, the sound scene with it", and its rule on a slower build stays as it is; the sound thread's line | 1; 3 |
| `td/sound/CLAUDE.md` | new: gaps and fades are counted in samples; what the parent map does not check of `listen`; a cue is a value, a row, a read and its files | 1 |
| `td/tower/CLAUDE.md` | a kept mark outlives `endFight` (ADR 0021, 0027); from phase 11 the sentence speaks of a moment the tower made, and the bar's sentence names `payForPlayerCast` | 6, 11 |
| `docs/ARCHITECTURE.md` §3 and a new section | the two new threads, the scene's way | 3 |
| `docs/TOOLING.md` | what the harness's rows cover, the preview, the properties, the dev row | 1, 2, 3, 5 |
| `docs/GAMEPLAY.md`, the window's welcome text | the mute key; the controls; what is heard | 3, 8 |
| `docs/UI.md` | the slider; that sound is never the only signal (Q13) | 8 |
| `TODO.md` | what "Not in it" lists for it; a sound for a downgrade; "Sound's performance and its own metrics" ("Performance") | 12 |
| the request and this plan | moved to `shipped/` | 12 |

## Final verification

One live `jtd-run` pass, with `jtd.sound=off`, for the Swing wiring; the rest is the owner's.

| # | Check | What no test can assert |
|---|---|---|
| 1 | `jtd-run`: the slider by mouse and by keys, the mute's button and key, the dev row, the window left and entered | Swing wiring and layout |
| 2 | A whole level on laptop speakers, then on headphones, by the owner | whether any of it is good; whether it tires |
| 3 | The twins at normal and at super fast speed, by the owner | whether music and board turn as one moment |
| 4 | Headphones pulled out in play; the laptop put to sleep and woken | what this machine's driver does |
| 5 | Half an hour of play beside a full build in another window | gaps under real load, and drift |
| 6 | The window closed during loud music | whether the exit clicks |

## What the owner decided

The answers in full, in the owner's words, are in the request. What they mean here:

| Decided | What it means for the plan | Phase |
|---|---|---|
| **Q1**, **Q15** The Storm Ridge first, then The Last Hour | nothing in the code | - |
| **Q2** level music near in calm moments, 18 dB back in a wave; direction C round a solo cello | `mus.ridge` is one stem; `MusicDirector`'s table | 9 |
| **Q3** finished files beside their recipes | D5 | A |
| **Q4** a mute and two volumes; after the review: by **a slider** | `HudSlider`, D9 | 8 |
| **Q5** raised speed thins the crowd, the music keeps its tempo | the tiers | 4 |
| **Q6** a pause is dulled | `LowPass`; every bus but the own acts' | 4 |
| **Q8** the boss's music follows the fight's phases | `Fight` | 10 |
| **Q11** ambience may be invented | wind and far thunder | 6 |
| **Q12**, **Q20** licences, who made it | notices, `README` | A |
| **Q16** all the level can play | 46 more cues | 11 |
| **The first pilot**: every tower a shot and a hit, all alike; the Aerie at every missile | [`sound/scene.md`](sound/scene.md) | 6 |
| Round 2: the Obelisk hums only while an enemy is inside, 16 dB lower; a sound for each ready spell | `holdsAnyone()`; eleven cues | 6, 7 |
| **The Nuke**: for 0.2 s everything is silent | `hush`, on every bus | 4 |
| **The saved mix** (effects and ambience 30 dB down) was only listening | not taken over; every bus starts at the level its sounds were made at | - |
| **Round 3**: everything kept, the Sniper's shot 4 dB lower | gains in `CueRules` | 2 |
| **Q18** the calmer pause now, the other two wishes with The Last Hour | - | - |
| **Q21** a wave's last blast and bolt drawn and heard | the Burst keeps its marks; five more in phase 11 | 6, 11 |
| **No optimisation yet** (after the verification) | no budget for the scene, two sanity runs, one `TODO.md` entry: "Performance" | 6, 12 |

**For The Last Hour, not built here:** as time turns back, the ambience is always reversed, the music only if it sounds natural at its true
pitch, effects never.

**Defaults taken, overrule any:**

| Default | Overruling it changes |
|---|---|
| **Q7** silence while the window is not in front | one line |
| **Q9** silence in the menu | a scene written by the EDT, and a piece of music |
| **Q10** a warning, once, at one life | a row less |
| **Q13** sound is never the only signal | nothing here |
| **Q17** on at the first start, volumes at 70 (*start*), once phase 8 is in | one default |
| `tw.burst.arc` sounds from phase 11 also at the lightning's jumps and the cloud's bolts. A Static discharge and a branded enemy's burst are not heard as such (`TODO.md`) | sounds of their own there, or silence |

## Settled after the cure

Two spots where a decision met the code or its own figures. Both are decided (2026-12-23): O1 by the orchestrator, O2 by the owner's answer.

| | What | Decided |
|---|---|---|
| ✅ **O1** | **Samples kept for the application's life, against a mark of 200 MB.** The Storm Ridge alone fits (80 MB now, 126 to 149 later). A second level with ambience and music of the same length adds about 90 to 110 MB (estimated) | **As decided (D6).** The package that brings a second level's sound looks at the memory again; dropping a level's music and ambience when another level loads is about 10 lines in `SampleLoader` then. No second user today |
| ✅ **O2** | **The harness calls a slower frame build a fault**, and `CLAUDE.md` says the same. The scene adds work to that very row | **The rows cover the whole pulse, and only the absolute limits bind.** The scene gets no budget of its own, and a rise is a figure in a report, no question: "Performance". The harness is not split now; tools for sound's own figures come afterwards |

## Not known

Nobody can say these before the phase that meets them:
- what this machine's driver does when a device is changed or lost, or after a sleep: the trial did not try it (phase 3, the owner);
- whether a new default device is followed. Java's list of devices is not fresh (the build's review read it in the JDK: the names are read anew only where their number changed), and asking for it is a call into the driver that nobody could watch, so the build asks for no list: a new default device is taken only if the system moves the stream itself, or once the old one stops (phase 3, the owner);
- everything on Linux and macOS;
- what only the ear can settle: the request, "What is still left to the ear".
