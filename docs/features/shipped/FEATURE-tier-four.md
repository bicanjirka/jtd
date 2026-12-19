# Feature Request: Tier IV

> **Status: implemented** (2026-12-19), its mechanics; its numbers wait for the balance iteration. The owner
> settled this design over sessions held 2026-12-17 and 2026-12-18 and approved it
> whole on 2026-12-18, after the planning session's review. The plan is `docs/plans/shipped/tier-four.md`; its decision table
> lists what the review added. Every number marked *guess* is a starting value, not a decision: the plan's
> `tier-four/values.md` holds them all. This feature builds the mechanics; the balance comes in a later iteration (see
> "Decisions made").

## Summary

Tier IV spreads the power the game already has over one more tier; it adds none. Today almost all of a defence's
growth comes in Tiers II and III. With this feature Tier III gets weaker, and each tower's dearest Tier III power moves to
Tier IV, reworked into nodes and spells that make the tower more itself. A team bought whole through Tier IV should
hold about what a team bought whole through Tier III holds today. Every tower should be worth building for its own
reason: no tower or build is the best answer everywhere, and none has no reason to be built.

## Current state (what exists today)

Measured 2026-12-17 on `7b4f470ad`. Strength is counted in Walkers: how many plain Walkers of a mixed wave a defence
holds. The "team" is six towers (all but the Beacon), each bought whole to the tier.

- **The team spikes in Tier III.** Team strength: bare 14.6, Tier 0 28, Tier I 93, Tier II 337, Tier III 2337 (x6.9
  over Tier II). The towers measured one by one only double from II to III; the rest is effects that multiply each
  other. With Executioner and Killing Spree instead of Headhunter and Heavy Rounds the same team holds 2674.
- **Each tower's dearest Tier III node taken out** (Heavy Rounds, Hard Stones, Rich Mix or Fusion, Blue Flame, Quick
  Brood or Sharp Sting II, Deep Toll or Knell): the team holds 931, about halfway between Tier II and III.
- **Tower against tower, one bench lane:** the Obelisk reads as the best buy at every tier, the Aerie deals 1.8 times
  the Sniper's single-target damage per credit, the Burst pays best bare and worst at II and III, the Mortar is weak
  bare. Corrected for range on the real boards (one bench lane passed once flatters short range), the Obelisk is level
  with the Sniper (1.06), the Scorcher (0.81) and the Burst (0.77) are behind.
- **Gates:** Tier III opens at 200 XP, Tier IV at 500 XP, the same on every level; gates belong to the towers. On the
  2026-12-16 best plays, credits run out before XP does: a 350 gate would have blocked none of the 18 dearest Tier III
  purchases, a 500 gate two.
- **Tier IV holds little today.** No tower has a paid design built for it; the tier row header draws only "III" in a
  smaller font, so "IV" does not line up.
- **Free nodes:** each tier from I upward has one free node; the upgrade tree forbids a Tier 0 node that gives
  anything. Round nodes change a number and square nodes add an ability.
- **Cluster switches** today sell back what came after the old pick, so a follow-up is paid again after a switch
  (Doom with Reckoning, Blight with Blight Cloud, Headhunter and Heavy Rounds, Executioner and Killing Spree).
- **The Beacon** fights nothing. Its Lantern and Lit only work through paid nodes; Reveal works in code (the lower
  stealth wins, so Reveal beats every kind of hiding) but looked broken in play, likely because the light covers little
  of a lane and shrouds hide a Ghost again soon after it leaves.
- **Abilities:** the Burst's spells charge an ability bar (`AbilityCharge`); interrupting hits exist in code and no
  tower uses them.
- **Payload grounds** of the Mortar are rows in two tables (shell kind, ground kind) over shared pulse code; the frost
  ground has the only special cases: it hits directly instead of feeding a pool, and it counts pulses to freeze, the
  count starting over when an enemy leaves the patch.
- **Damage types:** Shadow passes shields, plating and insulation; Bleed passes armor and plating; damage over time
  passes shields. Three penetration stats are used by no node (`ARMOR_PENETRATION`, `MAGIC_PENETRATION_FLAT`,
  `FLAT_PENETRATION`).
