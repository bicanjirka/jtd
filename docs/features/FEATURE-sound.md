# Feature Request: Sound

> **Status: researched; a pilot round of sounds is made and measured, and nobody has heard it. Waiting for the owner.**
> The game itself is unchanged. This request says what is wanted, what is true today and what is undecided. How it
> would be built is in the plan proposal, [`docs/plans/sound.md`](../plans/sound.md).

## Where we are

- ❔ **Listen first:** the catalogue, a private page: <https://claude.ai/artifact/HynTrHwA1pJZKQqzZYSERy>. Round 1 takes
  three sittings of about 14, 10 and 10 minutes, on headphones and on the laptop's speakers. The page leads through them,
  starting with a busy wave under each choice of music, and keeps each verdict: keep, change or drop, with a few words.
  **After the first verdict, scroll to the end of the page:** its last line should read "All answers are saved. Claude can read
  them." If saving fails, a red note appears under the menu instead and says what to do. The page's own saving has only been
  tried against a stand-in; the store itself was tried from outside and works.
- ❔ **Then the questions.** They are asked in the session as popups, one at a time, and this file records the answers.
  Nothing needs to be written here.
- **Building can start before any answer.** The plan's first four phases (the game describes what can be heard, a tool
  renders a wave to a file, the first sound plays in the game, sounds are tried without a rebuild) wait for nothing. The
  fifth, the effects, waits for Q3, Q5 and Q21.
- **What sound costs the codebase**, by the plan's estimate:

  | | The first 41 sounds | All 89 that are built for The Storm Ridge |
  |---|---|---|
  | Changed in today's code | 28 files, about 210 lines; 7 of the files and about 40 lines in the game's own rules code, which reads none of it | 29 files, about 220 lines |
  | New code | 46 types, about 2,300 lines, and 700 lines of tests | about 2,600 lines |
  | Audio files in the repository | about 20 MiB | about 30 MiB |
  | While a level is played | up to 200 MB of memory, two more threads | the same |
- **The three largest unknowns:** whether an epic boss theme can be made from a written score, which is the biggest bet; the
  delay from a click to the ear, which is unmeasured; and the design itself, which is unbuilt. Only a decoder, a mixer, the
  machine's audio line and one recipe were tried in Java, and only on Windows.

Marks: ✅ settled, ❌ dropped, ❔ needs the owner, ⭐ the recommended option. A path that starts with `study/` or `reports/`,
or a bare name such as `sound-map.md`, is under `docs/features/sound/`. "The report" is
`reports/Game sound design for jTD.md`.

### What the owner must do beside answering

| What | What it opens | Until then |
|---|---|---|
| Open a Hugging Face account; accept Stability's licence and Gemma's terms | the one small local model, as another way to make rain, thunder and real materials | it is not used |
| Create a Freesound key and approve its login | original files from Freesound, if they are wanted | it is not used |

### The rounds

| Step | Who | What happens |
|---|---|---|
| 1 | the owner | gives a verdict on each sound of the round |
| 2 | the makers | change what was asked and make the next sounds; what was heard before is kept beside the new take |
| 3 | a judge that made none of them and cannot hear | screens the new takes by measurement, and faults go back |
| 4 | the owner | listens again |

