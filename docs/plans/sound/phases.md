# Sound plan: the phases

Part of [`../sound.md`](../sound.md). Each phase is one commit with `mvn verify` green and the game playable. "Check" is how it is
proven by someone who cannot hear. Before phase 1, on unchanged code: `td.PerformanceHarness --store`.

## Phase 0: mock the controls

- **Scope:** two layouts at real size, as pictures, for Q4. No code. **A ⭐** a "Sound" button in the header that opens a small panel with a
  mute and three sliders. **B** three small steppers and a mute in the header itself, whose buttons already fill the width.
- **Files:** `docs/plans/sound/controls-a.png`, `controls-b.png`.
- **Check:** the owner picks. **Waits for:** nothing.

## Phase 1: one sound

- **Scope:** the whole path, for `sig.wave.start` alone. `sound=off` in the settings file silences it.
- **Files, new:** `scene` (`SoundScene`, `Sounding`, `Cue`, `CueKind`, `Situation` with speed and outcome, `GamePulse`, `RoundSight`);
  `listen` (`SoundSceneBuilder`, `RoundSoundings`); `mix` (`CueRule`, `CueRules`, `CueTier`, `SoundBus`, `SceneFollower`, `SoundMixer`, `Voice`,
  `Sample`, `SoundBank`, `SoundOutput`); `play` (`SoundThread`, `LineOutput`, `SampleLoader`, `WavFile`); `td/GameSound`; `td/sound/CLAUDE.md`.
- **Files, changed:** `TowerDefense` (`buildFrame`, `showPace`, `showMenu`), `LoopDriver.game()`, `PlayerSettings`, `ThreadConfined`, `Threads`,
  `Driver.java`, `checkstyle-imports.xml`, `.gitattributes`; ADRs 0054 and 0055 and the documents of `../sound.md`.
- **Tests:** `SceneFollowerTest`, `SoundThreadTest`, `SoundMixerTest`, `CueRulesTest`, `SoundSceneBuilderTest` (the seeded play).
- **Check:** the tests. The mixer's blocks written to a file by a scratch run, and `sounds.py` finds one call at the expected sample. The log
  names the line that was opened. The owner starts a wave and hears it, or not.
- **Waits for:** Q3, and that one sound kept. Without it the phase is built against `jtd.sound.folder`.

The import map's block, whole; each part comes with its package:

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
        <allow class="td.level.LevelOutcome"/>
        <disallow pkg="td"/>
    </subpackage>
    <subpackage name="listen">
        <allow pkg="td.sound.listen"/>
        <allow pkg="td.sound.scene"/>
        <allow class="td.level.LevelOutcome"/>
        <disallow pkg="td.sound"/>
        <disallow pkg="td.dev"/>
        <disallow pkg="td.save"/>
    </subpackage>
    <subpackage name="mix">
        <allow pkg="td.sound.mix"/>
        <allow pkg="td.sound.scene"/>
        <allow pkg="td.board"/>
        <allow pkg="td.util"/>
        <allow class="td.level.LevelOutcome"/>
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

<!-- In td.ui.hud. -->
<allow class="td.sound.mix.SoundLevels"/>
<allow class="td.sound.scene.Cue"/>

<!-- Beside the other files of td. -->
<file name="GameSound">
    <allow pkg="td.sound"/>
