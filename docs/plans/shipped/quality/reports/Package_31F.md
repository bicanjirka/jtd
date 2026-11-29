Package 31 (effect phase 5, the rule file) is done. Everything is committed and the last `mvn verify` passed.

**1. Branch and commits**
Branch: `worktree-agent-afbfe762359eb3d69`, on top of decf8e08. `git log --oneline decf8e08..HEAD`:
```
744cfff4 Hand off one retime method on Effect
404dc186 Triage the effect rule file
25c861cf Move the effect rules a type can hold onto its Javadoc
```

**2. The rule file**
`src/main/java/td/effect/CLAUDE.md` went from 102 lines to 22 (by `wc -l`).

| Section or bullet (old lines) | What happened |
|---|---|
| Effect record and family list (3-7) | The family list is an inventory, already held by the `Effect` and `EffectDynamics` Javadoc: deleted. "Never depends on `td.enemy`" is already enforced by the `effect` block of `checkstyle-imports.xml`: deleted. |
| EffectKind, rule and modes (8-14) | "Every classification method reads the rule" became Javadoc on `EffectKind`. "A kind's mode follows from how its source applies it" became class Javadoc on `EffectStacking`. The five modes are already on `EffectStacking`'s constants: deleted. "Exposes queries only, never its map" repeats a root `CLAUDE.md` rule: deleted. |
| SHARES (15-18) | Already held by `SourceShares`, `StackShare` and the compact constructor of `Effect`, which takes the last share's time. Keying to the source is done by `td.enemy.EffectAdmission.keyed`, which says so. Deleted. |
| COUNT (19-24) | "The first a whole step after the hold" and "the fade step is a length like any other … tenacity reaches it only then" became Javadoc on `EffectStacking.COUNT`. The rest is already in the Javadoc of `ActiveEffects.applyCount`, `hold` and `tickCount`: deleted. |
| One stack cap, bundles precomputed (25) | Already in `EffectRule.stackCap` and `EffectKind.modifiersAt`: deleted. |
| Slows (26-32) | "Takes a share of the speed it has, gains included, only the strongest counts across kinds; a ceiling is no such share, the one answer to a speed gain" became Javadoc on `ActiveEffects.contributeTo`. "One refreshed each pulse never fades; a growing slow ends at its strongest" became Javadoc on the private `ActiveEffects.slowNow(Effect)`. The weaker or stronger slow of one kind is in `StackingRules.strongerSlowOf`, and the lists of which kinds slow are content held by the rows: deleted. |
| Fuel pools (33-43) | Burning is already in the `PoolBurner` Javadoc, feeding in `StackingRules.fed`, earning marks in `applyPool` and `holdByPools`. "`STACK_INTERVAL_TICKS` must stay a multiple of the pulse interval" is now held by code: a static check in `PoolBurner` throws `IllegalStateException` at class load if it breaks (it passes today). Content names: deleted. |
| IRRADIATED (44-47) | Already in the `Dose` Javadoc, `Dose.plus` and the dose comment in `withDurationScaledBy`. The regeneration cap is in the content row. Deleted. |
| SCORCHED/SICKENED (48-49), field effects (52-56), HEX/BACKLASH (57-59), SOULFIRE (60-61), burning reveals (62) | Content, held by the `EffectKind` rows and their Javadoc, `EffectSentences`, `EffectCategory.HEX`, `ZoneEffects` and the `hold` Javadoc: deleted. |
| Timers and tenacity (50-51, 73-76) | Merged into one kept constraint (lines 3-4), corrected. Two statements were false: "only tenacity and the freeze meter" change a length (traits do too, through `EffectAdmission.durationShares`), and "only an immunity keeps a kind out" (`EffectInteractions` keeps out INVISIBLE, and Backlash strikes shields and heals). The kept line now names `td.enemy.EffectAdmission`. The ruby freeze, NOT_RENEWED and DAZED parts are already in `Effect.isKeptOffBy`, `EffectTag` and `StackingRules.timed`: deleted. |
| contributeTo, heals, shields (63-72) | "Effects change a mob's stats only through `ActiveEffects.contributeTo`" is kept (line 5). Heals and shields are already in `HealShare.refreshedBy`, `ShieldShare` and `ShieldPool.hitBy`/`absorb`. Regeneration and non-negative `Damage` are `td.enemy` and `td.damage` facts. Deleted. |
| EffectInteractions (77-79) | Folded into the closing line of "Adding a kind". Its Javadoc already says the same. |
| category (80), EffectTemplate (81-82), ShieldTemplate (83), EffectTransitions (84-85) | Already in each type's Javadoc: deleted. |
| PeriodicDamageListener (86-87) | Kept (lines 6-7), as a constraint on any new sink call. |
| Per-tick order pointer (89-90) | Deleted. It was only a pointer, and `td/enemy/CLAUDE.md` no longer covers that order. |
| Adding a kind (92-102) | Rewritten as 4 steps, each checked against the code. A new dynamics family joins `EffectDynamics.Shares` or `OneClock`. `StackingRules.magnitude` was dropped from the list: it switches over families, not kinds. The UI places now carry their packages. Step 5's "else it shows its monogram" was misleading, because `PictogramCatalogueTest` fails without a pictogram row; it now says so. "A plain stat debuff needs no other code" was dropped because it was false. |

**Places a new kind with existing dynamics touches:** 6 always, plus up to 5 more depending on the kind.
- Always:
  - the `EffectKind` row
  - the `EffectSentences.of` case (compiler-forced)
  - `td.ui.enemy.EnemyFrameBuilder.markerLookFor` (compiler-forced)
  - `EnemyFrameBuilder.dotFor` (compiler-forced)
  - `td.dev.DevEffects.offer` (compiler-forced)
  - a `td.ui.paint.EffectPictograms` row (enforced by a test)
- Depending on the kind:
  - a new `MarkerLook` constant plus its `MarkerLooks` row
  - `runeFor`, only for a hex (it has a `default` arm)
  - an `Effect` factory, a `StackingDebuff` row, an `EffectTemplate`

Inside `td.effect` that is the row plus its sentence case, not the row alone. The sentence is a switch case rather than part of the row.

**3. Checkstyle files and TODO.md**
No changes. No new Checkstyle rule: nothing left in the file is something a tool can check. The `td.enemy` dependency rule was already in the import map.

**4. Tests touched**
None.

**5. Hand-offs**
Written under "Hand-offs" in `docs/quality/effect.md`. The optional single retime method on `Effect` was not done:
- `Effect.java` is at its length limit.
- `withDurationScaledBy` returns a lasting effect (a pool) unchanged from its early `isLasting()` return. The pool case would have to come before that.
- The caller to change is the `isFuelPool() ? withFuelScaledBy : withDurationScaledBy` expression in `td.enemy.EffectAdmission.retimed` (`reportsRetiming` keeps its own pool test).

**6. Surprises**
- `Effect.java` is 592 lines by `wc -l`, not exactly 600. I added nothing to it.
- Two rule lines were outright false (the tenacity/meter one and the immunity one), as listed in the table.
- One production-code addition: the class-load check in `PoolBurner`. It changes no behaviour at the current values.
- `docs/CONTENT.md` and `docs/BALANCE.md` are untouched. Every content line was already held by the kind rows or `EffectSentences`.

**7. Last `mvn verify`**
Plain run (no timeout override) after `rm -rf target/test-classes`, on HEAD 744cfff4: exit 0, 264 test report files, none with failures or errors.