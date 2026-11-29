# Feature Request: Affix families

## Summary

Rebuild the enemy affixes into five families with one structure, simple English names and three tiers for the
numeric ones, so that every enemy stat can be raised by an affix and each affix tells the player what to bring.
Affixes should change which towers the player builds, not only how much damage a wave needs.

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
  dominates) exists and is used by enemy content, not by any affix.
- Coldblooded and Steadfast shorten Freeze and Daze (`ShortenedEffectTrait`); Fireproof and Unstoppable are immunities
  (`ImmunityTrait`). No affix answers Poison, Bleed, hexes or the stat-shred marks (Sunder, Crack, Unravel, Singe).
- Invisibility exists as the `INVISIBLE` effect and the `STEALTH` stat (only full stealth matters); the Ghost boss
  already fades out for part of every few seconds.
- The affixed enemy's name is its affix titles before its own ("Armored Knight"); the board shows one pip per affix
  beside the rank badge, drawn from `AffixPictograms`, and `PictogramCatalogueTest` requires a pictogram for each.
- `TODO.md` "Affix numbers are unbalanced placeholders" says every affix number is untuned and should be tuned with
  `EnemyPowerReport` and `WavePowerReport`.
- Built-in levels use affixes in about 90 places; `armored` alone 17 times, `warding` 16. `BenchScenarios` builds
  scenarios with `ELUSIVE` and `REGENERATING`.
- `docs/WAVE-SCRIPTS.md` says "No affix changes the bounty", which Rich and Poor already contradict.

## What this feature adds

### Families

Each family answers one question the player asks when the wave preview names an affix.

| Family | Question | Tiered | Notes |
|---|---|---|---|
| Stat | Where is it tougher? | yes | one stat each, named after the stat |
| Kind | What should I bring? | yes | several stats and one fixed weakness that names the counter |
| Proof | Which tower stops working? | no | immune to one tower mechanic; every proof leaves an answer |
| Aura | What does it do to the others? | no | scales with rank; never on a swarm |
| Trick | How does it play differently? | no | behaviour and loot |

### Tiers

- A tiered affix comes in three tiers: I (weak), II (medium), III (strong). A wave script writes the tier as a number
  after the word: `armored1`, `armored2`, `armored3`. A tiered word without its number is a load error.
- The name stays the plain word ("Armored Knight"); the board pip shows the tier as one to three notches; the sheet
  reads "Armored III".
- Each tiered affix has one strong value, its tier III at Boss. Tier I is a quarter of it, tier II half.
- Where it scales with rank, every tiered affix shares one rank ladder: Grunt 25%, Soldier 40%, Veteran 60%, Elite
  80%, Boss 100% of its tier's value. Armored III reads 100, 160, 240, 320, 400. Affixes measured in shares of health
  or speed don't scale with rank.
- The strong tier is meant to be felt: +400 armor is fine because so much in the game lowers armor and raises damage
  taken.

### Stat family (tiered)

Fixed numbers, readable before the wave; none of them adapt to the damage mix.

| Stat | Affix | Keyword | Tier III at Boss |
|---|---|---|---|
| Armor | Armored | `armored` | +400 armor |
| Magic resist | Resistant | `resistant` | +400 magic resist |
| Plating | Plated | `plated` | +40 plating (points per physical hit) |
| Insulation | Insulated | `insulated` | +40 insulation (points per magic hit) |
| Resilience | Resilient | `resilient` | +100 resilience (crit immune) |
| Agility | Agile (was Elusive) | `agile` | +100 agility |
| Tenacity | Stubborn | `stubborn` | +100 tenacity |
| Spirit | Blessed | `blessed` | +100 spirit; a load fails if the enemy has nothing it strengthens |
| Regeneration | Regenerating | `regenerating` | 1% / 2% / 4% of its health a second by tier |
| Move speed | Fast | `fast` | x1.15 / x1.3 / x1.6 speed by tier |
| Health | Tough | `tough` | x1.25 / x1.5 / x2 health by tier |
| Stealth | Sneaky | `sneaky` | invisible 1 / 2 / 3 s of every 8 s by tier |

### Kind family (tiered)

Strengths follow the tier and rank ladder; the weakness is the same at every tier and rank.

| Kind | Keyword | Strengths, tier III at Boss | Weakness | Player answer |
|---|---|---|---|---|
| Iron | `iron` | +250 armor, +25 plating | +25% magic damage taken | magic |
| Holy | `holy` | +250 magic resist, +25 insulation, +50 spirit | +25% physical damage taken | physical |
| Stone | `stone` | -30% physical and magic damage taken, +60 resilience | 80% speed | time in range, damage over time |
| Hardy | `hardy` | -50% damage over time taken, +60 tenacity, 1% health a second regeneration | -50 resilience (crits hit harder) | big hits, crits |
| Slippery | `slippery` | +60 agility, +60 tenacity | 80% health | area damage |
| Shadow | `shadow` | invisible 2 s of every 8 s, +40 agility | +25% magic damage taken | Reveal, area damage |
| Wild | `wild` | x1.3 speed, 2% health a second regeneration | -50 agility (never dodges, crits come more often) | crits, burst |

