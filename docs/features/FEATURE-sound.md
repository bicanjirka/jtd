# Feature Request: Sound

> **Status: researched, a pilot round of sounds made and measured, heard by nobody yet; waiting for the owner.**
> The game itself is unchanged. This request says what is wanted, what is true today and what is undecided. How it
> would be built is in the separate plan proposal.

## Where we are

- ✅ The research is done (`docs/features/sound/reports/`), and so are the map of everything that could sound, the brief
  of the first set, and a study of the code.
- ✅ Round 1 of the sounds, a pilot for The Storm Ridge, is made and measured. **It is unheard**: no agent can hear, so
  nothing here says that any of it is good.
- ✅ The tools that make, measure and show sounds exist. Their check from outside is still running.
- ❔ Twenty questions wait under "Open questions".
- Next, in this order:
  1. **Listen** in the catalogue page (link to follow), in sittings of fifteen minutes at one loudness, on laptop
     speakers and on headphones: first the busy wave with each choice of music, then the twins' eight tunes and their
     fight, then the blind comparisons, the three try-outs and the single sounds. Give each a verdict and a few words.
  2. **Answer the questions.** Q2, Q6, Q8 and Q19 are easier after listening; the others do not depend on it.
  3. The answers are written back here, the plan is adjusted, and only then is anything built.

Status marks: ✅ settled, ❌ dropped, ❔ needs the owner's answer, ⭐ the recommended option. A path that starts with
`study/` or `reports/`, or a bare name such as `sound-map.md`, is under `docs/features/sound/`.

## Summary

The game gets sound: music, ambience and effects. The player hears what they did, what they must not miss, and the place
they are in. Each level has music and ambience that belong to it, boss fights have music that follows the fight, and a
full wave stays readable by ear because most small things are quiet, varied and limited. The first full set is made for
The Storm Ridge. The owner judges every sound by ear.

## Current state (what exists today)

**The game is silent**
- There is no audio code, no audio library and no audio file. The compile dependencies are SLF4J and Logback
  (`study/build_and_rules.md`, "The build").
- The game has no binary asset of any kind: art is vector, drawn by code, and `src/main/resources` holds three text
  files. The repository does hold pictures, but only in its documents: 80 of the 96 MiB it tracks (measured Dec 23).

**How a happening reaches the player** (`study/presentation_path.md`, `study/combat_events.md`)
- Most of what is seen is **state, looked at again in every frame**. A tower or an enemy notes the tick at which
  something happened, and the frame build finds that note about 60 times a second and works out its age (ADR 0027).
- So one blast is found in many frames, a note has no id (enemies have one), and an enemy keeps only the latest tick of
  each kind of moment: two crits between two looks are one.
- **There is no stream of "what just happened".** The few true notifications are these:

  | Told today | What it says | What it leaves out |
  |---|---|---|
  | Money, lives or score changed | the new state | the cause, the enemy, the place |
  | A payment was refused | that it was | which purchase |
  | An enemy's walk ended, killed or leaked | the walk, its bounty and lives | place, kind and rank |
  | Wave or round changed; level decided; results due | that it happened | what changed |
  | The hit feed (`HitFeed`) | landed hits and periodic damage per enemy, 512 of each at most | who dealt it; dodges |

- The hit feed has **one consumer**, the damage numbers: whoever reads it empties it. It is off while they are off.
- A slow window thread skips frames, so what lives for one frame can be missed there.
- What nothing tells anyone: a shot leaving, a shell landing, a tower being iced or jammed, a stream or a field starting
  and stopping, a cast that worked, a boss arriving or changing phase, a standstill beginning or ending, pause and speed
  changes, a level being loaded or left.

**The clocks** (`study/flow_and_bosses.md`, "The clocks")

| Clock | What runs on it | In pause | In a standstill | At raised speed |
|---|---|---|---|---|
| Ticks, 20 a second at normal | the simulation: casts, effects, the twins' ten seconds | stops | stops | faster |
| The wall clock | a standstill, the board going dark, damage numbers | runs on | runs on | the same |

- Fast is 3.33 times normal (67 ticks a second), super fast 16.7 times (333). At super fast, several pass between
  frames.
