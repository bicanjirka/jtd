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
  `docs/features/shipped/FEATURE-tier-four.md` § Identity cards.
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
- `values.md`: every "Where" is filled. Move `docs/features/shipped/FEATURE-tier-four.md` to `docs/features/shipped/` and this
  plan to `docs/plans/shipped/` after the owner's last yes.
- **Size:** S. No test.

## W3: the one live pass

One `jtd-run` session, after Phase 3, for what no test can assert. Each check names what to look at. An Opus agent
runs it, saves a shot per check, and reports in text with the shots' paths: the owner looks at the pictures, the
orchestrator does not open them.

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

**Moments of play.** Write `docs/plans/shipped/tier-four/moments.md`: for each "Moment of play" line of the tower files, the
exact `jtd-run` commands that set it up (level, towers, nodes, a full bar, the wave), so the owner can watch each for
half a minute and judge whether it is fun. The owner judges; nobody tunes.

**Size:** S.

## W4: the final review

The review is split by what each model is best at (owner, 2026-12-18). Every reviewer gets the brief below and
nothing else, with its own lines filled in. The orchestrator then fixes or answers what they find (through
builders), and reports the findings and their outcome to the owner. `<base>` is the commit before Phase 1.

| Reviewer | Points | Reads of the change |
|---|---|---|
| **One Fable subagent** | 1, 2, 5 | `git diff <base>..HEAD -- src/main/java ':!src/main/java/td/ui' ':!src/main/java/td/balance'`: the rules, without tests, painting and balance tooling |
| An Opus reviewer per tower (seven) | 3, 4, 6, 7 | its tower's package, that package's tests, its tower's section of the feature request and of `values.md` |
| An Opus reviewer for the shared parts | 3, 4, 6 | what no tower's package holds outside `td/ui`, with its tests |
| An Opus reviewer for `td/ui` | 3, 5, 7 | `src/main/java/td/ui` and its tests; for 5: what the EDT reads that was not published to it |

The Fable part is last and nothing is built on it: if the usage limit is short, it waits for the reset.

> You review a finished feature of jTD, a Swing tower-defense game, before its owner accepts it. You have not seen
> how it was built; judge what is there. Effort: high.
>
> Read `CLAUDE.md`, `docs/DESIGN.md`, `docs/features/shipped/FEATURE-tier-four.md` (what was asked) and
> `docs/plans/shipped/tier-four/values.md` (the numbers that were asked). Then read your part of the change: `<the reviewer's
> row of the table>`.
>
> Report only the points `<the reviewer's points>` of this list, each finding with file and line and a way to see it:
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

## Carried from the build

What Phases 1 to 3 left for this file's packages, written down by the orchestrator on 2026-12-18. Each is a fact of
the code as built, not a decision; a rule of play among them goes to the owner before it changes.

**For W1 (buy popup)**
- No Mortar or Burst mechanic's `applies()` lists Heavy or Splash: W1 chooses whether the "Free" row reads the terms
  the free nodes' texts name or `applies()`.
- A free tier node is named after its tier: its hover title reads "Tier IV" and so on, and the plan's names (Longer
  Afterglow, Deep Singe, Slow Fade, Double Crack, the Alarm) appear nowhere but in a mechanic's own words.

**For W2 (docs)**
- `docs/features/shipped/FEATURE-tier-four.md` and one shipped doc still name Hard Casings. `docs/CONTENT.md` and
  `docs/GAMEPLAY.md` still describe the old Scorcher (oil, Heatstroke) and the old Sniper nodes.
- The Mortar's Cryo text says "from any ground", though the Yeti's cold pulses count toward the freeze too.
- Balance tooling, not docs, but stale all the same: `.claude/skills/jtd-tower-retune/baseline/towers.tsv` and
  `tower-prices.tsv` hold node ids that are gone (`burden`, `gravity`, `umbra` and others).

**For W3 (the live pass)**
- A cluster switch that only carries follow-ups runs without a confirmation: check the dialog.
- The dev panel's "Fill bars" button and `PreviewBoard bars` were never exercised live.
- The rune sign over an enemy sits where the Silence mark does, far above the enemy, and is small at 1x.
- Bloodstone flies crows; a Moonstone missile's Shatter throws Frost-blue shards, not pearl ones.
- The Mortar's aftershock is drawn at half radii but hurts the full area.
- A Doom's part of the health bar, and its skull, can overstate on an enemy held above a floor (a boss at a phase
  lock): nothing exposes that floor, and the enemy's interface was not widened for it.
- The Dragon's bare tank is short for the whole stretch (it runs dry about 2 s in); the full reach shows with a
  bigger tank.
- Phase 3's looks, none judged live: Pursuit's amber hairline sits close to the path's arrows and the Long Shot's
  line is faint; the Storm Cloud's struck-area ring is thin; the Effigy's doll is hard to read; the Yeti's head is
  close to cyan enemies and the Dragon reads as a star; the moon's shadow is hard to tell from the sun's and the
  day's notches are tiny at 1x; the eagles were redrawn larger in white and blue and not looked at in play; a
  backward day's shadow now shares the forward one's kept picture and was not rendered since.
- The Alarm's signs: the band on a lane's end pulses on the wall clock; a frozen Aerie shows no bell and lights no
  lane. The art sheets in `docs/art` were not rendered again for the bell.
- If an Aerie's eagles set an enemy down and another Aerie takes it on that tick, two flocks show over one enemy
  until the second carry ends.

