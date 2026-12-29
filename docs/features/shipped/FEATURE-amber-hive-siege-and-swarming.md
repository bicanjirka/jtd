# Feature Request: The Amber Hive, siege and swarming

> **Status: built, 2026-12-29**, by [`docs/plans/shipped/amber-hive-siege.md`](../../plans/shipped/amber-hive-siege.md). Requested 2026-12-28; its facts and technical rules reviewed against the code and as a game design the same day. ✅ settled by the
> requester · ⭐ picked by the author where the requester left it open · 🔧 a technical rule the review against the code added.

A mark on a heading is about its subject; figures, measured facts and what follows from them are the author's.

## Summary

The Amber Hive becomes a story in two halves on a new map. In **the Siege** (rounds 1 to 10) the city sends soldiers through a
village to burn the hive, and the player guards the hive. The Grandmaster's fall turns it over: in **the Swarming** (rounds 11 to
16) the brood pours out against the village and the city, and the same towers now guard them. The level also gets a ground of
the finished levels' quality. New music is not part of it.

### The story ⭐

- **Who the player is.** The village's beekeeper. The old hive in the comb is theirs to tend, and so is the honey hive in the meadow.
- **The Siege.** The queen lies sealed in amber and heals. The city's Order marches to finish her before she is whole, and the player holds it off.
- **Why it turns.** With the Grandmaster fallen nothing keeps her down: she wakes whole and angry. The player's own success lets the hive out.
- **The Swarming.** The villagers have fled into the city and the gate is shut behind them. The player keeps the woken brood from their own
  village and from their neighbours behind that gate.
- **One rule for both doors:** the open door is where they come from, the shut one is what the player keeps.

The board tells it without text:

- The queen's shape is seen inside the amber from round 1, so the player knows what they guard and knows her again in round 16.
- Whoever walks a road in the Siege is the city's. No villager ever does.
- The barricade on the forest track is the Order's own and shut the brood's way out. The carts on the closed roads of the Swarming are the villagers'.

