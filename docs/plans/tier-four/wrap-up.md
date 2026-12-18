# Tier IV, Phase 4: wrap-up

Read `../tier-four.md` § Rules for every builder first. Phase 4 starts when Phase 3 is accepted.

```mermaid
flowchart LR
    W1[W1 buy popup] --> W3[W3 live pass]
    W2[W2 docs] --> W3
    W3 --> W4[W4 final review and fixes]
```

## W1: the buy popup's two rows

- The popup gets two rows: **"Free"**, what the tower applies from its free nodes of every tier, and **"To buy"**, a
  fixed list of at most six. The Free row is read from the tree, not written by hand.

  | Tower | Free (from the tree) | To buy (draft, the owner reads it at acceptance) |
  |---|---|---|
  | Sniper | Steady Aim, Sunder, Pursuit | Ricochet, Bleed, Snap Shot, Grudge, Execute, Long Shot |
  | Burst | Splash | Static, Arc, Doom, Blight, Storm Cloud, Effigy |
  | Mortar | Heavy, Splash, Crack | Burn, Poison, Frost, Flare, Aftershock, Radiation |
  | Scorcher | Oil, Singe | Soulfire, Chill, Daze, Freeze, Burning ground, Unchained |
  | Aerie | Freeze, Unravel, Alarm | Release, Ruby, Shade, Shatter, Eagles, Shockwave |
  | Obelisk | Drag, Toll | Shadow, Daze, Ages, Knell, Moon Shadow, Yesterday |
  | Beacon | Lantern, Lit | Afterglow, Spotlight, Daylight, Sanctuary, Prism, Watchman |

- The popup's text per tower is two short sentences, what it does and when to build it. Use the drafts in
  `docs/features/FEATURE-tier-four.md` § Identity cards.
- **Where:** `td/ui/hud/PanelTowerSelector`, `td/ui/sheet/TowerSheetText` (`shop`), `td/tower/AppliedEffects`, each
  tower's `*Sheet`. **Size:** S.
- **Test (harm, what the player may know):** on a tree built in the test, the Free row holds what the free nodes of
  every tier apply and nothing a paid node applies, built the way the panel builds it.

## W2: docs

- `docs/CONTENT.md` (towers, gate table), `docs/GAMEPLAY.md` (trees, the penetration stats that went, effects and
  terms), `docs/BALANCE.md` (gates; a link to the values list), `docs/UI.md` (free nodes, the popup), `README.md`.
- `docs/ARCHITECTURE.md` and `docs/DESIGN.md` §2 where a new shared part appeared (the enemy's tallies, what stones
  share, a kept charge).
- `TODO.md`: delete the entries this feature closed (the White tower and Bloodstone, the node that breaks casts, both
  Backlash entries); add the lines under "Postponed" below to "Feature ideas".
- `values.md`: every "Where" is filled. Move `docs/features/FEATURE-tier-four.md` to `docs/features/shipped/` and this
  plan to `docs/plans/shipped/` after the owner's last yes.
- **Size:** S. No test.

## W3: the one live pass

One `jtd-run` session, after Phase 3, for what no test can assert. Each check names what to look at.

