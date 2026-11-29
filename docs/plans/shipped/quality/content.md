# Quality work: `td.wave`, `td.level`, `td.save`

**Shipped 2026-11-29** (tag `quality-done`). What each package did and left is in [`PROGRESS.md`](../../../quality/PROGRESS.md).

For one agent. Read [`README.md`](../../../quality/README.md) §6 (the contract) first; it applies to every phase here.

**Scope:** `td.wave` (20 files, 1,700 lines, 146 tests), `td.level` (14 files, 1,600 lines, 17 tests), `td.save`
(5 files, 380 lines, 6 tests).
**Starts:** at once.
**Read first:** `td/wave/CLAUDE.md`, `td/level/CLAUDE.md`, `docs/WAVE-SCRIPTS.md`, ADRs 0005, 0006, 0021, 0023,
0024, `DESIGN.md` §11 (one unit owns a text format).
**Not in scope:** any wave, any level's numbers, a file-based level catalog (`TODO.md`: features and balance).

These three are the healthiest larger packages: no file over the limit, no line in `checkstyle-debts.xml`, a
grammar with a rule per production, a save text with a line kind per line. The work is small and mostly about
the two text formats, which are the boundaries where a defect does the most harm.

## What is wrong

### `WaveScriptGrammar` reads its own results by `isPresent` then `get`

518 lines, 45 methods, 13 `isPresent`/`get` pairs: every optional production (a count, a rank, a shape, an
affix) is parsed to an `Optional` and then unpacked by hand. The grammar already has a `Parsed<T>` (a value and
the rest of the input) and a `Cursor`; "this production, or nothing and the input untouched" is one more
combinator on them, written once.

### The save format's refusals

`GameSaveTextTest` has six tests: one reads back every fact of a game, one a level name with spaces, one a
byte order mark, and three refusals (another format, a tower line without its tally, a shell of no known
kind). `GameSaveText.read` refuses more than three things. ADR 0023 says a save loads only in its own format,
and a save that half-loads is the worst outcome a format can have. Each way a line can be wrong is a harm case
(ADR 0025: saves) and wants one test.

`GameSaveText` also has two `default` arms in plain switches over a line's kind word (right: it parses text)
and three hash collections (`leaked`, `bonuses`, `unused`): check that none is iterated when the text is
written, or two saves of one game differ.

### `td.wave` still knows the world

After the path move (`README.md` §3), `td.wave` imports `td.enemy`, `td.path`, `td.term`, `td.util` and, in one
file, `td.world`: `Wave` builds its mobs from a `GameWorld`. It is the edge that keeps `wave` inside the actor
cycle. `td/wave/CLAUDE.md` says a script parses "without needing `GameWorld`"; the spawn is the one place that
does.

### `LevelDefinition` and `Wave` take eight and nine parameters

`LevelDefinition` lines 105 and 119 (eight and nine), `Wave` line 104 (eight). Root `CLAUDE.md`: a wide record has a narrow
factory and grows by `withX`. Check whether these are the canonical constructors behind such factories (fine) or
the factories themselves (not).

### `td.level` holds enemies

`WardenEnemy`, `StormTwinsEnemy` and the other one-level enemies live beside the levels, as
`td/enemy/CLAUDE.md` asks ("one-level content goes in `LevelDefinition.customEnemies()`"). That is consistent.
What to check is the direction: a level's enemy class must not be imported by `td.enemy` or by another level.

## Phases

### Phase 1. The grammar's optionals

1. Add the combinator the 13 sites repeat (an optional production: `Parsed<Optional<T>>`, or `orElse` on
   `Parsed`), in the grammar's own vocabulary.
2. Rewrite the sites with it. `WaveScriptTest` (594 lines) and `WaveScriptSuggestionsTest` are the proof.
3. `WaveScriptSuggestions` asks the grammar and never parses a second time (`DESIGN.md` §11): confirm it still
   does after the change.

### Phase 2. Every refusal of a save has a test

1. Read `GameSaveText.read` top to bottom and list each way it returns a problem: a missing header, an unknown
   line kind, a line with too few fields, a number that is not one, a tower off the board's known types, a
   round history that disagrees with the round, a duplicate line, trailing garbage.
2. For each one without a test, add a test that builds the text in the test and expects a problem, not a save.
   Name each by the behaviour (`aSaveWithATowerOfNoKnownTypeIsAProblemNotASave`).
3. Add one property the format owes: writing a save twice gives the same text (the hash collections above).
   If it fails, fix the order.
4. If a way is found in which a broken save loads as a different game, that is a defect: fix it, and say so in
   the commit subject.

### Phase 3. `Wave` and the world

Find what `Wave.spawn` takes from `GameWorld` (the enemy roster to add to, the random, the path runtimes, the
catalog). If it is two or three collaborators, take those (`DESIGN.md` §3, stamp coupling) and add
`<disallow pkg="td.world"/>` to `wave` in `checkstyle-imports.xml`. If it is most of the world, leave it, and
write one line in `td/wave/CLAUDE.md` saying spawning is the one place `wave` takes the world. Do not introduce
a context interface (ADR 0004).

### Phase 4. Wide constructors

`LevelDefinition`, `Wave`: route every caller outside the type through the narrow factory and
`withX` copies; make the wide constructor the record's canonical one or private.

### Phase 5. Lock the level direction, and the rule files

1. `checkstyle-imports.xml`: nothing but the engine, the UI and the balance tools imports `td.level`. Add
   `<disallow pkg="td.level"/>` to the root bans with allows where it is used today (`td`, `td.ui`,
   `td.balance`), if the measured imports allow it.
2. Triage `td/wave/CLAUDE.md` (now 80 lines without the geometry) and `td/level/CLAUDE.md` (contract step 5).
   The script syntax in `td/wave/CLAUDE.md` duplicates `docs/WAVE-SCRIPTS.md`: keep it in the document a player
   and an agent both read, and leave here only the constraints (spawn order is script order, the scatter seed,
   members against slots).

## Hand-offs

- `enemy.md` phase 6: ability radii move to cells; the level classes' `RadiusTarget(...)` calls change.
- `tower.md` phase 6: a save format bump when the towers are renamed (decision D1). The bump itself is one
  constant; this document's phase 2 tests must still pass after it.

## Done

No `isPresent`/`get` pair in `td.wave`; a test for every refusal of `GameSaveText.read`; `wave` either banned
from the world in the map or the exception written down; the two rule files shorter than they began.
