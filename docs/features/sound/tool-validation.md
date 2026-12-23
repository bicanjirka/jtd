# The sound tools, checked from outside

Checked on Dec 23 between 00:35 and 01:38 by `claude-opus-5-6`, which wrote none of the tools. Scripts and raw output lie in
`audition/validation/` (not committed). `sounds.py` and `character.py` did not change during the checks; `catalogue.py` did, and the
version of 01:35 is the one judged here. E1, E2, M2 and F1 were rendered again between 00:55 and 01:10. The second blind set was planted in
sounds of the first rendering; the page and the found files were checked on the later one.

Nobody has listened to anything for this note. A number that agrees shows that a tool measures what it says, not that a sound is good.

## What was checked

### The meter: `tools/sounds.py` against ffmpeg 9.1 `ebur128`

79 files on the first rendering (E1 29, E2 32, F1 12, M1 6); E1, E2 and F1 again on the second (72 files).

| What was checked | How | Result | Evidence |
|---|---|---|---|
| Integrated loudness | Per file against ffmpeg's `I`, 30 files of 1 s and more | Agrees | Median difference 0.005 dB, largest 0.019 dB (`E1/r1/amb.wind.wav`). It is largest for loops, which the script measures joined end to start and ffmpeg plays once; measured as played once, the largest is 0.007 dB |
| True peak | Against ffmpeg's true peak, which it prints to 0.1 dB | Agrees | Median 0.02 dB, largest 0.06 dB (`E2/r1/sp.thunderstrike.2.wav`), within ffmpeg's rounding |
| Files under 1 s | The same | The script gives no integrated loudness and uses the loudest 200 ms, as its help says. ffmpeg's figure is no reference here | Of 49 such files ffmpeg returns -70 for the 28 under 0.4 s; for the other 21 it reads 3.0 to 6.7 dB below the script's 200 ms figure |
| The loudest 200 ms | Computed anew from the samples for all 79 files, with the standard's own 48 kHz filter table and a window moved sample by sample | As the help says, with a small error from its 5 ms steps | Median 0.003 dB; largest 0.19 dB too low (`mus.ridge.B.danger.wav`), next 0.09 dB (the first `F1/r1/tw.mortar.blast.1.wav`) |
| Manifest records | Seconds, level, true peak, rate, channels and names against each file | All of these are true. What is not true is some flag text | See defect 6 |

### Renders that repeat: `recipes/`

| What was checked | How | Result | Evidence |
|---|---|---|---|
| Effects, twice | All E2 recipes and E1's signals rendered in two separate processes, as drafts into a folder of this check | The same byte for byte | 37 of 37 files |
| Effects against the round | The first of those against `set1/E2/r1` and `set1/E1/r1` | The same byte for byte | 32 of 32 and 5 of 5 |
| E1's ambience and boss sounds | Not rendered again here | Not finished | The code review reports coded renders identical across processes |
| Music without writing into `set1` | Reading and running `recipes/music/score.py` | Not from the command line; it is possible from Python with `render(score)` and `write(...)` | See defect 5 |
| FluidSynth | Three sampled parts of direction C played twice | The same samples | basses, cellos, upper strings |
| A score against its round | Direction C rendered into a folder of this check, on one thread, 149 s on a busy machine | The same byte for byte, although `recipes/music/` was edited after the round | 3 of 3 stems. Direction B was not rendered |

### The fault checks: a second blind set

283 planted items and 80 controls (143 files), on 18 sounds of round 1. All strengths were written down before the script saw a file, and
no result led to a changed strength. "Weak" is a little past the limit that `limits` or the help states, "strong" well past it. An item is caught only if the named
flag is raised on the right file. `stats` ran with the base's kind.