</file>
<!-- PerformanceHarness's own block gains td.sound.listen and td.sound.scene. -->
```

## Phase 2: the preview

- **Scope:** a scripted level as a WAV and a list of cues, twice the same.
- **Files:** `.claude/skills/jtd-sound/SoundPreview.java` and a `WavOutput` beside it, a play script for The Storm Ridge as text
  (`PlayRecord.TimedAction.parse`), `balance/LevelPlay` (the overload with a watcher), `PerformanceHarness` (two rows), `docs/TOOLING.md`.
- **How:** after each tick the watcher runs as many pulses as the speed asks for: three at normal, less than one at super fast. While
  `phaseTurn().isOn()` it runs pulses with no tick and carries the turn with `Standstill`. The mood comes from a `BoardRenderer` of its own.
- **Tests:** none. The seeded play of phase 1 holds the harm.
- **Check:** two runs give the same bytes; the list has a call for each wave; the harness with no flag says `WITHIN`, and its `Game:` line is as
  before. The new rows are read against the budget.

## Phase 3: the dev row

- **Scope:** play any cue, the last cues with their reasons, the count of gaps, "Reload".
- **Files:** `mix/SoundLog`, `ui/hud/DevSoundSection`, `PanelDev`, `DevHelpText`, `TowerDefense` (wiring), `docs/TOOLING.md`.
- **Tests:** none: a tool's row.
- **Check:** a file replaced in `jtd.sound.folder` and "Reload" pressed shows its new length in the log. Its keys are free: `DevShortcuts`.

## Phase 4: effects and signals

- **Scope:** every cue of `scene.md` that sounds once and is neither a twin's nor an own act; the caps, gaps, merging and ducking.
- **Files, new:** `listen/TowerSoundings`, `EnemySoundings`; `mix/CueAdmission`.
- **Files, changed:** `CueRules`, `Cue`, `RoundSoundings`; `BurstBlasts`, `BurstLightning`, `AerieImpact`, `AerieTower`, `MissileProjectile`; `TODO.md` with
  what this leaves.
- **Tests:** `CueAdmissionTest`; in `SoundSceneBuilderTest` what always stands, and the enemy that has not entered.
- **Check:** the preview of a late wave at normal, fast and super fast. In the cue list no crowd cue is nearer to its last than its gap, none of
  the "many" plays at super fast, and every leak is there at each speed. `sounds.py` on the WAV: peak at most -1 dB, no clipping. A
  `PreviewBoard` film of a wave's last blast, for the picture that changes. The harness with no flag.
- **Waits for:** Q5, Q10, Q13, Q16. The order of the work follows which sounds are kept.

## Phase 5: controls and the player's acts

- **Scope:** `ui.*`, the switches, the settings, silence while the window is not in front.
- **Files, new:** `mix/SoundLevels`, `ui/hud/SoundSwitches`, `ClickSounds`. **Changed:** `PanelHeader`, `GameScreen`, `TowerDefense`, `PlayerSettings`,
  `TowerSoundings` (build, upgrade, tier, sell), `RoundSoundings` (spells ready, refused), `docs/GAMEPLAY.md`, `docs/UI.md`.
- **Tests:** none new. `PlayerSettingsTest` covers keeping any key.
- **Check:** a `jtd-run` picture of the controls at the window's opening size. With the dev row's log: a tower built, upgraded and sold in a pause gives three cues; a
  wave started again gives none for the towers it puts back.
- **Waits for:** Q4, Q7, Q17, and phase 0's pick.

## Phase 6: rain, loops and the pause

- **Scope:** loops, the scattered thunder, the ambience's loading, the calmer pause, the standstill.
- **Files, new:** `mix/LowPass`, `play/VorbisFile`, `resources/sound/NOTICES.txt`. **Changed:** `SceneFollower`, `SoundMixer`, `SampleLoader`, `TowerSoundings`,
  `RoundSoundings`, `ObeliskTower`, `pom.xml`, `docs/ARCHITECTURE.md`.
- **Tests:** `SoundMixerTest` gains the loop's join.
- **Check:** the preview through a pause and a wave's end: the flame ends, the rain goes on, darker (`sounds.py`, bands). Every Vorbis file decoded has the frames
  its last page states. A flight recording of the live game while a level loads: the garbage the decoder makes, and no frame build over its
  limit because of it (T2).
- **Waits for:** Q6, Q11, Q12.

## Phase 7: the level's music

- **Scope:** `mus.ridge` and its three states.
- **Files, new:** `scene/WaveStage`, `listen/SituationReader`, `mix/MusicSet`, `MusicSets`, `MusicPlayer`. **Changed:** `SoundScene`'s situation, `SampleLoader`, the dev row (force
  a state), the notices.
- **Tests:** `SoundMixerTest`: two stems stay in step across a fade.
- **Check:** the preview's list names each change of state with its sample, and each lies on a bar line: a multiple of 117,600 frames.
- **Waits for:** Q2. With "no level music" this phase builds the player only, and phase 8 fills it.

## Phase 8: the twins

- **Scope:** `boss.*` and `mus.twins`.
- **Files, new:** `scene/TwinsFight`, `listen/TwinsSoundings`. **Changed:** `Cue`, `CueRules`, `MusicSets`, `SituationReader`.
- **Tests:** none new: which music plays decides nothing, and the table is checked once below.
- **Check:** three previews of the last round from scripts: both fall in time; the count runs out; the count is held by a Freeze. For each the list is
  read against the stages of `mix.md`, and the ten pulses are counted. One at super fast.
- **Waits for:** Q8, Q19.

## Phase 9: wrap-up

- **Scope:** the skill `jtd-sound` from `docs/features/sound/`, the documents, the live pass, the moves to `shipped/`.
- **Files:** `.claude/skills/jtd-sound/` (`SKILL.md`, `recipes/`, `tools/`, `catalogue/`, `ledger.md`), `README.md`, `TODO.md`, the request, this plan.
  The research and the study stay with the request.
- **Check:** `PerformanceHarness --full` once; "Final verification" of `../sound.md`.
- **Waits for:** Q20.
