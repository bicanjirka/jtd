# Plan: Sound

> **Proposal, nothing is built.** Implements [`docs/features/FEATURE-sound.md`](../features/FEATURE-sound.md) (the
> request). Branch `sound`, written against `3c7ab196f` on 2026-12-23, from reading the code. No build, test or game
> was run for it. No agent can hear, so nothing here says that any sound is good.

**Progress:** none. The next step is the owner's: listen, then answer the questions under "Open".

Marks: ✅ settled, ❌ dropped, ❔ needs the owner, ⭐ the recommended option. "Q3" is a question of the request, "T1" a
technical gap of this plan. **Every type name marked *new*, and every number marked *start*, is proposed**: a *start*
number is a first value to tune by ear.

## How to read this plan

| You are | Read |
|---|---|
| The owner | "The design in short", "What it changes in today's code", "Phases", "Open" |
| The builder | this file whole; `sound/scene.md` and `sound/mix.md` before phase 1; your phase in `sound/phases.md` |
| The reviewer of a phase | "Fixed for the whole feature", "Decisions", and the phase's "Check" |

| File | Holds |
|---|---|
| [`sound/scene.md`](sound/scene.md) | what each of the 41 sounds reads in the game, its key, its tier, and the change it needs |
| [`sound/mix.md`](sound/mix.md) | the table of cues and its numbers, the music's states, the mixer, the device, the files |
| [`sound/phases.md`](sound/phases.md) | every phase: files, tests, check, what it waits for |

## Goal

The Storm Ridge gets music, ambience and effects, and the sounds every level shares are heard on every level. What is
heard follows the game and never changes it.

Not in it: the other five levels' own music, ambience and bosses (Q1 ⭐); sound running backwards (Q18 ⭐: it comes with The
Last Hour); music in the menu (Q9 ⭐); making the sounds themselves, which goes on in rounds beside this plan.

## The design in short

1. **A sound scene is described, then played**, as a frame is described, then painted. At each render pulse the game
   loop looks at the world and writes one immutable `SoundScene` (*new*): what is happening, and the situation the
   music follows.
2. **One rule decides what starts.** Each entry names its cue, whose it is, and a number that rises with each new
   happening (a tick, a count). The sound thread compares the scene with the last one it heard. A higher number, or an
   entry that was not there, is a new sound. An entry that stays the same is silent.
3. **The sound thread owns everything audible**: which voices play, the music's clock, the mixer and the machine's line.
4. **A table of cues** says how each may be heard: its tier, how many at once, how close together, and what raised speed
   does to it.
5. **Audio is files**, committed beside the text they were rendered from (Q3 ⭐).

```mermaid
flowchart LR
    subgraph loop[game-loop thread]
        frame[BoardRenderer.buildFrame] --> build[SoundSceneBuilder]
        world[GameWorld] --> build
    end
    subgraph edt[EDT]
        acts[refusal, button]
        settings[volumes, speed, window left]
    end
    subgraph sound[sound thread]
        follow[SceneFollower] --> admit[CueAdmission]
        follow --> music[MusicPlayer]
        admit --> mixer[SoundMixer]
        music --> mixer
    end
    build -->|SoundScene, one volatile| follow
    acts -->|cues, a queue| admit
    settings -->|SoundLevels and scalars, volatiles| mixer
    loader[sound-loader thread] -->|SoundBank, one volatile| mixer
    mixer -->|blocks of samples| line[(SourceDataLine)]
```

## Where the code changed the direction this plan was given

| The direction | What the code says | What the plan does |
|---|---|---|
| A stable key per moment, remembered by the sound thread until it leaves the scene | Marks have no id, several can share a tick, and a spell's readiness or a purchase is a count with no stamp | One number per cue and source, compared with the scene before. The last scene is the whole memory. It also covers what would have needed a comparison in the builder |
| Two lists, moments and what sounds on | The cue itself says whether it is a loop | One list |
| The player's own acts go from the EDT as requests | A tower built, sold or upgraded in pause is in the roster at once (`TowerRoster.all`, `departed`, `Tower.upgrades`); only its *stamp* waits for a tick | Build, sell and upgrade are read from the state, with no call site at all. Only a refused payment and a button's click use the queue. Cost: up to one pulse, 17 ms, later |
| The scene is built in `LoopDriver.render()` after the frame | `LoopDriver` takes a `FrameSource` that builds the frame, and `TowerDefense` hands it one | The scene is built in that source, right after the frame. `LoopDriver` gains one getter |
| No public generation number exists | `LoopDriver.game` is one: `forgetEnd()` raises it for a level load, a restart, a wave started again and a loaded save | It gets a getter and is part of the scene |
| The master has one low-pass, for pause | Building and selling work in pause and must answer clearly (Q6) | The low-pass sits on everything but the interface bus |
| The mixer keeps a few seconds of its own output | No level of the first version turns time back (Q18 ⭐) | ❌ Left out until The Last Hour |
| The builder keeps nothing | It holds. But which mood wins over the board, and so whether the rain is washed away, is worked out only in `td.ui.board.BoardDarkClock` | The finished frame's `dark().mood()` is handed to the builder, so rain heard and rain seen cannot differ |
| The scripted player repeats a play exactly, so the preview can use it | True, but `LevelPlay.play` hands out no engine, gives a million lives and never stands still | It gains an overload with a watcher per tick. The preview carries standstills through itself. A defeat and the last life are previewed as single cues only |
| The twins' ten counted seconds | `waited(BOND)` reaches 1 on the tick of the rebirth, when `rising()` is already empty: the tenth full second is never seen | A pulse marks the *start* of each second, so all ten are heard |

