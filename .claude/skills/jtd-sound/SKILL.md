---
name: jtd-sound
description: How jTD's sounds and music are made, measured, judged by the owner and shipped - the round from the order to the owner's verdict and ship.py, what a measurement may say, which kind of sound is made which way, the owner's taste - and how to render what the game would play. Use whenever asked to make, change, measure, compare, judge or ship a sound, an ambience or a piece of music of jTD, to look for a fault in an audio file, or to work on a recipe, a score or the sound catalogue.
---

# Making the sound of jTD

**No agent can hear.** Never write that a sound is good, fits, is pleasant or resembles anything. Two things may be said of a
sound: a figure, with the tool that gave it, or what the owner said of it, as a short note. A measurement can prove a fault; it never
proves that a sound is good, and "no flags" means only that no known fault was found. What a sound was *meant* to be is
said as that: "made from", "meant as".

**Nothing sounds from the machine's speakers.** Start no player, and press no play button on the catalogue's page. An agent
reads numbers and pictures; the owner listens, when they choose to.

Everything lies in `docs/features/sound/`, called `<sound>` here. Read the file the work needs, not all of them:

| File | What it holds |
|---|---|
| `first-set.md` | the brief: the place, the palette, the key, levels and formats, and for every sound what it must say |
| `bosses.md` | the brief of every boss's own sounds: what it is made of, what each of its sounds must say, what tells it from the others |
| `recipes/README.md` | how a recipe is written, rendered and corrected |
| `tools/` | `sounds.py` measures, `catalogue.py` builds the page of the takes, `ship.py` puts kept sounds into the game, `review.py` builds the page of what the game plays, `takes.py` keeps the takes in their own repository, `fights.py` films each boss's fight over its newest takes |
| `review/` | that second page, and `questions.json`: its moments, its doubts and the checks in the running game |
| `ledger.md` | where every file comes from, and its licence |
| `verdicts/*.json` | the owner's ratings, blind comparisons and notes, in short |
| `tool-validation.md` | what the measuring catches and what it misses |
| `../shipped/FEATURE-sound.md` | the owner's answers (Q1 to Q21), and what each round kept and changed |
| `../../plans/shipped/sound/scene.md` | the moment in the game each sound stands for, as built: the table of cues, and "The rest The Storm Ridge can play" |

Commands are for Git Bash, from the root of the worktree. It is `python`, never `python3`.

## Measuring a sound

This needs Python 3.12 and the network once, nothing else: no model, no soundfont, no ffmpeg. If
`docs/features/sound/audition/.venv` does not exist, make it; git ignores `audition/`. If it exists, use it and install nothing into it.

```bash
python -m venv docs/features/sound/audition/.venv
docs/features/sound/audition/.venv/Scripts/python -m pip install -r docs/features/sound/tools/requirements.txt
```

Then, with a sound that the game ships as the example:

```bash
docs/features/sound/audition/.venv/Scripts/python docs/features/sound/tools/sounds.py stats "src/main/resources/sound/tw.sniper.shot.*.wav" kind=few
docs/features/sound/audition/.venv/Scripts/python docs/features/sound/tools/sounds.py readout src/main/resources/sound/tw.sniper.shot.1.wav kind=few
docs/features/sound/audition/.venv/Scripts/python docs/features/sound/tools/sounds.py sheet "src/main/resources/sound/tw.sniper.shot.*.wav" docs/features/sound/audition/sniper-shot.png kind=few
```

`stats` prints a line a file, its flags last, `readout` one sound as a table over time, `sheet` a picture of a family.
For a loop there is also `seam <loop> <out.png>`: the wrap enlarged, the end joined to the start, with its numbers.
The same command with no further word (`... sounds.py`) prints the help, with exit code 1: every figure and flag and what each cannot
tell. `... sounds.py limits` gives every threshold with its reason.
`sheet` and `seam` write a picture where they are told; under `audition/` git does not see it.

