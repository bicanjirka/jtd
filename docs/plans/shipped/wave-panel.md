# Plan: Wave panel

> **Status: built, 2026-12-26**, but for step 5 of "The end", the bug hunt, which the owner postponed (`TODO.md`).
> The branch `wave-pay-proof` it names is gone.
>
> Builds `docs/features/shipped/FEATURE-wave-panel.md` whole: steps 1a, 1b, 1c, 2 and 3. Branch `wave-panel`, from `main` at
> `0ccbb343e`. Written for one coordinator and one Opus builder at a time, each with a fresh context.

| You are | Read |
|---|---|
| The coordinator | this file whole |
| A builder | the request with its two mockups, "Common part" below, and your own package |
| The final reviewer | the request, the diff, and nothing of this plan before the review is written |

## The build at a glance

Nine packages, **run one after another**. They share one worktree, so one `target/`, and `mvn verify` compiles
everything: a builder would break on another's half-done work. Each package ends with `mvn verify` green and one commit.

```mermaid
flowchart LR
    P0[P0 cut TowerDefense] --> P1[P1 pay rule]
    P1 --> P2[P2 wave files]
    P2 --> P3[P3 engine seams]
    P3 --> P4[P4 notebook and session]
    P4 --> P5[P5 column and wave panel]
    P5 --> P6[P6 jump and live figures]
    P6 --> P7[P7 dev panel in the column]
    P7 --> P8[P8 rules text]
    P8 --> E[The end]
```

| Step of the request | Packages | The owner looks |
|---|---|---|
| 1a | P1, P2 | no |
| 1b | P3, P4, P5 | after P5: tuning starts |
| 1c | P6 | after P6 |
| 2 | P7 | after P7 |
| 3 | P8 | after P8 |

The architecture does not change: no new package, no new thread, no new `GameHost` method, no new `GameWorld`
collaborator. One decision record is added (0059).

---

# Common part

## 1. What was checked in the code

| Claim | Checked at | What follows |
|---|---|---|
| Restart level installs the object the menu read at startup | `TowerDefense.restartLevel`, `installLevel` (l. 281); `GameScreen` takes `new BuiltInLevelCatalog().levels()` once | The level in play is asked from the wave session at every start, never kept in `TowerDefense` |
| An edit queued as a request is lost by a restore | `GameEngine.unloadCurrentLevel` (l. 186-205) clears `requests`; `restore` (l. 498) calls it and keeps the installed waves | An edit is never a request (D3) |
| A rebuild runs on the EDT with the loop stopped | `LevelLifecycle.rebuildThen`; `TowerDefense.rebuildThen` (l. 371) | The path every edit and every going back takes |
| The wave's own save is made with every tower ready; a save by hand is not | `GameEngine.sendWave` (l. 231-232: `clearBoard()`, then `save()`); `TODO.md`, "A save made by hand..." | `breakSave()` (section 6) |
| A board move takes the focus from any field outside the dev panel | `TowerDefense.onBoardMouseMoved`: only `screen.dev().holdsFocus()` is spared | The guard asks the column (section 9) |
| Selling pays three quarters through one door | `TowerPurchases.shareOf` builds `Refund.of(unused, used)`; all of it passes `EconomyLedger.refundOf` | Full refunds are a ledger switch read in `TowerPurchases` |
| A new tower has no XP; XP is given 1:1 by `earnXp(n)` | `TowerGrowth.earn` (l. 107): `bounty * (1 + bonus)`, bonus 0 for `earnXp(int)` | The XP switch earns the missing XP on the game loop |
| Closest and damage by type exist only in `td.balance` | `RunRecorder.end` (l. 127), `RoundTally` | A small meter in `td.dev`; damage is read from totals that exist (section 8) |
| `GameWorld` stands at the limit of types it may know | Checkstyle run: fan-out 30 of 30 | The meter is no collaborator of the world; it is a playtest hook |
| `TowerDefense` has 13 statements left | Checkstyle run: 357 of 370 | P0 |
| No lane script is empty; a quiet lane is `e` | all six `*Level.ROUNDS` | A lane line of the file is never empty |
| Nothing but `td.level` names a level's class | grep for `Level.DEFINITION`, `.ROUNDS` | The level classes can change shape freely |
| A tower's bounty bonus would pay on top of a round's number | `TowerHits` l. 104-106; `TowerModifiers.bounty` has no caller | "Exactly the number" holds today. `docs/GAMEPLAY.md` says a bounty bonus pays on top |

## 2. Decisions

**D1. Where a wave file lies and how it is found.**
*Context:* tests and tools must read the source files; a packaged game must not write.
*Decision:* one file per level, a class-path resource beside the level classes:
`src/main/resources/td/level/<id>.waves`. `LevelWaveFiles` asks the class loader for the resource. If its URL is a
plain file under `.../target/classes/` and `<root>/src/main/resources/td/level/<id>.waves` exists, that source file is
read and written. Otherwise the resource is read and nothing can be written.
*Rejected:* a path relative to the working directory, as `TowerPriceWriter` has: a run from another folder would
play the stale copy in `target/classes` without a word, and a jar started in the repository could edit.
*Consequences:* every worktree reads its own files. `target/classes` holds a copy nobody reads in a repository run.

**D2. The files are read at every use, never kept.**
*Decision:* `BuiltInLevelCatalog.levels()` reads all six files on every call. No static field holds a level.
A faulty file throws `GameStartupException` naming the file, round, lane and reason, as any content that can't be
loaded does. *Rejected:* a `static final DEFINITION` filled from the file: a faulty file would fail the class's
initialisation, and an edit would need a restart.

**D3. An edit is a rebuild of the waves alone, with the loop stopped.**
*Context:* ADR 0019 makes an EDT command a request; ADR 0022 excepts a rebuild of the level; ADR 0044 lets the EDT
write the level only while the loop is stopped.
*Decision:* the wave file is the truth. `GameEngine.changeRounds` builds the waves of the level as written and
installs them in the standing level, called only inside `LevelLifecycle.rebuildThen`. **Every stop of the loop takes
the rounds anew from the file** (level start, Restart level, Z, going back, an edit), so an install that was
superseded loses nothing.
*Rejected:* a request the tick applies: a restore clears the queue and keeps the old waves, so the stopped path is
needed anyway, and then it is the only one. Save, `loadLevel`, restore: it rebuilds every tower and loses the wave's
checkpoint.
*Consequences:* an edit stops the game for a few milliseconds. The board, towers, money and the checkpoint stay.