## Fixed for the whole feature

- **The engine and the domain know nothing of sound.** Checkstyle's import map holds it.
- **Sound decides nothing.** It draws nothing from `RandomSource` and writes nothing the game reads. A variant or a random
  thunder is picked from a hash of what sounds.
- **Sound tells no more than the player may see.** No enemy sounds before it has entered (`isInactive()`) or while it is
  unborn (`MobPhase.isUnborn()`). An invisible enemy is drawn as a pale body and can be clicked (`docs/UI.md`,
  `docs/GAMEPLAY.md`), so its sound adds nothing.
- **Sound never stops the game.** No device, a missing file, or a fault in our code gives one log line, then silence.
- **Real time limits the crowd, never ticks.** Gaps and fades are counted in samples.
- **"Always heard" is read only from state that outlives a gap between pulses**: until the next wave at least.
- **Only sounds the owner kept by ear are committed.** Until then the game reads them from a folder.
- **Numbers live in one table** (`CueRules`, `MusicSets`, both *new*), reached by roles: `TowerFactory.Type`,
  `BodyArchetype`, `GroundMotif`.

## Packages and types

All new. The split is the frame's: `td.ui.render` (records), the builders, the painter.

| Package | Its secret | May import from `td` |
|---|---|---|
| `td.sound.scene` | what a moment's sound consists of, as values | `board`, `util`, `level.LevelOutcome` |
| `td.sound.listen` | where in the world each sound is read | `sound.scene`, the actors and the world, `level.LevelOutcome`; not `dev`, `save` |
| `td.sound.mix` | what is heard of a scene: policy, music, arithmetic | `sound.scene`, `board`, `util`, `level.LevelOutcome` |
| `td.sound.play` | the machine: thread, line, files, decoder | `sound.mix`, `sound.scene`, `util` |

| Type | Role |
|---|---|
| `scene.SoundScene` | record: the game's number, the `Situation`, the list of `Sounding` |
| `scene.Sounding` | record: a cue, whose, the rising number, where across the board |
| `scene.Cue` | enum: every sound's id and its `CueKind` (once, loop, scattered) |
| `scene.Situation` | record: what the music and the mix follow |
| `scene.WaveStage`, `scene.TwinsFight` | the wave's and the twins' fight's state |
| `scene.GamePulse`, `scene.RoundSight` | records: what the builder is told that the world does not hold |
| `listen.SoundSceneBuilder` | builds the scene, whole, from a `GamePulse` and the world |
| `listen.TowerSoundings` | a `TowerVisitor`: what each kind of tower sounds like now |
| `listen.EnemySoundings`, `listen.TwinsSoundings` | deaths, leaks, casts; the twins' moments and state |
| `listen.RoundSoundings`, `listen.SituationReader` | waves, bonus, lives, outcome, spells ready; the situation |
| `mix.CueRule`, `mix.CueRules`, `mix.CueTier`, `mix.SoundBus` | the table of cues |
| `mix.SceneFollower` | compares two scenes: what starts, what stops |
| `mix.CueAdmission` | which of the starts is heard: gaps, caps, merging, the reason for each refusal |
| `mix.MusicSet`, `mix.MusicSets`, `mix.MusicPlayer` | a set's stems and states; the bar clock and the fades |
| `mix.SoundMixer`, `mix.Voice`, `mix.LowPass` | the arithmetic, in fixed blocks |
| `mix.Sample`, `mix.SoundBank` | decoded sound; everything loaded, as one immutable map |
| `mix.SoundLevels` | record: muted, and the music's, ambience's and effects' volume |
| `mix.SoundLog` | the last cues played or held back, with the reason |
| `mix.SoundOutput` | interface, one method: takes a block. The line implements it, and so does the preview's file |
| `play.SoundThread` | the thread: scene, requests, mixer, output, until closed |
| `play.LineOutput` | the only file that names `javax.sound` for playing |
| `play.SampleLoader`, `play.WavFile`, `play.VorbisFile` | reads the files on a thread of its own |
| `td.GameSound` | the facade `TowerDefense` holds: describes a pulse, takes the EDT's facts, owns the thread |
| `td.ui.hud.SoundSwitches`, `DevSoundSection`, `ClickSounds` | the player's controls; the dev panel's Sound row; a click for every button |

