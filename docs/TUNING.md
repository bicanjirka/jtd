# Why the numbers are what they are

Read this before changing a tower's number, and write here in the commit that changes one. It holds what the code can't say: what a number is for,
what was tried instead, and what that measured. The value itself lives in the code, the rules and tools in [`BALANCE.md`](BALANCE.md), what
is done and open in the `jtd-tower-retune` skill's `PROGRESS.md`. Where an older plan gives another reason, this page wins; the Tier IV starting values
and their sources are in [`plans/shipped/tier-four/values.md`](plans/shipped/tier-four/values.md).

## How to write an entry

- One row a number or a rule: what it is for, the evidence with its date, and the refused values with what each did. A refused value is worth as
  much as the kept one: it saves the next person the run.
- Name the decision's owner when the owner made it. A guess is called a guess.
- Say what was measured: alone or team, which tier, which seeds. Figures are Walkers (`BALANCE.md`, "The final pass").
- A changed number rewrites its row; the old value moves to "refused" with its reason. No diary: git holds the order of events.
- **Commits:** numbers, prices and `StrategyBuilds` entries are one commit, new rules and code another, one tower at a time. The body of a numbers commit
  lists each number old and new; the reason goes here.

## Rules the owner set

| Rule | Why | When |
| --- | --- | --- |
| Cryo is strong early, Tar in between and against healers, Napalm late | Only the strongest slow counts, so a slow is worth less the more towers slow; burn adds up. No payload may lead early, mid and late at once | 2026-12-18, again 2026-12-23 |
| Members of a cluster cost the same, so they are about equally strong, each in the build it serves best | A player compares the picks of one cluster, and switching inside it is free | 2026-12-23 |
| The picks are also compared at the moment they are bought: the weakest holds 85% of the best with everything else the same, or its exception is stated here | A player buys node by node and never sees the whole build's figure | 2026-12-24 |
| Numbers, clusters and prices go into the game together | A strong whole tower means nothing when one of its nodes is always or never worth buying | 2026-12-24 |
| A finished tower costs about 225 credits, today's mean (175 to 275), shared among its nodes by worth | The report's own rate would take all nodes but the Beacon's from about 2,100 to 4,900 credits and with it the income of every level | 2026-12-24 |
| 80 Walkers alone and 3,000 for the team at Tier IV, within 15%, without player spells; the team ranks first | A tower is weighed by itself, a spell by its player | 2026-12-23 |
| Heavy Rack serves the Heavy and the Nuke, Aftershock the many Normals and the Heavy with Rich Mix | Each pick needs a home build | 2026-12-23 |
| Frost is one rule for the player, whichever tower gave it: Chill 40% for 2 s, twice the damage to a frozen enemy, every 4th pulse freezes for 1 s where a node lets it freeze. Damage and area may differ | Cryo ground and the Yeti share one count on the enemy, and simple rules without exceptions come first (`td.zone.Frost`). The owner allows them to part where it can't be tuned; it could | 2026-12-18 (R15), 2026-12-24 |
| Matter deals physical damage, energy and the supernatural magic: bullets, shells, bleeding, poison, radiation and the Obelisk's field against fire, frost, lightning, the Aerie, Shadow and Doom | Four fifths of what the usual team dealt was magic, so a player had no real choice between the types, and an enemy that adapts to the leading type always met magic | 2026-12-27 |
| A Flare is a Normal shell that also leaves a flare | Same damage, load, blast and Aftershock. Only Coated Shells and Rich Mix tell them apart; whether Coated Shells should is open | 2026-12-24 |
| An Air Strike's shells are fixed by the nodes, never drawn, and always cover 4 cells: Normal, Heavy, Normal; with Rich Mix always four; with Fusion one Nuke | The plain strike and Rich Mix's follow one simple rule, and the player knows what falls. A Flare takes the place of the first Normal and a payload of the second, so owning one more kind never costs a Heavy: Flare, payload, Normal, Heavy was refused, 4,100 from one cast against 5,800 | 2026-12-25 |

## Numbers in the game

| Number | For | Evidence | Refused |
| --- | --- | --- | --- |
| Napalm 26 a pulse | leading late only | | 30 led every stage; 36 with a weaker Cryo turned the payload order round (2026-12-23) |
| Fire for Effect calls 2 extra Normals, price 10 | the Normal build most | on real waves +9% with Normals, -1% with Rich Mix, within 4 points | the magazine's next 3 (tier-four plan), dearer with every Heavy |
| Long Shot deals 9 shots | lone strong enemies | how much tougher Champions the team stops, one cast every 25 s and 40 s: +18% and +11% (6 shots +11% and +8%); crowds hardly feel it, +10% against +7% every 15 s, since most of a big shot is wasted on them (2026-12-25) | three shots in a row, each unused one giving back a third of the cooldown: as strong as one shot of the same sum, and only 9 of 630 casts at the healthiest enemy gave any back |

## What a round is set to pay

Twelve rounds had a clear bonus on top of their kills until a round could be set what it pays in all. Each was set to what it really paid when
cleared with no leak, so that the change of rule moved no level's income (the owner, 2026-12-26). The bonus is now the number less what the
scripted enemies are worth.

