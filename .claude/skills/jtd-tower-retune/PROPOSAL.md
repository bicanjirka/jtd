# Proposal of 2026-12-24: every tower's Tier IV numbers

Held until the clusters and prices are done (the owner, 2026-12-24): then numbers and prices go in together. No tower number in `src/main` has
changed; everything was measured on a private copy.

**Where this page and `docs/TUNING.md` differ, TUNING wins:** the cluster round, later the same day, replaced the numbers of Cryo, the Scorcher's captives and
their follow-ups, the Aerie's Shatter and Ice Wake, Wild Arc, Reckoning and Aftershock. The builds below were measured before it.

**Alone** is the Walkers a build adds beside a bare Sniper and Burst. **Team** is what the six towers hold at Tier IV with that build among them,
with no Beacon and no player spells. Targets: alone 80 (68 to 92), team 3,000 (2,550 to 3,450).
Figures are the mean of seeds 1-5 and 6-10 unless marked (1), which is seeds 1-5 only.

## The numbers

| Tower | Number | Tier | Today | Proposed |
| --- | --- | --- | --- | --- |
| Mortar | Cryo freezes on every nth pulse | I | 4 | 6 |
| | Cryo's damage to a frozen enemy | I | x3 | x2 |
| | Cryo's frost radius, cells | I | 1.6 | 1.3 |
| | Heavy Rack: a Heavy's ground bursts again (new rule) | II | none | 30% of its damage |
| | Fire for Effect, shells called | IV | 3 | 2 |
| Burst | Soulbrand, damage a stack | I | 6 | 12 |
| | Thunderstrike, damage | III | 145 | 200 |
| | Charged Stones, damage (new part) | IV | 0 | 8 |
| Aerie | Shatter, damage | III | 8 | 16 |
| | Sharp Sting II, damage | III | 12 | 17 |
| | Moonstone and Bloodstone, damage (new part) | IV | 0 | 8 |
| Scorcher | the Daze of Terror and Torment, seconds | III | 0.35 | 0.2 |
| | Scorched Earth, damage (new part) | IV | 0 | 20 |
| | Possession, damage (new part) | IV | 0 | 22 |
| Sniper | Keen Eye, crit chance a stack | I | 3% | 5% |
| | Silver Round, damage | II | 37 | 42 |
| Obelisk, Beacon | nothing | | | |

## What they measure

| Build | Today alone / team | Proposed alone / team |
| --- | --- | --- |
| Mortar Heavy, Heavy Rack | 40 / 2,731 | 51 / 3,095 |
| Mortar Normal and Flare | 68 / 3,861 | 48 / 3,716 |
| Mortar Nuke and Flare | 75 / 2,850 | 73 / 3,225 |
| Mortar Cryo and Flare | 162 / 3,588 | 86 / 3,626 |
| Mortar Tar and Flare | 100 / 3,583 | 96 / 3,784 |
| Mortar Napalm and Flare | 74 / 3,424 | 69 / 3,669 |
| Burst Storm, Chain and Shockwave | 42 / 2,981 | 57 / 3,119 |
| Burst Storm, Chain and Thunderstrike | 36 / 2,892 | 54 / 3,062 |
| Burst Storm, Wild Arc and Shockwave | 36 / 2,682 | 56 / 2,886 |
| Burst Hexer, Doom | 28 / 2,818 | 49 / 3,148 |
| Burst Hexer, Blight | 39 / 2,586 | 63 / 2,900 |
| Aerie Ice Wake, Quick Brood | 55 / 2,823 | 66 / 3,167 |
| Aerie Shatter, Quick Brood | 48 / 2,400 | 67 / 2,622 |
| Aerie Ice Wake, Sharp Sting II (Bloodstone today, Moonstone proposed) | 53 / 2,638 | 67 / 2,916 |
| Scorcher Dragon | 51 / 2,810 | 67 / 3,159 |
| Scorcher Daemon | 47 / 2,649 | 64 / 3,097 |
| Scorcher Yeti | 79 / 2,282 | 79 / 2,679 |
| Obelisk Stillness, Knell | 96 / 2,837 | 96 / 3,214 |
| Obelisk Stillness, Deep Toll | 81 / 2,917 | 81 / 3,276 |
| Obelisk Ages, Deep Toll | 75 / 2,988 | 75 / 3,252 |
| Obelisk Shadow, Knell | 82 / 2,575 | 82 / 2,751 |
| Sniper Marksman (Always, Deep Breath, Hollow Point, Heavy Rounds) | 83 / 2,776 | 83 / 3,119 |
| Sniper Spree (On Crit, Deep Breath, Silver Round, Killing Spree) | 70 / 2,960 | 73 / 3,294 |
| Sniper Marksman with Keen Eye | 77 / 2,706 | 83 / 3,076 |