**Always pass `kind=` for a file in `src/main/resources/sound`.** The tool takes the kind from a `manifest.json` beside the makers'
files, and a shipped file has none: it would be measured as a sound of unknown kind, without the limits of length and loudness, or as the
wrong one: a loop read as a sound that ends gets CUT HEAD and CUT TAIL, which are no faults of a loop. The kind follows the
sound's row in `first-set.md`, section 5, whose "Heard" column holds **m** many a second, **f** every few seconds, **n** now and
then, **r** rare:

| The sound | `kind=` |
|---|---|
| plays once, heard **m** | `frequent` |
| plays once, heard **f** | `few` |
| plays once, heard **n** or **r** | `rare` |
| `tw.*` or `en.*`, plays once, heard **n** | `few` as well: its level is that class's, and `rare` checks no length, no HARSH or BRIGHT and no timing among variants |
| `ui.*` | `interface` |
| a loop: `amb.*`, any other | `ambience`, `loop` |
| music: a stem that loops; one played once (`mus.twins.intro`, `mus.twins.end`) | `music`, `piece` |
| `<loop>.start`, `<loop>.end` | `any` (faults only; CUT HEAD and CUT TAIL are meant there) |

`amb.thunder.far` plays once in spite of its name and its `.ogg`: `rare`. A flag is a question, not a verdict: `first-set.md` may
allow what it names. A flag left standing gets its reason, in the sound's recipe: `ledger.md` names the recipe of every file. The Ogg encoding can raise
SEAM CLICK at a wrap whose source has none; the source is the take in `audition/set1/`, which only the worktree of the rounds has.

What the tool does not tell, and the rounds needed:

- `seam` takes the loop and the picture alone, no `kind=`.
- It has no figure for one loud event of a loop, a loop's events a second, its slow swing or a lull beside the wrap, none for loops that
  stand together, and none for two files joined in time. Who needs one measures it with a script of their own under `audition/` and says
  how it is taken. PULSE does not see a swell slower than eight rounds a file.
- LONE BAND on a short loop of noise is often no fault of that loop: plain noise of 4 to 7 s raises it, the kernel's "open" space
  colours steady noise at fixed bands (a noisy loop is made with `air=None`), and the model's decoder leaves thin lines under 1.7 kHz too.
- A cure that is only tried goes through `render.py` as well: CUT SHORT and HELD are printed nowhere else.

## Which way a sound is made

- **Natural, realistic sounds: the local model. Game-like ones: code.** Where the first way fails by the owner's ear, the
  other is tried. **Rain is from code** (Q2).
- **Music is a score in text**, played by sampled instruments. A free recording is allowed only under CC0, and none has won a comparison yet.
- When in doubt make both ways for a blind comparison, or two or three versions that differ in one named direction.
- **A new piece of music starts from the owner's references** (Q14), which go into its brief: Braid, both games of Ori, then psychill and
  downtempo electronic music, and the cello above all. What to take
  from each was not said: do not claim to know.

## The round

A round runs only in the worktree that has `<sound>/audition/set1/`: the takes and their manifests lie there and in no commit of the game. Without
it a sound can be measured, and nothing can be shipped. The private repository `jtd-sound` holds every round's takes; `tools/takes.py` says how to
get them back.

1. **The order.** For each sound: its id, what it must *say* in one line, how often it is heard, its longest length, how many
   variants, and by which way. New sounds become rows of `first-set.md`, section 5, or of `bosses.md`, which the catalogue reads. Take the
   moment from the study or the code, and the taste from the verdicts. Say what the sound must tell, not how to build it.
2. **Make.** Draft until the measuring has no open question, then render the round. Always name the round. A sound the owner
   may have heard is never replaced: `--again` is only for a round not yet given to them.

   ```bash
   docs/features/sound/audition/.venv/Scripts/python docs/features/sound/recipes/render.py ui.build             # code: a draft
   docs/features/sound/audition/.venv/Scripts/python docs/features/sound/recipes/render.py ui.build --round 4   # code: round 4; every id that starts so
   (cd docs/features/sound && audition/.venv/Scripts/python -m recipes.M1.ridge_c2 draft)                       # a score; a number for a round
   ```

   The model's command is below. Each file gets its line in `ledger.md`: `render.py` and the model's script write theirs, a score's is
   written by hand.
