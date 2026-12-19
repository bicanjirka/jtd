---
name: jtd-tower-retune
description: Retune one jTD tower step by step (base, tier0, tier1, tier2, tier3) against the measured balance pipeline - base stats, per-tier stat growth, prices, node and ability parameters, node reworks - in the tower nerf or after it, which keeps each tower's power ratio to the Sniper from before the nerf, prices nodes by their worth, and touches only the knobs the user names. Use at the start of every per-tower retune or rebalance task ("/jtd-tower-retune sniper base").
---

# Retune one tower, step by step

Args: `<tower> [step]`, step = `base | tier0 | tier1 | tier2 | tier3` (default: the first not yet retuned). Steps go in
that order. Each step ends in a stop and a report; the next starts when the user says so, in the same session or a
fresh one.

## The direction: towers are nerfed, enemies are fixed

The towers are too strong for the waves. The fix is in the towers alone: never change an enemy, a wave, a level or
an XP gate to make a tower fit. The curve the nerf aims for is a tower that starts much weaker and gets strong faster:
the bare tower and the early tiers end up much weaker than before the nerf, while the late tiers and the fully
upgraded tower stay about where they were. A tower with all its tiers is meant to be strong. The growth comes from
nodes that do more and from **per-tier stats**, which the tower gets free as each tier I, II and III opens.

Every tower has been retuned this way. A later change to a retuned tower (a node or mechanic
reworked) skips the steps and follows "Reworking a retuned tower" below.

- **The Sniper is nerfed by hand.** The user names its numbers; the skill builds them, measures them and reports
  each state against the baseline. It proposes Sniper numbers only when asked.
- **Every other tower keeps its ratio to the Sniper from the baseline**, at every state (see "What is judged").

## Each step: ask, rework, tune

1. **Read first:** the tower's class, its tree, its mechanics, its sub-package's `CLAUDE.md`, its `docs/CONTENT.md` row, its
   `StrategyBuilds` entries and its rows from one `TowerReport --tower <it>`.
2. **Ask for changes before knobs.** The user usually reshapes the tier first (moves, renames, new or replaced nodes,
   cluster changes) and only then names knobs. Ask: what changes in this tier's design, what is fixed, which knobs
   you may tune, which strategies the tier serves. In `tier1` to `tier3`, ask too for the tier's per-tier stats:
   which stats grow, which are open to tuning. Never guess a knob. When the user asks for alternatives to a
   node, give two or three, each with a one-line measured or "paper" estimate, and recommend one.
3. **Implement the asked changes, then measure, then tune** the named knobs. A mechanic the user did not ask for is
   never built: name it in one line with an estimate and wait.
4. **Stop:** the step's table, the suggestions, the open breaches, what the next step should fix. Wait.

The user answers in free text, often mid-step ("try X and report"). Each such answer is a new bench run on one
change; report its delta and wait again. Questions like "how much X makes up for Y" (crit for damage, price for
power) are answered with a bracket of two or three bench runs, never guessed: "break-even at about +40% crit".

## Fixed rules

- **Tower price:** 15 or 20 (25 only for a strong, stated reason). The Sniper's 25 and the Mortar's and Beacon's 30
  are the user's.
- **A node's price follows its power.** Every node, tier 0 included, costs a multiple of 5 picked to fit its
  measured worth (TowerReport's `worth`), at one rate of credits per worth for every tier and every tower. A tier
  sets no price, there is no cap, and no factor raises a later tier: a later node costs more only because it does
  more. The members of a cluster and the sides of a fork share the price of the dearest. TowerReport's
  "suggested" price is exactly that and is where a price starts; set it by hand after the parameters are settled, and
  stay one step of 5 off it only for a stated reason. Never `TowerPriceWriter`. Copy surcharge (x1.25) and
  sell refund (0.75) stay fixed.
- **Absolute stats.** Damage, range, area, durations, stacks, armor penetration and per-tier growth are flat
  amounts (`TowerModifiers.damage(8f)`, `range(0.5f)`), never percentages of base. These stay relative: attack
  speed (`+x` of the rate), crit chance and crit multiplier (already points on one scale for every tower), and debuff
  factors (jam, Vulnerable). A damage or range percent left in a tree (`damagePercent`, `rangePercent`, `*Times`)
  is converted to a flat amount in that tower's retune, unless the user names the factor (Dragon's Breath). Any other move between relative and absolute gets discussed
  with the user first.
