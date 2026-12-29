# Sound notes: The Amber Hive's siege and swarming

Notes for a later sound round. The feature (`../shipped/FEATURE-amber-hive-siege-and-swarming.md`) builds no sound and no music. Whoever builds
something that moves, opens, breaks or stirs on this level adds a line here: its moment, its length, and where the code would tell the
sound of it. Ids that are not in `Cue` are proposals. How a sound is made and judged: the `jtd-sound` skill and `first-set.md`.

## Where we are

- **Rounds 36 and 37 are judged, and all that the owner kept is in the game** (`verdicts/2026-12-29-hive.json`): the Siege's music is the
  sketch hearth, the Swarming's the sketch resin (`mus.swarm.sketch.5`, whose kalimba is lumps of amber); the beds of the village and of the hive
  play 6 dB lower, the door is the plain one, and the cocoon lost its sharp top. No sound of the level is open.
- **The review page** is not built anew yet: it stood at 254.7 of its 256 MiB, so room for this level's music has to be made there first. It is due now.
- The working files are in `audition/hive-r36/` of the checkout with the rounds.

### What the list below still lacks

- The hum that grows fuller as the queen nears: the hum plays at one level.
- The menu's card still borrows `boss.warden.wings`, all the time, though it shows the city, the village and the march as well.

### What round 36 decided without the owner

- The Siege's music ends as the gate shuts and the Swarming's begins as the amber opens; the turn between them is silent but for its three sounds.
- At least 12 s lie between two doors that are heard, though more of them open.
- Both halves sing one song (`recipes/M8/queens_song.py`): the village as a tavern, the hive as what it remembers of it.

### What the round found out

- A body that another turned into carries that one's last cast. So the Cocoon's row tells the spinning and the Hornet's the hatching, never the Larva's.
- The harness against its base, with the wiring: tick +4 % at p50, frame build +2 %, sound scene 0.020 ms at p99: within.

## Has a sound already

| What | Cues |
|---|---|
| The Grandmaster's fight (round 10) | `boss.king.arrive`, `order`, `taken`, `shield`, `leaves`, `returns`, `last`, `fall` |
| The Warden's fight (round 16) | `boss.warden.arrive`, `seal`, `sealed`, `shell`, `hatch`, `frenzy`, `wings`, `fall` |
| Any enemy: its death by rank, a cast, a call, a split, a dodge, a broken shield | `en.death.small`, `en.death.big`, `en.cast`, `en.call`, `en.split`, `en.dodge`, `en.shield.break` |
| Auras and ground that stays | `loop.enemy.aura`, `loop.jam`, `loop.blind`, `loop.zone.haste`, `loop.zone.heal` |
| A round begins or is cleared, a life is lost, the end | `sig.wave.start`, `sig.wave.clear`, `sig.life.lost`, `sig.life.last`, `sig.victory`, `sig.defeat` |
| The level's card in the menu | borrows `boss.warden.wings`; the card shows more than the comb by now, so it is to be looked at again |

## Got its sound in round 36

What each must say is a row of `first-set.md`, "Round 36".

| Id | Its moment |
|---|---|
| `mus.siege`, `mus.swarm` | The music of each half between its waves, far back in a wave. The Siege's goes as the gate shuts; the Swarming's begins as the amber opens |
| `amb.village`, `amb.hive` | A bed under each half, all the time. The owner kept both, 6 dB lower |
| `amb.gate.shuts`, `amb.barricade.breaks`, `amb.amber.opens` | The turn after round 10, at 0.55, 4 and 4.4 s of its scene |
| `amb.road.opens` | The mountain road and the farm road are cleared, 1.6 s after rounds 3 and 5 |
| `amb.wax.breaks` | The wax over the lower opening breaks, after round 11 |
| `amb.skep.stirs`, `amb.straw.tears` | The village's hive stirs, after round 12, and is torn open, after round 13 |
| `amb.door`, `amb.fish`, `amb.mill` | The village's life between waves, in the Siege and once the level is won |
| `amb.gust` | The empty village's, in the Swarming |
| `en.cocoon`, `en.hatch` | A Larva spins itself in, a Hornet comes out: until then heard as any call is |

The Drones' buzz stays silent by `sound-map.md`: it would never stop. The hive's hum can carry it.

## Life between waves

Each one that is loud enough to be noticed is a candidate; most should stay silent. Filled in as the ground is built.

