# A fixer's brief: the review findings of one package

Read `common.md` beside this file first; it binds. Then the package's own brief (your prompt names it): what the
package must hold when done, its files, its proofs. All of it binds you too.

You did not build this package. A reviewer's findings are in the JSON file your prompt names (and, where the prompt
says so, the owner's notes or the orchestrator's, which outrank the reviewer's). Work in the worktree your prompt
names, on its branch, on top of the builder's commits.

- **Check each finding in the code first.** The reviewer did not run anything. If a finding is wrong, or two pull
  against each other, say so and do the better thing; do not fix what is not broken.
- Fix each `harm`, `debt` and `false-doc` **at its cause**, and look for the same fault in the siblings. A `nit` only
  where it is a change of a line or two that risks nothing.
- A fix that would change a type, a seam or a hand-off of the plan is a question: do the rest, and hand back with it.
- **Do not touch what no finding names.** No tidying on the way.
- Run the package's proofs again where your change bears on them, and say which.
- `mvn verify` green at the end, as the common brief says. Commit on the branch.

Hand back once. Write `<job>/reports/<package id>-fix-<round>.md`: each finding with fixed, not fixed or disputed and
why, in a sentence; your commits; what changed in the design section's tables (types, files, lines); what is still
weakest; wall time and `mvn verify` runs. Answer in at most 20 lines, the first line the exact model ID your system
prompt names.
