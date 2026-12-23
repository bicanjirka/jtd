# Feature Request: Sound

> **Status: researched; the owner has heard round 1 and answered every question. Round 2 of the sounds is next, and building can start.**
> The game itself is unchanged. This request says what is wanted, what is true today and what is decided. How it
> would be built is in the plan proposal, [`docs/plans/sound.md`](../plans/sound.md).

## Where we are

- ✅ **Round 1 is heard.** The owner listened to all of it in the catalogue, a private page:
  <https://claude.ai/artifact/HynTrHwA1pJZKQqzZYSERy>. The page's saving works: the verdicts were read back from its store. What was
  kept, what is to change and what was dropped stands below.
- ✅ **Every question is answered.** The answers are under "The sixteen questions, answered". What they leave to the ear is listed after
  them, for round 2.
- **Building can start.** No phase of the plan waits for an answer to a question. One waits for a choice still to be drawn: the sixth,
  the controls, needs the owner's pick between two layouts.
- **What sound costs the codebase**, by the plan's estimate:

  | | The first 41 sounds | All 89 that are built for The Storm Ridge |
  |---|---|---|
  | Changed in today's code | 28 files, about 210 lines; 7 of the files and about 40 lines in the game's own rules code, which reads none of it | 29 files, about 220 lines, and about 12 lines in up to five more files for the marks a wave's end drops (Q21) |
  | New code | 46 types, about 2,300 lines, and 700 lines of tests | about 2,600 lines |
  | Audio files in the repository | about 15 MiB | about 23 MiB |
  | While a level is played | up to about 140 MB of memory, two more threads | the same |
- **The three largest unknowns:** how the level's music gives way to the noise of a fight and comes back, which nobody has heard yet; the
  delay from a click to the ear, which is unmeasured; and the design itself, which is unbuilt. Only a decoder, a mixer, the
  machine's audio line and one recipe were tried in Java, and only on Windows.

Mark: ✅ settled. A path that starts with `study/` or `reports/`, or a bare name such as `sound-map.md`, is under
`docs/features/sound/`. "The report" is `reports/Game sound design for jTD.md`.

### What the owner must still do

| What | What it opens |
|---|---|
| Listen to round 2 | which sounds are committed, and the numbers of the calm-moment music |
| Pick one of two layouts for the sound controls, once they are drawn | the plan's sixth phase |
| Record one click and its sound with a phone, once the game plays its first sound | the measured delay to the ear |

The local model is set up: its licences are accepted, and it made part of round 1. A Freesound key exists too, though no recording from
there is needed now (Q12).

### Round 1, as the owner judged it

The words in quotes are the owner's. Nothing else is claimed about how a sound is.

**The five blind comparisons** (code, a recording, the local model): the model won the far thunder and the clap, code won the wind and
the Mortar's blast, and in the rain the owner heard no difference. No recording won anywhere.

| Verdict | From code | From the local model | Music and try-outs |
|---|---|---|---|
| **Kept** | rain (`amb.rain`, by Q2), wind (`amb.wind`), the Mortar's blast in its heavier take (`tw.mortar.blast`), a small death (`en.death.small`), a life lost (`sig.life.lost`), a wave's start (`sig.wave.start`), a twin's fall (`boss.twin.falls`), the count (`boss.bond.count`), the rebirth (`boss.reborn`) | far thunder (`amb.thunder.far`), the clap (`boss.thunder.clap`), the Thunder's rumble (`boss.thunder.rumble`), a big death (`en.death.big`), the flame (`tw.scorcher.flame`), victory (`sig.victory`), an upgrade (`ui.upgrade`) | the level's music B and C ("good"); the twins' fight, but for one layer; their tunes 1, 2 and 4 (the fight is built on 2); the dulled pause; music that grows as health falls ("almost cannot be heard, but ... very nice touch") |
| **To change** | see the next table | see the next table | C's `bed`; one layer of the twins' fight; time turned back (Q18) |
| **Dropped** | the Burst's throw (`tw.burst.throw`) | - | the slowed pause |