That is 37 types in four packages, one in `td` and three in `td.ui.hud`: about 2,300 lines *(estimate)*, the trial's mixer
taking 278 and its Vorbis cut 12 of them (`study/java_spike.md`), and about 700 lines of tests.

The block for `checkstyle-imports.xml` is written out in [`sound/phases.md`](sound/phases.md), phase 1. It bans `td.sound`,
`javax.sound` and the decoder for everyone at the top of the map, and lets in only `GameSound`, the harness, and `td.ui.hud` for
the two values `SoundLevels` and `Cue`. `docs/DESIGN.md` §2 gets the four rows, and "outside" in its picture of the layers gains `sound`.

## What it changes in today's code

This table is the answer to "how big must the impact be". Line counts are estimates.

| File | Change | Why | Lines |
|---|---|---|---|
| `TowerDefense` (554 of 600) | builds the frame through a method of its own that also calls `GameSound.describe`; tells it the speed (`showPace`), the menu (`showMenu`), the window left and entered; wires the switches and the dev row | the one class on both sides | +24 |
| `LoopDriver` (245) | `int game()` | the scene must name its game | +5 |
| `PlayerSettings` | four key names | kept choices | +8 |
| `util/ThreadConfined`, `util/Threads` | owner `SOUND`, the thread's name | Checkstyle asks every mutable class for an owner | +4 |
| `tower/burst/BurstBlasts`, `BurstLightning` | `endFight` drops what is in flight and **keeps the marks that landed** | the blast or bolt that ends a wave is neither seen nor heard today | ±4 |
| `tower/aerie/AerieImpact`, `AerieTower` | a kept mark for each hit, and its accessor | a missile's hit leaves no trace | +20 |
| `projectile/MissileProjectile` | `ticksAlive()` | tells one launch from the next | +4 |
| `tower/obelisk/ObeliskTower` | `holdsAnyone()` over `fight.inside` | the field's own answer, not a second copy of its reach | +4 |
| `ui/hud/GameScreen` | `onWindowEntered`, beside `onWindowLeft` | Q7 | +10 |
| `ui/hud/PanelHeader` (356), `PanelDev` (234), `DevHelpText` | hold the switches and the Sound row, and name its keys | controls | +37 |
| `balance/LevelPlay` | an overload that hands the engine to a watcher after each tick | the preview | +12 |
| `PerformanceHarness` (513) | rows "Sound scene" and "Sound alloc" | the budget | +16 |
| `checkstyle-imports.xml` | above | the layer map | +45 |
| `pom.xml` | the decoder, in phase 6 | Ogg Vorbis | +6 |
| `.claude/skills/jtd-run/Driver.java` | sets `jtd.sound=off` | a live pass must not sound on the owner's machine | +1 |

**Twenty files, about 200 lines.** In the domain it is six files and some 30 lines, none of which the game's rules
read. No listener, no `GameHost` method, no change to `GameLoop` or `GameEngine`.

`TowerDefense` still owes the fan-out rule. It learns `GameSound` alone, and no type of `td.sound`: what the switches choose
reaches it as a method reference. `GameSound` listens to the ledger itself (`EconomyListener.paymentRefused`), so that costs the window nothing.

⚠️ The Burst's change is **seen** as well: the last blast and bolt of a wave will be drawn, as the Mortar's already is
(`MortarImpact` keeps its marks). They age out by themselves, since `BurstTower.settle` runs between waves too.

## The scene

Details and the 41 rows: [`sound/scene.md`](sound/scene.md).

| `SoundScene` | Type | Holds |
|---|---|---|
| `game` | `int` | `LoopDriver.game()`: another number means another game |
| `situation` | `Situation` | below |
| `soundings` | `List<Sounding>` | at most one entry for each cue and source, the newest |

| `Sounding` | Type and unit | Example |
|---|---|---|
| `cue` | `Cue` | `MORTAR_BLAST` |
| `source` | `long` | an enemy's `id()`, a tower's cell (`x + y × width`), a spell slot's key, or 0 |
| `ordinal` | `int`, ticks or a count | the tick of the blast; how many upgrades the tower has bought |
| `across` | `float`, 0 to 1 of the board's width | 0.5 when it has no place |

| `Situation` | Type | Read from |
|---|---|---|
| `place` | `GroundMotif`; none in the menu | `world.level().ground().motif()`: each of the six levels has its own |
| `wave` | `WaveStage`: `BUILDING`, `RUNNING`, `DANGER` | `waves().clock().out()`; danger: `sound/mix.md`, "The level's music" |
| `twins` | `Optional<TwinsFight>` | the bodies of archetype `THUNDER` and `LIGHTNING` |
| `standstill` | `boolean` | `world.phaseTurn().isOn()` |
| `speed` | `double`, times normal; 0 in a pause | told by the EDT in `showPace`, an independent scalar |
| `outcome` | `LevelOutcome` | `GameEngine.outcome()` |

**The rule on the sound thread** (`SceneFollower`), for each cue and source:

| Last scene | This scene | Cue sounds once | Cue is a loop |
|---|---|---|---|
| absent | present | starts | fades in |
| present, lower number | present, higher number | starts | goes on |
| present | present, same or lower number | nothing | goes on |
| present | absent | plays to its end | fades out, with its end sound if it has one |
| another `game` | any | **nothing starts**; what plays fades out in 0.1 s | those present start |

- **A number that falls is silent**, so a downgrade is not heard as a purchase, and a spell cast and charged again sounds
  each time it is ready.
- **A moment is listed for 20 ticks**: one second at normal, 60 ms or about 3.6 pulses at super fast. A pause leaves it
  listed and silent. Only the crowd has this window; it bounds the list as the dead pile up through a wave.
- **A new game adopts its first scene**: towers restored from a save, spells already ready and marks still standing are
  taken as heard.

**Cost.** One more walk over towers and enemies each pulse, the dead included, since they stay listed until the next wave
(`EnemyRoster`). A dead enemy costs one look at its stamp. The Burst's, Mortar's and Sniper's lists are copied once more
each. Budget: "Performance".

**What can be missed.** Between two pulses at super fast five or six ticks pass. Several blasts of one tower then count as
one, and a stone that flies fewer ticks than that is not heard leaving. Both are crowd sounds. The deaths, leaks, waves, falls and
the outcome are read from state that stands.

## The table of cues

Numbers and sources: [`sound/mix.md`](sound/mix.md). The six tiers in short:

| Tier | At once | Fast (3.3×) | Super fast (16.7×) | In a pause | In a standstill | After a loss |
|---|---|---|---|---|---|---|
| Always heard | 1 to 2 | the same | the same | plays out | plays | plays |
| Own act | 2 | the same | the same | **starts, undulled** | starts | nothing left to do |
| Announcement | 1 | the same | the same | plays out | plays out | none |
| Crowd, every few seconds | 2 a cue | same gap in real time | wider gap | rings out | rings out | none |
| Crowd, many a second | 3 a cue | same gap in real time | **silent** (Q5 ⭐) | rings out | rings out | none |
| Loop | 1 a cue | the same | the same | the fight's fade out, the place's go on dulled | the fight's fade out | the place's go on |

After a **win** the board's last deaths and blasts sound as in play, under `sig.victory`. After a **loss** the enemies walk
on in silence, since the player is not playing any more, and the pause a lost level sets does not dull `sig.defeat`: the
outcome is asked before the pause.

## The music

The sound thread keeps one clock per set, counted in samples. All its stems run in step, heard or not, and a state only
moves their volumes. The states of `TwinsFight` and `WaveStage` are read afresh each pulse, so nothing waits for an
event that was missed. Fades and levels: [`sound/mix.md`](sound/mix.md).

```mermaid
stateDiagram-v2
    direction LR
    [*] --> Building : level starts
    Building --> Running : wave out, next bar
    Running --> Danger : late round or lives low, next bar
    Running --> Building : wave cleared, next bar
    Danger --> Building : wave cleared, next bar
    Running --> TwinsFight : the twins round, next bar
    Building --> Silent : level over
    Danger --> Silent : level over
```

```mermaid
stateDiagram-v2
    [*] --> Intro : round starts, next bar
    Intro --> Stand : after 4 bars
    Stand --> Hold : one falls, at once
    Intro --> Hold : one falls, at once
    Hold --> Reborn : called back, at once
    Hold --> End : the other falls, at once
    Reborn --> OneLeft : one falls, at once
    OneLeft --> End : the other falls, at once
    End --> [*]
```

`Hold` spans the 2.4 s standstill (`TurnLengths`, `PHASE_BEGAN`) and the count. The Bond acts once a fight, so `OneLeft`
has no count.

| Case | What the music does |
|---|---|
| A wave started again | another `game`: the level's set goes back to `bed`, its clock running on; from the twins' set it fades back to the level's |
| A standstill skipped | the next scene says so; `Hold` goes on, now with the standing twin's voice |
| The count held by a Freeze or Silence | nothing: no new second is counted, `Hold` goes on |
| Super fast | the count lasts 0.6 s, so `Hold` is mostly the standstill; every change here is "at once", none waits for a bar |
| Q2 answered "no level music" | the level's set is missing from `MusicSets`; the twins' part stays |

## Threading

| What | Owner | How it crosses | Why it is safe |
|---|---|---|---|
| `SoundScene` | written by the game loop; by the EDT while the loop is stopped (leaving to the menu) | one `volatile` | immutable, one writer at a time, as `LoopDriver.gameTime` |
| A click, a refused payment | the EDT puts, or the ledger's caller on either thread; the sound thread takes | `ConcurrentLinkedQueue<Cue>`, as `GameEngine.requests` | no state shared |
| `SoundLevels` | the EDT | one `volatile` record | correlated values in one snapshot |
| Speed; window in front | the EDT | a `volatile` each | independent scalars |
| `SoundBank` | the loader fills a local map, then publishes | one `volatile` | finished object |
| Voices, music clock, last scene | the sound thread | never leave it | `@ThreadConfined(SOUND)`, *new* owner |
| `SoundLog` | the sound thread | one immutable list behind a `volatile`, only while the dev row shows | snapshot |

