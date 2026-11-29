WORK PACKAGE 03 (content.md phases 1 and 2): done. I fixed one save defect at step 4.

0. Base. The worktree started on b003eadc (origin/main). Before editing anything I fast-forwarded it, then ran `git reset --hard 0403064b`, as your message asked. HEAD was 0403064b "Start the quality run's progress record" and the tree was clean. All the work below sits on 0403064b, and I read every file from that tree.

1. Branch `worktree-agent-ab295829123a2355b`. `git log --oneline 0403064b..HEAD`:
   60e0fde5 Fix a save text that states a fact twice or past its line loading as another game
   81df405c Test every way a save text is refused and that one game writes one text
   c8d39f6d Read the wave grammar's optional productions through one combinator

2. Phases
- **Phase 1 (c8d39f6d): done.** `src/main/java/td/wave/WaveScriptGrammar.java` (517 to 528 lines).
  - Three combinators added on its private `Cursor`:
    - `optional(Function<String, Optional<T>>)`: the production at this token, or nothing with the cursor unmoved. `Parsed.nothing(at)` is the absent case.
    - `many(...)`: a run of one production; the `affix*` loop uses it.
    - `refuse(Optional<String> reason)`: fails here if there is a reason.
  - `rank`, `shape` and `count` are each one call to `optional`. Counts are now `Optional<Integer>` instead of `OptionalInt`, so they can share it.
  - Every check that was "isPresent then get" is now `filter`/`map` followed by `refuse`.
  - `leftOver` is a `map`/`or`/`orElseGet` chain.
  - The two checks in `shapeFor` became `ShapeWords.countProblem()` and `ShapeWords.shape()`; `ShapeWords.awaitsMembers()` was added.
  - No `isPresent`/`get` (or `isPresent`/`orElseThrow`) pair is left in td.wave; the `isPresent()` calls that remain are plain tests.
  - `refuse` walks `reason.stream()` in a for loop, because a lambda cannot throw the checked `ScriptFault`. A comment in the code says so.
  - Every error message is unchanged. `WaveScriptTest` (69 tests) and `WaveScriptSuggestionsTest` (25) pass untouched.
  - Step 3 holds: `WaveScriptSuggestions` still only calls `new WaveScriptGrammar(...).next(...)` and never parses the script itself.
- **Phase 2, steps 1–3 (81df405c): done.** These are the ways `read` refused a save before my change:
  - too short for its line kind (already tested)
  - a number that is not one
  - a magazine shell of no known kind (already tested)
  - a tower of no known type
  - an unknown line kind
  - a format other than this game's (already tested); a missing format line reads as format 0
  - a missing level, a blank level, a missing wave, wave < 1, a missing economy
  - Hash collections: `leaked`, `bonuses` and `unused` are never iterated when the text is written. `write` sorts the leaked rounds and the bonuses by key, and walks a tower's nodes list, asking `unused` only for membership. No order fix was needed.
- **Phase 2, step 4 (60e0fde5): defect fixed, and the commit subject says so.** Before the fix, `GameSaveText.read` loaded a game other than the one the text describes in three ways:
  - (a) When one fact was stated twice, the last statement won silently. This covered a second format, level, wave, seed, economy, damage or leaked line; a second bonus line for the same round; a second magazine line for the same Mortar cell; `paid=`, `xp+=` or `unused=tower` twice on a tower line; and `fired=` twice on a magazine line.
  - (b) Words past the fields of a fixed-length line were dropped silently. That applies to format, wave, seed, bonus, damage and economy, e.g. `wave 17 3` loaded as wave 17.
  - (c) `xp+=NaN` and `xp+=Infinity` were read as XP carried.
  - Each now returns a problem ("Stated twice: …", "Too long: …", "Not a tower: …" / "Not a magazine: …"). The new helpers are `takesMore(key)` and `factOf(words)`; there is a `HashSet` of stated facts, used only for membership.
  - The tower's `paid` became an `Optional<Integer>` read with `map(tower::withPaid).orElse(tower)`.
  - A sentence about not stating a fact twice was added to the class Javadoc.
  - `FORMAT` is unchanged. Every text `write` produces still reads back as before.
  - All 21 new cases loaded as a save before the fix; I watched 20 of them fail first and added the `unused=tower` twice case along with the fix.

3. Lines deleted from checkstyle-debts.xml, checkstyle-imports.xml and TODO.md, and limits lowered in checkstyle.xml: none. These packages had no lines in any of those files, so nothing was owed or blocked.

4. Classes created or deleted: none. The new pieces are methods on existing private nested types.

5. Tests. All are added in `src/test/java/td/save/GameSaveTextTest.java`; none deleted or rewritten. They are under ADR 0025 because saves are a harm class. Each builds its text from the file's existing fixture ("Curly Path", SNIPER, PULSE with `base.*`, NORMAL/HEAVY/TAR shells). Expected outcomes follow the format's rules: an empty save, plus either the offending line in the problem (as the existing tests check) or `isNotBlank`.
- In 81df405c:
  - `aSaveWithNoFormatLineIsAProblemNotASave`
  - `aSaveWithoutALevelARoundToComeOrAnEconomyIsAProblemNotASave` (5 cases)
  - `aLineOfNoKnownKindIsAProblemNotASave`
  - `aNumberThatIsNotOneIsAProblemNotASave` (8 cases)
  - `aTowerOfNoKnownTypeIsAProblemNotASave`
  - `oneGameWritesOneTextWhateverOrderItsRoundsWereGatheredIn`: the write-twice property. The same facts gathered in reverse order write the same text, and writing again after re-reading gives that text too. I checked it has teeth: with the sort taken out of `write`'s leaked line, the file fails.
- In 60e0fde5:
  - `aFactStatedTwiceIsAProblemNotASave` (9 cases)
  - `aLineWithWordsPastItsFieldsIsAProblemNotASave` (6 cases)
  - `aTowerOrMagazineStatingOneOfItsFactsTwiceOrNoNumberIsAProblemNotASave` (6 cases)
- Edits to existing lines are kept small for the tests package's cherry-pick: two import lines added, and one constant `GAME` added under `FORMAT_LINE`. No existing test line changed.

6. Hand-offs
- None needed for this package.
- One for the engine owner: a save with two tower lines on one cell still reads. `GameEngine.restore` then rebuilds the rest and names the second tower "(another tower is on the cell)", so it is reported rather than silent. That sits outside td.save; refusing it in the text instead would be a decision for the engine side.
- For tower.md phase 6 (format bump): the new tests read `GameSaveText.FORMAT`, so a bump only changes the constant.

7. Surprises and design calls
- Java's `Optional` cannot throw a checked exception from a lambda. That is why phase 1 needed `refuse`, rather than only an `orElse`, and why `refuse` walks the optional's stream in a for loop.
- `Float.parseFloat` accepts "NaN" and "Infinity", which is why defect (c) existed.
- Phase 2 step 1 listed "a duplicate line, trailing garbage, a round history that disagrees with the round" as things `read` refuses. The first two were not refused, so I treated them as the step 4 defect. The third (a leaked or bonus round at or past `wave`) I left as it is: `read` doesn't refuse it, and it doesn't make the text load as another game. Say if you want it refused too.
- No rule fought the code. The two new plain switches have `default` arms over a line's kind word, which is the text-parsing case the document already accepts.

8. Last `mvn verify` (at 60e0fde5): BUILD SUCCESS, Tests run: 2029, Failures: 0, Errors: 0, Skipped: 0.