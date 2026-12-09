# Feature Request: Champion Rank and Type Bosses

**Status:** Part 1 (the Champion rank) is implemented: its rules, rank marks, every Champion's ability, the review of
every enemy and the fitted Champion health and bounty. Its balance run is done and accepted. The branch merges once Part 2 is
done. Part 2 (type bosses) holds its decisions, the
list of thirteen bosses and a first set of raw ideas; every boss is designed in this feature together with the user,
one type at a time.

## Summary

Today's top rank, Boss, is only the top of the stat curve: a Boss Knight is a bigger Knight. This feature splits it. A
new rank, **Champion**, takes the curve's top step between Elite and Boss, half again as strong as today's Boss.
**Boss** becomes an event: one hand-tuned boss per enemy type, off the curve, strong enough to test a finished late-game
defence alone, with a unique ultimate ability and a look of its own.

## Where we are

- ✅ Seven review rounds settled every Part 1 rule, each enemy's top rank, and the rank marks.
- ✅ The 2026-12-09 session answered O1-O6 (Decisions made).
- ✅ The Champion ability list (O1) is settled (Champion abilities).
- ✅ The enemy review (E1-E8) is settled: the freeze meter shown per rank, Champion tenacity and traits, On freeze.
- ✅ Part 1 is implemented (2026-12-09); "Part 1 acceptance" holds what was measured and what was not.
- ✅ The balance run is accepted (2026-12-09, "Part 1 acceptance"): nothing in Part 1 holds up the merge.
- ❔ **Next, and before merging:** refine the boss ideas (Part 2) together, type by type, each with its measurable target.

## Current state (what exists today)

- **Five ranks**, in order: Grunt, Soldier, Veteran, Elite, Boss. The Walker's health climbs a curve that bends up to
  32 times the Grunt's at Boss; bounty grows with the square root of health. A kill scores its bounty times the rank's
  score multiplier (3.0 at Boss), so a kill that pays nothing scores nothing. Each rank also sets how fast walking wins
  back frozen time.
- **Every enemy defines all five ranks** (`docs/GAMEPLAY.md` → Rank). A ladder grown from a curve always reaches Boss;
  a ladder written rank by rank may stop short, and a wave asking for a higher rank then gets the highest written
  definition while the mob still carries, and shows the badge of, the rank asked for. This feature fixes that.
- **Boss-rank additions today** are ability steps on top of Elite: the Knight calls Squires, the Runner calls
  spawnlings once hurt, the Ghost fades out, the Mender's death blast becomes a big heal, the Raincloud bursts into
  twelve strong Raindrops, and others. `docs/CONTENT.md` lists them per enemy.
- **Unique enemies** (the Warden chain, the Monolith, Talos, the Minotaur, the Iron Colossus and Molten Core, the Keeper
  of Hours, the Thunder and the Lightning) exist only at Boss rank. They already cost every life when they leak, a wave
  script already refuses an affix on them, and a rank keyword other than `boss` before one fails the load. Most of them
  pay a bounty (40 to 80); only the Minotaur pays none.
- **Wave scripts** take `grunt`, `soldier`, `veteran`, `elite`, `boss` (`docs/WAVE-SCRIPTS.md`). The built-in levels
  use `elite` often and `boss` on an ordinary enemy type rarely.
- **Affixes climb with rank** to their "at Boss" value (Grunt 25%, Soldier 40%, Veteran 60%, Elite 80%, Boss 100% of
  the tier); aura affixes hold a value per rank. A new rank needs a step in every such table.
- **Towers that read rank:** the Sniper's Executioner spares Elite and above (it executes Grunt to Veteran only); its
  Headhunter is likelier to crit, and its hunted-first targeting aims first at, Elite and above.
- **Balance pipeline:** `EnemyPowerReport` weighs every enemy at every rank against the Walker of that rank, with
  per-rank group sizes and hit growth; a Boss-rank or unique enemy is reported as an estimate, not judged.
- **Look:** the rank shows as a badge over the enemy's head, about 10 px tall at 1x: one chevron (Soldier), two
  chevrons (Veteran), a star (Elite), a crown with a red jewel (Boss), all in gold. Affix pips sit beside it as round
  beads. The dev spawn panel offers every rank.