3. **Measure.** `stats` over the round's folder, `readout` of what is in doubt, `compare <old> <new>` for a changed sound, one
   `sheet` a family. In the round's folders the manifest gives the kind; a `tw.*` or `en.*` sound heard **n** is measured once more with
   `kind=few`. `compare` matches by file name: for a new sound beside its kept relative give it one file and one file. CUT SHORT and HELD
   are printed by `render.py` alone, never by `stats`: read them there (`recipes/README.md` says what they mean).
   `stats` holds a sound to its row's longest length only when told it: `seconds=1.5`.
   A kept relative may play under its class: its `gain_db` in `verdicts/` is not in its file. Make the new sound at its class's level
   and say the relative's gain in the report, for the game's mix.
4. **A blind judge**: a fresh agent that made none of it. It gets the order, the files, `sounds.py` and the recipes as text, never the
   makers' opinion, and takes measurements of its own, since in a trial with planted faults the script alone found 10 of 19
   and an agent with it all 19. It answers for each sound "no fault found", "fix", with the figure and the change, or "for the owner's ear",
   with the question. It also checks that rival takes are fair: equal loudness, and nothing that names the way. Faults go
   back to step 2.
5. **The catalogue.** After a round with a boss's sounds, first `tools/fights.py` (needs ffmpeg with libx264; `--code <checkout>` where the cues are not on `main` yet): the page shows
   the films at the head of each boss's group, and the tool names every new sound that is heard in no fight. Then `docs/features/sound/audition/.venv/Scripts/python docs/features/sound/tools/catalogue.py` (needs ffmpeg) builds
   `<sound>/audition/catalogue/site`; exit code 1 means that something is missing or too large. Update the same private page, whose
   address is at the top of `FEATURE-sound.md`, so that the owner's answers stay. One version of the page holds 512 files, so of the sounds judged in
   earlier rounds the site has only the take that ships. One update takes 256 files and 64 MiB: go in patch mode, in several updates, with `data/`,
   `catalogue.js` and the files that are new, found by comparing the site with the page's own list of files, and name in `remove` those that the site no longer has.
   An older `.ogg` whose bytes differ is the same sound
   encoded anew: leave it. `listen_for` is a question or a
   comparison, never a claim about the sound.
   Then `docs/features/sound/audition/.venv/Scripts/python docs/features/sound/tools/takes.py pack`, a commit in `<sound>/audition/takes` and a push of
   it: the owner wants the takes of every round there. The model's weights and `audition/hf-login.cmd` never go there.
6. **The owner's ear.** They rate each sound keep, change or drop, with a note and a gain. Their time is the scarce part: a sitting is fifteen
   minutes at most. Only their "keep" lets a sound in; silence is not a yes.
7. **The verdicts.** Read the page's store (the collections `ratings`, `comparisons` and `notes`) into `verdicts/<date>.json`, in the shape of the
   file there. A rating, a choice and a gain are copied as they are; **a note is put down in short, never as the owner wrote it**, since the
   repository is public: what is liked, refused or wanted, and nothing that judges no sound. The same holds for recipes, documents and
   commit messages. An answer given elsewhere, such as in a popup, goes under `notes` with where it was given.
8. **Ship.** `docs/features/sound/audition/.venv/Scripts/python docs/features/sound/tools/ship.py` (needs ffmpeg with libvorbis). It is the only way
   into `src/main/resources/sound` (ADR 0054): never copy, encode or edit a file there. It ships the newest kept take of
   each id. What the ratings alone do not say is a row in its `EXCEPTIONS`: a keep given in a popup, one of two kept
   versions, a keep the owner took back. It refuses rather than guesses; read what it names. A sound of the
   newest round that has neither a rating nor a row stops it for all: a row that names the id and the reason and no way leaves that one out. An old file it calls a stray is deleted by hand
   once its take was replaced.

   The owner's gain is not in the file: it is a number of the game's mix. A shipped sound plays only once the game's sound code names it.

