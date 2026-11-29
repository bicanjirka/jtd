# Feature Request: Affix families

**Status: implemented.**

## Summary

Rebuild the enemy affixes into five families with one structure, simple English names and three tiers for the
single-stat ones, so that every enemy stat can be raised by an affix and each affix tells the player what to bring.
Affixes should change which towers the player builds, not only how much damage a wave needs. Invisible enemies get one
look, a ghost-like silhouette the player can see and click.

## Current state (what exists today)

- `td.enemy.Affix` holds 20 affixes, one enum row each with its own numbers: Hulking, Exalted, Armored, Elusive,
  Regenerating, Shielded, Withered, Commanding, Vengeful, Warding, Mending, Jamming, Taunting, Coldblooded,
  Steadfast, Plated, Fireproof, Unstoppable, Poor, Rich. `docs/WAVE-SCRIPTS.md` § Affixes is the player-facing table.
- A slot carries at most two affixes (`WaveScript.MAX_AFFIXES`), its brackets' included, none twice; a unique enemy
  takes none. Exclusions are hand-written pairs (Armored/Plated, Regenerating/Withered, Coldblooded/Unstoppable,
  Rich/Poor). An affix acting on allies (`actsOnAllies`) never goes on a swarm.
- Only armor, plating, agility and regeneration have a stat affix. Magic resist, insulation, resilience, tenacity,
  spirit, the three damage-taken stats, move speed (alone) and stealth have none.
- Armored and Plated are adaptive: they settle per mob at spawn from the level's damage mix (`AdaptiveResist`), so the
  player can't read their number before the wave. `AdaptiveResist.againstDominant` (armor against whichever type
  dominates) exists and is used by enemy content, not by any affix. Elusive is the only stat affix with a value per
  rank.
- Coldblooded and Steadfast shorten Freeze and Daze (`ShortenedEffectTrait`); Fireproof and Unstoppable are immunities
  (`ImmunityTrait`). No affix answers Poison, Bleed, hexes or the stat-shred marks (Sunder, Crack, Unravel, Singe).
- Only Exalted and Jamming refuse an enemy they would do nothing on (`Affix.problemWith`).
- Invisibility exists as the `INVISIBLE` effect and the `STEALTH` stat (only full stealth matters); the Ghost boss
  already fades out for part of every few seconds. A cloaked enemy fades to nothing on the board, with its rank badge,
  affix pips, bars and effect dots; a click still finds it. Enemies are already drawn as dark silhouettes in two
  places: in the Nuke's flash and inside a Scorcher's flame.
- The affixed enemy's name is its affix titles before its own, in the order the script wrote them ("Armored Knight");
  the board shows one pip per affix beside the rank badge, drawn from `AffixPictograms`, and `PictogramCatalogueTest`
  requires a pictogram for each.
- The sentences of Fireproof, Unstoppable, Warding and Taunting end by naming what still works against them; the
  others don't.
- Three enemies already do what three of the new affixes do: the Runner moves faster as it is hurt (up to x1.4), the
  Juggernaut leaves a field as it dies in which towers miss 75% of their hits until the wave is over, and the Drone
  gains +4 armor and magic resist for every ally beside it, up to ten.
- `TODO.md` "Affix numbers are unbalanced placeholders" says every affix number is untuned and should be tuned with
  `EnemyPowerReport` and `WavePowerReport`.
- Built-in levels use affixes in about 90 places; `armored` alone 17 times, `warding` 16. `BenchScenarios` builds
  scenarios with `ELUSIVE` and `REGENERATING`.
- `docs/WAVE-SCRIPTS.md` says "No affix changes the bounty", which Rich and Poor already contradict; `README.md`
  counts 20 affixes.

## What this feature adds

### Families

Each family answers one question the player asks when the wave preview names an affix.

