# Sound plan: the orchestration

Part of [`../sound.md`](../sound.md). How the plan is built by one orchestrator and many agents: the packages, the
waves, when a package is done, who reviews what, what the owner decides. What each package builds is in
[`phases.md`](phases.md); this file never repeats it. Shaped after the visual polish session
(`docs/plans/shipped/visual-polish-session.md`), with what went wrong there turned into rules here (section 12).

`<job>` is `C:/Users/juras/dev/jtd/.claude/worktrees/sound/docs/features/sound/audition/job`: briefs, reports,
findings, logs and the session's journal. It is ignored by git and lives through a cleared session.

## 1. The aim

Sound is the largest module added to jTD at once: four new packages, two new threads, and seams into the game loop,
the towers and the interface (the figures: `../sound.md`, "Counts and sizes"). The aim is that it enters the
architecture as the frame pipeline's sibling and nothing has to be rewritten for it.

So the session is judged by three things, in this order:

1. **The design holds in the code.** Every package is reviewed for design before it is joined, by someone who did not
   build it; the foundation is reviewed three times (section 5). A design fault is fixed in the wave that made it and
   is never carried forward as a `TODO.md` entry without the owner's yes.
2. **The game is not harmed.** `mvn verify` green at every commit, no rule of the game changed, the limits of
   `CLAUDE.md` kept (section 7).
3. **It sounds as the owner wants.** No agent can hear. What only the ear can judge is the owner's acceptance
   (section 9); agents prove the rest with tests and with the headless preview's lists and measured files.

## 2. Done before the session

| What | Where |
|---|---|
| The request, with every answer of the owner | `docs/features/shipped/FEATURE-sound.md` |
| The plan, cured after an independent review and brought in step after a verification | `../sound.md`, `scene.md`, `mix.md`, `phases.md`, `decisions.md`; the reviews and the decisions on them under `docs/features/sound/reviews/` |
| The 56 sounds of the first set, all kept by the owner's ear | `docs/features/sound/audition/set1/` (ignored; package A brings them into the repository); the verdicts in `docs/features/sound/verdicts/2026-12-23.json` |
| `sound` rebased onto `main` at `3912dacf4`, where `main` stands until sound is done; `mvn verify` on that tip green by its log: 3,096 tests, 46 s on the fast cores with nothing else running (measured, 2026-12-23) | the tag `sound-before-rebase-2026-12-23` is the branch as it was |
| The next free ADR number: 0054, which the record on audio files takes in package A; the record on the scene takes 0055 in T1 | `docs/adr/` |
| The common briefs | [`briefs/`](briefs/) |

## 3. The packages

Every package builds one or two phases of `phases.md`: its "After it", "Makes", "Edits" and "Proved by" bind. The
table adds who builds it, what it owns and what it needs. **A package's files are the new ones its phase makes and
the existing ones its phase's "Edits" names**; the column names the existing ones, so that an overlap shows. Paths
are written from `src/main/java/td/` on unless they start elsewhere.

