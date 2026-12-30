# The first set: The Storm Ridge

**The set is made and in the game**, with rounds 4 to 7 after it (section 5). This stays the brief for a new sound: the rules, the palette, the
levels, the formats and the rows. What it says of rounds and of what is not final yet is of the set's beginning.

The brief for everyone who makes a sound of the first set, and the scope the owner hears first. One whole
level: its ambience, its music in layers, its boss fight, its big moments and the common effects with
variants. The owner listens in the catalogue and gives feedback in rounds; nothing here is final until the
owner keeps it.

**Round 1 is a pilot.** It holds the cues that could fail and a few that stand for their class (the "R"
column of section 5), the risky ones by two ways, and both directions of the music. The rest of the set is
made after the owner's verdicts on round 1, on what those verdicts keep: a sound the owner kept is the
benchmark for its class.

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
  (`audition/set1/<package>/r<round>/`). A take is never committed: what the owner kept is put into the game by `tools/ship.py` alone (ADR 0054).
- **The source of a sound is text** and is kept: a recipe or a score under `recipes/<package>/`, from which the
  same file renders again (fixed seeds). A sound taken from outside is kept by its ledger line instead.
- **Every effect comes from one kernel**, `recipes/kernel.py`: its generators, its one shared space, its
  levelling and its way of making variants are what makes the set one family. A recipe that needs more asks
  for it there; it does not bring its own.
- **`ledger.md` gets a line for every file from the first one on**: file, source (recipe path or URL), licence,
  author. A recording from outside: CC0 only, until the owner decides on credits. An instrument set: one
  whose licence allows the rendered music in a game and a public repository (the research names the MIT and
  CC0 ones). A tool that is not shipped (a renderer, a library) may carry any free licence. Nothing whose
  terms forbid a public repository.
- Each package writes `manifest.json` beside its renders (section 7). Run no git command that writes.

## 2. The place

A ridge in the rain. A long blue road hooks back on itself; a short yellow lane cuts across it twice; pale
stars lie where they cross. The enemies are small, cute beings with faces, never gory: Rainclouds (slow; one
bursts into Raindrops as it dies), Raindrops (tiny and quick), Gales (a wind spirit that shoves those beside
it forward every four seconds), and the game's common Walkers, Knights, Runners, Couriers, Skirmishers, Relays, Yetis, Juggernauts, Golems and
Mites (no Ghosts).

The level ends with **the storm's twins**: the Thunder, slow and heavy, whose rumble jams the towers near it
and who, badly hurt, blinds them with a Thunderclap; and the Lightning, quick, sprinting after every dodge.
Their Bond is the fight: **as one falls the game stands still, the board goes black and the rain stops.** If
the other still stands ten seconds later, it calls the fallen one back, reborn, quicker or louder, and the
rain returns over a dark board. Both must fall within ten seconds. The ten seconds are game time (200 ticks):
they stand while the game is paused or stands still, and pass in 3 s at fast and 0.6 s at super fast speed.
This fight has no standstill at its end: as the second twin falls it is over at once.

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
  live the weather's thunder is silent: every thunder the player then hears is the boss's. One stroke of the weather is near, between two waves
  alone (`amb.thunder.near`). A tower's
  lightning is a dry crack with no rolling boom, for the same reason.
- **What is heavy must survive a laptop's speakers**, which play little under 250 Hz: thunder, blasts and the
  slow twin's drums carry a part above that, quieter than the low one. The owner checks both on speakers and
  on headphones.
- **Effects are few clean layers**: a transient (2 to 20 ms), a body (50 to 400 ms), sometimes a low part for
  weight and a short tail. What is heavy is not pitched: long ringing partials read as a bell.
- **One key: D.** The level's music is in D Dorian at 90 BPM, the twins' in D minor at 120 BPM (both give
  whole samples a beat at 44.1 kHz). Signals, stingers and pitched interface sounds take their notes from D
  Dorian, so nothing clashes with the music under it. Unpitched sounds stay unpitched.
- **Three directions for the level's music**, for the owner to pick by ear; each must carry an epic boss
  fight: **A, the place alone** (no music in the level, only its ambience; music for the boss and the big
  moments; nothing to make: it is the scene with the music off), **B, a small patterned ensemble** (plucked
  and mallet patterns like rain on stone, soft pads, little percussion) and **C, a hybrid score** (low
  strings, horns, drums and a synthesizer pulse).
- **Invented or real is the owner's to pick too.** The effects are invented sounds from code, like the flat
  art. Whether thunder, rain, wind and a blast should be real recordings instead is what round 1's blind
  comparisons ask.

## 4. Format and levels

- Masters: WAV, 44.1 kHz, 16 bit. Effects, signals and interface sounds mono; ambience and music stereo.
  A recipe or a score holds the sample rate as one named value: the rate the game plays at is decided later,
  with its playback, and a set must then render again at that rate by one edit.
- A loop is seamless by construction, its tail already mixed into its start. Stems of one music set share
  tempo, key, length in samples and loop points, and each subset the game can play sounds finished: check the
  thinnest one.