## What this feature adds

### Part 1: the Champion rank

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

### Part 2: type bosses (designed later, one type at a time)

- **One boss per enemy type** that has a Boss rank, at the `boss` keyword (`boss knight`).
- **Hand-tuned, off the curve:** health and stats are set per boss to tank a finished late-game defence alone, not
  read from the curve.
- **A unique ultimate ability per boss**, one or more, and traits as well.
- **Unique visuals per boss**, part of this feature. If a later art direction changes the enemies' look, the bosses are
  reworked with it.
- **Each boss has its own measurable target**, set together with the user when that boss is designed.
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
board is a known cost. The appendix keeps the record of how the marks were chosen.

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

- Every per-rank table (affix ladders, aura values, score multiplier, the balance report's group sizes
  and hit growth) needs a Champion entry, and its Boss entry may mean something different once Boss is off the curve.
- The single-target ceiling (the Sniper) is the natural answer to a lone giant: a boss tuned only against it turns
  every boss wave into a Sniper check.
- Each Champion ability and each boss ultimate is a mechanic: code with its own test, not content.
- Rank shows in the body too, not only the badge: a soldier's figure gains pieces from Veteran on; the pieces and the
  host's gold that belong to today's Boss move to Champion (O6).
- Some built-in waves ask for an enemy at a rank the top-rank table takes away: Elite Mites (`elite swarm 12 mite`
  on a Boss Runner's round, and Elite brackets round `swarm 12 mite` or `swarm 12 sandling`). Under Q2 they spawn as
  Veterans in full: weaker, and paying less; accepted (O2).
- The unique level bosses are Boss rank, so the Headhunter's crit and its hunted-first aim no longer reach them;
  their levels were balanced with both, and are played again once Part 1 is built (O3).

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
| Knight | Adaptive armor; calls three unpaid, armored Squires every three seconds | Keeps it. The boss's five Champion Knights build on it |
| Runner | Drops its haste ground; crit immune; calls three Frenzy Spawnlings once below half health; heals when left alone | **Trailblazer** in place of the Spawnlings: once below half health, the ground it runs over turns to haste ground behind it until the wave is over. It keeps the heal and crit immunity |
| Ghost | Fades out for 3 s of every 10 | Keeps it, and adds **Wail**: each time it fades back in, it blinds the towers near it for a moment |
| Mender | Its death blast is a far larger heal, without the shield | Keeps it, and adds **Cleanse**: every 3 s it casts on the move for 1 s and lifts one stack of its strongest debuff (Debuff order); nothing happens if it has none. The boss's cleanse lifts a whole stack and heals it to full once it is clean |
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

**Champion health** is fitted, on the tree before any Champion ability, to the weight its type's Boss had against the
Walker (`EnemyPowerReport --fit`), so against the Walker Champion (3600, 1.5 times the old Boss Walker) each Champion
is half again its old Boss, its ability on top. The supports the fit cannot read (the Timekeeper, the Gale) and the
Raincloud, which fits within a few percent, keep their raised Boss health. Bounty follows the square root of health
from the Boss's. The Walker Champion also has 40 tenacity, so a Champion's multiple reads about a tenth under its old
Boss's row while it is still half again as strong: measured against a Walker Champion without that tenacity, the
Knight is 3.10 (Boss 2.93), the Mender 7.41 (7.15), the Courier 6.71 (6.64), the Magma 4.48 (4.52).

**En garde** had to change: a 2.5 s stance left the Skirmisher Champion at 2.58 Walkers, weaker than with no En
garde (3.41); at 0.75 s it is 3.20 (target 3.14) and the Mirage 3.81 (3.60).

**Champions far over their old Boss** by their ability: the Glass Sentinel (19.0 against 6.88, Tempered), the Templar
(6.31 against 3.17), the Runner (4.90 against 2.11, Trailblazer) and the Bronze Bull (6.38 against 2.95). The Runner
was played and held; the others are in no built-in wave.

**Breaches:** only the Sandling and the Raindrop, minions under the Walker as before the rank, and the Golem Champion
(0.70), which is the report weighing it as a pure support (`TODO.md`).

**Boss scores** are provisional, for the owner to confirm: the Keeper 150, Talos 180, the Minotaur and the Monolith
240, the Iron Colossus and Molten Core 120, the Thunder and the Lightning 120 (reborn 0), the Warden 300 and its eggs
30, each twice that where it enters and once at the exit.

**Rules made plainer after acceptance:** a level's last round pays no credits by the level build's rule instead of a
pay share each level wrote on its last wave; a Boss pays its bounty again (above, "Bosses cost every life"), so the
towers earn XP in a boss fight as before the rank; and every ability that answers a repeated event (a dodge, a crit, a
Freeze, an effect ending, a kin falling) rests after it fires: as long as what it gives lasts, half a second after a
shield, a second after a summons or a zone, and not at all for the Glass Sentinel's Brittle, which helps the player.

**The balance run** (2026-12-09, on a calm machine) found no regression. The play check reads as before the rank: the
best effort clears Iron Crossing, The Amber Hive, Storm Ridge and The Last Hour with no leak, both Champion rounds
among them (The Amber Hive's Mortar-only player leaks 2 of 5 lives); Rift fails from round 8 and the Labyrinth from
round 1. Tower power at every stage moved by at most 9% from the sheets before the rank, the Beacon aside. The
report's 26 role breaches are accepted as tower debt for the tower retunes; no price was written. The Amber Hive
random-play test takes 1.5 s. The Champion Glass Sentinel, Templar and Bronze Bull are in no built-in wave, so they
stay unplayed (`TODO.md`).

## Part 2: type bosses

Thirteen bosses, each designed with the user and added here one at a time: its name, look, ultimate ability and
traits, and its measurable target.

| Type | Boss | Status |
|---|---|---|
| Walker | | ❔ to design |
| Knight | | ❔ to design |
| Runner | | ❔ to design |
| Ghost | | ❔ to design |
| Mender | | ❔ to design |
| Relay | | ❔ to design |
| Juggernaut | | ❔ to design |
| Salamander | | ❔ to design |
| Yeti | | ❔ to design |
| Magma | | ❔ to design |
| Golem | | ❔ to design |
| Skirmisher | | ❔ to design |
| Templar | | ❔ to design |

### Ideas, raw (2026-12-08)

Nothing here is decided. The requester's ideas come first, as given, with notes on what exists and what each touches;
Claude's ideas follow, to be refined together, kept or dropped.

**The requester's ideas**

- **Yeti: freezes towers.** Like the jam, but a frozen tower is frozen in place: it cannot move and does nothing.
  - *Notes:* nothing freezes a tower today; the Jammed debuff slows attacks and shortens range, and the Juggernaut
    blinds towers when it dies. "Cannot move" reaches the towers that turn and the Mortar Strider, which walks. Open:
    which towers it reaches and how long, and whether the Beacon's Lit, which already eases jam and blinding, thaws it.
- **Golem: splits.** Into two halves at a health threshold, each half into two again at the next, and again.
  - *Notes:* the Golem already splits, once, at death: from Veteran it breaks into two Golemites with its defences and
    little health. A split at thresholds that repeats (one, two, four, eight) is new. Open: how health divides, and
    whether every piece keeps the Boss's rule that a leak loses the level.
- **Knight: leaves and returns.** Every few seconds it disappears and five Champion Knights spawn in its place; once
  the last of them is killed, it reappears where that one fell.
  - *Notes:* its Champion already calls Squires who pay no bounty; the five Champions presumably pay none either, or the
    boss can be farmed. Where it reappears is where the last Knight died, so the player chooses it by which Knight
    falls last.
- **Ghost: walks the path in segments.** The path is cut into segments; at the end of each, it vanishes and
  reappears, invisible again, at the start of another segment picked by a deterministic random; the path's last segment
  is always its last.
  - *Notes:* the Ghost already turns invisible when first hit and, as a Champion (today's Boss), fades out for 3 s of
    every 10. A deterministic pick keeps a round replayable and the shared random's order fixed. Open: whether a jump
    can carry it backwards along the path, which the defence would welcome.
- **Mender (the requester's priest): cleanses itself while it walks.** It casts a 1 s spell over and over; each finished
  cast removes one whole debuff stack from it, and with no debuff left it heals to full. Its Champion has a weaker
  Cleanse (Champion abilities).
  - *Notes:* the Mender, the healer in a hood with a cross lantern (settled 2026-12-09). Casts already have wind-ups, so
    the counters exist: a Silence or a Daze breaks a cast. The defence must keep debuffs on it or burst it down between
    casts.

**Claude's ideas**

- **Walker, the Pilgrim's burden.** Every Walker that has died this level added to its pack: it walks in with health
  and armor grown by the level's dead, the purest stat test and one the player feeds. Or: it sets its pack down on the
  path as a shrine; while the shrine stands it takes no damage, so the defence must split its fire.
- **Runner, the slipstream.** Every enemy within a few cells behind it walks at its speed, so it drags the wave with it.
  Or a relay: each time it drops below a threshold it hands a baton to the enemy furthest ahead and swaps places with
  it.
- **Relay, the call to arms.** At each threshold it calls the first group of the next round early, onto the board
  now. Or it turns the towers' targeting: every few seconds the towers in its signal aim at the last enemy instead of
  the first.
- **Juggernaut, the siege front.** Its plate faces forward: hits from towers it has already passed land in full, hits
  from ahead are blunted, so where towers stand matters. Or it rams the first tower beside its path and knocks it out
  for the rest of the wave.
- **Salamander, the dropped tail.** Hit hard, it drops its tail, a separate enemy that regrows into a full Salamander
  unless killed in time, while the body regenerates. Or its regeneration grows with the damage it took in the last few
  seconds, so it must be burst, not worn down.
- **Magma, the thermal shock.** Only damage dealt while it is cooled (chilled or frozen; it is not immune as a Boss)
  goes through its crust; between colds it erupts and lays healing lava ahead of the wave. The one boss that asks for
  frost first.
- **Skirmisher, the duel.** It challenges the tower that hurt it most and for a few seconds takes damage from that
  tower alone, then challenges the next. Or a feint: it splits into three, only one real; a decoy vanishes when hit.
- **Templar, the aegis.** Every hit on an ally near it lands on its own shield instead; the wave walks safe until the
  shield breaks, then it raises it again. Or it consecrates the ground it stands on: towers whose range covers that
  ground deal only one damage type there.
- **Mender, beside the cleanse.** Resurrection: it raises the last few enemies that died near it, once per
  threshold.

**Across every boss**

- An arrival: when a boss enters, the board dims a moment and the host's eyes open over its path.
- Phases with a visible mark on its health bar at each threshold, so the player sees when the next trick comes.
- A boss adapts to the defence: what kills it slowest this level it learns to resist next time it appears.
- Two bosses on the board at once strengthen each other, as the twins do; a later level of all of them has to allow
  for it.
- A trophy instead of a bounty: a boss pays nothing, but its kill leaves a one-time gift (a free node, a refund),
  something the player remembers.

## Appendix: how the rank marks were chosen

### Round three: a new Champion badge

![The current Elite and Boss badges against Champion candidates, at 1x, 2x, large, and at 1x beside three affix pips](champion-rank-and-type-bosses-art/champion-badges.png)

Rendered with the game's own badge painting for the current ranks; the candidates use the same metal, shading and
edge. The 1x columns are the real 10 px badge, enlarged with its pixels kept; the last one sets it beside three affix
pips, as it stands over an enemy.

What a Champion badge must not look like at 1x: the crown (wider than tall, points up, gold with a red dot), the star,
a chevron, or a round affix pip.

| | Candidate | At 1x |
|---|---|---|
| A | Two stars | Two small stars blur into two blobs |
| B | Star over a chevron | Borrows the Soldier's and Veteran's chevron |
| C | Winged star | ❌ Dropped: a wide gold shape with three raised points, the crown's outline without its jewel |
| D | Star on a medal | A round coin: an affix pip |
| E | Crossed swords | Thin blades, mostly edge: a dark X with no mass |
| F | Shield, ruby star | Solid; an outline unlike the crown's; but gold with a red dot, as the crown is |
| F2 | Shield, bronze star | Solid; an outline unlike the crown's; the star reads as a recessed emblem |
| F3 | Shield, silver star | Solid; the silver star is the brightest spot and pulls the eye off the shield |
| I | Laurel wreath | Falls apart into separate leaves |
| J | Ruby | Distinct, but leaves the gold metal every rank shares |

The render holds C, F, F2 and F3 against the current Elite and Boss; the others were drawn and dropped on the way.

### Round four: the crown goes to Champion, the Boss gets a mark of its own

![The Elite star and the crown, now Champion's, against four Boss marks drawn from the host's face](champion-rank-and-type-bosses-art/boss-marks.png)

Champion keeps today's Boss numbers, so handing it today's crown keeps what the player learned true: the crown is still
the top of the curve. The Boss leaves the curve, so its mark may leave the gold ladder too. The enemies are the host:
its soldiers all wear the host's one face, two warm eyes glowing in the dark of a hood. A Boss is where the host itself
takes the field, so its mark is that face.

| | Boss mark | At 1x |
|---|---|---|
| H1 | Gold hood, dark opening, the eyes | Busy: the opening and the eyes blur together |
| H2 | Dark hood with a gold rim, the eyes | A pointed arch no other mark has, and the one dark mark among gold ones; the eyes show from 2x |
| H3 | Gold visor with an eye slit | A gold blob |
| H4 | The eyes alone, glowing | Two light dots: affix pips |

### Round five: the skull

![The star, the crown, two skulls and the host's hood, at 1x, 2x, large and beside affix pips](champion-rank-and-type-bosses-art/skull-vs-hood.png)

The Boss badge was a silver skull when ranks first shipped; the effects revamp made it the crown (R47, approved
2026-12-01). Where skulls stand in the game today:

- **The Waves panel** draws every round as a skull, its rank worn on top: a plain skull, a helmet (Veteran), horns
  (Elite), a crown (Boss), horns and a small crown (unique). There a skull means "a round", not "a boss".
- **On the board**, bones mean "struck through": a shocked enemy flashes its skeleton, skull and all. The revamp took
  the skull off the Doom hex for that clash (R51).
- **At 1x** the skull reads best of every mark drawn: the palest, with its sockets still visible. The silver one sits
  close to a grey affix pip; the bone one does not.

**B1 as it stood in round five:** the crown goes to Champion in both options.
- ⭐ A: H2, the host's dark hood with a gold rim and its two eyes, for the Boss. It is the game's own lore and the one
  dark mark among gold ones, so it says "off the ladder". It is less instantly understood than a skull and weaker at
  1x, where it reads by its outline; the Boss's own body carries the rest.
- B: S1, the bone skull. Understood at once by anyone, and the clearest at 1x; but it is a second meaning for the
  skull beside the panel's "a round" and the shock's "struck through", the clash that already cost the Doom hex its
  skull.

### The round skulls (B2)

![Each round skull of the Waves panel above the board badge of the same rank](champion-rank-and-type-bosses-art/round-marks.png)

The Waves panel and the board say a round's rank in two languages. The effects revamp repainted the board's badges and
left the panel's pictograms out of its scope, so nothing has matched them since:

| Rank | Round skull | Board badge |
|---|---|---|
| Grunt, Soldier | Bone skull | None, one chevron |
| Veteran | Blue skull in a helmet | Two chevrons |
| Elite | Amber skull with horns | A star |
| Boss | Violet skull with a crown | A crown |
| Unique boss | Pink skull with horns and a small crown, glowing | A crown |

Only the crown is shared, and it is the one mark this feature moves. Until now the drift has decided nothing: a
round's tooltip names its strongest rank. Once the board's crown means Champion, a crowned round skull would say Boss
where the board says Champion: the panel would misstate which round brings a boss, a figure the player plans by.

✅ **B2. The round skulls keep their own pictograms, remapped:**
- Champion's round wears today's Boss skull, the violet skull with a crown.
- Every Boss's round, a type boss's or a unique boss's, wears today's unique-boss skull: the pink skull with horns and
  a small crown, glowing. All bosses share it; there is no separate unique-boss skull any more, and a round's tooltip
  calls its strongest enemy a Boss either way.
- Grunt to Elite keep their skulls (bone, helmet, horns).
- These pictograms are the flat design the requester wants the board to return to in the board clarity request.
