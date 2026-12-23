# Sound plan: the preparation and the phases

Part of [`../sound.md`](../sound.md). Three preparations without game code, then twelve phases. Each stands alone: `mvn verify` green and the game playable after it. The commits are one a package.
Who builds which phase, in which wave, and when it counts as done: [`orchestration.md`](orchestration.md).

- Paths under `src/main/java/td/` are written from `td/` on. The lines each edited file takes are in `../sound.md`, "Every existing file that changes".
- **"Proved by"** is by someone who cannot hear, without running the live game. What only the ear can judge is the owner's acceptance between phases (`../sound.md`).
- **Every cue's row and enum value of the first set exist from phases 1 and 2**, since its files are committed in A. A cue is silent until its phase lists it.
- `../sound.md`, "Counts and sizes", holds the totals; the figures here are the same estimates by phase.

## Before the first phase

Preflight P0 of [`orchestration.md`](orchestration.md): the tree is checked, and the harness's base is stored on unchanged code.

## What may be built side by side

| Track | Phases | Owns |
|---|---|---|
| Preparation | A, B, C | `docs/`, `src/main/resources/sound/`, `.claude/skills/jtd-sound/SKILL.md`; no Java |
| Machine | 2, then 3, 4, 9 | `td/sound/mix`, `td/sound/play` |
| Reading | 6, then 7 | `td/sound/listen`, `td/tower` |
| Controls | 8's `HudSlider` and `SliderTrack` alone | `td/ui/control` |

- **All need phase 1**, but for the preparation and the slider.
- **Within the machine track**, once 2 stands: 3 is `play`; 4 and 9 make different files of `mix` and need nothing of each other. **Both edit `SoundDesk`**, each adding only its own steps at their numbered places (`mix.md`, "One block"): 4 steps 3 and 6, 9 step 5. 3 does not: the desk takes requests from phase 2 on.
- **Files that two tracks touch:** `td/TowerDefense.java` (3, 5, 8), `checkstyle-imports.xml` (1 to 3), `docs/TOOLING.md`, `docs/DESIGN.md`. `listen`'s
  `SoundSceneBuilder` is touched by 6, 7 and 10 in turn.
- **In the preview no two phases edit one file:** a scene script is a class of its own in `scripts/`, so a phase adds files. `SoundPreview` is edited by 3 alone, `PlayScripts` by 7 and then 11, `SceneScripts` by none after 2.
- **What a track may lean on:** the eleven types of `td/sound/scene`, which phase 1 makes whole. A change to one of them after that is a change to both tracks.

## A: the kept audio

- **Makes:** `docs/features/sound/tools/ship.py`; `src/main/resources/sound/*.wav`, `*.ogg` (152 files, 15.2 MiB, measured) and `NOTICES.txt`; `NOTICE` at the root;
  `docs/adr/0054-sound-ships-as-finished-files.md`.
- **Edits:** `.gitattributes`, `README.md`, `docs/adr/README.md` (the row).
- **Needs:** this worktree, the only one that has `audition/`; `ffmpeg` with `libvorbis` on the path (9.1 is what the trial and the measured sizes used).

**`ship.py`** is the only way from a kept take into the game. For each id it picks the take, then writes it:

| Step | Rule |
|---|---|
| Pick | from `verdicts/*.json`, the rating `keep` of the highest round; its way and round find the files in `audition/set1/*/manifest.json` |
| Exceptions | a table in the script, each row with its source: below |
| Write | kind `one-shot`: the WAV, 16-bit mono, byte for byte. A loop, a stem, `amb.thunder.far`: `ffmpeg -c:a libvorbis -q:a 5` |
| Name | `<name>.<take>.<extension>`, takes numbered from 1 (`mix.md`, "The files") |
| Never | replaces a committed Ogg whose source has not changed: an encode differs in bytes each time. It keeps the source's checksum in `NOTICES.txt`'s table for that |
| Refuses | an id without a pick, a source that is not 44.1 kHz and 16 bit, a one-shot that is not mono, a licence it has no notice for |
| Checks | reads every written file back; an Ogg's stated length equals the WAV's |