- Levels are starting values that the owner's gain sliders overrule. Three of them are one community
  skill's (interface -20, repeated -24, a rare impact -16); the others are steps between those. One-shots
  are levelled by their loudest 200 ms (K-weighted), loops by integrated loudness, thunder by its peak (a
  rumble levelled by LUFS comes out too strong). True peak at most -1 dB.

  | Class | Which | Target |
  |---|---|---|
  | The player's acts | `ui.*` | -20 LUFS |
  | Many a second | heard **m** | -24 LUFS |
  | Every few seconds | heard **f**, and `tw.mortar.blast` at -20 | -22 LUFS |
  | Signals and spells | `sig.*`, `sp.*` | -18 LUFS |
  | Big moments | `boss.*` one-shots, `sig.victory`, `sig.defeat` | -16 LUFS |
  | Thunder | `amb.thunder.far`; `boss.thunder.rumble`; `boss.thunder.clap` | peak -14; -16; -3 dBFS |
  | Loops | ambience; a tower's loop; the level's music, all stems; the twins' | -30; -28; -22; -18 LUFS |
- **Round 1's loops are sketch lengths**, enough to judge the way and the direction. The final ones: the
  level's music two to three minutes in two alternating sections, a boss loop of a minute and more, ambience
  beds of 45 to 90 seconds whose lengths share no divisor.
- Variants of one sound lie within 0.5 dB of each other and differ by more than pitch alone.

## 5. The sounds

"Heard": **m** many a second, **f** every few seconds, **n** now and then, **r** rare. "Var" is the number
of variants. "R" is the round a sound is first made in: **1** the pilot, **1+** the pilot and there by a
second way (found in a CC0 bank and edited, package F1), **2** after the owner's verdicts. Ids are stable; a
version is its round folder.

### Package E1: ambience, signals and the boss's moments (made from code)

| Id | What it must say | Heard | Kind | Var | R |
|---|---|---|---|---|---|
| `amb.rain` | Steady rain on rock; the level's bed | always | loop, 20 s | 1 | 1+ |
| `amb.wind` | Wind over a ridge, gusts that come and go | always | loop, 30 s | 1 | 1+ |
| `amb.thunder.far` | Distant thunder rolling away; laid over the bed at random, never while the twins live | r | one-shot, 14 to 20 s | 3 | 1+ |
| `sig.wave.start` | A wave begins, the towers wake: a short rising call | r | one-shot, about 1 s | 2 | 1 |
| `sig.wave.clear` | The wave is over, the board settles: the call answered, falling | r | one-shot, about 1 s | 1 | 2 |
| `sig.bonus` | The round's bonus pays: small and bright | r | one-shot, under 0.5 s | 1 | 2 |
| `sig.life.lost` | An enemy got through and a life is gone: low, dull, unmistakable, never harsh | n | one-shot, under 0.8 s | 3 | 1 |
| `sig.life.last` | One life is left: a warning heard once | r | one-shot, about 1.5 s | 1 | 2 |
| `sig.victory` | The level is won: a cadence that resolves in D | r | one-shot, 4 to 6 s | 3 | 2 |
| `sig.defeat` | The level is lost: a short fall that does not resolve | r | one-shot, 3 to 4 s | 1 | 2 |
| `boss.arrive` | The Thunder opens the last round and the Lightning follows it in; the board stays calm while both stand: a low swell under a bright crackle | r | one-shot, 3 to 4 s | 1 | 2 |
| `boss.thunder.rumble` | The Thunder's rumble jams the towers near it: a low growl under everything | while it lasts | loop, 8 s | 3 | 2 |
| `boss.thunder.clap` | The Thunderclap that blinds the towers: one huge near clap, the level's loudest sound | r | one-shot, 4 to 6 s | 3 | 1+ |
| `boss.lightning.sprint` | The Lightning sprints after a dodge: a quick zip and crackle | f | one-shot, under 0.5 s | 3 | 2 |
| `boss.twin.falls` | One twin falls: a hit, then everything is gone; the rain has stopped | r | one-shot, 2.5 s, ending in near silence | 1 | 1 |
| `boss.bond.count` | The standing twin counts ten seconds toward calling the other back: one pulse on D for each second counted, each a step tighter than the last, the same whichever way they end. The game plays one a counted second, since a Freeze or a Silence on the twin holds its count | r | ten one-shots played in order, each under 0.6 s | 10, in order | 1 |
| `boss.reborn` | The fallen twin is called back, stronger: a strike at once, as the game's event comes, then a rising tail under which the music returns | r | one-shot, 2 to 3 s | 1 | 1 |
| `boss.end` | Both are down, the storm breaks: thunder rolling off, the rain thinning | r | one-shot, 4 s | 1 | 2 |

### Package E2: towers, enemies and the player's actions (made from code)