- Pause stops ticks only; frames go on. Building, buying and selling work in pause; a spell cast then lands on the first
  tick after it. Between waves the pause key sends the wave instead of pausing.
- An open question ("leave the level?") pauses the game, and a lost level pauses itself.
- **A standstill** is a boss holding the game still, 1.2 to 4.8 seconds by its occasion, the same at every speed. A
  pause does not stop its clock, and the player can skip it. Only a fight's last loud phase has one, and only five
  fights stand still at their end; the twins' fight does not.

**The player's acts, and where each is first known to have worked** (`study/ui_settings_saves.md`)

| Act | Known at once, on the window's thread | Known only in a later tick |
|---|---|---|
| Place, buy, switch, downgrade, sell | yes | |
| Pause, speed, view switches, taking a spell in hand | yes | |
| Cast a spell | | yes; only a refusal is reported back |
| Send a wave | | yes |
| A purchase without the money | yes, one report for all of them | |
| A click on a cell that cannot be built on | ends placing; reported to nobody | |

**What a level, a wave and a boss fight offer a listener**
- The wave's number, its start and its end, the lives, the outcome and the round bonus can be read at any time.
- "Few lives left" is not a notion of the game. The levels start with 3 to 5 lives, shown as hearts.
- There is no weather: the rain on The Storm Ridge is the ground's pattern, and wind and thunder do not exist.
- A boss's health, its phase and the phases ahead can be read, but only on the game loop's thread. A phase may begin by
  health, by time, by a split, by the called enemies being gone, by a named moment or by a place reached.
- **The twins of The Storm Ridge.** The Thunder opens the last round; the Lightning enters after a gap in its lane's
  script. The board stays calm while both stand. As one falls the game stands still once, the board goes black and the
  rain stops. The other then counts 200 ticks: ten seconds at normal speed, 3 at fast, 0.6 at super fast. A Freeze or a
  Silence on it holds the count. If it still stands at the end, it calls the fallen one back, once a fight, and the
  board is dark with the rain back. The share counted can be read; no second of it is announced.
- The common enemies of The Storm Ridge are Walkers, Knights, Runners, Couriers, Skirmishers, Relays, Yetis,
  Juggernauts, Golems and Mites, beside its own Rainclouds, Raindrops and Gales (`StormRidgeLevel`). No Ghosts.
- **Time turned back** happens in two forms. The Keeper's turn on The Last Hour holds the game still, 1.5 to 4.5
  seconds. A Timekeeper's Rewind (every 7 s) and the Obelisk's passive upgrade Yesterday (every 35 s) hold nothing.

**Settings and what is kept**
- `saves/settings.properties` keeps two choices, damage numbers and board readouts. Its rule is that every setting goes
  there and that a settings menu, once there is one, shows these values (`PlayerSettings`).
- There is no settings menu, and no slider anywhere in the game. The two choices are header buttons with a key each.

**The life of the window**
- Closing the window ends the program at once. No step closes anything in order.
- The game opens on the level menu. **No game loop runs there**, so nothing that follows the loop is alive in the menu.
- The game plays on when its window loses focus or is minimised; only a spell in hand is put down.

**The build and the rules** (`study/build_and_rules.md`)
- A player needs JDK 25 and Maven: `mvn package`, then `java -jar target/jTD.jar`. No installer or download exists.
- Continuous integration runs the whole suite on Linux with a virtual display, most likely without a sound device.
- The map of what each package may import bans `javax.sound` nowhere, and a new top-level package passes it. Whether
  sound counts as user interface is written nowhere.
- `docs/DESIGN.md` already rules on what any new part touches: one owner per piece of state, one published snapshot
  between threads, no interface without a second user, tables of content checked complete when built, and chance as an
  input. Only one class may create random numbers.
- Content that cannot be loaded stops the game at start; an unreadable setting is only logged. Which of the two a
  missing sound file is, nobody has said.
- Tests guard what decides the game and what the player may know, never looks (ADR 0025). They run headless and by
  explicit ticks. No test has a sound device, and no part of the test setup expects one.

**The tools the project has**

