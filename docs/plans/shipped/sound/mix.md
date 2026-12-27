# Sound plan: following, cues, music, output, files

Part of [`../sound.md`](../sound.md): the packages `td.sound.mix` and `td.sound.play`. *start* marks a first value to tune by ear.
Sources: **density** is `research_notes/Game sound design for jTD/tower_defense_density.md`, **craft** is `craft_principles.md` beside it,
**trial** is `study/java_spike.md`, **set** is `first-set.md`, all under `docs/features/sound/`.

## One block

`SoundDesk.next(scene, levels, block)` makes 441 frames, 10 ms. It knows no clock: time is the count of frames it has made. The sound
thread and the preview both call it, so both take every decision alike. The desk is made with a `SampleSource` and a `SoundLog`. In this order:

| # | Step | Type | Phase |
|---|---|---|---|
| 1 | Requests that came in since the last block | `SoundDesk.take(SoundRequest)`, called before `next` by the thread, and by the preview for a script's requests. `Reload` goes on to `SampleSource.reload()` | 2 |
| 2 | If the scene is another object than last time: what appeared, rose, went | `SceneFollower` | 2 |
| 3 | Which of the starts is heard, which waits | `CueAdmission`; in phase 2 every start is heard | 4 |
| 4 | Loops: each one listed, without a voice, whose sample is there, begins | `SceneFollower` | 2 |
| 5 | The music's state, and its stems' gains | `MusicDirector`, `MusicPlayer` | 9 |
| 6 | The buses' gains: ducking, pause, standstill, hush | `BusLevels` | 4 |
| 7 | The voices summed in `float` by bus; pause filter, master, soft clip; rounded once into the block | `SoundMixer`, `LowPass`, `SoftClip` | 2, 4 |

**The samples come through one interface**, `SampleSource`, which `SampleLoader` implements. The thread and the preview give the desk a loader and do nothing more about samples:

| Method | Called by the desk | Does |
|---|---|---|
| `SoundBank bank()` | once, as a block begins, so the whole block hears one bank | hands out the last bank published |
| `void want(String name)` | at its first block for what is loaded at the start ("The files"); then for a listed loop or a stem of the current set that has no sample | gives the loader's executor one task for that name. A name asked for before is ignored |
| `void reload()` | as it takes a `Reload` | gives the executor one task that reads the takes of every name asked for so far again, and publishes them as one bank |

`SoundLog` publishes its list only while someone watches it, so a block allocates nothing otherwise. The preview watches from the start; the game's dev row while it shows. The list holds 128
entries, more than one scene lists on a full board (about 110), so no block can push out what nobody has read yet.

## Following

**One-shots follow change.** For each cue and source, this scene against the last:

| Last scene | This scene | What happens |
|---|---|---|
| absent | present | starts |
| present, lower number | present, higher number | starts |
| present | present, same or lower number, or no number | nothing. So a downgrade is not heard as a purchase |
| present | absent | what plays, plays to its end |
| any, of another `game` | any | **nothing starts**: every number is taken as heard. The one-shots that play fade out in 0.1 s, and those that wait are dropped; loops go by presence, below. A cue marked `neverRestored` starts all the same. A game's silent scene, which `reset()` publishes, counts as no scene: the first that is not silent is its game's first, so what is heard does not hang on whether the silent one was read |

A one-shot whose sample is not loaded yet does not start later: its number is taken as heard and the log says "not loaded". Late, it would be wrong.

```mermaid
stateDiagram-v2
    direction LR
    [*] --> Heard : in the first scene of a game
    [*] --> Starts : appears later
    Starts --> Heard
    Heard --> Starts : its number rises
    Heard --> [*] : no longer listed
```

**Loops follow presence.** Asked at every block, not only when the scene changes, and on another `game` as on the same:

| Listed | Its voice | Sample | What happens |
|---|---|---|---|
| yes | none | there | begins from its first frame and fades in; its start sound plays, if it has one |
| yes | none | not there | `SampleSource.want`, which gives one task for a name however often it is asked |
| yes | plays | - | goes on |
| yes | fades out | - | fades back in from where it is |
| no | plays | - | fades out; its end sound plays, if it has one |

