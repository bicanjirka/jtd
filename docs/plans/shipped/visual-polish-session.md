# Plan: the visual polish session

> **Status: done, 2026-12-23.** All packages shipped; the report is in the memory archive
> `archive/visual-polish-session-2026-12-22/`.
> The preparation with the owner, then one long session run by a Fable orchestrator that the owner steers while
> awake: what is left of the board's look in `TODO.md`, the bosses' review, and every enemy family by
> `FEATURE-enemy-look-polish.md`. It finishes all of it, no leftovers, and closes `FEATURE-board-clarity.md`.

## 1. The aim

Bring the board to its final look: the effects still in the older painted set, the bosses' weak spots, and every
enemy in the flat style, at the bar of the Mortar's blasts (`docs/art/benchmark-blasts.png`) and the polished towers.
What shipped is liked and built round.

**The session finishes everything in scope; nothing is left undone** (owner, 2026-12-21). Every package ships. What is
still not good enough after its review rounds ships as it stands and its weak spots become `TODO.md` entries
(**Where**, **Approach**), as the towers' did ("Weak spots of the polished ..."). What only the owner decides
(section 8) is asked live; while it waits, the session works on.

At the end: every package on `main` (effects, bosses) or on `enemy-look` (enemies), each with old beside new;
`report.md`, an index with absolute paths, open questions first; the accepted weak spots as `TODO.md` entries;
`FEATURE-board-clarity.md` closed and moved to `docs/features/shipped/`.

**Shipped** means: the rows of `FEATURE-board-clarity.md`, "Redrawn one family at a time", the tower polish's
"Shipped" table and every tower body it polished, and the direction the owner picks in section 3.

## 2. The preparation

