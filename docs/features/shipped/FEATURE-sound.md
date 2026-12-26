# Feature Request: Sound

> **Status: built, 2026-12-24.** The owner has heard the rounds in the catalogue, kept every sound of the first set and all 46 that follow, all of which the game plays, and answered every question.
> This request says what was wanted, what was true before and what was decided; its figures are those of the day it was written. How it
> was built, and the figures as built, are in the plan, [`docs/plans/shipped/sound.md`](../../plans/shipped/sound.md). Nobody has yet heard a whole level in the running game: that is the owner's last listening, and
> the review page, <https://claude.ai/artifact/5hYvYtyXS1hS3KucUGMnBb>, plays what the game plays and takes the answers.

## Where we are

- ✅ **Rounds 1, 2 and 3 are heard.** The owner listened to all of them in the catalogue, a private page:
  <https://claude.ai/artifact/HynTrHwA1pJZKQqzZYSERy>. The verdicts were read back from its store and lie in the repository since
  (`verdicts/2026-12-23.json`). What was kept, changed and dropped stands below.
- ✅ **Every question is answered**, those that a review of the plan raised too. The answers are under "The sixteen questions, answered". What is still left to the ear
  is listed after them.
- ✅ **All 56 sounds of the first set are kept**, and with them the music of the level and of the twins.
- **In the first pilot every tower has a shooting sound and a hitting sound**, all treated alike, as the owner asks. The table is under
  "What the player hears".
- **The kept audio is in git** (`src/main/resources/sound`, 254 files, 21 MiB), put there by `ship.py` alone. Every take, kept or not, still lies in one ignored folder of one working copy.
- **What sound costs the codebase**, by the plan's count and estimate (`docs/plans/shipped/sound.md`, "Counts and sizes"):

  | | The first 56 sounds | All 102 that are built for The Storm Ridge |
  |---|---|---|
  | Changed in today's code | 33 files, about 260 lines; 5 of the files and about 52 lines among the towers, one record of a level's result; the game's rules read none of it | 39 files, about 285 lines |
  | New code | 82 types, about 6,800 lines, and 2,450 lines of tests | about 6,400 lines |
  | Audio files in the repository | 15.2 MiB in 152 files (measured) | about 25 to 27 MiB |
  | Memory, once a level with all its music has been played | 80 MB (counted); two more threads | about 126 to 149 MB |

  An earlier estimate said 46 types and 2,300 lines. It was made from a rough size a type; this one adds up each type.
- **The three largest unknowns:** how the sounds work together in the running game, since they were heard only in the catalogue; the
  delay from a click to the ear, which is unmeasured; and the design itself, which was unbuilt when this was written: it is built now, and tried on Windows alone.

Mark: ✅ settled. A path that starts with `study/` or `reports/`, or a bare name such as `sound-map.md`, is under
`docs/features/sound/`. Of these the study notes (`study/`), the reviews, the research notes and the research's journal were
taken out of the repository once sound was built: they lie in the memory archive `archive/sound-session-2026-12/research/`. "The report" is `reports/Game sound design for jTD.md`.

### What the owner must still do

| What | What it opens |
|---|---|
| Play the game between the plan's phases and listen: first, whether a click sounds late | the next phase, and the numbers tuned by ear |
| Judge the sounds of the rest of the level, as their rounds are made | those sounds; none is shipped without a "keep" |

The local model is set up: its licences are accepted, and it made part of all three rounds. A Freesound key exists too, though no recording from
there is needed now (Q12).

### The three rounds, as the owner judged them

The words in quotes are the owner's. Nothing else is claimed about how a sound is.

**The blind comparisons.** Round 1 (code, a recording, the local model): the model won the far thunder and the clap, code won the wind and
the Mortar's blast, and in the rain the owner heard no difference. No recording won anywhere. Round 2 (code, the local model): the model
won the Thunderstrike, code won the building sound. Round 3: for the sale the owner chose code. For the Aerie's hit code was picked while the two were blind, and the local
model's version once the page had named them; that one has the "keep".

