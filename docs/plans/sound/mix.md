# Sound plan: cues, music, mixer, files

Part of [`../sound.md`](../sound.md). *start* marks a first value to tune by ear. Sources: **density** is
`research_notes/Game sound design for jTD/tower_defense_density.md`, **craft** is `craft_principles.md` beside it, **trial** is
`study/java_spike.md`, **set** is `first-set.md`, all under `docs/features/sound/`.

## The tiers

| Tier (`CueTier`) | Voices a cue | Least gap, real time | A start inside the gap | At its cap | At super fast |
|---|---|---|---|---|---|
| `ALWAYS` | 1; `sig.life.lost` 2 | 250 ms *start* | **waits**: two at most, a further one joins the last | its oldest gives way | the same |
| `OWN_ACT` | 2 *start* | 40 ms *start*, each cue its own | the one just begun answers both | its oldest gives way | the same |
| `ANNOUNCE` | 1 (craft: rare, 1; now and then, 1 to 2) | 250 ms *start* | dropped | dropped | the same |
| `CROWD_FEW`, "every few seconds" | 2 (craft: 1 to 3) | 120 ms *start* | dropped | below | gap 400 ms *start* |
| `CROWD_MANY`, "many a second" | 3 (craft: 2 to 4; density: 3 to 7 in shipped games) | 70 ms (density: 50 to 100 ms, an inference there) | dropped | below | not played (Q5) |
| `LOOP` | 1 (density: one loop a kind) | - | - | - | the same |

**The one exception, `boss.bond.count`:** of the tier `ALWAYS`, with a gap of 150 ms *start*; a newer second replaces the
one that waits, and what waits is dropped once the cue has left the scene. Its number picks the take, in order. With fewer than ten
takes the last one repeats for the seconds left; with none the count is silent.

- **Super fast** is any speed above 8 times normal *start*, since the dev panel can set any. Fast is 3.33. The speed is
  the scene's.
- **At a crowd cue's cap** the oldest voice makes room once it has played 0.25 s or half its length, whichever is less; until
  then the new one is dropped (density: Mindustry).
- **All crowd cues together:** 12 voices *start*. **All voices:** 48, a fixed array; the trial had 72 for 3 to 4 % of a core.
  Always-heard cues and own acts take the oldest crowd voice's place when all are taken. A voice taken away fades in 5 ms *start*.
- **Loops:** one voice a kind at the cue's own gain, however many sources; its place is the mean of theirs.
- **What waits** is dropped when another game begins.
- **Pitch and gain of a crowd voice** vary by ±1 semitone and ±1 dB (craft: ±1 to 2, ±1 to 3), from the hash.
- **Which take:** a hash of cue, source and number picks among all but the last one played. A cue with one take repeats it.
- **Weather thunder** (`SCATTERED`): real time is cut into slots of 40 s *start*. A hash of the game's number and the slot says when in it a
  thunder falls, and in one of three slots that none does.
- **Order:** when `sig.victory` and `boss.end` start together, the first waits for the second's end, 4 s at most (set, the twins' table).

**The Nuke's silence.** The owner wants "0.2s of complete silence before it blasts, the moment of peace before armageddon". The file holds that silence
at its head, and the mixer makes room for it:

| | Value |
|---|---|
| When `tw.mortar.nuke` starts | every other voice, on every bus, goes to nothing in 5 ms *start*, the interface and always-heard cues included |
| How long | 0.2 s, 8,820 frames, of real time. The cue's row holds the figure (`hush`), 0 for every other cue. It must be the length of the silence in the file |
| Then | everything is back at once, as the blast begins |
| A start that falls into it | an always-heard cue and an own act begin as it ends, so none is lost. Any other start is dropped *start* |
| How often | once for each Nuke that is heard. A second one is dropped while the first still sounds, so silences cannot follow each other closely, at super fast either |

- **The price of the simple way:** the mark is made as the shell lands, so the blast is heard 0.2 s after the flash is seen. The other way reads the
  Nuke while it still flies (its look, place, target and speed are all public) and starts the silence 0.2 s before it lands. That is about 10 lines in `listen` and
  nothing in the domain, but at super fast the shell may land sooner than 0.2 s after it was fired. The simple way is built; the ear decides.
- It is about 20 lines in `mix`, and comes with the Nuke in phase 5. Own acts, loops and music obey it when they come.

