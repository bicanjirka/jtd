# How to run the preview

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

## Scripts

`td/` is the folder of that name beside this file.

- **A script** is a class in `td/scripts/`, named by `scene=`: it says what each moment's scene holds. Copy one of those there; it needs no entry anywhere. Its first scene counts as heard already, as after a game was loaded, so begin with one that has a place and holds nothing (`SoundScene.silent` counts as no scene).
- **The mixer itself**, in scenes built by hand: `SixWaves`, `CrowdAtThreeSpeeds`, `AnnouncementOverTheCrowd`, `NukeInTheRain`, `PauseUnderABoss`, `StandstillThenWeather`, `ThunderLeavesTheScene`, `TwoEndings`, `WavesOverMusic`, `FightOnABarLine`, `StemComesLate` and `TakeReloaded`. The comment at the head of each says what it shows.
- **`scene=PlayerActs`** is a script that is a play, not scenes built by hand: a real play of the player's acts (building, buying, tiers, selling, refused casts, ready spells), which prints each act with its time, to be read beside the list.
- **`scene=MenuIntoLevels`** goes from the menu into a level and back, once for each level that has music and once for one that has none: the change of music into every level that has some.
- **The twins' fight** is four real plays of their round with nobody else in it, each twin brought down at a set moment: `TwinsFallInTime`, `TwinsCountRunsOut`, `TwinsCountIsHeld` and `TwinsAtSuperFast`. Each prints what the scenes say of the fight with its time, to be read beside the list. A fifth is a class of a few lines over `td/PlayedTwins.java`.
- **Sounds a real play seldom reaches** have plays of their own, each a few lines over the towers it plays: `UpgradesAtWork` (`td/PlayedUpgrades.java`: the Sniper's, the Burst's and the Scorcher's upgrades and the enemies' casts), `EaglesAtTheExit`, `SpellsOfTheStones` (`td/PlayedTowers.java`: the Aerie, the Obelisk, the Mortar and the ground), `TowersOneByOne` (each tower alone, for its shot, landing and burst), `ThunderstrikeOnAPack`, `RunesAndAuras` (runes, tar, breaking shields, auras), `StoppedTowers` (`td/PlayedStops.java`), `BossBreaksAndFalls`, `SpellsOfTheRift`, `SpellsOfTheHive` and `SpellsAsTheWaveEnds`, which casts every tower spell on its wave's last tick. `EaglesAtSuperFast`, `StoppedAtSuperFast` and `SpellsAsTheWaveEndsAtSuperFast` are the same at super fast, where a mark kept too short is missed between two pulses.
- **A boss by its own sounds** has a script over `td/PlayedBoss.java`, which wears it down, lays effects on it and fells it at set times and prints how its fight stands: `KeeperTurnsTheHour`, `VigilKeepsWatch`, `RegrowthThrowsItsTails`, `ImmaculateIsSoiled`, `WinterWalksIn`, `CalderaOpensAndShuts`, `LandslideComesApart`, `UntouchableIsTouched`, `WardenSealsHerself`, `ColossusOpensItsDoor` (the Molten Core with it), `MonolithGoesHome`, `TalosThrowsItsShell`, `MinotaurRunsAtTheWalls`, `HauntingLeavesItsMist`, `PilgrimageRingsItsBell`, `LastLapChasesItsShadow`, `GrandmasterMovesHisPieces`, `BlackoutTakesTheLight`, `CitadelIsBreached`.
- **A boss's music before the game can play it** is laid under a real fight outside the game: `KeeperUnderFire` is his fight with towers firing, and `docs/features/sound/recipes/M3/keeper_in_his_fight.py` mixes the music of `keeper.py` under it, running backward while time turns back. His is in the game now, and its render by `KeeperUnderFire` is that mix. The Grandmaster's sketches lie so under `GrandmasterInStep`, by `docs/features/sound/recipes/M9/grandmaster_in_his_fight.py`; `GrandmasterUnderFire` is his own round with towers firing. `CalderaInStep`, `CalderaSeldomFrozen` and `docs/features/sound/recipes/M11/caldera_in_her_fight.py` did the same for the Caldera, whose music follows her crust; hers is in the game now, and a render by those two is that mix. `WardenUnderFire` is the Warden's fight, long enough for each loop of her music to come round.

## Options

- **A real play** takes `level=` (`"level=The Rift"`; The Storm Ridge), `calm=` (1: the seconds from a clear to the next wave, more to hear a level between waves), `round=` (1), `rounds=` (2), `speed=normal|fast|superfast` or a number of times normal speed, the towers' `tier=` (the highest) and `pick=<node id>,<node id>`. `name=` names the files: a plain name, not a path.
- **With `film`** it also writes `<name>.film.mp4`, the board at each moment, silent and in time with the WAV (needs ffmpeg with libx264). Only a real play has one: scenes built by hand have no board.
- **With `line`**, for a script or a play, it runs in its own time through the game's sound thread and opens the machine's audio
  line; it writes the list alone and prints each block that came late. Two things keep it unheard: the desk gets a master gain of zero, and the tool refuses to hand on a block that is not all zeros. Never weaken either. It ends with an error where the sound ends before the script, or where a sound cannot be loaded.
- **To try a take in the game's mix**, lay it as `<sound>.1.wav` in a folder and name that folder with `-Djtd.sound.folder=`. It takes the place of all the game's takes of that sound.
- **A cue the game has no file of yet** cannot be tried that way: the game does not start without its built-in files. Lay its takes as `sound/<cue>.<n>.wav` in a folder outside the repository and add that
  folder to `CP`. The build passes with them too: `mvn verify "-Dmaven.test.additionalClasspath=<folder>"`, with the loops and the music as `.ogg`, as they ship.

## Reading what it wrote

- **Look at the render** with `sounds.py`, as at any WAV (`SKILL.md`, "Measuring a sound"). Its flags are made for one sound: silence in front and behind is no fault here.
- **A loop in the list** has a line as it begins, as it comes back before it has faded, and as it ends; its start and its end have lines of their own, under the names of their files. One that finds no voice says so once, however long it waits.
- **The music in the list** has a line as it goes over to another state, named `mus.<state>` (`mus.calm`, `mus.back`, `mus.silent`, `mus.leaves` as the menu is left for a level with music; in a fight `mus.intro`, `mus.stands`, `mus.held`, `mus.counts`, `mus.harder`, `mus.hardest`, `mus.turns.harder`, `mus.turns.hardest`, `mus.fight.over`), at the frame of the change. Each stem has lines like a loop's, under the name of its file (`mus.ridge.bed`); one that only gets louder or softer has none, and one that plays once has none as it comes to its end.
- `not loaded` in the list is a sound that plays once and whose file could not be read (the log above says why), or whose sample a script holds back. A loop without its file, or a start or an end without one, has no line.