| Id | What it must say | Heard | Kind | Var | R |
|---|---|---|---|---|---|
| `tw.sniper.shot` | One aimed shot: a clear crack, then a deep weight and a short air tail | f | one-shot, under 0.4 s | 4 | 1 |
| `tw.sniper.hit` | The bullet lands: a small soft thud | f | one-shot, under 0.2 s | 4 | 3 |
| `tw.burst.throw` | A stone thrown: a low, soft, short whoosh, 6 dB under its class | m | one-shot, under 0.25 s | 4 | 1 |
| `tw.burst.throw.stormcaller` | The same throw with a little static on the stone | m | one-shot, under 0.25 s | 4 | 3 |
| `tw.burst.throw.hexer` | The same throw with a hollow whisper on the stone | m | one-shot, under 0.25 s | 4 | 3 |
| `tw.burst.splash` | The stone bursts on the ground: stony, small | m | one-shot, under 0.25 s | 5 | 1 |
| `tw.burst.arc` | Not in the game since 2026-12-30, by the owner's word: two rounds were refused. Should it come back: a smooth, natural, low stroke, neither buzzy nor high | m | one-shot, under 0.8 s | 4 | 3 |
| `tw.burst.soul` | The Hexer's hit, over the splash: a soft burst and a breath that leaves | m | one-shot, under 0.26 s | 4 | 3 |
| `tw.mortar.launch` | A shell leaves the tube: a hollow thump | f | one-shot, under 0.3 s | 3 | 2 |
| `tw.mortar.blast` | The shell lands: a low blast with falling debris; the towers' heaviest sound | f | one-shot, under 0.9 s | 4 | 1+ |
| `tw.mortar.nuke` | Two fused shells land as one: a far wider, heavier blast and a flash over the whole board; a big moment. Its file begins with exactly 0.2 s of silence (8,820 frames), in which the game's mix holds everything else down | r | one-shot, under 3 s | 1 | 2 |
| `tw.scorcher.flame` | A flamethrower's stream, with its lighting and its dying away | while it fires | loop, 4 s, with a start and an end | 3 | 2 |
| `tw.aerie.launch` | A small homing missile leaves its nest; since 2026-12-25 the four takes made for `tw.obelisk.shadow`, by the owner's choice | m | one-shot, under 0.25 s | 4 | 2 |
| `tw.aerie.hit` | The missile hits and freezes: packed snow, a muffled thump and a faint arcane glimmer | m | one-shot, under 0.33 s | 4 | 2 |
| `tw.obelisk.field` | A magic field that hurts what stands in it: a low hum, barely there | while enemies are in it | loop, 6 s | 1 | 2 |
| `sp.thunderstrike` | A tower's spell: lightning onto one enemy, a dry electric crack with no rolling boom | n | one-shot, under 1 s | 3 | 1 |
| `sp.lightfall` | The Beacon throws its light onto a place: a bright bloom | r | one-shot, about 1.2 s | 2 | 2 |
| `en.death.small` | A small enemy is gone: a soft puff, never gory | m | one-shot, under 0.2 s | 5 | 1 |
| `en.death.big` | A strong enemy is gone: fuller, with a little weight | f | one-shot, under 0.5 s | 3 | 2 |
| `en.raincloud.burst` | A Raincloud bursts into drops: a wet burst and a patter | f | one-shot, under 0.6 s | 3 | 2 |
| `en.raindrop.death` | A Raindrop is gone: a tiny plip | m | one-shot, under 0.15 s | 4 | 2 |
| `en.gale.gust` | A Gale shoves its neighbours forward: a short gust | f | one-shot, under 0.5 s | 3 | 2 |
| `ui.build` | A tower is placed: a soft thunk on wet stone | n | one-shot, under 0.3 s | 3 | 1 |
| `ui.upgrade` | An upgrade is bought: the thunk and a small rise | n | one-shot, under 0.4 s | 3 | 2 |
| `ui.tier` | A tower opens a new tier: two rising tones and no more | r | one-shot, under 0.5 s | 1 | 2 |
| `ui.sell` | A tower is sold: coins drop into a sack, deep and muffled | n | one-shot, under 0.6 s | 2 | 2 |
| `ui.refuse` | Not enough money: a short dull double tap, never an alarm | n | one-shot, under 0.25 s | 2 | 2 |
| `ui.spell.ready` | A spell is ready to cast: a soft chime on D; the family of the eleven below, each the chime with an echo of its spell. Not in the game itself: every spell but Morale has its own | n | one-shot, under 0.5 s | 1 | 2 |
| `ui.spell.ready.longshot` | Long Shot: a breath held, a rifle's bolt closed | n | one-shot, under 0.5 s | 1 | 3 |
| `ui.spell.ready.stormcloud` | Storm Cloud: a far crackle in a small rumble | n | one-shot, under 0.5 s | 1 | 3 |
| `ui.spell.ready.effigy` | Effigy: a cord pulled tight round a doll, a minor third | n | one-shot, under 0.5 s | 1 | 3 |
| `ui.spell.ready.airstrike` | Air Strike: an engine passing over | n | one-shot, under 0.5 s | 1 | 3 |
| `ui.spell.ready.soulhunt` | Soul Hunt: a daemon's low growl | n | one-shot, under 0.5 s | 1 | 3 |
| `ui.spell.ready.dragonflight` | Dragon's Flight: two beats of a great wing, embers | n | one-shot, under 0.5 s | 1 | 3 |
| `ui.spell.ready.whiteout` | Whiteout: a cold gust rising | n | one-shot, under 0.5 s | 1 | 3 |
| `ui.spell.ready.eagles` | Eagles: light wings and a soft gliding call | n | one-shot, under 0.5 s | 1 | 3 |
| `ui.spell.ready.iceshockwave` | Ice Shockwave: the frost of `tw.aerie.hit`, spreading | n | one-shot, under 0.5 s | 1 | 3 |
| `ui.spell.ready.menhir` | Menhir: a heavy stone set down | n | one-shot, under 0.5 s | 1 | 3 |
| `ui.spell.ready.lightfall` | Lightfall: its bloom and open chord, small | n | one-shot, under 0.5 s | 1 | 3 |
| `ui.click` | A button: the smallest sound of the set. Not in the game: buttons are silent | n | one-shot, under 0.08 s | 2 | 2 |

