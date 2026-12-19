# Tier IV: moments of play

One setup for each "Moment of play" line of the tower files, so that the owner can watch each for half a minute and
judge whether it is fun. Nobody tunes from this file. Each setup was run once on 2026-12-19, before the final
review's fixes: it runs without an error and sets the moment up. "Watch" says what the moment is meant to show;
where the try could not confirm a part of it, the line says so.

## How to run one

Build once, as the `jtd-run` skill says, from the repository root (Git Bash):

```bash
mvn -q package -DskipTests
mvn -q dependency:build-classpath -Dmdep.outputFile=target/runtime-classpath.txt
javac -cp target/classes -d .claude/skills/jtd-run .claude/skills/jtd-run/*.java .claude/skills/jtd-run/td/ui/*.java .claude/skills/jtd-run/td/ui/*/*.java
CP="target/classes;.claude/skills/jtd-run;$(cat target/runtime-classpath.txt)"
```

Then paste one setup between `cat <<'EOF' | java -cp "$CP" Driver` and `EOF`. Each ends by holding the window open
for about 30 s; the window closes by itself after that.

`gates off` makes every tier's free node held, so a tower is stronger than it would be at its XP; the dev panel
(`ctrl+shift+d`) is open because "Fill bars" lives there. `clicktext Fill bars` fills the bars of the selected tower,
which is the tower last placed: do not click on the board before it, or the selection moves. Board cells are
(column, row) from the top left.

## Sniper: Long Shot down a column led by an Elite

```
level 0
setlives 1000
setcredits 50000
gates off
key ctrl+shift+d
sleep 500
place sniper 3 11
node sniper.long_shot
pointer 300 300
script elite knight column 8 knight
waitfor ticks 100
clicktext Fill bars
waitfor ticks 600 35000
quit
```

**Watch:** the column climbs the lane straight above the Sniper; once the bar fills, a thin line runs to the Elite at
the head and the shot hits the Elite and every Knight on the line. One shot; to see another, add
`waitfor ticks 100` and `clicktext Fill bars` again before the last wait.

## Sniper: Snap Shot beside an enemy that casts

```
level 0
setlives 1000
setcredits 50000
gates off
key ctrl+shift+d
sleep 500
place sniper 5 8
node sniper.snap_shot
pointer 300 300
clicktext Fill bars
script champion mender 3 knight
waitfor ticks 600 35000
quit
```