- **Per-tier stats** are a tower's own flat bonuses, one set for each tier I, II and III, authored as the tier's
  bonus (`UpgradeTier.gated(xp).withBonus(...)` in the tower's `withTiers`). The tree turns each into the tier's
  **stat node** (`tier.N`, named "Tier N", drawn with its numeral): it carries any number of stats with any values,
  has no price, and unlocks by itself when the tier opens by XP, so it counts in every state at and above that
  tier and is never bought, sold, refunded or saved. It replaces the tier's existing stat nodes: in that tier's step
  the tier's plain stat nodes leave the tree and their effect moves into the tier's bonus, so the node count stays
  about the same. The user names which stats grow and by how much. In the same step, place the stat node first in
  the tier's bottom row of `UpgradeTreePlans` (`node("tier.N", 0f)`), shifting that row right; until a tower's tier
  is retuned its plan leaves the node out and the panel doesn't show it.
- **XP gates stay as they are.** The user set them and doesn't retune them per tower. TowerReport's Rounds tables are
  information; mention a `DOMINANT` or `weak` round only as an open item. Touch a gate (`UpgradeTree.withTiers`) only
  when the user asks, then state it as "XP n = round r" from one `WavePowerReport` run.
- **No implicit passive.** A tower whose bare self does something beyond its basic attack (on-hit effect, trait,
  aura, hidden bonus) moves it into a tier0 node in the `base` step (a mechanics change).
- **The Sniper is the yardstick.** Later towers are tuned to its retuned rows; it is not tuned to them. A tower not
  yet retuned is a stale rival: stronger than intended in its early states. Its rows tell you nothing about the
  nerfed scale, so compare only to the Sniper and to towers already retuned, and say which those are. A final
  cross-tower pass after the last tower settles any ratio that drifted.
- **Prices move with the going rate; reprice once, at the end.** The going rate is the mean power a credit buys of a
  bare tower over the judged towers, so every retuned (weaker) bare tower lowers it and every node's suggested price
  rises. A full-tower bench after a retune can halve it. Keep each tower's node prices consistent with the towers
  already retuned (same worth per credit as the Sniper's current prices) and report the rate shift; do not reprice
  earlier towers as you go. The final cross-tower pass reprices every node at the final rate, once, and re-checks each
  tower's ratio to the Sniper. Re-run `EnemyPowerReport` first when `enemy-power.tsv` is gone.
- Memories that hold: bare Burst (base tree) is every tower's damage floor, Sniper the single-target ceiling, Aerie
  the top single-target vs armor/plating; report any breach. No tower allows for the Beacon; its combos are tuned in the Beacon's nodes. It holds nothing
  alone, so it is judged on the `+` (beside-partners) columns only, and TowerReport prints it "not judged"
  (`TowerSheet.isRival`).

## What is judged, at which states

Measure every state at its **total spent**: tower price plus every node bought. The per-tier stats of every tier the
state reaches are in, free.
1. **Bare** at its price: a valid tower on its own.
2. **Bare + all of tier0**, each leading in its own scenarios.
3. **Each tier whole**, each cluster member, and **each named strategy** (only its nodes) at its own total.
4. **Fully upgraded:** the strongest in one scenario is weak in another.

**The baseline** is the full set of tables from before the nerf, stored in `.claude/skills/jtd-tower-retune/baseline/`
(`tower-stages.tsv`, `tower-prices.tsv`, `towers.tsv`, `tower-scenarios.tsv`). If that folder is missing, the
Sniper's first step builds it before any change: a full `TowerBench` (every tower) and `TowerReport` on the commit
before the nerf, copy the tables in, and commit them alone. Never re-measure it after a change.

Targets:
- **Ratio to the Sniper, kept.** For each state, `value(tower) / value(Sniper)` (Stages table, weighted power per
  credit) is what it was in the baseline, within the bench's noise. Put the power ratio beside it. A baseline ratio
  that was a breach (`DOMINANT`, `weak`) is not copied silently: name it and ask whether to keep it.
- **The curve:** each state's power against the baseline, as a "vs before" share. The early states are expected to
  drop a lot and the late ones to land near 1. A late state far under 1 is a finding.
- Strategies lead in the scenarios the user assigned to each; none is the go-to (TowerReport's "Strategies").
- Members of one cluster are as even as possible, each ahead somewhere ("Clusters and forks").
- Later tiers give stronger nodes (worth climbs from tier to tier); their prices follow the worth, not the tier.
- **The team, read at every step.** A tower is worth more among the others than alone, so after each step read
  TowerReport's Teams, after one `TowerBench --towers <t> --teams` at the end of the step ("vs tier below": the judged team may not more than double what a credit holds from one tier
  to the next), Team shares (what the team of every tower holds without this one) and Climbs (this tower's value at
  a tier over the tier below). A step that lifts the team's climb or makes the tower its keystone is a finding to
  put before the user, whatever the tower's own rows say. `book.html` (the balance skill) draws all three.

## Tools (real game, real code)

```bash
mvn -q compile exec:java -Dexec.mainClass=td.balance.EnemyPowerReport                       # only if target/balance/enemy-power.tsv is gone
mvn -q compile exec:java -Dexec.mainClass=td.balance.TowerBench -Dexec.args="--towers <t>"   # re-measures only this tower: 30 s; --scenarios <some> prints only, faster; --teams also measures the teams: minutes
mvn -q exec:java -Dexec.mainClass=td.balance.TowerReport -Dexec.args="--tower <t>"           # that tower's rows of every table; stores all towers
```
Run the report after every bench run; `--tower` replaces any filter script. `docs/BALANCE.md` explains every column.
Weighted power per credit is the Stages table's `value` and `vs rivals`; a stage is a tier bought whole by the build
that pays best. Change one knob per bench run, so each delta has one cause:
`--scenarios` with those the knob acts in while bracketing (`--quick` is too rough: one figure in ten is off by a fifth to a half), the stored run for the value kept.

- **Strategies** are one entry each in `StrategyBuilds` (tower, name, the node ids it owns). The user may give them as
  node lists or screenshots of the Upgrades panel; write them down, and ask only for what the picture leaves open.
  The bench measures them as `strategy:<name>` and the Strategies table judges them against each other.
- **Read a node in the right table.** A node that acts only on top of others (on crit, on kill, a debuff, against a
  rank) shows near nothing in the Nodes table's `alone` and is often `UNMEASURED`: judge it by "Clusters and forks"
  (the whole tree with that member) and by the strategy that owns it.
- **What the bench cannot see:** its partners are bare and never crit, so a per-source share or a stack several
  copies of the tower build together (cross-fire on a boss) is unmeasured; so are corners and overlap, mixed waves,
  buying order and economy pace. Say so, reason it out on paper, and don't tune for it. A missing enemy behaviour that
  a node is for (enemies that dodge, before the `elusive` scenario) is a new bench scenario: tooling, commit 1, and a
  `MIX` weight.
- For gates only, when the user asks: a full `WavePowerReport` run (two minutes). Never `PlayCheck` (twenty minutes,
  unfinished waves). Labyrinth is not a yardstick: there the towers are built during the wave.
- A prototype that is cheap goes in one scratch worktree for the whole session, with `target/balance/*.tsv` copied
  in. Windows may refuse to delete it: `git worktree remove --force`, then `git worktree prune`.

## Reworking a retuned tower

1. **Measure before on the commit before the change**, in a scratch worktree: `EnemyPowerReport`, one full `TowerBench`
   and `TowerReport`. The stored sheets may be weeks old and `baseline/` is from before the nerf, so neither shows what
   this change did. Keep a copy of `target/balance`; copy the final sheets back to the main checkout.
2. **Work the proposal out on paper first** (stream, refill and average a second, per tier and per fork side), name
   what it cannot do, then bracket it with two or three bench runs.
3. **Judge a fork or cluster at every tier it stands in.** A later tier's free stat can favour one side: two sides even
   at Tier II drifted apart at Tier III because a free refill meant nothing to the side that never waits for one.
4. **Find the cause of a team flag by switching one mechanic off a run.** Read Team shares against the other towers'
   shares, not against the threshold alone: towers multiply, so most of the team's towers sit near it.
5. Settle parameters, then prices, then one `TowerBench --towers <t> --teams` and one `WavePowerReport`. Land it on main with `git merge --ff-only`.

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

## Output

- Each suggestion is one line: `Class.FIELD old -> new  | scenario deltas, power/credit before -> after, ratio to
  Sniper before -> after`. No prose.
- The step's states as one compact table: state, cost, key scenarios, power/credit, power vs before (baseline),
  ratio to the Sniper now and in the baseline. For the Sniper, the last two columns are the curve against its
  baseline and the retuned rivals.
- Answer a design question ("does Unravel fit this tower?") in a few lines with a recommendation, then offer the run.

## Live check, once per tower

After the tower's last step, one look at its Upgrades panel: `td.ui.upgrade.PreviewUpgrades` (headless, `jtd-run`) for the
layout of every tier and each changed node's sheet; the `Driver` only for what that can't show. Never per step.

The shop button's mark (`TowerMarks`) is drawn apart from the board art and may still show a tower's earlier design:
check it against the tower on the board in its retune and redraw it in the table's language (a flat silhouette in
three tones of the tower's colour).

## Info texts, once per tower

After the tower's last step, review everything the player reads about it, in pictures (`td.ui.upgrade.PreviewUpgrades`,
`jtd-run` shots): the tower info panel, the shop button's buy hover popup and every upgrade node's hover sheet. Then
suggest changes and wait.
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

After the tower's last step, review every node's name and glyph against the tower's look on the board and its lore,
then suggest changes and wait. Judge from pictures, not path strings: `PreviewIcons` (each face at 40 and 20 px) and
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
- Each step ends as **exactly two commits**: **1)** mechanics, balance tooling and other complex code (with their
  tests); **2)** parameters, per-tier stat values, prices and `StrategyBuilds` entries only. A step with no mechanics change is the second
  alone. Tooling every tower uses (a new bench scenario) may be its own commit.