| Family | Question | Tiered | Notes |
|---|---|---|---|
| Stat | Where is it tougher? | yes | one stat each, named after the stat |
| Kind | What should I bring? | no | several stats and one fixed weakness that names the counter |
| Proof | Which tower stops working? | no | immune to one tower mechanic; every proof leaves an answer |
| Aura | What does it do to the others? | no | scales with rank; never on a swarm |
| Trick | How does it play differently? | no | behaviour and loot |

### Tiers

- Only Stat affixes are tiered: I (weak), II (medium), III (strong). A wave script writes the tier as a number after
  the word: `armored1`, `armored2`, `armored3`. A tiered word without its number is a load error, and so is a number
  on a word that has no tier.
- The name stays the plain word at every tier ("Armored Knight"); the board pip shows the tier as one to three
  notches; the sheet reads "Armored III". An untiered affix's pip has no notches.
- Each tiered affix has one strong value, its tier III. Tier I is a quarter of it, tier II half.
- Armor, magic resist, plating and insulation also climb with rank, because towers strip more of them as they
  upgrade: Grunt 25%, Soldier 40%, Veteran 60%, Elite 80%, Boss 100% of the tier's value. Armored III reads 100, 160,
  240, 320, 400; Armored I reads 25, 40, 60, 80, 100.
- A share does not grow with rank: resilience, agility, tenacity and spirit follow the tier only (+25, +50, +100 at
  every rank), as health, speed and regeneration do.
- The strong tier is meant to be felt: +400 armor is fine because so much in the game lowers armor and raises damage
  taken.

### Stat family (tiered)

Fixed numbers, readable before the wave; none of them adapt to the damage mix.

| Stat | Affix | Keyword | Tier I / II / III | Climbs with rank | What gets past it |
|---|---|---|---|---|---|
| Armor | Armored | `armored` | +100 / +200 / +400 armor at Boss | yes | magic, Sunder, armor penetration, Bleed, Meltdown |
| Magic resist | Resistant | `resistant` | +100 / +200 / +400 magic resist at Boss | yes | physical, Unravel, magic penetration |
| Plating | Plated | `plated` | +10 / +20 / +40 plating at Boss (points per physical hit) | yes | big hits, Crack, flat penetration, magic, Bleed |
| Insulation | Insulated | `insulated` | +10 / +20 / +40 insulation at Boss (points per magic hit) | yes | physical, Singe, Shadow damage, big magic hits |
| Resilience | Resilient | `resilient` | +25 / +50 / +100 resilience (crit immune at III) | no | Scorch, Expose, damage that doesn't lean on crits |
| Agility | Agile (was Elusive) | `agile` | +25 / +50 / +100 agility | no | area damage, damage over time, Freeze and Daze, Expose, accuracy |
| Tenacity | Stubborn | `stubborn` | +25 / +50 / +100 tenacity | no | hits |
| Spirit | Blessed | `blessed` | +25 / +50 / +100 spirit | no | Sicken, Dead Zone, Backlash |
| Regeneration | Regenerating | `regenerating` | 1% / 2% / 4% of its health a second | no | Wither, Radiation, Dead Zone, Backlash, burst |
| Move speed | Fast | `fast` | x1.15 / x1.3 / x1.6 speed | no | slows, Freeze, Daze |
| Health | Tough | `tough` | x1.25 / x1.5 / x2 health | no | more damage, Vulnerable, Toll |

### Kind family (no tier)

A Kind is what the enemy is, not a dial: one strength each and one weakness. Armor, magic resist, plating and
insulation in a Kind climb the rank ladder (Iron reads +62, +100, +150, +200, +250 armor); its shares and its weakness
are the same at every rank. A script writes the bare word (`iron knight`).

