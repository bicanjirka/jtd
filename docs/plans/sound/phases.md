# Sound plan: the preparation and the phases

Part of [`../sound.md`](../sound.md). Three preparations without game code, then twelve phases. Each is one commit with `mvn verify` green and the game playable.

- Paths under `src/main/java/td/` are written from `td/` on. The lines each edited file takes are in `../sound.md`, "Every existing file that changes".
- **"Proved by"** is by someone who cannot hear, without running the live game. What only the ear can judge is the owner's acceptance between phases (`../sound.md`).
- **Every cue's row and enum value of the first set exist from phases 1 and 2**, since its files are committed in A. A cue is silent until its phase lists it.
- `../sound.md`, "Counts and sizes", holds the totals; the figures here are the same estimates by phase.

## Before the first phase

1. **Rebase onto `main`.** Of the files this plan edits, `main` has changed `td/tower/obelisk/ObeliskTower.java` and `td/ui/hud/GameScreen.java` since the branch began,
   and the documents `ARCHITECTURE`, `DESIGN`, `GAMEPLAY`, `UI` and `TODO`. `fight.inside` and `onWindowLeft` are still there. The mood's accessor in the frame has
   changed: `../sound.md`, "One pulse".
2. **`mvn verify`**, then `td.PerformanceHarness --store` on unchanged code.

## What may be built side by side

| Track | Phases | Owns |
|---|---|---|
| Preparation | A, B, C | `docs/`, `src/main/resources/sound/`, `.claude/skills/jtd-sound/SKILL.md`; no Java |
| Machine | 2, then 3, 4, 9 | `td/sound/mix`, `td/sound/play` |
| Reading | 6, then 7 | `td/sound/listen`, `td/tower` |
| Controls | 8's `HudSlider` and `SliderTrack` alone | `td/ui/control` |

- **All need phase 1**, but for the preparation and the slider.
- **Within the machine track**, once 2 stands: 3 is `play`, 4 and 9 are different files of `mix`. All three edit `SoundDesk`: 3 the requests, 4 steps 3 and 6, 9 step 5.
- **Files that two tracks touch:** `td/TowerDefense.java` (3, 5, 8), `checkstyle-imports.xml` (1 to 3), `docs/TOOLING.md`, `docs/DESIGN.md`, the preview (2, 6). `listen`'s
  `SoundSceneBuilder` is touched by 6, 7 and 10 in turn.
- **What a track may lean on:** the eleven types of `td/sound/scene`, which phase 1 makes whole. A change to one of them after that is a change to both tracks.

## A: the kept audio

- **Makes:** `docs/features/sound/tools/ship.py`; `src/main/resources/sound/*.wav`, `*.ogg` (152 files, 15.2 MiB, measured) and `NOTICES.txt`; `NOTICE` at the root;
  `docs/adr/0055-sound-ships-as-finished-files.md`.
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
| `NOTICES.txt`, in the jar | beside the audio | the 13 sounds the local model made, wholly or in part (`amb.thunder.far`, `boss.end`, `boss.thunder.clap`, `boss.thunder.rumble`, `en.death.big`, `en.raincloud.burst`, `en.raindrop.death`, `sig.victory`, `sp.thunderstrike`, `tw.aerie.hit`, `tw.aerie.launch`, `tw.scorcher.flame`, `ui.upgrade`), with the ledger's term; the MIT notice of the sampled instruments for `mus.ridge` and `mus.twins`; from phase 2 J-Ogg's sentence; everything else is Apache-2.0, as the code |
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
- **Proved by:** the owner's pick, which phase 8 waits for.

## Phase 1: the scene

- **After it:** the game describes what can be heard each pulse, for six signals: `sig.wave.start`, `sig.wave.clear`, `sig.bonus`, `sig.life.last`, `sig.victory`, `sig.defeat`. Nothing plays.
- **Makes** (18 types, 885 lines): all of `td/sound/scene` (11); in `td/sound/listen` `SoundSceneBuilder`, `PulseSight`, `RoundSight`, `SoundingList`, `RoundSoundings`, `SituationReader`
  (without `fight`); `td/RenderPulse.java`; `td/sound/CLAUDE.md`; `src/test/java/td/RenderPulseTest.java` (140 lines).
- **Edits:** `td/LoopDriver.java`, `td/GameLoop.java`, `td/result/LevelResult.java`, `td/LevelResults.java`, `td/PerformanceHarness.java`, `td/TowerDefense.java` (the pulse in the driver's
  constructor call; `showMenu` calls `driver.reset()`), `src/test/java/td/LoopDriverTest.java` (three places), `checkstyle-imports.xml`, `checkstyle.xml` (the two filters, below), `CLAUDE.md`,
  `docs/DESIGN.md` §2, `docs/TOOLING.md`.