**D4. A faulty file at startup ends the game; later it shows and changes nothing.**
*Decision:* at startup the catalog throws and `Main` logs it, as today. Once the game runs, the session reads the
file as a value (`Written.problem`) and checks the scripts with `LevelBuilder.faultOf`; a problem is shown in the menu
or the panel and the game stays where it is. `LevelBuilder.faultOf` and `GameEngine.changeRounds` are the two places
that turn a `GameStartupException` of typed content into text, as `DevControls.checkWaveScript` does.

**D5. A round's kept state is the save it was sent with; staleness is worked out, never flagged.**
*Decision:* per round one `GameSave` in `GameSaveText`, and one small log per level with what was measured. Each
log line carries a *basis*: a hash of the starting credits and the rounds it depends on. A row is dimmed when its
basis is not the basis now. *Rejected:* a "stale" flag set on edit: it is wrong after an editor change, after
"Undo edits" and after a restart of the game.

**D6. The XP switch holds for every tower while it is on.**
*Context:* "a tower built with it on" is a fact about one tower; going back would have to save it, which means
a new save format.
*Decision:* while the switch is on, every standing tower has at least the XP of section 7. Off, nothing is given
and nothing taken back. The label reads "Towers have earlier rounds' XP".
*Consequences:* no state per tower, the save format stays 28, a jump needs no rule of its own.

**D7. One panel in the column at a time.** The two icons of the bar work as tabs: a click on the open panel's icon
closes the column. The dev panel's sections do not fit under the wave panel at 800 pixels.

**D8. Live damage is read, not measured.** The share of each tower type is the towers' totals now
(`world.towers()`, standing and sold) less the totals in the round's checkpoint. Both exist; nothing is added to the tick.

**D9. The wave panel does no work on a pulse in which nothing it shows changed.** Its pictures do not animate. The
session hands it one immutable `WaveSheet`; the panel compares and returns.

## 3. The wave file

`src/main/resources/td/level/rift.waves`, The Rift's seventh round with the file's head:

```
# The Rift: its starting credits and its rounds. docs/WAVE-SCRIPTS.md, "Wave files".
credits 150

# 7 - gate: anti sustain check - first path elite juggernaut
round pays 198
soldier (2 mirage 2 e huge magma 2 e eclipse elite dark shielded juggernaut)
soldier (2 drip 2 herald 2 (2 runner e) veteran tough rotting blinding mirage)
soldier huge (2 yeti e golem)
```

| Rule | |
|---|---|
| Comment | a line whose first character after blanks is `#`. Blank lines and comments may stand anywhere and mean nothing |
| Starting credits | `credits <n>`, once, before the first round |
| Round | a head line `round` or `round pays <n>` (0 to 1,000,000), then one line per lane in the lanes' order, each a wave script |
| Lane line | whatever stands on it, so a script can never be taken for a head; never empty, a quiet lane is `e` |
| Rounds | counted from 1 in the order written; the last takes no number |
| Text | UTF-8; a byte order mark and each line's own ending (`\n` or `\r\n`) are kept |
| Ids | `amber-hive`, `labyrinth`, `last-hour`, `storm-ridge`, `rift`, `iron-crossing` |

**Who reads and writes.** `WaveFileText` (pure) owns the format: it reads a text into `LevelWaves` or a problem
("rift.waves, round 7: 2 lane lines for 3 lanes"), and it patches a text. `LevelWaveFiles` owns the bytes: where the
file is (D1), reading, writing. A script's words are checked by `LevelBuilder`, which knows the enemies.

**A write changes only the lines of the edit.** `LevelWaveFiles.writeRound`:

1. reads the file anew from disk and parses it. A faulty file refuses the write and shows its problem.
2. compares the round on disk with the round the edit started from (`was`). If they differ, an editor changed that
   round: the write is refused, the panel takes what the file says and says so. Changes elsewhere in the file are simply kept.
3. replaces the round's head line and those lane lines whose script changed, each keeping its indent and line ending.
   Every other byte stays.
4. writes a temporary file beside it and moves it over the file (`ATOMIC_MOVE`, `REPLACE_EXISTING`).
5. returns the level as the file says now.

`writeStartingCredits` does the same for the `credits` line.

**Carrying the six levels over** (P2). A scratch program, not committed, prints each file: scripts, numbers and
credits from the compiled `LevelDefinition`s, so they are exact; each round's comment block from the Java source,
`// ` turned into `# `, above its round. Labyrinth's first round, ten joined strings in Java, is one line per lane.

**What proves the game sends the same waves.** While the Java lists and the files both exist, a scratch check
asserts for all six levels that the `LevelDefinition` built from the file `equals` the old one (a record: every
script, number, credit and lane), and that the comment lines of each Java `ROUNDS` block, markers stripped, are the
`#` lines of its file in the same order. Then the lists are deleted. What stays is `WaveFileTextTest` on made-up text.

## 4. Who holds the rounds, and the path of an edit

The file holds them. `WaveSession` (package `td`, EDT only) holds the level as last read (`written`) and as first read
in this run (`atStart`, for "Undo edits" and the edited mark). The engine holds waves built from `written`.

```mermaid
sequenceDiagram
    participant F as Field (EDT)
    participant S as WaveSession (EDT)
    participant D as wave file
    participant L as game-lifecycle
    participant G as game loop
    F->>S: each key: check the script
    S-->>F: pictures and split, or the problem
    F->>S: Enter or focus lost: apply
    S->>S: LevelBuilder.faultOf(edited)
    S->>D: writeRound(was, to)
    D-->>S: the level as the file says now
    S->>L: rebuildThen
    L->>G: stop
    L->>S: on the EDT, loop stopped
    S->>D: read again
    S->>G: engine.changeRounds(written)
    S->>G: loop starts
    S-->>F: sheet: Saved, keys back to the board
```