| Kind | Keyword | Strengths (armor-like values at Boss) | Weakness | Player answer |
|---|---|---|---|---|
| Iron | `iron` | +250 armor, +25 plating | +25% magic damage taken | magic |
| Holy | `holy` | +250 magic resist, +25 insulation, +50 spirit | +25% physical damage taken | physical |
| Stone | `stone` | -30% physical and magic damage taken, +60 resilience | 80% speed | time in range, damage over time |
| Hardy | `hardy` | -50% damage over time taken, +60 tenacity, 1% health a second regeneration | -50 resilience (crits hit harder) | big hits, crits |
| Slippery | `slippery` | +60 agility, +60 tenacity | 80% health | area damage |
| Dark | `dark` | invisible 2 s of every 8 s, +40 agility | +25% magic damage taken | Reveal, area damage |
| Wild | `wild` | x1.3 speed, 2% health a second regeneration | -50 agility (never dodges, crits come more often) | crits, burst |

Together, Stat, Kind and the Invisible trick raise every enemy stat and health. Physical, magic and
damage-over-time taken have no affix of their own: only Stone and Hardy lower them.

### Proof family (no tier)

`<effect>proof` is immune to that effect, named after it. Partial resistance to effects is Stubborn's job.

| Affix | Keyword | Immune to | The player's answer |
|---|---|---|---|
| Fireproof | `fireproof` | Burn | Soulfire still burns it |
| Frostproof (replaces Coldblooded) | `frostproof` | Freeze | Ruby ice holds the freeze-immune; Daze and slows |
| Dazeproof (replaces Steadfast) | `dazeproof` | Daze | Freeze still stops it |
| Poisonproof | `poisonproof` | Poison, Blight | other damage over time |
| Bleedproof | `bleedproof` | Bleed | the hit itself |
| Hexproof | `hexproof` | Doom, Blight, Backlash | the Stormcaller and other towers |
| Unstoppable | `unstoppable` | Chill, Tar, Drag, Anchor | Freeze and Daze still stop it |
| Unbreakable | `unbreakable` | Sunder, Crack, Unravel, Singe | penetration, Vulnerable, Toll, Expose, Bleed, Meltdown |

### Aura family (no tier)

Unchanged in what they do: Commanding, Warding, Jamming; Mending becomes **Healing** (`healing`); Vengeful becomes
**Screaming** (`screaming`): its death scream sends the allies near it running.

### Trick family (no tier)

Hulking becomes **Huge** (`huge`), Withered becomes **Rotting** (`rotting`, which frees the clash with the Wither
effect); Shielded, Taunting, Exalted, Rich and Poor stay. New:

| Affix | Keyword | What it does | Player answer |
|---|---|---|---|
| Adapting | `adapting` | Takes over the damage-mix behaviour Armored and Plated drop, against whichever damage type the level dealt most: armor and plating against physical, or magic resist and insulation against magic. Nothing at an even split, growing with how one-sided the damage was, up to +400 armor or magic resist and +40 plating or insulation at Boss for a defence of one type (on the rank ladder: +100 and +10 at Grunt) | a mixed defence |
| Invisible | `invisible` | Always invisible: towers can't aim at it until something reveals it | Reveal (a Beacon's Lantern, a Flare), Burn and Soulfire, area damage, the Scorcher's cone, the Obelisk's field |
| Enraged | `enraged` | Moves faster the more it is hurt, up to x1.5 near death, the same at every rank | burst, executes, slows |
| Blinding | `blinding` | As it dies, leaves a field 2 cells wide for 6 s in which towers miss 75% of their hits | kill it away from the defence; a Beacon's light |
| United | `united` | Armor and magic resist for every ally beside it, up to ten: +5 each at Grunt, +20 at Boss (on the rank ladder: 5, 8, 12, 16, 20), so up to +200 in a full pack at Boss | area damage, kill order |

### How an invisible enemy looks

Every invisible enemy is drawn as one ghost-like silhouette, whatever made it invisible: the Invisible affix, the Dark
Kind, the Ghost's fade, an ally's shroud. The player can notice it and click it; towers can't aim at it, as today. The
silhouette carries its rank badge and affix pips, faint; its health bar and effect dots stay hidden.

### Combination rules

- A slot carries at most **three** affixes, its brackets' included, none twice. Rich and Poor don't count toward the
  three; their pip still shows.