### Round 4: the rest of The Storm Ridge that sounds once

32 of the 46 sounds the level can still play (`../../plans/shipped/sound/scene.md`, "The rest The Storm Ridge can play"); the 14 loops
follow in round 5. "Way" is how the round makes it: **code** in package E2, **model** in package L1, and both for a blind
comparison where the way is in doubt. The moment in the game each stands for is in the plan's `scene.md`, as built. Levels are
section 4's by class; a sound heard **n** takes the class of **f**.

| Id | What it must say | Heard | Kind | Var | Way | R |
|---|---|---|---|---|---|---|
| `tw.sniper.ricochet` | The Sniper's bullet glances off and hops to another enemy: smaller than the shot, and it goes somewhere | f | one-shot, under 0.3 s | 4 | code and model | 4 |
| `tw.sniper.execute` | A crit ends a badly hurt enemy outright: the hit that closes, heavier and more final than `tw.sniper.hit` | n | one-shot, under 0.5 s | 3 | code | 4 |
| `tw.sniper.snap` | The rifle fires out of turn and cuts an enemy's cast off: the kept shot's family, quicker and drier | n | one-shot, under 0.4 s | 3 | code | 4 |
| `tw.aerie.release` | The whole nest leaves at once: many of `tw.aerie.launch` in one rush | n | one-shot, under 0.9 s | 2 | model | 4 |
| `tw.burst.doombite` | A curse comes due: something dives onto the enemy and bites | n | one-shot, under 0.5 s | 3 | code | 4 |
| `tw.burst.backlash` | A heal or a shield on a hexed enemy turns and hurts it: something meant kindly that sours | n | one-shot, under 0.4 s | 3 | code | 4 |
| `tw.shatter` | Ice on an enemy bursts over those around it: brittle and short, the cold of `tw.aerie.hit` | f | one-shot, under 0.4 s | 4 | model | 4 |
| `tw.scorcher.leap` | The hunting soul's prey died and it leaps to the next: a hollow breath that jumps and lands | f | one-shot, under 0.5 s | 3 | code | 4 |
| `tw.obelisk.shadow` | The stone's shadow passes over an enemy and strikes it: dark, soft and short. Silent since 2026-12-25; its takes are `tw.aerie.launch` | f | one-shot, under 0.3 s | 4 | code | 4 |
| `tw.obelisk.rune` | A rune carved on an enemy goes off: small, stony and bright; nothing of wood knocked on wood (round 6) | f | one-shot, under 0.3 s | 4 | code | 4 |
| `tw.obelisk.knell` | The stone rings at noon over everyone in its field: one low stroke in the key, heard every few seconds, so soft | f | one-shot, under 1.2 s | 2 | code | 4 |
| `tw.obelisk.yesterday` | The stone's day runs backward: a sound of its own that says "back", never another effect played in reverse | r | one-shot, under 1.5 s | 1 | code | 4 |
| `tw.stopped` | A tower is held: jammed, blinded or iced over. A dull stop the player learns to know, never harsh | n | one-shot, under 0.5 s | 3 | code | 4 |
| `en.split` | An enemy bursts into smaller ones as it dies: `en.death.small` that scatters | f | one-shot, under 0.3 s | 4 | code | 4 |
| `en.call` | An enemy calls others onto the path: a short call from the enemies' side | n | one-shot, under 0.6 s | 3 | code | 4 |
| `en.dodge` | An aimed shot misses an agile enemy: a quick soft whiff | f | one-shot, under 0.2 s | 4 | code | 4 |
| `en.shield.break` | A shield that held until now gives way. The shield is a layer of power round an enemy: the power lets go and scatters, and nothing breaks as a thing of nature breaks (round 6) | f | one-shot, under 0.4 s | 4 | code | 4 |
| `en.cast` | An enemy winds up a cast: a short rising warning | f | one-shot, under 0.6 s | 3 | code | 4 |
| `en.unveil` | An enemy that hid can be aimed at again, shown by a tower or its hiding run out: a cover of air is drawn off, there it is | f | one-shot, under 0.4 s | 3 | code | 9 |
| `sp.longshot.shot` | The Long Shot: `tw.sniper.shot` grown huge, one hit with a long tail | r | one-shot, under 1.5 s | 2 | code | 4 |
| `sp.stormcloud` | A storm cloud is thrown over the crowd: air gathering, a low crackle inside | r | one-shot, under 1.5 s | 2 | model | 4 |
| `sp.effigy` | A doll binds the strongest enemy in reach: a cord pulled tight, a hollow whisper | r | one-shot, under 1.2 s | 2 | code | 4 |
| `sp.airstrike` | A plane flies in low along the drawn line and passes; the shells' blasts are `tw.mortar.blast` | r | one-shot, under 3 s | 2 | model | 4 |
| `sp.soulhunt` | A daemon's head lands and pours into one enemy | r | one-shot, under 1.2 s | 2 | code | 4 |
| `sp.dragonflight` | A dragon flies across the whole board: great wings and fire passing | r | one-shot, under 3 s | 2 | model | 4 |
| `sp.whiteout` | A snowstorm grows over three seconds, until `sp.whiteout.roar` ends it. The game starts the roar on the tick the storm ends, three seconds in at normal speed, over this file's last tenth of a second: never at the file's end | r | one-shot, 3.1 s | 1 | code | 4 |
| `sp.whiteout.roar` | The storm ends in a Yeti's roar and freezes those inside | r | one-shot, under 1.5 s | 2 | model | 4 |
| `sp.eagles` | Eagles leave the nest to carry an enemy back: a cry and wings | r | one-shot, under 1.5 s | 2 | model | 4 |
| `sp.iceshockwave` | A ring of ice grows over the whole board: the frost of `tw.aerie.hit`, spreading wide | r | one-shot, under 2 s | 2 | code | 4 |
| `sp.menhir` | A standing stone drops onto the path and shoves the enemies aside: one heavy stone on wet ground | r | one-shot, under 1.2 s | 2 | model | 4 |
| `sp.menhir.end` | The stone is worn through and goes: stone breaking up | r | one-shot, under 1 s | 2 | model | 4 |
| `sp.shockwave` | The Stormcaller's bolts strike every enemy in reach at once: the dry crack of `sp.thunderstrike`, several and smaller | n | one-shot, under 0.8 s | 3 | model | 4 |
| `sp.hex` | A curse is laid on the enemies in reach: a hollow whisper that settles on them | n | one-shot, under 0.8 s | 3 | code | 4 |