**Gains the owner set in the catalogue:** `tw.obelisk.field` -16 dB, `tw.scorcher.flame` -2 dB with its start and end. They are the first values of
those rows.

## The buses

```mermaid
flowchart LR
    music[Music] --> duck[ducked]
    ambience[Ambience] --> duck
    effects[Effects] --> pause[Low-pass, pause]
    duck --> pause
    always[Always heard] --> master[Master, -6 dB, limiter]
    interface[Interface: own acts] --> master
    pause --> master
    master --> out[SoundOutput]
```

| What | Value | Source |
|---|---|---|
| Player's volume 0 to 100 | gain is its square: 50 is -12 dB | *start* |
| Which volume moves which | the music's: music. The effects': ambience, effects, always-heard and interface | Q4 |
| Pan | equal power, at most ±0.5 of full; places right and left of the middle | craft: ±0.3 to 0.6 |
| Ducking under an always-heard cue | music, ambience and effects -8 dB, down in 20 ms, back in 500 ms | craft: -6 to -12 dB, 10 to 50, 300 to 800 ms. One duck at a time, never summed |
| Pause | low-pass at 500 Hz and -6 dB, moved over 0.4 s | density: Mindustry; the -6 dB is *start* |
| Standstill | a fight's music to its `HELD` stage, other music -24 dB; the fight's loops out; in 0.15 s | *start* |
| Loops fading | in 0.3 s, out 0.15 s; the rain 3 s, but 0.15 s in a standstill | *start* |
| Mute, or the window not in front (Q7) | the master to zero in 0.1 s; everything runs on underneath | *start* |
| Master | -6 dB, then a limiter with its ceiling at -1 dB | the trial's busy wave peaked at -0.2 dBFS with six sounds missing; at -6 dB it measured -22.2 LUFS, inside craft's -24 to -18 |

**Which wins**, first that holds: an ending, a standstill, a pause, the speed. An ending lifts the pause's filter.

A file is mastered to its class (set, section 4). The table's gain for a cue starts at 0 dB, and the owner's sliders in the catalogue
become its values. The mix saved with round 1 has ambience and effects at -30 against music at 0. It is read as a setting of the
try-out, and is not taken over.

## The level's music

`MusicSets` maps a `GroundMotif` to a set. `mus.ridge` is direction C as round 2 made it: one stem, `bed`, a solo cello's lead, 60 BPM, 32 bars, 128 s. A bar is 4 s,
176,400 frames. It is near in calm moments and far back in a wave (Q2). Round 1's `pulse` and `danger` are not used.

| State | Read from | `bed` | The change comes |
|---|---|---|---|
| calm | `BUILDING`, and 3 s have passed since the wave ended; at once where none was heard yet | 0 dB | as the 3 s are over, with no wait for a bar; fade over 4 s |
| back | `RUNNING`, and the 3 s after it | -18 dB | at once, over 1 s |
| over | an ending | off | at once, over 1 s *start* |
| the twins' round | a `Fight` | off | at once, over 1 s *start*; the twins' set starts on the next bar line, up to 4 s later |

The 1 s, 18 dB, 3 s and 4 s are the owner's settings from the try-out, and the wave as the signal is too. They are a starting point, to be heard again in the
game. The set's clock runs on in every state, so the music goes on where it is and never begins anew. The 3 s are counted in samples.

## The twins' music

120 BPM, a bar is 2 s, 88,200 frames. The stems are round 1's, but for `fury`, whose fast figure round 2 halved; the owner: "it is fine now". `Fight(set, stage, force, voices)`, told by `TwinsFightReader`: the first voice is the
Thunder's, the second the Lightning's. `MusicSets` maps each row to stems. The set's row says which stems come with which
force, so another boss needs no code here.

| Stage | Read from | Heard | Change |
|---|---|---|---|
| none | no twin listed | the level's set | |
| `STANDS`, force 0, first 4 bars | a twin listed, none dead, none with a `caller()` | `intro`, once | next bar line of the level's set |
| `STANDS`, force 0 | the same | `base`, and the voice of each twin that has entered | on the bar |
| `HELD` | one dead, the other's `rising()` present, `standstill` | `hold` | at once, 0.15 s |
| `COUNTS` | the same, no standstill | `hold`, and the standing twin's voice at -12 dB *start* | at once, 0.5 s |
| `STANDS`, force 1 | a twin with a `caller()` is listed, one alive | `base`, `fury`, and the voice of each twin that stands | at once, 0.05 s |
| `OVER` | two or more twins listed, all dead | `end`, once, from its start; the rest out | at once, 0.05 s |

