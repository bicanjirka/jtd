# Wave scripts

What a wave script can write: the order of its words, counts, ranks, spawn shapes, brackets, spacing, affixes, enemy
ids, and what a load refuses; and the files the levels' scripts stand in. What a rank means is in [`GAMEPLAY.md`](GAMEPLAY.md#rank), the enemies themselves in
[`CONTENT.md`](CONTENT.md#enemies).

## Wave files

Each level's starting credits and rounds are a text file, `src/main/resources/td/level/<id>.waves`, with the id
`amber-hive`, `labyrinth`, `last-hour`, `storm-ridge`, `rift` or `iron-crossing`, or `coil`, the level only the tools play
([`BALANCE.md`](BALANCE.md), "The bench level"). The rest of a level is in its class
(`td.level`).

```
# The Rift: its starting credits and its rounds.
credits 150

# 7 - gate: anti sustain check - first path elite juggernaut
round pays 198
soldier (2 mirage 2 e huge magma 2 e eclipse elite dark shielded juggernaut)
soldier (2 drip 2 herald 2 (2 runner e) veteran tough rotting blinding mirage)
soldier huge (2 yeti e golem)
```

- **Comments** are lines that begin with `#`. They and blank lines may stand anywhere and mean nothing to the game; a `#`
  later in a line begins none.
- **`credits <n>`** is the first line that is no comment, and stands once: a whole number from 0 to 1,000,000.
- **A round** is a head line, `round` or `round pays <n>`, then one line for each lane open in that round, in the lanes'
  order, each a whole wave script. A lane that sends nothing is `e`, never an empty line; a lane that is closed in the
  round, in a level played in acts, has no line. A line that opens with the word `round` is always a head.
- **`pays <n>`** is what the round pays in all if nothing leaks, from 0 to 1,000,000; without it every kill pays its price
  ([`GAMEPLAY.md`](GAMEPLAY.md)). The last round pays nothing and takes no number.
- **Rounds** count from 1 in the order they are written; the number in a comment is only a note.
- The file is UTF-8. A byte order mark and either kind of line break are kept.

A game, test or tool that runs from a checkout's `target/classes` reads that checkout's source files, whatever folder it
is started in, and reads them anew each time it asks for the levels: a change needs no build. A packaged game reads its own
copy and can't edit it. A file that breaks a rule above stops the start, naming the file, the round and the reason; a
script's own fault shows when its level is loaded (below). A round added or taken out in an editor is taken up when the
level is started anew, not in the game that is running.

## How a script reads

A script is words separated by spaces, blank ones skipped: a spacing may stand first, then slots and brackets follow
in the order they spawn. A slot is, in this order, a count, a rank, a spawn shape with its member count, affixes, and
the enemy id or the spacer `e`; only the last is required (`3 elite swarm 4 armored25 mite`). A bracket takes the same
words before it, but no shape:

```
script := w<n>? item*
item   := count? rank? (shape count?)? affix* (enemy | e)  |  count? rank? affix* ( item+ )
rank   := grunt | soldier | veteran | elite | champion | boss<power>?
```

## Counts

A slot takes at most two counts: one first, which repeats the whole slot (`3 knight e 4 walker`,
`3 elite swarm 4 walker`), and one right after a spawn shape, its member count, which `swarm`, `line`, `column` and
`drip` need, from 1 to 12, and `flank` refuses. A bracket takes the first only. A count anywhere else fails, and none
repeats more than 100 times.

## Ranks

A rank keyword (`grunt`, `soldier`, `veteran`, `elite`, `champion`, `boss`) goes before the enemy, the spawn shape or
the bracket it ranks, never after a shape and never two in a row. The innermost one wins, and a level wave's slot that
no rank reaches is Grunt. A slot asking for a rank above its enemy's top rank gets that top rank in full: `boss courier`
is a Champion Courier, since the Courier has no boss. `boss yeti`, `boss magma`, `boss juggernaut`, `boss golem`,
`boss skirmisher`, `boss templar`, `boss walker`, `boss knight`, `boss salamander`, `boss runner`, `boss ghost`,
`boss relay` and `boss mender` send the type's own boss: the Long
Winter, the Caldera, the Citadel, the Landslide, the Untouchable, the Vigil, the Pilgrimage, the Grandmaster, the
Regrowth, the Last Lap, the Haunting, the Blackout and the Immaculate. A unique enemy is Boss whatever its bracket says: any rank
keyword but `boss` right before it fails. A Boss takes no affix.

### Boss power

A Boss's power is written on its rank word, in percent: `boss140 yeti`, `boss60 warden`; `boss` alone is 100, the Boss
as its definition gives it. The power scales its health, and with it all its fight takes as a share of its health
(shields, heals, what it sends or breaks into); its bounty and score grow with the square root of it, so `boss400` pays
and scores twice what `boss` does. The Pilgrimage's march moves up or down the Walker's ladder instead, every rank
of it by as many steps as bring its top rank's health nearest the power's share of an Elite's: Elite at 100, Champion
from about 175. Times, stats and counts don't change. A bracket's power goes with its rank: every Boss inside takes it,
unless it or an inner bracket names a rank of its own (`boss150 (yeti boss magma)` sends the Long Winter at 150 and
the Caldera at 100). The player sees the health, bounty and score, never the number.

## Spawn shapes

A wave's script can shape how a slot spawns, not just what it spawns — write the shape's
keyword before the enemy id (`flank walker`), or before a member count and the enemy id for
the shapes that take one (`swarm 4 walker`):

| Shape   | Keyword  | What one slot produces                                                |
|---------|----------|-------------------------------------------------------------------------|
| Normal  | (none)   | One enemy on the path centre                                            |
| Swarm   | `swarm`  | *N* smaller, weaker enemies scattered off-path: each has 4/(*N*+3) of the health and bounty (half at five), so a bigger swarm is more of both in all, and shrinks with it, never under half size |
| Line    | `line`   | *N* enemies spread evenly across the path's width, abreast              |
| Flank   | `flank`  | Two enemies hugging opposite edges of the path                          |
| Column  | `column` | *N* enemies in a tight single file, closer together than *N* separate spawns |
| Drip    | `drip`   | *N* enemies stretched over more time than *N* separate spawns           |

## Brackets

Brackets group slots (`3 (3 walker e 2 line 2 knight 2 e)`). What stands before the bracket applies to the group:

| Before `(` | What it does to the group |
|------------|----------------------------|
| A count | Sends the whole group that many times in a row. Nothing is added between the repeats, so end the group with `e` for a gap |
| A rank | Every slot inside takes it, and a Boss inside its power, unless it or an inner bracket names its own |
| Affixes | Every slot inside carries them, besides its own |

They combine in that order (`3 elite regenerating50 (3 walker e 2 knight)`). A spawn shape can't go on a bracket, and a
bracket needs no space beside it. Brackets nest (`veteran (4 walker e 3 elite (knight 2 walker))`), and a bracket
round the whole script gives the wave its rank or affixes (`soldier armored25 (8 walker)`). The counts of nested
brackets multiply, and a wave holds at most 1000 slots, repeats expanded.

## Spacing

A script's first word can be `w<number>` (`w30 8 walker`, or `w30 soldier (8 walker)` with a rank): how many ticks
one slot of spacing is worth to an enemy of speed 1. The number is positive, and the word stands nowhere but first,
since it times the whole wave. Each enemy enters once
the one before it has walked one slot, so a wave enters in script order and its neighbours start the same distance
apart whatever their speeds; an `e` is one more slot the enemy before it walks. A `following` enemy counts as no
faster than the one before it. The default is 22.4; a bigger number
spreads the wave out, a smaller one packs it tighter.

## Affixes

An affix is an adjective a wave script writes right before the enemy id, after its rank and spawn shape (`3 elite
swarm 4 armored25 mite`), or before a bracket for every slot in it (`soldier armored25 (8 walker)`). Each gives the
enemy one twist on top of its type and rank, and its name reads in front of the enemy's ("Armored Knight").

Affixes come in five families, each answering one question the player asks when a wave names one: a **stat** affix
says where it is tougher, a **kind** what to bring, a **proof** which tower stops working, an **aura** what it does to
the others, and a **trick** how it plays differently. The name lists them in a fixed order, whatever order the script
wrote: Rich or Poor, then auras, tricks, stat affixes, proofs and kinds ("Rich Warding Taunting Armored Fireproof Iron
Knight"). The board's pips and the sheet keep the order the script wrote.

### Strength

A stat affix may take its strength in percent right after its word: `armored40`, `tough150`; `armored` alone is 100, the
value in the table. The number is 10 to 300, but `resilient` stops at 100, where nothing crits the enemy any more. A number
on any other affix, or one out of range, fails the load. The bounty never follows it.

Armor, magic resist, plating and insulation also climb with rank: a Grunt gets 25% of that strength's value, a Soldier
40%, a Veteran 60%, an Elite 80% and a Champion all of it, so `armored` gives +100 at Grunt and +400 at Champion. A
kind's armor, magic resist, plating and insulation climb the same ladder. Every other value is the same at every rank.

The player never sees the percent. The name stays the plain word; the board's pip shows the strength as one dot (under
50), two (50 to 99) or three (100 and up), and the sheet says what it adds ("+400 at Champion").

### Combining them

- A slot carries at most three, its brackets' included, none twice; Rich and Poor don't count toward the three.
- At most one aura and one kind on a slot.
- No two affixes on a slot change the same stat (health and speed count): Huge and Tough, Enraged and Fast, United and
  Armored, Rotting and anything that regenerates, Invisible and Dark never go together. A kind's weakness counts as
  changing its stat, so Iron never goes with Armored. Exalted and Adapting, which read the enemy's sheet or the level,
  change none.
- Rich never goes with Poor; Unstoppable never with Frostproof or Dazeproof, so something still stops it; Unbreakable
  never with an affix that raises armor, magic resist, plating or insulation by a fixed amount (Armored, Resistant,
  Plated, Insulated, Iron, Holy, United). Adapting may go with it.
- An affix that acts on what is near it (Commanding, Screaming, Warding, Healing, Jamming, Blinding) never goes on a
  swarm, whose every member would cast it; United, which only counts its allies, does.
- A Boss, such as a boss chain, takes no affix. An affix that changes nothing on its enemy still loads
  (Fireproof on an enemy that never burns); only Exalted on an enemy with nothing to strengthen and Jamming on one
  that jams already fail the load, which says why.
- Only Rich and Poor change the bounty. An affix that measures health measures what one member of the slot is sent
  with, so a swarm member's share is its own; Huge and Tough count first, so the others measure the extra health.

### Stat affixes

| Affix | Keyword | What it does at 100 | What gets past it |
|---|---|---|---|
| Armored | `armored` | +400 armor at Champion, climbing with rank | magic, Sunder, armor penetration, Bleed, Radiation, the Obelisk's field, Terror |
| Resistant | `resistant` | +400 magic resist at Champion, climbing with rank | physical, Unravel, magic penetration |
| Plated | `plated` | +40 plating at Champion (points off every physical hit), climbing with rank | big hits, Crack, Shadow, magic, Bleed, Radiation, the Obelisk's field |
| Insulated | `insulated` | +40 insulation at Champion (points off every magic hit), climbing with rank | physical, Singe, Shadow damage, big magic hits |
| Resilient | `resilient` | +100 resilience (immune to crits) | Scorch, Expose, damage that doesn't lean on crits |
| Agile | `agile` | +100 agility: dodges aimed shots | area damage, damage over time, Freeze and Daze, Expose, accuracy |
| Stubborn | `stubborn` | +100 tenacity: what doesn't help it ends sooner | hits |
| Blessed | `blessed` | +100 spirit: its regeneration and shields are worth more | Sicken, Dead Zone, Backlash |
| Regenerating | `regenerating` | Restores 4% of its health every second | Wither, Radiation, Dead Zone, Backlash, burst |
| Fast | `fast` | x1.6 its speed | slows, Freeze, Daze |
| Tough | `tough` | x2 health | more damage, Vulnerable, Toll |

### Kinds

| Kind | Keyword | Strengths (armor-like values at Champion) | Weakness | What gets past it |
|---|---|---|---|---|
| Iron | `iron` | +250 armor and +25 plating, climbing with rank (+62 armor at Grunt) | +25% magic damage taken | magic |
| Holy | `holy` | +250 magic resist and +25 insulation, climbing with rank; +50 spirit | +25% physical damage taken | physical |
| Stone | `stone` | -30% physical and magic damage taken, +60 resilience | 80% of its speed | time in range, damage over time |
| Hardy | `hardy` | -50% damage over time taken, +60 tenacity, restores 1% of its health a second | -50 resilience, so crits hit harder | big hits, crits |
| Slippery | `slippery` | +60 agility, +60 tenacity | 80% of its health | area damage |
| Dark | `dark` | Invisible for 2 s of every 8 s, +40 agility | +25% magic damage taken | Reveal, area damage |
| Wild | `wild` | x1.3 its speed, restores 2% of its health a second | -50 agility, so it never dodges and crits come more often | crits, burst |

### Proofs

| Affix | Keyword | Immune to | What gets past it |
|---|---|---|---|
| Fireproof | `fireproof` | Burn, so it never builds Scorch from one | Soulfire still burns it |
| Frostproof | `frostproof` | Freeze | Ruby ice holds the freeze-immune; Daze and slows |
| Dazeproof | `dazeproof` | Daze | Freeze still stops it |
| Poisonproof | `poisonproof` | Poison and Blight | other damage over time |
| Bleedproof | `bleedproof` | Bleed | the hit itself |
| Hexproof | `hexproof` | Doom, Blight and Backlash | the Stormcaller and other towers |
| Unstoppable | `unstoppable` | Every slow: Chill, Tar, Drag and Anchor | Freeze and Daze still stop it |
| Unbreakable | `unbreakable` | Sunder, Crack, Unravel and Singe | penetration, Vulnerable, Toll, Expose, Bleed, Radiation, the Obelisk's field, Terror |

### Auras

| Affix | Keyword | What it does |
|---|---|---|
| Commanding | `commanding` | While it lives, the allies near it have Resolve: 10% less damage taken at Grunt, up to 30% at Champion; it fades soon after the Commander falls |
| Screaming | `screaming` | As it dies, the allies near it Sprint: 1.5 s at Grunt, up to 4 s at Champion |
| Warding | `warding` | Every 5 s, the allies near it get a Shield against physical hits only: 22 points at Grunt, up to 720 at Champion; magic goes straight through |
| Healing | `healing` | While it lives, the allies near it Heal, more with rank; less than a Mender heals |
| Jamming | `jamming` | Jams the towers near it: they fire 30% slower and see 0.6 cells less far at Grunt, up to 50% and a cell at Champion |

### Tricks

| Affix | Keyword | What it does | What gets past it |
|---|---|---|---|
| Huge | `huge` | x2.5 health but 75% of its speed, and a bigger body | |
| Exalted | `exalted` | Stronger in every stat it has off its default (not speed): a strength twice as far from it, a weakness half as far | |
| Shielded | `shielded` | A shield worth 30% of its health once below half of it | |
| Rotting | `rotting` | 130% of its speed, but loses 2% of its health every second, so what holds it back kills it | |
| Taunting | `taunting` | Every tower that picks one target aims at it while it is in range | an enemy carrying Priority or about to leak still comes first |
| Adapting | `adapting` | Armor and plating against physical, or magic resist and insulation against magic, against whichever type the level dealt most: nothing at an even split, up to +400 and +40 at Champion for a defence of one type, climbing with rank | a mixed defence |
| Invisible | `invisible` | Never seen: no tower can aim at it until something reveals it, and it hides again once the reveal ends | Reveal (a Beacon's Lantern, a Flare), Burn and Soulfire, area damage, the Scorcher's cone, the Obelisk's field |
| Enraged | `enraged` | Faster as it is hurt, up to x1.5 its speed near death, the same at every rank | burst, executes, slows |
| Blinding | `blinding` | As it dies, blinds the towers within 2 cells for 6 s: 75% miss chance | kill it away from the defence; a Beacon's light |
| United | `united` | Armor and magic resist for every ally beside it, up to ten: +5 each at Grunt, up to +20 at Champion, climbing with rank | area damage, kill order |
| Following | `following` | Keeps its place behind the enemy sent before it: one slot, and one more for each `e` between them. There it walks at that one's pace; left behind, it comes up at its own speed; ahead of its place, it stops and waits. A slot's members all follow the enemy before the slot. Once that one is dead, or taken off its walk (Breach, Eagles), it is lost for good: the follower keeps the same place behind the one that one followed, and with none left walks at its own pace. The first enemy of a wave follows nobody | taking out the one it follows |
| Poor | `poor` | Pays half its bounty, rounded once over the whole slot | |
| Rich | `rich` | Pays double its bounty | |

## Enemy ids

A wave script names enemies by these ids, and a level's own enemies just as the built-in ones. No id may be a keyword
of the script, look like a spacing (`w30`) or be all digits: the catalog refuses one when it is registered.

| Token     | Enemy                                                    |
|-----------|----------------------------------------------------------|
| `walker`  | Walker                                                   |
| `knight`  | Knight (reduced damage)                                  |
| `runner`  | Runner (faster when hurt; Champion leaves the Trailblazer's trail) |
| `ghost`   | Ghost (turns invisible when first hit; Elite+ shrouds)   |
| `mender`  | Mender (heals allies)                                    |
| `relay`   | Relay (calls Walkers when hurt)                          |
| `e`       | spacer: takes a spawn slot, spawns nothing               |
| `warden`  | the Warden, its boss (The Amber Hive and the bench level only)               |
| `drone`, `hiveGuard`, `broodNurse`, `wardenDrone`, `wardenNurse`, `larva`, `cocoon`, `hornet` | The Amber Hive's own enemies (The Amber Hive and the bench level only); `wardenDrone` and `wardenNurse` are the Royal Drones and Royal Nurses the Warden calls, with half the health of the level's own, the Nurse at twice the pace |
| `raincloud`, `raindrop`, `gale`, `thunder`, `lightning`, `thunderReborn`, `lightningReborn` | The Storm Ridge's own enemies (The Storm Ridge only); a twin `Reborn` is the one the survivor calls back |
| `sandling`, `timekeeper`, `glassSentinel`, `sandReaver`, `keeperOfHours` | The Last Hour's own enemies (The Last Hour only) |
| `ironColossus`, `moltenCore`, `ember` | the Iron Colossus boss, the Molten Core inside it and the Core's Embers (Iron Crossing only) |
| `mirage`, `mirrorImage`, `herald`, `eclipse`, `monolith` | The Rift's own enemies (The Rift only); `mirrorImage` is what a Mirage leaves when it dodges |
| `bronzeBull`, `talos`, `minotaur` | The Labyrinth's own enemies (The Labyrinth only) |
| `juggernaut` | Juggernaut (slow, huge plating)                       |
| `mite`    | Mite (tiny; send in a `swarm`; Veteran+ broods on death) |
| `miteBroodling`, `miteHatchling` | What a Mite bursts into, and what that bursts into |
| `courier` | Courier (very fast, fragile, high bounty)                |
| `salamander` | Salamander (burn-immune)                              |
| `regrowthTail` | What the Regrowth sheds; always a Boss, healing nothing by itself, paying nothing and costing no life |
| `yeti`    | Yeti (immune to freeze and chill)                        |
| `magma`   | Magma (slow, burn-proof; its trail heals)                |
| `golem`   | Golem (slow, heavily armored; shields itself when hurt)  |
| `golemite` | Golemite, what a Golem splits into                     |
| `landslideHalf`, `landslideQuarter`, `landslideEighth` | What the Landslide breaks into; each always a Boss, and paying nothing by itself |
| `shade`   | Shade, what rises out of the Haunting's mist; a leak costs no life, and it pays nothing when it rises |
| `squire`  | Squire, what a Champion Knight calls                     |
| `orderKnight` | What the Grandmaster sends in its place; a leak loses the level, and it pays nothing when called |
| `formationKnight` | What walks in formation round the Grandmaster in its first phase; the same Knight, but a leak costs lives as any enemy's does |
| `skirmisher` | Skirmisher (nimble: dodges aimed shots)               |
| `templar` | Templar (magic barely touches it; physical does)         |

## What a load refuses

A script that breaks a rule fails its level's load, naming the level, round and lane; the dev panel's script check
reports it as the script is typed. The message marks the word the script broke on and ends with the grammar above. A load
refuses:

- an unknown word, or a spacing that isn't the first word or isn't positive;
- a bracket never closed or closing none, a bracket with no slot in it, a spawn shape on a bracket;
- a rank after a spawn shape, two ranks in a row, a rank, shape or affix right before `e`;
- a count out of place or left over, a missing or refused member count, a repeat over 100, more than 1000 slots;
- a number on any affix but a stat affix, and a strength outside 10 to 300 (`resilient`: 10 to 100);
- an affix the rules above refuse, an affix on a Boss, and a rank other than `boss` on a unique enemy;
- a number on any rank but `boss`, a power outside 10 to 1000, and a power on an enemy with no Boss (`boss140 courier`).