### Round 5: the loops of the rest of The Storm Ridge

The other 14 of the 46. Each plays for as long as its state stands and several may stand at once, under the rain, the wind and
the music: every one is quiet and narrow, at a tower's loop level (-28 LUFS), mono, seamless by construction, and their lengths
differ so that no two wrap together: no two rows below have one length, and a length that the game does not fix (the aim's
two seconds, the shadow's five, the stream's two pulses a second) is not a round one. With them the level's two beds grow to their final lengths: `amb.rain` to 90 s and
`amb.wind` to 77 s, from the recipes the owner kept, rendered into round 5; the game plays the beds of round 1 (20 s and 30 s).

| Id | What it must say | Heard | Kind | Var | Way | R |
|---|---|---|---|---|---|---|
| `sp.longshot.aim` | The Sniper holds its fire and follows one target for two seconds before the Long Shot: a held breath, tightening | while it aims | loop, 2 s | 1 | code | 5 |
| `loop.stormcloud` | A storm cloud stands over the crowd: one intense storm, a thunder that never stops with its lightning inside it, and no sound for each bolt. As long as the spell, with an end of its own | while it stands | loop, 15.2 s | 1 | model | 5 |
| `loop.scorcher.frost` | The Scorcher streams cold in place of fire: a cold stream that pulses twice a second, the kin of `tw.scorcher.flame` | while it fires | loop, 4 s, with a start and an end | 1 | code | 5 |
| `loop.sundial` | The stone's shadow turns round it once in five seconds: slow, low, barely there. Not in the game since 2026-12-25 | while the stone casts it | loop, 5 s | 1 | code | 5 |
| `loop.zone.fire` | Ground left burning: a small fire crackling. Napalm's alone since 2026-12-26: Scorched Earth is silent | while it burns | loop, 5.6 s | 1 | model | 5 |
| `loop.zone.tar` | Ground left in tar: thick bubbling, slow, a bubble at a time (round 6: slower) | while it lies | loop, 7.6 s | 1 | model | 5 |
| `loop.zone.frost` | Ground left frozen: a thin icy shimmer | while it lies | loop, 6.3 s | 1 | code | 5 |
| `loop.zone.fallout` | Ground that drains the spirit of who stands on it: a low sick hum that wavers | while it lies | loop, 7.3 s | 1 | code | 5 |
| `loop.zone.flare` | A flare burns on the ground and shows what hides: a steady bright hiss | until the wave ends | loop, 5.9 s | 1 | model | 5 |
| `loop.jam` | Towers near an enemy are jammed: a dull interference the player learns as "my towers are slowed", with the weight of a wave of power; every jamming sound of the game follows one scheme (round 6) | while a jammer is near | loop, 6 s | 1 | code | 5 |
| `loop.enemy.aura` | An enemy carries an aura that helps its side: a soft carried tone, the enemies' side: nothing sharp in it, and something of a spirit that mends (round 6) | while it lives | loop, 7 s | 1 | code | 5 |
| `loop.blind` | Ground that blinds the towers on it: a dull veil | until the wave ends | loop, 6.7 s | 1 | code | 5 |
| `loop.zone.heal` | Ground that heals the enemies on it: a soft warm swell, the enemies' side | while it lies | loop, 5.3 s | 1 | code | 5 |
| `loop.zone.haste` | Ground that speeds the enemies over it: a light quick flutter | until the wave ends | loop, 4.3 s | 1 | code | 5 |

### Round 7: what the owner's review asked for, every boss, and the Rift's spells

From the review of 2026-12-25 (`verdicts/2026-12-25-review.json`) and the sounds every boss shares. Levels are section 4's by class, but
for the two loops that lasted too short and too loud: their rows give them. All are kept and shipped (`verdicts/2026-12-25.json`) but `boss.come`:
every boss gets an entrance of its own instead.

