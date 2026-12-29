# The bosses' sounds

The brief of round 8. The owner asked for it on 2026-12-25: every boss gets an entrance, a fall, phases, moments and
effects of its own, by its lore and identity, as the twins have them. The storm's twins are the
measure and keep the sounds they have (`first-set.md`, section 5). Levels, formats and the key are section 4's there. The catalogue reads the tables below.

**All of them are kept and in the game** since 2026-12-26 (`verdicts/2026-12-26.json`) but the Keeper's clock. **A boss to come** plays `boss.phase` in a
standstill and `boss.down` at its end until it has its own, and nothing else.

## What holds for all

- **A family is one being.** Every sound of a boss is made from the same few things, named under its heading; a listener who knows two of its sounds should
  know the third. Between bosses those things differ: see "Told apart".
- **The arc.** The entrance says who comes, and no more. Each phase says what is different now. The signature says what the player can do about it. The fall ends the
  story its lore tells; it is never a mere explosion, and seldom a triumph.
- **Time 0 of a file is the tick of the change.** Where the picture's blow comes later, the file holds it at the time given ("blow at 1.2 s"). A one-shot answers at
  once all the same: something is heard within 0.1 s of a kill.
- **An entrance** begins as the boss goes live, up to a cell outside the board: and the picture bursts at that moment: a new entrance has its blow at 0 s. The ones that swell first and have it at the time given were kept so by the owner in round 8.
- **A standstill** (the last phase 2.4 s, an ending 3.6 s) stops every loop and lowers any music but the fight's own by 24 dB, so its sound stands alone and carries it. In the last
  phase the boss gathers for 1.2 s and breaks out at 1.2 s; in an ending it falls at 1.8 s. The player may skip it, so nothing new begins after the blow.
- **The round's signals wait for a fall.** `sig.wave.clear`, `sig.victory` and a spell's ready chime begin as an ending's standstill is over, and 3 s after a fall in play. What a fall in play still has to say after 3 s is soft enough to lie
  under them.
- **The towers' stops wait for the blow.** Where a boss stops towers at the break of a standstill, `tw.stopped` is heard at the break and not as it begins.
- **A jamming boss keeps `loop.jam`**, the owner's one scheme for every jammer; its own loop lies over it and does not say "jammed" a second time. Not the Minotaur: under its low bellow the jam's growl is heard as a crackle (the owner, round 8).
- **A phase that begins in play** breaks out at once: its blow is at 0 s, under the towers' fire.
- **A wind-up is a loop** in its kind though it is heard once: it must stop as the cast is broken. It rises through its whole length, which is a little longer than the cast,
  and is never heard to come round. It has no start and no end file. Its flag at the wrap stands, with that reason.
- **Levels.** Entrances, phases and falls are `big`. What comes every few seconds is `few`. A signature is `signal`. Loops are `loop`, and what the game puts them at is
  the mix's; a state in which the player must act now is made at -22 LUFS integrated. Where a row differs it says so.
- **No two loops of the game share a length**, or they would come round together. A wind-up, which never comes round, may.
- **No voice speaks, sings or screams.** A breath, a growl or a snort of an animal is allowed where the row names it.
- **High and thin is the owner's dislike**: glass, steel, sparks and bells have a body under them and their top is held down.
- **What the player may not know stays unsaid:** what a boss will do next before its wind-up shows it, a body not yet on the board, how much a hidden store holds.

## Told apart

| Boss | Made of | Moves as | Never |
|---|---|---|---|
| Warden | wax wings, honey, dry resin | a hum of many wings that is hers | stone, ice, crystal |
| Keeper | brass clockwork, glass with mass, dry sand | clicks, runs back, stops exactly | a tick that counts down |
| Colossus | cast iron, rivets, a furnace behind a door | one iron step, a door | bronze ring, bell |
| Molten Core | white-hot metal, crust, slag | a naked flame that runs | iron door, lava bubbles |
| Monolith | one old resonant stone, hollow with light | set down softly, dragged | rubble, the Obelisk's knell |
| Talos | bronze plate, hollow, no breath | plates that slide and seat | a tolling note |
| Minotaur | an animal: breath, hoof, horn, hide | gallops on flagstones | bronze, human roar |
| Haunting | cloth and cold air, nobody inside | a breath drawn here and let out there | bell, choir, footsteps |
| Pilgrimage | a small warm handbell, lantern glass, wood, feet | tolls and is answered | a big church bell, a count |
| Last Lap | light quick feet, cloth, a short breath, a fuse | runs, doubles | electric zip, hooves |
| Grandmaster | ivory and turned stone on a board | pieces set down with care | wooden knock |
| Blackout | mains hum, relays, lamp glass, iron legs | switches | lightning, thunder |
| Citadel | cut blocks, locks, fire in a keep | slides up and locks | loose scree, bronze |
| Immaculate | glazed porcelain, water, petals, large soft wings | pours, closes, opens | glass shards, bells |
| Vigil | wax and flame, stained glass, plate, one sword | a wick takes, a window opens | a pulse on D, choir |
| Long Winter | thick low ice, deep snow, a huge slow breath | breathes out, creaks | the captive yeti's roar, thin bright ice |
| Caldera | hot basalt, a furnace deep in it | a stone door opens and slams | metal, gravel |
| Landslide | cold earth stone, roots, pebbles, pines | splits, rolls, lies down | heat, cut blocks |
| Untouchable | one thin blade, felt, a boot, air | one stroke after stillness | heavy plate, a boom |
| Regrowth | sinew, wet leaves, roots, torn hide | tears, drags, sprouts | hum, warmth, fire |

## The sounds

The studies in `audition/b8/study` (not in git) call some of them otherwise: `yeti` is here `winter` (its `winter` is `stands`), `magma` `caldera`, `golem` `landslide`, `fencer` `duellist`, `salamander` `regrowth`, `grandmaster` `king`, `falls` `fall`. Where they differ, this brief wins.

"Heard", "Kind", "Var", "Way" and "R" are `first-set.md`'s. "Way" is where to begin: natural matter from the model, game-like from code, a layer of the other where one alone
falls short. A second version is made only where the direction is truly open.

### The Warden (The Amber Hive)

The queen of a hive that was deceived into guarding her: grave, attended, never alone. She seals herself in amber to heal and be born again; the brood feeds her through cords, and the
player must crack the shell before the amber is full. **Things:** a low hum of many wings, wax, thick honey, dry light resin.