| Level | Round | Worth | Set to pay | The clear bonus before |
| --- | --- | --- | --- | --- |
| The Coil, then The Amber Hive | 12 | 254 | 264 | 10 |
| The Last Hour | 3 | 29 | 46 | 15 |
| The Last Hour | 4 | 52 | 84 | 30 |
| The Last Hour | 7 | 77 | 119 | 40 |
| The Last Hour | 8 | 124 | 201 | 75 |
| The Last Hour | 9 | 122 | 190 | 60 |
| The Last Hour | 10 | 164 | 264 | 100 |
| The Last Hour | 11 | 162 | 261 | 95 |
| The Rift | 7 | 108 | 198 | 90 |
| The Rift | 10 | 132 | 261 | 120 |
| The Rift | 11 | 399 | 531 | 120 |
| The Storm Ridge | 7 | 109 | 160 | 15 |

Played on the build before the change and after it, the enemies killed in eight ways: every round paid its number each time, but The Rift's
round 10 before. That one paid 252, or 261 when an enemy lived on after its first hit and called others; it is set to the 261 of ordinary play.

Refused: the worth plus the bonus before. What a fight brings pays nothing in a round that is set what to pay, so nine of the twelve would have
paid less than before: The Storm Ridge's round 7 124 for 160, The Rift's round 11 519 for 531, the others 2 to 9 less.

The Amber Hive's rounds 6 and 7, and its gate of round 8, are set to pay 125, 180 and 140, bonuses of 0.45 to 0.57 of their bounty: kills alone
leave the purse short of the gates of rounds 8 and 10. Round 10 is set to pay 180 for a bounty of 52 (2026-12-28), more than the 0.6
`BALANCE.md` allows: it is one boss and his three followers, and it pays ahead for the first towers of the level's second act.

## The Amber Hive's rounds (2026-12-28)

Measured with scratch tools on the finished file. "By lot" is a defence drawn at random, of any towers and nodes, for the round's whole purse and the
XP earned by then, with every spell cast by the house or with none; "clean" loses no life. A player who chooses holds more, so these are floors.
`PlayCheck` and `BossCheck` have not played the level yet.

| Gate | Purse | Clean by lot, spells cast / none | The first draft's round, at its own purse |
| --- | --- | --- | --- |
| 8, the Golem | 631 | 238 / 47 of 1,000 | 3 / 0 of 1,000 at 521 |
| 10, the Grandmaster | 1,009 | 155 / 26 of 1,000 | 15 / 0 of 1,000 at 762 |
| 13, Hornets | 1,509 | 85 / 31 of 300 | 131 / 65 of 300 at 1,400 |
| 15, the Hive Guard | 1,926 | 139 / 57 of 300 | 149 / 71 of 300 at 1,812 |
| 16, the Warden | 2,268 | 91 / 29 of 300 | 92 / 31 of 300 at 2,221 |

| Number | For | Refused |
| --- | --- | --- |
| Round 8: an Elite Golem, `tough` (twice its health) | the first gate; who misses it loses one life, not the level | a Champion: a player in code that searches lost the life to it from three saves out of three, also with 300 credits more; `tough200` held from one save of three. `huge` is about as strong, but would not pass under the bridge |
| The Grandmaster at 12 power, with a Warding Juggernaut (Veteran) and two Menders (Soldier) | the second gate; the followers count for about as much as three points of power: by lot 53 of 300 hold him at 10 with a Juggernaut and three Menders, 87 alone | 15: one save of two held it; 20: none of two. Three Veteran Menders at 12, and two at 10: none of four saves. With round 9's bigger purse and two Soldier Menders seven of nine held 12 |
| Round 15's Hive Guard `tough25` | the gate has to bite after the breather | on the same saves plain held in 76% of the trials, `tough25` 43%, `tough50` 16% |
| Round 14's strength comes from Elites, not more bodies | pay goes with bodies, so a round that grows by count pays for its own answer | more Drones: round 15 held in 94% of the trials, from 64% |

