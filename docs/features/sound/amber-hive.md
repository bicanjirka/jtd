# Sound notes: The Amber Hive's siege and swarming

Notes for a later sound round. The feature (`../FEATURE-amber-hive-siege-and-swarming.md`) builds no sound and no music. Whoever builds
something that moves, opens, breaks or stirs on this level adds a line here: its moment, its length, and where the code would tell the
sound of it. Ids that are not in `Cue` are proposals. How a sound is made and judged: the `jtd-sound` skill and `first-set.md`.

## Has a sound already

| What | Cues |
|---|---|
| The Grandmaster's fight (round 10) | `boss.king.arrive`, `order`, `taken`, `shield`, `leaves`, `returns`, `last`, `fall` |
| The Warden's fight (round 16) | `boss.warden.arrive`, `seal`, `sealed`, `shell`, `hatch`, `frenzy`, `wings`, `fall` |
| Any enemy: its death by rank, a cast, a call, a split, a dodge, a broken shield | `en.death.small`, `en.death.big`, `en.cast`, `en.call`, `en.split`, `en.dodge`, `en.shield.break` |
| Auras and ground that stays | `loop.enemy.aura`, `loop.jam`, `loop.blind`, `loop.zone.haste`, `loop.zone.heal` |
| A round begins or is cleared, a life is lost, the end | `sig.wave.start`, `sig.wave.clear`, `sig.life.lost`, `sig.life.last`, `sig.victory`, `sig.defeat` |
| The level's card in the menu | borrows `boss.warden.wings`; to be looked at again if the card shows more than the comb |

## Has none, and wants one

**The place.** `GroundAmbience` has no row for the comb, so the level is silent apart from its fights.

| Proposed | What it must say | Kind |
|---|---|---|
| `amb.siege` | A village evening: little wind, water, far life. The hive says nothing | loop |
| `amb.hive` | The comb hums, low and many-voiced; the village says nothing | loop |
| the hum as the queen nears | The same hum, fuller in the last rounds, as her chamber glows more | a second layer, or the loop's level |

**The turn, after round 10.** One scene, so one sound or a few that fit in one breath. It comes right after `boss.king.fall` and
`sig.wave.clear`, and must not lie over them.

| Proposed | What it must say | Kind |
|---|---|---|
| `amb.barricade.breaks` | The Order's barricade on the forest track bursts | one-shot |
| `amb.gate.shuts` | The city shuts its gate behind the villagers: heavy wood, a bar | one-shot |
| `amb.amber.opens` | The wax and the amber give way, and the hive wakes | one-shot |

**A side road opens.** One sound for all of them could do, if each opening is to be heard at all: the mountain and farm roads, the
lower opening (its capped cells break) and the village hive.

**Enemies of the hive.**

| Proposed | What it must say | Note |
|---|---|---|
| `en.cocoon` | A Larva spins itself in | Proposed in `sound-map.md`, never made |
| `en.hatch` | A Hornet comes out | Proposed in `sound-map.md`, never made |

The Drones' buzz stays silent by `sound-map.md`: it would never stop. The hive's hum can carry it.

## Life between waves

Each one that is loud enough to be noticed is a candidate; most should stay silent. Filled in as the ground is built.

| What stirs | Half | Moment and length | Told by | Sound |
|---|---|---|---|---|
| | | | | |

## What the ground changes

Each comes with the place's next stage, as the ground spreads from the middle over 1.6 seconds once the round before is over
(`GroundMoods`). Nothing tells the sound of it yet; a `SoundRequest` as the stage begins would.

| What | Before round | Sound |
|---|---|---|
| The mountain road and the farm road are trodden free of grass | 4, 6 | none needed, or the one for all side roads above |
| The wax over the lower opening breaks away | 12 | wants one: dry wax cracking |
| The village hive's road is trodden free | 14 | none needed; the hive's own stirring says it |
| The thicket on the forest track is gone, the comb is lit and the village goes ashen | 11 | part of the turn, above |
| The barricade's beams are gone with the thicket | 11 | `amb.barricade.breaks`, above |
| The city's gate is shut and its windows are lit; the village's windows go out | 11 | `amb.gate.shuts`, above; the windows none |
| The queen's amber has a hole in its side and glows | 11 | `amb.amber.opens`, above |
| The rubble under the bridge and the cart on the farm road are cleared | 4, 6; both are back before 11 | the one for all side roads, above; none as they come back |
| The village hive stirs: light in its mouth | 13 | wants a little: a hum behind straw |
| The village hive is torn open and the hurdle before it is gone | 14 | wants one: straw tearing, then the hum let out |
| The amber glows more, then stands empty and dark | 14, 15; 16 | none; the Warden's own arrival says it |
| More cells of the comb are full, the amber's light reaches further | 12 to 16 | none |

## How the code tells it

- What goes on all the time is a row of `td.sound.listen.GroundAmbience`, chosen today by the ground's motif alone. This level needs the half too.
- What stirs now and then is a `td.board.GroundStir` named by `td.ui.place.PlaceStirs`, by the same times it is painted by;
  `PlaceSoundings` gives it its cue. A new kind of stir is a new `GroundStir.Kind`.
- The Rift's tear (`amb.rift.opens`) is the pattern for a change of the ground after a boss.

## The owner's to decide later

- Whether the place has an ambience at all: for The Last Hour the owner left it out.
- Whether the two halves have music of their own.