```mermaid
sequenceDiagram
    participant E as EDT
    participant L as game-loop
    participant S as sound
    E->>S: start, once, with the window
    S->>S: open the line, or go silent
    loop every 16.7 ms
        L->>S: scene
    end
    loop every 10 ms
        S->>S: compare, admit, mix, write
    end
    E->>L: stop for a rebuild (ADR 0022)
    Note over S: the last scene stands, loops play on
    L->>S: first scene of another game
    S->>S: fade, adopt
```

- **Start:** `GameSound`'s constructor starts a daemon thread named `sound`. Opening the line took a tenth to half a second in
  the trial, and happens there, never on the EDT.
- **Leaving to the menu:** no loop runs there. `showMenu` calls `GameSound.leaveLevel()`, which publishes an empty scene.
  A stopped loop alone does not silence a loop sound, which is right for the short stop of a rebuild.
- **Exit:** the window is `EXIT_ON_CLOSE` and nothing is closed today. The thread is a daemon; T3 says how it ends.
- **Pace:** the line's `write` waits for room, so the thread needs no timer. Its priority is `MAX_PRIORITY`.
- `Threads.assertOn` guards the mixer.

## Failure

| What fails | What happens |
|---|---|
| No device at start | `LineUnavailableException` or `IllegalArgumentException` (the trial saw the second one on a Java without sound): one WARN, the thread ends, the game is silent |
| A device lost in play | not measured by the trial. The line's position stops against the clock; after 2 s (*start*) one WARN, the line is closed and opened again at the next level load |
| A file missing or unreadable | one WARN naming all of them; those cues are silent. Not a `GameStartupException`: a sound decides nothing |
| The scene's build throws | `GameSound.describe` catches it (`RuntimeException`), logs it once with its stack, publishes an empty scene and stays silent for the run. Without this the loop would log it 60 times a second (`GameLoop.runRender`) and lose the frame too |
| The sound thread throws | caught at its top, logged once, the line closed. Nothing waits for that thread, so the game does not notice |
| A block comes late | a gap is heard. The dev row counts gaps by the line's position against the clock, since `available()` misses them |

## Tools

