# Balancing enemies, bounties and waves

How the game's enemies, what they pay, the waves they come in and the towers that meet them are held to one scale,
and how to check that they still are after a change. The enemy tool uses no tower; the tower bench measures the
towers in code; the wave tool weighs a round with no tower and prices its defence with what the bench measured.

```bash
mvn -q compile exec:java -Dexec.mainClass=td.balance.EnemyPowerReport   # every enemy at every rank
mvn -q compile exec:java -Dexec.mainClass=td.balance.TowerBench -Dexec.args="--towers sniper"   # every build of the towers named; --full: of every tower, the pairs and the teams
mvn -q compile exec:java -Dexec.mainClass=td.balance.TowerReport        # prices and verdicts from the bench's sheets
mvn -q compile exec:java -Dexec.mainClass=td.balance.TowerPriceWriter   # writes the prices the report calls off into the towers' sources
mvn -q compile exec:java -Dexec.mainClass=td.balance.WavePowerReport -Dexec.args="--levels rift"   # every round of the levels named; --full: of every level
mvn -q compile exec:java -Dexec.mainClass=td.balance.PlayCheck -Dexec.args="--level rift --replay"   # a level's stored best play on the game as it is now; --players best: played anew
mvn -q compile exec:java -Dexec.mainClass=td.balance.BossCheck -Dexec.args="--level hive --boss yeti"   # the power a boss may take in one round of a level; needs the level's stored play
mvn -q compile exec:java -Dexec.mainClass=td.balance.BossBench -Dexec.args="--boss yeti"   # a type boss's health at 100 against a general panel
mvn -q compile exec:java -Dexec.mainClass=td.balance.BossMechanicWeigher -Dexec.args="--boss yeti"   # what each part of a type boss's fight is worth
```

The balance book, one page of the stages' sheets and the content with charts and pictures, is written by a script beside
the balance skill (seconds; `target/runtime-classpath.txt` comes from `mvn -q dependency:build-classpath
-Dmdep.outputFile=target/runtime-classpath.txt`):

```bash
javac -cp "target/classes;$(cat target/runtime-classpath.txt)" -d target/balance-book .claude/skills/jtd-balance-tools/td/ui/tower/BalanceBook.java
java -cp "target/classes;target/balance-book;$(cat target/runtime-classpath.txt)" td.ui.tower.BalanceBook
```

`EnemyPowerReport` takes `--kinds golem,yeti`, `--ranks grunt,elite` and `--fit golem=1.7,yeti=1.7`;
`WavePowerReport` takes `--levels rift,hive` or `--full`; `TowerBench` takes `--towers sniper,burst` or `--full`, with the
first `--nodes burst.arc` (only the builds that own one of them) and `--teams` (the pairs and the teams too), and
`--scenarios stream,group`, which prints and stores nothing; `BuildBench` takes `--builds sniper=strategy:crit,beacon=full:4`
(below, "Named builds"), and `RoundBench` in the same words ("Real rounds"); `TowerReport` reads what the bench stored, and with `--tower <it>` prints only that tower's rows
(it still stores and publishes every tower); `PlayCheck` takes `--level rift` and one of `--replay`,
`--players best,mortar` or `--full` (every player), and `--seed 7`, `--ahead 1` and `--verbose`; it and `BossCheck` say on
the error stream, with the time, each round or power they have played, so send that to a file to follow a long run. `BossCheck` takes
`--boss yeti` and `--level rift`, and, each counted from 1, `--round 8` and `--lane 2` (without them the place the level
last writes the boss, else the last round's longest lane); `BossBench` takes `--boss yeti,golem` or `--full`
(every type boss), `--credits 1600`, `--ceiling`, `--trials 800` (how many changes each climb to the ceiling may try),
`--boundary` (the credit boundary too) and
`--judged-from 201` (other seeds, for another sample); `BossMechanicWeigher` takes `--boss knight,yeti` and
`--credits 1600`. All store their rows in
`target/balance/`. `WavePowerReport` reads the bench's sheets, so it runs after `TowerBench`; with `--levels` it
prints and stores nothing. `PlayCheck` with `--players` stores only the level's play script, and that only when the best
effort plays.

## Which run a change needs

Run the narrowest one that can answer the question, and the long ones once, when the numbers are settled.

| Change | While trying values | Once, when the values are settled |
| --- | --- | --- |
| Looks, texts, a refactor that moves no number | nothing | nothing |
| A price only | nothing: a price moves no power, so the stored worth still holds | `TowerBench --towers <it>`, `TowerReport` |
| A tower or a node | `TowerBench --towers <it> --nodes <ids>`, then `TowerReport --tower <it>`: under a minute, stored; without `--nodes` when a base stat changed: a minute | `TowerBench --towers <it> --teams`, `TowerReport`: four minutes |
| Which of two builds, or what a node is worth to a team | `BuildBench --builds <tower>=<build>`, with `--each-node` for every node of it: half a minute a build | nothing more |
| A spell's number (a tower's spell, its cooldown or what shortens it) | `RoundBench --builds <it>=<build> --spells`: a minute or two; a spell for a boss, the same with `--rounds iron/15,ridge/12,coil/16` | `BossCheck` or `PlayCheck`, where the house caster casts it at its own aim |
| A level's own spell (the Rift's Morale and Breach) | `PlayCheck --level <it> --replay`: seconds | `PlayCheck --level <it> --players best` |
| An enemy | `EnemyPowerReport --kinds <it>`: seconds | `EnemyPowerReport`; nothing after it unless the owner asks |
| A wave or a level's pay | `WavePowerReport --levels <it>`: half a minute; then `PlayCheck --level <it> --replay`: seconds | `WavePowerReport --full`: six minutes; then `PlayCheck --level <it> --players best`: twenty minutes, more than an hour where the best player leaks and goes back for another way |
| A base stat, or the node Deep Freeze, of a tower the others are weighed beside (Sniper, Burst, Obelisk, Scorcher, Aerie) | as for a tower, reading only its own rows | `TowerBench --full`, `TowerReport`: eight minutes; both say `OLD ROWS` until then |
| A type's boss | `BossBench --boss <it>`: a minute or two | nothing more |
| A level's own boss | `BossCheck --level <it> --boss <boss>` on the level's stored play: minutes | nothing more |

- `TowerBench`, `RoundBench`, `WavePowerReport`, `PlayCheck` and `BossBench` must be told what they measure; told nothing, they stop and
  print this table. `--full` (`RoundBench` has none) is the whole stage: in the background, once, by whoever leads the work, and the bench's only
  when something every tower shares has changed (eight minutes).