**Watch:** the Champion Mender starts a Cleanse (it lifts the Sniper's Sunder) about 3 s after it enters; the Snap
Shot breaks it at once with a crit, and does again whenever the bar has refilled. The shot is quick; the dev panel's
Speed `-5` slows the game down.

## Burst: a Stormcaller's cloud over a swarm

```
level 0
setlives 1000
setcredits 50000
gates off
key ctrl+shift+d
sleep 500
place burst 2 8
node burst.stormcaller
node burst.storm_cloud
pointer 300 300
clicktext Fill bars
script veteran swarm 12 knight
waitfor ticks 600 35000
quit
```

**Watch:** the cloud forms over the swarm as it reaches the Burst, follows it up the left loop, and a bolt strikes the
healthiest Knight under it every pace, each with an Arc.

## Burst: a Hexer binding a Champion among Grunts

```
level 0
setlives 1000
setcredits 50000
gates off
key ctrl+shift+d
sleep 500
place burst 2 8
node burst.hexer
node burst.effigy
pointer 300 300
clicktext Fill bars
script champion knight 6 knight
waitfor ticks 600 35000
quit
```

**Watch:** the Effigy binds the Champion Knight (the purple area moves with it) while the Grunts behind it take the
Burst's blasts; the Champion raises its shield and calls Squires inside the area.

## Mortar: Flare and Fire for Effect over a slow column

```
level 0
setlives 1000
setcredits 50000
gates off
key ctrl+shift+d
sleep 500
place mortar 5 6
node mortar.flare
node mortar.fire_for_effect
pointer 300 300
script column 8 golem
waitfor ticks 600 35000
quit
```

**Watch:** a column of Golems walks the bottom lane and climbs the left loop slowly; each Flare that lands calls the
next shells of the magazine onto it with no reload between them. In the try, shells and blasts on the column
showed, but a called salvo could not be told apart from single shots in still frames.

## Scorcher: each captive loose over a crowd outside the tower's reach

```
level 0
setlives 1000
setcredits 50000
gates off
key ctrl+shift+d
sleep 500
place scorcher 8 4
node scorcher.daemons_blood
node scorcher.unchained
clicktext Fill bars
place scorcher 8 5
node scorcher.dragons_breath
node scorcher.unchained
clicktext Fill bars
place scorcher 8 6
node scorcher.yetis_breath
node scorcher.unchained
clicktext Fill bars
pointer 300 300
script elite swarm 12 knight
waitfor ticks 600 35000
quit
```

**Watch:** the three Scorchers stand in the middle, far from the entrance; as the swarm appears at the entrance the
three captives break loose and pour over it there: the Yeti's blue cone, the Dragon's red-gold star, the Daemon (the try
showed the Yeti and the Dragon clearly; the Daemon could not be picked out). Each casts once: the towers burn no fuel out there, so their bars do not refill. To watch one captive alone, keep only its
three lines.

## Aerie: a Moonstone nest and a runner about to leave

```
level 4
setlives 1000
setcredits 50000
gates off
key ctrl+shift+d
sleep 500
place aerie 12 8
node aerie.ruby
node aerie.moonstone
pointer 300 300
clicktext Fill bars
key d
waitfor ticks 600 35000
quit
```

**Watch:** round 1 of The Rift sends three Runners on the short cyan lane to the left exit, out of the Aerie's range.
About 8 s in, as the first nears the exit, the Alarm's band lights at the lane's end, a bell shows on the Aerie, and
the eagles fly across the board, take the Runner and carry it back up its lane.

## Aerie: a Bloodstone nest with enemies on two lanes

```
level 4
setlives 1000
setcredits 50000
gates off
key ctrl+shift+d
sleep 500
place aerie 10 8
node aerie.shade
node aerie.bloodstone
pointer 300 300
clicktext Fill bars
key d
waitfor ticks 600 35000
quit
```

**Watch:** round 1 of The Rift sends Walkers out of the tear on the spiral and Runners on the cyan lane; the first in
range sets off the shockwave, a ring that grows from the Aerie over the whole map and freezes both lanes as it passes.

## Obelisk: a rune, the Sundial and the Moon beside a Beacon, and a column with full Toll on a backward day

```
level 0
setlives 1000
setcredits 50000
gates off
key ctrl+shift+d
sleep 500
place beacon 2 6
place obelisk 2 8
node obelisk.rune_of_shadow
node obelisk.sundial
node obelisk.moon_shadow
node obelisk.yesterday
pointer 300 300
clicktext Fill bars
script elite column 8 knight
waitfor ticks 600 35000
quit
```

**Watch:** the sun's and the moon's shadows sweep round the stone; the column, Revealed in the Beacon's light, takes
two Toll from each moon pass, its runes strike, and on a backward day each Knight the shadow passes is put back along
the lane. The notches of the coming backward day are the small marks under the stone. In the try the shadows,
the Toll marks and Revealed showed; a backward day and a rune's strike could not be told from still frames.

## Beacon: Watchman lighting a Sniper as Ghosts walk through its range

```
level 4
setlives 1000
setcredits 50000
gates off
key ctrl+shift+d
sleep 500
place beacon 10 6
node beacon.watchman
place sniper 9 5
pointer 300 300
key alt+j
type 6
key enter
key d
waitfor ticks 800 45000
quit
```

**Watch:** round 6 of The Rift. The Elite Ghost waits in the tear for about 12 s, then walks the spiral through the
Sniper's range; the Watchman rests on the Sniper, every enemy in the Sniper's range is Revealed, and the Sniper
shoots the Ghost as it passes. In the try the Ghost was Revealed and shot; the Watchman's beam could not be
picked out at this size. This one holds the window about 40 s, for the Ghost's wait.