- **Tools:** the full `EnemyPowerReport` run fails ("keeperOfHours is to stand at Point[x=7, y=5], which is not on
  it"). The bench's `boss` scenario is one Champion Walker, not a real boss. `/jtd-tower-retune` stops at Tier III and
  keeps each tower's old power ratio to the Sniper. The stored plays name node ids.
- **Painting:** a full board takes about 12 of the allowed 16 ms at 2x; three boss fights are over budget.
- `docs/CONTENT.md` says the Mortar costs 35; the code says 30.

## What this feature adds

### Common parts

- **The gate:** Tier IV opens at **350 XP** on every level (*guess*).
- **Tier III gets weaker:** one dear node per tower moves to Tier IV, as a node or melted into a new one. Reckoning
  and Deep Toll lose about half of what they add.
- **Power budget, alone in Walkers** (*guesses*; Tiers 0 to II stay as measured but for small fixes):

  | | III today | III new | IV new |
  |---|---|---|---|
  | Sniper | 35 | 25 | 36 |
  | Burst | 25 | 18 | 31 |
  | Mortar | 32 | 19 | 29 |
  | Scorcher | 25 | 20 | 29 |
  | Aerie | 31 | 17 | 27 |
  | Obelisk | 53 | 36 | 50 |
  | **Team** | 2337 | 930 | 2300 |

  The Sniper's finishers each get a target at Tier IV, about 1280 credits: about 2330 with Headhunter (429 on the
  Champion Walker, as today) and about 2500 with Executioner. The Beacon cannot be judged by the bench: it should
  multiply the team on hidden and jamming waves and pay for itself elsewhere.
- **Range is corrected in the measurement, not in the game:** the price report gets a factor per range from the real
  boards and every target is judged on the corrected value. No new player rule.
- **Every tier has a free node, Tier 0 too**, for the tower's signature behaviour, so everything a tower has beyond
  plain stats is a node. Free nodes are drawn as a rhombus with a glyph of what they give; the numerals I to IV appear
  only in the tier row header, and IV lines up with I to III. Tier 0 free nodes: Sniper Steady Aim, Burst Splash,
  Mortar Heavy shells, Scorcher Oil, Aerie Freeze, Obelisk Drag, Beacon Lantern. The paid Steady Aim and Lantern go;
  prices and stats stay as they are.
- **A switch carries the follow-up:** follow-ups of a cluster form a cluster of their own, and switching a member
  switches the owned follow-up with it, free. One rule for every tower.
- **Damage clean-up, no new damage type:** the three rules above stay (only the Templar's Divine Shield stops what
  passes shields). The penetration stats no node uses go. Executioner kills outright instead of dealing damage past
  armor. Silver Round and Flint Stones keep their plain penetration.
- **Crack, Singe, Sunder and Unravel stack to 20**, one limit for all.
- **The buy popup gets two rows:** "Free" (what the tower applies from its free nodes of every tier) and "To buy" (a
  hand-picked list of at most six). Row 1: Sniper Steady Aim, Sunder, Pursuit; Burst Splash; Mortar Heavy, Crack;
  Scorcher Oil, Singe; Aerie Freeze, Unravel, Alarm; Obelisk Drag, Toll; Beacon Lantern, Lit. Row 2 is set once the
  trees are built. Its text: what the tower does, then when to build it, in two short sentences (drafts below, not
  yet read by the owner).
- **Every mechanic is built, with starting values, not balanced.** Every number the balance will move (each knob
  above, prices, gates, charges) is a named value that is easy to find and change, and is listed in one place for the
  balance iteration that follows. Values the design left open are set by the planner, as well as the measurements in
  hand allow.
- **Tier IV is built with the simplest art** that reads well, creatures and spells too. Neither the art nor the
  balance is final: the visual polish (`/jtd-visual-polish`) and the balance come later, not as part of this feature.

### Identity cards