```mermaid
stateDiagram-v2
    direction LR
    [*] --> Wanted : listed
    Wanted --> Plays : sample there
    Wanted --> [*] : no longer listed
    Plays --> Fades : no longer listed
    Fades --> Plays : listed again
    Fades --> [*] : silent
```

- **A start sound and an end sound** play only within one game: a loop found in a first scene begins without its start sound.
- **The follower always runs:** muted, switched off, without a device. So turning sound on never bursts.
- **No new scene for 2 s** (88,200 frames): the loop thread is gone, since it pulses in a pause and in a standstill too. Every loop and the music fade
  out. The next scene brings them back by presence.
- **The menu's scene is silent**, so the loops and the music end by the same rule.

## The tiers

| Tier (`CueTier`) | Voices a cue | Least gap, real time | A start inside the gap | At its cap | At super fast | Bus |
|---|---|---|---|---|---|---|
| `ALWAYS` | 1; `sig.life.lost` 2 | 250 ms *start* | **waits**: two at most, a further one joins the last | its oldest gives way | the same | signals |
| `OWN_ACT` | 2 *start* | 40 ms *start*, each cue its own | the one just begun answers both | its oldest gives way | the same | own |
| `ANNOUNCE` | 1 (craft: rare, 1; now and then, 1 to 2) | 250 ms *start* | dropped | dropped | the same | signals |
| `CROWD_FEW`, "every few seconds" | 2 (craft: 1 to 3) | 120 ms *start* | dropped | below | gap 400 ms *start* | effects |
| `CROWD_MANY`, "many a second" | 3 (craft: 2 to 4; density: 3 to 7 in shipped games) | 70 ms (density: 50 to 100 ms, an inference there) | dropped | below | not played (Q5) | effects |
| `LOOP` | 1 (density: one loop a kind) | - | - | - | the same | `amb.*` ambience, others effects |

**A cue's row** (`CueRule`) is its tier, its bus and its gain. Four figures more, each only where it is needed:

| Figure | Rows | Why |
|---|---|---|
| `hush`, frames | `tw.mortar.nuke`: 8,820 | below. One user, named as such in `../sound.md` |
| its own gap | `tw.sniper.hit`: 80 ms, since a ricochet lands 0.1 s after the hit it leapt from; `boss.bond.count`: 150 ms *start*, with "the newest waits": a newer second replaces the one that waits, and what waits is dropped once the cue has left the scene | no pulse may trail into the rebirth |
| `takeByNumber` | `boss.bond.count`: the number picks the take; past the last take, the last one | its ten takes are an order |
| `neverRestored` | `sig.wave.start` | `../sound.md`, "Following the scene" |

**Gains.** Every row starts at 0 dB, so the game starts from the levels the sounds were made at. The owner's own changes, from the catalogue, stand in the table from
the start: `tw.obelisk.field` -16 dB, `tw.scorcher.flame` -2 dB with its start and end, `tw.sniper.shot` -4 dB.

- **Super fast** is any speed above 8 times normal *start*, since the dev panel can set any. How fast is too fast for the crowd is the mixer's own policy and no fact of
  the game, so the figure stands in `CueTier` alone, and the scene has no query for it. Fast is 3.33 and as normal, its gaps in real time.
- **At a crowd cue's cap** the oldest voice makes room once it has played 0.25 s or half its length, whichever is less; until
  then the new one is dropped (density: Mindustry).
- **All crowd cues together:** 12 voices *start*. **All voices:** 48, a fixed array; the trial had 72 for 3 to 4 % of a core.
  Always-heard cues and own acts take the oldest crowd voice's place when all are taken. A voice taken away fades in 5 ms *start*.
- **Loops:** one voice a kind, however many sources; its place is the mean of theirs. The voice goes on while any source is listed.
- **Pitch and gain of a crowd voice** vary by ±1 semitone and ±1 dB (craft: ±1 to 2, ±1 to 3), from the hash; linear interpolation, as in the trial.
- **Which take:** a hash of the cue's id, the source and the number picks among all but the last one played. A cue with one take repeats it.
- **What is held** (`HELD`): starts as a scene gives it a new number, never from its middle, and is let go as its cue leaves the scene, as weather thunder is.
- **Weather thunder** (`SCATTERED`, in `ScatterClock`, which `SoundDesk` asks before the starts are judged): the desk's time, counted in frames from its first
  block, is cut into slots of 40 s *start*. A hash of the cue's id, the game's number and the slot says when in it a thunder falls, and in one of three slots that
  none does; so a render gives the same times twice, and a game heard live does not. It falls only while the cue is listed, and one that has begun goes with its
  cue: as the cue leaves the scene, what plays of it fades out as a loop of its bus does. Its row has the tier `CROWD_FEW` and the bus ambience; its kind, not its tier, says when it falls.