| Flag | Weak | Strong | False alarms on the controls |
|---|---|---|---|
| CLIPPED | 4 of 4 | 4 of 4 | 0 |
| HOT | 4 of 4 | 4 of 4 | 0 |
| DC OFFSET | 4 of 4 | 4 of 4 | 0 |
| CLICK | 5 of 5 | 5 of 5 | 0; 2 on unseen recordings |
| LATE | 4 of 4 | 4 of 4 | 0 (4 true ones on far thunder) |
| CUT HEAD | 4 of 4 | 4 of 4 | 0 |
| IDLE | 4 of 4 | 4 of 4 | 0 (1 true one on far thunder) |
| CUT TAIL | 5 of 5 | 5 of 5 | 0 |
| RATE | 2 of 2 | 2 of 2 | 0 |
| LOUD | 5 of 5 | 5 of 5 | 0 |
| FAINT | 5 of 5 | 5 of 5 | 0 (3 true ones on one stem) |
| LONG | 3 of 3 | 3 of 3 | 0 (4 true ones on far thunder) |
| SHORT | 2 of 2 | 2 of 2 | 0 |
| BASS ONLY | 5 of 5 | 5 of 5 | 0 |
| HARSH | 3 of 3 | 3 of 3 | 0 |
| BRIGHT | 3 of 3 | 3 of 3 | 0 |
| SQUASHED | 2 of 2 | 2 of 2 | 0 |
| OUT OF PHASE | 3 of 3 | 3 of 3 | 0 |
| PULSE | 7 of 8 | 8 of 8 | 0; 1 on unseen recordings |
| REPEAT | 4 of 4 | 4 of 4 | 0 |
| LONE BAND, 240 Hz to 9.2 kHz | **2 of 6** | 6 of 6 | 0 |
| LONE BAND, a hum at 100 Hz | **0 of 2** | **0 of 2** | 0 |
| RINGS | 5 of 5 | **1 of 5** | 0 |
| PRESSED | 4 of 6 | **1 of 6** | 0 |
| HIGHS APART | 5 of 5 | 5 of 5 | 0; 2 on unseen recordings |
| SEAM CLICK, a step | 4 of 4 | 4 of 4 | 0 |
| SEAM CLICK, a slope | 4 of 4 | 4 of 4 | 0 |
| SEAM CHANGE | 4 of 4 | 4 of 4 | 0 |
| SEAM HOLE | 4 of 4 | 4 of 4 | 0 |
| SILENT | 1 of 1 | 1 of 1 | 0 |
| MP3 LOOP | none | 1 of 1 | 0 |
| COPY | 3 of 3 | 3 of 3 | 0 |
| SPED COPY | 3 of 3 | 3 of 3 | 0 |
| LOUDER, SOFTER | 6 of 6 | 6 of 6 | 1 |
| BRIGHTER, DULLER | 6 of 6 | 6 of 6 | 1 |
| LATER | 2 of 3 | 3 of 3 | 0 |
| **All** | **131 of 141** | **131 of 142** | **2 flags on 143 files** |

The misses, one by one:

- **RINGS, strong: blind.** The check finds the note in all five (0.6 to 0.7 s), but a tone with over half of the energy counts as the
  sound itself ("lone share"). The planted notes held 57 to 77% in the four missed. So a faint ring is flagged and a loud one is not.
- **PRESSED, strong: blind on four of the five missed.** The check counts samples within 1 dB of the single highest one. After heavy drive a few
  overshoots stand 1.0 to 1.4 dB over the ceiling (splash, blast, rain), so the count falls to 0 to 0.6%; measured from the 99.5th percentile it is
  7 to 16%. On the recorded blast both strengths were missed (crest shape 0.37 and 0.45 against a limit of 0.55). The fifth, the wave signal, was flagged CLIPPED instead, which switches
  PRESSED off: the sound was flagged, under another name. The weak rain was missed at a share near 0.
- **LONE BAND, weak: lax.** Bands planted 6.5 dB over the bed were measured at 2.6 to 4.9 dB, under the limit of 5; one planted at 15 dB
  read 11.5. The working limit is about 7 to 9 dB, not the stated 5.
- **LONE BAND, a hum at 100 Hz: blind.** The check starts at 150 Hz. Neither `limits` nor the help says so, and the help names "hum".
- **PULSE, weak: lax.** A 1.5 dB beat between 1.5 and 4 kHz in the wind falls across two of the script's bands and is thinned in both.
- **LATER, weak: arithmetic of small families.** In a family of three the late one moves the middle it is compared with. The same file was flagged LATE.