**The brood: twice the health and wards, the same pay.** The brood (Drone, Hive Guard, Brood Nurse, Hornet, Cocoon, Larva) are clones of common enemies met
only in the second act, so they are tough by themselves (`BROOD_TOUGHNESS` 2, the owner's decision) and need no high rank to be strong enough. Their pay has a
factor of its own (`BROOD_PAY`): 1, since a swarm is many bodies. Both were played on the same rounds, from the same saves after round 10. A trial buys
at random from a save of the round before, 252 a round; two seeds, and the shares move much with which saves come through:

| | Pay x1 | Pay x2 (refused) |
| --- | --- | --- |
| Credits before rounds 13, 15 and 16 if nothing leaks | 1,497 · 1,958 · 2,300 | 1,805 · 2,709 · 3,387 |
| Room there (bank over need) | 2.15 · 1.84 · 0.71 | 2.59 · 2.54 · 1.05 |
| Trials that hold 13 clean | 59%, 53% | 65%, 62% |
| Trials that hold 15 clean | 73%, 76% | 90%, 77% |
| Trials that hold 16 clean | 55%, 38% | 76%, 67% |
| Most left unspent by one that held 14 · 15 · 16 | 647 · 740 · 662 | 1,215 · 1,406 · 1,569 |
| The same with round 12 a rank higher: 15 · 16 | 43%, 40% · 5%, 3% | 88%, 88% · 54%, 72% |

At twice the pay a defence could hold rounds 14 to 16 with most of its purse unspent, and rounds that would use it up need ranks above those the act is meant to have. No value between was tried,
since x1 did not fail. What the Warden calls (Royal Drones, Royal Nurses) stays as it was, since her fight was tuned with it, and so does the brood of The Coil. The Nurse's heal
stays the Mender's, so it is worth half as much beside the health it mends.

No tower carries the Swarming: by lot, defences with a Scorcher hold rounds 13, 15 and 16 1.5 to 1.7 times as often as those without one, those with a Burst 2 to 4 times and
with an Obelisk 1.5 to 3.2 times. So round 15's Champion is not Fireproof.
`RoundBench` on rounds 8, 13 and 15 (Tier IV teams, no spells) agrees: no whole build of the nine tried, the two of fire among them, beats the standard team by more than its error.

## The Amber Hive's spells (2026-12-29)

The numbers are the first guesses the owner gave or let be chosen; one short pass weighed them, after which the owner had the Amber's slow and stats and the Pond Splash's second half made anew.
Each figure is a defence drawn by lot (the round's
purse, the towers with the XP of that round, 100 of them, error about 5 points) fighting one round with the spell cast by the house, against the same defences without it
and with a tenth or a quarter more credits. Scratch tools; no player has played the level with them.

| Spell | Round | Clean without | With one cast | With 10% / 25% more credits |
| --- | --- | --- | --- | --- |
| Amber, -15% speed, every slow 40% stronger, -200 agility, -50 tenacity | 10, the Grandmaster | 16% | 52% | 23% / 40% |
| The same with -200 resilience in place of the tenacity | 10 | 16% | 61% | 23% / 40% |
| Amber as first built, -40% and -200 | 10 | 16% | 70% | 23% / 40% |
| Honey Wall | 8, the Elite Golem | 1% | 41% | 1% / 6% |
| Honey Wall | 10 (it leaves a Boss) | 16% | 14% | 23% / 40% |
| Archers, two casts | 13, at 45% health | 53% | 77% | 65% / 81% |
| Pond Splash | 13, at 45% health | 53% | 53% | 65% / 81% |

- **Amber is worth most on one strong enemy**, since it lasts as long as its carrier: one cast on the Grandmaster is worth more than a quarter of the purse. Its slow is small and
  makes the defence's own slows stronger (the owner's idea), its own too, which is 21% alone: 15% was taken for the round number nearest to 20% so. Tar and frost at 40% take 56%
  under it, a full Drag 70%. Tenacity took the place of resilience for what resin does (the owner's choice): what sticks to it stays, and it burns. Others weighed on the same round and defences: -40% and -100 62%, -25% and -200 50%, a plain slow of 40% alone 37%, -25% and -100 36%, the -200
  alone 32%.
- **The amber lies until the round is won, and the Grandmaster drops it as he steps off (the owner's idea, 2026-12-29); before, it lay 5 s and he kept it. Neither moves a number.**
  Weighed old against new on the same defences by lot, with a scratch tool of its own whose defences are weaker than the table's, so only compare within this: 400 on round 10 are clean
  7% without a cast, 27% with one before and 28% after (17 won, 16 lost, error 1.4 points), 29% and 30% with two; 25% more credits give 25%. His Knights walk into what he drops and
  he comes back on it or near it, so he is Ambered for 95% of his time on the board, from 100%, and 9 enemies carry it in a fight, from one.
- **Lying longer adds nothing measurable in a crowd either:** rounds 7 and 9 (300 to 400 defences, cast on the healthiest or on the front of the crowd) came out the same. The carrier is slowed, so the others
  pass it and it often dies last, with nobody behind to take the amber up.
- **The Honey Wall sets back who has climbed far and brings on who has just come in**, so it holds the one enemy a gate is about and may let a few of the crowd by: at round 8 one life
  or none lost fell from 98% to 85% of the defences while the clean ones rose.
- **The Archers** are worth 15 to 25% of the purse for both casts together. One cast deals 7,200 damage at most, before armor.
- **The Pond Splash pays only beside freezes and grounds.** Cast on a dozen or more in rounds 14 and 15 at 60% health it saved half a leak to one of 12 to 17 for the defences that
  freeze, and nothing measurable for the rest. Wet for 20 s did no better than for 10: whoever is wet has died or gone by then.
- **The moment of the splash decides its worth, and a slow added little.** The house casts it at the first five enemies round the pond, who take about 1% of the round's damage in
  the next 10 s; at the best moment they take about 7%. So a splash is weighed with its cast at the best moment, by the damage 72 defences deal at full health: the slow of
  40% for 5 s gives +0.3% (0.2) in round 15 and nothing in round 13, where 10% more credits give +4.0% (1.0, 24 defences) and +1.8% (0.5). The figures of the Pond Splash above were
  taken with the house's cast and say little of a player's.
- **Tried for the splash in scratch, round 15, best moment:** a wet enemy also losing 20% of what each wet one within a cell of it loses, +1.3% (0.4) and 0.24 leaks fewer (0.21), at 40%
  +1.9% (0.5) and 0.42 fewer (0.22); all wet carried back 4 cells, +2.2% (0.7) but 1.47 leaks more (0.51). In round 13 none of them did anything.
- **The pull into the pond (the owner's idea) is a gift to area damage, and no use without it.** Cast at the best moment of round 15 it swept 25 of 27 caught. The defences drawn by lot
  dealt +2.7% (1.1) but let 1.7 more through (0.7), at three quarters of the health 1.8 more (0.6), at 55% 0.8 fewer (1.1): the health that got through stayed the same, over more and
  weaker bodies, as shots at a heap wound many and finish few. With one upgraded Mortar by the pond, against 2.5 times the health, +3.4% (0.8) and as many leaks (1.2); with three,
  against four times, 1.3 fewer (0.8). Two seconds of Daze without the pull did nothing either way.
- **No Heal takes on a wet enemy**, since the heap lies within reach of every Brood Nurse at once: without the rule those caught were healed three times as much as on the road. Wards
  still take, so that no splash undoes the shield a boss's phase gives it.
- `LevelDefinition.fromRound` does not bring the opening of key 2 forward, so a round fought alone has to open it by itself.

## What the final pass changed

All of it is in the game since 2026-12-24, chosen pick against pick with everything else the same.
"T2 93/97" reads: at Tier II the weakest pick of the cluster holds 93% of the best alone and 97% in the team. Seeds 1-5 and 6-10 unless marked (1),
which is seeds 1-5 only. Every refused value is (1).

| Number | Before | Chosen | Why | Refused |
| --- | --- | --- | --- | --- |
| Cryo's freeze, every 4th pulse | 1.5 s | 1 s, frost's one rule | today's Cryo with a Flare is an outlier on all three wave shapes read: 161, 194 and 117 alone against Tar's 98, 102 and 75 (1) | every 6th pulse: breaks the shared count, and is no better (87, 114, 81) |
| Cryo's damage on the frozen | x3 | x2 | with 1 s: 106, 122 and 90 (1) | x3 with 1 s: 114, 132 and 95 |
| Cryo's radius, cells | 1.6 | 1.4 | 96, 110 and 78 (1), and Cryo still leads the team at Tier I (128, Tar 122, Napalm 117) | 1.3: 92, 97 and 76, no lead left alone at Tier II |
| Daemon's Blood, damage and refill | 13, -11 | 26, 0 | Captive T2 56/83 before, 96/89 after | damage 30 with today's refill: still 71% |
| Dragon's Breath, damage | x0.8 | no factor | the same cluster; a rule less | x1.2: past the Yeti |
| Yeti's Breath | 40%, x1 on the frozen, damage 0 | 40%, x2, damage -5 | x2 gives it a job beside the Aerie, whose ice it needs: Captive T3 69/90, T4 79/88 | slow 30%: parts it from Cryo; x2 without the -5: T2 82% in the team, 89 alone at T4 |
| Terror's and Torment's Daze | 0.35 s | 0.25 s | Terror gave the team +650 for 15 credits | 0.5 s: Dragon's team 3,390 against 2,779 |
| Scorched Earth's ground, a pulse while hottest | 8 | 16 | the plate ground of `d0da277c6` was worth 5 alone and nothing in the team, 13 and about even with this, beside Possession's 10 (1) | |
| Possession, Scorched Earth, Shatter of the Scorcher, extra damage | 0, 0, 8 | as today | a node has one rule; the pairs hold without it | 14, 8 and 16; 22, 20 and 8 |
| Chain Lightning, more jumps | 8 | 6 | Arc's path T2 84/95, T4 91/93. Wild Arc itself stays worth nothing to the team (+16, -48): open | Wild Arc at 16 damage a jump: a second effect on its node; every Arc at 16 instead of 12: Wild Arc still -7 and -62 |
| Reckoning, share returned | 100% | as today | against one Champion it gives the team 86 of 496 and Blight Cloud nothing, so more would bring back the boss killer it once was (the owner) (1) | 125%: Hex's End T4 84/88 in the usual fights, but 297 instead of 183 against Champions one by one; 150%: Blight falls to 83% in the team |
| Aerie's Shatter, damage | 8 | 12 | Around the ice T3 92/87, T4 93/87 | 16 and 24, or a wider burst: the lone figure grows, the team hardly |
| Ice Wake, slow | 50% | 40%, as frost, tar and the Yeti | Around the ice T3 90/87, T4 88/90 | 35%: the team loses 200 at Tier III |
| Aftershock's share | 75% | as today | in a Normal and Flare build it adds a third alone (34 to 45) and 143 to the team; not three quarters, since it bursts a second later where the enemies have walked on (1) | 100%: no need; 120%: Tar over 100 alone |
| Heavy Rack: a Heavy's ground bursts again (new rule, the owner's idea) | none | 30% of its damage | Heavy 40 to 51 | 50%: well ahead of Aftershock; 20 and 25%: 86 and 83% at Tier II, the Heavy weaker |
| Carpet Bombing, reload | x1.9 | x1.9 | Loading T3 91/92, T4 93/95 | x1.8: a lean Cryo build 151 alone; x1.6: 197 |
| Fire for Effect, shells | 3 of the magazine | 2 extra Normals | what the node adds, alone and in the team: Normal build +4 and +44, Nuke build +1 and -29 (1) | the magazine's next 2: Normal +3 and +58, Nuke +9 and +94, so it paid the builds it is not for; 3 Normals: +5 and +39, no better |
| Fire for Effect, price | 20 | 10, for now | the owner's; to be weighed again now that it calls Normals | |
| Moonstone, special places | one, or two once the nest is rich | as today, the owner's call | with 4 more places in its nest it is level with Bloodstone: 57 and 63 alone against 60 and 62; on crowded real waves its own damage leads, 6,900 against 6,000 alone | two of three places as Bloodstone has: 72 and 75 alone, with 2 more places 65 and 70, with none the same as Bloodstone (1) |
| Wide Crater, a Heavy's wider blast | 0.6 | 0.6 | Shell charge T0 84/97, one Walker apart | 1.0: +0.1 Walkers |
| Silver Round, damage; Keen Eye, crit chance | 37, 3% | 42, 5% | Ammo and Aim 94 to 100% everywhere | |
| Ricochet's share | 75% | as today | +23 of 80 alone, +183 of 2,600 in the team: a hop needs a second enemy near (1) | 50%: +15 and +55, the weakest pick a Sniper buys |
| Soulbrand; Thunderstrike; Sharp Sting II, damage | 6; 145; 12 | 12; 200; 17 | Fork T1 95, Storm and Apex level | |
| Burst and Aerie, free damage at Tier IV | 0 | +8 each | the team 2,570 to 2,860, lone Burst 34-46 to 48-63, Aerie 45-52 to 57-63, and no rule node carries a second stat | +8 on Charged Stones, Moonstone and Bloodstone instead: the same strength, two effects on a node |
| Cryo's and Tar's ground, a pulse | 6, 22 | 4.5, 18 | Flare teams 3,560 to 3,380-3,520; a Mortar of nothing but payloads 108-125 alone to 100-108; Payload T1 90/98, T2 93/93 | Carpet Bombing at x2 for the same end: only Carpet falls (Loading T3 79%) |

**Physical and magic damage** (2026-12-27, all with seeds 1-5 alone and in the team and 1-12 on real rounds, Tier IV). The magic share on eight late
rounds: the usual team 79% to 68%, one built for physical with Tar and Dragon's Breath 66% to 38%, with Cryo and the Yeti 64% to 43%. The usual team
holds about 4% more. On the bench the judged team gains 1 to 5% at every tier; only against enemies that fade out of sight does it lose, 18 and 15%
at Tiers III and IV, not shown to be more than chance. Prices stay: no node's share of its tower's worth left its price. Bosses, whole levels and
other seeds are not measured.

| Number | Before | Chosen | Why | Refused |
| --- | --- | --- | --- | --- |
| Bleed on an enemy slowed or held | by cells walked, nothing when held | as one cell a second at least | a team that slows and freezes made Bleed worthless. On real rounds against the usual team, whose Sniper takes Silver Round and Mortar Concussion: Hollow Point -2.5% to +1.0%, Shrapnel -7.2% to -1.5% | shares raised without the rule, Hollow Point and Shrapnel at 20 and 40%: -3.2 and -4.8%; 30 and 60%: -0.2 and -5.4%, and Hollow Point 96 alone |
| Hollow Point's and Shrapnel's share a cell | 10 and 20% | as today | with the rule both are level with their rivals | 15 and 30% with the rule: +4.3 and -0.7%, and the Heavy with Shrapnel 66 alone to 50 with Concussion |
| Obelisk's field | magic | physical, past armor and plating | the team about +1%; alone 78 to 80 | physical that armor and plating hold: 70 alone, and against plating a bare Obelisk holds nothing and a finished one 60 Walkers in place of 123; true damage: it would lose the Obelisk's own Toll |
| Tar and Blight, poison | magic, 18 a pulse and 21 | physical, the same | Tar +2.9% on real rounds, Blight +8.1%; Tar alone 78 to 43 against plating and 48 to 63 against magic resist, a choice | Tar 20 and 22: +3.3 and +4.7%, still 43 against plating; Blight 24 and 28: +11.8 and +12.9%, further ahead of Doom |
| Radiation | 50 magic a second | 64 true physical damage | the owner's: one dose for the whole board, which also goes past the Knight's great shield, as Doom does. The Nuke's build with all of this table -15.0 to -11.6% on real rounds, alone 78 to 89 over five fights | 50, with nothing else changed: physical -16.4%, past armor and plating -14.4%; the latter with all of this table -11.3% and 79 alone |
| True damage on a boss's guard | past all of them | cut by the Warden's whole shell to 25% and by the Keeper of Hours' stasis to 50%; past the Knight's great shield | the owner's: a Doom cast before a seal or a stand could end it in one bite, and a Nuke's Radiation took 11% of the shell and 18% of the stand. Only its guards' deaths break the great shield, so nothing is skipped there. A Doom laid during a guard counts damage already cut and is cut again as it pays, which was accepted. Not measured | a guard that lets it all through |
| Several Bleeds on one enemy | the strongest a cell, the longest time | each its own damage, time and tower, all added up, no cap | the owner's: every Bleed put on counts. One Sniper gains nothing, since its Bleeds never overlap, a pair 4% in the team. Against the rival pick, in the team: Hollow Point +4% on the bench and +3.1 and +1.0% on real rounds over two sets of seeds, a pair +10%; Shrapnel -5%, -4.0 and -3.6%, a pair -8%; the Heavy build with Shrapnel 86 to 90% of it with Concussion, a pair 71 to 77%. So both shares stay | a pool of damage, which walking faster only empties sooner; one timer for a summed rate, which grows without end; one Bleed a tower, which loses its second |
| Cryo and the Yeti | magic | as today | frost and fire are both heat | physical: the Yeti alone 84 to 12 against plating |

**Clusters under 85% that no number mends.** The owner accepted them on 2026-12-24.

| Cluster | Reads | Why |
| --- | --- | --- |
| Captive with its follow-ups | T3 69/90, T4 79/88 | the owner accepts it: the Yeti leads alone, by Cold Snap, and is level in the team since frost strikes the frozen twice |
| Captive's Power | T3 69/90 | the same |
| Hex's End | T2 67/91, T4 74/90 | Reckoning works for other towers' damage; alone it has none to return |
| Runestone | T4 71/84 | Stillness holds enemies for Knell; Ages is made for Deep Toll |
| Payoff | T4 84/99 | the same pair, seen from Knell |
| Payload | T4 71/97 | in each payload's best build the team reads level: Cryo 3,898, Tar 3,997, Napalm 3,942 |
| Heavy or Normal | T2 80/95, T4 73/94 | measured in Heavy Rack's home build; in Aftershock's, the Normals, it is level or ahead: "The builds on real rounds" |
| Ricochet, Shell charge | T0 82/99, 84/97 | about one Walker apart |
| Hex's Grip | no reading in the usual fights | fought for alone (1): Choking Hexes +218 for the team against shields, Backlash +132 against healers and +781 against regeneration |

**Whole builds** (both seed sets): Sniper 66 to 84 alone and 2,647 to 3,140 in the team, Burst 48 to 63 and 2,647 to 3,021, Aerie 57 to 63 and 2,400 to 2,921, Obelisk 68 to 96
and 2,446 to 2,925, Scorcher 64 to 82 and 2,576 to 2,960, Mortar 48 to 108 and 2,710 to 3,520. Under 2,550: Aerie's Shatter with Sharp Sting II, Obelisk's Shadow with
Knell. The team by tier: 117, 452, 1,831, 2,861.

**Misses the owner accepts** (2026-12-25), against 68 to 92 alone: the best Burst 62 and Aerie 63, and the best Obelisk 96. The team also leans on two towers:
without the Aerie it holds 41%, without the Obelisk 45%, without any other 68 to 76%. A stronger Aerie would only make the team need it more.

**The builds on real rounds** (2026-12-26, `RoundBench`, error about 2 points unless given), each against the team with its usual build of that tower:

- Tiers II and III: every whole build between -13% and +8%. The weakest are Aftershock in the Nuke's build, -9% and -10%, and at Tier III the Aerie's Shatter -12% and Sharp Sting II -13%.
- Tier IV: between -15% and +5%. The weakest is the Obelisk's Shadow, -15%, by one round (Iron Crossing 14, -46%). Blight is level on the whole and far
  ahead on The Coil 14 and 15, +63% and +32%.
- The Mortar, nine late rounds: Cryo -2%, Tar -1% against Napalm. Aftershock in the Nuke's build -12% to -18%. A whole Mortar of Normals (Packed Charge, Aftershock, Quick Load,
  Flare, Rich Mix) +3% (error 3), and 4 points ahead of the same with Heavy Rack: each pick has its home. `strategy:normal` buys 95 credits of nodes and not 225, so its -33% says nothing.
- Refused, since none was needed or helped: Aftershock at 100, 125 and 150% in the Nuke's build -11, -12 and -15%; after 0.4 to 0.6 s in place of 1 s, -15 and -16%; Normals with 12, 25 and 40
  more damage at Tier IV, -14, -13 and -6%.

**Prices.** A tower's budget (205 to 260 credits finished, mean about 223) shared by each node's worth in `TowerReport`, a cluster by its strongest member; what no fight shows keeps
its price. By hand: Flare 15, since it shows the hidden to the team and reads nothing alone; Executioner by its sibling. Bare towers by their worth: Burst
20 (reads 22), Mortar 20 (21), the Sniper kept at 25 (29); the Beacon 25 is the owner's leaning.

**Player spells have a cooldown** (agreed by the owner on 2026-12-25 from what each spell gained at fixed intervals; each is a
`COOLDOWN_SECONDS` or a `SECONDS_OFF` of the spell's own class, but for the Scorcher's lengths in `Breakout`, the Burst's cut in
`WispYield` and the Aerie's in `AerieSpells`). Long Shot's is the shortest on purpose: nothing is cast more often, since a hand serves up
to eleven spells. "Every" is what the cooldown comes down to with the tower's work, from the events a second each tower makes
beside a Tier IV team.

| Spell | Cooldown | Every | Its work, off the cooldown |
|---|---|---|---|
| Long Shot | 20 s | 17 s | a hit 0.1 s, a critical one 0.2 s |
| Storm Cloud, for 15 s with a bolt every 0.5 s | 30 s | 25 s | a spark 0.1 s |
| Effigy, for 6 s, half of what the others lose | 30 s | 26 s | a soul 0.1 s |
| Soul Hunt, Whiteout | 25 s | 22 s | a second of flame 0.3 s |
| Dragon's Flight | 35 s | 30 s | the same |
| Air Strike | 25 s | 23 s | a Normal shell landed 0.4 s, a Flare too, whoever sent it; Normals alone is the owner's rule |
| Eagles | 60 s | 52 s | a freeze 0.1 s |
| Ice Shockwave | 35 s | 31 s | the same |
| Lightfall | 35 s, a guess | | a lit tower 1 s, once; the owner keeps it, from play |
| Menhir | 60 s | 52 s | a day with an enemy in the field 1 s |

**A round starts half way through every tower spell's cooldown** (the owner's choice, 2026-12-25; it was the whole). Of 67 rounds of five levels'
best plays 17 end within 60 s, six of them in the later half of their level, so the slow spells often came too late or never. What casting every
spell adds to the Tier IV team on nine late rounds (12 seeds, error about 2 points): +54% from the whole, +63% from half, +57% ready at once,
which the house caster wastes on a thin crowd. A spell bought or switched in while a round is out starts whole, or selling and buying it again would cast it sooner.

The Storm Cloud was refused at 12 s (a bolt every 0.6, 0.5 or 0.4 s): +6 to +17% every 25 s, against +15 to +20% with 15 s and 0.5 s.

The Effigy's share is the owner's choice (2026-12-25), from what the doll adds to a Tier IV team when cast every 30 s (`RoundBench`, 24 seeds, the
Doom build, then the Blight build; two of the three boss rounds, Iron Crossing 15 and Storm Ridge 12, gain 0 to 6% at any share, for nobody
stands round the boss there):

| Share | Nine crowd rounds | The Warden's round |
|---|---|---|
| 50%, in the game | +9%, +11% | +12% |
| 75% | +9%, +13% | +22%, +7% |
| 100% | +13%, +14% | +31% |

**What a player spell adds, and its price** (2026-12-25). One spell cast in the Tier IV team on ten crowd rounds and three with the level's boss, 24 seeds; gain in how
tough an enemy the team holds; error about 1 point on crowds, 2 on bosses. The hand reads the crowd: it aims at the thickest, leads it, and holds some spells for a few seconds until
enough stand together. A hand that casts at once at the tower's own aim reads 1 to 4 points less for most.

| Spell | Crowds | Bosses | By the rule | Price |
|---|---|---|---|---|
| Air Strike | +15% | +20% | 38 | 40 |
| Storm Cloud, Chain Lightning / Wild Arc | +14% / +10% | +26% / +14% | 54 | 50 |
| Unchained, Dragon / Daemon / Yeti | +13% / +9% / +10% | +12% / +26% / +5% | 29 | 30, was 15 |
| Menhir | +11% | +8% | 32 | 35 |
| Effigy | +10% | +10% | 38 | 40, was 50 |
| Ice Shockwave, then a fixed 50 damage | +6% | +2% | 36, the whole Bloodstone | 40 |
| Long Shot | +5% | +42% | 19 | 25 |
| Eagles, anywhere | +1% | +3% | 43, the whole Moonstone | 40 |
| One of each together | +51% | +75% | | |

The rule is the one of every node (`docs/BALANCE.md`, "Node prices"), read on real rounds since the bench has no crowds: each node taken from the whole tower in the team, a node's worth
its share of its tier and of its tree, 12% of it from boss rounds as the mix has it, and 3.6 credits a percent, what the other nodes cost. Error about 5 credits. A cooldown already pays for a
spell's strength, so it moves no price. Lightfall's is the owner's, from play. The owner keeps the spells' strengths but the Ice Shockwave's.

**The Ice Shockwave deals 3 of the tower's Ruby missiles** (2026-12-25; it was a fixed 50 damage). Ten crowd rounds, 12 seeds, error about 1 point:

| Ring deals | with Quick Brood (a Ruby deals 40) | with Sharp Sting II (57) |
|---|---|---|
| 50 points | +5.1% | +7.5% |
| 2 missiles | +6.5% | +8.9% |
| 3, chosen | +7.8% | +10.8% |
| 4 | +8.9% | +13.5% |
| 5 | +10.6% | +14.4% |

Refused with 50 damage: a ring twice as fast +7%, 3 Unravel +7%, a 25 s cooldown +10%, a freeze half as long again +10%, twice as long +12%. A multiple of the bare damage would favour
Sharp Sting II (20 against 37). In the team with no spell cast Quick Brood holds about 9% more than Sharp Sting II with either stone, by its freezes; the ring narrows that. With no spell
cast Bloodstone holds 5 to 7% less than Moonstone (Quick Brood); the ring of three adds about that much back.

The Eagles against lone Champions, 24 seeds: near the exit only +2%; anywhere, again and again, +72% at 50 s, +31% at 60 s, +6% at 75 s; each enemy once, +43% at 50 s, +28% at 60 s
(chosen). The Champions of that fight come at fixed times, so the steps are partly its own.

**Waves.** Every round has about 3% more room but the last ones: The Coil 16, The Rift 11 and 12 ask for more than the credits hold (0.70 to 0.75). The old sheet's
Tier IV team was measured with player spells, so those rounds lean on spells: judge them after the spells.

**The levels played on these numbers** (2026-12-26, before the change of physical and magic damage, `PlayCheck --full`, one seed; the house caster casts every spell). "Never needed" is the unspent credits, and their share of what the
level paid before its last round. The last column is the same purchases with no spell cast: they were bought counting on the spells, so it shows how far that play leans on them, not that a
level asks for them. `BossCheck` on the same plays, four seeds: the most power the round holds with no life lost, against 100 as written, by the best of forty-one ways to spend.

| Level | Best play | Never needed | One tower type alone | Boss, most power held | The same, no spell cast |
|---|---|---|---|---|---|
| Iron Crossing, before its late rounds were retuned (below) | clear | 470 (24%) | none survives | Iron Colossus 766 | leaks in 12 to 15 |
| The Storm Ridge | clear | 854 (53%) | the Burst clears with no leak | Thunder 673, Lightning 183 | leaks in 11 and 12 |
| The Last Hour | clear | 636 (42%) | the Mortar survives, 1 leak of 4 lives | Keeper of Hours 295 | leaks in 10 to 12 |
| The Coil, then The Amber Hive | clear | 1,757 (72%) | none survives | Warden 367 | leaks from 11 on |
| The Rift | lost in 11, its only leaking round: 9 leaks, all Champions | 117 | none survives | Monolith 100; no play reaches the Ghost alive | leaks in 8 to 12 |

A boss's figure belongs to its play: on the best play of the day before, the Lightning held at 100 and no more. The Rift's player goes into round 11 with 82 credits left and lost there on
the numbers of 2026-12-24 too. The Labyrinth is not in the table: it pays while a round runs, and the players in code buy only between rounds.

## Iron Crossing's late rounds

Rounds 8 to 15 ask for more at the same pay (2026-12-28): 1,951 credits before the last round, 1,936 before. The lanes keep their kinds of enemy; rank
and affixes took the place of counts. Strength in Walkers, by `WavePowerReport`:

| Round | 8 | 9 | 10 | 11 | 12 | 13 | 14 | 15 |
|---|---|---|---|---|---|---|---|---|
| Before | 109 | 146 | 197 | 210 | 269 | 370 | 425 | 1,738 |
| Now | 169 | 329 | 387 | 714 | 6,236 | 1,322 | 1,742 | 4,479 |

Round 12 is the Caldera's, two rounds clear of the finale. Its 6,236 is what it is worth to a team that has not bought cold for it; one that has holds it.
Round 10 pays 364, 114 over its kills with no leak; rounds 13 and 14 are set to pay 236 and 204, less than their kills are worth, and round 12 has a Champion
Golem fewer: the purse before the Caldera is 1,277 instead of 1,163, before the Colossus the same.

The best effort clears with no leak on three seeds and never needs 197, 188 and 418 credits (10, 10 and 21%). It was 0, 7 and 11% without the Caldera, with rounds
12 to 14 at 924, 1,237 and 1,742. Bare towers lose in round 8, each tower type alone by round 5: measured before the Caldera came, in rounds it does not
touch. On the three plays, four dice each (`BossCheck`), the Colossus is held at 500 on all four, and the Caldera at 65 on four, one and four: round 12 is the
tight one. The Colossus's limit is no use here: a play that holds 500 can lose at 200.

| Number | For | Refused |
|---|---|---|
| The Colossus at 500 | the last credits go into the last round | 430, with rounds 13 and 14 at 1,052 and 1,323: 8, 0 and 28% never needed, and the Colossus fell about halfway; 600, before the Caldera: every try leaked 3 or more |
| Round 11 at 714 | a step up from the gate before it | a Champion Knight in place of the Elite one: 1,760, for the Squires it calls, and 7 to 20 leaks; a Champion Runner and Champion Golem: 991, and 2 leaks however it was bought |
| The Caldera at 65 | the most that clears on three seeds | with round 10's pay: 72: past round 12 in 1 of 36 tries, then 3 leaks in round 15 (seed 2); 80: 3 leaks in all 7 tries (seed 2). Without it: 100: 3 leaks in round 12, however it was bought (seed 1). A defence bought without knowing of it does not hold it at 10 |
| Round 14 at 1,742 | the last step before the boss | one Champion Golem, 1,323: loose once round 10 pays ahead; without that pay 1,742 found no clean play in 25 minutes (seed 1); a Champion Knight: 3,185 |
| Round 13 at 1,322 | a step on the way from round 11 to 14 | one Champion Golem fewer, 1,052: a dip after the Caldera |
| Round 8 at 169 | the first Elites | one more Elite Walker: 176. The lower number is a guess: round 8 still leaks on a first try on most seeds, one enemy, and is then held |

**One play's slack is noisy.** A stronger level once read 46% unspent where a weaker one had read 28%: the player had come upon upgrades that multiply
each other early. Judge a level on three seeds.

## Traps

- **A lone figure ranks a slow or a freeze too high, the team fights probably too:** their enemies have far more health than any level's.
- **A seed changes the dice, not the wave.** Two seed sets agree on a number that fits one wave shape. Read a freeze or a small ground on a second spacing.
- **A node that reads 0 is unseen, not worthless:** Headhunter, Deep Pull, Hush, Choking Hexes, Deep Crack. Give it its own fight: against Champions
  Headhunter adds 171 to the team and Executioner nothing, against Elites 145 and 186 (seeds 1-5).
- **The Yeti and the Aerie do one job.** The Yeti is level with the Dragon only in a team with no Aerie (1,260 and 1,280).
- **Ruby and Shade read alike** because they are: the same damage, apart from shields, regeneration and enemies immune to freezing.
- **A Mortar that looks only at the front lets more through.** Predictive Fire weighs a group by its size times how far along its path it is, and stays so
  (the owner's choice, 2026-12-26). On nine late rounds (`RoundBench`, the Tier IV team, error 1-2 points), against that aim, for the
  team, a Barrage and a Quick Load: the biggest group no more than 0 cells behind the enemy nearest its exit -16%, -12%, -12%; 2 cells -9%, -10%, -9%;
  3 cells -9%, -11%, -7%; 8 cells -2%, 0%, -2%; the way walked squared -5%, -1%, -2%; to the fourth power -9%, -9%, -8%. `iron/14` loses most. Not
  tried: counting the group where it will be when the shell lands, or a Mortar beside the exit.
- **Carpet Bombing aims with its middle shell:** with Predictive Fire it holds 23% less than the team, with the first shell on the target 27-30% less.
- **A Spotlight that picks its own enemy lowers the team**, so the player points it out (the owner's choice, 2026-12-25). On nine late rounds
  (`RoundBench`, the Tier IV team, error about 1 point) a Beacon with Glare, Sanctuary, Afterglow, Prism and the Watchman adds 21%; with the beam on
  the strongest enemy it took 9% away, on the one nearest its exit 0%, on the one that leads 4%: the Aerie aims at the marked enemy even while it is
  frozen, so its ice stays on one. No tool clicks an enemy, so none of them sees the Spotlight.
  Priority gives +30% damage taken for 10 credits, the owner's choice of 2026-12-25; +15% for 5 was too little to feel for a click. The Rift's
  Morale gives the same Priority. What clicking adds to a Tier IV team with a Beacon, by a scratch player that clicks for it (error about 2 points;
  three boss rounds, 16 seeds; five crowd rounds, 8 seeds, few of which hold a Champion):

  | Priority | Bosses and Champions clicked, boss rounds, with an Aerie / without | The strongest in the light always clicked, crowd rounds, with / without |
  |---|---|---|
  | +15% | +12% / +11% | -26% / -1% |
  | +30%, in the game | +18% / +17% | -22% / +3% |
  | +45% | +26% / +22% | -21% / +3% |

  So the beam is for a boss, and one kept on a crowd costs a team with an Aerie a fifth of its strength at any number. Alone, Prism adds 19%, Glare 10%, the Watchman 6%
  and a bare Beacon 9%.
