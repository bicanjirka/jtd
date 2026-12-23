# Plan: Sound

> **Proposal, nothing is built.** Implements [`docs/features/FEATURE-sound.md`](../features/FEATURE-sound.md) (the
> request). Branch `sound`, written from reading the code on 2026-12-23, with the owner's answers and verdicts on two rounds of sounds in it. No
> build, test or game was run for it. No agent can hear, so nothing here says that any sound is good.

**Progress:** none. The owner has heard rounds 1 and 2 and answered every question of the request. **No phase waits for an answer or for
a sound**, round 3's included: it is made, and the owner has not heard it yet. Phase 6
alone waits for something of the owner's: the pick between the layouts that phase 0 draws. Phase 3's check needs five minutes of the
owner's, to hear the first sound and record its delay.

Marks: ✅ settled, ❌ dropped, ❔ needs the owner, ⭐ the recommended option. "Q3" is a question of the request, "T1" a
technical gap of this plan. **Every type name marked *new*, and every number marked *start*, is proposed**: a *start*
number is a first value to tune by ear.

## How to read this plan

| You are | Read |
|---|---|
| The owner | "The design in short", "What it changes in today's code", "The next change, and what you touch", "Phases", "What the owner decided" |
| The builder | this file whole; `sound/scene.md` and `sound/mix.md` before phase 1; your phase in `sound/phases.md` |
| The reviewer of a phase | "Fixed for the whole feature", "Decisions", and the phase's "Check" |

| File | Holds |
|---|---|
| [`sound/scene.md`](sound/scene.md) | what each sound reads in the game, its number, its tier, and the change it needs |
| [`sound/mix.md`](sound/mix.md) | the numbers of the table of cues, the music's states, the mixer, the device, the files |
| [`sound/phases.md`](sound/phases.md) | every phase: files, tests, check, what it waits for |
| [`sound/decisions.md`](sound/decisions.md) | the decision records, Q3's facts among them (D5) |

## Goal

The Storm Ridge gets music, ambience and effects, and the sounds every level shares are heard on every level. What is
heard follows the game and never changes it.

**Not in it:**
- the other five levels' own music, ambience and bosses (Q1); sound running backwards, and music that grows as a boss's
  health falls (Q18: both come with The Last Hour); music in the menu (Q9);
