# The brief of one package: a template

The orchestrator writes `<job>/briefs/<id>.md` from this at the start of the package's wave, with nothing left open.
A brief gives decisions and facts, never the orchestrator's opinion of a sound.

```markdown
# <id>: <what there is after it>

Read `docs/plans/shipped/sound/briefs/common.md` first; it binds.

**You build** phase <n> of `docs/plans/shipped/sound/phases.md`: its "After it", "Makes", "Edits" and "Proved by" bind.
Worktree `<path>`, branch `snd/<id>`, cut from `<tip>`.

## Your files

- New: <every file, by path>
- Existing, yours to edit: <every file, by path, with the lines `sound.md` plans for it>
- Nothing else under `src/main` or `src/test` is yours.

## Done when

1. <one sentence of "After it" or "Proved by", measurable>
2. ...
n. The tests `<names>` exist and assert what `sound.md`, "Tests", says of them.
n+1. `mvn verify` green, judged by the log.
n+2. Your report's design section is filled in.

## What no package can prove alone

<the join check the orchestrator runs after this wave, so that the builder builds for it>

## Decisions that bind

<the D and OD records, the rows of "Deviations" and the owner's answers that bear on this package, each in a line>

## For you, from the packages before

<their "For the later packages" sections, word for word>

## Lessons

<what the earlier rounds' reviews found, as rules: one line each>

## Hand back

As `common.md` says. <"End your report with **For the later packages**, at most 20 lines." for F1, M1, R1, T1>
```

The launch prompt is three lines: the worktree and the branch; "Read `docs/plans/shipped/sound/briefs/common.md` and
`<job>/briefs/<id>.md`; they bind."; the model ID as the first line of the answer.
