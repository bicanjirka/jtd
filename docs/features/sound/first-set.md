# The first set: The Storm Ridge

The brief for everyone who makes a sound of the first set, and the scope the owner hears first. One whole
level: its ambience, its music in layers, its boss fight, its big moments and the common effects with
variants. The owner listens to all of it in the catalogue and gives feedback in rounds; nothing here is
final until the owner keeps it.

## 1. Rules for every maker

- **You cannot hear. The owner can.** Never say or imply that a sound is good, fits, or sounds like anything:
  say what you made, what you measured (`tools/sounds.py`) and what the owner should listen for. A claim about
  a sound names its source: a number, a picture, or the owner's word.
- **One world.** Every sound of the set lives in section 3's palette. One fake or foreign element spoils a set.
- **Small for the common, large for the rare.** What plays many times a second is short, soft and quiet; only
  what is rare may be long and loud. The table's "heard" column sets it.
- **When unsure, make two or three versions that differ in one direction** (heavier, brighter, shorter), never
  three takes of one idea, and say in one line what differs.
- **Never overwrite a sound the owner may have heard.** A round renders into its own folder
  (`audition/set1/<package>/r<round>/`). Rendered audio is never committed.
- **The source of a sound is text** and is kept: a recipe or a score under `recipes/<package>/`, from which the
  same file renders again (fixed seeds). A sound taken from outside is kept by its ledger line instead.
- **Every effect comes from one kernel**, `recipes/kernel.py`: its generators, its one shared space, its
  levelling and its way of making variants are what makes the set one family. A recipe that needs more asks
  for it there; it does not bring its own.
- **`ledger.md` gets a line for every file from the first one on**: file, source (recipe path or URL), licence,
  author. Only CC0 and CC-BY sources and code written here; nothing whose terms forbid a public repository.
- Each package writes `manifest.json` beside its renders (section 7). Run no git command that writes.

## 2. The place

A ridge in the rain. A long blue road hooks back on itself; a short yellow lane cuts across it twice; pale
stars lie where they cross. The enemies are small, cute beings with faces, never gory: Rainclouds (slow; one
bursts into Raindrops as it dies), Raindrops (tiny and quick), Gales (a wind spirit that shoves those beside
it forward every four seconds), and the game's common walkers, knights and ghosts.

The level ends with **the storm's twins**: the Thunder, slow and heavy, whose rumble jams the towers near it
and who, badly hurt, blinds them with a Thunderclap; and the Lightning, quick, sprinting after every dodge.
Their Bond is the fight: **as one falls the game stands still, the board goes black and the rain stops.** If
the other still stands ten seconds later, it calls the fallen one back, reborn, quicker or louder, and the
rain returns over a dark board. Both must fall within ten seconds. As the fight ends the game stands still
once more.

Between waves the player builds in calm: towers sleep, and wake in a ripple as a wave starts.

## 3. The palette

- **Open air, wet stone, no room.** No hall or room reverb on effects: outdoors a sound has a short dark
  slap and air at most. Thunder alone has a long dark tail. Lows stay in the centre, only highs are spread.
- **Rain and wind are the bed, thunder lies on top**, and all three stay darker and quieter than the effects.
  Rain (after a recorded reference): brightest at 2 to 4 kHz, its body from 60 Hz to 1 kHz only 4 to 6 dB
  under, little above 10 kHz. Wind: flat from 125 Hz to 2 kHz, a gust grows brighter and not only louder, no
  faint howl. Distant thunder: nearly all under 120 Hz, irregular bumps over ten seconds and more, no
  separate crack. Nothing in a bed moves on a regular cycle: random targets and random holds, never a sine.
- **Thunder means one thing at a time.** Before the twins come, thunder is weather, far and soft. While they
  live the weather's thunder is silent: every thunder the player then hears is the boss's.
- **What is heavy must survive a laptop's speakers**, which play little under 150 Hz: thunder, blasts and the
  slow twin's drums carry a part above that, quieter than the low one. The owner checks both on speakers and
  on headphones.
