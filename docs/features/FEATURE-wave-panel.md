# Feature Request: Wave panel

**Status: agreed with the owner on 2026-12-26, not built.** Reviewed twice before it was written; the pay rule is proved in
running code (see "The pay rule is proved").

## Summary

A developer panel for balancing a level's waves by hand, inside the running game. The owner plays a round, sees that it
is too weak, too strong or pays too much, changes it, goes back and plays it again until it is right. The Rift, the best
balanced level, was made by hand this way, but by copying scripts between the Java source and the dev panel's Spawn
field. The panel gives facts and quick retries; it recommends nothing.

With it come a Dev switch in the main menu, the dev panel moved beside it, and a short text of the game's rules where the
info panel names dev shortcuts today.

![The panel beside the game](wave-panel/window.png)

![The panel while a round runs, the dev panel in the same column, the rules](wave-panel/panels.png)

The mockups are at real size. Unspent, Closest, damage and the figures of the running round are made up, and the game in
them is an older build. They show the layout the owner chose; details may change where something works better.

## Current state (what exists today)

- **What is wrong with the levels** (`docs/TUNING.md`, measured 2026-12-26): the Amber Hive never needs 72% of its
  money, The Storm Ridge 53%, The Last Hour 42%, Iron Crossing 24%. Every boss but the Rift's falls too easily.
- **Waves are Java.** Six levels, 70 rounds, 145 lane scripts, as text in `td.level.*Level`, with the owner's design notes as
  comments above the rounds. `TODO.md`, "Only a Java-code level catalog exists", asks for levels in files.
- **A round's money:** each kill pays the enemy's price, fixed by its type and rank. The only number a round sets is a
  clear bonus for no leak, which 12 rounds have. The last round pays nothing for kills.
- **Enemies that a fight brings pay too.** 25 of the 64 rounds before a last one always pay more than their scripts are
  worth, and 12 more do depending on play. The Storm Ridge's scripts are worth 1,065; its rounds pay about 1,450.
- **Going back** reaches one round: the engine keeps the state in which the last round was sent (Z). A save by hand has one
  slot per level. Restored states replay tick for tick.
- **Selling** returns three quarters of what was paid.
- **Upgrade tiers open by XP alone,** and a new tower has none.
- **The dev panel** opens below the board with Ctrl+Shift+D, for anyone. Plain W picks a tower.
- **The game window** is 1262 x 800 by default; the owner's screen has 2048 x 1152 usable pixels.

## What this feature adds

### Step 1a: wave files and the pay rule

- Each level has one text file with its starting credits and its rounds: the comments, what the round should pay, and one
  script per lane, each on one line. The rest of a level stays in Java.
- The game, the tests and the balance tools read the same files. Run from the repository they read the source files, so
  nothing plays a stale copy; a packaged game reads its own copy and can't edit.
- A faulty file is named with its round, lane and reason. The running game shows that in the menu and stays there; tests
  and tools fail as they do for any content that can't be loaded.
- **Round should pay** is one optional whole number per round, from 0 to 1,000,000. It replaces the clear bonus:

  | The number is | Kills pay | No-leak bonus | A round with no leak pays |
  |---|---|---|---|
  | not set | their prices, enemies the fight brings too | none | as today |
  | at or above what the scripts are worth | their prices | the rest | exactly the number |
  | below it | the number, shared out | none | exactly the number |

- Where a number is set, enemies that a fight brings (broods, calls, copies, the fallen standing again) pay nothing. What a
  scripted enemy turns into is paid that enemy's share in its place, the first of them if it turns into several.
- XP and score go by the full price whatever the number is. The no-leak bonus scores, as today.
- The last round pays nothing for kills and takes no number.
- An enemy's sheet shows what its kill pays, so under a low number two of one kind may differ by a credit.
- The 12 rounds with a bonus get the number that a clean round really pays today:

  | Level | Round: number |
  |---|---|
  | The Amber Hive | 12: 264 |
  | The Last Hour | 3: 46, 4: 84, 7: 119, 8: 201, 9: 190, 10: 264, 11: 261 |
  | The Rift | 7: 198, 10: 261, 11: 531 |
  | The Storm Ridge | 7: 160 |

  All other rounds have none and pay as today.

### Step 1b: the wave panel

- **Dev switch** in the main menu: off at first, then remembered. Its hover shows the shortcuts. Off, there is no left bar,
  the dev shortcuts do nothing, and turning it off ends every cheat.
- **Left column:** with Dev on, a narrow bar of two icons left of the board opens the wave panel (Ctrl+Shift+W) or the dev
  panel (Ctrl+Shift+D; below the board until step 2). The window grows for it and stays on the screen; the board keeps its
  size where the screen has room.
