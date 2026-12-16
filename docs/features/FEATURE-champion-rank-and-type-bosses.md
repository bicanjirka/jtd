# Feature Request: Champion Rank and Type Bosses

**Status:** built: the Champion rank (2026-12-09, its balance run accepted) and all thirteen type bosses (2026-12-11).
The finales of the level bosses are built too (2026-12-12); five of them are lifted in "The finales lifted" (built 2026-12-12) and tuned again in "The finales played" (built 2026-12-13). Open: only the Ghost's boss is sent by a level, and most type bosses are not
yet played (`TODO.md`, "Enemy features"). What each boss does now is in `docs/CONTENT.md`; this holds what was asked for and decided. Where the two
differ, the ✅ here is what the owner wants.

## Summary

Today's top rank, Boss, is only the top of the stat curve: a Boss Knight is a bigger Knight. This feature splits it. A
new rank, **Champion**, takes the curve's top step between Elite and Boss, half again as strong as today's Boss.
**Boss** becomes an event: one hand-tuned boss per enemy type, off the curve, strong enough to test a finished late-game
defence alone, with a unique ultimate ability and a look of its own.

## What this feature adds

### Part 1: the Champion rank

"Today" here and in the Part 1 sections below is the game before the rank.

- **Six ranks:** Grunt, Soldier, Veteran, Elite, **Champion**, Boss. The wave keyword is `champion`.
- **Champion is today's Boss raised by half.** The Walker's curve tops out at Champion with half again today's Boss
  health (about 3600, 48× the Grunt, where today's Boss has 2400). Every other enemy's Champion health is fitted with
  the balance pipeline until it weighs 1.5× what its type's Boss weighs today, before its Champion ability, which comes
  on top and is never paid for with health. Ranks up to Elite stay as they are. Champion bounty is written against the
  report's `fair` column, like every rank's.
- **Champion gets a strong ability or trait tied to the enemy's lore**, one per type: today's Boss-rank addition where
  it is strong and lore-related enough, a new one where it is not.
- **Rank marks:** Champion takes the crown, and every Boss a skull of its own, on the board and in the Waves panel
  (Rank marks, below).
- **Not every enemy has every rank.** An enemy that can't carry a strong late-game rank stops at a lower one (Q3).
- **A rank an enemy lacks** gives the highest rank it has, and the mob is that rank in full: its badge, bounty, score
  and rules. A `boss` slot for an enemy without a boss spawns its Champion, which pays and scores as a Champion.
- **Every enemy is reviewed with it** (Enemy review): the rank's freeze cap is shown in its term popup, Champions get
  high tenacity and lore traits, and a new On freeze trigger gives four enemies a strength or a weakness.
- **A built-in slot that asks for an ordinary enemy at Boss today asks for it at Champion**, and gets harder: there
  are two, the commanding Brood Nurse of The Amber Hive's wave `w12` and the Boss Runner of Iron Crossing. Part 1 plays
  both levels again and retunes those rounds if they no longer hold.

### Part 2: type bosses

- **One boss per enemy type** that has a Boss rank, at the `boss` keyword (`boss knight`).
- **Hand-tuned, off the curve:** health and stats are set per boss to tank a finished late-game defence alone, not
  read from the curve.
- **A unique ultimate ability per boss**, one or more, and traits as well.
- **Unique visuals per boss**, part of this feature. If a later art direction changes the enemies' look, the bosses are
  reworked with it.
- **A measurable target:** the same for every boss, and a credit boundary of its own (Part 2: Rules of every boss).
- **Where they appear:** bosses are not tied to a level. In this feature they go into existing waves; a level that ends
  with all the type bosses is a request of its own (O5).

Out of scope: retuning the unique level bosses beyond what the Boss rules below change.

## Rank marks

✅ **Settled (B1, B2):**

| Rank | On the board | In the Waves panel's round strip |
|---|---|---|
| Champion | The crown with its jewel, today's Boss badge | The violet skull with a crown, today's Boss skull |
| Boss, every one | The horned skull with a small crown, drawn flat in the panel's pink, no glow (O4) | The same pink skull with horns and a small crown, glowing, today's unique-boss skull |
| Grunt to Elite | As today: none, one chevron, two chevrons, a star | As today: bone skull, helmet, horns |

A Boss is one image everywhere; type bosses and unique bosses share it. The clash with the shock's skeleton on the
board is a known cost.

## Interconnections

- **Board clarity** (`FEATURE-board-clarity.md`, in progress): the Champion badge and each boss's look are board
  signals and art; they follow whatever that request settles for badges and silhouettes. The requester wants that
  request to return to flat pictograms like the round skulls (B2); at the `look-flat` tag the board's Boss badge was
  itself a flat skull.
- **Art style** (the Witness-like minimal board): boss visuals stay in that style unless it changes first.
- **Balance pipeline** (`docs/BALANCE.md`): Champion is judged against the Walker like every curve rank; Bosses are
  judged against their own targets instead. The tower bench's boss scenario (one Boss Walker) becomes one Champion
  Walker, half again tougher, so tower verdicts and prices are run again once the ladder is in.

## Constraints and open risks

- The single-target ceiling (the Sniper) is the natural answer to a lone giant: a boss tuned only against it turns
  every boss wave into a Sniper check.
- The unique level bosses are Boss rank, so the Headhunter's crit and its hunted-first aim no longer reach them (O3);
  their levels were balanced with both.

## Decisions made

- ✅ **Name and place:** Champion, between Elite and Boss.
- ✅ **Champion is today's Boss raised by half** (2026-12-09; it replaces "Champion keeps the strength curve"): the
  Walker's Champion has 1.5× today's Boss health, every other Champion is fitted to 1.5× what its type's Boss weighs
  today, and its Champion ability comes on top.
- ✅ **Champion gets a strong lore-related ability or trait; Boss gets a new unique ultimate ability** (one or more,
  and traits as well).
- ✅ **Q1. Today's Boss-rank additions move to Champion;** where one is not strong or lore-related enough, the
  Champion gets a new one in its place. The Champion list is drafted per type and reviewed together.
- ✅ **Q2. A rank the enemy lacks gives the highest rank it has, in full:** badge, bounty, score and rules all follow
  the rank it spawns as, never the one asked for. Today's mismatch (one rank's stats under another's badge) is fixed
  in this feature.
- ✅ **Bosses cost every life when they leak and pay their bounty.** (Revised at acceptance: they paid none, which took
  no credits away, since five of the seven walk in a level's last round, which pays nothing, and the other two paid it
  back as a clear bonus; it only cost the towers the XP of a boss fight.)
- ✅ **Q5. Each boss scores by a hand-set score, scaled by its path progression:** the earlier on its path it falls,
  the more it scores.
- ✅ **Q6. The unique level bosses follow the Boss rules.** They already cost every life and refuse affixes; they keep
  the bounty they paid, and their score follows Q5.
- ✅ **No affixes on a Boss:** a wave script that puts an affix on a Boss is refused.
- ✅ **Headhunter crits Elites and Champions only, never Bosses.**
- ✅ **Q4. Hunted-first targeting aims where the Headhunter crits:** Elites and Champions first, not Bosses.
- ✅ **Execute works on Grunt to Veteran only, never on Champions or Bosses** (as today, below Elite).
- ✅ **Q7. Level-authored enemies get Champion like any enemy** (the table may stop some short); a boss only if a level
  wants one.
- ✅ **Each boss has its own measurable target**, set together when it is designed.
- ✅ **Bosses are not level-specific:** added to existing waves; a level of all of them is its own request (O5).
- ✅ **Each boss gets unique visuals in this feature**; a later art change reworks them.
- ✅ **Some enemies lack the high ranks:** not every type supports an overpowered late-game rank.
- ✅ **Q3. Each enemy's top rank** is the table below. All thirteen type bosses are designed in this feature, with the
  user.
- ✅ **B1. A Boss wears the horned skull with a small crown on the board, drawn flat,** the same pictogram as a Boss
  round in the Waves panel; the crown goes to Champion.
- ✅ **B2. The round skulls keep their own pictograms, remapped** (Rank marks, above).
- ✅ **Sequencing:** Part 1 ships first; bosses follow one type at a time.
- ✅ **O1. The Champion ability list is drafted before planning:** per type, today's Boss-rank addition and a verdict
  (keep it, add to it, or a new lore ability in its place), reviewed in one round; done (Champion abilities). It covers
  the thirteen Boss types, the Courier and the level enemies whose top rank is Champion, each of which gets one.
- ✅ **O2. Built-in waves that lose a rank are left as they are:** Elite Mites and Sandlings spawn as Veterans, and those
  rounds get a little easier.
- ✅ **O3. The Headhunter no longer reaches the unique bosses;** their levels are checked again with the playtest
  pipeline once Part 1 is built.
- ✅ **O4. The Boss badge on the board is the panel's pink, flat, with no glow,** since a glow round an enemy means a
  hex.
- ✅ **O5. The level that ends with every type boss is a request of its own;** in this feature bosses go into existing
  waves.
- ✅ Summoned minions take their summoner's rank, each on a ladder of its own up to Champion, so a late summon is not a
  Grunt (2026-12-09).
- ✅ **O6. Rank in the body moves up with the crown:** the pieces a soldier's figure gains at today's Boss and the host's
  gold a beast may wear go to Champion; a Boss's body is its own, designed with it.

## Top rank per enemy (Q3, settled)

Where an enemy stops short of Boss, the reason is given.

| Enemy | Top rank | Why |
|---|---|---|
| Walker | Boss | The plain enemy every rank stands on; its boss is the purest stat test |
| Knight | Boss | |
| Runner | Boss | |
| Ghost | Boss | |
| Mender | Boss | A boss that tanks by keeping the wave alive |
| Relay | Boss | |
| Juggernaut | Boss | |
| Salamander | Boss | |
| Yeti | Boss | |
| Magma | Boss | |
| Golem | Boss | |
| Skirmisher | Boss | |
| Templar | Boss | |
| Courier | Champion | Built fragile and fast; a tank would not be a Courier |
| Mite | Veteran | A swarm member whose death bursts carry it; high ranks multiply the swarm, not the Mite |
| Sandling | Veteran | A swarm member, like the Mite; the Raindrop is a summoned minion (below) |
| Larva, Cocoon | Elite | Their threat is the hatch, not their health |
| Drone, Hive Guard, Hornet, Brood Nurse | Champion | Pack enemies of one level; the Warden is that level's boss |
| Raincloud, Gale, Eclipse, Timekeeper | Champion | They work through the wave around them; a lone one does nothing |
| Glass Sentinel, Sand Reaver | Champion | Level enemies; a boss only if their level wants one |
| Mirage, Herald, Bronze Bull | Champion | Variants of the Skirmisher, Courier and Runner, on their ladders but without their boss |
| Spawnlings (Squires, Broodlings, Hatchlings, Mirror Images, Embers, …) | Their summoner's rank, each on a ladder of its own up to Champion | |
| Unique bosses | Boss only, as today | |

## Champion abilities (O1, settled)

✅ Settled 2026-12-09 in one round, from each enemy's Boss rung today (`docs/CONTENT.md` and the enemy definitions).
The Champion takes that rung whole: its stats, its stronger copies of lower-rank abilities and its Boss-only additions,
then the change below, and its health is raised by half (What this feature adds). The ability comes on top of that
step, never paid for with health. None of them takes a trick a type boss's raw idea (Part 2) has claimed.

**Boss types**

| Enemy | Boss-only today | The Champion |
|---|---|---|
| Walker | Nothing: more of every defence | No ability: the plain enemy every rank is weighed against stays plain |
| Knight | Adaptive armor; calls three unpaid, armored Squires every three seconds | Keeps it; the boss has neither (Part 2) |
| Runner | Drops its haste ground; crit immune; calls three Frenzy Spawnlings once below half health; heals when left alone | **Trailblazer** in place of the Spawnlings: once below half health, the ground it runs over turns to haste ground behind it until the wave is over. It keeps the heal and crit immunity |
| Ghost | Fades out for 3 s of every 10 | Keeps it, and adds **Wail**: each time it fades back in, it blinds the towers near it for a moment |
| Mender | Its death blast is a far larger heal, without the shield | Keeps it, and adds **Cleanse**: every 3 s it casts on the move for 1 s and lifts one stack of its strongest debuff (Debuff order); nothing happens if it has none. The boss's own cleanse is in Part 2 |
| Relay | Nothing: larger calls (ten Veterans, then five Elites, unpaid) | **Signal ahead**: its second call, once badly hurt, lands several cells further along its path |
| Juggernaut | A magic shield that holds until broken, raised at two thresholds (Bulwark) | Keeps it, and adds **Unstoppable**: while a Bulwark holds, it can't be slowed, frozen or Dazed |
| Salamander | Nothing: stronger regeneration, hide and healing burst | **Molt**: once badly hurt it sheds its skin, once, clearing every debuff and hex on it |
| Yeti | Nothing: more armor and a stronger Hunker | **Cold breath**: the towers near it are Jammed while it passes |
| Magma | Drops the magic resist it gives the enemies near it; larger pools | **Hardening pools**: what stands in its pools gains magic resist as well as healing, in place of the aura |
| Golem | Nothing: far larger Stone Skins | **Stone ward**: each Stone Skin it raises also shields every ally near it |
| Skirmisher | Vanishes for a moment after every dodge | Keeps it, and adds **En garde**: at half health it stands still and casts for 0.75 s (focused; 2.5 s left it weaker than no En garde at all, 2026-12-09), then gains +100 agility |
| Templar | Nothing: a larger magic shield and stronger regeneration | **Dispel**: every few seconds it lifts one debuff from each ally near it, the strongest first (Debuff order). **Martyr**: when it dies, every ally near it gains a magic shield like its own |

**Champion is the top rank**

| Enemy | Boss-only today | The Champion |
|---|---|---|
| Courier | Each dodge also sends it sprinting off | Keeps it, and adds **Dropped parcel**: each dodge drops a parcel on the path; the next enemy to walk over it picks it up and gains a big speed boost for 3 s. The Herald shares it |
| Raincloud | Bursts into twelve Raindrops with eight times the health, unpaid | Keeps it, and adds **Downpour**: its rain also puts out the burns on the enemies standing in it |
| Timekeeper | Once badly hurt, turns its own health back two seconds | Keeps it |
| Drone | Walker stats | **Alarm pheromone**: when it dies, every other hive enemy near it speeds up for a few seconds |
| Hive Guard | Walker stats | **Whole hive**: its Hivemind counts every enemy on the board, with no cap |
| Hornet | More of its own | **Death sting**: when it dies, it leaves a jamming field about a cell wide until the wave is over (E7) |
| Gale | A further, wider Gust | **Updraft**: each Gust also clears slows and chill from the enemies it shoves |
| Eclipse | A wider shroud | **Totality**: once badly hurt, it hides every ally within a wide circle, itself included, for a few seconds |
| Glass Sentinel | More plating and insulation | **Tempered**: each crit it survives raises its resilience a step, so crits shatter it only if they come early. **Shatter**: when it dies, its shards shield the allies near it |
| Sand Reaver | More of its own | **Reap**: every Sandling that crumbles or dies near it heals it |
| Brood Nurse, Mirage, Bronze Bull | Their ladder's Boss rung | Follow the Mender, Skirmisher and Runner rows |

**Debuff order.** The Mender's Cleanse and the Templar's Dispel lift the strongest debuff first, by one fixed order of
debuff kinds that the player can learn: hexes first, then what stops an enemy (freeze, Daze, Silence), then damage
over time, then slows and marks. The exact order is set when Part 1 is planned; the Mender boss's cleanse uses it too.

**Dropped by the top-rank table and this list:** the Mite's larger Broodling bursts and the Sandling's three Sand
Grains belong to ranks those enemies no longer reach, so the Sand Grain goes; the Frenzy Spawnling goes with the
Trailblazer.

## Enemy review (settled 2026-12-09)

✅ The requester asked to use this feature to tweak every enemy: no hidden tuning, Champions with high tenacity and
lore-accurate traits, a Death sting that does not need its killer, Soulfire and Daze immunities, and a new trigger on
freeze. Drawn from every rank of every enemy, dumped from the built game, and settled in one round (E1-E8). Numbers
are starting points the balance pipeline judges; plating and insulation are in points as `docs/CONTENT.md` gives them.

### The freeze meter (E1)

No rule gives an enemy tenacity, or any stat, for its rank: every stat is written by hand in its ladder. One rule acts
by rank: **the freeze meter**. It fills by a second for every second the enemy is frozen and drains as it walks, at a
rate its rank sets; each freeze lasts `authored × tenacity factor ÷ (1 + meter)`. So however many towers freeze it, an
enemy is held at most `drain ÷ (1 + drain)` of the time, and tenacity does not move that cap: it only shortens each
freeze. The rule came from the effect simplification (2026-11-05), to make a Seeker-only defence unable to freeze
every enemy for good. Today the player reads it only in the Freeze sentence ("walking wins that back, more slowly at
higher rank") and, while the meter runs, in the pane's "the next one lasts N%". Body size also grows with rank, which
is only a look; affixes, score and the Sniper's rank rules are written and shown.

✅ **E1. The meter stays a rule of the rank, with new round drains, and the rank's term popup states it.** The Freeze row's
"the next one lasts N%" stays as it is. Tenacity is added where an enemy's identity asks for it, not everywhere to
make up for the meter. The first round's pick (one drain for every rank) is withdrawn: it would have let every rank be
held half the time, since tenacity cannot move the cap.

| Rank | Held at most (today) | Drain, seconds of meter per second walked (today) |
|---|---|---|
| Grunt | 75% (60%) | 3 (1.5) |
| Soldier | 67% (50%) | 2 (1) |
| Veteran | 56% (40%) | 1.25 (⅔) |
| Elite | 44% (33%) | 0.8 (½) |
| Champion | 33% (new) | ½ |
| Boss | 25% (25%) | ⅓ (⅓) |

### Champion stats and traits (E2-E5)

Champions take today's Boss stats, then these changes. Tenacity scales the time of freeze, Daze, slows and every other
debuff: 60 makes them last 62%, 100 half.

| Champion | Tenacity (today's Boss) | Other stats | Trait |
|---|---|---|---|
| Walker | 40 (0) | as today | — the plain yardstick |
| Knight | 100 (50) | as today | **Steadfast**: immune to Daze |
| Runner | 60 (33) | agility 50 (40) | **Sure-footed**: tar and frost ground don't hold it (it still takes their damage) |
| Ghost | 60 (0) | as today | **Airborne** at every rank (E5) |
| Mender | 60 (0) | as today | — |
| Relay | 60 (0) | as today | — |
| Juggernaut | 100 (43) | magic resist 25 (10) | **Steadfast** |
| Salamander | 60 (50) | regeneration 15 (11) | — |
| Yeti | 60 (33) | as today | — Daze stays its answer |
| Magma | -25 (0) | as today | **Molten**: immune to Soulfire |
| Golem | -20 (-20) | as today | **Steadfast**; heavy, so what else holds it holds it longer |
| Skirmisher | 60 (40) | as today | — |
| Templar | 60 (25) | as today | **Steadfast** |
| Courier, Herald | 70 (55) | as today | — |
| Raincloud | 40 (0) | as today | — |
| Gale | 60 (30) | armor 25, magic resist 50 (15, 35: its Boss rung adds no stats today) | — |
| Eclipse | 60 (40) | as today | — |
| Timekeeper | 60 (25) | as today | — |
| Drone, Larva | 40 (0) | as the Walker | — |
| Hive Guard | 60 (0) | as today | — |
| Hornet | 40 (25) | armor and magic resist 55, agility 75 (40, 40, 65: its Boss rung adds no stats today) | — |
| Glass Sentinel | -40 (-40) | as today | — glass: crits and holds are its weakness |
| Sand Reaver | 60 (0) | as today | Steadfast already, from Elite |
| Brood Nurse, Mirage, Bronze Bull | as their ladder's row | | |

- ✅ **E2. Champion tenacity as the table:** 60 for most, 100 for the Knight and Juggernaut, 40 for the Walker and the
  frail, and the types weak to being held keep low or negative tenacity, which is that weakness.
- ✅ **E3. Steadfast (immune to Daze) on the Knight, Juggernaut, Templar and Golem Champions.** Daze stays strong
  against everything else, and stays the Yeti's answer. Today only the Sand Reaver (from Elite) and the unique bosses
  are immune.
- ✅ **E4. Molten (immune to Soulfire) on the Magma Champion only.** Its lower ranks keep Soulfire as their answer; the
  Champion is fought with physical damage and frost, as the Magma boss's raw idea asks too. The Salamander keeps
  Soulfire as its counter at every rank.
- ✅ **E5. Airborne, a new trait, on the Ghost at every rank:** burning ground, tar, frost ground and fallout don't
  reach it; aimed shots, area hits and every other effect still do. It floats, and ground zones stop being one of the
  few things that find it while it is invisible. The other flyers stay grounded.

### On freeze, a new trigger (E6)

Fires the moment a freeze lands on the enemy, as On dodge and On crit do, so it answers an event and casts at once. It
may be a strength or a weakness: lore decides.

| Who | Name | What it does | From |
|---|---|---|---|
| Relay | **Frozen signal** | A frozen signal post calls for help: a small group of Walkers a rank below its own, once per freeze, who pay no bounty; larger with rank | Veteran |
| Golem | **Rime** | Ice crusts its stone: a small shield that holds until broken; larger with rank | Veteran |
| Glass Sentinel | **Brittle**, a weakness | Frozen glass cracks: every freeze also lands a Crack, which lowers its plating | Grunt |
| Salamander | **Torpor**, a weakness | Cold-blooded: while frozen and for a moment after, it does not regenerate | Grunt |

✅ **E6. These four.** Weaknesses are part of what the enemy is, so they hold from the first Grunt; strengths are a
Veteran's second piece of identity and grow up to Champion. Steam vent (Magma) and Dropped satchel (Courier) were
offered and not taken.

### Hornet: Death sting, reworked (E7)

A death does not know its killer, and towers carry no debuff of their own from an enemy: what an enemy does to towers
is a field on the board (the Juggernaut's blinding field) or an aura while it is near (jam).

✅ **E7. When a Champion Hornet dies, its sting stays in the ground:** a jamming field about a cell wide, until the wave
is over. The towers beside where Hornets die are jammed, so where they are killed matters. The jamming field is a new
zone, built like the blinding field.

### Below Champion (E8)

- ✅ **E8. Magma's tenacity is restored:** -45 at Grunt, easing to -30 at Elite and -25 at Champion, as
  `docs/CONTENT.md` describes. Today it is -45 at Grunt and 0 from Soldier, so its weakness was gone from Soldier.
- The Ghost's Airborne, the Glass Sentinel's Brittle and the Salamander's Torpor hold at every rank; the Relay's Frozen
  signal and the Golem's Rime from Veteran.
- The Hornet's and Gale's Boss rungs added health only; their Champions get the stats above.
- Sand Grains and Frenzy Spawnlings go (Champion abilities); nothing else is dropped.

## Part 1 acceptance (2026-12-09)

- ✅ The balance run is accepted: no regression, and the report's 26 role breaches are tower debt for the tower retunes.
- ✅ Each Champion's health is fitted to 1.5 times its old Boss's weight before its ability. Those far over it by their
  ability (the Glass Sentinel, the Templar, the Runner, the Bronze Bull) stay as they are; only the Runner was played.
- ✅ A level's last round pays no credits, by one rule for every level.
- ✅ An ability that answers a repeated event rests after it fires: as long as what it gives lasts, half a second after
  a shield, a second after a summons or a zone, and not at all for the Glass Sentinel's Brittle, which helps the player.
- ✅ **Boss scores** as built (2026-12-12): the Keeper 150, Talos 180, the Minotaur and the Monolith 240, the Iron
  Colossus and Molten Core 120 each, the Thunder and the Lightning 120 (reborn 0), the Warden 300, each twice that where
  it enters and once at the exit.
- ✅ **Nothing a boss calls or leaves pays** (2026-12-12), nor what an unpaid body it called brings in turn; what falls
  with the one that called it leaves nothing behind.

## Part 2: type bosses

✅ The mechanics of all thirteen are settled with the requester (2026-12-09 and 2026-12-10). Every number is a starting
point, configurable, to be tested. ❔ marks Claude's picks, built ahead of the owner's word, each to confirm or overturn.
✅ Each boss keeps the darkness it has here (2026-12-11).

| Type | Darkness | A phase begins at | What the fight is about |
|---|---|---|---|
| Walker | 0-1-2-3 | the stream's start, its Elites, 40% health | Killing its stream to strip its armor |
| Knight | ❔ 0-1-3 (1-3 before the formation) | its formation gone, 1/2 health | Killing the Knights round it first, which its great shield is strongest with; then those it leaves, with both damage types alike |
| Runner | 0-1-3 | each lap | Closing the gaps it runs free in, lap by lap |
| Ghost | 0-1-2-3 | 2/3, 1/3 health, then its ghosts' end | Hurting it on every segment |
| Mender | 0-1-3 | 2/3, 1/3 health | Keeping a debuff on it, always |
| Relay | 3-2-1-0 | 75%, 50%, 25% health | Breaking its signals, with no Beacons |
| Juggernaut | 0-1-2-3 | 75%, 50%, 25% health | Breaking its Bulwark |
| Salamander | 0-1-2-3 | 75%, 50%, 25% health | Killing its tails |
| Yeti | 0-1-2-3 | 75%, 50%, 25% health | Losing towers to the cold |
| Magma | 1-3 | 1/2 health | Cooling it |
| Golem | 0-1-2-3 | the first split into each size | Outlasting every split |
| Skirmisher | 0-1-3 | 2/3, 1/3 health | Keeping its agility down |
| Templar | 0-2-3 | 2/3, 1/3 health | Few strong debuffs, then a burst |

### What a boss fight should be

The requester's (2026-12-10), for whoever plans, builds or reviews a boss:

- ✅ **Epic.** The player's experience of the fight comes first, and some of a boss's abilities should feel ultimate.
- ✅ **It may cost more than another enemy.** There is usually one boss on the board, so its look and its effects may be
  more complex than theirs.
- ✅ **Rich and remarkable, the Caldera the threshold** (2026-12-10): be creative. The Caldera sets how strong the
  experience is, never how it looks: a boss need not shine or leave a trail, and has visuals of its own, interesting in
  themselves. The meta layer, what the fight does to the whole board and to the player, counts above the basics.
  - **Its lore shows:** what it looks like and does comes from what it is.
  - **It feels dangerous and threatening.**
  - **The player is rewarded** for damaging it, for reaching its next phase and for killing it: each a moment that
    feels good.
  - **It is never ordinary between its big moments,** from the moment it enters: a large presence, something it does to
    the ground or the board, or a form of its own that does as much.
  - **Its states read from across the board,** and each phase makes it a visibly different, greater presence.
  - **It is judged** at real size, in motion and in the moments when nothing happens, on whether it is as strong as the
    Caldera and not on whether it is like it.
- ✅ **Its abilities and triggers are seen:** the board shows what it casts, what sets it off and what it did, unless
  that goes against the game's design.
- ✅ **Made for the dark:** its look and effects work with the lights and the darkening board.
- ✅ **Good design:** object and functional, as the repo's standards ask, and what one boss's build teaches is gathered
  for the next.

### Rules of every boss

- ✅ **Slow and strong.** It is very slow beside its Champion, and very, very strong in health and abilities, so the
  player feels its power. It starts at half its Champion's speed; the Runner isn't slowed, and the
  Walker only once its stream starts.
- ✅ **The target:** at `boss` (100), the best defence of the boss benchmark only just wins, losing no life; a level's
  narrator sets how strong it is where it stands with its boss power (2026-12-12, Boss power, below; it replaces "a
  finished late-game defence kills it alone 70 to 90% of the way along its path").
- ✅ **A credit boundary:** the least credits that can kill it, with the best build, towers and places, for the length
  of the path. A level's author reads from it what the level must pay out before the boss.
- ✅ **Measured on one benchmark, placed by the level's whole bank:** a boss's own health is measured once, on the boss
  benchmark (Boss power); in a level, the tool's player spends every credit the level has paid before that round, and
  each placement has a boss power of its own, for its path and its bank, written in its wave script (2026-12-12).
  Until the towers are retuned (the Obelisk, Tier III) every number is temporary, and refitted after.
- ✅ **Phases.** Each boss has its own phases and its own rules for when they start and what they change. Healing never
  undoes a phase. A notch stands on its health bar at each health mark still ahead, and by the bar every boss shows its
  phases as dots, those done and those to come, whatever they start at (2026-12-11).
- ✅ **What leaks is either the boss or its company** (2026-12-11). The boss loses the level; its company, whatever it
  calls, sheds or leaves, costs the lives of any other enemy. ✅ But for two (2026-12-16, after play): a Shade and a tail
  that leak cost no life, since the healing they give their boss is their price. A leaked type boss keeps losing the
  level, and the bodies a boss goes on in (the Knight's Order, the Golem's pieces) keep what their entries say.
- ✅ **A light of its own** (2026-12-11): each boss has a distinct light colour.
- ✅ **No reworks before they are played** (2026-12-11): the Long Winter, the Citadel, the Last Lap and the Untouchable
  stay as they are until then.
- ✅ **Player spells wait for a feature of their own** (2026-12-11); no boss counts on them.
- ✅ **What a boss keeps of its Champion** is listed per boss ("Kept and dropped"), never one rule.
- ✅ **The Dazes a boss brings on itself** (Juggernaut, Magma) follow its tenacity like any other. The entries give how
  long it stands Dazed; what its ability applies is longer or shorter: for the Juggernaut's 100 tenacity 10, 14 and 18 s,
  for the Magma's -25 about 7 s.
- ✅ **Shields:** damage over time and Shadow damage pass a boss's shield as any other's. The Templar's Divine Shield
  alone stops all damage. ✅ Backlash meets a boss as any enemy (2026-12-13, replacing a 3% cap on what it turned and
  leaving a boss's healing alone): it turns the next points that would heal or shield it, its hex's pool, and no more.
- ✅ **Shares, not points:** what can be a share of the boss's full health is one, so that refitting a boss changes one
  number.
- ✅ **Other enemies:** a boss is neither shoved by a Gust nor turned back by a Rewind, the Keeper's own aside.
- ✅ **A Beacon is no help** to a tower the Yeti froze or the Skirmisher cut.
- ✅ **Nothing a boss calls or leaves** pays a bounty or gives experience: the Walker's stream, the Knights, the Soldier
  Ghosts, the tails and the Golem's pieces.
- ✅ **Immune to Silence:** the Walker, Knight, Ghost, Mender, Juggernaut, Yeti, Skirmisher and Templar, whose
  abilities are the fight. The others are not: there Silence is a fair answer, the Relay's signals above all.
- ✅ **A trait that works only under a condition** is always listed on the enemy's sheet with its condition, dimmed until
  it works.

### The bosses

#### Walker

✅ It starts at 900 armor and magic resist; each Walker of its stream killed takes 12 of both off it, down to zero.

- **I:** alone, for 5 s, at its Champion's full speed.
- **II:** it calls an endless stream of Walkers, with a gap of one between them: ten of each rank, Grunt to Elite, and
  Elites from then on. Its own speed drops to 33% of its Champion's, so they overtake it.
- **III:** the stream turns to Elites.
- **IV**, at 40% health: Elites with no gap, and every stream Walker and the boss sprint (+60% speed), shown by the rim
  of light a sprint has today and streaks behind them.

The stream may well run past 50 kills. At most 60 of it are alive at once. It stops when the boss dies, and what is on
the board still has to be killed. A stream Walker that leaks costs a life.

- ✅ **Bereft** (2026-12-11): when the boss is killed, every Walker of its stream on the board is Dazed for 9 s, so there
  is time to kill them before they leak.

#### Knight

✅ Every few seconds it vanishes and Knights stand in its place, each with its own health; the boss returns where the
last of them falls. They have a Champion Knight's stats and nothing else: no Squires, ward mines or adaptive armor. They
record the damage types they took, and the returning boss gets a shield against the one that did more; the next set
records from scratch. A leaked Knight loses the level.

- ✅ **The formation** (the requester's, 2026-12-16, after play): a first phase of its own before the two below, which
  are II and III since. He enters alone, behind a great shield that takes 40% off every hit of every kind for as long as
  the phase lasts. At the earliest point of the lane where the last place, two spacings behind him, is whole on the board,
  he calls four Knights of the Order into formation, once: two ahead, two behind, each a cell from the next, himself in
  the middle. Nothing prevents it; a hold only delays his walk there.
  - Each has 5% of his full health and the Order's stats, no ability and no bounty. Each that lives takes 10% more off
    every hit on him: 80% with four, 50% with one. When the last is gone, killed or leaked, the shield breaks, every hit
    lands whole from then on, and II begins with its eight-second clock.
  - They walk at his pace. A Knight ahead waits while he is slowed, frozen or dazed; one frozen or slowed itself is left
    behind, and once free walks at twice his pace to its place. A place whose Knight fell stays empty.
  - One that leaks costs a life, not the level: those of the later Orders still lose it. Should he die first, they walk
    on at his pace.
  - The shield is drawn as a part of him, its face of two by two squares, one for each Knight, and breaks as the phase
    turns: what the 40% stood on is seen to go.
- **II:** three Knights. **III**, at half the boss's own health: five, with twice the three's health together.
- ✅ **The Order as reworked** (the requester's, 2026-12-12, after a design review; it replaces the sizes above and the
  Champion Knight's stats): each Knight has a share of the health the boss has *left* when it sends them, 10% in II and
  20% in III, so hurting the boss shrinks its next Knights. They have an Elite Knight's stats with a Champion's 10 plating
  and walk at the boss's own pace. They set off in a row a cell apart, the first 5 cells behind where the boss stood, so
  they walk past where it left; a row that would start before the lane does starts where it does. The boss still comes
  back where the last of them fell, never behind where it left, with its shield. Each set after the first has 33 more
  tenacity than the one before, for at most three sets. The boss lays no ward mines. Measured on the boss benchmark: the
  general panel's limit rose from 35% to 103%, a Mortar defence is now its best, and no ability's removal makes it
  harder for its searched defence.

It is the master of an order: it steps back and sends its knights ahead, and returns having learned how you fight.

✅ **Settled for building** (2026-12-10):

- Nothing stops it from leaving once its time is up, counted from the start of II; a freeze only delays it. The player sees that moment coming.
- ✅ The learned shield is always the full 15% of the boss's full health, against the type that did more (2026-12-11;
  before, it was as large as the damage was one-sided).
- ✅ While it is away nothing on it runs: it comes back as it left, with every effect that was on it.

#### Runner

✅ It runs its path three times, one lap a phase, and only the third can leak. Each 10% of health lost gives it 10%
speed.

✅ **Its trail** (2026-12-11, in place of an immunity to what held it longest): wherever it runs unhindered it leaves a
glowing line, and on later laps it runs 50% faster along it. Where it was slowed or stopped there is a gap, which shows
the player where control works and where to add more. On the black last lap the line is the light.

✅ **It chases its shadow** (2026-12-11): on laps two and three a pale shadow sets off several cells ahead of it, at the
Runner's own unhurt and unhindered pace, and never stops. When the Runner catches it, it absorbs it and heals: up to 15%
of its full health if at once, less the longer it takes, nothing by the lap's end.

✅ As built, its cap on speed included (approved 2026-12-11): each lap draws the line anew, so control added between laps shows on the next; a quarter cell it
was held on at all is a gap; nothing, haste ground included, takes its speed past 3 times its base; a Silenced Runner that
reaches its shadow loses it; a heal slows it down no more than it undoes a phase.

#### Ghost

✅ The level's paths are cut into segments. At the end of each it vanishes and reappears at the start of another, each
walked once in a shuffled order that is always the same, the last one last. It turns invisible at each reappearance
unless Revealed, with no shield (dropped 2026-12-11).

✅ **Invisible for half of each stretch** (2026-12-11): it stays so for the first half of the segment and walks the rest in
sight.

✅ **Mist means a stretch was not covered** (2026-12-11): a segment on which it took less than 2% of its full health heals
it by its full health divided by the number of segments, and stays misty.

✅ **It haunts every lane** (the requester's, 2026-12-10): its segments are those of all the paths the level has, not
only of the one it entered on, and all are of the same length. The finish of a path, its last segment, is never walked,
save that of its own: that one comes last, once no other is left, and escaping there loses the game.

✅ The rest, agreed 2026-12-11:

- **The length:** about 4 cells. Its own path is cut into a whole number of segments, which sets the length; every other
  path is cut from its start, and its last whole segment and what is left over are its finish. On the Rift, entering on
  the spiral: 19 segments there and 1 on each short lane, 21 in all, so an unhurt segment heals about 5%.
- **The Rift's own path is the spiral:** it has the one finish far from the tear.
- **How far it has got,** for its score and for "70 to 90% of its path", is the share of its segments walked. It keeps
  one pace on every lane, whatever the lane's own.
- **Where it goes is shown:** mist gathers where it will reappear while it is gone, so a tower's range can be judged.
  Two segments that follow on from each other never come one after the other, since there it would not seem to jump.
- **A Soldier Ghost** walks the lane it rose on. On a short lane it leaks soon, which is what haunting that lane costs.

- **I:** as above. **II:** it also blinds the towers wherever it reappears.
- **III:** it disappears, and a Soldier Ghost rises on every cell of its misty segments, about 4 each, taking the mist with it,
  and one where it stands (2026-12-11). One that
  leaks costs no life (✅ 2026-12-16; before, one) and heals the boss 2%. Each has a share of the boss's full health, 1% to start with.
- **IV:** once all of them are killed or leaked, it returns where it left and walks its remaining segments.
- ✅ No more than 48 rise out of the mist, the oldest mist first.
- ✅ Those that rise are Shades, Soldier Ghosts but for one thing: they don't fade out as they are first hurt, or most
  would be out of the towers' reach by the time they leak.

#### Mender

✅ Over and over it casts a cleanse of 1 s that lifts one whole debuff; a cast with none to lift heals 10% instead. Healing
never takes it past the last phase mark broken (2026-12-11), so every phase reached is won for good. The cleanse passes over Reveal, which does nothing to an enemy that can't hide: otherwise a Lantern's light alone would stop
the healing. Every other debuff counts. It casts only once it has been hurt. It has no shield. It has 20 tenacity, which
no longer grows as it is hurt (2026-12-11); its other stats stay.

Keeping it debuffed is the point: with towers well placed it never heals.

- **I:** as above. **II:** nothing more (its immunity to Backlash dropped 2026-12-13). **III:** nothing more (its growth
  per cleanse dropped 2026-12-11).

✅ **It lifts more each phase** (2026-12-11): a cast lifts one debuff in the first phase, two in the second and three in
the third, and heals a share of the 10% for each it did not find.

#### Relay

✅ As it enters every Beacon goes dark and the board black. Every 4 s it casts the next of its four arms' signals over
1 s on every enemy on the board, itself included: the strongest debuff lifted, a heal, a shield, a sprint of 3 s. Daze,
freeze or Silence breaks the cast, and that one signal is lost. The board grows lighter as its arms go.

✅ Settled 2026-12-11:

- **The arms fall in a fixed order,** at 75, 50 and 25% health: the debuff's, the heal's, the shield's. The sprint is
  left, and signals every 2 s in the last phase.
- **Light is the reward:** each lost arm relights a quarter of the Beacons, those nearest it first, and its death the last.
- **It brings company:** on arrival and at each arm lost it calls a small unpaid squad ahead of it. Lights run down the
  lane to the entrance, which answers before the squad steps in. ✅ The
  squads (2026-12-11) are Walkers, Knights, Walkers and Runners, in that order, all Elite.
- **Signals are seen:** each arm has a lamp of its own colour, the next to cast blinks, and the cast runs along the lanes
  as a pulse of that colour. A lost arm lies where it fell, still lit. Every Beacon flares at the kill.
- ✅ **It goes where Beacons matter** (2026-12-11): to the levels whose defences use them.
- ✅ **A relit Beacon's Daylight** (2026-12-11) holds its signals to itself while it stands in it, as any support's.

#### Juggernaut

✅ Built and played (2026-12-10); its Bulwarks are stronger since, not yet played.

✅ Each phase mark raises a Bulwark: an ordinary shield on all sides against both damage types, larger each time (10, 14
and 18% of full health). Nothing holds the boss while one stands. Hits wear it down; damage over time and
Shadow pass it, as any shield. When hits break it, the boss is Dazed 5, 7, then 9 s and heals half that Bulwark's size
over 5 s. A mark reached while a Bulwark still stands adds the new one on top and earns no Daze of its own: what breaks them all
earns the first one's, once. Raising one ends a hold already on the boss. It has +25 plating and
insulation while neither frozen nor Dazed. ✅ Backlash takes its pool off a Bulwark as off any shield: the Bulwark goes
up thinner, and only hits break it (2026-12-13; replaces "Backlash breaks a Bulwark as it goes up", 2026-12-11). It is
not immune to Daze as its Champion is: anything may
Daze it while no Bulwark stands.

#### Salamander

✅ At each quarter of health it drops a tail that heals it until the tail is killed. The tail crawls on slowly, so a
round always ends; it costs no life if it leaks (✅ 2026-12-16; before, one), and dies with the boss. Each 10% of health it is
missing gives the boss regeneration, a share of its full health (0.1% a second to start with); its Torpor still stops regeneration while it is
frozen.

✅ **Settled for building** (2026-12-10): a tail is a Boss in rank. It heals the boss by casting a heal, as a Mender
does, so a Freeze, Daze or Silence on it or daylight over it stops the heal for a while.

✅ Its regeneration follows the health it is missing now, so healing it lowers it again (approved 2026-12-11).

#### Yeti

✅ Built and played (2026-12-10); its freezes are longer since, not yet played.

✅ Each breath freezes the tower that hurt it most since the last one: for 6 s it neither moves nor acts. It
freezes one tower at first and one more for each quarter of health lost, up to four.

- ✅ **A visible breath** (2026-12-10): it winds up for 1 s, frost creeping over the ground toward the towers it has
  picked.
- ✅ **Nothing takes the breath from it** (2026-12-11): it is immune to Silence, and a Daze only delays a breath.
- ✅ **Whiteout, its ultimate** (2026-12-10): as the last phase begins, a blizzard freezes every tower near it for 5 s.

#### Magma

✅ Built and played (2026-12-10); its looks, made again since, are the threshold for every boss.

✅ Its crust has three states: warm, 900 armor and magic resist and 95 resilience; chilled, 450 and 50; frozen, 0 and 5.
Cold is what opens it, to crits most of all.

- **II**, at half health: it erupts, which takes any chill and freeze off it and Dazes it for 9 s.

#### Golem

✅ It splits 1, 2, 4, 8: a piece splits when its own health runs out, into two with half of its health each (2026-12-11, 75% before: so each size
is a quarter of the fight), and every piece has to be killed. When one of the two breaks, the other gets a shield at once, however soon it breaks itself (2026-12-11:
the exception for one blow that breaks both is gone). Its pieces are Bosses in rank, with every rule of a Boss (2026-12-10). A leaked piece
of the first three sizes loses the level; each of the smallest eight costs one life.

✅ **It starts at its strongest and loses defences with each split; each size comes down with a burst** (2026-12-11, the
other way round before):

| Size | Armor | Its defences | As each piece is born |
|---|---|---|---|
| Whole | 100 | immunity to Daze, Stone Skin (8% at 2/3 and 1/3 health), Rime (4%) | |
| Halves | 75 | Stone Skin, Rime | a shield of 20% of its health, until broken |
| Quarters | 50 | Stone Skin | Sprint for 4 s, from where it lands |
| Eighths | 25 | none | heals 2% a second for 8 s, from where it lands |

Every size has 40 resilience, and Kinstone: the shield above. Stone Ward is gone from the boss.

✅ **The first split and the kill alone stop the game** (2026-12-11): the standstill as the last piece dies is 3.6 s. The
splits between are a short burst; the board darkens by size at once, without a wave.

✅ **The pieces land far apart** (2026-12-11): the halves 4.8 cells along the lane, the quarters 2.8, the eighths 1.6.
Where the path runs out on one side, the other piece is thrown the further; the one ahead never more than half the way
to the exit.

The whole fight is 4 times the starting health.

✅ **It is one boss in fifteen bodies** (2026-12-10): its bounty and score are paid once, when its last piece falls.

✅ **The split is the spectacle of its phase's pause** (2026-12-10): up to the break the piece still stands whole, light
running into the cracks along which it will part, its stone shaking loose; at the break it bursts, the two halves are
thrown apart along the lane to where they land, dust rolls out with the dark, and rubble rains down. Every later split is a short burst alone.

✅ **The land is fixed to the board** (2026-12-11): its hills stand where they are, rise as a body comes and sink as it
leaves; none slides along. In the first split's pause the whole board heaves up, falls, and a chasm tears across it. In
the kill's pause the cairns' stones fly together into the mountain again, it wakes, bursts, and a wood springs up over
the land; the cairns' lamps rise and draw the mountain in stars.

#### Skirmisher

✅ The boss farms agility, and managing it is the fight. It has its Champion's stats (95 agility, 60 spirit) and none of
its Vanish, Skittish and Sidestep. Nothing caps its agility.

| It gains | It loses |
|---|---|
| 5 for each cell it walks | 10 for a crit, at most once every 2 s |
| 100 for En Garde: every 8 s it stands still to cast for 0.75 s; freeze or Daze breaks it | what the game takes already: 25 a stack of Expose, all of it while frozen or Dazed |
| 1 for each point of spirit it has | 1 for each point of spirit below zero: Sicken, Dead Zone |

- **I:** nothing more.
- **II, Speed:** +1% speed for every 4 agility. As the phase begins it gains, once, a shield of 4 for each point of
  agility; the 4 waits for the boss's health.
- **III, The Cut:** as the phase begins it disables the towers that hurt it most for 8 s, one for each 100 agility it
  has, up to five. They go unlit on the black board.

✅ **Held as a phase begins, it waits** (2026-12-11): the shield and the Cut come once it is free.

An estimate of its agility on the Amber Hive (0.8 cells a second, dying at 80% of the path):

| The defence | At II | At III | At the end | Dodge at III |
|---|---|---|---|---|
| does nothing about it | 450 | 740 | 940 | 88% |
| crits it every 2 s, breaks half its casts | 220 | 340 | 470 | 77% |
| crits it every 2 s, breaks every cast | 120 | 115 | 110 | 54% |

Only aimed hits can be dodged, as today, and never a guaranteed crit. A slow takes no agility from it, since it gains by
the cell.

#### Templar

✅ The boss has the feeling of a paladin. Its type stays the Templar.

**The player's debuffs feed its faith.** Six candles burn round it, one lit for each *different* debuff on it: ten
stacks of Sunder are one candle. Only what weakens it counts (Sunder, Unravel, Crack, Singe, Scorch, Sicken, Toll,
Vulnerable, Expose, Priority, Wither, Dead Zone) and the hexes (Doom, Blight, Backlash), not burns, slows, freezes or
Reveal. At most one candle lights every 2 s, and one goes out when its debuff ends, so five kinds are always safe. It
has 120 armor and 200 magic resist, 10 insulation in place of its Champion's 25, so small magic hits count, no
regeneration, and stays immune to Daze. Its Champion's Bulwark, Dispel and Martyr go.

- **I, Absolution:** when the sixth candle lights, it lifts every debuff and heals 4%. The candles stay out for 6 s.
- **II, Divine Shield:** Absolution also raises a shield against all damage, and no debuff lands while it holds. Once it
  breaks, the candles start again.
- **III, Martyr:** it throws off its armor and magic resist and walks twice as fast: a last race. At 20% health (2026-12-11, 10% before) it
  kneels for 3 s, once, then heals to a third. Nothing breaks, shortens or lengthens the kneel. Killed while it kneels, it is over. The candles and the Divine Shield are
  over in this phase, and every debuff lands.

Its candles and its shield are the brightest thing on the darkening board.

✅ **The candles are measured before any change** (2026-12-11): how many different debuffs strong defences have on it.

Measured that day on the best players' last rounds, the whole bank spent in 120 ways drawn by lot and the Vigil's
health set so that the best of them kills it 80% of the way:

| | Amber Hive | Iron Crossing |
|---|---|---|
| Kinds on it at once, at most, over the 30 strongest | 7 to 10 | 5 to 10 |
| Of those 30, set off Absolution | 30 | 28 |
| Absolutions in a fight | 4 to 10, and 5 in the strongest | 0 to 5, and at most 2 in the four strongest |
| Healed by them, of its full health | 24 to 56% | 0 to 29% |

So most late defences light six, and the strongest do so least: on Iron Crossing two of the four that killed it soonest
never did. All five defences tried could avoid it by going without one or two kinds of tower, or one node, and then
killed it as soon or sooner, the money left unspent. Not measured: whether a player sees that.

### The Monolith, played (2026-12-10)

- ✅ It walks the Rift's top lane, back into the tear. Its health stays: the fight is the strategy's to win.
- ✅ Last Stand lasts until death.
- ✅ Its Adaptation is 100; 150 was weighed, and waits for the next playtest. If the fight can't be won with a good
  plan, the second Stone Skin shrinks first.
- ✅ The turn into a phase is fluent. It pauses the game once a fight, as the last phase begins (the Golem at its first
  split and its end); the turns before keep their burst and darkening while play goes on.

### The finales (2026-12-11)

✅ The bosses that belong to one level come after the thirteen, the Minotaur first. "The finales lifted", below,
overrides this section where they differ. Three rules:

1. **Decided at places the player can point to** before the round starts, never at a health mark wherever it stands.
2. **The level speaks first and last,** in its own motif: a sign from round one, and something left changed after the kill.
3. **The level's own lesson at full size,** with its own enemies. What would work on another map unchanged isn't good enough.

- **The Minotaur:** the Labyrinth's walls are drawn, with cracks from round one at the ends of three straights beside the
  den (east along row 2, south down column 6, west along row 6; the entrance's, which would skip 44 cells, is left out,
  and so is column 2's, which would skip the first one's straight). It charges **every cracked wall still standing that it
  comes to**, at a run, a line showing where it will break through; each Bloodlust, at two thirds and one third health,
  makes the run faster and the stop harder. Enough damage or a Daze on that straight staggers it; otherwise it goes
  through and skips a loop. The second hole skips the third's straight, so two shortcuts are the most there can be.
  - **It comes first in its round,** so the rest of the round takes its holes.
  - **It loses its old sprints and its heal:** the charge is the one thing it does. Its shield, its bellow and its speed
    as it is hurt stay.
- **Talos** keeps its fight: one glowing vein from neck to ankle, the nail showing when its shell breaks. It lies where it
  fell, and the Minotaur steps over it. ✅ The board is dark until its first shell breaks, and not again for the next ones
  (2026-12-11). **Its fall brings down the cracked wall nearest to it,** so where the player kills it decides which.
- **The holes stay open,** Talos's and the Minotaur's: what enters the maze after that takes the shortcut. With five lives
  it needs balancing.
- **The Iron Colossus** stops astride its lane where the rush lane cuts it, at the second and third crossings: the furnace
  door opens, the core is bare, it calls rush enemies, and what runs through comes out plated. Damage to the bare core
  carries into the Molten Core, ✅ which comes out with at least a quarter of its health, shown as a notch (2026-12-11).
  Once emptied the shell bursts at the next crossing, so breaking it early leaves a longer way to kill the core in. The
  cold shell stays there.
  - ✅ **Each body pays** (2026-12-12): the towers always emptied the shell, so its giving way is its kill, with its
    bounty, its score and the towers' XP; the Molten Core pays and scores its own.
  - ✅ **The door can't be shut** (2026-12-12): a stop comes with the place, not as a cast, and runs its whole stand
    whatever freezes or silences the Colossus. A Silence only keeps it from plating those who run past while it lasts.
- **The Warden** ✅ (2026-12-12; a designer's redesign, overturning "leaves an egg, the first breakable too" and "keeps
  three rules"; her seals at health marks are the accepted exception to the first rule above) is one boss in five
  phases: the Guard, Sealed, the Reborn, Sealed, the Frenzy. She calls Drones and hardens for every other enemy on the
  board, up to ten (2026-12-12); at half her health and at 19%
  she *seals herself* in amber for 10 s instead of leaving an egg. Sealed she neither moves nor acts and grows back 6% of
  her full health, and each Brood Nurse within about two cells of her (one on the neighbouring stretch included) feeds
  her 4% at once, four at most a seal, so all four Nurses of her round count (2026-12-12): the feed is a heal on her own bar, seen at once. Both shells break: once she has
  lost 6% of her full health in one, it gives her nothing more, but she lies there bare to the end of the 10 s. Out of
  the second seal she runs in a frenzy: twice as fast, 75 armor and magic resist less, past every slow and stop, calling
  no more. Where she seals is where the player's damage takes her, so the stretches of the coil that run side by side
  matter. The comb round her fills with amber as its clock; after each seal it stays as dark husks.
- **The Keeper** keeps its Rewind and what breaks it. While it casts, the arrows of all lanes run backwards and a ghost
  shows the health it will go back to. At the kill everything turns to sand.
  - ✅ **Time goes back for everyone, in one tick** (2026-12-11): every other enemy goes back to where it was 3 s ago and
    to the health it had, and what was killed since rises from sand, unpaid, keeping its affixes and rank. ✅ The Keeper
    stays where it is: only its health comes back (2026-12-12).
    No other boss is turned back. What is in the air flies on; towers, money and effects are not turned back
    (`docs/GAMEPLAY.md`, "Time turned back").
  - ✅ **The game stands still for its first Rewind of the fight only** (2026-12-11), shown slowly; the later ones play
    in motion with the same look, short. ✅ Every 10 s; a broken cast brings no standstill (2026-12-12).
  - **Its phases** (2026-12-11) begin at half and at a third of its health; at the third the glass turns. No special Rewind
    at 15%.
  - **The glass is turned over,** once, as the last third begins: every lane runs the other way for the rest of the fight.
    What is on the board turns about, and three packs of the hour's own enemies made by hand (2026-12-11) come, strongest
    first and round again, from what were the exits. The Keeper alone walks on as it did. What stands within three cells
    of its own entrance as the glass turns walks out there for no life and comes in again at the other end.
- **The twins:** 10 s for the second. ✅ The call back can't be broken, only put off: a Freeze or Silence on the survivor
  holds its count; the game stands still once, as the first falls (2026-12-11). As one falls the rain stops, an arc counts down and the crossing where it
  will rise lights up, the lanes' crossing nearest to where it fell (2026-12-11); it rises there, on its own lane.
  The kill clears the weather.
- **The Monolith:** the cracks along its lane light cell by cell as it nears the tear, and its stones stay in its mouth.

### The finales lifted (2026-12-12)

✅ The requester played every finale. The twins and the Monolith stay as they are. The other five never reached the
type bosses' mark, in their fights or their looks, and are lifted here. A designer's review checked the round; every
answer below is the requester's. Where this section and "The finales" above differ, this section holds.

**Every finale** gets a visualist's pass to the type bosses' mark (the Caldera's), not by size: lore, threat, damage
that feels good, phases and the kill.

**The Keeper of Hours**

- **Speed 0.32.** Its lane is short.
- **The regular Rewind** stays: every 10 s, 3 s back, broken by a freeze, a daze or a silence, kept to the Keeper by a
  Beacon's Daylight. **It never stops the game**, the first one included.
- **Phase 1** (down to half its health) is as today: it calls Timekeepers, and the player clears the board.
- **Past half its health it walks on**, in the next phase's look, to the next of the four places where its lane meets
  another. All four are marked on the ground from round one. From the half mark it takes half damage, hits and damage
  over time alike, and its health stops at a third until it has stood. The Swarm at half its health is gone: the
  stasis's horde replaces it.
- **At its stand, a long Rewind:** 15 s back, the game still for about 3 s while the board runs backwards. It
  gives the Keeper only its health, never its place, and never above the mark of the phase it reached.
- **Phase 2 is a stasis** from half its health to a third. It stands, takes half damage, and keeps casting its regular
  Rewinds, which pull its horde back on the short lane. **The horde comes with the phase, never as a cast:** a freeze, a
  daze or a silence can't stop it, and it grows with each wave, so a defence that can't break the stasis loses it in
  the end. A Timekeeper beside the standing Keeper turns the Keeper's health back too: a kill target with a payoff.
- **At a third, the second long Rewind:** 15 s back, the game still for about 5 s, full of looks: every body slides back
  along its trail into the glass, the killed rise from sand on the way, and the glass tips. The glass turns, and the
  horde pours out the other way.
- **Phase 3:** it walks again, the lanes turned, and calls its packs from what were the exits, as today.
- **Neither long Rewind is a cast.** Nothing breaks it, and Daylight doesn't keep it to the Keeper. Held as its phase
  begins, it waits until the Keeper is free.
- **At its death** what it called turns to sand. The lanes stay turned until the board is clear.
- **Its bulbs are its phase bar:** the upper bulb full while it walks, the sand falling through the stasis, the glass
  turned over in phase 3.
- **Two texts were false and are fixed:** "itself too" (it gets back only its health), and that its Timekeepers turn it
  back further (only beside it in the stasis, now).
- The engine remembers 15 s, not 10. Dead bodies must stay listed that long to rise.
- ✅ **The horde comes onto every lane of its crossroads** (2026-12-12, after the plan): each of the four places is
  where its lane crosses one other. Each wave of the horde is split evenly between the two lanes of the crossroads it
  stands on, born at the crossing on each lane and walking on down it.

**The Minotaur**

- **Its Oxhide** is a shield of 4% of its health at the start of **every charge**, 6% after the first Bloodlust and 8%
  after the second. While it holds, nothing dazes the Minotaur.
- **It can't be dazed unless it charges.** The stop by damage is gone. Break the hide, then a Daze mid-charge stops the
  charge, and holds it as long as its tenacity lets it (2026-12-16; it was a full 3 s); after that it can't be dazed again.
- **Breaking the hide makes it stumble:** the charge drops back to its walk and builds again. Damage buys time; only a
  Daze saves the wall.
- **The charge grows with time:** about its walking speed again every second, up to four times its walk. A 5-cell run
  takes about 3.6 s. Slows don't touch a charge.
- **A stopped charge** leaves that wall standing for good.
- **Each wall it breaks** stops the game for about 1 s, with a bigger break, and the impact dazes it: about 2 s
  standing, a window to punish it. The daze is its own, so it holds while the Minotaur can't otherwise be dazed.
- **A fourth crack** at the end of column 2's straight, on today's path. If play still shows too few charges, a new
  path is drawn, rendered first.
- **The charge shows on the wall:** the crack glows from the first step, brighter as the speed grows, dust falling from
  it, with a faint trace along the straight. The red line goes.
- **Its death is a look:** the walls sink away and the path's thread is left glowing. The lane stays, so the company
  walks on and every saved wall keeps its worth.

**Talos**

- **Its body is twice today's health**; its first shell is all of it and each later shell half of it, as shares, so the
  fight's total stays and boss power moves it whole.
- **Its death,** in a pause under 2 s: the nail comes out, the vein drains, and with its last move it throws its bronze
  shell over the maze onto the nearest cracked wall, which falls. It cools where it knelt; the Minotaur steps over it.
  The ichor track goes.
- **Its vein** is a seam of light under the bronze, draining from neck to ankle as its health falls. Its look is
  otherwise polished, not remade: it fits the maze between the walls.

**The Warden**

- **Its seal is one ability**, said once.
- **Four Veteran Brood Nurses attend her:** each marches from the start at its own pace until it reaches her, then
  walks at hers behind her; at most four alive, a dead one replaced. The four in her round's script go. None come in
  her frenzy. At her death her Nurses stand dazed.
- **The feed takes the seal's time:** during a seal each Nurse near her is tied to the amber by a cord and feeds its 4%
  over the seal. Killing it cuts off the rest. The 10 s have two targets: the shell and the cords.
- **The shell takes a quarter of all damage while whole.** Nothing pierces it. Broken, it leaves her bare to the end.
- **The egg's crack** is drawn again.

**The Iron Colossus**

- **It stops at all three crossings,** 8 s each.
- **Each squad has its own course; the lanes never change:** at the first crossing five Soldier runners come from the
  top of the rush lane and run down through the door; at the second, six Veterans burst from the door, three up and
  three down, plated at once; at the third, five Veterans come up from the bottom and run up through the door. Turning
  lanes stays the Keeper's.
- **Before each stop** a line of heat runs from the crossing to the exit the squad will run for, and that exit glows.
  It replaces the glyphs on the ground. The three crossings show scorched plates from round one.
- **The Molten Core** is more fiery, and it bleeds: for each seventh of its health lost it drops a swarm of three Embers
  behind it, one cell apart, 21 in all. None comes out ahead of it.

**Boss power:** every new share (the hide, the shells, the squads) scales with it; the times (a charge, a seal, a stand)
don't. Past some power a fight's answer stops working; find that ceiling when a boss is placed, as the floor in "Boss
power".

### The finales played (2026-12-13)

✅ The requester played the lifted five. The Colossus stays as it is; the Minotaur's charge and Talos's fight play well.
Where this section and those above differ, this section holds.

**Every Boss**

- ✅ **Backlash is a pool** (2026-12-13, after the review; it replaces a cap of 3% of a Boss's health on one restore it
  turned): for every enemy, rank never read, the next 400 points that would heal or shield it strike it as magic damage
  instead; spent, the hex ends. What is left of a restore past them lands, a shield thinner, a heal shorter. Tenacity
  shrinks the pool, not its time. No enemy or boss is immune to Backlash; a general immunity to hexes still keeps it out.
- **Tenacity:** the Minotaur's daze at a wall stays the one effect that ignores tenacity, being its own. No other may
  without a strong reason.
- **Marks on the ground for a boss's stands** (the Keeper's crossroads, the Colossus's crossings) appear when the boss
  arrives, not from round one.

**The Keeper of Hours**

- **Immune to Silence.** In its stasis it is immune to Freeze, Daze and Silence as well. (Its immunity to Backlash was
  dropped unbuilt, 2026-12-13: a Rewind under Backlash gives back the hex's pool less, no more.)
- **The stasis keeps 50% off** damage, hits and over time alike (75% would need about 68% of its full health dealt to
  cross that slice; Backlash, held now to its pool, was what skipped it), said once, as "takes 50% less damage". In the stasis its
  armor and magic resist rise to 100 (from 50), so it takes a quarter of each hit while it stands. It looks like a
  stasis: held, still, out of time.
- **No regular Rewinds in the stasis;** the two long Rewinds stay. Phase 3's regular Rewinds reach 6 s back, not 3,
  so phase 3 lasts longer.
- **The regular Rewind** comes every 15 s, not 10, and the game pauses while it runs (about 1.5 s), like the long ones.
- **Nothing is born and nothing is cast during a Rewind,** regular or long. Those being turned back are drawn grey and
  blurred.
- **At half its health it winds itself forward,** a cinematic of 4-5 s while the game stands still: the board freezes and
  dims, its clock face spins forward and its sand rises; it runs down its lane to the next crossroads in bright gold,
  leaving echoes behind, lands in a flash, and its stasis pane closes round it facet by facet as its sand stops
  mid-fall; only then does the board run back. Phase 2 can't be skipped by its walk.
- **At the change from phase 2 to 3** more enemies are on the board.

**The Warden**

- **Her Nurses are Elite,** not Veteran, and their feed reaches further. They feed her only in a seal, by the cords;
  outside a seal they heal and ward the brood and each other, never her.
- **Her Nurse call refills** (2026-12-13): every 5 s it brings as many Elite Nurses as it takes to have four alive, all
  born at the entrance at once; phases as before. Her Nurses walk at twice the Mender's pace (2.56, four times hers);
  the Mender and the hive's other Brood Nurses keep theirs. No haste on the seal.
- **Her Nurses fly in** (2026-12-13): the tick she seals, each living Nurse not already within feeding reach flies in a
  straight line to its place behind her, over a straight cut of the lane they share (the cut a broken wall makes), so
  its progress stays defined and targeting, leaks, Drag and Gust work as ever. It is Airborne while it flies; every
  tower can still hit it. It flies at 10 (about 6 cells a second): even one at the entrance lands within the first few
  seconds of the 10 s seal.
- **Her drone call** takes 1 s, not 1.5, and calls 2 before her first seal and 4 between her seals. None in her frenzy.
- **The Seal effect says what the shell lets through,** as the Amber Shell trait does.
- **At her death** what she called is dazed, shortened by tenacity like any daze, and her text says so plainly.

**Talos**

- **Its statue and its thrown shell** are drawn again: the statue reads as bronze kneeling, the shell as a bronze
  shell, not a brown shape and a yellow disc.

### The board's mood

The requester's: each phase lifts the mood of the whole game. Once the game has music, a phase intensifies it; until
then the board itself changes.

- ✅ **The board goes dark, to start with.** Each phase names a darkness: 0 (the level's own light), 1, 2 or 3 (black).
  Towers, enemies and lanes keep their colours; the light returns when the boss dies, after the Vigil a moment later
  (2026-12-16).
- **Edges closing in and a colour wash** were tried in renders beside it and not taken; the requester has ruled neither
  out. Claude advises against both: the first hides where enemies enter, the second fades every tower and enemy.
- ✅ **The phases belong to the boss.** Any boss may be put in any level, and every level answers its phases the same
  generic way. Only a boss that belongs to one level may be tailored to it.
- ✅ **It means one thing only,** a boss's phase: never low lives or the last round.
- ✅ **The lanes glow brighter** with each phase while the ground darkens, since board clarity's near-black ground would
  leave the dark alone too faint.
- ✅ **Two bosses at once:** the darker one's phase shows.
- ✅ **Its story:** the dark is the inside of the host's hood, closing over the board. The Relay turns it round: breaking
  its arms lets the light back in.
- ✅ **The unique level bosses get phases too,** where only the board changes for now, tailored to the level: the
  Monolith 0-2-3, darker at each Stone Skin, the Rift's cracks wider; the Minotaur at each Bloodlust; the Keeper at half
  and a third of its health; the Warden dark to light, black while she lies sealed (✅ dim, not the level's own light, in her frenzy, so the light comes back at the kill); the Colossus dark, black with faintly lit seams as the Molten Core; the twins
  black while the second must fall, dark if one is reborn; Talos dark while its first shell holds.

✅ **A boss's tooltip** in the Waves panel says in one line what its fight asks (2026-12-11).

### Still open

- **The numbers:** each boss's health at 100 is the bench's (Boss power); left open are each placement's power, each
  boss's bounty and score at 100, and which of the marks above hold up in play.
- **How the pipeline measures** the Runner's three laps and the Ghost's shuffled path: ✅ whether a defence wins is the
  game's own verdict (Boss power); how far each boss got is worked out per boss, for the report only.
- **Which existing waves** get a boss. ✅ The Ghost ends the Rift's last round; the Monolith keeps its own; the Blackout
  goes where Beacons matter.
- ✅ **No immunity to Silence for the Monolith** (2026-12-12): a Silence only delays its once-only casts.

### Setting the numbers

✅ The method (2026-12-10). It holds after the Monolith, whose one round on one level could be tuned by play alone: a type
boss may come in any level. Steps 2 to 4 are replaced by the general panel (2026-12-12, "Boss power"): it sets the health
at 100; the credit boundary is not built (`TODO.md`), and the four defences are dropped (2026-12-16).

1. Estimate each boss's health: what the defence deals in a second × the seconds the boss walks.
2. One new tool (`BossBench`): it sends the boss alone down the boss benchmark against the best defence it can find, and
   scales its health until that defence only just wins (Boss power, below). ✅ It sets each boss's health at 100, so
   that every boss is as hard as the others there; the owner's play sets each placement's power (2026-12-12; it
   replaces "it stays a report, and a boss's health is the owner's, from play", 2026-12-11, the 80% of the path it
   searched for, and the replay of every level's best player).
3. The credit boundary: the same tool searching the credits instead.
4. Four defences of one cost (all six towers, no Obelisk, aimed, area), as a diagnosis and not a gate: a boss killed
   outside 60 to 100% of the path has a mechanic that is wrong, not its health. Each boss names the one defence that
   may fail, since some are hard checks on purpose.
5. Play, for whether a loss feels fair and a phase is noticed.

### Boss power

✅ Settled with the requester (2026-12-12). A type boss may stand anywhere, and each place asks a different strength,
by its path and by what the level has paid before it. Regular enemies are tuned by rank and affixes; a boss is always a
Boss and takes no affix. So the bench makes every boss as strong as the others, and a level's narrator sets how strong
one is where it stands, in the wave script alone, never in the boss's definition.

- **One number per boss slot, its power, in percent, right after the rank word:** `boss140 walker`, `boss60 yeti`;
  `boss` alone is 100. A bracket passes it to the bosses in it, and the innermost wins. A number on any other rank, on
  an enemy with no boss (`boss140 courier`, a Champion Courier) or out of range fails the load. The level bosses take
  it too (`boss120 warden`): their 100 is their health today, from play, since they need their own level's walls,
  crossings and Nurses and are never benchmarked.
- **The player sees what it does, never the number:** the boss's health, bounty and score, as the sheet and the Waves
  panel show them today. The number is the narrator's, as a wave's spacing is.
- **100 is the bench's limit on one benchmark:** the most health with which the best general team still wins, losing no
  life, so that 100 means the same on a level of three lives as on one of five. Above 100 that team loses; a player may
  find more.
- **The boss benchmark** (2026-12-12; it replaces measuring on every level's last round): the Amber Hive's lane, an
  empty board, 800 credits to spend (1,600 since: see "The healths at 100 as set"), and one round with the boss alone. Every tower stands with every tier open, so the
  search may upgrade it fully if it needs to (2026-12-12; it replaces Tier III open, as at a level's end). ✅ 800, by the
  requester's choice (2026-12-12; it replaces 2500, about what the Hive has paid before its last round): 2500 buys some
  eleven towers with Tier III bought whole, all placed for the one boss, and that defence beat the Landslide at ten
  times its health; at 800 the first short searches put the Landslide near the 90k the requester liked, and the Long
  Winter near its 11k. Its one lane is accepted: the Haunting is measured on the stretches of one path, and the
  Blackout's dark counts only where the search builds Beacons. A level's state plays no part, so a boss's health moves
  only when the boss changes, or the search.
- ✅ **100 is a starting point set once** (the requester's, 2026-12-12; it replaces a defence searched for each boss and
  a health rewritten after every change): the bench's health at 100 is a guess the requester rounds to a clean number
  and sets by hand, so a narrator meets round healths. A boss changed later keeps its health at 100, and the narrator
  moves the power written in a script instead; 100 will drift from the bench over time, as it may.
- ✅ **The guess comes from a general panel, not a counter searched for each boss** (2026-12-12, after a design review:
  a search fitted to four seeds rewarded bosses with one answer, the Juggernaut's limit 461% against its general 78%).
  Five teams of a few kinds, each placed where its kinds cover most lane, none searched for the boss; the best of them
  sets 100, judged on twelve seeds, winning where it loses no life on at least 85%. The searched defence is kept as a
  ceiling a player who knows the boss may reach, on request.
- ✅ **The healths at 100 as set** (the requester's, 2026-12-12; they replace the healths written by hand before, and
  an 800-credit guess the requester found too low for a level's climax). `BossBench --credits 1600`, run three times on
  the seeds from 101, 201 and 301 (`--judged-from`), at commit 410d02fd; each boss's health at 100 is the mean of the
  three, rounded to two figures. 1,600 credits buys about ten upgraded towers: a strong late defence, so that a boss at
  100 is the gate a level climaxes at, and a narrator writes lower powers for earlier placements. The three runs differ
  by under 9% for every boss, most by under 3%. Not rerun after a boss changes: see the bullet before.

  | Boss | Run 101 | Run 201 | Run 301 | Set | Limit vs 800 | Limit vs 3,200 | Fades by |
  |---|---|---|---|---|---|---|---|
  | Ghost | 19,250 | 20,130 | 22,000 | 20,000 | 26–29% | 1000% | 1.0–1.2 |
  | Yeti | 25,080 | 25,080 | 23,980 | 25,000 | 21–22% | 1000% | 1.0–1.1 |
  | Templar | 26,550 | 25,470 | 26,550 | 26,000 | 39–53% | 336–351% | 1.0–1.1 |
  | Walker | 33,688 | 33,688 | 30,993 | 33,000 | 48–55% | 497–542% | 1.4–1.7 |
  | Knight | 49,355 | 47,280 | 47,280 | 48,000 | 16–19% | 322–351% | 1.0 |
  | Magma | 48,300 | 48,300 | 48,300 | 48,000 | 58% | 283–295% | 1.0 |
  | Skirmisher | 44,820 | 50,940 | 53,100 | 50,000 | 11–13% | 1000% | 1.2–1.5 |
  | Salamander | 55,440 | 53,100 | 53,100 | 54,000 | 27–30% | 1000% | 1.0–1.1 |
  | Juggernaut | 58,720 | 58,720 | 61,280 | 60,000 | 20–21% | 183–191% | 1.0 |
  | Relay | 74,556 | 68,400 | 77,850 | 74,000 | 18–21% | 703–766% | 1.1–1.2 |
  | Runner | 112,000 | 112,000 | 112,000 | 110,000 | 16% | 920–1000% | 1.0 |
  | Mender | 146,800 | 146,800 | 146,800 | 150,000 | 17–18% | 1000% | 1.1 |
  | Golem | 428,400 | 428,400 | 410,400 | 420,000 | 20–21% | 1000% | 1.1–1.2 |

  The limits are the boss's at its run's health against the panel with half and twice the purse (1000% is the cap).
  Every boss turns from beaten to unbeatable within a small step of power ("fades by" near 1), the Walker and the
  Skirmisher least so. The Juggernaut, Magma and the Templar keep most of their threat against a larger defence.
- **The owner types each health at 100 into its definition,** once rounded, and plays before it is kept (2026-12-16; it
  replaces a writer, since the healths are set once).
- **Who wins is the game's own verdict.** Whatever leaks, the boss or its company (an eighth of the Landslide, a Walker
  of the stream), a life lost is a loss; no boss is measured by rules of its own. How far each boss
  got (laps, stretches, pieces) is worked out per boss, for the report only.
- **The power scales the boss's health, and with it all that is a share of it:** the Knights of the Order, shields,
  heals, tails, Shades, squads, the Landslide's pieces. Times do not scale: at every power the fight lasts about as
  long.
- **The Walker's stream climbs the ladder with it:** its top rank is the one whose health, by the ladder's own steps,
  is nearest the power's share of an Elite's: Elite at 100, Champion from about 175 (2026-12-16; it said 150, before the
  Champion's health was set), Veteran below. Every Walker of it is
  that rank in full, so its badge stays true (Q2).
- **Bounty and score grow with the square root of the power,** as a rank's bounty grows with its health: `boss400`
  pays and scores twice what `boss` does. At 100 each boss keeps the bounty and score it has today.
- **The lane's length is not scaled for.** How long a boss stands in range follows the towers, not the lane; the
  bench's measure of each place carries it.
- **Two measures:** the benchmark, once per boss, which levels the bosses with each other; and a placement, run only for the level being tuned, the boss in its round as
  written, with its company, the other lanes and the level's state at that round, which gives the credits paid before
  it, the lives lost and the power at which that defence only just wins: the power the narrator reads.
- **A boss is levelled again only when its mechanics change, or the search does,** and the levels that send it are
  measured again after: its health moves every script that places it.
- **Anchors:** the Yeti (11k), the Magma (15k) and the Juggernaut (16k) were measured at 80% of the path, medians of
  four levels, and played and liked. The Landslide's 90k is not measured since it was redesigned (2026-12-11); the
  requester played it on the Amber Hive's last round and likes its strength. The bench's limit is expected near it,
  and is 100 whatever it says.

✅ **Built first:** the number and what it scales, the benchmark with its search, and every type boss's health at 100
set from it. Bosses go into levels after the owner has played them.

Left for later, by the requester's word:

- **A floor,** once bosses are placed: below some power a fight is no longer itself: a breath that freezes four towers
  of a defence of six, candles never lit, a Cut that darkens the whole defence, the Juggernaut's plating against small
  hits. Its test is chosen with real placements in hand; no load will refuse a power below it, since it moves with
  every tower retune.
- **The Untouchable's agility** grows by the cell, so a long lane makes it harder in a way its health does not carry.
  It stays by the cell, and is looked at again when it is placed on a lane much longer or shorter than the Hive's.

### Kept and dropped

✅ A boss has its Champion's stats unless its entry says otherwise.

| Boss | Keeps of its Champion | Drops |
|---|---|---|
| Walker | its stats but armor and magic resist | adaptive armor |
| Knight | immunity to Daze | Squires, Brace, adaptive armor, its ward mines |
| Runner | Sure-footed, its resilience (no crits) | its speed and agility when hurt, Second Wind, Trailblazer, its heal when left alone |
| Ghost | Airborne, immunity to Freeze | its fades, Wail, shroud, Ectoplasm, adaptive armor |
| Mender | its stats but tenacity (20) | healing its wave; its own Cleanse, Recover and Last Rites; adaptive armor |
| Relay | its 100 insulation | its calls, Frozen signal among them |
| Juggernaut | Unstoppable, its plating | immunity to Daze, its blinding burst at death, its Champion's Bulwarks |
| Salamander | immunity to Burn, its adaptive hide (on purpose), Torpor | its regrowth, Shed skin, Molt |
| Yeti | immunity to Freeze and Chill, its jamming cold | Hunker |
| Magma | immunity to Burn and Soulfire | its armor, magic resist and resilience (the crust has its own), its pools, Last stand |
| Golem | nothing but what its sizes give | the rest |
| Skirmisher | its stats | Vanish, Skittish, Sidestep, the one-time En Garde |
| Templar | immunity to Daze | Bulwark, Dispel, Martyr, regeneration |

### Titles and lines

✅ Each boss is its type and a title: Walker, **the Pilgrimage**; Knight, **the Grandmaster**; Runner, **the Last Lap**;
Ghost, **the Haunting**; Mender, **the Immaculate**; Relay, **the Blackout**; Juggernaut, **the Citadel**; Salamander,
**the Regrowth**; Yeti, **the Long Winter**; Magma, **the Caldera**; Golem, **the Landslide**; Skirmisher, **the
Untouchable**; Templar, **the Vigil**.

✅ Each level says why its own creatures march with the host:

- **The Amber Hive:** The host walks the honey lane wearing the hive's own scent, so the brood guards it as it guards
  its queen.
- **The Labyrinth:** The host opened the door at the maze's heart, and what was shut in there follows whoever let it
  out.
- **The Last Hour:** The host has promised the Keeper the hours of every place it takes, so the glass and the sand march
  to collect.
- **The Storm Ridge:** The storm does not serve the host; it gathers over it, as weather gathers over anything that
  large and that dark.
- **The Rift:** The Rift's creatures are what earlier crossings left behind: echoes, heralds, and a stone that has made
  the walk before.
- **Iron Crossing:** The Colossus was built to hold this crossing; the host relit its furnace and turned it round.