- **Effects are few clean layers**: a transient (2 to 20 ms), a body (50 to 400 ms), sometimes a low part for
  weight and a short tail. What is heavy is not pitched: long ringing partials read as a bell.
- **One key: D.** The level's music is in D Dorian at 90 BPM, the twins' in D minor at 120 BPM (both give
  whole samples a beat at 44.1 kHz). Signals, stingers and pitched interface sounds take their notes from D
  Dorian, so nothing clashes with the music under it. Unpitched sounds stay unpitched.
- **Two directions for the level's music**, for the owner to pick by ear; both must carry an epic boss fight:
  **B, a small patterned ensemble** (plucked and mallet patterns like rain on stone, soft pads, little
  percussion) and **C, a hybrid score** (low strings, horns, drums and a synthesizer pulse).

## 4. Format and levels

- Masters: WAV, 44.1 kHz, 16 bit. Effects, signals and interface sounds mono; ambience and music stereo.
  A recipe or a score holds the sample rate as one named value: the rate the game plays at is decided later,
  with its playback, and a set must then render again at that rate by one edit.
- A loop is seamless by construction, its tail already mixed into its start. Stems of one music set share
  tempo, key, length in samples and loop points, and each subset the game can play sounds finished: check the
  thinnest one.
- Levels are a starting proposal that the owner's gain sliders overrule. One-shots by their loudest 200 ms
  (K-weighted): interface about -27 LUFS, shots and hits -24, deaths -22, signals -20, blasts and big moments
  -16. Loops by integrated loudness: ambience -30, the level's music -22 with all stems, the twins' -18. True
  peak at most -1 dB. A rumble levelled by LUFS comes out too strong: level thunder by its peak instead.
- Variants of one sound lie within 0.5 dB of each other and differ by more than pitch alone.

## 5. The sounds

"Heard": **m** many a second, **f** every few seconds, **n** now and then, **r** rare. "Var" is the number
of variants. Ids are stable; a version is its round folder.

### Package E1: ambience, signals and the boss's moments (made from code)

| Id | What it must say | Heard | Kind | Var |
|---|---|---|---|---|
| `amb.rain` | Steady rain on rock; the level's bed | always | loop, 20 s | 1 |
| `amb.wind` | Wind over a ridge, gusts that come and go | always | loop, 30 s | 1 |
| `amb.thunder.far` | Distant thunder rolling away; laid over the bed at random, never while the twins live | r | one-shot, 8 to 14 s | 4 |
| `sig.wave.start` | A wave begins, the towers wake: a short rising call | r | one-shot, about 1 s | 2 |
| `sig.wave.clear` | The wave is over, the board settles: the call answered, falling | r | one-shot, about 1 s | 1 |
| `sig.bonus` | The round's bonus pays: small and bright | r | one-shot, under 0.5 s | 1 |
| `sig.life.lost` | An enemy got through and a life is gone: low, dull, unmistakable, never harsh | n | one-shot, under 0.8 s | 3 |
| `sig.life.last` | One life is left: a warning heard once | r | one-shot, about 1.5 s | 1 |
| `sig.victory` | The level is won: a cadence that resolves in D | r | one-shot, 4 to 6 s | 1 |
| `sig.defeat` | The level is lost: a short fall that does not resolve | r | one-shot, 3 to 4 s | 1 |
| `boss.arrive` | The twins enter and the board darkens: a low swell under a bright crackle | r | one-shot, 3 to 4 s | 1 |
| `boss.thunder.rumble` | The Thunder's rumble jams the towers near it: a low growl under everything | while it lasts | loop, 8 s | 1 |
| `boss.thunder.clap` | The Thunderclap that blinds the towers: one huge near clap, the level's loudest sound | r | one-shot, 4 to 6 s | 1 |
| `boss.lightning.sprint` | The Lightning sprints after a dodge: a quick zip and crackle | f | one-shot, under 0.5 s | 3 |
| `boss.twin.falls` | One twin falls: a hit, then everything is gone; the rain has stopped | r | one-shot, 2.5 s, ending in near silence | 1 |
| `boss.bond.count` | The standing twin counts ten seconds toward calling the other back: one pulse on D for each second counted, each a step tighter than the last, the same whichever way they end. The game plays one a counted second, since a Freeze or a Silence on the twin holds its count | r | ten one-shots played in order, each under 0.6 s | 10, in order |
| `boss.reborn` | The fallen twin is called back, stronger: a swell drawn backwards into a strike | r | one-shot, 2 to 3 s | 1 |
| `boss.end` | Both are down, the storm breaks: thunder rolling off, the rain thinning | r | one-shot, 4 s | 1 |