- **Needs:** nothing.
- **Proved by:** `RenderPulseTest`. The harness: its `Game:` line is as before; "Frame build" and "Frame alloc" stay in their limits, and rise over the base by at most 0.2 ms and 64 KB
  at p99 (`../sound.md`, O2). Then `--store`.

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
<file name="GameSound|RenderPulse" regex="true">
    <allow pkg="td.sound"/>
</file>
```

`TowerDefense` and `PerformanceHarness` get no line: they name no type of `td.sound`. `td.ui.hud` gets none either: its rows and switches take plain values.

**`checkstyle.xml`:** the filter `uiOnly` becomes `td/(ui|sound)` and its message says "drawing and sound"; the filter `frameBuildLambda` also lets every file of `td/sound/listen` be checked.

## Phase 2: the mixer and the preview

- **After it:** a scene script becomes a WAV and a list of cues, twice the same. Rain, one-shots and loops; everything that starts is heard.
- **Makes** (18 types, 1,745 lines): in `td/sound/mix` `SoundDesk`, `CueRule`, `CueRules` (56 rows), `CueTier`, `SoundBus`, `SceneFollower`, `SoundMixer`, `Voice`, `GainRamp`, `SoftClip`, `Sample`,
  `SoundBank`, `SoundLevels`, `SoundOutput`; in `td/sound/play` `SoundFiles`, `WavFile`, `VorbisFile`, `SampleLoader`; the tool `SoundPreview`, `SceneScripts`, `WavOutput` in
  `.claude/skills/jtd-sound/td/` (480 lines now); tests `SceneFollowerTest`, `SoundMixerTest`, `SoundFilesTest` (340).
- **Edits:** `td/util/ThreadConfined.java`, `pom.xml` (the decoder), `checkstyle-imports.xml`, `docs/DESIGN.md` §2 and §11 (the loader's exception), `docs/TOOLING.md`,
  `src/main/resources/sound/NOTICES.txt` and the skill.
- **Needs:** 1, A.
- **Proved by:** the tests. A script of six waves, a cue every second and the rain, rendered twice, gives the same bytes; `sounds.py` finds each cue at the frame the list names. Every Vorbis file
  decoded has the frames its last page states. Blocks stay in their budget: p99 ≤ 1 ms, 0 bytes. The decoded sizes the log names are those of `../sound.md`.

## Phase 3: the line, and the first sound

- **After it:** the game plays the six signals of phase 1. Off at the first start until `V` turns it on; the choice is kept.
- **Makes** (6 types, 625 lines): `td/sound/mix/SoundRequest.java`; in `td/sound/play` `SoundThread`, `RetryingOutput`, `LineOutput`, `NullOutput`; `td/GameSound.java`; tests `SoundThreadTest`,
  `RetryingOutputTest` (210); `docs/adr/0054-a-sound-scene-is-described-then-played.md`.
- **Edits:** `td/TowerDefense.java` (makes `GameSound`, starts it in `installLevel`, the key, the refused payment, the welcome text), `td/PlayerSettings.java` (`sound`), `td/util/Threads.java`,
  `td/key/Key.java`, `td/ui/control/GameKey.java`, `td/KeyCommand.java`, `td/KeyInterpreter.java`, `td/KeyCommandRunner.java`, `checkstyle-imports.xml`, `SoundDesk`, the preview (`line`),
  `.claude/skills/jtd-run/Driver.java`, `CLAUDE.md`, `docs/ARCHITECTURE.md`, `docs/DESIGN.md` §2, `docs/GAMEPLAY.md`, `docs/TOOLING.md`, `docs/adr/README.md`, the status line of `docs/adr/0009-*.md`.
- **Needs:** 2.
- **Proved by:** the tests. The preview with `line` for five minutes beside a full build: the buffer's delay ≤ 50 ms at p99, late blocks none beyond the reserve, the longest pause of the garbage
  collector named. The preview on a Java without its native sound library, made with `jlink` as in the trial: one WARN, and the list of cues is the same as with a line.
- **The owner's acceptance after it:** does the click that sends a wave sound late.

## Phase 4: who is heard

- **After it:** gaps, caps, waiting, ducking, the pause, the standstill, the Nuke's silence, the far thunder's times.
- **Makes** (4 types, 470 lines): `td/sound/mix/CueAdmission.java`, `BusLevels.java`, `LowPass.java`, `SoundLog.java`; `CueAdmissionTest` (130).
- **Edits:** `SoundDesk`, `SoundMixer`, `SceneScripts` (the scripts below).
- **Needs:** 2. Scene scripts give it every case, so it needs no reader.
- **Proved by:** the test, and four scripts:

  | Script | The list and the WAV show |
  |---|---|
  | a crowd of 40 starts a second, at normal, fast and super fast | no crowd cue nearer to its last than its gap; none of `CROWD_MANY` at super fast; after every leak a `sig.life.lost` within its gap at each speed |
  | a Nuke amid rain, music's bus, an own act and a leak | the 8,820 frames before the blast are zeros after the 5 ms; the own act and the leak begin as it ends |
  | a pause with a boss cue ringing into it, and an own act in it | `sounds.py`, bands: all dulled but the act |
  | an announcement over rain and a crowd | rain 8 dB down, the crowd unchanged |

## Phase 5: the dev row

- **After it:** any cue is played, takes are reloaded, and what was held back is seen, without a build.
- **Makes** (1 type, 130 lines): `td/ui/hud/DevSoundSection.java`. **Edits:** `td/ui/hud/PanelDev.java`, `td/ui/hud/DevHelpText.java`, `td/TowerDefense.java`, `td/GameSound.java`, `docs/TOOLING.md`.
- **Needs:** 3, 4.
- **Proved by:** it compiles against plain strings and callbacks; its Swing wiring is checked in the one live pass at the end. That "Reload" reads a changed file is shown in the preview, through the same
  `SoundRequest`.

## Phase 6: towers, enemies, ambience

- **After it:** every tower's shot and hit, deaths, leaks, a Gale's gust, thunderstrikes, Lightfall; rain, wind and far thunder.
- **Makes** (12 types, 720 lines): in `td/sound/listen` `TowerSoundings`, `SniperSoundings`, `BurstSoundings`, `MortarSoundings`, `ScorcherSoundings`, `AerieSoundings`, `ObeliskSoundings`, `BeaconSoundings`,
  `EnemySoundings`, `EnemyVoices`, `GroundAmbience`; `td/tower/aerie/MissileHit.java`.
- **Edits:** `SoundSceneBuilder`, `RoundSoundings` (the ambience); `td/tower/burst/BurstBlasts.java`, `td/tower/burst/BurstLightning.java` (their Javadoc says today that `endFight()` replaces the
  fight state whole: what landed is no fight state, ADR 0021 and 0027), `td/tower/aerie/AerieImpact.java`, `td/tower/aerie/AerieTower.java`, `td/tower/obelisk/ObeliskTower.java`, `td/tower/CLAUDE.md`;
  `RenderPulseTest` (80 more); the preview's real play (100 more).
- **Needs:** 1. The preview's part also needs 2, its cue list 4.
- **Proved by:** the test. `PerformanceHarness --store` before and a run after: the tick is no slower, the pulse within its limits (O2). The preview's real play of a late round at normal, fast and super
  fast: before the gaps and caps each stone gives one throw and one splash, a Stormcaller's and a Hexer's their own throw and hit; each missile that leaves gives a launch, a whole
  Release one; no Snap or Long Shot gives `tw.sniper.shot`; the Obelisk's field is listed only while an enemy is inside; nothing of an enemy that has not entered. A `PreviewBoard` film of a wave's last
  blast and bolt, for the picture that changes.
- **The owner's acceptance after it:** a full wave.

## Phase 7: the player's acts

- **After it:** building, buying, a tier, selling, refusals, and which spell is ready.
- **Makes** (2 types, 165 lines): `td/sound/listen/TowerActSoundings.java`, `SpellCues.java`. **Edits:** `SoundSceneBuilder`, `RoundSoundings` (a refused cast).
- **Needs:** 6.
- **Proved by:** the preview's real play with a tower built, upgraded and sold in a pause: three cues. A wave started again: none for the towers put back. Each of the eleven spells, made ready, gives its own cue.
  A tower that thaws gives none.

## Phase 8: the controls

- **After it:** a mute and two sliders, silence while the window is not in front. **Sound is on at the first start.**
- **Makes** (3 types, 300 lines): `td/ui/control/HudSlider.java`, `td/ui/control/SliderTrack.java`, `td/ui/hud/SoundSwitches.java`; `SliderTrackTest` (50).
- **Edits:** `td/ui/hud/ViewSwitches.java`, `td/ui/hud/GameScreen.java`, `td/ui/control/HudControls.java`, `td/TowerDefense.java`, `td/GameSound.java`, `td/PlayerSettings.java`,
  `checkstyle.xml` (the rule on controls: `JSlider` joins the pattern, and the message reads "Every control is a HudButton, a HudToggleButton, a HudTextField or a HudSlider."), `docs/GAMEPLAY.md`, `docs/UI.md`,
  `td/ui/CLAUDE.md` where it names the kinds.
- **Needs:** 3; C and the owner's pick.
- **Proved by:** the test, and the panel rendered off screen to a picture at real size, dim and focused too. The live wiring waits for the end.

## Phase 9: the level's music

- **After it:** `mus.ridge`, near in calm moments, 18 dB back in a wave.
- **Makes** (5 types, 500 lines): in `td/sound/mix` `MusicSet`, `MusicSets`, `MusicState`, `MusicDirector`, `MusicPlayer`; `MusicDirectorTest` (90).
- **Edits:** `SoundDesk`, `SampleLoader` (the order: ambience, the level's set, its boss's), `SoundFiles` and its test (stems; no file without an owner), `SceneScripts`.
- **Needs:** 2. Whether it is under the ducking and the pause as `mix.md` says is checked once 4 is in.
- **Proved by:** the test. A script of two waves: the list names each change with its frame; each giving way begins within a block of the wave's start and is over 1 s later; each return begins
  132,300 frames after the wave's end and is over 4 s later; between them `mus.ridge` lies 18 dB under its calm level, and its frames follow on without a jump. A stem whose sample comes 5 s late joins in step.

## Phase 10: the twins

- **After it:** the boss's sounds and the fight's music.
- **Makes** (1 type, 190 lines): `td/sound/listen/TwinsFightReader.java`; `TwinsFightReaderTest` (220), and 40 lines more in `MusicDirectorTest`.
- **Edits:** `SoundSceneBuilder`, `SituationReader` (`fight`), `MusicSets`, `MusicDirector`, `SceneScripts`.
- **Needs:** 6, 9.
- **Proved by:** the tests: the reader's say that the game makes these scenes, the director's which state each gives. Three scene scripts: both fall in time; the count runs out; the count is held. For each the
  list is read against `mix.md`, and the ten pulses are counted. One at super fast: no pulse after the rebirth.
- **The owner's acceptance after it:** the fight.

## Phase 11: the rest of the level

- **After it:** the 46 further sounds of `scene.md`, and the five marks that outlast a wave's end (Q21).
- **Makes:** no type; about 390 lines: 46 values, 46 rows, the reads. **Edits:** `Cue`, `CueRules`, the readers; `td/tower/obelisk/RuneStriker.java`, `td/tower/obelisk/ObeliskTower.java`, `td/tower/obelisk/ShadowCaster.java`,
  `td/tower/aerie/AerieTower.java`, `td/tower/aerie/AerieIce.java`, `td/tower/burst/BurstHexes.java`, `td/tower/ShatterBurst.java`, `td/tower/scorcher/ScorcherIce.java`.
- **Needs:** 5, 7, 8, 10, and **the owner's keep for each sound**: a value enters `Cue` only with its files, through `ship.py`. It may be several commits, one a round of sounds. The three doubts of `scene.md` are
  settled in the code first.
- **Proved by:** as phase 6, with towers that bought the upgrades in question. Every one of the 46 is in some preview's list at least once. A film of a wave's last moment for each of the five marks. The harness,
  `--store` before and a run after.

## Phase 12: wrap-up

- **Edits:** `docs/` as `../sound.md` lists, `TODO.md`, the skill's last words; the request and this plan move to `shipped/`.
- **Needs:** 11.
- **Proved by:** `PerformanceHarness --full` once; the one `jtd-run` pass and the owner's checks of `../sound.md`, "Final verification".

## What a review of a phase asks

By someone who built none of it. For every phase: does anything below the edge know of sound; is a role's cue in a table; is each hand-off one of the table "Threading"; is every deviation one that `../sound.md` names.

| After | Also |
|---|---|
| 1 | is a pulse one method with no duty left to its caller; can two tracks build on `td/sound/scene` as it is |
| 3 | start, stop, failure; do the preview and the game share every line they can |
| 4 | can an always-heard cue ever be lost |
| 6 | the changes in the domain; is anything hidden told |
| 8 | the slider against the other three controls |
| 10 | what a second boss would have to change, against `../sound.md` |