- A later change that belongs to an earlier step goes in as `git commit --fixup <that commit>` and is folded with
  `GIT_SEQUENCE_EDITOR="cp <todo>" git rebase -i <base>`, the todo listing `pick`, `fixup` and
  `exec git commit -q --amend -F <msg>` where the change makes a message false (the user prefers reworded messages).
  Only over this tower's unpushed commits. A rename folded into an early commit conflicts in every later one that
  touched those lines; resolve each by script. Before: `git tag retune-backup`. After: `git diff retune-backup` is
  empty, every commit compiles (`git rev-list` + `mvn -q compile`), `mvn verify` passes, delete the tag.
- A content change adds no test. A test it breaks is rewritten on a fixture or deleted, never given a new expected
  number. Update `docs/CONTENT.md`'s tower table and any `docs/BALANCE.md` or `CLAUDE.md` line the step makes false.

## Lessons from the Scorcher's retune

- **Commit in the step's two commits as you go.** Fixups into an earlier step conflict in every later commit that
  touched the same lines (a renamed node, a price on the same line). The Scorcher's restructure needed a scripted
  resolver (take one side of each hunk, then fix what the other side brought back) and still folded tier I changes into
  a later commit. Settle a step, commit it as two commits, and only then start the next. After a restructure, check
  `git diff retune-backup`: a resolver that takes "theirs" can quietly bring back a deleted node.