| Step | Who | What, and why | State |
|---|---|---|---|
| D1 Enemy measuring tools | Opus builder, reviewed by me | the `enemies` crowd loadout; the harness's line of kept pictures, pixels and drops; `EnemyStrides` (pose changes a second, foot-slip) | on `main`, `b0f553495` |
| D2 Speed study | Fable subagent, me measuring with no agent alive | section 4 | done: `docs/features/shipped/enemy-look-polish/speed-study.md`, runs in memory `archive/enemy-look-2026-12-22/d2/` |
| D3 Direction draft | Opus builder, a Fable review, a second round | section 3; the owner picks from the reworked draft | done: `draft/enemy-direction` `a3ef6cc60`; README and pictures in memory `archive/enemy-look-2026-12-22/d3/` |
| D3b Who judges pictures | four blind reviews on the 5.6 agents, one brief and one clean folder; the owner noted their own faults first, then marked the merged list of 42 with the authors hidden: 10 must fix, 15 real, 17 no fault | Must-fix faults found, findings the owner called no fault, tokens: **Opus `high` 8, 9 of 28, 188k**; Opus `medium` 6, 5 of 19, 142k; Fable `high` 6, 9 of 28, 253k; Sonnet `high` 5, 11 of 25, 136k. Opus `medium` and Sonnet missed the part put to jump in a turn. The two faults Opus `high` missed (an affix plate, a leg's leap) the others saw, so the judge's step now names every sheet and each walk's largest step. Limit: the reviewers knew the kinds of faults planted, not where. Opus at `high` judges every picture, A3's and W's too | done |
| D4 Merge `player-spells` | owner | three looks of the session touch its files | done: `main` `8e6e881c1` |
| D5 Clear stale worktrees | me, each checked not live | two removed, what they held being on `main`; the branches `spike/*` and `draft/enemy-direction` with its worktree stay until W | done |
| D6 Permissions | me, by `fewer-permission-prompts` | no rule is needed: in the rehearsal no agent met a prompt or a refusal, and in some 60 earlier sessions and agents about 20 calls of thousands were refused. A rule for `python`, `java` or `mvn` would allow any code. A refusal that asks for a fact is answered by looking the fact up and making the call once more, alone | done |
| D7 Rehearsal, a whole package | me | the Sandling and the Sand Reaver, from two builders on one brief to a fast-forward: every step of the path worked. Effort: the builder at `medium` drew the better Sandling, the one at `high` a slightly better Reaver for a third more tokens and time, so builders run at `medium`. A blind judge, a fresh fixer that fixed all seven findings in one pass, a Fable design review whose findings went into N0a and N0b, a rebase without conflict, base and new timed in turn. Per agent: the table in section 5, "How long" | done |
| D8 The machine | owner | on mains; sleep and update restarts off; no other session in the main checkout until `report.md` exists. The owner starts the session on Claude Code 2.1.354 or later, fast mode off, with `/model fable` and `/effort high` | |
| D9 Commit the request, the skills, this plan, the pick | me | all on `main`; the pick is the first commit of `enemy-look` (`docs/features/shipped/enemy-look-polish/pick.md`) | done |

## 3. The enemies' direction (D3)

Pilots: the **Walker** (most seen, hooded, a face, legs), the **Golem** (heavy; its ranks show nothing today) and the
**Drone** (a flier in swarms).

The first draft (branch `draft/enemy-direction`) tried three materials, 6 to 96 poses, 32 and 64 facings, ranks as worn
pieces and a Golem affix file. A Fable review found that the material alone hardly shows at play size, and that ranks,
affix accents, the flier and motion are what a player sees. The owner picked **material H** (soft parts round in flat
tones, hard matter cut in planes), **ranks as growth of the body**, and **12 poses, 24 where the stride is long on
screen**. A second round reworks the draft to H only, with ranks as growth, clearer affixes, a Drone that reads as
flying and films labelled by pose count; smoothness is judged in the live game from the draft branch.

The owner picked on 2026-12-22, after marking the merged findings of four blind reviews: **round and smooth in few
tones**, stone too, planes only for horns, metal and plates; **12 poses, 24 for long strides**; the risen rank parts
at **two thirds** of the draft's height; the affixes as drafted, the Iron helm and the Armored plate redrawn. The pick
and its sheets become the first commit of `enemy-look`, under `docs/features/shipped/enemy-look-polish/`: the bar every
reviewer compares to. The pick is written as numbers too, so no builder guesses: the poses by the stride's screen
size, the flier's height band and its shadow's size and tone, the affixes with a body look and their priority, each
rank's grown part per pilot.

## 4. The speed study (D2)

Measured on 2026-12-21, base and spikes in turn, no agent alive (`speed-study.md` after D9):

- The flat material costs nothing in a frame; its first sight is about 40 % cheaper.
- 12 or 24 poses and 64 facings cost nothing measurable on the judged board; 24 poses cost about 14 % of the slowest
  frames in the `enemies` crowd of 235, a board no level has.
- What more poses use up is the room for coated pictures (8 Mpx today; 12 poses ask 8.4, 24 ask 13.1): it grows to 16.
- An unkept pose answered by its neighbour and the rim kept as its line alone cut the pictures painted past the
  allowance and the rims' pixels.
- A falling grain or streak pops at the stride's wrap at any pose count on the Sandling and the Raincloud, half as much
  on the Sand Reaver: it ends and starts at full size. The owner marked it no fault: a redrawn look lets it
  grow in and shrink away, no look is redrawn for it. The study's first
  list also named the Relay and Gale; seen in pixels, the Relay does not jump and Gale jerks slightly.

**The room left today** (judged board, 2x): Paint p50 6.2 ms of 8, p99 14.1 of 24; tick p99 0.36 of 1; frame build
p99 0.56 of 2. The crowd's Paint p99 is 24.8 ms, already over 24.

## 5. The session

### Packages

| Id | Package | Route | Owned files (main ones) | Branch |
|---|---|---|---|---|
| P0 | Preflight: `player-spells` merged; the plan, skills and pick committed; `mvn verify` green; branch `session` and worktree `before` at `main`; worktree `enemy-look`; the bases of section 7; the start in the journal | orchestrator | none | |
| T1 | Dark on dark: `LookChecks` reports effects' tones on every floor and each boss phase's ground, and of each tower's painted body the share at 3:1 or more against each floor's lightest stop (a report, no failure: the best tone alone passed an Obelisk mostly under 1.5:1); the **all-families sheet**, every polished family at one scale, 1x and 2x, rendered on `session` after each wave and in W with the enemies after the rebase (a start: memory `archive/enemy-look-2026-12-22/theme/family.py`), and one line in `jtd-visual-polish` that puts each finished family on it | Opus, tool | `.claude/skills/jtd-run/td/ui/LookChecks.java`, the sheet's tool, `.claude/skills/jtd-visual-polish/SKILL.md` | `session` |
| E1 | A tower's own moments (jammed glow and spark, leaving the cell, placement hover, range, selection) and a crit's star (moving every frame, flat) | family + reviewer | `TowerGlowArt`, `TowerDepartureArt`, `GroundMarkPainter`, `TowerSelection`, `EnemyMomentFrameBuilder.critSpark`, `HitMomentArt.crit` | `session` |
| E2 | An enemy caster's bolt | single look | `HexReleaseFrameBuilder`, `BeamDraw` | `session` |
| E3 | The Stormcaller's windings and ring; the Hexer's picks told by outline | family + reviewer | `StormcallerDesign`, `HexerDesign` | `session` |
| E4 | The Obelisk: rune, notches, hour shadow, Tier IV height, Stillness, the plain field's faintness, a jammed stone, its mark; the planes that face the light lighter, the main one (`#625d78`) first, hue, dark front, rune and shape kept (owner, 2026-12-22), done when T1's share at 3:1 is clearly up, measured on the stone in its own field, which lightens the ground under it and so works against a stronger plain field; `MenhirCut` also draws the player's Menhir (`MenhirArt`), whose lit planes follow so that the two still match, and nothing else of it (owner, 2026-12-22): film it before and after; **not** the four violets | family + reviewer | `ObeliskWorks`, `MenhirCut` (seen in `MenhirArt`), `TowerMarks` (Obelisk), `ZoneLooks.FIELD_PLAIN` | `session` |
| E5 | The Scorcher's loose captives redrawn as the creatures on the stand: faceted in several tones, seen as a body and not a mask; the Dragon's fire behind it in one layer, not two see-through ones; the body comes and goes as one picture (`ThinningLayer`), never facet by facet (`docs/UI.md` section 8, rule 17). No harness board shows a loose captive: `report.md` lists it as not timed. Reads, not changes: `ScorcherBodies`, `ScorcherCaptives`, `CaptiveCut`. Their break-out, return and what they do stay (owner, 2026-12-22) | family + reviewer | `CaptiveArt` | `session` |
| S1 | Sheets for the owner, nothing changed: a spell's mark beside its node's pictogram at true size; the Ruby's birds at 1x in play; the Aerie's missile count with the readouts Off | Sonnet | none | |
| K1 | The Keeper: its health bar marks the health its wind-up returns to (with a test: a figure the player decides on); its glass turns the dunes, laid over a few paints; the chevrons run backwards, from a share the frame build reads as it reads a boss's mood, without frame state kept between frames | single look ×2 | `EnemyBarsFrameBuilder`, `GroundPainter`, `PathMarkerFrameBuilder` | `session`, after E1 |
| A2 | Enemy audit of every family, each look with the ranks its levels let it have | Sonnet gathers; the picture judge names the weak spots; the orchestrator writes the verdict rows from that text; the owner confirms the touch and redraw rows (section 8) | `docs/features/shipped/enemy-look-polish/audit.md` | `enemy-look` |
| A3 | Boss triage: one contact sheet a boss, each phase at 1x and 2x, body and fight effects; keep, touch or redraw | the picture judge names the weak spots; the orchestrator writes the rows; the owner confirms them with A2's | `docs/features/shipped/enemy-look-polish/bosses.md` | `session` |
| BB | Boss bodies where A3 says, in their own `*Being` files, never `td.ui.being`; a boss drawn in a family's file goes with that family's package | Opus per boss or two | the boss's own `*Being` | `session` |
| BE | Boss fight effects where A3 says, every boss, those players meet most first; packages of one or two bosses that fill any free slot from wave 2 on | Opus per boss or two, reviewer | the boss's `*Art`, `*Aura` | `session` |
| N0a | Enemy foundation, the mechanics on today's art: one gait row a look (stride, foot lift, poses), read by `BeingSprites` and the design alike, a look without one throwing at start-up, a boss's row beside its entry in `EnemyBeings` and not in its `*Being` file, which BB edits; a planted-foot helper on `BeingPose`; shed matter (grains, rain, sparks) as a mass of its own that grows in and shrinks away and that `EnemyExtents` and `BeingSkeleton` skip, since icons, aim, eggs and bars hang on the body's extent; the picked poses, the 12 among the 24; an unkept pose answered by its neighbour, under coats too; a rim kept as its line alone; the coat shelf sized by the counted demand (16 Mpx), the outline, skeleton and art counts checked against 24 poses; the study's tools `PictureDemand`, `PoseJumps` (matching a part to the nearest of its kind, never by its index, which reports jumps nobody sees), `PictureCost` as `jtd-run` tools; a turn print beside `PoseJumps`: parts that overlap and swap order, and planes that change tone, between neighbouring facings | Opus alone, reviewer | `td.ui.being`, `BeingSprites`, `BeingPose`, `EnemyStrides.java`, the three tools | `enemy-look` |
| N0b | Enemy foundation, the looks on the three pilots, drawn anew in their families' files from the pick's numbers; `draft/enemy-direction` is read for how it was done, never merged: the picked material (round and smooth, stone too; planes for horns, metal, plates and glass) chosen by the being; tones of cut planes steady through a turn (by height band, tops light); the rank ladder as growth, its shared pieces once (the narrowed eyes, a spike and a limb with a tip of another tone); the rule by which a head sorts over the body it sits on; the affix look as its own key of the pose, one a body, by its priority; the flier's height band and its shadow; `EnemyRosterSheets` draws the facings at 2x too, for the turn sheet. **The owner accepts the pilots before any family starts** | Opus alone, reviewer | `td.ui.being` (looks), the pilots in their families' files, `EnemyRosterSheets.java` | `enemy-look`, after N0a |
| M1 | The Minotaur's walk: its hooves on the planted stride instead of a pendulum, no leg leaping in one pose; its shape, colours and size stay (owner, 2026-12-22) | Opus, reviewer | `MinotaurBeing` | `enemy-look`, after N0a |
| N1 | Soldiers (`HostSoldierBeings`) | Opus, reviewer | its file | `enemy-look` |
| N2 | Beasts and the Bronze Bull (`HostBeastBeings`, `BronzeBeings`) | Opus, reviewer | its files | `enemy-look` |
| N3 | Hive (`HiveBeings`) | Opus, reviewer | its file | `enemy-look` |
| N4 | Sands, with the Keeper's body as A3 says (`SandsBeings`); the rehearsal's Sandling and Sand Reaver are on `draft/sands-medium` and `draft/sands-high`, drafts from before the pick to look at, not to merge | Opus, reviewer | its file | `enemy-look` |
| N5 | Storm (not the flat Twins), Rift and Forge, with the Colossus's and Molten Core's bodies as A3 says (`StormBeings`, `RiftBeings`, `ForgeBeings`) | Opus, reviewer | its files | `enemy-look` |
| W | Wrap-up, and board clarity closed | fresh Fable + orchestrator | docs | both |

An enemy the audit calls weak is redrawn within the owner's picked direction, its lore and identity kept. A boss is
only touched, as the owner asked: a boss the triage would redraw gets its weakest parts fixed, and the redraw goes into
`TODO.md` with its draft. The flat Storm Twins, Talos and Warden are not touched; of the Minotaur
only its walk is (M1).

### Out of scope, stays in `TODO.md` word for word

- **The owner's, 2026-12-21:** the Mortar's carried Nuke, the Daemon's covered face, the Scorcher's upright gun, the
  Sniper's other weak spots, the Obelisk's four violets, the gauges' place, the Alarm's pictogram, the Aerie's other
  weak spots (ruby against ice, the spire, the nest's bowl).
- **Settled, 2026-12-20:** each Scorcher fire keeps its own outline (oil licks, the Dragon's billows, the Daemon's talons, the
  Yeti's needles); no reviewer's finding reopens it.
- **The plan's, each with its reason:** the damage numbers' density (a live review with the owner); a vertical file of
  enemies (a design question); the Landslide's turn budget (accepted by the owner on 2026-12-20).

A `TODO.md` entry is closed only for what was fixed; one fixed in part keeps the rest word for word. Each accepted weak
spot and each weak spot seen on the way becomes an entry (**Where**, **Approach**).

### Waves

Every agent of a wave ends before the next starts; speed is measured between waves with no agent alive.

```mermaid
graph TD
  P0[P0 preflight] --> W1
  subgraph W1[Wave 1]
    N0a[N0a foundation mechanics]
    E1[E1 tower moments, crit star]
    E3[E3 Stormcaller, Hexer]
    T1[T1 dark on dark]
    A2[A2 enemy audit]
    A3[A3 boss triage]
  end
  W1 --> M1((measure))
  M1 --> W2
  subgraph W2[Wave 2]
    N0b[N0b foundation looks, pilots]
    E4[E4 Obelisk]
    E2[E2 caster's bolt]
    E5[E5 loose captives]
    K1[K1 Keeper]
    S1[S1 sheets]
    BB[BB boss bodies]
    M1w[M1 Minotaur's walk]
  end
  W2 --> M2((measure))
  M2 --> O{owner accepts the pilots}
  O --> W3
  subgraph W3[Wave 3]
    N1[N1 soldiers]
    N2[N2 beasts]
    N3[N3 hive]
  end
  W3 --> M3((measure))
  M3 --> W4
  subgraph W4[Wave 4]
    N4[N4 sands]
    N5[N5 storm, rift, forge]
  end
  W4 --> M4((measure))
  M4 --> W[W wrap-up]
```

BE packages fill any Opus slot free from wave 2 on, most met bosses first; while the owner looks at the pilots, BE and
the rest of wave 2 go on.

At most four Opus builders at once, reviewers and fixers counted in; Sonnet agents and the one Fable subagent count
apart. A slot a finished package frees inside a wave takes the next package of the same wave that shares no file, or a
BE package. There is no end time: the session runs until W is done ("How long", below). It does not start
without the owner's direction pick.

### How long

Measured in the rehearsal, 2026-12-22, on a package of two looks (tokens as the Agent call reports them):

| Agent | Wall time | Tokens | Pictures opened |
|---|---|---|---|
| Builder, Opus `medium` | 19 min | 219k | 15 |
| Builder, Opus `high` | 25 min | 292k | 15 |
| Picture judge, Opus `high`, two drafts at once | 3 min | 131k | 16 |
| Fresh fixer, Opus `medium`, seven findings | 7 min | 148k | 10 |
| Design review, Fable `high` | 9 min | 203k | none |

The first `mvn verify` of both builders and the fixer stopped at Spotless on line endings, so each ran it twice. A short
run with `--draws` takes 60 to 85 s, base and new in turn twice 4.5 min, a crowd pair 2.5 min.

**Estimate: 13 to 18 hours of running**, most likely about 16, without the owner's time at the pilots or a usage limit's
wait. It takes 9 minutes a look to draw and two review rounds a package: waves 1 to 4 about 2, 2.5, 2.75 and 2.5
hours (the soldiers' nine looks are the longest package), measuring 2, W 2, and 2 for merges, questions and what
goes wrong. N0a, N0b and the boss packages have no measured match: they are the estimate's weak part. After wave 1 the
orchestrator compares the clock with it and tells the owner.

## 6. Agents and cost

- **The orchestrator** (Fable, effort high) runs the session: reviews each package for mechanics and design, looks at
  one tiled final sheet and GIF a package itself (not the films), merges, measures, keeps the journal, and brings the
  owner what section 8 names. Diffs in full only for T1, N0a, N0b, K1, E1's crit star and E2; the rest by their
  reviewer's verdict and the stat, and every diff's painting paths against the speed list ("How a look is made fast",
  `jtd-visual-polish`). Tiny follow-ups it writes itself; anything larger goes to a fresh builder.
- **Models (2026-12-22, the 5.6 release):** Fable 5.2 runs the session and judges plans, mechanics and design; it is
  Anthropic's pick for long-horizon agentic work. Opus 5.6 builds, and judges pictures at `high` (D3b). Sonnet 5.6 renders and
  gathers; it reviews no pictures. In P0 one Opus and one Sonnet agent answer with the model ID their
  system prompt names; every hand-back starts with that ID, and the journal keeps it with the effort passed.
- **Effort is passed on every Agent call, never left to a saved default:** `high` for a Fable review, a picture
  reviewer and N0a and N0b; `medium` for every other builder and fixer (D7: the same brief at `high` cost a third more tokens
  and time and won one look of two).
- **One Fable subagent at a time:** W's review of the whole against the request, the plan and the decisions, which sees
  none of the session's reasoning; its pictures are judged by the picture judge beside it.
- **Opus builders:** one per package, in its own worktree, scope and owned files from the table. A builder draws, runs
  its rounds and films, and hands back once with every question. Briefs and reports are files in the job folder.
- **Picture reviewers** (the picture judge, at effort `high`): strict, from ready films and a turn sheet (eight facings,
  the back among them, at 2x), by `jtd-visual-polish` step 5, for every "family + reviewer" row. A
  reviewer's findings go to a **fresh fixer** that reads the findings file; a builder is never resumed after a review,
  its cache is cold by then. Up to three reviewer rounds; what the third still finds short of the bar ships as an
  accepted weak spot in `TODO.md`. What hides what the player acts on gets two more fresh fixers; if it still does, the
  kind keeps its old look and the owner is asked.
- **The owner's notes** on a sheet go to a fresh fixer like a reviewer's findings, and outrank them.
- **A weak spot, against not done:** a weak spot is a look that was drawn, reviewed, and is still faulted after the third
  round's fix. Every scope item and every look of a family is drawn; none is skipped as a weak spot. A kind the last
  reviewer judges worse than the old keeps its old look, and the owner is told.
- **Sonnet:** renders and gathers facts (A2, S1, the contact sheets for A3).
- **Every builder brief:** "You are the owner and long-term maintainer of jTD; its design is yours. Technical debt paid
  today multiplies in value over time." The skill to load; the decisions and accepted deviations, never the
  orchestrator's opinion of the looks; no command over 4 minutes; targeted tests while working; `mvn verify` on the fast
  cores in the foreground; no `td.PerformanceHarness`, no `git stash`, no polling; blocked by a permission: stop and report.
  "Read 'How a look is made fast' in `jtd-visual-polish`; your hand-back has a paragraph **Speed**: each look kept or
  live, by that list." "Start from the files this brief names and read on where your change needs it: callers,
  siblings, the helper you would otherwise write twice. Leave finished history unread." "Do not edit `TODO.md`, the
  feature tables or `docs/art`: put entries in your hand-back." "Commit on your branch at each round's end." "Keep each file's line endings; a script that writes LF stops `mvn verify` at
  Spotless." For a family, too: "Draw only the ranks the audit says the look can have. One row of numbers a rank. Your
  hand-back prints reach, height and centre (`EnemyExtents`) per rank, old beside new, and how many pictures the look can
  ask for." The
  untimed counts (`PictureDemand`, `PoseJumps`, `EnemyStrides`, the turn print) are allowed.
- **Every reviewer brief:** "Read `films.py motion` and the sheets this brief names first; open single frames only round
  a moment they name; read neither `TODO.md` nor earlier findings." A picture finding: kind, seed, film and frame, what
  is seen, the cause where the films or the being's file show it (else "cause unknown"), the change, the frame that will
  show it fixed, its weight (hides what the player acts on, short of the bar, taste). A fresh fixer who saw none of the
  pictures works from the findings file alone.
- **A usage limit or a dead agent:** restarted fresh from its branch after the reset, with the journal's state; never
  retried in a loop.
- **The orchestrator's context:** the journal first, then compact at each wave's end.
- **Count, roughly:** about twenty builders (BB and BE as A3 names them), twelve to fifteen reviewers, some fixers,
  three Sonnet agents, one Fable subagent at a time. Spend where it buys quality: a reviewer per family, never a second
  agent for what a command does.

## 7. Speed

**The rule** (owner, 2026-12-22): a slower figure is never merged unsaid. Tick, frame build and its allocation, paint
at 2x (typical and p99) and at 1x (p99), held frames, the side panels' pulse and paint, first sights, pictures dropped:
a figure slower than the base is fixed, or brought to the owner with its size and what it buys, who accepts it or not.
Trades the owner already holds good, within the budget: a boss fight's majesty, a player spell's big effect, and
**smooth enemy motion**, which may spend the room section 4 shows. A tick or a frame build over its budget is always
fixed. Every look is built by "How a look is made fast" (`jtd-visual-polish`).

- Only the orchestrator runs `td.PerformanceHarness`, with no agent alive, pinned to the fast cores, after the
  power-throttling check and a cool-down until the machine reads under 1.05x (memory: `jtd-paint-is-outside-the-harness`).
- **Bases in P0**, from `before` at unchanged `main`: the short run, `--full`, and the crowd loadout (`enemies`), each
  `--store --draws`, the `--draws` text kept in the journal with each run's `Game:` line. Each worktree that measures
  gets the `perf/` sheets copied (`perf/` is not in git). The `boss=<id>`, `pick=`, `zones` and `hexes` bases are run
  from `before` at the measure point that needs them.
- **The harness alone does not see a small regression:** it calls a run slower only past about a tenth at p50 and more
  at p99. It also calls one slower that is not: in the rehearsal the unchanged base read 21 % slower than itself at
  the held frame build's p99. So at every measure point the base runs from `before` and the new build in turn: base, new, base, new. New
  is slower when it reads above both base runs by more than they differ from each other, or on `SLOWER`. `CLOSE` or a
  doubt is settled by a `--full` pair. Every package's rows in `--draws` are read against the base's table even when
  the verdict is fine, so one package's gain can't hide another's loss. A slower result is bisected package by package.
- **Measure points:** after each wave, on `session` (the short run and the boards of the wave's packages: `boss=<id>`
  for K1, BB, BE; `zones` for E4; `hexes` for E2; `pick=` for E3's picks), and on `enemy-look` (the short run, the
  crowd). A package whose draw kinds have no row in any `--draws` is listed in `report.md` as not timed.
- **The enemies' figures**, base and new in turn, brought to the owner with N0a and N0b and then with each family:
  - the crowd: Paint (2x) p50 and p99 (24.8 ms on `main`), the means of `EnemyBodyDraw`, `EnemyRimDraw` and
    `(first sights)`, coated pictures dropped;
  - the judged board: every figure, pictures dropped, the counted coat demand at 2.19x (`PictureDemand`) against 16 Mpx;
  - a body's first sight in the picked material against today's (about 2.3 ms, `PictureCost`); the towers' sheets identical.
- **A regression the owner does not accept:** a fresh fixer gets the draw kind, the numbers and the speed list; after
  two failed fixes the look is simplified or its commit dropped, with a `TODO.md` entry. The session goes on.
- A run that reads 3x slow: throttling first, then once more; twice `NO VERDICT`: section 8.
- `--full` pairs on `session` and on `enemy-look` in W.

## 8. What the owner decides

The owner steers while awake. The orchestrator brings these as one question each, with films or a sheet and its pick,
and works on meanwhile; a question still open when nothing else is left ships the best in-rule version, and the question
goes into `report.md` and `TODO.md`:

- the three pilots after N0b, before any family starts (the only stop);
- the touch and redraw rows of A2 and A3, as one question;
- each family's final sheet, as it ships: the owner's notes go to a fresh fixer;
- a figure slower than the base (section 7);
- a change to a shipped look's shape, colours or timing (section 1);
- a change to a rule of a `CLAUDE.md`, an ADR or `checkstyle-debts.xml` (section 4 lists what stays inside);
- paint over the budget: the look is simplified until it fits, the richer version is the question;
- S1's sheets: a spell's mark against its pictogram, the Ruby's birds, the Aerie's count with the readouts Off.

A package that cannot be brought to the bar in three review rounds ships with its weak spots in `TODO.md` (section 6).

The session does not start, and reports, if P0 finds `mvn verify` red, no direction pick, an agent alias that does not
name a 5.6 model, or the harness giving `NO VERDICT` twice in a row. A later `NO VERDICT` twice in a row stops measuring, not the session:
the packages go on and wait on `session`, `main` stays at the last measured tip, and they are measured once the machine
reads true.

## 9. Git and the wrap-up

- **`main` moves only when measured:** T1, E1 to E5, K1, BB, BE are rebased onto the branch `session`, `mvn verify`
  green, one commit each; `main` only fast-forwards to a tip of `session` that passed `mvn verify` and its measure
  point. Stage by name; never `git add -A`; no footer lines; never push.
- **`enemy-look`:** the owner's pick first, then A2, N0a, N0b, N1 to N5, each measured as section 7 says; rebased onto
  `main` in W. Packages of one wave may each add a row to `EffectLook` or a palette enum: they are rebased one at a time and both
  rows kept. At every merge the files changed on `enemy-look` and on `session` are checked for overlap; BB never
  touches `td.ui.being`.
- **Shared files** (`TODO.md`, the feature tables, `docs/art`, `report.md`) are the orchestrator's alone: it writes the
  builders' entries from their hand-backs.
- **W:** a fresh Fable reviews everything against the request, this plan and the decisions, and the picture judge the
  final sheets and films, and T1's sheet of every family, beside it; their findings go to fresh
  builders, and what they leave becomes accepted weak spots. `docs/art` is rendered on `main` first, then `enemy-look`
  is rebased and rendered; look checks; `--full` pairs on both; one `jtd-run` live pass per branch; the request's family
  table; `TODO.md`; this plan's status.
- **Board clarity closed in W:** its last row ("The Aerie's nest and birds") is marked by what shipped with the Aerie
  polish and the owner's answers from S1; the feature moves to `docs/features/shipped/`, its open entries to `TODO.md`.
- **Squash** is the owner's, after acceptance.

## 10. The journal and the report

`<job>/journal.md` holds the state, so a compaction loses nothing: the packages and their state, the base hash, every
run with its verdict and "agents alive: 0", the owner's answers, the weak spots accepted. At each package's end a short
progress line in the chat too, with the health of every running agent.

`<job>/report.md`, key points first: the open questions of section 8, each with two options and a pick; what shipped
where (commit, branch); each package's old-beside-new GIF and final sheet by absolute path; speed before and after, and
each trade the owner accepted; the weak spots accepted, each with its `TODO.md` entry; weak spots seen on the way; what
was not checked.

## 11. The orchestrator's prompt

```text
You lead the visual polish session of jTD until every package of the plan is done. You are the owner and long-term
maintainer of jTD; its design is yours. Technical debt paid today multiplies in value over time.

Read first: docs/plans/shipped/visual-polish-session.md (this plan; it binds), docs/features/shipped/FEATURE-enemy-look-polish.md and
the owner's pick (docs/features/shipped/enemy-look-polish/pick.md on the branch enemy-look),
docs/features/shipped/FEATURE-board-clarity.md, the skills jtd-visual-polish, jtd-visual-polish-of-tower (its rules on what
shipped) and jtd-visual-polish-of-enemy, and the section "The board's look" of TODO.md. Memory: agent-cluster-roles,
visual-polish-go-to, jtd-art-style-the-witness, jtd-boss-visual-threshold, jtd-runs-and-checks,
jtd-paint-is-outside-the-harness, jtd-git-rules.

The bar is the Mortar's blasts and the polished towers; for enemies it is the pick, rounder and smoother than the
towers, and then the three pilots the owner accepts. Every look is built by "How a look is made fast" in
jtd-visual-polish, and no slower figure is merged unsaid (section 7). The owner is awake and steers: bring what
section 8 names as one question each, with its pictures and your pick, and work on while it waits; the pilots after
N0b are the only stop. Finish everything: no package is left undone. What three review rounds leave short of the bar
ships with its weak spots as TODO.md entries, as the towers' did. The main checkout is yours until report.md exists.

Run P0; the preparation (section 2) is done, so don't repeat it. Work the waves of section 5, at most four Opus
builders at once and one Fable subagent at a time, every agent briefed by section 6, its effort passed on every Agent
call (builders and fixers medium; N0a, N0b, the picture judge and Fable high). Measure only between waves, with no
agent alive (section 7). Keep the journal current after every step and compact at each wave's end; the journal is your
memory. Write a short progress line at every package's end, with the health of every agent and run.

End with report.md (section 10).
```

## 12. Decisions

- **One session, several packages.** Context: the owner wants the look finished; the work is several requests' worth.
  Decision: waves of packages that ship alone, all finished in one session, the shortfalls as accepted weak spots in
  `TODO.md` (owner: "no leftovers"). Rejected: one feature a session (slow); one branch for all (one bad package
  blocks the rest); parking what is not at the bar (leaves work undone).
- **The study and the direction first.** Context: the owner asked that feasibility be measured first and wants to see
  where the enemies go before any family is redrawn. Decision: tools, study and draft before the session, the owner
  picks; the session builds the foundation and every family on `enemy-look`. Rejected: the study inside the session
  (measured among renders); three pilot families only (the owner wants it all finished).
- **The owner steers** (2026-12-22). Context: the owner is awake through the session and wants to steer the looks and
  decide on speed trades. Decision: questions go to the owner as they come, the session works on meanwhile; the
  pilots are the one stop. Rejected: a night alone with questions for the morning.
- **Waves, measured empty.** Context: the orchestrator cannot pause a running builder, and renders beside a run spoil
  it. Decision: every agent of a wave ends before a run. Rejected: quiet windows inside a wave.
- **No slower figure unsaid, measured in turn** (owner, 2026-12-22). Context: the harness calls a run slower only past
  about a tenth, and several packages measured together can hide one another. Decision: base and new run in turn at
  every measure point, each package's draw rows read; a slower figure is fixed or accepted by the owner; smooth enemy
  motion, boss fights and player spells are trades worth paying; `main` moves only to a measured tip of `session`.
  Rejected: the harness's verdict alone; merging on `mvn verify` when the machine can't measure.
- **Into a long session** (owner, 2026-12-22). Context: by its agent count the plan was then 18 to 26 hours (now section 5, "How long"). Decision: one run
  until done, the enemy foundation split so its mechanics start in wave 1, the boss triage in wave 1 and the boss
  effects in any free slot. Rejected: two sessions; boss effects capped to the most met.
- **Models by strength** (owner, 2026-12-22). Context: Opus and Sonnet 5.6 came out the day before the session, Opus
  5.6 ahead of Fable 5.2 on vision and spatial benchmarks, at the same price as 5.5. Decision: Fable orchestrates and
  judges design, Opus builds, the picture judge was chosen by four blind reviews of the draft (D3b);
  effort passed on every Agent call; every agent reports its model ID.
  Rejected: switching on published benchmarks alone; keeping Fable as the only judge of pictures.
- **Ranks in bands.** Context: a Grunt is 10 to 14 px across at 1x. Decision (owner): three bands at 1x, five steps at
  2x, the badge exact. Rejected: five silhouettes at 1x.
- **Every rank of the ladder is drawn** (owner, in the session). Context: the levels send only some ranks of some
  looks. Decision: each redrawn look has all five ranks, judged on the ranks sent today and on the ladder's top.
  Rejected: drawing only what a level sends.
- **The session ended on its own** (owner, in the session: "continue autonomously by existing rules"). From the five
  families on, what the plan, the pick and earlier answers settle was decided by the orchestrator and said in
  `report.md`; the families and the enemies' foundation were joined with `session` on one branch and measured there,
  and `main` was fast-forwarded to that tip.