- **`sig.victory` and `boss.end` can start together**, and both sound as their tier says. No rule orders them (`../sound.md`, "Not in it").

**An always-heard cue that comes too close to its last waits out the gap**, so a flood of leaks is a run of sounds at the gap's pace, and after any leak
one starts within a gap. **Every own act is answered, and the crowd's limits never hold one back.** Only two acts of one kind in the same instant fall inside
40 ms, such as two casts of one spell ordered in a pause, which land on one tick. Waiting would play the second as a stutter.

**What can be missed.** Between two pulses at super fast five or six ticks pass. Several blasts of one tower then count as one. That is a crowd sound.

## The Nuke's silence

The owner wants 0.2 s of complete silence before the blast, and, asked what goes silent in the game: everything.

| | Value |
|---|---|
| Before it | everything sinks to nothing, the Air Strike's own sound too, which most often brings the Nuke, over the last 0.8 s of the shell's flight (`Situation.approach`, `HushValley`), sooner where it is seen later; at super fast there may be no way down |
| When `tw.mortar.nuke` starts | the master, behind every bus and the pause's filter, goes to nothing in 30 ms: rain, wind, music, own acts and always-heard cues included |
| The Nuke's own voice | is on its bus as any other. Its file begins with the same 0.2 s of silence, so nothing of it is lost. The file's silence must be as long as `hush` |
| How long | 8,820 frames, 0.2 s of real time |
| Then | the blast, and what the player is to notice (`SoundBus.SIGNALS`, `OWN`), is back at once; music, ambience and the fight rise over 1.6 s, on the same curve as they sank |
| A start that falls into it | an always-heard cue and an own act begin as it ends, so none is lost. Any other start is dropped *start*, a loop's start and end sound too |
| Another game begins in it | the silence is over with the game it belonged to |
| How often | once for each Nuke that is heard. A second one is dropped while the first still sounds, so silences cannot follow each other closely |

- **The mark is made as the shell lands, so the blast is heard 0.2 s after the flash is seen.** That is by design and no delay to cure.
- **The valley** is the owner's (2026-12-25): smoother on the way down and on the way up, and still silent at its
  bottom. A Nuke that will have no voice as it lands, since another still sounds, sinks nothing.

## The buses

```mermaid
flowchart LR
    music[Music] --> duck[ducked]
    ambience[Ambience] --> duck
    duck --> pause[Low-pass, in a pause]
    effects[Effects: crowd, loops] --> pause
    signals[Signals: announcements, always heard] --> pause
    pause --> hush[hush]
    own[Own: the player's acts] --> hush
    hush --> master[Master -6 dB, then the soft clip]
    master --> out[SoundOutput]
```

| What | Value | Source |
|---|---|---|
| Player's volume 0 to 100 | gain is its square: 50 is -12 dB, 70 is -6.2 dB | *start* |
| Which volume moves which | the music's: music. The effects': ambience, effects, signals, own | Q4 |
| Pan | equal power, at most ±0.5 of full, from `across`; none without one; none for a stereo sample | craft: ±0.3 to 0.6 |
| Ducking | while a voice of the tiers `ALWAYS` or `ANNOUNCE` sounds: music and ambience -8 dB *start*, down in 20 ms, back in 500 ms. **Never the effects.** One duck at a time, never summed | craft: -6 to -12 dB, 10 to 50, 300 to 800 ms |
| Pause | low-pass at 500 Hz, second order, and -6 dB, moved over 0.4 s, on **everything but own acts**, what rings into the pause included | Q6; density: Mindustry; the -6 dB is *start* |
| A boss that is there and unseen (`Fight.unseen`: the Haunting gone between two stretches, or veiled) | its music goes far off, and nothing else: the cut glides from 16 kHz down to 620 Hz with a slow sway, -7 dB, a third of its width, an echo; there in 0.7 s, near again in 1.3 s. Not in a standstill, which shows the boss, nor under an ending | the owner's order; the values are *start* |
| Standstill | a fight's music to its `HELD` stage, other music -24 dB; loops on the effects bus out; in 0.15 s. No filter | *start* |
| Loops in a pause | on the effects bus out; on the ambience bus on, dulled. "Out" in a pause and in a standstill is a gain of its own for the loops of the effects bus, which `BusLevels` gives and `LoopPlayer` applies, since one-shots ring on on that bus: the voice runs on at zero while its loop is listed, so no end sound plays and no start is repeated | |
| Loops fading | in 0.3 s, out 0.15 s; ambience in and out 3 s, but out 0.15 s in a standstill | *start* |
| Mute, or the window not in front (Q7) | the master to zero in 0.1 s, the line stays open; everything runs on underneath | *start* |
| Master | -6 dB | the trial's busy wave peaked at -0.2 dBFS with six sounds missing, and at -6.2 dBFS with this gain |