- **Measure a node the bench cannot see with a sweep, not a guess.** Edit the node's constant, run `TowerBench --towers
  <t>` and `TowerReport --tower <t>`, read the node's worth and cluster row, restore the file (all in one script, the
  file restored in a `finally`). Two or three values of one knob show whether the node responds at all: Heatstroke's
  fuel cap went 3.6 (100), 9.1 (80), 22.5 (60), 31 (40), Meltdown's share was linear. A node that does not respond
  (Thermal Shock, +100% for worth 1.7) needs a scenario, not a bigger number.
- **A temporary scenario changes the stored tables.** Adding a scenario column to `towers.tsv` makes every other
  tower's row stale and `TowerReport`'s rivals vanish (every ratio reads 1.00 DOMINANT). Revert the scenario, then run
  the full `TowerBench` (no `--towers`, about 4 minutes) before trusting a report again. Use team stands with owned node
  ids (`Stand(type, cell, List.of("aerie.deep_freeze"))`) to put Chill or Freeze beside the subject.
- **The bench cannot see a cone past 120 degrees, a tail after leaving range, mixed waves, or a node that only pays
  beside a partner (its alone column reads 0).** Say so, price a combo node by its best scenario, and judge width by a
  `PreviewBoard` render.
- **The user may price below worth on purpose** (a short-range tower is meant to pay a little above the Sniper per
  credit). Report the stage ratios first, then lower prices until they land, and note in the commit that the prices
  sit below worth so the final cross-tower pass leaves them.
- **`DpsProbe.java`** (beside this file) lists a tower's highest-damage builds against one slow plain enemy; compile it
  into `td.balance` (its header has the command). Single target only.
- **Shell and file hygiene.** `sed -i` rewrites CRLF files as LF: run `mvn -q spotless:apply` after it, and in Python
  read with `newline=''` and normalise before matching. Pass Java tools repo-relative paths with forward slashes: a
  Windows path with backslashes in bash loses them and writes a file named `Usersjuras...` in the repo root. Python on
  Windows and bash disagree about `/tmp`; keep scratch files in the scratchpad. `mvn -q verify && git commit`, never
  `;`. `TermWordingTest` rejects a plain word that is also a term ("burns").
- **Pictures.** `PreviewBoard` coordinates in `crop` are board pixels; a full-tier tower kills a lone Walker in about
  a dozen ticks, so `record` a strip from the tick it enters range. A tower beside a path segment the enemy walks
  (not the loop's far side) is needed to catch a stream. A shop icon check is a scratch class painting
  `TowerMarks.paint` next to the neighbours.
- **Mechanics reuse.** Shadow damage is `AttackProfile.asShadow()`; a tower's effect can deal it through
  `TowerHits.apply(target, effect, attack)`. The pool rule (100 fuel in 4 s, time grows with the root of the
  fuel) is shared by every tower: a pace change goes in the final cross-tower pass, not in one tower's step.

## Lessons from the Beacon's retune

- **A support tower is judged, never a rival.** `TowerSheet.SUPPORT` keeps it out of the going rate, the medians and
  every rival comparison (`isRival`, `rivals()`), while its stages, tiers, nodes and clusters get verdicts on what it
  adds beside partners. Its tower price stays by hand. The bench's partners are bare, so what it adds to full-tier
  partners (the Synergies table) is far more than its worth: price above worth on purpose and say so in the commit.
- **A free tier node can carry a mechanic** (`withMechanics()`, its catalogue entry under `UpgradeTree.tierNodeId`),
  and several tiers' mechanics fold into one spec (the jam share is a product of their factors). A passive that must
  exist from the start (it feeds the tower's XP) stays in the bare tower with a neutral value; the node carries the
  benefit.
- **Check every free grant for a build-and-sell loop** before pricing it: a tower sold back at full price, rebuilt, and
  granted XP again feeds any "tier rise" or "XP earned" payoff. Close it at the payoff (it ignores what the grant
  itself opened), not with state.
- **A visual is designed before it is built.** Render a real `PreviewBoard` scene, paint competing looks over it in a
  scratch Graphics2D class (stills, then animated GIF loops sent with `SendUserFile`), and wait for approval. Judge the
  paint cost with `PerformanceHarness pick=<node id>` against a base stored before the change
  (`docs/TOOLING.md`, "Which run when"); a look that draws for every enemy dedupes across lights and drops detail when a frame is crowded.
- **Shell.** A large Python heredoc with quotes can break the Bash tool: write the script to a file in the scratchpad
  with the Write tool and run it. Files are CRLF: normalise before matching and write back with CRLF.

## Lessons from the Obelisk's retune

- **Allow for how much path a range covers.** The bench's lane is straight and passed once, so it overrates a short
  range. A real level's path in reach against the lane's, over the five best cells of each level but Labyrinth: 2.35
  times at 1.5 to 2 cells, 2.6 at 2.2, 2.95 at 3.2, 3.1 at 3.5, 3.5 at 4.5. Divide a tower's ratio to the Sniper by
  the Sniper's figure over its own, each at its range in that tier: about 1.3 for the Obelisk (1.5 at Tier I) and 1.2
  for the Scorcher.
- **Judge a support pick among other towers, not by its alone columns.** Put the same team into `StrategyTeams` once
  for each member of the cluster (scratch, never committed) and compare what the teams hold.
