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
| A frost pulse is one rule for the player: every 4th freezes, whichever tower gave it | Cryo ground and the Yeti's Cold Snap share one count on the enemy; two different counts skip freezes for no reason a player can see | 2026-12-18 (R15), again 2026-12-24 |
| A Flare is a Normal shell that also leaves a flare | Same damage, load, blast and Aftershock. Only Coated Shells and Rich Mix tell them apart; whether Coated Shells should is open | 2026-12-24 |

## Numbers in the game

| Number | For | Evidence | Refused |
| --- | --- | --- | --- |
| Napalm 26 a pulse | leading late only | | 30 led every stage; 36 with a weaker Cryo turned the payload order round (2026-12-23) |
| Fire for Effect calls 3 | | 3 held 2,602, 5 held 2,808 in the team (tier-four plan) | |

## Measured on 2026-12-24, not in the game yet

Candidates on a private copy, chosen pick against pick with everything else the same, and held until the whole builds and prices are done.
"T2 93/97" reads: at Tier II the weakest pick of the cluster holds 93% of the best alone and 97% in the team. Seeds 1-5 and 6-10 unless marked (1),
which is seeds 1-5 only. Every refused value is (1).

| Number | Today | Candidate | Why | Refused |
| --- | --- | --- | --- | --- |
| Cryo's freeze, every 4th pulse | 1.5 s | 1 s | today's Cryo with a Flare is an outlier on all three wave shapes read: 161, 194 and 117 alone against Tar's 98, 102 and 75 (1) | every 6th pulse: breaks the shared count, and is no better (87, 114, 81) |
| Cryo's damage on the frozen | x3 | x2 | with 1 s: 106, 122 and 90 (1) | x3 with 1 s: 114, 132 and 95 |
| Cryo's radius, cells | 1.6 | 1.4 | 96, 110 and 78 (1), and Cryo still leads the team at Tier I (128, Tar 122, Napalm 117) | 1.3: 92, 97 and 76, no lead left alone at Tier II |
| Daemon's Blood, damage and refill | 13, -11 | 22, 0 | Captive T2 56/83 before, 93/97 after; each captive now adds 9 to 11 Walkers | damage 30 with today's refill: still 71% |
| Dragon's Breath, damage | x0.8 | x0.95 | the same cluster | x1.2: past the Yeti |
| Yeti's Breath, slow | 40% | 30% | the same cluster; it added 16 Walkers for the price of 6 | 25%: last of the three |
| Terror's and Torment's Daze | 0.35 s | 0.25 s | Terror gave the team +650 for 15 credits | 0.5 s: Dragon's team 3,390 against 2,779 |
| Possession, Scorched Earth, Shatter of the Scorcher, damage | 0, 0, 8 | 14, 8, 16 | Captive's Legacy T4 88 alone | 22 and 20 with 8: T4 77 alone |
| Wild Arc, damage a jump | 12 | 16 | Arc's path T2 84/96, T4 94/95 | 20: too far ahead at Tier IV (82%); 18 and 24 were read at Tier II only (92 and 96%) |
| Reckoning, share returned | 100% | 125% | Hex's End T4 84/88 | 150%: Blight falls to 83% in the team; 300%: no better alone |
| Aerie's Shatter, damage | 8 | 12 | Around the ice T3 92/87, T4 93/87 | 16 and 24, or a wider burst: the lone figure grows, the team hardly |
| Ice Wake, slow | 50% | 42% | the slow is what the team feels | 35%: the team loses 200 at Tier III; a shorter wake changes little |
| Aftershock's share | 75% | 100% | with Heavy Rack's burst below, T2 80/95 | 120%: Tar over 100 alone |
| Heavy Rack: a Heavy's ground bursts again (new rule, the owner's idea) | none | 30% of its damage | Heavy 40 to 51 | 50%: well ahead of Aftershock; 20 and 25%: 86 and 83% at Tier II, the Heavy weaker |
| Carpet Bombing, reload | x1.9 | x1.9 | Loading T3 91/92, T4 93/95 | x1.8: a lean Cryo build 151 alone; x1.6: 197 |
| Fire for Effect, shells | 3 | 2 | levels the Flare builds | 1: the Normal build's team 3,184 against 3,445 |
| Wide Crater, a Heavy's wider blast | 0.6 | 0.6 | Shell charge T0 84/97, one Walker apart | 1.0: +0.1 Walkers |
| Silver Round, damage; Keen Eye, crit chance | 37, 3% | 42, 5% | Ammo and Aim 94 to 100% everywhere | |
| Other new damage (`PROPOSAL.md`) | | on Tier III and IV | leaves Tiers I and II as they are | on Tier I and II: the team 20% stronger at Tier II |

**Clusters under 85% that no number mends.** Each needs the owner's yes; until then it is a finding, not a decision.

| Cluster | Reads | Why |
| --- | --- | --- |
| Captive with its follow-ups | T4 88/81 | the Yeti (2,800) freezes beside an Aerie that freezes already; without an Aerie it was level with the Dragon |
| Captive's Power | T3 74/86 | Cold Snap leads alone (58 against 42 and 46) and trails in the team, so a change either way opens the other gap |
| Hex's End | T2 68/92 | Reckoning works for other towers' damage; alone it has none to return |
| Runestone | T4 71/84 | Stillness holds enemies for Knell; Ages is made for Deep Toll |
| Payoff | T4 84/99 | the same pair, seen from Knell |
| Payload | T4 71/97 | in each payload's best build the team reads level: Cryo 3,898, Tar 3,997, Napalm 3,942 |
| Heavy or Normal | T2 80/95, T4 73/94 | measured in Heavy Rack's home build; in Aftershock's, the Normals, it is level or ahead |
| Ricochet, Shell charge | T0 82/99, 84/97 | about one Walker apart |
| Hex's Grip | no reading in the usual fights | fought for alone (1): Choking Hexes +218 for the team against shields, Backlash +132 against healers and +781 against regeneration |
| Beacon's Spotlight | (1) | every pick lowers the team, by 16 to 33 at Tier I and about 480 at Tier IV; not explained, so no number is set |

**Open for the whole builds:** with every pick at these values the anchor team reads about 3,200 to 3,500 at Tier IV and 3,900 to 4,050 with a Flare Mortar,
over the band of 2,550 to 3,450. The raising went further than the aim, so the shared strength comes down next, not single picks.

## Traps

- **A lone figure ranks a slow or a freeze too high, the team fights probably too:** their enemies have far more health than any level's.
- **A seed changes the dice, not the wave.** Two seed sets agree on a number that fits one wave shape. Read a freeze or a small ground on a second spacing.
- **A node that reads 0 is unseen, not worthless:** Headhunter, Deep Pull, Hush, Choking Hexes, Deep Crack. Give it its own fight: against Champions
  Headhunter adds 171 to the team and Executioner nothing, against Elites 145 and 186 (seeds 1-5).
- **The Yeti and the Aerie do one job.** The Yeti is level with the Dragon only in a team with no Aerie (1,260 and 1,280).
- **Ruby and Shade read alike** because they are: the same damage, apart from shields, regeneration and enemies immune to freezing.
- **The Beacon at Tier I lowers the team** in these fights (384 to 268 at Tier II). Its Priority may pull fire off the leading enemy; not explained yet, so
  no Beacon number is set from them.