**Which wins**, the first that holds: an ending, a standstill, a pause, the speed. An ending lifts the pause's filter. A pause is
`Situation.isPaused()`, which `BusLevels` asks; it never compares the speed itself.

**No limiter: a soft clip on the master.** For each sample *x* after the master's gain, full scale being 1, with *t* = 0.708 (-3 dBFS) and *c* = 0.891 (-1 dBFS):

| | Out |
|---|---|
| \|x\| ≤ t | x, unchanged |
| \|x\| > t | sign(x) × (t + (c - t) × tanh((\|x\| - t) / (c - t))) |

It has no memory, no delay and no jump in level or slope at *t*, and never passes *c*. A sample at full scale comes out at 0.877. The preview's report counts
the samples it bent: a mix that leans on it is too loud, and the gains are what to change.

## The music

The sound thread keeps one clock per set, counted in frames. All its stems run in step, heard or not, and a state only moves their volumes. **A stem whose
sample arrives late joins on the running clock**, at the frame the clock says. `WaveStage` and `Fight` are read afresh from each scene, so nothing waits for an event that
was missed.

**Which set** is a row of `MusicSets`: a level's own by its ground's motif, a boss's by its `FightTheme`, wherever it is fought. Each motif belongs to one level today; a second level on the same ground would share its music, until the key says more. A place
names the fights whose music is loaded as it is entered; any other is loaded as its fight is first seen, and is waited for up to 3 s so that its intro is heard from the beginning.

`MusicDirector` answers one question and holds no audio: given the last state, the `Situation` and the frames since, which state is next, and does the change
come at once or at the next bar line. `MusicPlayer` moves the volumes.

### The level's music

The set `mus.ridge` is direction C as round 2 made it: one stem, `bed`, a solo cello's lead, 60 BPM, 32 bars, 128 s. A bar is 4 s, 176,400 frames. It is near in calm
moments and far back in a wave (Q2).

| State | From the scene | `bed` | The change comes |
|---|---|---|---|
| `CALM` | `BUILDING`, and 3 s (132,300 frames) have passed since the last `RUNNING`; at once where none was heard since the music was last silent: a level that starts from the menu or after an ending is calm, and a wave started again in its course finds the music back | 0 dB | as the 3 s are over, with no wait for a bar; fade over 4 s |
| `BACK` | `RUNNING`, and the 3 s after it | -18 dB | at once, over 1 s |
| `SILENT` | an ending, the menu, or a place with no set | off | at once, over 1 s *start*; where the last fall of a fight wins the level, one block after `FIGHT_OVER` ("The twins' music") |
| the twins' states | a `Fight` | off | at once, over 1 s *start* |

The 1 s, 18 dB, 3 s and 4 s are the owner's settings from the try-out, and the wave as the signal is too. They are a starting point, to be heard again in the
game. The clock runs on in every state, so the music goes on where it is and never begins anew. A wave sent within those 3 s finds it still back.

```mermaid
stateDiagram-v2
    direction LR
    [*] --> CALM : level starts
    CALM --> BACK : a wave is sent
    BACK --> CALM : 3 s after the wave ended
    CALM --> INTRO : a Fight, next bar line
    BACK --> INTRO : a Fight, next bar line
    CALM --> SILENT : ending
    BACK --> SILENT : ending
```

### The twins' music

