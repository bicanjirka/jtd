# Sound plan: the phases

Part of [`../sound.md`](../sound.md). Each phase is one commit with `mvn verify` green and the game playable. "Check" is
how it is proven by someone who cannot hear. Every question of the request is answered,
so "Waits for" names only what is still to come from the owner. Before phase 1, on unchanged code: `td.PerformanceHarness --store`.

## Phase 0: mock the controls

- **Scope:** two layouts at real size, as pictures, of a mute and two volumes (Q4). No code. **A ⭐** a "Sound" button beside the two view switches, which
  opens a small panel with a mute and two sliders. **B** a mute and two small steppers in the header itself, whose buttons
  already fill the width.
- **Files:** `docs/plans/sound/controls-a.png`, `controls-b.png`.
- **Check:** the owner picks, which phase 6 needs. **Waits for:** nothing.

## Phase 1: the scene

- **Scope:** the game describes what can be heard, for the signals of waves, lives and the ending. Nothing plays, and nothing
  in the running game asks for a scene yet.
- **Files, new:** `td/sound/scene` (`SoundScene`, `Sounding`, `Cue`, `CueKind`, `Situation` with place, standstill, speed and
  ending, `Ending`, `GamePulse`, `RoundSight`); `td/sound/listen` (`SoundSceneBuilder`, `RoundSoundings`); `td/RenderPulse`;
  `td/sound/CLAUDE.md`.
- **Files, changed:** `LoopDriver` (settles through `RenderPulse`, no more), `GameEngine` (the deciding tick), `PerformanceHarness` (two
  rows, which ask for the scene), `checkstyle-imports.xml`, `checkstyle.xml`; ADR 0054; root
  `CLAUDE.md` (the budget), `docs/DESIGN.md`, `docs/TOOLING.md`.
- **Tests:** `SoundSceneBuilderTest`, on a level built with `LevelFixtures`.
- **Check:** the tests. The harness with no flag says `WITHIN`, and its `Game:` line is as before.
- **Waits for:** nothing.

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

<!-- In td.ui.hud, phases 4 and 6. -->
<allow class="td.sound.mix.SoundLevels"/>
<allow class="td.sound.scene.Cue"/>

<!-- Beside the other files of td. The harness needs no line: it names no type of td.sound. -->
<file name="GameSound|RenderPulse" regex="true">
    <allow pkg="td.sound"/>