| Exception | Ships | Source |
|---|---|---|
| `amb.rain` | code, round 1 | no rating; the owner's answer to Q2, "Rain is from code"; blind, no difference |
| `ui.spell.ready.stormcloud` | code, round 3 | kept in a question after the round, in the export's notes |
| `ui.spell.ready` (round 2) | nothing | replaced by the eleven |
| `mus.ridge.bed` | set C, round 2 | the owner's choice; B was kept too |
| `mus.twins.*` | round 1, `fury` round 2 | kept as a fight; the sketches do not ship |
| `tw.mortar.blast` | code, the heavier take, round 1 | its file names carry `.heavier`, which is dropped |

The owner's gains (`tw.sniper.shot` -4 dB and two more) are rows of `CueRules`, not baked into the files.

**The licences, read again before the commit.** The package's report quotes, word for word: clause 4.a of the Stability AI Community License (notice, and "Powered by
Stability AI"), and what Gemma's terms say about outputs, since the model's text part is Gemma. Both change nothing or add a line to the notices; if either forbids shipping an
output, the model-made files are left out and the owner is asked. The two texts are not in the repository, so this plan could not read them.

| Text | Where | Says |
|---|---|---|
| `NOTICES.txt`, in the jar | beside the audio | the 13 sounds the local model made, wholly or in part (`amb.thunder.far`, `boss.end`, `boss.thunder.clap`, `boss.thunder.rumble`, `en.death.big`, `en.raincloud.burst`, `en.raindrop.death`, `sig.victory`, `sp.thunderstrike`, `tw.aerie.hit`, `tw.aerie.launch`, `tw.scorcher.flame`, `ui.upgrade`), with the ledger's term; the MIT notice of the sampled instruments for `mus.ridge` and `mus.twins`; from phase 2 J-Ogg's sentence, which is part of `ship.py`'s own text for this file, so that a later run keeps it; everything else is Apache-2.0, as the code |
| `NOTICE`, at the root | beside `LICENSE` | that part of the audio is not plain Apache-2.0, and where the list is |
| `README.md`, "Licence" and "How it is built" | | the same in one sentence; who made the sound (Q20) |

- **Proved by:** a second run changes no file. `sounds.py stats` over the folder: every file reads, 44.1 kHz, true peak at most -1 dB for the WAVs. 56 ids and 8 stems are there, 152 files.
- **From then on** the committed file is the original for every model-made sound and every Ogg. Other worktrees have the sounds from git.

## B: the skill

