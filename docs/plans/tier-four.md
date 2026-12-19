# Plan: Tier IV

> Implements `docs/features/FEATURE-tier-four.md` (the design, approved whole by the owner on 2026-12-18).
> Written for a cluster: one orchestrator, up to six builders in their own worktrees, one reviewer at the end.
> **This file and the files in `docs/plans/tier-four/` are all a reader needs.** No memory file is required.

## How to read this plan

| You are | Read |
|---|---|
| The orchestrator | this file whole; `tier-four/wrap-up.md`; a package's file when you brief or accept it |
| A builder | "Rules for every builder" below, your package's section in its file, your tower's section of `tier-four/values.md` |
| The final reviewer | only what the brief in `tier-four/wrap-up.md` names |

| File | Holds |
|---|---|
| `tier-four/shared.md` | Phase 1: tree, free nodes, clean-up, enemy tallies, payload rows |
| `tier-four/sniper.md` ... `beacon.md` | one tower each: card, tree, rules, its packages of Phases 2 and 3 |
| `tier-four/values.md` | **every number the balance will move**, with its source and where it lives in code |
| `tier-four/wrap-up.md` | Phase 4, the live pass, the final review brief, what the balance iteration needs, postponed ideas |

## Goal

Tier IV spreads the power the game has over one more tier and adds none. Tier III gets weaker; each tower's dearest
Tier III power moves to Tier IV, reworked into nodes and spells that make the tower more itself.

**The result of this plan is every mechanic, built, with documented starting values. It is not a balanced game.**
The balance and the visual polish are later iterations. Nobody in this plan runs a balance tool or changes a value to
make something stronger or weaker.

## Fixed for the whole feature

- **Gate:** Tier IV opens at 350 XP on every tower and level (`V-GATE`). Tiers I to III keep 60, 120, 200.
- **Power budget** (alone, in Walkers; targets for the balance iteration, not for builders):

  | | III today | III new | IV new |
  |---|---|---|---|
  | Sniper | 35 | 25 | 36 |
  | Burst | 25 | 18 | 31 |
  | Mortar | 32 | 19 | 29 |
  | Scorcher | 25 | 20 | 29 |
  | Aerie | 31 | 17 | 27 |
  | Obelisk | 53 | 36 | 50 |
  | Team of six | 2337 | 930 | 2300 |

- **Prices:** each tower bought whole costs about what it costs today, so the full Tier IV team costs about 1280
  credits, as the full Tier III team does now. The budget's value per credit rests on that. Each tower's file holds
  its price table.
- **Identity cards:** each tower's file starts with its card. A node never repairs a card's weakness.
- **Node shapes:** round changes a number, square adds an ability, a rhombus is a tier's free node.
- **Node ids follow names** (`sniper.long_shot`). A node whose name stays keeps its id.

## Phases

Each phase ends green on `mvn verify`, is accepted by the owner, and is then squashed to one commit.

```mermaid
flowchart LR
    P1[Phase 1<br/>shared parts] --> P2[Phase 2<br/>trees re-cut,<br/>reworked rules]
    P2 --> P3[Phase 3<br/>spells and<br/>large new nodes]
    P3 --> P4[Phase 4<br/>popup, docs,<br/>live pass, review]
```