</file>
```

In `checkstyle.xml` the filter `uiOnly`, which keeps the ban on `RandomSource` and `random()` to `td/ui`, is widened to
`td/(ui|sound)`, and its message says "drawing and sound".

## Phase 2: the preview

- **Scope:** a scripted level becomes a WAV and a list of cues, twice the same. The mixer and the rule are proven here, with
  no device.
- **Files, new:** `td/sound/mix` (`CueRule`, `CueRules`, `CueTier`, `SoundBus`, `SceneFollower`, `SoundMixer`, `Voice`,
  `Sample`, `SoundBank`, `SoundOutput`); `td/sound/play` (`SampleLoader`, `WavFile`); `.claude/skills/jtd-sound/SoundPreview.java`
  with its `WavOutput`, and a play script for The Storm Ridge as text (`PlayRecord.TimedAction.parse`).
- **Files, changed:** `balance/LevelPlay` (the overload with a watcher), `ThreadConfined` (owner `SOUND`, for the mixer, its voices and the
  follower), `docs/TOOLING.md`, `docs/DESIGN.md`.
- **How:** after each tick the watcher runs as many pulses as the speed asks for: three at normal, one every five or six ticks at
  super fast. Each is `RenderPulse.settle`, a frame of its own `BoardRenderer` for the mood, and `RenderPulse.scene`. While
  `phaseTurn().isOn()` it runs pulses with no tick and carries the turn with `Standstill`. The list shows what played; what is held
  back, and why, comes with `CueAdmission` in phase 5. The engine casts every spell itself (see "Tools" in `../sound.md`).
- **Tests:** `SceneFollowerTest`, `SoundMixerTest`, `CueRulesTest`.
- **Check:** two runs give the same bytes. The list has a call for each wave, and `sounds.py` finds each at the sample the list
  names. The mixer's blocks stay in their budget.
- **Waits for:** nothing. Its sounds come from `jtd.sound.folder`.

## Phase 3: the line, and the first sound

- **Scope:** the game plays **one cue**, `sig.wave.start`. Off at the first start, until the mute key turns it on; that choice
  is kept between runs.
  The delay to the ear is measured and the buffer settled (T1), since one cue is enough for both.
- **Files, new:** `play/SoundThread`, `play/LineOutput`, `mix/SoundLevels`, `td/GameSound`.
- **Files, changed:** `TowerDefense` (`buildFrame`, `showPace`, `showMenu`, the welcome text's line), `LoopDriver` (hands out the pulse and
  `game()`, for `GameSound`), `PlayerSettings`, `Threads`; the key, `V`, which no key of the window uses: `Key`, `GameKey`, `KeyCommand`, `KeyInterpreter`,
  `KeyCommandRunner`; `Driver.java`; root `CLAUDE.md` (threading), `docs/ARCHITECTURE.md`, `docs/GAMEPLAY.md`.
- **Tests:** `SoundThreadTest`.
- **Check:** the log names the line that was opened. The line's position against the clock shows no gap in a play of five minutes
  beside a full build. A run on a Java without its native sound library, made with `jlink` as in the trial, warns once and
  plays on in silence.
- **The owner, once, five minutes:** hear the call; record a click and its sound in one take with a phone.
- **Waits for:** nothing. **Review after it:** does the design carry? The packages and their borders, the threads' hand-offs, start and
  failure, and whether the preview and the game share every line they can.

## Phase 4: the dev row

- **Scope:** play any cue, the last cues played, the count of gaps, "Reload". What was held back, and why, joins the list in phase 5.
- **Files, new:** `mix/SoundLog`, `ui/hud/DevSoundSection`. **Changed:** `PanelDev`, `DevHelpText`, `TowerDefense`, `docs/TOOLING.md`.
- **Tests:** none: a tool's row.
- **Check:** a file replaced in the folder and "Reload" pressed shows its new length in the log.
- **Waits for:** nothing.

## Phase 5: effects and signals

- **Scope:** every cue of the first set that sounds once and is neither a twin's nor an own act, so every tower's shot and hit but the two loops; gaps, caps, waiting, ducking and
  the Nuke's silence.
- **Files, new:** `listen/TowerSoundings`, `listen/EnemySoundings`, `mix/CueAdmission`, `tower/aerie/MissileHit`.
- **Files, changed:** `CueRules`, `Cue`, `RoundSoundings`, `SoundLog` (the reasons); `BurstBlasts`, `BurstLightning`, `AerieImpact`, `AerieFactory`, `AerieTower`;
  `.gitattributes`; ADR 0055; `resources/sound/NOTICES.txt` (new) and the `README`'s paragraph on who made the sound, since the first files the
  local model made are committed here.
- **Tests:** `CueAdmissionTest`; in `SoundSceneBuilderTest` what always stands, and the enemy that has not entered.
- **Check:** the preview of a late wave at normal, fast and super fast. In the cue list no crowd cue is nearer to its last than its gap,
  none of the "many" plays at super fast, and after every leak a `sig.life.lost` starts within its gap at each speed. A Snap Shot
  and a Long Shot give no `tw.sniper.shot` and no `tw.sniper.hit`. Before the gaps and caps, each stone gives one throw and one splash; a Stormcaller's
  gives its own throw, and `tw.burst.arc` with the splash, and a Hexer's `tw.burst.soul`. Each missile that leaves gives a `tw.aerie.launch`, and a whole
  Release gives one. In a WAV with a Nuke the
  8,820 frames before its blast hold nothing but zeros after the 5 ms fade. `sounds.py` on the WAV: peak at most -1 dB. A `PreviewBoard` film of a wave's last
  blast, for the picture that changes. The harness with no flag.
- **Waits for:** nothing. **Review after it:** the changes in the domain, the table, the rule for
  what waits, and that nothing hidden is told.

## Phase 6: controls and the player's acts

- **Scope:** `ui.*`, the switches, the volumes, silence while the window is not in front. **From here sound is on at the first start.**
- **Files, new:** `ui/hud/SoundSwitches`. **Changed:** `ViewSwitches`, `GameScreen`, `GameSound`, `TowerDefense`, `PlayerSettings`,
  `TowerSoundings` (build, upgrade, tier, sell, the eleven ready spells), `RoundSoundings` (a refused cast),
  `docs/GAMEPLAY.md`, `docs/UI.md`.
- **Tests:** none new. `PlayerSettingsTest` covers keeping any key.
- **Check:** a `jtd-run` picture of the controls at the window's opening size. With the dev row's log: a tower built, upgraded and sold in a
  pause gives three cues; a wave started again gives none for the towers it puts back; a tower that thaws gives none;
  each of the eleven spells, made ready, gives its own cue.
- **Waits for:** the owner's pick between phase 0's layouts.

## Phase 7: rain, loops and the pause

- **Scope:** loops, the scattered thunder, the ambience's loading, the calmer pause, the standstill.
- **Files, new:** `mix/LowPass`, `play/VorbisFile`. **Changed:** the notices (J-Ogg), `SceneFollower`, `SoundMixer`,
  `SampleLoader`, `TowerSoundings`, `RoundSoundings`, `ObeliskTower`, `pom.xml`, `docs/ARCHITECTURE.md`.
- **Tests:** `SoundMixerTest` gains the loop's join.
- **Check:** the preview through a pause and a wave's end: the flame ends, the rain goes on, darker (`sounds.py`, bands). The Obelisk's field is listed only
  while an enemy is inside. A wave started
  again leaves no dip in the rain. Every Vorbis file decoded has the frames its last page states. A flight recording of the live
  game while a level loads: the garbage the decoder makes, and no frame build over its limit because of it (T2).
- **Waits for:** nothing. **Review after it:** the memory, the loading, and the pause against the standstill.

## Phase 8: the level's music

- **Scope:** `mus.ridge`, one stem: near in calm moments, 18 dB back in a wave, with the owner's settings (`mix.md`).
- **Files, new:** `scene/WaveStage`, `listen/SituationReader`, `mix/MusicSet`, `mix/MusicSets`, `mix/MusicPlayer`. **Changed:** `Situation`,
  `SampleLoader`, the notices (the instruments).
- **Tests:** `SoundMixerTest`: a stem goes on at the right sample across a fade, and two stay in step. `CueRulesTest` reads `MusicSets` too.
- **Check:** the preview's list names each change of state with its sample. Each giving way begins within a block of the wave's start and is over 1 s later; each
  return begins 3 s, 132,300 frames, after the wave's end and is over 4 s later. While a wave is out and the fade is over, `mus.ridge` lies 18 dB under its calm
  level. Across a whole wave its samples follow on without a jump.
- **Waits for:** nothing. Whether the settings hold in the running game is for the owner's ear; changing one changes a number.

## Phase 9: the twins

- **Scope:** `boss.*` and `mus.twins`.
- **Files, new:** `scene/Fight`, `scene/FightSet`, `scene/FightStage`, `scene/FightVoice`, `listen/TwinsFightReader`. **Changed:** `Situation`,
  `Cue`, `CueRules`, `MusicSets`, `SituationReader`.
- **Tests:** none new: which music plays decides nothing, and the table is checked once below.
- **Check:** three previews of the last round from scripts: both fall in time; the count runs out; the count is held by a Freeze. For each the
  list is read against the stages of `mix.md`, and the ten pulses are counted. One at super fast: no pulse after the rebirth.
- **Waits for:** nothing. **Review after it:** whether a second boss would be a reader, a set and rows, as `../sound.md` says.

## Phase 10: the rest of the level

- **Scope:** the 46 further sounds of `scene.md` (Q16), as the owner keeps them, and the five marks that must outlast a wave's end (Q21). More than one commit if their rounds end apart.
- **Files:** `Cue`, `CueRules`, `TowerSoundings`, `EnemySoundings`; `ObeliskTower`, `RuneStriker`, `AerieTower` (the Release's tick); for the five marks also `BurstHexes`, `ShatterBurst`, `AerieIce`,
  `ScorcherIce`, `ShadowCaster`; the three doubts settled in the code
  first. `TowerSoundings` is split by tower if it nears the size or the number of types a class may have.
- **Tests:** none new.
- **Check:** as phase 5, with a script that buys the upgrades in question. Every one of the 46 is in some preview's list at least once. A `PreviewBoard`
  film of a wave's last moment for each of the five marks.
- **Waits for:** nothing. Whether the Arc's jumps and Soulbrand's burst sound too is the owner's choice (`../sound.md`, "Still open"); without one, the
  recommended way is built. **Review after it:** the whole feature, before the wrap-up.

## Phase 11: wrap-up

- **Scope:** the skill `jtd-sound` from `docs/features/sound/`, the documents, the live pass, the moves to `shipped/`.
- **Files:** `.claude/skills/jtd-sound/` (`SKILL.md`, `recipes/`, `tools/`, `catalogue/`, `ledger.md`), `README.md`, `TODO.md`, the request, this
  plan. The research and the study stay with the request.
- **Check:** `PerformanceHarness --full` once; "Final verification" of `../sound.md`.
- **Waits for:** nothing.