The set `mus.twins`: 120 BPM, a bar is 2 s, 88,200 frames. The stems are round 1's, but for `fury`, whose fast figure round 2 halved; the owner: "it is fine
now". The voices: `FIRST` is `thunder`, `SECOND` is `lightning`. What a `Fight` says is in [`scene.md`](scene.md), "The twins".

| State | From the scene | Heard | The change comes |
|---|---|---|---|
| `INTRO` | a `Fight` with stage `STANDS`, force 0, where there was none | `intro`, once | on the next bar line of the level's set, up to 4 s; at once where that set is not heard |
| `STANDS` | the same, 4 bars after `INTRO` began | `base`, and the voice of each twin that stands | on the bar |
| `HELD` | stage `HELD` | `hold` | at once, 0.15 s |
| `COUNTS` | stage `COUNTS` | `hold`, and the standing twin's voice at -12 dB *start* | at once, 0.5 s |
| `REBORN` | stage `STANDS`, force 1 | `base`, `fury`, and the voice of each twin that stands. A fall takes its voice away and changes no state | at once, 0.05 s |
| `FIGHT_OVER` | stage `OVER` | `end`, once, from its start; the rest out | at once, 0.05 s |

```mermaid
stateDiagram-v2
    [*] --> INTRO : a Fight appears, next bar line
    INTRO --> STANDS : after 4 bars
    INTRO --> HELD : one falls, at once
    STANDS --> HELD : one falls, at once
    INTRO --> FIGHT_OVER : both fall in one tick
    STANDS --> FIGHT_OVER : both fall in one tick
    HELD --> COUNTS : standstill over or skipped
    COUNTS --> REBORN : called back, at once
    COUNTS --> FIGHT_OVER : the other falls, at once
    REBORN --> FIGHT_OVER : both have fallen, at once
    FIGHT_OVER --> [*]
```

- `intro` and `end` play once and have their own start. The others run in step from the end of the intro, or from the fall that cuts it: the set has a clock of its own (`MusicSet.Clock.OF_ITS_OWN`), which starts anew as a state is left whose stems play once. How many bars the intro lasts is the set's own figure (`MusicSet.withIntro`), not the director's.
- A twin's voice that joins late (the Lightning enters after the Thunder) comes in at once, in step with that clock, not on a bar line. *Start*: the owner has not heard it.
- **The stage decides, not the way there:** a scene that skips one (a standstill skipped, both twins down at once) goes straight to the state it names. A fight
  first seen in any other stage than `STANDS` begins there, without the intro.
- Nothing before the end of the count tells which way it goes, as the set demands: both ways leave from `COUNTS`. A count held by a Freeze or Silence stays there.
- `end` rings out under `SILENT`, under its own level's ending only: an ending after `FIGHT_OVER` stops nothing, and the level left for the menu or for another ground lets it go like every other stem, over 1 s.
- **Where the last fall wins the level,** the fight's `OVER` and the ending come in one scene. The director's first row sends the music to `FIGHT_OVER` and its second, a block later, to `SILENT`: by the ending's row alone `end` would never begin.
- The diagram shows the usual ways. From `CALM` or `BACK` the table also goes straight to `HELD`, `COUNTS`, `REBORN` or `FIGHT_OVER`, and from `INTRO` to `COUNTS` or `REBORN`, as the next line says.
- A fight that is over by a leak (one twin dead, the other walked out) also plays `end`, while `boss.end` stays silent. *Start*: left as the table gives it, for the owner's ear.
- A wave started again gives a scene without a `Fight`: the fight's set fades out over 1 s and the level's returns after its 3 s.
- At super fast the count lasts 0.6 s; every change within the fight is "at once", so none is late for it.

`MusicDirectorTest` holds these two tables as rows: last state, situation, frames since, next state, when.

## The output

One seam, `SoundOutput`, and two outputs behind `RetryingOutput`. The thread, the follower, the music and the log run the same with either, so every tool sees the
same decisions.

```mermaid
stateDiagram-v2
    direction LR
    [*] --> Null : start
    Null --> Line : opened
    Line --> Null : lost, hung, or woken from sleep
    Null --> Null : every 5 s, not opened
```