![The agreed map on the board's real cells](amber-hive-siege-art/map-draft.png)

The picture settles where things lie, not how they look. ✅ How they look is settled by the two concept stills, the approved look
of both halves; their known weak spots are the builders' to fix:

![The Siege, approved look](amber-hive-siege-art/concept-siege.png)

![The Swarming, approved look](amber-hive-siege-art/concept-swarming.png)

## Current state

Each point was read in the code on 2026-12-28 (base `2eb3e6f53`).

- The level is one 71-cell lane on a 20×13 board with 186 buildable cells, 16 rounds, 5 lives, the hive's own enemies from
  round 1 and the Warden in round 16. Its floor is a flat honeycomb with husks as the Warden's sign.
- **Lanes.** A level has any number of lanes, each with its own waves, colour and pace; the most any level has is three. A lane
  may start or end inside the board, cross another and send nothing in a round (The Rift does all three). Every lane is drawn,
  closes its cells and is measured for the whole level, also one that is silent: nothing says that a lane is not in play.
- **A round is written as one line per lane,** in the order of the lanes, `e` for a lane that sends nothing (`WaveFileText`). The
  round editor and the round's live readout show one row per lane, the waves panel one per lane that sends.
- **Lanes that share ground** are each drawn with their own dashes and chevrons, one over the other, out of step.
- **Nearness to the exit** is compared between lanes as a share of each enemy's own lane (`PathMotion.progression`): what most
  targeting orders by, what "about to leak" is read from (`FinishLine`) and what the round's "closest to the end" shows. An enemy
  that joins from a short lane therefore ranks far behind one of a longer lane beside it, though both have as far to go. Only the
  order by time to the exit (`SoonestOutSelector`) is free of it. A tower's experience does not depend on a lane's length.
- **Lanes that change in play** (ADR 0044, 0048, 0050): a wall brought down changes one lane for good and is saved; lanes turned
  over belong to one boss's fight, run forward again with the next wave sent and with every load, and are never saved. No lane
  changes between rounds, and nothing follows from a round being won but its pay: the ground and the level's sign are worked
  out from the count of rounds sent, so a load or a jump shows them right with nothing saved. A jump or a skip of the dev panel
  does not pass through the round's end.
- **Buildable cells** follow from the lanes alone (`LevelBuilder.markUnbuildableCells`), for every shape a lane can take. Nothing
  else can close a cell but a tower.
- **A tower's rest heading** is measured once, as it is built, toward the nearest lane as authored, and a restarted wave must
  replay tick for tick (ADR 0021).
- **Standing scenery** does not exist: a level's ground is flat, and what stands is towers and enemies, painted by height, then
  by depth (ADR 0029). Nothing on the board hides an enemy, and no lane passes over another: they cross flat. What the player reads
  off an enemy (bars, badge, marks) is a height of its own, over everything that stands.
- **A wave's enemies appear at their lane's start** with no effect of arriving and can be shot at once, also where the lane starts
  inside the board. A leak fades like a kill; no lane has a standing mark at its end.
- **Whoever a boss brings** comes on its own lane. The Grandmaster's escort and his Order line up behind him, never before the
  lane's start, and wait for room there. The Warden's Nurses march in from her lane's start, and those she calls to seal her fly a
  straight cut of her lane.
- **A finished level's ground** (`docs/UI.md` §8; `docs/features/shipped/FEATURE-finished-level-ground.md`) exists for The Storm Ridge, The Last
  Hour and The Rift; the hive's motif has none. The Rift's changes for good once its boss's round is over, whether the boss fell or
  got through, by a rule written for that one motif; the fall only times the picture. Nothing changes a level's light in play:
  the kept pictures of towers and enemies are keyed by it, so a change would draw them all anew.
- **The level's music** is keyed by its ground's motif.
- **Three tools measure on this level as it is today.** The boss benchmark (`BossArena`) takes the whole level by its name, with
  its board, and replaces its rounds by one round of one line; every type boss's health was set there, and a level whose rounds
  have more than one line cannot be loaded that way. The round bench (`RoundBench`) fights seven of this level's rounds by number
  unless told others. The performance harness plays its crowds on the level with the most free cells, which is this one (186,
  before The Rift and Iron Crossing with 171 each), and its last rounds.
- **The balance tools** take one round out of its level to measure it (`WavePowerReport`, `RoundBench`, `BossCheck`), count a
  tower for one lane, and count ground that two lanes share once for each. The players in code survey the board once a level.
  `PlayCheck --replay` plays a level's stored best play, which names cells and rounds. None is stored for this level
  today (2026-12-28), and `BossCheck` beyond a level's first round needs one.
- **Saves** hold the level's name, the round and the towers' cells. A tower on a cell that no longer takes one is left out and
  reported. The player has no saved game to load: a save is the checkpoint a restarted wave goes back to, gone with the session,
  and with the developer tools on the kept states of earlier rounds, where the report shows in the dev panel.

## What this feature adds

### The map ✅

- The **hive** fills the left side. Its road curls into the queen's chamber. Towers can be built inside and round the curl.
- A **river** runs from the top edge to the bottom one along the hive, under the low cliff its comb ends in. The main road crosses it by a
  wooden footbridge, the lower opening's road by a ford of stones; the forest track runs down its bank.
- **Forest** parts the river from the **village**, which the main road circles. In its middle is a pond,
  round it houses, and small lanes of the village's own lead elsewhere than the main road. They are scenery: nobody walks them,
  they close no cell, and they never read as a road, open or closed.
- The **city** stands in the top right corner behind its wall, far from the hive; **mountains** line the top edge.
- A **meadow** with one large hive the villagers keep lies in the bottom right corner.
- The main road is about 62 cells. The corners checked on the engine's own cells are in "The agreed roads" below.

### Two halves ✅

| | The Siege, rounds 1-10 | The Swarming, rounds 11-16 |
|---|---|---|
| Main road | City gate to queen's chamber | Queen's chamber to city gate, the same road |
| Side road A | Farm road from the east edge into the village (59%) | The hive's lower opening, from the left edge to the forest (80%) |
| Side road B | Mountain road from the top edge, under a bridge, into the village (72%) | The village hive, out of the meadow into the village (54%) |
| Forest track C | Barricaded and overgrown | Open: past the village, forest to forest (63%) |
| City gate | Open | Shut |
| Queen's chamber | Sealed amber, dull | Open |
| Village | Alive: lit windows, people's traces | Dark and deserted |
| Hive | As if dead: dull, still | Alive: lit, moving |

A percentage is the whole way an enemy of that road walks, its own stretch and the main road from where it joins, as a share
of the main road (measured: 59, 72, 80, 54 and 63 to 64).

- Only the roads of the half in play are shown as roads and send enemies. The other half's show as closed: wax over the hive's
  openings and a barricade and undergrowth on C during the Siege; a cart or rubble on the farm and mountain roads during the Swarming.
- 🔧 **The player never sees more than four open roads at once.** The panels, the round editor and a round's text show the roads open in
  that round, and no row for a closed one. ⭐ Each road has a colour of its own: the farm road and the hive's lower opening are different places.
- 🔧 Which roads are open is known for every round before the level begins, and is shown from the moment the round before is won.
- ⭐ **Each side road opens with the first round that sends something down it,** so the player sees it open one building phase ahead. Until then
  it shows as closed. The forest track opens with the turn. An opened road stays open to the end of its half, also in a round that sends nothing down it.
- ⭐ A side road's first round is light: a defence that already stands at the join holds it, with no tower built for it alone; each side road carries its round's main threat at least once.
- **No cell changes its use in play**: what either half's roads need is closed to building from the start, and the player sees why.
  ⭐ A closed road leaves patches of its bed, grown over, so that its cells do not look free. The overgrown forest track of the
  Siege is the exception: its undergrowth says it.
- **A road is of the ground it comes over:** paved from the city's gate to the bridge, then a track, a footpath by the village, and over
  the comb a trail worn by the brood; stony out of the mountains, rutted from the farm. One ground grows into the next.
- The player learns before the first purchase that the level will turn, and between rounds always sees which way the next one comes. ⭐ The level's
  card says it in a line, and the strip of rounds shows two groups with the turn marked between them.
- An enemy that joins from a side road counts as near its exit as one of the main road beside it: for every tower, for the alarm
  at a road's end and for what the panels say of how close the round came.
- Roads that share ground read as one road.

### The turn ✅

It happens once, as round 10 is won. The Grandmaster's fall breaks the barricade on C open, the gate shuts, the amber opens, and life goes
from the village to the hive. One short scene, not overloaded with effects. The player then builds as long as they like. A game loaded
or jumped to after it shows the second half at once.

- 🔧 **The turn is the round's, not the kill's.** It comes when round 10 is over and the level is not lost: also when the last of the
  Order falls after the Grandmaster, and when the round was cleared by hand. Without his fall the scene plays all the same.
  Nothing turns while an enemy of round 10 still walks.
- ⭐ The Grandmaster's last phase darkens the board. The light that comes back after his fall comes back swapped: the village dark, the hive lit.
- 🔧 The player can build, sell and upgrade while the scene plays, and it never delays the next round.
- 🔧 A wave restarted, or a game gone back or jumped to round 10 or earlier, shows the first half again, whole.
- 🔧 Nothing new is saved for it.

### Closed cells ✅

A level can name cells that take no tower because something stands or lies there: the city, the chamber, the pond, the river, houses, a windmill, the village hive,
some trees and mountains. What is closed looks closed; what looks free is free. The buy cursor treats them as it does a road.
128 cells stay free, 50 of them in the hive; "The agreed roads" names the 49 that landmarks close (counted on the engine's
cells, 2026-12-28).

✅ The river closes the cells at the forest crossroads (6,2 to 6,6), which were to stay free before it came.

### Scenery that enemies come out of ✅

- **The queen's chamber** has the shape of the Warden's sealed amber and lies over the road's end: enemies go in and come out of it.
- **The city gate** lies over the road's other end in the same way. So does the mouth of the village hive for its road.
- **The bridge**: the city road runs over it, the mountain road under it, through an arch that faces the viewer. An enemy up to a
  Champion Golem's size passes under whole. Bosses keep to the city road. An enemy under the bridge can still be hit and its
  signals stay readable.
- 🔧 **Scenery is looks only.** Whoever is on a road can be shot, selected, pointed out and caught in a blast from its first tick,
  covered or not; a blast on the bridge hits who walks under it, and the other way round. No rule of the game asks what stands where,
  beyond the closed cells.
- 🔧 What lies over a road's end covers about a cell of it and no more, so that nobody fights long unseen.
- 🔧 Whichever boss comes out of the gate or the amber is larger than a Champion Golem: it is seen to come out like everyone else, but is
  neither cut off nor hidden by what it comes out of.

### The ground ✅

A place of its own at the quality of the three finished ones, to the same standard: relief in few flat tones, calm along the
roads, alive between waves, **still while a wave is out**, never competing with what the player reads. In the Siege the village lives
and the hive lies dead; in the Swarming it is the other way round.

- ⭐ A few bees circle the village hive during the Siege; from round 13 it stirs, before its road opens in round 14.
- ✅ The queen's chamber glows more and looks more different in the last rounds of the Swarming: ⭐ a little more each round from 14. ⭐ In round 16 the Warden walks out
  and it stays dark and empty.
- The village's windows light up again once the level is won.
- ✅ **Life between waves is part of this feature**, as the three finished levels have it, not only the still ground: each half has
  its own, by the standard of `docs/UI.md` ("Alive between waves", "Still while a wave is out"). It is not what is left out if the
  work runs long.
- ✅ **The city rises over the board's top edge** into the empty strip above it, as the peaks and the tree do in the concept stills,
  for the depth it gives; the city needs it most. More peaks and other standing things of the top row may reach into the strip too.
  The board gets no fuller by it: what is added is height and a skyline over the edge, and no cell more is closed. A boss, a health
  bar and a tower of the top row stay readable before the skyline, and the strip stays bare on the other levels.
- ✅ **The city is rich, compact and aslant** (the owner, 2026-12-29): many roofs and towers between two walls, no street in it, and one great
  gate between two towers that the road comes out of. All of it stands on the slant of that gate, and it may take more cells for it. Two
  drafts were refused: a street that ran on behind the gate, and a city that faced the viewer behind a gate that did not.
- Sound is not built here. Notes on what of this level has a sound, what has none and what would have to be made are kept in
  `docs/features/sound/amber-hive.md`.
- The menu's card shows the same place.

### The rounds

Sixteen, the same in number as today, and five lives, one count for both halves. The level stays the first of the six and the gentlest.
✅ A big test in round 8, the Grandmaster in 10, a strong Champion as a gate before the last boss, the Warden in 16, Golems from the mountains. All else is ⭐, that gate's round and
affixes too. The numbers come from the balance tools and the requester's play.

| # | Ranks | Main road | Side roads | What it asks |
|---|---|---|---|---|
| 1 | Grunt | Two files of Walkers | | The road, and what lies at its end |
| 2 | Grunt | Walkers, the first Knights in pairs | | Plates blunt small hits |
| 3 | Grunt | Three Knights abreast with a Mender at their heels, Walkers, a Knight and his Mender | | A wall and its healer |
| 4 | Soldier | Knights and Walkers, a Knight and his Mender last | **Mountain opens:** a Knight leads two Golems, late | The second road, past the join |
| 5 | Soldier | A Commanding officer with a column of Walkers at his heels, a Relay, Walkers | Mountain: two Golems | The officer first |
| 6 | Soldier, first Veteran | A wall with two Menders at its heels, Walkers, one Veteran Knight and his Mender | **Farm opens:** Runners in pairs, one Courier | The short road is the fast one |
| 7 | Veteran | A Warding sergeant, a line of Iron Knights and two Menders in one block, Templars, Juggernauts | Mountain: Golems with a Mender. Farm: Runners, Skirmishers, Couriers | All three roads, both kinds of damage |
| 8 | Veteran, an Elite | An officer with four Knights back to back, a Juggernaut | Farm: Runners. Mountain, last and alone: **an Elite Golem, Tough** (twice its health) | **Gate:** lasting damage through armour and shields. A Champion was refused: no defence this purse buys held it (`docs/TUNING.md`) |
| 9 | Veteran | A thin column of Walkers, two Templars | Farm: Rich Couriers with Runners | A breather that fills the purse |
| 10 | Boss | **The Grandmaster** and his Order; at his heels a Warding Juggernaut and two Menders | | **Gate and boss.** Pays ahead for the first towers of the Swarming |
| 11 | Soldier | One Drone alone, a pause, then files of Drones with Larvae between | Forest track, at the very end: three Hornets | Packs; the amber is their door |
| 12 | Soldier, Veterans | Files of Drones, Hive Guards with Brood Nurses behind them, Larvae | **Lower opening opens:** Hive Guards, Drones behind, all Soldiers | The wall; the Nurse first |
| 13 | Veteran, Elites | Larvae, a swarm of Mites | Forest track: a line of Hornets, then two Elite lines | **Gate:** damage that needs no aim, and holds |
| 14 | Veteran, Elites | Elite Hive Guards, Elite Nurses, Drones, an Elite file last | **Village hive opens:** Drones and Mites. Lower opening: one file | A breather, but the east needs cover |
| 15 | Elite, a Champion | Elite files, **a Champion Hive Guard, Commanding and a little Tough**, two Elite Nurses | Lower opening: Drones. Village hive: Drones and Mites. Forest track: one late line of Hornets | **Gate:** every bee on any road hardens the Champion, so clear them first |
| 16 | Veteran, Elite, Boss | A vanguard of files, then **the Warden**, more files | Lower opening and village hive: files of Drones | **Gate and boss** |

- ✅ **The Order marches in formation by the Following affix** (`following`, `docs/WAVE-SCRIPTS.md`): whoever has it keeps its place behind the
  enemy sent before it, at that one's pace. The requester's uses: an armoured leader with Menders and other support behind it, Knights
  packed back to back, and the Grandmaster with healers and shield-givers at his heels. ⭐ It is taught small first, one leader and one
  Mender, before a gate rests on it. It is the Order's alone: the brood swarms and keeps no line, which tells the two halves apart.
  The bosses' and gates' power is measured with their followers.
- ✅ **The brood has twice the health of its like.** The bees are clones of common enemies and are met only in the second half, so their base is
  raised instead of their rank: rounds need no Elite or Champion to be strong enough, and ranks rise because the hive grows stronger. ⭐ One factor
  for the whole brood, 2. A swarm is many bodies, so the pay stays that of its like: both were
  measured, and twice the pay left the purse idle (`docs/TUNING.md`). The Warden's fight keeps the Drones and Nurses it has
  today, named Royal Drone and Royal Nurse, and the bench level its brood.
- **The Order needs no enemy of its own and no new look:** formation makes it one army. Walkers are its pilgrims, Relays its signallers, Golems its
  hired stone.
- **Out of the cast:** Yeti, Magma, Salamander, Ghost, other levels' own enemies, every other boss, and the hive's Champions but the Guard.
- Larvae and Nurses never come by the forest track or the village hive's road.
- The hive's enemies are each met once at a low rank before they are dangerous.
- No cell serves both halves better than each half's best cell serves its own.
- Fire must not carry the Swarming alone: nothing in the hive resists it. If play shows that it does, the Champion of round 15 is Fireproof.
- **The Grandmaster's power** stands at 12, well under 100, which was set against a purse of 1,600 credits: the level has paid about
  1,010 before round 10 (630 before round 8, 2,270 before round 16; `WavePowerReport`, 2026-12-28).
- **What a leak is:** in the Siege a soldier has reached the queen, in the Swarming a bee is over the wall.

## Interconnections

- **`TODO.md`, "The late game is over-supplied"**: this level's retune is part of this request; its entries for the hive are closed or rewritten with it.
- **`TODO.md`, the entries on the Grandmaster and the Warden**: their fights are not changed here. The Warden's road becomes about
  an eighth shorter and begins in the amber, so her round is weighed again with the level's.
- **Tools that name or pick this level**: the boss benchmark, the round bench (`docs/BALANCE.md`), the performance harness, the
  best play `PlayCheck` stores of a level, and the sound script that plays the Warden sealing herself (`jtd-sound`).
- **The Labyrinth's walls** (ADR 0044) and **The Rift's opened ground** are the nearest things the game already does.
- **`docs/features/shipped/FEATURE-sound.md`**: this level's music is still to come.

## Constraints and open risks

- The type bosses' benchmark must keep reading what it reads today, whatever becomes of this level's lane. 🔧 So must the round
  bench and the performance harness: with fewer free cells here the harness would move to another level unasked, and the budgets
  with it.
- The other five levels play and look exactly as before, their rounds' luck included.
- The Grandmaster's Order and the Warden's Nurses come in from where their lane begins, which is now inside the board, in a gate and in the amber.
- A restarted wave replays tick for tick on either side of the turn (ADR 0021).
- Every balance tool measures a round on the roads of that round, and a player in code places for them.
- Where roads share most of their ground the wave report's need, which counts a tower for one lane, reads too high. The level's
  rounds are proved in play.
- The level's light and music stay one through both halves: the halves differ in the ground, not in the light.
- What stands over a road must never hide a health bar, a leak or an enemy for longer than it takes to pass.
- A closed gate at a road's end: an enemy that gets through has to read as a leak all the same.
- Performance budgets hold, and nothing in a wave gets slower.
- Kept states of this level's earlier rounds, which only a developer has, lose the towers whose cells are closed now and say so,
  as today; what was measured of its rounds is stale. The level has no stored best play yet: its first is played on the new map.
- The menu, the results card and the panels show levels of up to three lanes so far; this one shows up to four at once.

## Decisions made

- ✅ Two halves with sides that swap; the part names the Siege and the Swarming; side roads differ between them.
- ✅ The Grandmaster's fall opens the forest track. The mild side road through the hive's roof is dropped for the village hive.
- ✅ The gate and the amber are a pair. No cracking walls.
- ✅ The queen's light grows only late in the Swarming.
- ✅ Several roads send enemies in one round, as the table of rounds says: up to three open in the Siege, up to four in the Swarming. Roads of the two
  halves are never in play together: nobody walks against anybody, and the roads change only on an empty board between rounds 10 and 11.
- ✅ No new music. ⭐ No new sounds either: what the game already plays goes on.
- ✅ The look of the two concept stills. The river came later, and runs through the forest crossroads. The pond has no fountain.
- ✅ Life between waves in both halves is in scope and is not cut. The city, and what else stands in the top row, rises over the
  board's top edge.
- ⭐ Out of scope: a spell of the beekeeper's own, lights that go out with each leak, honey that spreads along the road, playing again from the turn after a loss.
- 🔧 From the review against the code: four open roads at most, never seven; the turn is the round's; scenery is looks only; a
  boss is never hidden; the tools that measure on today's level keep it.

## Open questions

None.

Settled after the reviews, before the river: no obstacle at the forest crossroads, whose cells reach every route but cover less road than the best cells
of either half (measured); each side road opens with its first round (above); a boss, or a Knight of the Order, that gets through loses the
level, so no round 11 follows one; lives are one count; the level is tuned in play, since the wave report reads too high where roads share
ground.

## The agreed roads

Corners by cell, in the way the Siege walks them; checked on the engine's cells with the corner rounding of a finished level.

| Road | Corners |
|---|---|
| Main, city to village | 17,1 · 8,1 · 7,2 · 7,6 |
| Main, round the village | 9,6 · 10,4 · 12,3 · 14,3 · 16,4 · 17,6 · 17,8 · 16,10 · 14,11 · 12,11 · 10,10 |
| Main, into the hive | 7,10 · 2,10 · 1,9 · 1,3 · 2,2 · 4,2 · 5,3 · 5,5 · 4,6 · 3,6 |
| Siege A | 20,7 · 18,7, joins the main road at 17,8 |
| Siege B | 13,-1 · 13,3, joins at 14,3 |
| Swarming A | -1,12 · 5,12 · 6,11, joins at 7,10 |
| Swarming B | 18,11 · 17,11, joins at 16,10 |
| Forest track C | leaves at 7,10, joins at 7,6 |

Cells that landmarks close, besides the roads' own (⭐ the drawing may move single houses, trees and peaks; the count of free cells may not
fall by more than a few). ⭐ The concept still of 2026-12-28 moved no road; it took one house away and drew the village hive smaller:

| Landmark | Cells |
|---|---|
| City | 17,0 · 17,2 · 17,3 · 18,0 to 18,3 · 19,0 to 19,3 (its fourth row since 2026-12-29: all of it stands aslant, on the line of its gate) |
| Queen's chamber | 2,5 · 3,5 · 2,6 |
| Pond | 12,6 to 14,8 |
| Village hive | 18,10 · 19,10 · 19,11 (its road starts in 18,11) |
| Houses | 12,5 · 15,5 · 11,8 · 15,8 · 13,10 · 19,8 |
| Windmill | 18,4 |
| Peaks | 9,0 · 10,0 · 15,0 · 16,0 |
| River | 6,0 to 6,12, but for 6,10 and 6,11, where roads cross it |
| Trees | 8,9 · 7,11 · 8,11 · 8,12 |