The controls: 18 sounds untouched, 18 with 0.2 to 0.7 dB of gain, 18 shifted (a loop begun elsewhere, a one-shot 2 to 5 ms later), 12
families untouched or with small gains, 14 recipes with other random numbers. The two false alarms are a mortar blast from another seed (DULLER by 0.8
octaves, limit 0.7) and a far thunder from another seed (LOUDER by 2.1 dB, since thunder is levelled by its peak). Twelve more flags were true by the
stated limits. Most of these controls are kin of the sounds the limits were tuned on, so 15 stretches of downloaded recordings that
round 1 does not use were run too: 5 doubtful flags on 5 files (CLICK twice, HIGHS APART twice on firework shots, PULSE 1.1 dB once on wheat in the wind).
Whether those two clicks can be heard is not known. HOT and LATE were raised there as well, rightly: this check had cut and levelled them so.

### The page's data: `tools/catalogue.py`

Built into a folder of this check, because another session works on the page; once as usual and once with `--wav`.

| What was checked | How | Result | Evidence |
|---|---|---|---|
| Records | Every manifest record against `catalogue.json`, field by field | Each appears once, with its fields | 46 of 46, M2 included |
| Files | Existence, decoding by ffmpeg, length against the page's | All decode at the stated length; no stray file | 93 files (42 OGG and 51 WAV; with `--wav` 93 WAV) |
| "Not made yet" | Own reading of `first-set.md`'s tables | Each is a row there and in no manifest; no planned row is missing | 25 entries; the plan has 41 ids and 13 stems |
| Gains of blind pairs | ffmpeg on the served files, gains applied | Equal by the tool's own rule (loops integrated, one-shots loudest 400 ms) | Spread: rain and wind 0.01 dB, mortar 0.10, clap 0.16, far thunder 0.28 |
| JSON, scripts | Parsed; `node --check` on both scripts | Both pass | This finds broken syntax only |
| Size | The tool's own report | As usual 22 MiB; with `--wav` 210 MiB, over the 64 MiB of one publish. The tool warns and still exits with 0 | 101 files |

### The found recordings: `recipes/F1/found.py`

| What was checked | How | Result | Evidence |
|---|---|---|---|
| Licence, author, source | Manifest, ledger, `found.py` and `found.md` against each other | They agree for every record | The park's page is one URL for several files; the records add the file's name to it |
| Rows in `found.md` | One row for each file used | The four blasts' files have none of their own | `cannon_02` has a row under another file name; `bang_06`, `bang_07` and `fw_06` are covered only by the row of their zip |
| The brief's licence rule | "CC0 only, until the owner decides" | Rain, wind and far thunder are not CC0 | Their records carry a LICENCE flag that says so |
| Spans | Against each file's length | All lie inside their file | For example far thunder 1 at 1376.5 to 1391.5 s of 1537.4 s |
| Cut and source are the same sound | Correlation | Found at the stated second for clap, far thunder, rain, wind and the reference piece | 0.64 to 1.00. Not proven for the four blasts, over which debris is laid (0.11 to 0.17) |

The licences were compared with `found.md`, not with the web pages. Two F1 files were still being recut.

## Defects, ranked

1. **RINGS lets a loud ring pass.** A maker who gets "no flags" may hand over a hit that rings like a bell, the fault the palette names. Smallest fix: in a sound
   that is broad once the tone is taken out, drop the "lone share" exemption, or print the tone in the line instead of nothing.
2. **PRESSED misses heavy drive.** The harder a sound is driven, the likelier it passes. Smallest fix: measure from the 99.5th percentile, not from the highest
   sample; then check the limit of 4% again.
3. **LONE BAND does not hear under 150 Hz, and says nothing of it.** A mains hum in a recorded bed passes. Smallest fix: name the bound in `limits` and the help;
   better, start at 45 Hz with wider bands.
4. **LONE BAND's stated limit is not its real one.** Readers take 5 dB for the border, and bands of 6.5 dB pass. Smallest fix: lower the limit to about 3 dB and run the
   controls again, or state the real figure.
5. **A score has no draft.** `ridge_b.py <n>` always writes into `set1/M1/r<n>` and replaces what is there, which breaks the brief's rule never to overwrite
   a sound the owner may have heard. Smallest fix: `render.py`'s guard and a draft folder in `score.publish`.
