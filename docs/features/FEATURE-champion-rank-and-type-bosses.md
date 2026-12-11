# Feature Request: Champion Rank and Type Bosses

**Status:** Part 1 (the Champion rank) is implemented: its rules, rank marks, every Champion's ability, the review of
every enemy and the fitted Champion health and bounty. Its balance run is done and accepted. The branch merges once Part 2 is
done. Part 2 (type bosses) has the mechanics of all thirteen bosses settled; it is
being built: the Monolith is done and played; the Yeti, the Magma and the Juggernaut are built and played, and being adjusted; the Golem, the Skirmisher, the Templar, the Walker, the Knight and the Salamander are built. The numbers, looks and waves come with the implementation
("Still open").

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
- ✅ All thirteen bosses have their mechanics, and phases that change the board's mood (2026-12-10, "Part 2"),
  reviewed twice.
- ✅ The phases and the dark board are built on the Monolith, played and accepted (2026-12-10); "What the Monolith
  taught" holds what the next bosses need of it.
- ✅ The Yeti, the Magma and the Juggernaut are built and played (2026-12-10); no level has them yet, the dev
  panel's `boss yeti` does.
- ✅ The Golem, the Skirmisher, the Templar, the Walker, the Knight and the Salamander are built (2026-12-11), not yet
  played nor measured.
- ❔ **Next, and before merging:** the rest of Part 2 is built; "Still open" lists what it has to settle on the way.

## Current state (before Part 1)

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

✅ The mechanics of all thirteen are settled with the requester (2026-12-09 and 2026-12-10). Every number is a starting
point, configurable, to be tested. ❔ marks what the requester has not approved: none of it is built before they do.

| Type | Darkness | A phase begins at | What the fight is about |
|---|---|---|---|
| Walker | 0-1-2-3 | the stream's start, its Elites, 40% health | Killing its stream to strip its armor |
| Knight | 1-3 | 1/2 health | Killing the Knights it leaves, with both damage types |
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
- ✅ **The target:** a finished late-game defence kills it alone 70 to 90% of the way along its path.
- ✅ **A credit boundary:** the least credits that can kill it, with the best build, towers and places, for the length
  of the path. A level's author reads from it what the level must pay out before the boss.
- ✅ **Measured with the level's whole bank:** the tool's player spends every credit the level has paid before that
  round. Each placement in a level has a health multiplier of its own, for its path and its bank. Until the towers are
  retuned (the Obelisk, Tier III) every number is temporary, and refitted after.
- ✅ **Phases.** Each boss has its own phases and its own rules for when they start and what they change. A notch stands
  on its health bar at each health mark still ahead. Healing never undoes a phase.
- ✅ **What a boss keeps of its Champion** is listed per boss ("Kept and dropped"), never one rule.
- ✅ **The Dazes a boss brings on itself** (Juggernaut, Magma) follow its tenacity like any other. The entries give how
  long it stands Dazed; what its ability applies is longer or shorter: for the Juggernaut's 100 tenacity 10, 14 and 18 s,
  for the Magma's -25 about 7 s.
- ✅ **Shields:** damage over time and Shadow damage pass a boss's shield as any other's. The Templar's Divine Shield
  alone stops all damage. Backlash denies a boss its shield, and the damage it deals instead is at most 5% of the boss's
  full health; a boss's healing and regeneration it does not touch at all.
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
record the damage types they took, and the returning boss gets a shield against the one that dealt more; the next set
records from scratch. A leaked Knight loses the level.

- **I:** three Knights. **II**, at half the boss's own health: five, with twice the three's health together.

It is the master of an order: it steps back and sends its knights ahead, and returns having learned how you fight.

✅ **Settled for building** (2026-12-10):

- Nothing stops it from leaving once its time is up; a freeze only delays it. The player sees that moment coming.
- The shield is as large as the damage was one-sided: 15% of the boss's full health for all of one type (2026-12-11,
  6% before), none for half and half.
- ❔ While it is away nothing on it runs: it comes back as it left, with every effect that was on it.