| The project can | For sound, today |
|---|---|
| Render any look headless to a picture or a film (`PreviewBoard`) | nothing renders what a moment sounds like |
| Repeat a headless play exactly from its seed and actions | no list of what happened in it, with times, is written |
| Trace every hit and effect on a chosen enemy | towers' shots, building, money and waves are not in the trace |
| Reach any moment with the dev panel, tune numbers live | no volume, no sound to play, no view of what sounded |
| Measure ticks, frames and panels against a budget | nothing outside those calls: no thread, no delay to the ear |
| Judge a look by a written process (`jtd-visual-polish`) | no such process for sounds |

**What this job has made, outside the game's code**
- **The sound map** (`sound-map.md`): every happening with a tier or a reason for silence. It finds **156 distinct
  sounds** for the whole game before variants, music not counted, and at most **94 on The Storm Ridge**, counting
  every common enemy the game has.
- **The brief of the first set** (`first-set.md`): 41 sounds, a palette, a level of loudness for each class, two
  directions of level music and the twins' music as layers.
- **Round 1, the pilot**, all of it unheard:
  - 16 sounds from code, 61 files with their variants and second takes; five of them also from free recordings;
  - the level's music in two directions, three layers each, 85 seconds;
  - the boss's music as eight tunes of eight bars, and one full fight in seven layers.
- **The measuring script** (`tools/sounds.py`). A blind trial planted 19 faults among 28 items (`journal.md`, 23:50):

  | Kind of fault | Found by the script alone | Found by an agent with the script and its own measurements |
  |---|---|---|
  | Technical: a click, clipping, a cut tail, a bad loop join | 8 of 8 | 8 of 8 |
  | Against the brief: too long, too loud, too bright | 2 of 5 | 5 of 5 |
  | Of character: a pulse in the rain, a repeat, the wrong message | 0 of 6 | 6 of 6 |

- That trial was not fully blind; a second one is running. No trial says whether a sound pleases, fits or tires.
- **The catalogue**: a private page that plays every sound with its variants, a busy wave over rain and music, the
  twins' fight by its events, blind comparisons and three try-outs, and keeps the owner's verdicts.

## What this feature adds

### What the player hears

Every happening is in one of these groups. The full list is `sound-map.md`.

| Group | Examples | How it behaves |
|---|---|---|
| **Always heard** | a life lost, a boss's arrival and phases, victory, defeat | loudest; the rest may step back |
| **The player's own acts** | building, selling, a spell, a refusal, a button | at once, never dropped |
| **Announcements** | a wave starts or ends, a spell is ready, a tower is stopped | once an occurrence |
| **The crowd** | shots, blasts, small deaths, splits | short, quiet, several variants; many at once are heard as few |
| **Continuous** | rain, a flame stream, burning ground, a jamming rumble | one sound a kind, however many sources |
| **Silent on purpose** | damage over time, effects, heals, steps, a kill's money, hover, selection | the eye has them |

- **Nothing repeats exactly.** A frequent sound has three to six variants that differ by more than pitch.
- **A full wave stays readable.** However many towers fire, the crowd never covers what must be heard.
- **A tower's upgrade can be heard** where the map says so, and a higher rank dies lower and longer.
- **Big moments have sounds of their own**: the Nuke, a player's spell, a boss's signature move, a level's end.
- **Each level has a place in sound**: its own ambience, and music that belongs to its lore; one motif ties all six.
- **Music follows the game**: calm while the player builds, fuller in a wave, urgent late or when lives are lost.
  Whether a level has music at all is Q2.
- **A boss fight has its own music, and it follows the fight's events**, never a clock: a layer for each twin that falls
  away as the twin falls, near silence while the count runs, a return with more force after a rebirth, and an ending. It
  may not give away which way the count will end.
- **Thunder means one thing at a time**: far weather before the twins come, the boss while they live.
- **The three wishes for the mix**, each doable by the research's reading and each with a try-out in the catalogue:

  | The owner's wish | What the player would hear | What can go wrong |
  |---|---|---|
  | Music grows as a boss's health falls | a layer joins at each step | a boss that heals makes layers come and go |
  | Pause calms the sound | all dulls as under water, or slows and sinks | slowed, it resembles a standstill |
  | Time turned back plays backwards | the last seconds heard, reversed | the small rewinds are too frequent |

