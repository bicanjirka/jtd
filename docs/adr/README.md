# Architecture decision records

One file per decision that binds the code beyond the change that makes it, and that an agent could plausibly undo.
Read the record before reversing a structure it covers. Nothing loads a record automatically, so a record costs
little to keep; what does harm is a record that has gone wrong, or one that repeats what a cheaper place already
says, since the two then drift apart.

## When to write one

Write a record only when all three hold:

1. **It outlives the change.** It binds code beyond the feature that makes it: more than one package, a thread
   hand-off, a persistent format (saves), the layer map, the build's checks, or how tests are written.
2. **An agent would undo it.** There is a simpler-looking alternative a capable agent would reach for, and the
   record names it under Rejected.
3. **No cheaper place holds the reason** (`docs/DESIGN.md` §15). A reason one type carries is that type's Javadoc;
   a constraint on one package is a line in its `CLAUDE.md`; a feature's own choices stay in its feature request
   or plan.

Never write a record for:

- applying a record that stands: cite it in the commit body;
- a temporary state, such as a bridge until a port ends or a tier waiting for its nodes;
- a dev tool's option or output;
- content, balance numbers or a look's rule (`docs/CONTENT.md`, `docs/BALANCE.md`, `docs/UI.md`);
- a deviation that stays inside one class: say why in its Javadoc and in the commit body.

A plan writes its decisions in this shape and keeps them. Only those that pass the test above are written here,
usually none or one per plan.

A change that removes or replaces what a record decided supersedes or retires that record in the same commit.

## Status

- `Accepted`.
- `Accepted, not yet implemented`: only together with a `TODO.md` entry for the work. The commit that closes the
  entry makes the record `Accepted`. Progress is not a status.
- `Accepted; amended by NNNN`: a later record changes part of it and names it on an `Amends:` line under its date.
- `Superseded by NNNN`: a later record replaces it and names it on a `Supersedes:` line under its date.
- `Retired YYYY-MM-DD: <where the reason lives now>`: its subject is gone, or its reason belongs in a cheaper place
  and now lives there.
- `Rejected`: an option worth recording as declined.

**Once accepted,** only the status line changes. A change to a decision is a new record that amends or supersedes
it, never a paragraph added in place. Facts in a record describe the code at its date.

**Name:** `NNNN-what-was-decided.md`, numbered in order and never reused.

## Template

```markdown
# NNNN. What was decided

- Status: Accepted
- Date: YYYY-MM-DD

## Context
The forces at play: what problem, what constraint, what was measured.

## Decision
What we do, in the present tense.

## Consequences
What becomes easier, what becomes harder, what to watch.

## Rejected
Each alternative, with why it lost.
```

## Index