| Verdict | From code | From the local model | Music and try-outs |
|---|---|---|---|
| **Kept, the take of round 1** | rain (`amb.rain`, by Q2), wind (`amb.wind`), the Mortar's blast in its heavier take (`tw.mortar.blast`), a small death (`en.death.small`), a life lost (`sig.life.lost`), a wave's start (`sig.wave.start`), a twin's fall (`boss.twin.falls`), the count (`boss.bond.count`), the rebirth (`boss.reborn`) | far thunder (`amb.thunder.far`), the clap (`boss.thunder.clap`), the Thunder's rumble (`boss.thunder.rumble`), a big death (`en.death.big`), victory (`sig.victory`), an upgrade (`ui.upgrade`) | the twins' fight, all layers but `fury`; their tunes 1, 2 and 4 (the fight is built on 2); the level's music B ("good"), which is not the choice; the dulled pause; music that grows as health falls ("almost cannot be heard, but ... very nice touch") |
| **Kept, the take of round 2** | the Lightning's sprint (`boss.lightning.sprint`), a Gale's gust (`en.gale.gust`), the bonus (`sig.bonus`), a wave cleared (`sig.wave.clear`), the last life (`sig.life.last`), defeat (`sig.defeat`), Lightfall (`sp.lightfall`), the Burst's splash (`tw.burst.splash`), the Mortar's launch (`tw.mortar.launch`), building (`ui.build`), a refusal (`ui.refuse`) | the Thunderstrike (`sp.thunderstrike`), the twins' end (`boss.end`, with rain from code under it), a Raindrop's death (`en.raindrop.death`), the flame with its start and end (`tw.scorcher.flame`, set 2 dB lower) | the level's music C, its new `bed`; the twins' `fury`, its fast figure at half speed ("it is fine now"); the level's music in calm moments, in its quiet form |
| **Kept, with a note on when it plays** (round 2) | the Obelisk's field (`tw.obelisk.field`, set 16 dB lower): "only if an enemy is inside" | the Aerie's launch (`tw.aerie.launch`): "should play only on release, not on every missile leaving". For the first pilot the owner has since asked for it on every missile (below) | - |
| **Kept, the take of round 3** | the next two tables | the Raincloud's burst, the Aerie's hit | - |
| **To change later** | - | - | time turned back (Q18), with The Last Hour |
| **Dropped** | round 1's throw of the Burst (`tw.burst.throw`). The one of round 3 is kept | - | the slowed pause |

**Round 3: everything is kept, the Sniper's shot 4 dB lower.** The owner gave verdicts and no notes. "What was made" is what the recipes hold; nothing else is claimed about how any of it sounds.

| Changed | The owner's words on round 2 | What was made |
|---|---|---|
| `boss.arrive` | "high pitch zigg sound in it is unpleasant" | the snaps and the noise that ran upward are gone; the quick twin is a few low flashes. From code |
| `en.raincloud.burst` | said in Czech; in English: the high wet sound is good, the part that sounds like a pebble falling on an empty tin can does not belong | new takes from the local model, with a soft swell from code |
| `tw.aerie.hit` | "should sound more freezing and magical, arcane, mysterious - find the sound description of WoW mage's frostbolt" | packed snow, a muffled thump and a glimmer. The local model's version, with a layer from code |
| `tw.mortar.nuke` | "0.2s of complete silence before it blasts, the moment of peace before armageddon ... and add stronger beginning inspired by real nuke blast" | 0.2 seconds of silence at the head of the file, then a new beginning. From code |
| `tw.sniper.shot` | "good sound of non-crit hit on armored or plated enemy ... but it does not evoke hit" | a new shot: a crack, then a deep weight. From code; the owner set it 4 dB lower |
| `ui.sell` | "deeper sound, cash back sound, coins in the sack" | coins that drop into a sack. From code |
| `ui.tier` | "just two tones, shorter" | two tones, 0.42 seconds instead of 0.8. From code |

| New, all from code | Why |
|---|---|
| eleven ready sounds, `ui.spell.ready.<spell>`: one chime for all, each with an echo of its own spell. The Storm Cloud's was kept in a question after the round | "different sound per spell, based on the spell lore" |
| the Burst's throw, soft and 6 dB under its class (`tw.burst.throw`), and the Stormcaller's and the Hexer's variants of it | the first pilot's rule, below |
| the Stormcaller's hit (`tw.burst.arc`), the Hexer's hit (`tw.burst.soul`) and the Sniper's hit (`tw.sniper.hit`) | the same |

- **The two pairs were not purely one way against the other:** the local model's versions of the Aerie's hit and of the sale carry a layer
  from code.

**The owner's rule for the first pilot:** "so for testing and first round, add the aerie sound on every release, this adjustments can be done
later - the first pilot will be same for all towers, shooting sound, hitting sound (than means add back burst, hexer and stormcaller hit)".
And then: "every release means every missile leaving the tower, not the ability".

- **On music in a busy wave** (round 1): "music is too disturbing during the level play, rain is ok ... Music none feels best. Music C is second best."
- **On everything:** "i love violoncello."
- **The saved mix** of the try-out of a busy wave, ambience and effects 30 dB under the music, was "just listening". The game starts from the levels each sound was made at.
- **Not rated:** the two other ways for the level's music to give way, slowing down and stopping. The quiet one was chosen.

### The bosses, asked for after the first set

Asked for by the owner on 2026-12-25: an entrance, phases, moments and effects of its own for each boss, by its lore, as the twins have
them. It had no request of its own. Rounds 8 and 9 made a family of sounds for each of the 20 bosses, all kept but one:

| Where | What it says |
|---|---|
| `docs/features/sound/bosses.md` | the brief: what each boss is made of, what each of its sounds must say, what tells it from the others |
| `docs/plans/shipped/sound/scene.md`, "Round 8" | how it is built: what the game reads for each sound |
| `docs/features/sound/verdicts/2026-12-26.json` | the owner's ratings and notes |

**Dropped, and why:** the Keeper's clock, since the owner wants no background sound from a boss beside its music.
The same day Scorched Earth went silent, while Napalm keeps its burning ground.

### The rounds

| Step | Who | What happens |
|---|---|---|
| 1 | the owner | gives a verdict on each sound of the round |
| 2 | the makers | change what was asked and make the next sounds; what was heard before is kept beside the new take |
| 3 | a judge that made none of them and cannot hear | screens the new takes by measurement, and faults go back |
| 4 | the owner | listens again |

**Round 3 made** 24 sounds, two of them in two versions:
- the seven changes;
- eleven sounds for a spell that is ready, one for each spell that can be cast on The Storm Ridge (Q16 names them);
- six for the towers' shots and hits: three throws of the Burst, and the hits of the Stormcaller, the Hexer and the Sniper.

**Made since:** the level's other 46 sounds, the last five of them in round 6. **Still to make:** the ambience at full length, since the rain is a loop of 20 seconds and the
wind one of 30, where the brief asks for 45 to 90. The brief also asks for boss loops of a minute and more, and the twins' are 32 seconds.
The level's music has its full length, 128 seconds.

**The owner's listening for the whole game** is 3 to 9 hours by the report's estimate, at two to three rounds a sound.

## Summary

The game gets sound: music, ambience and effects. The player hears what they did, what they must not miss, and the place
they are in. Each level has ambience that belongs to it, and music that is near in calm moments and steps far back in a wave. Boss fights have
music that follows them. A full wave is meant to stay readable by ear, so most small things are quiet, varied and limited; whether it does is heard in the game. The first full set is made for
The Storm Ridge.

## Current state (what exists today)

The facts of the code, with file and line, are in the notes under `study/`. These bear on the questions:

- **The game is silent**, and holds no audio code, library or file. Its art is drawn by code, and no picture or sound lies outside
  the documents. A player builds it with JDK 25 and Maven alone.
- **Little is announced.** Most of what is seen is state that each frame looks at again, and most sounds can be read from that state
  without a change to the game (`study/cue_sources.md`, `study/cue_sources_rest.md`).
- **Speeds:** fast is 3.33 times normal, super fast 16.7 times.
- **A pause** stops the simulation, but building, buying and selling go on. **A standstill** is a boss holding the game still for
  1.2 to 4.8 seconds of real time, whatever the speed.
- **The Storm Ridge** shows rain as a pattern of its ground. Wind and thunder do not exist in the game.
- **The twins' fight** turns on falls, never on health. As one twin falls the game stands still once, the board goes black and the
  rain stops. The other then counts ten seconds of game time, which are 3 at fast and 0.6 at super fast. If it still stands at
  the end, it calls the fallen one back, once a fight.
- **Settings:** a file keeps two choices, damage numbers and board readouts. There is no settings menu and no slider; the interface has three kinds of control.
- **The window:** the game plays on when it loses focus. In the level menu no game loop runs.
- **Lives:** the levels start with 3 to 5. The game has no notion of "few lives left".

**What this job has made, outside the game's code**

- **The sound map** (`sound-map.md`): every happening, with a sound or a reason for silence. It counts **156 distinct sounds** for
  the whole game, variants and music apart, and 94 for The Storm Ridge. The code shows that this level can play **90** of them. The map is older than round 2,
  and than the owner's rule for the first pilot, which change what is built: 102 sounds (Q16).
- **The brief of the first set** (`first-set.md`): 41 sounds at first, with round 3's added since; the level's music in two directions, the twins' music in layers.
- **Round 1, the pilot:** 22 sounds. 16 are from code in 61 files, five of them also from free recordings. The local model made 11 in 33
  files: the same five again, and six that are new.
- **Round 1's music:** the level's in two directions, eight tunes for the twins, and one full fight in seven layers.
- **Round 2:** 24 sounds, five of them made anew and 19 new; the flame's start and end; the level's music C round a solo cello; the twins'
  `fury`; and a try-out of music in calm moments.
- **Round 3:** 24 sounds, seven of them made anew and 17 new. It has no new music.
- **The tools:** the scripts that make and measure sounds, and the catalogue, a private page.

### What was checked, and what came out

