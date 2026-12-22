# Player spells: the phases

Every phase: rebase onto main, never merge; finish with `mvn verify`; one commit; the docs named are in that commit. Tests
follow ADR 0025 and `src/test/java/td/CLAUDE.md`: on fixtures, explicit ticks, only what does harm when it breaks.

## Phase 1: keys move (S)

- **Scope:** tier buys to `a s d f g`; speeds to `h j k`; digits do nothing in play.
- **Files:** `td/ui/control/GameKey.java`, `td/KeyInterpreter.java`; whatever shows a key's name takes it from
  `GameKey` already (`PanelHeader`, `TierBandPainter`, `UpgradeSpotSheetText`).
- **Tests:** `KeyInterpreterTest`: each of the five letters buys its tier in play; `d f g` no longer set a speed;
  `h j k` do; a digit in play does nothing; a digit on the menu starts its level.
- **Docs:** `docs/GAMEPLAY.md` Controls; `docs/UI.md` controls.
- **Check:** in the window, the numeral strip's feet read A S D F G and the speed chips H J K.

## Phase 2: the book, the port, the house caster (L)

- **Before anything:** `td.PerformanceHarness --store`.
- **Scope:**
  1. `BurstTower`'s Checkstyle debt, as its own commit with no change of behaviour.
  2. `td.tower.spell` and `td.spell` with their blocks in `checkstyle-imports.xml`.
  3. `Ability.byPlayer`, the bar's stop at its cost, `readySince`.
  4. `SpellCaster` for the Sniper, the Burst (both forks) and the Scorcher (three captives); their towers stop casting
     those spells in `act`.
  5. `PlayerSpells`: slots, requests, `castDue`, `sight`, the bar, save and restore; `AutoCaster`.
  6. `PlaytestRules.spellsCastThemselves`, **on by default**; the dev panel's checkbox; the harness and the balance
     tools set it on explicitly.
  7. `GameSave.spells`, `GameSaveText` line, `FORMAT` 24.
- **Files:** new packages; `td/tower/ability/*`, `td/tower/AbilityBars.java`, `TowerKind`, `Tower`, `ComposedTower`;
  `td/tower/sniper/SniperSpells.java`, `SniperTower.java`; `td/tower/burst/BurstCasts.java`, `BurstClouds.java`,
  `BurstEffigies.java`, `BurstTower.java`; `td/tower/scorcher/LingeringFire.java`, `LooseCaptives.java`;
  `td/world/GameWorld.java`, `PlaytestRules.java`; `td/GameEngine.java`; `td/save/*`; `td/level/LevelDefinition.java`,
  `td/world/LoadedLevel.java` (the empty spell set); `checkstyle-imports.xml`, `checkstyle-debts.xml`;
  `td/PerformanceHarness`, `td/balance/LevelPlay.java`, `BenchLane.java` and the other engine set-ups.
- **Tests:**
  - A request made while no tick runs casts on the first tick after, and not before.
  - A request with no valid target spends nothing and raises the slot's refusals.
  - A request met between waves, or after the outcome, is refused and dropped.
  - A player's bar stops at its cost; after a cast it charges again.
  - A frozen tower with a full bar is not counted ready and refuses a cast; a tower whose cloud stands likewise.
  - The caster is the selected ready tower, else the one ready longest.
  - What `sight` calls valid, `castDue` casts, for each shape in use (one test per shape on a fixture).
  - With the rule on, each of the six spells is cast as its tower cast it (the existing tower tests, now with the rule
    set, stay green: they are the proof).
  - The `spells` line round-trips; `restore` drops pending requests and puts the slots back.
  - A slot stays, `EMPTY`, when its last tower is sold.