| Id | What it must say | Heard | Kind | Var | Way | R |
|---|---|---|---|---|---|---|
| `loop.iceshockwave` | A ring of ice grows over the whole board for five to seven seconds: it begins with the frost's blow, cracks on as it spreads, and sets at the end. Takes the place of `sp.iceshockwave`; told from `sp.eagles` | while the ring grows | loop, 5.7 s, with a start and an end; -24 LUFS | 1 | code | 7 |
| `loop.backlash` | What would have helped a hexed enemy hurts it, for as long as that goes on: a kindness that turns, then gnaws quietly. Takes the place of `tw.burst.backlash` | while it goes on | loop, 4.7 s, with a start and an end; -31 LUFS | 1 | code | 7 |
| `tw.resumed` | A tower held until now works again: `tw.stopped` turned round, rising and shorter | n | one-shot, under 0.35 s | 3 | code | 7 |
| `boss.come` | A boss is on the board, whichever it is: something great steps on. Not for the twins, who have `boss.arrive` | r | one-shot, under 3 s | 1 | code | 7 |
| `boss.phase` | The board stands still 2.4 s and the boss breaks out at 1.2 s: a breath drawn, then the burst | r | one-shot, 2.4 s | 1 | code | 7 |
| `boss.down` | A boss is beaten: the blow first, then its fall | r | one-shot, under 3 s | 1 | code and model | 7 |
| `sp.morale` | Morale: an enemy's will is broken, or a tower's lifted | r | one-shot, under 1.2 s | 2 | code | 7 |
| `sp.breach` | The Breach: the ground opens and swallows those on it | r | one-shot, under 1.4 s | 2 | code and model | 7 |
| `sp.breach.return` | Those the Breach took walk in again: up out of the same ground, a warning | r | one-shot, under 0.65 s | 2 | code | 7 |
| `ui.spell.ready.breach` | The Breach can be cast: the ready chime, and the ground that gives | n | one-shot, under 0.5 s | 1 | code | 7 |

### Round 30: the ground of a finished level, alive between two waves

Between two waves the ground of The Storm Ridge, The Last Hour and The Rift moves (`../FEATURE-finished-level-ground.md`); in a wave it stands still and
is silent. Picture and sound read one timetable, so the times below are the picture's and a sound keeps to them. All of them are ambience: heard over
the level's calm music for as long as the player builds, never like a tower, an enemy or a boss, never tiring. The first is the one near stroke of the
weather's thunder (section 3), and is heard in no wave. What has a place on the board is mono, so that the game can put it there; the rest is stereo.

| Id | What it must say | Heard | Kind | Var | Way | R |
|---|---|---|---|---|---|---|
| `amb.thunder.near` | A bolt strikes where the lanes cross: a crack at 0.0 s that is over with the bolt at 0.55 s, then the cloud answers, a soft roll from 1.1 s on. Weather, and no spell: told from `sp.thunderstrike`, smaller than `boss.thunder.clap`. Every 9 s early in the level, every 5 s late; -22 LUFS | n | one-shot, under 5 s | 3 | code and model | 30 |
| `amb.sand.worm` | A huge worm crawls half sunk through the trough between two dunes: heavy sand pushed aside, slow and deep, no voice and no monster; longer than it ever crawls (14 s) | while it crawls | loop, 17.3 s, with a start and an end | 1 | code and model | 30 |
| `amb.hour.back` | Time runs back over the board: wind and falling sand backward, slow at first, fastest at 2.5 s, still at 5.0 s. The idea of `boss.keeper.turns` without anything of the Keeper's: no brass, no strike, no tick. Every 20 s; -27 LUFS | n | one-shot, 5 s | 2 | code | 30 |
| `amb.rift.swell` | Not in the game: the level's music is enough (owner, round 31); the takes are kept. Energy that vibrates beneath the crust, with something spiritual in it, and lights blocks from below: a low note with an open fifth of the level's own D and A, and no noise, which came as a tide (round 30). Out of nothing, strongest at 4.5 s, gone at 9 s, trembling the faster the stronger it is, with a soft beat every 1.5 s from 0.375 s on. A new one begins every 3 s and no take follows itself, so three takes always sound at once as a chord: no third, no strike, no drop; -33 LUFS each. Two versions, with few and with many overtones | n | one-shot, 9 s, let go when a wave is sent | 3 | code | 31 |
| `amb.rift.ghost` | Not in the game either, by the same answer. The same once the Monolith has fallen: cold and hollow, each beat drawn back into the tear; no voice. The times and the level of `amb.rift.swell` | n | one-shot, 9 s | 3 | code | 30 |
| `amb.rift.opens` | A long tear in the ground widens from a sliver to open within 1.8 s, slow, fast, slow: stone, and a depth under it. Smaller than any boss's fall; -20 LUFS | r | one-shot, under 3.5 s | 1 | code and model | 30 |

### Round 34: the Amber Hive's four spells

The player is the village's beekeeper: in the Siege they guard the hive with its own amber and honey, in the Swarming the village's bowmen and its pond
help against the brood. What each spell does is in `docs/GAMEPLAY.md`. The owner kept all, `sp.honey` in the greater version of round 35. `sp.amber.taken` is
heard every few seconds and `sp.archers.shot` three times a second for 20 s, so the first has the level of **f** and the second lies 3 dB under **m**.