- Reading a figure: against a search with four times the seeds, three figures in four are within 4 %, nine in ten within
  6 %, and a rare one is far off. A single build that
  moves by less than 15 % has not been shown to move: judge a value on several builds or scenarios.
- `PlayCheck --replay` plays the level's stored best play on the changed game. It shows a level that got harder. It
  cannot show one that got easier, and it says so when the game no longer sells what the play bought.
- Only when the owner asks: `PlayCheck` with every player or on several levels or seeds, `BossBench --ceiling` or
  `--boundary`, `BossBench --full`.
- The tools wait for each other, so start one at a time. Each prints how fast the machine reads; a slow reading changes
  the time, never a balance figure.
- Don't repeat a run whose inputs have not changed: read the stored sheet. A tool prints `OLD SHEET` when one it reads
  is older than one it should follow.

## The pipeline

Balance is settled in a fixed order, each stage reading what the one before it stored in `target/balance/`:
enemies, then towers, then waves, then the play check: a level's economy is set against what towers hold. The order
is for a whole rebalance; a single change runs only what the table above names. No player casts in a measured play.
The tower bench casts no player's spell at all, nor do `BuildBench` and `RoundBench` unless asked to: a spell's node is owned
and paid for and does nothing by its spell, so a tower is weighed without it. Every tool that plays a level or a boss
turns on the playtest rule by which each tower casts its player's spell itself, at its own aim, as soon as its cooldown is over
(`GameEngine.housePlayed`). The aim reads the whole board as a player does (the thickest crowd, the line or way that meets the most), but never
waits for a fuller moment nor saves a spell for the boss; the dev panel's "Spells cast themselves" shows it at work. In play the rule is off, and only the player casts.
A stage stores a tab-separated sheet for the next stage and an HTML page for a person (`ReportPage` writes both).