| Tower | Lore | Player does | Strength | Weakness kept | Peaks | Waves that call for it |
|---|---|---|---|---|---|---|
| Sniper | Patient marksman, deadlier the longer they fire | Long view of the lane, keeps it firing | One strong enemy; magic resist does not matter | Groups; hidden | IV | Elites and bosses |
| Burst | Cheap stone thrower until storm or curse moves in | Builds early, picks Stormcaller (crowds) or Hexer (one strong enemy) | Cheapest; groups | Plating; alone on one target | bare and 0, again at IV | Sandling and Raindrop swarms |
| Mortar | Old siege gun; the next shell decides the shot | Chooses shells, stands back from the lane | Long range, packs, lasting ground | Fast, hidden, close | III | Slow columns, Knights behind a Timekeeper |
| Scorcher | Furnace that burns all it reaches, then refills | Placed at a bend | Plating; hidden in its cone | Very short range; pauses to refill | II | Golems, plated Knights |
| Aerie | Nest whose birds catch whoever would escape | Safety net | Stops single runners | Groups; immune to Freeze; modest damage | III | Runners, Couriers, Hornets |
| Obelisk | Old stone; near it time gets heavy | Builds a kill zone round it | All in its field slower and weaker, hidden too | Tiny range; magic resist; little alone | I, then as a partner | Long mixed, armored or hidden columns |
| Beacon | Lighthouse: fights nothing, shows everything | Lights where its towers stand | Hidden, jams, teaching young towers | No damage; idle when nothing hides or jams | when the wave hides or jams | The Rift's Ghosts and Eclipses, jamming Rainclouds |

A weakness is never repaired by a node.

Buy popup drafts:
- **Sniper:** Hits one enemy at a time, faster the longer it keeps firing. Build it with a long view of the path, against strong enemies.
- **Burst:** Throws stones that burst among a crowd. Build it early, then teach it storms or curses.
- **Mortar:** Drops heavy shells on groups from far away. Build it back from the path, against slow crowds.
- **Scorcher:** Burns everything in front of it until its oil runs out. Build it at a bend, against plated enemies.
- **Aerie:** Freezes whoever would escape first. Build it as your safety net, against fast enemies.
- **Obelisk:** Slows and weakens every enemy close to it, hidden ones too. Build it where your other towers aim.
- **Beacon:** Never attacks; its light shows hidden enemies and shields towers from jams. Build it among your towers when enemies hide.

### Sniper

| Tier | Free | Paid |
|---|---|---|
| 0 | Steady Aim | Rifling; cluster Ricochet: Always / On crit |
| I | +1 range | Fourth Shot; Deadeye; Aim: Deep Breath / Keen Eye |
| II | Sunder | Exposing Crits; Hard Rounds; Ammo: Silver Round / Hollow Point |
| III | Attack speed | cluster Heavy Rounds / Killing Spree; Snap Shot |
| IV | Pursuit | Finisher: Headhunter / Executioner; Long Shot |

Gone: Hemorrhage, the paid Steady Aim, Unbroken Aim. Heavy Rounds leads to Headhunter, Killing Spree to Executioner.

| Node | Rule | Knobs (*guesses*) |
|---|---|---|
| Ricochet, Always | every shot hops once to an enemy within 3 cells; the hop carries the shot's stats and can crit | 75% |
| Ricochet, On crit | a crit hops; a hop that crits hops on, each weaker than the one before, never back to an enemy already hit | 75%, at most 3 hops |
| Hollow Point | as today, and its hit Bleeds | 10% of the damage dealt a cell |
| Snap Shot | charged by landed hits; full, the first visible enemy in range that starts a cast is shot at once by a separate shot, always a crit, which breaks the cast. Outside the reload, Steady Aim and the Fourth Shot count; two Snipers never spend it on one cast | 10 hits |
| Pursuit | a target that leaves the range is shot at twice more, before any other target; ends if it dies, hides or the tower is stopped | 2 shots |
| Headhunter: Grudge | aims at Elites, Champions and Bosses first; each hit on them that does not crit adds damage, a crit uses it all up; kept when the target changes, ends with the wave | 20% a hit, up to +100% |
| Executioner | a crit that leaves an enemy up to Elite under the line kills it; Champions and Bosses are spared | 10% of health |
| Long Shot | a spell charged by hits: the rifle falls silent and draws a line across the map to the healthiest visible enemy at any distance, then one huge shot hits it and a share everyone on the line | 25 hits, 2 s of aim |

Refused: taking away or ignoring Resilience; executing Champions.

### Obelisk

**Lore:** time runs thick around an old stone. For everyone near it the sun circles in seconds, and the days they lose
weigh on them: that weight is Toll. A rune carved into the stone says what that time does to them.

| Tier | Free | Paid |
|---|---|---|
| 0 | Drag | Wide Field; Hum |
| I | Toll | Sundial; Hush; Quick Toll; Deep Pull |
| II | +5 damage | cluster Runestone: Stillness / Ages / Shadow |
| III | +10% Drag | Moon Shadow (needs Sundial); Wide Field II (was Tier II) |
| IV | Toll fades slower outside the field | Payoff: Deep Toll / Knell (needs any rune); Yesterday (needs Sundial) |

