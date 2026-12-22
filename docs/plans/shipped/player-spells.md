# Plan: Player spells

> Implements `docs/features/shipped/FEATURE-player-spells.md`, all three steps.
> Written for one builder who implements every phase in order on the branch `player-spells`, and one reviewer who
> accepts each phase. **This file and the files in `docs/plans/shipped/player-spells/` are all a reader needs.**

**Progress:** phases 1 to 10 are done (phase 9: `74a1010c4`, phase 10: `da9ca9033`); phases 3 to 8 are not yet
reviewed by Fable. The player casts the six tower spells, the Aerie's two, the Rift's Tether and Breach, and the new
Lightfall, Air Strike and Menhir, each with a draft look; towers cast them themselves only under the playtest rule,
which the balance tools and the harness turn on. Next: the polish phases 11 to 13, then phase 14. Worktree
`C:\Users\juras\AppData\Local\Temp\claude\spells\work`. The short run after phase 10 is within every limit; it reads
slower than the branch's base on the tick (p99 about +35 %), and as much already at phase 8: timed in turn in one
sitting, phase 10 and phase 8 tick alike (p50 0.108 against 0.111 ms, p99 0.47 against 0.44 ms), while their games
differ. Phase 14's `--full` run judges it. Bases with `pick=mortar.air_strike`, `pick=obelisk.menhir` and
`pick=beacon.lightfall` are stored; `only=OBELISK` with the Menhir picked reads tick p99 0.25 ms, frame build p99
0.24 ms, paint p99 9.8 ms. Each phase's deviations are in its commit body.

## How to read this plan

| You are | Read |
|---|---|
| The builder | this file whole; `engine.md` and `ui.md` before phase 2; your phase in `phases.md`; `values.md` when a number is needed |
| The reviewer of a phase | "Fixed for the whole feature" and "Decisions" here; the phase's section in `phases.md`, above all its "Check" |
| The owner | `questions.md` first; then "Phases" here |

| File | Holds |
|---|---|
| `player-spells/engine.md` | types and packages, the cast's way from the EDT to the tick, saves, the hand-over of the six spells, charges, validity, the Menhir's blocking, the Breach's absence |
| `player-spells/ui.md` | toolbar, keys, tap and hold, aiming input, threads, the frame records |
| `player-spells/looks.md` | each new look: its plain draft, and the brief its polish phase starts from |
| `player-spells/phases.md` | every phase: scope, files, tests, docs, check, size |
| `player-spells/values.md` | **every number the balance will move**, with its source and where it lives in code |
| `player-spells/questions.md` | the request's open questions and every gap found, two options each, one picked |

## Goal

The player casts spells while a wave runs: buttons left of the tower buttons, keys `1`–`9`, aiming on the board. The
six tower spells of Tier IV leave their towers' hands, three towers get a new spell (Air Strike, Menhir, Lightfall), and
the Rift gets the Tether and the Breach.

**The result of this plan is every mechanic, built, with documented starting values. It is not a balanced game.**
Nobody in this plan runs a balance tool or changes a value to make something stronger or weaker. The balance iteration
comes after (`TODO.md` gets its entry in phase 14).

## Fixed for the whole feature

- **The engine decides, the UI asks.** What a spell does, whether it is ready and whether an aim is valid are answered
  by `td.spell.PlayerSpells` on the game loop. The EDT never reads a mob or a tower's fight state.
- **A cast is a request** the next tick consumes (ADR 0019). It is consumed inside `GameEngine.doTick`, never from
  `applyRequests`, which also runs while paused.
- **Casts land only while a round runs.** A request met by a tick outside a running round, or after the outcome, is
  refused and dropped, and spends nothing. What a spell left on the board ends with the wave.
- **One player spell per tower, one charge per tower.** A player spell's bar stops at its cost.
- **Keys:** `1` `2` the level's basic and advanced spell, `3`–`9` Sniper, Burst, Mortar, Scorcher, Aerie, Obelisk,
  Beacon. Tier buys `a s d f g`. Speeds `h j k`. On the menu `1`–`9` still start levels.