| Id | What it must say | Heard | Kind | Var | Way | R |
|---|---|---|---|---|---|---|
| `boss.warden.arrive` | A queen comes, borne by her whole hive; the comb hums because she stepped on it. Wings of wax, no roar | r | one-shot, under 4 s; blow at 1.2 s | 1 | code and model | 8 |
| `boss.warden.seal` | Thick honey closes over her and hardens: she has withdrawn where you cannot reach her | r | one-shot, under 1.8 s; blow at 0 s, shut by 0.8 s | 1 | model | 8 |
| `boss.warden.sealed` | A heart in amber drinks through cords: slow thick gulps, muffled, warm, not peaceful. Nothing in it climbs | while she lies sealed and her shell holds, 10 s at the most | loop, 5.5 s; level -22 LUFS integrated | 1 | code | 8 |
| `boss.warden.shell` | You broke her cradle: brittle dry resin bursts in big flakes, and the hum inside lies bare | r | one-shot, under 1.4 s; blow at 0 s; level `signal` | 1 | model | 8 |
| `boss.warden.hatch` | She comes out larger than she went in: new wings, still wet, unfold and shake dry | r | one-shot, under 1.8 s; blow at 0 s | 1 | code and model | 8 |
| `boss.warden.frenzy` | The queen has lost her patience: the hum is drawn tight, then dry wings break out burning | r | one-shot, 2.4 s; blow at 1.2 s | 1 | code | 8 |
| `boss.warden.wings` | Two scorched wings that will not stop: she runs, and twice as fast | while she runs, up to a minute | loop, 4.1 s | 1 | code | 8 |
| `boss.warden.fall` | The hum loses its queen, voice by voice, and honey closes over her for good | r | one-shot, under 5 s; blow at 1.8 s | 1 | code and model | 8 |