| What stirs | Half | Moment and length | Told by | Sound |
|---|---|---|---|---|
| A house door opens and light falls out | Siege, won | Two of three stretches of 5.5 s; open 3.6 s | `HiveTimes.stretch`, `since`, `isFish` | `amb.door` |
| A fish comes up in the pond | Siege, won | The third stretch; 2 to 3 s | the same | `amb.fish` |
| The river runs down the board | both, and the level won | all the time between waves; still while a wave is out | none needed | none of its own: `amb.village` has far water in it |
| Windows and the gate's lamp waver | Siege; the windows once won too | all the time | none needed | none |
| Bees at the village hive, calm | Siege | all the time | none needed | none |
| Cells of the comb run full and dry | Swarming | about 5 s each, a few at a time, one near the queen every 10 s | `HiveTimes.changed` | none; the hum carries it |
| Workers crawl from cell to cell | Swarming | all the time | none needed | none |
| The queen's amber breathes, deeper and faster in the last rounds | Swarming | every 4 to 6 s | `HiveTimes.breath` | could swell the hum with it |
| A gust over the empty village: leaves, wrinkles on the pond | Swarming | Every other stretch of 5.5 s; 4 s | `HiveTimes.isGust` | `amb.gust` |
| Bees leave the village hive, restless | Swarming, before the last rounds | all the time | none needed | `amb.skep.stirs`, once |
| The windmill's sails turn | Siege, and the level won | all the time between waves, slowly; still while a wave is out | `HiveMill.heading` (a turn takes some 16 s); a `GroundStir` of its own would tell a creak once a turn | `amb.mill`, every third stretch: what creaks is not seen, so it needs no heading |

## What the ground changes

Each comes with the place's next stage, as the ground spreads from the middle over 1.6 seconds once the round before is over
(`GroundMoods`). `HiveStirs` tells its sound 1.6 s after the round, as a stir of the ground.

The turn is a scene of its own (`TurnTimes`, in seconds of the game's clock from the end of round 10), told only where that round was
played to its end (`WaveClock.cleared`). The gate's leaves close from 0.55 and meet at 1.1; the houses go dark one by one until about
3; the barricade bursts at 4 and its beams lie by 4.6; the plug of the amber bursts at 4.4 and its hole is open at 5. A round sent
into it runs the rest out in a third of a second, so a sound of it must be able to be cut or left out. The level won lights the
village's windows one after another in the same way, under `sig.victory`: none needed.

| What | Before round | Sound |
|---|---|---|
| The mountain road and the farm road are trodden free of grass | 4, 6 | `amb.road.opens` |
| The wax over the lower opening breaks away | 12 | `amb.wax.breaks` |
| The village hive's road is trodden free | 14 | none; `amb.straw.tears` says it |
| The thicket on the forest track is gone, the comb is lit and the village goes ashen | 11 | part of the turn, above |
| The barricade's beams are gone with the thicket | 11 | `amb.barricade.breaks`, above |
| The city's gate is shut and its windows are lit; the village's windows go out | 11 | `amb.gate.shuts`, above; the windows none |
| The queen's amber has a hole in its side and glows | 11 | `amb.amber.opens`, above |
| The rubble under the bridge and the cart on the farm road are cleared | 4, 6; both are back before 11 | `amb.road.opens`; none as they come back |
| The village hive stirs: light in its mouth | 13 | `amb.skep.stirs` |
| The village hive is torn open and the hurdle before it is gone | 14 | `amb.straw.tears` |
| The amber glows more, then stands empty and dark | 14 to 16; as the Warden steps out in 16 | none; the Warden's own arrival says it |
| More cells of the comb are full, the amber's light reaches further | 12 to 16 | none |

## How the code tells it

- What goes on all the time is a row of `td.sound.listen.GroundAmbience`, chosen by the place (`SoundPlace`): the ground's motif and, on this level, the half. The music's sets (`MusicSets`) go by it too.
- What stirs now and then is a `td.board.GroundStir` named by `td.ui.place.PlaceStirs`, by the same times it is painted by;
  `PlaceSoundings` gives it its cue. A new kind of stir is a new `GroundStir.Kind`. This level's are in `HiveStirs`; the turn's are told for a
  second of the game's clock, so that none is skipped at a fast speed.
- The Rift's tear (`amb.rift.opens`) is the pattern for a change of the ground after a boss.

## The owner's to decide later

- Whether the hum swells as the queen nears, and what the level's card in the menu sounds like.