#### Runner

✅ It runs its path three times, one lap a phase, and only the third can leak. Each 10% of health lost gives it 10%
speed.

✅ **Its trail** (2026-12-11, in place of an immunity to what held it longest): wherever it runs unhindered it leaves a
glowing line, and on later laps it runs 50% faster along it. Where it was slowed or stopped there is a gap, which shows
the player where control works and where to add more. On the black last lap the line is the light.

✅ **It chases its shadow** (2026-12-11): on laps two and three a pale shadow sets off several cells ahead of it, at the
Runner's own unhurt and unhindered pace, and never stops. When the Runner catches it, it absorbs it and heals: up to 15%
of its full health if at once, less the longer it takes, nothing by the lap's end.

❔ As built (2026-12-11): each lap draws the line anew, so control added between laps shows on the next; a quarter cell it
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
  leaks costs no life but heals the boss 2%. Each has a share of the boss's full health, 1% to start with.
- **IV:** once all of them are killed or leaked, it returns where it left and walks its remaining segments.
- ❔ No more than 48 rise out of the mist, the oldest mist first.
- ❔ Those that rise are Shades, Soldier Ghosts but for one thing: they don't fade out as they are first hurt, or most
  would be out of the towers' reach by the time they leak.

#### Mender

✅ Over and over it casts a cleanse of 1 s that lifts one whole debuff; a cast with none to lift heals 10% instead. Healing
never takes it past the last phase mark broken (2026-12-11), so every phase reached is won for good. The cleanse passes over Reveal, which does nothing to an enemy that can't hide: otherwise a Lantern's light alone would stop
the healing. Every other debuff counts. It casts only once it has been hurt. It has no shield. It starts at 20 tenacity and gains 10 at each 10% of health lost, once per mark.

Keeping it debuffed is the point: with towers well placed it never heals.

- **I:** as above. **II:** immune to Backlash. **III:** nothing more (its growth per cleanse dropped 2026-12-11).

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
- ✅ **A relit Beacon's Daylight** (2026-12-11) holds its signals to itself while it stands in it, as any support's.

#### Juggernaut

✅ Built and played (2026-12-10); its Bulwarks are stronger since, not yet played.

✅ Each phase mark raises a Bulwark: an ordinary shield on all sides against both damage types, larger each time (10, 14
and 18% of full health). Nothing holds the boss while one stands. Hits wear it down; damage over time and
Shadow pass it, as any shield. When hits break it, the boss is Dazed 5, 7, then 9 s and heals half that Bulwark's size
over 5 s. A mark reached while a Bulwark still stands adds the new one on top and earns no Daze of its own: what breaks them all
earns the first one's, once. Raising one ends a hold already on the boss. It has +25 plating and
insulation while neither frozen nor Dazed. ✅ Backlash breaks a Bulwark as it goes up (2026-12-11), Daze and heal
included. It is not immune to Daze as its Champion is: anything may
Daze it while no Bulwark stands.

#### Salamander

✅ At each quarter of health it drops a tail that heals it until the tail is killed. The tail crawls on slowly, so a
round always ends; it costs no life if it leaks and dies with the boss. Each 10% of health lost gives the boss
regeneration, a share of its full health (0.1% a second to start with); its Torpor still stops regeneration while it is
frozen.

✅ **Settled for building** (2026-12-10): a tail is a Boss in rank. It heals the boss by casting a heal, as a Mender
does, so a Freeze, Daze or Silence on it or daylight over it stops the heal for a while.

❔ Its regeneration follows the health it is missing now, so healing it lowers it again.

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
is a quarter of the fight), and every piece has to be killed. When one of the two breaks, the other gets a shield at once, however soon it breaks itself; if
one blow breaks both, nobody does. Its pieces are Bosses in rank, with every rule of a Boss (2026-12-10). A leaked piece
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

### The finales (2026-12-11)

✅ The bosses that belong to one level come after the thirteen, the Minotaur first. Three rules:

1. **Decided at places the player can point to** before the round starts, never at a health mark wherever it stands.
2. **The level speaks first and last,** in its own motif: a sign from round one, and something left changed after the kill.
3. **The level's own lesson at full size,** with its own enemies. What would work on another map unchanged isn't good enough.

- **The Minotaur:** the Labyrinth's walls are drawn, with cracks from round one at the ends of three straights beside the
  den (east along row 2, south down column 6, west along row 6; the one that would skip 45 cells is left out). At two
  thirds and one third health it is armed, and charges the next cracked straight at a run, a line showing where it
  will break through. Enough damage or a Daze on that straight staggers it; otherwise it goes through and skips a loop.
- **Talos** keeps its fight: one glowing vein from neck to ankle, the nail showing when its shell breaks. It lies where it
  fell, and the Minotaur steps over it. **Its fall brings down the cracked wall nearest to it,** so where the player kills
  it decides which.
- **The holes stay open,** Talos's and the Minotaur's: what enters the maze after that takes the shortcut. With five lives
  it needs balancing.
- **The Iron Colossus** stops astride its lane where the rush lane cuts it, at the second and third crossings: the furnace
  door opens, the core is bare, it calls rush enemies, and what runs through comes out plated. Damage to the bare core
  carries into the Molten Core. Once emptied the shell bursts at the next crossing, so breaking it early leaves a longer
  way to kill the core in. The cold shell stays there.
- **The Warden** keeps three rules: she calls Drones, hardens beside them and leaves an egg, the first breakable too. A
  Brood Nurse walking past the egg feeds it, and the next Warden with it, so where she dies matters. The comb round it
  fills with amber as its clock; after the last it stays as dark husks.