| Stage | Tool | Stores | Page |
| --- | --- | --- | --- |
| 1 Enemies | `EnemyPowerReport` (no `--kinds` or `--ranks`) | `enemy-power.tsv`: one row per enemy and rank, its power on every axis as a multiple of the Walker; `enemy-baseline.tsv`: what the Walker of each rank takes, which turns those multiples into damage a second; `bench-enemies.tsv`: how tough the enemies only the bench fights are | `enemies.html` |
| 2 Towers, measured | `TowerBench` (reads `bench-enemies.tsv`; with `--towers` it replaces only those towers' rows and keeps the stored pairs and teams, unless `--teams`) | `towers.tsv`: one row per build of each tower, what it holds of each scenario in Walkers; `node-fights.tsv`: each node against one enemy of a fixed health, with and without it; `tower-pairs.tsv`: every two towers side by side; `tower-teams.tsv`: one of every tower together, bought whole to each tier, and that team less one tower, with a second one, and with two of each; `tower-scenarios.tsv`: the scenarios and what a point of health is worth in each | `tower-bench.html` |
| 3 Towers, judged | `TowerReport` (reads the bench's sheets; rerun it after every bench run) | `tower-prices.tsv`: one row per tower and node, its price, worth, fair and suggested price and verdict; `tower-stages.tsv`: each tower bought whole to each tier, its cost, power, worth and value; `tower-rounds.tsv`: each tower against the median before each round of Iron Crossing (reads `wave-power.tsv` when it exists) | `towers.html` |
| 4 Waves | `WavePowerReport --full` (reads `tower-teams.tsv`) | `wave-power.tsv`: one row per level and round, its strength, pay, bank, need, room, the experience a tower has by then, what it asks for and its verdict | `waves.html` |
| 5 Play | `PlayCheck --full` (reads `wave-power.tsv` only to show each round's room beside the play) | `play.tsv`: one row per player, its leaks, spending and verdict; `play-rounds.tsv`: every round of every player; `play-script-<level>.tsv`: every purchase, in the words a play script replays, and the play's seed, stored whenever the best effort plays | `play.html` |

The balance book is no stage: it measures and judges nothing. `BookPage` writes `book.html`, one page for a person, from
whatever of the stages' sheets are stored and from the content as defined: the scaling curves, every tower with its tiers, nodes
and prices, the teams and team strategies, every enemy at every rank with its picture, every affix, every level's
rounds and the last play. It embeds its data, so it opens from disk. Rerun it after any stage. The pictures are
drawn with the board's painters, which the balance tools may not know, so a script outside the sources draws them
and hands them to `BookPage`.

## The probe rig

Enemies are measured against a rig, not a tower. The rig lands hits on every enemy of a board through the same calls a
tower's hit makes, so armor, plating, insulation, dodging, hiding, shields, heals, spawns and immunities answer as
they do in play, and how fast an enemy walks is how long the rig has. It has four probes:

| Probe | What it lands | What it stands for |
| --- | --- | --- |
| shot | one heavy physical hit on the enemy furthest along, sometimes a crit | a tower that picks one target |
| bolt | the same hit as magic | single-target magic |
| blast | a small physical hit on everything near the enemy furthest along | area damage |
| burn | a magic burn on everything | damage over time |

It can also chill everything, freeze now and then, and keep every enemy revealed. What enemies do to towers counts:
the rig samples each tower-weakening aura and field on the cells a defence would stand on and lands only the share
towers standing there would still land.

The measure is always a threshold: the weakest rig that lets nothing through, found by bisection over four seeds.

## An enemy's power

Every figure is a multiple of the Walker of the same rank (the Champion Walker for a Boss), which is 1.0 on every axis. Enemies walk in groups (six
at Grunt, Soldier and Veteran, three at Elite, one at Champion and Boss), and the rig's hits grow with rank as an upgraded
defence's do.

- **shot, bolt, blast, burn**: what the enemy takes of each probe alone.
- **seen**: the shot while something keeps the enemy revealed.
- **blind**: what it takes of a balanced mix, a quarter of what the Walker takes of each probe, with a chill. This is
  the enemy's power when the player has not prepared for it. An enemy whose strength is what it does for the enemies
  around it (an aura, a shove) is weighed among Walkers too, as if it alone made the whole difference to them, and the
  larger of the two figures counts.
- **countered**: the least of its axes: what it takes of its best answer.
- **unheld**: how much less a chill and a freeze hold it back.
- **oneType**: for an enemy that adapts to the damage a level deals, how much more a defence of one damage type takes.

Enemy power is not additive: a slow enemy costs little beside fast ones, and a healer is worth what it heals. So a
wave is never the sum of its enemies; waves are measured whole (below).

### The rule

**The Walker is the weakest enemy of every rank.** No other enemy may weigh less than 1.0 blind; the Courier and the
Mite may: the Courier is fragile on purpose and paid as a prize, and the Mite is a swarm member that one probe hit
kills whatever its numbers, so the report cannot see what its rank adds. There is no ceiling: the higher ranks are meant to ask for
upgraded towers, which strip more of their stats, rather than for more of the same tower. The report's verdict column
says `ok`, `ok: under the floor by design` (the Courier, the Mite) or `BREACH: under the Walker`. A Boss and a unique enemy are
marked `estimate`: one enemy alone on a test lane says little about a boss fight, and one that stands at a place of
its level's lanes (the Keeper) walks the test lane without its stand or the horde that comes with it. A Boss's bounty is
set by hand; its kill pays it and the towers' XP like any other, and only its score is its own.

### What each rank is for

| Rank | Intent | Carries |
| --- | --- | --- |
| Grunt, Soldier | the classic enemy | one piece of identity (the Knight's armor, the Golem's shield, the Relay's alarm) |
| Veteran | special, and asking for an upgrade | the second piece (the Mite's brood, the Magma's last stand, the Salamander's hide) |
| Elite | a miniboss | everything, stronger, with stats an un-upgraded tower barely dents |
| Champion | massive | everything at its strongest, and a lore ability of its own |
| Boss | an event, off the ladder | its own rules; only estimated |

Every enemy gains something of its identity from Elite on.

### Health and bounty

The Walker sets the ladder: 75, 138, 458, 1175 and 3600 health, so an Elite is worth more than two Veterans and a
Champion three Elites, and it pays 2, 3, 5, 8 and 14. A ladder tops out at Champion; a Boss is a unique enemy or a type's own boss. Its bounty grows with the square root of its health, so a higher
rank asks for more damage per credit. The Walker Champion also has 40 tenacity, so it outlasts holds and burns more
than its health says, and every Champion's multiple of it reads about a tenth under the same enemy at a rank without
that tenacity. A Champion's health is fitted to its type's old Boss multiple, which leaves it half again as strong as
that Boss.

Every other enemy's health is written rank by rank (`RankGrowth.stepped`); `--fit kind=target` solves the health at
which it weighs a given number of Walkers, when a rank needs one found.

The report's `fair` column is **the Walker's bounty at that rank × blind power − what its spawns pay**: within a rank
it is linear in power; up the ranks it is sublinear because the Walker's is. A bounty is written against it, not to
it: the higher ranks pay less than their power asks, so a late round is harder without paying more. A bounty never
falls as rank rises, so the Relay, whose calls pay more of its share the higher it stands, pays no more as a Veteran than as a Soldier. Reinforcements a
caller sends on a timer pay nothing (`AbilitySpawnShape.unpaid()`), so what a round pays is bounded.

### Where the table stands

Regenerate it with the first command above; these are the lines under the floor.

| Enemy | Blind | Why it stands |
| --- | --- | --- |
| Sandling | 0.0 to 0.67 | it crumbles before a blind rig's lane is over: being held back is its whole answer |
| Raindrop | 0.06 to 0.30 | one drop of a burst cloud, weak alone: it comes in swarms and pays 1 at every rank |

Each damage type has a classic that blunts it and is ordinary to the other: the Juggernaut's plating against
physical, the Relay's insulation and the Templar's magic resist against magic. Plating and insulation take a flat
loss from every hit, so a heavy hit goes through them; magic resist takes a share, so only the other type does.

## A wave's strength and a level's economy

`WavePowerReport` plays each round of each level alone, on the level's own board, lane by lane, with no tower.

- **walkers**: the round's strength: the single-shot damage that holds it, times the seconds it is on the board,
  counted in Walkers of the lowest rank. It is the unit the tower bench counts what a tower holds in.
- **bounty, bonus**: what its kills pay and what clearing it with no leak adds. A round that is set what to pay
  (`RoundDefinition.pays`) pays exactly that, both together; any other also pays for what its fight brings. **pays** is both per Walker of
  strength: the pace of the economy. A defence costs about four credits per Walker it holds and keeps holding, so
  a round that pays two has paid for half of itself; rounds of low ranks pay near three, rounds of Veterans and
  Elites near one.
- **bank**: the starting credits and everything earlier rounds paid.
- **need**: what the cheapest defence that holds the round costs when it is built of the **yardstick tower**: the
  average member of the team of every judged tower as the bench measured it, bare and bought whole to each tier
  (the team's cost and what it holds of a mixed wave, over its members; `TeamSheet`). It is priced on the team
  because towers multiply each other: a tower bought whole holds several times more among the others than its own
  row says. The defence is filled cell by cell, best buy first. A tower holds of a lane what it holds
  on the bench times how much more of the lane it reaches from its cell than from the bench's; it serves one
  lane. Once as many towers stand as the team has, the next is a copy and pays the copy surcharge; a tier is
  bought only once a whole team stands, since it holds what the yardstick says only among one.
- **room**: bank over need. At 1 the level has paid exactly for a defence of team towers that holds the round.
- **even**: room over the line the level's own rooms follow from round to round. 1 is a round exactly as tight as
  its place in the level asks; under 0.92 the report calls it a gate; beyond 0.7 or 1.3 it warns.
- **xp**: what a tower that has stood on each lane since the first round has earned before this one: a tower earns
  the bounty of every enemy it reached that died, whatever the round is set to pay. **opens** is the tier the richest
  lane's tower has opened at the standard gates. It is the most a tower can have; it says by which round a gate can be passed at all.
- **asks for**: the part of a defence the round leans on more than Walkers do: how much more of the mix it takes
  once one kind of damage is removed, or how much less once enemies are revealed or held.

Need is a yardstick, not a forecast. It buys for one round with full hindsight and at the average tower's rate;
a player buys ahead of what comes, but picks the tower that counters it and lets one tower guard two lanes
where they cross. On The Amber Hive, whose roads share most of their ground, need therefore reads too high. Whether a level at these rooms is won and by whom is the play check's to show.

### The targets

- Room follows one line through a level: about **1.4 in the first round down to 1.0 in the last**.
- A **gate** sits about a tenth under the line; a level has three or four, one of them its last round.
- No other round is more than about 30% off the line.
- The **starting credits** buy two to four towers and are tied to the first round: about 1.4 times its need.
  A first round too strong for that is weakened; the credits are not raised.
- The economy is paced by **rank**, not by count: a round of many low-rank enemies pays for most of its own
  defence and the bank runs away from the waves. Low ranks open a level; by its middle a round is Veterans, and
  its strength grows by Elites.
- A round is **set what to pay** above its enemies' worth only where kills alone leave the next round short, and the
  bonus that makes is never more than 0.6 of that round's bounty. A level whose rooms hold the line on bounties has none.
  Some rounds of The Last Hour and The Rift give more, since they were set to what they already paid ([`TUNING.md`](TUNING.md), "What a round is set to pay").
- A level's **last round pays nothing** (the level build's rule): no round is left to spend it on.

No level meets these to its end yet: most open near the line and climb to two to seven times it (`TODO.md`, "No level follows
the room line to its end"). Iron Crossing was tuned to the play check instead: rooms of 1.1 to 1.6 in its late rounds, the Caldera's far under the line, leave the best play little.

### The gates

Each level's wave file notes its gates and boss rounds above them; a change to this table changes those notes.

| Level | Gates (round: what it checks) |
| --- | --- |
| Iron Crossing | 5: the first Veteran on the long lane · 10: armor and plating · 12: the Caldera: cold · 13: Champion Templars under a commander: magic resist · 15: the Colossus |
| The Storm Ridge | 6: the first jamming Raincloud · 8: a healing cloud over a column · 10: an Elite cloud and Gale-pushed Knights · 12: the twins |
| The Amber Hive | 8: a Tough Elite Golem, last and alone: lasting damage through armor and shields · 10: the Grandmaster, a shield-giver and two Menders at his heels · 13: Larvae and Mites under lines of Hornets: damage that needs no aim · 15: a commanding Champion Hive Guard that every bee on the board hardens · 16: the Warden |
| The Rift | 5: the third lane opens · 6: an Elite Ghost behind an Eclipse, so something must see the hidden · 7: a dark, shielded Elite Juggernaut: damage that outpaces its sustain · 8: the Monolith · 9: jamming Ghosts behind a Juggernaut · 12: a Boss Ghost behind two Elite lanes |
| The Last Hour | 4: Soldiers on three lanes · 8: Timekeepers on every lane · 11: an Elite on every lane · 12: the Keeper |

The Labyrinth is three long rounds that pay while they run; the report counts a round's pay only once it is over, so
its rooms there mean little and its waves are proved in play, not by the report. Its middle round is Elite: that is what
Boss weighed before the rank ladder was steepened. For the same reason what the Warden calls is
Elite, and so is its round's escort.

The Warden's round stands far under its level's line (the report counts no player's spell), and the players in
code clear it only with their spells cast. It is the one round the method flags and does not fix: the Warden stays as authored. Its script
sends no Brood Nurse: the Warden calls her own, four alive at most, which the report does not weigh.

### Tuning a wave

Room moves little with how many enemies a wave has, since more enemies pay more. It moves with:

- **rank**: a higher rank has more health per credit;
- **how much arrives at once**: a group needs more than a stream of the same enemies;
- **the lane**: a short lane is expensive to hold;
- **what a round is set to pay and the starting credits**, which move credits and no strength.

Change a wave, run the report for that level (`--levels iron`, seconds), read `room` and `even`; a full run
stores the sheet and the page.

## What a tower holds

`TowerBench` measures towers the way the rig measures enemies, turned round: the defence is fixed and the wave is
searched. One build of one tower stands on one cell of the bench's lane, in the real engine, with its upgrade gates
waived. A scenario's wave has a fixed shape, and the health of its enemies is searched for the most the
build lets nothing through of, over five seeds. So everything a tower does counts for what it does: a slow for the
time it buys, a kill for what it triggers, a miss for the leak it causes.

- **The lane** (`BenchLane`) winds: three passes, three and four cells apart, the tower between the first two. From its
  cell a tower whose range is 2.2 to 6.1 cells sees nine tenths to all of the path it sees from a good cell of a level's
  board (the mean of the twelve best cells of each level but the Labyrinth). One with a range of 1.5 sees under two
  thirds, for on a board it stands in a bend: the Obelisk before its range grows holds more in play than the bench says.
  Enemies are still weighed on a straight lane, since the rig has no range.
- **Against real enemies**: the bench's last table says how many times a real enemy's health each figure ends at. Far
  above 1, the figure is of enemies no level sends.
- **Capacity** is that health in **Walkers**: the health of a Grunt Walker, times how many enemies the wave has,
  times how much tougher than a Walker of its rank the enemy stage found the enemy per point of health
  (`bench-enemies.tsv`). A defence of plain mixed damage therefore holds about as many Walkers
  in every scenario, and a tower's row shows what it is an answer to and what it is not.
- A wave's enemies have from half the health searched to half as much again, so they do not all take the same
  number of hits and a small gain in a tower shows as a small gain in capacity.
- **0** means the build alone lets something through whatever its health: too few shots for a column, hits that
  bounce off plating, shells that miss.

| Scenario | Wave | Shows |
| --- | --- | --- |
| single | one Veteran Walker | damage on one target over one pass |
| stream | eight Veteran Walkers, five seconds apart | sustained single-target damage |
| group | twelve Soldier Walkers in a tight column | area damage |
| boss | one Champion Walker | one target at the top of the ladder |
| armored, plated, resist | a stream of Walkers with armor, with plating, with magic resist | each defence; resist is fought beside a bare Obelisk and a bare Scorcher, since the usual two partners deal no magic; of these two only the Scorcher does |
| hidden, fast, elusive | a stream of Walkers that fade out of sight once hit, that run faster the more they are hurt, that dodge | each trick |
| regen | a stream of Walkers whose health comes back all the time | what turns a heal into damage |
| tank | a stream of Veteran Walkers at a little over half their speed, fought beside five bare Snipers | what a hex or a mark adds to focused fire; the stream's kills feed what a tower earns by killing |
| controlled | a stream of Veteran Walkers, fought beside a bare Obelisk, Sniper and Aerie | enemies slowed and frozen by other towers, as on most boards: a bleed that runs on cells walked falls to its least pace, a stop that lengthens another is worth more |
| mending | a stream of Walkers that heal themselves by a short cast | what turns the heal, or breaks or silences the cast |
| shielding | a stream of Walkers that shield themselves again and again | what breaks or ignores a shield |
| jamming | a stream of Walkers that weaken the towers near them | reach, and what protects a tower |
| tenacious | a stream of Walkers with tenacity, fought beside a bare Scorcher and an Aerie with a longer freeze | what a tower is worth when its effects are cut short |

**The enemies are the bench's own** (`BenchEnemy`): Walkers of the game, each with one property, so a scenario shows
what a tower does about that property and nothing else, and tuning a Knight moves no tower's price. Their strengths
are written by hand, near those of the game's enemies that carry the property, and a heal or a shield is a share of
health, since health is what the bench searches. The `costs` column of the bench's scenarios says how much less of
them the partners hold than of plain Walkers; a property that costs the partners next to nothing would show no tower's
answer to it, so give such an enemy other partners or more of the property.

**regen, mending, shielding, jamming and tenacious set no price** (a weight of nothing in `TowerSheet`'s mix): how often
such enemies come is each level's affair. Builds don't fight them in a stored run; nodes do, in the counter fights below,
and any build does when `--scenarios` names them.

**Counter fights.** The bench fights one enemy of each of those kinds, and a plain one, with the first whole build of the
Sniper, the Burst, the Mortar and the Scorcher round the tower measured, once with the node and once without (beside an
Aerie and an Obelisk an enemy is stopped nearly all its way and never casts, so nothing would show): at a Champion's
health and at a boss's, not searched, because what a counter does can grow with the enemy's health without bound. Every
run that stores fights them all again, since a change to one tower moves the fights of the others. `node-fights.tsv` has the whole build, the seconds
from the first hit to the kill, or the share of health it got through with, and how many times as fast it lost health with
the node. An enemy that gets through is judged by the health it lost, not by how long that took, and a loss below a tenth
counts as a tenth: near a standstill with its healing any damage would read as a many times faster kill. `TowerReport`
reads from that, in each whole build apart:

- `COUNTER`: the node speeds that kill by a fifth or more and a plain one by less than a tenth, and the mix would lower its price or
  shows nothing of it. It keeps its price unless its cluster gives it one: the owner sets it. The mix may raise a
  counter's price; many a plain damage node is one, since any damage counts for more against an enemy that heals.
- `RUNAWAY counter`: it more than halves that kill, beyond what it does to a plain enemy, or turns a boss that got
  through into one that dies.

Every scenario is fought twice: alone, and beside two fixed partners, a bare Sniper and a bare Burst, or five bare
Snipers for tank, or those the table names (the column ending in `+`, counting what all of them hold; `tower-scenarios.tsv` has what the partners hold by themselves). The
second is where a tower that only helps others shows, and where a tower that holds nothing alone shows what it adds. A Mortar starts each fight with its magazine drawn from its build, as a wave long after the purchase finds it, not with the shells it held before its nodes.

The builds are read off each tower's tree, so a new tier, node, cluster or tower needs no change to the tool. A node only a strategy buys (`BenchBuilds.STRATEGY_ONLY`, the Mortar's Flare and Fire for Effect) is in no tier, cluster or whole-tree build, only its own line and a strategy that names it. The one exception is a `strategy`: a build a tower's retune names, listed by its nodes in `StrategyBuilds`:

| Role | Build | Set against (`versus`) |
| --- | --- | --- |
| `bare` | the tower as bought | |
| `line` | one node on the nodes it needs | the same without it (`before`, or `bare`) |
| `full` | every node up to a tier; each cluster gives its first member, a fork one family per side, and each other cluster member a family of its own | |
| `raised` | the bare tower or a `full` build again at the XP of a higher tier, with that tier's free bonus; its label is the build's, `@` and the tier | |
| `without` | a whole tier less one node, in the tier the node sits in | that tier whole |
| `without-top` | the whole tree less one node | the whole tree |
| `strategy` | the nodes a named strategy buys, whatever their tier | |

A node's worth alone is its `line` over what that is set against; its worth in a build is the `full` build over the
`without` one. `tower-pairs.tsv` sets every two towers side by side, bare and bought whole, against what each holds
alone on the same cells: a synergy above 1 is help, below 1 is two towers in each other's way.

`tower-teams.tsv` is the same for a whole defence (`TeamMeter`): one of every judged tower round one stretch of lane,
both sides of it, each bought whole to one tier (bare, then tier 0 to the top), the same team with every support
tower in its middle, and each team `StrategyTeams` names. It is fought on plain enemies and on each defence a
tower's marks take away (stream, group, boss, armored, plated, resist, hidden, fast). Marks, stops and damage from
different towers multiply, so a team's synergy grows with its tier where a pair's hardly does: the team, not a
tower bought whole, is what a late round meets. Its search takes most of a bench run, so a run that names `--towers` keeps
the stored pairs and teams; `--teams` measures them too.

A tower can be bought whole in several ways (each side of a fork, each cluster's first member or one other), and
the way that holds most alone is seldom the one that helps a team most. So a team's builds are searched in the
team: from each tower's first way, one tower at a time takes the way the team holds most of a mixed wave with, the
others kept, and the towers are gone round twice so an early choice can answer a later one. The search is coarse
(two seeds); the team it settles on is measured in full, and at each lower tier on the same side and members. It can
miss two picks that only pay together, and it never tries a tower with two members that are not its clusters'
first. The judged team is also measured bought whole less each of its towers in turn, which says how much of
the stack stands on one tower. A strategy team is a few towers and the nodes that make them that team: each member is bought in a way that
owns those of its own tree, and its other choices are searched the same way.

**Named builds.** `BuildBench` measures what the bench does not read off the trees: any build, alone and in a team, against
the scenarios teams fight and against a real boss at its own health.

- `--builds` names them, comma between: `sniper=full:4` by a label of `towers.tsv`, or `sniper=sniper.rifling+sniper.deadeye`
  by nodes, with the nodes those need.
- `--team` names the towers round it in the same words, two of a kind at most; without it they are the judged team the bench
  stored at the build's own tier.
- `--each-node` measures the build again less each of its nodes, alone and in the team: what a node is worth to a team.
- `--scenarios hidden,mending` and `--bosses ghost,yeti` choose other fights (a Knight without it).
- `--spells` has the house caster cast each tower's player's spell, at its own aim, as soon as its cooldown is over; without it nobody
  casts. Every fight starts half way through the cooldown, as a round does, so a fight shorter than that shows no cast.
- `--first-seed 6` fights the scenarios on seeds 6 to 10 in place of 1 to 5: a second reading of a build picked as the best of many.

**Real rounds.** `RoundBench` measures a build where crowds are: a whole Tier IV team stands on a level's own board, each
tower on the free cell that sees most path, and holds one late round of it. It tries every enemy's health on a ladder of rungs a fifth apart (`HealthLadder`), counts the rungs at which
no more than a few leak, and compares. The bench above sends a dozen enemies at most down a short lane, so what works on a crowd looks weak there.

- `--builds` names builds as `BuildBench` takes them; each stands in the team in place of the tower of its kind. The gain is over
  the team as it is, averaged over the rounds so that each counts alike. The error beside it is the dice's; the choice of rounds is not in it.
- `--spells` also casts each named build's own spell: that gain is over the same team without the cast. `--everyone` casts every
  tower's. A cast comes up to a second after the spell is ready, by the seed, since a caster on the tick meets a round's
  crowds, or misses them, every time alike.
- `--tier 2` or `3` asks the same of a team bought to that tier, on the rounds at which a level's XP has just opened it.
- `--rounds coil/14,ridge/11` fights others; `--seeds` takes more dice, `--first-seed` others. A round with a level's own boss
  (`iron/15,ridge/12,coil/16`) is lost as soon as the boss gets out: run those by themselves, for a spell meant for a boss. A round whose
  paths a single team can't all see (the Rift's) tells nothing.
- Tougher enemies do not always leak more: Elite Golems that die at the exit leave Golemites that get out, and at more health they die elsewhere. A search for
  one edge lands in either gap by luck (it read Cryo at -70% on `iron/14`), so figures measured before the ladder (2026-12-25) are not set beside newer ones.
- It costs no credits and builds nothing up: a team is judged as it stands. What a level's money buys is `PlayCheck`'s to say.

It stores `round-builds.tsv`, as `BuildBench` stores `named-builds.tsv`: each run anew, and the report reads neither.

## What a tower is worth

`TowerReport` turns the bench's sheets into prices and verdicts. It measures nothing itself, so it runs in seconds
and is rerun after every bench run. `towers.html` opens with every verdict that breaks a rule; the console prints
the same list.

**Power and worth.** A build's **power** is the Walkers of a mixed wave it adds to the bench's two partners: for
each scenario, what the team holds less what the partners hold without it, weighted by the mix in `TowerSheet`
(plain enemies one half, the defences the other). It is read beside the partners because a tower alone holds
nothing of a wave it lets one enemy through. The **going rate** is the power a credit buys of a bare tower, the
mean over the judged towers. A build's **worth** is its power at that rate, in credits, and its **value** is worth
over cost: 1 is as good a buy as the average bare tower.

**Tower prices.** A tower's fair price is its bare worth. A price within a fifth of that is right. A tower never
upgraded still gains each tier's free node as its XP climbs: the Bare growth table gives what the bare tower is worth at
each tier's XP and no verdict, for whoever sets the price to weigh.

**Node prices.** What a node does is the given; its price follows. Nodes multiply each other, so what a build
loses without a node grows with the build, and those losses add up to more than the tree. A node's **worth** is
therefore a share, the mean of two:

- its share of what its tier adds to the tiers below it, split among the tier's nodes by what the whole tier loses
  without each: what the node gives when it is bought;
- its share of what the whole tree adds to the bare tower, split the same way among all its nodes: what it gives in
  the end, which is where a node bought early that multiplies everything after it gets its due.

A tower's node worths add up to its tree, and a node others need is not credited with them. Then:

- **fair price** = worth as a multiple of five, and five at the least: one rate in every tier, so a later node
  costs more only by doing more. No tier sets a price and none has a premium or a cap.
- The members of a cluster and the sides of a fork share the dearest measured member's price: a tower that owns
  one switches to another for nothing, so a cheaper member would be a way round the dearer one's price.
- A price within a quarter of the suggestion, or two credits of it, is right.
- A node that moves no build's power by a fortieth is **unmeasured**: a utility the bench's scenarios do not show
  (a reveal with nothing hidden left to find, a counter to an ability no scenario enemy has). It is listed and
  keeps the price it has, unless its cluster gives it one; so does a `COUNTER` (above). A node that adds to one build and takes from another is
  unmeasured too, says so, and is priced at five.
- A node every build holds less with is a **breach**, as is one the whole tree holds a tenth more without.

`TowerPriceWriter` writes every tower and node price the report calls off into the tower's source, by the node's
name, and leaves the ones it calls right, so writing, measuring and judging again settles in two rounds instead of
chasing the bench's noise.

**Tiers against rivals.** The Tiers table adds up each tier of a tower's best whole tree at the suggested prices,
in tower prices, and sets it against the same tier of the other towers. A tier more than twice or under half its
rivals' is one whose nodes do too little or too much for where they sit: that is what to change a node's numbers
for.

**Verdicts.**

| Table | Asks | Breaks when |
| --- | --- | --- |
| Stages | what a credit buys of each tower bought whole to each tier, by its best build, against the median of the judged towers at that tier | `DOMINANT`: it pays 1.25 times its rivals, or no rival holds more for a credit against 60% of a mixed wave. `WARN weak`: it pays under 0.8 |
| Roles | the rules in `TowerJudge.RULES`, at every tier, by what a credit holds alone | `BREACH`, naming each rival on the wrong side and by how much |
| Profiles | what a credit holds alone in each scenario over the median tower | no verdict: a row warm everywhere is a tower with no weakness |
| Tiers | each tier's cost at the suggested prices against the same tier of the other towers | `WARN`, saying which |
| Nodes | the prices above | `WARN price`: off its suggestion. `DOMINANT node`: the whole tree loses over a third of its power without it |
| Clusters and forks | each member in the whole tree bought with it | `DOMINANT pick`: a member a credit of which buys 15% more than any other, and that is behind in no scenario. `WARN weaker pick`: under 0.85 of the best |
| Strategies | each build a tower's retune named (`StrategyBuilds`), against the tower's other strategies | `DOMINANT go-to`: it holds the most for a credit against 60% of a mixed wave. `WARN weak`: it pays under 0.8 of its best sibling |
| Synergies | the bench's pairs, by the geometric mean over the paired scenarios | `WARN strong pair` from 2, `WARN clash` to 0.7 |
| Climbs | each tier of a tower by its best build: what a credit buys there over what it buys bought whole to the tier below | `WARN cheap tier`: over 1.25 |
| Teams | the bench's teams at each tier: what the team holds over its towers apart, and what a credit holds in it (the Walkers of a mixed wave the team holds over its cost) against the bare team and the tier below | `WARN runaway`: a credit holds over twice what it holds a tier below. The team with support towers is not judged |
| Team shares | the team of every judged tower, bought whole, less each tower in turn: what it still holds, and what it holds with a second one of that tower | `WARN keystone`: the team holds under half without the tower |
| Team strategies | the team of every judged tower and each named team, bought whole, by what a credit holds, against each other | `DOMINANT go-to`: a credit holds the most in it against 60% of a mixed wave. `WARN weak`: under 0.8 of the best other team |
| Rounds | each tower's best defence before each round of the reference level against the median of the round (below) | `DOMINANT` over 1.25, `WARN weak` under 0.8, naming the rounds |

Roles compare what a **credit** holds, not what a tower holds: towers bought to the same tier cost up to three times
each other, so the top tower of a role is the one a credit spent on holds the most there. The rules now:

- the Sniper is the top single-target tower (single, stream, boss);
- against armor and plating the Aerie is the top single-target tower (armored, plated);
- the Burst before its fork is the weakest area tower, below the Mortar and the Scorcher on a group, and about
  equal to the Obelisk there;
- no tower is weaker on one target than the Burst before its fork.

A tower whose tree is not final is measured and listed but **not judged** (`TowerSheet.SUPPORT`): no rate,
median or rule counts it. Taking it off that list is all it needs to be judged.

**Changing a number.** Change what a tower or a node does, run `TowerBench --towers <it>`, `TowerReport`, then
`TowerPriceWriter`, and the bench and the report once more: the bench stores each build's cost, so the report
judges the new prices only after it. A price change moves no power, only cost, and with it value, the roles and the
price verdicts; a change to what a node does moves its worth, and its neighbours' shares with it. A new tier or
tower is priced the same way, with no change to the tools. The gates are the same on every tower and level: Tiers I
to III open at 60, 120 and 200 XP (each tower's `*Upgrades`), Tier IV at 350 (`UpgradeTier.TIER_FOUR_XP`). The values
Tier IV started from (its gate, the spells' numbers, the reworked nodes) are in
[`plans/shipped/tier-four/values.md`](plans/shipped/tier-four/values.md); those chosen since, and the player's spells'
cooldowns in place of their costs there, in [`TUNING.md`](TUNING.md).

**Rounds and gates.** The Stages table compares towers bought whole to a tier, which no player does by a given
round. `TowerRounds` asks what the bank before each round of Iron Crossing buys in copies of one tower, each copy
dearer by the copy surcharge, upgraded only as far as that tower's XP gates have opened, and each build as the bench
measured it at the highest tier open (`raised`), so a cheap build holds the free bonus of every opened tier. XP is a lane's bounty since
the tower was built, kill or leak (`ExperienceAwarder`), so a gate is a round; both come from `wave-power.tsv`, which
no tower changes, so the tables appear once `WavePowerReport` has run. Copies add their power, which ignores overlap:
the table ranks towers and does not size a defence. "Proposed gates" searches the opening rounds of each tower's
tiers that give or hold a node (`UpgradeTree.lastGivingTier`, tiers I to IV today) for the defence closest to the
median of each round under today's gates; within the bench's noise of the best it keeps the rounds nearest today's,
and no top gate may keep a tower built before round 10 on the poorer lane waiting longer than today's. A gate above
them, of a tier that gives and holds nothing, is never proposed and is carried through unchanged. "Rounds with the proposed
gates" is the Rounds table again on them. The bench raises builds only to that same last tier: a build raised to an
empty tier would measure the same as one tier below.

## Whether the level is won

`PlayCheck` plays one level in the real engine with players that know nothing of prices or roles: a player
(`SearchingPlayer`) only tries. Before each round it plays that round with what it has; while that leaks it tries
every purchase it can afford, each in a replay of the round, and makes the cheapest that holds the round, or with
none the one that gains the most: fewer lives lost, then less health on the enemies that got away. What a round
does not need stays in the bank. Three things keep it from stopping short:

- a purchase is tried on a tower's best cells: the one that reaches the most path, and the most of each lane;
- when no single purchase helps, it tries a node together with the nodes before it, and a new tower with a node;
- when that does not help either, it tries sixty spending sprees drawn by lot and takes the best: a boss that only
  breaks under a whole defence shows no single step to take.

A play is taken round by round, each from the game the round before left, as a person who saves between rounds
plays. Each round is played under two policies (the most gain for a credit; the most gain) and the play goes on
from the better. The player that must clear also goes back: when no way of playing a round holds it, the round
before is taken the other way. Lives never run out, so a lost level still shows by how much.

The players differ only in what they may buy:

| Player | May buy | Must |
| --- | --- | --- |
| best effort | every judged tower and every node | clear with **no leak** |
| bare towers only | every judged tower, no node | lose: leak the level's lives away |
| one per judged tower | that tower and its nodes | lose |

`ok`, `FAIL` (the best effort leaks), `BREACH` (a player that must lose clears with no leak) and `WARN` (it leaks
but keeps a life).

**Boss placements.** `BossCheck` measures a boss, a type's or a level's own, in one round of one level, as a narrator
tunes its power. It replays the level's stored best effort up to that round, on the seed it was played on, and spends
every credit left there: the play's own purchases or one of forty spending sprees, whichever loses the fewest lives
there, then stops the boss soonest. It plays the round as written, the boss where its lane's script writes it or added
at the end of the longest lane's. It reports the lives the round costs at the power written and the most power at which
it costs none on any of four seeds: the power the narrator reads. A round still running when the play's time ends is
lost. `boss-placement.tsv` and `boss-placement.html` hold a row per place.

**The boss benchmark.** `BossBench` guesses each type boss's health at 100, a starting point the owner rounds and
sets by hand; a boss changed later keeps it, and a narrator moves the power written in a script instead. The board is
The Coil's lane (below), empty, a purse to spend (`--credits`, 1,600 unless asked), every tower with the XP that opens its
last tier, so any node may be bought, and one round with the boss alone. A boss is measured against the general panel
(`GeneralPanel`): five teams of a few kinds, each placed where its kinds cover most lane with the purse split evenly,
none searched for the boss, so a boss with one hard counter is not levelled against that counter. A defence is judged
on twelve seeds and wins where it loses no life on at least 85% of them; the boss's power is doubled or halved, and
halved apart to within a twentieth, to the most at which the panel's best team still wins (its limit; `none` when it
loses even at the least power a script may write). The health at
100 is found as a fixed point: the boss's health is scaled by its limit and measured again until the limit is 100
within a twentieth, the rest of its fight as written; `limit there` holds the panel's limit at that health, and where it
is further off than that the search did not settle and the health is not to be used. Beside it: how much more power that team still wins half its
seeds at (near 1, a cliff), and the boss's limit at that health against the panel with half and with twice the
purse. `--ceiling` also searches a defence for the boss (one change at a time, tried on four seeds, judged on the
twelve) and reports its limit, the most a player who knows the boss may reach. `--boundary` also searches the boss's
credit boundary: the least purse, doubled or halved from the run's and halved apart to within a twentieth, with which a
team of the panel still beats the boss at its own health and the standard power (`none` within four times the purse).
A level's author reads from it what the level must pay out before the boss; a level's bank also pays for what it
fights before the boss, so it is a floor, not a target. `boss-bench.tsv` holds a row per boss
(a run of some bosses replaces only theirs), `boss-bench-defences.tsv` each boss's best panel team and its searched
defence, and `boss-bench.html` the page. No tool writes a health into the sources: the owner rounds the figure, types it
into the boss step of a new boss and plays it. The healths at 100 in the game were set once this way (three runs at
1,600 credits, rounded); how, and each run's numbers, are in the champion-rank feature request, so the bench need not be
run again to know where they came from.

**The bench level.** The Coil (`CoilLevel`, `coil.waves`) is a level no player sees: the board and the rounds The Amber Hive had
before it was played in two acts. The boss benchmark takes its lane, `RoundBench` fights its rounds (`coil/14`) and
`td.PerformanceHarness` its last ones, on 186 free cells. It is never tuned, so what was measured there stays comparable; its brood
has the health it was measured with, half of The Amber Hive's (`HiveBrood`). `--levels coil` weighs it; a `--full` run and the lists of levels leave it out. A figure of The Amber Hive's
rounds dated before 2026-12-28 is one of The Coil's.

**What a boss's parts are worth.** `BossMechanicWeigher` (`--boss knight`) measures a boss's limit on the same arena
whole and with one part of its fight taken away: a trait, an ability term or a mechanic. It measures against the defence
`BossBench` stored for it and against the best of a panel of general teams placed where their kinds cover most lane,
with no search for the boss. A part whose loss lifts neither limit asks nothing of a defence; one that lifts only the
panel's is a check the boss's own counter sidesteps. A part others lean on cannot be taken away alone: its row gives the
load's own message for it. The searched defence is there only after a `BossBench --ceiling` run for that boss (`-`
without one), and reads `not built` where this run's `--credits` do not cover it. A stored tower whose nodes no loadout
has any more stops the run: search the defence again. It stores `boss-mechanics.tsv` and `boss-mechanics.html`.

**Slack.** A level is meant to be barely won by spending all it pays. What the last round pays buys nothing, so
the measure is what the best effort has unspent as the last round starts, as a share of everything paid before it:
over a twentieth and its verdict adds `WARN`, with the credits never needed. The Rounds table has the same share
for every round (`idle`): a round near 0 took all the level had paid, and a run of rounds well above it is where
the level pays more than it asks.

The page also lists every node the best effort bought, what share of its spending went to
upgrades in each third of the level (`WARN` under 15%), each round's purchases and what leaked, and the towers
left standing. A purchase is judged by what it does on this board against this round, so a new tower, tier or
level needs no change to the tool, and a tower taken off `TowerSheet.SUPPORT` gets its own player.

Where the levels stand is in [`TUNING.md`](TUNING.md), "The levels played on these numbers": on Iron Crossing the best effort
clears with no leak and needs all but 10 to 21% of what the level paid before its last round, by the seed; on the other levels
it clears, the late rounds wait to be made stronger for the same pay (`TODO.md`).

The best effort is a floor on what the level allows, not a person: it rehearses every round before it buys. A
level it clears with nothing to spare is one a person loses.

## The final pass

How the seven towers are balanced last, and what counts as proof. `PROGRESS.md` of the `jtd-tower-retune` skill records what is done,
[`TUNING.md`](TUNING.md) why each number is what it is and which values were refused.

**Two figures, two uses.** *Report power* is `TowerReport`'s `power`, a build beside a bare Sniper and Burst over twelve scenarios: every
target and every 15 % rule for a tower reads it. *Team power* is what the anchor team holds with the build (`BuildBench --team`). `BuildBench`'s
`nothing` rows only rank the builds of one run. A pick's rank alone is not its rank in the team: the best Scorcher alone made the weakest team.

**Targets**, no player spell cast, the first wins:
1. The anchor team at Tier IV (one of each tower but the Beacon, written out in `PROGRESS.md` with its cost, about 1,300 credits) holds 3,000
   Walkers within 15 %.
2. Each tower's best whole Tier IV build holds 80 within 15 %. No build, lean ones included, holds over 92 on a second reading.
3. Every strategy leads its siblings by 15 % in a weighted scenario or a counter fight, or by 5 % in the team. None leads both the whole mix by
   15 % and the team. The members of a cluster cost the same, so each is about as strong as the others, each in the build it serves best.
   With everything else the same, the weakest holds 85 % of the best at the tier the pick opens and at Tier IV, alone and in the team; an
   exception the owner agreed to stands in `TUNING.md`.
4. Power per credit at Tier IV within 15 % between towers: report power plus the stated guesses, over the whole cost less the spell's node.
5. Tiers 0 to III stay within 15 % of the baseline unless the owner agrees to a change.
The report flags a tower without which the team holds under half. The Beacon is judged by what the anchor team holds with it, and priced by hand.

**Proof.** Whole builds are listed and measured, not guessed: changing one pick at a time predicted 61 for a build that measured 176. The best of
many noisy figures reads high, so finalists are read again on seeds 6 to 10 (`--first-seed 6`) and judged by the mean: a build that freezes can read
half as much again on other seeds, while most others and the team stay within a tenth. A node whose removal raises a whole build by 15 % is a fault of the
node. A strategy is proven in its own tower's stop, in the team as it then stands.

**Nodes the bench cannot show** are never worth nothing. In this order: the stored counter fights; `BuildBench --scenarios` or `--bosses` with
`--each-node`; the node's number swept over two or three values; a guess in Walkers the owner approves (3, 6 or 10), printed as a guess. A guess
counts toward prices and power per credit, not toward 80.

**Order.** 1 every tower's whole builds listed, the anchor team settled; 2 the clusters, pick against pick, at the tier each opens and at Tier IV;
3 the whole builds once more, all of them, so that no combination stands out; 4 prices, once: a finished tower about 225 credits, shared among its
nodes by worth, with a node the team leans on checked there too; 5 each tower walked purchase by purchase, for a node that is always or never the one to
buy; 6 numbers and prices into the game together, then pairs and teams, `WavePowerReport --full` and `PlayCheck --replay` on every level; 7 player
spells; 8 the level plays and bosses, which cast spells.

## What this does not settle

- **How hard the game is for a person.** The play check shows that a level can be held and what cannot hold it;
  how much of the best effort's play a person finds is not measured.
- **Bosses.** Their rows are estimates. A type boss's health at 100 comes from `BossBench`, and each placement's power
  from the owner's play, with `BossCheck` reporting where a placed boss only just costs no life. A boss's power is a
  percent of its own health and is not on the Walker scale, so it compares with no enemy's or tower's number here.
- **Lives.** A leak is a loss to the rig; how many leaks a level forgives is not measured.
- **One seed.** A play is one roll of the game's dice; `--seed` plays another.