Gone: Burden, Gravity, Umbra, Deep Shadow, Swift Shadow, the 60% Drag limit.

| Part | Rule | Knobs (*guesses*) |
|---|---|---|
| One clock | a day is one full turn of the Sundial's shadow, counted from the wave's start, so all stones are in step; noon starts a day. Player texts say seconds, never "a day" | 5 s a day |
| Toll | the field builds a stack every 2 s; Quick Toll makes it faster | 2 s; Quick Toll 1.5 s |
| Sundial | turns all the time once bought; every enemy it passes, hidden ones too, takes Shadow damage and a Toll; nobody is revealed and nobody can dodge it. One sky: however many stones, an enemy takes at most one Toll from the sun and one from the moon per turn | 33 damage, 4 cells |
| Runestone | every fifth Toll an enemy takes, from any source and any stone, strikes the rune of every stone whose field or shadow reaches it, the same rune once; a strike takes no Toll away; a rune sign over the enemy fills in five parts | every 5th |
| Rune of Stillness | strike: Daze | 1 s |
| Rune of Ages | strike: for a while what is put on the enemy lasts longer (Tenacity down; fuel and poison come in stronger instead), and the field's slow stays after it leaves. Ages is the only thing in the game that lowers Tenacity | 15%, 5 s; slow stays 2 s |
| Rune of Shadow | strike: Shadow damage, 3 Crack and 3 Singe for 5 s | 40; 3 stacks |
| Moon Shadow | a second shadow opposite the first; hits like it and gives a Revealed enemy 5 Toll | 5 |
| Deep Toll | Toll builds to 10; Drag keeps one limit for every build | 50% Drag limit |
| Knell | every noon the rune strikes everyone in the field, outside the count; no damage of its own | every 5 s |
| Yesterday | every seventh day the sun runs backward: each enemy its shadow passes is put back 1 s for each Toll it carries, at most 5 s; once that day, however many stones; never a Boss. Seven notches on the stone fill up, three are full when a wave starts | at most 5 s |
| Free IV | Toll fades a stack in 3 s instead of 1 | 3 s |

Refused: the stone revealing enemies by itself; Toll that only slows. Wanted: each rune node's glyph is the rune on the
stone; Ages needs a new rune.

### Burst

| Tier | Free | Both sides | Stormcaller | Hexer |
|---|---|---|---|---|
| 0 | Splash | Long Throw; Flint Stones | | |
| I | Spells leave Vulnerable (was II) | | Stormcaller; Arc | Hexer; Doom / Blight |
| II | Wider blast (was I) | Long Throw II | Chain Lightning / Wild Arc; Conductor | Reckoning / Blight Cloud (follow-up cluster); Contagion |
| III | Attack speed | Hard Stones, weaker | Shockwave / Thunderstrike; High Voltage; Feedback | Twin Hex; Soul Harvest; Choking Hexes / Backlash (a cluster) |
| IV | Spell bars start full | Charged Stones | Storm Cloud | Effigy |

Gone: Sharp Stones.

| Part | Rule | Knobs (*guesses*) |
|---|---|---|
| Charging | the spell bars get the damage the passive dealt, as its spark or soul lands at the tower; the table of four enemy sizes goes | 100 damage a unit |
| Static | stones and the Arc leave a stack; stacks go off as the enemy falls under the line, below it every hit discharges at once | 10% health, 15 points |
| Charged Stones | each hit adds a stack, for Static and Soulbrand | 10 (1 without the node) |
| Doom | a Hexer holds one at a time, two with Twin Hex; pays exactly its share of what it recorded, nothing raises or lowers it again. The health bar shows the part it will take, all of it with a skull when it will kill | 50%, Reckoning 100% |
| Contagion | the only way a hex jumps: whole, a Doom with its record, to the nearest enemy without one | 1.5 cells |
| Backlash | whatever would restore the enemy strikes for what it would have given, when it would have given it; the pool stays | 400 points |
| Hard Stones | plain damage | +3, about 25 credits |
| Storm Cloud | forms over the thickest crowd in range, drifts with it, also out of range; each bolt strikes the healthiest enemy under it, leaves Static and starts the tower's Arc. Goes on while the tower is frozen | 5 Sparks, 6 s, a bolt a second, 20 points, 1.25 cells |
| Effigy | binds the highest rank in range; it also takes a share of the health every other enemy round it loses, whoever dealt it; the area moves with it; casts only when others are near; one Effigy per enemy, and what it passes on is never passed on again | 5 Souls, 6 s, 25%, 2 cells |