The Keeper's turns are rare and hold the game still, which suits the third wish. The Timekeepers' rewinds and Yesterday
would get a short reversed sound of their own instead, though the owner's words name the enemies' rewinds too.

### What the player can change

At least a way to silence the game, kept between runs. How much more is Q4.

### What the owner and the agents need for working on sound

- To hear any sound in the running game without rebuilding it.
- To see which sounds played in a moment and which were held back, and why.
- To get the sound of a whole wave or a fight as a file, without a sound device and the same each time.
- To change a sound and hear it in its context within a minute.
- To know from every sound where it came from and under what licence.

### Out of scope for the first version

- Speech, and creatures' voices beyond stylised sounds.
- The other five levels' own music and ambience, if Q1 goes the recommended way; a jukebox or a theme for the menu.
- Sound that changes what the game decides, and any sound that says more than the player may see.
- Anything paid for.

### Where each of the owner's wishes is

| Asked (`request.md`) | Here |
|---|---|
| Background music, ambience, effects; each level, happening and big moment | the groups above; Q1, Q16 |
| Variants, layering, looping, mixing; depth without overwhelming | the groups above, Q5 |
| Epic boss fight with epic music, phases and effects in the music | above, Q8, Q19 |
| Lore-accurate music and ambience for each level | above, Q1, Q11, Q15 |
| A page that lists everything, plays, loops and layers, for feedback in rounds | made; "Where we are" |
| Sound made as the art is, from text and not from files | Q3 |
| The owner's ElevenLabs account, and what else there is | "Decisions made"; `reports/` |
| Can Claude judge sound as it judges pictures | no; "Decisions made" and the blind trial above |
| Music by a boss's health, a calmer pause, time running backwards | the three wishes, Q6, Q8, Q18 |
| How an AI should do such work; other sources, banks, tools and skills | `reports/` |
| How it joins the architecture with little refactoring; the tools it needs | the needs above; the plan proposal |

## Interconnections

- **Floating damage numbers** (`FEATURE-floating-damage-numbers.md`). They are the hit feed's one consumer, so a second
  reader would take hits from them. Their switch and kept choice are the precedent for a player's setting. That
  request put a settings menu off until a second setting exists, and named sound as one; two exist now, and no menu.
- **Enemy look polish** (`FEATURE-enemy-look-polish.md`) works on the branch `enemy-look`, seven commits ahead of `main`
  on Dec 23, and is changing how enemies and their moments are drawn. Sounds should be judged beside the new looks.
- **Board clarity** (`FEATURE-board-clarity.md`) settles each boss's light and the moments of its fight. A boss's sounds
  answer the same moments.
- **The second balance pass** (`FEATURE-balance-after-next-gen-towers.md`) and every balance tool play thousands of
  headless rounds. Those must stay silent, cost nothing more and repeat exactly.

## Constraints and open risks

**The game's own rules**
- The engine is headless and must stay so. `GameHost` is its only channel to the window and is not widened in advance.
- Sound must not draw from the game's random source or change any order: a seeded play ends the same with or without it.
- State crosses threads as one finished snapshot. No owner is named for a sound thread.
- The budgets hold: tick 1 ms, frame build 2 ms and 1 MB (p99). The harness sees the tick, the frame build and the
  panels only, so work done anywhere else would pass it unseen.
- Sound may tell no more than the player may know: an invisible enemy gives no new sign of itself.
- `GameEngine` has 567 lines and `TowerDefense` 554, of 600 allowed. `TowerDefense` already owes the rule on how many
  types a class may know, and that list may only shrink.
- After the outcome the board plays on: enemies act, towers are silent. What is heard then, nobody has decided.

**What no rule covers yet**
- Binary files in the repository, the size of the jar, a new runtime dependency, and how licence notices travel.
- What happens without a sound device, or when one is unplugged in play.
- Closing a sound device, since nothing is closed at exit.