A fault at `faultOf` shows in the panel; nothing is written and nothing changes. A refused write shows why and
installs what the file says.

**Every other path, with an edit still open.** An edit is open only while its field has the focus. Each action below
first calls `WaveSession.settle()`: a valid open edit is applied and written as above; a faulty one is dropped and
named in the panel's message line.

| Action | On the EDT, loop stopped | After |
|---|---|---|
| Level start from the menu | before stopping: read the file, `faultOf`; a problem shows in the menu and the menu stays. Then `engine.loadLevel(written)` | |
| Restart level | read the file, `engine.loadLevel(written)`; a problem shows and the game goes on | kept states stay on disk |
| Z, "Start this round again" | read, `changeRounds`, `engine.restartWave()` | with Dev on it asks nothing |
| Go back to round K | if a wave waits: `engine.breakSave()` kept as that round's state. Then read, `changeRounds`, `engine.restore(K's save)` | a break before round K |
| To the menu | as today | |
| Closing the window | a `windowClosing` listener settles, then the window closes as today | |

Starting credits reach a game at Restart level. Going back to round 1 puts back the cash that state had; its row is dimmed.

`changeRounds` refuses a level with other lanes or another number of rounds than the one in play ("The file has 13
rounds now, the game 12: restart the level"). A round added in an editor is taken up at Restart level.

## 5. The pay rule (P1)

`W` is what a round's scripts are worth: the sum of its scripted enemies' prices over all lanes. `N` is its number.

| | Kill of a scripted enemy pays | Enemy the fight brings | No-leak bonus |
|---|---|---|---|
| No number | its price | its price | none |
| `N >= W` | its price | nothing | `N - W` |
| `N < W` | `floor(N * S / W) - floor(N * (S - price) / W)`, `S` the running total of prices up to and with it, over the lanes in order, then in spawn order | nothing | none |
| The last round | nothing | nothing | none; no number allowed |

What a scripted enemy turns into takes that enemy's share, the first of them if several. XP and score go by the price.

**Kept from the prototype** (`git diff 191c46fc6..wave-pay-proof -- src .claude/skills/jtd-bug-hunt`): `PayShares`,
`KillPay`, `RoundDefinition.pays` with `paying` and `MOST_PAY`, `Wave.sharing`, `LevelBuilder.contents`, the bonus
riding on the first lane's wave, the changes in `td.enemy`, `PaySharesTest`, the new `GameEngineTest` cases, the edits
to `RenderPulseTest`, `LevelPlayTest`, `RoundDefinitionTest`, and `HuntSetup`.

**Changed:**

| In the prototype | In the plan |
|---|---|
| The 12 numbers are kills plus bonus | The request's 12 numbers, what a clean round really pays today |
| `PowerBench.said(level, round)` loads an engine for one round | `said(level)` loads one engine and returns every round's pay |
| `Wave.bounty()` is the only sum | `Wave.worth()` and `LoadedLevel.worthAt(round)` give `W`; `bounty()` stays what the kills pay |
| `payproof/` | not taken |

## 6. Kept states and results

**The engine side.** `GameEngine.breakSave()` is the game as the break stands, made as a wave's send makes its
checkpoint: `clearBoard()`, then `save()`. It is called only while the loop is stopped, as `restore` is.

**In memory:** `RoundNotebook` (EDT) holds the level's `RoundLog`. **On disk**, written only with Dev on:

| File | Format | Holds |
|---|---|---|
| `saves/rounds/<id>/<NN>.save` | `GameSaveText`, unchanged | the state round NN was last sent with, or the break last left before it |
| `saves/rounds/<id>/log.txt` | `RoundLogText`, new, `format 1` | one `sent` and one `played` line per round |

```
format 1
sent 7 basis 5d0c2a91 unspent 31
played 7 basis 77aa01b3 round 3c10fe52 closest 812 640 925 leaks 0 kills 108
```

`closest` is per lane in thousandths of the lane; `kills` is what the kills paid. Older logs end a
`played` line in `bonus 90`, which is read over. A log of another format is ignored.
A state that no longer loads (ADR 0023) leaves its row without "Go back" and says why on hover.

| Moment | Seen by | Written |
|---|---|---|
| A round is sent | `WaveSession.pulse()`: `engine.checkpoint()` is a new object | `<NN>.save`, the `sent` line |
| A round ends, cleared or lost | `pulse()`: `LiveRound.over()` | the `played` line |
| Going back from a break | the rebuild | the waiting round's `<NN>.save` and `sent` line |

A round given up (Z, going back, a jump while it runs) writes no `played` line: the session notes
`world.waves().started()` at the rebuild and drops every `LiveRound` not sent after it.

**Basis.** `RoundBasis.before(credits, rounds, n)` hashes the starting credits and rounds 1 to n-1;
`RoundBasis.through(...)` adds round n. Both use `String.hashCode`, which is the same on every JVM. The `sent` line
has the first, the `played` line the second, each of the credits and rounds the game was really played with:
`RoundWatch` carries the hash on with every round sent (`RoundBasis.after`), a state put back brings its own, and a jump
takes the one of the rounds as written. A state of no known game has the basis `unknown`, and a result gets it once
its round is sent again, since it is no longer of the game it stands beside. The `played` line also carries `RoundBasis.of(round)`, a hash of that
round alone: what its kills pay hangs on nothing else, so an edit of round 3 leaves what round 6 paid true (section 7). Unspent and "Go back" are dimmed when `before` moved; Closest, leaks and
what kills paid when `through` moved. So a round's own figures dim when the round itself was edited after it was
played, which the request's rule ("an earlier round") left out. The mark on an edited round is apart from this: the
round differs from `atStart`.

## 7. The money check, the bank, the XP switch, the jump

`pays(k)` for a round before the last: its number if set. Without one, what its kills paid when last played, if that
play had no leak and the round alone is still the same (`RoundBasis.of`). If that play leaked, the larger of `W` and what
its kills paid, shown with `~`: a leaked enemy paid nothing, and a player could have had it. Else `W`, shown with `~`,
since enemies a fight brings would pay more. The last round pays 0.

| Figure | Formula |
|---|---|
| Bank of round r | starting credits + sum of `pays(k)` for k < r |
| Have | cash + sum of `Tower.cost()` over the standing towers |
| Could, in the break before r | Bank(r) |
| Could, while r runs | Bank(r) + what r's kills paid so far (`LiveRound.paid`) |
| The line | `have of could`, then `n under` or `n over what the rounds pay`, the split into towers and hand, `~` if any `pays` was an estimate, and each cheat that is on by name |
| Jump to r | cash becomes `max(0, Bank(r) - sum of Tower.cost())`; the XP switch goes on |
| XP floor of a tower before r | sum, over the lanes whose course comes within the tower's reach of its centre, of `Wave.worth()` of rounds k < r |
| XP switch | while on: when the towers on the board or r changed, each tower with less XP than its floor earns the difference. It never lowers XP |

`Tower.cost()` is what was paid for the tower and the upgrades it owns: the sum `TowerPurchases.shareOf` shares out,
from one place, so the check and the refund can't drift apart. A tower bought during free build counts by its price,
and the line names free build beside it. The line never says "fair".

| Case | The line |
|---|---|
| An earlier round has no number and was played with no leak | counts what its kills paid |
| An earlier round has no number and leaked | counts the larger of `W` and what its kills paid, marked `~` |
| An earlier round has no number and was rewritten since it was played | counts `W`, marked `~`, until it is played again |
| An earlier round has no number and was not played (a jump, a fresh level with old states) | counts `W`, marked `~` |
| A jump | `have = could` unless the towers cost more than the bank; then it shows the excess |
| A cheat is on | the figures as they are, and the cheat's name |

Cheats named: free build, unlimited lives, ignore gates, spells cast themselves, spells without cooldown, enemy
health not 100 %, the XP switch. Selling in full is part of Dev and is not named.

## 8. Live figures

`LiveRoundMeter` (`td.dev`) is a `WalkEndListener` and a playtest hook, off unless Dev is on.

| Figure | Measured | Cost on a tick |
|---|---|---|
| Kills, leaks | `walkEnded`: the walk's fate | one add |
| Paid | `walkEnded`: `walk.credits()` of a kill | one add |
| Closest per lane | the hook: one pass over `enemies().getEnemies()`, `pathShare()` by `pathIndex()`, 1 for a leak; the highest seen is kept | two reads per enemy, only while a wave is out |
| Round, and whether it is over | `waves().clock()`; over once no wave is out or the ledger is closed | two reads |

It publishes one immutable `LiveRound` behind one `volatile` each tick a wave is out, and once more when the round is
over. `WaveSession.pulse()` reads it on the EDT render pulse. Damage by type is D8. The panel shows "n killed, m
left, k leaked" with `enemies().aliveCount()`, since a fight may bring more enemies than the scripts hold.

## 9. The left column and the panel

**Window.** With Dev on, `GameScreen` adds `SideColumn` left of the board as the last component of its grid, so the
`jtd-run` Driver's indices for everything else stay. The bar is 30 wide, an open panel 392. `ColumnPlacement.fit`
(pure, on rectangles) widens the window by the column's width and moves its left edge left by the same, then holds
it inside the screen's usable bounds; where the screen is too narrow the window takes the screen's width and
`BoardFitLayout` shrinks the board as it does today. Until P7 the dev panel still opens below the board through
`DevPanelPlacement`; P7 deletes that class.

**Dev switch.** `PanelLevelSelect` gets a `ModeSwitch`, kept as `PlayerSettings.DEV`, its hover naming the
shortcuts. Off: no `SideColumn`, `KeyInterpreter.shortcut` answers no dev shortcut, and turning it off calls
`DevControls.endCheats()`.

**Keys and focus.**

| Key | Does |
|---|---|
| Ctrl+Shift+W | `Shortcut.WAVE_PANEL`, `KeyCommand.Act.TOGGLE_WAVE_PANEL`, beside the dev panel's |
| Enter in a field | applies, then gives the keys to the board (`DevShortcuts.onReleaseFocus`) |
| Esc in a field | drops the typing, keys to the board |
| Space | sends, as today; the panel's "Send it" button is the same command |
| Z | with Dev on, restarts the round without the question |

`TowerDefense.onBoardMouseMoved` spares the focus while `screen.column().holdsFocus()`.

**The script field.** `HudTextArea` (`td.ui.control`): a `JTextArea` that wraps on words, takes no line break (Enter
submits, a pasted one becomes a space) and paints ghost text after the last character. `FieldCompleter` takes any
`JTextComponent` that is a `GhostText`, which `HudTextField` and `HudTextArea` both are. `SuggestionList` hangs under
the area as it hangs under a field.

**Pictures.** One `PathWaveRow` per lane of the open round, set from `DevControls.checkWaveScript` on each key and
never ticked. The table is one component that paints its rows.

**The panel's states.**

```mermaid
stateDiagram-v2
    [*] --> Closed
    Closed --> Break: Ctrl+Shift+W, a wave waits
    Closed --> Running: Ctrl+Shift+W, a wave is out
    Break --> Editing: a field takes the focus
    Editing --> Editing: a key, pictures and split follow
    Editing --> Break: Enter or focus lost, applied
    Editing --> Break: Esc, dropped
    Editing --> Editing: a faulty script, problem shown
    Break --> Running: a round is sent
    Running --> Break: the round is cleared
    Running --> Over: the level is won or lost
    Break --> Break: go back, undo, jump
    Running --> Break: Z, go back
    Over --> Break: go back
    Break --> Closed: Ctrl+Shift+W
    Running --> Closed: Ctrl+Shift+W