The names Storm Cloud, Effigy and Charged Stones are settled.

### Aerie

**Lore:** a dark gem takes root in the nest (Ruby or Shade); at Tier IV it takes over (Bloodstone) or the tower is
cleansed (Moonstone, today's unused "White" look).

| Tier | Free | Paid |
|---|---|---|
| 0 | Freeze | Deep Freeze; Wide Comb |
| I | Hunt radius, missile speed | Release; Sharp Sting; Wide Comb II |
| II | Unravel on every hit | Ruby / Shade; Feeding; High Perch; Deep Freeze II |
| III | Accuracy | Ice Wake / Shatter; Rich Brood; Quick Brood / Sharp Sting II, each at about half |
| IV | Alarm | cluster Moonstone / Bloodstone, both need Ruby or Shade |

| Part | Rule | Knobs (*guesses*) |
|---|---|---|
| Unravel | every hit leaves a stack, frozen or not | |
| Quick Brood / Sharp Sting II | stay in III at about half, price about half | +25% loads / +12 damage |
| Alarm | while any enemy is within reach of an exit, the nest loads faster; it also charges both spells | 8 cells, 50% |
| Moonstone | every special place is a White missile: the second missile's damage, no special power; more places, so a bigger Release | +4 places |
| Moonstone's spell, the eagles | charged by freezes; they fly fast to the next enemy about to leave and carry it back along its lane, anyone but a Boss; in flight it can be hit and is Airborne; two towers never spend an eagle on one enemy | 80 freezes, 8 cells, 3 cells a second |
| Bloodstone | Ruby and Shade each have a place: Frost, Ruby, Shade; with Rich Brood Ruby, Shade and no Frost | |
| Bloodstone's spell, the shockwave | charged by freezes; a slow ring over the whole map; each enemy it passes is frozen for the tower's freeze time, immune ones too, through shields, cannot heal as long, takes one Unravel and the spell's damage. Its freezes count for Release and Feeding, not for its own charge | 40 freezes, 2 to 3 cells a second, 50 points |
| Charge | both spells keep their charge from wave to wave, one held at most | |

A tower wears its last look only: Aerie, then Ruby or Shade, then Moonstone or Bloodstone. Refused: ice that turns to
bloodstone and raises damage taken; each wave opening with a Release; a Moonstone without a precondition.

### Mortar

| Tier | Free | Paid |
|---|---|---|
| 0 | Heavy shells | Big Bore; Predictive Fire; Wide Crater / Packed Charge (Heavy on the left) |
| I | Crack | Concussion / Shrapnel; Napalm / Tar / Cryo; Flare |
| II | Range | Overcharge; Heavy Rack / Aftershock (Hard Casings goes); Coated Shells; Deep Crack |
| III | Attack speed | Barrage / Carpet Bombing / Quick Load; Lasting Mix |
| IV | Crack doubled (2 stacks, 4 with Deep Crack) | Fusion / Rich Mix (from III); Fire for Effect (needs Flare) |

| Part | Rule | Knobs (*guesses*) |
|---|---|---|
| Aftershock | a Normal or Flare shell's ground bursts again a moment later for part of its damage; damage only | 1 s, 75% |
| Fire for Effect | a landing Flare calls the next shells of the magazine onto it, at no reload; its text says so. A called shell calls nothing | 3 shells |
| Nuke | stays at today's weight; Radiation deals damage every second to every enemy on the board. It must not kill in one shot, and Nukes stay rare. The Nuke road is judged on real levels | 1.7 Heavies, Radiation 50 a second |
| Fusion | no new rule | |
| Napalm | burning ground | 26 a pulse |
| Tar | poison ground with a slow, and Wither: no regeneration while on the tar | 22 a pulse |
| Cryo | every 4th pulse of frost an enemy takes while not frozen freezes it; a frozen enemy takes three times the frost's damage | 6 a pulse, 18 on the frozen; freeze 1.5 s |
| Lasting Mix | as today | +3 s |

Payload balance means none leads early, mid and late at once: Cryo early, Tar in between and against healers, Napalm
late is the intended shape. Each payload is defined in as few places as possible, with no special case for one kind.
Refused: a Nuke that carries the Heavy rider; Fire for Effect answering a Nuke; Ranging Shots; a Cryo that freezes
once per patch (it made Lasting Mix worthless to the Cryo); a wider ground instead of a longer one.

### Scorcher

**Lore:** the Scorcher pours what its tank holds. It starts on Oil; at Tier II it takes a Captive and burns what it
drains from it. At Tier IV the captive breaks loose. The tower owns the tank, its nozzles and how much it holds; the
fuel owns damage, flow and refill (tower nodes add to them) and what its fire does. Tank stats are Tank, Flow and
Refill; the bar shows the fuel's name; "fuel" stays the word for what an enemy's pool holds.

| Tier | Free | Paid |
|---|---|---|
| 0 | Oil (today's stats) | Hot Flame; Long Stream |
| I | Singe | Wide Nozzle; Long Nozzle; Core |
| II | Refill | cluster Captive: Daemon's Blood / Dragon's Breath / Yeti's Breath; Hot Flame II |
| III | Tank, refill, Flame 8 | Blue Flame (half); the captive's first node, hidden until that captive is owned |
| IV | Deep Singe (2 stacks a stream) | Blue Flame II (the other half); the captive's second node; Unchained (needs a Captive) |

Gone: Heatstroke, Thermal Shock, the Tier III cluster they formed.

| Part | Rule | Knobs (*guesses*) |
|---|---|---|
| Daemon's Blood | Soulfire, hot, slow refill | Flame 27, flow 43, refill 29 |
| Dragon's Breath | Burn, weak, almost never stops (its Flame a share of the tower's, as today). Never lets go: it turns as normal; when the enemy it holds walks out of reach, the breath stretches after it, narrower and longer while the breath lasts, and snaps back when the enemy dies, hides, gets past the longest stretch, or the breath ends. Texts say "holds its prey", never "escaping" | Flame x0.8, flow 12, refill 180; 2x reach over 2 s, a third of the width |
| Yeti's Breath | every half second in the stream its Flame as magic damage at once, and Chill; no pool, so it reveals no Ghost (accepted) | Flame as Oil's, Chill 40% for 2 s |
| Daemon: Torment (III) / Possession (IV) | Torment: Daze each second on an enemy whose Soulfire holds enough. Possession: a burning enemy that dies passes the Soulfire it still holds, once, to the nearest enemy | 80, Daze 0.35 s; 2 cells |
| Yeti: Cold Snap (III) / Shatter (IV) | Cold Snap: freeze after staying in the stream. Shatter: the Aerie's rule, ice that ends bursts on enemies close by | 4 pulses, 1 s; 8 points within 1 cell |
| Dragon: Terror (III) / Scorched Earth (IV) | Terror, merged with today's Meltdown: armor and plating feed the dragon's Burn, and a Burn that holds enough Dazes, so plated enemies are dazed more. Scorched Earth: the line a breath lay on burns on, never laid twice on the same ground | Meltdown as today; 3 s, 10 a pulse |
| Unchained | on the house ability bar: the captive breaks loose and pours the tower's own fire, with the nodes the tower owns, where the tower cannot reach; only how and when differ. Daemon's head: Soulfire, Torment and Possession on an area. Dragon: flies a straight line over the tower across the map with Burn, Terror and the burning line. Yeti: area cold, Cold Snap, Shatter. It should stop enemies; damage alone did nothing in a team | charge by fuel burned, 800 |

Refused: the locked jet; a cold pool (Frostbite); Wrath; Brittle.

### Beacon

| Tier | Free | Paid |
|---|---|---|
| 0 | Lantern | Afterglow |
| I | Kinship | Spotlight: Searchlight / Last Light / Ringleader; Lessons: Mentor / Breakthrough |
| II | Steady Light (from I) | Edge of light: Daylight / Glare |
| III | Head Start | Sanctuary |
| IV | Longer Afterglow | Prism (from III); Watchman |

| Part | Rule | Knobs (*guesses*) |
|---|---|---|
| Self Light | no node any more: the Beacon always stands in its own light | |
| Longer Afterglow | Revealed lasts longer after leaving the light, on top of Afterglow | +3 s |
| Watchman | the light rests on one Lit tower that aims single shots (today the Sniper and the Aerie), the one with an enemy that hides in its range, longest range first; every enemy within that tower's range is Revealed. It holds that tower while such an enemy stands in its range; with none, it does nothing. A beam shows which tower. Only aiming towers, because hiding keeps every tower from aiming while area damage still reaches the hidden, and the Mortar's range would light half the map | |
| Prism | at IV; all six marks stay (Sunder, Crack, Unravel, Singe, Vulnerable, Toll). Its Toll lands on entry or once it has worn off, never each tick; every stack that lands counts toward a rune, as from any source | 2 stacks a mark, Vulnerable 1 |

Dropped: a damaging lens, the Lighthouse Lens beam, Signal Fire, Long Watch.

### Out of scope

- Balancing. No balance run is part of this feature; the balance tools' fixes (the full `EnemyPowerReport` run, a bench
  for named builds and teams, `/jtd-tower-retune` reaching Tier IV and tuning to the budget) and replaying the levels
  belong to the balance iteration that follows.