## The review: what the game plays, judged by the owner

Two private pages, two questions. The catalogue asks whether a new take is kept. The **review**, <https://claude.ai/artifact/5hYvYtyXS1hS3KucUGMnBb>, holds only what
ships, as the game plays it: moments rendered through the game's own mixer with a list of what sounds at each second, each real play also as a video
of the board, a short video clip of each sound that shows on the board, every shipped
sound at its level in the game, and the checks that only the running game answers.

- **Read it first** when asked to improve or fix the sound: the collections `moments`, `marks`, `sounds`, `checks`, `missing` and `notes` of its store. A
  mark names the moment, the second, the sounds the owner meant (`about`) and what is wrong (`problems`); `gone` means taken back. `gain_db`
  is a wish on top of the level in `CueRules`. `version` says which files and level an answer is about: one with another version than
  `target/sound-review/data` gives today was said of an older sound.
- **What follows:** a level is a number in `CueRules`; a sound that needs an uplift goes through a round, above; a wrong moment is a reader in
  `td.sound.listen`. Copy the answers worked on into `verdicts/<date>-review.json`, their notes in short, as in step 7 above.
- **Build it anew after every change of what is heard**, or the owner judges an old game:

  ```bash
  docs/features/sound/audition/.venv/Scripts/python docs/features/sound/tools/review.py    # two to three minutes; --only <id>,<id> renders those moments, --keep-renders none
  ```

  Exit code 1 names what is missing: a sound that no moment holds gets one in `questions.json`. Its map `changed` says what the game changed since a sound was made; a new take of it goes with that row. Its list `missing` holds what the game
  does in silence: a sound that ships takes its row out. Then update the same page from
  `target/sound-review` in patch mode, with every file that differs. Never rename a moment's or a check's id: the answers hang on it.

## What the owner said, and what followed

All of it is in `verdicts/` and in `FEATURE-sound.md`, "The three rounds, as the owner judged them". What it teaches:

| What the owner said, in short | On | What followed |
|---|---|---|
| not like an electric spark | `sp.thunderstrike` from code: change | made both ways; the model's won blind and was kept |
| wants a shovel in the ground | `ui.build`: change | the owner names a thing: the next take was meant as that thing, won blind and was kept |
| wants it deeper; then: good, but it does not say hit | `tw.sniper.shot`: change, twice | **what a sound says comes before how it sounds.** A new shot was made, and kept 4 dB lower |
| its high zigzag tone is unpleasant | `boss.arrive`: change | the snaps and the noise that ran upward went, a few low flashes took their place; kept |
| two tones only, and shorter | `ui.tier`: change | exactly that |
| wants a sound for each spell, by its lore | `ui.spell.ready`: **keep** | a keep with a note is an order too: eleven sounds took its place |
| only with an enemy inside | `tw.obelisk.field`: keep, 16 dB lower | a note on *when* it plays goes to the game's code, not to the recipe |
| no note | `tw.burst.throw`: drop | made anew, soft and 6 dB under its class; kept |
| in a wave the music disturbs, the rain does not | a busy wave with music | the level's music steps back in a wave |
| no background sound from a boss, its music is enough | `boss.keeper.clock`, a loop while it walks: drop | no loop for a boss that merely walks; one tells of a state or a wind-up |
| one layer is too fast, the rest is very good | the twins' music: keep | one layer was slowed, the rest left alone |

A change alters what the note names and leaves the rest. Most keeps came without a note: do not invent a reason for one.

## What only making new sounds needs

None of it is in git, and none is needed to measure. Each lies under `<sound>/audition/`; if it is there, leave it alone.

- **The soundfont** MuseScore_General 0.2 (MIT) in `soundfonts/MuseScore_General/`, and **FluidSynth** 2.6.4 in `tools/fluidsynth/`: only for
  scores. Their addresses are in `ledger.md`; the exact paths in `recipes/music/sampler.py`.