| Phase | What the player has after it | Save format |
|---|---|---|
| 1 | Every tower has a free Tier 0 node drawn as a rhombus; a cluster switch carries its follow-up; payloads play by the new rules | raised once |
| 2 | All seven new trees through Tier IV, without the spells; Tier III is weaker, so **the game is harder than today until Phase 3** | raised once |
| 3 | Every spell and large new node | raised once (the Aerie's kept charge) |
| 4 | Buy popup rows, docs, one live pass, the final review's fixes | no |

### Phase 1 packages (`tier-four/shared.md`)

```mermaid
flowchart LR
    T1[T1 tree rules] --> T2[T2 tree look]
    T1 --> T3[T3 Tier 0 nodes]
    S1[S1 clean-up]
    Z1[Z1 tallies and payload rows]
```

### Phase 2 and 3 packages (one file per tower)

```mermaid
flowchart LR
    subgraph Phase2[Phase 2]
        SN1[SN1 Sniper tree]
        OB1[OB1 Obelisk runes]
        BU1[BU1 Burst rework]
        AE1[AE1 Aerie tree and stones]
        MO1[MO1 Mortar tree]
        SC1[SC1 Scorcher captives]
        BE1[BE1 Beacon]
    end
    subgraph Phase3[Phase 3]
        SN2[SN2 Sniper spells]
        OB2[OB2 Moon and Yesterday]
        BU2[BU2 Burst Tier IV]
        AE0[AE0 exit watch, Alarm signs]
        AE2[AE2 Aerie spells]
        SC2[SC2 Unchained]
    end
    SN1 --> SN2
    OB1 --> OB2
    BU1 --> BU2
    AE1 --> AE0
    AE0 --> AE2
    AE1 --> SC2
    SC1 --> SC2
```

Phase 2 has seven packages and six builders: start `BE1` when the first builder is free. The Mortar and the Beacon
are whole after Phase 2. A package depends on nothing outside its arrows and Phase 1.

| Package | Size | Package | Size |
|---|---|---|---|
| T1 tree rules | M | MO1 Mortar tree | M |
| T2 tree look | M | SC1 Scorcher captives | L |
| T3 Tier 0 nodes | M | BE1 Beacon | M |
| S1 clean-up | S | SN2 Sniper spells | L |
| Z1 tallies and payload rows | M | OB2 Moon and Yesterday | M |
| SN1 Sniper tree | M | BU2 Burst Tier IV | L |
| OB1 Obelisk runes | L | AE2 Aerie spells | L |
| BU1 Burst rework | L | SC2 Unchained | L |
| AE1 Aerie tree and stones | M | W1 to W4 wrap-up | S each |

S: a few files, under a day of an agent's work. M: one package, several classes. L: new rules, new state, new visuals.

## Decisions

Short records. Each says what it replaces. Only R4 and R1 change a record in `docs/adr/`.

| # | Decision | Why | Replaces or rejects |
|---|---|---|---|
| R1 | **A Tier 0 free node is a real tier node** (`tier.0`), granted like every other tier's. A tower whose signature is its basic attack gets a mechanic that names and describes it, and its `baseApplies()` empties into that node. There is no code path for a tower without its signature. | One rule for every tier; the panel and the popup read the same source. | The tree's ban on a giving Tier 0; `tower/CLAUDE.md` "a tier 0 node" as a bought node. Amend ADR 0028 by one sentence. |
| R2 | **Follow-ups of a cluster form their own cluster. Switching a member switches every owned follow-up with it, free, along the whole chain.** | The player picked a road, not three nodes. | "A cluster pick sells back what came after the old one." |
| R3 | **A cluster's members keep one tier and one price** (the tree enforces it). A cluster is evened by power, never by price. | The switch is free only if both sides cost the same. | The notes "lower Knell's price" and "Fusion priced by worth". |
| R4 | **The Aerie's spell charge is build state: it is kept between waves and written into the save.** | A charge that survives a wave and is not saved makes a loaded game differ from the played one (ADR 0021). The Mortar's magazine is the precedent (ADR 0024). | Ability charge as fight state for this one bar. Needs a record in `docs/adr/` (new, or 0024 widened). |
| R5 | **Counts that an enemy carries live on the enemy** (frost pulses taken, Tolls taken): one small part, `Z1`. What Obelisks share (one sky, a rune once, Yesterday once) is one collaborator of the world, handed to each stone. | A tower remembers nothing about whom it touched (`tower/scorcher/CLAUDE.md`); two towers must agree. | Per-patch pulse counts; a static map in the stone. |
| R6 | **Every chain that could feed itself stops in code, with a test** (`docs/DESIGN.md` §10): a shell called by Fire for Effect calls nothing; damage an Effigy passes on is never passed on again and an enemy carries one Effigy; Possession takes the dead enemy's pool once and passes it whole; a burning line is not laid where its own ground lies. | Each was found to loop or double in review. | - |
| R7 | **A spell already cast goes on while its tower is frozen. A spell's own hits charge no bar of its tower.** One rule for every tower. | The Burst's hexes already work so. | Per-spell exceptions. |
| R8 | **Every stack of Toll that lands counts toward the rune**, whatever its source. | One rule; Prism lands its stacks on entry or when they have worn off, never each tick. | "Prism's held Toll counts as one Toll taken." |
| R9 | **Unchained pours the tower's own fire over another shape.** Every node the tower owns applies; nothing it has not bought. | One rule, no copy of the node rules in the spell. | "Carries both of its captive's nodes", read as always both. |
| R10 | **Watchman holds its tower** while an enemy that hides stands in that tower's range, as the Spotlight holds its enemy. The Beacon asks the tower whether it aims single shots; it never tests a type. | Without the hold it would switch off the moment it worked. | "Nothing hidden: it does nothing", read each tick; "a Lit Sniper or Aerie" as a type list. |
| R11 | **Nobody pays for the free Steady Aim and Lantern.** Prices and stats stay. | Owner, 2026-12-18. | "The Sniper's base drops a little." |
| R12 | **Names:** Storm Cloud, Effigy, Charged Stones (was "Stacks up to 10"), Cold Snap (the Yeti's Tier III node, was "Deep Freeze"). | The Aerie owns "Deep Freeze". | Working names. |
| R13 | **Accepted name neighbours:** the Scorcher's Shatter is the Aerie's Shatter, one term and one rule. The enemy Yeti's Frozen Breath beside the captive's Yeti's Breath is wanted: the captive behaves like its kind. | Owner, 2026-12-18. | - |
| R14 | **The Dragon's Flame stays a share of the tower's (x0.8), not a flat 6.** | Every stored run used the share. | The feature doc's "Flame 6". |
| R15 | **Only a pulse that can freeze counts toward the freeze.** Cryo ground and a Yeti stream with Cold Snap share the enemy's count; the pulse that completes it freezes for its own time. | One sentence for the player: "every 4th pulse of frost". | A count per source. |
| R16 | **Every free node has its own glyph.** Static and Arc, Kinship and Prism stop sharing one. | A rhombus shows what it gives. | The feature doc's open question. |
| R17 | **Grudge counts every hit of its Sniper on an Elite, Champion or Boss**, a ricochet's hop too. | No exception to explain. | - |
| R18 | **Frost hurts a frozen enemy more wherever it comes from**: the share of a frost pulse a Coated shell carries takes the frozen bonus (`V-MO-CRYO-FROZEN`) as the ground's own pulse does. It still counts nothing toward the freeze. | Owner, 2026-12-18. One rule for the player. | The plan was silent. |
| R19 | **Splash is one term and one rule for the Burst and the Mortar**: a shot that lands hits everyone in its core in full and everyone out to its edge for a share. The term's text speaks of a shot, not a stone; the Mortar's shell texts name it, and its buy popup lists Splash beside Heavy. The Burst's Tier 0 node keeps the name. Built in `MO1`. | Owner, 2026-12-18. The two towers land by the same rule (`BurstBlasts`, `MortarImpact`); one word for it, as with Shatter (R13). | Splash as the Burst's word alone (built in T3). |
| R20 | **Soul Harvest doubles everything that earns Souls**: with it a Soul comes for half the damage, whether a stone or a Soulbrand burst dealt it. One rate for the whole tower. | Owner, 2026-12-18. One rate for the player to keep in mind. | Souls flying home at the plain rate, so that Soul Harvest doubles the stones alone, as its text said before. |
| R21 | **A Flare's called shells leave one after another, at a Barrage's gap, and wait for nothing**: they fly while a volley is still leaving the barrel, and the reload under way goes on. A call is pure extra. | Owner, 2026-12-18. It reads as a called barrage and each blast is seen on its own. | All three at once; a call that waits for the volley's last shell. |
| R22 | **The slow fade wins**: once a stone with Slow Fade has given an enemy Toll, that enemy's Toll fades at Slow Fade's step, whatever adds Toll afterwards (a stone without it, a Prism). It goes back to the plain step only once the Toll is gone. Built in `OB1`. | Owner, 2026-12-18. The player's own towers never make Toll fade faster. | The last Toll taken sets the step (built in OB1's first half). |
| R23 | **The Yeti's Breath starts on Oil's numbers and has knobs of its own**: its node holds its own Flame, flow and refill, as the Daemon's and the Dragon's do (`V-SC-YETI-*`), so the balance iteration can move them apart from Oil's. **A cold pulse lands after its half second of stream** and deals what was poured in it; the tick the tank runs dry gives a last one, and a stream that stops early loses what it poured since the last pulse. **The cluster of Torment, Terror and Cold Snap is named Captive's Power.** | Owner, 2026-12-18. | The Yeti on Oil's numbers with no knobs of its own; a pulse at the start of each half second; other names. |
| R24 | **The Hexer's two new clusters are named Hex's End** (Reckoning / Blight Cloud) **and Hex's Grip** (Choking Hexes / Hex of Backlash). **Under Backlash regeneration strikes even at full health**, where it would have restored nothing. **A Doom's payout is true damage** (the owner's name): damage that no reduction changes again, a measure of damage beside reduced and lethal and not a damage type, so a shield and the counts by type treat it as its type. The Effigy uses it too. | Owner, 2026-12-18 (names, Backlash); the orchestrator (exact damage: the plan's rule had no path in the code). | Regeneration striking only for what it would have restored; a payout scaled up inside the Burst by the target's reductions. |
| R25 | **A rune's shadow reaches everywhere within the Sundial's reach**, not only where the shadow lies. **A Knell strikes an enemy once for each rune**, however many knelling stones' fields hold it. **The Alarm sounds while any enemy, hidden ones too, is past the finish line or within 4 cells of its exit**, whichever is further out. | Owner, 2026-12-18: a fixed 8 cells makes no sense on some levels; one rule for a rune, counted or knelled. | A rune striking outside the field only under the shadow itself; each knelling stone striking; an Alarm at a fixed 8 cells; an Alarm deaf to hidden enemies. |
| R26 | **The Grudge raises every shot of its Sniper, and the first crit of a shot it aimed, at any enemy, spends it**; a hop adds a stack on a high rank (R17) and never spends. **A hop of a Hollow Point round Bleeds its enemy too.** **A dodged shot does not hop.** **The Beacon in its own light counts for Kinship and may be Mentor's apprentice.** | Owner, 2026-12-18: a crit on anyone spends the Grudge; the orchestrator's catch, accepted: a hop's crit on a bystander would throw away what was built for the prey. | A Grudge only against high ranks that waits for the next one; a hop that carries the stats and no Bleed; a missed shot that flies on; a Beacon left out of its own Kinship or Mentor. |
| R27 | **What asks about the end of a lane asks one shared part, the exit watch**, which reads the enemies once a tick. **While an Aerie's Alarm sounds, the end of each lane that holds an enemy lights up and every ringing Aerie carries a bell**; no enemy is marked, so a hidden one is not pointed at. Built in `AE0`, before `AE2`. | Owner, 2026-12-18: no mechanic scans every enemy for itself, and the player has to know the Alarm is sounding and where. | A scan for each Aerie on each turn; an Alarm shown only in the tower's info pane; a sign over the enemies. |
| R28 | **A Static discharge is one magic hit for all its stacks.** | Owner, 2026-12-18: static, arc and electricity are magic. As built. | Nothing; it settles a question of the review. |
| R29 | **A spell that picks a crowd counts only enemies its tower may see**: the Storm Cloud's place and the crowd a loose captive hovers over. | Owner, 2026-12-18: a spell must not point at a hidden enemy. | The first build, which counted every enemy. |
| R30 | **A Snap Shot that does not break its cast frees the cast when it arrives**, so another charged Sniper may try; its own charge stays spent. A Snap Shot always crits, so only a blinded tower's miss or a target that is gone can fail it. | Owner, 2026-12-18. | The first build, where a missed shot kept the cast claimed to its end. |
| R31 | **A loose captive pours its tower's Flame with what the nodes put on an enemy, and none of the stream's bands**: Core and Blue Flame do not reach it. | Owner, 2026-12-18: as built; the texts say so. | A loose captive that takes the stream's bands. |
| R32 | **Switching the Aerie's stone empties its bar.** The bar is otherwise kept between waves and in the save (ADR 0051). | Owner, 2026-12-18: the Bloodstone's bar fills faster, and a kept charge would be filled with one stone and cast with the other. | A charge kept across a switch. |
| R33 | **Names:** the Sniper's bar is Patience, the Scorcher's Unchained bar is Strain, the Scorcher's Tier IV cluster of Possession, Scorched Earth and Shatter is Captive's Legacy, the Aerie's spells are Eagles and Ice Shockwave, and the unit of the Aerie's bar is Freeze. | Owner, 2026-12-18: the builders' working names stay. | Nothing; the plan had no names. |
| R34 | **A Long Shot's hits along its line add to the Grudge on a high rank and never spend it**, as a hop does (R17, R26). **Shatter bursts only ice its own tower made**, also when another freeze takes the enemy on the tick its own ends. | Orchestrator, 2026-12-18: R17 and the Shatter rule applied to cases the review found. | The first build, where line hits passed the Grudge by and a ledger entry outlived its freeze. |

## Rules for every builder

You own the code you write and keep building on it: what you leave is what the next package starts from.

**Read first:** `CLAUDE.md`, the `CLAUDE.md` of every package you touch, and `docs/DESIGN.md` before a structural
choice (a new type, interface, switch, state field). Then your package's section and your tower's values.

**Values**
- Every number in `tier-four/values.md` goes into the code exactly as written, as a named constant or a number in the
  tower's `*Upgrades` content. Write where it lives into the "Where" column in the same commit.
- **Change no value to balance anything.** If a value looks wrong or breaks the game, build it as written and report it.
- Run no balance tool: no `TowerBench`, `TowerReport`, `EnemyPowerReport`, `TowerPriceWriter`, `PlayCheck`, `BossCheck`,
  `/jtd-tower-retune`. Run `td.PerformanceHarness` after you change per-tick, per-frame or painting code.
- A number you need that the plan does not give: stop and ask.

**Code**
- One mechanic in as few classes as possible, with no check for one kind or one tower. A field of a row beats a
  `this == KIND` test. Ask a tower, never test its type.
- `checkstyle-debts.xml` only shrinks. Never add a line, raise a limit or widen the import map.
- A constraint in a `CLAUDE.md` that your change makes false is fixed in the same commit.
- Shared tables (`EffectKind`, `TowerTerm`, pictogram, marker and look tables, `TowerEffectDraw` permits and the
  painter's switch, `UpgradeTreePlans`, `balance/StrategyBuilds`, `StrategyTeams`, `HarnessTowers`): add or change only
  your tower's rows. Do not reorder or reformat.
- Node ids named by the balance code (`StrategyBuilds`, `StrategyTeams`, `HarnessTowers`) must keep compiling and
  `BenchBuildsTest` must pass: move your tower's ids there to the nearest new build. Do not run the bench.
- Do not touch `GameSaveText.FORMAT`: the orchestrator raises it once per phase.

**Tests** (the repo's "Tests" rules decide; this is the short form)
- Test what does harm: a rule, money, a save, a figure the player decides on, a tick that throws. Test a mechanic on a
  fixture built in the test. Never name a built-in node, enemy or level in a new test.
- No test for looks, wording or draw order. A content change adds no test.
- A test that a content change breaks is rewritten on a fixture or deleted, never given a new expected number. Before
  deleting, make sure the harm it guarded has a test.
- Each package section lists the harms that need a test. More is fine if it meets the rules.

**Visuals**
- The simplest look that reads: flat, few masses, the tower's own colours. No polish.
- Board content goes through the frame pipeline: a draw record, a painter case, never AWT in a builder.
- A sign over an enemy is a flat symbol with one fixed light, not an in-world thing.
- One `PreviewBoard` render or one `jtd-run` shot per new visual, saved and named in your hand-back. No more live work:
  the feature has one live pass, in Phase 4.

**Verify, in this order:** a test; a `PreviewBoard` render for a look; `mvn verify` before every commit;
`td.PerformanceHarness` when tick, frame or paint code changed (exit 2 means the machine was slow: run it again).

**Commits:** in your worktree, on your branch. Subject in imperative mood, capitalized, no period, no footer. Stage
files by name.

**Stop and ask the orchestrator when**
- a rule in the plan contradicts the code, a `CLAUDE.md` or another rule of the plan;
- you need to change a file another package owns, beyond adding your row to a shared table;
- a value is missing, or a rule can be read two ways that play differently;
- a Checkstyle rule can only pass with a new debt, or the performance harness stays over budget;
- a decision would pass the test in `docs/adr/README.md`;
- a permission prompt or a blocked command stops you. Do not work around it.

**Hand back:** what you built; commits; each test and the harm it guards; the last lines of `mvn verify`; the harness
verdict if run; the picture's path; the values whose "Where" you filled; anything open.

## Rules for the orchestrator

- **Briefs.** A builder knows only its brief. Each brief: the ownership sentence above; effort set explicitly to high;
  "read `docs/plans/tier-four.md` § Rules for every builder, then `<file>` § `<package>`, then your tower in
  `values.md`"; the base commit; what the package may not touch; the stop list. Give a rule with its scope and its
  reason, not as a bare order.
- **Worktrees.** One per builder, branched from `main`'s tip when the phase starts. Other sessions use the main
  checkout: never build or measure there, and stage only your own files, by name.
- **Integration.** Rebase each finished branch onto `main` in the order of the arrows, never merge. `mvn verify` on
  `main` after each. Raise `GameSaveText.FORMAT` once, in the phase's last commit. Never push.
- **Acceptance of a package:** its tests guard the listed harms, the values are as written, no debt grew, no
  type test or kind check slipped in, the picture reads.
- **End of a phase:** `mvn verify` and `td.PerformanceHarness` on `main`; tell the owner what the phase added and how
  to see it; after the owner's yes, squash the phase to one commit (keep apart a tooling fix or a bug of `main`),
  write its message fresh.
- **One reviewer at a time.** At most one Fable subagent; use it for the Fable part of the final review
  (`wrap-up.md`). Do not give it your conclusions.
- **Fable is spent on three things only** (owner, 2026-12-18, to finish inside the usage limit): a question about a
  rule, the risky code of a package at its acceptance, the final review. The rest is Opus's:
  - *First review.* An Opus reviewer that did not build the package checks the acceptance list and reports in at most
    30 lines. The orchestrator reads that report, the hand-back and the risky code only. Phase 3's risky code: SN2 the
    claim that keeps two Snipers off one cast, the charge spent only when the shot fires; OB2 the backward step that
    never moves an enemy forward, once a day across stones; BU2 the Effigy's chain stop, the cloud while its tower is
    frozen; AE2 the saved charge and its record, the carry-back along lanes, the eagles' claim, the Boss freeze limit;
    SC2 Possession passing once, Scorched Earth not laid twice, one piece of code for three captives, the Dragon's
    path against the paint budget.
  - *Integration.* An Opus integrator rebases, resolves the shared tables, runs `mvn verify` and raises the save
    format. It brings the orchestrator only a conflict that is not a row beside a row.
  - *Hand-backs* are at most 40 lines and point to files. Logs go to files; the orchestrator reads their last lines.
  - *Waiting costs.* Every notice wakes the orchestrator and makes it read its whole session again: one notice per
    run, at its end, never one per step.
  - *Phase 4 starts in a fresh session*, from "Where the build stands".
- **Progress:** a short line to the owner when a builder hands back, asks or is stuck; none by the clock.
- **Stop and ask the owner** when a builder's question is about a rule of play, a name or a value; when a phase cannot
  go green without changing the design; when the paint budget cannot be met by a simpler look.

## Where the build stands

Written by the orchestrator on 2026-12-18 in the evening, for the session that takes over. Git shows the commits;
this says what is owed. W2 removes this section when the plan moves to `shipped/`.

- **Phase 1** is built, accepted by the owner and one commit ("Build the shared parts of Tier IV").
- **Phase 2** is built and accepted by the owner (2026-12-18), one commit per tower at the owner's wish. `mvn verify`
  is green on its tip (2716 tests) and the save format is 21. Decisions R18 to R26 came out of it.
- **Phase 2's performance verdict** (measured after the restart, at full speed, pinned, on `bf6dd1b42`; p99). In
  budget: the default loadout (tick 0.76 ms, frame build 0.87 ms, 721 KB, paint 8.0 ms at 1x and 15.97 ms at 2x, so
  the 2x paint has no room left), `beacons`, `hexes`, `few-mortars`, and Scorcher (tick 0.98 ms), Sniper and Burst
  alone. Over, and over the same before the feature, known gaps of `TODO.md`: `zones`, `nukes`, Mortar alone. Over
  since the feature and fixed in three commits of their own: Aerie alone (tick 1.105 ms and 1051 KB a frame build;
  0.72 ms and 557 KB with the fix; 0.937 ms and 668 KB before the feature), Obelisk alone (held frames 18.0 ms at 2x;
  11.3 ms with the fix; 8.7 ms before). With the fixes the default loadout reads tick 0.62 ms and paint 13.7 ms at 2x.
- **Owed at Phase 3's end, before its acceptance: one look at the ticks that are in budget but slower than before
  the feature** (`29363b3f6`, p99, same machine and day): `beacons` 0.78 to 0.90 ms, `few-mortars` 0.57 to 0.68 ms,
  Obelisk alone 0.35 to 0.46 ms (its board holds 92 enemies at the peak against 80, and a profile put the feature's
  own Obelisk code at 9% of its tick), default 0.585 to 0.62 ms. Profile each against the base (`--jfr`), fix what
  the rules do not need, and report to the owner what remains and why. Faster than before: Aerie, Sniper and Burst
  alone, `zones`; the same: `hexes`, `nukes`, Scorcher and Mortar alone.
- At a phase's end run the harness the same way: pinned, on `main`'s tip, in a worktree that holds a copy of the main
  checkout's `perf/machine-speed.txt`: the default loadout, `beacons`, `hexes`, `zones`, `nukes`, `few-mortars` and
  `only=` each of the six towers, and the same run on the phase's base to compare with. **The owner's measure
  (2026-12-18): a slower engine (tick, frame build) is not accepted and gets a fix; a small slowdown in painting is
  accepted, since `/jtd-visual-polish` redoes the towers' looks later; a large one in painting is not.**
- **Phase 3 is built, reviewed and on `main`** (2026-12-18, night): AE0, the bell follow-ups, AE2, OB2, SN2, BU2, SC2,
  each with its review fixes, then two commits that keep `DefinedEnemyMob` and `GameWorld` inside their limits
  (`MobHitTaker`, `EnemyWatches`), the save format (22) and the ice ledger's fix. `mvn verify` is green on the stack
  (2789 tests). Decisions R28 to R34 came out of it. **Not yet accepted by the owner and not yet squashed.**
- **Phase 3's performance** (pinned, on `f28becd6d`; p99; base is `29363b3f6`, before the feature). The first run put
  a board of Scorchers over the tick budget (1.195 ms); two commits of their own brought it back, with every
  loadout's `Game:` fingerprint unchanged: a mob's stats are resolved again only when an arriving effect changes
  them, and a Scorcher keeps its spec. Ticks now, base in brackets: default 0.57 (0.585), `beacons` 0.74 (0.78),
  `hexes` 0.43 (0.45), Obelisk alone 0.24 (0.35), Scorcher alone 0.71 (0.96), Aerie alone 0.42 (0.94), Sniper alone
  0.16 (0.18), Burst alone 0.21 (0.19, inside the noise of two runs). **Still slower: `few-mortars`, tick 0.63
  (0.57) and frame build 0.63 (0.58).** Its average tick is cheaper than the base's; the heavy ticks hold new content
  at work (the Beacon's node that reveals lays Reveal on every enemy in its light each tick; the Sniper's spells and
  Pursuit), and the frame build draws the Beacon's lantern panes and the sheet's new ability rows. Told to the owner
  at acceptance. Paint: all in budget that was; Burst alone at 2x 13.5 ms (11.2), Obelisk alone at 2x 8.3 ms (6.1).
  Over as before the feature: `zones`, `nukes`, Mortar alone.
- **Then:** the owner's acceptance of Phase 3 (what it added, how to see it, the readings in `wrap-up.md` § "Carried
  from the build"), and the squash, one commit per tower as for Phase 2, the performance and tooling fixes apart.
- **Then Phase 4.** `tier-four/wrap-up.md` § "Carried from the build" holds what Phases 1 and 2 left for it.

## Done

- All four phases accepted and squashed; `mvn verify` green; `td.PerformanceHarness` in budget.
- Every row of `values.md` has its "Where"; every rule of the feature request is built or listed in
  `wrap-up.md` as postponed, with the owner's yes.
- The final review's findings are fixed or answered.
- `TODO.md` holds the postponed ideas and no entry this feature closed.