### Package E2: towers, enemies and the player's actions (made from code)

| Id | What it must say | Heard | Kind | Var |
|---|---|---|---|---|
| `tw.sniper.shot` | One aimed shot: a dry crack and a short air tail | f | one-shot, under 0.4 s | 4 |
| `tw.burst.throw` | A stone thrown: a short whoosh | m | one-shot, under 0.2 s | 4 |
| `tw.burst.splash` | The stone bursts on the ground: stony, small | m | one-shot, under 0.25 s | 5 |
| `tw.mortar.launch` | A shell leaves the tube: a hollow thump | f | one-shot, under 0.3 s | 3 |
| `tw.mortar.blast` | The shell lands: a low blast with falling debris; the towers' heaviest sound | f | one-shot, under 0.9 s | 4 |
| `tw.scorcher.flame` | A flamethrower's stream, with its lighting and its dying away | while it fires | loop, 4 s, with a start and an end | 1 |
| `tw.aerie.launch` | A small homing missile leaves its nest: a hiss | m | one-shot, under 0.25 s | 4 |
| `tw.aerie.hit` | The missile hits: a small pop | m | one-shot, under 0.2 s | 4 |
| `tw.obelisk.field` | A magic field that hurts what stands in it: a low hum, barely there | while enemies are in it | loop, 6 s | 1 |
| `sp.thunderstrike` | A tower's spell: lightning onto one enemy, a near crack with its boom | n | one-shot, under 1.5 s | 3 |
| `sp.lightfall` | The Beacon throws its light onto a place: a bright bloom | r | one-shot, about 1.2 s | 2 |
| `en.death.small` | A small enemy is gone: a soft puff, never gory | m | one-shot, under 0.2 s | 5 |
| `en.death.big` | A strong enemy is gone: fuller, with a little weight | f | one-shot, under 0.5 s | 3 |
| `en.raincloud.burst` | A Raincloud bursts into drops: a wet burst and a patter | f | one-shot, under 0.6 s | 3 |
| `en.raindrop.death` | A Raindrop is gone: a tiny plip | m | one-shot, under 0.15 s | 4 |
| `en.gale.gust` | A Gale shoves its neighbours forward: a short gust | f | one-shot, under 0.5 s | 3 |
| `ui.build` | A tower is placed: a soft thunk on wet stone | n | one-shot, under 0.3 s | 3 |
| `ui.upgrade` | An upgrade is bought: the thunk and a small rise | n | one-shot, under 0.4 s | 3 |
| `ui.tier` | A tower opens a new tier: a brighter rise, rarer and larger than an upgrade | r | one-shot, under 0.8 s | 1 |
| `ui.sell` | A tower is sold: the rise turned downward | n | one-shot, under 0.4 s | 2 |
| `ui.refuse` | Not enough money: a short dull double tap, never an alarm | n | one-shot, under 0.25 s | 2 |
| `ui.spell.ready` | A spell is ready to cast: a soft chime on D | n | one-shot, under 0.5 s | 1 |
| `ui.click` | A button: the smallest sound of the set | n | one-shot, under 0.08 s | 2 |

