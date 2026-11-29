Work package 32 (content.md, Phase 5) is done. I added the `td.level` import ban and triaged both rule files: `td/level/CLAUDE.md` is deleted and `td/wave/CLAUDE.md` goes from 81 to 12 lines. No production behaviour changed, no test was touched, and the last plain `mvn verify` passed.

**1. Branch and commits**
Branch `worktree-agent-ad0d183755291ec33`, base 96d37b11.
```
71e3d7a1 Move the wave script syntax into WAVE-SCRIPTS and the wave rules into Javadoc
5192ee60 Move the level rules into the level types and delete their rule file
5a3a7b4d Ban td.level outside the engine, the UI's top and the balance tools
```

**2. Rule files**

**`td/level/CLAUDE.md`**: 14 lines before. I deleted the file because every line is now held elsewhere.

| Line | What happened |
|---|---|
| `of(...)` plus the `withX` list (ground and card-colour defaults) | Deleted. The `LevelDefinition` Javadoc on `of`, `withGround` and `withCardColor` already holds it. |
| "Defaults are `LevelDefinition`'s constants" | Deleted as false. They are literals in `of()`. I also took "($100, 5 lives)" out of the `of()` Javadoc, since the code beside it holds those numbers. |
| "Even a single-lane level is a one-entry `paths` list" | Deleted. The record Javadoc already says "one or more". |
| Compact constructor rules and why it throws a plain illegal-argument error | The rules were already in the `LevelDefinition` Javadoc. The why ("a level is authored code, not loaded content") became `LevelDefinition` Javadoc. |
| Per-level enemies registered before the waves parse | Deleted. The `LevelDefinition` Javadoc already says it. |
| Package-private holder class per level, with its level-only enemies | Became `BuiltInLevelCatalog` Javadoc. |
| "Level content belongs … in `docs/CONTENT.md`" | Deleted. Root `CLAUDE.md` already says where content tables live. |

**`td/wave/CLAUDE.md`**: 81 lines before, 12 after.

| Section or bullet | What happened |
|---|---|
| Intro: parse without the world, spawn not in the constructor, a fresh set per spawn | Deleted. The `WaveScript`, `WaveContent`, `Wave` and `spawn()` Javadoc already held it. |
| Intro: counts need no spawn | Became `Wave` Javadoc. |
| Intro: why `Wave` holds the whole `GameWorld` (the phase 3 line) | Became `Wave` Javadoc. |
| Grammar: script, groups, `w<n>`, ranks, shapes, affixes, counts, group expansion, errors, reserved ids | Moved to `docs/WAVE-SCRIPTS.md`. New sections there: "How a script reads" (with the grammar), "Counts", "Ranks" and "What a load refuses". The Brackets, Spacing, Affixes and Enemy ids sections gained the missing facts: no space needed beside a bracket, nested counts multiply, spacing is positive and only first, affixes go after rank and shape, none twice, an affix that cannot work on its enemy fails the load, and which ids are reserved. The two pointers saying "the full grammar is in `td/wave/CLAUDE.md`" are gone. |
| "Groups expand while parsing; nothing after the parser knows of a group" | Became `WaveContent` Javadoc. |
| "A shape says how a slot spawns, never what the enemy is" | Deleted. `SpawnShape` Javadoc already says it. |
| `WaveScriptGrammar` cursor, open groups and `ScriptFault` | Deleted. `WaveScriptGrammar` Javadoc already holds it. |
| `WaveScriptSuggestions` never reads the script; a new keyword is its row plus its rule | Became `WaveScriptSuggestions` Javadoc. |
| A new enemy id gets a row in the "Enemy ids" table | Deleted as a duplicate of `td/enemy/CLAUDE.md:183`. |
| Spawn order is script order; never time a slot by its index | Kept. |
| `enemyCount` counts members, not slots | Kept. |
| Health and bounty split, rounded once | Deleted. The `Wave.spawnShaped` and `SpawnShape.bountyShares` Javadoc holds it. |
| Scatter seed, never `GameWorld.random()` | Kept, corrected. The file said "level name and wave index"; the seed also uses the path index (`LevelBuilder`), and Wave seeds each slot from it. |
| Offsets relative to spawn facing; the mob fixes the world vector | Became `SpawnSpread` Javadoc. |
| `waveProgress()` pairing | Deleted. Root `CLAUDE.md` already says it. |
| Multiple paths: the round model, path binding and speed, clear bonus | Deleted. The `LevelDefinition`, `LoadedLevel`, `Wave` and `WaveDefinition` Javadoc holds it. |
| `getProgression` is a fraction of the mob's own path | Deleted; see hand-off 2. |
| `WaveAnnouncer` and `WaveClock` behind one volatile | Deleted. `WaveAnnouncer` Javadoc and its field comment hold it. |
| New line | The script syntax lives in `docs/WAVE-SCRIPTS.md` alone; a grammar change updates it in the same commit. |