| Check | Looks at |
|---|---|
| A tree panel of each tower, gates ignored | rhombus free nodes, numerals I to IV on one line, hidden follow-ups appear with their parent, the tree fits its panel |
| One cluster switch with an owned follow-up (a Captive, a Hex, the Sniper's Rounds) | the dialog names what is carried; credits do not move for it |
| The buy popup of each tower | both rows fit; the text fits |
| A Sniper, a Scorcher and an Aerie with their spells | the ability bars show and fill |
| Each spell once, with the dev control that fills bars | it reads on the board: Snap Shot, Long Shot, Storm Cloud, Effigy, eagles, shockwave, three loose captives |
| A doomed enemy | the health bar's part reads |
| The Rift, round 6, a Beacon with the Lantern | Ghosts are Revealed in the light and for a moment after it (open since the design) |
| Save in a level with a charged Aerie, quit, load | the bar is as it was |

**Moments of play.** Write `docs/plans/tier-four/moments.md`: for each "Moment of play" line of the tower files, the
exact `jtd-run` commands that set it up (level, towers, nodes, a full bar, the wave), so the owner can watch each for
half a minute and judge whether it is fun. The owner judges; nobody tunes.

**Size:** S.

## W4: the final review

The orchestrator starts **one** Fable subagent with this brief and nothing else, then fixes or answers what it finds
(through builders), and reports the findings and their outcome to the owner.

> You review a finished feature of jTD, a Swing tower-defense game, before its owner accepts it. You have not seen
> how it was built; judge what is there. Effort: high.
>
> Read `CLAUDE.md`, `docs/DESIGN.md`, `docs/features/FEATURE-tier-four.md` (what was asked) and
> `docs/plans/tier-four/values.md` (the numbers that were asked). Then read the change: `git diff <base>..HEAD`, where
> `<base>` is the commit before Phase 1.
>
> Report, each finding with file and line and a way to see it:
> 1. A rule of the feature request the code does not follow, or follows only in some cases. Read both sides of a
>    rule in the code: the tower's and the enemy's.
> 2. A chain that can feed itself and has no stop in code with a test.
> 3. A rule built as a check for one tower, one kind or one node, where a field or a question to the object would do.
> 4. A number in the code that differs from `values.md`, or a balance number with no name.
> 5. A broken threading or save rule of `CLAUDE.md`: state changed off the game loop, a save that loads differently
>    from what was played.
> 6. A harm with no test (rules, money, saves, hidden information, a tick that throws), and a test that guards no
>    harm or names built-in content.
> 7. Anything a new player could not understand from the node's text.
>
> Do not judge balance or how good the art is: both come later. Do not fix anything. Say what you did not check.

## What the balance iteration needs

This feature leaves the game unbalanced on purpose. The next iteration needs, in this order:

1. **The full `EnemyPowerReport` run fixed.** It fails with "keeperOfHours is to stand at Point[x=7, y=5], which is
   not on it": the bench lane (`PowerBench`, 14 by 3) strips the stand rule only from custom enemies, and
   `KeeperEnemy` stands outside it; thrown in `LevelBuilder.checkStands`.
2. **A bench for named builds, alone and in a named team, in the repo.** The design sessions used scratch tools
   (`Vary`, `Ablate`) kept in the owner's archive of 2026-12-17; nothing like them is in the repo. It needs a
   scenario with hidden enemies for the Beacon and one with a real boss.
3. **`/jtd-tower-retune` reaching Tier IV and tuning to the budget** in `../tier-four.md`, not to each tower's old
   ratio to the Sniper. `TowerReport` gets a factor per range taken from the real boards, and every target is judged
   on the corrected value. Its baseline sheet and the stored plays name old node ids.
4. **Prices by worth** (`TowerPriceWriter`), a cluster at one price; clusters judged in the builds that would pick
   them and in a team; the bench run again after any commit that touches several towers.
5. **The levels replayed** with `PlayCheck` and `BossCheck` and compared with 2026-12-16. Each level's boss should
   stay about as hard.

**Known from the stored runs, to look at first**

- Not measured anywhere: the new team without each tower. That is the test for "no tower without a reason".
- Over the target: four Obelisks with Yesterday (+27% over today); one Obelisk's team at Tier IV (up to +14%);
  Napalm's road (+4%); the lone Stormcaller on tight groups; the Yeti alone (and under the target in a team).
- Under the target: the team at Tier III with the Daemon or the Yeti; the Mortar alone at Tier II.
- Weak nodes: Fusion, Charged Stones, Knell without Stillness, Hard Stones. Keen Eye's crit share is high.
- Lone slowing towers read far over budget on the one-lane bench and under it in a team: which figure governs a
  price is a call for that iteration.
- Only real levels can judge: the Beacon, the Nuke's Radiation, the shockwave, the eagles, the Alarm, Yesterday.
- Bosses: Grudge on bosses that cannot be crit; Snap Shot against a boss's breakable cast (one Sniper may break
  every one); an Effigy bound to a boss; Doom at 50%; Ages and the shockwave on a boss; Long Shot; a loose captive's stop.
- Painting: the new spells were built with the simplest look; `td.PerformanceHarness` with `boss=` on the three
  fights that were over budget before this feature.

## Postponed

One line each for `TODO.md` "Feature ideas" (W2 adds them):

- Agility after Tier IV: only the Sniper's and the Aerie's shots can still be dodged.
- A jam on an Obelisk does not touch its shadow, which follows the shared clock: decide whether it should hit weaker.
- The free Tier IV nodes "Slow Fade", "Full Bars" and "Double Crack" carry working names.
- The Aerie's "Alarm" stands beside the enemy ability "Alarm Pheromone": rename one if players mix them up.
- The visual polish of every Tier IV node, creature and spell (`/jtd-visual-polish`).
- A frozen bonus for the Yeti's cold, as the Cryo ground has.