Silent on purpose in this set: damage over time, a status put on or worn off, a heal, an enemy's steps, the
money of a kill, hover, selection.

### Packages M1 and M2: the music (written as text, rendered)

A score is a script that writes every note; a renderer turns it into stems. A plan comes before the notes:
the piece's identity, where its high point is and by what means, what each section commits to.

| Set | Stem | What it carries | When the game plays it |
|---|---|---|---|
| `mus.ridge.B` and `mus.ridge.C`, 32 bars at 90 BPM (85.3 s), D Dorian | `bed` | Harmony and a slow pulse; sounds finished alone | building, between waves |
| | `pulse` | Rhythm and motion | a wave runs: `bed` + `pulse` |
| | `danger` | Urgency: a higher voice, a drum | late rounds, lives being lost: all three |
| `mus.twins`, D minor at 120 BPM | `intro` | 4 bars that take over from the level's music | the twins' round begins |
| | `base` | 16 bars: harmony, pulse and drums; finished alone | the whole fight |
| | `thunder` | The Thunder's voice: low, slow, heavy (16 bars) | while the Thunder stands |
| | `lightning` | The Lightning's voice: high, quick, bright (16 bars) | while the Lightning stands |
| | `hold` | Near silence: one held tone, a loop of 8 bars with no pulse; no rain, no drums | a twin has fallen, the game stands still, then the count |
| | `fury` | A layer that makes everything larger: the reborn twin is stronger (16 bars) | after a rebirth, with its twin's voice back |
| | `end` | The cadence that resolves the fight | both down |

The two voices interlock over one rhythm, so that the player hears a twin's part fall away as it falls and
return as it is reborn. The ten seconds have no fixed length (a Freeze or a Silence on the standing twin
holds its count), so `hold` is a loop with no pulse of its own and the other stems run on under it, unheard:
a rebirth or the end can come at any moment, `boss.reborn` or `end` covers the join and the layers fade
back in. Nothing in `hold` tells which way they will end. One motif of four to eight notes is stated in the level's music and comes back,
inverted or broken, in the twins': it is written down in the score, for the other levels to restate later.

### Later packages of this set

Where the way of making a sound is in doubt, the same cue comes by another way for a blind comparison:
thunder, rain, the mortar's blast and one piece of music, **found** in CC0 banks and edited (package F1)
and **made by a small open model** run locally (package L1).

## 6. What the catalogue must let the owner do

Hear every sound and every variant; hear a frequent sound eight times in a row with random variants, as the
game would play it; loop a loop and hear its join; start a music set and switch its states (building, wave,
danger; the twins' fight from its intro through a fall, the ten seconds, a rebirth and the end); lay
ambience, music and effects over each other with a volume each; play a busy wave; compare the same cue made
by two ways without knowing which is which; set a level and write a verdict (keep, change, drop) and a note
for each sound.

A sitting is fifteen minutes at most, at one loudness. The first is the busy wave and the music's two
directions, the next ones the effects by category: the page opens on what is new and shows what is left.

## 7. `manifest.json`

One file per package, `audition/set1/<package>/manifest.json`, holding the records of all its rounds: one
array, a record per line, `files` relative to the package's folder.

```json
{"id": "tw.burst.splash", "package": "E2", "round": 1, "category": "tower", "heard": "m", "kind": "one-shot",
 "way": "code", "files": ["r1/tw.burst.splash.1.wav", "r1/tw.burst.splash.2.wav"], "seconds": 0.21,
 "level": -24.1, "source": "recipes/E2/towers.py", "licence": "Apache-2.0", "author": "jTD",
 "listen_for": "the stony burst against the splash of tw.mortar.blast", "flags": []}
```

A music stem adds `"set"`, `"stem"`, `"bars"`, `"bpm"` and `"key"`. `level` is what `sounds.py` measured,
`flags` what it raised and the maker left standing, each with a reason. `listen_for` is one line for the
owner: what to compare and what to listen for.