The owner hears them on a page of their own, <https://claude.ai/artifact/AT1PJ5rhf3qMTBVunWDZSG> (private), since the catalogue has no room for another
round. Its collection `ratings` holds an answer a sound; `preferred` names one of two unnamed versions: `sp.honey` A is the heavier one and
B the plain, `sp.splash` A is the plain one and B the heavier.
Round 35, `sp.honey` made anew out of the model's liquid alone, is on the same page, its answer under `sp_honey_r35`: A is the greater one, B the
runnier, C the plain. The plain and the heavier of round 34 had noise from code in them, and are not what the row below asks for.
Round 38, what follows the splash now that the pond drags them in, is there too, its answer for both sounds under `sp_splash_r38`: A is the deeper
version of each, B the plain. The owner kept B. The splash of round 34 stays as it was kept.

| Id | What it must say | Heard | Kind | Var | Way | R |
|---|---|---|---|---|---|---|
| `sp.amber` | The player drops a lump of amber on the lane: heavy, sticky, it lands and stays | n | one-shot, under 0.8 s | 2 | model | 34 |
| `sp.amber.taken` | It sticks to whoever touched it: a short wet cling, clearly smaller than `sp.amber` | n | one-shot, under 0.4 s; level `few` | 3 | model | 34 |
| `sp.honey` | A wall of honey comes down the whole comb in 1.3 s and drags everyone down: one great thick wave, creamy and runny, that swells, rolls over and runs off. The Siege's one big moment a round; no blast, no clean thin water, no surf or hiss. Three versions: the plain, one runnier, one greater (slower and deeper) | r | one-shot, under 3.2 s; it arrives at 1.3 s | 1 | model | 35 |
| `sp.archers` | The village's bowmen take their post on a roof: feet on wood and bows made ready, human and small | n | one-shot, under 1 s | 2 | model | 34 |
| `sp.archers.shot` | Two arrows let go at once: string and a short thin flight; soft, short and never tiring | m | one-shot, under 0.25 s; -27 LUFS | 5 | model | 34 |
| `sp.splash` | The pond leaps over its banks onto everyone round it: one great clean splash and its water falling back. The Swarming's one big moment a round. Two versions, the second heavier | r | one-shot, under 2.5 s | 1 | model | 34 |
| `sp.splash.ebb` | The splash's water runs back into the pond and takes everyone along: a rush that swells to its loudest as the pull ends, 0.8 s in. It begins with the pull | r | one-shot, under 1.2 s | 1 | model | 38 |
| `sp.splash.home` | The pond closes over whom it has taken: one round plunge, then it rocks and lies still. It begins as the pull ends | r | one-shot, under 1.4 s | 1 | model | 38 |
| `ui.spell.ready.honey` | The Honey Wall is open to the player, once a level: the ready chime, and something slow, warm and thick | r | one-shot, under 0.5 s | 1 | code | 34 |

Silent on purpose in this set: damage over time, a status put on or worn off, a heal, an enemy's steps, the
money of a kill, hover, selection.

### Round 36: the Amber Hive, its village and its comb

The level's own sounds beside its spells, its enemies' fights and its bosses. It has two halves (`amber-hive.md` holds every moment
and what stays silent on purpose): in the Siege a village lives beside a dead hive, in the Swarming the hive lives beside an empty village. What
stirs between two waves is ambience, heard for as long as the player builds: small, never tiring, never like a tower or an enemy. Mono where it has
a place on the board. The two beds were offered, not asked for: the owner kept both, 6 dB lower.