| Check | Result |
|---|---|
| **Round 1, judged** by an agent that made none of it (`audition/set1/judge-r1.md`) | Of 38 rows, 21 passed, 9 were to be fixed and 8 were left to the owner's ear. "Passed" means that no fault was found. |
| **The nine fixes, measured again** | Seven are cured. Two recordings, the wind and the far thunder, were cut once more after that, and nobody measured them again but their maker. The recorded far thunder's three takes still end with the help of a fade: no stretch of the recording dies away by itself in time. |
| **The measuring and rendering scripts, reviewed** by an agent that did not write them | No file made so far is wrong because of a defect. Faults were shown that the scripts would let through, among them a sound cut short by its own length and a loop with silence at its wrap. |
| **The catalogue page, reviewed** the same way | Defects that would have saved a verdict under the wrong name, or matched a blind pair unfairly. They were repaired before the link was given. |
| **What a judge that cannot hear catches**: 19 planted faults | The script alone found 10, among them all 8 technical ones. An agent with the script and its own measurements found all 19, in a trial that was not fully blind. |
| **The tools, checked from outside** (`tool-validation.md`) | On the 30 files of a second and longer the meter agrees with ffmpeg within 0.02 dB of loudness; true peaks agree within 0.06 dB. Shorter sounds are levelled by their loudest 200 ms, for which ffmpeg has no figure: that one was only computed a second time, by our own means, and came out within 0.19 dB. Renders repeat byte for byte (37 of 37 effects, the three stems of the level's music C; the ambience, the boss sounds and music B were not rendered again). On a second set planted blind, **283 faults and 80 clean controls, the script alone caught 262 and raised 2 false alarms**; it is weakest on loud ringing, heavy pressing and a lone low band. The page's data held no fault. Nine defects were ranked. **A fix pass cured seven of them and the review's**: on the same planted set the script now catches 277 of 283 with no new false alarm, though two of its limits were tuned on that very set. One is better but not cured (heavy pressing, 4 of 6), one is left and said in the help. Round 1's files did not change by a byte. Measured again, they got one new flag: the Mortar blast runs 0.83 to 0.89 s against half a second for sounds of its class; its brief allows 0.9 s. The owner kept its heavier take. |
| **Round 2's sounds, measured** | only by their maker's own run of the scripts: no flag was left without a reason. No second agent judged them before the owner listened. |
| **Round 3's sounds, measured** | only by their maker's own run of the scripts. Two flags stand, each with its reason: the Nuke's silence at its head, which the owner asked for, and the Raincloud's burst of 0.54 to 0.57 s, where its class allows 0.5 and its brief 0.6. No second agent judged them before the owner listened. |
| **The local model's files, made again** | 12 of its 33 files of round 1 were rendered a second time and came out sample for sample. The other 21 were not tried. |

No check says whether a sound pleases, fits or tires. The owner's ear decides that.

## What this feature adds

### What the player hears

Every happening is in one of these groups. The full list is `sound-map.md`.

| Group | Examples | How it behaves |
|---|---|---|
| **Always heard** | a life lost, a boss's arrival and phases, victory, defeat | loudest; the rest may step back |
| **The player's own acts** | building, buying, selling, a spell, a refusal | at once, never held back by the crowd; two of one kind in the same instant are heard as one |
| **Announcements** | a wave starts or ends, a spell is ready, a tower is stopped | once an occurrence |
| **The crowd** | every tower's shots and hits, small deaths, splits | short, quiet, several variants; many at once are heard as few |
| **Continuous** | rain, a flame stream, burning ground, a jamming rumble | one sound a kind, however many sources |
| **Silent on purpose** | damage over time, steps, a kill's money | the eye has them; see "Defaults taken" |

- **Nothing repeats exactly.** A frequent sound has three to six variants that differ by more than pitch.
- **A full wave should stay readable.** However many towers fire, the crowd is limited, and what must be heard always starts. Whether it is also heard over the crowd, only the ear can say.
- **Big moments have sounds of their own:** the player's spells, a boss's signature move, a level's end, the Nuke. The Nuke is rare and
  lights the whole board, so it counts as a big moment, though the map files it with the crowd.
- **Each level has a place in sound:** its own ambience, and music that belongs to its lore. One motif ties all six.
- **A wave belongs to ambience and effects.** On The Storm Ridge that is rain, wind and what the towers and enemies do. The level's music
  goes on far behind them, 18 dB back, and comes near again when it is calm (Q2).
- **Every tower is heard as it shoots and as it hits**, all by one rule in the first pilot. What should differ from tower to tower is adjusted
  later, by ear:

  | Tower | Its shot | Its hit |
  |---|---|---|
  | Sniper | `tw.sniper.shot` | `tw.sniper.hit` |
  | Burst | `tw.burst.throw` | `tw.burst.splash` |
  | Stormcaller (a Burst) | `tw.burst.throw.stormcaller` | `tw.burst.splash`, with `tw.burst.arc` over it |
  | Hexer (a Burst) | `tw.burst.throw.hexer` | `tw.burst.splash`, with `tw.burst.soul` over it |
  | Mortar | `tw.mortar.launch` | `tw.mortar.blast`, or `tw.mortar.nuke` |
  | Scorcher | `tw.scorcher.flame`, one loop for both | the same |
  | Aerie | `tw.aerie.launch`, for every missile that leaves | `tw.aerie.hit` |
  | Obelisk | `tw.obelisk.field`, one loop for both | the same |
  | Beacon | none: it never attacks | none |

  - **An Aerie** is heard at every missile that leaves it. Several that leave in the same instant, as at a Release, are heard as one. Playing the
    launch at a Release only, as the owner first asked, is an adjustment for later.
  - **The Stormcaller's and the Hexer's hits** sound as each of their stones lands. A later choice is listed under "What is still left to the ear".
  - **An Obelisk's field** hums only while an enemy stands in it, as the owner asked in round 2.
- **Each spell has a ready sound of its own**, made from its lore, so the ear can tell which one is ready.
- **Boss music follows the fight, never a clock of its own.** The fight's own phases drive it, or shares of the boss's
  health where it has none (Q8). In the twins' fight each twin has a layer that falls away as it falls; near silence holds while the count runs; the music returns with more force after a rebirth,
  and it ends with the fight. It may not give away which way the count will end.
- **Thunder means one thing at a time.** While the twins live, thunder is theirs. Before that the weather may thunder far
  away (Q11).

### Ways the sound follows the game

The first three are the owner's ideas. All three can be done, and each has a try-out in the catalogue. The others come from the
owner's verdicts, the research and the map, which says how each can fail (`sound-map.md`, "Mechanics").

| Idea | What the player would hear | In the catalogue | In the first version |
|---|---|---|---|
| **Music grows as a boss's health falls** | a layer joins at each step | try-out, kept | **no**: it comes with The Last Hour (Q18) |
| **A pause calms the sound** | everything but the player's own acts is dulled (Q6) | try-out, kept | yes |
| **Time turned back plays backwards** | the ambience runs backwards, the music only if it sounds natural, effects never (Q18) | try-out, to change | no: it comes with The Last Hour |
| **The level's music gives way to the fight** (the owner's answer to Q2) | music in calm moments; it goes quiet as a wave is sent, and returns when the wave is over | try-out, kept: the quiet form | yes |
| **A breath of silence before the Nuke** (owner) | 0.2 seconds in which nothing at all is heard, rain, wind, music and every other effect included, then the blast | the sound itself, kept. The silence of everything else is heard only in the game | yes |
| A standstill is near silence | the music drops away and returns with the fight | in the twins' fight | yes |
| Raised speed thins the crowd | the music keeps its tempo; the most frequent sounds fall silent at super fast (Q5) | no | yes |
| A sound comes from its place on the board | a little to the left or right | no | yes |
| A stopped tower sounds stopped | its shots are duller or absent | no | no |
| The Thunderclap dulls the player's ears | everything is dull for a moment, then clears | no | no |