- New enemies, levels or waves. Waves and levels stay as they are; each level's boss stays about as hard as today.
- The visual polish of the new nodes, creatures and spells.
- Sharing a walk's XP among the towers it reached (`TODO.md`): it would move every gate.
- Holy damage.

## Interconnections

- `FEATURE-balance-after-next-gen-towers.md`: that pass tunes levels to the towers in code; it should run on the Tier
  IV towers, not before them.
- `FEATURE-board-clarity.md` and the shipped Mortar blasts: the new looks start simple here and are polished there
  later, by the flat style that request and `docs/UI.md` hold.
- `shipped/FEATURE-champion-rank-and-type-bosses.md`: Headhunter's Grudge and its aim reach Bosses, which overturns
  its Q4 and O3.
- ADR 0035 and the notes on Tier III and late prices: a prices-only late pass and "nothing moves to Tier IV" are
  overturned, so are "a tower's signature at Tier 0 is a bought node" and "a cluster pick sells back what came after
  the old one".

## Constraints and open risks

- **Save format:** nodes move, go and get new ids (ids follow names). The format rises; stored plays must be played
  again after it.

Facts for the balance iteration that follows, which the starting values rest on:

- **The bench sees one straight lane** with a few enemies: it cannot judge the Beacon, board-wide effects (Radiation,
  the shockwave), carrying enemies back, or how often an exit-bound rule (Alarm) runs. Those are judged on real levels.
