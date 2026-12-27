---
name: jtd-tower-retune
description: Retune one jTD tower against the measured balance pipeline - list its whole builds alone and in the team, prove its strategies, then tune nodes so the tower, its strategies and the team hold their targets - with one stop per tower. Use at the start of every per-tower retune or rebalance task ("/jtd-tower-retune mortar").
---

# Retune one tower

Arg: `<tower>`. The targets, the two figures, the order and what counts as proof are in `docs/BALANCE.md`, "The final pass": read it first, then the
tower's rows in `docs/TUNING.md`, which say why its numbers are what they are and which values were refused. `PROGRESS.md` beside this file is the only
record of what is done; tick a tower in the commit that ends it.

## The work, one stop

1. **Read** the tower's class, tree, mechanics, package `CLAUDE.md`, `docs/CONTENT.md` row and `StrategyBuilds` entries.
2. **List** its whole Tier IV builds with `BuildBench`, alone and in the anchor team (`--team` from `PROGRESS.md`), with one build whose figure
   is known in every run. The Mortar has 144: list the 36 without Shrapnel and Wide Crater, and the Heavy Rack ones with Shrapnel too.
3. **Take out** each node of the best build (`--each-node`, six to eight minutes); a second build only when the first shows a conflict.
4. **Read the finalists again** on seeds 6 to 10, write them into `StrategyBuilds`, run `TowerBench --towers <t>` and `TowerReport --tower <t>`.
5. **Stop** with one table: every node with its worth, its guess or its team flag; every strategy with its report power, team power and where it
   leads; the outliers with one proposed change and an estimate each. The owner answers once: what changes, which knobs, what is fixed. A
   mechanic nobody asked for is named with an estimate, never built.
6. **Tune** the agreed knobs, one change a run (`--nodes <ids>`; the whole tower for the value kept). Judge a cluster at every tier it stands in.
7. **Close:** Stages of Tier 0 to III against `target/balance-baseline-nospells`, the Tier III team (`<t>=full:3`), the strategies once more; the
   roles' `BREACH` lines are reported. Then the old and new figures in one table, and every kept and refused value in `docs/TUNING.md`.

## Running the bench on this PC

One JVM at a time, in the foreground, nothing else running, runs under ten minutes, each run's log kept (`BuildBench` stores its sheet anew):
`java -Xmx700m -XX:+UseSerialGC -cp "target/classes;<runtime classpath>" td.balance.<Tool> <args>`. Another session's build empties
`target/classes` in mid-run (`ClassNotFoundException`): compile a private copy and put it first. Never overwrite `target/balance-baseline*`; `mvn
clean` deletes them. The pairs and teams take about an hour: the owner's own terminal.

## What the bench does not show

- Its partners are bare and never crit; a share or stack several full towers build together shows only in the team.
- `BenchBuilds.STRATEGY_ONLY` nodes (Flare, Fire for Effect) are in no whole build. A range under two cells reads low.
- Spell nodes: Long Shot, Storm Cloud, Effigy, Air Strike, Unchained, Menhir, Lightfall, and the spells of Moonstone and Bloodstone, whose
  cluster is read for the brood alone. Don't tune or price a spell.
- A new scenario makes every stored row stale. A node that moves nothing where it should is checked for a defect first.

## Fixed rules

- **Numbers and prices go into the game together.** The price rules and each price set by hand are in `docs/TUNING.md` ("Rules the
  owner set", "Prices"), which wins over this file.
- **A node's price follows its power.** Every node, tier 0 included, costs a multiple of 5 picked to fit its
  share of its tower's worth (TowerReport's `worth`): a finished tower costs about 225 credits in all. A tier
  sets no price, there is no cap, and no factor raises a later tier: a later node costs more only because it does
  more. The members of a cluster and the sides of a fork share the price of the dearest. TowerReport's
  "suggested" price uses one rate for every tower, which comes to about twice that budget: read the nodes' shares from it,
  never the price. Set a price by hand after the parameters are settled, and stay one step of 5 off its share only for a
  stated reason. A `COUNTER` has no suggested price: show the user what it does and
  ask for one. Never `TowerPriceWriter`. Copy surcharge (x1.25 per tower
  of the kind already built) and sell refund (0.75) stay fixed.