| | Audio line (`LineOutput`) | Null output (`NullOutput`) |
|---|---|---|
| Used when | there is a device | `jtd.sound=off`, for good; no device; between two tries |
| `write` | blocks until the line has room: the thread's pace | waits until the 10 ms are over by `System.nanoTime` |
| `framesPlayed()` | the line's own position | empty |
| Player's mute | the same line, master gain zero | the same |

**When the line is given up:**

| Sign | Asked by | Then |
|---|---|---|
| `write` takes less than the block, or throws | the sound thread, each block | null output, first try after 5 s |
| No answer from the driver for 500 ms *start*: a `write`, an opening or a close hangs | `watch()` on a thread of its own, `sound-watch`, twice a second: one WARN for each hang, before anything that may block; a look that comes more than 750 ms *start* after the one before judges nothing, since the whole program stood still then and the sound thread's own rule for a sleep opens the line anew; a line whose write hangs is closed, which lets a write that waits for room return | the same. A call that hangs inside the driver holds the sound thread, and the close with it the watch's: the log says so and the game goes on, unheard |
| A line still plays and its newest block began more than 2 s ago: a sleep, a debugger's stop, or a driver that answered at last after a hang | the sound thread, on the same time the watch reads | the line is closed and opened again at once. A call that was slow and failed left no line, so it waits for the next try like every failure |