- No two affixes on a slot change the same stat (health and speed count as stats, and a Kind's weakness counts as
  changing its stat). This replaces the hand-written stat pairs (Armored + Iron, Huge + Tough, Stone + Fast,
  Enraged + Fast, United + Armored and Invisible + Dark are refused). Exalted, which reads only the enemy's own sheet,
  and Adapting stay outside this rule: Armored with Adapting is a fixed floor and more against a one-type defence.
- At most one Kind and at most one Aura on a slot.
- Opposites are refused: Rich and Poor; Rotting and anything that regenerates.
- Unbreakable never goes with an affix that raises armor, magic resist, plating or insulation by a fixed amount
  (Armored, Resistant, Plated, Insulated, Iron, Holy, United). Adapting may go with it.
- Unstoppable never goes with Frostproof or Dazeproof: something must still stop it.
- Auras and Blinding never go on a swarm; United may. A unique enemy takes no affix.
- An affix that changes nothing on its enemy still loads (Fireproof on a burn-immune enemy, Blessed on one with
  nothing to strengthen). Only the two checks that exist today stay, Exalted's and Jamming's.

### Names and wording

- The name lists affixes in a fixed order, whatever order the script wrote: Rich or Poor, Aura, Trick, Stat, Proof,
  Kind, then the enemy ("Warding Fireproof Iron Knight", "Rich Huge Armored Golem", "Healing Fast Dark Runner").
- An affix's term text, which the hover popup shows, says only what the affix does and never names an answer; the
  sentences of Fireproof, Unstoppable, Warding and Taunting lose theirs. The answers are listed in this document and
  in `docs/WAVE-SCRIPTS.md`.

### Migration

Every affix written in a built-in level moves to its new name and the nearest tier, and the affected waves are
rechecked with `WavePowerReport`. Old keywords are removed, not kept as aliases.

### Out of scope