```

In `Running` and `Over` no field takes input. In a packaged game `Break` is read-only and says so.

**The table.** Round, Bank, Pays (`pays(k)` of section 7), Unspent, Closest (the furthest of all lanes in percent,
or "n leaked"), a dot on an edited round. A click opens a round. The open round shows "Round should pay", the split
("399 from kills + 132 if nothing leaks", or "worth 399, kills pay 250" under it, or "pays as its kills go, scripts
worth 399" with no number), the lanes, starting credits, the XP switch, the money check, and the buttons "Go back to
this round" (a kept state loads), "Jump here" (P6, a round not yet reached), "Undo edits", "Send it".

## 10. Names other packages rely on

| Package | Name | Signature |
|---|---|---|
| P0 | `td.HeaderWiring` | its constructor wires the header; nothing else calls it |
| P1 | `td.wave.RoundDefinition` | `record (List<String> lanes, Optional<Integer> pays)`, `of(String...)`, `paying(int)`, `MOST_PAY` |
| P1 | `td.wave.Wave` | `int worth()`; `int bounty()` what its kills pay |
| P1 | `td.world.LoadedLevel` | `int worthAt(int round)` |
| P2 | `td.level.LevelWaves` | `record (int startingCredits, List<RoundDefinition> rounds)` |
| P2 | `td.level.WaveFileText` | `static Read read(String text, int lanes)`, `record Read(Optional<LevelWaves> waves, String problem)`, `static String withRound(String text, int round, RoundDefinition to)`, `static String withStartingCredits(String text, int credits)` |
| P2 | `td.level.LevelWaveFiles` | `static LevelWaveFiles builtIn()`, `boolean editable()`, `Written read(String levelName)`, `Written writeRound(String levelName, int round, RoundDefinition was, RoundDefinition to)`, `Written writeStartingCredits(String levelName, int was, int to)`, `record Written(Optional<LevelDefinition> level, String problem)`; a factory over a folder and made-up levels for tests |
| P2 | each `td.level.*Level` | `static final String WAVES`, `static LevelDefinition of(LevelWaves written)` |
| P3 | `td.LevelBuilder` | `static List<List<Wave>> waves(LevelDefinition, GameWorld, LoadedLevel installed)` by lane, `static Optional<String> faultOf(LevelDefinition, GameWorld)` |
| P3 | `td.world.LoadedLevel` | `LoadedLevel withWaves(List<List<Wave>> byLane)` |
| P3 | `td.GameEngine` | `Optional<String> changeRounds(LevelDefinition written)`, `Optional<GameSave> breakSave()`, `int roundsBefore()`; `loadLevel` builds before it unloads |
| P3 | `td.economy.EconomyLedger` | `void setRefundsInFull(boolean)`, `boolean refundsInFull()` |
| P3 | `td.tower.Tower` | `int cost()` |
| P3 | `td.enemy.DefinedEnemyMob` | `pathIndex()` public |
| P3 | `td.dev.EarlierRoundsXp` | `(GameWorld, IntSupplier roundsBefore)`, `setOn(boolean)`, `isOn()`, `doTick()`, `static int floorOf(LoadedLevel, int roundsBefore, Tower)` |
| P3 | `td.dev.LiveRoundMeter` | `(GameWorld, IntSupplier round)`, `setOn(boolean)`, `LiveRound live()`, `doTick(int)` |
| P3 | `td.dev.LiveRound` | `record (long sent, int round, int kills, int leaks, int paid, List<Float> closest, boolean over)`, `none()` |
| P3 | `td.dev.DevControls` | `setRefundsInFull(boolean)`, `earlierRoundsXp()`, `List<String> cheatsOn()`, `endCheats()` |
| P4 | `td.save.RoundLog`, `RoundLogText` | `RoundLog` of `Sent(String basis, int unspent)` and `Played(String basis, String round, List<Integer> closest, int leaks, int killsPaid, int bonusPaid)` by round; `RoundLogText.write(RoundLog)`, `read(String)` |
| P4 | `td.dev.RoundBasis` | `static String before(int credits, List<RoundDefinition> rounds, int round)`, `through(...)`, `static String of(RoundDefinition round)` |
| P4 | `td.dev.MoneyCheck` | `record (int cash, int inTowers, int could, boolean estimated, List<String> cheats)`, `have()`, `difference()`, `static int bank(...)` |
| P4 | `td.dev.WaveSheet` | the panel's whole input, a record of values: rows, the open round, the money check, the mode, the message |
| P4 | `td.WaveSession` | `Optional<String> open(String levelName)`, `LevelDefinition level()`, `pulse()`, `settle()`, `applyRound(int, RoundDefinition)`, `applyStartingCredits(int)`, `undo(int)`, `goBack(int)`, `restartRound()`, `WaveSheet sheet()` |
| P5 | `td.ui.hud.PanelWaves` | `show(WaveSheet)`, `onX` setters as `PanelDev` has |
| P5 | `td.ui.hud.SideColumn` | `waves()`, `holdsFocus()`, `toggleWaves()`, `toggleDev()` |
| P6 | `td.WaveSession` | `jumpTo(int round)` |

## 11. Records and docs

| What | Change | Package |
|---|---|---|
| ADR 0059 "A level's waves are a text file" | new: the file and its format owner (D1, D2), the pay number in place of the clear bonus, the rounds taken up only with the loop stopped and at every stop (D3). It names 0019 and 0022 | P2; the D3 part added in P3 |
| ADR 0011, 0019, 0021, 0022, 0023, 0044, 0052 | stand as they are; none is reversed | |
| `LevelDefinition` Javadoc "authored code, not loaded content" | corrected | P2 |
| `docs/WAVE-SCRIPTS.md` | "Wave files": the format of section 3 | P2 |
| `docs/GAMEPLAY.md` | the pay rule in place of the clear bonus (P1); Dev switch, shortcuts, selling in full (P5); the rules text's source (P8) | |
| `docs/CONTENT.md`, `docs/BALANCE.md`, `docs/TUNING.md` | where a clear bonus is named; in `TUNING.md` why the 12 numbers are what they are | P1 |
| `docs/DESIGN.md` §11 | the wave file's owner; the two places that turn a startup fault into text | P2, P3 |
| `docs/ARCHITECTURE.md` | levels and their files; the wave session; the path of an edit | P4 |
| `docs/UI.md` | the left column, the wave panel, the dev panel's place, the rules | P5, P7, P8 |
| `TODO.md` | delete "`TowerDefense` has little room left" (P0), the Wave panel idea line (P5), "A save made by hand..." (P7); rewrite "Only a Java-code level catalog exists" to what is left: paths, enemies and lives (P2); add "The level card shows the credits and rounds read at startup" (P5) | |
| `checkstyle-imports.xml` | `HeaderWiring`: `td.ui`. `WaveSession`: `td.ui`, `td.level`, as `TowerDefense` has | P0, P4 |
| `.claude/skills/jtd-run/SKILL.md` | the Dev switch comes before any dev panel command | P5 |
| `.claude/skills/jtd-bug-hunt` | see "The end" | P1, then the end |
| Package `CLAUDE.md` files | any line made false, in the commit that makes it false | each |

## 12. Tests (ADR 0025)

Each is written on a level, enemy and tower made in the test (`src/test/java/td/CLAUDE.md`).

| Harm | Test | Package |
|---|---|---|
| A round pays other than its number | `PaySharesTest`; `GameEngineTest`: above and below the worth, a leak, brought enemies with and without a number, a hatching enemy, the last round, XP and score by price | P1 |
| A write loses or changes content | `WaveFileTextTest`: every problem names round, lane and reason; a patch keeps every other byte (comments, `\r\n`, byte order mark, no last line break); patch then read gives the edit | P2 |
| A write undoes an editor's change | `LevelWaveFilesTest` in a temporary folder: a round changed on disk refuses the write; a change elsewhere survives it | P2 |
| An edit breaks the game in play | `GameEngineTest`: after `changeRounds` the next wave is the written one and towers, money and round stand; a faulty script and another round count change nothing; `loadLevel` of a faulty level leaves the level in play | P3 |
| A kept break replays otherwise | `GameEngineTest`: `breakSave` after a purchase, restored and sent, plays as the game played on | P3 |
| Money moves wrongly | selling pays `cost()` with refunds in full and the share without; `EarlierRoundsXp`: only touched lanes count, never lowers, a restored tower is lifted while on | P3 |
| A wrong figure the owner tunes by | `LiveRoundMeter` on a made-up round; `RoundLogText` round trip and a foreign format; `RoundBasis`: an edit of round k moves `before` of the rounds after k and `through` from k on, nothing earlier; `MoneyCheck`: the cases of section 7 | P3, P4 |
| A state of another format passes for a round's | the notebook reports the refusal and offers no "Go back" | P4 |
| A player meets a cheat | `KeyInterpreter`: with Dev off no dev shortcut is answered | P5 |
| The window leaves the screen | `ColumnPlacement` on plain rectangles: grows, stays on the screen, the board keeps its size where there is room | P5 |
| A jump gives wrong money | `MoneyCheck`: the jump's cash, never below 0 | P6 |

Looked at once and not tested: everything of section 9 but the two rows above, the wording, the pictures, the rules text.

## 13. Rules for every builder

- Read the request, this common part and your package. Read `CLAUDE.md` and the package `CLAUDE.md` of what you touch.
- Stay in your files. A name in section 10 is a contract: change one only by stopping and saying why.
- Never raise a Checkstyle limit, widen the import map beyond section 11, or add a debt line. Standing near a limit:
  `PanelDev`, `DevSpawnSection` and `GameScreen` know 29, 29 and 28 types of 30; `GameWorld` 30; `GameEngine` has 306
  statements of 370. A count that stops you is answered by `docs/DESIGN.md` §6; if no seam shows, stop and ask.
- `mvn verify` before the commit. One commit, on `wave-panel`, subject in imperative mood, no footer lines. Stage only
  your own files. Don't push.
- No live game: the coordinator runs the one live pass at the end. Builders use tests and, for a picture, `PreviewBoard`.
- A scratch check is deleted before the commit unless section 12 names it.
- Stop and ask when: a section-10 name can't be kept, a rule of the request can't be met, a test outside your package
  fails for a reason you don't understand, or the work would touch a file of a later package.

---

# Packages

## P0. Cut `TowerDefense`

**Goal:** room for the session's wiring. **Depends on:** nothing.
**Files:** `td/TowerDefense.java`, new `td/HeaderWiring.java`, `checkstyle-imports.xml`, `TODO.md`.

1. Move the header's wiring (the block from `header().onPause` to the sound switches, l. 147-170) into
   `HeaderWiring`, whose constructor takes what the block uses and wires it.
2. Give `HeaderWiring` its `td.ui` allowance in the import map. Delete the `TODO.md` entry.

**Check:** `mvn verify`; `TowerDefense` at 340 statements or fewer. **Out of scope:** any behaviour.
**Stop and ask:** the block can't leave without `TowerDefense` handing over more than eight things.

## P1. The pay rule (step 1a)

**Goal:** section 5, with the rounds still in Java. **Depends on:** P0.
**Files:** what the prototype's diff touches in `src` and `.claude/skills/jtd-bug-hunt/td/HuntSetup.java`, plus
`td/level/*Level.java`, `docs/GAMEPLAY.md`, `docs/CONTENT.md`, `docs/BALANCE.md`, `docs/TUNING.md`.

1. Take the prototype's changes (`git diff 191c46fc6..wave-pay-proof -- src .claude/skills/jtd-bug-hunt`), without
   `payproof/`. Read each hunk; it was written to prove a rule, so name things as the code base does.
2. Apply the "Changed" table of section 5. The 12 rounds get `.paying(n)` with the request's numbers.
3. Add `Wave.worth()` and `LoadedLevel.worthAt`.
4. Write the docs.

**Check:** `mvn verify`. Then a scratch run over the six levels printing each of the 12 rounds' number beside
`worthAt`, compared with the request's table by eye. **Out of scope:** files, the panel, any other number.
**Stop and ask:** a prototype test fails on today's `main`, or a balance tool needs the old clear bonus.

## P2. Wave files (step 1a)

**Goal:** sections 3, D1, D2, D4 at startup. **Depends on:** P1.
**Files:** `td/level/*` (new `LevelWaves`, `WaveFileText`, `LevelWaveFiles`; the six level classes;
`BuiltInLevelCatalog`; `LevelDefinition` Javadoc), `src/main/resources/td/level/*.waves`, their tests,
`docs/adr/0059-*.md`, `docs/adr/README.md` if it lists records, `docs/WAVE-SCRIPTS.md`, `docs/DESIGN.md` §11, `TODO.md`.

1. Write `WaveFileText` and its test first.
2. Write `LevelWaveFiles` (D1) and its test.
3. Print the six files with the scratch program of section 3.
4. Give each level class `WAVES` and `of(LevelWaves)`; `BuiltInLevelCatalog.levels()` reads through
   `LevelWaveFiles.builtIn()` and throws `GameStartupException` on a problem.
5. Run the scratch proof of section 3. Then delete `ROUNDS`, `STARTING_CREDITS` and `DEFINITION` from the level classes.
6. Write ADR 0059 without its D3 part, and the docs.

**Check:** `mvn verify`; the scratch proof's output in the hand-back; `git diff --stat` shows no caller of the catalog
changed. **Out of scope:** the running game's reading (P4), any change to a script.
**Stop and ask:** a comment in a level class does not stand above a round, or a tool reads levels by another way than the catalog.

## P3. Engine seams (step 1b)

**Goal:** everything the session needs from the headless side. **Depends on:** P2.
**Files:** `td/GameEngine.java`, `td/LevelBuilder.java`, `td/RoundState.java`, `td/world/LoadedLevel.java`,
`td/economy/EconomyLedger.java`, `td/tower/Tower.java`, `ComposedTower.java`, `TowerPurchases.java`, `UpgradeHolder.java`,
`td/enemy/DefinedEnemyMob.java`, `td/dev/DevControls.java`, new `td/dev/EarlierRoundsXp.java`, `LiveRoundMeter.java`,
`LiveRound.java`, their tests, test fakes of `Tower`, ADR 0059, `docs/DESIGN.md` §11.

1. `LevelBuilder.waves` and `faultOf`, `LoadedLevel.withWaves`, `GameEngine.changeRounds`; `loadLevel` builds first.
   `changeRounds` checks lanes and round count, builds, then installs. The stand check runs against each lane as authored.
2. `GameEngine.breakSave()` and `roundsBefore()`.
3. `EconomyLedger.setRefundsInFull`; `TowerPurchases` treats everything as unused while it is on. `Tower.cost()`.
4. `EarlierRoundsXp` (section 7), ticked from `DevControls.doTick`; it compares the roster's list by identity and
   `roundsBefore`, so a tick that changes nothing costs two comparisons.
5. `LiveRoundMeter` (section 8). `DevControls.cheatsOn()` and `endCheats()`.
6. Add D3 to ADR 0059.

**Check:** `mvn verify` with the tests of section 12. The harness: a short run, then a scratch run with the meter
and the XP switch forced on; report both tick figures. **Out of scope:** files on disk, Swing.
**Stop and ask:** `breakSave` replays otherwise than the game played on; `GameEngine` would pass 350 statements.

## P4. Notebook and session (step 1b)

**Goal:** sections 4, 6 and 7 working with no panel: the game reads its files at every start, keeps states and
results with Dev on, goes back. **Depends on:** P3.
**Files:** new `td/save/RoundLog.java`, `RoundLogText.java`, `td/dev/RoundBasis.java`, `MoneyCheck.java`,
`WaveSheet.java`, `td/RoundNotebook.java`, `td/WaveSession.java`, their tests; `td/TowerDefense.java`,
`td/PlayerSettings.java` (the `DEV` key), `td/ui/hud/PanelLevelSelect.java` (a problem line), `checkstyle-imports.xml`,
`docs/ARCHITECTURE.md`.

1. The pure parts and their tests: `RoundLogText`, `RoundBasis`, `MoneyCheck`, `WaveSheet`.
2. `RoundNotebook`: the files of section 6.
3. `WaveSession`: the table of section 4. It builds the meter and takes `DevControls`. Dev off: it only reads the
   file at each start and stop.
4. `TowerDefense`: `currentLevel` goes; start, Restart level and Z go through the session; the render pulse calls
   `session.pulse()`; a `windowClosing` listener settles. With Dev on Z asks nothing.

**Check:** `mvn verify`. A scratch headless run: load a made-up level, send two rounds, keep, restore the first, with
the log printed. **Out of scope:** any component but the menu's problem line.
**Stop and ask:** `TowerDefense` would pass 360 statements; a rule of section 4 needs a write to engine state off the stopped loop.

## P5. Column and wave panel (step 1b)

**Goal:** section 9 but the live view and the jump. **Depends on:** P4.
**Files:** new `td/ui/control/HudTextArea.java`, `GhostText.java`; `td/ui/control/HudTextField.java`;
`td/ui/hud/FieldCompleter.java`, `GameScreen.java`, `PanelLevelSelect.java`, `KeyEventRouter.java`; new
`td/ui/hud/SideColumn.java`, `ColumnPlacement.java`, `PanelWaves.java`, `RoundTable.java`, `RoundEditor.java`, and
`*Text` classes for wording; `td/key/Shortcut.java`; `td/KeyInterpreter.java`, `KeyCommand.java`,
`KeyCommandRunner.java`, `td/TowerDefense.java`, `td/WaveSession.java` (wiring only); tests of section 12;
`docs/UI.md`, `docs/GAMEPLAY.md`, `TODO.md`, `.claude/skills/jtd-run/SKILL.md`.

1. `HudTextArea`, `GhostText`, `FieldCompleter` over both.
2. `ColumnPlacement` with its test; `SideColumn`; `GameScreen` adds it last.
3. The Dev switch in the menu, `Shortcut.WAVE_PANEL`, `KeyInterpreter` with Dev off, the focus guard.
4. `PanelWaves`, `RoundTable`, `RoundEditor`, wired to the session by `onX` setters; `show(WaveSheet)` returns at once
   when the sheet is the one shown.
5. Read-only in a packaged game.

**Check:** `mvn verify`; a short harness run; a scratch timing of 1,000 `show` calls and paints of the panel with a
12-round sheet, p99 against 2 ms and 6 ms, reported. **Out of scope:** the dev panel's place, the live view, the jump.
**Stop and ask:** the wrapped field can't complete as the single-line one does; `GameScreen` would know more than 30 types.

## P6. Jump and live figures (step 1c)

**Goal:** the request's step 1c. **Depends on:** P5.
**Files:** `td/WaveSession.java`, `td/dev/WaveSheet.java`, `MoneyCheck.java`, `td/ui/hud/PanelWaves.java`, new
`td/ui/hud/LiveRoundView.java`, tests.

1. `WaveSession.jumpTo`: `engine.requestJumpToWave`, the cash of section 7 through `DevControls.setCredits`, the XP
   switch on. A round given up by the jump writes no `played` line.
2. The running view: kills, left, leaks; "Paid so far x of n"; a bar per lane; damage by type (D8); "Start this
   round again".

**Check:** `mvn verify`; a short harness run. **Out of scope:** new measurements on the tick.

## P7. The dev panel in the column (step 2)

**Goal:** the request's step 2. **Depends on:** P6.
**Files:** `td/ui/hud/PanelDev.java`, `Dev*Section.java`, `DevParts.java`, `SideColumn.java`, `GameScreen.java`;
`DevPanelPlacement.java` deleted; `td/DevSession.java`, `td/TowerDefense.java`; `docs/UI.md`, `TODO.md`,
`.claude/skills/jtd-run/SKILL.md` and `Driver.java` where they name what goes.

1. Lay the sections out one under another at the column's width, in a scroll pane.
2. Remove Skip wave, Go to wave, Save and Load with `DevSession`'s methods for them. `GameEngine.requestSkipWave`
   stays for the hunt and its tests; say so in the dead-code sweep's `kept.txt`.
3. The dev panel opens in the column; delete `DevPanelPlacement` and the row below the board.

**Check:** `mvn verify`; a short harness run. **Out of scope:** what a section does.

## P8. The rules (step 3)

**Goal:** the request's step 3. **Depends on:** P7 (only for the order).
**Files:** `td/TowerDefense.java` (`welcomeText` goes), the info pane's classes in `td/ui/hud` and `td/ui/sheet` that
show the text with nothing selected, a new `RulesSheetText`, `docs/UI.md`, `docs/GAMEPLAY.md`.

1. Write the text from the mockup's draft, each statement checked against `docs/GAMEPLAY.md`. Headings, short lists,
   key terms as the sheet's hover terms.
2. Show it with nothing selected, Dev on or off. It must fit the info pane at 1262 x 800 without a scroll bar.

**Check:** `mvn verify`; a short harness run (the info pane is in the side panels' pulse). **Stop and ask:** a term
has no hover text in `td.term`.

---

# The end

In this order, by the coordinator.

**1. The performance base** is stored first of all, before P0, on `0ccbb343e`: `td.PerformanceHarness --store`,
pinned to the fast cores. Builders run the short run where their package says. After P8: one `--full` run.

**2. One live pass** with the `jtd-run` Driver, in the worktree itself. It edits the real wave files, so it ends
with `git status` and `git restore src/main/resources/td/level`. It checks only what no test can:

- the Dev switch in the menu, remembered over a restart; off, no bar and Ctrl+Shift+D, Ctrl+Shift+W do nothing;
- the window grows left, stays on the screen, the board keeps its size; again at a window made narrow;
- typing in a script field while the mouse crosses the board; completion in the wrapped field; pictures and split
  follow; a faulty script shows its problem; Enter, then Space sends; Esc drops;
- (a first short look comes right after P5: the column, typing, an edit, going back, since the owner tunes from there;)
- after an edit, `git diff` of the file shows the edited lines only;
- go back from a later round, after a loss, and after closing and starting the game; Z asks nothing; Restart level
  plays the edit; a file made faulty in an editor shows in the menu;
- the live view while a round runs; a jump; the dev panel in the column; the rules at the default size.

**3. The review:** a Fable that saw none of it, given the request and `git diff 0ccbb343e..HEAD`. Asked for defects
against the request, the threading rules and ADR 0025, and for anything built that the request did not ask for.

**4. The fixes,** each in its own commit, `mvn verify` green.

**5. The bug hunt** (`jtd-bug-hunt`), last. It must be taught first, and each new check must be seen to fail on a
build with the defect it is for:

| About | The hunt learns |
|---|---|
| A round's number | Made-up rounds carry a number below, at and above their worth, a third none, the last never (`HuntSetup`, from the prototype). New rule: a round with a number and no leak moved the money by exactly the number, purchases and sales aside. The money rule knows that brought enemies pay nothing under a number |
| Edited rounds | A command between and during rounds: `changeRounds` with a later round rewritten, sometimes faulty. A faulty one must change nothing. The game it compares against takes the same edit |
| Going back | Every sent round's save is kept, and a command restores any of them, not only the last; `breakSave` before it, when a wave waits. Rule: a kept state restored and sent twice plays the same tick for tick, with the rounds as they are now |
| Dev | The `DEV` profile turns on refunds in full (the money rule expects the whole price), the XP switch (XP may rise at a build or a new round, never fall) and the jump's cash |

A few minutes of `PLAYER` and `BOSS`, then `DEV`; nothing else runs beside it. This closes the request's open
risk, "a set number together with random selling, casting and loading".

## Known limits, written into `TODO.md` or the docs by the package named

- The level card in the menu shows the credits and round count read at startup (P5, `TODO.md`).
- A round added or removed in an editor is taken up at Restart level, not in the running game (P2, `docs/WAVE-SCRIPTS.md`).
- A tower's bounty bonus, which no node gives today, would pay on top of a round's number (P1, `docs/GAMEPLAY.md`).
- Bank and the money check are estimates, marked `~`, while an earlier round has no number and was not played clean since it was written.