| Id | What it must say | Heard | Kind | Var | Way | R |
|---|---|---|---|---|---|---|
| `amb.village` | A village at evening: little wind, the river, far life. The hive says nothing | always | loop, 30 to 60 s, stereo | 1 | model | 36 |
| `amb.hive` | A comb full of life: low, warm, many-voiced, no single bee | always | loop, 30 to 60 s, stereo | 1 | model | 36 |
| `amb.door` | A neighbour's door is unlatched at 0 s and shut at 3.3 s. Two versions, the second with people heard behind it; -29 LUFS | n | one-shot, under 4.2 s | 3 | model | 36 |
| `amb.fish` | One fish comes up in the pond: a small plop; -29 LUFS | n | one-shot, under 1 s | 3 | model | 36 |
| `amb.mill` | Old wood turns, one low creak about every 16 s; -31 LUFS | n | one-shot, under 2.5 s | 2 | model | 36 |
| `amb.gust` | Dry wind over a village that nobody lives in, with leaves; every 11 s; -29 LUFS | n | one-shot, 4.2 s, stereo | 3 | model | 36 |
| `amb.gate.shuts` | The city shuts its gate and bars it, 0.55 s after it begins to move: the village is given up | r | one-shot, under 2.5 s | 1 | model | 36 |
| `amb.barricade.breaks` | The Order's barricade bursts and its beams fall | r | one-shot, under 2 s | 1 | model | 36 |
| `amb.amber.opens` | The amber gives way, 0.4 s after the barricade, and the hive wakes behind it: its hum rises | r | one-shot, under 5 s | 1 | model | 36 |
| `amb.road.opens` | What barred a side road is cleared: a new way in; -25 LUFS | r | one-shot, under 2 s | 1 | model | 36 |
| `amb.wax.breaks` | The wax over the comb's lower opening breaks away, dry; -23 LUFS | r | one-shot, under 1.5 s | 1 | model | 36 |
| `amb.skep.stirs` | Something large stirs in the village's straw hive, a round before it opens; -25 LUFS | r | one-shot, under 3 s | 1 | model | 36 |
| `amb.straw.tears` | That hive is torn open and what is in it let out; -21 LUFS | r | one-shot, under 3 s | 1 | model | 36 |
| `en.cocoon` | A larva spins itself in: kill it now, or meet what it becomes. Told from `sp.amber.taken`, and never sharp | n | one-shot, under 0.6 s; level `few` | 3 | model | 37 |
| `en.hatch` | That cocoon opens and something quick comes out. Told from `en.split` | n | one-shot, under 0.6 s; level `few` | 3 | model | 36 |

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
| `mus.menu.theme`, "Rise and Acid", 56 bars at 105 BPM (128 s), D Dorian | `bed` | The game's theme: a deep cello alone, a tune that leaps an octave and is answered by acid lines, a climax; it dies away before it begins again | the menu |
| | `out.bed` | One bar with a tail (11.4 s): the cello falls to D | a level with music is chosen; that level's music begins a bar later |
| `mus.hour`, 32 bars at 60 BPM (128 s), D minor | `bed` | The Keeper's tune slowed: a far cello over pads and rubbed glass, a bare middle, then the way back | between the waves of The Last Hour |
| `mus.rift`, 32 bars at 60 BPM (128 s), D minor | `bed` | Dark and deep: calls out of a tear, a low cello that answers and goes on alone | between the waves of The Rift |
| `mus.siege`, the sketch hearth of round 36, D Dorian | `bed` | A tavern in the village: lute, recorder, fiddle and hurdy-gurdy sing the Queen's Song, a round of the village's own | between the waves of The Amber Hive's Siege |
| `mus.swarm`, the sketch resin of round 37, D Dorian | `bed` | The hive awake: a hum of many wings, sixes of plucked wood, a slow beat for a part of it; what is left of the same song, far slower | between the waves of its Swarming |

The Keeper's and the Monolith's music are in [`bosses.md`](bosses.md). The two `mus.ridge` rows are the order of round 1. What the game plays of the Ridge's music is less: the one stem `bed` of direction C as
round 2 made it (60 BPM, 32 bars, 128 s), near while no wave is out and far back under a wave, since the owner found music under a wave too much
(`verdicts/`; `../../plans/shipped/sound/mix.md`, "The level's music"). `pulse`, `danger` and direction B are not shipped.

The two voices interlock over one rhythm, so that the player hears a twin's part fall away as it falls and
return as it is reborn. One motif of four to eight notes is stated in the level's music and comes back,
inverted or broken, in the twins': it is written down in the score, for the other levels to restate later.

The fight is driven by the game's events, never by a clock of the music's: the count has no fixed length (a
Freeze or a Silence on the standing twin holds it), the other twin may fall at any moment, and the player
may skip a standstill. So every stem runs on in step from the intro to the end, heard or not, and a state
only fades stems in and out:

| The game says | What plays |
|---|---|
| The twins' round begins | `boss.arrive`; on the next bar line `intro`, then `base` + `thunder` + `lightning`; the weather's thunder is off |
| One twin falls | `boss.twin.falls`; the stems and the rain fade out under it; `hold` |
| A second is counted | `hold`, the standing twin's voice quietly over it, and the next `boss.bond.count` pulse |
| The other falls too | `end`, `boss.end`, then `sig.victory`; nothing before this moment tells it from the other ending |
| The count runs out | `boss.reborn`; the rain returns; `base` + both voices + `fury` fade in at once |
| A twin falls after the rebirth | its voice falls away; no count and no standstill follow, since the Bond acts once a fight; the other's fall ends the fight |

Round 1 of `mus.twins` is the open bet of the whole approach, an epic boss theme from a score: eight
sketches of the twins' theme (`mus.twins.sketch.1` to `.8`, eight bars each, a melody over a bass on plain
instruments, for the owner to pick a tune), and the full set of stems on the sketch its composer ranks
first.

### By a second way

Where the way of making a sound is in doubt, the same cue comes by another way under the same id, for a
blind comparison: the rows marked **1+**, **found** in CC0 banks and edited to the palette and the levels
(package F1, `"way": "found"`), in round 1; and later the same rows **made by a small open model** run
locally (package L1), once the owner has opened its download.

## 6. What the catalogue must let the owner do

See the whole set listed, made or not yet; hear every sound and every variant; hear a frequent sound eight
times in a row with random variants, as the game would play it; loop a loop and hear its join; start a music set and switch its states (building, wave,
danger, and no music at all; the twins' fight through the states of section 5's table); lay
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
 "level": -24.1, "source": "recipes/E2/towers.py", "licence": "PolyForm-Noncommercial-1.0.0", "author": "jTD",
 "listen_for": "the stony burst against the splash of tw.mortar.blast", "flags": []}
```

A music stem adds `"set"`, `"stem"`, `"bars"`, `"bpm"` and `"key"`. `level` is what `sounds.py` measured,
`flags` what it raised and the maker left standing, each with a reason. `listen_for` is one line for the
owner: what to compare and what to listen for.