- **Makes:** `.claude/skills/jtd-sound/SKILL.md`. It stays short and points into `docs/features/sound/`, whose recipes, tools, catalogue and ledger stay where they are.
- **Holds:** the round (brief, make, measure, blind judge, the owner's ear, `ship.py`); that no agent can hear and what a measurement may say; the owner's references for new music
  ("Braid, Ori (and the blind forest + and the will of the whisps), and then psychill and downtempo electronic music"; "i love violoncello."); the owner's verdicts as examples; how to
  set up a fresh venv from `tools/requirements.txt`, which is all the measuring needs; where the soundfont and the model come from, which only making new sounds needs and which stay
  outside git; from phase 2 how to run the preview.
- **Edits, needs:** nothing.
- **Proved by:** an agent that has not seen this job measures one committed sound by following it, in a worktree without `audition/`.

## C: the two placements

- **Makes:** `docs/plans/sound/controls-a.png`, `controls-b.png`: a mute and two sliders at real size, at the window's opening width and narrowed.
  **A ⭐** a "Sound" button beside the two view switches, which opens a small panel with the mute and the sliders. **B** all three in the header itself, whose buttons already fill the width.
- **Edits:** nothing. A throwaway drawing over a real screenshot is enough.
- **Proved by:** the owner's pick: **A** (2026-12-23). `../sound.md`, "The header's seam", is written for it.

## Phase 1: the scene

- **After it:** the game describes what can be heard each pulse, for six signals: `sig.wave.start`, `sig.wave.clear`, `sig.bonus`, `sig.life.last`, `sig.victory`, `sig.defeat`. Nothing plays.
- **Makes** (18 types, 885 lines): all of `td/sound/scene` (11); in `td/sound/listen` `SoundSceneBuilder`, `PulseSight`, `RoundSight`, `SoundingList`, `RoundSoundings`, `SituationReader`
  (without `fight`); `td/RenderPulse.java`; `td/sound/CLAUDE.md`; `src/test/java/td/RenderPulseTest.java` (140 lines).
- **Edits:** `td/LoopDriver.java`, `td/GameLoop.java`, `td/result/LevelResult.java`, `td/LevelResults.java`, `td/PerformanceHarness.java`, `td/TowerDefense.java` (the pulse in the driver's
  constructor call; `showMenu` calls `driver.reset()`), `src/test/java/td/LoopDriverTest.java` (three places), `checkstyle-imports.xml`, `checkstyle.xml` (the two filters, below), `CLAUDE.md`,
  `docs/DESIGN.md` §2, `docs/TOOLING.md`.
- **Needs:** nothing.
- **Proved by:** `RenderPulseTest`: a play with the pulse ends as one without, and each of the six signals is listed as its moment comes. The harness is not run here; its rows cover the scene from now on and are read
  after phase 6 (`../sound.md`, "Performance").

**The import map**, whole; each block comes with its package:

```xml
<!-- At the top: sound is heard at the edge, and nothing below the edge knows it. -->
<disallow pkg="javax.sound"/>
<disallow pkg="de.jarnbjo"/>
<disallow pkg="td.sound"/>

<!-- What the game sounds like: described from the world, then played. The game never knows it is heard. -->
<subpackage name="sound">
    <subpackage name="scene">
        <allow pkg="td.sound.scene"/>
        <allow pkg="td.board"/>
        <allow pkg="td.util"/>
        <disallow pkg="td"/>
    </subpackage>
    <subpackage name="listen">
        <allow pkg="td.sound.listen"/>
        <allow pkg="td.sound.scene"/>
        <disallow pkg="td.sound"/>
        <disallow pkg="td.dev"/>
        <disallow pkg="td.save"/>
    </subpackage>
    <subpackage name="mix">
        <allow pkg="td.sound.mix"/>
        <allow pkg="td.sound.scene"/>
        <allow pkg="td.board"/>
        <allow pkg="td.util"/>
        <disallow pkg="td"/>
    </subpackage>
    <subpackage name="play">
        <allow pkg="javax.sound"/>
        <allow pkg="de.jarnbjo"/>
        <allow pkg="td.sound.play"/>
        <allow pkg="td.sound.mix"/>
        <allow pkg="td.sound.scene"/>
        <allow pkg="td.util"/>
        <disallow pkg="td"/>
    </subpackage>
</subpackage>

<!-- Among the files of td. LoopDriver leaves the row it shares today and keeps its td.level. -->
<file name="LoopDriver">
    <allow pkg="td.level"/>
    <allow pkg="td.sound.scene"/>
</file>
<file name="RenderPulse">
    <allow pkg="td.sound.listen"/>
    <allow pkg="td.sound.scene"/>
</file>
<file name="GameSound">
    <allow pkg="td.sound"/>
</file>
```

`TowerDefense` and `PerformanceHarness` get no line: they name no type of `td.sound`. `RenderPulse` runs on the game loop and gets the two packages it
needs, so it can never reach the thread or the mixer. `td.ui.hud` gets none either: its rows and switches take plain values.

**`checkstyle.xml`:** the filter `uiOnly` becomes `td/(ui|sound)` and its message says "drawing and sound"; the filter `frameBuildLambda` also lets every file of `td/sound/listen` be checked.

## Phase 2: the mixer and the preview

- **After it:** a scene script, or a real play of the game, becomes a WAV and a list of cues, twice the same. Rain, one-shots and loops; everything that starts is heard.
- **Makes** (24 types, 2,095 lines): in `td/sound/mix` `SoundDesk`, `LoopPlayer`, `VoiceHold`, `TakePicker`, `SoundRequest`, `SoundLog` (the reasons "played" and "not loaded"; the flag and the count of `../sound.md`, "Threading"), `SampleSource`, `CueRule`, `CueRules` (56 rows), `CueTier`, `SoundBus`, `SceneFollower`, `SoundMixer`, `Voice`, `GainRamp`, `SoftClip`, `Sample`,
  `SoundBank`, `SoundLevels`, `SoundOutput`; in `td/sound/play` `SoundFiles`, `WavFile`, `VorbisFile`, `SampleLoader`; the tool `SoundPreview`, `SceneScripts` (the finder), `PlayScripts`, `WavOutput` in
  `.claude/skills/jtd-sound/td/` and three scene scripts in its folder `scripts/` (580 lines; the mode `line` comes in phase 3); tests `SceneFollowerTest`, `SoundMixerTest`, `SoundFilesTest` (340).
- **A real play takes the round, how many rounds, the speed, and the towers' tier and picks as arguments**, so that phase 6's play is a call of it (`../sound.md`, "Tools").
- **Edits:** `td/util/ThreadConfined.java`, `td/HarnessLoadout.java` (`funded` becomes package-private), `pom.xml` (the decoder), `checkstyle-imports.xml`, `td/sound/CLAUDE.md` (the line on what a cue is gains "a row in `CueRules`"), `docs/DESIGN.md` §2 and §11 (the loader's exception), `docs/TOOLING.md`,
  `docs/features/sound/tools/ship.py` (J-Ogg's sentence in its text) and with it `src/main/resources/sound/NOTICES.txt`, and the skill.
- **Needs:** 1, A.
- **Proved by:** the tests. A script of six waves, a cue every second and the rain, rendered twice in two launches of the JVM, gives the same bytes; `sounds.py` finds each cue at the frame the list names. Every Vorbis file
  decoded has the frames its last page states. The preview prints each block's time and bytes, the loader its decoded sizes: figures to report, no gates (`../sound.md`, "Performance").
  - **A real play of two waves**, at normal speed, lists `sig.wave.start` and `sig.wave.clear` for each, twice the same. The other four signals are proved by `RenderPulseTest` and by a scene script that lists
    a bonus, the last life, a victory and, in another game, a defeat.
  - **Phase 6's real play runs**, whatever it lists: a late round at normal, fast and super fast, with the towers phase 6 names.
  - **A script with a `Play` and a `Reload` request:** the cue is listed, and a file changed before the `Reload` is the one that sounds after it.

## Phase 3: the line, and the first sound

- **After it:** the game plays the six signals of phase 1, and `ui.refuse` as a payment is refused. Off at the first start until `V` turns it on; the choice is kept.
- **Makes** (5 types, 595 lines): in `td/sound/play` `SoundThread`, `RetryingOutput`, `LineOutput`, `NullOutput`; `td/GameSound.java`; tests `SoundThreadTest`,
  `RetryingOutputTest` (210); `docs/adr/0055-a-sound-scene-is-described-then-played.md`.
- **Edits:** `td/TowerDefense.java` (makes `GameSound`, starts it in `installLevel`, the key, the refused payment, the welcome text), `td/PlayerSettings.java` (`sound`), `td/util/Threads.java`,
  `td/key/Key.java`, `td/ui/control/GameKey.java`, `td/KeyCommand.java`, `td/KeyInterpreter.java`, `td/KeyCommandRunner.java`, `checkstyle-imports.xml`, the preview's `SoundPreview` (`line`),
  `.claude/skills/jtd-run/Driver.java`, `CLAUDE.md`, `docs/ARCHITECTURE.md`, `docs/DESIGN.md` §2, `docs/GAMEPLAY.md`, `docs/TOOLING.md`, `docs/adr/README.md`, the status line of `docs/adr/0009-*.md`.
- **Needs:** 2.
- **Proved by:** the tests. The preview with `line` for five minutes beside a full build: **no late block beyond the reserve**; the buffer's delay and the longest pause of the garbage
  collector are printed and reported. The preview on a Java without its native sound library, made with `jlink` as in the trial: one WARN, and the list of cues is the same as with a line.
- **The owner's acceptance after it:** does the click that sends a wave sound late.

## Phase 4: who is heard

- **After it:** gaps, caps, waiting, ducking, the pause, the standstill, the Nuke's silence, the far thunder's times.
- **Makes** (4 types, 605 lines): `td/sound/mix/CueAdmission.java`, `ScatterClock.java`, `BusLevels.java`, `LowPass.java`; `CueAdmissionTest` (190); six scene scripts, a file each, in the preview's `scripts/`.
- **Edits:** `SoundDesk` (steps 3 and 6), `SoundMixer` (the filter in step 7; a one-shot that is held, where a cap needs one), `SoundLog` (the reasons of `CueAdmission`), `LoopPlayer` (how loud the loops of the effects bus are for now, told by `BusLevels`), `SceneFollower` (one query: whether the scattered cue is listed); `td/util/SeedScrambler.java`, the one scramble that `RandomSource`, the takes and the thunder's times share.
- **Needs:** 2. Scene scripts give it every case, so it needs no reader.
- **Proved by:** the test, and five scripts:

  | Script | The list and the WAV show |
  |---|---|
  | a crowd of 40 starts a second, at normal, fast and super fast | no crowd cue nearer to its last than its gap; none of `CROWD_MANY` at super fast; after every leak a `sig.life.lost` within its gap at each speed |
  | a Nuke amid rain, an own act and a leak | the 8,820 frames before the blast are zeros after the 5 ms; the own act and the leak begin as it ends. With music in it the script is run again once phase 9 is in |
  | a pause with a boss cue ringing into it, and an own act in it | `sounds.py`, bands: all dulled but the act |
  | an announcement over rain and a crowd | rain 8 dB down, the crowd unchanged |
  | a standstill, then 200 s of weather | in the standstill the loops on the effects bus are out within 0.15 s and nothing is filtered. In the weather the list names each far thunder with its time: at most one in each of the five slots of 40 s, and the same times in a second render |

## Phase 5: the dev row

- **After it:** any cue is played, takes are reloaded, and what was held back is seen, without a build.
- **Makes** (2 types, 190 lines): `td/ui/hud/DevSoundSection.java`, `td/ui/hud/HeardSound.java`. **Edits:** `td/ui/hud/PanelDev.java`, `td/ui/hud/DevHelpText.java`, `td/TowerDefense.java`, `td/GameSound.java` (hands the log's list and count on as plain
  values, and whether the row shows), `docs/TOOLING.md`. No file of `mix` or `play`: `SoundLog` has all three since phase 2.
- **Needs:** 3, 4.
- **Proved by:** it compiles against plain values and callbacks; its Swing wiring is checked in the one live pass at the end. That "Reload" reads a changed file is shown in the preview, through the same
  `SoundRequest`.

## Phase 6: towers, enemies, ambience

- **After it:** every tower's shot and hit, deaths, leaks, a Gale's gust, thunderstrikes, Lightfall; rain, wind and far thunder.
- **Makes** (13 types, 770 lines): in `td/sound/listen` `PlaceSoundings`, `TowerSoundings`, `SniperSoundings`, `BurstSoundings`, `MortarSoundings`, `ScorcherSoundings`, `AerieSoundings`, `ObeliskSoundings`, `BeaconSoundings`,
  `EnemySoundings`, `EnemyVoices`, `GroundAmbience`; `td/tower/aerie/MissileHit.java`.
- **Edits:** `SoundSceneBuilder`, `td/enemy/WalkReach.java` (`hasEntered()`, a default query beside `entryOrdinal()`), `TODO.md` (the corpse the frame build draws of a body that never entered), `td/tower/MomentMemory.java` (its Javadoc: a mark is kept for the presentation, not for the picture alone), `SoundingList` (the readers' shared helper: the crowd's window and the pulse's tick, with its test); `td/tower/burst/BurstBlasts.java`, `td/tower/burst/BurstLightning.java` (their Javadoc says today that `endFight()` replaces the
  fight state whole: what landed is no fight state, ADR 0021 and 0027), `td/tower/aerie/AerieImpact.java`, `td/tower/aerie/AerieTower.java`, `td/tower/obelisk/ObeliskTower.java`, `td/tower/CLAUDE.md`;
  `RenderPulseTest` (80 more).
- **Needs:** 1. Its real play, below, is run once phase 2 stands; the lists are read before the gaps and caps of phase 4.
- **Proved by:** the test. **The first of the two sanity runs of `PerformanceHarness`**, against the absolute limits of `CLAUDE.md`: a broken limit gets a fix, any other change since the base is
  reported as a figure (`../sound.md`, "Performance"). Its `Game:` line is as in the base, since nothing here changes the game. The preview's real play of a late round at normal, fast and super
  fast, with the towers at the top tier and no picks, so that the two of a kind take both sides of each fork and own Release, Snap Shot and Long Shot: before the gaps and caps each stone gives one throw and one splash, a Stormcaller's and a Hexer's their own throw and hit; each missile that leaves gives a launch, a whole
  Release one; no Snap or Long Shot gives `tw.sniper.shot`; the Obelisk's field is listed only while an enemy is inside; nothing of an enemy that has not entered. A `PreviewBoard` film of a wave's last
  blast and bolt, for the picture that changes.
- **The owner's acceptance after it:** a full wave.

## Phase 7: the player's acts

- **After it:** building, buying, a tier, selling, refusals, and which spell is ready.
- **Makes** (2 types, 165 lines): `td/sound/listen/TowerActSoundings.java`, `SpellCues.java`. **Edits:** `SoundSceneBuilder`, `RoundSoundings` (a refused cast); in the preview `PlayedActs`, run as `scene=PlayerActs` (the acts of the play below), and `PlayScripts` (what the two plays share).
- **Needs:** 6; its play needs 2.
- **Proved by:** the preview's real play with a tower built, upgraded and sold in a pause: three cues. A wave started again: none for the towers put back. Each of the eleven spells, made ready, gives its own cue.
  A tower that thaws gives none; if a real play of this level cannot reach that, a scene script shows the follower's half of it: the ready entry stands on under its old number, and no cue comes.

## Phase 8: the controls

- **After it:** a mute and two sliders, silence while the window is not in front. **Sound is on at the first start.**
- **The owner picked placement A:** what `ViewSwitches` hands the header and what holds the opened panel is `../sound.md`, "The header's seam".
- **Makes** (6 types, 720 lines): `td/ui/control/HudSlider.java`, `td/ui/control/SliderTrack.java`, `td/ui/control/KeyBinder.java` (with it `td/ui/hud/ChoiceButton.java` and `DevShortcuts.java` lose their copies), `td/ui/hud/SoundSwitches.java`, `td/ui/hud/SoundPanel.java`, `td/SoundChoice.java`; `SliderTrackTest` (50), `SoundChoiceTest` (75).
- **Edits:** `td/ui/hud/ViewSwitches.java`, `td/ui/hud/PanelHeader.java`, `td/ui/hud/PanelGameConsole.java` (a comment), `td/ui/hud/GameScreen.java`, `td/ui/control/HudControls.java`, `td/ui/control/GameKey.java`, `td/TowerDefense.java`, `td/GameSound.java`, `td/PlayerSettings.java`,
  `checkstyle.xml` (the rule on controls: `JSlider` joins the pattern, and the message reads "Every control is a HudButton, a HudToggleButton, a HudTextField or a HudSlider."), `docs/GAMEPLAY.md`, `docs/UI.md`, `docs/ARCHITECTURE.md`, ADR 0055 and `td/sound/CLAUDE.md` (what reaches the sound thread beside the scene).
- **Needs:** 3; C.
- **Proved by:** the test, and the panel rendered off screen to a picture at real size, dim and focused too. The live wiring waits for the end.

## Phase 9: the level's music

- **After it:** `mus.ridge`, near in calm moments, 18 dB back in a wave.
- **Makes** (5 types, 500 lines): in `td/sound/mix` `MusicSet`, `MusicSets`, `MusicState`, `MusicDirector`, `MusicPlayer`; `MusicDirectorTest` (90), `MusicPlayerTest` (100); three scene scripts.
- **Edits:** `SoundDesk` (step 5), `SoundFiles` and its test (stems; no file without an owner). `SampleLoader` stays as it is: the desk asks for the level's set before its boss's, and what is asked for first is loaded first.
- **Needs:** 2. Whether it is under the ducking and the pause as `mix.md` says is checked once 4 is in, and the Nuke's script of phase 4 is then run again with music in it: its zeros hold on every bus.
- **Proved by:** the test. A script of two waves: the list names each change with its frame; each giving way begins within a block of the wave's start and is over 1 s later; each return begins
  132,300 frames after the wave's end and is over 4 s later; between them `mus.ridge` lies 18 dB under its calm level, and its frames follow on without a jump. A stem whose sample comes 5 s late joins in step. A third script, of a `Fight` off and on a bar line: the level's music goes at the line and not before, and stays where the fight is gone before its line.

## Phase 10: the twins

- **After it:** the boss's sounds and the fight's music.
- **Makes** (1 type, 215 lines): `td/sound/listen/TwinsFightReader.java`; `TwinsFightReaderTest` (295; **it holds the test that nothing is heard of an unborn body**, which phase 6 could not make fail: a standing cue of the fight is what such a body could list), and 85 lines more in `MusicDirectorTest` and `MusicPlayerTest`; four scene scripts on the preview's `PlayedTwins`, which shares its pulse loop (`PulsedGame`) and its timed acts (`TimedActs`) with the older plays.
- **Edits:** `SoundSceneBuilder`, `SituationReader` (`fight`), `EnemySoundings` (`isShown`, the one place that says whether a mob is shown), `MusicSets`, `MusicDirector`, and `MusicSet` and `MusicPlayer`, which after phase 9 play one
  looped set on a clock that starts as its place is first seen. The fight asks four things more of them: a set's clock that starts as the intro ends, or at
  the fall that cuts it; a stem that plays once from its own start, on a hold, so that a fall can cut it (`intro`, `end`: the held one-shot of `SoundMixer`,
  phase 4's or made here); a stem's level that follows which twin stands, not the state alone; `end` ringing out under `SILENT`, as long as its level is the scene's. Each is an addition to the
  set's and the player's parts, not a second player.
- **Needs:** 6, 9.
- **Proved by:** the tests: the reader's say that the game makes these scenes, the director's which state each gives. Three scene scripts: both fall in time; the count runs out; the count is held. For each the
  list is read against `mix.md`, and the ten pulses are counted. One at super fast: no pulse after the rebirth.
- **The owner's acceptance after it:** the fight; whether the victory and the boss's end, which start together, clash.

## Phase 11: the rest of the level

- **After it:** the 46 further sounds of `scene.md`, and the five marks that outlast a wave's end (Q21).
- **Makes:** about 390 lines: 46 values, 46 rows, the reads. No type is planned; a reader of its own for zones and auras may be made if the code asks for one. Scene scripts where a real play does not reach a sound.
- **Edits:** `Cue`, `CueRules`, the readers; the preview's `PlayScripts` (plays with the upgrades in question); `td/tower/obelisk/RuneStriker.java`, `td/tower/obelisk/ObeliskTower.java`, `td/tower/obelisk/ShadowCaster.java`,
  `td/tower/aerie/AerieTower.java`, `td/tower/aerie/AerieIce.java`, `td/tower/burst/BurstHexes.java`, `td/tower/ShatterBurst.java`, `td/tower/scorcher/ScorcherIce.java`.
- **Needs:** 5, 7, 8, 10, and **the owner's keep for each sound**: a value enters `Cue` only with its files, through `ship.py`. It may be several commits, one a round of sounds. The three doubts of `scene.md` are
  settled in the code first.
- **Proved by:** as phase 6, with towers that bought the upgrades in question, or by a scene script where a real play cannot reach the sound. Every one of the 46 is in some preview's list at least once. A film of a
  wave's last moment for each of the five marks. The harness is read in phase 12.

## Phase 12: wrap-up

- **Edits:** `docs/` as `../sound.md` lists, `TODO.md` (with "Sound's performance and its own metrics", whose **Where** and **Approach** are in `../sound.md`, "Performance"), the skill's last words; the request and this plan move to `shipped/`.
- **Needs:** 11.
- **Proved by:** `PerformanceHarness --full` once, the second sanity run, read as the first; the one `jtd-run` pass and the owner's checks of `../sound.md`, "Final verification".

## What a review of a phase asks

By someone who built none of it. For every phase: does anything below the edge know of sound; is a role's cue in a table; is each hand-off one of the table "Threading"; is every deviation one that `../sound.md` names.

| After | Also |
|---|---|
| 1 | is a pulse one method with no duty left to its caller; can two tracks build on `td/sound/scene` as it is |
| 2 | does anything in `mix` know a thread, a file or a device; is the desk the one place where the preview and the game decide alike |
| 3 | start, stop, failure; do the preview and the game share every line they can; is `GameSound` still one job in about 160 lines |
| 4 | can an always-heard cue ever be lost |
| 5 | does the row hold anything but plain values and callbacks; can it reach a voice |
| 6 | the changes in the domain; is anything hidden told |
| 7 | is each act read from state; would a wave started again or a loaded save sound any of them |
| 8 | the slider against the other three controls; is the header's seam the one written down after the pick |
| 9 | is the music's state decided without audio in it; can a stem ever leave the bar clock |
| 10 | what a second boss would have to change, against `../sound.md` |
| 11 | is each new cue a value, a row and a read, with no new branch; does a new kept mark change any rule |
