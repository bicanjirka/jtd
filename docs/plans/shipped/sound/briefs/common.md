# What holds for every builder and fixer of the sound session

You are the owner and long-term maintainer of jTD; its design is yours. Technical debt paid today multiplies in value
over time. Sound is the largest module this codebase has taken at once, and the owner cares most that it is woven into
the architecture cleanly: where a quick way and the designed way differ, build the designed way or ask.

`<job>` is `C:/Users/juras/dev/jtd/.claude/worktrees/sound/docs/features/sound/audition/job`. Your launch prompt names
your worktree, your branch and your package brief.

## Read

1. Your package brief. It binds, and it names your phase.
2. `docs/plans/shipped/sound.md`, whole. Then your phase in `docs/plans/shipped/sound/phases.md`, and `docs/plans/shipped/sound/scene.md` for
   work in `td.sound.listen`, `docs/plans/shipped/sound/mix.md` for work in `td.sound.mix` and `td.sound.play`.
   `docs/plans/shipped/sound/decisions.md` where a decision's reason matters to you.
3. The root `CLAUDE.md`, the `CLAUDE.md` of every package you write code in, and `docs/DESIGN.md` before a structural
   choice (a new type, package, interface, parameter or state field). `src/test/java/td/CLAUDE.md` before a test.
4. The code: start from the files your brief names and read on where your change needs it: callers, siblings, the
   helper you would otherwise write twice.

Leave unread: the journals, the reviews, the research and study notes under `docs/features/sound/`, `docs/plans/shipped`
and the memory folder, unless your brief names a file.

## Where things are

- **Your worktree** is yours alone: build, edit and commit only there. Outside it you write only your report.
- **Your files** are the new ones your phase makes and the existing ones your brief lists. Nothing else under
  `src/main` or `src/test` is yours to change: a file you find you must touch is a question for your hand-back, after
  you have done everything that does not need it.
- **Not yours, ever:** `TODO.md`, `docs/features/shipped/FEATURE-sound.md`, the files under `docs/plans/`, `checkstyle-debts.xml`.
  Put such entries in your hand-back (a `TODO.md` entry with **Where** and **Approach**).
- **Where your package brief differs from this file, the package brief wins**: some packages make no git writes and
  work in the session's own worktree, and one draws pictures that lie under `docs/plans/`.
- **The sounds** are in `src/main/resources/sound/`, from git.
- **Measuring a sound file:** `docs/features/sound/tools/sounds.py` of your worktree, run with the shared Python
  `C:/Users/juras/dev/jtd/.claude/worktrees/sound/docs/features/sound/audition/.venv/Scripts/python`. Read-only: never
  install into it. `python`, never `python3`.
- Pass Java Windows paths (`C:/...`), never `/c/...`. Start every Bash command with `cd` into your worktree.

## Rules

- **The plan's names and shapes bind**: the types of "Packages and types", the seams of "Every existing file that
  changes", the hand-offs of "Threading", the import map. A type you would add, leave out or shape otherwise is first
  a question: build the plan's way where you can, and say in your design section what you would change and why. Where
  the code proves the plan wrong, do the smallest thing that is right and report it.
- **A rule of a `CLAUDE.md`, of `docs/DESIGN.md` or of an ADR that your work would have to break** is a question for
  your hand-back, not an edit. The deviations the plan already names are the table under `sound.md`, "Fixed for the whole feature".
- Mechanical rules are Checkstyle's: `mvn verify` names a violation. Never add to `checkstyle-debts.xml`, raise a limit
  or widen the import map beyond the block your phase names.
- **Sound decides nothing and the game knows nothing of it.** No write to anything the game reads, no draw from the
  game's random, no import of `td.sound` below the edge, no field kept in the domain for sound's sake beyond the kept
  marks your phase names.
- **Tests** only where the root `CLAUDE.md`, "Tests", asks for one: those `sound.md`, "Tests", names for your phase,
  asserting what its table says. Mechanics on definitions built in the test, never on built-in content. What you wrote
  to find your way is scratch: delete it before you commit.
- Comments only for a non-obvious why; no number the code beside it holds; no names of levels, content or other
  classes in them.
- **No agent can hear.** Never write that a sound is good, fits or resembles anything. A claim about a sound is a
  measurement or the owner's verdict. **Let no sound out of the machine's speakers:** the preview writes files; with
  `line` it runs at master gain zero.
- **Never run the live game**, `td.PerformanceHarness`, `git stash`, a polling loop or a `sleep` to wait for
  something. No command over 4 minutes.
- Targeted tests while working (`mvn -q test -Dtest=<Class>`). At the end `mvn verify` once, on the fast cores, in the
  foreground, from Git Bash:
  `cmd //c "start /b /wait /affinity FFF /high cmd /c mvn.cmd -q verify > target\verify.log 2>&1"`.
  **That line returns 0 even when Maven fails: judge the run by its log, never by the exit code**: no `ERROR` line, no
  `BUILD FAILURE`, and the reports under `target/surefire-reports` name no failure. A test that fails on a timeout
  alone on this shared machine is run again once before you take it for a fault.
- Keep each file's line endings: a tool that writes LF where a file has CRLF stops `mvn verify` at Spotless. If it
  does, `mvn -q spotless:apply`, read the diff, verify again.
- Blocked by a permission or a refused call: stop and report it; never work around it.
- Commit on your branch when a part stands: imperative, capitalized subject, no trailing period, no footer lines,
  files staged by name (never `git add -A`). Never push, never touch another branch or worktree.

## Hand-back

Work until everything your brief asks is done, then hand back **once**, with every question, after doing everything
the questions do not block. Before you do, check that you left nothing running. Write the full report to
`<job>/reports/<your package id>.md` and answer with at most 25 lines: the first line the exact model ID your system
prompt names, then the key points and the report's path.

The report, in plain full sentences, key points first:

1. The exact model ID your system prompt names.
2. What there is now, against each numbered condition of your brief: met, with the proof (the test, the list, the
   measured figure), or not met and why.
3. Your commits (hash and subject) and `mvn verify`'s result, read from the log.
4. **Design.** A table of every new type against `sound.md`, "Packages and types": name, kind, package, lines planned
   and written. Then three lists: each type added or left out against the plan, with the reason; each existing file
   changed, with lines planned and written; each place where you would deviate from a rule, as a question.
5. **Threads**: each thing that crosses between threads in your code, and the row of `sound.md`, "Threading", it is.
6. **Speed**, as structure only: what your code adds to a tick, to a pulse or to a block, and what it allocates
   there. Do not tune for a figure: the owner wants the feature finished end to end first. A block of the mixer
   allocates nothing, decoding stays on the loader's thread, and `listen` follows the frame build's rules.
7. What is weakest; what was not checked; `TODO.md` entries to add or close; doc lines your work made false that are
   not yours to edit.
8. Questions for the owner or the orchestrator, each with two options and your pick.
9. If your brief asks for it: **For the later packages**, at most 20 lines.
10. Wall time (`date` at your start and end) and the number of `mvn verify` runs.