- **Docs:** ADR 0053 (D1); `docs/ARCHITECTURE.md` (threading: cast requests; the tick's order); `docs/DESIGN.md` §2
  (two rows); `td/spell/CLAUDE.md` (new); `td/tower/CLAUDE.md` (a player's spell is spent only by its `SpellCaster`;
  the pickers are `ownAim`); `td/balance/CLAUDE.md` and `docs/BALANCE.md` (the rule every tool sets);
  `docs/TOOLING.md` (the harness sets it); `TODO.md` (the Burst's debt line goes).
- **Check:** the game plays as before. In the dev panel, with "Spells cast themselves" off, towers hold their
  charges and nothing casts. The harness's short run is `WITHIN`.

## Phase 3: the spell bar and ready marks (M)

- **Scope:** `PanelSpellBar` in the toolbar; `SpellTileMarks` and the shared layer code; new `SpellLook` rows for
  the three captives' spells; the bar published at the render pulse and shown; ready pips always shown; tooltips.
  Buttons and keys do not cast yet.
- **Files:** `td/ui/hud/PanelSpellBar.java` (new), `GameScreen.java`, `PanelTowerSelector.java` (only if the row
  panel needs it); `td/ui/paint/SpellTileMarks.java` (new), `TowerMarks.java`, `SpellLooks.java`;
  `td/ui/render/SpellLook.java`; `td/ui/tower/TowerGaugeFrameBuilder.java`; `td/TowerDefense.java`
  (`repaintPublishedFrame` hands the bar on), `td/LoopDriver.java` (the pulse calls `publishBar`).
- **If `polish-aerie` is on main, rebase onto main first:** it edits `SpellLook`, `SpellLooks` and
  `TowerGaugeFrameBuilder`. If not, keep the gauge's edit inside `charges` and `allReady`.
- **Tests:** the bar's slots stand in the order of first appearance, level spells first; a type's tile shows the
  spell of the tower that would cast next; the count is the ready towers; `publishBar` publishes the same value
  again when nothing changed (no garbage per frame). `TowerMarks` paints as before (an existing art test, or a pixel
  comparison of the seven tiles before and after, done once and reported).
- **Docs:** `docs/UI.md` (the spell bar; the tile; the count); `td/ui/CLAUDE.md` if a rule is new.
- **Check:** a headless screenshot of the toolbar with a Sniper owning Long Shot and a Hexer owning Effigy: two
  tiles, keys 3 and 4, the towers' tiles where they were. With the dev checkbox off, counts rise and stay.

## Phase 4: aiming and casting (L)

- **From the review of phase 2:** `CastResolver.pointed` picks by the click's rule, which also takes a hidden enemy, so
  a hidden enemy nearer the cursor than a visible one makes the cast refused: pick among the enemies the spell can
  take. `publishBar` builds into a reused list and publishes only what differs (no garbage per pulse).
- **Scope:** spell keys as codes with press and release; `SpellAimMachine`, `SpellInput`; mouse press, drag,
  release and secondary click from the board; the aim published, `sight`, `AimFrameBuilder`, the two draw records and
  their plain painter; flashes; the casting click leaves the selection; **`spellsCastThemselves` off by default**.
  Shapes in use: `ENEMY`, `CIRCLE`, `LINE_FROM_CASTER`.
- **Files:** `td/ui/hud/KeyEventRouter.java`, `GameScreen.java`, `GameBoard.java`; `td/KeyInterpreter.java`,
  `KeyCommand.java`, `KeyCommandRunner.java`, `KeyContext.java`, `BoardPointer.java`, `TowerDefense.java`,
  `SpellAimMachine.java` and `SpellInput.java` (new); `td/ui/board/BoardRenderer.java`, `AimFrameBuilder.java` (new);
  `td/ui/render/AimGroundDraw.java`, `AimSignDraw.java` (new), `BoardDraw.java`, `DrawHeight.java`,
  `PaintFamily.java`; one painter; `td/world/PlaytestRules.java`.
- **Tests:** `SpellAimMachineTest`, one test per rule of `ui.md`: tap on a valid selection posts a cast on it; a tap
  otherwise latches; a late release casts at the cursor; the same key while latched moves to the next tower; a repeated
  press while held changes nothing; a key of a spell not ready posts nothing and flashes; `Esc`, the secondary click
  and a tower key cancel; a spell key cancels placing; an invalid click keeps the aim. `KeyInterpreterTest`: a spell
  key outside a playing level, or with a modifier, is nothing. `BoardPointerTest`: a casting click leaves the selected
  tower selected and selects no enemy. `GameEngineTest`: with the rule off, a ready tower casts nothing by itself over
  a whole wave.
- **Docs:** `docs/GAMEPLAY.md` (Controls; "Spells" rewritten: who casts, one charge, tap and hold, what cancels;
  the six spells' rows); `docs/UI.md` (aiming: the shapes' draft looks, red, the casting tower's mark);
  `docs/ARCHITECTURE.md` (the frame pipeline's aim; the two snapshots); `docs/BALANCE.md` (benches play the house
  caster; numbers measured before this commit are stale).
- **Check:** in the window: Long Shot by tap on a selected enemy and by hold and release; Storm Cloud by a button
  click and a board click; the Dragon's lane turning with the cursor; a red aim casting nothing; pause, cast, resume.
  The harness's short run.

## Phase 5: the Aerie's stones (M) — waits for `polish-aerie` on main

- **Scope:** rebase onto main. `AerieSpellCaster`: Eagles (`ENEMY`, near its exit, with the stretch in the preview) and
  Ice Shockwave (`GLOBAL`). The Aerie's kept bar now stops at its cost. A cast also stirs the Aerie
  (`polish-aerie`'s `stir`).
- **Files:** `td/tower/aerie/AerieSpells.java`, `AerieTower.java`, `MoonstoneMechanic.java`,
  `BloodstoneMechanic.java`; `td/enemy/ExitWatch.java` (the distance to the exit, if it has none to give);
  `AimFrameBuilder` (stretches).
- **Tests:** Eagles refuse a Boss, a carried enemy and one further than the distance from its exit; the ring casts
  with no enemy in reach; a press of a ready Global casts without an aim; the kept bar is still saved and restored,
  and holds no more than its cost.
- **Docs:** `docs/GAMEPLAY.md` (the two rows; the Global shape); `docs/UI.md` (the stretch).
- **Check:** Eagles on an enemy inside the lit stretch, red outside it; key `7` with Bloodstone fires at once.

## Phase 6: the Rift's Tether (M)

- **Scope:** `LevelSpell`, `LevelSpellSet` on `RiftLevel`; the level slots; `TetherSpell`; `EffectKind.TETHERED` and
  its rows; a timed Frenzy; the `UNIT` shape with towers; the stock in the save line; the draft thread.
- **Files:** `td/spell/*`; `td/level/LevelDefinition.java`, `RiftLevel.java`, the builder that makes a `LoadedLevel`;
  `td/effect/EffectKind.java`, `Effect.java` and every table checked complete over effect kinds; `td/tower/TowerTerm.java`
  (Frenzy's sentence, Q14); `td/ui/render/TetherDraw.java` (new) with its family, height and painter.
- **Tests:** the stock starts at 1, gains 1 per wave won, never passes 2, is spent by a cast and only by a cast that
  landed; it is saved, and `z` puts it back. On an enemy: Dazed, Priority, Revealed for the hold. On an enemy immune to
  Daze: not Dazed, and it neither hides nor dodges for the hold. A hidden enemy is a valid target. On a tower: faster
  for the Frenzy's time and no longer. A tower that never attacks is refused. A level without spells has no level
  slot.
- **Docs:** `docs/GAMEPLAY.md` (level spells; Tether; the Tether status; Frenzy); `docs/CONTENT.md` (The Rift: its
  spells and their lore line).
- **Check:** on the Rift, key `1` on the selected Monolith in round 8: Priority and Reveal hold, no Daze. A tap with a
  tower selected gives it Frenzy.

## Phase 7: the Rift's Breach (M)

- **Scope:** `BreachSpell`; the errand with a homecoming; the lock until wave 8 is won; once a wave; the draft look.
- **Files:** `td/spell/BreachSpell.java`; `td/enemy/MobErrand.java`, `MobLife.java`, `DefinedEnemyMob.java` (one
  method; mind the 600 lines), a `Homecoming`; `td/ui/render/BreachDraw.java` (new) and its painter.
- **Tests:** a taken enemy is no valid target and takes no hit; the wave is not cleared while one is away, and is
  cleared once the last returned one dies; it returns at its lane's start with the health and the effects it left
  with, an effect's time not run down; a Boss, an Airborne enemy and a carried one stay; a hidden one and a Champion
  go; a missile flying at a taken enemy does not hit it; locked before wave 8 is won; one cast a wave, again the wave
  after; `z` gives the cast back; a circle over nobody is refused.
- **Docs:** `docs/GAMEPLAY.md` (Breach); `docs/CONTENT.md`; `td/enemy/CLAUDE.md` (the Breach is an errand).
- **Check:** round 9 on the Rift: a crowd near the exit goes and walks in again from its own lane's start, the return
  lane's from the top edge.

## Phase 8: Lightfall (M)

- **Scope:** as `engine.md`. Node `beacon.lightfall`, Tier IV, its art and sheet text; `FORMAT` raised.
- **Files:** `td/tower/beacon/LightfallMechanic.java`, `ThrownLight.java`, `BeaconSpellCaster.java` (new),
  `BeaconTower.java`, `BeaconUpgrades.java`; `td/tower/TowerHits.java`, `TowerAccounting.java`, `DamageReadout.java`
  (landed hits); `td/tower/TowerRoster.java` (`lightChanged`); the Beacon's frame builder; `td/save/GameSaveText.java`.
- **Tests:** a tower in the thrown light is Lit while it stands and not after; an enemy in it is Revealed with the
  Lantern; the light ends with the wave and with its time; the bar fills by the landed hits of Lit towers, not by
  damage over time, and not by towers out of the light; as it lands a lit tower's lingering jam is cut by the share
  the light lets through.
- **Docs:** `docs/GAMEPLAY.md`, `docs/CONTENT.md` (the node, its lore), `docs/UI.md` if the draft adds a rule.
- **Check:** `pick=beacon.lightfall` on the harness; in the window, a Sniper far from the Beacon reads Lit in its
  sheet while the light stands on it.

## Phase 9: Air Strike (L)

- **Scope:** `MortarTower`'s Checkstyle debt first, as its own commit. Then as `engine.md`. Node `mortar.air_strike`;
  the `LINE_FREE` shape end to end (the machine and the mouse already carry it); `FORMAT` raised.
- **Files:** `td/tower/mortar/AirStrikeMechanic.java`, `AirStrike.java`, `MortarSpellCaster.java` (new),
  `MortarImpact.java`, `MortarTower.java`, `MortarUpgrades.java`, `FiredShell.java` (a strike's shell);
  `td/ui/render/PlaneDraw.java` (new) and its painter; `checkstyle-debts.xml`; `TODO.md`.
- **Tests:** a strike leaves the magazine as it was, shell for shell; plain drops three in the order drawn, two cells
  apart from where the line starts; Rich Mix drops one of each owned kind in the order Flare, Payload, Normal, Heavy;
  Fusion drops one Nuke where pressed whatever the drag; a strike's Flare calls the magazine's shells onto itself out
  of the Mortar's range; neither a strike's shells nor the shells its Flare called charge the strike; only a shell
  that hurt an enemy charges it; a strike under way goes on while its Mortar is frozen.
- **Docs:** `docs/GAMEPLAY.md`, `docs/CONTENT.md`, `TODO.md` (the Mortar's debt line goes).
- **Check:** `pick=mortar.air_strike`; in the window, a drawn line with three landing rings, then the plane and three
  blasts on them.

## Phase 10: Menhir (L) — waits for `polish-obelisk` on main

- **Scope:** rebase onto main. `LaneBlocks`, the step's cap in `MobTick`, `ArcLengthPath`'s crossing query; `Menhir`,
  `MenhirMechanic`, the Obelisk's caster; node `obelisk.menhir`; the `PATH_CELL` shape; the draft stone from
  `MenhirCut`; `FORMAT` raised.
- **Files:** `td/enemy/LaneBlocks.java`, `LaneBlock.java` (new), `MobTick.java`; `td/path/ArcLengthPath.java`;
  `td/world/GameWorld.java`; `td/tower/obelisk/Menhir.java`, `MenhirMechanic.java`, `ObeliskSpellCaster.java` (new),
  `ObeliskTower.java`, `StoneSky.java`, `ObeliskUpgrades.java`; `td/tower/TowerFactory.java` (hands `LaneBlocks`
  over); `td/ui/render/MenhirDraw.java` (new) and its painter beside `MenhirCut`.
- **Tests:** a walking enemy stops at a stone and walks on when it is gone; an Airborne and a carried one pass; a
  hidden one stops; a shoved one lands past it and walks on; those under the falling stone stand behind it, Dazed, and
  a Boss among them is not moved; ten enemies waiting stand at different places, all within the spread; a Boss
  waiting breaks it within its time, ordinary enemies do not before the stone's own time; the stone always ends, so a
  wave with one enemy left still ends; as it ends everyone near gains the burst, and an enemy at full Toll is struck
  once by a stone with a rune; waiting enemies gain Toll and none of the field's damage; its Obelisk sold, the stone is
  gone with no burst; the wave over, it is gone; a cell at a lane's start is refused, a second stone further down the
  same lane is not; a lane turned over, an enemy walking back into the stone stops. With no stone, a tick walks
  every mob exactly as before (the existing motion tests).
- **Docs:** `docs/GAMEPLAY.md`, `docs/CONTENT.md`, `td/enemy/CLAUDE.md` (D6), `td/tower/obelisk/CLAUDE.md` (the
  stone's Toll and its charge are read from the tally).
- **Check:** `pick=obelisk.menhir`, and `only=OBELISK` with it, reported. In the window: a stone on a crossing holds
  both lanes; a Champion breaks it early.

## Phases 11, 12, 13: polish (M, M, L)

- **Scope:** each through `jtd-visual-polish`, from its table in `looks.md`: "before" worktree, brief, drafts in one
  sheet, rounds, the strict Opus reviewer for the families from ready films, `mvn verify`, one live pass. Speed is
  measured for the three phases together, as `jtd-visual-polish-of-tower` measures a tower: `--store --draws` before
  the first drawing, the same run after the last, `--full` in phase 14. Each polish phase is its own session. The owner sees a moving
  draft before any look is polished far.
- **Files:** painters, art classes and role tables in `td.ui`; no rule of the game, no radius, no timing.
- **Tests:** none new, but a frame-builder test where a draw record's content changed.
- **Docs:** `docs/UI.md` (the rules the final looks follow); `docs/features/FEATURE-board-clarity.md`, "Redrawn one
  family at a time" (each family's new state and the weak neighbours seen).
- **Check:** the skill's report: old beside new, a sheet of seeds, one clip in play, times before and after.

## Phase 14: wrap-up (S)

- **Scope:** rebase onto main; the Fable review of the whole branch and its fixes; `td.PerformanceHarness --full`; the
  live pass of the main file; fixes it brings; a docs sweep.
- **Docs:** `TODO.md`: the "Player spells" idea goes; a new entry "Balance the player spells" names `values.md` and
  what moved (D3); `docs/features/FEATURE-player-spells.md` moves to `docs/features/shipped/` with its open questions
  answered from `questions.md`; this plan moves to `docs/plans/shipped/`; `docs/BALANCE.md`, "Which run a change
  needs", gets the row for a spell's number.
- **Check:** the twelve live checks, each with what was seen.