- Opening takes a tenth to half a second (trial) and happens on the sound thread, while the null output is in use: nobody hears it, and the mixer goes on afterwards where it was.
- A change from line to null and back is logged once each, not once a try.
- The watch has a thread of its own (the build's review): on the loader's it would wait behind every decode asked before it, the whole first batch at the first level, and a close that hangs would hold decoding.
- What the line throws or refuses, in a write, a close, an opening or when asked where it is, gives it up and leads to another try; nothing of it ends sound for the run. An `Error` on a sound thread is logged before the thread or the task ends.
- **A gap costs more than its block** (measured in the build on the owner's machine, with stalls made on purpose): the line took a stall of 20 ms, counted one late block in 16 at 30 ms and every one from 50 ms on, and after it ran dry its next write took 80 to 274 ms. The true reserve is about 30 ms. `TODO.md` has the entry.
- **No look at the list of devices** (the build's second review): the JDK reads the names anew only where their number changed, and the look is a call into the driver on the watch's thread, which would hang untold and take every later warning with it. What a real device does when it is pulled out or another becomes the default is untried: `../sound.md`, "Not known".

| | Value | Source |
|---|---|---|
| Format | 44.1 kHz, 16 bit, stereo, little-endian | set, section 4; the trial's line opened with it. The rate is one constant |
| Block | 441 frames, 10 ms | the line drains in steps of about 440 (trial) |
| Buffer | 1,764 frames, 40 ms, filled before `start()` | granted exactly. No gap in runs of 3 s, or 1.5 s beside 20 burning threads, that wrote zeros and mixed nothing (trial). So it says little about play, and the preview counts the late blocks |
| Reserve for a late block | about 20 ms | trial. One block of the trial's mixer came 51 ms late on a loaded machine, at normal priority |
| Mixing | `float`, rounded once at the end | matched a reference to 1 unit of 32768 (trial) |
| Our part of the delay | up to 16.7 ms for the pulse and 10 for the block, reckoned; then the buffer, 40 ms by design (69 to 70 ms measured between frames written and frames played, of which about 30 may be the lag of the position the driver reports). The preview with `line` prints it as frames written less frames played: a figure to report, no gate | what follows the line is unknown |
| Counting gaps | the line's position against `System.nanoTime`, by `SoundThread`, which tells `SoundLog` of each late block. **None later than the reserve** is the one gate (`../sound.md`, "Performance") | `available()` missed 5 of 12 (trial) |

**If the owner hears a delay:** the order of steps is in `../sound.md`, "The owner's acceptance".

## The files

| | Sounds once | Loops, ambience, music |
|---|---|---|
| Format | WAV, 16 bit, mono | Ogg Vorbis, quality 5; ambience and music stereo, a tower's or an enemy's loop mono |
| Which | every cue of kind `ONCE`; a loop's start and end | every `LOOP`, every `mus.*`, and two that sound once but are long and stereo: `amb.thunder.far` and `amb.hour.back` |
| Read by | `WavFile`, which parses the file itself (below) | `VorbisFile`, with J-Ogg: `com.github.stephengold:j-ogg-vorbis:1.0.6`, 74 kB |
| Loaded | at the desk's first block, all; tower and enemy loops with them | ambience as it is first listed, what sounds once of it after the effects on any level; then the level's set, then its boss's set, once the scene names the place |

**Names.** `src/main/resources/sound/<name>.<take>.<wav or ogg>`, takes from 1:

| `<name>` | Example |
|---|---|
| a cue's id | `tw.sniper.shot.1.wav`, `amb.rain.1.ogg` |
| a loop's start or end: `<id>.start`, `<id>.end`; the loop's take number picks it | `tw.scorcher.flame.start.2.wav` |
| a stem: `<set>.<stem>` | `mus.twins.fury.1.ogg` |

- **Takes are found by name.** `SoundFiles` asks for `<name>.1`, `<name>.2` and so on, each as `.wav`, then `.ogg`, until neither is there. No count stands in Java. A gap in the numbers
  would hide the takes behind it: `SoundFilesTest` refuses one. Nothing in `docs/DESIGN.md` speaks against finding content by name (checked).
- **Each cue in `Cue` and each stem in `MusicSets` must have a take 1**, or the start fails. The reverse is allowed for a while: a committed file no cue names yet, as
  the fight's stems were until phase 10; since then the test refuses those too.
- **The order of loading is the order of asking**, since one thread does it, task by task. No list of what comes first stands in `SampleLoader`.
- **From `jtd.sound.folder`:** if it holds any take of a name, its takes replace the jar's for that name. "Reload" reads both again.
- **Decoding** runs through two reused buffers into the final `short[]`, whose length the file states: the WAV header, or the position in the last Ogg page. What the
  decoder gives beyond it is dropped: J-Ogg gives 162 to 993 frames too many (trial). The start is exact.
- **Kept for the application's life, by file** (D6): the same level started again decodes nothing.
- J-Ogg registers a reader with `AudioSystem` that takes the start of every WAV, after which the JDK's own readers refuse the file (found in phase 2). So nothing of ours asks `AudioSystem` for a file: `VorbisFile` calls J-Ogg directly, and `WavFile` reads the header and the samples itself and refuses what is not 16-bit PCM.
- Resources are copied without filtering (`pom.xml`), so Maven does not damage binary files.

Sizes: `../sound.md`, "Counts and sizes". Notices: [`phases.md`](phases.md), preparation A.

## What the player can set

| Key in `settings.properties` | Values | First start |
|---|---|---|
| `sound` | `on`, `off` | `on` (Q17; it was `off` until phase 8). The mute's key and button write it, so the choice is kept between runs |
| `musicVolume`, `effectsVolume` (ambience with it) | 0 to 100 | 70 *start*; written once the player has moved it |

An unreadable value counts as the first start's. `jtd.sound=off`, a system property for tools, puts the null output in the line's place whatever the setting says.

**The slider** (`HudSlider`, the owner's choice after the review):

| | Rule |
|---|---|
| Kind | a `JSlider` that paints itself through `HudControls`' colours, 0 to 100. Its own mouse listener takes the place of the look's, so that a click gives `SliderTrack`'s value |
| `SliderTrack(int from, int length, int least, int most)` | `valueAt(x)`: the nearest value, and the ends beyond them. `pixelOf(value)`: the knob's middle. Plain values, tested |
| Mouse | press and drag anywhere on the track; the volume follows while dragging; the setting is kept on release. A click never takes the keyboard's focus |
| Keyboard | reached with Tab. Left and Right move by 5 *start*, Home and End go to the ends. The slider binds no other key: **Enter, Escape and Tab are its owner's**, as a field's are `DevShortcuts`' (the sound panel binds Enter and Escape once and keeps Tab among its own controls). While a slider has the focus, the game's own keys rest, as with a dev panel's field |
| Look | the knob and the filled part in the accent, a border when focused and none at rest, dim while muted. **Dim is a look of its own (`setDimmed`), not disabled:** a muted slider can still be set, so muting never takes the focus from it |

**The mute** is a `HudToggleButton` and the key `V`. The plain key is free; Alt+V is the dev panel's save. Button and sliders stand in a panel that a "Sound" button in the header opens (the owner picked placement A; `../sound.md`, "The header's seam").