- **Lone slowing towers read far over budget** on the bench (Cryo Mortar 60 to 71 at IV, the Yeti 33 at III); in a
  team they are under. Which figure governs a price is a tuning call.
- **Team at Tier III falls short of 930** for every captive but the Dragon; the Obelisk's team at IV runs up to 14%
  over 2330 with Yesterday; Napalm's road is about 4% over 2300.
- **Painting:** new spells, shadows, a stretching breath and many more sparks have to fit the paint budget.
- **Bosses:** Grudge doubles a Sniper's shots at crit-immune bosses; Snap Shot can break the Keeper's Turn Back Time;
  Yesterday and the eagles spare Bosses. Each level's boss must stay about as hard.
- **The engine is headless and the tick holds the order of play;** charges kept between waves and spells that go on
  while a tower is frozen are new kinds of state.
- **Readability:** every rule above is meant to read without exceptions; where a node needs one, that is a design
  question, not an implementation detail.

## Decisions made

Every rule, tree and refusal above is the owner's decision. Numbers marked *guess* are not. The owner also decided:

- Tier IV is one feature, built in phases that can ship one after another; the owner accepts each phase before the
  next starts.
- **The result is every mechanic, not a balanced game.** Like the art, the balance is not final. The builders run no
  balance harness and wait on nothing but the performance budget. Every parameter the balance will move is documented
  and easy to reach for the next balance iteration.
- **Values the design did not decide are the planner's**, set as well as the stored measurements allow (the memory
  holds every balance result). Harder calls go to the owner before implementation starts.
- The balance iteration later aims at: the team's total as today, the curve per tower in the budget, the Sniper as the
  single-target benchmark and the bare Burst as the floor, even clusters, prices that follow worth. It judges the Nuke
  road, the Beacon and the bosses on real levels (`PlayCheck`, `BossCheck`) and compares the levels with 2026-12-16.
- A short moment of play for each large new node, for the owner to judge whether it is fun.

## Open questions

- Reveal in play: one live check on the Rift (round 6).
- Agility after Tier IV: with the Sundial's shadow undodgeable, only the Sniper and the Aerie can be dodged. Not now.
- The buy popup's "To buy" row per tower: the plan holds a draft, read by the owner when Phase 4 is accepted.