Together, Stat and Kind raise every enemy stat and health.

### Proof family (no tier)

`<effect>proof` is immune to that effect, named after it. Partial resistance to effects is Stubborn's job.

| Affix | Keyword | Immune to | The player's answer |
|---|---|---|---|
| Fireproof | `fireproof` | Burn | Soulfire still burns it |
| Frostproof (replaces Coldblooded) | `frostproof` | Freeze | Ruby ice holds the freeze-immune |
| Dazeproof (replaces Steadfast) | `dazeproof` | Daze | Freeze still stops it |
| Poisonproof | `poisonproof` | Poison, Blight | other damage over time |
| Bleedproof | `bleedproof` | Bleed | the hit itself |
| Hexproof | `hexproof` | Doom, Blight, Backlash | the Stormcaller and other towers |
| Unstoppable | `unstoppable` | Chill, Tar, Drag, Anchor | Freeze and Daze still stop it |
| Unbreakable | `unbreakable` | Sunder, Crack, Unravel, Singe | Vulnerable, Toll, Expose and raw damage |

### Aura family (no tier)

Unchanged in what they do: Commanding, Warding, Jamming; Mending becomes **Healing** (`healing`); Vengeful becomes
**Screaming** (`screaming`): its death scream sends the allies near it running.

### Trick family (no tier)

Hulking becomes **Huge** (`huge`), Withered becomes **Rotting** (`rotting`, which frees the clash with the Wither
effect); Shielded, Taunting, Exalted, Rich and Poor stay. New: **Adapting** (`adapting`) takes over the damage-mix
behaviour Armored and Plated drop: armor or magic resist against whichever damage type the level dealt most, nothing
at an even split, up to +400 at Boss (on the rank ladder) for a one-sided defence.

### Combination rules

- A slot carries at most **three** affixes, its brackets' included, none twice.
- No two affixes on a slot change the same stat (health and speed count as stats). This replaces the hand-written
  stat pairs (Armored + Iron, Huge + Tough and Stone + Fast are refused). Exalted reads only the enemy's own sheet and
  stays outside this rule.
- Opposites are refused: Rich and Poor; Rotting and anything that regenerates.
- Unbreakable never goes with an affix that raises armor, magic resist, plating or insulation.
- Unstoppable never goes with Frostproof or Dazeproof: something must still stop it.
- Auras never go on a swarm; a unique enemy takes no affix.

### Migration

Every affix written in a built-in level moves to its new name and the nearest tier, and the affected waves are
rechecked with `WavePowerReport`. Old keywords are removed, not kept as aliases.

### Out of scope

- Affixes on spawned enemies (spawns still don't inherit them).
- Bounty changes from tiers or families; Rich and Poor remain the only bounty affixes.
- New auras, and immunity to Silence, Reveal, the Spotted marks or Radiation.

## Interconnections

- `TODO.md` "Affix numbers are unbalanced placeholders": the numbers here are starting points for that tuning, not its
  result.
- The enemy retune entry in `TODO.md` plans harder waves through rank and affixes; it will build on these tiers.
- Every tower's signature debuff (Sunder, Crack, Unravel, Singe, Vulnerable, Toll) is what Unbreakable and the defence
  tiers are weighed against.

## Constraints and open risks

- Names and the sheet must read the same in every theme and on every OS; each new affix needs a pip pictogram, and
  `TermWordingTest` holds every term's wording rules.
- The tier must be visible on the board (pip notches) and on the sheet, not only in the script.
- A level's wave scripts are parsed at load; an unknown or untiered keyword fails the load with a message that says
  why, as an affix refused today does.
- Three pips and three words make the longest name and the widest pip row the board has shown; both must still fit at
  the smallest enemy body.
- Changing every built-in affixed wave shifts the measured power of those levels; the wave power report is the judge.
- Tests follow ADR 0025: mechanics are tested on fixtures, built-in affix numbers are content and get no test.

## Decisions made

- Five families: Stat, Kind, Proof, Aura, Trick.
- Tiers are written as a number suffix (`armored3`); the name stays plain, the pip and the sheet show the tier.
- Stat and Kind affixes give fixed rank-based numbers; the damage-mix behaviour lives only in Adapting.
- At most three affixes per slot, with no stat changed twice.
- Every Kind carries one fixed weakness.
- Renames: Hulking to Huge, Elusive to Agile, Withered to Rotting, Mending to Healing, Vengeful to Screaming,
  Coldblooded to Frostproof (now an immunity), Steadfast to Dazeproof (now an immunity).
- New names: Resistant, Insulated, Resilient, Stubborn, Blessed, Fast, Tough, Sneaky; Iron, Holy, Stone, Hardy,
  Slippery, Shadow, Wild; Poisonproof, Bleedproof, Hexproof, Unbreakable; Adapting.

## Open questions

- None at product level; the numbers above are starting values for the balance pipeline.

---

*After planning and implementation, update this document rather than deleting it: mark it implemented, prune
resolved open questions, and either promote deferred scope to a new request or note it's still wanted for a later
version.*