| Id | Wave | Builds | Builder | Existing files it edits | Needs |
|---|---|---|---|---|---|
| **A** | 0 | preparation A, the kept audio | Opus `medium`, in the worktree `sound` (the only one with `audition/`), no git writes | `.gitattributes`, `README.md`, `docs/adr/README.md` (the row of 0054) | - |
| **B** | 0 | preparation B, the skill `jtd-sound` | Opus `medium`, in `sound`, no git writes | - | A |
| **C** | 0 | preparation C, two placements of the sliders | Opus `medium`, own worktree; its two pictures go under `docs/plans/shipped/sound/` | - | - |
| **F1** | 1 | phase 1, the scene | Opus `high`, **alone** | `LoopDriver`, `GameLoop`, `result/LevelResult`, `LevelResults`, `PerformanceHarness`, `TowerDefense`, `LoopDriverTest`, `checkstyle-imports.xml`, `checkstyle.xml` (the two filters), `CLAUDE.md`, `docs/DESIGN.md`, `docs/TOOLING.md` | P0 |
| **M1** | 2 | phase 2, the mixer and the preview | Opus `high` | `util/ThreadConfined`, `pom.xml`, `checkstyle-imports.xml`, `docs/DESIGN.md`, `docs/TOOLING.md`, `HarnessLoadout`, `docs/features/sound/tools/ship.py` and the `NOTICES.txt` it writes, the skill's `SKILL.md` | F1, A |
| **R1** | 2 | phase 6, towers, enemies, ambience | Opus `high` | `sound/listen/SoundSceneBuilder`, `RoundSoundings`, `SoundingList` (R1 owns the readers' shared helper; R2 and Tw start from its joined tip); `tower/burst/BurstBlasts`, `BurstLightning`, `tower/aerie/AerieImpact`, `AerieTower`, `tower/obelisk/ObeliskTower`, `tower/CLAUDE.md`; `RenderPulseTest` | F1 |
| **K1** | 2 | the control of phase 8: `HudSlider`, `SliderTrack`, `KeyBinder`, `SliderTrackTest`. Where it stands is U1's | Opus `medium` | `ui/control/HudControls`, `checkstyle.xml` (the rule on controls) | - |
| **T1** | 3 | phase 3, the line and the first sound | Opus `high` | `TowerDefense`, `PlayerSettings`, `util/Threads`, `key/Key`, `ui/control/GameKey`, `KeyCommand`, `KeyInterpreter`, `KeyCommandRunner`, `checkstyle-imports.xml`, the preview's `SoundPreview`, `.claude/skills/jtd-run/Driver.java`, `CLAUDE.md`, `docs/ARCHITECTURE.md`, `docs/DESIGN.md`, `docs/GAMEPLAY.md`, `docs/TOOLING.md`, `docs/adr/README.md`, `docs/adr/0009-*.md` | M1 |
| **A1** | 3 | phase 4, who is heard | Opus `medium` | `sound/mix/SoundDesk` (steps 3 and 6), `SoundMixer`, `SoundLog` | M1 |
| **R2** | 3 | phase 7, the player's acts | Opus `medium` | `sound/listen/SoundSceneBuilder`, `RoundSoundings`; the preview's `PlayScripts` | R1, M1 |
| **Mu1** | 3 | phase 9, the level's music | Opus `medium` | `sound/mix/SoundDesk` (step 5); `sound/play/SoundFiles`, `SoundFilesTest` | M1 |
| **U1** | 4 | phase 5 and the rest of phase 8: the dev row, the switches, the window left and entered | Opus `medium` | `ui/hud/PanelDev`, `DevHelpText`, `ViewSwitches`, `PanelHeader`, `PanelGameConsole`, `GameScreen`; `TowerDefense`, `GameSound`, `PlayerSettings`; `docs/GAMEPLAY.md`, `docs/UI.md`, `docs/TOOLING.md` | T1, A1, K1; the plan's lines for placement A, which the owner picked (`../sound.md`, "The header's seam") |
| **Tw** | 4 | phase 10, the twins | Opus `medium` | `sound/listen/SoundSceneBuilder`, `SituationReader`; `sound/mix/MusicSets`, `MusicDirector`, `MusicSet`, `MusicPlayer`, `MusicDirectorTest`; `SoundMixer` for a held one-shot, if A1 brought none | R2, Mu1 |
| **L1** | 5 | phase 11, the rest of the level | Opus `medium`; two builders by tower kind if more than 30 sounds are kept by then, the tables' rows put in by the orchestrator first | `sound/scene/Cue`, `sound/mix/CueRules`, the readers, the preview's `PlayScripts`; the eight files of `td.tower` that `phases.md` names | Tw, U1, the owner's keeps |
| **S** | beside 1 to 4 | the 46 sounds still to make, in rounds (section 8) | Opus `medium` makers with the skill, in `sound`, no git writes | `docs/features/sound/recipes/`, `audition/` | B |
| **W** | last | phase 12, the wrap-up (section 10) | the orchestrator, a fresh Fable, an Opus for the live pass | `TODO.md`, the docs `../sound.md` lists | all |

- **Nothing else under `src/main` or `src/test` is a package's to change.** A file outside its phase that it must
  touch is a question in its hand-back, and the orchestrator checks every branch's file list against the phase.
- **The orchestrator's alone:** `TODO.md`, the request, the plan's files (but C's two pictures), both journals, the
  catalogue and its artifact. A builder puts such entries in its hand-back.
- **One file has two owners in one wave: `SoundDesk` in wave 3**, by the owner's choice of a fourth builder there
  (OD8). A1 adds its two steps and Mu1 its one, each at the place `mix.md`, "One block", numbers, with one field and
  its construction; neither moves or reformats a line of the other's. The join takes A1 first, then Mu1, and the
  orchestrator settles what git cannot.
- **No other file has two owners in a wave.** Where two waves own the same file, the later package starts from the
  joined tip.
- **The preview is built so that this holds:** `SoundPreview` (the entry and its modes), `SceneScripts` (the finder,
  which no later phase edits), `PlayScripts` (real plays), `WavOutput`, and one file a scene script under `scripts/`.
  A package that needs a script adds a file.

## 4. The waves

Every agent of a wave has ended before its join starts. S runs beside waves 1 to 4 and stops for every join.

```mermaid
flowchart TD
    P0[P0 preflight] --> W0
    subgraph W0[Wave 0: preparation]
        A[A kept audio] --> B[B skill]
        C[C two placements]
    end
    W0 --> W1
    subgraph W1[Wave 1: the foundation, alone]
        F1[F1 scene] --> Rv0{{Fable review 0: the foundation, before the join}}
    end
    W1 --> W2
    subgraph W2[Wave 2: three builders]
        M1[M1 mixer, preview]
        R1[R1 towers, enemies]
        K1[K1 slider]
    end
    W2 --> W3
    subgraph W3[Wave 3: four builders]
        T1[T1 line, first sound]
        A1[A1 who is heard]
        R2[R2 own acts]
        Mu1[Mu1 level music]
    end
    W3 --> Rv1{{Fable review 1: everything that sounds}}
    Rv1 --> O1([the owner listens: first sound, a full wave, the music])
    Rv1 --> W4
    subgraph W4[Wave 4: two builders]
        U1[U1 dev row, controls]
        Tw[Tw twins]
    end
    W4 --> O2([the owner listens: sliders, the fight])
    W4 --> W5
    subgraph W5[Wave 5]
        L1[L1 rest of the level]
    end
    W5 --> O3([the owner listens: a whole level])
    W5 --> WW
    subgraph WW[W: wrap-up]
        Rv2{{Fable review 2: the whole}} --> live[live pass, docs, report]
    end
    S[S: the 46 sounds, in rounds] -.-> L1
    B -.-> S
```

**P0, the preflight**, by the orchestrator alone. The session does not start, and reports, if a step fails.

1. Read the journal's end (`docs/features/sound/journal.md`) and start `<job>/journal.md`.
2. Check that `main` still stands at the tip section 2 names; `mvn verify`, judged by its log (section 12). The
   work is local: nothing is pushed.
3. Fetch the Vorbis decoder into the local Maven repository, so that no builder's first build waits on the network.
4. `td.PerformanceHarness --store` on that tip, pinned as the memory note on timed runs says, with no agent alive:
   the base for the two sanity runs of section 7.
5. One Opus and one Sonnet agent answer with the model ID their system prompt names.
6. A Sonnet lists every existing file, type and method that `../sound.md` and `phases.md` name, with whether it is
   there on this tip. A name that is gone is settled in the plan before the package that needs it starts.
7. Ask the peer session (`jTD visual polish session`), if it answers, whether it needs a calm machine.
8. Write the briefs of wave 0 and F1 from `briefs/package-template.md`.

**A join**, by the orchestrator, with no agent alive, in the order of the table:

1. S's tracked files that are ready are committed by name; nothing uncommitted is left in the worktree `sound`.
2. For each package: its branch's files against its phase; its commits squashed to one, with a subject in the
   imperative; rebased onto `sound`; `sound` fast-forwarded.
3. `mvn verify` on the joined tip, judged by its log.
4. The wave's join checks below. A fault they find goes to a fresh fixer as a finding, and the join is run again.
5. `<job>/journal.md`: the tip, each run with its result, "agents alive: 0". `<job>` is copied to the memory
   archive `archive/sound-session-2026-12/`. The wave's worktrees and branches are removed.
6. A progress line to the owner, and what section 9 names for this wave.

| Join | Checks, besides `mvn verify` |
|---|---|
| W0 | A: a second run of `ship.py` changes no file; the files and ids are those `phases.md` counts. B: a Sonnet that saw none of this measures one committed sound by the skill alone, in a worktree without `audition/` |
| W1 | **Fable review 0 has run on `snd/F1` and its findings are cured before this join** (section 5) |
| W2 | the preview renders a script twice, in two launches of the JVM, to the same bytes (an enum's hash differs from run to run). **Phase 6's real play**, which no package of this wave could run: a late round at normal, fast and super fast, its lists read against the sentences of `phases.md`, phase 6, by a Sonnet; the orchestrator judges what differs. A film of a wave's last blast and bolt, looked at once. **The first sanity run of the harness** (section 7); its `Game:` line is that of P0's base, since sound changes no play |
| W3 | the run with the line open at master gain zero beside a full build: late blocks, and the figures the preview prints. The run on a Java without its sound library. Phase 4's scripts and phase 7's play, their lists read again on the joined tip. Phase 9's script under the ducking and the pause, and the Nuke's script with the music playing: the 0.2 s are silent on every bus |
| W4 | the three scene scripts of the fight and the one at super fast; the panel rendered to a picture, looked at once |
| W5 | every one of the kept sounds is in some preview's list at least once; a film of each mark that outlasts a wave |

## 5. When a package is done

A package is joined only when all of this holds. Each line is in the builder's brief: what no brief asked for was
found too late in the polish session.

1. **Its brief's numbered conditions**, each measurable: the phase's "After it" and "Proved by", sentence by sentence.
   A proof that runs over four minutes, or that needs the machine quiet or loaded on purpose, is the join's (section
   4): the brief names it under "What no package can prove alone", and the builder builds for it without running it.
2. **`mvn verify` green** in its worktree, judged by the log.
3. **The tests `../sound.md` names for its phase** exist and assert what the table says, written by
   `src/test/java/td/CLAUDE.md`. No other test stays: what a builder wrote to find its way is scratch.
4. **Its design section** (below) is filled in.
5. **A reviewer who did not build it found no `harm`, `debt` or `false-doc`** that is still open, after at most
   three rounds.
6. **The orchestrator's own reading**: the whole diff for F1, M1, R1 and T1, which set the patterns the others
   follow; for the rest every change to an existing file in full, the new files by the reviewer's verdict and a
   sample.

**The builder's design section.** Its report holds a table of every new type against the tables of `../sound.md`
("Packages and types"): name, kind, package, lines planned and written, what it may import. And three lists: each
type it added or left out against the plan, with the reason; each existing file changed, with lines planned and
written; each deviation from a rule of a `CLAUDE.md`, `docs/DESIGN.md` or an ADR, which is a question and not an
edit. F1, M1, R1 and T1 end their report with **"For the later packages"**, at most 20 lines: what a builder on top
of this must know and may lean on. It goes into the later briefs word for word.

**The review.** One fresh Opus at effort `high` per package, by [`briefs/review.md`](briefs/review.md). It reads the
branch's diff, the plan and the repository's rules; it does not read the builder's report, the journal or earlier
findings. Its findings are a JSON file, the worst first, each verified in the code before it is written:

```json
{"where": "file:line", "what": "the defect, plainly", "why": "the rule or the harm, with its source",
 "fix": "the concrete change", "weight": "harm" | "debt" | "false-doc" | "nit"}
```

- **`harm`** changes what the game decides or what the player may know, or can throw, race, hang or lose a sound the
  player must hear. **`debt`** is a structure a maintainer pays for. **`false-doc`** is a rule or a doc made false.
  **`nit`** is small.
- **What every review asks** is the list in `briefs/review.md`, drawn from `../sound.md`, "Fixed for the whole
  feature": does anything below the edge know of sound; does sound decide anything; is anything hidden told; is each
  hand-off a row of "Threading"; is each seam the one the plan names, no wider; is a role's cue a row; is each type
  the plan's; what would the next cue, tower, enemy, level and boss cost in this code, against "What the next change
  costs". And it answers its phase's own question of `phases.md`, "What a review of a phase asks".
- **A fresh fixer** (Opus `medium`, [`briefs/fixer.md`](briefs/fixer.md)) works from the findings file on top of the
  builder's commits. A builder is never woken after a review: its cache is cold. Then a fresh reviewer reads the new
  diff. **Up to three rounds.**
- **What the third round leaves:** a `nit` goes into the report. A `harm`, a `debt` or a `false-doc` stops the
  package: the orchestrator reads it itself and either has it built again by a fresh builder with the lesson in the
  brief, or brings the owner one question. It is never joined with a `TODO.md` entry in place of the fix.
- **A finding the fixer disputes** is decided by the orchestrator, in the code.
- **Each round's lessons** go into the next wave's briefs, under "Lessons".

**The three Fable reviews**, each by a fresh Fable at effort `high` that saw none of the session, one at a time, by
[`briefs/review-fable.md`](briefs/review-fable.md), with findings in the same format:

| Review | When | Reads | Asks above all |
|---|---|---|---|
| 0 | on `snd/F1`, after F1's own review rounds and **before wave 1's join** | F1's diff, the plan, the rules | can the machine track and the reading track both build on `td.sound.scene` and `RenderPulse` as they are, without either having to change them; is a pulse one method with no duty left to its caller |
| 1 | after wave 3's join, before the owner listens | everything on `sound` since P0; the plan's lines for the picked placement of the controls | threads, start, stop and failure; does the code keep the plan's five promises ("Fixed for the whole feature"); is the plan's "What the next change costs" true of this code; `GameSound`, which holds four things |
| 2 | in W | the whole against the request, the plan and the decisions | what a maintainer would regret in a month; every doc and rule the feature made false |

- **No fix after a Fable review is joined unread.** A fresh fixer's diff gets a fresh `review.md` reviewer, and the
  orchestrator reads it whole.
- **Review 0's fixes** are made on `snd/F1`, so that wave 1 joins the foundation as reviewed.
- **Fixes after reviews 1 and 2** are a package of their own, `snd/fix-<n>`: its own worktree, the gates of this
  section, a join with `mvn verify` and the checks of the wave it bears on. Wave 4 starts from that join.

## 6. Agents and cost

- **The orchestrator** (Fable, effort `high`) runs the session: writes the briefs, reads what section 5 names,
  joins, runs the checks, keeps the journal, updates the catalogue, and brings the owner what section 9 names. A
  follow-up of a few lines it writes itself; anything larger goes to a fresh builder.
- **Models and effort are passed on every Agent call**, never left to a default: Opus builds, reviews and judges
  pictures; Sonnet gathers and reads lists; Fable plans and judges design. `high` for F1, M1, R1, T1, every reviewer
  and every Fable; `medium` for every other builder, fixer and maker. Every hand-back starts with the exact model ID
  the agent's system prompt names; the journal keeps it with the effort passed.
- **At most three builders at once, four in wave 3** (OD8), and one Fable subagent at a time. Eight builders in the
  polish session put the processor at 99 % and timed tests out; four ran well. A sound maker's local model runs on
  the slow cores only (section 8).
- **Builders** work one a package, each in its own worktree `C:/Users/juras/dev/jtd/.claude/worktrees/snd-<id>` on
  the branch `snd/<id>`, cut from the tip of `sound` at the wave's start, and commit there. A, B and S work in the
  worktree `sound` without git writes; the orchestrator commits their tracked files by name after checking them.
- **Briefs are three layers:** the common file of the role ([`briefs/common.md`](briefs/common.md), `review.md`,
  `fixer.md`, `review-fable.md`), the package's file `<job>/briefs/<id>.md` written from
  [`briefs/package-template.md`](briefs/package-template.md), and a launch prompt of a few lines: the worktree, the
  branch, the two files to read. Where a package's brief and the common file differ (A, B and S make no git writes;
  C's pictures lie under `docs/plans/`), the package's brief says so and wins. Every agent hands back once, with
  every question, after doing all that the questions do not block; its full report is a file in `<job>/reports/`,
  its answer at most 25 lines.
- **No agent runs the live game** before W, and none lets a sound out of the machine's speakers: the preview writes
  files, or the line at master gain zero; `jtd-run`'s Driver sets `jtd.sound=off`.
- **No agent says a sound is good.** A claim about a sound is the owner's verdict or a measurement.
- **A usage limit or a dead agent:** restarted fresh from its branch after the reset, with the journal's state;
  never retried in a loop. After every hand-back the orchestrator checks that the agent left nothing running.
- **The orchestrator's context:** the journal first, then compact at each wave's end.

**How much, estimated.** The polish session measured, for a package of two looks: a builder 19 to 25 minutes and
220 to 290 thousand tokens, a fresh fixer 7 minutes and 150 thousand, a Fable review 9 minutes and 200 thousand; the
two reviews of this plan took 19 and 24 minutes and 355 and 173 thousand. A code package here is larger than two
looks, so these are the weak part of the estimate.

| | Agents | Tokens, about |
|---|---|---|
| Builders: A, B, C, eleven code packages | 14 | 5 million |
| Reviewers, one to three rounds a code package | 18 | 3 million |
| Fixers | 16 | 2.5 million |
| Sound makers, three rounds | 6 | 1.5 million |
| Sonnet: P0's list, the join's list readers | 6 | 0.5 million |
| Fable reviews | 3 | 1 million |
| **Together, the orchestrator not counted** | **about 63** | **about 13 million** |

**How long: 14 to 20 hours of running** (estimated), without the owner's listening and without a usage limit's wait:
wave 0 about 1.5, wave 1 about 3, wave 2 about 3.5, wave 3 about 4, wave 4 about 2.5, wave 5 about 2, W about 2.
After wave 1 the orchestrator compares the clock and the tokens with this and tells the owner.

## 7. Speed

The owner's word (2026-12-23, translated): no thorough optimisation and no frequent measuring of strict limits for
now; healthy checks along the way, the feature finished end to end, performance and sound's own metrics tuned
afterwards with tools made for it (`../sound.md`, "Performance", has the answer in full).

- **Two sanity runs of `td.PerformanceHarness`**, by the orchestrator at a join with no agent alive: after wave 2,
  which adds the towers' and enemies' reads and the kept marks, and in W. Each is read against the limits of
  `CLAUDE.md`: tick ≤ 1 ms, frame build ≤ 2 ms and ≤ 1 MB at p99. The rows "Frame build" and "Frame alloc" cover the
  whole pulse, the scene with it.
- **A broken limit gets a fix before the join.** Any other change against P0's base is written into the journal and
  the report as a figure; it stops nothing and is no question for the owner.
- **A builder never runs the harness**, and nobody tunes for a figure.
- **What is structure and stays a rule:** a block of the mixer allocates nothing; decoding runs on the loader's
  thread at low priority; `listen` is built by the frame build's rules. A reviewer holds them.
- **One check of correctness:** an audible gap. The preview counts late blocks at wave 3's join; a block later than
  the reserve is a fault, not a figure.
- **Afterwards:** one `TODO.md` entry written in W, "Sound's performance and its own metrics", with **Where** and
  **Approach**.

## 8. The sounds still to make

46 sounds of The Storm Ridge are not made (`scene.md`, "The rest The Storm Ridge can play: 46 more"): 32 that sound once and 14 loops. With them come
what the first set left short: rain and wind as loops of 90 s.

- **By the skill `jtd-sound`**, which package B writes; the first round is the skill's first real use, and what it
  lacks is added to it.
- **Rounds**, as the first three: the orchestrator writes the round's order (what each sound must say, by code or by
  the local model, after the owner's verdicts so far); makers build recipes and takes and measure them; the
  orchestrator rebuilds the catalogue and updates the artifact; the owner listens and gives verdicts on the page; the
  verdicts are exported to `docs/features/sound/verdicts/`.
- **The local model runs on the slow cores**, started with `/affinity FF000` at low priority, so that it does not
  slow a build; it stops for every join.
- **A sound enters the game only when kept**: `ship.py` writes its files, and L1 gives it its value, row and read. A
  sound still not kept when wave 5 starts stays out, with one line in `TODO.md`; it is not a weak spot of the code.

## 9. What the owner decides

The owner steers while awake. Each point is one question in a popup with the orchestrator's pick, and the work goes
on meanwhile. **Nothing here stops the session** but P0 failing.

| When | The owner | Until answered |
|---|---|---|
| after wave 0 | picks one of C's two placements. **The orchestrator then writes the header's seam for it into the plan** (what holds the opened panel or what the header's buttons become, the type and its lines, `PanelHeader`'s fan-out), before U1's brief; Fable review 1 reads it | U1 waits; nothing else does |
| after wave 0, only if a licence text forbids shipping a model's output | decides what replaces the 13 model-made sounds | they are left out of A's commit, and their cues out of F1's `Cue`, as any sound not kept: a cue without a file stops the start. A round of S makes coded takes |
| after wave 3 | **listens for the first time**: does the click that sends a wave sound late; a full wave: too full, too thin, something missing; the pause; the Nuke; how the music gives way and returns | wave 4 goes on |
| after wave 4 | the sliders' range; the twins' fight; do the victory and the boss's end clash | wave 5 goes on |
| during waves 1 to 4 | verdicts on each round of S, on the catalogue | unkept sounds stay out |
| after wave 5 | a whole level: does it tire | W goes on |
| in W | whether `sound` lands on `main`, and whether to push | `sound` stays a local branch |
| whenever it comes up | a change to a rule of a `CLAUDE.md`, an ADR or Checkstyle that the plan's table of deviations does not name; a new dependency (a native audio library, if the click sounds late and the two cheaper steps did not help); a `harm` or `debt` that three rounds did not cure | the package in question waits; the others go on |

- **How the owner listens:** at each of these joins the orchestrator builds `target/jTD.jar` on the joined tip and
  copies it to `<job>/play/jtd-wave<n>.jar`. The owner starts it with `java -jar`; it needs no worktree, so agents
  work on. Until U1 sound is off at the start and `V` turns it on.
- **The owner's notes after listening** are findings: a number to tune is a row of `CueRules`, which the
  orchestrator edits itself; anything else goes to a fresh fixer and outranks a reviewer's finding.

## 10. Git and the wrap-up

- **`sound` is the session's branch.** It moves only at a join, by fast-forward, to a tip that passed `mvn verify`
  and its join checks; one commit a package (`CLAUDE.md`: commit after each phase).
- **`main` stands still until sound is done** (the owner, 2026-12-23: no other session commits; this is the only
  one). This session does not move it without the owner's word either, and the main checkout is not touched. Should
  `main` have moved all the same, the orchestrator stops and asks. Never a merge, never a push, never `git stash`.
- Stage by name, never `git add -A`; subjects imperative, capitalized, no trailing period; no footer lines.
- **W, the wrap-up:**
  1. Fable review 2; its findings as section 5 says.
  2. One `jtd-run` pass by an Opus, with `jtd.sound=off`: check 1 of `../sound.md`, "Final verification".
  3. The second sanity run of the harness (section 7).
  4. The docs and `TODO.md` as `../sound.md` lists; what "Not in it" names becomes `TODO.md` entries with **Where**
     and **Approach**, and so does sound's performance and its own metrics.
  5. The request and the plan move to `shipped/`. The research's journal, reviews, study notes and research notes
     under `docs/features/sound/` move to the memory archive, since the repository keeps no history; the recipes,
     tools, catalogue, ledger, verdicts and the skill stay.
  6. `<job>/report.md`, and the owner's last listening: checks 2 to 6 of "Final verification".
  7. The owner is asked whether `sound` lands on `main`.

## 11. The journal and the report

`<job>/journal.md` holds the state, so that a compaction or a cleared session loses nothing: the packages and their
state, the tip, every run with its result and "agents alive: 0", each agent's model ID and effort, the owner's
answers, the lessons for the next briefs. A clock time is written only after reading `date`. At each package's end
a short progress line in the chat too, with the health of every running agent, and at least every 15 minutes of
long work.

`<job>/report.md`, key points first: what the owner still has to decide, each with two options and a pick; what
shipped (commit by commit); the harness's figures before and after; what the reviews found and how it ended; what
was not checked; what only the owner's ear has judged and what nobody has.

## 12. What the polish session taught

| What happened there | The rule here |
|---|---|
| A check nobody put into the briefs failed only on the joined tree | section 5: every condition of "done" is in the builder's brief; the checks no package can run alone are named per join in section 4 |
| Eight builders at once: the processor at 99 %, tests timed out, two to five `mvn verify` runs a package | at most three builders, four in one wave; the local model on the slow cores |
| The verify line returned 0 when Maven failed | the log is read: no `ERROR`, no `BUILD FAILURE`, no failure in the surefire reports |
| A script wrote LF and stopped Spotless | `briefs/common.md`: keep each file's line endings; `mvn -q spotless:apply`, read the diff, verify again |
| Two packages of a wave both changed a shared tool; conflicts at the join | section 3: one file has two owners in one wave, by choice and with a rule; the preview's scripts are a file each |
| A fixer and a builder changed what nobody asked for | the branch's file list is checked against the package's phase before the join |
| Two reviewers were started as forks and knew the session's reasoning; a judge read the builder's report | every reviewer is a fresh agent and reads the diff, never the report |
| Clock times were guessed | `date` is read first |
| A count ran during a measure | a run of the harness has no agent alive, and the journal says so |
| Background shells were left running after a hand-back | checked after every hand-back |
| The foundation's lessons reached the later builders late | "For the later packages" goes into the briefs word for word; each round's lessons into the next wave's |

## 13. The orchestrator's prompt

```text
You lead the building of jTD's sound until every package of the plan is done. You are the owner and long-term
maintainer of jTD; its design is yours. Technical debt paid today multiplies in value over time.

Work only in the worktree C:\Users\juras\dev\jtd\.claude\worktrees\sound, on the branch sound, and in the package
worktrees you make beside it. Never touch the main checkout; never move main, never push, never merge. <job> is
docs\features\sound\audition\job in that worktree.

Read first: docs/plans/sound.md and docs/plans/sound/orchestration.md (they bind), then phases.md, scene.md, mix.md
and decisions.md beside it, the briefs in docs/plans/sound/briefs, docs/features/FEATURE-sound.md, and the end of
docs/features/sound/journal.md. For judging design: CLAUDE.md, docs/DESIGN.md, docs/ARCHITECTURE.md,
docs/adr/README.md, and under docs/features/sound/reviews the two decisions files and the verification. Memory:
agent-cluster-roles, jtd-runs-and-checks, jtd-paint-is-outside-the-harness, jtd-git-rules, jtd-code-lessons,
jtd-planning-and-docs, jtd-cheap-to-maintain-standard-tooling, memory-holds-no-status,
progress-updates-every-15-minutes, owner-questions-as-popups.

This is the largest change the architecture has taken at once, and the owner cares most that it is woven in
cleanly: the design holds in the code before anything else counts. Review every package for design before it is
joined, read the whole diff of F1, M1, R1 and T1 yourself, run the three Fable reviews where section 5 puts them,
and never join a harm, a debt or a false doc with a TODO entry in place of its fix. Do not tune for speed: two
sanity runs of the harness against the limits of CLAUDE.md, as section 7 says, and no more.

No agent can hear. Never say or imply that a sound is good, and let no sound out of the machine's speakers. What
only the ear can judge is the owner's: bring what section 9 names as one question each, in a popup, with your pick,
and work on while it waits. Reply in English.

Run P0, then the waves of section 4: at most three builders at once, four in wave 3, and one Fable subagent at a
time, every agent briefed by section 6 with its model and effort passed on the call. Keep <job>/journal.md current
after every step and compact at each wave's end; the journal is your memory. After a compaction read
<job>/journal.md first, then section 4 from the wave it names. Write a short progress line at every package's end,
with the health of every agent and run.

Finish everything: no package is left undone. End with report.md (section 11).
```

## 14. Decisions

- **OD1. The foundation is one package, built alone, reviewed three times.** F1 makes every type of
  `td.sound.scene` and the one seam into the game loop; every other package leans on them. *Rejected:* letting the
  mixer start beside it on a draft of the types, which saves about three hours and makes a change to one type a
  change to two packages. *Consequence:* wave 1 has one builder, and its join waits for Fable review 0.
- **OD2. Two tracks after it, joined by tools and not by code.** The machine (`mix`, `play`) is proved by scene
  scripts written by hand; the reading (`listen`) by tests on fixtures. Neither needs the other to be proved, so
  they share no file. What needs both, the real play, is a join check. *Rejected:* one chain of twelve phases, which
  is about twice as long on the clock.
- **OD3. Things were moved against the first cut of the phases, so that packages of a wave do not share files:**
  `SoundRequest`, `SoundLog` and the desk's taking of requests are built with the mixer (phase 2), not with the
  thread or the admission; the preview's real play is built with the preview (phase 2), in a file of its own; a
  scene script is a file of its own; the slider is built ahead of the controls that use it. `phases.md` and
  `../sound.md` state them.
- **OD4. A design fault never becomes a `TODO.md` entry by the session's own choice.** The polish session shipped
  what three rounds left as accepted weak spots; a look can be weak and harm nothing. A structure that is wrong in
  the foundation of a module is paid for by everything built on it. *Consequence:* a package can wait on the owner.
- **OD5. The owner listens between waves and the session does not wait.** Unheard code must not pile up, but the
  ear's findings are numbers in a table or notes for a fixer, and neither blocks a builder.
- **OD6. `sound` stays a branch until the owner lands it.** The polish session moved `main` at every measured tip;
  its packages each stood alone. Sound stands only as a whole, and until the controls exist it is off at the start.
- **OD7. The session's journal, briefs and reports are not tracked.** The repository keeps no history
  (`CLAUDE.md`); they live in `<job>` and in the memory archive.
- **OD8. Four builders in wave 3, and `SoundDesk` with two owners there** (the owner, 2026-12-23). The level's music
  needs only the mixer, so it runs beside the admission instead of after it, and the twins move up a wave: five
  waves instead of six, about 2 to 2.5 hours less (estimated). *The price:* two packages add steps to one class in
  one wave. *Held by:* each adds one field and one call at its numbered place, the join takes them in a fixed order,
  and the orchestrator reads `SoundDesk` whole afterwards.
- **OD9. No tuning and no strict measuring during the build** (the owner, 2026-12-23): section 7. *Rejected:* a
  budget of the scene's own and a measure at every join, base and new in turn, which is what the polish session
  did for looks that changed optimised painting. Sound adds work beside the frame build and changes none of it.