- **The local model**, Stable Audio 3 Small SFX, from <https://huggingface.co/stabilityai/stable-audio-3-small-sfx>, in `models/sa3-small-sfx/`. The download
  is gated: the owner accepts its licences with their own account, and an agent never does. Its code and the further
  libraries are named at the top of `recipes/L1/local_model.py`. Its outputs carry a licence term of their own, which the script writes into each record.

**The model runs on the slow cores at low priority, and never beside a join or a timed run.** One process has it at a time; another waits for its turn. Without `--round` it makes a draft,
which writes no record and no ledger line. An id is matched by its start, as in `render.py`: `sp.menhir` also runs `sp.menhir.end`.
A render of 3 s takes about 15 s (the first about 30 s) and 3 to 6 GB of memory.

Most of the work is the wording and the seed: draft four or five seeds a wording (`--seeds`), `stats` and one `sheet`, then the
chosen seeds go into the cue. `raw/` keeps every render, so a change of the cut alone (`--cut`) needs no model. The model's
decoder leaves steady thin lines at multiples of 172.27 Hz, which `readout` lists among its tones: they are the model's, not the
sound's, and the script takes them out of a new take. The kept sounds of the first three rounds still have them, as the owner
kept them.

```bash
cmd //c "start /b /wait /low /affinity FF000 docs\features\sound\audition\.venv\Scripts\python.exe -I docs\features\sound\recipes\L1\local_model.py ui.sell --round 4"
```

## How to run the preview

`td.SoundPreview` sends scenes through the game's own mixer and writes `target/sound/<name>.wav`, and `<name>.cues.tsv` with every sound, its time, its source and what came of it. Nothing is heard. Build it from the root of the checkout, in Git Bash, and again after a change of the game or of a script:

```bash
mvn -q compile dependency:build-classpath -Dmdep.outputFile=target/runtime-classpath.txt
mkdir -p target/sound-preview
javac -proc:none -cp "target/classes;$(cat target/runtime-classpath.txt)" -d target/sound-preview .claude/skills/jtd-sound/td/*.java .claude/skills/jtd-sound/td/scripts/*.java
CP="target/classes;target/sound-preview;$(cat target/runtime-classpath.txt)"
```

Then, in the same shell (`CP` is gone in the next one):

```bash
java -cp "$CP" td.SoundPreview scene=SixWaves
java -cp "$CP" td.SoundPreview scene=PlayerActs
java -cp "$CP" td.SoundPreview scene=TwinsCountRunsOut
java -cp "$CP" td.SoundPreview play
java -cp "$CP" td.SoundPreview play round=10 rounds=3 speed=superfast tier=2 name=late
java -Djtd.sound.folder=target/sound/tried -cp "$CP" td.SoundPreview scene=TakeReloaded
java -cp "$CP" td.SoundPreview play round=1 rounds=2 line
```

- **A script** is a class in `td/scripts/`, named by `scene=`: it says what each moment's scene holds. Copy one of those there; it needs no entry anywhere. Its first scene counts as heard already, as after a game was loaded, so begin with one that has a place and holds nothing (`SoundScene.silent` counts as no scene).
- **`scene=PlayerActs`** is a script that is a play, not scenes built by hand: a real play of the player's acts (building, buying, tiers, selling, refused casts, ready spells), which prints each act with its time, to be read beside the list.
- **`scene=MenuIntoLevels`** goes from the menu into a level and back, once for each level that has music and once for one that has none: the change of music into every level that has some.
  A level's new music is given to the owner with this change, as a clip.