The whole team by tier, today and proposed: II 403 and 431; III 1,970 and 1,809 (the shorter Daze); IV 2,819 and 3,153.
Alone at Tiers I to III (1): Aerie, Burst Storm and Dragon stay within 3% (Dragon measured with a Daze of 0.25 s), the Sniper within 5%, the Hexer +7 to 16%. Cryo loses 25%, 14% and 17% at
Tiers I, II and III (15 to 11 Walkers at Tier I); the Napalm Mortar gains 16% and 14% at II and III from Heavy Rack.

## What the measurements showed

- **Alone and team are two questions.** Making a lone tower half as strong again adds 3 to 20% to the team.
- **The Burst is weak alone, not in the team.** Without one tower the team of about 2,820 falls to (today): Aerie 1,258, Obelisk 1,443, Scorcher 1,630,
  Mortar 1,964, Burst 2,039, Sniper 2,097.
- **The Yeti does the Aerie's job** (1): without an Aerie in the team it is level with the Dragon (1,260 and 1,280, the Daemon 1,082), beside one 500 behind.
- **Terror gives the team +650 for 15 credits** (1), by its Daze, so the Daze goes down and damage goes up.
- **The Flare is a support shell** (1): +7% for the team; two called shells add 6% more. Hidden enemies gain most (1,852 to 2,419)
  but carry only about one of the seven points; where the rest comes from isn't known.
- **Ruby and Shade read exactly the same**: no weighted fight has the enemies they differ on.
- **Nodes the mix can't see** (0 to 1 Walkers): Headhunter, Deep Pull, Hush, Choking Hexes, Deep Crack, every player spell. A blind spot, not a value of 0.
- **Heavy Rack against Aftershock with these numbers** (alone / team): Heavy 51 / 3,095 against 42 / 3,030; Nuke 73 / 3,225 against 39 / 2,980 (Rack also feeds the Nuke);
  Tar level (101 / 3,877 against 96 / 3,784); Normal 47 / 3,635 against 48 / 3,716.
- **Carpet Bombing has no home build** (1): 11 to 12% behind Barrage in the team. A reload of x1.75 makes it level in the Heavy build only; at x1.6 a lean Cryo build
  held 197 alone.

## What stays open

- Flare Mortars with a payload, and the Normal one, put the team at 3,626 to 3,877, over 3,450. Three of the four are above it today too.
- Alone, 14 of the 24 builds are still outside 68 to 92; Dragon and the Aerie's three miss by one or two, the Burst and two Mortars by more.
- Cryo's strongest builds alone: with Flare and Heavy Rack 100; without Big Bore and Predictive Fire 104 to 117 (191 today), but in the team those lean ones held
  only about 2,660 where the listed Cryo held 3,270.
- Aerie's Shatter stays 17% behind Ice Wake in the team.
- The Beacon adds 500 to 600 to the team, most of it by Prism. With a Spotlight pick it
  adds less than without one (3,279 to 3,417 against 3,629) (1), and a Tier I Beacon lowers the team (384 to 268 at Tier II) (1). Not explained yet.
- Cryo's 6th pulse breaks the count it shares with the Yeti (every 4th, rule R15). Keeping the 4th pulse with a freeze of 1 s instead of 1.5 s is not measured yet.
- The method was reviewed: `target/balance-run/night-2026-12-24/method-review.md`. The team fights use enemies no level sends, so 3,000 is a scale for
  comparing, not a forecast; the final numbers were read on hand-picked builds, not on every whole build.
- Not run with these numbers: waves and levels, bosses, counter fights, prices, spells, `mvn verify`.
- Two stronger and weaker versions were measured and dropped (`P2`, `P3` in the raw results): P2 raised Tier III by half, P3 left the lone towers weak.

## For the owner to decide

1. Take these numbers, all or by tower.
2. Which Mortar the 3,000 team has. Without a Flare every team fits. With one, the target would have to be about 3,500, or the numbers come down.
3. Heavy Rack's burst: a new rule, so it needs a text and a look.
4. The Yeti as the captive for a team without an Aerie, or more use beside one.
5. Carpet Bombing: a new effect, or a pick that stays behind.