- making the sounds themselves, which goes on in rounds beside this plan ("The rounds of sounds");
- left out of the first version on purpose, each a line in `TODO.md`:
  - a click for every button (`ui.click`): each act that matters has a sound of its own, and keys bypass the buttons;
  - finding a device again that was lost in play: silence until the game is started again;
  - a fade as the window closes: today's exit closes nothing, and the final check decides;
  - a crowd sound growing louder instead of being dropped, and a loop growing with the number of its sources;
  - a cue for a hit that armour absorbs, for which round 2's Sniper sound would fit (the owner's idea);
  - what should differ from tower to tower in shots and hits, such as the Aerie's launch at a Release only. The first pilot treats all towers
    alike (the owner's rule).

## The design in short

1. **A sound scene is described, then played**, as a frame is described, then painted. At each render pulse the game
   loop looks at the world and writes one immutable `SoundScene` (*new*): what is happening, and the situation the
   music follows.
2. **One rule decides what starts.** Each entry names its cue, whose it is, and a number that rises with each new
   happening. The sound thread compares the scene with the last one it heard. A higher number, or an entry that was not
   there, is a new sound. An entry that stays the same is silent.
3. **The sound thread owns everything audible**: which voices play, the music's clock, the mixer and the machine's line.
4. **A table of cues** says how each may be heard: its tier, how many at once, how close together, and what raised speed
   does to it.
5. **Audio is files**, committed beside the recipe they were made with (Q3): code, a score, or the words and the seed for the
   local model.

```mermaid
flowchart LR
    subgraph loop[game-loop thread]
        frame[BoardRenderer.buildFrame] --> pulse[RenderPulse.scene]
        world[GameWorld] --> pulse
    end
    subgraph edt[EDT]
        speed[speed]
        settings[mute, volumes, window left]
    end
    subgraph sound[sound thread]
        follow[SceneFollower] --> admit[CueAdmission]
        follow --> music[MusicPlayer]
        admit --> mixer[SoundMixer]
        music --> mixer
    end
    speed -->|a volatile| pulse
    pulse -->|SoundScene, one volatile| follow
    refused[a refused payment] -->|a queue| admit
    settings -->|SoundLevels, one volatile| mixer
    loader[sound-loader thread] -->|SoundBank, one volatile| mixer
    mixer -->|blocks of samples| line[(SourceDataLine)]
```

## What it changes in today's code

This section is the answer to "how big must the impact be". All line counts are estimates.

| The impact, whole | The first set, 56 sounds | All that is built for The Storm Ridge, 102 sounds (Q16) |
|---|---|---|
| Files changed | 28, about 210 lines | 29, about 220 lines; and up to 5 more, about 12 lines, for the marks a wave's end wipes (Q21) |
| of them in the domain | 7 files, about 40 lines (six in `td.tower`, and `GameEngine`); the game's rules read none of it | 8 files, about 50 lines; and those 5 with their 12 |
| New code | 46 types, about 2,300 lines | the same types, about 2,600 lines: the rest is rows and reads |
| New tests | about 700 lines | about the same: tests guard rules, not cues |
| Audio in the repository | about 15 MiB | about 23 MiB; budget 40 (D5) |
| Memory while a level is played | up to about 130 MB (T2) | the same: music takes nearly all of it |
| Threads | 2 more: `sound` for as long as the game runs, `sound-loader` while it loads | the same |
| New dependency | one, a Vorbis decoder of 74 kB, from phase 7 | the same |

**How the sounds are counted.** The Storm Ridge can play 90 (the map's 94 hold four that the level cannot show). The button's
click is left out: 89. The one sound of a ready spell becomes eleven, one for each spell, which is ten more: 99. The Stormcaller and the Hexer get
a throw of their own: 101. The Sniper gets a hit, which the map had kept silent: **102 are built**. The first set was 41 (the brief's 41 less
the click, plus the Nuke). It gains the ten, the two throws, and three hits, the Sniper's, `tw.burst.arc` and `tw.burst.soul`: **56**. The last two
come from the others, so **46 remain.** `study/cue_sources_rest.md` read the code for them (its 49 rows are these 46, the Nuke, `arc` and
`soul`): 44 can be read as the code is, 2 need a kept mark, about 12 lines in three files (`tw.obelisk.rune` 8, `tw.aerie.release` 4).
The five sounds more than before weigh about 0.4 MiB, so the sizes above stand.

The table below is for **the first set**.

| File | Change | Why | Lines |
|---|---|---|---|
| `TowerDefense` (554 of 600) | builds the frame through a method of its own that also calls `GameSound.describe`; tells it the speed (`showPace`), the menu (`showMenu`), the window left and entered; wires the switches, the key and the dev row | the one class on both sides | +26 |
| `LoopDriver` (245) | holds the `RenderPulse` in place of two calls; hands out it and `int game()` | one way to run a pulse; the scene must name its game | +8 |
| `GameEngine` (567 of 600) | `closeIfOver` keeps the tick that decided the level, `decidedTick()` hands it to `td` | after a lost level the enemies walk on, and those that walk out then must not sound as lost lives | +4 |
| `PlayerSettings` | three key names | kept choices | +6 |
| `util/ThreadConfined`, `util/Threads` | owner `SOUND`, the thread's name | Checkstyle asks every mutable class for an owner | +4 |
| `tower/burst/BurstBlasts`, `BurstLightning` | `endFight` drops what is in flight and **keeps the marks that landed** | the blast or bolt that ends a wave is neither seen nor heard today; Q21 wants both. The Stormcaller's and the Hexer's hits read the same blasts | ±4 |
| `tower/aerie/AerieImpact`, `AerieFactory`, `AerieTower` | a kept mark for each hit; the tick a missile last left, kept where `AerieTower.act` launches | neither leaves a trace today | +30 |
| `tower/obelisk/ObeliskTower` | `holdsAnyone()` over `fight.inside` | the field's own answer, not a second copy of its reach | +4 |
| `key/Key`, `ui/control/GameKey`, `KeyCommand`, `KeyInterpreter`, `KeyCommandRunner` | one key for the mute, on the way the two view switches' keys take | a mute from the first audible phase on | +13 |
| `ui/hud/GameScreen` | `onWindowEntered`, beside `onWindowLeft` | Q7 | +10 |
| `ui/hud/ViewSwitches` | holds `SoundSwitches`; its button stands with the other two | controls | +8 |
| `ui/hud/PanelDev` (234), `DevHelpText` | the Sound row and its keys | trying sounds | +12 |
| `balance/LevelPlay` | an overload that hands the engine to a watcher after each tick | the preview | +12 |
| `PerformanceHarness` (513) | rows "Sound scene" and "Sound alloc" | the budget | +18 |
| `checkstyle-imports.xml`, `checkstyle.xml` | the layer map; the ban on the game's random also for `td.sound` | rules a tool can check | +45 |
| `pom.xml`, `.gitattributes` | the decoder; audio is binary | Ogg Vorbis | +8 |
| `.claude/skills/jtd-run/Driver.java` | sets `jtd.sound=off` | a live pass must not sound on the owner's machine | +1 |

No listener, no `GameHost` method, no change to `GameLoop`; `GameEngine` keeps one tick and no rule of it changes.

**How many other types a class may know (at most 30).** Counted on today's code with the project's Checkstyle version:

| Class | Knows today | What the plan does |
|---|---|---|
| `PanelHeader` | **30, full** | it learns nothing: the controls go into `ViewSwitches` (6), whose buttons it already lays out |
| `PerformanceHarness` | 29 | it learns `RenderPulse` alone and names no type of `td.sound`: 30, full. One more would need a split first |
| `AerieTower` | 28 | it learns the hit's mark: 29 |
| `GameScreen`, `PanelDev` | 28, 26 | no new type; the Sound row |
| `TowerDefense` | 44, a listed debt | it learns `GameSound` alone: one more in a class that owes the rule already. The debt list does not grow |

⚠️ The Burst's change is **seen** as well: the last blast and bolt of a wave will be drawn, as the Mortar's already is
(`MortarImpact` keeps its marks). They age out by themselves, since `BurstTower.settle` runs between waves too. The
owner wants it so (Q21).

## The next change, and what you touch

| You want | You touch | A build? |
|---|---|---|
| **Another take of a sound**, or a louder master of it | its file in the folder of `jtd.sound.folder`, then "Reload" in the dev panel. Once kept: the file in `src/main/resources/sound/`, its recipe, and the count of takes in `CueRules` | no; yes to ship it |
| **A number tuned by ear** (level, gap, voices at once, pitch) | the cue's row or its tier's in `CueRules` | yes |
| **A new cue** for something that already leaves a stamp | a value in `Cue`, a row in `CueRules`, one read in the reader it belongs to (`listen`), the files | yes |
| **A new cue** for something that leaves none | the same, and one mark kept by `MomentMemory` in the class that makes it happen | yes |
| **A new tower** | its method in `TowerSoundings`: the compiler asks for it, since `TowerVisitor` does; its cues as above, a shot and a hit at least. Building, selling, upgrades and tiers sound without a change. A spell the player casts needs a ready cue of its own and its line in the table from spell to cue; without it, it is ready in silence | yes |
| **A new enemy** | nothing: its death sounds by its rank. For a voice of its own, a cue read by its `BodyArchetype` in `EnemySoundings` | yes, for the voice |
| **A new level** | a row for its `GroundMotif` in `MusicSets`; its ambience as cues read by that motif in `RoundSoundings`; the files. Without them it plays with the shared sounds only | yes |
| **A new boss** | a reader beside `TwinsFightReader` that lists its cues and tells its `Fight`; a value in `FightSet`; its set in `MusicSets`; the files. The scene, the player and the mixer stay as they are | yes |
| **Another rule for a pause, a standstill or fast speed** | the buses or the tiers in `mix`; every cue follows | yes |

The first kind is heard in the running game after "Reload"; for the others the preview renders the moment to a file.

## Fixed for the whole feature

- **The engine and the domain know nothing of sound.** Checkstyle's import map holds it.
- **Sound decides nothing.** It draws nothing from `RandomSource` and writes nothing the game reads. A variant or a random
  thunder is picked from a hash of what sounds. The Checkstyle rule that bans the game's random in `td.ui` is widened to
  `td.sound`.
- **Sound tells no more than the player may see.** An enemy that has not entered (`isInactive()`) or is unborn
  (`MobPhase.isUnborn()`) gives **no entry at all, neither a moment nor a loop**: the walk skips it before any cue is
  asked. An invisible enemy is drawn as a pale body and can be clicked (`docs/UI.md`, `docs/GAMEPLAY.md`), so hearing it
  tells nothing new.
- **Sound never stops the game.** No device, a missing file, or a fault in our code gives one log line, then silence.
- **Real time limits the crowd, never ticks.** Gaps and fades are counted in samples.
- **Only the crowd may be missed.** Every other cue reads state that stands far longer than the gap between two pulses.
- **Only sounds the owner kept by ear are committed.** Until then the game reads them from a folder.
- **Off until it can be controlled.** Until the phase with the controls, sound is off unless the player turned it on
  with the mute key; that choice is kept between runs.
- **Numbers live in tables** (`CueRules`, `MusicSets`, both *new*), reached by roles: `TowerFactory.Type`,
  `BodyArchetype`, `GroundMotif`.

## Packages and types

All new. The split is the frame's: `td.ui.render` (records), the builders, the painter.

| Package | Its secret | May import from `td` |
|---|---|---|
| `td.sound.scene` | what a moment's sound consists of, as values | `board`, `util` |
| `td.sound.listen` | where in the world each sound is read | `sound.scene`, the actors and the world; not `level`, `dev`, `save` |
| `td.sound.mix` | what is heard of a scene: policy, music, arithmetic | `sound.scene`, `board`, `util` |
| `td.sound.play` | the machine: thread, line, files, decoder | `sound.mix`, `sound.scene`, `util` |

| Type | Role |
|---|---|
| `scene.SoundScene`, `scene.Sounding` | records: the whole scene; one entry of it |
| `scene.Cue`, `scene.CueKind` | enums: every sound's id; once, loop or scattered |
| `scene.Situation`, `scene.WaveStage`, `scene.Ending` | what the music and the mix follow; the wave's state; none, won or lost |
| `scene.Fight`, `scene.FightSet`, `scene.FightStage`, `scene.FightVoice` | a boss's fight as its music sees it: which set, which stage, which voices stand |
| `scene.GamePulse`, `scene.RoundSight` | records: what the builder is told that the world does not hold |
| `listen.SoundSceneBuilder` | builds the scene, whole, from a `GamePulse`, the board's mood and the world |
| `listen.TowerSoundings` | a `TowerVisitor`: what each kind of tower sounds like now |
| `listen.EnemySoundings` | deaths, leaks and casts |
| `listen.TwinsFightReader` | the twins' moments and their `Fight`. The next boss gets a reader of its own beside it |
| `listen.RoundSoundings`, `listen.SituationReader` | waves, bonus, lives, outcome, spells ready; the situation |
| `mix.CueRule`, `mix.CueRules`, `mix.CueTier`, `mix.SoundBus` | the table of cues |
| `mix.SceneFollower` | compares two scenes: what starts, what stops |
| `mix.CueAdmission` | which of the starts is heard, which waits, and the reason for each refusal |
| `mix.MusicSet`, `mix.MusicSets`, `mix.MusicPlayer` | a set's stems by state; the bar clock and the fades |
| `mix.SoundMixer`, `mix.Voice`, `mix.LowPass` | the arithmetic, in fixed blocks |
| `mix.Sample`, `mix.SoundBank` | decoded sound; everything loaded, as one immutable map |
| `mix.SoundLevels` | record: silent or not, the music's volume, the effects' volume |
| `mix.SoundLog` | the last cues played or held back, with the reason |
| `mix.SoundOutput` | interface, one method: takes a block. The line implements it, and so does the preview's file |
| `play.SoundThread` | the thread: scene, requests, mixer, output, until closed |
| `play.LineOutput` | the only file that names `javax.sound` for playing |
| `play.SampleLoader`, `play.WavFile`, `play.VorbisFile` | reads the files on a thread of its own |
| `td.RenderPulse` | public. What a render pulse does beside the picture: stamps the towers sold and publishes the spell bar before the frame, describes the sound scene after it. **The game, the preview and the harness all go through it**, so all three hear the same |
| `td.GameSound` | what `TowerDefense` holds: publishes each scene, takes the EDT's facts, owns the thread |
| `td.ui.hud.SoundSwitches`, `td.ui.hud.DevSoundSection` | the player's controls; the dev panel's Sound row |
| `td.tower.aerie.MissileHit` | record: where and when a missile hit, kept for a moment |

```mermaid
flowchart LR
    LoopDriver -->|settle, before the frame| RenderPulse
    GameSound -->|scene, after the frame| RenderPulse
    SoundPreview -->|both| RenderPulse
    PerformanceHarness -->|both| RenderPulse
    RenderPulse --> SoundSceneBuilder
    RenderPulse --> GameEngine
```

| `RenderPulse` | Does |
|---|---|
| `settle(double animationSeconds)` | `towers().noteDepartures(...)`, `spells().publishBar(...)`: the two calls `LoopDriver.render` makes today |
| `scene(int game, int time, double speed, BoardMood mood)` | fills the `GamePulse` from the engine and returns the `SoundScene` |

`LoopDriver` makes it from the engine it already has and hands it out, so its constructor and its three test sites stay
as they are. Being in `td`, it can read `GameEngine.round()`, which nothing outside `td` can.

The block for `checkstyle-imports.xml` is written out in [`sound/phases.md`](sound/phases.md), phase 1. It bans
`td.sound`, `javax.sound` and the decoder for everyone at the top of the map, and lets in only `GameSound`,
`RenderPulse`, and `td.ui.hud` for the two values `SoundLevels` and `Cue`. `docs/DESIGN.md` §2 gets the four rows, and
"outside" in its picture of the layers gains `sound`.

## The scene

Details and the rows: [`sound/scene.md`](sound/scene.md).

| `SoundScene` | Type | Holds |
|---|---|---|
| `game` | `int` | `LoopDriver.game()`: another number means another game. It rises on a load, a restart, a wave started again and a loaded save |
| `situation` | `Situation` | below |
| `soundings` | `List<Sounding>` | at most one entry for each cue and source, the newest |

| `Sounding` | Type and unit | Example |
|---|---|---|
| `cue` | `Cue` | `MORTAR_BLAST` |
| `source` | `long` | an enemy's `id()`, a tower's cell (`x + y × width`), or 0 |
| `number` | `int`: the tick it happened, or a count; 0 for what only is or is not | the tick of the blast; how many upgrades the tower has bought |
| `across` | `float`, 0 to 1 of the board's width | 0.5 when it has no place |

| `Situation` | Type | Read from |
|---|---|---|
| `place` | `GroundMotif`; none in the menu | `world.level().ground().motif()`: each of the six levels has its own |
| `wave` | `WaveStage`: `BUILDING`, `RUNNING` | `waves().clock().out()`. What the level's music makes of it: "The music" |
| `fight` | `Optional<Fight>` | the reader of the boss in play |
| `standstill` | `boolean` | `world.phaseTurn().isOn()` |
| `speed` | `double`, times normal; 0 in a pause | `showPace` keeps it for the next pulse, an independent scalar |
| `ending` | `Ending`: `NONE`, `WON`, `LOST` | `GameEngine.outcome()`, turned into the scene's own value by `RenderPulse` |

| `Fight` | Type | For the twins |
|---|---|---|
| `set` | `FightSet` | `TWINS` |
| `stage` | `FightStage`: `STANDS`, `HELD`, `COUNTS`, `OVER` | a twin or both fight; the standstill of a fall; the ten seconds; both down |
| `force` | `int`, how often the fight has grown | 0, and 1 after the rebirth. For a boss in phases: the phase, and a layer that joined stays (Q8) |
| `voices` | `Set<FightVoice>`: `FIRST`, `SECOND` | the Thunder and the Lightning, each while it stands |

**The rule on the sound thread** (`SceneFollower`), for each cue and source:

| Last scene | This scene | Cue sounds once | Cue is a loop |
|---|---|---|---|
| absent | present | starts | fades in |
| present, lower number | present, higher number | starts | goes on |
| present | present, same or lower number | nothing | goes on |
| present | absent | plays to its end | fades out, with its end sound if it has one |
| any, of another `game` | any | **nothing starts**; what plays or waits fades out in 0.1 s | as in the rows above |

- **A number that falls is silent**, so a downgrade is not heard as a purchase.
- **The crowd's moments are listed for 20 ticks**: one second at normal, 60 ms or about 3.6 pulses at super fast. That
  bounds the list as the dead pile up through a wave. **Everything else is listed for as long as its state or its mark
  stands.** A pause leaves both listed, and silent.
- **A new game adopts its first scene**: towers restored from a save, spells already ready and marks still standing are
  taken as heard. A loop that is in both scenes goes on, so the rain does not dip as a wave is started again.

**Cost.** One more walk over towers and enemies each pulse, the dead included, since they stay listed until the next wave
(`EnemyRoster`). A dead enemy costs one look at its stamp. The Burst's, Mortar's and Sniper's lists are copied once more
each. Budget: "Performance".

**What can be missed.** Between two pulses at super fast five or six ticks pass. Several blasts of one tower then count
as one. That is a crowd sound.

## The table of cues

Numbers and sources: [`sound/mix.md`](sound/mix.md). The six tiers in short:

| Tier | At once | Too close to its last | Super fast (16.7×) | In a pause | In a standstill | After a loss |
|---|---|---|---|---|---|---|
| Always heard | 1 to 2 | **waits, never dropped** | the same | plays out | plays | plays |
| Own act | 2 | **answered by the one just begun** (40 ms) | the same | **starts, undulled** | starts | nothing left to do |
| Announcement | 1 | dropped | the same | plays out | plays out | none |
| Crowd, every few seconds | 2 a cue | dropped | wider gap | rings out | rings out | none |
| Crowd, many a second | 3 a cue | dropped | **silent** (Q5) | rings out | rings out | none |
| Loop | 1 a cue | - | the same | the fight's fade out, the place's go on dulled | the fight's fade out | the place's go on |

At fast (3.3×) every tier is as at normal, with its gaps in real time.

**An always-heard cue that comes too close to its last waits out the gap.** Two may wait for a cue; a further one joins
the last that waits. So a flood of leaks is a run of sounds at the gap's pace, and after any leak one starts within a
gap. **One cue has a rule of its own**, `boss.bond.count`: a newer second takes the waiting one's place, and what waits
is dropped as the count ends, so no pulse trails into the rebirth.

**One cue silences the rest for a moment.** Before the Nuke's blast the owner wants "0.2s of complete silence". The file begins with that silence,
and the mixer holds everything else at nothing for as long. It is one more column in the table and about 20 lines in `mix`; the game's rules
do not change ([`sound/mix.md`](sound/mix.md), "The Nuke's silence").

**Every own act is answered, and the crowd's limits never hold one back.** The gap is each cue's own, so a build and a sale do
not compete. It is 40 ms: only two acts of one kind in the same instant fall inside it, such as two casts of one spell ordered
in a pause, which land on one tick. They are heard as one sound. Waiting would play the second as a stutter.

After a **win** the board's last deaths and blasts sound as in play, under `sig.victory`. After a **loss** the enemies
walk on in silence, since the player is not playing any more. One that walks out then costs no life (ADR 0052), so only leaks
stamped up to the tick that decided the level are listed (`RoundSight.decidedAt`). And the pause a lost level sets does not dull
`sig.defeat`: the ending is asked before the pause.

## The music

The sound thread keeps one clock per set, counted in samples. All its stems run in step, heard or not, and a state only
moves their volumes. `WaveStage` and `Fight` are read afresh each pulse, so nothing waits for an event that was missed.
Fades and levels: [`sound/mix.md`](sound/mix.md).

**The level's music belongs to calm moments** (Q2). In a wave the player hears the rain, the wind and the effects, and the music far behind them;
the boss fight has its own set. The owner chose how it gives way in round 2's try-out:

| What | The owner's setting, a starting point to be heard again in the game |
|---|---|
| the form | it goes quiet, 18 dB back; it does not slow down or stop |
| what tells it | the wave itself: `Situation.wave` is `RUNNING`. One value of the scene, which cannot flicker, and no new event |
| leaving | at once, over 1 s |
| returning | over 4 s, once 3 s of calm have passed since the wave ended |
| where it goes on | where it is: its clock never stops, so it never begins anew |

It returns when the 3 s are over and does not wait for a bar line, as in the try-out. A wave sent within those 3 s finds it still back. The seconds are real
time at every speed. In a lull within a wave the music stays back.

```mermaid
stateDiagram-v2
    direction LR
    [*] --> Calm : level starts
    Calm --> Back : a wave is sent
    Back --> Calm : 3 s after the wave ended
    Calm --> BossFight : a boss with a set, next bar
    Back --> BossFight : a boss with a set, next bar
    Calm --> Silent : level over
    Back --> Silent : level over
```

**The set is one stem**, `bed`: round 2's score for a solo cello, 60 BPM, 32 bars, 128 s. Round 1's `pulse` and `danger` are not used.

The twins' fight. Its stems are kept as they are, `fury` in its round 2 take. "Force" is `Fight.force`:

```mermaid
stateDiagram-v2
    [*] --> Intro : round starts, next bar
    Intro --> Stands : after 4 bars
    Intro --> Held : one falls, at once
    Stands --> Held : one falls, at once
    Held --> Counts : standstill over or skipped
    Counts --> Reborn : called back, at once
    Counts --> Over : the other falls, at once
    Reborn --> OneVoice : one falls, at once
    OneVoice --> Over : the other falls, at once
    Over --> [*]
```

`Reborn` and `OneVoice` are the stage `STANDS` with force 1, with two voices and with one. `Held` lasts 2.4 s
(`TurnLengths`, `PHASE_BEGAN`). The Bond acts once a fight, so after the rebirth a fall brings no count.

| Case | What the music does |
|---|---|
| A wave started again | another `game`: the board is calm, so the level's music returns after its 3 s, its clock running on; from a fight's set it fades back to the level's |
| A standstill skipped | the next scene says `COUNTS`: the standing twin's voice joins the held tone |
| The count held by a Freeze or Silence | nothing: no new second is counted, `COUNTS` goes on |
| Super fast | the count lasts 0.6 s; every change of the fight is "at once", none waits for a bar |

## Threading

| What | Owner | How it crosses | Why it is safe |
|---|---|---|---|
| `SoundScene`, the speed with it | written by the game loop; by the EDT while the loop is stopped (leaving to the menu) | one `volatile` | immutable, one writer at a time, as `LoopDriver.gameTime` |
| The speed, before that | the EDT (`showPace`); the game loop reads it into the scene | one `volatile` | an independent scalar |
| A refused payment | the ledger's caller on either thread puts, the sound thread takes | `ConcurrentLinkedQueue<Cue>`, as `GameEngine.requests` | no state shared |
| `SoundLevels`: mute, volumes, and silence while the window is not in front | the EDT | one `volatile` record | correlated values in one snapshot |
| `SoundBank` | the loader fills a local map, then publishes | one `volatile` | finished object |
| Voices, music clock, last scene, what waits | the sound thread | never leave it | `@ThreadConfined(SOUND)`, *new* owner |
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
    S->>S: adopt it
```

- **Start:** `GameSound`'s constructor starts a daemon thread named `sound`. Opening the line took a tenth to half a
  second in the trial, and happens there, never on the EDT.
- **Leaving to the menu:** no loop runs there. `showMenu` calls `GameSound.leaveLevel()`, which publishes an empty scene.
  A stopped loop alone does not silence a loop sound, which is right for the short stop of a rebuild.
- **Exit:** the window is `EXIT_ON_CLOSE` and nothing is closed today. The thread is a daemon and ends with the program.
- **Pace:** the line's `write` waits for room, so the thread needs no timer. Its priority is `MAX_PRIORITY`.
- `Threads.assertOn` guards the mixer.

## Failure

| What fails | What happens |
|---|---|
| No device at start | `LineUnavailableException` or `IllegalArgumentException` (the trial saw the second one on a Java without sound): one WARN, the thread ends, the game is silent |
| A device lost in play | not measured by the trial. The line's position stops against the clock; after 2 s (*start*) one WARN, then silence until the game is started again |
| A file missing or unreadable | one WARN naming all of them; those cues are silent. It covers files the tables count and files in the folder; a cue or a set that counts none is silent without a warning. Not a `GameStartupException`: a sound decides nothing |
| The scene's build throws | `GameSound.describe` catches it (`RuntimeException`), logs it once with its stack, publishes an empty scene and stays silent for the run. Without this the loop would log it 60 times a second (`GameLoop.runRender`) and lose the frame too |
| The sound thread throws | caught at its top, logged once, the line closed. Nothing waits for that thread, so the game does not notice |
| A block comes late | a gap is heard. The dev row counts gaps by the line's position against the clock, since `available()` misses them |

## Tools

| Tool | Where | What it does and writes |
|---|---|---|
| **The Sound row** | `DevSoundSection`, dev panel | plays any cue; shows the last 12 cues played, and from phase 5 those held back and why; counts gaps; "Reload" reads the files again. It passes plain values through callbacks, as the other rows do. A state of the music is reached by the panel's own jump to a round |
| **A folder instead of the jar** | system property `jtd.sound.folder` | the takes lying there replace the jar's for their cue. A folder can be listed, a jar cannot, so takes the table does not count yet play from here. A new take is heard after "Reload", with no build |
| **The preview** | `.claude/skills/jtd-sound/SoundPreview.java`, compiled by `mvn verify` with the other skills' tools | plays a scripted level with `LevelPlay` and `ScriptedPlayer`, 60 pulses a second of made-up time, through the same `RenderPulse`, table and mixer. Writes `target/sound/<name>.wav` and `<name>.cues.tsv` (time, cue, source, played; from phase 5 also what was held back and why). Arguments: level, script, seed, speed, rounds, or one cue. `LevelPlay` gives a million lives and never stands still, so the preview carries standstills through with a `Standstill` of its own, and a defeat and the last life are previewed as single cues only. Its engine (`GameEngine.housePlayed`) also casts every tower's spell, and the level's, itself as soon as a charge is ready: those spells sound without being in the script, and earlier than a player would cast them. It does not matter for what the preview proves, since a cast leaves the same stamps whoever ordered it; a refused cast is never heard there and is tried as a single cue |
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
| Memory of a level's sound | ≤ 200 MB | the same line | 176 KB a second of stereo; about 130 MB reckoned |

**What the harness cannot see:** the sound thread's share of a core, the garbage a level's decoding makes while the game
already runs, and the delay to the ear. The first two are measured once in phase 7, with a flight recording of the live game.

## Tests

By ADR 0025. How a sound is chosen, mixed or timed is a look: checked once in the preview, no test kept.

| Test (*new*) | The harm it guards |
|---|---|
| `SoundSceneBuilderTest`: a seeded play of a level built in the test, with a scene built after every tick, ends as one without | sound changing the game |
| `SoundSceneBuilderTest`: an enemy not yet entered or unborn has no entry of any kind, moment or loop | telling what the player may not know |
| `SoundSceneBuilderTest`: a leak, a last life and an ending are listed for as long as they stand, whatever ticks pass between two scenes; an enemy that walks out after the level is decided is not listed, while the leak that decided it is | a lost life unheard at super fast, or one told that was not lost |
| `SceneFollowerTest`: the five rows of the rule above, on plain values | a pause or a restart that replays, a warning that does not come; too rare to meet in play |
| `CueAdmissionTest`: starts of an always-heard cue closer than its gap: one sounds within a gap of the last of them, whatever their number; at the caps such a cue and an own act still start | a lost life unheard among others |
| `SoundThreadTest`: an output that fails, a scene that throws in the follower: the thread ends, the caller goes on; closing ends it. A fake `SoundOutput`, no sleeping | a dead or hanging game, a suite over 60 s |
| `SoundMixerTest`: a loop's join and a stem's step across blocks are exact to the sample | fiddly arithmetic, on plain values |
| `CueRulesTest`: every file that `CueRules` and `MusicSets` count (takes, a loop's start and end, stems) lies in `src/main/resources/sound/` and reads, and every `.wav` and `.ogg` there is counted by one of them. Other files, such as the notices, are skipped | a jar shipped with a silent cue that was meant to sound |

**Both tables count committed files only.** A cue or a set with none is allowed, and silent in a jar: so the test is green from the
first phase, while sounds nobody has kept yet play from the folder.

The kept marks of the Burst and the Aerie get no test, since nothing in the game reads them. No test opens a line:
`LineOutput` is made only by `SoundThread.start`, which no test calls. CI needs no sound device.

## Phases

Each is one commit with `mvn verify` green and the game playable; details in [`sound/phases.md`](sound/phases.md).

```mermaid
flowchart LR
    P0[0 Mock the controls] --> P6
    P1[1 The scene] --> P2[2 The preview]
    P2 --> P3[3 The line]
    P3 --> R1{{review}}
    R1 --> P4[4 The dev row]
    P4 --> P5[5 Effects and signals]
    P5 --> R2{{review}}
    R2 --> P6[6 Controls and own acts]
    P6 --> P7[7 Rain, loops, pause]
    P7 --> R3{{review}}
    R3 --> P8[8 The level's music]
    P8 --> P9[9 The twins]
    P9 --> R4{{review}}
    R4 --> P10[10 The rest of the level]
    P10 --> R5{{review}}
    R5 --> P11[11 Wrap-up]
```

| # | What there is after it | New types | Lines of Java, about | Waits for the owner's |
|---|---|---|---|---|
| 0 | two layouts of the controls to pick from | - | - | nothing |
| 1 | the game describes what can be heard; nothing plays | 11 | 320 | nothing |
| 2 | an agent can render a wave to a file | 12 | 550, the largest | nothing |
| 3 | **the first sound in the game**: the call that starts a wave. Off until the mute key turns it on | 4 | 280 | nothing |
| 4 | sounds are tried without a build | 2 | 130 | nothing |
| 5 | every tower's shot and hit but the loops, enemies, spells, signals; the Nuke's silence | 4 | 440 | nothing |
| 6 | mute and volumes; building, buying and selling heard, and which spell is ready. **From here sound is on at the first start** | 1 | 215 | **pick between phase 0's layouts** |
| 7 | rain, wind, streams; the calmer pause | 2 | 220 | nothing |
| 8 | the level's music, near in calm moments | 5 | 270 | nothing |
| 9 | the twins' fight | 5 | 200 | nothing |
| 10 | every upgrade, spell and enemy of the level | - | 300 | nothing |
| 11 | the skill, the docs, the live pass | - | - | nothing |

Phases 1 to 9 come to about 2,600 lines: the 2,300 new ones, the changes to today's code, and the preview's tool. Tests are
not counted. A sound is committed only once the owner kept it, but no phase waits for that. **A review stands after phases 3, 5, 7, 9 and 10**, by a fresh reviewer who built none of it; what
each asks is in `sound/phases.md`.

## The rounds of sounds

The sounds are made in rounds beside the phases: round 3 is made and waits for the owner's ear. What a round is, what
round 3 holds, who judges, and the owner's listening time stand in the request, "The rounds". For the plan it matters that:

- a sound is committed only after the owner's "keep"; until then it plays from the folder and no phase waits for it;
- of the first set's 56 sounds 32 are kept. The other 24 are round 3's, 7 changed and 17 new, and the owner has not heard them yet;
- phase 5 takes the first set as it then stands, and phase 10 the level's other 46 sounds as their rounds end;
- a new take changes a file and at most one number in `CueRules`;
- effects are made by kind (Q2): the local model for natural sounds, code for game-like ones, the other way where the first fails. The
  game sees no difference: each is a file.

## Decisions

The records, with context, what was rejected and the consequences: [`sound/decisions.md`](sound/decisions.md).

| D | Decided | ADR |
|---|---|---|
| D1 | A sound scene is described each pulse, then played; there are no sound events | 0054 |
| D2 | The player's acts are read from the state too | - |
| D3 | One line and our own mixer; a block of 10 ms and a buffer of 40 ms | - |
| D4 | A fault in sound is silence, never a stop | - |
| D5 | Sound ships as finished files; the build renders none | 0055 |
| D6 | Decoded sound is kept in memory, a level at a time | - |

## Docs, ADRs and `TODO.md`

| File | Change | Phase |
|---|---|---|
| `docs/adr/0054-a-sound-scene-is-described-then-played.md`, and its row in `docs/adr/README.md` | new, D1 | 1 |
| `docs/adr/0055-sound-ships-as-finished-files.md`, and its row | new, D5, before the first file is committed | 5 |
| `CLAUDE.md`, "Working here", the performance budget | the scene's build: at most 0.2 ms and 64 KB (p99) | 1 |
| `CLAUDE.md`, "Threading" | "The `sound` thread owns every voice and the line; it reads one published `SoundScene` and never the world" | 3 |
| `td/sound/CLAUDE.md` | new, three lines: gaps and fades are counted in samples, never in ticks; only a crowd cue may read a mark that is gone within a second; a cue is a value in `Cue`, a row in `CueRules` and one read in `listen`. What Checkstyle and the import map hold is not repeated | 1 |
| `docs/DESIGN.md` §2 | the packages' rows, the layers | 1, 2, 3 |
| `docs/ARCHITECTURE.md` §3 and a new section | the third thread, the scene's way | 3, 7 |
| `.gitattributes` | `*.wav binary`, `*.ogg binary` | 5 |
| `docs/TOOLING.md` | the harness's rows, the preview, the dev row, the two properties | 1, 2, 4 |
| `docs/GAMEPLAY.md`, the window's welcome text | the mute key; the controls; what is heard | 3, 6 |
| `docs/UI.md` | the switches; that sound is never the only signal (Q13) | 6 |
| `README.md` | who made the sound (Q20): written by Claude, judged by the owner, every outside source named, and which sounds a local model made. It comes with the first of those files, since the repository is public | 5, complete in 11 |
| `src/main/resources/sound/NOTICES.txt` | new: the sounds the local model made, with their licence term; J-Ogg's sentence; the instruments' MIT notice. It is in the jar | 5, 7, 8 |
| `TODO.md` | what "Not in it" lists; a sound for a downgrade; whatever T1 to T3 leave | 11 |
| `docs/features/FEATURE-sound.md` | answers turned into decisions; moved to `shipped/` with this plan | 11 |

## Final verification

One live `jtd-run` pass at the end, plus the owner's ear. `mvn verify`, the preview and the harness come before it. The
delay to the ear and the buffer are settled in phase 3, not here.

| # | Check | What no test can assert |
|---|---|---|
| 1 | A whole level on laptop speakers, then on headphones, by the owner | whether any of it is good; whether it tires |
| 2 | The twins at normal and at super fast speed | whether the music turns with the board as one moment |
| 3 | Pause, build, sell, resume; then a standstill | whether the two can be mistaken for each other |
| 4 | Headphones pulled out in play | what this machine's driver does, and that the game plays on |
| 5 | Another window in front, then back | the window events of a real desktop |
| 6 | The window closed during loud music | whether the exit clicks. If it does: a shutdown hook with a fade of 20 ms |
| 7 | Half an hour of play beside a full build in another window | gaps under real load, and drift |
| 8 | The controls at the window's opening size and narrowed | Swing layout |

## What the owner decided

The answers in full, with the owner's words, are in the request. This is what they mean here:

| Q | Decided | What it means for the plan | Phase |
|---|---|---|---|
| **Q1** first version | The Storm Ridge first | nothing in the code; when it ships | - |
| **Q2** level music | near in calm moments, 18 dB back in a wave; direction C round a solo cello | `mus.ridge` is one stem, `bed`; the wave moves it, with the owner's fades ("The music") | 8 |
| **Q2** effects | by kind: the local model or code. Rain from code | files either way | 5, 7, 10 |
| **Q3** what lies in the repository | finished files beside their recipes | D5 | 5 |
| **Q4** controls | a mute and two volumes: music, and effects with ambience | two numbers in the settings | 6 |
| **Q5** raised speed | the music keeps its tempo, the crowd is thinned | the tiers' column | 5 |
| **Q6** pause | dulled | one low-pass filter | 7 |
| **Q8** the boss's music | the fight's own phases where it has them, health otherwise | `Fight.stage` and `Fight.force` | 9 |
| **Q11** ambience | may be invented | the rows of wind and far thunder stand | 7 |
| **Q12** licences | no recording that asks for credit; the local model's sounds with a notice | `NOTICES.txt` from the first such file on | 5 |
| **Q15** the next level | The Last Hour | its boss brings the two wishes of Q18 | - |
| **Q16** how full | all the level can play | 46 more rows | 10 |
| **The first pilot** | every tower has a shooting sound and a hitting sound, all alike; adjustments come later | the table in [`sound/scene.md`](sound/scene.md), "Every tower's shot and hit"; three throws of the Burst, a hit for the Sniper, the Stormcaller and the Hexer | 5, 7 |
| The Aerie in the first pilot | heard at every missile that leaves, not at the Release only | `tw.aerie.launch`; the Release's own cue comes with the rest | 5, 10 |
| Round 2, the Obelisk | its field only while an enemy is inside, 16 dB lower | `holdsAnyone()`, as planned; the gain in its row | 7 |
| Round 2, a ready spell | a sound for each spell | eleven cues in place of one | 6 |
| Round 2, the Nuke | complete silence for 0.2 s before the blast | the mixer's silence | 5 |
| **Q18** the three wishes | the calmer pause; the other two with The Last Hour | no layer by the twins' health, and the mixer keeps no last seconds yet | - |
| **Q20** who made it | openly in the `README` | one paragraph | 5, 11 |
| **Q21** a wave's last blast and bolt | drawn and heard | the Burst keeps its marks | 5, 10 |

- **With Q16, Q21 covers five more marks a wave's end wipes:** Doom's bite, Backlash, a shatter, the Obelisk's shadow and its knell. Phase 10
  keeps them too, about 12 lines in the domain, and they are then seen on the board as well.
- **For The Last Hour, not built here:** as time turns back, the ambience is always reversed; the music is reversed at its true pitch, and
  only if that sounds natural; game effects never. The mixer would then keep its last seconds, at least about 60 lines, and
  keep them bus by bus.
- **The Rift's Tether and Breach** get ready sounds when that level gets its own; until then they are ready in silence.
- Q14 and Q19 change nothing here.

**Defaults taken, overrule any:**

| Q | Taken | Overruling it changes |
|---|---|---|
| **Q7** window not in front | silence | one line |
| **Q9** menu | silence | a scene written by the EDT, and a piece of music |
| **Q10** last life | a warning, once | a row less |
| **Q13** never the only signal | yes | nothing here |
| **Q17** at the first start | on, volumes at 70 (*start*), once the controls ship | one default |

## Still open

What only the ear can settle is in the request, "What is still left to the ear". None of it holds up a phase.

**One choice is left to the owner for phase 10:** ❔ whether the lightning's jumps and a branded enemy's burst sound as well. In the first pilot
`tw.burst.arc` and `tw.burst.soul` play as a stone lands, and those moments are silent. **A ⭐** the same two cues also play there, as the sound map
has it. **B** they get sounds of their own. **C** they stay silent.

### Technical gaps

| T | Gap | Options |
|---|---|---|
| **T1** ❔ | A buffer of 40 ms leaves about 20 ms for a late block; a loaded machine once took 51 ms | A ⭐: 40 ms; phase 3 counts gaps beside a full build and decides. B: 80 ms at once, and every act is heard 40 ms later |
| **T2** ❔ | A level's sound takes up to about 130 MB and 17 s to decode | A ⭐: in memory (D6). B: streams, about 15 % of a core and 23 MB of garbage a second for seven stems |
| **T3** ❔ | A click on a cell that cannot be built on ends placing without a sign, and the map wants `ui.refuse` there | A ⭐: silent for now, since by Q13 it would need a sign first. B: `BoardPointer.click` puts the cue into the queue |

### Figures still missing

- The delay to the ear. Known parts: up to 17 ms for the pulse, 10 for the block, up to 40 for the buffer. What Windows
  and the driver add is unknown. Phase 3 measures the whole.
- How far the measuring script can be trusted is in `docs/features/sound/tool-validation.md`, written after this plan: it
  agrees with ffmpeg within 0.02 dB and caught 262 of 283 planted faults with 2 false alarms on 80 clean files, and 277
  after its fix pass, two limits then being tuned on that set. A check of this plan that leans on `sounds.py` can show a
  fault of the kinds it catches, misses some, and never shows that a sound is good.
- The scene's build time and bytes, a device lost in play, and everything on Linux and macOS.