- **The twins' fight** is four real plays of their round with nobody else in it, each twin brought down at a set moment: `TwinsFallInTime`, `TwinsCountRunsOut`, `TwinsCountIsHeld` and `TwinsAtSuperFast`. Each prints what the scenes say of the fight with its time, to be read beside the list. A fifth is a class of a few lines over `td/PlayedTwins.java`.
- **Sounds a real play seldom reaches** have plays of their own, each a few lines over the towers it plays: `UpgradesAtWork` (`td/PlayedUpgrades.java`: the Sniper's, the Burst's and the Scorcher's upgrades and the enemies' casts), `EaglesAtTheExit`, `SpellsOfTheStones` (`td/PlayedTowers.java`: the Aerie, the Obelisk, the Mortar and the ground), `TowersOneByOne` (each tower alone, for its shot, landing and burst), `ThunderstrikeOnAPack`, `RunesAndAuras` (runes, tar, breaking shields, auras), `StoppedTowers` (`td/PlayedStops.java`), `BossBreaksAndFalls`, `SpellsOfTheRift` and `SpellsAsTheWaveEnds`, which casts every tower spell on its wave's last tick. `EaglesAtSuperFast`, `StoppedAtSuperFast` and `SpellsAsTheWaveEndsAtSuperFast` are the same at super fast, where a mark kept too short is missed between two pulses.
- **A boss by its own sounds** has a script over `td/PlayedBoss.java`, which wears it down, lays effects on it and fells it at set times and prints how its fight stands: `KeeperTurnsTheHour`, `VigilKeepsWatch`, `RegrowthThrowsItsTails`, `ImmaculateIsSoiled`, `WinterWalksIn`, `CalderaOpensAndShuts`, `LandslideComesApart`, `UntouchableIsTouched`, `WardenSealsHerself`, `ColossusOpensItsDoor` (the Molten Core with it), `MonolithGoesHome`, `TalosThrowsItsShell`, `MinotaurRunsAtTheWalls`, `HauntingLeavesItsMist`, `PilgrimageRingsItsBell`, `LastLapChasesItsShadow`, `GrandmasterMovesHisPieces`, `BlackoutTakesTheLight`, `CitadelIsBreached`.
- **A boss's music before the game can play it** is laid under a real fight outside the game: `KeeperUnderFire` is his fight with towers firing, and `recipes/M3/keeper_in_his_fight.py` mixes the music of `keeper.py` under it, running backward while time turns back. His is in the game now, and its render by `KeeperUnderFire` is that mix.
- **A real play** takes `round=` (1), `rounds=` (2), `speed=normal|fast|superfast`, the towers' `tier=` (the highest) and `pick=<node id>,<node id>`. `name=` names the files: a plain name, not a path.
- **With `film`** it also writes `<name>.film.mp4`, the board at each moment, silent and in time with the WAV (needs ffmpeg with libx264). Only a real play has one: scenes built by hand have no board.
- **With `line`**, for a script or a play, it runs in its own time through the game's sound thread and opens the machine's audio
  line; it writes the list alone and prints each block that came late. Two things keep it unheard: the desk gets a master gain of zero, and the tool refuses to hand on a block that is not all zeros. Never weaken either. It ends with an error where the sound ends before the script, or where a sound cannot be loaded.
- **To try a take in the game's mix**, lay it as `<sound>.1.wav` in a folder and name that folder with `-Djtd.sound.folder=`. It takes the place of all the game's takes of that sound.
- **Look at the render** with `sounds.py`, as at any WAV. Its flags are made for one sound: silence in front and behind is no fault here.
- **A loop in the list** has a line as it begins, as it comes back before it has faded, and as it ends; its start and its end have lines of their own, under the names of their files. One that finds no voice says so once, however long it waits.
- **The music in the list** has a line as it goes over to another state, named `mus.<state>` (`mus.calm`, `mus.back`, `mus.silent`, `mus.leaves` as the menu is left for a level with music; in a fight `mus.intro`, `mus.stands`, `mus.held`, `mus.counts`, `mus.harder`, `mus.hardest`, `mus.turns.harder`, `mus.turns.hardest`, `mus.fight.over`), at the frame of the change. Each stem has lines like a loop's, under the name of its file (`mus.ridge.bed`); one that only gets louder or softer has none, and one that plays once has none as it comes to its end.
- `not loaded` in the list is a sound that plays once and whose file could not be read (the log above says why), or whose sample a script holds back. A loop without its file, or a start or an end without one, has no line.