**Playback in Java** (from `reports/`; sources there)
- The JDK reads WAV, AIFF and AU only. Compressed music needs a decoder, which has a licence. MP3 leaves gaps in loops.
- Left at its defaults the JDK holds back half a second of sound or more. **The delay to the ear is unmeasured.**
- **A trial in plain Java, Dec 23** (`study/java_spike.md`; nothing but zeros was sent to the machine's line):
  - A decoder in pure Java gave every loop back exactly, once its output was cut to the length the file states: left
    alone it returned 162 to 993 frames too many at the end. It reads Ogg Vorbis only, and its jar carries no licence
    file.
  - Mixing a busy wave took about 0.3 % of one processor core and allocated nothing while it ran. The Java mix matched
    a reference to one unit of 32,768.
  - The machine's line played buffers of 10 to 100 ms without gaps; 5 ms did not play. Under heavy load one block of
    the mix came 51 ms late.
  - Ogg Vorbis put a step at the start of short effects; kept lossless they are exact.
  - One effect's recipe was written again in Java, in 437 lines, and its measures matched the Python render's. All of
    them would be an estimated 900 to 1,200 lines, and rendering all 156 planned sounds about 9 minutes of one core,
    possibly several times off.
- **Only Windows was tried**, for the browser page and for the tools. macOS and Linux are untested.

**Licences**
- Three of the five recorded rivals in the blind comparisons could not ship under "CC0 only": the far thunder and the
  wind are public domain with credit asked, the rain carries only a Public Domain Mark (`ledger.md`). The other two are
  CC0.
- The hybrid level music and the twins' music use sampled instruments under MIT, whose notice must go with the sound.
- The music's renderer and its 38 MB of instruments lie outside the repository, so a fresh clone lacks both.

**The bets**
- **Sound made from text may not satisfy the owner's ear.** One maker kept about one realistic sound in three from code,
  nine of twelve music beds made from code failed by ear, and ten of 95 tunes were loved (`reports/`). The fallbacks are
  free recordings now, and a paid service if the owner ever allows it.
- **The epic boss theme is the hardest of these**, and round 1 is its first test.
- **The owner's listening time is the scarce resource**: 3 to 9 hours for the whole game, by the report's estimate.
- An agent can prove a sound faulty, never good. The agents' judging of round 1 has the same limit.
- A brief can be wrong about the game. The first set's said that the board darkens as the twins enter, that Ghosts
  walk The Storm Ridge, that the fight ends in a standstill and that a twin can be called back twice. The study of the
  code found each wrong; the brief is corrected, and the sounds made before that were briefed with the errors (the
  arrival's sound above all).

## Decisions made

Answered by the owner on Dec 22 and 23, 2026 (`request.md`, `journal.md`).

- ✅ **This job ends with this request and a plan proposal.** The feature is built later. *Changed on the way:* the owner
  first wanted to approve the sounds before the code was studied, then moved that approval behind the documents, to
  listen on return and iterate from there.
- ✅ **The first full set of sounds is for The Storm Ridge.**
- ✅ **Nothing is paid for now.** The ElevenLabs account is on its free plan and serves as a sketchpad at most: by the
  research's reading its terms bar raw files in a public repository on any plan. *Turned down:* the
  owner making pieces there by hand.
- ✅ **Tools are installed inside the job's folder only.**
- ✅ **One small local AI model may be tried, at calm times.** It waits for the owner's account and two licences.
- ✅ **Round 1 is a pilot**: about sixteen effects from code, five of them a second way from free recordings, the level's
  music in two directions, the boss's music as eight tunes and one full fight. The rest follows the owner's verdicts.
  *Replaced:* an earlier brief of some hundred files before the first listening.
- ✅ **The owner judges every sound by ear, in the catalogue.** Nothing is called good on measurements.
- ❔ **The three wishes for the mix** were asked as "tell me if doable". All are. They are wishes, not yet scope: Q18.

## Open questions

Each can be answered in one line, such as "Q1 A". Q1, Q3, Q4, Q12 and Q16 shape the plan most.

**Q1 ❔ What is the first version?**
- The towers', interface's and signals' sounds are shared by all levels; music, ambience and bosses are not.
- A ⭐: the whole system with the full set for The Storm Ridge. The shared sounds work on every level; the other five
  levels' own music, ambience and bosses follow in rounds, and are silent until then.
- B: nothing ships before all six levels are complete.
- *It changes* when the game first makes a sound, and whether 3 to 9 hours of listening come before that or after.

**Q2 ❔ What music does a level have, and are effects invented or recorded?** This request cannot settle it; only
listening can, so there is no ⭐.
- Music, in the catalogue's busy wave: **A** none, the place alone; **B** a small patterned ensemble computed from code;
  **C** a hybrid score of sampled instruments and a synthesizer. The boss has music in each case.
- Effects, in the five blind comparisons (rain, wind, far thunder, the clap, the mortar's blast): **from code** or
  **from recordings**, each for itself.
- *It changes* how the rest of the set is made. With A there is also less to make and to store.

**Q3 ❔ What lies in the repository?** The owner asked whether sound can keep to "all are rendered from vectors".
- Today a player builds the game with a JDK and Maven alone. Making this sound needs Python and, for the scores, a
  renderer and 38 MB of instruments.
- The pilot's sizes, measured on Dec 23:

  | Part of the pilot, one way of making each | Files | Size |
  |---|---|---|
  | 13 short effects and signals, with variants | 46 | 1.8 MiB (the short ones uncompressed) |
  | Rain, wind and far thunder from code, at sketch length | 6 | 1.8 MiB compressed |
  | The level's music, three layers of 85 s | 3 | 4.1 MiB (B) or 4.4 MiB (C) compressed, 43 MiB uncompressed |
  | The twins' fight, seven layers | 7 | 2.7 MiB compressed |

- The report estimates 60 to 100 MB compressed for the whole game, and 0.5 to 0.9 GB uncompressed. The repository's
  packed history is 229 MiB today, and every new version of a binary file stays in it for good.
- A: finished audio files are committed beside the text they were rendered from.
- B: the game computes its effects itself from recipes, and only the music is files.
- C: everything is rendered by the build, and no audio file is committed.
- The trial's facts (above): B is possible, at the price of about a thousand lines of signal code kept in step with
  recipes that still change with every round of listening, minutes of rendering at a first start, and takes that
  differ from the ones the owner approved, since Java draws other random numbers. C would make every build need
  Python, the renderer and the instruments.
- ⭐ A for now, with only sounds kept by ear committed, short ones lossless and long ones compressed, and a size at
  which to think again (the plan proposes 100 MiB). B stays open for the effects once the recipes stand still.
- *It changes* how close sound comes to the vector idea, what a build needs, and how the repository grows.

**Q4 ❔ What can the player change?** Whatever it is, the choice is kept between runs.
- A settings file exists; a settings menu and a slider do not. The header's buttons fill the side panel's width.
- Accessibility guidelines ask for separate volumes for music and effects (`reports/`).
- A ⭐: a mute, and separate volumes for music, ambience and effects.
- B: a mute and one volume.
- *It changes* how much new interface the feature brings. The plan mocks the layout.

**Q5 ❔ What does raised speed do to sound?**
- Fast is 3.33 times normal and super fast 16.7 times. The twins' ten pulses then take 3 s and 0.6 s.
- A ⭐: the music keeps its tempo, and the crowd's sounds are limited in real time, so that at super fast only
  announcements and large moments remain.
- B: sound speeds up with the game.
- *It changes* what a player who mostly plays fast ever hears.

**Q6 ❔ How does a pause sound, and how a boss's standstill?** Both pause forms can be tried in the catalogue.
- The two must not be mistaken for each other. The player can build and sell in a pause, and those acts still answer.
- A ⭐: a pause dulls everything, as under water; in a standstill the music falls to near silence.
- B: a pause slows everything down until it sinks and stops; a standstill as in A. The two are nearer to each other.
- *It changes* one of the owner's three wishes, and how a boss's largest moment stands out.

**Q7 ❔ What is heard while the window is not in front?** The game plays on when it loses focus.
- Players of other games often ask for silence then; the evidence is forum posts only (`research_notes/`, craft).
- A ⭐: silence until the window is active again.
- B: sound plays on, so a player in another window hears a life lost or a wave's end.
- *It changes* whether the game can be followed by ear from another window.

**Q8 ❔ What drives a boss's music?**
- Most bosses fight in phases, begun by health or by something else. The twins' fight turns on a fall, not on health.
- A ⭐: the fight's own phases where it has them, shares of health otherwise. A layer that joined stays.
- B: health alone, for every boss.
- *It changes* whether music and the darkening board turn at the same moment.

**Q9 ❔ What is heard outside a level?** No game loop runs in the menu.
- A ⭐: silence, in the first version.
- B: a theme of its own, or the last level's ambience going on.
- *It changes* whether one more piece of music is needed, and whether sound must live without a level.

**Q10 ❔ Is there a warning at the last life?** The game has no such notion today. Levels start with 3 to 5 lives, and
one heart left is already visible.
- A ⭐: yes, heard once as the lives fall to one.
- B: no; each lost life is heard anyway.
- *It changes* whether sound brings a new idea into the game, and whether that moment also needs a clearer sign.

**Q11 ❔ May ambience be invented?** On The Storm Ridge wind and far thunder would exist in sound alone.
- A ⭐: yes, ambience is sound's own share of the lore, but never sounds like something to act on.
- B: no, only what the game shows makes a sound.
- *It changes* whether the other levels can have a place in sound at all; most show little that would sound.

**Q12 ❔ Which licences may recordings have?** The game has no file for notices today.
- A ⭐, until decided: CC0 only. Of the pilot's recordings, rain, wind and far thunder would be replaced.
- B: also public-domain material that asks for credit and CC-BY, with a credits page.
- *It changes* how much there is to choose from. The sampled instruments need an MIT notice either way.

**Q13 ❔ Is "sound is never the only signal" a rule?** `docs/UI.md` §3.3 says it of colour. Some players play muted.
- A ⭐: yes. Whatever is heard and matters can also be seen.
- B: no; a sound may carry a fact alone.
- *It changes* whether a new warning always needs a sign on screen too.

**Q14 ❔ Which games should jTD sound near to?** The makers have no reference by ear; only the owner can give one.
- A ⭐: the owner names two or three games, and one word on what to take from each.
- B: none; the sounds kept from round 1 become the reference.
- *It changes* how many rounds it takes to find the style.

**Q15 ❔ In what order do the other levels follow?** The menu's order is The Amber Hive, The Labyrinth, The Last Hour,
The Storm Ridge, The Rift, Iron Crossing.
- A ⭐: The Last Hour next, since time running backwards belongs to it; then the menu's order.
- B: the menu's order from the start.
- *It changes* when the third wish can be heard in the game.

**Q16 ❔ How full is the "full set" for The Storm Ridge?** The brief holds 41 sounds; the map up to 94, the rest being
mostly upgrades, spells and common enemies.
- A ⭐: all that the level can play, so that no spell or upgrade is silent beside one that sounds.
- B: the 41 of the brief; the rest stays silent until later.
- *It changes* the first version's size: more than twice the effects to make and to hear.

**Q17 ❔ Is sound on at the first start?**
- A ⭐: on, at a moderate volume.
- B: off until the player turns it on.
- *It changes* what a returning player meets after the update, and whether a new player learns that there is sound.

**Q18 ❔ Which of the three wishes belong to the first version?** No boss of The Storm Ridge turns time back.
- A ⭐: the boss's music and the calmer pause come first; sound running backwards comes with The Last Hour's set.
- B: all three at once.
- *It changes* whether the first version carries a mechanic that its own full level never uses.

**Q19 ❔ If the boss music made from a score does not convince after two honest rounds, what then?**
- A ⭐: free recorded boss loops (CC0). They have no layers, so the music could follow the fight only by crossfades.
- B: a paid service for the boss music only. It reverses "nothing is paid", and its terms must fit a public repository.
- *It changes* how "epic" is reached if text is not enough.

**Q20 ❔ How does the project say who made the sound?** A known game was review-bombed in November 2026 over music made
by a model and not declared (`reports/`).
- A ⭐: openly, in the `README`: written by Claude, judged by the owner, every outside source named.
- B: only in the job's own ledger.
- *It changes* what a visitor to the public repository is told.

---

*After planning and implementation this document is updated, not deleted: marked implemented, its answered questions
turned into decisions, and what was put off named for a later version.*