I also fixed two false Javadocs: `Wave` ("combined path and wave speed multiplier") and `PathDefinition.withSpeed` (it linked `WaveDefinition#speedMultiplier()`, which no longer exists).

**3. Checkstyle, TODO.md and who imports `td.level`**
- Today `td.level` is imported only by six files of `td` (`GameEngine`, `LevelBuilder`, `LoopDriver`, `RoundState`, `TowerDefense`, `PerformanceHarness`), by `td.ui.hud` (`GameScreen`, `PanelHeader`, `PanelLevelSelect`, `PanelWaveInfo`, `RoundStrip`, `WavesReadout`) and by `td.balance`. That matches what the document expects. `td.world`, `td.save` and `td.dev` import nothing from it.
- `checkstyle-imports.xml` changes:
  - At the root, after `<disallow pkg="td" exact-match="true"/>`, a comment and `<disallow pkg="td.level"/>`.
  - `<allow pkg="td.level"/>` in the `balance` and `ui > hud` blocks.
  - A new `<file name="GameEngine|LevelBuilder|LoopDriver|RoundState" regex="true"><allow pkg="td.level"/></file>`.
  - `<allow pkg="td.level"/>` added to the existing `TowerDefense` and `PerformanceHarness|ProfileRecording` file blocks. A catch-all `.*` file rule would not work: the first matching file block wins, so it would cut the Swing allows from `TowerDefense` or never be reached.
- I checked the ban fails where it should: a temporary import in `td.dev`, `td.world`, `td.ui.board` and `Main` was rejected, and the files were restored.
- I left the per-package `<disallow pkg="td.level"/>` lines in `enemy`, `projectile`, `zone`, `wave`, `world`, `tower` and `save` alone. They are now redundant, but other delegates are editing those blocks.
- No change to `checkstyle.xml`, `checkstyle-debts.xml` or `TODO.md`.

**4. Tests touched:** none.

**5. Hand-offs**
1. `.claude/skills/run-jtd/PreviewEnemy.java:38` says "(see `td/level/CLAUDE.md`)", a file that is now deleted. Point it at `LevelDefinition`'s Javadoc.
2. For the `td.enemy` owner: the `PathProgress.getProgression()` Javadoc should say it is a fraction of the mob's own path length, so ranking compares correctly across paths. That fact is true (`PathMotion`), but after my deletion it is written down nowhere.
3. This is optional, for whoever owns the import map. The Done line in `content.md` reads "`wave` either banned from the world in the map or the exception written down". The exception is now written down in the `Wave` Javadoc. A checkable rule is also possible: in the `wave` block, `<disallow pkg="td.world"/>` with a `<file name="Wave">` allow. I did not check whether other `td.wave` files import `td.world`, and I did not add it because the brief allowed one ban.
4. Root `CLAUDE.md` has no false lines about waves or levels that I found. Mentions of `td/wave/CLAUDE.md` as the grammar's home remain only in history docs (`docs/features/shipped/*`, `docs/releases/v1.5.md`), which I left alone.

**6. Surprises**
- `docs/WAVE-SCRIPTS.md` sent readers to the rule file for "the full grammar", and lacked rank keywords, count rules, errors and reserved ids. It now stands alone.
- The two stale speed-multiplier Javadocs in `Wave` and `PathDefinition`, fixed above.

**7. Last `mvn verify`:** plain run (`rm -rf target/test-classes && mvn -q verify`) on the final tree passed with exit 0 and no failures. The run after the ban commit also passed.