| Tool | Where | What it does and writes |
|---|---|---|
| **The Sound row** | `DevSoundSection`, dev panel | plays any cue; forces a music state; shows the last 12 cues played or held back and why; counts gaps; "Reload" reads the files again. It passes plain values through callbacks, as the other rows do |
| **A folder instead of the jar** | system property `jtd.sound.folder` | reads files there first, so a new take is heard after "Reload", with no build |
| **The preview** | `.claude/skills/jtd-sound/SoundPreview.java`, compiled by `mvn verify` with the other skills' tools | plays a scripted level with `LevelPlay` and `ScriptedPlayer`, 60 pulses a second of made-up time, through the same builder, table and mixer. Writes `target/sound/<name>.wav` and `<name>.cues.tsv` (time, cue, source, played or the reason not). Arguments: level, script, seed, speed, rounds, or one cue |
| **The harness's rows** | `PerformanceHarness` | the scene's build: time and bytes |
| **The `jtd-sound` skill** | `.claude/skills/jtd-sound/` | the process (brief, make, measure, blind judge, the owner's ear), the recipes, `sounds.py`, the catalogue, the ledger: moved from `docs/features/sound/`. The play scripts it previews lie there as text, since the balance tools' stored play is in `target/` and not tracked |

An agent then checks a change this way: preview, `sounds.py` on the WAV, the cue list against the table. The owner hears
the same WAV in the catalogue.

## Performance

| What | Budget (proposed) | Measured by | Known today |
|---|---|---|---|
| The scene's build | p99 ≤ 0.2 ms, ≤ 64 KB a pulse | `PerformanceHarness`, two rows; the frame build's own limits stay as they are | nothing; it does less than the frame build (≤ 2 ms, ≤ 1 MB) |
| One block of the mix, 10 ms of sound | p99 ≤ 1 ms, 0 bytes | the preview, which times each block | busy wave, 512 frames: 28 µs median, 104 µs p99, 0 bytes; 72 voices: 269 µs and 707 µs (trial, on a busy machine) |
| Loading a level's sound | never on the loop or the EDT | the log's one line per level | 40 to 51 times real time, 3.3 MB allocated a second of sound |
| Memory of a level's sound | ≤ 200 MB | the same line | 176 KB a second of stereo |

**What the harness cannot see:** the sound thread's share of a core, the garbage a level's decoding makes while the game
already runs, and the delay to the ear. The first two are measured once in phase 6, with a flight recording of the live game.

## Tests

By ADR 0025. How a sound is chosen, mixed or timed is a look: checked once in the preview, no test kept.

| Test (*new*) | The harm it guards |
|---|---|
| `SoundSceneBuilderTest`: a seeded play with a scene built after every tick ends as one without | sound changing the game |
| `SoundSceneBuilderTest`: an enemy not yet entered or unborn has no entry | telling what the player may not know |
| `SoundSceneBuilderTest`: a leak, a last life and an outcome are listed for as long as they stand, whatever ticks pass between two scenes | a lost life unheard at super fast |
| `SceneFollowerTest`: the five rows of the rule above, on plain values | a pause or a restart that replays, a warning that does not come; too rare to meet in play |
| `CueAdmissionTest`: at the caps an always-heard cue and an own act still start | the same |
| `SoundThreadTest`: an output that fails, a scene that throws in the follower: the thread ends, the caller goes on; closing ends it. A fake `SoundOutput`, no sleeping | a dead or hanging game, a suite over 60 s |
| `SoundMixerTest`: a loop's join and a stem's step across blocks are exact to the sample | fiddly arithmetic, on plain values |
| `CueRulesTest`: every cue has a rule, and every file the table names is there and reads | a jar shipped with silent cues |

The kept marks of the Burst and the Aerie get no test, since nothing in the game reads them. No test opens a line: `LineOutput` is made only by `SoundThread.start`, which no test calls. CI needs no sound device.

## Phases

Each is one commit with `mvn verify` green and the game playable; details in [`sound/phases.md`](sound/phases.md).

```mermaid
flowchart LR
    P0[0 Mock the controls] --> P5
    P1[1 One sound] --> P2[2 The preview]
    P2 --> P3[3 The dev row]
    P3 --> P4[4 Effects and signals]
    P4 --> P5[5 Controls, own acts]
    P5 --> P6[6 Rain, loops, pause]
    P6 --> P7[7 The level's music]
    P7 --> P8[8 The twins]
    P8 --> P9[9 Wrap-up]
```

| # | What the player has after it | Size | Waits for the owner's |
|---|---|---|---|
| 0 | nothing; two layouts to pick from | S | nothing |
| 1 | the call that starts a wave; a setting turns it off | M | Q3, and that one sound kept by ear |
| 2 | nothing; an agent can render a wave | M | nothing |
| 3 | nothing; sounds are tried without a build | S | nothing |
| 4 | towers, enemies, spells, signals | L | Q5, Q10, Q13, Q16; sounds kept |
| 5 | volumes, mute; building, buying and selling heard | M | Q4, Q7, Q17; phase 0's pick |
| 6 | rain, wind, streams; the calmer pause | L | Q6, Q11, Q12 |
| 7 | the level's music | M | Q2 |
| 8 | the twins' fight | M | Q8, Q19 |
| 9 | the skill, the docs, the live pass | S | Q20 |

A sound not kept yet never holds a phase back: its cue is in the table and plays from the folder.

## Decisions

Short records. D1 and D5 pass the test of `docs/adr/README.md` and become ADRs 0054 and 0055. The rest stay here, in
Javadoc, or in `td/sound/CLAUDE.md`.

**D1. A sound scene is described each pulse, then played; there are no sound events.** (ADR 0054)
- Context: most of what happens in the game is stamped state that the frame build finds again each frame (ADR 0027).
  Nothing says "this just happened": the few notifications leave out the place or the cause.
- Decision: the game loop describes what can be heard as one immutable value after each frame, and a sound thread
  compares it with the last one it heard. The domain only keeps its stamps.
- Rejected: *an event feed in the world, like `HitFeed`*: an emit site for each of 41 sounds and more later, a cost in every
  headless play, and pause, restart and a skipped pulse to handle one by one. *New listeners or `GameHost` methods*: the
  engine needs nothing from sound. *The HitFeed itself*: it has one consumer, and is off while the numbers are.
  *Comparing in the builder*: a third thing kept from frame to frame, on the wrong thread. *Building the scene on the EDT*:
  it would read live state, and a slow window skips frames.
- Consequences: 34 of the first 41 sounds need no change to the game; pause, a standstill, a missed scene and a wave
  started again need no code of their own; sound and picture read the same stamps. The price: a second walk over the board
  each pulse; happenings closer than a pulse merge; the player's acts are heard up to 17 ms later than an event would be;
  whatever is to be heard must leave a stamp.

**D2. The player's acts are read from the state too.**
- Context: placing, buying and selling change the roster on the EDT at once, in pause too.
- Decision: a tower in the roster, a sale in `departed()` and the count of bought nodes are entries. The queue carries
  only what leaves no state: a refused payment and a click.
- Rejected: *a request at each call site*: three panels and the pointer, each needing a way to the sound, and a build told
  from a selection only by guesswork (`BoardPointer.click`).
- Consequences: a downgrade is silent until it has a sound of its own; so is a switch.

**D3. One line and our own mixer; a block of 10 ms and a buffer of 40 ms.**
- Context: the trial's mixer took 0.3 % of a core for a busy wave, allocated nothing and matched a reference to one unit.
  The line granted every buffer from 10 to 100 ms without gaps; 5 ms did not play.
- Decision: as titled, filled before `start()`: started empty, the line ran about 140 ms late. All stems share the
  mixer's sample count.
- Rejected: *a `Clip` for each sound*: no common clock, no limits, a second of default buffer. *A native library*: a binary for
  each system, for a delay nobody has found too long.
- Consequences: a block that is late by more than about 20 ms is heard. The trial saw one of 51 ms under heavy load at normal
  priority (T1).

**D4. A fault in sound is silence, never a stop.**
- Context: unloadable content throws `GameStartupException`; an unreadable setting is only logged (`PlayerSettings`).
- Decision: sound is a setting's case. The completeness of the files is a test's business, before anything ships.
- Rejected: *failing at start*: a player without a sound card could not play.

**D5. Sound ships as finished files, committed beside the text they were rendered from; the build renders none.** (ADR 0055)
- Context: the owner asked whether sound can be "rendered from vectors", as the art is (ADR 0003 allows no image files). The
  trial's facts, on Q3's three options:

  | | A: files ⭐ | B: effects computed in the game | C: rendered by the build |
  |---|---|---|---|
  | A player's build needs | JDK and Maven, as today | the same | Python, FluidSynth and 38 MB of instruments too |
  | Code to keep | a cut of 12 lines round a decoder | 900 to 1,200 lines of signal processing (one sound took 437), in step with a Python kernel that changes with every round of listening | none in Java |
  | At the first start | reads files | about 9 minutes of one core for 156 sounds, possibly several times off; so a cache on disk | reads files |
  | What the owner approved is what plays | yes, the same bytes | no: other random numbers give another take | only with identical tools |
  | Music and recordings | files | files and a decoder anyway | rendered, but recordings are files |
  | The repository | grows with each kept version | grows with the music only | does not grow |

- Decision: A. **Short sounds lossless** (WAV, which the JDK reads); Vorbis put a step at their start. **Music, ambience and
  loops as Ogg Vorbis** at quality 5, a tenth of the size, decoded by J-Ogg and cut at the file's stated length: the
  library returns 162 to 993 frames too many. Only finals the owner kept are committed, with their recipe.
- **Size:** about 30 MiB for the first version *(estimate: 75 short sounds at the pilot's 0.14 MiB each, the level's three stems at two to
  three minutes 6 to 9 MiB, the twins' 5, ambience and loops 5)*. A budget of **40 MiB**. **Think again** when the committed
  sound passes 100 MiB, replaced versions counted, or when one level needs more than 25 MiB of its own.
- Rejected: B and C, above. *FLAC for the short ones*: a fifth to two fifths smaller than WAV, for a decoder of 185 lines of our own.
  *Everything as WAV*: 43 MiB for one level's 85 seconds of music. *MP3*: gaps in loops. *Git LFS*: another tool for every clone.
- **What would change the pick:** to B, if the kernel stood still over a whole level's rounds, the full port rendered in a
  few seconds, and the owner approved Java's takes by ear. To C, if the renderer became a Maven dependency. Neither holds today.
- Consequences: the first binary files in the game. ADR 0003 still bans image files. J-Ogg asks for a notice; the
  sampled instruments' MIT notice goes with the sound.

**D6. Whole decoded sounds are kept in memory, a level at a time.**
- Context: a stem opened as a stream costs 2 to 2.5 % of a core and 3.3 MB of garbage a second; five of them 17 MB a second.
- Decision: the loader decodes the shared sounds at start and a level's own as it loads: bed, ambience, the other
  layers, then the twins', which are not needed before the last round. A cue not there yet is silent, and a stem joins on
  the running clock. The set is dropped when another level loads.
- Rejected: *streaming*: see T2.
- Consequences: up to 200 MB while a level is played, and about 26 s of one core after it starts *(reckoned from the trial's
  rate and the planned lengths)*.

## Docs, ADRs and `TODO.md`

| File | Change | Phase |
|---|---|---|
| `docs/adr/0054-a-sound-scene-is-described-then-played.md` | new, D1 | 1 |
| `docs/adr/0055-sound-ships-as-finished-files.md` | new, D5, before the first file is committed | 1 |
| `docs/adr/README.md` | both rows | 1 |
| `CLAUDE.md`, Threading | "The `sound` thread owns every voice and the line; it reads one published `SoundScene` and never the world" | 1 |
| `td/sound/CLAUDE.md` | new: nothing random but a hash of what sounds; real time in samples; always-heard only from state that stands; no `javax.sound` outside `play`; a new cue is a row in `CueRules` and one reader | 1 |
| `docs/DESIGN.md` §2 | the packages' rows, the layers | 1 |
| `docs/ARCHITECTURE.md` §3 and a new section | the third thread, the scene's way | 1, 6 |
| `.gitattributes` | `*.wav binary`, `*.ogg binary` | 1 |
| `docs/TOOLING.md` | the dev row, the preview, the harness's rows, the two properties | 2, 3 |
| `docs/GAMEPLAY.md` | the controls; what is heard | 5 |
| `docs/UI.md` | the switches; Q13's rule, if yes | 5 |
| `README.md` | who made the sound (Q20), the notices | 9 |
| `src/main/resources/sound/NOTICES.txt` | new: J-Ogg's sentence, the instruments' MIT notice, one line per recording. It is in the jar | 6, 7 |
| `TODO.md` | the other five levels, sound running backwards, a sound for a downgrade; whatever T1 to T5 leave | 9 |
| `docs/features/FEATURE-sound.md` | answers turned into decisions; moved to `shipped/` with this plan | 9 |

## Final verification

One live `jtd-run` pass at the end, plus the owner's ear. `mvn verify`, the preview and the harness come before it.

| # | Check | What no test can assert |
|---|---|---|
| 1 | A click on a cell and the thunk, recorded together by a phone beside the mouse and speaker | the delay to the ear, unmeasured so far |
| 2 | A whole level on laptop speakers, then on headphones, by the owner | whether any of it is good; whether it tires |
| 3 | The twins at normal and at super fast speed | that the music turns with the board as one moment |
| 4 | Pause, build, sell, resume; then a standstill | that the two are not mistaken for each other |
| 5 | Headphones pulled out and put back in play | what this machine's driver does |
| 6 | Another window in front, then back | the window events of a real desktop |
| 7 | The window closed during loud music | whether the exit clicks |
| 8 | Half an hour of play beside a full build in another window | gaps under real load, and drift |
| 9 | The controls at the window's opening size and narrowed | Swing layout |

## Open

### The owner's, first (from the request)

| Q | This plan assumes | Another answer changes |
|---|---|---|
| **Q1** first version | ⭐ all for The Storm Ridge | nothing in the code; when it ships |
| **Q2** level music; invented or recorded | a set of three layers | "None": phase 7 becomes a table row less. Recordings: nothing, they are files |
| **Q3** what lies in the repository | A, files (D5) | B: the loader calls recipes, and a port of about 1,000 lines joins phase 4. C: the build |
| **Q4** controls | ⭐ mute, and three volumes | one volume: `SoundLevels` holds one number, the layout shrinks |
| **Q5** raised speed | ⭐ music keeps its tempo, the crowd is thinned | the mixer would read music faster too: its bar clock takes a rate |
| **Q6** pause and standstill | ⭐ dulled; near silence | sinking to a stop: the rate falls with the filter; about 40 lines |
| **Q7** window not in front | ⭐ silence | one line less |
| **Q8** the boss's music | ⭐ the fight's own phases | by health: `TwinsFight` gains a share; for the twins it would fit badly, since a fall is their turn |
| **Q9** menu | ⭐ silence | an EDT-written scene for the menu; no loop needed |
| **Q10** last life | ⭐ a warning once | a row less |
| **Q11** invented ambience | ⭐ yes | wind and far thunder leave the table |
| **Q12** licences | ⭐ CC0 only | the notices grow a credits page |
| **Q13** never the only signal | ⭐ yes | nothing here |
| **Q16** how full | ⭐ all the level can play: about 53 more rows for `sound/scene.md` | the 41 only |
| **Q17** on at first start | ⭐ on, volumes at 70 % (*start*) | one default |
| **Q18** the three wishes | ⭐ sound running backwards later | the mixer keeps its last seconds, about 60 lines, in phase 8 |

Q14, Q15, Q19 and Q20 change no code of this plan.

### Technical gaps

| T | Gap | Options |
|---|---|---|
| **T1** ❔ | A buffer of 40 ms leaves about 20 ms for a late block; a loaded machine once took 51 ms | A ⭐: 40 ms, the dev row counts gaps, and check 8 decides. B: 80 ms at once, and every act is heard 40 ms later |
| **T2** ❔ | A level's sound takes up to 200 MB and 26 s to decode | A ⭐: in memory (D6). B: streams, about 15 % of a core and 23 MB of garbage a second for seven stems |
| **T3** ❔ | Closing the window cuts the sound mid-wave | A ⭐: a shutdown hook asks for a fade of 20 ms and waits 200 ms at most. B: nothing, as today, if check 7 hears no click |
| **T4** ❔ | A click on a cell that cannot be built on ends placing without a sign, and the map wants `ui.refuse` there | A ⭐: silent for now, since by Q13 it would need a sign first. B: `BoardPointer.click` puts the cue into the queue |
| **T5** ❔ | Buttons in popups made later are not reached by `ClickSounds`, which walks the screen once | A ⭐: it listens for components added, too. B: `ui.click` for the screen's own buttons only |

### Figures still missing

- The delay to the ear. Known parts: up to 17 ms for the pulse, 10 for the block, up to 40 for the buffer. What Windows
  and the driver add is unknown.
- `docs/features/sound/tool-validation.md` did not exist when this was written, so how far the measuring script can be
  trusted is not reflected in the checks.
- The scene's build time and bytes, a device lost in play, and everything on Linux and macOS.