6. **Flag text in a manifest goes stale.** Limits changed after round 1 (BASS ONLY from 15 to 10 dB, CLIPPED from 2 to 3 samples), and nothing noticed. The first
   rendering lacked a flag for `amb.thunder.far.heavier.3` and kept one for `ui.build.2`; `mus.ref.boss` still says "max 2". M1's flags are typed by hand. Smallest fix:
   a command that measures a manifest's files again and lists the differences.
7. **`--wav` builds a site too large to publish and exits with 0.** Smallest fix: exit with 1 when a limit is passed.
8. **PULSE thins a beat that lies across two of its bands.** Only weak beats are lost. Smallest fix: overlapping bands.
9. **The loudest 200 ms is read up to 0.19 dB low on sharp hits.** This matters only against the 0.5 dB allowed between variants. Smallest fix: steps of 1 ms.

The code review's findings were not repeated here. This check agrees with it on overwriting and hand-typed flags in `score.py`, on the meter and on renders that repeat. Its
silent hole at the wrap does not contradict the SEAM HOLE row: the holes planted here were made in beds that have no silence elsewhere.

## After the fix pass

Done on Dec 23, after the checks above and in 37 minutes, by another `claude-opus-5-6`, which wrote the cures and ran the checks itself; the orchestrator
checked the hashes and the records. Nobody has listened to anything for it either.

| Defect | Outcome |
|---|---|
| 1 RINGS | Cured: a strong ring is caught in 5 of 5 (it was 1 of 5) |
| 2 PRESSED | Better, not cured: strong pressing 4 of 6 (1 of 6). It still misses the recorded blast and says nothing where CLIPPED fires |
| 3, 4 LONE BAND | Starts at 45 Hz with a limit of 3.7 dB: a weak lone band 5 of 6 (2 of 6), mains hum 4 of 4 (0 of 4). **Both figures were tuned on this planted set, so for them it is no longer blind**; a clean rain reads 3.4 dB, close under the limit |
| 5 A score has no draft | Cured: a score refuses to write over a round, has a draft folder and `--again`, and its flags are measured |
| 6 Stale flag text | Cured: `sounds.py refresh <manifest.json>...` measures a manifest's files again, keeps a maker's reason for a flag that still stands and lists what came and went. Every record is written by one routine, `tools/records.py` |
| 7 `--wav` exits with 0 | Cured earlier, with the page |
| 8 PULSE between two bands | Cured: bands overlap; a 6 dB tick read 0.9 and reads 5.0; a weak pulse 8 of 8 (7 of 8) |
| 9 The loudest 200 ms, 0.19 dB low | **Left as it is**, and said in the help: finer steps would move the levels every recipe is set to |
| From the code review | New flags CUT SHORT (a sound cut by its own length), SEAM HOLE (silence at a bed's wrap) and CLICK after a wrap; a kind for what is heard every few seconds and one for music played once |

- **The planted set again:** weak faults 137 of 141 (131), strong 140 of 142 (131); together 277 of 283 (262). No new false alarm on the 80 controls.
- **Round 1 did not change:** all 107 files have the hashes taken before the pass, and 37 of 37 drafts render byte for byte as before.
- **Round 1 measured again:** one new flag, LONG on all twelve Mortar blasts (0.83 to 0.89 s against half a second for what is heard every few
  seconds). The brief gives this blast up to 0.9 s, so the flag stands with that reason and with the question for the ear whether two together
  turn to mud. Gone are flags typed by hand on the twins' tunes and ending, which the kind "music played once" does not raise.
- **On 15 recordings the script had not seen,** one new flag: a 50 Hz band in a rain recording that no sound of round 1 is cut from.
- `sounds.py` grew from 984 to 1,038 lines.

## What could not be checked

- How anything sounds, and whether a planted fault or a false alarm can be heard.
- Whether the catch rates hold for sounds unlike these 18; each figure rests on 1 to 8 items.
- E1's ambience and boss recipes, direction B and F1's cuts were not rendered again by this check.
- M2's audio was not measured; only its records in the page were checked.
- The page in a browser: its playing, its blind order and its saving of answers.
- The sources' web pages, and so whether `found.md` quotes them rightly.