- `intro` and `end` play once and have their own start. The others run in step from the end of the intro.
- A second twin that falls in the same tick as the first goes from `STANDS` to `OVER`.
- Killed before the intro is over, the first twin cuts it. The loops' clock then starts there.
- Nothing before the end of the count tells which way it goes, as the set demands: both ways leave from `COUNTS`.

## The device

| | Value | Source |
|---|---|---|
| Format | 44.1 kHz, 16 bit, stereo, little-endian | set, section 4; the trial's line opened with it. The rate is one constant |
| Block | 441 frames, 10 ms | the line drains in steps of about 440 (trial) |
| Buffer | 1,764 frames, 40 ms, filled before `start()` | granted exactly, no gap in 3 s runs with 20 threads burning (trial) |
| Reserve for a late block | about 20 ms | trial |
| Mixing | `float`, rounded once at the end | matched a reference to 1 unit of 32768 (trial) |
| Delay from the state to the line | 10 to 27 ms, plus the buffer's 40 | reckoned: pulse up to 16.7, block 10. What follows the line is unknown |
| Counting gaps | the line's frame position against `System.nanoTime` | `available()` missed 5 of 12 (trial) |

**Time, chance and the device are inputs.** The mixer knows only the count of samples; what comes out goes to a `SoundOutput`. So the
preview runs it as fast as it computes, 735 frames a pulse, and gets the same bytes each time.

**Measuring the delay to the ear**, in the phase that first plays: a phone records the mouse's click and the speaker in one take, and the distance between
the two is read from the recording. It needs the owner's hand once.

## The files

| | Short sounds | Music, ambience, loops |
|---|---|---|
| Format | WAV, 16 bit, mono | Ogg Vorbis, quality 5; stereo, a tower's loop mono |
| Read by | the JDK | J-Ogg, `com.github.stephengold:j-ogg-vorbis:1.0.6`, 74 kB |
| Name | `<id>.<take>.wav`, such as `tw.sniper.shot.1.wav` | `<set>.<stem>.ogg`, `<id>.ogg`; a loop's `<id>.start` and `.end` are WAV |
| Folder | `src/main/resources/sound/` | the same |
| Loaded | at start, all | with its level (D6) |
| From `jtd.sound.folder` | every take found there by its name, in place of the jar's takes of that cue | the same |

- **`CueRules` counts the committed takes of a cue**, so every name in the jar is known: a jar cannot be listed, a folder can.
  A cue that counts none is silent in a jar, without a warning, and plays from the folder. A loop's row also says whether its
  `.start` and `.end` are there.
- **`MusicSets` counts the same way:** a set's row names those of its stems that are committed. A stem that is not is silent, and so is
  a whole set with none, without a warning.
- **The Vorbis cut:** read the position in the last Ogg page, drop what the decoder gives beyond it. The start is exact.
- J-Ogg registers itself with `AudioSystem`. We call it directly, so the WAV reader is not affected.
- `sound-loader` is a daemon thread at low priority. A load that a newer level overtakes drops itself, as
  `LevelLifecycle.levelGeneration` does.
- The files' folder is copied without filtering (`pom.xml`), so Maven does not damage binary files.

The sizes, of the pilot and reckoned for the first version, are in `decisions.md`, D5.

**Notices**, in `sound/NOTICES.txt`: J-Ogg's sentence, word for word, since the jar has no licence file; the MIT notice of the sampled
instruments, for each piece that uses them; and a list of the files the local model made (Stable Audio 3 Small SFX), with their term. The ledger
words it: "Output of a model under the Stability AI Community License, which leaves outputs to their maker (4.c.iii) and forbids using them to
create or improve a foundational generative AI model (4.b)". The model itself never ships. What is computed by our own recipes is
Apache-2.0, as the code. No recording is in use; a CC0 one would get a line too.

## What the player can set

| Key in `settings.properties` | Values | First start |
|---|---|---|
| `sound` | `on`, `off` | `off` until the controls ship, then `on` (Q17). The mute key and later the button write it, so the choice is kept between runs |
| `musicVolume`, `effectsVolume` (ambience with it) | 0 to 100 | 70 *start* |

An unreadable value counts as the first start's. `jtd.sound=off`, a system property for tools, beats the setting and opens no line.
Where the controls stand is phase 0's question.