- **A spell already cast goes on while its tower is frozen; a spell's own hits charge no bar** (R7 of the Tier IV
  plan). Every chain that could feed itself stops in code, with a test (`docs/DESIGN.md` §10).
- **The towers' own spell targeting survives only as the house caster**, which runs only under the playtest rule
  `spellsCastThemselves`. Normal play never turns it on after phase 4.
- **Looks are drafted plainly while building** and finished in phases 11 to 13 through the `jtd-visual-polish` skill.
  A draft uses hairlines, flat fills and existing role colours; it invents no art.
- **Spell tiles are drawn as tower tiles are:** three-tone flat marks on the 40-unit grid, on `HudToggleButton` with
  `ControlFace.tile(accent).withChip(key)`.
- **Names in code:** the spell is "Breach" to the player; its classes are `BreachSpell` and `LevelSpell.BREACH`,
  never `Breach` (`td.path.Breach` is a lane's wall) and the save word `breach` stays the walls'.

## Phases

Each phase ends green on `mvn verify`, is one commit on `player-spells`, and is accepted before the next starts.

How the work runs, for speed and price (adapted from `jtd-visual-polish` and `jtd-visual-polish-of-tower`):
- **Reviews.** The builder accepts each engine phase by its own strict review against the phase's "Check" and the
  decisions. Fable reviews twice: the foundation (phases 1 and 2, done) and the whole branch once in phase 14, a
  Fable that saw none of the rest, before the live pass. A polish phase's rounds are reviewed by an Opus reviewer that
  did not draw them, from films made ready for it.
- **Agents.** A build, a test run, a render or a speed run is a command, never an agent. A Sonnet agent may gather
  facts or render; drawing and judging stay with the builder.
- **Sessions.** A long session pays again at every step for what it has read. Each group of phases (3–4, 5–7, 8–10,
  each polish phase, 14) may start a fresh session: end a group with this plan's "Progress" line current and the
  line that starts the next one given to the owner. After a compaction, finish the phase and hand over the same way.
- **Pictures.** About ten a polish round, as sheets, never numbered frames one by one; old beside new only at the
  draft and at the end.

```mermaid
flowchart LR
    P1[1 Keys move] --> P2[2 Book, port,<br/>house caster]
    P2 --> P3[3 Spell bar,<br/>ready marks]
    P3 --> P4[4 Aiming and casting,<br/>the hand-over]
    P4 --> P5[5 Aerie's stones]
    P4 --> P6[6 Tether]
    P6 --> P7[7 Breach]
    P4 --> P8[8 Lightfall]
    P4 --> P9[9 Air Strike]
    P4 --> P10[10 Menhir]
    P5 --> P11[11 Polish: aims,<br/>marks, tiles]
    P7 --> P12[12 Polish: the Rift's]
    P8 --> P13[13 Polish: new<br/>tower spells]
    P9 --> P13
    P10 --> P13
    P11 --> P14[14 Wrap-up]
    P12 --> P14
    P13 --> P14
    MA([polish-aerie on main]) -.-> P5
    MO([polish-obelisk on main]) -.-> P10
```

| # | Phase | Step | What the player has after it | Touches the looks of | Save format | Size |
|---|---|---|---|---|---|---|
| 1 | Keys move | 1 | Tier buys on `a`–`g`, speeds on `h j k`; `1`–`9` do nothing in play | - | no | S |
| 2 | The book, the port, the house caster | 1 | The game as today; Sniper, Burst and Scorcher spells are cast through the book by the house caster | - | raised | L |
| 3 | The spell bar and ready marks | 1 | Buttons with keys, variants and counts; a ready tower keeps its lit pip; nothing is castable yet | - | no | M |
| 4 | Aiming and casting | 1 | **The player casts** Long Shot, Storm Cloud, Effigy, Soul Hunt, the Dragon's flight, Whiteout; the towers no longer do | - | no | L |
| 5 | The Aerie's stones | 1 | Eagles and Ice Shockwave are the player's | **Aerie** (waits for `polish-aerie` on main) | no | M |
| 6 | The Rift's Tether | 2 | Key `1` on the Rift, a stock of up to two | - | no | M |
| 7 | The Rift's Breach | 2 | Key `2` on the Rift once wave 8 is won | - | no | M |
| 8 | Lightfall | 3 | The Beacon's node and spell | - (the Beacon's shipped looks are built round) | raised | M |
| 9 | Air Strike | 3 | The Mortar's node and spell | - (the Mortar's shipped looks are built round) | raised | L |
| 10 | Menhir | 3 | The Obelisk's node and spell | **Obelisk** (waits for `polish-obelisk` on main) | raised | L |
| 11 | Polish: aims, marks, tiles | - | Final aiming looks, casting-tower mark, ready mark, spell tiles | Aerie (the Eagles' stretch) | no | M |
| 12 | Polish: the Rift's | - | Final Tether thread and Breach | - | no | M |
| 13 | Polish: new tower spells | - | Final plane and shells, Lightfall, Menhir stone | **Obelisk** (the stone) | no | L |
| 14 | Wrap-up | - | Docs, `--full` speed run, one live pass | - | no | S |

S: a few files. M: one package, several classes. L: new rules, new state, new visuals.

Phases 5 and 10 start only once main holds their polish branch: rebase `player-spells` onto main first. Phases 6 to 9
do not wait for either. If `polish-obelisk` is still open when phase 9 is done, phases 11 and 12 run before phase 10.

## The cast, from the key to the tick

```mermaid
sequenceDiagram
    participant K as Key or mouse (EDT)
    participant M as SpellInput (EDT)
    participant F as Frame build (game loop)
    participant B as PlayerSpells (game loop)
    participant T as The tower's SpellCaster
    K->>M: key 4 down
    M-->>F: SpellAiming snapshot, one volatile
    F->>B: sight(aiming)
    B->>T: preview(aim)
    F-->>K: frame with the aim, red where invalid
    K->>M: key 4 up, or a click
    M->>B: request(CastRequest), a queue
    Note over B: waits while paused or while a boss's turn holds the loop
    B->>B: castDue(tick): pick the caster, resolve the aim, check
    B->>T: cast(aim)
    T-->>B: cast or refused, nothing spent when refused
    B-->>K: SpellBar snapshot: counts, refusals to flash
```

## The aiming state machine

```mermaid
stateDiagram-v2
    [*] --> Idle
    Idle --> Idle: key of a spell not ready, flash
    Idle --> Idle: key of a ready Global spell, cast
    Idle --> Held: key of a ready spell down
    Idle --> Latched: click on a ready spell button
    Held --> Idle: key up within the tap time and the selection is valid, cast on it
    Held --> Latched: key up within the tap time otherwise
    Held --> Idle: key up later, cast at the cursor
    Held --> Idle: Esc, right-click, focus lost
    Latched --> Idle: click on a valid spot, cast
    Latched --> Latched: click on an invalid spot, flash
    Latched --> Latched: same key or button, next ready tower
    Latched --> Held: another ready spell key down
    Latched --> Idle: Esc, right-click, tower key, level end, restart
```

A press repeated by the system while the key is down is ignored. In `Held`, the cursor where the key went down is a
free line's start. Details are in `ui.md`.

## Decisions

Short records. Only D1 becomes a record in `docs/adr/` (0053, phase 2); the rest stay here, in Javadoc or in a package's
`CLAUDE.md`, as the README's test says.

**D1. A player's cast crosses threads as a request holding board coordinates, and the engine alone decides.**
- Context: the EDT knows the cursor; only the game loop may read mobs and fight state.
- Decision: `CastRequest(source, skip, AimInput)` holds a source, how often the player asked for the next tower, and
  points. `PlayerSpells.castDue` resolves caster and target in the tick and re-checks validity. The preview a frame
  draws comes from the same check, run at frame build.
- Rejected: the EDT picks the enemy and sends a reference (a live mob on the EDT); the UI validates (two truths);
  `applyRequests` consumes casts (they would land while paused).
- Consequences: a cast aimed one frame ago may be refused; it spends nothing and the button flashes.

**D2. A new package `td.spell` holds the book; the port a tower implements lives in `td.tower.spell`.**
- Context: tower kinds may not import `td.world`, and nothing may import a kind.
- Decision: `td.tower.spell` is a leaf of values and one interface (`SpellCaster`); kinds implement it. `td.spell`
  takes rosters, never the world, and is held by `GameWorld`. Both get a block in `checkstyle-imports.xml` and a row in
  `docs/DESIGN.md` §2 in phase 2.
- Rejected: the book inside `GameEngine` (549 lines, fan-out); the port in `td.tower.ability` (it may import only
  values, the aim needs `td.enemy` and `td.path`).
- Consequences: `td.level` imports `td.spell.LevelSpell` and `LevelSpellSet`, two values, to name a level's spells.

**D3. The towers' own targeting becomes `SpellCaster.ownAim()`, used only by `AutoCaster` under a playtest rule.**
- Context: benches and `PlayCheck` drive `GameEngine.doTick` with no player in the round.
- Decision: `PlaytestRules.spellsCastThemselves`. On: before the towers' turns each ready caster casts at its own aim.
  Every balance tool and the performance harness turn it on; the dev panel has its checkbox.
- Rejected: a `PlayerAction.Cast` in play scripts (every stored play and the searching player would need a casting
  strategy before any spell is measured); deleting the pickers (the benches would measure towers without their
  spells).
- Consequences: a bench cast moves from the tower's own turn to just before the towers' turns of the same tick, and a
  bar no longer banks past its cost. Measured numbers move a little; the balance iteration re-measures.

**D4. One charge per tower is a rule of the bar, not of the caster.**
- Decision: `Ability` says whether the player casts it; such a bar takes no unit past its cost, and stamps the tick it
  became ready. Wave start, Full Bars and the Aerie's kept bar are unchanged.
- Rejected: letting the bar fill to five and counting only one (a hidden second charge after a cast).

**D5. The book's slot order and stocks are build state; everything else of a spell is fight state.**
- Decision: one save line, `spells`, with the Tether's stock and the slots in order. Ready charges are fight state
  (ADR 0021) but for the Aerie's (ADR 0051). The Breach's lock follows the round number; its once-a-wave renews as a
  wave starts. Pending requests are dropped on restore. This applies ADR 0021 and 0051; no new record.
- Rejected: saving ready charges (a wave starts from its save, and bars renew).

**D6. The Menhir blocks walking only, by capping the step in `MobTick`.**
- Context: `PathMotion.java` is at the 600-line limit; shoves, throws, carries and flights already move mobs in ways
  boss fights depend on.
- Decision: a world collaborator `td.enemy.LaneBlocks`. `MobTick.runLive` asks it how far the mob may walk. A mob may
  not walk *into* a stone's circle; one inside may walk out; anything that is not a walk ignores stones. Waiting is not
  an effect: the mob's casts, traits and timers go on.
- Rejected: Daze on arrival (immunities would let a Champion through, and Daze silences); a zone kind (zones pulse,
  they do not stop); a stop inside `PathMotion.advance` (line limit, and jumps would need exceptions).
- Consequences: one line in `td/enemy/CLAUDE.md`. A stone always ends by time, so a wave cannot be held for ever.

**D7. The Breach uses the mob's existing "away" errand with a homecoming.**
- Context: `td/enemy/CLAUDE.md`: a mob that leaves and comes back is away, never taken out of the roster.
- Decision: `BreachSpell` sends each taken mob away for a set time; its homecoming puts it at the start of the lane it
  walks. Away means no valid target, untouched and unticked, so health and every effect stand still.
- Rejected: removing and re-adding (reads as a cleared wave); ticking effects while away (a new path through
  `MobTick`, and a kill with no body on the board).

**D8. The Tether's "cannot hide or dodge" is one new effect kind, `TETHERED`.**
- Decision: `TETHERED` sets stealth to none and caps agility at none, is applied at full length past tenacity and
  immunities (as a fight's own debuffs are, `applyOwnEffect`), and is what the thread is drawn from. Daze and Priority
  are the existing effects; Daze goes through the usual admission, Priority is applied like `TETHERED`.
- Rejected: Reveal plus Daze alone (a Boss immune to Daze would still dodge).

**D9. An aim is drawn from generic marks the engine returns.**
- Decision: `AimPreview(valid, marks)` with `AimMark` rings, lanes, units, cells and stretches in board units. The
  frame build turns them into two draw records. A spell adds no draw record for its aim.
- Rejected: a painter per spell (eleven shapes of the same five things).

**D10. Spell tiles share `TowerMarks`' layer code; the pip's `SpellLooks` stays the gauge's.**
- Decision: the tone and layer code moves out of `TowerMarks` into a package-private helper both tables use; a new
  table `SpellTileMarks` holds one three-tone mark per spell variant, keyed by `SpellLook`.
- Rejected: scaling the gauge's pip silhouette up (one tone, drawn for 6 px).

## Performance

- **Before phase 2**, on unchanged code: `td.PerformanceHarness --store`. It is the base for the whole branch.
- **The short run with no flag** after phase 2 (done), after phase 4 (the aim at frame build), after phase 10 (the
  last engine phase) and after the last polish phase; do what its last lines say. A phase between measures only when
  it adds something that moves and is filled live. One session measures at a time, on an idle PC: ask the others.
- The harness turns `spellsCastThemselves` on (phase 2), so its board casts and paints the spells. For the new nodes:
  `pick=mortar.air_strike`, `pick=obelisk.menhir`, `pick=beacon.lightfall`, each with a base stored with the same
  `pick=`.
- **Sensitive work:**
  - `castDue` and `AutoCaster` in every tick: nothing allocated while no request waits and no caster is ready.
  - The bar snapshot at every frame build: built into a reused list and published only when it differs.
  - `LaneBlocks.allowed` in `MobTick` for every mob: one empty check while no stone stands; crossings of a course are
    kept per stone and course.
  - The aim at every frame while aiming: one preview call; the Eagles' stretch is kept per lane.
  - A crowd held at a Menhir is a dense board: report what `only=OBELISK` with the pick costs, do not tune to it.
- **`--full` once**, in phase 14, before the last commit. Polish phases follow the skill's own "Speed" section,
  `--draws` included for anything a boss's turn can hold on screen (an aim, a stone, a standing light).

## Final verification

Live checks, once, in phase 14 (`jtd-run`). Each names what no test can assert.

1. **Tap and hold with a real keyboard:** the tap time feels right; the system's key repeat starts no second aim.
2. **The digit row on a non-US layout** (Czech) casts without Shift; the numpad casts too. Key codes differ by layout
   and no headless test types them.
3. **Hold, move, release** casts where the cursor is; switching to another window while holding cancels.
4. **The toolbar** at the window's opening size on a 9×9 board and on the Rift: nine spell slots and seven towers fit,
   chips and counts are readable; then the window narrowed.
5. **Every aiming look** on the darkest and the lightest level, at 1x and 2x, valid and red; the unit label in a crowd.
6. **A cast while paused and during a boss's turn** shows its aim on the standing frame and lands as play resumes.
7. **`z` after casting** puts counts and the Tether's stock back as the wave was sent, seen in the bar.
8. **The Menhir's crowd** reads as a loose crowd, not a stack, and the stone's wear is told before it breaks.
9. **The Breach** reads as leaving and returning, and the returned enemies are found again quickly.
10. **The plane** is seen to drop each shell, and a Fusion strike's Nuke lands where pressed.
11. **Tooltips** of every spell tile and the three new nodes say what the spell does and how it charges.
12. **Speed:** the `--full` run's verdict.