**For W4 (the final review) and the maintainer**
- Readings the builders made and the orchestrator accepted without asking, each following the plan's words: the
  Dragon's stretch starts over when its prey walks back into reach, and holds its prey while another enemy stands in
  reach; Ages is Tenacity -15 points, exactly 15% only on an enemy with no Tenacity; a rune's strike lands on the tick
  after the Toll that completes its step; the rune's Shadow hit arms as a field hit; Contagion's "no hex" is no hex
  of any kind from any Hexer.
- R22's rule holds for every count: a Tenacity rise partway no longer shortens a fade, and Ages' longer fade step
  stays on a count after Ages ends.
- Cold Snap's step equals Cryo's on the count they share: if either changes, the shared count reads two ways.
- A Fire for Effect shell can be a Nuke; an aftershock reports no procs; nothing ties down that a Doom's payout
  cannot be dodged (the Burst's attack is not aimed today).
- `ScorcherFuel.describe()` is a switch over fuels; `ScorcherTower.tank()` and the Obelisk's `castsShadow()` build
  their spec on every frame call.
- `BenchBuildsTest` and `RandomPlayInvariantTest` sit near their 5 s limit on a loaded machine (one time-limit
  failure in Phase 2, green on the rerun).
- The dead-code sweep has leftovers no package claimed (`tally`, `extraPoints`, `withFreeze`, `withSlow`).
- The lit enemy's picture is now placed through a box round what it paints; nobody measured what that saves.
- Phase 3's readings, accepted by the orchestrator and told to the owner at the phase's acceptance: a spell's shot
  never ricochets, and a Long Shot counts for Steady Aim and the Fourth Shot; its line hits cannot be dodged, do not
  crit and land only if the main shot does; passed Soulfire passes on again at its heir's death, and goes to hidden
  enemies too; a captive switch in a wave starts the Unchained bar again; the Storm Cloud's first bolt falls one
  pace after it forms, several clouds may stand at once, and Static its bolts lay earns charge when it discharges;
  an Effigy cast on an immune enemy is spent; a notch fills at every noon and only the sun's shadow puts enemies
  back; the Alarm charges only on its tower's own turns and the ring sets off no procs; the ring's ice counts for
  Shatter and Ice Wake.
- Let stand: an enemy that walks into an Effigy's area and dies on that tick passes nothing; a Sniper sold while its
  Snap Shot flies leaves that one cast claimed; when a stronger ice takes over another tower's freeze, the other
  tower's ledger still holds it, so both Shatters may burst at its end (a guess from the code, not tested).
- `StoneSky` is reset when a stone ends a wave: with every stone sold in a wave it keeps stale entries until then.
- `DefinedEnemyMob.carryBack` lost its dead-enemy guard to a length limit (the eagles take live targets only); the
  integration then moved the mob's side of a hit into `MobHitTaker`, so the guard has room again. `PathMotion` sits
  at its length limit. `ExitWatch.lastHeld(lane)` reads the lane an enemy entered by.
- `EnemyRoster.getEnemies()` copies the roster on every call, and `CastWatch.unclaimedOn` allocates while a cast
  runs and a Snap Shot is charged. A Possession heir lands its share past `TowerHits.apply`, so a sold tower's
  pool still passes; the commit says why. `TowerGaugeDraw.Notches` is built per Yesterday stone per frame.
- A Keeper's `turnBack` can move an enemy forward after Yesterday put it back (a flaw from before the feature).
- `ScorcherTower` keeps its spec in three plain fields and is declared confined to the game loop; the Aerie keeps
  its own as one volatile value because its sheet may ask from the EDT. One record put the Scorcher over its limit of
  types. W4 settles which thread asks a tower's sheet and gives both the same shape.
- The speed fix in `ActiveEffects.apply` skips resolving a mob's stats when an effect joins one of its kind and
  adds the same (`EffectContribution.same`): a new input of the stat sheet from an effect must enter that comparison.

**Left by the final review** (2026-12-19; every other finding was fixed or answered)
- Let stand, each a structure the review named and nobody changed: the Beacon's light holds Watchman and Kinship as
  switches with the rule in the tower, and `BeaconPrism` has a case per mark; the Aerie's ice rider is chosen by
  comparison; `HexKeeper` and `BurstHexes` switch over the kind of hex; `HexEffectFrameBuilder` reads a Doom's payout
  by a kind test, and the Scorcher's frame builders compare with one fuel each; the Mortar's `shakesTheGround()` goes by
  the load stat; `Effect.timed` and `SniperFlights` became public for one caller each.
- Rules the review found and the owner did not change: on a backward day only stones that own Yesterday turn
  backward, so a Sundial stone without it is out of step that day; a Storm Cloud keeps following its enemy after that
  enemy hides (its bolts skip the hidden); a Sniper sold while its Snap Shot flies leaves that cast claimed.
- No test: how long the Watchman's Revealed lasts. `PerkPictograms` still has rows for `base.awaken` and
  `base.transcendent`, which look as dead as Attune's was.
- The eagles ask an enemy `canBeTargeted()` themselves: `InRangeTargetQuery` has no question about one enemy.
- A Doom's skull can still overstate against a shield that nothing goes past and on an enemy held above a floor; any
  other shield lets the payout through, as a shadow hit.

**For the balance iteration**
- `BenchBuilds` now takes a cluster's follow-up with the one member it sits behind, so build labels changed: stored
  runs keyed by label from before 2026-12-18 do not line up.
- The Yeti's Breath has knobs of its own (`V-SC-YETI-*`), starting on Oil's numbers.

- The price tables as built sum to 215 for either side of the Burst and 225 for the Obelisk, where "as today" would
  be 230 and 240.
- A Burst holds one Storm Cloud at a time (R35): in a thick crowd, with Feedback, its bar is full again before the
  cloud ends.
- Fire for Effect's call is capped by the magazine: a count above the magazine's size calls fewer shells than the
  text says.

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