- **The Keeper** keeps its Rewind and what breaks it. While it casts, the arrows of all lanes run backwards and a ghost
  shows the health it will go back to. At the kill everything turns to sand.
  - **Time goes back for all but the Keeper:** every other enemy goes back to where it was 3 s ago and to the health it
    had, and what was killed since rises from sand, unpaid; the Keeper gets its health back and stays where it is.
  - **The game stands still while it does** (the requester's): no tower fires, the player watches. ❔ For about 1.5 s, and
    seldomer than every 6 s; a broken cast brings no standstill.
  - **The glass is turned over,** once, as the last third begins: every lane runs the other way for the rest of the fight.
    What is on the board turns about, and the level's earlier rounds come back in small packs, newest first, from what
    were the exits. The Keeper alone walks on as it did. For the first few seconds what walks out of its own entrance
    costs no life and comes in again at the other end.
- **The twins:** 10 s for the second, 6 today. As one falls the rain stops, an arc counts down and the crossing where it
  will rise lights up; it rises there, on its own lane. The kill clears the weather.
- **The Monolith:** the cracks along its lane light cell by cell as it nears the tear, and its stones stay in its mouth.

### The board's mood

The requester's: each phase lifts the mood of the whole game. Once the game has music, a phase intensifies it; until
then the board itself changes.

- ✅ **The board goes dark, to start with.** Each phase names a darkness: 0 (the level's own light), 1, 2 or 3 (black).
  Towers, enemies and lanes keep their colours; the light returns when the boss dies.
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
  and 15% health, only its Rewind at 15% fading the light up one step and back, if the cast is not broken; the Warden
  dark to light, black while an egg lies; the Colossus dark, black with faintly lit seams as the Molten Core; the twins
  black while the second must fall, dark if one is reborn; Talos dark while its shell holds.
- ❔ **The host's eyes** wait for how the bosses look.

✅ **A boss's tooltip** in the Waves panel says in one line what its fight asks (2026-12-11).

### Still open

- **The numbers,** each boss's health first, with its bounty and score, and those an entry leaves out: how often the
  Knight vanishes, the Ghost's segments, the sizes of the twin's and the Divine Shield, what a tail heals, how long and
  how often the Yeti freezes, how fast the Walker's stream comes; and which of the marks above hold up in play.
- **The looks** of the thirteen bosses, and of what is new on the board: a disabled tower, the Ghost's trail, the
  Bulwark, the candles.
- **How the pipeline measures** the Runner's three laps and the Ghost's shuffled path, and the tool itself.
- **Which existing waves** get a boss. ✅ The Ghost ends the Rift's last round; the Monolith keeps its own.

### The order of work

✅ The phases and the dark board first, on the Monolith that exists (done); then the Yeti, the Magma and the
Juggernaut as one batch (built 2026-12-10), the last in place of the Skirmisher, which needs the Yeti's disabled towers
and more that is new. They are played. Next are the Golem, the Skirmisher and the
Templar; then those that bring others (Walker, Knight, Salamander), and last the Runner, Ghost, Relay and Mender.

✅ **With that batch (built):**

- **The dev panel walks a lane at the lane's own pace,** so a playtest from it can be trusted.

### Setting the numbers

✅ The method (2026-12-10). It holds after the Monolith, whose one round on one level could be tuned by play alone: a type
boss may come in any level, and is in none yet.

1. Estimate each boss's health: what the defence deals in a second × the seconds the boss walks × 0.8.
2. One new tool: it replays a level's best player with the whole bank spent, sends the boss, and scales its health until
   it dies at 80% of the path.
3. The credit boundary: the same tool searching the credits instead.
4. Four defences of one cost (all six towers, no Obelisk, aimed, area), as a diagnosis and not a gate: a boss killed
   outside 60 to 100% of the path has a mechanic that is wrong, not its health. Each boss names the one defence that
   may fail, since some are hard checks on purpose.
5. Play, for whether a loss feels fair and a phase is noticed.

### Kept and dropped

✅ A boss has its Champion's stats unless its entry says otherwise.

| Boss | Keeps of its Champion | Drops |
|---|---|---|
| Walker | its stats but armor and magic resist | adaptive armor |
| Knight | immunity to Daze, its ward mines | Squires, Brace, adaptive armor |
| Runner | Sure-footed, its resilience (no crits) | its speed and agility when hurt, Second Wind, Trailblazer, its heal when left alone |
| Ghost | Airborne, immunity to Freeze | its fades, Wail, shroud, Ectoplasm, adaptive armor |
| Mender | its stats but tenacity | healing its wave; its own Cleanse, Recover and Last Rites; adaptive armor |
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

### Ideas for the implementer (2026-12-10)

Claude's proposals from reading the code, not decisions. Check each against the code as it stands when the bosses are
built, weigh it against simpler ways, and drop it where one is better. Only the behaviour marked ✅ above is agreed.

- **Parts that several bosses share:** the phase the fight has reached; a stat that follows a count (stream kills,
  marks, cleanses, agility); the boss's memory (the Knight's damage types, the Runner's control); a disabled tower
  (Yeti, Skirmisher); vanishing and returning (Knight, Ghost, the Runner's laps); what a minion's death or leak does to
  its boss; a cast that rotates (Relay).
- **One conditional trait.** A wrapper that holds a condition and any trait, and passes the trait's answers on only
  while the condition holds. It might serve the Mender's immunity to Backlash, the Golem's traits, the Juggernaut's
  plating, the Magma's crust and the Templar's Divine Shield, and would hold on time while the boss is frozen or
  Silenced, when abilities don't run.
  - A condition on a phase should ask for the phase reached, never for health now, since healing undoes no phase.
  - For: stat traits already read a `TraitContext` each time the stats resolve, and `ShieldedImmunityTrait` is an
    immunity under a condition.
  - Against: `EffectAdmission` works immunities and ground reach out once, at birth, and `ImmunityScope` knows one
    condition only, so both would have to change. With few users, a plain trait for each may read better.
- **A stat that follows a stat** (Skirmisher: agility from spirit, speed from agility) is new: a trait sees no stat
  today, and the sheet resolves them all in one pass.
- **Shields let some damage by:** shadow damage and damage over time pass every one, so the Templar's Divine Shield
  needs a rule of its own.
- **Jumping back along the path** (Runner, Ghost) may cost towers the experience for the stretch already walked:
  `PathMotion.jumpTo` forgets it. The Ghost changes path as well, where a mob keeps one for life (`pathIndex`), and
  targeting reads how close to leaking it is from the path it is on, where it may not be able to leak at all.
- **The Golem's split:** the pieces are in the game on the tick of the split, before the pause, so until the break they
  have to be hidden behind the body that broke. They are mobs of their own, so "the first into this size" is known to
  none of them alone.

### What the Monolith taught (2026-12-10)

For whoever plans the next bosses: how the parts work that they reuse, and what to check before building on them.
Everything here is how it is built, not what is agreed.

**The parts**

- **A boss's phases are a value of its definition** (`EnemyDefinition.withPhases`): `Phases.startingIn(mood)`, then
  `thenAtHealth(share, mood)` for each. `MobPhase`, reached by `mob.appearance().phase()`, holds how far one mob has
  got. It is not an ability, so a Freeze, a Daze or Silence holds no phase back.
- **`BoardMood` is the only source of dark**, and it is game state (ADR 0042). A boss sets its darkness, 0 to 3, and
  opens the ground (`withGroundOpened`) only where it belongs to the level.
- **`Moment.PHASE_BEGAN`** is stamped as the boss enters and at each phase. Whatever marks a phase reads it.
- **`BossFrameBuilder`** draws what any boss gets for nothing: its light on the ground, its waves, its notches, the
  blaze of its fall. A boss adds a row of colours to `BossArt.LIGHTS`, and describes what is its own (the Monolith's stones)
  in a `BossBody` listed in `BossFrameBuilder`.
- **What bosses share:** `BossDebrisDraw` is what breaks off one, thrown out and left lying (`BossFight.shed` at a turn);
  `BossPoses` numbers a body that hits wear down; `BossWake` marks the ground it walked over; `BossBody.fallen` is a
  death of its own, which may run for seconds, since the dead stay listed until the next wave.
- **A body by phase:** `BeingPose.phase` reaches the being's design, so a phase may be another body. It also keys the
  kept pictures: each phase costs a whole new set, painted when first seen. A body that changes with more than the
  phase numbers its own (`BossBody.wears`, the Caldera's crust).
- **What a phase does to its boss shows at the break:** effects are drawn from `MobAppearance.effects()`, which through
  the first half of the turn holds those it had as the turn began.

**What the next bosses will need of it**

- **A phase that is not a share of health** (the Runner's laps, the Golem's splits, the Relay's arms, Talos's shell):
  turn `Phases.Phase`'s share into a sealed mark when the first such boss comes, and not before. A notch is a health
  mark's alone.
- **A phase that goes back or skips** (the Relay's dark to light, the Keeper's step up and back, the twins): the moods
  may already run any way, dark to light too; the phase reached only rises. Going back needs a new rule, decided then.
- **A change of stats by phase** (armor, speed) is nowhere yet: a trait that reads the phase reached, not health now.
- **A fight's last phase stops the game** (`PhaseTurn`, 2.4 s on the wall clock, the same at every speed; Space skips it). Up to
  its middle the boss shows its old phase, shaking and drawing light in; there it breaks into the new one, and the dark
  sweeps out with its wave. `MobPhase.shown()` and `turnShare()` are all a visual reads. An
  earlier phase breaks out at once, in play: its visuals read `BossFight.broken()`, which runs on ticks there. One may
  come with no sign at all (`Phases.withoutPause`), which makes the one before it the last that shows, and a fight may
  end in a standstill (`pausingAtEnd`).
- **The dark sweeps out of the boss** in 1.2 s, and the light comes back in 1.8 s. A mood asked for in between waits
  for the sweep to end. A sweep costs about 1.5 ms a frame at 1x and 4 ms at 2x.
- **A body is one picture per heading and pose.** What turns or flies about a boss is an overlay, as the stones are,
  with a half behind it and a half before it.
- **Two ways a fight's moment is lost:** a wave runs on ticks, so it stands still once the game is over; the dark runs
  on the wall clock, so it does not. And a Silenced Monolith goes dark at its mark, its Stone Skin coming only when the
  Silence ends.
- **Effects hide a boss's body.** Fire, a shield's egg and status signs cover it, so the phase has to show around the
  body too: in the ground, the light and the bar.

**What the second batch added (2026-12-10)**

- **A type's boss is the last rung of its ladder** (`thenBoss`): it starts from the Champion and drops parts by name
  (`withoutAbility`, `withoutTrait`), so a part to drop needs a name.
- **What a phase starts is an ability on a `PhaseBeganTrigger`.** Nothing holds it back, and it answers the phase
  reached, not health now. It has landed before the pause begins, if there is one; the look of it waits for the break. An ability that `waitingOutHolds` is the exception: it, and the pause with it, come once the boss is free.
- **A condition on a trait** is the trait's own: it reads `TraitContext.effects()` and, for stats, asks for it in `reads()`, and
  `worksIn` dims its icon. No wrapper was needed. A trait that forgets `reads()` sees no effects.
- **A tower is frozen through `TowerFreezes`** (ADR 0043), for what else disables towers. `MobFreezer` counts who hurt
  its mob most.
- **Shares of a boss's health** size a shield or a heal (`ofHealth`), so a change of its health carries over.
- **`BossCheck` measures a boss's health** on the plays `PlayCheck` stores, which take long and are needed once.

**After the first playtest (2026-12-10)**

- ✅ The Monolith walks the Rift's top lane, back into the tear. Its health stays: the fight is the strategy's to win.
- ✅ Last Stand lasts until death.
- ✅ Its Adaptation is 100; 150 was weighed, and waits for the next playtest. If the fight can't be won with a good
  plan, the second Stone Skin shrinks first.
- ✅ The turn into a phase is fluent. It pauses the game once a fight, as the last phase begins (2026-12-11; the Golem at
  its first split and its end); the turns before keep their burst and darkening while play goes on.

**Suggestions, not built**

- ❔ **Immunity to Silence for the Monolith,** as the type bosses whose abilities are the fight have it.

### The mood, tried out (2026-12-10)

**What the renders showed**

![The Rift today and five looks of a last phase](champion-rank-and-type-bosses-art/phase-looks.png)

![The Amber Hive and Iron Crossing: today, dark, and dark with the ground's pattern lit](champion-rank-and-type-bosses-art/phase-levels.png)

- **Dark ground** is the clearest board of all, and adds nothing to a crowded one.
- **The ground's own pattern lit** tells the level's story best (the Rift tears open), but only sparse patterns carry it:
  the hive's comb and the iron plates' seams drown the lanes. It may join the dark on the Rift alone.
- **Edges closing in** hide where enemies enter. **A colour wash** fades every tower and enemy. Claude advises against
  both; the requester chose dark ground to start with, and has ruled neither out.
- **The room round the board** can't carry it: the board is fitted to its room, so there may be none.

**Constraints**, as Claude found them; only the dark ground itself is decided.

- The light on towers and enemies stays the level's: their kept pictures are keyed by it, so each phase would paint
  them all again.
- A still dark ground costs no more paint than today's. Blending the whole board does: a rough timing at 2x put a
  blended full-board picture at about 7 ms a frame, against about 0.3 ms unblended and a 16 ms budget. The fade has to
  go in steps; a whole-board pulse is out.
- It must not flash: the Nuke's light already allows at most one brightening a second.
- Board clarity's dark floor would start every level closer to black and leave the phases less room to fall. Judge the
  two together.

### Unused ideas, kept for later (2026-12-09)

Offered and not taken, to be looked at again.

- **Walker:** gains stats for every Walker killed this level; a shrine that shields it; whole-board Hivemind armor;
  Rewind at thresholds; *Last pilgrim* (can't die while another enemy lives); *Second lap*; *Borrowed pack* (the Champion
  ability of the last enemy killed).
- **Knight:** ward mines all along its path; immune to holds while its Knights live; a shield per Knight killed;
  *Accolade* (promotes a nearby enemy a rank every few seconds).
- **Runner:** slipstream; baton swap with the leading enemy; Trailblazer from the first hit; sprints at each quarter;
  clears slows from enemies it passes; *Coiled spring* (slows stored, released as speed); *On schedule* (always arrives
  at a fixed time); *Momentum* (speed without limit until held); a segment run unheld heals it; three Runners on one
  health pool.
- **Ghost:** Wail at each reappearance; shrouds those around its landing; *Possession* (hides in an enemy until it
  dies); *Night shift* (enemies killed near it rise as weak ghosts); *Déjà vu* (a tower that hits it loses sight of it).
- **Mender:** Dispels the wave; a death-blast heal per threshold; *Return to sender* (a cleansed debuff jams its
  tower); *Triage* (takes its allies' wounds); *Lifeline* (tied to the strongest enemy); resurrection.
- **Relay:** next round's first group early; turns towers to the last enemy; Signal ahead per threshold; Champions when
  frozen; Gusts the wave; *Rally point* (a mast new enemies enter at); *Stolen light* (an arm lit per Beacon taken);
  *Sweeping dark* (Beacons dark while an arm points at them); Beacons that strengthen enemies; *Redial* (calls back the
  last killed); *Escalating call* (a group per 10% lost, Grunts to Champions); gathers the rearmost enemies; armor per
  called enemy alive.
- **Juggernaut:** a front plate; rams a tower; leaves blinding fields; plating that grows as it is hurt; *Runaway mass*
  (faster and harder until held); *Wide load* (shields those behind it from aimed shots); *Steamroller* (eats ground
  zones for shield).
- **Salamander:** a tail that regrows into a Salamander; regeneration from recent damage; burns heal it; healing
  ground; *Two hearts* (two health bars emptied close together); a decoy per Molt; *Chameleon* (resists the nearest
  tower's kind); *Fire eater* (heals at its Molt for the burn it took); overflow healing becomes a shield; Molt shields.
- **Yeti:** jam that builds to a freeze; frost ground that hurries enemies; *Cold returns* (a tower that tries to
  freeze or chill it is frozen); *Snowball* (grows as it walks, big hits knock it off); *Whiteout* (shorter tower range
  as it weakens);
  *Thaw* (no breath while it burns); freezes every tower of a kind; a shield per frozen tower.
- **Magma:** hurt only while cold; *Obsidian* (a frozen crust one big hit cracks); *Volcano* (stops and erupts Embers);
  *Pressure* (magic heats it to a blinding blast, physical vents it); *Heat bank* (stored magic damage erupts); armor
  against the main damage type; pools that feed a shield; Embers per threshold or in a stream; a broken crust Dazes it.
- **Golem:** *Heartstone* (refused: every piece must be killed); *Reassembly* (pieces that touch merge);
  *Rockfall* (boulders block empty cells); *Stone kinship* (each piece armors the others); *Cracking open* (a
  split Dazes the pieces); pieces on one health pool; a dying piece heals the others.
- **Skirmisher:** a duel with one tower; three, one real; En Garde at each quarter; a shield per dodge; *First to
  thirty* (falls after thirty hits of any size); *Riposte* (a dodge Dazes the tower); *Read you* (a tower can't hit it
  twice in a row); *Flow* (+10 agility a dodge, -20 a hit); swaps with Mirror Images; tires into a Daze;
  *Another world* (the last phase leaves for a map of its own: the board, its towers and its paths are one unit, so it
  fits a level built round it).
- **Templar:** takes its allies' hits; one damage type near it; Martyr per dead ally; Dispel that shields; no debuffs
  while shielded; *Oath* (safe until a sworn enemy dies); *Two vows* (its shield flips type at each break); *Tithe*
  (drains credits); *Relics* (its shield grows per ally dead near it); absorbed damage heals allies; a break Dispels the
  wave; silences a tower kind; a prayer to break that heals for each debuff it lifts; rising again from its own death.

### Ideas, raw (2026-12-08)

Nothing here is decided; "The bosses" above overrides all of it. The requester's ideas come first, as given, with notes on what exists and what each touches;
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