- Affixes on spawned enemies (spawns still don't inherit them).
- Bounty changes from tiers or families; Rich and Poor remain the only bounty affixes.
- Tiers for Kinds, and single-stat affixes for physical, magic and damage-over-time taken.
- Immunity to Silence, Reveal, the Spotted marks or Radiation.
- Ideas kept for later, one line each under `TODO.md`'s "Feature ideas": Splitting (dies into two smaller copies),
  Deadly (a leak costs more lives) and Harmless (a leak costs none), the auras Hiding (allies near it are invisible)
  and Hurrying (allies near it Sprint), an affix sheet in the enemy power report (each affix's power unprepared and
  against its best answer), and a round's shared affix shown in the Waves panel.

## Interconnections

- `TODO.md` "Affix numbers are unbalanced placeholders": the numbers here are starting points for that tuning, not its
  result.
- The enemy retune entry in `TODO.md` plans harder waves through rank and affixes; it will build on these tiers.
- Every tower's signature debuff (Sunder, Crack, Unravel, Singe, Vulnerable, Toll) is what Unbreakable and the defence
  tiers are weighed against.
- The silhouette changes how the Ghost, the Skirmisher boss and everything an Eclipse or an Elite Ghost shrouds look
  while hidden, not only the new affixes.

## Constraints and open risks

- Names and the sheet must read the same in every theme and on every OS; each new affix needs a pip pictogram, and
  `TermWordingTest` holds every term's wording rules.
- The tier must be visible on the board (pip notches) and on the sheet, not only in the script.
- A level's wave scripts are parsed at load; an unknown, untiered or wrongly numbered keyword fails the load with a
  message that says why, as an affix refused today does.
- Three affixes with Rich or Poor make four words and four pips, the longest name and the widest pip row the board
  has shown; both must still fit at the smallest enemy body.
- Plating and insulation come off every single hit, and damage over time lands in small ones (a pool pulses four
  times a second, the Obelisk's field hits every tick), so even Insulated I takes nearly all of an Obelisk's field
  and of a small burn until Singe strips it. Insulated is close to a proof against those; its tiers differ mostly
  against real hits.
- Only a hit aimed at one enemy can be dodged: the Sniper's shot and its ricochet, the Aerie's missile (a dodged
  missile deals nothing and does not freeze) and the Obelisk's Sundial shadow. Burst, Mortar, Scorcher, fields and
  zones never miss, so Agile and Slippery ask nothing of them. `docs/GAMEPLAY.md` ("missiles are never dodged") and
  `docs/CONTENT.md` (the Aerie's missile "never misses") say otherwise today and are wrong against the code.
- Much of the Aerie hangs on a Freeze that lands (Rime's Unravel, the count toward a Release, Ice Wake, Shatter). A
  Frostproof enemy is to the Aerie what the freeze-immune Yeti is today; nothing about the tower changes for it.
- United counts the allies beside every enemy that carries it; a swarm of United members has to stay inside the tick
  budget.
- The silhouette is painted for every hidden enemy every frame; it has to stay inside the paint budget, and the art
  sheets are rendered again.
- Changing every built-in affixed wave shifts the measured power of those levels; the wave power report is the judge.
- Tests follow ADR 0025: mechanics are tested on fixtures, built-in affix numbers are content and get no test.

## Decisions made

- Five families: Stat, Kind, Proof, Aura, Trick.
- The word stays "affix", though every one stands before the name: it is the genre's word for a modifier on an
  enemy, and the code, the script grammar and the docs already use it.
- Only Stat affixes are tiered. Tiers are written as a number suffix (`armored3`); the name stays plain, the pip shows
  notches and the sheet a numeral ("Armored III"). No tier word in the name: no pair of words reads well before every
  affix.
- Armor, magic resist, plating and insulation climb with rank; shares (resilience, agility, tenacity, spirit, health,
  speed, regeneration) follow the tier only, at +25 / +50 / +100 for the four stats.
- Kinds have no tier: one strength, one fixed weakness, one Kind per slot.
- Stat and Kind affixes give fixed numbers; the damage-mix behaviour lives only in Adapting, which may be combined
  with any of them and gives plating or insulation as well as armor or magic resist, so a defence of one damage type
  meets the strongest of both.
- At most three affixes per slot, Rich and Poor not counted, no stat changed twice, one Aura per slot.
- Unbreakable stays a full immunity, guarded by never standing beside an affix that raises a defence by a fixed
  amount.
- An affix that changes nothing on its enemy is allowed; no new load checks for it.
- Stealth is one permanent **Invisible** in the Trick family, not a tiered timed affix; the Dark Kind keeps a timed
  invisibility.
- Every invisible enemy is a ghost-like silhouette with its badge and pips, clickable, the same for every source.
- New tricks: Enraged, Blinding (a 6 s field, never on a swarm), United (allowed on a swarm; +5 to +20 armor and
  magic resist per ally). Splitting, Deadly,
  Harmless and new auras are left out.
- The name has a fixed order: Rich or Poor, Aura, Trick, Stat, Proof, Kind, enemy.
- Hover text never names an answer, on old and new affixes alike; this document and `docs/WAVE-SCRIPTS.md` do.
- Renames: Hulking to Huge, Elusive to Agile, Withered to Rotting, Mending to Healing, Vengeful to Screaming,
  Coldblooded to Frostproof (now an immunity), Steadfast to Dazeproof (now an immunity).
- New names: Resistant, Insulated, Resilient, Stubborn, Blessed, Fast, Tough; Iron, Holy, Stone, Hardy, Slippery,
  Dark, Wild; Poisonproof, Bleedproof, Hexproof, Unbreakable; Adapting, Invisible, Enraged, Blinding, United.

## Open questions

- None at product level; the numbers above are starting values for the balance pipeline.

---

*After planning and implementation, update this document rather than deleting it: mark it implemented, prune
resolved open questions, and either promote deferred scope to a new request or note it's still wanted for a later
version.*