Records in force (a record's own status line says whether a later one amends it):

| # | Decision |
|---|---|
| [0001](0001-record-architecture-decisions.md) | Record architecture decisions |
| [0002](0002-headless-engine.md) | The engine is headless; Swing stays in `TowerDefense` and `td.ui` |
| [0003](0003-frames-are-described-then-painted.md) | Frames are described as AWT-free records and painted by one backend; all art is vector |
| [0004](0004-gameworld-hands-out-collaborators.md) | `GameWorld` hands out collaborators; narrowing stops where it would be ritual |
| [0005](0005-level-load-tears-down-first.md) | Loading a level tears the old one down first, in a fixed order |
| [0006](0006-paths-are-pixel-geometry.md) | Paths are pixel geometry with one arc-length answer; buildability follows the final shape |
| [0007](0007-owner-publishes-snapshots.md) | The owning thread publishes; correlated state crosses as one snapshot |
| [0008](0008-values-that-combine-have-an-algebra.md) | Values that combine have an algebra |
| [0009](0009-logging-and-one-fatal-boundary.md) | Logging setup, and one fatal start-up boundary |
| [0012](0012-rules-in-checkstyle-and-lean-docs.md) | Checkable rules live in Checkstyle; `CLAUDE.md` files hold constraints only |
| [0013](0013-style-stated-in-repo.md) | The code style is stated in this repository, not by reference |
| [0014](0014-narrow-factories-and-shared-fixtures.md) | Wide records grow through narrow factories; tests share fixtures |
| [0015](0015-stats-drive-buffs-towers-stay-code.md) | Stats drive buffs on both sides; towers stay code |
| [0018](0018-board-looks-are-role-tables.md) | Board looks are tables per role, not switches in the painter |
| [0019](0019-edt-commands-are-requests.md) | An EDT command to the engine is a request the next tick applies |
| [0020](0020-design-docs-family.md) | Design principles, decisions and the overview live in separate documents |
| [0021](0021-a-wave-starts-from-its-save.md) | A wave starts from its save: clean wave ends, ready towers, saves replay tick for tick |
| [0022](0022-rebuilding-the-level-stops-the-loop.md) | Rebuilding the level stops the loop, as an exception to 0019 |
| [0023](0023-saves-load-only-in-their-own-format.md) | A save loads only in its own format |
| [0024](0024-the-mortars-magazine-is-build-state.md) | The Mortar's magazine is build state a save keeps |
| [0025](0025-tests-guard-harm-not-looks.md) | Tests guard harm, not looks |
| [0027](0027-the-presentation-times-its-moments.md) | The presentation times its moments |
| [0028](0028-a-free-tier-brings-mechanics.md) | A free tier's node brings mechanics, granted by the XP it holds |
| [0029](0029-the-board-paints-by-height-then-depth.md) | The board paints by height, then depth |
| [0030](0030-the-layer-map-is-checked.md) | The layer map is checked: the world and path geometry have packages of their own |
| [0031](0031-actors-are-composed.md) | Actors are composed: a base class is not how code is shared |
| [0032](0032-a-visitor-stays-where-a-test-fake-stands-in.md) | A visitor stays where a test fake stands in; a hierarchy with no fake is sealed |
| [0033](0033-beings-are-painted-by-one-hand.md) | Beings are painted by one hand: `td.ui.being`, between `paint` and the looks |
| [0038](0038-kept-pictures-belong-to-their-painter.md) | Kept pictures belong to the painter that keeps them, reached through the paint it opens |
| [0039](0039-balance-is-measured-in-stages-on-one-scale.md) | Balance is measured in stages on one scale, then checked in play |
| [0040](0040-damage-numbers-are-kept-by-the-frame-build.md) | Damage numbers are kept by the frame build, on the wall clock, from a feed the world holds |
| [0042](0042-the-boards-dark-sweeps-in-on-the-wall-clock.md) | The board's dark sweeps in on the wall clock, kept by the frame build |
| [0043](0043-a-towers-freeze-is-the-worlds.md) | A tower's freeze is the world's, apart from jam and from statuses |
| [0044](0044-a-lane-changes-by-handing-out-courses.md) | A lane changes in play by handing out courses |
| [0045](0045-a-bosss-turn-holds-the-loop.md) | A boss's turn holds the loop on the wall clock |
| [0046](0046-a-bosss-draw-answers-its-height.md) | A boss's draw answers its own height |
| [0048](0048-a-lane-turned-over-is-a-fights-and-never-saved.md) | A lane turned over belongs to a fight and is never saved |
| [0049](0049-an-event-of-a-fight-may-hold-the-loop.md) | An event of a fight may hold the loop |
| [0050](0050-turned-lanes-run-forward-only-with-a-new-round.md) | Turned lanes run forward only with a new round |
| [0052](0052-after-the-outcome-the-game-plays-on-and-the-ledger-is-closed.md) | After the outcome the game plays on and the ledger is closed |
| [0053](0053-a-players-cast-is-a-request-the-engine-resolves.md) | A player's cast is a request of board points, and the engine alone resolves it |
| [0054](0054-sound-ships-as-finished-files.md) | Sound ships as finished files beside their recipes; the build renders none |
| [0055](0055-a-sound-scene-is-described-then-played.md) | A sound scene is described, then played; there are no sound events, and a lost line is silence tried again |
| [0056](0056-the-aims-lock-closes-on-the-wall-clock.md) | The aim's lock closes on the wall clock, kept by the frame build |
| [0057](0057-a-count-rule-asks-for-an-answer.md) | A count rule asks for an answer, not for a split |
| [0058](0058-a-tower-kind-is-put-together-by-its-factory.md) | A tower kind is put together by its factory |
| [0059](0059-a-levels-waves-are-a-text-file.md) | A level's waves are a text file, read from the sources wherever there are any |
| [0060](0060-the-menu-describes-its-own-sound-scene.md) | The menu describes its own sound scene, on the EDT |
| [0061](0061-a-level-is-played-in-acts-and-its-lanes-follow-the-round.md) | A level is played in acts, and its lanes follow the round |
| [0062](0062-what-stands-on-a-place-is-scenery-in-the-scene.md) | What stands on a place is scenery in the scene |
| [0063](0063-the-wind-on-a-place-is-kept-by-the-frame-build.md) | The wind on a place is kept by the frame build |
| [0064](0064-a-fast-game-slows-for-its-big-moments.md) | A fast game slows for its big moments |

Superseded and retired (history; these statuses never change again):

| # | Decision | Status |
|---|---|---|
| [0010](0010-balance-is-measured-by-players.md) | Balance is measured by headless players on the real level | Superseded by 0039 |
| [0011](0011-saves-hold-only-between-rounds.md) | A saved game holds only what exists between rounds | Superseded by 0021 |
| [0016](0016-upgrade-node-ids-are-permanent.md) | Upgrade node ids are permanent | Superseded by 0023 |
| [0017](0017-package-cycle-accepted.md) | The domain packages form one cycle through `GameWorld`; only boundaries that hold are enforced | Superseded by 0030 |
| [0026](0026-each-level-has-its-own-light.md) | Each level has its own light | Retired: a look's rule |
| [0034](0034-a-tower-is-a-painted-work.md) | A tower is a painted work, kept in layers; its life is derived in the frame build | Retired: one feature's design |
| [0035](0035-tier-iv-is-an-empty-tier.md) | Tier IV is an empty tier; the save format stays | Retired: a temporary state |
| [0036](0036-the-nuke-light-is-kept-on-the-wall-clock.md) | A Nuke's light is kept on the wall clock by the board renderer | Retired: a deviation inside one class |
| [0037](0037-paint-is-timed-by-family.md) | Paint is timed by family in the performance harness | Retired: a dev tool's option |
| [0041](0041-the-players-settings-are-a-properties-file.md) | The player's settings are a properties file beside the saves | Retired: one class's reason |
| [0047](0047-a-bosss-cast-may-hold-the-loop-once.md) | A boss's cast may hold the loop, once a fight | Superseded by 0049 |
| [0051](0051-a-kept-ability-bar-is-build-state.md) | A kept ability bar is build state a save keeps | Retired: no bar outlives a wave |