| To change | The owner's words |
|---|---|
| `sp.thunderstrike`, from code | "does not sound like electricity spark at all" |
| `tw.burst.splash`, from code | "deeper sound, or make it quieter" |
| `tw.sniper.shot`, from code | "deeper sound" |
| `ui.build`, from code | "make sound like a shovel digging into the ground" |
| `tw.aerie.launch`, from the local model | "softer, quieter" |
| The twins' fight | "some sound layer is too fast, other feels amazing". Which layer is not known |
| The level's music C, its `bed` | the verdict "change", without words |

- **On music in a busy wave:** "music is too disturbing during the level play, rain is ok ... Music none feels best. Music C is second best."
- **On everything:** "i love violoncello."

### The rounds

| Step | Who | What happens |
|---|---|---|
| 1 | the owner | gives a verdict on each sound of the round |
| 2 | the makers | change what was asked and make the next sounds; what was heard before is kept beside the new take |
| 3 | a judge that made none of them and cannot hear | screens the new takes by measurement, and faults go back |
| 4 | the owner | listens again |

**Round 2 makes:**
- the changes above: five effects, C's `bed`, and the twins' layer that is too fast, once it is found;
- the 19 sounds of the first set that do not exist yet: 18 of the 19 the catalogue lists as not made (the button's click stays out), and
  the Nuke, which the catalogue does not list. The flame's start and end are missing as well;
- a try-out of the level's music in calm moments: how it gives way as the fight gets loud, and how it returns;
- time turned back, by Q18's rule, if there is room: the game needs it only on The Last Hour;
- the kept music and ambience at full length (the level's music two to three minutes, against 85 seconds now).

**The owner's listening for the whole game** is 3 to 9 hours by the report's estimate, at two to three rounds a sound.

## Summary

The game gets sound: music, ambience and effects. The player hears what they did, what they must not miss, and the place
they are in. Each level has ambience that belongs to it, and music that is heard in calm moments and gives way to the fight. Boss fights have
music that follows them. A full wave stays readable by ear because most small things are quiet, varied and limited. The first full set is made for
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
- **Settings:** a file keeps two choices, damage numbers and board readouts. There is no settings menu and no slider.
- **The window:** the game plays on when it loses focus. In the level menu no game loop runs.
- **Lives:** the levels start with 3 to 5. The game has no notion of "few lives left".

**What this job has made, outside the game's code**

- **The sound map** (`sound-map.md`): every happening, with a sound or a reason for silence. It counts **156 distinct sounds** for
  the whole game, variants and music apart, and 94 for The Storm Ridge. The code shows that this level can play **90** of them.
- **The brief of the first set** (`first-set.md`): 41 sounds, the level's music in two directions, the twins' music in layers.
- **Round 1, the pilot:** 22 sounds. 16 are from code in 61 files, five of them also from free recordings. The local model made 11 in 33
  files: the same five again, and six that are new.
- **Round 1's music:** the level's in two directions, eight tunes for the twins, and one full fight in seven layers.
- **The tools:** the scripts that make and measure sounds, and the catalogue, a private page.

### What was checked, and what came out

| Check | Result |
|---|---|
| **Round 1, judged** by an agent that made none of it (`audition/set1/judge-r1.md`) | Of 38 rows, 21 passed, 9 were to be fixed and 8 were left to the owner's ear. "Passed" means that no fault was found. |
| **The nine fixes, measured again** | Seven are cured. Two recordings, the wind and the far thunder, were cut once more after that, and nobody measured them again but their maker. The recorded far thunder's three takes still end with the help of a fade: no stretch of the recording dies away by itself in time. |
| **The measuring and rendering scripts, reviewed** by an agent that did not write them | No file made so far is wrong because of a defect. Faults were shown that the scripts would let through, among them a sound cut short by its own length and a loop with silence at its wrap. |
| **The catalogue page, reviewed** the same way | Defects that would have saved a verdict under the wrong name, or matched a blind pair unfairly. They were repaired before the link was given. |
| **What a judge that cannot hear catches**: 19 planted faults | The script alone found 10, among them all 8 technical ones. An agent with the script and its own measurements found all 19, in a trial that was not fully blind. |
| **The tools, checked from outside** (`tool-validation.md`) | The meter agrees with ffmpeg within 0.02 dB of loudness and 0.06 dB of true peak. Renders repeat byte for byte (37 of 37 effects, the three stems of the level's music C; the ambience, the boss sounds and music B were not rendered again). On a second set planted blind, **283 faults and 80 clean controls, the script alone caught 262 and raised 2 false alarms**; it is weakest on loud ringing, heavy pressing and a lone low band. The page's data held no fault. Nine defects were ranked. **A fix pass cured seven of them and the review's**: on the same planted set the script now catches 277 of 283 with no new false alarm, though two of its limits were tuned on that very set. One is better but not cured (heavy pressing, 4 of 6), one is left and said in the help. Round 1's files did not change by a byte. Measured again, they got one new flag: the Mortar blast runs 0.83 to 0.89 s against half a second for sounds of its class; its brief allows 0.9 s. The owner kept its heavier take. |
| **The local model's files, made again** | 12 of its 33 files were rendered a second time and came out sample for sample. The other 21 were not tried. |

No check says whether a sound pleases, fits or tires. The owner's ear decides that.

## What this feature adds

### What the player hears

Every happening is in one of these groups. The full list is `sound-map.md`.

| Group | Examples | How it behaves |
|---|---|---|
| **Always heard** | a life lost, a boss's arrival and phases, victory, defeat | loudest; the rest may step back |
| **The player's own acts** | building, buying, selling, a spell, a refusal | at once, never held back by the crowd; two of one kind in the same instant are heard as one |
| **Announcements** | a wave starts or ends, a spell is ready, a tower is stopped | once an occurrence |
| **The crowd** | shots, blasts, small deaths, splits | short, quiet, several variants; many at once are heard as few |
| **Continuous** | rain, a flame stream, burning ground, a jamming rumble | one sound a kind, however many sources |
| **Silent on purpose** | damage over time, steps, a kill's money | the eye has them; see "Defaults taken" |

- **Nothing repeats exactly.** A frequent sound has three to six variants that differ by more than pitch.
- **A full wave stays readable.** However many towers fire, the crowd never covers what must be heard.
- **Big moments have sounds of their own:** the player's spells, a boss's signature move, a level's end, the Nuke. **The Nuke has none
  yet:** the map gives it a sound but files it with the crowd, and neither the brief's 41 nor the pilot holds it. It is rare and lights
  the whole board, so this request counts it as a big moment.
- **Each level has a place in sound:** its own ambience, and music that belongs to its lore. One motif ties all six.
- **A wave is ambience and effects, without the level's music.** On The Storm Ridge that is rain, wind and what the towers and enemies
  do. The level's music belongs to the calm moments (Q2).
- **Boss music follows the fight, never a clock of its own.** The fight's own phases drive it, or shares of the boss's
  health where it has none (Q8). In the twins' fight each twin has a layer that falls away as it falls; near silence holds while the count runs; the music returns with more force after a rebirth,
  and it ends with the fight. It may not give away which way the count will end.
- **Thunder means one thing at a time.** While the twins live, thunder is theirs. Before that the weather may thunder far
  away (Q11).

### Ways the sound follows the game

The first three are the owner's ideas. All three can be done, and each has a try-out in the catalogue. The others come from the
research and the map, which says how each can fail (`sound-map.md`, "Mechanics").

| Idea | What the player would hear | In the catalogue | In the first version |
|---|---|---|---|
| **Music grows as a boss's health falls** | a layer joins at each step | try-out, kept | **no**: it comes with The Last Hour (Q18) |
| **A pause calms the sound** | everything but the player's own acts is dulled (Q6) | try-out, kept | yes |
| **Time turned back plays backwards** | the ambience runs backwards, the music only if it sounds natural, effects never (Q18) | try-out, to change | no: it comes with The Last Hour |
| **The level's music gives way to the fight** (the owner's answer to Q2) | music in calm moments; it steps back as towers and units get loud, and returns when it is calm | not yet; round 2 | yes |
| A standstill is near silence | the music drops away and returns with the fight | in the twins' fight | yes |
| Raised speed thins the crowd | the music keeps its tempo; the most frequent sounds fall silent at super fast (Q5) | no | yes |
| A sound comes from its place on the board | a little to the left or right | no | yes |
| A stopped tower sounds stopped | its shots are duller or absent | no | no |
| The Thunderclap dulls the player's ears | everything is dull for a moment, then clears | no | no |

Time turned back suits the Keeper's turns on The Last Hour, which hold the game still. The owner's words also name the enemies
with rewind abilities: the Timekeepers rewind every seven seconds each, so the map gives them a short reversed sound of their own
instead. The Obelisk's Yesterday gets one too.

### What the player can change

A mute and two volumes, kept between runs: one for the music, one for the effects together with the ambience (Q4).

### What the owner and the agents need for working on sound

- To hear any sound in the running game without rebuilding it, and a changed one within a minute.
- To see which sounds played in a moment and which were held back, and why.
- To get the sound of a whole wave or fight as a file, without a sound device and the same each time.
- To know of every sound where it came from and under what licence.

### Out of scope for the first version

- Speech, and creatures' voices beyond stylised sounds.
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
| How it joins the architecture, and how big the impact is | the plan, "What it changes in today's code" |

## Interconnections

- **Enemy look polish** (`FEATURE-enemy-look-polish.md`) is changing how enemies and their moments are drawn, on the branch
  `enemy-look`. Sounds should be judged beside the new looks.
- **Board clarity** (`FEATURE-board-clarity.md`) settles the moments of each boss's fight. A boss's sounds answer the same moments.
- **Floating damage numbers** (`FEATURE-floating-damage-numbers.md`) put a settings menu off until a second setting exists. Two
  exist now, and sound adds more.
- **The balance tools** play thousands of rounds without a window. Those must stay silent, cost nothing more and repeat exactly.

## Constraints and open risks

**The game's own rules**
- The engine stays without a window and without sound. A play from the same seed ends the same with or without sound.
- Sound tells no more than the player may know: an invisible enemy gives no new sign of itself.
- The time budgets of ticks and frames hold. The performance harness would not see work done on a thread of its own.

**What no rule covers yet**
- Binary files in the repository, a new library in the shipped game, and how licence notices travel with it.
- A machine without a sound device, or one whose device is unplugged in play.

**What the trial in Java showed** (`study/java_spike.md`; nothing audible was played)

| Tried | Result |
|---|---|
| Decoding compressed loops | exact, once each is cut to the length its file states |
| Mixing a busy wave | about 0.3 % of one processor core |
| The machine's audio line | no gaps with 10 to 100 ms of sound held ready; at 5 ms it did not play |
| Under heavy load | one block of the mix came 51 ms late |
| macOS, Linux, the delay to the ear | not tried |

**Licences**
- No recording is used that asks for credit (Q12), and none won a comparison. A CC0 recording stays possible.
- **The local model's sounds have a term of their own.** The ledger states it: "Output of a model under the Stability AI Community
  License, which leaves outputs to their maker (4.c.iii) and forbids using them to create or improve a foundational generative AI
  model (4.b)". Plain Apache-2.0, the code's licence, has no such limit, so a notice beside the audio must name these files. The model was
  also trained partly on CC-BY recordings.
- The level's music C and all of the twins' music use sampled instruments under MIT, whose notice must go with the sound.

**The bets**
- **Sound made from text may not satisfy the owner's ear.** In the report's sources, one maker kept about one realistic sound in
  three made from code, nine of twelve music beds made from code failed by ear, and ten of 95 tunes were loved. In round 1 the owner
  kept 16 of the 22 sounds, seven of them from the local model, and the twins' music but for one layer. Where one way of making a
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
| **The silences** | The map keeps these silent on purpose: damage over time; a status put on or worn off, a Freeze included; heals, and shields going up; steps, and enemies entering; a Sniper's hit, since its shot is heard; the Beacon's light; a kill's money; hover and selection; the results sheet; the enemies walking on after a lost level | name any that should sound |

## The sixteen questions, answered

Answered by the owner on Dec 23, 2026. Words in quotes are the owner's.

**Q1 ✅ Does The Storm Ridge ship before the other levels have sound?** Yes. The sounds of towers, building and signals work on every
level from the start. The other five levels' own music, ambience and bosses follow in rounds.

**Q2 ✅ What music does a level have, and how are effects made?**
- **The level's music is heard only in calm moments**, between waves: "music can play but as soon as tower and units start making noises,
  it should go to the background, quiet, slow down or stop completely, and start again on calming moment". The boss fight has its own
  music.
- **It is direction C**, the hybrid score, second best after no music in a busy wave. B was kept too, but is not the choice. C's
  `bed` is to be changed. `first-set.md` still gives the level's music more layers in a wave; this answer replaces that.
- **Effects are made by kind:** the local model for natural, realistic sounds, code for game-like ones. Where the first way fails, the
  other is tried. **Rain is from code.**

**Q3 ✅ What lies in the repository?** Finished audio files beside the recipes they were made with, and only those kept by ear. The plan
estimates about 23 MiB for the first version and would think again at 100 MiB. Every new version of a file stays in the history for good.
- The owner asked whether sound can be "rendered from vectors", as the pictures are. **Yes, for a part.** The effects from code are computed
  from text alone. The level's music C and the twins' fight are scores in text, played by sampled instruments (38 MB, outside the
  repository). The local model's sounds are not: text and a seed go in, but the model makes the sound, and only a part was shown to
  come out the same again.

**Q4 ✅ What can the player change?** A mute and two volumes: music; effects together with ambience. The header's buttons already fill its
width, so the plan first draws two layouts to pick from.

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

**Q15 ✅ In what order do the other levels follow?** The Last Hour next. Then the menu's order: The Amber Hive, The Labyrinth, The Rift, Iron
Crossing.

**Q16 ✅ How full is the first set?** All that the level can play. The Storm Ridge can play 90 sounds; the button's click is left out, so 89
are built: a first set of 41 (the brief's 41 less the click, plus the Nuke) and 48 more, mostly upgrades, spells and common enemies. Two
of the 48 need a small change to the game, about 12 lines, and 46 need none (`study/cue_sources_rest.md`).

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

### What the answers leave to the ear

None of these holds up building. Round 2 puts them before the owner.

| Open | What is known |
|---|---|
| **What counts as calm** | Between waves it is. Whether music may also return in a lull within a wave, and by what measure the board is loud, is not settled |
| **How the music gives way and returns** | "quiet, slow down or stop completely" are three forms, and none is picked. Nor is how fast it goes and comes back, or whether it goes on or begins anew |
| **Which layers of C the calm music has** | The brief gives building the `bed` alone. The other two, `pulse` and `danger`, were written for waves and have no place now unless the try-out finds one |
| **Which layer of the twins' fight is "too fast"** | not named |
| **The Burst's throw** | its sound was dropped. Whether the throw stays silent or gets another sound was not said; until then it counts among the 41 |

---

*After implementation this document is updated, not deleted: marked implemented, and what was put off named for a later version.*