Time turned back suits the Keeper's turns on The Last Hour, which hold the game still. The owner's words also name the enemies
with rewind abilities: the Timekeepers rewind every seven seconds each, so the map gives them a short reversed sound of their own
instead. The Obelisk's Yesterday gets one too.

### What the player can change

A mute and two volumes, kept between runs: one for the music, one for the effects together with the ambience (Q4). Each volume is set by a slider.

### What the owner and the agents need for working on sound

- To hear any sound in the running game without rebuilding it, and a changed one within a minute.
- To see which sounds played in a moment and which were held back, and why.
- To get the sound of a whole wave or fight as a file, without a sound device and the same each time.
- To know of every sound where it came from and under what licence.

### Out of scope for the first version

- Speech, and creatures' voices beyond stylised sounds.
- **An idea for later** (the owner's)**:** a cue of its own for a hit that armour absorbs. The Sniper's round 2 sound would fit it: "good sound of non-crit hit on
  armored or plated enemy". The game keeps no trace of such a hit that a sound could be read from, so it needs a small change first.
- The other five levels' own music, ambience and bosses (Q1). They follow in rounds, The Last Hour first (Q15).
- A theme for the menu, by the default Q9.
- Sound that changes what the game decides, or says more than the player may see.
- Anything paid for.

### Where each of the owner's wishes is

| Asked (`request.md`) | Where |
|---|---|
| How game sound design works, what it requires, how it fits this game | the report, "Seven questions, seven short answers", then "The craft: most of the design is deciding what stays silent" |
| Music, ambience, effects; each level, happening and big moment | "What the player hears"; Q1, Q16 |
| Variants, layering, looping, mixing; depth without overwhelming | "What the player hears"; Q5 |
| Epic boss fight with epic music, phases and effects in the music | "What the player hears"; Q8, Q19 |
| Each level lore-accurate | the report, "Each level needs its own place in sound", a table of all six; for The Storm Ridge `first-set.md`, "2. The place" and "3. The palette"; Q11, Q15 |
| A page that lists everything, plays, loops and layers, for feedback in rounds | the catalogue; "The rounds" |
| "All are rendered from vectors": can sound be too | Q3 |
| Options beside ElevenLabs | Google Lyria 4 ($0.10 a song), Suno (from $10 a month); free and run locally: Stable Audio 3 Small, ACE-Step 1.5. The report, "ElevenLabs is a sketchpad on this account, and money would not change that" |
| Can Claude understand sound as it understands pictures | no; the report, "Seven questions", answer 2; "What was checked" |
| Music by a boss's health, a calmer pause, time running backwards, and more such ideas | "Ways the sound follows the game"; Q6, Q8, Q18 |
| How an AI should do this; banks, libraries, tools and skills | the report, "Seven practices the evidence supports" and "The shelf: what to take, borrow and leave" |
| How it joins the architecture, and how big the impact is | the plan, "The seams" |

## Interconnections

- **Enemy look polish** (`FEATURE-enemy-look-polish.md`) is changing how enemies and their moments are drawn, on the branch
  `enemy-look`. Sounds should be judged beside the new looks.
- **Board clarity** (`FEATURE-board-clarity.md`) settles the moments of each boss's fight. A boss's sounds answer the same moments.
- **Floating damage numbers** (`FEATURE-floating-damage-numbers.md`) put a settings menu off until a second setting exists. Two
  exist now, and sound adds more.
- **The balance tools** play thousands of rounds without a window. Those must stay silent and repeat exactly. They get a
  little dearer: a few towers will remember for a moment where something landed. The performance harness is run twice on the way, and what it shows is reported.

## Constraints and open risks

**The game's own rules**
- The engine stays without a window and without sound. A play from the same seed ends the same with or without sound.
- Sound tells no more than the player may know: an invisible enemy gives no new sign of itself.
- **No kind of control beyond the three that exist** was the rule; the owner has opened it for the slider.
- The time budgets of ticks and frames hold. The performance harness would not see work done on a thread of its own.

**What no rule covers yet**
- Binary files in the repository, a new library in the shipped game, and how licence notices travel with it.
- A machine without a sound device, or one whose device is unplugged in play.

**What the trial in Java showed** (`study/java_spike.md`; nothing audible was played)

| Tried | Result |
|---|---|
| Decoding compressed loops | exact, once each is cut to the length its file states |
| Mixing a busy wave | about 0.3 % of one processor core |
| The machine's audio line | no gaps with 10 to 100 ms of sound held ready, in runs of 1.5 to 3 seconds that wrote silence; at 5 ms it did not play |
| Under heavy load | one block of the mix came 51 ms late |
| macOS, Linux, the delay to the ear, a device lost or changed in play, sleep | not tried |

**Licences**
- No recording is used that asks for credit (Q12), and none won a comparison. A CC0 recording stays possible.
- **The local model's sounds have a term of their own.** The ledger states it: "Output of a model under the Stability AI Community
  License, which leaves outputs to their maker (4.c.iii) and forbids using them to create or improve a foundational generative AI
  model (4.b)". Plain Apache-2.0, the code's licence, has no such limit, so a notice beside the audio must name these files. The model was
  also trained partly on CC-BY recordings. **Before the first of these files is committed**, the licence's clause 4.a (notice, "Powered by Stability AI") and Gemma's terms for outputs are read
  again, and the repository says beside its licence that part of the audio is not plain Apache-2.0.
- The level's music C and all of the twins' music use sampled instruments under MIT, whose notice must go with the sound.

**The bets**
- **Sound made from text may not satisfy the owner's ear.** In the report's sources, one maker kept about one realistic sound in
  three made from code, nine of twelve music beds made from code failed by ear, and ten of 95 tunes were loved. In round 1 the owner
  kept 16 of the 22 sounds, seven of them from the local model, and the twins' music but for one layer; in round 2 17 of 24, and all of the music; in round 3 all 24. Where one way of making a
  sound fails, the other is tried (Q2).
- **A sound from the local model can be made again only in part.** Its recipe is a script with the words and the seed, and it needs a model
  that lies outside the repository. The committed file is therefore the original.
- **The owner's listening time is the scarce resource**, and an agent can prove a sound faulty, never good.

## Decisions made

Answered by the owner on Dec 22 and 23, 2026 (`request.md`, `journal.md`).

- ✅ **This job ends with this request and a plan proposal.** The feature is built later. *Changed on the way:* the owner's
  approval of the sounds moved from before the study of the code to after the documents.
- ✅ **The first full set of sounds is for The Storm Ridge.**
- ✅ **Nothing is paid for now.** The ElevenLabs account is on its free plan and serves as a sketchpad at most: by the report's
  reading, its terms bar raw files from a public repository on any plan.
- ✅ **Tools are installed inside the job's folder only.**
- ✅ **One small local AI model is used**, Stable Audio 3 Small SFX, at calm times. Its licences are accepted.
- ✅ **The owner judges every sound by ear, in the catalogue.**

**After an independent review of the plan (Dec 23), the owner answered four questions:**

- ✅ **The Nuke's 0.2 seconds of silence:** everything goes silent.
- ✅ **The saved mix:** "just listening", not a wish.
- ✅ **Round 3's notes:** there were none, only verdicts.
- ✅ **The volumes are set by a slider.** It is a new kind of control, and the rule that names the kinds is widened for it.

## Defaults taken, which the owner may overrule

Each holds unless the owner says otherwise; its number or name is enough.

| | Default | The other way |
|---|---|---|
| **Q7** | Silence while the game's window is not in front, though the game plays on | sound plays on, so a wave can be followed from another window |
| **Q9** | No music and no ambience in the level menu, in the first version | a theme of its own, which is one more piece to make |
| **Q10** | A warning, heard once, as the lives fall to one | none; each lost life is heard anyway |
| **Q13** | Sound is never the only signal: whatever is heard and matters can also be seen | a sound may carry a fact alone |
| **Q17** | Sound is on at the first start, at a moderate volume. While it is being built it stays off until its controls exist | off until the player turns it on |
| **The click** | No general button click in the first version. Building, buying, selling, spells, refusals and a wave's start have sounds of their own. Choosing a tower to place, taking a spell in hand, changing the speed and switching a view stay silent | one small click for all of these; keys would need it too, since they bypass the buttons |
| **The silences** | The map keeps these silent on purpose: damage over time; a status put on or worn off, a Freeze included; heals, and shields going up; steps, and enemies entering; the Beacon's light; a kill's money; hover and selection; the results sheet; the enemies walking on after a lost level | name any that should sound |

## The sixteen questions, answered

Answered by the owner on Dec 23, 2026. Words in quotes are the owner's.

**Q1 ✅ Does The Storm Ridge ship before the other levels have sound?** Yes. The sounds of towers, building and signals work on every
level from the start. The other five levels' own music, ambience and bosses follow in rounds.

**Q2 ✅ What music does a level have, and how are effects made?**
- **The level's music belongs to the calm moments**, between waves: "music can play but as soon as tower and units start making noises,
  it should go to the background, quiet, slow down or stop completely, and start again on calming moment". The boss fight has its own
  music.
- **How it gives way**, chosen by the owner in round 2's try-out: it goes quiet; it does not slow down or stop. The wave itself is the
  signal, not how loud the board is. It leaves over 1 second, stays 18 dB back, and returns over 4 seconds once 3 seconds of calm have
  passed. It goes on where it is and never begins anew. **These are a starting point**, to be heard again in the game.
- **It is direction C**, the hybrid score, made anew in round 2 as one stem for a solo cello: 60 beats a minute, 32 bars, 128 seconds. Round 1's
  `pulse` and `danger` are not used. B was kept too, but is not the choice. `first-set.md` still gives the level's music more layers in a
  wave; this answer replaces that.
- **Effects are made by kind:** the local model for natural, realistic sounds, code for game-like ones. Where the first way fails, the
  other is tried. **Rain is from code.**

**Q3 ✅ What lies in the repository?** Finished audio files beside the recipes they were made with, and only those kept by ear. The plan
estimates about 25 to 27 MiB for all of The Storm Ridge and would think again at 100 MiB. Every new version of a file stays in the history for good.
- The owner asked whether sound can be "rendered from vectors", as the pictures are. **Yes, for a part.** The effects from code are computed
  from text alone. The level's music C and the twins' fight are scores in text, played by sampled instruments (38 MB, outside the
  repository). The local model's sounds are not: text and a seed go in, but the model makes the sound, and only a part was shown to
  come out the same again.

**Q4 ✅ What can the player change?** A mute and two volumes: music; effects together with ambience. Each volume is a slider, the
owner's choice after the review. The header's buttons already fill its width, so two placements were drawn, and the owner picked the one with a
"Sound" button that opens a small panel (Dec 23, 2026). How it looks is cheap to change and is looked at again at the end.

**Q5 ✅ What does raised speed do to sound?** The music keeps its tempo, and the crowd is limited in real time. At super fast the sounds
heard many times a second fall silent and the rarer ones are spaced wider.

**Q6 ✅ How does a pause sound?** Dulled, as under water or with covered ears. The player's own acts stay undulled. The slowed form was
dropped.

**Q8 ✅ What drives a boss's music?** The fight's own phases where it has them, shares of its health otherwise. The twins' music turns on
their falls. Music that grows as health falls comes with The Last Hour (Q18).

**Q11 ✅ May ambience be invented?** Yes. The Storm Ridge's wind and far thunder exist in sound alone. Ambience never sounds like something
to act on.

**Q12 ✅ Which licences may sounds have?** No recording that asks for credit is used. Sounds made by the local model may ship, with a
notice beside the audio and an open statement in the `README`. Their licence term is quoted under "Constraints and open risks".

**Q14 ✅ Which games should jTD sound near to?** "Braid, Ori (and the blind forest + and the will of the whisps), and then psychill and
downtempo electronic music": Braid, Ori and the Blind Forest, Ori and the Will of the Wisps. With it goes the note "i love violoncello."
What to take from each was not said.
- **This is where the next levels' music starts from:** the references go into the brief of each new piece, The Last Hour's first, and into the skill for making sounds. The Storm Ridge's own music
  was made and kept before that and does not change.

**Q15 ✅ In what order do the other levels follow?** The Last Hour next. Then the menu's order: The Amber Hive, The Labyrinth, The Rift, Iron
Crossing.

**Q16 ✅ How full is the first set?** All that the level can play. That was 89 sounds as the owner answered. The verdicts on round 2 and the
rule for the first pilot make it **102, thirteen more**:

| Step | Sounds |
|---|---|
| The Storm Ridge can play, by the code | 90 |
| less the button's click, left out | 89 |
| plus ten: a ready sound for each of eleven spells, in place of one for all | 99 |
| plus two: the Stormcaller's and the Hexer's own throw. The Burst's throw is among the 90 | 101 |
| plus one: the Sniper's hit, which the map had kept silent | **102** |

- The Aerie's launch, its Release, and the sounds `tw.burst.arc` and `tw.burst.soul` are among the 90 too.
- **The first set is 56 of them:** the brief's first 41, less the click and plus the Nuke; ten more for the ready spells; two throws; the hits of
  the Sniper, the Stormcaller and the Hexer. **46 more** follow, mostly upgrades, spells and common enemies. All are made, kept and heard in the game. As built, two need a new kept tick (the Aerie's Release and the Obelisk's rune),
  five get their mark kept so that a wave's last one is drawn and heard (Q21), and the ten spells' casts are read from one mark of a
  player's cast (`docs/plans/shipped/sound/scene.md`, "The rest The Storm Ridge can play").
- **The eleven spells** are those the player casts from a tower: Long Shot (Sniper), Storm Cloud and Effigy (Burst), Air Strike (Mortar), Soul
  Hunt, Dragon's Flight and Whiteout (Scorcher), Eagles and Ice Shockwave (Aerie), Menhir (Obelisk), Lightfall (Beacon). The Storm Ridge
  gives no spell of its own. Only The Rift does, the Tether (renamed Morale on `main` since) and the Breach; their ready sounds come with that level.

**Q18 ✅ Which of the three wishes belong to the first version?** The calmer pause. The other two come with The Last Hour:
- **Music that grows as a boss's health falls.** The twins do not get it. In the try-out it "almost cannot be heard", so it must be
  plainer when it is made.
- **Time turned back:** the ambience is always reversed. The music is reversed at its true pitch, and only if that sounds
  natural. Game effects are never reversed.

**Q19 ✅ If the boss music made from a score is still rejected after two rounds, what then?** Free recorded boss loops (CC0), by default. It
is not in play, since the twins' music was kept.

**Q20 ✅ How does the project say who made the sound?** Openly, in the `README`: written by Claude, judged by the owner, every outside
source named, and the local model with the sounds it made.

**Q21 ✅ May the blast that ends a wave be seen as well as heard?** Drawn and heard. Today a Burst tower drops its marks as the wave ends,
so its last blast or bolt is never drawn. With Q16 this covers five more effects that are dropped the same way.

### What is still left to the ear

None of these holds up building.

| Open | What is known |
|---|---|
| **Whether a click sounds late** | what Java can measure is its own part: 40 ms of sound held ready by design, printed as it runs, and up to 27 ms before it, reckoned; the machine's own part only the ear can judge. The plan names the steps if it does |
| **When the Stormcaller's and the Hexer's hits sound** | in the first pilot as each of their stones lands, since the owner asked for a hitting sound for every tower. The map had meant the same two sounds for other moments: lightning that jumps, strikes from a Storm Cloud or discharges, and a branded enemy that bursts as it dies. Those stay silent in the pilot. By default they get the same sounds when the rest of the level is made; the other ways are a sound of their own, or none |
| **How full the crowd gets with a shot and a hit for every tower** | a stone of a Stormcaller or a Hexer is now three sounds: its throw, its splash and its hit. The limits on the crowd hold all the same, and the ear decides in the game |
| **The calm-moment settings** | chosen in a try-out of 92 seconds; whether they hold over a whole level is heard in the game |
| **The Nuke's silence** | the simple way starts it as the shell lands, so the blast is heard 0.2 seconds after it is seen. The other way starts the silence before the landing, so that both come together. The first is planned, by design, and the ear decides |
| **The Rift's two ready sounds** | whether round 2's single sound serves for them until they have their own was not said. The plan keeps them silent |
| **The Aerie's hit** | the blind pick and the later one differ (above). The kept version ships |

---

*After implementation this document is updated, not deleted: marked implemented, and what was put off named for a later version.*