- **Round 2 would make** the 24 sounds of the brief that the pilot left out (the click waits), the changes from round 1, and the kept music
  and ambience at full length (the level's music two to three minutes, against 85 seconds now).
- **The owner's listening for the whole game** is 3 to 9 hours by the report's estimate, at two to three rounds a sound. Round 1's
  share is the sittings above.

## Summary

The game gets sound: music, ambience and effects. The player hears what they did, what they must not miss, and the place
they are in. Each level has music and ambience that belong to it, boss fights have music that follows the fight, and a
full wave stays readable by ear because most small things are quiet, varied and limited. The first full set is made for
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
- **Round 1, the pilot:** 16 sounds from code in 61 files, five of them also from free recordings; the level's music in two
  directions; eight tunes for the twins; one full fight in seven layers.
- **The tools:** the scripts that make and measure sounds, and the catalogue, a private page.

### What was checked, and what came out

| Check | Result |
|---|---|
| **Round 1, judged** by an agent that made none of it (`audition/set1/judge-r1.md`) | Of 38 rows, 21 passed, 9 were to be fixed and 8 were left to the owner's ear. "Passed" means that no fault was found. |
| **The nine fixes, measured again** | Seven are cured. Two recordings, the wind and the far thunder, were cut once more after that, and nobody measured them again but their maker. The recorded far thunder's three takes still end with the help of a fade: no stretch of the recording dies away by itself in time. |
| **The measuring and rendering scripts, reviewed** by an agent that did not write them | No file made so far is wrong because of a defect. Faults were shown that the scripts would let through, among them a sound cut short by its own length and a loop with silence at its wrap. |
| **The catalogue page, reviewed** the same way | Defects that would have saved a verdict under the wrong name, or matched a blind pair unfairly. They are repaired before the link is given. |
| **What a judge that cannot hear catches**: 19 planted faults | The script alone found 10, among them all 8 technical ones. An agent with the script and its own measurements found all 19, in a trial that was not fully blind. |
| **The tools, checked from outside** (`tool-validation.md`) | The meter agrees with ffmpeg within 0.02 dB of loudness and 0.06 dB of true peak. Renders repeat byte for byte (37 of 37 effects, the three stems of the level's music C; the ambience, the boss sounds and music B were not rendered again). On a second set planted blind, **283 faults and 80 clean controls, the script alone caught 262 and raised 2 false alarms**; it is weakest on loud ringing, heavy pressing and a lone low band. The page's data held no fault. Nine defects were ranked. **A fix pass cured seven of them and the review's**: on the same planted set the script now catches 277 of 283 with no new false alarm, though two of its limits were tuned on that very set. One is better but not cured (heavy pressing, 4 of 6), one is left and said in the help. Round 1's files did not change by a byte. Measured again, they got one new flag: the Mortar blast runs 0.83 to 0.89 s against half a second for sounds of its class; its brief allows 0.9 s, and whether two together turn to mud is a question for the ear. |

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
- **Boss music follows the fight, never a clock of its own.** What in a fight drives it is Q8. In the twins' fight each twin has a
  layer that falls away as it falls; near silence holds while the count runs; the music returns with more force after a rebirth,
  and it ends with the fight. It may not give away which way the count will end.
- **Thunder means one thing at a time.** While the twins live, thunder is theirs. Whether the weather has any before that is Q11.

### Ways the sound follows the game

The first three are the owner's ideas. All three can be done, and each has a try-out in the catalogue. The others come from the
research and the map, which says how each can fail (`sound-map.md`, "Mechanics").

| Idea | What the player would hear | In the catalogue | In the first version |
|---|---|---|---|
| **Music grows as a boss's health falls** | a layer joins at each step | try-out | **no**: the twins turn on falls, not on health (Q18) |
| **A pause calms the sound** | Q6 | try-out, two forms | yes |
| **Time turned back plays backwards** | the last seconds, reversed | try-out | no: the twins do not turn time back (Q18) |
| The level's music follows the wave | calm while building, fuller in a wave, urgent late or when lives are low | yes | yes, if the level has music (Q2) |
| A standstill is near silence | the music drops away and returns with the fight | in the twins' fight | yes |
| Raised speed thins the crowd | Q5 | no | yes |
| A sound comes from its place on the board | a little to the left or right | no | yes |
| A stopped tower sounds stopped | its shots are duller or absent | no | no |
| The Thunderclap dulls the player's ears | everything is dull for a moment, then clears | no | no |

Time turned back would suit the Keeper's turns on The Last Hour, which hold the game still. The owner's words also name the enemies
with rewind abilities: the Timekeepers rewind every seven seconds each, so the map gives them a short reversed sound of their own
instead. The Obelisk's Yesterday gets one too.

### What the player can change

A way to silence the game and to set its volume, kept between runs. How much more is Q4.

### What the owner and the agents need for working on sound

- To hear any sound in the running game without rebuilding it, and a changed one within a minute.
- To see which sounds played in a moment and which were held back, and why.
- To get the sound of a whole wave or fight as a file, without a sound device and the same each time.
- To know of every sound where it came from and under what licence.

### Out of scope for the first version

- Speech, and creatures' voices beyond stylised sounds.
- The other five levels' own music, ambience and bosses, if Q1 goes the recommended way.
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
- Three of the five recorded rivals could not ship under "CC0 only" (Q12): the far thunder and the wind are public domain with
  credit asked, the rain carries a Public Domain Mark (`ledger.md`).
- The level's music C and all of the twins' music use sampled instruments under MIT, whose notice must go with the sound.

**The bets**
- **Sound made from text may not satisfy the owner's ear.** In the report's sources, one maker kept about one realistic sound in
  three made from code, nine of twelve music beds made from code failed by ear, and ten of 95 tunes were loved. The fallback
  is free recordings.
- **The owner's listening time is the scarce resource**, and an agent can prove a sound faulty, never good.

## Decisions made

Answered by the owner on Dec 22 and 23, 2026 (`request.md`, `journal.md`).

- ✅ **This job ends with this request and a plan proposal.** The feature is built later. *Changed on the way:* the owner's
  approval of the sounds moved from before the study of the code to after the documents.
- ✅ **The first full set of sounds is for The Storm Ridge.**
- ✅ **Nothing is paid for now.** The ElevenLabs account is on its free plan and serves as a sketchpad at most: by the report's
  reading, its terms bar raw files from a public repository on any plan.
- ✅ **Tools are installed inside the job's folder only.**
- ✅ **One small local AI model may be tried, at calm times**, once its licences are accepted.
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

## Open questions

Sixteen. **Before listening:** Q12, since it decides whether three of the recorded rivals could be used at all. **Before the fifth
building step, the effects:** Q3, Q5 and Q21. **Easier after listening:** Q2, Q6, Q8, Q11, Q18, Q19. Q1, Q3, Q4 and Q16 shape the plan most.

**Q1 ❔ Does The Storm Ridge ship before the other levels have sound?** That it gets the first full set is decided. The sounds of
towers, building and signals are shared by all levels; music, ambience and bosses are not.
- A ⭐: yes. The shared sounds work on every level, and the other five levels' own music, ambience and bosses follow in rounds.
- B: no, nothing ships before all six levels are complete.
- *It changes* whether most of the listening comes before the game first makes a sound, or after.

**Q2 ❔ What music does a level have, and are effects invented or recorded?** Listening settles this. The ⭐ rests on paper alone.
- Music, in the busy wave: **A** none, the place alone; **B** ⭐ a small patterned ensemble; **C** a hybrid score of sampled
  instruments and a synthesizer. The boss has music in each case. The report proposes a small ensemble for the level and the
  big score kept for the boss, from what other games do.
- Effects, in the five blind comparisons (rain, wind, far thunder, the clap, the Mortar's blast), each for itself: **from code** ⭐,
  since code can be changed at one named point after feedback, or **from recordings**.
- *It changes* how the rest of the set is made. With A there is also less to make and to store.

**Q3 ❔ What lies in the repository?** The owner asked whether sound can be "rendered from vectors", as the pictures are. **Yes, for a
part.** All 16 effects, signals and beds of the pilot and the level's music B are computed from text alone. The level's music C, the
twins' fight and their eight tunes are scores in text, played by sampled instruments (38 MB, outside the repository). The research
expects realistic sounds and music to be the hard side of this; the blind comparisons put the realistic sounds before the owner's
ear.
- A ⭐: finished audio files are committed beside the text they were rendered from, and only those kept by ear. The plan estimates
  about 30 MiB for the first version and would think again at 100 MiB. Every new version of a file stays in the history for good.
- B: the game computes its effects itself, and only the music is files. That is an estimated 900 to 1,200 lines of Java. The one
  effect tried took 437, of which its recipe is 19 and about 380 are a kernel that every further recipe would reuse. The first
  start would take minutes (about 9 for all 156 sounds, possibly several times off), and the takes would differ from those the
  owner approved.
- C: the build renders everything, and no audio file is committed. Every build would then need Python, the music's renderer and the
  instruments.
- *It changes* how close sound comes to the vector idea, what a build needs, and how the repository grows. After A, B stays open for
  the effects once their recipes stand still.

**Q4 ❔ What can the player change?** The accessibility guidelines ask for separate volumes for music and for effects (the report).
- A ⭐: a mute and two volumes: music; effects together with ambience.
- B: a mute and three volumes: music, ambience, effects.
- *It changes* how much new interface there is. The header's buttons already fill its width, so the plan first draws two layouts.

**Q5 ❔ What does raised speed do to sound?**
- A ⭐: the music keeps its tempo, and the crowd is limited in real time. At super fast the sounds heard many times a second fall
  silent and the rarer ones are spaced wider.
- B: sound speeds up with the game.
- *It changes* what a player who mostly plays fast hears.

**Q6 ❔ How does a pause sound?** The player's own acts are heard undulled in each option. A boss's standstill is near silence, and
the two must not be mistaken for each other.
- A ⭐: dulled, as under water or with covered ears. *In the catalogue.*
- B: slowing down. *In the catalogue* as a slowing to a full stop, which is nearer to a standstill.
- C: thinning to the ambience: the music gives way and the rain and wind stay. It can be joined with B, as "slowing and becoming
  ambient". *Not made yet;* round 2 can add it.
- *It changes* one of the owner's three wishes, and how a boss's largest moment stands out.

**Q8 ❔ What drives a boss's music?** Most bosses fight in phases, begun by health or by something else.
- A ⭐: the fight's own phases where it has them, shares of health otherwise. A layer that joined stays, even if the boss heals.
- B: health alone, for every boss, the twins included.
- *It changes* whether the music and the darkening board turn at the same moment. **With A, "music intensifying with boss health
  decreasing" is not heard in the first version:** its only boss is the twins, whose fight turns on falls. Until a later level it
  can be heard only in the catalogue's try-out. Q18 asks whether that is enough.

**Q11 ❔ May ambience be invented?** On The Storm Ridge wind and far thunder would exist in sound alone.
- A ⭐: yes, but it never sounds like something to act on.
- B: no, only what the game shows makes a sound.
- *It changes* whether the other levels can have a place in sound; most show little that would sound.

**Q12 ❔ Which licences may recordings have?**
- A ⭐: CC0 only. The pilot's recorded rain, wind and far thunder would have to be replaced before they ship.
- B: also public-domain material that asks for credit, and CC-BY, with a credits page.
- *It changes* how much there is to choose from. The sampled instruments need a notice either way.

**Q14 ❔ Which games should jTD sound near to?** The makers cannot hear, so only the owner can give a reference.
- A ⭐: the owner names two or three games, with a word on what to take from each.
- B: none; the sounds kept from round 1 become the reference.
- *It changes* how many rounds it takes to find the style.

**Q15 ❔ In what order do the other levels follow?**
- A ⭐: The Last Hour next, then the menu's order (The Amber Hive, The Labyrinth, The Rift, Iron Crossing). Time running backwards
  belongs to The Last Hour, and its boss changes phase by health.
- B: the menu's order from the start.
- *It changes* when the other two of the three wishes are heard in the game.

**Q16 ❔ How full is the first set?** The Storm Ridge can play 90 sounds; the button's click is left out, so 89 are built: a first
set of 41 (the brief's 41 less the click, plus the Nuke) and 48 more, mostly upgrades, spells and common enemies.
- The 48 were checked against the code: two need a small change to the game, about 12 lines, and 46 need none
  (`study/cue_sources_rest.md`). The plan's figures under "Where we are" give both sizes.
- A ⭐: all that the level can play, so that no spell or upgrade is silent beside one that sounds.
- B: the first set of 41 only; the rest is silent until later.
- *It changes* the first version's size: A has more than twice the effects to make and to hear.

**Q18 ❔ Which of the three wishes belong to the first version?**
- A ⭐: the calmer pause only. The other two come with the first level that uses them, by Q15 The Last Hour. Until then **music that
  grows as a boss's health falls is not in the game**, only in the catalogue.
- B: the pause, and health in the twins' fight too: one more layer is written, which grows as their health falls.
- C: all three, though no boss of The Storm Ridge turns time back.
- *It changes* whether the owner's first wish is heard in the first version.

**Q19 ❔ If the boss music made from a score is still rejected after two rounds, what then?**
- A ⭐: free recorded boss loops (CC0). They have no layers, so the music could follow the fight only by crossfades.
- B: a paid service, for the boss music only. **This reopens the owner's decision "nothing is paid for now"**, and its terms must fit
  a public repository.
- *It changes* how "epic" is reached if text is not enough.

**Q20 ❔ How does the project say who made the sound?** An expansion of The Binding of Isaac was review-bombed in November 2026 over
music that a model had made and nobody had declared (the report).
- A ⭐: openly, in the `README`: written by Claude, judged by the owner, every outside source named.
- B: only in this job's own ledger.
- *It changes* what a visitor to the public repository is told.

**Q21 ❔ May the blast that ends a wave be seen as well as heard?** Today a Burst tower drops its marks at the moment the wave ends,
so its last blast or bolt is never drawn. To be heard, the mark must be kept, and then it is drawn too. The Mortar already keeps its
own. With Q16 A the answer would also cover five more effects that are dropped the same way.
- A ⭐: drawn and heard. The missing picture looks like an oversight.
- B: neither, as today.
- *It changes* a picture in the game, not only its sound.

---

*After planning and implementation this document is updated, not deleted: marked implemented, its answered questions
turned into decisions, and what was put off named for a later version.*