**Her music** (`mus.warden`, G Phrygian, 168 BPM; `recipes/M10/warden.py`; the owner's notes in `verdicts/2026-12-29-warden.json`) is dark neurofunk: at half time as she walks, at full time in her frenzy, with the
tavern's song in low cellos and in the bass. It is the sketch of `recipes/M10/warden_neuro.py`, cut where it stands still anyway, with nothing composed anew. `walks` until her first seal, `sealed` in each seal, `again` between
them, `breaks` as the game stands still before her frenzy, `runs` to her fall; `intro` and `end` frame the fight. Each seal begins at the first note of `sealed`, whose first seven bars are the ten seconds she lies there at normal
speed. `breaks` lasts six beats, 2.14 s, and sets in on the next beat: `runs` begins about as the standstill of 2.4 s ends (`TurnLengths`). **Who changes the tempo, the seal's length or that standstill breaks it.** Under her own
sounds the music does not step back, since it tells the same moments, and `boss.warden.sealed` lies 12 dB lower than it was made: it has a heart too, which covered the one of the music.

### The Keeper of Hours (The Last Hour)

A walking hourglass come to collect the hours it was promised: calm, exact, never angry. Everything done to it, it can undo: seconds, then the hour, then the glass itself. **Things:** a tall
clock's brass, sand through a narrow waist, thick glass, a mainspring. Turning back is one gesture in three sizes: everything is sucked backward and ends on a clean tick.

| Id | What it must say | Heard | Kind | Var | Way | R |
|---|---|---|---|---|---|---|
| `boss.keeper.arrive` | The hour strikes, once and exactly, and sand begins to run: something has come to collect. A clock's strike: the hammer and the works are heard, the note short and dry, never a toll | r | one-shot, under 4 s; the stroke at 0.55 s | 1 | code | 8 |
| `boss.keeper.clock` | Dropped, and not in the game: the owner wants no background sound from a boss beside its music. It was: a clock that does not hurry: single grains of dry sand through a narrow waist, slow enough to be told apart, never a wind, small brass ticks at uneven places so that nothing is counted | while it walks | loop, 13.9 s; three ticks in it at the most, whose level sets the file's: the grains lie under them, and the whole under its class | 1 | code | 8 |
| `boss.keeper.winds` | The sand runs up, a mainspring is wound: stop it now | every 15 s | loop, 1.7 s, a wind-up of 1.5 s; level `signal` | 1 | code | 8 |
| `boss.keeper.turns` | What you did is undone: three seconds run backward and end on one clean tick. Sand and clockwork only, no tone of stone: `tw.obelisk.yesterday` is the player's own way back | every 15 s | one-shot, 1.5 s; level `signal` | 1 | code | 8 |
| `boss.keeper.hour` | It skips the time between here and there, and then the whole hour pours back: hands whirl to 0.8 s, it lands on brass at 2.03 s, a pane shuts at 2.79 s, the board runs back to 4.5 s | r | one-shot, 4.6 s | 1 | code | 8 |
| `boss.keeper.horde` | A sack of sand bursts at the crossing, and the sand has feet | f | one-shot, under 1.1 s; level `few` | 2 | model | 8 |
| `boss.keeper.glass` | A glass as large as the board is grasped, hangs full on its axle from 2.16 to 2.88 s, tips, and all its sand falls the other way until 4.8 s | r | one-shot, 4.8 s, dry by then | 1 | code and model | 8 |
| `boss.keeper.fall` | The last hour runs out: the works race and stop, the glass breaks with its brass, sand pours, and the clock is quiet | r | one-shot, under 5 s; blow at 1.8 s | 1 | code and model | 8 |

**His music** (`mus.keeper`, D minor, 80 BPM; `recipes/M3/keeper.py`; the owner's notes in `verdicts/2026-12-26-keeper.json`) is one song in three
states: `walk`, `stand` with a techno beat at 120 BPM under it and no louder, and `turned`, its bars and tune in the opposite order, 2 dB louder.
All of it runs backward at its own pitch while he turns time back. Each state begins with a plain cut on a bar line, and the turn of time before it leads there: as that begins
the music jumps, by half a bar at most, to where it comes to the bar line just as the turn ends. A turn of 1.5 s sets the song back by one bar exactly,
one of 4.5 s by three: **who changes the tempo or `TurnLengths` breaks that.** As he falls it fades for the whole standstill, and gives way to no sound then.

### The Iron Colossus (Iron Crossing)

A guard cast to hold this crossing, its furnace relit by the wrong side: at each crossing it stops and holds, with its door open. What hits it then need not be done to its heart. **Things:** cast
iron, rivets, a bolt and a door, a fire that is near or behind a wall. It is not beaten, it is opened: nothing of it may promise a victory.

| Id | What it must say | Heard | Kind | Var | Way | R |
|---|---|---|---|---|---|---|
| `boss.colossus.arrive` | Something cast, not born, puts its foot down and the road gives; a furnace mutters behind a shut door | r | one-shot, under 4 s; the step at 1.3 s | 1 | code and model | 8 |
| `boss.colossus.opens` | The bolt draws, the door swings, the fire inhales: strike now | n | one-shot, under 1.4 s; open by 0.5 s; level `signal` | 1 | model | 8 |
| `boss.colossus.furnace` | You can see right in: a furnace that roars with its door open | 8 s at each crossing | loop, 5.1 s; level -22 LUFS integrated | 1 | model | 8 |
| `boss.colossus.slams` | Iron on iron, and the roar is behind a wall again: the chance is over | n; not when it shuts because it is emptied | one-shot, under 1 s; blow at 0.25 s; level `signal` | 1 | model | 8 |
| `boss.colossus.emptied` | What was forged into it breaks free: a living molten fire strains against the steel, at 1.2 s the plates are torn off, and it grows into `boss.core.arrive`, which begins at 2.45 s | r | one-shot, 3 s | 1 | code and model | 8 |

### The Molten Core (Iron Crossing)

The Colossus's burning heart, loose at last: small, bare, fast, desperate. **Things:** a naked white flame, heavy drops of metal, crust that cools and ticks.

| Id | What it must say | Heard | Kind | Var | Way | R |
|---|---|---|---|---|---|---|
| `boss.core.arrive` | The empty armour splits, and what it was built to keep in is out, white hot and alive: relief that turns to alarm | r | one-shot, under 2.6 s; blow at 0 s | 1 | code and model | 8 |
| `boss.core.runs` | A naked flame on the run, spitting | while it lives, over a minute | loop, 4.9 s | 1 | model | 8 |
| `boss.core.embers` | It bleeds: a gout of metal is thrown off, and three sparks start to run | n; never on the tick it dies | one-shot, under 1.2 s; level `few` | 2 | code and model | 8 |
| `boss.core.fall` | The light is drawn back into the heart; at 1.8 s it bursts, its metal rains down, hisses, crusts and ticks as it cools | r | one-shot, under 5 s | 1 | code and model | 8 |

### The Monolith (The Rift)

A stone that has made this walk before, going home into the tear it came from: patient, wordless, no enemy at all. Every blow opens it further to the light it carries; left alone it closes. **Things:** one very
old stone, low and resonant, and the light within, a wide soft chord on D that is heard a little more each time it opens.

| Id | What it must say | Heard | Kind | Var | Way | R |
|---|---|---|---|---|---|---|
| `boss.monolith.arrive` | A stone that has walked this way before walks it again: a very great weight comes to rest over half a second, with no knock, one long low groan of stone, and small stones lift for it | r | one-shot, under 4 s; at rest by 1.3 s | 1 | code | 8 |
| `boss.monolith.tear` | The tear at the end of its way calls, and a breath later the stone answers: a call and an answer, never one steady hum | the whole fight, a minute | loop, 7.7 s | 1 | code | 8 |
| `boss.monolith.breaks` | It is not solid: a crack goes through a hill, and there is light where more stone should be | r | one-shot, under 1.8 s; blow at 0 s | 1 | code and model | 8 |
| `boss.monolith.skin` | Slabs slide home and the light is shut in: your blows go to the skin now | twice | one-shot, under 1 s; shut by 0.1 s; level `signal`; time 0 is the cast's release, after the standstill of `breaks` and of `opens` | 1 | code and model | 8 |
| `boss.monolith.opens` | At 1.2 s the last leaf swings aside and what it carried hangs in the open: wide, gold, almost beautiful; behind it a gate rises. The chord hangs open and does not resolve; only the fall closes it | r | one-shot, 2.4 s | 1 | code | 8 |
| `boss.monolith.fall` | Not a death: its stones hang in the air to 1 s, the rift breathes in to 2.4 s and shuts at 2.7 s; then three heavy stones are dragged home, and it is closed for good | r | one-shot, under 6.6 s; no beat after 2.7 s but a slow drag | 1 | code | 8 |

**Its music** (`mus.monolith`, D, 150 BPM; `recipes/M6/monolith_night.py`; the owner's notes in `verdicts/2026-12-26-rift.json`, `verdicts/2026-12-27.json` and `verdicts/2026-12-30.json`) is dark night full-on
psytrance on the riff of the level's own (`mus.rift`). The bass has one sixteenth between two kicks, then two as it is broken, then three as it is open: `whole`, `broken` and `open`, 16 bars
each. The cellos play low riffs there; a whole melody comes only in `breaks` and `opens`, four bars that lead over from the next beat after the blow. The game stands
still for both, as long as the melody and the half beat it waits for on average (`TurnLengths`), and they play 3 dB louder than the parts they lead between; the stones it draws in
move on the melody's beats (`MonolithBeats`). **Who changes the tempo or that standstill breaks it.** `intro` and `end` frame the fight.
The bass is to be felt: it sounds in two octaves, 37 and 73 Hz, the kick rings at 55 Hz between them, and the cellos and the acid line leave that range free. It rolls because each of its notes is over before
the next, the kick fades out under the first of them, and all the rest steps aside for the kick. A twisted lead calls and answers, sparsely at first; a phase may last only some seven bars, so what is new in one begins
by its second bar, in the first phase by its fourth.

### Talos (The Labyrinth)

A bronze guardian, cast and hollow: no pain, no anger, only weight. Nothing gets through his shell; between two shells he can be bled; and his shell is the hammer that breaks the maze. **Things:** big bronze
plates, struck dull and short, stone passages round them, ichor that is poured out.

| Id | What it must say | Heard | Kind | Var | Way | R |
|---|---|---|---|---|---|---|
| `boss.talos.steps` | He comes up the passage behind the wall: three heavy steps, each nearer | the last 2.7 s before he is on the board | loop, 3.8 s, level `signal`, a run-up that is never heard to come round; steps at 0.3, 1.1 and 1.9 s, so that his kick is the fourth; nothing that matters before 0.3 s, where a loop fades in | 1 | code | 9 |
| `boss.talos.arrive` | The wall at the lane's mouth is kicked in, stone and no metal; then a hollow bronze colossus sets its foot down inside: it is whole, and nothing you have will mark it | r | one-shot, under 3.5 s; the wall at 0 s, the step at 1.1 s | 1 | code and model | 8 |
| `boss.talos.raises` | It raises its fists and the plates begin to slide | every 12 s | loop, 1.2 s, a wind-up of 1 s; level `few` | 1 | code | 8 |
| `boss.talos.shell` | Heavy bronze plates lock shut round it, a shield that rings short and hums: too late, wait again | every 12 s | one-shot, under 1 s; level `signal`; carries on from `raises` | 2 | code and model | 8 |
| `boss.talos.bare` | The unbreakable breaks: under strain to 1.2 s, then plates of bronze fly apart and fall on flagstones, and light comes in. Good news, unlike any other boss's phase | r | one-shot, 2.4 s | 1 | code and model | 8 |
| `boss.talos.breaks` | The same bronze gives way again: now | every 12 s at the most | one-shot, under 0.9 s; level `signal` | 2 | code and model | 8 |
| `boss.talos.fall` | A knee of bronze on stone at 0.45 s, a nail is drawn, something is poured out to the last drop by 0.9 s, and a heavy disc is thrown; from 1.5 s only its flight | r | one-shot, 1.8 s; no blow at its end | 1 | code | 8 |
| `boss.talos.wall` | The disc hits: a wall of the maze comes down, stone on stone with no powder in it; then it is quiet, and a statue is left | r | one-shot, under 2.6 s; blow at 0 s | 1 | model | 8 |

### The Minotaur (The Labyrinth)

A beast shut up in the dark that breaks its own prison wall by wall; stop each run or its way out grows shorter. Dread as it gathers speed, relief as it stumbles. **Things:** a bull's breath through a ring, hooves on
flagstones, horn, leather, a chain; the maze's stone is `boss.talos.wall`'s.

| Id | What it must say | Heard | Kind | Var | Way | R |
|---|---|---|---|---|---|---|
| `boss.minotaur.arrive` | Hooves in a dark passage and a breath through a ring of gold: it was here before you | r | one-shot, under 3 s; the stamp at 1.2 s | 1 | model | 8 |
| `boss.minotaur.bellow` | An animal's low voice carried through corridors, felt more than heard: towers near it lose their nerve | while it is near towers and does not charge | loop, 7.1 s | 1 | model | 8 |
| `boss.minotaur.gathers` | From a trot to a full gallop on stone, faster and nearer each second, its breath in time: so much time is left to stop it | the first 3 s of each run, and again as its hide breaks | loop, 3.4 s, a run-up of 3 s that is never heard to come round; level `signal` | 1 | code and model | 8 |
| `boss.minotaur.charge` | The full gallop held, on stone, its breath in time: it is at full speed | what is left of a run after its first 3 s | loop, 1.6 s, taking over where `gathers` is at 3 s; level `signal` | 1 | code and model | 8 |
| `boss.minotaur.hide` | Leather and stitching rip and hooves slip: it is bare, stop it | six times at the most; not in the half second before `wall` | one-shot, under 0.9 s; level `signal` | 1 | model | 8 |
| `boss.minotaur.stopped` | A horn snaps, and the weight goes down short of the wall: small, dry, satisfying | six times at the most | one-shot, under 1.2 s; level `signal` | 1 | model | 8 |
| `boss.minotaur.wall` | A body goes through masonry: the wall bursts at 0 s, and its stones fall and roll | six times at the most | one-shot, under 2.2 s; level `big` | 1 | model | 8 |
| `boss.minotaur.rage` | The cloak is flung off and lands heavy, a hoof stamps, and a snort that is more anger than pain. No rip: that is `hide` | r | one-shot, under 1.6 s; blow at 0 s | 1 | model | 8 |
| `boss.minotaur.last` | A chain is pulled tight in the drawn breath and snaps at 1.2 s: nothing holds it now | r | one-shot, 2.4 s | 1 | code and model | 8 |
| `boss.minotaur.fall` | The same beast goes down, its weight, horn and chain with a last breath; from 1.8 s the walls of its maze sink into the ground one after another, each softer. Nothing of `wall` in it: that says a stop failed | r | one-shot, under 4 s | 1 | code and model | 8 |

### The Haunting (The Ghost's boss, closes The Rift)

An empty shroud that is only half here. Every stretch of the way that the player neglects becomes a grave, and once it dies away they all open. Quiet unease, not fright. **Things:** heavy cloth with no wind, a cold
draught through it that has no chest and no throat, one lamp's hollow tone.

| Id | What it must say | Heard | Kind | Var | Way | R |
|---|---|---|---|---|---|---|
| `boss.haunting.arrive` | Cloth stirs where there is no wind, and a cold lamp is lit behind it: something came out of the tear and has no footsteps | r | one-shot, under 4 s; the lamp at 0.9 s | 1 | code and model | 8 |
| `boss.haunting.passes` | A draught is drawn in and the cloth goes after it: gone | every 11 s, as it leaves | one-shot, under 0.9 s; level `few` | 2 | code and model | 8 |
| `boss.haunting.mist` | The same, but colder, and it takes something along: you let it pass | every 11 s at the most, in place of `passes` | one-shot, under 1.1 s; level `signal` | 1 | code and model | 8 |
| `boss.haunting.back` | It is let out somewhere else: cloth and air, no body | every 11 s, as it returns, 1.5 s after it left | one-shot, under 0.8 s; level `few` | 2 | code and model | 8 |
| `boss.haunting.wail` | The same draught let out as a call, hollow and low in the folds of the cloth, and the towers look away | every 11 s from its second phase, as it comes into sight | one-shot, under 1.2 s; level `signal` | 2 | code | 8 |
| `boss.haunting.opens` | The shroud parts, and the lamp looks at you | r | one-shot, under 1.8 s; blow at 0 s | 1 | code | 8 |
| `boss.haunting.held` | The cloth catches and rips a little, and the lamp flinches: this stretch is yours, no mist stays on it | once a stretch at the most, as it was hurt enough there | one-shot, under 0.6 s; level `few`, 3 dB up | 2 | code | 33 |
| `boss.haunting.shades` | Every grave you left opens at once: many small breaths and cloth out of the ground, one after another within half a second | r | one-shot, under 3 s; blow at 0 s | 2, by their number: one grave; many | code and model | 8 |
| `boss.haunting.empty` | A lamp left burning in an empty room: it is not dead | while its Shades walk, 80 s and more where none is killed | loop, 7.9 s | 1 | code | 8 |
| `boss.haunting.heals` | A draught goes home and the lamp burns higher: a Shade got through, and it is healed | while its Shades walk, one for all that get through on a tick | one-shot, under 0.9 s; level `few` | 2 | code | 33 |
| `boss.haunting.last` | The hood is worn again; at 1.2 s the cloth tears to strips and the lamp burns through | r | one-shot, 2.4 s | 1 | code and model | 8 |
| `boss.haunting.fall` | The cloth drops, for nobody held it up; the cold goes out over the board, and small lights rise and go out one by one | r | one-shot, under 6 s; the drop at 0.1 s | 1 | code and model | 8 |

**Its music** (`mus.haunting`, D minor, 100 BPM; `recipes/M7/haunting.py`) is a lament and belongs to the boss, not to The Rift. Under all of it one bass sinks by half steps from D to A, and the heart
beats in one rhythm from its first phase to the end of its Shades. The low cello is the boss itself: it has the lament while the boss is fought (`veil`), is silent while only the Shades walk (`many`: the lament in small pieces
from every side). A musical box out of tune remembers it in both, a step behind; the cello stands up in octaves over driven sixteenths and an acid line in the last phase (`hood`). `graves` and `wakes` lead over; the beat stops while the game stands still for its return. **While it is gone or veiled the game
takes the music far off** (`Farness`: duller, softer, narrower, more echo), and it draws near and clears as the boss is seen again; a pause dulls the whole mix instead.

### The Pilgrimage (the Walker's boss)

An old pilgrim, alone in no doubt; then at the head of a march without an end, whose faith is its armour. Each pilgrim killed is a lamp put out. Pity that turns to fright as they run, and sorrow at the end.
**Things:** one small warm handbell on a staff, lanterns that knock, a heavy wooden shrine, many feet.

| Id | What it must say | Heard | Kind | Var | Way | R |
|---|---|---|---|---|---|---|
| `boss.pilgrim.arrive` | One staff on the road, a bell hanging from it, lanterns knocking softly: somebody very old, walking alone | r | one-shot, under 4 s; the staff at 0.6 s | 1 | code and model | 8 |
| `boss.pilgrim.march` | The bell is rung on purpose for the first time, and far behind, where the lane begins, it is heard | r | one-shot, under 3 s; the stroke at 0 s | 1 | code | 8 |
| `boss.pilgrim.toll` | The bell once, small and warm: an answer, not an alarm. The clapper's knock and the staff's wood are heard first; never a clean chime, and off the key's D, where the player's ready spells ring. It must bear being heard a hundred times | every 1.75 s, later 0.85 s | one-shot, under 0.9 s; level `many` | 6 | code | 8 |
| `boss.pilgrim.elites` | The same bell, deeper and doubled: now the strong ones have heard it | r; in place of that call's `toll` | one-shot, under 2.4 s; the stroke at 0 s | 1 | code | 8 |
| `boss.pilgrim.bare` | A last flame is pinched out and the bell has lost its ring: nobody's faith is left, strike | r | one-shot, under 1.6 s; level `signal` | 1 | code | 8 |
| `boss.pilgrim.last` | At 1.2 s a heavy wooden shrine is let fall and the hood is thrown back: the walk is over | r | one-shot, 2.4 s | 1 | code and model | 8 |
| `boss.pilgrim.runs` | The bell swings unheld and many feet run, with no voice | until it falls | loop, 6.2 s | 1 | code and model | 8 |
| `boss.pilgrim.fall` | The feet stop all together, the bell strikes the ground and does not ring on, and lanterns rise | r | one-shot, under 5 s; the blow at 0.1 s | 1 | code and model | 8 |

### The Last Lap (the Runner's boss)

A runner who cannot stop, hunting the shadow of his own last lap: each lap less of a man and faster. **Things:** light quick feet, a cloak, a short breath, and his own lit line, a fuse.

| Id | What it must say | Heard | Kind | Var | Way | R |
|---|---|---|---|---|---|---|
| `boss.runner.arrive` | Out of the gate in a burst: a cloak that cracks like a sail, speed with mass behind it: it does not come to fight, it comes to run | r | one-shot, under 2.6 s; the burst at 0 s, passing nearest at 0.9 s | 1 | code and model | 8 |
| `boss.runner.lap` | Round again: he runs through his own lit line at 0.5 s, it snaps and flares, and one stroke tells the lap. He did not get through | once, as its first lap ends | one-shot, under 2 s; begins as it leaves the board, back at 0.5 s | 1 | code and model | 8 |
| `boss.runner.last` | Its step gathers to a low quick patter with weight; at 1.2 s the fuse takes along its spine and it is off. No voice, nothing that growls, only speed | r | one-shot, 2.4 s | 1 | code and model | 8 |
| `boss.runner.gains` | Two sets of feet draw together: slow it now, or it heals | while it is close behind its shadow | loop, 3.7 s; level `signal` | 1 | code and model | 8 |
| `boss.runner.catch` | Two sets of feet fall into one, and it draws one full breath: it has healed | twice at the most | one-shot, under 1.4 s; blow at 0 s; level `signal` | 1 | code and model | 8 |
| `boss.runner.lost` | The other feet run out of hearing: there is nothing to catch, you won this lap | twice at the most | one-shot, under 1.4 s; level `signal` | 1 | code and model | 8 |
| `boss.runner.fall` | A stumble and a tumble over the track, quiet; then a fuse comes nearer from far down the lane, and at 2.8 s one bright burst, with paper coming down: over the line at last | r | one-shot, under 5 s | 1 | code and model | 8 |

### The Grandmaster (the Knight's boss)

A king off a chessboard who hardly fights: he makes moves. Take his pieces before the king. **Things:** ivory and turned stone, heavy at the foot, set on a great board; squares that click shut. The owner refused
the Obelisk's rune because it sounded like wood on wood: ivory and weight, never a wooden knock.

| Id | What it must say | Heard | Kind | Var | Way | R |
|---|---|---|---|---|---|---|
| `boss.king.arrive` | A great piece is set down on its square, and the board is his now: weight at the foot, no haste | r | one-shot, under 3.5 s; set down at 1 s | 1 | code | 8 |
| `boss.king.order` | Four pieces are set down on their squares in one drill: discipline, not a horde's call | r | one-shot, under 1.2 s; level `signal` | 1 | code | 8 |
| `boss.king.taken` | A piece is taken off the board: small, dry, the player's good news | n; one for several on a tick; not for the last of a set, where `shield` or `returns` says it | one-shot, under 0.6 s; level `few` | 3 | code | 8 |
| `boss.king.shield` | His great shield comes apart in four slabs, one after another, the last at 0.85 s, and he stands bare | r | one-shot, under 2 s; the first at 0 s | 1 | code and model | 8 |
| `boss.king.leaves` | He makes his move: he is gone from the square, and others run for him. A decision, not a flight | n | one-shot, under 1.2 s; level `signal` | 1 | code | 8 |
| `boss.king.returns` | He is back and has learned how you fight: squares click shut into a wall | n | one-shot, under 1.4 s; level `signal` | 1 | code | 8 |
| `boss.king.last` | The game is played over the whole board now: he gathers it, and at 1.2 s the squares run outward | r | one-shot, 2.4 s | 1 | code | 8 |
| `boss.king.fall` | Checkmate: a heavy piece tips, strikes the board at 0.84 s, once more at 1.26 s, and lies still | r | one-shot, under 3 s | 1 | code | 8 |

**His music** (`mus.grandmaster`, round 42) is cold, slow techno on one chord, D minor at 100 BPM (`recipes/M9/grandmaster.py`): of three sketches of his fight the owner kept `machine`, not the fugue nor the barer one (`recipes/M9/grandmaster_sketches.py`, round 39).
A Knight is a track that goes round in a number of steps of its own, heard while he lives. The king is an acid line and a far cello, silent while he is off the board. His theme is the village's Queen's Song upside
down, and stands the right way up once he is back having learned. The standstill before his last phase is four beats of it, and he breaks out on the third.

### The Blackout (the Relay's boss)

A lighthouse on iron legs that took the player's light; each arm shot off gives some back. A machine on duty, regular. **Things:** the hum of the mains, relays, lamp glass, shutters, iron. Never lightning: that is the twins'.

| Id | What it must say | Heard | Kind | Var | Way | R |
|---|---|---|---|---|---|---|
| `boss.blackout.arrive` | The power goes out over the whole board: the hum of the mains sinks and is cut, relays drop one after another, and iron feet step in the silence | r | one-shot, under 4 s; the cut at 0.5 s, a step at 1.4 s | 1 | code | 8 |
| `boss.blackout.signal` | A shutter opens and a lamp calls its host for one second: it can still be stopped | every 4 s, later 2 s | loop, 1.2 s, a wind-up of 1 s; level `few`; the game plays it softer in the last phase | 1 | code | 8 |
| `boss.blackout.sent` | The lamp flashes and a pulse runs down the lines, by its lamp: lift, heal, shield, and three takes of the sprint, the only one left at the end | every 4 s, later 2 s | one-shot, under 0.6 s; level `few`; the game plays it softer in the last phase | 6, in order: lift, heal, shield, sprint, sprint, sprint | code | 8 |
| `boss.blackout.cut` | The lamp shorts and spits, and nothing was sent: well stopped | n | one-shot, under 0.8 s; level `signal` | 2 | code | 8 |
| `boss.blackout.lamp` | An iron arm tears off, and lamps come back on one by one: a loss for it, light for you | r | one-shot, under 1.8 s; blow at 0 s | 2, in order | code | 8 |
| `boss.blackout.last` | It gathers; at 1.2 s the third arm tears off and more lamps come back on. One lamp is left, and it calls twice as fast. No arc | r | one-shot, 2.4 s | 1 | code | 8 |
| `boss.blackout.fall` | Iron folds up to 0.8 s, glass bursts, then the hum of every light returns: it ends brighter than it began | r | one-shot, under 4 s | 1 | code and model | 8 |

### The Citadel (the Juggernaut's boss)

A walking keep under siege: a wall goes up three times, and each wall broken gives seconds in which it cannot move. The slowest thing on the board. **Things:** cut blocks that slide and lock, iron, a fire inside, one cloth flag.

| Id | What it must say | Heard | Kind | Var | Way | R |
|---|---|---|---|---|---|---|
| `boss.citadel.arrive` | A fortress is walking: one tread that breaks the lane, stone grinding on stone, and a second tread | r | one-shot, under 3.6 s; treads at 0 s, as the lane's mouth bursts, and 2.5 s | 1 | code and model | 8 |
| `boss.citadel.bulwark` | The old rampart bursts at 0 s; masonry is thrust up out of the ground and is whole at 1 s, weaker than the burst. Two takes in order: a parapet, a wall | twice | one-shot, under 1.8 s | 2, in order | code and model | 8 |
| `boss.citadel.breach` | The wall is through: a blow, blocks thrown out, and the keep staggers. The player's triumph | up to three times | one-shot, under 2 s; blow at 0 s; level `big` | 1 | model | 8 |
| `boss.citadel.reels` | Rubble settles and the fire roars low through the gap, with no step: strike while it stands | 5 to 9 s after a breach | loop, 4.5 s, with an end of under 0.8 s in which it gathers itself; level -22 LUFS integrated | 1 | model | 8 |
| `boss.citadel.last` | The plan of a spired rampart is drawn on the ground to 1.2 s; then it is thrust up, with fire behind it, and locks at 2.2 s | r | one-shot, 2.6 s | 1 | code and model | 8 |
| `boss.citadel.fall` | The keep comes down upon itself in 1.2 s; dust, quiet; at 2.9 s a small cloth snaps in the wind | r | one-shot, under 4.2 s | 1 | model | 8 |

### The Immaculate (the Mender's boss)

A healer of white porcelain that never strikes and does not notice you: never let it be clean, or it is made whole. **Things:** glazed porcelain, short and dry; clear water; petals; the slow beat of large soft wings.

| Id | What it must say | Heard | Kind | Var | Way | R |
|---|---|---|---|---|---|---|
| `boss.immaculate.arrive` | Something pure comes and does not notice you: one slow unfolding of large feathers, no beat, and one soft dry tap on a glazed bowl. That there is no threat in it is the threat | r | one-shot, under 3.6 s; the tap at 0.9 s | 1 | code and model | 8 |
| `boss.immaculate.wash` | Your stain held: clear water over porcelain, a petal gone. The ordinary beat of this fight, against which `heals` is heard | every 4 s | one-shot, under 0.9 s; level `many` | 3 | model | 8 |
| `boss.immaculate.draws` | It would find too little to wash off, and gathers the heal: water rises. A debuff laid on it in time is heard to stop it | through a wind-up of 1 s, every 4 s at the most | loop, 1.2 s; at its height at 1 s; level `big`, so that it leads into `heals` | 1 | code | 9 |
| `boss.immaculate.heals` | It was clean and is made whole: a crack closes at 0 s and is sealed. Told from `wash` without thinking, and never good news | every 4 s at the most, in place of `wash` | one-shot, under 0.6 s; level `signal`; carries on from `draws` | 2 | code | 8 |
| `boss.immaculate.opens` | Another ring of petals and another pair of arms unfold | r | one-shot, under 1.8 s; blow at 0 s | 1 | code | 8 |
| `boss.immaculate.last` | The same for good and in gold: every petal closes to 1.2 s, then all of them open | r | one-shot, 2.4 s | 1 | code | 8 |
| `boss.immaculate.fall` | Every petal comes home by 0.9 s; then the porcelain bursts into petals that rain for a long while | r | one-shot, under 5 s | 1 | code and model | 8 |

### The Vigil (the Templar's boss)

A paladin who keeps watch: each kind of weakness laid on him lights a candle, and the sixth absolves him. Devout and upright, then a man running with one flame in the night. **Things:** a wick that takes, soft flame,
stained glass in lead, plate on mail, one sword.

| Id | What it must say | Heard | Kind | Var | Way | R |
|---|---|---|---|---|---|---|
| `boss.vigil.arrive` | A knight comes to keep watch: plate, a slow step, a sword set upright, six wicks unlit. Solemn, not evil | r | one-shot, under 3 s; the sword at 0 s | 1 | code and model | 8 |
| `boss.vigil.candle` | A wick takes: one more of your weaknesses has become his prayer. Five takes in order, each a step higher | every 2 s at the most | one-shot, under 0.5 s; level `many` | 5, in order | code | 8 |
| `boss.vigil.absolve` | All six flare as one, and everything you laid on him is gone: light through a coloured window, a breath let go | every 16 s at the most | one-shot, under 2 s; blow at 0 s; level `signal` | 1 | code | 8 |
| `boss.vigil.panes` | The same, and panes of stained glass stand up round him by 1 s | every 16 s at the most, in place of `absolve` | one-shot, under 2.2 s; level `signal` | 1 | code | 8 |
| `boss.vigil.shield` | Stained glass bursts outward out of its lead: he can be marked again | after each `panes` | one-shot, under 1.1 s; level `signal` | 1 | model | 8 |
| `boss.vigil.second` | Lead is drawn round glass for the first time, low and firm: from now on his prayer is answered with a window | r | one-shot, under 1.6 s; blow at 0 s | 1 | code and model | 8 |
| `boss.vigil.martyr` | At 1.2 s he casts plate, glass and candles off; then bare feet, and wind on one flame | r | one-shot, 2.4 s | 1 | code and model | 8 |
| `boss.vigil.kneel` | Sword in the ground, and six wicks take one after another: hurry. Flame and breath, never a pitched pulse | r | loop, 3.3 s, a wait of 3 s that only rises; level `signal` | 1 | code | 8 |
| `boss.vigil.rises` | The prayer was heard: he stands up healed, and you were too slow | r | one-shot, under 1.8 s; blow at 0 s | 1 | code | 8 |
| `boss.vigil.fall` | A sword falls out of the dark and stands in the earth at 0.35 s, heavy and dead, no ring; stillness to 0.7 s; then the six flames take as one soft blaze and the glass sounds low, pane after pane, on D and A, to 3 s | r | one-shot, under 5 s | 1 | code | 8 |

### The Long Winter (the Yeti's boss)

A season, not an animal in a rage: it silences whatever hurts it most until it freezes solid itself, bursts, and spring comes. **Things:** thick low ice, deep snow under a great weight, a huge slow breath. The player's captive
yeti has the roar and the thin bright ice; this one has neither.

| Id | What it must say | Heard | Kind | Var | Way | R |
|---|---|---|---|---|---|---|
| `boss.winter.arrive` | The first frost of a winter that will not end has come over the hill, and something huge breathes in it | r | one-shot, under 4.5 s; a step in deep snow at 0 s, then the breath | 1 | model | 8 |
| `boss.winter.stands` | You stand in its winter: a low wind with dry snow in it, and thick ice creaking under a great weight. No breath: that is `inhales` and `breath` | while it walks near towers | loop, 8.3 s | 1 | model | 8 |
| `boss.winter.inhales` | It lifts its head and draws the cold in: a breath is coming | every 8 s | loop, 1.2 s, a wind-up of 1 s; level `few` | 1 | code and model | 8 |
| `boss.winter.breath` | It breathes out: a long cold breath from a big chest. No roar; the ice that shuts the towers is their own `tw.stopped` | every 8 s | one-shot, under 1.8 s; blow at 0 s; level `signal` | 2 | model | 8 |
| `boss.winter.deepens` | The night grows longer: a lake's ice takes the strain, one long deep crack that travels | twice | one-shot, under 2.4 s; blow at 0 s | 1 | model | 8 |
| `boss.winter.whiteout` | The snow is sucked in to 1.2 s; then the wind falls on everything near at once and is dead still. No voice in it | r | one-shot, 2.6 s | 1 | code and model | 8 |
| `boss.winter.fall` | It freezes to death, straining, bursts at 1.2 s, and it is spring: drops of water quicken to a trickle, and from 2.2 s small soft stirrings as flowers push up through wet ground. The thaw must be heard | r | one-shot, under 6 s | 1 | code and model | 8 |

### The Caldera (the Magma's boss)

A walking volcano shut in its crust; cold is the only key, and each time it opens there is a breath's time to strike the core. **Things:** slabs of basalt, dull and final, and behind them a heat: muffled while they are shut, bare while they stand open, and never quite shut in after the eruption.

| Id | What it must say | Heard | Kind | Var | Way | R |
|---|---|---|---|---|---|---|
| `boss.caldera.arrive` | A mountain has got up and is coming: rock grinding on rock with heat under it, one tortoise-slow step | r | one-shot, under 4.5 s; the step at 0 s | 1 | code and model | 8 |
| `boss.caldera.opens` | Hot stone hit by cold splits with one hard crack, heavy plates fall outward, and for a moment there is a furnace: strike now | f | one-shot, under 1.3 s; open by 0.3 s; level `signal` | 4 | model | 8 |
| `boss.caldera.shuts` | Slabs of basalt fall together, dull and final, and the heat is behind stone again: too late, it is closed | f | one-shot, under 0.9 s; blow at 0 s, which is the slam and not the thaw; level `signal` | 4 | model | 8 |
| `boss.caldera.erupts` | The mountain strains to 1.2 s, then what it held in comes out all at once: the burst, fire in a column, stones raining after it, a long falling breath | r | one-shot, under 4.5 s | 1 | code and model | 8 |
| `boss.caldera.lava` | It can no longer close over what is inside: an open furnace heard from afar, low and steady, with one heavy slow plop in each round at the most; never tar's bubbling | from its eruption to its end | loop, 6.1 s | 1 | model | 8 |
| `boss.caldera.fall` | The fire goes out: floes grind out over the board and stop, the furnace behind them dies down to nothing, and stone settles with dull knocks. No hiss and no explosion: that was the eruption | r | one-shot, under 4 s; blow at 0 s | 1 | model | 8 |

**Her music** (`mus.caldera`, one note, G, 135 BPM; `recipes/M11/caldera.py`; the owner's notes in `verdicts/2026-12-29-caldera.json` and `verdicts/2026-12-30-caldera.json`) is dark, industrial, hypnotic techno with a heavy bass,
a shadow of acid and no cello: the sketch `hall` of `recipes/M11/caldera_techno.py`, which the owner kept, cut into loops of 32 bars, `walks` until she erupts and `rages` after it; what follows the sketch's own bars in them is new arrangement, let in by a review and not by ear. The whole track is in `base`, so that it
holds up for a player who hardly ever freezes her. Her crust moves one layer: the figure sounds from inside her, foggy and under water, in `shut`, and as it is in `open`; one of the two always sounds, going by the same ticks
as `boss.caldera.opens` and `.shuts` (`FightVoice`). Under her own sounds the music does not step back, since it tells the same moments. The game stands still 3.8 s for her eruption, two bars and the half beat the music
waits for on average (`TurnLengths`): `erupts` has its blow where she bursts. **Who changes the tempo or that standstill breaks it.** `intro` and `end` frame the fight.

What the genre asks for was read in guides, each a rule of thumb and none a standard: one pitch moved by filter, loudness and length, one odd loop against sixteen steps and filter sweeps of 32 to 64 bars
([Myloops](https://www.myloops.net/programming-hypnotic-techno-sequences)); loops of 12, 14, 20 steps and a bass that never falls on the kick ([Groove](https://groove.computer/genres/hypnotic-techno/)); a rumble made of
the kick's own tail through a reverb, a low pass at 130 to 250 Hz, drive, and a gain that steps aside for each kick ([Myloops](https://www.myloops.net/creating-techno-kick-rumbles),
[MASTRNG](https://www.mastrng.com/techno-rumble/)); drums of the 909's kind, driven, with toms and iron between ([Attack](https://www.attackmagazine.com/technique/beat-dissected/industrial-techno/)); and few elements that never
stop moving over kick and sub, as [Oscar Mulero](https://www.nastymagazine.com/art-culture/oscar-mulero-techno-alchemy/) tells of his own.

### The Landslide (the Golem's boss)

A sleeping mountain made of eight golems. The player breaks it down to each of them, and when the last has fallen they are the mountain once more, and then the forest and the stars: awe, then being outnumbered, then something like mourning.
**Things:** cold deep stone, roots, pebbles, pines, small lamps.

| Id | What it must say | Heard | Kind | Var | Way | R |
|---|---|---|---|---|---|---|
| `boss.landslide.arrive` | That hill was not a hill: a whole hillside shifts in its sleep, with roots and pebbles running down it | r | one-shot, under 4.5 s; the slope gives at 0 s and runs down until it settles | 1 | model | 8 |
| `boss.landslide.sunder` | The mountain comes apart and both halves get up: stones creak and lift to 1.2 s, one tearing crack through bedrock, the slide, and two great weights land at 2 s | r | one-shot, under 3.8 s | 1 | code and model | 8 |
| `boss.landslide.breaks` | Smaller, and more of them: one boulder splits in two, and both halves drop at 0.55 s | six times | one-shot, under 1.3 s; blow at 0 s; level `signal` | 3 | model | 8 |
| `boss.landslide.cairn` | This one sleeps now: a few stones are set one upon another, and at 0.8 s a small lamp is lit. Quiet and close | seven times | one-shot, under 1.6 s; level `few` | 2 | code and model | 8 |
| `boss.landslide.fall` | All eight lie down together once more: stones roll home and click together to 1.8 s, the mountain bursts into light, and there is a forest and stars. Wind in pines, eight small lights, no rubble after the burst | r | one-shot, under 6 s | 1 | code and model | 8 |

### The Untouchable (the Skirmisher's boss)

A duellist, vain, exact, theatrical: nobody can touch him, and he grows surer with every stance; stop the stance or he cuts the best towers down. **Things:** one long thin blade with a body to its ring, a boot, a cape, felt, held stillness.
The towers' dodges are airy swishes many times a second, so these have steel in them.

| Id | What it must say | Heard | Kind | Var | Way | R |
|---|---|---|---|---|---|---|
| `boss.duellist.arrive` | Your opponent has come and greets you: one clean cut through air at 0 s, the long blade rings out unhurried, a cape settles | r | one-shot, under 3 s | 1 | code and model | 8 |
| `boss.duellist.stance` | A boot is set down and a blade is raised slowly, steel along the scabbard's mouth, rising: less than a second to stop it | every 8 s | loop, 0.95 s, a wind-up of 0.75 s; level `few` | 1 | code | 8 |
| `boss.duellist.ready` | And now there is one more of him: a single light ring of steel | every 8 s | one-shot, under 0.6 s; level `few` | 2 | code | 8 |
| `boss.duellist.broken` | You made him falter: the blade is knocked aside, dull, with no ring | n | one-shot, under 0.6 s; level `signal` | 2 | code | 8 |
| `boss.duellist.guard` | Now he means it: two blades cross and lock | r | one-shot, under 1.4 s; blow at 0 s | 1 | code | 8 |
| `boss.duellist.cut` | He moves once, and your best towers fall in two: stillness to 1.2 s, one stroke too quick to follow, and only then what it cut slides apart | r | one-shot, 2.6 s | 1 | code and model | 8 |
| `boss.duellist.fall` | Touched at last, and the last cut is not his own: at 0.9 s one stroke, quiet, at 1.6 s the blade stands quivering in the ground and a hat drops on it. No blow, no boom | r | one-shot, under 4 s; a breath caught at 0 s | 1 | code | 8 |

### The Regrowth (the Salamander's boss)

Life without measure: every wound makes it grow, and what is cut off it feeds it. Not cruel, it cannot stop. Kill the tails or it never dies. **Things:** wet leaves, sinew, roots, torn hide; nothing kind and nothing hot.

| Id | What it must say | Heard | Kind | Var | Way | R |
|---|---|---|---|---|---|---|
| `boss.regrowth.arrive` | Something that heals too well has come out of the wet: a big low body dragged through leaves, small shoots pushing up behind it | r | one-shot, under 4 s; its body at 0 s | 1 | code and model | 8 |
| `boss.regrowth.sheds` | It lets go of a part of itself, and the part lives: flesh stretches and gives, something heavy and wet lands at 0.55 s and goes on moving | twice | one-shot, under 1.6 s; blow at 0 s | 1 | code and model | 8 |
| `boss.regrowth.outbreak` | It no longer grows back, it only grows: tendrils creep in to 1.2 s, then roots and flesh burst out of the ground everywhere, swelling and wet | r | one-shot, 2.6 s | 1 | code and model | 8 |
| `boss.regrowth.feeds` | It is drinking: a slow swallowing pulse along a sinew, a little sickening. Kill that tail | while a tail feeds it | loop, 5.2 s; level -22 LUFS integrated | 1 | code and model | 8 |
| `boss.regrowth.snaps` | That mouth is shut: a tight sinew is cut through, a short slap, and quiet | three times at the most | one-shot, under 0.8 s; blow at 0 s; level `signal` | 2 | model | 8 |
| `boss.regrowth.fall` | It thrashes, then all that growth dries out in one breath, dry leaves running away along the lane; at 4.2 s one bud opens. A question, not a triumph | r | one-shot, under 5.5 s; blow at 0 s | 1 | model | 8 |

## Left silent, and why

What comes every second or two and asks nothing of the player: a boss's steps, pieces shot off its body, the wounds and tenths of its health, the calls of the Warden and the Keeper for their
company, shields and heals that a golem raises on itself, candles going out, doubles and Shades one by one. What is another sound's part: the squads that come with a phase, enemies that rise as time turns
back, all that dies with its caller. What is seen and must not be said: the hole at the end of the Monolith's way growing, the Grandmaster's absence, how much was carried into the Core.
The Monolith's last stand and the Immaculate's cracks could speak and do not: seconds before an end, or a small thing too often.

Two keep a shared sound: the Monolith's mending its `en.cast`, for "never let up" is all it says, and the Molten Core's Embers die as `en.death.small`.