- **Absolute stats.** Damage, range, area, durations, stacks, armor penetration and per-tier growth are flat
  amounts (`TowerModifiers.damage(8f)`, `range(0.5f)`), never percentages of base. These stay relative: attack
  speed (`+x` of the rate), crit chance and crit multiplier (already points on one scale for every tower), and debuff
  factors (jam, Vulnerable). A damage or range percent left in a tree (`damagePercent`, `rangePercent`, `*Times`)
  is converted to a flat amount in that tower's retune, unless the user names the factor (Dragon's Breath). Any other move between relative and absolute gets discussed
  with the user first.
- **Per-tier stats** are a tower's own flat bonuses, one set for each tier from I on, authored as the tier's
  bonus (`UpgradeTier.gated(xp).withBonus(...)` in the tower's `withTiers`). The tree turns each into the tier's
  **stat node** (`tier.N`, named "Tier N", drawn with its numeral): it carries any number of stats with any values,
  has no price, and unlocks by itself when the tier opens by XP, so it counts in every state at and above that
  tier and is never bought, sold, refunded or saved. It replaces the tier's existing stat nodes: in that tier's step
  the tier's plain stat nodes leave the tree and their effect moves into the tier's bonus, so the node count stays
  about the same. The user names which stats grow and by how much. In the same step, place the stat node first in
  the tier's bottom row of `UpgradeTreePlans` (`node("tier.N", 0f)`), shifting that row right.
- **XP gates stay as they are.** The user set them and doesn't retune them per tower. TowerReport's Rounds tables are
  information; mention a `DOMINANT` or `weak` round only as an open item. Touch a gate (`UpgradeTree.withTiers`) only
  when the user asks, then state it as "XP n = round r" from one `WavePowerReport` run.
- **No implicit passive.** A tower whose bare self does something beyond its basic attack (on-hit effect, trait,
  aura, hidden bonus) moves it into a tier0 node (a mechanics change).

## Pricing, once the numbers are settled

For each tower whose worth moved, in this order:
1. **Its start price**, set against the other six.
2. **Its nodes**, each by its share of the tower's budget ("A node's price follows its power").
3. `TowerBench` with `--towers <t>` for each such tower, then the pairs and teams (the sheets store each cost), `TowerReport`,
   `WavePowerReport --full` and `TowerReport` again.

A tower's price stands for two things, and both are read before it is set:
- **as built:** what the bare tower holds the moment it is bought;
- **as it grows unbought:** a tower that is never upgraded still gains every tier's free node and bonus as its XP
  climbs, so what it holds at the XP of Tier I to IV counts too.

`TowerReport`'s **Bare growth** table has both: `fair at` is what the bare tower is worth at each tier's XP, in credits,
and `value at` that over its price. Read the whole row, weighted toward the early tiers, where most of a level is played;
state the reasoning with the figure. The Beacon holds nothing alone and is priced by hand.

**The table settles prices against each other only.** The going rate is the mean of bare power per credit, so the judged
towers' `value at Bare` averages 1 whatever they cost: lowering every price lowers every `fair at` with it, and every
node's fair price by the same share. How cheap towers are as a whole is the economy's question, what a level's starting
and earned credits buy (`docs/BALANCE.md`, "The targets"), and the user's call: show what `WavePowerReport` says of it as
soon as the prices are tried. Trying a price needs no run: it moves no power.

## A new, renamed or moved node

Each of these fails `mvn verify` or misleads a player when forgotten:
- its `MechanicCatalogue` entry, when it has a mechanic;
- its `PerkPictograms` entry (`=effect.x` reuses a term's face) - `PictogramCatalogueTest`;
- its place in `UpgradeTreePlans` (a cluster takes one place) - `UpgradeTreeLayoutTest`;
- a changed id raises `GameSaveText.FORMAT` once per unpushed series (check against `origin/main` first); ids follow
  names, no legacy ids;
- its text: no number the code beside it holds that a tuning edit can make false; the sub-package's `CLAUDE.md` and
  the `docs/CONTENT.md` row when behaviour changes;
- tests of other towers that bought it by name (move them to another tower's node of the same kind).

## Live check, once per tower

For new, renamed or reshaped nodes, after the stop, one look at its Upgrades panel: `td.ui.upgrade.PreviewUpgrades` (headless, `jtd-run`) for the
layout of every tier and each changed node's sheet; the `Driver` only for what that can't show. Never per step.

How anything looks is not the retune's work: a new or reshaped node that needs a new picture on the board goes to
`/jtd-visual-polish` (a whole tower's to `/jtd-visual-polish-of-tower`). Check only that the shop's mark (`TowerMarks`)
still matches the tower.

## Info texts, once per tower

For new, renamed or reshaped nodes, after the stop, review everything the player reads about it, in pictures (`td.ui.upgrade.PreviewUpgrades`,
`jtd-run` shots): the tower info panel, the shop button's buy hover popup and every upgrade node's hover sheet. Fix
what is wrong without a second stop, and list each change, old beside new, in the closing report.
- **A node's text describes it accurately and names its key terms first.** The hover sheet lists the terms a text
  mentions in their order of appearance, not by importance, and shows only the first few: a text that opens with
  its key terms puts the right popups on screen. Rewrite a text to lead with them rather than reorder the sheet.
- **The tower info panel shows the tower's own stats only** (damage, rate, range, crit, ...). A stat that belongs to
  what it fires - a shell's blast radius, a projectile's speed or lifetime - moves to that shell's or projectile's
  term popup, which the panel links.
- The buy hover popup says what the bare tower does after the retune (a passive moved to tier0 is gone from it).

The fixes are wording and the panel's rows: commit 2 of the last step, or one commit of their own when they move a
stat between the panel and a popup (code).

## Names and glyphs, once per tower

For new, renamed or reshaped nodes, after the stop, review every node's name and glyph against the tower's look on the board and its lore,
then fix what is wrong without a second stop, and list each new name and face, old beside new, in the closing report. Judge from pictures, not path strings: `PreviewIcons` (each face at 40 and 20 px) and
`td.ui.upgrade.PreviewUpgrades` (the panel and every node's sheet), both from `jtd-run`. Look for:
- a name that fights the look or lore, or that another term already uses (enemy abilities in `AbilityTerm`, other
  towers' nodes and `TowerTerm`s): one name for two things misleads the player;
- one face on two nodes of the tree (a fork node reusing its passive's face, a tier 0 and a tier III node alike);
- a face borrowed from an effect the node doesn't apply, or from another tower's node;
- two faces that read the same at 20 px (a cut-out bolt reads as a crack), or a face that reads as something else.

A rename follows "A new, renamed or moved node" above, renames code with the IDE's `rename_refactoring`, and updates
the tower's `StrategyBuilds` names and `docs/CONTENT.md`; then
`TowerBench --towers <it>` and `TowerReport --tower <it>` re-store the tables under the new names. One commit.

## Commits

- On main, stage own files by name (other sessions share the checkout), no push. `mvn -q verify && git commit ...`
  in one chain, so a failure stops it. A failure in a test the change doesn't touch: rerun it alone before calling it
  flaky; another session building in the same `target` is the usual cause. Never `git stash`: the stash is shared.
- Edit with the Edit tool or a script that keeps CRLF; after `sed -i`, run `mvn -q spotless:apply`.
- Each tower ends as **exactly two commits**: **1)** mechanics, balance tooling and other complex code (with their
  tests); **2)** parameters, per-tier stat values, prices and `StrategyBuilds` entries only, each number old and new in the body and its reason in
  `docs/TUNING.md`. A tower with no mechanics change is the second
  alone. Tooling every tower uses (a new bench scenario) may be its own commit.
- A later change that belongs to an earlier commit goes in as `git commit --fixup <that commit>` and is folded with
  `GIT_SEQUENCE_EDITOR="cp <todo>" git rebase -i <base>`, the todo listing `pick`, `fixup` and
  `exec git commit -q --amend -F <msg>` where the change makes a message false (the user prefers reworded messages).
  Only over this tower's unpushed commits. A rename folded into an early commit conflicts in every later one that
  touched those lines; resolve each by script. Before: `git tag retune-backup`. After: `git diff retune-backup` is
  empty, every commit compiles (`git rev-list` + `mvn -q compile`), `mvn verify` passes, delete the tag.
- A content change adds no test. A test it breaks is rewritten on a fixture or deleted, never given a new expected
  number. Update `docs/CONTENT.md`'s tower table and any `docs/BALANCE.md` or `CLAUDE.md` line the step makes false.