- **Table of all rounds:** Bank (the most money a player can have before the round), Pays, Unspent (the cash left when it was
  sent), Closest (how far along its lane the furthest enemy got) or the leaks, and a mark on an edited round. Rows played
  before the latest change to an earlier round are dimmed.
- **One open round** below it: what it should pay and how that splits into kills and bonus, and per lane the enemies as
  small pictures over the script, in a field that wraps and completes words. Starting credits can be edited too.
- **A click on a round only opens it,** to read and edit. Any round can be edited, played or not.
- **Edits:** pictures and split follow the typing. Enter or leaving the field applies the edit and writes it to the level's
  file; Esc drops it. A faulty script shows its problem and changes nothing. Enter gives the keys back to the board, so the
  loop is edit, Enter, Space. "Undo edits" returns the round to how it was when the game started.
- **Go back to this round** restores the money, lives, towers, upgrades and spells with which it was sent, also after a loss
  and after closing the game, and plays it as it is written now. The break being left is kept first, so nothing bought is
  lost. Sending a round replaces its old state. Z starts the round again without asking.
- **Money check,** always in view: cash plus what the standing towers and upgrades cost, against what a player could have
  had: the starting credits and what every earlier round pays with no leak. It shows the difference and any cheat that is
  on, and never calls a play fair. For an earlier round with no number, it takes what its kills really paid.
- **Selling returns the full price** while Dev is on.
- **"New towers get earlier rounds' XP"** is a switch in the panel, off by default. A tower built with it on has at least
  the XP that the earlier rounds' scripted enemies are worth on the lanes its range touches.
- **While a round runs** nothing can be edited.

### Step 1c: jumping ahead and live figures

- **Jump here** on a round not yet reached: the standing towers stay, the cash becomes what a player could have had less
  what those towers cost (never below 0), and the XP switch goes on and counts for the standing towers too.
- **While a round runs** the panel shows its kills and leaks, the money paid of what it should pay, how close the
  furthest enemy of each lane got, and each tower type's share of the damage.

### Step 2: the dev panel moves into the column

The same width, its sections laid out for a narrow column. Skip wave, Go to wave, Save and Load go: the wave panel does what
they did. The Spawn field stays for trying a single enemy.

### Step 3: the rules in the info panel

With nothing selected, the info panel shows how the game is played: headings, short lists, key terms in bold that explain
themselves on hover. It fits the panel at the default window size and shows with Dev on or off. The mockup holds a draft.

### Out of scope

Adding, removing or reordering rounds in the panel (the file can), editing enemies, lanes or lives, advice of any kind, and
copying a level as text.

## The pay rule is proved

The branch `wave-pay-proof` (local, 9f6376da5, from `main` at 191c46fc6) holds a prototype of the rule and the tool that
proved it: every built-in round and 495 made-up ones, killed in eight ways through the real engine. All 35,113 clean rounds
with a number set paid exactly it; rounds without one, XP and the course of play did not change. `mvn verify` passed.

It is where step 1a starts, not something to merge. Its 12 numbers are kills plus bonus, not the ones above; the
wave files, docs and the decision record are missing.

What it taught, and what a rewrite must keep:

- Shares come from the running total rounded down, over all lanes in order. Rounding each enemy alone misses the number.
- An enemy that hatches is never killed. While what it turned into paid nothing, 197 Amber Hive rounds fell short.
- Pieces of a split body share one fight and pay once.

## Interconnections

- `docs/features/FEATURE-balance-after-next-gen-towers.md` and `TODO.md`, "Levels": the tuning this tool is for.
- `TODO.md`, "`TowerDefense` has little room left": a feature that wires more there makes the cut first. This one does.
- `TODO.md`, "Only a Java-code level catalog exists": the wave files are its first part.

## Constraints and open risks

- The code says a level is authored code, not loaded content (`LevelDefinition`). Moving waves out needs a decision record.
- The menu's level list is read once, and Restart level installs that same object: today an edit would be lost there. An
  edit handed to the engine just before a restore would be lost as well.
- The file may change in an editor while the game runs. A write must not undo that, nor touch comments or line endings.
- States kept for each round are void once the save format changes (ADR 0023).
- A board move takes the keyboard focus from any field outside the dev panel. Typing must survive it.
- Closest and damage by type exist only in `td.balance`, which the game may not import.
- The side panels' time budget holds for a panel that is open all the time.
- Not proved: a set number together with random selling, casting and loading in the middle of play.

## Decisions made

By the owner, 2026-12-26:

- A table with one open round, not a card per round.
- One field, "Round should pay", in place of a bonus and of a percentage per round.
- Edits go straight into the files.
- Everything above is wanted, in steps, each accepted before the next. 1a needs no look from the owner; tuning starts with 1b.
- XP for new towers is a switch.
- The 12 rounds start with what they really pay today.

It is built in its own branch and worktree, by subagents under the repository's rules.

## Open questions

None that hold the work.
